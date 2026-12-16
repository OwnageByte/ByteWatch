package io.github.ownagebyte.bytewatch.usage

import android.content.Context
import androidx.annotation.StringRes
import io.github.ownagebyte.bytewatch.R
import java.util.Locale
import kotlin.math.roundToLong

/** Data size units. Their labels live in strings.xml so they can be translated. */
enum class DataUnit(@param:StringRes val label: Int) {
    B(R.string.data_unit_b),
    KB(R.string.data_unit_kb),
    MB(R.string.data_unit_mb),
    GB(R.string.data_unit_gb),
    TB(R.string.data_unit_tb),
}

/** An amount of data split into a short number and its unit, e.g. "1.2" and [DataUnit.GB]. */
data class FormattedSize(val value: String, val unit: DataUnit) {
    fun label(context: Context): String =
        context.getString(R.string.data_value_with_unit, value, context.getString(unit.label))
}

object DataSizeFormatter {
    private val units = DataUnit.entries

    /**
     * Formats [bytes] with 1024-based units, matching the live speed units.
     * Bytes are whole numbers; larger units always get one decimal, e.g. "461.5 MB".
     */
    fun format(bytes: Long, locale: Locale = Locale.getDefault()): FormattedSize {
        var value = bytes.coerceAtLeast(0).toDouble()
        var unitIndex = 0
        while (unitIndex < units.lastIndex && value.roundToLong() >= 1000) {
            value /= 1024
            unitIndex++
        }
        val text = if (unitIndex > 0) {
            String.format(locale, "%.1f", value)
        } else {
            value.roundToLong().toString()
        }
        return FormattedSize(text, units[unitIndex])
    }
}
