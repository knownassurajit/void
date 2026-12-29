package com.knownassurajit.app.launcher.voidlauncher.helper

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusScheduleEngineTest {

    private val utc = ZoneId.of("UTC")

    // 2026-12-28 is a Monday (ISO dayOfWeek = 1).
    private fun at(dayOffset: Long, h: Int, m: Int, s: Int = 0): Long =
        ZonedDateTime.of(LocalDate.of(2026, 12, 28).plusDays(dayOffset), LocalTime.of(h, m, s), utc)
            .toInstant()
            .toEpochMilli()

    private val weekdayWork = FocusSchedule(
        id = "work",
        label = "Work",
        enabled = true,
        mode = ScheduleMode.REPEAT,
        repeatDays = setOf(1, 2, 3, 4, 5),
        repeatStart = LocalTimeSec(9, 0, 0),
        repeatEnd = LocalTimeSec(17, 30, 15),
    )

    @Test
    fun localTimeSec_formatsAndWrapsCleanly() {
        assertEquals("09:05:07", LocalTimeSec(9, 5, 7).format24())
        assertEquals(LocalTimeSec(23, 59, 59), LocalTimeSec.fromSeconds(-1))
        assertEquals(LocalTimeSec(0, 0, 0), LocalTimeSec.fromSeconds(86_400))
    }

    @Test
    fun repeatSchedule_transitionsOnExactSecond() {
        val before = FocusScheduleEngine.evaluate(FocusRuntimeState(), listOf(weekdayWork), true, at(0, 8, 59, 59), utc)
        assertFalse(before.isActive)
        assertEquals(at(0, 9, 0, 0), before.nextTransitionMillis)

        val start = FocusScheduleEngine.evaluate(FocusRuntimeState(), listOf(weekdayWork), true, at(0, 9, 0, 0), utc)
        assertTrue(start.isActive)
        assertEquals(FocusActiveReason.SCHEDULED, start.reason)
        assertEquals(at(0, 17, 30, 15), start.activeEndMillis)

        val end = FocusScheduleEngine.evaluate(FocusRuntimeState(), listOf(weekdayWork), true, at(0, 17, 30, 15), utc)
        assertFalse(end.isActive)
        assertEquals(at(1, 9, 0, 0), end.nextScheduledStartMillis)
    }

    @Test
    fun overnightSchedule_coversAfterMidnightIntoNextDay() {
        val night = FocusSchedule(
            id = "night",
            label = "Night",
            enabled = true,
            mode = ScheduleMode.REPEAT,
            repeatDays = setOf(1), // Monday night -> Tuesday morning
            repeatStart = LocalTimeSec(22, 30, 0),
            repeatEnd = LocalTimeSec(6, 45, 30),
        )
        val tuesdayNightEarly = FocusScheduleEngine.evaluate(FocusRuntimeState(), listOf(night), true, at(1, 1, 15, 0), utc)
        assertTrue(tuesdayNightEarly.isActive)
        assertEquals(at(1, 6, 45, 30), tuesdayNightEarly.activeEndMillis)

        val tuesdayAfterEnd = FocusScheduleEngine.evaluate(FocusRuntimeState(), listOf(night), true, at(1, 6, 45, 30), utc)
        assertFalse(tuesdayAfterEnd.isActive)

        // Coverage strip splits Monday night [22:30..24:00] and Tuesday morning [00:00..06:45:30].
        val monSegs = FocusScheduleEngine.dayCoverageSegments(listOf(night), 1)
        val tueSegs = FocusScheduleEngine.dayCoverageSegments(listOf(night), 2)
        assertEquals(1, monSegs.size)
        assertEquals(1f, monSegs[0].second, 0.0001f)
        assertEquals(1, tueSegs.size)
        assertEquals(0f, tueSegs[0].first, 0.0001f)
    }

    @Test
    fun customSchedule_appliesDistinctTimesPerDay() {
        val custom = FocusSchedule(
            id = "custom",
            label = "Custom",
            enabled = true,
            mode = ScheduleMode.CUSTOM,
            customDays = listOf(
                DayWindow(1, enabled = true, start = LocalTimeSec(8, 0, 0), end = LocalTimeSec(10, 0, 0)),
                DayWindow(2, enabled = true, start = LocalTimeSec(14, 15, 30), end = LocalTimeSec(16, 0, 0)),
                DayWindow(3, enabled = false, start = LocalTimeSec(8, 0, 0), end = LocalTimeSec(12, 0, 0)),
            ),
        )
        assertTrue(FocusScheduleEngine.evaluate(FocusRuntimeState(), listOf(custom), true, at(0, 9, 0), utc).isActive)
        assertFalse(FocusScheduleEngine.evaluate(FocusRuntimeState(), listOf(custom), true, at(1, 9, 0), utc).isActive)
        assertTrue(FocusScheduleEngine.evaluate(FocusRuntimeState(), listOf(custom), true, at(1, 14, 15, 30), utc).isActive)
        assertFalse(FocusScheduleEngine.evaluate(FocusRuntimeState(), listOf(custom), true, at(2, 9, 0), utc).isActive)
    }

    @Test
    fun overlappingSchedules_mergeIntoSingleContiguousWindow() {
        val s1 = weekdayWork.copy(id = "s1", repeatStart = LocalTimeSec(9, 0, 0), repeatEnd = LocalTimeSec(12, 0, 0))
        val s2 = weekdayWork.copy(id = "s2", repeatStart = LocalTimeSec(11, 30, 0), repeatEnd = LocalTimeSec(15, 0, 0))
        val eval = FocusScheduleEngine.evaluate(FocusRuntimeState(), listOf(s1, s2), true, at(0, 10, 0), utc)
        assertTrue(eval.isActive)
        assertEquals(at(0, 15, 0, 0), eval.activeEndMillis)
    }

    @Test
    fun manualStart_indefiniteWhenSchedulesDisabled_mergesSameDay_orResetsAtMidnight() {
        // 1. Schedules disabled -> indefinite universal focus mode.
        val indefinite = FocusScheduleEngine.startManual(listOf(weekdayWork), schedulesEnabled = false, at(0, 7, 0), utc)
        assertTrue(indefinite.manualActive)
        assertNull(indefinite.manualEndMillis)
        val evalIndef = FocusScheduleEngine.evaluate(indefinite, listOf(weekdayWork), false, at(0, 7, 0), utc)
        assertEquals(FocusActiveReason.MANUAL_INDEFINITE, evalIndef.reason)

        // 2. Schedules enabled ahead of same-day window -> merges through that window's end.
        val merged = FocusScheduleEngine.startManual(listOf(weekdayWork), schedulesEnabled = true, at(0, 7, 0), utc)
        assertEquals(at(0, 17, 30, 15), merged.manualEndMillis)
        val evalMerged = FocusScheduleEngine.evaluate(merged, listOf(weekdayWork), true, at(0, 7, 0), utc)
        assertTrue(evalMerged.isActive)
        assertEquals(FocusActiveReason.MANUAL_MERGED_SCHEDULE, evalMerged.reason)
        assertFalse(FocusScheduleEngine.evaluate(merged, listOf(weekdayWork), true, at(0, 17, 30, 15), utc).isActive)

        // 3. Schedules enabled after today's last window -> resets at next midnight 00:00:00.
        val late = FocusScheduleEngine.startManual(listOf(weekdayWork), schedulesEnabled = true, at(0, 19, 0), utc)
        assertEquals(at(1, 0, 0, 0), late.manualEndMillis)
        val evalLate = FocusScheduleEngine.evaluate(late, listOf(weekdayWork), true, at(0, 19, 0), utc)
        assertEquals(FocusActiveReason.MANUAL_UNTIL_MIDNIGHT, evalLate.reason)
        assertFalse(FocusScheduleEngine.evaluate(late, listOf(weekdayWork), true, at(1, 0, 0, 0), utc).isActive)
    }

    @Test
    fun manualExitDuringScheduledWindow_suppressesOnlyThatOccurrence_andReEnableOverrides() {
        val active = FocusScheduleEngine.evaluate(FocusRuntimeState(), listOf(weekdayWork), true, at(0, 10, 0), utc)
        assertTrue(active.isActive)

        val suppressed = FocusScheduleEngine.exitManual(active, at(0, 10, 0))
        assertEquals(at(0, 17, 30, 15), suppressed.suppressedUntilMillis)

        // Stays off for the rest of Monday's window.
        assertFalse(FocusScheduleEngine.evaluate(suppressed, listOf(weekdayWork), true, at(0, 14, 0), utc).isActive)
        // Tuesday's window fires fresh without conflict.
        assertTrue(FocusScheduleEngine.evaluate(suppressed, listOf(weekdayWork), true, at(1, 9, 0, 0), utc).isActive)

        // Re-enabling manually during Monday's suppressed window clears suppression and ends at Monday's window end.
        val reEnabled = FocusScheduleEngine.startManual(listOf(weekdayWork), schedulesEnabled = true, at(0, 14, 0), utc)
        assertEquals(0L, reEnabled.suppressedUntilMillis)
        assertEquals(at(0, 17, 30, 15), reEnabled.manualEndMillis)
        assertTrue(FocusScheduleEngine.evaluate(reEnabled, listOf(weekdayWork), true, at(0, 14, 0), utc).isActive)
    }

    @Test
    fun codecAndHoldSeconds_roundTripAndHandleInvalidInput() {
        val encoded = FocusScheduleCodec.encode(listOf(weekdayWork))
        assertEquals(listOf(weekdayWork), FocusScheduleCodec.decode(encoded))
        assertTrue(FocusScheduleCodec.decode("{broken").isEmpty())
        assertTrue(FocusScheduleCodec.decode(null).isEmpty())

        assertEquals(5, FocusScheduleEngine.coerceHoldSeconds(5))
        assertEquals(15, FocusScheduleEngine.coerceHoldSeconds(15))
        assertEquals(30, FocusScheduleEngine.coerceHoldSeconds(30))
        assertEquals(10, FocusScheduleEngine.coerceHoldSeconds(99))
    }
}
