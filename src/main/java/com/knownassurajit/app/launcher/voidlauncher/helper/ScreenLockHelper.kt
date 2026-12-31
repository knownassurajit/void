package com.knownassurajit.app.launcher.voidlauncher.helper

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Log

/** Outcome of a Home screen lock request. */
enum class ScreenLockResult {
    LOCKED,
    NEEDS_ACCESSIBILITY,
    UNSUPPORTED_API,
}

/**
 * Cross-process safe screen locking helper.
 *
 * Uses [MyAccessibilityService] (`GLOBAL_ACTION_LOCK_SCREEN`, API 28+), which preserves biometric
 * unlock (fingerprint/face) and removes the legacy `BIND_DEVICE_ADMIN` attack/scanner surface.
 */
object ScreenLockHelper {
    private const val TAG = "ScreenLockHelper"
    const val ACTION_LOCK_SCREEN = "com.knownassurajit.app.launcher.voidlauncher.action.LOCK_SCREEN"

    fun isAccessibilityLockEnabled(context: Context): Boolean {
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        val expected = ComponentName(context, MyAccessibilityService::class.java).flattenToString()
        val expectedShort = ComponentName(context, MyAccessibilityService::class.java).flattenToShortString()
        return enabledServices.split(':').any {
            it.equals(expected, ignoreCase = true) || it.equals(expectedShort, ignoreCase = true)
        }
    }

    /** Attempts to lock the device via Accessibility Service on API 28+. */
    fun lockScreen(context: Context): ScreenLockResult {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return ScreenLockResult.UNSUPPORTED_API
        }
        if (!isAccessibilityLockEnabled(context)) {
            return ScreenLockResult.NEEDS_ACCESSIBILITY
        }
        val intent = Intent(ACTION_LOCK_SCREEN).setPackage(context.packageName)
        context.sendBroadcast(intent)
        Log.i(TAG, "lock_screen_requested path=accessibility")
        return ScreenLockResult.LOCKED
    }

    fun accessibilitySettingsIntent(): Intent =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
