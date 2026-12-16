package io.github.ownagebyte.bytewatch.usage

import org.junit.Assert.assertEquals
import org.junit.Test

class UsageSortTest {

    private val video = AppUsage("video", "Video", null, wifiBytes = 900, mobileBytes = 10)
    private val maps = AppUsage("maps", "Maps", null, wifiBytes = 0, mobileBytes = 300)
    private val chat = AppUsage("chat", "Chat", null, wifiBytes = 100, mobileBytes = 50)
    private val offline = AppUsage("offline", "Offline", null, wifiBytes = 20, mobileBytes = 0)
    private val apps = listOf(chat, maps, offline, video)

    @Test
    fun sortsByTheChosenAmount() {
        assertEquals(listOf(video, maps, chat, offline), UsageSort.TOTAL.sort(apps))
        assertEquals(listOf(video, chat, offline, maps), UsageSort.WIFI.sort(apps))
        assertEquals(listOf(maps, chat, video, offline), UsageSort.MOBILE.sort(apps))
    }

    @Test
    fun tiesAreOrderedByTotal() {
        val small = AppUsage("small", "Small", null, wifiBytes = 0, mobileBytes = 5)
        val big = AppUsage("big", "Big", null, wifiBytes = 0, mobileBytes = 50)
        assertEquals(listOf(big, small), UsageSort.WIFI.sort(listOf(small, big)))
    }
}
