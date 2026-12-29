package com.knownassurajit.app.launcher.voidlauncher.helper.usageStats

import com.knownassurajit.app.launcher.voidlauncher.helper.usageStats.ScreenTimeEngine.RawUsageEvent
import com.knownassurajit.app.launcher.voidlauncher.helper.usageStats.ScreenTimeEngine.RawUsageEventType
import org.junit.Assert.assertEquals
import org.junit.Test

class ScreenTimeEngineTest {

    private val midnight = 1_000_000_000L
    private val min = 60_000L

    @Test
    fun clipsSessionSpanningMidnightToStartOfDay() {
        val events = listOf(
            RawUsageEvent(RawUsageEventType.ACTIVITY_RESUMED, "com.example.video", "Main", midnight - 30 * min),
            RawUsageEvent(RawUsageEventType.ACTIVITY_PAUSED, "com.example.video", "Main", midnight + 15 * min),
        )
        val result = ScreenTimeEngine.compute(
            events = events,
            startOfDay = midnight,
            endTime = midnight + 60 * min,
            excludedPackages = setOf("com.launcher"),
            isCurrentlyInteractiveAndUnlocked = false,
        )
        assertEquals(15 * min, result.totalMillis)
        assertEquals(15 * min, result.perPackageMillis["com.example.video"])
    }

    @Test
    fun closesOpenSessionOnScreenOffAndKeyguardShown() {
        val events = listOf(
            RawUsageEvent(RawUsageEventType.ACTIVITY_RESUMED, "com.example.reader", "Main", midnight + 10 * min),
            RawUsageEvent(RawUsageEventType.SCREEN_NON_INTERACTIVE, "android", null, midnight + 22 * min),
            RawUsageEvent(RawUsageEventType.SCREEN_INTERACTIVE, "android", null, midnight + 90 * min),
            RawUsageEvent(RawUsageEventType.ACTIVITY_RESUMED, "com.example.chat", "Main", midnight + 91 * min),
            RawUsageEvent(RawUsageEventType.KEYGUARD_SHOWN, "android", null, midnight + 96 * min),
        )
        val result = ScreenTimeEngine.compute(
            events = events,
            startOfDay = midnight,
            endTime = midnight + 120 * min,
            excludedPackages = setOf("com.launcher"),
            isCurrentlyInteractiveAndUnlocked = false,
        )
        assertEquals(17 * min, result.totalMillis)
        assertEquals(12 * min, result.perPackageMillis["com.example.reader"])
        assertEquals(5 * min, result.perPackageMillis["com.example.chat"])
    }

    @Test
    fun attributesLiveOpenSessionOnlyWhenInteractiveAndUnlocked() {
        val events = listOf(
            RawUsageEvent(RawUsageEventType.ACTIVITY_RESUMED, "com.example.browser", "Main", midnight + 10 * min),
        )
        val activeResult = ScreenTimeEngine.compute(
            events = events,
            startOfDay = midnight,
            endTime = midnight + 35 * min,
            excludedPackages = emptySet(),
            isCurrentlyInteractiveAndUnlocked = true,
        )
        val lockedResult = ScreenTimeEngine.compute(
            events = events,
            startOfDay = midnight,
            endTime = midnight + 35 * min,
            excludedPackages = emptySet(),
            isCurrentlyInteractiveAndUnlocked = false,
        )
        assertEquals(25 * min, activeResult.totalMillis)
        assertEquals(0L, lockedResult.totalMillis)
    }

