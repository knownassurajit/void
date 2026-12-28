package com.knownassurajit.app.launcher.voidlauncher.helper

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * Single public-API-first helper for expanding system panels (Notification shade / Quick Settings).
 *
 * When [MyAccessibilityService] is enabled, dispatches an intra-package broadcast triggering
 * `AccessibilityService.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS / QUICK_SETTINGS)` —
 * avoiding private-API reflection altogether. Falls back to cached reflection on
 * `StatusBarManager.expandNotificationsPanel` only when Accessibility Service is not enabled.
 */
object SystemPanelHelper {
    private const val TAG = "SystemPanelHelper"
    const val ACTION_EXPAND_NOTIFICATIONS = "com.knownassurajit.app.launcher.voidlauncher.action.EXPAND_NOTIFICATIONS"
    const val ACTION_EXPAND_QUICK_SETTINGS = "com.knownassurajit.app.launcher.voidlauncher.action.EXPAND_QUICK_SETTINGS"

    @Volatile private var resolved = false
    @Volatile private var expandMethod: java.lang.reflect.Method? = null

    fun expandNotifications(context: Context): Boolean {
        if (ScreenLockHelper.isAccessibilityLockEnabled(context)) {
            context.sendBroadcast(Intent(ACTION_EXPAND_NOTIFICATIONS).setPackage(context.packageName))
            return true
        }
        return invokeStatusBarFallback(context)
    }

    fun expandQuickSettings(context: Context): Boolean {
        if (ScreenLockHelper.isAccessibilityLockEnabled(context)) {
            context.sendBroadcast(Intent(ACTION_EXPAND_QUICK_SETTINGS).setPackage(context.packageName))
            return true
        }
        return invokeStatusBarFallback(context)
    }

    @SuppressLint("WrongConstant", "PrivateApi")
    private fun invokeStatusBarFallback(context: Context): Boolean {
        if (!resolved) synchronized(this) {
            if (!resolved) {
                expandMethod = try {
                    Class.forName("android.app.StatusBarManager")
                        .getMethod("expandNotificationsPanel")
                } catch (t: Throwable) {
                    Log.w(TAG, "status_bar_fallback_unavailable reason=${t.javaClass.simpleName}")
                    null
                }
                resolved = true
            }
        }
        val method = expandMethod ?: return false
        return try {
            method.invoke(context.getSystemService("statusbar"))
            true
        } catch (t: Throwable) {
            Log.w(TAG, "status_bar_fallback_failed reason=${t.javaClass.simpleName}")
            false
        }
    }
}
