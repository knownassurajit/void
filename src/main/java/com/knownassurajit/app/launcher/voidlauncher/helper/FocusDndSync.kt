package com.knownassurajit.app.launcher.voidlauncher.helper

import android.app.NotificationManager
import android.content.Context
import android.util.Log
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs

/**
 * Pure decision outcome for syncing Focus Mode with Android's system Do Not Disturb filter.
 */
data class DndSyncDecision(
    val setFilter: Int? = null,
    val savePreviousFilter: Int? = null,
    val clearSavedFilter: Boolean = false,
)

/**
 * Optional, strictly opt-in sync between Focus Mode and Android's Do Not Disturb
 * (`NotificationManager.setInterruptionFilter`), using only the public
 * `ACCESS_NOTIFICATION_POLICY` permission.
 *
 * Guarantees:
 * - Never touches DND unless [Prefs.focusModeSyncDnd] is true OR a previously saved filter needs
 *   restoring after disabling Focus Mode / sync.
 * - Never weakens an already-stricter manual DND state (e.g., `NONE` or `ALARMS`).
 * - Never overwrites a manual DND change made by the user while Focus Mode was active.
 */
object FocusDndSync {
    private const val TAG = "FocusDndSync"

    // Stable Android NotificationManager interruption filter values (JVM-testable without mocks).
    const val FILTER_ALL = 1       // INTERRUPTION_FILTER_ALL
    const val FILTER_PRIORITY = 2  // INTERRUPTION_FILTER_PRIORITY
    const val FILTER_NONE = 3      // INTERRUPTION_FILTER_NONE
    const val FILTER_ALARMS = 4    // INTERRUPTION_FILTER_ALARMS

    fun decide(
        syncEnabled: Boolean,
        hasPolicyAccess: Boolean,
        focusActive: Boolean,
        currentFilter: Int,
        savedPreviousFilter: Int?,
    ): DndSyncDecision {
        if (!hasPolicyAccess) return DndSyncDecision()

        if (syncEnabled && focusActive) {
            if (savedPreviousFilter != null) return DndSyncDecision()
            return if (currentFilter == FILTER_ALL) {
                DndSyncDecision(
                    setFilter = FILTER_PRIORITY,
                    savePreviousFilter = currentFilter,
                )
            } else {
                // Already in a user-selected DND mode; leave it untouched and don't restore over it.
                DndSyncDecision()
            }
        }

        // Focus Mode exited or sync disabled: restore only if we switched DND to PRIORITY ourselves
        // and the user hasn't manually changed it to something else in the meantime.
        if (savedPreviousFilter != null) {
            val shouldRestore = currentFilter == FILTER_PRIORITY && currentFilter != savedPreviousFilter
            return DndSyncDecision(
                setFilter = if (shouldRestore) savedPreviousFilter else null,
                clearSavedFilter = true,
            )
        }
        return DndSyncDecision()
    }

    fun hasPolicyAccess(context: Context): Boolean {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return false
        return nm.isNotificationPolicyAccessGranted
    }

    fun apply(context: Context, focusActive: Boolean) {
        val appContext = context.applicationContext
        val prefs = Prefs.get(appContext)
        val nm = appContext.getSystemService(NotificationManager::class.java) ?: return
        val decision = decide(
            syncEnabled = prefs.focusModeSyncDnd,
            hasPolicyAccess = nm.isNotificationPolicyAccessGranted,
            focusActive = focusActive,
            currentFilter = runCatching { nm.currentInterruptionFilter }.getOrDefault(FILTER_ALL),
            savedPreviousFilter = prefs.focusModePrevInterruptionFilter,
        )
        if (decision.savePreviousFilter != null) {
            prefs.focusModePrevInterruptionFilter = decision.savePreviousFilter
        }
        if (decision.setFilter != null) {
            try {
                nm.setInterruptionFilter(decision.setFilter)
                Log.i(TAG, "dnd_filter_applied filter=${decision.setFilter}")
            } catch (e: SecurityException) {
                Log.w(TAG, "dnd_filter_denied reason=${e.javaClass.simpleName}")
            }
        }
        if (decision.clearSavedFilter) {
            prefs.focusModePrevInterruptionFilter = null
        }
    }
}