    @Test
    fun mergesSplitScreenAndMultiActivityOverlapWithoutDoubleCounting() {
        val events = listOf(
            RawUsageEvent(RawUsageEventType.ACTIVITY_RESUMED, "com.a", "One", midnight + 10 * min),
            RawUsageEvent(RawUsageEventType.ACTIVITY_RESUMED, "com.a", "Two", midnight + 15 * min),
            RawUsageEvent(RawUsageEventType.ACTIVITY_PAUSED, "com.a", "One", midnight + 16 * min),
            RawUsageEvent(RawUsageEventType.ACTIVITY_RESUMED, "com.b", "Main", midnight + 14 * min),
            RawUsageEvent(RawUsageEventType.ACTIVITY_PAUSED, "com.a", "Two", midnight + 20 * min),
            RawUsageEvent(RawUsageEventType.ACTIVITY_PAUSED, "com.b", "Main", midnight + 25 * min),
        )
        val result = ScreenTimeEngine.compute(
            events = events,
            startOfDay = midnight,
            endTime = midnight + 30 * min,
            excludedPackages = emptySet(),
            isCurrentlyInteractiveAndUnlocked = false,
        )
        assertEquals(10 * min, result.perPackageMillis["com.a"])
        assertEquals(11 * min, result.perPackageMillis["com.b"])
        // Union [10m, 25m] = 15m, NOT 21m.
        assertEquals(15 * min, result.totalMillis)
    }

    @Test
    fun excludesLauncherAndSystemUiAndCountsUnlocksInsideTodayOnly() {
        val events = listOf(
            RawUsageEvent(RawUsageEventType.KEYGUARD_HIDDEN, "android", null, midnight - 5 * min),
            RawUsageEvent(RawUsageEventType.KEYGUARD_HIDDEN, "android", null, midnight + 1 * min),
            RawUsageEvent(RawUsageEventType.ACTIVITY_RESUMED, "com.launcher", "Home", midnight + 1 * min),
            RawUsageEvent(RawUsageEventType.ACTIVITY_PAUSED, "com.launcher", "Home", midnight + 20 * min),
            RawUsageEvent(RawUsageEventType.ACTIVITY_RESUMED, "com.android.systemui", "Shade", midnight + 20 * min),
            RawUsageEvent(RawUsageEventType.ACTIVITY_PAUSED, "com.android.systemui", "Shade", midnight + 22 * min),
            RawUsageEvent(RawUsageEventType.ACTIVITY_RESUMED, "com.app", "Main", midnight + 22 * min),
            RawUsageEvent(RawUsageEventType.ACTIVITY_PAUSED, "com.app", "Main", midnight + 92 * min),
            RawUsageEvent(RawUsageEventType.KEYGUARD_HIDDEN, "android", null, midnight + 95 * min),
        )
        val result = ScreenTimeEngine.compute(
            events = events,
            startOfDay = midnight,
            endTime = midnight + 100 * min,
            excludedPackages = setOf("com.launcher", "com.android.systemui"),
            isCurrentlyInteractiveAndUnlocked = false,
        )
        assertEquals(70 * min, result.totalMillis)
        assertEquals("1h 10m", ScreenTimeEngine.formatDuration(result.totalMillis))
        assertEquals(2, result.unlockCount)
    }

    @Test
    fun deviceShutdownClosesAndStartupDiscardsDanglingOpenEvents() {
        val events = listOf(
            RawUsageEvent(RawUsageEventType.ACTIVITY_RESUMED, "com.app", "Main", midnight + 10 * min),
            RawUsageEvent(RawUsageEventType.DEVICE_SHUTDOWN, "android", null, midnight + 18 * min),
            RawUsageEvent(RawUsageEventType.ACTIVITY_RESUMED, "com.phantom", "Main", midnight + 19 * min),
            RawUsageEvent(RawUsageEventType.DEVICE_STARTUP, "android", null, midnight + 60 * min),
        )
        val result = ScreenTimeEngine.compute(
            events = events,
            startOfDay = midnight,
            endTime = midnight + 90 * min,
            excludedPackages = emptySet(),
            isCurrentlyInteractiveAndUnlocked = true,
        )
        assertEquals(8 * min, result.totalMillis)
        assertEquals(null, result.perPackageMillis["com.phantom"])
    }
}
