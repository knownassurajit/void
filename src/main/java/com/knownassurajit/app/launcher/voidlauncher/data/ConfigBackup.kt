package com.knownassurajit.app.launcher.voidlauncher.data

import com.knownassurajit.app.launcher.voidlauncher.data.Prefs.AnimationSpeed
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs.PrivateSpacePlacement
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs.SwipeAction
import com.knownassurajit.app.launcher.voidlauncher.helper.HomeLayoutHelper
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.HomeColor
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.HomeStyle
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Pure-Kotlin preference guardrails: key typing, schema versioning, value sanitization,
 * migration safety checks, and snapshot recovery predicates.
 */
object PrefsGuardrails {
    const val CURRENT_SCHEMA_VERSION = 2
    const val SCHEMA_VERSION_KEY = "PREFS_SCHEMA_VERSION"
    const val SNAPSHOT_PREFS_FILENAME = "com.knownassurajit.app.launcher.voidlauncher.snapshot"
    const val BACKUP_FORMAT_ID = "void-launcher-config"
    const val BACKUP_SCHEMA_VERSION = 1
    const val MAX_BACKUP_BYTES = 2 * 1024 * 1024
    const val MAX_BACKUP_ENTRIES = 5_000
    const val MAX_STRING_VALUE_LENGTH = 64_000

    enum class PrefType(val wireName: String) {
        BOOLEAN("boolean"),
        INT("int"),
        LONG("long"),
        FLOAT("float"),
        STRING("string"),
        STRING_SET("string_set");

        companion object {
            fun fromWireName(name: String): PrefType? = entries.firstOrNull { it.wireName == name }
        }
    }

    /** Internal, device-bound, or one-shot UI state excluded from portable config exports. */
    val DEVICE_LOCAL_OR_TRANSIENT_KEYS: Set<String> = setOf(
        "WIDGET_ALLOCATED_IDS",
        "FIRST_OPEN",
        "FIRST_OPEN_TIME",
        "FIRST_SETTINGS_OPEN",
        "FIRST_HIDE",
        "USER_STATE",
        "SCREEN_TIME_LAST_UPDATED",
        "LAUNCHER_RESTART_TIMESTAMP",
        "SHOWN_ON_DAY_OF_YEAR",
        "SHOW_HINT_COUNTER",
        "ABOUT_CLICKED",
        "RATE_CLICKED",
        "WALLPAPER_MSG_SHOWN",
        "SHARE_SHOWN_TIME",
        "PRO_MESSAGE_SHOWN",
        "KEYBOARD_MESSAGE",
        "HIDE_SET_DEFAULT_LAUNCHER",
        "HIDDEN_APPS",
        "HIDDEN_APPS_PIN_HASH",
        "HIDDEN_APPS_PIN_SALT",
        "HIDDEN_APPS_SQ_HASH_1",
        "HIDDEN_APPS_SQ_SALT_1",
        "HIDDEN_APPS_SQ_HASH_2",
        "HIDDEN_APPS_SQ_SALT_2",
        "HIDDEN_APPS_SQ_HASH_3",
        "HIDDEN_APPS_SQ_SALT_3",
        "FOCUS_MODE_MANUAL_ACTIVE",
        "FOCUS_MODE_MANUAL_END_MILLIS",
        "FOCUS_MODE_SUPPRESSED_UNTIL_MILLIS",
        "FOCUS_MODE_PREV_INTERRUPTION_FILTER",
        "BACKUP_TREE_URI",
        "LAST_AUTO_BACKUP_MS",
        "DATASTORE_REVERSE_RECOVERY_DONE",
        SCHEMA_VERSION_KEY,
        SwipeSideMigration.DONE_KEY,
    )

    /** Keys written automatically on first launch before the user customizes anything. */
    private val AUTO_SEEDED_KEYS: Set<String> = setOf(
        "MAX_HOME_APPS",
        "HOME_APPS_NUM",
    ) + DEVICE_LOCAL_OR_TRANSIENT_KEYS

