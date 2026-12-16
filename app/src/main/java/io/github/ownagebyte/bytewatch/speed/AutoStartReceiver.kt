package io.github.ownagebyte.bytewatch.speed

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Starts live speed after the phone restarts or the app is updated, even if the
 * user stopped it earlier. Android allows starting a foreground service
 * from these two broadcasts even though the app is in the background.
 */
class AutoStartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                try {
                    SpeedMonitorService.startAutomatically(context)
                } catch (e: IllegalStateException) {
                    // The system refused a background start; the app will start it when opened.
                }
            }
        }
    }
}
