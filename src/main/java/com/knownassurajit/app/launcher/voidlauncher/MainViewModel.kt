package com.knownassurajit.app.launcher.voidlauncher

import android.app.ActivityOptions
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherApps
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.os.UserHandle
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.knownassurajit.app.launcher.voidlauncher.data.AppModel
import com.knownassurajit.app.launcher.voidlauncher.data.Constants
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs
import com.knownassurajit.app.launcher.voidlauncher.helper.SingleLiveEvent
import com.knownassurajit.app.launcher.voidlauncher.helper.formattedTimeSpent
import com.knownassurajit.app.launcher.voidlauncher.helper.getAppsList
import com.knownassurajit.app.launcher.voidlauncher.helper.hasBeenMinutes
import com.knownassurajit.app.launcher.voidlauncher.helper.isPackageInstalled
import com.knownassurajit.app.launcher.voidlauncher.helper.isVoidDefault
import com.knownassurajit.app.launcher.voidlauncher.helper.showToast
import com.knownassurajit.app.launcher.voidlauncher.helper.usageStats.EventLogWrapper
import com.knownassurajit.app.launcher.voidlauncher.ui.gesture.LaunchAnimation
import com.knownassurajit.app.launcher.voidlauncher.ui.gesture.launchAnimation
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.PanelEdge
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

/**
 * Side-effect ViewModel. Owns app-launching, home/swipe slot persistence, screen-time
 * aggregation, and other one-shot actions. Exposes LiveData for legacy interop.
 *
 * State observation lives in [MainUiViewModel] (StateFlow). Do not migrate side-effect
 * methods here into [MainUiViewModel] — keeping side effects out of the UI state holder
 * preserves CLAUDE.md's "Never place business logic in UI" rule.
 */
class MainViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val appContext by lazy { application.applicationContext }
    private val prefs = Prefs.get(appContext)

    val firstOpen = MutableLiveData<Boolean>()
    val refreshHome = MutableLiveData<Boolean>()
    val toggleDateTime = MutableLiveData<Unit>()
    val updateSwipeApps = MutableLiveData<Any>()
    val appList = MutableLiveData<List<AppModel>?>()
    val hiddenApps = MutableLiveData<List<AppModel>?>()
    val isVoidDefault = MutableLiveData<Boolean>()
    val launcherResetFailed = MutableLiveData<Boolean>()
    val homeAppAlignment = MutableLiveData<Int>()
    val screenTimeValue = MutableLiveData<String>()

    val showDialog = SingleLiveEvent<String>()
    val checkForMessages = SingleLiveEvent<Unit?>()
    val resetLauncherLiveData = SingleLiveEvent<Unit?>()

    fun selectedApp(
        appModel: AppModel,
        flag: Int,
    ) {
        when (flag) {
            Constants.FLAG_LAUNCH_APP -> {
                when (appModel) {
                    is AppModel.PinnedShortcut -> launchShortcut(appModel)
                    is AppModel.App -> launchApp(appModel.appPackage, appModel.activityClassName, appModel.user)
                }
            }

            Constants.FLAG_HIDDEN_APPS -> {
                if (appModel is AppModel.App) {
                    launchApp(appModel.appPackage, appModel.activityClassName, appModel.user)
                }
            }

            Constants.FLAG_SET_HOME_APP_1 -> saveHomeApp(appModel, 1)
            Constants.FLAG_SET_HOME_APP_2 -> saveHomeApp(appModel, 2)
            Constants.FLAG_SET_HOME_APP_3 -> saveHomeApp(appModel, 3)
            Constants.FLAG_SET_HOME_APP_4 -> saveHomeApp(appModel, 4)
            Constants.FLAG_SET_HOME_APP_5 -> saveHomeApp(appModel, 5)
            Constants.FLAG_SET_HOME_APP_6 -> saveHomeApp(appModel, 6)
            Constants.FLAG_SET_HOME_APP_7 -> saveHomeApp(appModel, 7)
            Constants.FLAG_SET_HOME_APP_8 -> saveHomeApp(appModel, 8)
            Constants.FLAG_SET_HOME_APP_9 -> saveHomeApp(appModel, 9)
            Constants.FLAG_SET_HOME_APP_10 -> saveHomeApp(appModel, 10)

            Constants.FLAG_SET_SWIPE_LEFT_APP -> saveSwipeApp(appModel, isLeft = true)
            Constants.FLAG_SET_SWIPE_RIGHT_APP -> saveSwipeApp(appModel, isLeft = false)
            Constants.FLAG_SET_CLOCK_APP -> saveClockApp(appModel)
            Constants.FLAG_SET_CALENDAR_APP -> saveCalendarApp(appModel)
        }
    }

    private fun launchShortcut(appModel: AppModel.PinnedShortcut) {
        val launcher = appContext.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        val query =
            LauncherApps.ShortcutQuery().apply {
                setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
            }
        launcher
            .getShortcuts(query, appModel.user)
            ?.find { it.id == appModel.shortcutId }
            ?.let { shortcut ->
                launcher.startShortcut(shortcut, null, null)
            }
    }

    private fun saveHomeApp(
        appModel: AppModel,
        position: Int,
    ) {
        when (appModel) {
            is AppModel.App -> {
                prefs.setAppAtLocation(
                    location = position,
                    appName = appModel.appLabel,
                    appPackage = appModel.appPackage,
                    appClassName = appModel.activityClassName,
                    appUser = appModel.user.toString(),
                    isShortcut = false,
                    shortcutId = "",
                )
            }

            is AppModel.PinnedShortcut -> {
                prefs.setAppAtLocation(
                    location = position,
                    appName = appModel.appLabel,
                    appPackage = appModel.appPackage,
                    appClassName = null,
                    appUser = appModel.user.toString(),
                    isShortcut = true,
                    shortcutId = appModel.shortcutId,
                )
            }
        }
        refreshHome(false)
    }

    private fun saveSwipeApp(
        appModel: AppModel,
        isLeft: Boolean,
    ) {
        when (appModel) {
            is AppModel.App -> {
                if (isLeft) {
                    prefs.appNameSwipeLeft = appModel.appLabel
                    prefs.appPackageSwipeLeft = appModel.appPackage
                    prefs.appUserSwipeLeft = appModel.user.toString()
                    prefs.appActivityClassNameSwipeLeft = appModel.activityClassName
                    prefs.isShortcutSwipeLeft = false
                    prefs.shortcutIdSwipeLeft = ""
                } else {
                    prefs.appNameSwipeRight = appModel.appLabel
                    prefs.appPackageSwipeRight = appModel.appPackage
                    prefs.appUserSwipeRight = appModel.user.toString()
                    prefs.appActivityClassNameRight = appModel.activityClassName
                    prefs.isShortcutSwipeRight = false
                    prefs.shortcutIdSwipeRight = ""
                }
            }

            is AppModel.PinnedShortcut -> {
                if (isLeft) {
                    prefs.appNameSwipeLeft = appModel.appLabel
                    prefs.appPackageSwipeLeft = appModel.appPackage
                    prefs.appUserSwipeLeft = appModel.user.toString()
                    prefs.appActivityClassNameSwipeLeft = null
                    prefs.isShortcutSwipeLeft = true
                    prefs.shortcutIdSwipeLeft = appModel.shortcutId
                } else {
                    prefs.appNameSwipeRight = appModel.appLabel
                    prefs.appPackageSwipeRight = appModel.appPackage
                    prefs.appUserSwipeRight = appModel.user.toString()
                    prefs.appActivityClassNameRight = null
                    prefs.isShortcutSwipeRight = true
                    prefs.shortcutIdSwipeRight = appModel.shortcutId
                }
            }
        }
        updateSwipeApps()
    }

    private fun saveClockApp(appModel: AppModel) {
        if (appModel is AppModel.App) {
            prefs.clockAppPackage = appModel.appPackage
            prefs.clockAppUser = appModel.user.toString()
            prefs.clockAppClassName = appModel.activityClassName
        }
    }

    private fun saveCalendarApp(appModel: AppModel) {
        if (appModel is AppModel.App) {
            prefs.calendarAppPackage = appModel.appPackage
            prefs.calendarAppUser = appModel.user.toString()
            prefs.calendarAppClassName = appModel.activityClassName
        }
    }

    fun firstOpen(value: Boolean) {
        firstOpen.postValue(value)
    }

    fun refreshHome(appCountUpdated: Boolean) {
        refreshHome.value = appCountUpdated
    }

    fun toggleDateTime() {
        toggleDateTime.postValue(Unit)
    }

    private fun updateSwipeApps() {
        updateSwipeApps.postValue(Unit)
    }

    /**
     * Launches the app a Home swipe is bound to. The window animation comes in from [enterFrom], the
     * edge the swipe brings content in from (the left swipe action: from the left, with the finger
     * moving right), so the app follows the swipe the way the panels do, on the Android versions
     * that play a custom launch animation (see [LaunchAnimation.playsOn]).
     *
     * Only the package is stored for a swipe app. The activity is its primary launcher activity,
     * the one `getLaunchIntentForPackage` returns (as the swipe did before it went through
     * [launchApp]), not the last of several launcher entries that [launchApp] picks for a hidden
     * app; the launcher list decides only when the package manager has no launch intent. It runs in
     * the current user.
     *
     * Returns whether the launch started; a failure has already been shown as a message.
     */
    fun launchSwipeApp(
        packageName: String,
        enterFrom: PanelEdge,
    ): Boolean {
        val primaryActivity =
            appContext.packageManager
                .getLaunchIntentForPackage(packageName)
                ?.component
                ?.className
        return launchApp(packageName, primaryActivity, Process.myUserHandle(), enterFrom)
    }

    private fun launchApp(
        packageName: String,
        activityClassName: String?,
        userHandle: UserHandle,
        enterFrom: PanelEdge? = null,
    ): Boolean {
        val launcher = appContext.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        val activityInfo = launcher.getActivityList(packageName, userHandle)

        val component =
            if (activityClassName.isNullOrBlank()) {
                // activityClassName will be null for hidden apps (and for a swipe app without a launch intent).
                when (activityInfo.size) {
                    0 -> {
                        Log.w(TAG, "app_launch_failed reason=no_launcher_activity")
                        appContext.showToast(appContext.getString(R.string.app_not_found))
                        return false
                    }

                    1 -> ComponentName(packageName, activityInfo[0].name)
                    else -> ComponentName(packageName, activityInfo[activityInfo.size - 1].name)
                }
            } else {
                ComponentName(packageName, activityClassName)
            }

        val opts = swipeLaunchOptions(enterFrom)

        try {
            launcher.startMainActivity(component, userHandle, null, opts)
            return true
        } catch (e: Exception) {
            Log.w(TAG, "app_launch_failed stage=initial reason=${e.javaClass.simpleName}")
            // Stored activity class may be stale (e.g. app updated its launcher activity).
            // Re-resolve from the package and retry.
            if (!activityClassName.isNullOrBlank() && activityInfo.isNotEmpty()) {
                Log.w(TAG, "app_launch_retry stage=resolved_component")
                val freshComponent = ComponentName(packageName, activityInfo[0].name)
                try {
                    launcher.startMainActivity(freshComponent, userHandle, null, opts)
                    return true // success after re-resolve
                } catch (_: Exception) {
                    // fall through to next fallback
                }
            }
            // Final fallback: try with own user handle
            Log.w(TAG, "app_launch_retry stage=own_user")
            try {
                launcher.startMainActivity(component, Process.myUserHandle(), null, opts)
                return true
            } catch (e2: Exception) {
                Log.w(TAG, "app_launch_failed stage=final reason=${e2.javaClass.simpleName}")
                appContext.showToast(appContext.getString(R.string.unable_to_open_app))
                return false
            }
        }
    }

    /**
     * The window animation of an app that a swipe launches: it slides in from the edge the swipe
     * brought it from while Home leaves the same way (the system plays it: see [LaunchAnimation]).
     * `null` is the default animation: a tap, or an Android version that ignores a custom animation
     * for a launch that opens a new task (12 and later).
     */
    private fun swipeLaunchOptions(enterFrom: PanelEdge?): Bundle? {
        val animation = enterFrom?.launchAnimation() ?: return null
        if (!LaunchAnimation.playsOn(Build.VERSION.SDK_INT)) {
            Log.d(TAG, "launch_animation_skipped reason=task_transition sdk=${Build.VERSION.SDK_INT}")
            return null
        }
        return ActivityOptions.makeCustomAnimation(appContext, animation.enter, animation.exit).toBundle()
    }

    fun getAppList(includeHiddenApps: Boolean = false) {
        viewModelScope.launch {
            val apps = getAppsList(appContext, prefs, includeRegularApps = true, includeHiddenApps)
            appList.value = apps
        }
    }

    fun getHiddenApps() {
        viewModelScope.launch {
            hiddenApps.value =
                getAppsList(appContext, prefs, includeRegularApps = false, includeHiddenApps = true)
        }
    }

    fun isVoidDefault() {
        isVoidDefault.value = isVoidDefault(appContext)
    }

    fun updateHomeAlignment(gravity: Int) {
        prefs.homeAlignment = gravity
        homeAppAlignment.value = prefs.homeAlignment
    }

    fun getTodaysScreenTime() {
        if (prefs.screenTimeLastUpdated.hasBeenMinutes(1).not()) return

        val eventLogWrapper =
            EventLogWrapper(
                appContext,
            )
        // Start of today in millis
        val startTime =
            LocalDate
                .now()
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        val endTime = System.currentTimeMillis()

        val timeSpent =
            eventLogWrapper.aggregateSimpleUsageStats(
                eventLogWrapper.aggregateForegroundStats(
                    eventLogWrapper.getForegroundStatsByTimestamps(startTime, endTime),
                ),
            )
        val viewTimeSpent = appContext.formattedTimeSpent(timeSpent)
        val unlocks = eventLogWrapper.getScreenUnlocks(startTime, endTime)
        val text = if (unlocks > 0) "$viewTimeSpent • $unlocks unlocks" else viewTimeSpent

        screenTimeValue.postValue(text)
        prefs.screenTimeLastUpdated = endTime
    }

    fun setDefaultClockApp() {
        viewModelScope.launch {
            try {
                Constants.CLOCK_APP_PACKAGES.firstOrNull { appContext.isPackageInstalled(it) }?.let { packageName ->
                    appContext.packageManager.getLaunchIntentForPackage(packageName)?.component?.className?.let {
                        prefs.clockAppPackage = packageName
                        prefs.clockAppClassName = it
                        prefs.clockAppUser =
                            android.os.Process
                                .myUserHandle()
                                .toString()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "setDefaultClockApp_failed reason=${e.javaClass.simpleName}")
            }
        }
    }

    private companion object {
        const val TAG = "MainViewModel"
    }
}