    /** Authoritative map of every named launcher preference key to its expected storage type. */
    val KNOWN_KEY_TYPES: Map<String, PrefType> = buildMap {
        // Booleans
        listOf(
            "FIRST_OPEN",
            "FIRST_SETTINGS_OPEN",
            "FIRST_HIDE",
            "LOCK_MODE",
            "AUTO_SHOW_KEYBOARD",
            "KEYBOARD_MESSAGE",
            "HOME_BOTTOM_ALIGNMENT",
            "SWIPE_LEFT_ENABLED",
            "SWIPE_RIGHT_ENABLED",
            "SWIPE_UP_ENABLED",
            "STATUS_BAR",
            "HIDDEN_APPS_UPDATED",
            "ABOUT_CLICKED",
            "RATE_CLICKED",
            "WALLPAPER_MSG_SHOWN",
            "PRO_MESSAGE_SHOWN",
            "HIDE_SET_DEFAULT_LAUNCHER",
            "SHOW_CLOCK_WIDGET",
            "SHOW_DATE_WIDGET",
            "SHOW_CLOCK_SECONDS",
            "SHOW_SCREEN_TIME_WIDGET",
            "SHOW_HOME_APPS",
            "SHOW_ALPHABET_CATEGORIES",
            "PRIVATE_SPACE_ENABLED",
            "ENABLE_GESTURES",
            "ENABLE_SWIPE_DOWN_NOTIFICATIONS",
            "ENABLE_NOTIFICATION_SUMMARY",
            "ENABLE_WIDGETS",
            "ENABLE_NOTES",
            "USE_24_HOUR_CLOCK",
            "CONTENT_SWIPE_TO_BACK",
            "SHOW_WIDGET_LABELS",
            "IS_SHORTCUT_SWIPE_LEFT",
            "IS_SHORTCUT_SWIPE_RIGHT",
            "FOCUS_MODE_ENABLED",
            "FOCUS_MODE_SCHEDULES_ENABLED",
            "FOCUS_MODE_MANUAL_ACTIVE",
            "FOCUS_MODE_SYNC_DND",
            "DATASTORE_REVERSE_RECOVERY_DONE",
            "DOUBLE_TAP_TO_LOCK",
            SwipeSideMigration.DONE_KEY,
        ).forEach { put(it, PrefType.BOOLEAN) }

        // Ints
        listOf(
            "HOME_APPS_NUM",
            "HOME_ALIGNMENT",
            "HOME_VERTICAL_ALIGNMENT",
            "APP_LABEL_ALIGNMENT",
            "DATE_TIME_VISIBILITY",
            "SHOW_HINT_COUNTER",
            "APP_THEME",
            "SWIPE_DOWN_ACTION",
            "SHOWN_ON_DAY_OF_YEAR",
            "CLOCK_ALIGNMENT",
            "CLOCK_VERTICAL_ALIGNMENT",
            "MAX_HOME_APPS",
            "NOTES_TITLE_ALIGNMENT",
            "CLOCK_FONT_WEIGHT",
            "HOME_APPS_FONT_WEIGHT",
            "FOCUS_MODE_HOLD_SECONDS",
            "FOCUS_MODE_PREV_INTERRUPTION_FILTER",
            "BACKUP_RETENTION_COUNT",
            SCHEMA_VERSION_KEY,
        ).forEach { put(it, PrefType.INT) }

        // Longs
        listOf(
            "FIRST_OPEN_TIME",
            "SHARE_SHOWN_TIME",
            "SCREEN_TIME_LAST_UPDATED",
            "LAUNCHER_RESTART_TIMESTAMP",
            "FOCUS_MODE_MANUAL_END_MILLIS",
            "FOCUS_MODE_SUPPRESSED_UNTIL_MILLIS",
            "LAST_AUTO_BACKUP_MS",
        ).forEach { put(it, PrefType.LONG) }

        // Floats
        listOf(
            "TEXT_SIZE_SCALE",
            "HOME_TEXT_SIZE_SCALE",
            "APP_DRAWER_TEXT_SIZE_SCALE",
            "CLOCK_SECTION_WEIGHT",
            "CLOCK_SIZE_SCALE",
            "DATE_SIZE_SCALE",
            "SCREEN_TIME_SIZE_SCALE",
            "APP_SPACING_DP",
            "CLOCK_OPACITY",
            "HOME_APPS_OPACITY",
            "HOME_SIDE_PADDING_DP",
        ).forEach { put(it, PrefType.FLOAT) }

        // Strings
        listOf(
            "USER_STATE",
            "HOME_SECTION_ORDER",
            "LEFT_SWIPE_ACTION",
            "RIGHT_SWIPE_ACTION",
            "APP_FONT",
            "PRIVATE_SPACE_PLACEMENT",
            "ANIMATION_SPEED",
            "CLOCK_COLOR",
            "HOME_APPS_COLOR",
            "PRIVATE_SPACE_ICON_COLOR",
            "WIDGET_ORDER",
            "APP_NAME_SWIPE_LEFT",
            "APP_NAME_SWIPE_RIGHT",
            "APP_PACKAGE_SWIPE_LEFT",
            "APP_PACKAGE_SWIPE_RIGHT",
            "APP_ACTIVITY_CLASS_NAME_SWIPE_LEFT",
            "APP_ACTIVITY_CLASS_NAME_SWIPE_RIGHT",
            "APP_USER_SWIPE_LEFT",
            "APP_USER_SWIPE_RIGHT",
            "SHORTCUT_ID_SWIPE_LEFT",
            "SHORTCUT_ID_SWIPE_RIGHT",
            "CLOCK_APP_PACKAGE",
            "CLOCK_APP_USER",
            "CLOCK_APP_CLASS_NAME",
            "CALENDAR_APP_PACKAGE",
            "CALENDAR_APP_USER",
            "CALENDAR_APP_CLASS_NAME",
            "FOCUS_MODE_SCHEDULES",
            "BACKUP_SCHEDULE_MODE",
            "BACKUP_TREE_URI",
            "HIDDEN_APPS_PIN_HASH",
            "HIDDEN_APPS_PIN_SALT",
            "HIDDEN_APPS_SQ_HASH_1",
            "HIDDEN_APPS_SQ_SALT_1",
            "HIDDEN_APPS_SQ_HASH_2",
            "HIDDEN_APPS_SQ_SALT_2",
            "HIDDEN_APPS_SQ_HASH_3",
            "HIDDEN_APPS_SQ_SALT_3",
        ).forEach { put(it, PrefType.STRING) }

        // String sets
        listOf(
            "HIDDEN_APPS",
            "WIDGET_POSITIONS",
            "PINNED_WIDGETS",
            "WIDGET_SPANS",
            "WIDGET_HEIGHTS",
            "WIDGET_ALLOCATED_IDS",
        ).forEach { put(it, PrefType.STRING_SET) }

        // Home app slots 1..15 (slots 11..15 supported by Prefs getters)
        for (slot in 1..15) {
            put("APP_NAME_$slot", PrefType.STRING)
            put("APP_PACKAGE_$slot", PrefType.STRING)
            put("APP_ACTIVITY_CLASS_NAME_$slot", PrefType.STRING)
            put("APP_USER_$slot", PrefType.STRING)
            put("SHORTCUT_ID_$slot", PrefType.STRING)
            put("IS_SHORTCUT_$slot", PrefType.BOOLEAN)
        }
    }

