package io.github.ownagebyte.bytewatch.speed

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import io.github.ownagebyte.bytewatch.MainActivity
import io.github.ownagebyte.bytewatch.R
import io.github.ownagebyte.bytewatch.ui.theme.ThemePreference
import io.github.ownagebyte.bytewatch.usage.DataSizeFormatter
import io.github.ownagebyte.bytewatch.usage.DeviceTotals
import io.github.ownagebyte.bytewatch.usage.UsageAccess
import io.github.ownagebyte.bytewatch.usage.UsageRepository
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Foreground service that samples the device's total traffic once a second and
 * shows the speed in a silent notification, with the speed drawn as the status bar icon.
 * Sampling pauses while the screen is off to save battery.
 *
 * While the phone is offline the notification is swapped for one in the "Offline status" channel.
 * The service never leaves the foreground, so Android always lets the speed come back on
 * reconnect; turning that channel off hides the notification completely while offline.
 */
class SpeedMonitorService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var notificationManager: NotificationManager

    private var lastRxBytes = 0L
    private var lastTxBytes = 0L
    private var lastSampleTime = 0L
    private var sampling = false
    private var receiverRegistered = false
    /** True while the notification is shown; false while hidden because the phone is offline. */
    private var showing = false
    private lateinit var connectivity: ConnectivityManager

    /**
     * Whether the phone's default network reaches the internet, as the callback below last
     * reported it. Asking Android at the moment a network drops can still return the old
     * network, so the callback's own report is what counts.
     */
    private var online = false
    private var defaultNetwork: Network? = null

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            defaultNetwork = network
            setOnline(
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            )
        }

        override fun onLost(network: Network) {
            // When switching networks, the old one can be reported lost after the new one.
            if (network != defaultNetwork) return
            defaultNetwork = null
            setOnline(false)
        }
    }

    /** Hides the speed if the phone is still offline after a short wait. */
    private val offlineCheck = Runnable {
        if (showing && !online) hideSpeed()
    }
    /** What the notification shows now, to skip updates that would change nothing. */
    private var lastShown: Shown? = null

    private data class Shown(val down: FormattedSpeed, val up: FormattedSpeed, val usage: String?, val color: Int)

    /** Today's "Mobile … Wi-Fi …" line, or null without usage access. */
    private var usageText: String? = null
    private val usageExecutor = Executors.newSingleThreadExecutor()
    private lateinit var usageRepository: UsageRepository

    private val usageRefresher = object : Runnable {
        override fun run() {
            refreshUsage()
            handler.postDelayed(this, USAGE_REFRESH_INTERVAL_MS)
        }
    }

    private val ticker = object : Runnable {
        override fun run() {
            sample()
            handler.postDelayed(this, SAMPLE_INTERVAL_MS)
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> stopSampling()
                Intent.ACTION_SCREEN_ON -> if (showing) startSampling()
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(NotificationManager::class.java)
        usageRepository = UsageRepository(this)
        // After a restart the service can run without the app ever being opened.
        ThemePreference.load(this)
        connectivity = getSystemService(ConnectivityManager::class.java)
        // The callback reports the current network right away, if there is one.
        online = Connectivity.isOnline(this)
        createChannel()
        // Callbacks arrive on the main thread, like everything else in this service.
        connectivity.registerDefaultNetworkCallback(networkCallback, handler)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            if (online) {
                foregroundId = SPEED_NOTIFICATION_ID
                ServiceCompat.startForeground(this, SPEED_NOTIFICATION_ID, buildNotification(0, 0), serviceType)
            } else {
                foregroundId = OFFLINE_NOTIFICATION_ID
                ServiceCompat.startForeground(this, OFFLINE_NOTIFICATION_ID, buildOfflineNotification(), serviceType)
            }
        } catch (e: Exception) {
            // The system can refuse to start a foreground service from the background
            // (for example when it restarts this service on Android 12+).
            Log.d(TAG, "Android refused to start live speed", e)
            stopSelf()
            return START_NOT_STICKY
        }

        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
            }
            ContextCompat.registerReceiver(
                this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED
            )
            receiverRegistered = true
        }
        _isRunning.value = true
        if (online) showSpeed() else hideSpeed()
        return START_STICKY
    }

    private val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
    } else {
        0
    }

    /** Which notification the service is currently shown with. */
    private var foregroundId = SPEED_NOTIFICATION_ID

    /**
     * Makes [notification] the service's notification. Speed and offline use different ids:
     * switching ids makes Android remove the previous one, even when the new one goes to a
     * channel the user turned off. Updating in place would be dropped and leave the old one.
     */
    private fun showAsForeground(id: Int, notification: Notification) {
        try {
            ServiceCompat.startForeground(this, id, notification, serviceType)
            foregroundId = id
        } catch (e: Exception) {
            // Not expected while the service is already in the foreground; update in place.
            Log.d(TAG, "Couldn't switch the notification", e)
            notificationManager.notify(foregroundId, notification)
        }
    }

    /** Shows the speed in the notification and starts measuring. */
    private fun showSpeed() {
        Log.d(TAG, "Online, showing the speed")
        showing = true
        _isOffline.value = false
        // Back online while still running, so there's nothing to wake for.
        NetworkWake.unregister(this)
        showAsForeground(SPEED_NOTIFICATION_ID, buildNotification(0, 0))
        if (getSystemService(PowerManager::class.java).isInteractive) startSampling()
    }

    /**
     * Stops measuring while there is no internet and moves the notification to the
     * "Offline status" channel, which hides it if the user turned that channel off.
     */
    private fun hideSpeed() {
        Log.d(TAG, "Offline, hiding the speed")
        showing = false
        _isOffline.value = true
        // If Android stops ByteWatch while offline, this wakes it when the internet returns.
        NetworkWake.register(this)
        stopSampling()
        showAsForeground(OFFLINE_NOTIFICATION_ID, buildOfflineNotification())
        lastShown = null
    }

    private fun setOnline(value: Boolean) {
        if (value != online) Log.d(TAG, if (value) "Internet connected" else "Internet lost")
        online = value
        checkConnection()
    }

    /**
     * Shows the speed as soon as the internet is back. Going offline waits half a second
     * first, so a blip doesn't make it flicker.
     */
    private fun checkConnection() {
        handler.removeCallbacks(offlineCheck)
        if (online) {
            if (!showing) showSpeed()
        } else if (showing) {
            handler.postDelayed(offlineCheck, OFFLINE_DELAY_MS)
        }
    }

    override fun onDestroy() {
        stopSampling()
        handler.removeCallbacks(offlineCheck)
        connectivity.unregisterNetworkCallback(networkCallback)
        if (receiverRegistered) {
            unregisterReceiver(screenReceiver)
            receiverRegistered = false
        }
        usageExecutor.shutdownNow()
        _isRunning.value = false
        _isOffline.value = false
        super.onDestroy()
    }

    private fun startSampling() {
        if (sampling) return
        sampling = true
        lastRxBytes = TrafficStats.getTotalRxBytes()
        lastTxBytes = TrafficStats.getTotalTxBytes()
        lastSampleTime = SystemClock.elapsedRealtime()
        handler.postDelayed(ticker, SAMPLE_INTERVAL_MS)
        handler.post(usageRefresher)
    }

    private fun stopSampling() {
        sampling = false
        handler.removeCallbacks(ticker)
        handler.removeCallbacks(usageRefresher)
    }

    /**
     * Reads today's mobile and Wi-Fi totals off the main thread. Without usage access
     * the line falls back to "Tap to open ByteWatch". The next speed tick shows it.
     */
    private fun refreshUsage() {
        usageExecutor.execute {
            val text = try {
                if (UsageAccess.isGranted(this)) usageLine(usageRepository.todayDeviceTotals()) else null
            } catch (e: Exception) {
                null
            }
            handler.post { usageText = text }
        }
    }

    private fun usageLine(totals: DeviceTotals): String? {
        if (totals.mobileBytes == null && totals.wifiBytes == null) return null
        return getString(
            R.string.speed_notification_usage,
            DataSizeFormatter.format(totals.mobileBytes ?: 0).label(this),
            DataSizeFormatter.format(totals.wifiBytes ?: 0).label(this)
        )
    }

    private fun sample() {
        val rx = TrafficStats.getTotalRxBytes()
        val tx = TrafficStats.getTotalTxBytes()
        val now = SystemClock.elapsedRealtime()
        if (rx == TrafficStats.UNSUPPORTED.toLong() || tx == TrafficStats.UNSUPPORTED.toLong()) return

        val elapsedMs = now - lastSampleTime
        if (elapsedMs <= 0) return
        // Counters can go backwards when a network interface resets, so clamp at zero.
        val downPerSecond = (rx - lastRxBytes).coerceAtLeast(0) * 1000 / elapsedMs
        val upPerSecond = (tx - lastTxBytes).coerceAtLeast(0) * 1000 / elapsedMs
        lastRxBytes = rx
        lastTxBytes = tx
        lastSampleTime = now

        val shown = Shown(
            SpeedFormatter.format(downPerSecond), SpeedFormatter.format(upPerSecond), usageText, notificationColor()
        )
        if (shown == lastShown || !showing) return
        notificationManager.notify(foregroundId, buildNotification(downPerSecond, upPerSecond))
    }

    private fun buildNotification(downPerSecond: Long, upPerSecond: Long): Notification {
        val down = SpeedFormatter.format(downPerSecond)
        val up = SpeedFormatter.format(upPerSecond)
        val color = notificationColor()
        lastShown = Shown(down, up, usageText, color)
        val total = SpeedFormatter.format(downPerSecond + upPerSecond)

        val openApp = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(IconCompat.createWithBitmap(SpeedIconRenderer.render(total.value, total.unitLabel(this))))
            .setContentTitle(getString(R.string.speed_notification_title, down.label(this), up.label(this)))
            .setContentText(usageText ?: getString(R.string.speed_notification_text))
            // Android keeps a running service's colored notification above the normal ones.
            .setColorized(true)
            .setColor(color)
            .setContentIntent(openApp)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    /** The chosen theme's muted color; light or dark like the phone's notification panel. */
    private fun notificationColor(): Int {
        val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val palette = ThemePreference.theme.value.palette
        val scheme = if (night == Configuration.UI_MODE_NIGHT_YES) palette.dark else palette.light
        return scheme.primaryContainer.toArgb()
    }

    /** Shown instead of the speed while offline, unless the user turned its channel off. */
    private fun buildOfflineNotification(): Notification {
        val openApp = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val icon = SpeedIconRenderer.render(getString(R.string.offline_icon_value), getString(SpeedUnit.KB.label))
        return NotificationCompat.Builder(this, OFFLINE_CHANNEL_ID)
            .setSmallIcon(IconCompat.createWithBitmap(icon))
            .setContentTitle(getString(R.string.offline_notification_title))
            .setContentText(getString(R.string.offline_notification_text))
            .setContentIntent(openApp)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.speed_channel_name),
            // Default importance keeps it with other notifications instead of in the
            // "Silent" group at the bottom; sound and vibration are turned off below.
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = getString(R.string.speed_channel_description)
            setSound(null, null)
            enableVibration(false)
            enableLights(false)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_SECRET
        }
        notificationManager.createNotificationChannel(channel)
        // Apps can't create a channel that starts switched off, so the user turns this one
        // off to hide the notification completely while offline.
        val offlineChannel = NotificationChannel(
            OFFLINE_CHANNEL_ID,
            getString(R.string.offline_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.offline_channel_description)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_SECRET
        }
        notificationManager.createNotificationChannel(offlineChannel)
        OLD_CHANNEL_IDS.forEach(notificationManager::deleteNotificationChannel)
    }


    companion object {
        private const val TAG = "ByteWatch"
        private const val CHANNEL_ID = "live_speed_status"
        // Channels earlier builds created and that are no longer used.
        private val OLD_CHANNEL_IDS = listOf("live_speed", "background_service")
        const val OFFLINE_CHANNEL_ID = "offline_status"
        private const val SPEED_NOTIFICATION_ID = 1
        private const val OFFLINE_NOTIFICATION_ID = 2
        private const val SAMPLE_INTERVAL_MS = 1000L
        private const val USAGE_REFRESH_INTERVAL_MS = 60_000L
        private const val OFFLINE_DELAY_MS = 500L

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        private val _isOffline = MutableStateFlow(false)
        /** True while live speed is on but its notification is hidden because the phone is offline. */
        val isOffline: StateFlow<Boolean> = _isOffline.asStateFlow()

        /** Starts live speed because the user tapped Start. */
        fun start(context: Context) = launch(context)

        /**
         * Starts live speed on its own (app open, reboot, app update), even if the user
         * stopped it earlier. Skipped only when notifications are blocked, because the
         * speed could not be seen. Returns true if it was started.
         */
        fun startAutomatically(context: Context): Boolean {
            if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
            launch(context)
            return true
        }

        private fun launch(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, SpeedMonitorService::class.java))
        }

        /** Stops live speed until the app is opened again, the phone restarts or the app updates. */
        fun stop(context: Context) {
            // Otherwise the next reconnect would start it again.
            NetworkWake.unregister(context)
            context.stopService(Intent(context, SpeedMonitorService::class.java))
        }
    }
}
