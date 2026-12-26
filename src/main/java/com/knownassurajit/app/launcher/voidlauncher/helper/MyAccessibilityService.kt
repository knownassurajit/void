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

    private val lockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != ScreenLockHelper.ACTION_LOCK_SCREEN) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val ok = performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
                Log.i(TAG, "lock_screen_executed ok=$ok")
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onServiceConnected() {
        super.onServiceConnected()
        Prefs.get(applicationContext).lockModeOn = true
        runCatching {
            ContextCompat.registerReceiver(
                this,
                lockReceiver,
                IntentFilter(ScreenLockHelper.ACTION_LOCK_SCREEN),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }.onFailure {
            Log.w(TAG, "lock_receiver_register_failed error=${it.javaClass.simpleName}")
        }
    }

    override fun onUnbind(intent: Intent?): Boolean {
        runCatching { unregisterReceiver(lockReceiver) }
        Prefs.get(applicationContext).lockModeOn = false
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) = Unit

    override fun onInterrupt() = Unit

    companion object {
        private const val TAG = "MyAccessibilityService"
    }
}