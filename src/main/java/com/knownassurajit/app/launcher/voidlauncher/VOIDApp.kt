package com.knownassurajit.app.launcher.voidlauncher

import android.app.Application
import android.os.Looper
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.knownassurajit.app.launcher.voidlauncher.data.NoteRepository
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs
import com.knownassurajit.app.launcher.voidlauncher.data.VoidDataStore
import com.knownassurajit.app.launcher.voidlauncher.helper.AppCacheManager
import com.knownassurajit.app.launcher.voidlauncher.helper.AppLifecycleState
import com.knownassurajit.app.launcher.voidlauncher.helper.FocusModeScheduler
import com.knownassurajit.app.launcher.voidlauncher.helper.PrivateSpaceHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.ScheduledBackupWorker
import com.knownassurajit.app.launcher.voidlauncher.helper.VoidBackgroundSyncWorker
import com.knownassurajit.app.launcher.voidlauncher.helper.VoidSyncLogger
import com.knownassurajit.app.launcher.voidlauncher.helper.WidgetCacheManager
import com.knownassurajit.app.launcher.voidlauncher.helper.usageStats.ScreenTimeRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class VOIDApp : Application(), DefaultLifecycleObserver {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super<Application>.onCreate()
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
        val appContext = applicationContext
        VoidSyncLogger.init(appContext)
        // Run Prefs init (including one-time lossless DataStore -> SharedPreferences recovery)
        // before starting async DataStore mirroring.
        Prefs.get(appContext)
        VoidDataStore.ensureStarted(appContext)

        // Critical cold-start seeding (Room + DataStore + Focus Mode alarms)
        appScope.launch {
            runCatching { VoidDataStore.warmUp(appContext) }
            runCatching { AppCacheManager.initializeCache(appContext) }
                .onFailure { Log.w(TAG, "app_cache_warmup_failed reason=${it.javaClass.simpleName}") }
            runCatching { NoteRepository.get(appContext).warmUp() }
                .onFailure { Log.w(TAG, "note_repo_warmup_failed reason=${it.javaClass.simpleName}") }
            runCatching { ScreenTimeRepository.warmUpFromRoom(appContext) }
                .onFailure { Log.w(TAG, "screen_time_warmup_failed reason=${it.javaClass.simpleName}") }
            runCatching { FocusModeScheduler.syncAndSchedule(appContext) }
                .onFailure { Log.w(TAG, "focus_schedule_warmup_failed reason=${it.javaClass.simpleName}") }
        }

        // Schedule periodic WorkManager background sync & configured SAF backup.
        appScope.launch {
            runCatching { VoidBackgroundSyncWorker.enqueue(appContext) }
            val prefs = Prefs.get(appContext)
            if (prefs.backupTreeUri.isNotBlank() && prefs.backupScheduleMode != "OFF") {
                runCatching { ScheduledBackupWorker.applySchedule(appContext, prefs.backupScheduleMode) }
            }
        }

        // Defer heavier binder-heavy warmups until the main thread goes idle after Home's first frame.
        Looper.myQueue().addIdleHandler {
            appScope.launch {
                runCatching { WidgetCacheManager.warmUp(appContext) }
                    .onFailure { Log.w(TAG, "widget_cache_warmup_failed reason=${it.javaClass.simpleName}") }
            }
            appScope.launch {
                runCatching { PrivateSpaceHelper.refreshState(appContext, Prefs.get(appContext)) }
                    .onFailure { Log.w(TAG, "private_space_warmup_failed reason=${it.javaClass.simpleName}") }
            }
            false
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        AppLifecycleState.isAppInForeground = true
    }

    override fun onStop(owner: LifecycleOwner) {
        AppLifecycleState.isAppInForeground = false
    }

    companion object {
        private const val TAG = "VOIDApp"
    }
}
