package com.knownassurajit.app.launcher.voidlauncher.helper

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.Locale
import java.util.Random

/** Security questions for recovering a forgotten Hidden Apps 4-digit PIN. */
enum class HiddenAppsSecurityQuestion(val id: Int) {
    FAVOURITE_DESTINATION(1),
    FIRST_CRUSH(2),
    LOST_VIRGINITY_AGE(3);

    companion object {
        fun fromId(id: Int): HiddenAppsSecurityQuestion? = entries.firstOrNull { it.id == id }
    }
}

/**
 * Pure-Kotlin helpers for hiding apps behind a custom 4-digit PIN and security-question recovery
 * (independent of Android Private Space). Uses iterated salted SHA-256 and constant-time
 * comparison; plaintext PINs and security answers are never stored or logged.
 */
object HiddenAppsHelper {
    const val PIN_LENGTH = 4
    private const val SALT_BYTES = 16
    private const val HASH_ITERATIONS = 1_000
    private val PIN_REGEX = Regex("^\\d{$PIN_LENGTH}$")
    private val WHITESPACE_REGEX = Regex("\\s+")

    /** Returns true when [pin] is exactly [PIN_LENGTH] ASCII digits. */
    fun isValidPin(pin: String): Boolean = PIN_REGEX.matches(pin)

    /** Normalizes a security-question answer for case/whitespace-insensitive matching. */
    fun normalizeAnswer(answer: String): String =
        answer.trim().replace(WHITESPACE_REGEX, " ").lowercase(Locale.ROOT)

    /** True when at least one security question has a non-blank answer. */
    fun hasAtLeastOneAnswer(answers: Map<HiddenAppsSecurityQuestion, String>): Boolean =
        answers.values.any { normalizeAnswer(it).isNotEmpty() }

    /** Canonical storage key matching `Utils.kt` (`packageName|userHandleString`). */
    fun hideKey(packageName: String, userString: String): String = "$packageName|$userString"

    /** Returns true when the app identified by [packageName] and [userString] is in [hiddenKeys]. */
    fun isHidden(packageName: String, userString: String, hiddenKeys: Set<String>): Boolean {
        if (hiddenKeys.isEmpty() || packageName.isBlank()) return false
        return hideKey(packageName, userString) in hiddenKeys || packageName in hiddenKeys
    }

    /** Generates a random Base64-encoded salt for a new PIN or security-answer hash. */
    fun generateSalt(random: SecureRandom = SecureRandom()): String {
        val bytes = ByteArray(SALT_BYTES)
        random.nextBytes(bytes)
        return Base64.getEncoder().encodeToString(bytes)
    }

    /** Computes an iterated salted SHA-256 hash encoded as Base64. */
    fun hashPin(pin: String, saltBase64: String): String {
        require(isValidPin(pin)) { "PIN must be $PIN_LENGTH digits" }
        return hashSecret(pin, saltBase64)
    }

    /** Computes an iterated salted SHA-256 hash for a normalized security-question answer. */
    fun hashAnswer(answer: String, saltBase64: String): String {
        val normalized = normalizeAnswer(answer)
        require(normalized.isNotEmpty()) { "Security answer must not be blank" }
        return hashSecret(normalized, saltBase64)
    }

    private fun hashSecret(secret: String, saltBase64: String): String {
        val salt = Base64.getDecoder().decode(saltBase64)
        val digest = MessageDigest.getInstance("SHA-256")
        var current = salt + secret.toByteArray(Charsets.UTF_8)
        repeat(HASH_ITERATIONS) {
            digest.reset()
            current = digest.digest(current)
        }
        return Base64.getEncoder().encodeToString(current)
    }

    /** Picks one randomly chosen question from [configured], or `null` if empty. */
    fun pickRandomQuestion(
        configured: List<HiddenAppsSecurityQuestion>,
        random: Random = SecureRandom(),
    ): HiddenAppsSecurityQuestion? {
        if (configured.isEmpty()) return null
        return configured[random.nextInt(configured.size)]
    }

    /** Constant-time verification of [pin] against [expectedHashBase64] and [saltBase64]. */
    fun verifyPin(pin: String, saltBase64: String, expectedHashBase64: String): Boolean {
        if (!isValidPin(pin) || saltBase64.isBlank() || expectedHashBase64.isBlank()) return false
        return verifySecret(pin, saltBase64, expectedHashBase64)
    }

    /** Constant-time verification of a security-question [answer] against stored hash/salt. */
    fun verifyAnswer(answer: String, saltBase64: String, expectedHashBase64: String): Boolean {
        val normalized = normalizeAnswer(answer)
        if (normalized.isEmpty() || saltBase64.isBlank() || expectedHashBase64.isBlank()) return false
        return verifySecret(normalized, saltBase64, expectedHashBase64)
    }

    private fun verifySecret(secret: String, saltBase64: String, expectedHashBase64: String): Boolean =
        try {
            val actual = Base64.getDecoder().decode(hashSecret(secret, saltBase64))
            val expected = Base64.getDecoder().decode(expectedHashBase64)
            MessageDigest.isEqual(actual, expected)
        } catch (_: IllegalArgumentException) {
            false
        }

    /** Normalizes legacy entries missing the `"|"` delimiter before the user handle suffix. */
    fun normalizeLegacyKey(rawKey: String, defaultUserString: String): String =
        if (rawKey.contains("|")) rawKey else hideKey(rawKey, defaultUserString)
}
