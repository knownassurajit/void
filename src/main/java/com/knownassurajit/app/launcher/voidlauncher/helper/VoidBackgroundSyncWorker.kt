package com.knownassurajit.app.launcher.voidlauncher.helper

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs
import com.knownassurajit.app.launcher.voidlauncher.helper.usageStats.ScreenTimeRepository
import java.util.concurrent.TimeUnit

/**
 * Periodic 6-hour background sync keeping Room caches, Private Space availability, Screen Time,
 * log retention (500 rows / 7-day TTL), and widget snapshot cache fresh—gated by
 * [VoidSyncLogger.gate] so unchanged datasets never trigger extra writes or UI recompositions.
 */
class VoidBackgroundSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val startedMs = System.currentTimeMillis()
        return try {
            val ctx = applicationContext
            VoidSyncLogger.init(ctx)
            AppCacheManager.syncCache(ctx)
            WidgetCacheManager.refresh(ctx)
            PrivateSpaceHelper.refreshState(ctx, Prefs.get(ctx))
            ScreenTimeRepository.refresh(ctx, force = false)
            VoidSyncLogger.prune(ctx)
            val allocated = WidgetCacheLogic.parseWidgetIdMap(Prefs.get(ctx).widgetAllocatedIds)
            WidgetImageCache.pruneExpiredSnapshots(ctx, allocated.values.toSet())
            VoidSyncLogger.record(
                source = "bg_sync",
                status = SyncLogStatus.UPDATED,
                durationMs = System.currentTimeMillis() - startedMs,
                summary = "periodic_6h_ok",
            )
            Result.success()
        } catch (e: Exception) {
            VoidSyncLogger.record(
                source = "bg_sync",
                status = SyncLogStatus.ERROR,
                durationMs = System.currentTimeMillis() - startedMs,
                summary = e.javaClass.simpleName,
            )
            Result.retry()
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "void_periodic_sync"
        private const val INTERVAL_HOURS = 6L

        fun enqueue(context: Context) {
            val request = PeriodicWorkRequestBuilder<VoidBackgroundSyncWorker>(
                INTERVAL_HOURS,
                TimeUnit.HOURS,
            )
                .setConstraints(
                    Constraints.Builder()
                        .setRequiresBatteryNotLow(true)
                        .build()
                )
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
