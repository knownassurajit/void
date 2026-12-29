package com.knownassurajit.app.launcher.voidlauncher.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusDndSyncTest {

    @Test
    fun noOpWithoutPolicyAccess() {
        val decision = FocusDndSync.decide(
            syncEnabled = true,
            hasPolicyAccess = false,
            focusActive = true,
            currentFilter = FocusDndSync.FILTER_ALL,
            savedPreviousFilter = null,
        )
        assertNull(decision.setFilter)
        assertNull(decision.savePreviousFilter)
        assertFalse(decision.clearSavedFilter)
    }

    @Test
    fun enablesPriorityDndAndSavesPreviousWhenFocusStartsFromAll() {
        val decision = FocusDndSync.decide(
            syncEnabled = true,
            hasPolicyAccess = true,
            focusActive = true,
            currentFilter = FocusDndSync.FILTER_ALL,
            savedPreviousFilter = null,
        )
        assertEquals(FocusDndSync.FILTER_PRIORITY, decision.setFilter)
        assertEquals(FocusDndSync.FILTER_ALL, decision.savePreviousFilter)
        assertFalse(decision.clearSavedFilter)
    }

    @Test
    fun doesNotWeakenStricterManualDnd() {
        val decision = FocusDndSync.decide(
            syncEnabled = true,
            hasPolicyAccess = true,
            focusActive = true,
            currentFilter = FocusDndSync.FILTER_NONE,
            savedPreviousFilter = null,
        )
        assertNull(decision.setFilter)
        assertNull(decision.savePreviousFilter)
    }

    @Test
    fun restoresPreviousFilterWhenFocusEndsIfStillPriority() {
        val decision = FocusDndSync.decide(
            syncEnabled = true,
            hasPolicyAccess = true,
            focusActive = false,
            currentFilter = FocusDndSync.FILTER_PRIORITY,
            savedPreviousFilter = FocusDndSync.FILTER_ALL,
        )
        assertEquals(FocusDndSync.FILTER_ALL, decision.setFilter)
        assertTrue(decision.clearSavedFilter)
    }

    @Test
    fun doesNotOverrideUserManualDndChangeOnExit() {
        val decision = FocusDndSync.decide(
            syncEnabled = true,
            hasPolicyAccess = true,
            focusActive = false,
            currentFilter = FocusDndSync.FILTER_ALARMS,
            savedPreviousFilter = FocusDndSync.FILTER_ALL,
        )
        assertNull(decision.setFilter)
        assertTrue(decision.clearSavedFilter)
    }

    @Test
    fun restoresFilterWhenSyncDisabledMidSession() {
        val decision = FocusDndSync.decide(
            syncEnabled = false,
            hasPolicyAccess = true,
            focusActive = true,
            currentFilter = FocusDndSync.FILTER_PRIORITY,
            savedPreviousFilter = FocusDndSync.FILTER_ALL,
        )
        assertEquals(FocusDndSync.FILTER_ALL, decision.setFilter)
        assertTrue(decision.clearSavedFilter)
    }
}
