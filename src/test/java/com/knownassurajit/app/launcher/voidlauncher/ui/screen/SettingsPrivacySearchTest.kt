package com.knownassurajit.app.launcher.voidlauncher.ui.screen

import com.knownassurajit.app.launcher.voidlauncher.helper.HiddenAppsHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsPrivacySearchTest {

    private fun buildPrivacyEntries(privacyUnlocked: Boolean): List<SettingsSearchEntry> = listOf(
        SettingsSearchEntry(
            group = SettingsGroupKey.HOME,
            primaries = listOf("Home"),
            related = listOf("Clock", "Layout"),
            homeSubsection = HomeSubsectionKey.LAYOUT,
        ),
        SettingsSearchEntry(
            group = SettingsGroupKey.PRIVACY,
            primaries = listOf("Privacy & hidden apps"),
            related = filterPrivacySearchTerms(
                privacyUnlocked = privacyUnlocked,
                baseTerms = listOf(
                    "Hidden apps",
                    "Manage apps hidden from App Library and Home with your 4-digit PIN",
                ),
                unlockedOnlyTerms = listOf(
                    "Change PIN",
                    "Reset PIN & security questions",
                ),
            ),
        ),
    )

    @Test
    fun privacySearch_hidesChangePinAndResetTermsWhileLocked() {
        val lockedChangePin = rankSettingsSearch("change pin", buildPrivacyEntries(privacyUnlocked = false))
        assertFalse(SettingsGroupKey.PRIVACY in lockedChangePin.orderedGroups)

        val lockedReset = rankSettingsSearch("reset", buildPrivacyEntries(privacyUnlocked = false))
        assertFalse(SettingsGroupKey.PRIVACY in lockedReset.orderedGroups)

        val unlockedChangePin = rankSettingsSearch("change pin", buildPrivacyEntries(privacyUnlocked = true))
        assertTrue(SettingsGroupKey.PRIVACY in unlockedChangePin.orderedGroups)

        val unlockedReset = rankSettingsSearch("reset", buildPrivacyEntries(privacyUnlocked = true))
        assertTrue(SettingsGroupKey.PRIVACY in unlockedReset.orderedGroups)
    }

    @Test
    fun privacySearch_findsPrivacyGateEntryWhileLockedWithoutExposingUnlockedStage() {
        val result = rankSettingsSearch("hidden", buildPrivacyEntries(privacyUnlocked = false))
        assertEquals(listOf(SettingsGroupKey.PRIVACY), result.orderedGroups)
        assertEquals(
            PrivacySettingsStage.LOCKED,
            resolvePrivacySettingsStage(hasHiddenAppsPin = true, privacyUnlocked = false),
        )
    }

    @Test
    fun pickerFilter_excludesPinnedShortcutsAndHiddenAppsAndDeduplicatesPackages() {
        val hiddenKeys = setOf(
            HiddenAppsHelper.hideKey("com.example.hidden", "UserHandle{0}"),
            "com.example.legacyhidden",
        )
        val candidates = listOf(
            PickerCandidate("Hidden App", "com.example.hidden", "UserHandle{0}", isShortcut = false),
            PickerCandidate("Legacy Hidden", "com.example.legacyhidden", "UserHandle{0}", isShortcut = false),
            PickerCandidate("Pinned Shortcut", "com.example.notes", "UserHandle{0}", isShortcut = true),
            PickerCandidate("Zebra", "com.example.zebra", "UserHandle{0}", isShortcut = false),
            PickerCandidate("Alpha", "com.example.alpha", "UserHandle{0}", isShortcut = false),
            PickerCandidate("Alpha Alt", "com.example.alpha", "UserHandle{10}", isShortcut = false),
        )

        val filtered = filterPickerCandidates(candidates, hiddenKeys)
        assertEquals(
            listOf(
                "Alpha" to "com.example.alpha",
                "Zebra" to "com.example.zebra",
            ),
            filtered,
        )
    }
}