    private val VALID_SWIPE_ACTIONS: Set<String> = setOf(
        SwipeAction.NOTIFICATION_SUMMARY,
        SwipeAction.WIDGETS,
        SwipeAction.NOTES,
        SwipeAction.NOTIFICATIONS,
        SwipeAction.APP,
        SwipeAction.ACCESSIBILITY,
        SwipeAction.NONE,
    )

    private val VALID_SECTION_ORDERS: Set<String> = setOf("clock_first", "apps_first")
    private val VALID_PLACEMENTS: Set<String> = setOf(
        PrivateSpacePlacement.BOTTOM,
        PrivateSpacePlacement.SEARCH_BAR,
    )
    private val VALID_ANIMATION_SPEEDS: Set<String> = setOf(
        AnimationSpeed.FAST,
        AnimationSpeed.STANDARD,
        AnimationSpeed.SLOW,
    )

    /** Prevents migrating a preferences file onto itself (which would clear active prefs). */
    fun shouldMigrateFile(oldFilename: String, newFilename: String): Boolean =
        oldFilename.isNotBlank() && newFilename.isNotBlank() && oldFilename != newFilename

    fun isExportablePrefKey(key: String): Boolean =
        key in KNOWN_KEY_TYPES && key !in DEVICE_LOCAL_OR_TRANSIENT_KEYS

