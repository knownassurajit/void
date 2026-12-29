package com.knownassurajit.app.launcher.voidlauncher.helper

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Granular 24-hour time-of-day (`00:00:00`–`23:59:59`). */
@Serializable
data class LocalTimeSec(
    val hour: Int,
    val minute: Int,
    val second: Int = 0,
) : Comparable<LocalTimeSec> {
    init {
        require(hour in 0..23) { "hour must be in 0..23" }
        require(minute in 0..59) { "minute must be in 0..59" }
        require(second in 0..59) { "second must be in 0..59" }
    }

    val totalSeconds: Int get() = hour * 3600 + minute * 60 + second

    fun toLocalTime(): LocalTime = LocalTime.of(hour, minute, second)

    fun format24(): String = String.format(Locale.US, "%02d:%02d:%02d", hour, minute, second)

    override fun compareTo(other: LocalTimeSec): Int = totalSeconds.compareTo(other.totalSeconds)

    companion object {
        val DEFAULT_START = LocalTimeSec(9, 0, 0)
        val DEFAULT_END = LocalTimeSec(17, 0, 0)

        fun fromSeconds(total: Int): LocalTimeSec {
            val wrapped = ((total % 86_400) + 86_400) % 86_400
            return LocalTimeSec(wrapped / 3600, (wrapped % 3600) / 60, wrapped % 60)
        }
    }
}

/** Per-day schedule window using ISO weekday numbers (`1` = Monday .. `7` = Sunday). */
@Serializable
data class DayWindow(
    val dayOfWeek: Int,
    val enabled: Boolean = false,
    val start: LocalTimeSec = LocalTimeSec.DEFAULT_START,
    val end: LocalTimeSec = LocalTimeSec.DEFAULT_END,
)

@Serializable
enum class ScheduleMode {
    REPEAT,
    CUSTOM,
}

/**
 * One named weekly Focus Mode schedule.
 *
 * - In [ScheduleMode.REPEAT], [repeatDays] (`1` = Mon .. `7` = Sun) share [repeatStart]..[repeatEnd].
 * - In [ScheduleMode.CUSTOM], each day in [customDays] has its own toggle and `HH:MM:SS` window.
 * - Overnight windows (`end < start`) span past midnight into the next day.
 * - Equal `start == end` windows are ignored as invalid zero-length windows.
 */
@Serializable
data class FocusSchedule(
    val id: String,
    val label: String = "",
    val enabled: Boolean = true,
    val mode: ScheduleMode = ScheduleMode.REPEAT,
    val repeatDays: Set<Int> = setOf(1, 2, 3, 4, 5),
    val repeatStart: LocalTimeSec = LocalTimeSec.DEFAULT_START,
    val repeatEnd: LocalTimeSec = LocalTimeSec.DEFAULT_END,
    val customDays: List<DayWindow> = defaultCustomDays(),
) {
    /** True when at least one active day has a valid non-zero-length window. */
    fun hasValidWindow(): Boolean = when (mode) {
        ScheduleMode.REPEAT -> repeatDays.any { it in 1..7 } && repeatStart != repeatEnd
        ScheduleMode.CUSTOM -> customDays.any { it.enabled && it.dayOfWeek in 1..7 && it.start != it.end }
    }

    /** Resolves the active `(start, end)` pair for ISO [dayOfWeek], or `null` if inactive/invalid. */
    fun windowForDay(dayOfWeek: Int): Pair<LocalTimeSec, LocalTimeSec>? {
        if (dayOfWeek !in 1..7) return null
        return when (mode) {
            ScheduleMode.REPEAT -> {
                if (dayOfWeek in repeatDays && repeatStart != repeatEnd) repeatStart to repeatEnd else null
            }
            ScheduleMode.CUSTOM -> {
                val entry = customDays.firstOrNull { it.dayOfWeek == dayOfWeek && it.enabled } ?: return null
                if (entry.start != entry.end) entry.start to entry.end else null
            }
        }
    }

    companion object {
        fun defaultCustomDays(): List<DayWindow> = (1..7).map { day ->
            DayWindow(
                dayOfWeek = day,
                enabled = day in 1..5,
                start = LocalTimeSec.DEFAULT_START,
                end = LocalTimeSec.DEFAULT_END,
            )
        }
    }
}

