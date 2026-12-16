package io.github.ownagebyte.bytewatch.ui.settings

import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import io.github.ownagebyte.bytewatch.speed.SpeedMonitorService

/** Reads and opens the Android settings ByteWatch depends on. */
object SystemSettings {

    fun notificationsEnabled(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun openNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        start(context, intent)
    }

    /** True once the user turned off the "Offline status" channel, which hides the notification offline. */
    fun hidesWhileOffline(context: Context): Boolean {
        val channel = NotificationManagerCompat.from(context)
            .getNotificationChannel(SpeedMonitorService.OFFLINE_CHANNEL_ID) ?: return false
        return channel.importance == NotificationManager.IMPORTANCE_NONE
    }

    /** Opens the "Offline status" channel's own settings page, where it can be turned off. */
    fun openOfflineChannelSettings(context: Context) {
        val intent = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .putExtra(Settings.EXTRA_CHANNEL_ID, SpeedMonitorService.OFFLINE_CHANNEL_ID)
        start(context, intent)
    }

    /** True when ByteWatch's battery usage is Unrestricted, so Android lets it restart in the background. */
    fun batteryUnrestricted(context: Context): Boolean =
        context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)

    /**
     * Opens ByteWatch's App info page. Android has no direct link to the battery usage
     * setting itself; it's one tap further, under App battery usage.
     */
    fun openAppInfo(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri())
        start(context, intent)
    }

    fun openWebPage(context: Context, url: String) {
        start(context, Intent(Intent.ACTION_VIEW, url.toUri()))
    }

    private fun start(context: Context, intent: Intent) {
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            // Nothing on this phone can open it.
        }
    }
}
