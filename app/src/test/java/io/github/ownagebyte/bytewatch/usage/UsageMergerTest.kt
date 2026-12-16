package io.github.ownagebyte.bytewatch.usage

import org.junit.Assert.assertEquals
import org.junit.Test

class UsageMergerTest {

    private val identities = mapOf(
        0 to AppIdentity("system", "Android system", "android"),
        1000 to AppIdentity("system", "Android system", "android"),
        10100 to AppIdentity("pkg:a", "App A", "a"),
        10200 to AppIdentity("pkg:b", "App B", "b"),
    )

    private fun merge(vararg usage: UidUsage) =
        UsageMerger.merge(usage.toList()) { identities.getValue(it) }

    @Test
    fun idsWithSameIdentityAreAddedTogether() {
        val summary = merge(UidUsage(0, 10, 1), UidUsage(1000, 5, 2))
        assertEquals(1, summary.apps.size)
        assertEquals(15, summary.apps[0].wifiBytes)
        assertEquals(3, summary.apps[0].mobileBytes)
    }

    @Test
    fun biggestFirstAndUnusedDropped() {
        val summary = merge(UidUsage(10100, 5, 0), UidUsage(10200, 0, 50), UidUsage(1000, 0, 0))
        assertEquals(listOf("pkg:b", "pkg:a"), summary.apps.map { it.key })
    }

    @Test
    fun totalsAddUp() {
        val summary = merge(UidUsage(10100, 100, 20), UidUsage(10200, 30, 7))
        assertEquals(130, summary.wifiBytes)
        assertEquals(27, summary.mobileBytes)
        assertEquals(157, summary.totalBytes)
    }

    private val other = AppIdentity("other", "Other", null)

    @Test
    fun unattributedDataBecomesOtherRow() {
        val apps = merge(UidUsage(10100, 100, 300))
        val summary = UsageMerger.withUnattributed(apps, 150, 450, other)
        val row = summary.apps.first { it.key == "other" }
        assertEquals(50, row.wifiBytes)
        assertEquals(150, row.mobileBytes)
        assertEquals(150, summary.wifiBytes)
        assertEquals(450, summary.mobileBytes)
    }

    @Test
    fun noOtherRowWhenDeviceTotalIsLowerOrMissing() {
        val apps = merge(UidUsage(10100, 100, 300))
        assertEquals(apps, UsageMerger.withUnattributed(apps, 90, null, other))
    }
}
