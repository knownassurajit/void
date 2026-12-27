package com.knownassurajit.app.launcher.voidlauncher.helper

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/** Receives scheduled Focus Mode alarms plus boot, time, timezone, and exact-alarm grant events. */
class FocusModeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val allowed = action == FocusModeScheduler.ACTION_FOCUS_TRANSITION ||
            action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        if (!allowed) return
        Log.i(TAG, "focus_receiver_sync action=$action")
        FocusModeScheduler.syncAndSchedule(context)
    }

    companion object {
        private const val TAG = "FocusModeReceiver"
    }
}