/** Persisted dynamic Focus Mode state evaluated against schedules and wall-clock time. */
data class FocusRuntimeState(
    val manualActive: Boolean = false,
    /** Epoch ms when a merged/same-day manual run expires, or `null` for indefinite universal mode. */
    val manualEndMillis: Long? = null,
    /** Epoch ms until which an exited scheduled window stays suppressed. */
    val suppressedUntilMillis: Long = 0L,
)

enum class FocusActiveReason {
    INACTIVE,
    MANUAL_INDEFINITE,
    MANUAL_UNTIL_MIDNIGHT,
    MANUAL_MERGED_SCHEDULE,
    SCHEDULED,
}

data class EpochWindow(
    val startMillis: Long,
    val endMillis: Long,
)

data class FocusEvaluation(
    val isActive: Boolean,
    val reason: FocusActiveReason,
    /** End timestamp of the currently active session/window, or `null` when indefinite/inactive. */
    val activeEndMillis: Long?,
    /** Next epoch ms when Focus Mode state changes (start or end) and should re-evaluate. */
    val nextTransitionMillis: Long?,
    /** Start of the next future scheduled window (even while inactive), for status display. */
    val nextScheduledStartMillis: Long?,
    /** Merged scheduled window covering `nowMillis`, if any (regardless of suppression). */
    val currentScheduledWindow: EpochWindow?,
    /** Updated runtime state after pruning expired manual/suppression timestamps. */
    val cleanedState: FocusRuntimeState,
)

/**
 * Pure-Kotlin weekly Focus Mode schedule evaluator and state-machine helper.
 *
 * Rules:
 * - Overlapping enabled scheduled windows are merged into contiguous intervals.
 * - With schedules disabled, turning Focus Mode ON runs indefinitely until manually exited.
 * - With schedules enabled, turning Focus Mode ON:
 *   - Inside an active scheduled window: clears suppression and merges until that window's end.
 *   - Ahead of a same-day scheduled start: merges continuously through that window's end.
 *   - With no remaining window today: runs until `00:00:00` the next local day so tomorrow starts clean.
 * - Exiting manually during a scheduled window suppresses only that merged window; future windows fire fresh.
 */
object FocusScheduleEngine {
    val ALLOWED_HOLD_SECONDS: List<Int> = listOf(5, 10, 15, 30)
    const val DEFAULT_HOLD_SECONDS = 10
    private const val SECONDS_PER_DAY = 86_400f

    fun coerceHoldSeconds(raw: Int): Int =
        if (raw in ALLOWED_HOLD_SECONDS) raw else DEFAULT_HOLD_SECONDS

