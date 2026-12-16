package io.github.ownagebyte.bytewatch.usage

import java.time.LocalDate

enum class PeriodType { DAY, MONTH, YEAR }

/**
 * A day, month or year to show usage for. [anchor] is any date inside it; it is kept
 * when switching between day, month and year so the user stays around the same time.
 */
data class UsagePeriod(val type: PeriodType, val anchor: LocalDate) {

    /** First day of the period. */
    val start: LocalDate
        get() = when (type) {
            PeriodType.DAY -> anchor
            PeriodType.MONTH -> anchor.withDayOfMonth(1)
            PeriodType.YEAR -> anchor.withDayOfYear(1)
        }

    /** First day after the period. */
    val endExclusive: LocalDate
        get() = when (type) {
            PeriodType.DAY -> start.plusDays(1)
            PeriodType.MONTH -> start.plusMonths(1)
            PeriodType.YEAR -> start.plusYears(1)
        }

    fun contains(date: LocalDate): Boolean = !date.isBefore(start) && date.isBefore(endExclusive)

    fun withType(type: PeriodType): UsagePeriod = copy(type = type)

    fun previous(): UsagePeriod = copy(anchor = shift(-1))

    /** The next period, never anchored after [today]. */
    fun next(today: LocalDate): UsagePeriod = copy(anchor = minOf(shift(1), today))

    /** There is no next period once it would start in the future. */
    fun hasNext(today: LocalDate): Boolean = !copy(anchor = shift(1)).start.isAfter(today)

    /** There is no previous period once it would end before Android's oldest data. */
    fun hasPrevious(earliestData: LocalDate?): Boolean =
        earliestData == null || previous().endExclusive.isAfter(earliestData)

    private fun shift(amount: Long): LocalDate = when (type) {
        PeriodType.DAY -> anchor.plusDays(amount)
        PeriodType.MONTH -> anchor.plusMonths(amount)
        PeriodType.YEAR -> anchor.plusYears(amount)
    }
}
