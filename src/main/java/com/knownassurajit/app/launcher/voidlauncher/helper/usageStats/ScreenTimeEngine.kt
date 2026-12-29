package com.knownassurajit.app.launcher.voidlauncher.helper.usageStats

/**
 * Pure Kotlin state machine for computing Digital-Wellbeing-aligned screen time from
 * chronological [RawUsageEvent] records.
 *
 * Key guarantees:
 * - Looks back prior to [startOfDay] (e.g., 24h) and clips spans to `[startOfDay, endTime]`
 *   so sessions crossing local midnight are accurately counted without relying on OS `INTERVAL_DAILY`
 *   bucket rollover quirks.
 * - Closes all open activity spans on `SCREEN_NON_INTERACTIVE`, `KEYGUARD_SHOWN`, and
 *   `DEVICE_SHUTDOWN` (preventing overnight/locked phantom usage), and discards open spans on
 *   `DEVICE_STARTUP`.
 * - Attributes currently open spans up to [endTime] only when the device is currently interactive
 *   and unlocked, matching Digital Wellbeing for active sessions even on Android 8+ where
 *   `ActivityManager.runningAppProcesses` cannot observe third-party foreground apps.
 * - Merges overlapping activity intervals per package AND across all non-excluded packages so
 *   split-screen, picture-in-picture, and multi-activity handoffs never double-count.
 */
object ScreenTimeEngine {

    enum class RawUsageEventType {
        ACTIVITY_RESUMED,
        ACTIVITY_PAUSED,
        ACTIVITY_STOPPED,
        CONTINUE_PREVIOUS_DAY,
        END_OF_DAY,
        SCREEN_INTERACTIVE,
        SCREEN_NON_INTERACTIVE,
        KEYGUARD_SHOWN,
        KEYGUARD_HIDDEN,
        DEVICE_SHUTDOWN,
        DEVICE_STARTUP,
    }

    data class RawUsageEvent(
        val type: RawUsageEventType,
        val packageName: String,
        val className: String?,
        val timestamp: Long,
    )

    data class TimeInterval(
        val start: Long,
        val end: Long,
    )

    data class ScreenTimeResult(
        val totalMillis: Long,
        val perPackageMillis: Map<String, Long>,
        val unlockCount: Int,
    )

    /**
     * Maps Android `UsageEvents.Event.eventType` numeric constants to [RawUsageEventType].
     * Uses documented/stable integer values so API 26–37 run without version-gated field lookups.
     */
    fun mapAndroidEventType(eventType: Int): RawUsageEventType? = when (eventType) {
        1 -> RawUsageEventType.ACTIVITY_RESUMED        // ACTIVITY_RESUMED / MOVE_TO_FOREGROUND
        2 -> RawUsageEventType.ACTIVITY_PAUSED         // ACTIVITY_PAUSED / MOVE_TO_BACKGROUND
        3 -> RawUsageEventType.END_OF_DAY              // @hide END_OF_DAY
        4 -> RawUsageEventType.CONTINUE_PREVIOUS_DAY   // @hide CONTINUE_PREVIOUS_DAY
        15 -> RawUsageEventType.SCREEN_INTERACTIVE
        16 -> RawUsageEventType.SCREEN_NON_INTERACTIVE
        17 -> RawUsageEventType.KEYGUARD_SHOWN
        18 -> RawUsageEventType.KEYGUARD_HIDDEN
        23 -> RawUsageEventType.ACTIVITY_STOPPED
        26 -> RawUsageEventType.DEVICE_SHUTDOWN
        27 -> RawUsageEventType.DEVICE_STARTUP
        else -> null
    }

