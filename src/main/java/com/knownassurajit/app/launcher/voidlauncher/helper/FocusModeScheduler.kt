package com.knownassurajit.app.launcher.voidlauncher.helper

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs

/**
 * Arms and cancels the single exact/inexact alarm driving scheduled Focus Mode transitions.
 *
 * Uses `setExactAndAllowWhileIdle` on API < 31 or when exact-alarm access is granted on API 31+,
 * falling back to `setAndAllowWhileIdle` otherwise (matching [NoteReminderScheduler]).
 */
object FocusModeScheduler {
    private const val TAG = "FocusModeScheduler"
    const val ACTION_FOCUS_TRANSITION = "com.knownassurajit.app.launcher.voidlauncher.action.FOCUS_TRANSITION"
    private const val REQUEST_CODE = 0xF0C0

    fun canUseExactAlarm(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    /**
     * Re-evaluates runtime Focus Mode state against wall-clock time, persists any expired
     * manual/suppression markers, notifies listeners, and schedules the next transition alarm.
     */
    fun syncAndSchedule(context: Context, nowMillis: Long = System.currentTimeMillis()): FocusEvaluation {
        val appContext = context.applicationContext
        val prefs = Prefs.get(appContext)
        val evaluation = prefs.syncFocusRuntimeState(nowMillis)
        FocusDndSync.apply(appContext, evaluation.isActive)
        val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return evaluation

        val triggerAt = evaluation.nextTransitionMillis
        if (triggerAt == null || triggerAt <= nowMillis) {
            cancel(appContext, alarmManager)
            return evaluation
        }

        val pending = PendingIntent.getBroadcast(
            appContext,
            REQUEST_CODE,
            transitionIntent(appContext),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val exact = NoteReminderScheduler.usesExactAlarm(
            Build.VERSION.SDK_INT,
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms(),
        )
        try {
            if (exact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } else {
                Log.i(TAG, "focus_schedule mode=inexact reason=exact_alarm_not_granted")
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "focus_schedule failed reason=${e.javaClass.simpleName}")
        }
        return evaluation
    }

    fun cancel(context: Context, alarmManager: AlarmManager? = context.getSystemService(AlarmManager::class.java)) {
        val pending = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            transitionIntent(context),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        alarmManager?.cancel(pending)
        pending.cancel()
    }

    private fun transitionIntent(context: Context): Intent =
        Intent(context, FocusModeReceiver::class.java).setAction(ACTION_FOCUS_TRANSITION)
}
