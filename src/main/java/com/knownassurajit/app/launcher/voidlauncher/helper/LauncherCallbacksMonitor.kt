package com.knownassurajit.app.launcher.voidlauncher.helper

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.UserHandle
import android.util.Log
import androidx.core.content.ContextCompat

/**
 * Native replacement for legacy `ACTION_PACKAGE_*` polling: registers [LauncherApps.Callback]
 * on a dedicated background [HandlerThread] plus profile-availability broadcasts so app installs,
 * suspensions, shortcut changes, and Android 15 Private Space lock/unlock events refresh caches
 * immediately without blocking the main thread.
 *
 * Bursty updates (such as Play Store batch updates) are coalesced within [DEBOUNCE_MS].
 */
class LauncherCallbacksMonitor(
    context: Context,
    private val onAppsChanged: () -> Unit,
    private val onProfilesChanged: () -> Unit,
) {
    private val appContext = context.applicationContext
    private val launcherApps = appContext.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
    private var handlerThread: HandlerThread? = null
    private var handler: Handler? = null
    private var registered = false

    @Volatile private var pendingApps = false
    @Volatile private var pendingProfiles = false

    private val flushRunnable = Runnable {
        val runApps = pendingApps
        val runProfiles = pendingProfiles
        pendingApps = false
        pendingProfiles = false
        if (runProfiles) onProfilesChanged()
        if (runApps) onAppsChanged()
    }

    private fun schedule(apps: Boolean = false, profiles: Boolean = false) {
        val h = handler ?: return
        if (apps) pendingApps = true
        if (profiles) pendingProfiles = true
        h.removeCallbacks(flushRunnable)
        h.postDelayed(flushRunnable, DEBOUNCE_MS)
    }

    private val launcherCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
            schedule(apps = true, profiles = isProfileChange(user))
        }

        override fun onPackageAdded(packageName: String?, user: UserHandle?) {
            schedule(apps = true, profiles = isProfileChange(user))
        }

        override fun onPackageChanged(packageName: String?, user: UserHandle?) {
            schedule(apps = true, profiles = isProfileChange(user))
        }

        override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
            schedule(apps = true, profiles = isProfileChange(user))
        }

        override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
            schedule(apps = true, profiles = isProfileChange(user))
        }

        override fun onPackagesSuspended(packageNames: Array<out String>?, user: UserHandle?) {
            schedule(apps = true)
        }

        override fun onPackagesUnsuspended(packageNames: Array<out String>?, user: UserHandle?) {
            schedule(apps = true)
        }

        override fun onShortcutsChanged(
            packageName: String,
            shortcuts: MutableList<ShortcutInfo>,
            user: UserHandle,
        ) {
            schedule(apps = true)
        }
    }

    private val profileReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            schedule(apps = true, profiles = true)
        }
    }

    private fun isProfileChange(user: UserHandle?): Boolean =
        user != null && user != android.os.Process.myUserHandle()

    fun start() {
        if (registered) return
        val thread = HandlerThread("VoidLauncherCallbacks").apply { start() }
        val h = Handler(thread.looper)
        handlerThread = thread
        handler = h

        runCatching {
            launcherApps?.registerCallback(launcherCallback, h)
        }.onFailure {
            Log.w(TAG, "launcher_callback_register_failed reason=${it.javaClass.simpleName}")
        }

        val profileFilter = IntentFilter().apply {
            addAction(Intent.ACTION_MANAGED_PROFILE_AVAILABLE)
            addAction(Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE)
            addAction(Intent.ACTION_MANAGED_PROFILE_UNLOCKED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                addAction(Intent.ACTION_PROFILE_AVAILABLE)
                addAction(Intent.ACTION_PROFILE_UNAVAILABLE)
            }
        }
        runCatching {
            ContextCompat.registerReceiver(
                appContext,
                profileReceiver,
                profileFilter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }.onFailure {
            Log.w(TAG, "profile_receiver_register_failed reason=${it.javaClass.simpleName}")
        }
        registered = true
    }

    fun stop() {
        if (!registered) return
        registered = false
        handler?.removeCallbacksAndMessages(null)
        runCatching { launcherApps?.unregisterCallback(launcherCallback) }
        runCatching { appContext.unregisterReceiver(profileReceiver) }
        handlerThread?.quitSafely()
        handlerThread = null
        handler = null
    }

    private companion object {
        const val TAG = "LauncherCallbacksMon"
        const val DEBOUNCE_MS = 250L
    }
}
