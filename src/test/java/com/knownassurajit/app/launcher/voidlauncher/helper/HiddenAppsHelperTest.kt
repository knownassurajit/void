package com.knownassurajit.app.launcher.voidlauncher.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.SecureRandom
import java.util.Random

class HiddenAppsHelperTest {

    @Test
    fun isValidPin_acceptsOnlyFourAsciiDigits() {
        assertTrue(HiddenAppsHelper.isValidPin("0000"))
        assertTrue(HiddenAppsHelper.isValidPin("4829"))
        assertFalse(HiddenAppsHelper.isValidPin("123"))
        assertFalse(HiddenAppsHelper.isValidPin("12345"))
        assertFalse(HiddenAppsHelper.isValidPin("12a4"))
        assertFalse(HiddenAppsHelper.isValidPin(""))
    }

    @Test
    fun hashAndVerify_usesPerUserSaltAndRejectsWrongPinOrMalformedInputs() {
        val salt1 = HiddenAppsHelper.generateSalt(SecureRandom(byteArrayOf(1, 2, 3)))
        val salt2 = HiddenAppsHelper.generateSalt(SecureRandom(byteArrayOf(4, 5, 6)))
        val hash1 = HiddenAppsHelper.hashPin("2468", salt1)
        val hash2 = HiddenAppsHelper.hashPin("2468", salt2)

        assertNotEquals(hash1, hash2)
        assertTrue(HiddenAppsHelper.verifyPin("2468", salt1, hash1))
        assertFalse(HiddenAppsHelper.verifyPin("1357", salt1, hash1))
        assertFalse(HiddenAppsHelper.verifyPin("246", salt1, hash1))
        assertFalse(HiddenAppsHelper.verifyPin("2468", "not-base64!", hash1))
        assertFalse(HiddenAppsHelper.verifyPin("2468", "", hash1))
        assertFalse(HiddenAppsHelper.verifyPin("2468", salt1, ""))
    }

    @Test
    fun isHidden_matchesCanonicalKeyAndLegacyPackageKey() {
        val hidden = setOf(
            HiddenAppsHelper.hideKey("com.example.social", "UserHandle{0}"),
            "com.example.legacy",
        )
        assertTrue(HiddenAppsHelper.isHidden("com.example.social", "UserHandle{0}", hidden))
        assertFalse(HiddenAppsHelper.isHidden("com.example.social", "UserHandle{10}", hidden))
        assertTrue(HiddenAppsHelper.isHidden("com.example.legacy", "UserHandle{0}", hidden))
        assertFalse(HiddenAppsHelper.isHidden("com.example.other", "UserHandle{0}", hidden))
    }

    @Test
    fun normalizeLegacyKey_addsMissingPipeDelimiter() {
        assertEquals(
            "com.example.app|UserHandle{0}",
            HiddenAppsHelper.normalizeLegacyKey("com.example.app", "UserHandle{0}"),
        )
        assertEquals(
            "com.example.app|UserHandle{10}",
            HiddenAppsHelper.normalizeLegacyKey("com.example.app|UserHandle{10}", "UserHandle{0}"),
        )
    }

    @Test
    fun securityAnswers_requireOneAndMatchCaseInsensitivelyAndTrimmed() {
        assertFalse(HiddenAppsHelper.hasAtLeastOneAnswer(emptyMap()))
        assertFalse(
            HiddenAppsHelper.hasAtLeastOneAnswer(
                mapOf(HiddenAppsSecurityQuestion.FAVOURITE_DESTINATION to "   ")
            )
        )
        assertTrue(
            HiddenAppsHelper.hasAtLeastOneAnswer(
                mapOf(HiddenAppsSecurityQuestion.FAVOURITE_DESTINATION to " Kyoto ")
            )
        )

        val salt = HiddenAppsHelper.generateSalt(SecureRandom(byteArrayOf(7, 8, 9)))
        val hash = HiddenAppsHelper.hashAnswer("  Kyoto  ", salt)
        val otherSalt = HiddenAppsHelper.generateSalt(SecureRandom(byteArrayOf(10, 11, 12)))
        val otherHash = HiddenAppsHelper.hashAnswer("Alex", otherSalt)

        assertTrue(HiddenAppsHelper.verifyAnswer("kyoto", salt, hash))
        assertTrue(HiddenAppsHelper.verifyAnswer("  KYOTO  ", salt, hash))
        assertFalse(HiddenAppsHelper.verifyAnswer("Tokyo", salt, hash))
        assertFalse(HiddenAppsHelper.verifyAnswer("kyoto", otherSalt, otherHash))
        assertFalse(HiddenAppsHelper.verifyAnswer("   ", salt, hash))
        assertEquals(3, HiddenAppsSecurityQuestion.entries.size)
    }

    @Test
    fun pickRandomQuestion_returnsNullWhenEmptyAndPicksFromConfiguredList() {
        assertNull(HiddenAppsHelper.pickRandomQuestion(emptyList(), Random(0)))
        assertEquals(
            HiddenAppsSecurityQuestion.FIRST_CRUSH,
            HiddenAppsHelper.pickRandomQuestion(listOf(HiddenAppsSecurityQuestion.FIRST_CRUSH), Random(0)),
        )

        val configured = listOf(
            HiddenAppsSecurityQuestion.FAVOURITE_DESTINATION,
            HiddenAppsSecurityQuestion.LOST_VIRGINITY_AGE,
        )
        val rng = Random(12345L)
        val picked = (0 until 20).map {
            HiddenAppsHelper.pickRandomQuestion(configured, rng)
        }.toSet()
        assertEquals(configured.toSet(), picked)
    }
}