    /**
     * App and shortcut renames are stored as raw package-name or shortcut-id keys in `Prefs`.
     * Exclude every known launcher key and transient/internal key to avoid collisions.
     */
    fun isAppRenameKey(key: String): Boolean =
        key.isNotBlank() && key !in KNOWN_KEY_TYPES && key !in DEVICE_LOCAL_OR_TRANSIENT_KEYS

    /**
     * True when [prefsMap] contains at least one non-auto-seeded preference or rename entry.
     * Prevents an empty/wiped prefs file from overwriting a healthy recovery snapshot.
     */
    fun hasMeaningfulUserPrefs(prefsMap: Map<String, *>): Boolean =
        prefsMap.keys.any { it !in AUTO_SEEDED_KEYS }

    /**
     * True when the active prefs file appears wiped/empty while the last-known-good snapshot
     * holds user configuration.
     */
    fun shouldRestoreFromSnapshot(activeAll: Map<String, *>, snapshotAll: Map<String, *>): Boolean =
        !hasMeaningfulUserPrefs(activeAll) && hasMeaningfulUserPrefs(snapshotAll)

    /** True when [activeAll] is safe to mirror into the recovery snapshot. */
    fun shouldUpdateSnapshot(activeAll: Map<String, *>): Boolean =
        hasMeaningfulUserPrefs(activeAll)

    /**
     * Validates the runtime type and value domain of [raw] for a known launcher [key].
     * Returns a sanitized value suitable for SharedPreferences, or `null` if invalid.
     */
    fun sanitizeKnownValue(key: String, raw: Any?): Any? {
        val expected = KNOWN_KEY_TYPES[key] ?: return null
        return when (expected) {
            PrefType.BOOLEAN -> raw as? Boolean
            PrefType.INT -> {
                val value = raw as? Int ?: return null
                when (key) {
                    "MAX_HOME_APPS", "HOME_APPS_NUM" -> value.coerceIn(0, HomeAppsCap.MAX_SLOTS)
                    "CLOCK_FONT_WEIGHT" -> HomeStyle.coerceWeight(value, HomeStyle.DEFAULT_CLOCK_WEIGHT)
                    "HOME_APPS_FONT_WEIGHT" -> HomeStyle.coerceWeight(value, HomeStyle.DEFAULT_APP_WEIGHT)
                    else -> value
                }
            }
            PrefType.LONG -> raw as? Long
            PrefType.FLOAT -> {
                val value = raw as? Float ?: return null
                if (!value.isFinite()) return null
                when (key) {
                    "CLOCK_SECTION_WEIGHT" -> value.coerceIn(
                        HomeLayoutHelper.MIN_CLOCK_WEIGHT,
                        HomeLayoutHelper.MAX_CLOCK_WEIGHT,
                    )
                    "CLOCK_SIZE_SCALE", "DATE_SIZE_SCALE", "SCREEN_TIME_SIZE_SCALE" ->
                        value.coerceIn(HomeStyle.MIN_SIZE_SCALE, HomeStyle.MAX_CLOCK_SIZE_SCALE)
                    "HOME_TEXT_SIZE_SCALE", "APP_DRAWER_TEXT_SIZE_SCALE", "TEXT_SIZE_SCALE" ->
                        value.coerceIn(HomeStyle.MIN_SIZE_SCALE, HomeStyle.MAX_APP_SIZE_SCALE)
                    "APP_SPACING_DP" -> value.coerceIn(0f, HomeStyle.MAX_APP_SPACING)
                    "CLOCK_OPACITY", "HOME_APPS_OPACITY" -> HomeStyle.coerceOpacity(value)
                    "HOME_SIDE_PADDING_DP" -> HomeStyle.coerceSidePadding(value)
                    else -> value
                }
            }
            PrefType.STRING -> {
                val value = raw as? String ?: return null
                if (value.length > MAX_STRING_VALUE_LENGTH) return null
                when (key) {
                    "HOME_SECTION_ORDER" -> value.takeIf { it in VALID_SECTION_ORDERS } ?: "clock_first"
                    "PRIVATE_SPACE_PLACEMENT" -> value.takeIf { it in VALID_PLACEMENTS } ?: PrivateSpacePlacement.BOTTOM
                    "ANIMATION_SPEED" -> value.takeIf { it in VALID_ANIMATION_SPEEDS } ?: AnimationSpeed.STANDARD
                    "LEFT_SWIPE_ACTION", "RIGHT_SWIPE_ACTION" -> value.takeIf { it in VALID_SWIPE_ACTIONS }
                    "CLOCK_COLOR", "HOME_APPS_COLOR", "PRIVATE_SPACE_ICON_COLOR" -> HomeColor.parse(value).key
                    else -> value
                }
            }
            PrefType.STRING_SET -> {
                val rawSet = raw as? Set<*> ?: return null
                rawSet.mapNotNull { it as? String }.toSet()
            }
        }
    }

