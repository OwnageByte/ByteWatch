package io.github.ownagebyte.bytewatch.ui.speed

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ownagebyte.bytewatch.R
import io.github.ownagebyte.bytewatch.speed.SpeedMonitorService
import io.github.ownagebyte.bytewatch.ui.theme.ByteWatchTheme

/** Live speed on/off card. Starts live speed automatically when the app opens. */
@Composable
fun SpeedMonitorSection(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val running by SpeedMonitorService.isRunning.collectAsStateWithLifecycle()
    val offline by SpeedMonitorService.isOffline.collectAsStateWithLifecycle()
    var notificationsBlocked by rememberSaveable { mutableStateOf(false) }
    var offlineChannelOn by rememberSaveable { mutableStateOf(true) }

    // The user can allow or block notifications in Settings while ByteWatch is in the
    // background, so check again every time the screen comes back. If they were just
    // allowed, start live speed right away. If they were blocked, stop it: the speed
    // can't be seen without the notification, and the card should offer Start again.
    LifecycleResumeEffect(Unit) {
        val enabled = notificationsEnabled(context)
        val running = SpeedMonitorService.isRunning.value
        if (enabled && notificationsBlocked && !running) {
            SpeedMonitorService.startAutomatically(context)
        } else if (!enabled && running) {
            SpeedMonitorService.stop(context)
        }
        notificationsBlocked = !enabled
        offlineChannelOn = offlineChannelOn(context)
        onPauseOrDispose { }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsBlocked = !granted
        if (granted) SpeedMonitorService.start(context)
    }

    // Live speed always starts when the app opens, even if the user stopped it earlier.
    var autoStartTried by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (autoStartTried) return@LaunchedEffect
        autoStartTried = true
        if (running) return@LaunchedEffect
        if (SpeedMonitorService.startAutomatically(context)) return@LaunchedEffect
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            notificationsBlocked = true
        }
    }

    SpeedMonitorCard(
        running = running,
        offline = offline,
        offlineHidden = !offlineChannelOn,
        notificationsBlocked = notificationsBlocked,
        showOfflineHint = running && offlineChannelOn && !notificationsBlocked,
        onStart = {
            when {
                notificationsEnabled(context) -> {
                    notificationsBlocked = false
                    SpeedMonitorService.start(context)
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                else -> notificationsBlocked = true
            }
        },
        onStop = { SpeedMonitorService.stop(context) },
        onOpenSettings = { openNotificationSettings(context) },
        onOpenOfflineSettings = { openOfflineChannelSettings(context) },
        modifier = modifier
    )
}

@Composable
fun SpeedMonitorCard(
    running: Boolean,
    offline: Boolean,
    offlineHidden: Boolean,
    notificationsBlocked: Boolean,
    showOfflineHint: Boolean,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenOfflineSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.speed_monitor_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(
                            when {
                                !running -> R.string.speed_monitor_stopped
                                offline && offlineHidden -> R.string.speed_monitor_offline_hidden
                                offline -> R.string.speed_monitor_offline
                                else -> R.string.speed_monitor_running
                            }
                        ),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (running) {
                    OutlinedButton(onClick = onStop, border = tealBorder()) {
                        Text(stringResource(R.string.speed_monitor_stop))
                    }
                } else {
                    Button(onClick = onStart) {
                        Text(stringResource(R.string.speed_monitor_start))
                    }
                }
            }
            if (notificationsBlocked) {
                Text(stringResource(R.string.notifications_off_message))
                OutlinedButton(onClick = onOpenSettings, border = tealBorder()) {
                    Text(stringResource(R.string.notifications_open_settings))
                }
            }
            if (showOfflineHint) {
                Text(
                    text = stringResource(R.string.offline_hint_message),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(onClick = onOpenOfflineSettings, border = tealBorder()) {
                    Text(stringResource(R.string.offline_hint_button))
                }
            }
        }
    }
}

private fun notificationsEnabled(context: Context): Boolean =
    NotificationManagerCompat.from(context).areNotificationsEnabled()

/** False once the user turned off the "Offline status" channel, which hides the notification offline. */
private fun offlineChannelOn(context: Context): Boolean {
    val channel = NotificationManagerCompat.from(context)
        .getNotificationChannel(SpeedMonitorService.OFFLINE_CHANNEL_ID) ?: return true
    return channel.importance != NotificationManager.IMPORTANCE_NONE
}

/** Opens the "Offline status" channel's own settings page, where it can be turned off. */
private fun openOfflineChannelSettings(context: Context) {
    val intent = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .putExtra(Settings.EXTRA_CHANNEL_ID, SpeedMonitorService.OFFLINE_CHANNEL_ID)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}

@Preview(showBackground = true)
@Composable
private fun SpeedMonitorCardPreview() {
    ByteWatchTheme {
        SpeedMonitorCard(
            running = true,
            offline = true,
            offlineHidden = false,
            notificationsBlocked = false,
            showOfflineHint = true,
            onStart = {},
            onStop = {},
            onOpenSettings = {},
            onOpenOfflineSettings = {}
        )
    }
}

/** Outlined buttons get a border in the main color instead of grey, so they read as ByteWatch's. */
@Composable
private fun tealBorder() = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
