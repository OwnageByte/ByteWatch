package io.github.ownagebyte.bytewatch.ui.settings

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ownagebyte.bytewatch.R
import io.github.ownagebyte.bytewatch.ui.theme.AppTheme
import io.github.ownagebyte.bytewatch.ui.theme.ByteWatchTheme
import io.github.ownagebyte.bytewatch.ui.theme.DarkMode
import io.github.ownagebyte.bytewatch.ui.theme.ThemePreference
import io.github.ownagebyte.bytewatch.usage.UsageAccess

private const val SOURCE_URL = "https://github.com/OwnageByte/ByteWatch"

/** What the Settings screen shows about Android's settings; re-read whenever it comes back into view. */
private data class SystemState(
    val notificationsOn: Boolean,
    val hidesWhileOffline: Boolean,
    val batteryUnrestricted: Boolean,
    val usageAccess: Boolean,
)

private fun readState(context: Context) = SystemState(
    notificationsOn = SystemSettings.notificationsEnabled(context),
    hidesWhileOffline = SystemSettings.hidesWhileOffline(context),
    batteryUnrestricted = SystemSettings.batteryUnrestricted(context),
    usageAccess = UsageAccess.isGranted(context),
)

@Composable
fun SettingsScreen(onBack: () -> Unit, contentPadding: PaddingValues, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val theme by ThemePreference.theme.collectAsStateWithLifecycle()
    val darkMode by ThemePreference.darkMode.collectAsStateWithLifecycle()
    var state by remember { mutableStateOf(readState(context)) }
    // The user changes these in Android's settings, so check again on coming back.
    LifecycleResumeEffect(Unit) {
        state = readState(context)
        onPauseOrDispose { }
    }

    SettingsContent(
        theme = theme,
        darkMode = darkMode,
        state = state,
        version = appVersion(context),
        onBack = onBack,
        onSelectTheme = { ThemePreference.set(context, it) },
        onSelectDarkMode = { ThemePreference.setDarkMode(context, it) },
        onOpenNotifications = { SystemSettings.openNotificationSettings(context) },
        onOpenOffline = { SystemSettings.openOfflineChannelSettings(context) },
        onOpenBattery = { SystemSettings.openAppInfo(context) },
        onOpenUsageAccess = { UsageAccess.openSettings(context) },
        onOpenSource = { SystemSettings.openWebPage(context, SOURCE_URL) },
        contentPadding = contentPadding,
        modifier = modifier
    )
}

@Composable
private fun SettingsContent(
    theme: AppTheme,
    darkMode: DarkMode,
    state: SystemState,
    version: String,
    onBack: () -> Unit,
    onSelectTheme: (AppTheme) -> Unit,
    onSelectDarkMode: (DarkMode) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenOffline: () -> Unit,
    onOpenBattery: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenSource: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    // Only the settings scroll; the back button and title stay in place.
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding() + 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.settings_back)
                )
            }
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = contentPadding.calculateBottomPadding() + 16.dp
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SettingsGroupTitle(R.string.settings_appearance)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    DarkMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = mode == darkMode,
                            onClick = { onSelectDarkMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index, DarkMode.entries.size),
                            label = { Text(stringResource(mode.label)) }
                        )
                    }
                }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.selectableGroup()) {
                        AppTheme.entries.forEach { option ->
                            ThemeRow(option, selected = option == theme, onSelect = { onSelectTheme(option) })
                        }
                    }
                }
            }

            SettingsGroup(R.string.settings_live_speed) {
                SettingRow(
                    title = R.string.settings_notifications,
                    summary = if (state.notificationsOn) R.string.settings_on else R.string.settings_notifications_off,
                    onClick = onOpenNotifications
                )
                HorizontalDivider()
                SettingRow(
                    title = R.string.settings_hide_offline,
                    summary = if (state.hidesWhileOffline) R.string.settings_hide_offline_on else R.string.settings_hide_offline_off,
                    onClick = onOpenOffline
                )
                HorizontalDivider()
                SettingRow(
                    title = R.string.settings_battery,
                    summary = if (state.batteryUnrestricted) R.string.settings_battery_on else R.string.settings_battery_off,
                    onClick = onOpenBattery
                )
            }

            SettingsGroup(R.string.settings_data_usage) {
                SettingRow(
                    title = R.string.settings_usage_access,
                    summary = if (state.usageAccess) R.string.settings_usage_access_on else R.string.settings_usage_access_off,
                    onClick = onOpenUsageAccess
                )
            }

            SettingsGroup(R.string.settings_about) {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.settings_version)) },
                    supportingContent = { Text(version) },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest)
                )
                HorizontalDivider()
                SettingRow(
                    title = R.string.settings_source,
                    summary = R.string.settings_source_summary,
                    onClick = onOpenSource
                )
            }
        }
    }
}

@Composable
private fun SettingsGroup(title: Int, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SettingsGroupTitle(title)
        Card(modifier = Modifier.fillMaxWidth()) { content() }
    }
}

@Composable
private fun SettingsGroupTitle(title: Int) {
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp)
    )
}

/** A row that opens one of Android's settings pages; [summary] says how it's set now. */
@Composable
private fun SettingRow(title: Int, summary: Int, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(stringResource(title)) },
        supportingContent = { Text(stringResource(summary)) },
        trailingContent = {
            Icon(painter = painterResource(R.drawable.ic_chevron_right), contentDescription = null)
        },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@Composable
private fun ThemeRow(theme: AppTheme, selected: Boolean, onSelect: () -> Unit) {
    // Matches the light or dark version currently on screen.
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val scheme = if (dark) theme.palette.dark else theme.palette.light
    ListItem(
        headlineContent = { Text(stringResource(theme.label)) },
        leadingContent = {
            // The palette's main color on its own selected-item color, as a preview.
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(scheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(scheme.primary)
                )
            }
        },
        trailingContent = { RadioButton(selected = selected, onClick = null) },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.selectable(selected = selected, onClick = onSelect, role = Role.RadioButton)
    )
}

private fun appVersion(context: Context): String =
    context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()

@Preview(showBackground = true)
@Composable
private fun SettingsPreview() {
    ByteWatchTheme {
        SettingsContent(
            theme = AppTheme.TEAL,
            darkMode = DarkMode.SYSTEM,
            state = SystemState(notificationsOn = true, hidesWhileOffline = false, batteryUnrestricted = false, usageAccess = true),
            version = "1.0",
            onBack = {},
            onSelectTheme = {},
            onSelectDarkMode = {},
            onOpenNotifications = {},
            onOpenOffline = {},
            onOpenBattery = {},
            onOpenUsageAccess = {},
            onOpenSource = {},
            contentPadding = PaddingValues()
        )
    }
}
