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
import android.net.TrafficStats
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import io.github.ownagebyte.bytewatch.MainActivity
import io.github.ownagebyte.bytewatch.R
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
 */
class SpeedMonitorService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var notificationManager: NotificationManager

    private var lastRxBytes = 0L
    private var lastTxBytes = 0L
    private var lastSampleTime = 0L
    private var sampling = false
    private var receiverRegistered = false
    /** What the notification shows now, to skip updates that would change nothing. */
    private var lastShown: Any? = null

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
                Intent.ACTION_SCREEN_ON -> startSampling()
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(NotificationManager::class.java)
        usageRepository = UsageRepository(this)
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(0, 0), type)
        } catch (e: Exception) {
            // The system can refuse to start a foreground service from the background
            // (for example when it restarts this service on Android 12+).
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
        if (getSystemService(PowerManager::class.java).isInteractive) {
            startSampling()
        }
        _isRunning.value = true
        return START_STICKY
    }

    override fun onDestroy() {
        stopSampling()
        if (receiverRegistered) {
            unregisterReceiver(screenReceiver)
            receiverRegistered = false
        }
        usageExecutor.shutdownNow()
        _isRunning.value = false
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

        val shown = Triple(SpeedFormatter.format(downPerSecond), SpeedFormatter.format(upPerSecond), usageText)
        if (shown == lastShown) return
        notificationManager.notify(NOTIFICATION_ID, buildNotification(downPerSecond, upPerSecond))
    }

    private fun buildNotification(downPerSecond: Long, upPerSecond: Long): Notification {
        val down = SpeedFormatter.format(downPerSecond)
        val up = SpeedFormatter.format(upPerSecond)
        lastShown = Triple(down, up, usageText)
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
        // A channel's importance can't change after it's created, so the old
        // low-importance channel was replaced by a new one.
        notificationManager.deleteNotificationChannel(OLD_CHANNEL_ID)
    }


    companion object {
        private const val CHANNEL_ID = "live_speed_status"
        private const val OLD_CHANNEL_ID = "live_speed"
        private const val NOTIFICATION_ID = 1
        private const val SAMPLE_INTERVAL_MS = 1000L
        private const val USAGE_REFRESH_INTERVAL_MS = 60_000L

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        /** Starts live speed because the user tapped Start. */
        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context, Intent(context, SpeedMonitorService::class.java)
            )
        }

        /**
         * Starts live speed on its own (app open, reboot, app update), even if the user
         * stopped it earlier. Skipped only when notifications are blocked, because the
         * speed could not be seen. Returns true if it was started.
         */
        fun startAutomatically(context: Context): Boolean {
            if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
            ContextCompat.startForegroundService(
                context, Intent(context, SpeedMonitorService::class.java)
            )
            return true
        }

        /** Stops live speed until the app is opened again, the phone restarts or the app updates. */
        fun stop(context: Context) {
            context.stopService(Intent(context, SpeedMonitorService::class.java))
        }
    }
}
