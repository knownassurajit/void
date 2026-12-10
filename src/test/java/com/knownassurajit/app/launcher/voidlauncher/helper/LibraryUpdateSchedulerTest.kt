package com.knownassurajit.app.launcher.voidlauncher.helper

import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class LibraryUpdateSchedulerTest {

    @Test
    fun constraints_requireInternetConnection() {
        val constraints = LibraryUpdateScheduler.buildConstraints()
        assertEquals(NetworkType.CONNECTED, constraints.requiredNetworkType)
    }

    @Test
    fun workRequest_runsOnceEveryWeekWithConnectedConstraint() {
        val workSpec = LibraryUpdateScheduler.buildWorkRequest().workSpec
        assertTrue(workSpec.isPeriodic)
        assertEquals(TimeUnit.DAYS.toMillis(7), workSpec.intervalDuration)
        assertEquals(NetworkType.CONNECTED, workSpec.constraints.requiredNetworkType)
    }

    @Test
    fun policy_preservesExistingPeriodicSchedule() {
        assertEquals("void_weekly_library_update", LibraryUpdateScheduler.UNIQUE_WORK_NAME)
        assertEquals(7L, LibraryUpdateScheduler.REPEAT_INTERVAL_DAYS)
        assertEquals(ExistingPeriodicWorkPolicy.KEEP, LibraryUpdateScheduler.EXISTING_WORK_POLICY)
    }
}
