package io.github.ownagebyte.bytewatch.usage

/** Data used by one app (or one group, such as "Android system") over a period. */
data class AppUsage(
    /** Stable id for the list, e.g. "pkg:com.example.app" or "system". */
    val key: String,
    val label: String,
    /** Package to load the icon from, or null when there is no app icon. */
    val packageName: String?,
    val wifiBytes: Long,
    val mobileBytes: Long,
) {
    val totalBytes: Long get() = wifiBytes + mobileBytes
}

/** All apps that used data over a period, biggest first. */
data class UsageSummary(val apps: List<AppUsage>) {
    val wifiBytes: Long = apps.sumOf { it.wifiBytes }
    val mobileBytes: Long = apps.sumOf { it.mobileBytes }
    val totalBytes: Long = wifiBytes + mobileBytes
}

/** Whole-phone totals; null when Android couldn't provide one. */
data class DeviceTotals(val mobileBytes: Long?, val wifiBytes: Long?)

/** Who a Linux user id belongs to. Several ids can share one identity (e.g. Android system). */
data class AppIdentity(val key: String, val label: String, val packageName: String?)

/** Bytes used by one Linux user id, split by network. */
data class UidUsage(val uid: Int, val wifiBytes: Long, val mobileBytes: Long)

object UsageMerger {
    /**
     * Merges per-uid usage into per-app usage: ids with the same identity are added
     * together, apps that used no data are dropped, and the biggest users come first.
     */
    fun merge(usage: Collection<UidUsage>, identify: (Int) -> AppIdentity): UsageSummary {
        val merged = LinkedHashMap<String, AppUsage>()
        for (entry in usage) {
            if (entry.wifiBytes + entry.mobileBytes <= 0) continue
            val identity = identify(entry.uid)
            val existing = merged[identity.key]
            merged[identity.key] = if (existing == null) {
                AppUsage(
                    identity.key, identity.label, identity.packageName,
                    entry.wifiBytes, entry.mobileBytes
                )
            } else {
                existing.copy(
                    wifiBytes = existing.wifiBytes + entry.wifiBytes,
                    mobileBytes = existing.mobileBytes + entry.mobileBytes
                )
            }
        }
        return UsageSummary(merged.values.sortedByDescending { it.totalBytes })
    }

    /**
     * Adds the data Android counted for the whole device but not for any app (the device
     * total minus the per-app sum) as one row for [other], so the totals match Settings.
     * A null device total means it couldn't be read, and nothing is added for that network.
     */
    fun withUnattributed(
        summary: UsageSummary,
        deviceWifiBytes: Long?,
        deviceMobileBytes: Long?,
        other: AppIdentity,
    ): UsageSummary {
        val wifi = deviceWifiBytes?.let { (it - summary.wifiBytes).coerceAtLeast(0) } ?: 0L
        val mobile = deviceMobileBytes?.let { (it - summary.mobileBytes).coerceAtLeast(0) } ?: 0L
        if (wifi + mobile == 0L) return summary
        val otherRow = AppUsage(other.key, other.label, other.packageName, wifi, mobile)
        return UsageSummary((summary.apps + otherRow).sortedByDescending { it.totalBytes })
    }
}