    /** Returns a copy of [raw] filtered to valid exportable prefs + string renames for snapshotting. */
    fun sanitizeSnapshotEntries(raw: Map<String, *>): Pair<Map<String, Any>, Map<String, String>> {
        val prefs = LinkedHashMap<String, Any>()
        val renames = LinkedHashMap<String, String>()
        raw.forEach { (key, value) ->
            when {
                isExportablePrefKey(key) -> sanitizeKnownValue(key, value)?.let { prefs[key] = it }
                isAppRenameKey(key) && value is String && value.length <= MAX_STRING_VALUE_LENGTH ->
                    renames[key] = value
            }
        }
        return prefs to renames
    }
}

@Serializable
data class TypedPrefEntry(
    val type: String,
    val bool: Boolean? = null,
    val int: Int? = null,
    val long: Long? = null,
    val float: Float? = null,
    val string: String? = null,
    val stringSet: List<String>? = null,
)

@Serializable
data class VoidConfigBackup(
    val format: String = PrefsGuardrails.BACKUP_FORMAT_ID,
    val schemaVersion: Int = PrefsGuardrails.BACKUP_SCHEMA_VERSION,
    val prefsSchemaVersion: Int = PrefsGuardrails.CURRENT_SCHEMA_VERSION,
    val appVersion: String = "",
    val exportedAtMs: Long = 0L,
    val preferences: Map<String, TypedPrefEntry> = emptyMap(),
    val appRenames: Map<String, String> = emptyMap(),
)

enum class ConfigImportError {
    EMPTY,
    TOO_LARGE,
    INVALID_JSON,
    UNSUPPORTED_FORMAT,
    UNSUPPORTED_SCHEMA,
    NO_VALID_SETTINGS,
}

sealed interface ConfigImportResult {
    data class Success(
        val backup: VoidConfigBackup,
        val preferences: Map<String, Any>,
        val appRenames: Map<String, String>,
        val skippedCount: Int,
    ) : ConfigImportResult

    data class Failure(val error: ConfigImportError) : ConfigImportResult
}

/** Encodes and decodes [VoidConfigBackup] JSON with strict type and domain validation. */
@OptIn(ExperimentalSerializationApi::class)
object ConfigBackupCodec {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    /** Serializes exportable launcher preferences and app renames into deterministic JSON. */
    fun encode(
        allPrefs: Map<String, *>,
        appVersion: String,
        exportedAtMs: Long,
    ): String {
        val (validPrefs, validRenames) = PrefsGuardrails.sanitizeSnapshotEntries(allPrefs)
        val encodedPrefs = validPrefs.toSortedMap().mapValues { (_, value) -> toEntry(value) }
        val sortedRenames = validRenames.toSortedMap()
        val backup = VoidConfigBackup(
            format = PrefsGuardrails.BACKUP_FORMAT_ID,
            schemaVersion = PrefsGuardrails.BACKUP_SCHEMA_VERSION,
            prefsSchemaVersion = PrefsGuardrails.CURRENT_SCHEMA_VERSION,
            appVersion = appVersion,
            exportedAtMs = exportedAtMs,
            preferences = encodedPrefs,
            appRenames = sortedRenames,
        )
        return json.encodeToString(VoidConfigBackup.serializer(), backup)
    }

    /** Counts how many portable settings and rename entries would be written by [encode]. */
    fun countExportable(allPrefs: Map<String, *>): Pair<Int, Int> {
        val (validPrefs, validRenames) = PrefsGuardrails.sanitizeSnapshotEntries(allPrefs)
        return validPrefs.size to validRenames.size
    }

