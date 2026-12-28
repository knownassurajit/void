package com.knownassurajit.app.launcher.voidlauncher.helper

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs

class MyAccessibilityService : AccessibilityService() {

    private val systemActionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ScreenLockHelper.ACTION_LOCK_SCREEN -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        val ok = performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
                        Log.i(TAG, "lock_screen_executed ok=$ok")
                    }
                }
                SystemPanelHelper.ACTION_EXPAND_NOTIFICATIONS -> {
                    val ok = performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
                    Log.i(TAG, "expand_notifications_executed ok=$ok")
                }
                SystemPanelHelper.ACTION_EXPAND_QUICK_SETTINGS -> {
                    val ok = performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)
                    Log.i(TAG, "expand_quick_settings_executed ok=$ok")
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onServiceConnected() {
        super.onServiceConnected()
        Prefs.get(applicationContext).lockModeOn = true
        val filter = IntentFilter().apply {
            addAction(ScreenLockHelper.ACTION_LOCK_SCREEN)
            addAction(SystemPanelHelper.ACTION_EXPAND_NOTIFICATIONS)
            addAction(SystemPanelHelper.ACTION_EXPAND_QUICK_SETTINGS)
        }
        runCatching {
            ContextCompat.registerReceiver(
                this,
                systemActionReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }.onFailure {
            Log.w(TAG, "system_action_receiver_register_failed error=${it.javaClass.simpleName}")
        }
    }

    override fun onUnbind(intent: Intent?): Boolean {
        runCatching { unregisterReceiver(systemActionReceiver) }
        Prefs.get(applicationContext).lockModeOn = false
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) = Unit

    override fun onInterrupt() = Unit

    companion object {
        private const val TAG = "MyAccessibilityService"
    }
}