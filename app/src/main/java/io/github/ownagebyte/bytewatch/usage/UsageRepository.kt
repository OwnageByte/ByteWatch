package io.github.ownagebyte.bytewatch.usage

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Process
import io.github.ownagebyte.bytewatch.R
import java.time.LocalDate
import java.time.ZoneId

/**
 * Reads per-app data usage straight from Android's NetworkStatsManager.
 * Nothing is stored by ByteWatch; Android keeps the history.
 */
class UsageRepository(context: Context) {
    private val context = context.applicationContext
    private val networkStats = context.getSystemService(NetworkStatsManager::class.java)
    private val packageManager = context.packageManager

    /** Usage from local midnight until now. Throws [SecurityException] without usage access. */
    fun loadToday(): UsageSummary = load(startOfToday(), System.currentTimeMillis())

    /**
     * Whole-phone totals from local midnight until now, the same numbers Settings shows.
     * Throws [SecurityException] without usage access.
     */
    fun todayDeviceTotals(): DeviceTotals {
        val start = startOfToday()
        val end = System.currentTimeMillis()
        return DeviceTotals(
            mobileBytes = deviceTotal(TYPE_MOBILE, start, end),
            wifiBytes = deviceTotal(TYPE_WIFI, start, end)
        )
    }

    private fun startOfToday(): Long =
        LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    fun load(startMillis: Long, endMillis: Long): UsageSummary {
        val wifi = HashMap<Int, Long>()
        val mobile = HashMap<Int, Long>()
        collect(TYPE_WIFI, startMillis, endMillis, wifi)
        collect(TYPE_MOBILE, startMillis, endMillis, mobile)
        val deviceWifi = deviceTotal(TYPE_WIFI, startMillis, endMillis)
        val deviceMobile = deviceTotal(TYPE_MOBILE, startMillis, endMillis)
        val usage = (wifi.keys + mobile.keys).map { uid ->
            UidUsage(uid, wifi[uid] ?: 0L, mobile[uid] ?: 0L)
        }
        val identities = HashMap<Int, AppIdentity>()
        val perApp = UsageMerger.merge(usage) { uid -> identities.getOrPut(uid) { identify(uid) } }
        // Android's device total (what Settings shows) is often higher than the sum of
        // per-app records, e.g. for calls over mobile data and network overhead.
        // Show the difference as one "Other" row so the list adds up to the total.
        return UsageMerger.withUnattributed(
            perApp,
            deviceWifi,
            deviceMobile,
            AppIdentity("other", context.getString(R.string.usage_other), null)
        )
    }

    /** Total bytes for the whole device on one network type, or null if it can't be read. */
    private fun deviceTotal(networkType: Int, start: Long, end: Long): Long? = try {
        networkStats.querySummaryForDevice(networkType, null, start, end)
            .let { it.rxBytes + it.txBytes }
    } catch (e: SecurityException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private fun collect(networkType: Int, start: Long, end: Long, into: MutableMap<Int, Long>) {
        val stats = try {
            // A null subscriber id means all SIMs on Android 10+. On Android 8 and 9
            // mobile data may come back empty without the SIM's subscriber id.
            networkStats.querySummary(networkType, null, start, end)
        } catch (e: SecurityException) {
            throw e
        } catch (e: Exception) {
            return
        }
        try {
            val bucket = NetworkStats.Bucket()
            while (stats.hasNextBucket()) {
                stats.getNextBucket(bucket)
                val bytes = bucket.rxBytes + bucket.txBytes
                into[bucket.uid] = (into[bucket.uid] ?: 0L) + bytes
            }
        } finally {
            stats.close()
        }
    }

    private fun identify(uid: Int): AppIdentity {
        when (uid) {
            NetworkStats.Bucket.UID_REMOVED ->
                return AppIdentity("removed", context.getString(R.string.usage_removed_apps), null)
            NetworkStats.Bucket.UID_TETHERING ->
                return AppIdentity("tethering", context.getString(R.string.usage_tethering), null)
        }
        // Ids below FIRST_APPLICATION_UID belong to the OS itself (root, system, media, DNS...).
        if (uid % PER_USER_RANGE < Process.FIRST_APPLICATION_UID) {
            return AppIdentity("system", context.getString(R.string.usage_android_system), "android")
        }
        val packages = packageManager.getPackagesForUid(uid)
        if (packages.isNullOrEmpty()) {
            return AppIdentity("uid:$uid", context.getString(R.string.usage_unknown_app), null)
        }
        // Apps that share an id are shown under the first package's name.
        val packageName = packages.sorted().first()
        val label = try {
            packageManager.getApplicationInfo(packageName, 0).loadLabel(packageManager).toString()
        } catch (e: PackageManager.NameNotFoundException) {
            packageName
        }
        return AppIdentity("pkg:$packageName", label, packageName)
    }

    private companion object {
        // NetworkStatsManager still takes the legacy network types.
        @Suppress("DEPRECATION")
        const val TYPE_WIFI = ConnectivityManager.TYPE_WIFI
        @Suppress("DEPRECATION")
        const val TYPE_MOBILE = ConnectivityManager.TYPE_MOBILE

        /** Linux user ids are split into ranges of this size, one per Android user profile. */
        const val PER_USER_RANGE = 100_000
    }
}
