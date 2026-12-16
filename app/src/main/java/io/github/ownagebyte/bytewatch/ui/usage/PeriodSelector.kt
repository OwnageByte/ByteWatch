package io.github.ownagebyte.bytewatch.ui.usage

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.ownagebyte.bytewatch.R
import io.github.ownagebyte.bytewatch.ui.theme.ByteWatchTheme
import io.github.ownagebyte.bytewatch.usage.PeriodType
import io.github.ownagebyte.bytewatch.usage.UsagePeriod
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val periodTypes = listOf(
    PeriodType.DAY to R.string.usage_period_day,
    PeriodType.MONTH to R.string.usage_period_month,
    PeriodType.YEAR to R.string.usage_period_year,
)

/**
 * Day / Month / Year buttons, then the period's name with previous and next arrows,
 * then a note when the period goes back further than Android's history.
 */
@Composable
fun PeriodSelector(
    period: UsagePeriod,
    earliestDataDate: LocalDate?,
    onSelectType: (PeriodType) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = LocalDate.now()
    val locale = LocalConfiguration.current.locales[0]
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            periodTypes.forEachIndexed { index, (type, label) ->
                SegmentedButton(
                    selected = period.type == type,
                    onClick = { onSelectType(type) },
                    shape = SegmentedButtonDefaults.itemShape(index, periodTypes.size),
                    label = { Text(stringResource(label)) }
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrevious, enabled = period.hasPrevious(earliestDataDate)) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_left),
                    contentDescription = stringResource(R.string.usage_previous_period)
                )
            }
            Text(
                text = periodLabel(period, today, locale),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onNext, enabled = period.hasNext(today)) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = stringResource(R.string.usage_next_period)
                )
            }
        }
        if (earliestDataDate != null && period.start.isBefore(earliestDataDate)) {
            Text(
                text = stringResource(
                    R.string.usage_data_since,
                    formatDate(earliestDataDate, "dMMMyyyy", locale)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun periodLabel(period: UsagePeriod, today: LocalDate, locale: Locale): String =
    when (period.type) {
        PeriodType.DAY -> when (period.start) {
            today -> stringResource(R.string.usage_today)
            today.minusDays(1) -> stringResource(R.string.usage_yesterday)
            else -> formatDate(
                period.start,
                if (period.start.year == today.year) "EEEdMMM" else "EEEdMMMyyyy",
                locale
            )
        }
        PeriodType.MONTH -> formatDate(period.start, "MMMMyyyy", locale)
        PeriodType.YEAR -> formatDate(period.start, "yyyy", locale)
    }

/** Formats [date] in the order and words the user's language uses for [skeleton]. */
private fun formatDate(date: LocalDate, skeleton: String, locale: Locale): String =
    DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
        .format(date)

@Preview(showBackground = true)
@Composable
private fun PeriodSelectorPreview() {
    ByteWatchTheme {
        PeriodSelector(
            period = UsagePeriod(PeriodType.MONTH, LocalDate.now()),
            earliestDataDate = LocalDate.now().minusDays(20),
            onSelectType = {},
            onPrevious = {},
            onNext = {}
        )
    }
}
