package io.github.ownagebyte.bytewatch.speed

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.util.Log

/**
 * Asks Android to wake ByteWatch when an internet connection becomes available, so live speed
 * can come back if Android stopped ByteWatch in the meantime. Android keeps the request after
 * ByteWatch's process ends.
 *
 * The request is one-shot: Android releases it shortly after it fires. It's made when the
 * phone goes offline, because made while online it would fire straight away and be used up.
 * Stop, a restart, an update or a force stop also clear it.
 */
object NetworkWake {
    private const val TAG = "ByteWatch"

    fun register(context: Context) {
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        try {
            // Registering again with the same PendingIntent replaces the earlier request.
            connectivity(context).registerNetworkCallback(request, pendingIntent(context))
        } catch (e: RuntimeException) {
            // Android limits how many requests an app may hold; live speed still works without it.
            Log.d(TAG, "Couldn't ask to be woken on reconnect", e)
        }
    }

    fun unregister(context: Context) {
        try {
            connectivity(context).unregisterNetworkCallback(pendingIntent(context))
        } catch (e: IllegalArgumentException) {
            // Nothing was registered.
        }
    }

    private fun connectivity(context: Context) =
        context.getSystemService(ConnectivityManager::class.java)

    private fun pendingIntent(context: Context): PendingIntent {
        // Android adds the network to the intent, so it must stay mutable. It's explicit, so
        // only ByteWatch's own receiver can get it.
        val mutable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        return PendingIntent.getBroadcast(
            context, 0,
            Intent(context, NetworkWakeReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or mutable
        )
    }
}

/** Restarts live speed when the internet comes back and ByteWatch isn't running. */
class NetworkWakeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val running = SpeedMonitorService.isRunning.value
        Log.d("ByteWatch", "Woken: internet is back, live speed running: $running")
        if (running) return
        try {
            SpeedMonitorService.startAutomatically(context)
        } catch (e: IllegalStateException) {
            // On Android 12+ this needs Unrestricted battery usage; otherwise live speed
            // comes back the next time ByteWatch is opened.
            Log.d("ByteWatch", "Android refused to restart live speed in the background", e)
        }
    }
}