    fun compute(
        events: List<RawUsageEvent>,
        startOfDay: Long,
        endTime: Long,
        excludedPackages: Set<String>,
        isCurrentlyInteractiveAndUnlocked: Boolean,
    ): ScreenTimeResult {
        if (endTime <= startOfDay) {
            return ScreenTimeResult(totalMillis = 0L, perPackageMillis = emptyMap(), unlockCount = 0)
        }

        val sorted = events.sortedBy { it.timestamp }
        val openActivities = LinkedHashMap<ActivityKey, Long>()
        val packageIntervals = HashMap<String, MutableList<TimeInterval>>()

        var screenInteractive = true
        var keyguardLocked = false
        var unlockCount = 0

        fun recordInterval(packageName: String, rawStart: Long, rawEnd: Long) {
            if (packageName.isBlank() || packageName in excludedPackages) return
            val s = maxOf(rawStart, startOfDay)
            val e = minOf(rawEnd, endTime)
            if (e <= s) return
            packageIntervals.getOrPut(packageName) { ArrayList() }.add(TimeInterval(s, e))
        }

        fun closeAllOpen(atTimestamp: Long) {
            if (openActivities.isEmpty()) return
            for ((key, resumeTs) in openActivities) {
                recordInterval(key.packageName, resumeTs, atTimestamp)
            }
            openActivities.clear()
        }

        for (event in sorted) {
            if (event.timestamp > endTime) break
            when (event.type) {
                RawUsageEventType.ACTIVITY_RESUMED,
                RawUsageEventType.CONTINUE_PREVIOUS_DAY -> {
                    if (event.packageName.isBlank()) continue
                    val key = ActivityKey(event.packageName, event.className)
                    val previous = openActivities.put(key, event.timestamp)
                    if (previous != null && event.type == RawUsageEventType.CONTINUE_PREVIOUS_DAY) {
                        // Keep the earlier open timestamp if already tracked cleanly.
                        openActivities[key] = minOf(previous, event.timestamp)
                    }
                }

                RawUsageEventType.ACTIVITY_PAUSED,
                RawUsageEventType.ACTIVITY_STOPPED,
                RawUsageEventType.END_OF_DAY -> {
                    if (event.packageName.isBlank()) continue
                    val key = ActivityKey(event.packageName, event.className)
                    val resumeTs = openActivities.remove(key)
                    if (resumeTs != null) {
                        recordInterval(event.packageName, resumeTs, event.timestamp)
                    }
                }

                RawUsageEventType.SCREEN_INTERACTIVE -> {
                    screenInteractive = true
                }

                RawUsageEventType.SCREEN_NON_INTERACTIVE -> {
                    closeAllOpen(event.timestamp)
                    screenInteractive = false
                }

                RawUsageEventType.KEYGUARD_SHOWN -> {
                    closeAllOpen(event.timestamp)
                    keyguardLocked = true
                }

                RawUsageEventType.KEYGUARD_HIDDEN -> {
                    keyguardLocked = false
                    if (event.timestamp in startOfDay..endTime) {
                        unlockCount++
                    }
                }

                RawUsageEventType.DEVICE_SHUTDOWN -> {
                    closeAllOpen(event.timestamp)
                }

                RawUsageEventType.DEVICE_STARTUP -> {
                    openActivities.clear()
                    screenInteractive = true
                    keyguardLocked = false
                }
            }
        }

        // Attribute still-open foreground sessions up to `endTime` only when the screen is
        // currently interactive and unlocked.
        if (isCurrentlyInteractiveAndUnlocked && screenInteractive && !keyguardLocked) {
            closeAllOpen(endTime)
        }

        val perPackageMillis = LinkedHashMap<String, Long>(packageIntervals.size)
        val allMergedInputs = ArrayList<TimeInterval>()

        for ((pkg, intervals) in packageIntervals) {
            val merged = mergeIntervals(intervals)
            val total = merged.sumOf { it.end - it.start }
            if (total > 0L) {
                perPackageMillis[pkg] = total
                allMergedInputs.addAll(merged)
            }
        }

        val totalMillis = mergeIntervals(allMergedInputs).sumOf { it.end - it.start }
        return ScreenTimeResult(
            totalMillis = totalMillis,
            perPackageMillis = perPackageMillis,
            unlockCount = unlockCount,
        )
    }

    internal fun mergeIntervals(intervals: List<TimeInterval>): List<TimeInterval> {
        if (intervals.size <= 1) return intervals
        val sorted = intervals.sortedBy { it.start }
        val merged = ArrayList<TimeInterval>(sorted.size)
        var current = sorted[0]
        for (i in 1 until sorted.size) {
            val next = sorted[i]
            if (next.start <= current.end) {
                current = TimeInterval(current.start, maxOf(current.end, next.end))
            } else {
                merged.add(current)
                current = next
            }
        }
        merged.add(current)
        return merged
    }

    fun formatDuration(millis: Long): String {
        val totalMinutes = (millis / 60_000L).coerceAtLeast(0L)
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            millis <= 0L -> "0m"
            hours > 0L -> "${hours}h ${minutes}m"
            minutes > 0L -> "${minutes}m"
            else -> "<1m"
        }
    }

    private data class ActivityKey(
        val packageName: String,
        val className: String?,
    )
}
