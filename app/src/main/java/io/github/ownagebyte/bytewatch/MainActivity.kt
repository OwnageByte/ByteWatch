package io.github.ownagebyte.bytewatch

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import io.github.ownagebyte.bytewatch.speed.SpeedMonitorService
import io.github.ownagebyte.bytewatch.ui.theme.ByteWatchTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ByteWatchTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    SpeedMonitorScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
fun SpeedMonitorScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val running by SpeedMonitorService.isRunning.collectAsState()
    var notificationsBlocked by rememberSaveable { mutableStateOf(false) }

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

    SpeedMonitorContent(
        running = running,
        notificationsBlocked = notificationsBlocked,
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
        modifier = modifier
    )
}

@Composable
fun SpeedMonitorContent(
    running: Boolean,
    notificationsBlocked: Boolean,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.speed_monitor_title),
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = stringResource(
                if (running) R.string.speed_monitor_running else R.string.speed_monitor_stopped
            ),
            style = MaterialTheme.typography.bodyLarge
        )
        if (running) {
            OutlinedButton(onClick = onStop) { Text(stringResource(R.string.speed_monitor_stop)) }
        } else {
            Button(onClick = onStart) { Text(stringResource(R.string.speed_monitor_start)) }
        }
        if (notificationsBlocked && !running) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(stringResource(R.string.notifications_off_message))
                    OutlinedButton(onClick = onOpenSettings) {
                        Text(stringResource(R.string.notifications_open_settings))
                    }
                }
            }
        }
    }
}

private fun notificationsEnabled(context: Context): Boolean =
    NotificationManagerCompat.from(context).areNotificationsEnabled()

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}

@Preview(showBackground = true)
@Composable
fun SpeedMonitorPreview() {
    ByteWatchTheme {
        SpeedMonitorContent(
            running = false,
            notificationsBlocked = true,
            onStart = {},
            onStop = {},
            onOpenSettings = {}
        )
    }
}
