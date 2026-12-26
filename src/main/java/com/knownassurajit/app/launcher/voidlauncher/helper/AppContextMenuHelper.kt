package com.knownassurajit.app.launcher.voidlauncher.helper

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.util.Log
import com.knownassurajit.app.launcher.voidlauncher.BuildConfig
import com.knownassurajit.app.launcher.voidlauncher.data.AppModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class AppContextActionId {
    HIDE_APP,
    APP_INFO,
    NOTIFICATIONS,
    BUBBLES,
    PAUSE_APP,
    OPEN_BY_DEFAULT,
    APP_LANGUAGE,
    WIDGETS,
    REMOVE_SHORTCUT,
    UNINSTALL,
}

data class AppContextMenuCapabilities(
    val sdkInt: Int,
    val isPrivateProfile: Boolean,
    val isPinnedShortcut: Boolean,
    val isSelfPackage: Boolean,
    val isSystemApp: Boolean,
    val isPackageSuspended: Boolean,
    val canQueryShortcuts: Boolean,
    val hasAppWidgets: Boolean,
    val canResolveBubbleSettings: Boolean,
    val canResolveUsageSettings: Boolean,
    val canResolveOpenByDefault: Boolean,
    val canResolveLocaleSettings: Boolean,
)

object AppContextMenuHelper {
    private const val TAG = "AppContextMenuHelper"

    fun resolveActions(capabilities: AppContextMenuCapabilities): List<AppContextActionId> = buildList {
        if (!capabilities.isPrivateProfile && !capabilities.isSelfPackage) {
            add(AppContextActionId.HIDE_APP)
        }
        add(AppContextActionId.APP_INFO)
        if (FeatureAvailability.isAppNotificationSettingsAvailable(capabilities.sdkInt) &&
            !capabilities.isPrivateProfile &&
            !capabilities.isPinnedShortcut
        ) {
            add(AppContextActionId.NOTIFICATIONS)
        }
        if (FeatureAvailability.isAppBubbleSettingsSupported(capabilities.sdkInt) &&
            !capabilities.isPrivateProfile &&
            !capabilities.isPinnedShortcut &&
            capabilities.canResolveBubbleSettings
        ) {
            add(AppContextActionId.BUBBLES)
        }
        if (FeatureAvailability.isAppPauseSupported(capabilities.sdkInt) &&
            !capabilities.isPrivateProfile &&
            !capabilities.isPinnedShortcut &&
            capabilities.canResolveUsageSettings
        ) {
            add(AppContextActionId.PAUSE_APP)
        }
        if (FeatureAvailability.isOpenByDefaultSupported(capabilities.sdkInt) &&
            !capabilities.isPrivateProfile &&
            !capabilities.isPinnedShortcut &&
            capabilities.canResolveOpenByDefault
        ) {
            add(AppContextActionId.OPEN_BY_DEFAULT)
        }
        if (FeatureAvailability.isAppLanguageSupported(capabilities.sdkInt) &&
            !capabilities.isPrivateProfile &&
            !capabilities.isPinnedShortcut &&
            capabilities.canResolveLocaleSettings
        ) {
            add(AppContextActionId.APP_LANGUAGE)
        }
        if (!capabilities.isPrivateProfile &&
            !capabilities.isPinnedShortcut &&
            capabilities.hasAppWidgets
        ) {
            add(AppContextActionId.WIDGETS)
        }
        if (capabilities.isPinnedShortcut) {
            add(AppContextActionId.REMOVE_SHORTCUT)
        }
        if (!capabilities.isPrivateProfile &&
            !capabilities.isPinnedShortcut &&
            !capabilities.isSystemApp &&
            !capabilities.isSelfPackage
        ) {
            add(AppContextActionId.UNINSTALL)
        }
    }

    fun baseCapabilities(
        context: Context,
        app: AppModel,
        isPrivateProfile: Boolean,
        sdkInt: Int = Build.VERSION.SDK_INT,
    ): AppContextMenuCapabilities = AppContextMenuCapabilities(
        sdkInt = sdkInt,
        isPrivateProfile = isPrivateProfile,
        isPinnedShortcut = app is AppModel.PinnedShortcut,
        isSelfPackage = isSelfPackage(context, app.appPackage),
        isSystemApp = false,
        isPackageSuspended = false,
        canQueryShortcuts = false,
        hasAppWidgets = false,
        canResolveBubbleSettings = false,
        canResolveUsageSettings = false,
        canResolveOpenByDefault = false,
        canResolveLocaleSettings = false,
    )