    /** Validates and decodes an imported backup JSON string without touching SharedPreferences. */
    fun decode(rawJson: String): ConfigImportResult {
        if (rawJson.isBlank()) return ConfigImportResult.Failure(ConfigImportError.EMPTY)
        if (rawJson.toByteArray(Charsets.UTF_8).size > PrefsGuardrails.MAX_BACKUP_BYTES) {
            return ConfigImportResult.Failure(ConfigImportError.TOO_LARGE)
        }
        val backup = try {
            json.decodeFromString(VoidConfigBackup.serializer(), rawJson)
        } catch (_: Exception) {
            return ConfigImportResult.Failure(ConfigImportError.INVALID_JSON)
        }
        if (backup.format != PrefsGuardrails.BACKUP_FORMAT_ID) {
            return ConfigImportResult.Failure(ConfigImportError.UNSUPPORTED_FORMAT)
        }
        if (backup.schemaVersion !in 1..PrefsGuardrails.BACKUP_SCHEMA_VERSION) {
            return ConfigImportResult.Failure(ConfigImportError.UNSUPPORTED_SCHEMA)
        }
        if (backup.preferences.size + backup.appRenames.size > PrefsGuardrails.MAX_BACKUP_ENTRIES) {
            return ConfigImportResult.Failure(ConfigImportError.TOO_LARGE)
        }

        val validPrefs = LinkedHashMap<String, Any>()
        val validRenames = LinkedHashMap<String, String>()
        var skipped = 0

        backup.preferences.forEach { (key, entry) ->
            if (!PrefsGuardrails.isExportablePrefKey(key)) {
                skipped++
                return@forEach
            }
            val expectedType = PrefsGuardrails.KNOWN_KEY_TYPES[key]
            val entryType = PrefsGuardrails.PrefType.fromWireName(entry.type)
            val decoded = if (entryType == expectedType) fromEntry(entryType, entry) else null
            val sanitized = decoded?.let { PrefsGuardrails.sanitizeKnownValue(key, it) }
            if (sanitized != null) {
                validPrefs[key] = sanitized
            } else {
                skipped++
            }
        }

        backup.appRenames.forEach { (key, value) ->
            if (PrefsGuardrails.isAppRenameKey(key) && value.length <= PrefsGuardrails.MAX_STRING_VALUE_LENGTH) {
                validRenames[key] = value
            } else {
                skipped++
            }
        }

        if (validPrefs.isEmpty() && validRenames.isEmpty()) {
            return ConfigImportResult.Failure(ConfigImportError.NO_VALID_SETTINGS)
        }
        return ConfigImportResult.Success(
            backup = backup,
            preferences = validPrefs,
            appRenames = validRenames,
            skippedCount = skipped,
        )
    }

    private fun toEntry(value: Any): TypedPrefEntry = when (value) {
        is Boolean -> TypedPrefEntry(PrefsGuardrails.PrefType.BOOLEAN.wireName, bool = value)
        is Int -> TypedPrefEntry(PrefsGuardrails.PrefType.INT.wireName, int = value)
        is Long -> TypedPrefEntry(PrefsGuardrails.PrefType.LONG.wireName, long = value)
        is Float -> TypedPrefEntry(PrefsGuardrails.PrefType.FLOAT.wireName, float = value)
        is String -> TypedPrefEntry(PrefsGuardrails.PrefType.STRING.wireName, string = value)
        is Set<*> -> TypedPrefEntry(
            PrefsGuardrails.PrefType.STRING_SET.wireName,
            stringSet = value.mapNotNull { it as? String }.sorted(),
        )
        else -> throw IllegalArgumentException("Unsupported pref value type: ${value::class.simpleName}")
    }

    private fun fromEntry(expected: PrefsGuardrails.PrefType?, entry: TypedPrefEntry): Any? = when (expected) {
        PrefsGuardrails.PrefType.BOOLEAN -> entry.bool
        PrefsGuardrails.PrefType.INT -> entry.int
        PrefsGuardrails.PrefType.LONG -> entry.long
        PrefsGuardrails.PrefType.FLOAT -> entry.float
        PrefsGuardrails.PrefType.STRING -> entry.string
        PrefsGuardrails.PrefType.STRING_SET -> entry.stringSet?.toSet()
        null -> null
    }
}
