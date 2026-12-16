package io.github.ownagebyte.bytewatch.usage

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class DataSizeFormatterTest {

    private fun format(bytes: Long) =
        DataSizeFormatter.format(bytes, Locale.US).let { "${it.value} ${it.unit.name}" }

    @Test
    fun bytesAreWholeNumbers() {
        assertEquals("0 B", format(0))
        assertEquals("0 B", format(-1))
        assertEquals("999 B", format(999))
    }

    @Test
    fun kilobytesAndMegabytesHaveOneDecimal() {
        assertEquals("1.0 KB", format(1000))
        assertEquals("1.5 KB", format(1536))
        assertEquals("12.3 MB", format((12.3 * 1024 * 1024).toLong()))
        assertEquals("350.0 MB", format(350L * 1024 * 1024))
        assertEquals("461.5 MB", format(483_899_451))
    }

    @Test
    fun gigabytesAndTerabytesHaveTwoDecimals() {
        assertEquals("3.07 GB", format((3.07 * 1024 * 1024 * 1024).toLong()))
        assertEquals("31.10 GB", format((31.1 * 1024 * 1024 * 1024).toLong()))
        assertEquals("2.00 TB", format(2L * 1024 * 1024 * 1024 * 1024))
    }

    @Test
    fun switchesUnitBeforeFourDigits() {
        assertEquals("1.0 MB", format(1000L * 1024))
        assertEquals("0.98 GB", format(1000L * 1024 * 1024))
    }
}
