package io.github.ownagebyte.bytewatch

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.ownagebyte.bytewatch.ui.speed.SpeedMonitorSection
import io.github.ownagebyte.bytewatch.ui.settings.SettingsScreen
import io.github.ownagebyte.bytewatch.ui.theme.ByteWatchTheme
import io.github.ownagebyte.bytewatch.ui.theme.DarkMode
import io.github.ownagebyte.bytewatch.ui.theme.ThemePreference
import io.github.ownagebyte.bytewatch.ui.usage.UsageSection
import io.github.ownagebyte.bytewatch.usage.UsageAccess
import io.github.ownagebyte.bytewatch.usage.UsageViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ThemePreference.load(this)
        setContent {
            val theme by ThemePreference.theme.collectAsStateWithLifecycle()
            val darkMode by ThemePreference.darkMode.collectAsStateWithLifecycle()
            val dark = when (darkMode) {
                DarkMode.SYSTEM -> isSystemInDarkTheme()
                DarkMode.LIGHT -> false
                DarkMode.DARK -> true
            }
            // Status and navigation bar icons follow the app's light or dark choice, not the phone's.
            LaunchedEffect(dark) {
                val bars = if (dark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            var showSettings by rememberSaveable { mutableStateOf(false) }
            // Back from Settings returns to the main screen instead of closing the app.
            BackHandler(enabled = showSettings) { showSettings = false }
            ByteWatchTheme(theme = theme, darkTheme = dark) {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    if (showSettings) {
                        SettingsScreen(onBack = { showSettings = false }, contentPadding = innerPadding)
                    } else {
                        MainScreen(contentPadding = innerPadding, onOpenSettings = { showSettings = true })
                    }
                }
            }
        }
    }
}

@Composable
fun MainScreen(
    contentPadding: PaddingValues,
    onOpenSettings: () -> Unit,
    usageViewModel: UsageViewModel = viewModel()
) {
    val context = LocalContext.current
    val usageState by usageViewModel.state.collectAsStateWithLifecycle()
    val period by usageViewModel.period.collectAsStateWithLifecycle()
    val earliestDataDate by usageViewModel.earliestDataDate.collectAsStateWithLifecycle()
    val usageSort by usageViewModel.sort.collectAsStateWithLifecycle()

    // Re-read usage each time the screen is shown, e.g. after granting usage access in Settings.
    LifecycleResumeEffect(Unit) {
        usageViewModel.refresh()
        onPauseOrDispose { }
    }

    // Only the app list scrolls; the title, live speed and totals stay in place.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 16.dp
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onOpenSettings) {
                Icon(
                    painter = painterResource(R.drawable.ic_settings),
                    contentDescription = stringResource(R.string.settings_open)
                )
            }
        }
        SpeedMonitorSection()
        UsageSection(
            state = usageState,
            period = period,
            earliestDataDate = earliestDataDate,
            onGrantAccess = { UsageAccess.openSettings(context) },
            onSelectType = usageViewModel::selectType,
            onPrevious = usageViewModel::showPrevious,
            onNext = usageViewModel::showNext,
            sort = usageSort,
            onSortChange = usageViewModel::selectSort,
            modifier = Modifier.weight(1f),
            listBottomPadding = contentPadding.calculateBottomPadding() + 16.dp
        )
    }
}