    /** Computes sorted, non-overlapping merged scheduled windows spanning `[now - 1 day, now + 8 days]`. */
    fun mergedWindows(
        schedules: List<FocusSchedule>,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<EpochWindow> {
        val enabled = schedules.filter { it.enabled && it.hasValidWindow() }
        if (enabled.isEmpty()) return emptyList()

        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val raw = mutableListOf<EpochWindow>()
        for (offset in -1L..8L) {
            val date = today.plusDays(offset)
            val isoDay = date.dayOfWeek.value
            for (schedule in enabled) {
                val pair = schedule.windowForDay(isoDay) ?: continue
                val startZdt = ZonedDateTime.of(date, pair.first.toLocalTime(), zone)
                val endDate = if (pair.second <= pair.first) date.plusDays(1) else date
                val endZdt = ZonedDateTime.of(endDate, pair.second.toLocalTime(), zone)
                val startMs = startZdt.toInstant().toEpochMilli()
                val endMs = endZdt.toInstant().toEpochMilli()
                if (endMs > startMs) raw.add(EpochWindow(startMs, endMs))
            }
        }
        if (raw.isEmpty()) return emptyList()

        raw.sortBy { it.startMillis }
        val merged = mutableListOf<EpochWindow>()
        var current = raw[0]
        for (i in 1 until raw.size) {
            val next = raw[i]
            if (next.startMillis <= current.endMillis) {
                current = EpochWindow(current.startMillis, maxOf(current.endMillis, next.endMillis))
            } else {
                merged.add(current)
                current = next
            }
        }
        merged.add(current)
        return merged
    }

    /** Evaluates the effective Focus Mode state at [nowMillis]. */
    fun evaluate(
        state: FocusRuntimeState,
        schedules: List<FocusSchedule>,
        schedulesEnabled: Boolean,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): FocusEvaluation {
        var manualActive = state.manualActive
        var manualEnd = state.manualEndMillis
        var suppressedUntil = state.suppressedUntilMillis

        // Expire stale manual run or suppression markers cleanly.
        if (manualActive && manualEnd != null && nowMillis >= manualEnd) {
            manualActive = false
            manualEnd = null
        }
        if (suppressedUntil > 0L && nowMillis >= suppressedUntil) {
            suppressedUntil = 0L
        }

        val windows = if (schedulesEnabled) mergedWindows(schedules, nowMillis, zone) else emptyList()
        val currentWindow = windows.firstOrNull { nowMillis >= it.startMillis && nowMillis < it.endMillis }
        val nextFutureWindow = windows.firstOrNull { it.startMillis > nowMillis }

        val scheduledActive = currentWindow != null && currentWindow.endMillis > suppressedUntil

        val isActive: Boolean
        val reason: FocusActiveReason
        val activeEnd: Long?

        when {
            manualActive && manualEnd == null -> {
                isActive = true
                reason = FocusActiveReason.MANUAL_INDEFINITE
                activeEnd = null
            }
            manualActive && manualEnd != null -> {
                isActive = true
                val nextMidnight = nextLocalMidnightMillis(nowMillis, zone)
                reason = if (manualEnd == nextMidnight && currentWindow == null) {
                    FocusActiveReason.MANUAL_UNTIL_MIDNIGHT
                } else {
                    FocusActiveReason.MANUAL_MERGED_SCHEDULE
                }
                activeEnd = if (scheduledActive && currentWindow != null) {
                    maxOf(manualEnd, currentWindow.endMillis)
                } else {
                    manualEnd
                }
            }
            scheduledActive && currentWindow != null -> {
                isActive = true
                reason = FocusActiveReason.SCHEDULED
                activeEnd = currentWindow.endMillis
            }
            else -> {
                isActive = false
                reason = FocusActiveReason.INACTIVE
                activeEnd = null
            }
        }

        val candidates = buildList {
            if (manualActive && manualEnd != null && manualEnd > nowMillis) add(manualEnd)
            if (suppressedUntil > nowMillis) add(suppressedUntil)
            if (scheduledActive && currentWindow != null) add(currentWindow.endMillis)
            if (nextFutureWindow != null) add(nextFutureWindow.startMillis)
        }
        val nextTransition = candidates.minOrNull()

        return FocusEvaluation(
            isActive = isActive,
            reason = reason,
            activeEndMillis = activeEnd,
            nextTransitionMillis = nextTransition,
            nextScheduledStartMillis = nextFutureWindow?.startMillis,
            currentScheduledWindow = currentWindow,
            cleanedState = FocusRuntimeState(
                manualActive = manualActive,
                manualEndMillis = manualEnd,
                suppressedUntilMillis = suppressedUntil,
            ),
        )
    }

    /** Computes the new runtime state when the user turns Focus Mode ON manually. */
    fun startManual(
        schedules: List<FocusSchedule>,
        schedulesEnabled: Boolean,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): FocusRuntimeState {
        if (!schedulesEnabled) {
            return FocusRuntimeState(
                manualActive = true,
                manualEndMillis = null,
                suppressedUntilMillis = 0L,
            )
        }
        val windows = mergedWindows(schedules, nowMillis, zone)
        val activeWindow = windows.firstOrNull { nowMillis >= it.startMillis && nowMillis < it.endMillis }
        if (activeWindow != null) {
            return FocusRuntimeState(
                manualActive = true,
                manualEndMillis = activeWindow.endMillis,
                suppressedUntilMillis = 0L,
            )
        }
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val sameDayNext = windows.firstOrNull { window ->
            val startDate = Instant.ofEpochMilli(window.startMillis).atZone(zone).toLocalDate()
            window.startMillis > nowMillis && startDate == today
        }
        val endMillis = sameDayNext?.endMillis ?: nextLocalMidnightMillis(nowMillis, zone)
        return FocusRuntimeState(
            manualActive = true,
            manualEndMillis = endMillis,
            suppressedUntilMillis = 0L,
        )
    }

    /** Computes the new runtime state when the user terminates Focus Mode manually. */
    fun exitManual(
        currentEvaluation: FocusEvaluation,
        nowMillis: Long,
    ): FocusRuntimeState {
        val currentWindow = currentEvaluation.currentScheduledWindow
        val suppressUntil = if (currentWindow != null && currentWindow.endMillis > nowMillis) {
            currentWindow.endMillis
        } else {
            0L
        }
        return FocusRuntimeState(
            manualActive = false,
            manualEndMillis = null,
            suppressedUntilMillis = suppressUntil,
        )
    }

    /**
     * Normalized `0f..1f` coverage segments for ISO [dayOfWeek] across all enabled schedules,
     * splitting overnight windows cleanly onto the following weekday.
     */
    fun dayCoverageSegments(
        schedules: List<FocusSchedule>,
        dayOfWeek: Int,
    ): List<Pair<Float, Float>> {
        if (dayOfWeek !in 1..7) return emptyList()
        val prevDay = if (dayOfWeek == 1) 7 else dayOfWeek - 1
        val raw = mutableListOf<Pair<Float, Float>>()
        for (schedule in schedules) {
            if (!schedule.enabled || !schedule.hasValidWindow()) continue
            schedule.windowForDay(dayOfWeek)?.let { (start, end) ->
                val s = start.totalSeconds / SECONDS_PER_DAY
                val e = if (end <= start) 1f else end.totalSeconds / SECONDS_PER_DAY
                raw.add(s to e)
            }
            schedule.windowForDay(prevDay)?.let { (start, end) ->
                if (end <= start) {
                    val e = end.totalSeconds / SECONDS_PER_DAY
                    if (e > 0f) raw.add(0f to e)
                }
            }
        }
        if (raw.isEmpty()) return emptyList()
        raw.sortBy { it.first }
        val merged = mutableListOf<Pair<Float, Float>>()
        var cur = raw[0]
        for (i in 1 until raw.size) {
            val next = raw[i]
            if (next.first <= cur.second) {
                cur = cur.first to maxOf(cur.second, next.second)
            } else {
                merged.add(cur)
                cur = next
            }
        }
        merged.add(cur)
        return merged
    }

    private fun nextLocalMidnightMillis(nowMillis: Long, zone: ZoneId): Long {
        val nextDate: LocalDate = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate().plusDays(1)
        return nextDate.atStartOfDay(zone).toInstant().toEpochMilli()
    }
}

/** JSON codec for persisting and exporting [FocusSchedule] lists safely. */
object FocusScheduleCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(schedules: List<FocusSchedule>): String =
        json.encodeToString(kotlinx.serialization.builtins.ListSerializer(FocusSchedule.serializer()), schedules)

    fun decode(raw: String?): List<FocusSchedule> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            json.decodeFromString(kotlinx.serialization.builtins.ListSerializer(FocusSchedule.serializer()), raw)
        }.getOrElse { emptyList() }
    }
}