    suspend fun resolveCapabilities(
        context: Context,
        app: AppModel,
        hasAppWidgets: Boolean,
        isPrivateProfile: Boolean,
    ): AppContextMenuCapabilities = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val isPinnedShortcut = app is AppModel.PinnedShortcut
        val isSelf = isSelfPackage(appContext, app.appPackage)
        val isSystem = if (isPinnedShortcut || isPrivateProfile) {
            false
        } else {
            appContext.isSystemApp(app.appPackage)
        }
        val isSuspended = if (
            !isPrivateProfile &&
            !isPinnedShortcut &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        ) {
            runCatching { appContext.packageManager.isPackageSuspended(app.appPackage) }
                .getOrDefault(false)
        } else {
            false
        }
        val canQueryShortcuts = !isPinnedShortcut &&
            FeatureAvailability.canQueryAppShortcuts(appContext)
        val pkg = app.appPackage
        val uid = if (!isPrivateProfile && !isPinnedShortcut) resolveAppUid(appContext, pkg) else null

        AppContextMenuCapabilities(
            sdkInt = Build.VERSION.SDK_INT,
            isPrivateProfile = isPrivateProfile,
            isPinnedShortcut = isPinnedShortcut,
            isSelfPackage = isSelf,
            isSystemApp = isSystem,
            isPackageSuspended = isSuspended,
            canQueryShortcuts = canQueryShortcuts,
            hasAppWidgets = !isPrivateProfile && !isPinnedShortcut && hasAppWidgets,
            canResolveBubbleSettings = !isPrivateProfile && !isPinnedShortcut &&
                canResolve(appContext, buildBubbleSettingsIntent(pkg, uid)),
            canResolveUsageSettings = !isPrivateProfile && !isPinnedShortcut &&
                canResolve(appContext, buildUsageSettingsIntent(pkg)),
            canResolveOpenByDefault = !isPrivateProfile && !isPinnedShortcut &&
                canResolve(appContext, buildOpenByDefaultIntent(pkg)),
            canResolveLocaleSettings = !isPrivateProfile && !isPinnedShortcut &&
                canResolve(appContext, buildAppLocaleSettingsIntent(pkg)),
        )
    }

    suspend fun loadAppShortcuts(
        context: Context,
        app: AppModel,
        limit: Int = 4,
    ): List<ShortcutInfo> = withContext(Dispatchers.IO) {
        if (app is AppModel.PinnedShortcut) return@withContext emptyList()
        val appContext = context.applicationContext
        if (!FeatureAvailability.canQueryAppShortcuts(appContext)) return@withContext emptyList()
        val launcherApps = appContext.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            ?: return@withContext emptyList()
        val query = LauncherApps.ShortcutQuery().apply {
            setPackage(app.appPackage)
            setQueryFlags(
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
            )
        }
        try {
            launcherApps.getShortcuts(query, app.user)
                ?.filter { it.isEnabled }
                ?.sortedBy { it.rank }
                ?.take(limit)
                ?: emptyList()
        } catch (e: SecurityException) {
            Log.w(TAG, "shortcuts_query_denied reason=${e.javaClass.simpleName}")
            emptyList()
        } catch (e: IllegalStateException) {
            Log.w(TAG, "shortcuts_query_unavailable reason=${e.javaClass.simpleName}")
            emptyList()
        } catch (e: Exception) {
            Log.w(TAG, "shortcuts_query_failed reason=${e.javaClass.simpleName}")
            emptyList()
        }
    }

    fun launchShortcut(context: Context, shortcut: ShortcutInfo): Boolean {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            ?: return false
        return try {
            launcherApps.startShortcut(shortcut, null, null)
            true
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "shortcut_launch_failed reason=${e.javaClass.simpleName}")
            false
        } catch (e: SecurityException) {
            Log.w(TAG, "shortcut_launch_denied reason=${e.javaClass.simpleName}")
            false
        } catch (e: IllegalStateException) {
            Log.w(TAG, "shortcut_launch_unavailable reason=${e.javaClass.simpleName}")
            false
        }
    }

    fun buildAppInfoIntent(packageName: String): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun buildNotificationSettingsIntent(packageName: String): Intent =
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun buildBubbleSettingsIntent(packageName: String, appUid: Int? = null): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return Intent(Settings.ACTION_APP_NOTIFICATION_BUBBLE_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            if (appUid != null && appUid >= 0) {
                putExtra(Intent.EXTRA_UID, appUid)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildUsageSettingsIntent(packageName: String): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return Intent(Settings.ACTION_APP_USAGE_SETTINGS).apply {
            putExtra(Intent.EXTRA_PACKAGE_NAME, packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildOpenByDefaultIntent(packageName: String): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        return Intent(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildAppLocaleSettingsIntent(packageName: String): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        return Intent(Settings.ACTION_APP_LOCALE_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildUninstallIntent(packageName: String): Intent =
        Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun openAppInfo(context: Context, app: AppModel): Boolean {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        val component = resolveComponentName(launcherApps, app)
        if (launcherApps != null && component != null) {
            try {
                launcherApps.startAppDetailsActivity(component, app.user, null, null)
                return true
            } catch (e: ActivityNotFoundException) {
                Log.w(TAG, "app_info_launcher_apps_failed reason=${e.javaClass.simpleName}")
            } catch (e: SecurityException) {
                Log.w(TAG, "app_info_launcher_apps_denied reason=${e.javaClass.simpleName}")
            }
        }
        return if (app.user == Process.myUserHandle()) {
            launchIntentSafely(context, buildAppInfoIntent(app.appPackage), AppContextActionId.APP_INFO)
        } else {
            false
        }
    }

    fun launchAction(
        context: Context,
        action: AppContextActionId,
        app: AppModel,
    ): Boolean {
        val pkg = app.appPackage
        return when (action) {
            AppContextActionId.APP_INFO -> openAppInfo(context, app)
            AppContextActionId.NOTIFICATIONS ->
                launchIntentSafely(context, buildNotificationSettingsIntent(pkg), action)
            AppContextActionId.BUBBLES -> {
                val uid = resolveAppUid(context, pkg)
                val intent = buildBubbleSettingsIntent(pkg, uid) ?: return false
                launchIntentSafely(context, intent, action)
            }
            AppContextActionId.PAUSE_APP -> {
                val intent = buildUsageSettingsIntent(pkg) ?: return false
                launchIntentSafely(context, intent, action)
            }
            AppContextActionId.OPEN_BY_DEFAULT -> {
                val intent = buildOpenByDefaultIntent(pkg) ?: return false
                launchIntentSafely(context, intent, action)
            }
            AppContextActionId.APP_LANGUAGE -> {
                val intent = buildAppLocaleSettingsIntent(pkg) ?: return false
                launchIntentSafely(context, intent, action)
            }
            AppContextActionId.UNINSTALL ->
                launchIntentSafely(context, buildUninstallIntent(pkg), action)
            AppContextActionId.HIDE_APP,
            AppContextActionId.WIDGETS,
            AppContextActionId.REMOVE_SHORTCUT -> false
        }
    }

    private fun resolveComponentName(launcherApps: LauncherApps?, app: AppModel): ComponentName? {
        if (app is AppModel.App && !app.activityClassName.isNullOrBlank()) {
            return ComponentName(app.appPackage, app.activityClassName)
        }
        if (launcherApps == null) return null
        return runCatching {
            launcherApps.getActivityList(app.appPackage, app.user).firstOrNull()?.componentName
        }.getOrNull()
    }

    private fun resolveAppUid(context: Context, packageName: String): Int? =
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getApplicationInfo(
                    packageName,
                    PackageManager.ApplicationInfoFlags.of(0)
                ).uid
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getApplicationInfo(packageName, 0).uid
            }
        }.getOrNull()

    private fun canResolve(context: Context, intent: Intent?): Boolean {
        if (intent == null) return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.resolveActivity(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                ) != null
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY) != null
            }
        }.getOrDefault(false)
    }

    private fun launchIntentSafely(
        context: Context,
        intent: Intent,
        action: AppContextActionId,
    ): Boolean = try {
        context.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        Log.w(TAG, "app_action_unavailable action=${action.name} reason=${e.javaClass.simpleName}")
        false
    } catch (e: SecurityException) {
        Log.w(TAG, "app_action_denied action=${action.name} reason=${e.javaClass.simpleName}")
        false
    }

    private fun isSelfPackage(context: Context, packageName: String): Boolean =
        packageName == context.packageName || packageName == BuildConfig.APPLICATION_ID
}
