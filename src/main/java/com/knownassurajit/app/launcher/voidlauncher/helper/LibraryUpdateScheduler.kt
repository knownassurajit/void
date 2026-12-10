package com.knownassurajit.app.launcher.voidlauncher.helper

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * Schedules a once-weekly periodic background refresh of the app library and active downloadable font
 * whenever the device is connected to a network.
 */
object LibraryUpdateScheduler {
    private const val TAG = "LibraryUpdateScheduler"
    const val UNIQUE_WORK_NAME = "void_weekly_library_update"
    const val REPEAT_INTERVAL_DAYS = 7L
    val EXISTING_WORK_POLICY = ExistingPeriodicWorkPolicy.KEEP

    fun buildConstraints(): Constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    fun buildWorkRequest(): PeriodicWorkRequest =
        PeriodicWorkRequestBuilder<LibraryUpdateWorker>(REPEAT_INTERVAL_DAYS, TimeUnit.DAYS)
            .setConstraints(buildConstraints())
            .build()

    fun scheduleWeekly(context: Context) {
        try {
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                EXISTING_WORK_POLICY,
                buildWorkRequest()
            )
            Log.i(TAG, "weekly_library_update_scheduled interval_days=$REPEAT_INTERVAL_DAYS")
        } catch (e: IllegalStateException) {
            Log.w(TAG, "weekly_library_update_schedule_skipped reason=${e.javaClass.simpleName}")
        }
    }
}
