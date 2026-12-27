package com.knownassurajit.app.launcher.voidlauncher

import android.app.Application
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.knownassurajit.app.launcher.voidlauncher.data.NoteRepository
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs
import com.knownassurajit.app.launcher.voidlauncher.helper.AppCacheManager
import com.knownassurajit.app.launcher.voidlauncher.helper.AppLifecycleState
import com.knownassurajit.app.launcher.voidlauncher.helper.FocusModeScheduler
import com.knownassurajit.app.launcher.voidlauncher.helper.PrivateSpaceHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.WidgetCacheManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class VOIDApp : Application(), DefaultLifecycleObserver {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super<Application>.onCreate()
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
        warmUpCaches()
    }

    private fun warmUpCaches() {
        val appContext = applicationContext
        appScope.launch {
            runCatching { AppCacheManager.initializeCache(appContext) }
                .onFailure { Log.w(TAG, "app_cache_warmup_failed reason=${it.javaClass.simpleName}") }
        }
        appScope.launch {
            runCatching { WidgetCacheManager.warmUp(appContext) }
                .onFailure { Log.w(TAG, "widget_cache_warmup_failed reason=${it.javaClass.simpleName}") }
        }
        appScope.launch {
            runCatching { PrivateSpaceHelper.refreshState(appContext, Prefs.get(appContext)) }
                .onFailure { Log.w(TAG, "private_space_warmup_failed reason=${it.javaClass.simpleName}") }
        }
        appScope.launch {
            runCatching { NoteRepository.get(appContext).warmUp() }
                .onFailure { Log.w(TAG, "note_repo_warmup_failed reason=${it.javaClass.simpleName}") }
        }
        appScope.launch {
            runCatching { FocusModeScheduler.syncAndSchedule(appContext) }
                .onFailure { Log.w(TAG, "focus_schedule_warmup_failed reason=${it.javaClass.simpleName}") }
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
