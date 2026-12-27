package com.knownassurajit.app.launcher.voidlauncher.data

import com.knownassurajit.app.launcher.voidlauncher.data.Prefs.AnimationSpeed
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs.PrivateSpacePlacement
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs.SwipeAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfigBackupTest {

    @Test
    fun shouldMigrateFile_rejectsSameFilenameToPreventSelfClear() {
        val name = "com.knownassurajit.app.launcher.voidlauncher"
        assertFalse(PrefsGuardrails.shouldMigrateFile(name, name))
        assertFalse(PrefsGuardrails.shouldMigrateFile("", name))
        assertFalse(PrefsGuardrails.shouldMigrateFile(name, ""))
        assertTrue(PrefsGuardrails.shouldMigrateFile("legacy.prefs", name))
    }

    @Test
    fun snapshotPredicates_recoverWhenActiveWipedAndNeverOverwriteHealthySnapshot() {
        val healthy = mapOf("APP_FONT" to "inter", "MAX_HOME_APPS" to 6)
        val autoSeededOnly = mapOf(
            "MAX_HOME_APPS" to 10,
            "HOME_APPS_NUM" to 10,
            SwipeSideMigration.DONE_KEY to true,
            PrefsGuardrails.SCHEMA_VERSION_KEY to PrefsGuardrails.CURRENT_SCHEMA_VERSION,
        )

        assertFalse(PrefsGuardrails.hasMeaningfulUserPrefs(emptyMap<String, Any>()))
        assertFalse(PrefsGuardrails.hasMeaningfulUserPrefs(autoSeededOnly))
        assertTrue(PrefsGuardrails.hasMeaningfulUserPrefs(healthy))

        assertTrue(PrefsGuardrails.shouldRestoreFromSnapshot(emptyMap<String, Any>(), healthy))
        assertTrue(PrefsGuardrails.shouldRestoreFromSnapshot(autoSeededOnly, healthy))
        assertFalse(PrefsGuardrails.shouldRestoreFromSnapshot(healthy, autoSeededOnly))

        assertFalse(PrefsGuardrails.shouldUpdateSnapshot(autoSeededOnly))
        assertTrue(PrefsGuardrails.shouldUpdateSnapshot(healthy))
    }

    @Test
    fun encodeAndDecode_roundTripsAllSupportedTypesAndExcludesTransientKeys() {
        val raw = mapOf<String, Any>(
            "SHOW_CLOCK_WIDGET" to false,
            "MAX_HOME_APPS" to 5,
            "CLOCK_SECTION_WEIGHT" to 0.42f,
            "APP_FONT" to "jetbrains_mono",
            "LEFT_SWIPE_ACTION" to SwipeAction.NOTES,
            "HIDDEN_APPS" to setOf("com.example.b|u0", "com.example.a|u0"),
            "PINNED_WIDGETS" to setOf("com.example.w/.Provider"),
            "APP_NAME_1" to "Phone",
            "APP_PACKAGE_1" to "com.android.dialer",
            "com.example.chat" to "Chat",
            // Must be excluded from portable backups:
            "WIDGET_ALLOCATED_IDS" to setOf("com.example.w/.Provider|42"),
            "HIDDEN_APPS_PIN_HASH" to "secret-hash",
            "HIDDEN_APPS_PIN_SALT" to "secret-salt",
            "HIDDEN_APPS_SQ_HASH_1" to "secret-sq-hash",
            "HIDDEN_APPS_SQ_SALT_1" to "secret-sq-salt",
            "FOCUS_MODE_ENABLED" to true,
            "FOCUS_MODE_SCHEDULES_ENABLED" to true,
            "FOCUS_MODE_HOLD_SECONDS" to 15,
            "FOCUS_MODE_SCHEDULES" to "[]",
            "FOCUS_MODE_MANUAL_ACTIVE" to true,
            "FOCUS_MODE_MANUAL_END_MILLIS" to 555L,
            "FOCUS_MODE_SUPPRESSED_UNTIL_MILLIS" to 777L,
            "DOUBLE_TAP_TO_LOCK" to true,
            "FIRST_OPEN" to false,
            "FIRST_OPEN_TIME" to 123456789L,
            "SCREEN_TIME_LAST_UPDATED" to 999L,
            PrefsGuardrails.SCHEMA_VERSION_KEY to 2,
            SwipeSideMigration.DONE_KEY to true,
        )

        val encoded = ConfigBackupCodec.encode(
            allPrefs = raw,
            appVersion = "0.0.0.11",
            exportedAtMs = 1_700_000_000_000L,
        )
        val decoded = ConfigBackupCodec.decode(encoded) as ConfigImportResult.Success

        assertEquals(false, decoded.preferences["SHOW_CLOCK_WIDGET"])
        assertEquals(5, decoded.preferences["MAX_HOME_APPS"])
        assertEquals(0.42f, decoded.preferences["CLOCK_SECTION_WEIGHT"])
        assertEquals("jetbrains_mono", decoded.preferences["APP_FONT"])
        assertEquals(SwipeAction.NOTES, decoded.preferences["LEFT_SWIPE_ACTION"])
        assertFalse(decoded.preferences.containsKey("HIDDEN_APPS"))
        assertEquals(setOf("com.example.w/.Provider"), decoded.preferences["PINNED_WIDGETS"])
        assertEquals("Phone", decoded.preferences["APP_NAME_1"])
        assertEquals("com.android.dialer", decoded.preferences["APP_PACKAGE_1"])
        assertEquals(mapOf("com.example.chat" to "Chat"), decoded.appRenames)

        assertEquals(true, decoded.preferences["FOCUS_MODE_ENABLED"])
        assertEquals(true, decoded.preferences["FOCUS_MODE_SCHEDULES_ENABLED"])
        assertEquals(15, decoded.preferences["FOCUS_MODE_HOLD_SECONDS"])
        assertEquals("[]", decoded.preferences["FOCUS_MODE_SCHEDULES"])
        assertEquals(true, decoded.preferences["DOUBLE_TAP_TO_LOCK"])
        assertFalse(decoded.preferences.containsKey("FOCUS_MODE_MANUAL_ACTIVE"))
        assertFalse(decoded.preferences.containsKey("FOCUS_MODE_MANUAL_END_MILLIS"))
        assertFalse(decoded.preferences.containsKey("FOCUS_MODE_SUPPRESSED_UNTIL_MILLIS"))
        assertFalse(decoded.preferences.containsKey("WIDGET_ALLOCATED_IDS"))
        assertFalse(decoded.preferences.containsKey("HIDDEN_APPS_PIN_HASH"))
        assertFalse(decoded.preferences.containsKey("HIDDEN_APPS_PIN_SALT"))
        assertFalse(decoded.preferences.containsKey("HIDDEN_APPS_SQ_HASH_1"))
        assertFalse(decoded.preferences.containsKey("HIDDEN_APPS_SQ_SALT_1"))
        assertFalse(decoded.preferences.containsKey("FIRST_OPEN"))
        assertFalse(decoded.preferences.containsKey("FIRST_OPEN_TIME"))
        assertFalse(decoded.preferences.containsKey("SCREEN_TIME_LAST_UPDATED"))
        assertFalse(decoded.preferences.containsKey(PrefsGuardrails.SCHEMA_VERSION_KEY))
        assertFalse(decoded.preferences.containsKey(SwipeSideMigration.DONE_KEY))
        assertEquals(0, decoded.skippedCount)
    }

    @Test
    fun decode_clampsOutOfRangeValuesAndSkipsMismatchedOrUnknownEntries() {
        val json = """
            {
              "format": "void-launcher-config",
              "schemaVersion": 1,
              "preferences": {
                "MAX_HOME_APPS": { "type": "int", "int": 99 },
                "CLOCK_SECTION_WEIGHT": { "type": "float", "float": 0.99 },
                "CLOCK_OPACITY": { "type": "float", "float": 0.01 },
                "HOME_SECTION_ORDER": { "type": "string", "string": "bogus" },
                "ANIMATION_SPEED": { "type": "string", "string": "warp" },
                "PRIVATE_SPACE_PLACEMENT": { "type": "string", "string": "mars" },
                "LEFT_SWIPE_ACTION": { "type": "string", "string": "invalid_action" },
                "SHOW_CLOCK_WIDGET": { "type": "int", "int": 1 },
                "UNKNOWN_FUTURE_KEY": { "type": "boolean", "bool": true },
                "WIDGET_ALLOCATED_IDS": { "type": "string_set", "stringSet": ["w|1"] },
                "HIDDEN_APPS": { "type": "string_set", "stringSet": [] }
              },
              "appRenames": {
                "com.example.app": "My App",
                "APP_FONT": "blocked_collision"
              }
            }
        """.trimIndent()

        val decoded = ConfigBackupCodec.decode(json) as ConfigImportResult.Success

        assertEquals(HomeAppsCap.MAX_SLOTS, decoded.preferences["MAX_HOME_APPS"])
        assertEquals(0.48f, decoded.preferences["CLOCK_SECTION_WEIGHT"])
        assertEquals(0.2f, decoded.preferences["CLOCK_OPACITY"])
        assertEquals("clock_first", decoded.preferences["HOME_SECTION_ORDER"])
        assertEquals(AnimationSpeed.STANDARD, decoded.preferences["ANIMATION_SPEED"])
        assertEquals(PrivateSpacePlacement.BOTTOM, decoded.preferences["PRIVATE_SPACE_PLACEMENT"])
        assertNull(decoded.preferences["LEFT_SWIPE_ACTION"])
        assertNull(decoded.preferences["SHOW_CLOCK_WIDGET"])
        assertNull(decoded.preferences["UNKNOWN_FUTURE_KEY"])
        assertNull(decoded.preferences["WIDGET_ALLOCATED_IDS"])
        assertNull(decoded.preferences["HIDDEN_APPS"])
        assertEquals(mapOf("com.example.app" to "My App"), decoded.appRenames)
        // invalid swipe action + wrong type + unknown key + transient keys (WIDGET_ALLOCATED_IDS, HIDDEN_APPS) + blocked rename key = 6
        assertEquals(6, decoded.skippedCount)
    }

    @Test
    fun encodeAndDecode_neverExportOrImportHiddenApps() {
        val encoded = ConfigBackupCodec.encode(
            allPrefs = mapOf(
                "APP_FONT" to "inter",
                "HIDDEN_APPS" to setOf("com.secret.app|UserHandle{0}"),
            ),
            appVersion = "0.0.0.11",
            exportedAtMs = 1_700_000_000_000L,
        )
        assertFalse(encoded.contains("HIDDEN_APPS"))
        assertFalse(encoded.contains("com.secret.app"))

        val crafted = """
            {
              "format": "void-launcher-config",
              "schemaVersion": 1,
              "preferences": {
                "APP_FONT": { "type": "string", "string": "inter" },
                "HIDDEN_APPS": { "type": "string_set", "stringSet": [] }
              }
            }
        """.trimIndent()
        val decoded = ConfigBackupCodec.decode(crafted) as ConfigImportResult.Success
        assertFalse(decoded.preferences.containsKey("HIDDEN_APPS"))
        assertEquals(1, decoded.skippedCount)
    }

    @Test
    fun sanitizeKnownValue_rejectsNonFiniteFloatsAndInvalidTypes() {
        assertNull(PrefsGuardrails.sanitizeKnownValue("CLOCK_SECTION_WEIGHT", Float.NaN))
        assertNull(PrefsGuardrails.sanitizeKnownValue("CLOCK_OPACITY", Float.POSITIVE_INFINITY))
        assertNull(PrefsGuardrails.sanitizeKnownValue("MAX_HOME_APPS", "ten"))
        assertNull(PrefsGuardrails.sanitizeKnownValue("HIDDEN_APPS", "not-a-set"))
        assertEquals("#112233", PrefsGuardrails.sanitizeKnownValue("CLOCK_COLOR", "#112233"))
        assertEquals("default", PrefsGuardrails.sanitizeKnownValue("CLOCK_COLOR", "not-a-color"))
    }

    @Test
    fun decode_rejectsMalformedUnsupportedAndEmptyPayloads() {
        assertEquals(
            ConfigImportResult.Failure(ConfigImportError.EMPTY),
            ConfigBackupCodec.decode("   "),
        )
        assertEquals(
            ConfigImportResult.Failure(ConfigImportError.INVALID_JSON),
            ConfigBackupCodec.decode("{not json"),
        )
        assertEquals(
            ConfigImportResult.Failure(ConfigImportError.UNSUPPORTED_FORMAT),
            ConfigBackupCodec.decode("""{"format":"other-app","schemaVersion":1}"""),
        )
        assertEquals(
            ConfigImportResult.Failure(ConfigImportError.UNSUPPORTED_SCHEMA),
            ConfigBackupCodec.decode("""{"format":"void-launcher-config","schemaVersion":99}"""),
        )
        assertEquals(
            ConfigImportResult.Failure(ConfigImportError.NO_VALID_SETTINGS),
            ConfigBackupCodec.decode("""{"format":"void-launcher-config","schemaVersion":1,"preferences":{}}"""),
        )
    }

    @Test
    fun countExportable_matchesEncodedCounts() {
        val raw = mapOf<String, Any>(
            "APP_FONT" to "google_sans",
            "SHOW_DATE_WIDGET" to true,
            "com.example.mail" to "Mail",
            "WIDGET_ALLOCATED_IDS" to setOf("a|1"),
        )
        assertEquals(2 to 1, ConfigBackupCodec.countExportable(raw))
    }

    @Test
    fun decode_rejectsOversizedPayload() {
        val oversized = "x".repeat(PrefsGuardrails.MAX_BACKUP_BYTES + 10)
        assertEquals(
            ConfigImportResult.Failure(ConfigImportError.TOO_LARGE),
            ConfigBackupCodec.decode(oversized),
        )
    }
}
