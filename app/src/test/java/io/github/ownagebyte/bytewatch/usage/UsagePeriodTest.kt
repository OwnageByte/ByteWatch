package io.github.ownagebyte.bytewatch.usage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class UsagePeriodTest {

    private val today = LocalDate.of(2026, 12, 16)

    @Test
    fun rangesCoverTheWholePeriod() {
        val day = UsagePeriod(PeriodType.DAY, today)
        assertEquals(today, day.start)
        assertEquals(today.plusDays(1), day.endExclusive)

        val month = UsagePeriod(PeriodType.MONTH, today)
        assertEquals(LocalDate.of(2026, 12, 1), month.start)
        assertEquals(LocalDate.of(2027, 1, 1), month.endExclusive)

        val year = UsagePeriod(PeriodType.YEAR, today)
        assertEquals(LocalDate.of(2026, 1, 1), year.start)
        assertEquals(LocalDate.of(2027, 1, 1), year.endExclusive)
    }

    @Test
    fun cannotGoPastToday() {
        assertFalse(UsagePeriod(PeriodType.DAY, today).hasNext(today))
        assertFalse(UsagePeriod(PeriodType.MONTH, today).hasNext(today))
        assertTrue(UsagePeriod(PeriodType.DAY, today.minusDays(1)).hasNext(today))
    }

    @Test
    fun nextMonthIsClampedToToday() {
        val november = UsagePeriod(PeriodType.MONTH, LocalDate.of(2026, 11, 30))
        val next = november.next(today)
        assertEquals(LocalDate.of(2026, 12, 1), next.start)
        assertEquals(today, next.anchor)
        // Switching to day view after that never shows a future day.
        assertEquals(today, next.withType(PeriodType.DAY).start)
    }

    @Test
    fun previousStopsAtOldestData() {
        val earliest = LocalDate.of(2026, 9, 17)
        assertTrue(UsagePeriod(PeriodType.MONTH, LocalDate.of(2026, 10, 5)).hasPrevious(earliest))
        assertFalse(UsagePeriod(PeriodType.MONTH, LocalDate.of(2026, 9, 20)).hasPrevious(earliest))
        assertFalse(UsagePeriod(PeriodType.DAY, earliest).hasPrevious(earliest))
        assertTrue(UsagePeriod(PeriodType.DAY, earliest).hasPrevious(null))
    }

    @Test
    fun monthStepsKeepWorkingAcrossShortMonths() {
        val march31 = UsagePeriod(PeriodType.MONTH, LocalDate.of(2026, 3, 31))
        assertEquals(LocalDate.of(2026, 2, 1), march31.previous().start)
        assertEquals(LocalDate.of(2026, 1, 1), march31.previous().previous().start)
    }
}
