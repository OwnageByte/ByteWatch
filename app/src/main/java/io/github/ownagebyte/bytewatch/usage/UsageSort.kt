package io.github.ownagebyte.bytewatch.usage

/** Which amount the app list is ordered by, biggest first. */
enum class UsageSort {
    TOTAL, WIFI, MOBILE;

    fun bytesOf(app: AppUsage): Long = when (this) {
        TOTAL -> app.totalBytes
        WIFI -> app.wifiBytes
        MOBILE -> app.mobileBytes
    }

    /** Biggest first; ties keep the order by total so the list doesn't jump around. */
    fun sort(apps: List<AppUsage>): List<AppUsage> =
        apps.sortedWith(compareByDescending<AppUsage> { bytesOf(it) }.thenByDescending { it.totalBytes })
}
