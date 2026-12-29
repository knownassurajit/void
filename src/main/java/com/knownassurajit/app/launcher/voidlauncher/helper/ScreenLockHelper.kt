package com.knownassurajit.app.launcher.voidlauncher.helper

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Log
import com.knownassurajit.app.launcher.voidlauncher.listener.DeviceAdmin

/** Outcome of a Home screen lock request. */
enum class ScreenLockResult {
    LOCKED,
    NEEDS_ACCESSIBILITY,
    NEEDS_DEVICE_ADMIN,
}

/**
 * Cross-process safe screen locking helper.
 *
 * On API 28+ prefers [MyAccessibilityService] (`GLOBAL_ACTION_LOCK_SCREEN`), which preserves
 * biometric unlock (fingerprint/face). Falls back to [DeviceAdmin] (`lockNow()`) on API 26–27.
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
        return enabledServices.split(':').any { it.equals(expected, ignoreCase = true) || it.equals(expectedShort, ignoreCase = true) }
    }

    fun isDeviceAdminActive(context: Context): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager ?: return false
        return dpm.isAdminActive(ComponentName(context, DeviceAdmin::class.java))
    }

    /** Attempts to lock the device; returns which setup screen to open when permission is missing. */
    fun lockScreen(context: Context): ScreenLockResult {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            if (!isAccessibilityLockEnabled(context)) {
                return ScreenLockResult.NEEDS_ACCESSIBILITY
            }
            val intent = Intent(ACTION_LOCK_SCREEN).setPackage(context.packageName)
            context.sendBroadcast(intent)
            Log.i(TAG, "lock_screen_requested path=accessibility")
            return ScreenLockResult.LOCKED
        }
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
            ?: return ScreenLockResult.NEEDS_DEVICE_ADMIN
        val admin = ComponentName(context, DeviceAdmin::class.java)
        if (!dpm.isAdminActive(admin)) {
            return ScreenLockResult.NEEDS_DEVICE_ADMIN
        }
        return try {
            dpm.lockNow()
            Log.i(TAG, "lock_screen_requested path=device_admin")
            ScreenLockResult.LOCKED
        } catch (e: SecurityException) {
            Log.w(TAG, "lock_screen_denied path=device_admin")
            ScreenLockResult.NEEDS_DEVICE_ADMIN
        }
    }

    fun accessibilitySettingsIntent(): Intent =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun deviceAdminSettingsIntent(context: Context): Intent =
        Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, ComponentName(context, DeviceAdmin::class.java))
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
}
