package io.github.ownagebyte.bytewatch.ui.usage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.ownagebyte.bytewatch.R
import io.github.ownagebyte.bytewatch.ui.theme.ByteWatchTheme
import io.github.ownagebyte.bytewatch.usage.AppUsage
import io.github.ownagebyte.bytewatch.usage.DataSizeFormatter
import io.github.ownagebyte.bytewatch.usage.PeriodType
import io.github.ownagebyte.bytewatch.usage.UsagePeriod
import io.github.ownagebyte.bytewatch.usage.UsageSummary
import io.github.ownagebyte.bytewatch.usage.UsageUiState
import java.time.LocalDate

/**
 * Data usage: onboarding until usage access is granted, then the period filter, totals
 * and per-app rows. Only the app list scrolls; it fills the space left on screen.
 */
@Composable
fun UsageSection(
    state: UsageUiState,
    period: UsagePeriod,
    earliestDataDate: LocalDate?,
    onGrantAccess: () -> Unit,
    onSelectType: (PeriodType) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    listBottomPadding: Dp = 0.dp,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state == UsageUiState.NoAccess) {
            Text(
                text = stringResource(R.string.usage_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 8.dp)
            )
            // The onboarding can be taller than a small screen, so let it scroll if needed.
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                UsageAccessOnboarding(onGrantAccess)
            }
            return@Column
        }
        PeriodSelector(
            period = period,
            earliestDataDate = earliestDataDate,
            onSelectType = onSelectType,
            onPrevious = onPrevious,
            onNext = onNext
        )
        when (state) {
            UsageUiState.Loading ->
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            UsageUiState.Error -> Text(stringResource(R.string.usage_error))
            UsageUiState.NoAccess -> Unit
            is UsageUiState.Loaded -> {
                UsageTotalsCard(state.summary)
                if (state.summary.apps.isEmpty()) {
                    Text(stringResource(R.string.usage_empty))
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentPadding = PaddingValues(bottom = listBottomPadding),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.summary.apps, key = { it.key }) { AppUsageRow(it) }
                    }
                }
            }
        }
    }
}

@Composable
fun UsageAccessOnboarding(onGrantAccess: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.usage_access_title),
                style = MaterialTheme.typography.titleMedium
            )
            Text(stringResource(R.string.usage_access_body))
            Text(
                text = stringResource(R.string.usage_access_steps),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = onGrantAccess) {
                Text(stringResource(R.string.usage_access_grant))
            }
        }
    }
}

@Composable
fun UsageTotalsCard(summary: UsageSummary, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(16.dp)) {
            UsageTotal(R.string.usage_total, summary.totalBytes, Modifier.weight(1f))
            UsageTotal(R.string.usage_wifi, summary.wifiBytes, Modifier.weight(1f))
            UsageTotal(R.string.usage_mobile, summary.mobileBytes, Modifier.weight(1f))
        }
    }
}

@Composable
private fun UsageTotal(label: Int, bytes: Long, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(text = formatBytes(bytes), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
fun AppUsageRow(app: AppUsage, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        AppIcon(packageName = app.packageName, label = app.label)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(
                    R.string.usage_breakdown,
                    formatBytes(app.wifiBytes),
                    formatBytes(app.mobileBytes)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(text = formatBytes(app.totalBytes), style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun formatBytes(bytes: Long): String {
    val size = DataSizeFormatter.format(bytes)
    return stringResource(R.string.data_value_with_unit, size.value, stringResource(size.unit.label))
}

@Preview(showBackground = true)
@Composable
private fun UsageAccessOnboardingPreview() {
    ByteWatchTheme { UsageAccessOnboarding(onGrantAccess = {}) }
}

@Preview(showBackground = true)
@Composable
private fun AppUsageRowPreview() {
    ByteWatchTheme {
        AppUsageRow(AppUsage("pkg:example", "Example app", null, 350_000_000, 42_000_000))
    }
}
