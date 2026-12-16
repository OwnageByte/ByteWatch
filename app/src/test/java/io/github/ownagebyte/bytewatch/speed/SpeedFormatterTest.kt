package io.github.ownagebyte.bytewatch.speed

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class SpeedFormatterTest {

    private fun format(bytes: Long) =
        SpeedFormatter.format(bytes, Locale.US).let { "${it.value} ${it.unit.name}" }

    @Test
    fun zeroAndNegativeShowZeroKilobytes() {
        assertEquals("0 KB", format(0))
        assertEquals("0 KB", format(-5))
    }

    @Test
    fun kilobytesAreWholeNumbers() {
        assertEquals("1 KB", format(512))
        assertEquals("1 KB", format(1000))
        assertEquals("0 KB", format(400))
    }

    @Test
    fun switchesUnitBeforeFourDigits() {
        assertEquals("2 KB", format(1536))
        assertEquals("10 KB", format(10 * 1024))
        assertEquals("999 KB", format(999 * 1024))
        assertEquals("1.0 MB", format(1023 * 1024 + 900))
    }

    @Test
    fun largerUnits() {
        assertEquals("5.0 MB", format(5L * 1024 * 1024))
        assertEquals("250 MB", format(250L * 1024 * 1024))
        assertEquals("2.0 GB", format(2L * 1024 * 1024 * 1024))
    }
}
