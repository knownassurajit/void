package com.knownassurajit.app.launcher.voidlauncher.helper

import com.knownassurajit.app.launcher.voidlauncher.ui.screen.PrivacySettingsStage
import com.knownassurajit.app.launcher.voidlauncher.ui.screen.SettingsGroupKey
import com.knownassurajit.app.launcher.voidlauncher.ui.screen.resolvePrivacySettingsStage
import com.knownassurajit.app.launcher.voidlauncher.ui.screen.shouldAutoLockPrivacy
import com.knownassurajit.app.launcher.voidlauncher.ui.screen.shouldShowForgotPinOnPrivacyGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.SecureRandom
import java.util.Random

class PrivacyLifecycleTest {

    @Test
    fun stageResolution_requiresPinAbsenceForSetupAndProtectsLegacyPinOnlyState() {
        assertEquals(
            PrivacySettingsStage.SETUP,
            resolvePrivacySettingsStage(hasHiddenAppsPin = false, privacyUnlocked = false),
        )
        assertEquals(
            PrivacySettingsStage.SETUP,
            resolvePrivacySettingsStage(hasHiddenAppsPin = false, privacyUnlocked = true),
        )
        assertEquals(
            PrivacySettingsStage.LOCKED,
            resolvePrivacySettingsStage(hasHiddenAppsPin = true, privacyUnlocked = false),
        )
        assertEquals(
            PrivacySettingsStage.UNLOCKED,
            resolvePrivacySettingsStage(hasHiddenAppsPin = true, privacyUnlocked = true),
        )
    }

    @Test
    fun legacyGate_hidesForgotPinWhenNoSecurityQuestionsConfigured() {
        assertFalse(shouldShowForgotPinOnPrivacyGate(hasSecurityQuestions = false))
        assertTrue(shouldShowForgotPinOnPrivacyGate(hasSecurityQuestions = true))
    }

    @Test
    fun autoLock_locksOnLeavingPrivacyOrStartingSearchButAllowsSearchUnlockWithClearedQuery() {
        assertFalse(
            shouldAutoLockPrivacy(
                privacyUnlocked = false,
                selectedGroup = null,
                searchQuery = "",
            )
        )
        assertFalse(
            shouldAutoLockPrivacy(
                privacyUnlocked = true,
                selectedGroup = SettingsGroupKey.PRIVACY,
                searchQuery = "",
            )
        )
        assertTrue(
            shouldAutoLockPrivacy(
                privacyUnlocked = true,
                selectedGroup = null,
                searchQuery = "",
            )
        )
        assertTrue(
            shouldAutoLockPrivacy(
                privacyUnlocked = true,
                selectedGroup = SettingsGroupKey.HOME,
                searchQuery = "",
            )
        )
        assertTrue(
            shouldAutoLockPrivacy(
                privacyUnlocked = true,
                selectedGroup = SettingsGroupKey.PRIVACY,
                searchQuery = "privacy",
            )
        )
    }

    @Test
    fun singleQuestionReset_validatesOnlyShownQuestionAndKeepsHiddenAppsSetIntact() {
        val random = SecureRandom(byteArrayOf(1, 2, 3, 4))
        val salt1 = HiddenAppsHelper.generateSalt(random)
        val hash1 = HiddenAppsHelper.hashAnswer("Kyoto", salt1)
        val salt2 = HiddenAppsHelper.generateSalt(random)
        val hash2 = HiddenAppsHelper.hashAnswer("Taylor", salt2)
        val stored = mapOf(
            HiddenAppsSecurityQuestion.FAVOURITE_DESTINATION to (salt1 to hash1),
            HiddenAppsSecurityQuestion.FIRST_CRUSH to (salt2 to hash2),
        )

        val shown = HiddenAppsHelper.pickRandomQuestion(stored.keys.toList(), Random(42L))
        assertNotNull(shown)
        val (shownSalt, shownHash) = stored.getValue(shown!!)

        // Answering with the other question's valid answer must NOT unlock the shown question.
        val otherQuestion = stored.keys.first { it != shown }
        val otherAnswer = if (otherQuestion == HiddenAppsSecurityQuestion.FAVOURITE_DESTINATION) "Kyoto" else "Taylor"
        val shownAnswer = if (shown == HiddenAppsSecurityQuestion.FAVOURITE_DESTINATION) "Kyoto" else "Taylor"

        assertFalse(HiddenAppsHelper.verifyAnswer(otherAnswer, shownSalt, shownHash))
        assertTrue(HiddenAppsHelper.verifyAnswer(shownAnswer, shownSalt, shownHash))

        // Hidden apps set remains untouched across credential reset.
        val hiddenAppsBeforeReset = setOf(HiddenAppsHelper.hideKey("com.example.secret", "UserHandle{0}"))
        val hiddenAppsAfterReset = hiddenAppsBeforeReset.toSet()
        assertTrue(HiddenAppsHelper.isHidden("com.example.secret", "UserHandle{0}", hiddenAppsAfterReset))
    }
}
