package io.github.ownagebyte.bytewatch

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.ownagebyte.bytewatch.ui.speed.SpeedMonitorSection
import io.github.ownagebyte.bytewatch.ui.theme.ByteWatchTheme
import io.github.ownagebyte.bytewatch.ui.usage.UsageSection
import io.github.ownagebyte.bytewatch.usage.UsageAccess
import io.github.ownagebyte.bytewatch.usage.UsageViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ByteWatchTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MainScreen(contentPadding = innerPadding)
                }
            }
        }
    }
}

@Composable
fun MainScreen(
    contentPadding: PaddingValues,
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
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium
        )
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
