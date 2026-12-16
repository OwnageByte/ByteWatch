package io.github.ownagebyte.bytewatch.usage

import android.content.Context
import androidx.annotation.StringRes
import io.github.ownagebyte.bytewatch.R
import java.util.Locale
import kotlin.math.roundToLong

/**
 * Data size units and how many decimals each is shown with. Labels live in strings.xml
 * so they can be translated.
 */
enum class DataUnit(@param:StringRes val label: Int, val decimals: Int) {
    B(R.string.data_unit_b, 0),
    KB(R.string.data_unit_kb, 1),
    MB(R.string.data_unit_mb, 1),
    GB(R.string.data_unit_gb, 2),
    TB(R.string.data_unit_tb, 2),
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
     * Bytes are whole numbers, KB and MB get one decimal and GB and TB two,
     * e.g. "461.5 MB" and "3.07 GB".
     */
    fun format(bytes: Long, locale: Locale = Locale.getDefault()): FormattedSize {
        var value = bytes.coerceAtLeast(0).toDouble()
        var unitIndex = 0
        while (unitIndex < units.lastIndex && value.roundToLong() >= 1000) {
            value /= 1024
            unitIndex++
        }
        val unit = units[unitIndex]
        val text = if (unit.decimals > 0) {
            String.format(locale, "%.${unit.decimals}f", value)
        } else {
            value.roundToLong().toString()
        }
        return FormattedSize(text, unit)
    }
}
