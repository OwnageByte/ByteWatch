package io.github.ownagebyte.bytewatch.speed

import android.content.Context
import androidx.annotation.StringRes
import io.github.ownagebyte.bytewatch.R
import java.util.Locale
import kotlin.math.roundToLong

/** Speed units. Their labels live in strings.xml so they can be translated. */
enum class SpeedUnit(@param:StringRes val label: Int) {
    KB(R.string.speed_unit_kb),
    MB(R.string.speed_unit_mb),
    GB(R.string.speed_unit_gb),
}

/** A speed split into a short number and its unit, e.g. "1.5" and [SpeedUnit.MB]. */
data class FormattedSpeed(val value: String, val unit: SpeedUnit) {
    fun unitLabel(context: Context): String = context.getString(unit.label)

    /** The full text, e.g. "1.5 MB/s", using the speed_value_with_unit pattern. */
    fun label(context: Context): String =
        context.getString(R.string.speed_value_with_unit, value, unitLabel(context))
}

object SpeedFormatter {
    // KB/s is the smallest unit: speeds under 1 KB/s round to 0 or 1 KB/s.
    private val units = SpeedUnit.entries

    /**
     * Formats [bytesPerSecond] so the number never has more than three digits,
     * which keeps it readable in the small status bar icon.
     */
    fun format(bytesPerSecond: Long, locale: Locale = Locale.getDefault()): FormattedSpeed {
        if (bytesPerSecond <= 0) return FormattedSpeed("0", units.first())

        var value = bytesPerSecond / 1024.0
        var unitIndex = 0
        while (unitIndex < units.lastIndex && value.roundToLong() >= 1000) {
            value /= 1024
            unitIndex++
        }
        // KB/s is always a whole number; MB/s and GB/s get one decimal below 10.
        val text = if (unitIndex > 0 && value < 9.95) {
            String.format(locale, "%.1f", value)
        } else {
            value.roundToLong().toString()
        }
        return FormattedSpeed(text, units[unitIndex])
    }
}
