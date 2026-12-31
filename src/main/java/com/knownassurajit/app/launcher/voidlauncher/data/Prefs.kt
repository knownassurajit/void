package com.knownassurajit.app.launcher.voidlauncher.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import android.view.Gravity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import com.knownassurajit.app.launcher.voidlauncher.helper.FocusEvaluation
import com.knownassurajit.app.launcher.voidlauncher.helper.FocusRuntimeState
import com.knownassurajit.app.launcher.voidlauncher.helper.FocusSchedule
import com.knownassurajit.app.launcher.voidlauncher.helper.FocusScheduleCodec
import com.knownassurajit.app.launcher.voidlauncher.helper.FocusScheduleEngine
import com.knownassurajit.app.launcher.voidlauncher.helper.HiddenAppsHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.HiddenAppsSecurityQuestion
import com.knownassurajit.app.launcher.voidlauncher.helper.HomeLayoutHelper
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.HomeStyle
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.HomeColor
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.HomeTextColor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class HomescreenPreferences(
    val appHorizontalAlignment: Int,
    val appVerticalAlignment: Int,
    val clockHorizontalAlignment: Int,
    val clockVerticalAlignment: Int,
    val showClock: Boolean,
    val showDate: Boolean,
    val showScreenTime: Boolean,
    val showHomeApps: Boolean,
    val maxApps: Int,
    val clockSectionWeight: Float,
    val clockSizeScale: Float,
    val dateSizeScale: Float,
    val screenTimeSizeScale: Float,
    val homeSectionOrder: String,
    val homeTextSizeScale: Float,
    val appDrawerTextSizeScale: Float,
    val appSpacingDp: Float,
    val showStatusBar: Boolean,
    val leftSwipeAction: String,
    val rightSwipeAction: String,
    val enableGestures: Boolean,
    val enableSwipeDownNotifications: Boolean,
    val appFont: String,
    val use24HourClock: Boolean,
    val showSeconds: Boolean,
    val privateSpacePlacement: String,
    val animationSpeed: String,
    val contentSwipeToBack: Boolean,
    val clockOpacity: Float = HomeStyle.MAX_OPACITY,
    val homeAppsOpacity: Float = HomeStyle.MAX_OPACITY,
    val clockColor: String = HomeTextColor.Default.key,
    val homeAppsColor: String = HomeTextColor.Default.key,
    val clockFontWeight: Int = HomeStyle.DEFAULT_CLOCK_WEIGHT,
    val homeAppsFontWeight: Int = HomeStyle.DEFAULT_APP_WEIGHT,
    val homeSidePaddingDp: Float = HomeStyle.DEFAULT_SIDE_PADDING_DP,
    val focusModeEnabled: Boolean = false,
    val focusModeHoldSeconds: Int = FocusScheduleEngine.DEFAULT_HOLD_SECONDS,
    val doubleTapToLockEnabled: Boolean = false
)

data class HomeAppSlot(
    val label: String,
    val packageName: String,
    val activityClassName: String?,
    val userString: String,
    val isShortcut: Boolean = false,
    val shortcutId: String = ""
)

data class ConfigExportPayload(
    val json: String,
    val settingsCount: Int,
    val renamesCount: Int,
)

data class ConfigImportApplied(
    val settingsCount: Int,
    val renamesCount: Int,
    val skippedCount: Int,
)

class Prefs private constructor(context: Context) {
    var backupScheduleMode: String
        get() = safeStringNullable("BACKUP_SCHEDULE_MODE")
            ?: VoidDataStore.getString(VoidDataStore.KEY_BACKUP_SCHEDULE_MODE, "OFF")
        set(value) {
            val normalized = when (value) {
                "WEEKLY", "DAILY" -> value
                else -> "OFF"
            }
            prefs.edit { putString("BACKUP_SCHEDULE_MODE", normalized) }
            VoidDataStore.setStringAsync(appContext, VoidDataStore.KEY_BACKUP_SCHEDULE_MODE, normalized)
        }

    var backupTreeUri: String
        get() = safeStringNullable("BACKUP_TREE_URI")
            ?: VoidDataStore.getString(VoidDataStore.KEY_BACKUP_TREE_URI, "")
        set(value) {
            prefs.edit { putString("BACKUP_TREE_URI", value) }
            VoidDataStore.setStringAsync(appContext, VoidDataStore.KEY_BACKUP_TREE_URI, value)
        }

    var backupRetentionCount: Int
        get() = safeInt("BACKUP_RETENTION_COUNT", 5).coerceIn(1, 14)
        set(value) {
            val coerced = value.coerceIn(1, 14)
            prefs.edit { putInt("BACKUP_RETENTION_COUNT", coerced) }
            VoidDataStore.setIntAsync(appContext, VoidDataStore.KEY_BACKUP_RETENTION_COUNT, coerced)
        }

    var lastAutoBackupMillis: Long
        get() = safeLong("LAST_AUTO_BACKUP_MS", 0L)
        set(value) {
            prefs.edit { putLong("LAST_AUTO_BACKUP_MS", value) }
            VoidDataStore.setLongAsync(appContext, VoidDataStore.KEY_LAST_AUTO_BACKUP_MS, value)
        }

    companion object {
        @Volatile
        private var instance: Prefs? = null

        fun get(context: Context): Prefs {
            instance?.let { return it }
            return synchronized(this) {
                instance ?: Prefs(context.applicationContext).also { instance = it }
            }
        }
    }

    private val PREFS_FILENAME = "com.knownassurajit.app.launcher.voidlauncher"
    private val LEGACY_PREFS_FILENAMES: List<String> = emptyList()

    private val FIRST_OPEN = "FIRST_OPEN"
    private val FIRST_OPEN_TIME = "FIRST_OPEN_TIME"
    private val FIRST_SETTINGS_OPEN = "FIRST_SETTINGS_OPEN"
    private val FIRST_HIDE = "FIRST_HIDE"
    private val USER_STATE = "USER_STATE"
    private val LOCK_MODE = "LOCK_MODE"
    private val HOME_APPS_NUM = "HOME_APPS_NUM"
    private val AUTO_SHOW_KEYBOARD = "AUTO_SHOW_KEYBOARD"
    private val KEYBOARD_MESSAGE = "KEYBOARD_MESSAGE"

    private val HOME_ALIGNMENT = "HOME_ALIGNMENT"
    private val HOME_BOTTOM_ALIGNMENT = "HOME_BOTTOM_ALIGNMENT"
    private val HOME_VERTICAL_ALIGNMENT = "HOME_VERTICAL_ALIGNMENT"
    private val APP_LABEL_ALIGNMENT = "APP_LABEL_ALIGNMENT"
    private val STATUS_BAR = "STATUS_BAR"
    private val DATE_TIME_VISIBILITY = "DATE_TIME_VISIBILITY"
    private val SWIPE_LEFT_ENABLED = "SWIPE_LEFT_ENABLED"
    private val SWIPE_RIGHT_ENABLED = "SWIPE_RIGHT_ENABLED"
    private val SWIPE_UP_ENABLED = "SWIPE_UP_ENABLED"
    private val HIDDEN_APPS = "HIDDEN_APPS"
    private val HIDDEN_APPS_UPDATED = "HIDDEN_APPS_UPDATED"
    private val SHOW_HINT_COUNTER = "SHOW_HINT_COUNTER"
    private val APP_THEME = "APP_THEME"
    private val ABOUT_CLICKED = "ABOUT_CLICKED"
    private val RATE_CLICKED = "RATE_CLICKED"
    private val WALLPAPER_MSG_SHOWN = "WALLPAPER_MSG_SHOWN"
    private val SHARE_SHOWN_TIME = "SHARE_SHOWN_TIME"
    private val SWIPE_DOWN_ACTION = "SWIPE_DOWN_ACTION"
    private val TEXT_SIZE_SCALE = "TEXT_SIZE_SCALE" // Legacy
    private val HOME_TEXT_SIZE_SCALE = "HOME_TEXT_SIZE_SCALE"
    private val APP_DRAWER_TEXT_SIZE_SCALE = "APP_DRAWER_TEXT_SIZE_SCALE"
    private val PRO_MESSAGE_SHOWN = "PRO_MESSAGE_SHOWN"
    private val HIDE_SET_DEFAULT_LAUNCHER = "HIDE_SET_DEFAULT_LAUNCHER"
    private val SCREEN_TIME_LAST_UPDATED = "SCREEN_TIME_LAST_UPDATED"
    private val LAUNCHER_RESTART_TIMESTAMP = "LAUNCHER_RECREATE_TIMESTAMP"
    private val SHOWN_ON_DAY_OF_YEAR = "SHOWN_ON_DAY_OF_YEAR"
    private val SHOW_CLOCK_WIDGET = "SHOW_CLOCK_WIDGET"
    private val SHOW_DATE_WIDGET = "SHOW_DATE_WIDGET"
    private val SHOW_CLOCK_SECONDS = "SHOW_CLOCK_SECONDS"
    private val SHOW_SCREEN_TIME_WIDGET = "SHOW_SCREEN_TIME_WIDGET"
    private val SHOW_HOME_APPS = "SHOW_HOME_APPS"
    private val CLOCK_ALIGNMENT = "CLOCK_ALIGNMENT"
    private val CLOCK_VERTICAL_ALIGNMENT = "CLOCK_VERTICAL_ALIGNMENT"
    private val LEFT_SWIPE_ACTION = "LEFT_SWIPE_ACTION"
    private val RIGHT_SWIPE_ACTION = "RIGHT_SWIPE_ACTION"
    private val MAX_HOME_APPS = "MAX_HOME_APPS"
    private val SHOW_ALPHABET_CATEGORIES = "SHOW_ALPHABET_CATEGORIES"
    private val CLOCK_SECTION_WEIGHT = "CLOCK_SECTION_WEIGHT"
    private val CLOCK_SIZE_SCALE = "CLOCK_SIZE_SCALE"
    private val DATE_SIZE_SCALE = "DATE_SIZE_SCALE"
    private val SCREEN_TIME_SIZE_SCALE = "SCREEN_TIME_SIZE_SCALE"
    private val HOME_SECTION_ORDER = "HOME_SECTION_ORDER"
    private val PRIVATE_SPACE_ENABLED = "PRIVATE_SPACE_ENABLED"
    private val ENABLE_GESTURES = "ENABLE_GESTURES"
    private val ENABLE_SWIPE_DOWN_NOTIFICATIONS = "ENABLE_SWIPE_DOWN_NOTIFICATIONS"
    private val ENABLE_NOTIFICATION_SUMMARY = "ENABLE_NOTIFICATION_SUMMARY"
    private val ENABLE_WIDGETS = "ENABLE_WIDGETS"
    private val ENABLE_NOTES = "ENABLE_NOTES"
    private val APP_SPACING_DP = "APP_SPACING_DP"
    private val APP_FONT = "APP_FONT"
    private val USE_24_HOUR_CLOCK = "USE_24_HOUR_CLOCK"
    private val PRIVATE_SPACE_PLACEMENT = "PRIVATE_SPACE_PLACEMENT"
    private val ANIMATION_SPEED = "ANIMATION_SPEED"
    private val CONTENT_SWIPE_TO_BACK = "CONTENT_SWIPE_TO_BACK"
    private val NOTES_TITLE_ALIGNMENT = "NOTES_TITLE_ALIGNMENT"
    private val CLOCK_OPACITY = "CLOCK_OPACITY"
    private val HOME_APPS_OPACITY = "HOME_APPS_OPACITY"
    private val CLOCK_COLOR = "CLOCK_COLOR"
    private val HOME_APPS_COLOR = "HOME_APPS_COLOR"
    private val CLOCK_FONT_WEIGHT = "CLOCK_FONT_WEIGHT"
    private val HOME_APPS_FONT_WEIGHT = "HOME_APPS_FONT_WEIGHT"
    private val HOME_SIDE_PADDING_DP = "HOME_SIDE_PADDING_DP"
    private val WIDGET_POSITIONS = "WIDGET_POSITIONS"
    private val PRIVATE_SPACE_ICON_COLOR = "PRIVATE_SPACE_ICON_COLOR"
    private val FOCUS_MODE_ENABLED = "FOCUS_MODE_ENABLED"
    private val FOCUS_MODE_SCHEDULES = "FOCUS_MODE_SCHEDULES"
    private val FOCUS_MODE_SCHEDULES_ENABLED = "FOCUS_MODE_SCHEDULES_ENABLED"
    private val FOCUS_MODE_HOLD_SECONDS = "FOCUS_MODE_HOLD_SECONDS"
    private val FOCUS_MODE_MANUAL_ACTIVE = "FOCUS_MODE_MANUAL_ACTIVE"
    private val FOCUS_MODE_MANUAL_END_MILLIS = "FOCUS_MODE_MANUAL_END_MILLIS"
    private val FOCUS_MODE_SUPPRESSED_UNTIL_MILLIS = "FOCUS_MODE_SUPPRESSED_UNTIL_MILLIS"
    private val FOCUS_MODE_SYNC_DND = "FOCUS_MODE_SYNC_DND"
    private val FOCUS_MODE_PREV_INTERRUPTION_FILTER = "FOCUS_MODE_PREV_INTERRUPTION_FILTER"
    private val DOUBLE_TAP_TO_LOCK = "DOUBLE_TAP_TO_LOCK"
    private val HIDDEN_APPS_PIN_HASH = "HIDDEN_APPS_PIN_HASH"
    private val HIDDEN_APPS_PIN_SALT = "HIDDEN_APPS_PIN_SALT"

    private val APP_NAME_1 = "APP_NAME_1"
    private val APP_NAME_2 = "APP_NAME_2"
    private val APP_NAME_3 = "APP_NAME_3"
    private val APP_NAME_4 = "APP_NAME_4"
    private val APP_NAME_5 = "APP_NAME_5"
    private val APP_NAME_6 = "APP_NAME_6"
    private val APP_NAME_7 = "APP_NAME_7"
    private val APP_NAME_8 = "APP_NAME_8"
    private val APP_NAME_9 = "APP_NAME_9"
    private val APP_NAME_10 = "APP_NAME_10"
    private val APP_PACKAGE_1 = "APP_PACKAGE_1"
    private val APP_PACKAGE_2 = "APP_PACKAGE_2"
    private val APP_PACKAGE_3 = "APP_PACKAGE_3"
    private val APP_PACKAGE_4 = "APP_PACKAGE_4"
    private val APP_PACKAGE_5 = "APP_PACKAGE_5"
    private val APP_PACKAGE_6 = "APP_PACKAGE_6"
    private val APP_PACKAGE_7 = "APP_PACKAGE_7"
    private val APP_PACKAGE_8 = "APP_PACKAGE_8"
    private val APP_PACKAGE_9 = "APP_PACKAGE_9"
    private val APP_PACKAGE_10 = "APP_PACKAGE_10"
    private val APP_ACTIVITY_CLASS_NAME_1 = "APP_ACTIVITY_CLASS_NAME_1"
    private val APP_ACTIVITY_CLASS_NAME_2 = "APP_ACTIVITY_CLASS_NAME_2"
    private val APP_ACTIVITY_CLASS_NAME_3 = "APP_ACTIVITY_CLASS_NAME_3"
    private val APP_ACTIVITY_CLASS_NAME_4 = "APP_ACTIVITY_CLASS_NAME_4"
    private val APP_ACTIVITY_CLASS_NAME_5 = "APP_ACTIVITY_CLASS_NAME_5"
    private val APP_ACTIVITY_CLASS_NAME_6 = "APP_ACTIVITY_CLASS_NAME_6"
    private val APP_ACTIVITY_CLASS_NAME_7 = "APP_ACTIVITY_CLASS_NAME_7"
    private val APP_ACTIVITY_CLASS_NAME_8 = "APP_ACTIVITY_CLASS_NAME_8"
    private val APP_ACTIVITY_CLASS_NAME_9 = "APP_ACTIVITY_CLASS_NAME_9"
    private val APP_ACTIVITY_CLASS_NAME_10 = "APP_ACTIVITY_CLASS_NAME_10"
    private val APP_USER_1 = "APP_USER_1"
    private val APP_USER_2 = "APP_USER_2"
    private val APP_USER_3 = "APP_USER_3"
    private val APP_USER_4 = "APP_USER_4"
    private val APP_USER_5 = "APP_USER_5"
    private val APP_USER_6 = "APP_USER_6"
    private val APP_USER_7 = "APP_USER_7"
    private val APP_USER_8 = "APP_USER_8"
    private val APP_USER_9 = "APP_USER_9"
    private val APP_USER_10 = "APP_USER_10"

    private val APP_NAME_SWIPE_LEFT = "APP_NAME_SWIPE_LEFT"
    private val APP_NAME_SWIPE_RIGHT = "APP_NAME_SWIPE_RIGHT"
    private val APP_PACKAGE_SWIPE_LEFT = "APP_PACKAGE_SWIPE_LEFT"
    private val APP_PACKAGE_SWIPE_RIGHT = "APP_PACKAGE_SWIPE_RIGHT"
    private val APP_ACTIVITY_CLASS_NAME_SWIPE_LEFT = "APP_ACTIVITY_CLASS_NAME_SWIPE_LEFT"
    private val APP_ACTIVITY_CLASS_NAME_SWIPE_RIGHT = "APP_ACTIVITY_CLASS_NAME_SWIPE_RIGHT"
    private val APP_USER_SWIPE_LEFT = "APP_USER_SWIPE_LEFT"
    private val APP_USER_SWIPE_RIGHT = "APP_USER_SWIPE_RIGHT"
    private val CLOCK_APP_PACKAGE = "CLOCK_APP_PACKAGE"
    private val CLOCK_APP_USER = "CLOCK_APP_USER"
    private val CLOCK_APP_CLASS_NAME = "CLOCK_APP_CLASS_NAME"
    private val CALENDAR_APP_PACKAGE = "CALENDAR_APP_PACKAGE"
    private val CALENDAR_APP_USER = "CALENDAR_APP_USER"
    private val CALENDAR_APP_CLASS_NAME = "CALENDAR_APP_CLASS_NAME"

    private val IS_SHORTCUT_1 = "IS_SHORTCUT_1"
    private val SHORTCUT_ID_1 = "SHORTCUT_ID_1"
    private val IS_SHORTCUT_2 = "IS_SHORTCUT_2"
    private val SHORTCUT_ID_2 = "SHORTCUT_ID_2"
    private val IS_SHORTCUT_3 = "IS_SHORTCUT_3"
    private val SHORTCUT_ID_3 = "SHORTCUT_ID_3"
    private val IS_SHORTCUT_4 = "IS_SHORTCUT_4"
    private val SHORTCUT_ID_4 = "SHORTCUT_ID_4"
    private val IS_SHORTCUT_5 = "IS_SHORTCUT_5"
    private val SHORTCUT_ID_5 = "SHORTCUT_ID_5"
    private val IS_SHORTCUT_6 = "IS_SHORTCUT_6"
    private val SHORTCUT_ID_6 = "SHORTCUT_ID_6"
    private val IS_SHORTCUT_7 = "IS_SHORTCUT_7"
    private val SHORTCUT_ID_7 = "SHORTCUT_ID_7"
    private val IS_SHORTCUT_8 = "IS_SHORTCUT_8"
    private val SHORTCUT_ID_8 = "SHORTCUT_ID_8"
    private val IS_SHORTCUT_9 = "IS_SHORTCUT_9"
    private val SHORTCUT_ID_9 = "SHORTCUT_ID_9"
    private val IS_SHORTCUT_10 = "IS_SHORTCUT_10"
    private val SHORTCUT_ID_10 = "SHORTCUT_ID_10"

    private val SHORTCUT_ID_SWIPE_LEFT = "SHORTCUT_ID_SWIPE_LEFT"
    private val IS_SHORTCUT_SWIPE_LEFT = "IS_SHORTCUT_SWIPE_LEFT"
    private val SHORTCUT_ID_SWIPE_RIGHT = "SHORTCUT_ID_SWIPE_RIGHT"
    private val IS_SHORTCUT_SWIPE_RIGHT = "IS_SHORTCUT_SWIPE_RIGHT"

    private val prefs: SharedPreferences
    private val snapshotPrefs: SharedPreferences
    @Volatile
    private var hasSnapshotablePrefs: Boolean = false

    private val homescreenPrefKeys = setOf(
        HOME_ALIGNMENT,
        HOME_VERTICAL_ALIGNMENT,
        HOME_BOTTOM_ALIGNMENT,
        SHOW_CLOCK_WIDGET,
        SHOW_DATE_WIDGET,
        SHOW_SCREEN_TIME_WIDGET,
        SHOW_HOME_APPS,
        CLOCK_ALIGNMENT,
        CLOCK_VERTICAL_ALIGNMENT,
        MAX_HOME_APPS,
        CLOCK_SECTION_WEIGHT,
        CLOCK_SIZE_SCALE,
        DATE_SIZE_SCALE,
        SCREEN_TIME_SIZE_SCALE,
        SHOW_CLOCK_SECONDS,
        HOME_SECTION_ORDER,
        HOME_TEXT_SIZE_SCALE,
        APP_DRAWER_TEXT_SIZE_SCALE,
        APP_SPACING_DP,
        STATUS_BAR,
        LEFT_SWIPE_ACTION,
        RIGHT_SWIPE_ACTION,
        ENABLE_GESTURES,
        ENABLE_SWIPE_DOWN_NOTIFICATIONS,
        APP_FONT,
        USE_24_HOUR_CLOCK,
        PRIVATE_SPACE_PLACEMENT,
        ANIMATION_SPEED,
        CONTENT_SWIPE_TO_BACK,
        CLOCK_OPACITY,
        HOME_APPS_OPACITY,
        CLOCK_COLOR,
        HOME_APPS_COLOR,
        CLOCK_FONT_WEIGHT,
        HOME_APPS_FONT_WEIGHT,
        HOME_SIDE_PADDING_DP,
        FOCUS_MODE_ENABLED,
        FOCUS_MODE_SCHEDULES,
        FOCUS_MODE_SCHEDULES_ENABLED,
        FOCUS_MODE_HOLD_SECONDS,
        FOCUS_MODE_MANUAL_ACTIVE,
        FOCUS_MODE_MANUAL_END_MILLIS,
        FOCUS_MODE_SUPPRESSED_UNTIL_MILLIS,
        FOCUS_MODE_SYNC_DND,
        DOUBLE_TAP_TO_LOCK,
        HIDDEN_APPS
    )

    private val appContext = context.applicationContext

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        // Android sends key == null on clear(); never propagate a wipe into the recovery snapshot.
        if (key == null) return@OnSharedPreferenceChangeListener
        if (key in homescreenPrefKeys) emitHomescreenPrefs()
        mirrorKeyToSnapshot(key)
        val rawValue = prefs.all[key]
        if (rawValue != null && !key.startsWith("HIDDEN_APPS_")) {
            VoidDataStore.mirrorValueAsync(appContext, key, rawValue)
        }
    }

    private val _homescreenPreferences: MutableStateFlow<HomescreenPreferences>
    val homescreenPreferences: StateFlow<HomescreenPreferences>

    init {
        val activePrefs = context.getSharedPreferences(PREFS_FILENAME, Context.MODE_PRIVATE)
        snapshotPrefs = context.getSharedPreferences(PrefsGuardrails.SNAPSHOT_PREFS_FILENAME, Context.MODE_PRIVATE)
        prefs = activePrefs

        migrateLegacyPrefsFiles(context)
        val recoveredFromDataStore = VoidDataStore.restoreIntoSharedPrefsIfNeeded(appContext, activePrefs)
        restoreSnapshotIfWiped()
        ensureMaxHomeAppsResolved()
        migrateSwipeSides()
        runSchemaMigrations()

        hasSnapshotablePrefs = PrefsGuardrails.shouldUpdateSnapshot(prefs.all)
        if (hasSnapshotablePrefs &&
            (recoveredFromDataStore > 0 ||
                safeInt(PrefsGuardrails.SCHEMA_VERSION_KEY, 0, snapshotPrefs) < PrefsGuardrails.CURRENT_SCHEMA_VERSION)
        ) {
            persistFullSnapshot(commit = true)
        }

        VoidDataStore.ensureStarted(appContext)
        _homescreenPreferences = MutableStateFlow(readHomescreenPreferences())
        homescreenPreferences = _homescreenPreferences.asStateFlow()
        prefs.registerOnSharedPreferenceChangeListener(prefsListener)
    }

    /**
     * Copies values from genuinely distinct legacy preference files into [prefs] if [prefs] is
     * empty. Guards against self-migration so the active file can never be cleared.
     */
    private fun migrateLegacyPrefsFiles(context: Context) {
        if (prefs.all.isNotEmpty()) return
        for (legacyName in LEGACY_PREFS_FILENAMES) {
            if (!PrefsGuardrails.shouldMigrateFile(legacyName, PREFS_FILENAME)) continue
            val oldPrefs = context.getSharedPreferences(legacyName, Context.MODE_PRIVATE)
            if (oldPrefs.all.isEmpty()) continue
            val copied = oldPrefs.all.toMap()
            prefs.edit(commit = true) {
                copied.forEach { (key, value) -> putDynamicValue(key, value) }
            }
            oldPrefs.edit(commit = true) { clear() }
            Log.i("Prefs", "legacy_prefs_migrated count=${copied.size}")
            return
        }
    }

    /** Recovers user preferences from the local snapshot if the active file appears wiped. */
    private fun restoreSnapshotIfWiped() {
        val activeAll = prefs.all
        val snapshotAll = snapshotPrefs.all
        if (!PrefsGuardrails.shouldRestoreFromSnapshot(activeAll, snapshotAll)) return
        val (restoredPrefs, restoredRenames) = PrefsGuardrails.sanitizeSnapshotEntries(snapshotAll)
        if (restoredPrefs.isEmpty() && restoredRenames.isEmpty()) return
        prefs.edit(commit = true) {
            restoredPrefs.forEach { (key, value) -> putDynamicValue(key, value) }
            restoredRenames.forEach { (key, value) -> putString(key, value) }
            putBoolean(SwipeSideMigration.DONE_KEY, true)
            putInt(PrefsGuardrails.SCHEMA_VERSION_KEY, PrefsGuardrails.CURRENT_SCHEMA_VERSION)
        }
        Log.w("Prefs", "prefs_restored_from_snapshot prefs=${restoredPrefs.size} renames=${restoredRenames.size}")
    }

    /** Additive, non-destructive schema version tracking for future upgrades. */
    private fun runSchemaMigrations() {
        val storedVersion = safeInt(PrefsGuardrails.SCHEMA_VERSION_KEY, 0)
        if (storedVersion >= PrefsGuardrails.CURRENT_SCHEMA_VERSION) return
        prefs.edit(commit = true) {
            putInt(PrefsGuardrails.SCHEMA_VERSION_KEY, PrefsGuardrails.CURRENT_SCHEMA_VERSION)
        }
        Log.i("Prefs", "prefs_schema_migrated from=$storedVersion to=${PrefsGuardrails.CURRENT_SCHEMA_VERSION}")
    }

    private fun mirrorKeyToSnapshot(key: String) {
        val isExportable = PrefsGuardrails.isExportablePrefKey(key)
        val isRename = PrefsGuardrails.isAppRenameKey(key)
        if (!isExportable && !isRename) return
        if (!prefs.contains(key)) {
            if (hasSnapshotablePrefs && PrefsGuardrails.shouldUpdateSnapshot(prefs.all)) {
                snapshotPrefs.edit { remove(key) }
            }
            return
        }
        val raw: Any? = if (isExportable) {
            when (PrefsGuardrails.KNOWN_KEY_TYPES[key]) {
                PrefsGuardrails.PrefType.BOOLEAN -> try { prefs.getBoolean(key, false) } catch (_: ClassCastException) { null }
                PrefsGuardrails.PrefType.INT -> try { prefs.getInt(key, 0) } catch (_: ClassCastException) { null }
                PrefsGuardrails.PrefType.LONG -> try { prefs.getLong(key, 0L) } catch (_: ClassCastException) { null }
                PrefsGuardrails.PrefType.FLOAT -> try { prefs.getFloat(key, 0f) } catch (_: ClassCastException) { null }
                PrefsGuardrails.PrefType.STRING -> safeStringNullable(key)
                PrefsGuardrails.PrefType.STRING_SET -> safeStringSet(key)
                null -> null
            }
        } else {
            safeStringNullable(key)
        }
        val sanitized = when {
            isExportable -> PrefsGuardrails.sanitizeKnownValue(key, raw)
            raw is String && raw.length <= PrefsGuardrails.MAX_STRING_VALUE_LENGTH -> raw
            else -> null
        } ?: return
        hasSnapshotablePrefs = true
        snapshotPrefs.edit {
            putDynamicValue(key, sanitized)
            putInt(PrefsGuardrails.SCHEMA_VERSION_KEY, PrefsGuardrails.CURRENT_SCHEMA_VERSION)
            putBoolean(SwipeSideMigration.DONE_KEY, true)
        }
    }

    private fun persistFullSnapshot(commit: Boolean) {
        val (validPrefs, validRenames) = PrefsGuardrails.sanitizeSnapshotEntries(prefs.all)
        if (validPrefs.isEmpty() && validRenames.isEmpty()) return
        snapshotPrefs.edit(commit = commit) {
            validPrefs.forEach { (key, value) -> putDynamicValue(key, value) }
            validRenames.forEach { (key, value) -> putString(key, value) }
            putInt(PrefsGuardrails.SCHEMA_VERSION_KEY, PrefsGuardrails.CURRENT_SCHEMA_VERSION)
            putBoolean(SwipeSideMigration.DONE_KEY, true)
        }
    }

    private fun SharedPreferences.Editor.putDynamicValue(key: String, value: Any?) {
        when (value) {
            null -> remove(key)
            is Boolean -> putBoolean(key, value)
            is Int -> putInt(key, value)
            is Long -> putLong(key, value)
            is Float -> if (value.isFinite()) putFloat(key, value)
            is String -> putString(key, value)
            is Set<*> -> putStringSet(key, value.mapNotNull { it as? String }.toSet())
        }
    }

    private fun safeBoolean(key: String, default: Boolean, source: SharedPreferences = prefs): Boolean = try {
        source.getBoolean(key, default)
    } catch (_: ClassCastException) {
        Log.w("Prefs", "pref_type_mismatch key=$key expected=boolean")
        default
    }

    private fun safeInt(key: String, default: Int, source: SharedPreferences = prefs): Int = try {
        source.getInt(key, default)
    } catch (_: ClassCastException) {
        Log.w("Prefs", "pref_type_mismatch key=$key expected=int")
        default
    }

    private fun safeLong(key: String, default: Long, source: SharedPreferences = prefs): Long = try {
        source.getLong(key, default)
    } catch (_: ClassCastException) {
        Log.w("Prefs", "pref_type_mismatch key=$key expected=long")
        default
    }

    private fun safeFloat(key: String, default: Float, source: SharedPreferences = prefs): Float = try {
        source.getFloat(key, default).takeIf { it.isFinite() } ?: default
    } catch (_: ClassCastException) {
        Log.w("Prefs", "pref_type_mismatch key=$key expected=float")
        default
    }

    private fun safeString(key: String, default: String, source: SharedPreferences = prefs): String = try {
        source.getString(key, default) ?: default
    } catch (_: ClassCastException) {
        Log.w("Prefs", "pref_type_mismatch key=$key expected=string")
        default
    }

    private fun safeStringNullable(key: String, source: SharedPreferences = prefs): String? = try {
        source.getString(key, null)
    } catch (_: ClassCastException) {
        Log.w("Prefs", "pref_type_mismatch key=$key expected=string")
        null
    }

    private fun safeStringSet(key: String, source: SharedPreferences = prefs): Set<String> = try {
        source.getStringSet(key, emptySet())?.toSet() ?: emptySet()
    } catch (_: ClassCastException) {
        Log.w("Prefs", "pref_type_mismatch key=$key expected=string_set")
        emptySet()
    }

    /** Exports portable launcher settings and app renames as validated JSON. */
    fun exportConfigJson(appVersion: String): ConfigExportPayload {
        val snapshot = prefs.all
        val (settingsCount, renamesCount) = ConfigBackupCodec.countExportable(snapshot)
        val json = ConfigBackupCodec.encode(
            allPrefs = snapshot,
            appVersion = appVersion,
            exportedAtMs = System.currentTimeMillis(),
        )
        Log.i("Prefs", "config_exported settings=$settingsCount renames=$renamesCount")
        return ConfigExportPayload(
            json = json,
            settingsCount = settingsCount,
            renamesCount = renamesCount,
        )
    }

    /**
     * Atomically applies a validated [ConfigImportResult.Success] without clearing unknown future
     * keys or device-local identifiers (such as AppWidget IDs).
     */
    fun applyConfigImport(decoded: ConfigImportResult.Success): ConfigImportApplied {
        prefs.edit(commit = true) {
            decoded.preferences.forEach { (key, value) -> putDynamicValue(key, value) }
            decoded.appRenames.forEach { (key, value) -> putString(key, value) }
            putBoolean(SwipeSideMigration.DONE_KEY, true)
            putInt(PrefsGuardrails.SCHEMA_VERSION_KEY, PrefsGuardrails.CURRENT_SCHEMA_VERSION)
        }
        if ("MAX_HOME_APPS" !in decoded.preferences) {
            persistResolvedMaxHomeApps(resolvedMaxHomeApps())
        }
        hasSnapshotablePrefs = PrefsGuardrails.shouldUpdateSnapshot(prefs.all)
        persistFullSnapshot(commit = true)
        emitHomescreenPrefs()
        Log.i(
            "Prefs",
            "config_imported settings=${decoded.preferences.size} renames=${decoded.appRenames.size} skipped=${decoded.skippedCount}"
        )
        return ConfigImportApplied(
            settingsCount = decoded.preferences.size,
            renamesCount = decoded.appRenames.size,
            skippedCount = decoded.skippedCount,
        )
    }

    /** One-time rename of the swipe sides to the direction of the finger; see [SwipeSideMigration]. */
    private fun migrateSwipeSides() {
        if (safeBoolean(SwipeSideMigration.DONE_KEY, false)) return
        val swapped = SwipeSideMigration.swapped(prefs.all)
        prefs.edit(commit = true) {
            swapped.forEach { (key, value) ->
                when (value) {
                    null -> remove(key)
                    is String -> putString(key, value)
                    is Boolean -> putBoolean(key, value)
                    is Int -> putInt(key, value)
                    is Long -> putLong(key, value)
                    is Float -> if (value.isFinite()) putFloat(key, value)
                    else -> Log.w("Prefs", "swipe_side_migration_skipped key=$key")
                }
            }
            putBoolean(SwipeSideMigration.DONE_KEY, true)
        }
        Log.i("Prefs", "swipe_side_migration state=done")
    }

    private fun emitHomescreenPrefs() {
        _homescreenPreferences.value = readHomescreenPreferences()
    }

    private fun readHomescreenPreferences(): HomescreenPreferences {
        val legacyDateTime = safeInt(DATE_TIME_VISIBILITY, Constants.DateTime.ON)
        val legacyTextScale = safeFloat(TEXT_SIZE_SCALE, 1.0f)
        val result = HomescreenPreferences(
            appHorizontalAlignment = safeInt(HOME_ALIGNMENT, Gravity.START),
            appVerticalAlignment = safeInt(
                HOME_VERTICAL_ALIGNMENT,
                if (safeBoolean(HOME_BOTTOM_ALIGNMENT, true)) Gravity.BOTTOM else Gravity.CENTER_VERTICAL
            ),
            clockHorizontalAlignment = safeInt(CLOCK_ALIGNMENT, Gravity.START),
            clockVerticalAlignment = safeInt(CLOCK_VERTICAL_ALIGNMENT, Gravity.BOTTOM),
            showClock = safeBoolean(SHOW_CLOCK_WIDGET, legacyDateTime == Constants.DateTime.ON),
            showDate = safeBoolean(SHOW_DATE_WIDGET, legacyDateTime != Constants.DateTime.OFF),
            showScreenTime = safeBoolean(SHOW_SCREEN_TIME_WIDGET, true),
            showHomeApps = safeBoolean(SHOW_HOME_APPS, true),
            maxApps = resolvedMaxHomeApps(),
            clockSectionWeight = safeFloat(CLOCK_SECTION_WEIGHT, HomeLayoutHelper.DEFAULT_CLOCK_WEIGHT)
                .coerceIn(HomeLayoutHelper.MIN_CLOCK_WEIGHT, HomeLayoutHelper.MAX_CLOCK_WEIGHT),
            clockSizeScale = safeFloat(CLOCK_SIZE_SCALE, 1.0f).coerceIn(HomeStyle.MIN_SIZE_SCALE, HomeStyle.MAX_CLOCK_SIZE_SCALE),
            dateSizeScale = safeFloat(DATE_SIZE_SCALE, 1.0f).coerceIn(HomeStyle.MIN_SIZE_SCALE, HomeStyle.MAX_CLOCK_SIZE_SCALE),
            screenTimeSizeScale = safeFloat(SCREEN_TIME_SIZE_SCALE, 1.0f).coerceIn(HomeStyle.MIN_SIZE_SCALE, HomeStyle.MAX_CLOCK_SIZE_SCALE),
            homeSectionOrder = safeString(HOME_SECTION_ORDER, "clock_first")
                .takeUnless { it != "apps_first" } ?: "clock_first",
            homeTextSizeScale = safeFloat(HOME_TEXT_SIZE_SCALE, legacyTextScale)
                .coerceIn(HomeStyle.MIN_SIZE_SCALE, HomeStyle.MAX_APP_SIZE_SCALE),
            appDrawerTextSizeScale = safeFloat(APP_DRAWER_TEXT_SIZE_SCALE, legacyTextScale)
                .coerceIn(HomeStyle.MIN_SIZE_SCALE, HomeStyle.MAX_APP_SIZE_SCALE),
            appSpacingDp = safeFloat(APP_SPACING_DP, 16f).coerceIn(0f, HomeStyle.MAX_APP_SPACING),
            showStatusBar = safeBoolean(STATUS_BAR, false),
            leftSwipeAction = safeString(LEFT_SWIPE_ACTION, SwipeAction.WIDGETS),
            rightSwipeAction = safeString(RIGHT_SWIPE_ACTION, SwipeAction.NOTIFICATION_SUMMARY),
            enableGestures = safeBoolean(ENABLE_GESTURES, true),
            enableSwipeDownNotifications = safeBoolean(ENABLE_SWIPE_DOWN_NOTIFICATIONS, true),
            appFont = safeString(APP_FONT, "google_sans"),
            use24HourClock = safeBoolean(USE_24_HOUR_CLOCK, false),
            showSeconds = safeBoolean(SHOW_CLOCK_SECONDS, false),
            privateSpacePlacement = safeString(PRIVATE_SPACE_PLACEMENT, PrivateSpacePlacement.BOTTOM),
            animationSpeed = safeString(ANIMATION_SPEED, AnimationSpeed.STANDARD),
            contentSwipeToBack = safeBoolean(CONTENT_SWIPE_TO_BACK, true),
            clockOpacity = clockOpacity,
            homeAppsOpacity = homeAppsOpacity,
            clockColor = clockColor,
            homeAppsColor = homeAppsColor,
            clockFontWeight = clockFontWeight,
            homeAppsFontWeight = homeAppsFontWeight,
            homeSidePaddingDp = homeSidePaddingDp,
            focusModeEnabled = focusModeEnabled,
            focusModeHoldSeconds = focusModeHoldSeconds,
            doubleTapToLockEnabled = doubleTapToLockEnabled
        )
        return result
    }

    /** A fresh read of every Home setting, for callers that must not wait for the change listener. */
    fun currentHomescreenPreferences(): HomescreenPreferences = readHomescreenPreferences()

    var clockOpacity: Float
        get() = HomeStyle.coerceOpacity(safeFloat(CLOCK_OPACITY, HomeStyle.MAX_OPACITY))
        set(value) = prefs.edit { putFloat(CLOCK_OPACITY, HomeStyle.coerceOpacity(value)) }

    var homeAppsOpacity: Float
        get() = HomeStyle.coerceOpacity(safeFloat(HOME_APPS_OPACITY, HomeStyle.MAX_OPACITY))
        set(value) = prefs.edit { putFloat(HOME_APPS_OPACITY, HomeStyle.coerceOpacity(value)) }

    var clockColor: String
        get() = HomeColor.parse(safeStringNullable(CLOCK_COLOR)).key
        set(value) = prefs.edit { putString(CLOCK_COLOR, HomeColor.parse(value).key) }

    var homeAppsColor: String
        get() = HomeColor.parse(safeStringNullable(HOME_APPS_COLOR)).key
        set(value) = prefs.edit { putString(HOME_APPS_COLOR, HomeColor.parse(value).key) }

    /** Tint of the Private Space icons in the drawer: a theme role key or a hex color. */
    var privateSpaceIconColor: String
        get() = HomeColor.parse(safeStringNullable(PRIVATE_SPACE_ICON_COLOR)).key
        set(value) = prefs.edit { putString(PRIVATE_SPACE_ICON_COLOR, HomeColor.parse(value).key) }

    var clockFontWeight: Int
        get() = HomeStyle.coerceWeight(safeInt(CLOCK_FONT_WEIGHT, HomeStyle.DEFAULT_CLOCK_WEIGHT), HomeStyle.DEFAULT_CLOCK_WEIGHT)
        set(value) = prefs.edit { putInt(CLOCK_FONT_WEIGHT, HomeStyle.coerceWeight(value, HomeStyle.DEFAULT_CLOCK_WEIGHT)) }

    var homeAppsFontWeight: Int
        get() = HomeStyle.coerceWeight(safeInt(HOME_APPS_FONT_WEIGHT, HomeStyle.DEFAULT_APP_WEIGHT), HomeStyle.DEFAULT_APP_WEIGHT)
        set(value) = prefs.edit { putInt(HOME_APPS_FONT_WEIGHT, HomeStyle.coerceWeight(value, HomeStyle.DEFAULT_APP_WEIGHT)) }

    var homeSidePaddingDp: Float
        get() = HomeStyle.coerceSidePadding(safeFloat(HOME_SIDE_PADDING_DP, HomeStyle.DEFAULT_SIDE_PADDING_DP))
        set(value) = prefs.edit { putFloat(HOME_SIDE_PADDING_DP, HomeStyle.coerceSidePadding(value)) }

    /** Widget grid cells encoded as "provider|column|row". */
    var widgetPositions: Set<String>
        get() = safeStringSet(WIDGET_POSITIONS)
        set(value) = prefs.edit { putStringSet(WIDGET_POSITIONS, value.toSet()) }

    private fun countFilledHomeSlots(): Int {
        return HomeAppsCap.countFilledSlots { getAppPackage(it) }
    }

    private fun resolvedMaxHomeApps(): Int {
        return HomeAppsCap.resolve(
            hasMaxKey = prefs.contains(MAX_HOME_APPS),
            maxValue = safeInt(MAX_HOME_APPS, HomeAppsCap.DEFAULT),
            hasLegacyKey = prefs.contains(HOME_APPS_NUM),
            legacyValue = safeInt(HOME_APPS_NUM, HomeAppsCap.DEFAULT),
            filledSlots = countFilledHomeSlots()
        )
    }

    private fun persistResolvedMaxHomeApps(value: Int, commit: Boolean = false) {
        val cap = value.coerceIn(0, HomeAppsCap.MAX_SLOTS)
        prefs.edit(commit = commit) {
            putInt(MAX_HOME_APPS, cap)
            putInt(HOME_APPS_NUM, cap)
        }
    }

    private fun ensureMaxHomeAppsResolved() {
        if (prefs.contains(MAX_HOME_APPS)) return
        persistResolvedMaxHomeApps(resolvedMaxHomeApps(), commit = true)
    }

    fun resetHomescreenDefaults() {
        homeAlignment = Gravity.START
        homeVerticalAlignment = Gravity.BOTTOM
        showClockWidget = true
        showDateWidget = true
        showScreenTimeWidget = true
        emitHomescreenPrefs()
    }

    fun registerPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    var firstOpen: Boolean
        get() = prefs.getBoolean(FIRST_OPEN, true)
        set(value) = prefs.edit { putBoolean(FIRST_OPEN, value) }

    var firstOpenTime: Long
        get() = prefs.getLong(FIRST_OPEN_TIME, 0L)
        set(value) = prefs.edit { putLong(FIRST_OPEN_TIME, value) }

    var firstSettingsOpen: Boolean
        get() = prefs.getBoolean(FIRST_SETTINGS_OPEN, true)
        set(value) = prefs.edit { putBoolean(FIRST_SETTINGS_OPEN, value) }

    var firstHide: Boolean
        get() = prefs.getBoolean(FIRST_HIDE, true)
        set(value) = prefs.edit { putBoolean(FIRST_HIDE, value) }

    var userState: String
        get() = prefs.getString(USER_STATE, Constants.UserState.START).toString()
        set(value) = prefs.edit { putString(USER_STATE, value) }

    var lockModeOn: Boolean
        get() = prefs.getBoolean(LOCK_MODE, false)
        set(value) = prefs.edit { putBoolean(LOCK_MODE, value) }

    var autoShowKeyboard: Boolean
        get() = prefs.getBoolean(AUTO_SHOW_KEYBOARD, true)
        set(value) = prefs.edit { putBoolean(AUTO_SHOW_KEYBOARD, value) }

    var keyboardMessageShown: Boolean
        get() = prefs.getBoolean(KEYBOARD_MESSAGE, false)
        set(value) = prefs.edit { putBoolean(KEYBOARD_MESSAGE, value) }


    /** @deprecated Use maxHomeApps instead. Reads from the unified resolver. */
    var homeAppsNum: Int
        get() = resolvedMaxHomeApps()
        set(value) {
            persistResolvedMaxHomeApps(value)
            emitHomescreenPrefs()
        }

    var homeAlignment: Int
        get() = prefs.getInt(HOME_ALIGNMENT, Gravity.START)
        set(value) {
            prefs.edit { putInt(HOME_ALIGNMENT, value) }
            emitHomescreenPrefs()
        }

    var homeBottomAlignment: Boolean
        get() = prefs.getBoolean(HOME_BOTTOM_ALIGNMENT, true)
        set(value) {
            prefs.edit { putBoolean(HOME_BOTTOM_ALIGNMENT, value) }
            homeVerticalAlignment = if (value) Gravity.BOTTOM else Gravity.CENTER_VERTICAL
        }

    var homeVerticalAlignment: Int
        get() = prefs.getInt(
            HOME_VERTICAL_ALIGNMENT,
            if (homeBottomAlignment) Gravity.BOTTOM else Gravity.CENTER_VERTICAL
        )
        set(value) {
            prefs.edit { putInt(HOME_VERTICAL_ALIGNMENT, value) }
            prefs.edit { putBoolean(HOME_BOTTOM_ALIGNMENT, value == Gravity.BOTTOM) }
            emitHomescreenPrefs()
        }

    var showClockWidget: Boolean
        get() = prefs.getBoolean(SHOW_CLOCK_WIDGET, dateTimeVisibility == Constants.DateTime.ON)
        set(value) {
            prefs.edit { putBoolean(SHOW_CLOCK_WIDGET, value) }
            emitHomescreenPrefs()
        }

    var showDateWidget: Boolean
        get() = prefs.getBoolean(SHOW_DATE_WIDGET, dateTimeVisibility != Constants.DateTime.OFF)
        set(value) {
            prefs.edit { putBoolean(SHOW_DATE_WIDGET, value) }
            emitHomescreenPrefs()
        }

    var showScreenTimeWidget: Boolean
        get() = prefs.getBoolean(SHOW_SCREEN_TIME_WIDGET, true)
        set(value) {
            prefs.edit { putBoolean(SHOW_SCREEN_TIME_WIDGET, value) }
            emitHomescreenPrefs()
        }

    var appLabelAlignment: Int
        get() = prefs.getInt(APP_LABEL_ALIGNMENT, Gravity.START)
        set(value) = prefs.edit { putInt(APP_LABEL_ALIGNMENT, value) }

    var showStatusBar: Boolean
        get() = prefs.getBoolean(STATUS_BAR, false)
        set(value) = prefs.edit { putBoolean(STATUS_BAR, value) }

    var dateTimeVisibility: Int
        get() = prefs.getInt(DATE_TIME_VISIBILITY, Constants.DateTime.ON)
        set(value) = prefs.edit { putInt(DATE_TIME_VISIBILITY, value) }

    var swipeLeftEnabled: Boolean
        get() = prefs.getBoolean(SWIPE_LEFT_ENABLED, true)
        set(value) = prefs.edit { putBoolean(SWIPE_LEFT_ENABLED, value) }

    var swipeRightEnabled: Boolean
        get() = prefs.getBoolean(SWIPE_RIGHT_ENABLED, true)
        set(value) = prefs.edit { putBoolean(SWIPE_RIGHT_ENABLED, value) }

    var swipeUpEnabled: Boolean
        get() = prefs.getBoolean(SWIPE_UP_ENABLED, true)
        set(value) = prefs.edit { putBoolean(SWIPE_UP_ENABLED, value) }

    var appTheme: Int
        get() = prefs.getInt(APP_THEME, AppCompatDelegate.MODE_NIGHT_YES)
        set(value) = prefs.edit { putInt(APP_THEME, value) }

    var textSizeScale: Float // Legacy, kept for migration
        get() = prefs.getFloat(TEXT_SIZE_SCALE, 1.0f)
        set(value) = prefs.edit { putFloat(TEXT_SIZE_SCALE, value) }

    var homeTextSizeScale: Float
        get() = safeFloat(HOME_TEXT_SIZE_SCALE, textSizeScale)
            .coerceIn(HomeStyle.MIN_SIZE_SCALE, HomeStyle.MAX_APP_SIZE_SCALE)
        set(value) = prefs.edit { putFloat(HOME_TEXT_SIZE_SCALE, value.coerceIn(HomeStyle.MIN_SIZE_SCALE, HomeStyle.MAX_APP_SIZE_SCALE)) }

    var appDrawerTextSizeScale: Float
        get() = safeFloat(APP_DRAWER_TEXT_SIZE_SCALE, textSizeScale)
            .coerceIn(HomeStyle.MIN_SIZE_SCALE, HomeStyle.MAX_APP_SIZE_SCALE)
        set(value) = prefs.edit { putFloat(APP_DRAWER_TEXT_SIZE_SCALE, value.coerceIn(HomeStyle.MIN_SIZE_SCALE, HomeStyle.MAX_APP_SIZE_SCALE)) }

    var appFont: String
        get() = safeString(APP_FONT, "google_sans")
        set(value) {
            prefs.edit { putString(APP_FONT, value) }
            emitHomescreenPrefs()
        }

    var use24HourClock: Boolean
        get() = prefs.getBoolean(USE_24_HOUR_CLOCK, false)
        set(value) {
            prefs.edit { putBoolean(USE_24_HOUR_CLOCK, value) }
            emitHomescreenPrefs()
        }

    var showClockSeconds: Boolean
        get() = prefs.getBoolean(SHOW_CLOCK_SECONDS, false)
        set(value) {
            prefs.edit { putBoolean(SHOW_CLOCK_SECONDS, value) }
            emitHomescreenPrefs()
        }

    var proMessageShown: Boolean
        get() = prefs.getBoolean(PRO_MESSAGE_SHOWN, false)
        set(value) = prefs.edit { putBoolean(PRO_MESSAGE_SHOWN, value) }

    var hideSetDefaultLauncher: Boolean
        get() = prefs.getBoolean(HIDE_SET_DEFAULT_LAUNCHER, false)
        set(value) = prefs.edit { putBoolean(HIDE_SET_DEFAULT_LAUNCHER, value) }

    var screenTimeLastUpdated: Long
        get() = prefs.getLong(SCREEN_TIME_LAST_UPDATED, 0L)
        set(value) = prefs.edit { putLong(SCREEN_TIME_LAST_UPDATED, value) }

    var launcherRestartTimestamp: Long
        get() = prefs.getLong(LAUNCHER_RESTART_TIMESTAMP, 0L)
        set(value) = prefs.edit { putLong(LAUNCHER_RESTART_TIMESTAMP, value) }

    var shownOnDayOfYear: Int
        get() = prefs.getInt(SHOWN_ON_DAY_OF_YEAR, 0)
        set(value) = prefs.edit { putInt(SHOWN_ON_DAY_OF_YEAR, value) }

    var hiddenApps: MutableSet<String>
        get() = safeStringSet(HIDDEN_APPS).toMutableSet()
        set(value) {
            prefs.edit { putStringSet(HIDDEN_APPS, value.toSet()) }
            emitHomescreenPrefs()
        }

    /** Effective Focus Mode state combining manual mode and active weekly schedules. */
    var focusModeEnabled: Boolean
        get() = evaluateFocusMode().isActive
        set(value) {
            if (value) startFocusModeManually() else exitFocusModeManually()
        }

    var focusModeSchedulesEnabled: Boolean
        get() = safeBoolean(FOCUS_MODE_SCHEDULES_ENABLED, false)
        set(value) {
            prefs.edit(commit = true) { putBoolean(FOCUS_MODE_SCHEDULES_ENABLED, value) }
            emitHomescreenPrefs()
        }

    var focusModeHoldSeconds: Int
        get() = FocusScheduleEngine.coerceHoldSeconds(
            safeInt(FOCUS_MODE_HOLD_SECONDS, FocusScheduleEngine.DEFAULT_HOLD_SECONDS)
        )
        set(value) {
            val coerced = FocusScheduleEngine.coerceHoldSeconds(value)
            prefs.edit(commit = true) { putInt(FOCUS_MODE_HOLD_SECONDS, coerced) }
            emitHomescreenPrefs()
        }

    var focusModeSchedules: List<FocusSchedule>
        get() = FocusScheduleCodec.decode(safeStringNullable(FOCUS_MODE_SCHEDULES))
        set(value) {
            prefs.edit(commit = true) { putString(FOCUS_MODE_SCHEDULES, FocusScheduleCodec.encode(value)) }
            emitHomescreenPrefs()
        }

    var focusModeSyncDnd: Boolean
        get() = safeBoolean(FOCUS_MODE_SYNC_DND, false)
        set(value) {
            prefs.edit(commit = true) { putBoolean(FOCUS_MODE_SYNC_DND, value) }
            emitHomescreenPrefs()
        }

    var focusModePrevInterruptionFilter: Int?
        get() {
            val raw = safeInt(FOCUS_MODE_PREV_INTERRUPTION_FILTER, -1)
            return if (raw > 0) raw else null
        }
        set(value) {
            prefs.edit(commit = true) {
                if (value != null && value > 0) {
                    putInt(FOCUS_MODE_PREV_INTERRUPTION_FILTER, value)
                } else {
                    remove(FOCUS_MODE_PREV_INTERRUPTION_FILTER)
                }
            }
        }

    private fun readFocusRuntimeState(): FocusRuntimeState {
        // One-time seamless bridge for installs that enabled legacy FOCUS_MODE_ENABLED before schedules existed.
        val legacyEnabled = safeBoolean(FOCUS_MODE_ENABLED, false)
        val hasManualKey = prefs.contains(FOCUS_MODE_MANUAL_ACTIVE)
        val manualActive = if (hasManualKey) safeBoolean(FOCUS_MODE_MANUAL_ACTIVE, false) else legacyEnabled
        val endRaw = safeLong(FOCUS_MODE_MANUAL_END_MILLIS, 0L)
        return FocusRuntimeState(
            manualActive = manualActive,
            manualEndMillis = endRaw.takeIf { it > 0L },
            suppressedUntilMillis = safeLong(FOCUS_MODE_SUPPRESSED_UNTIL_MILLIS, 0L),
        )
    }

    private fun writeFocusRuntimeState(state: FocusRuntimeState, effectiveActive: Boolean) {
        prefs.edit(commit = true) {
            putBoolean(FOCUS_MODE_MANUAL_ACTIVE, state.manualActive)
            putLong(FOCUS_MODE_MANUAL_END_MILLIS, state.manualEndMillis ?: 0L)
            putLong(FOCUS_MODE_SUPPRESSED_UNTIL_MILLIS, state.suppressedUntilMillis)
            putBoolean(FOCUS_MODE_ENABLED, effectiveActive)
        }
        emitHomescreenPrefs()
    }

    fun evaluateFocusMode(nowMillis: Long = System.currentTimeMillis()): FocusEvaluation =
        FocusScheduleEngine.evaluate(
            state = readFocusRuntimeState(),
            schedules = focusModeSchedules,
            schedulesEnabled = focusModeSchedulesEnabled,
            nowMillis = nowMillis,
        )

    fun syncFocusRuntimeState(nowMillis: Long = System.currentTimeMillis()): FocusEvaluation {
        val current = readFocusRuntimeState()
        val evaluation = FocusScheduleEngine.evaluate(
            state = current,
            schedules = focusModeSchedules,
            schedulesEnabled = focusModeSchedulesEnabled,
            nowMillis = nowMillis,
        )
        val prevEffective = safeBoolean(FOCUS_MODE_ENABLED, false)
        if (evaluation.cleanedState != current || prevEffective != evaluation.isActive) {
            writeFocusRuntimeState(evaluation.cleanedState, evaluation.isActive)
        }
        return evaluation
    }

    fun startFocusModeManually(nowMillis: Long = System.currentTimeMillis()): FocusEvaluation {
        val next = FocusScheduleEngine.startManual(
            schedules = focusModeSchedules,
            schedulesEnabled = focusModeSchedulesEnabled,
            nowMillis = nowMillis,
        )
        val evaluation = FocusScheduleEngine.evaluate(
            state = next,
            schedules = focusModeSchedules,
            schedulesEnabled = focusModeSchedulesEnabled,
            nowMillis = nowMillis,
        )
        writeFocusRuntimeState(evaluation.cleanedState, evaluation.isActive)
        return evaluation
    }

    fun exitFocusModeManually(nowMillis: Long = System.currentTimeMillis()): FocusEvaluation {
        val current = evaluateFocusMode(nowMillis)
        val next = FocusScheduleEngine.exitManual(current, nowMillis)
        val evaluation = FocusScheduleEngine.evaluate(
            state = next,
            schedules = focusModeSchedules,
            schedulesEnabled = focusModeSchedulesEnabled,
            nowMillis = nowMillis,
        )
        writeFocusRuntimeState(evaluation.cleanedState, evaluation.isActive)
        return evaluation
    }

    var doubleTapToLockEnabled: Boolean
        get() = safeBoolean(DOUBLE_TAP_TO_LOCK, false)
        set(value) {
            prefs.edit { putBoolean(DOUBLE_TAP_TO_LOCK, value) }
            emitHomescreenPrefs()
        }

    val hasHiddenAppsPin: Boolean
        get() = safeString(HIDDEN_APPS_PIN_HASH, "").isNotBlank() &&
            safeString(HIDDEN_APPS_PIN_SALT, "").isNotBlank()

    /** Descriptive helper indicating both a PIN and at least one security question are set. */
    val isPrivacyConfigured: Boolean
        get() = hasHiddenAppsPin && hasSecurityQuestions

    fun setHiddenAppsPin(pin: String) {
        val salt = HiddenAppsHelper.generateSalt()
        val hash = HiddenAppsHelper.hashPin(pin, salt)
        prefs.edit(commit = true) {
            putString(HIDDEN_APPS_PIN_SALT, salt)
            putString(HIDDEN_APPS_PIN_HASH, hash)
        }
    }

    /** Atomically saves a 4-digit PIN together with at least one hashed security answer. */
    fun setHiddenAppsPinWithQuestions(
        pin: String,
        answers: Map<HiddenAppsSecurityQuestion, String>,
    ) {
        require(HiddenAppsHelper.isValidPin(pin)) { "PIN must be 4 digits" }
        require(HiddenAppsHelper.hasAtLeastOneAnswer(answers)) { "At least one security answer is required" }
        val pinSalt = HiddenAppsHelper.generateSalt()
        val pinHash = HiddenAppsHelper.hashPin(pin, pinSalt)
        prefs.edit(commit = true) {
            putString(HIDDEN_APPS_PIN_SALT, pinSalt)
            putString(HIDDEN_APPS_PIN_HASH, pinHash)
            writeSecurityAnswers(answers)
        }
    }

    private fun SharedPreferences.Editor.writeSecurityAnswers(
        answers: Map<HiddenAppsSecurityQuestion, String>,
    ) {
        HiddenAppsSecurityQuestion.entries.forEach { question ->
            val hashKey = "HIDDEN_APPS_SQ_HASH_${question.id}"
            val saltKey = "HIDDEN_APPS_SQ_SALT_${question.id}"
            val normalized = HiddenAppsHelper.normalizeAnswer(answers[question].orEmpty())
            if (normalized.isNotEmpty()) {
                val salt = HiddenAppsHelper.generateSalt()
                val hash = HiddenAppsHelper.hashAnswer(normalized, salt)
                putString(saltKey, salt)
                putString(hashKey, hash)
            } else {
                remove(saltKey)
                remove(hashKey)
            }
        }
    }

    fun configuredSecurityQuestions(): List<HiddenAppsSecurityQuestion> =
        HiddenAppsSecurityQuestion.entries.filter { question ->
            safeString("HIDDEN_APPS_SQ_HASH_${question.id}", "").isNotBlank() &&
                safeString("HIDDEN_APPS_SQ_SALT_${question.id}", "").isNotBlank()
        }

    val hasSecurityQuestions: Boolean
        get() = configuredSecurityQuestions().isNotEmpty()

    /** Validates [answer] strictly against the single shown [question]. */
    fun verifySecurityAnswer(question: HiddenAppsSecurityQuestion, answer: String): Boolean {
        val salt = safeString("HIDDEN_APPS_SQ_SALT_${question.id}", "")
        val hash = safeString("HIDDEN_APPS_SQ_HASH_${question.id}", "")
        if (salt.isBlank() || hash.isBlank()) return false
        return HiddenAppsHelper.verifyAnswer(answer, salt, hash)
    }

    fun verifyHiddenAppsPin(pin: String): Boolean = HiddenAppsHelper.verifyPin(
        pin = pin,
        saltBase64 = safeString(HIDDEN_APPS_PIN_SALT, ""),
        expectedHashBase64 = safeString(HIDDEN_APPS_PIN_HASH, ""),
    )

    fun hideApp(packageName: String, userString: String) {
        val updated = hiddenApps.apply { add(HiddenAppsHelper.hideKey(packageName, userString)) }
        hiddenApps = updated
        Log.i("Prefs", "app_hidden count=${updated.size}")
    }

    fun unhideApp(packageName: String, userString: String) {
        val key = HiddenAppsHelper.hideKey(packageName, userString)
        val updated = hiddenApps.apply {
            remove(key)
            remove(packageName)
        }
        hiddenApps = updated
        Log.i("Prefs", "app_unhidden count=${updated.size}")
    }

    /**
     * Clears the Hidden Apps PIN and security questions back to initial setup while keeping
     * [HIDDEN_APPS] intact so hidden apps remain hidden.
     */
    fun resetPinAndSecurityQuestions() {
        prefs.edit(commit = true) {
            remove(HIDDEN_APPS_PIN_HASH)
            remove(HIDDEN_APPS_PIN_SALT)
            HiddenAppsSecurityQuestion.entries.forEach { question ->
                remove("HIDDEN_APPS_SQ_HASH_${question.id}")
                remove("HIDDEN_APPS_SQ_SALT_${question.id}")
            }
        }
        Log.i("Prefs", "privacy_credentials_reset")
    }

    var hiddenAppsUpdated: Boolean
        get() = prefs.getBoolean(HIDDEN_APPS_UPDATED, false)
        set(value) = prefs.edit { putBoolean(HIDDEN_APPS_UPDATED, value) }

    var toShowHintCounter: Int
        get() = prefs.getInt(SHOW_HINT_COUNTER, 1)
        set(value) = prefs.edit { putInt(SHOW_HINT_COUNTER, value) }

    var aboutClicked: Boolean
        get() = prefs.getBoolean(ABOUT_CLICKED, false)
        set(value) = prefs.edit { putBoolean(ABOUT_CLICKED, value) }

    var rateClicked: Boolean
        get() = prefs.getBoolean(RATE_CLICKED, false)
        set(value) = prefs.edit { putBoolean(RATE_CLICKED, value) }

    var wallpaperMsgShown: Boolean
        get() = prefs.getBoolean(WALLPAPER_MSG_SHOWN, false)
        set(value) = prefs.edit { putBoolean(WALLPAPER_MSG_SHOWN, value) }

    var shareShownTime: Long
        get() = prefs.getLong(SHARE_SHOWN_TIME, 0L)
        set(value) = prefs.edit { putLong(SHARE_SHOWN_TIME, value) }

    var swipeDownAction: Int
        get() = prefs.getInt(SWIPE_DOWN_ACTION, Constants.SwipeDownAction.NOTIFICATIONS)
        set(value) = prefs.edit { putInt(SWIPE_DOWN_ACTION, value) }

    var appName1: String
        get() = prefs.getString(APP_NAME_1, "").toString()
        set(value) = prefs.edit { putString(APP_NAME_1, value) }

    var appName2: String
        get() = prefs.getString(APP_NAME_2, "").toString()
        set(value) = prefs.edit { putString(APP_NAME_2, value) }

    var appName3: String
        get() = prefs.getString(APP_NAME_3, "").toString()
        set(value) = prefs.edit { putString(APP_NAME_3, value) }

    var appName4: String
        get() = prefs.getString(APP_NAME_4, "").toString()
        set(value) = prefs.edit { putString(APP_NAME_4, value) }

    var appName5: String
        get() = prefs.getString(APP_NAME_5, "").toString()
        set(value) = prefs.edit { putString(APP_NAME_5, value) }

    var appName6: String
        get() = prefs.getString(APP_NAME_6, "").toString()
        set(value) = prefs.edit { putString(APP_NAME_6, value) }

    var appName7: String
        get() = prefs.getString(APP_NAME_7, "").toString()
        set(value) = prefs.edit { putString(APP_NAME_7, value) }

    var appName8: String
        get() = prefs.getString(APP_NAME_8, "").toString()
        set(value) = prefs.edit { putString(APP_NAME_8, value) }

    var appName9: String
        get() = prefs.getString(APP_NAME_9, "").toString()
        set(value) = prefs.edit { putString(APP_NAME_9, value) }

    var appName10: String
        get() = prefs.getString(APP_NAME_10, "").toString()
        set(value) = prefs.edit { putString(APP_NAME_10, value) }

    var appPackage1: String
        get() = prefs.getString(APP_PACKAGE_1, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_1, value) }

    var appPackage2: String
        get() = prefs.getString(APP_PACKAGE_2, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_2, value) }

    var appPackage3: String
        get() = prefs.getString(APP_PACKAGE_3, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_3, value) }

    var appPackage4: String
        get() = prefs.getString(APP_PACKAGE_4, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_4, value) }

    var appPackage5: String
        get() = prefs.getString(APP_PACKAGE_5, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_5, value) }

    var appPackage6: String
        get() = prefs.getString(APP_PACKAGE_6, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_6, value) }

    var appPackage7: String
        get() = prefs.getString(APP_PACKAGE_7, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_7, value) }

    var appPackage8: String
        get() = prefs.getString(APP_PACKAGE_8, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_8, value) }

    var appPackage9: String
        get() = prefs.getString(APP_PACKAGE_9, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_9, value) }

    var appPackage10: String
        get() = prefs.getString(APP_PACKAGE_10, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_10, value) }

    var appActivityClassName1: String?
        get() = prefs.getString(APP_ACTIVITY_CLASS_NAME_1, "").toString()
        set(value) = prefs.edit { putString(APP_ACTIVITY_CLASS_NAME_1, value) }

    var appActivityClassName2: String?
        get() = prefs.getString(APP_ACTIVITY_CLASS_NAME_2, "").toString()
        set(value) = prefs.edit { putString(APP_ACTIVITY_CLASS_NAME_2, value) }

    var appActivityClassName3: String?
        get() = prefs.getString(APP_ACTIVITY_CLASS_NAME_3, "").toString()
        set(value) = prefs.edit { putString(APP_ACTIVITY_CLASS_NAME_3, value) }

    var appActivityClassName4: String?
        get() = prefs.getString(APP_ACTIVITY_CLASS_NAME_4, "").toString()
        set(value) = prefs.edit { putString(APP_ACTIVITY_CLASS_NAME_4, value) }

    var appActivityClassName5: String?
        get() = prefs.getString(APP_ACTIVITY_CLASS_NAME_5, "").toString()
        set(value) = prefs.edit { putString(APP_ACTIVITY_CLASS_NAME_5, value) }

    var appActivityClassName6: String?
        get() = prefs.getString(APP_ACTIVITY_CLASS_NAME_6, "").toString()
        set(value) = prefs.edit { putString(APP_ACTIVITY_CLASS_NAME_6, value) }

    var appActivityClassName7: String?
        get() = prefs.getString(APP_ACTIVITY_CLASS_NAME_7, "").toString()
        set(value) = prefs.edit { putString(APP_ACTIVITY_CLASS_NAME_7, value) }

    var appActivityClassName8: String?
        get() = prefs.getString(APP_ACTIVITY_CLASS_NAME_8, "").toString()
        set(value) = prefs.edit { putString(APP_ACTIVITY_CLASS_NAME_8, value) }

    var appActivityClassName9: String?
        get() = prefs.getString(APP_ACTIVITY_CLASS_NAME_9, "").toString()
        set(value) = prefs.edit { putString(APP_ACTIVITY_CLASS_NAME_9, value) }

    var appActivityClassName10: String?
        get() = prefs.getString(APP_ACTIVITY_CLASS_NAME_10, "").toString()
        set(value) = prefs.edit { putString(APP_ACTIVITY_CLASS_NAME_10, value) }

    var appUser1: String
        get() = prefs.getString(APP_USER_1, "").toString()
        set(value) = prefs.edit { putString(APP_USER_1, value) }

    var appUser2: String
        get() = prefs.getString(APP_USER_2, "").toString()
        set(value) = prefs.edit { putString(APP_USER_2, value) }

    var appUser3: String
        get() = prefs.getString(APP_USER_3, "").toString()
        set(value) = prefs.edit { putString(APP_USER_3, value) }

    var appUser4: String
        get() = prefs.getString(APP_USER_4, "").toString()
        set(value) = prefs.edit { putString(APP_USER_4, value) }

    var appUser5: String
        get() = prefs.getString(APP_USER_5, "").toString()
        set(value) = prefs.edit { putString(APP_USER_5, value) }

    var appUser6: String
        get() = prefs.getString(APP_USER_6, "").toString()
        set(value) = prefs.edit { putString(APP_USER_6, value) }

    var appUser7: String
        get() = prefs.getString(APP_USER_7, "").toString()
        set(value) = prefs.edit { putString(APP_USER_7, value) }

    var appUser8: String
        get() = prefs.getString(APP_USER_8, "").toString()
        set(value) = prefs.edit { putString(APP_USER_8, value) }

    var appUser9: String
        get() = prefs.getString(APP_USER_9, "").toString()
        set(value) = prefs.edit { putString(APP_USER_9, value) }

    var appUser10: String
        get() = prefs.getString(APP_USER_10, "").toString()
        set(value) = prefs.edit { putString(APP_USER_10, value) }

    var appNameSwipeLeft: String
        get() = prefs.getString(APP_NAME_SWIPE_LEFT, "Camera").toString()
        set(value) = prefs.edit { putString(APP_NAME_SWIPE_LEFT, value) }

    var appNameSwipeRight: String
        get() = prefs.getString(APP_NAME_SWIPE_RIGHT, "Phone").toString()
        set(value) = prefs.edit { putString(APP_NAME_SWIPE_RIGHT, value) }

    var appPackageSwipeLeft: String
        get() = prefs.getString(APP_PACKAGE_SWIPE_LEFT, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_SWIPE_LEFT, value) }

    var appActivityClassNameSwipeLeft: String?
        get() = prefs.getString(APP_ACTIVITY_CLASS_NAME_SWIPE_LEFT, "").toString()
        set(value) = prefs.edit { putString(APP_ACTIVITY_CLASS_NAME_SWIPE_LEFT, value) }

    var appPackageSwipeRight: String
        get() = prefs.getString(APP_PACKAGE_SWIPE_RIGHT, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_SWIPE_RIGHT, value) }

    var appActivityClassNameRight: String?
        get() = prefs.getString(APP_ACTIVITY_CLASS_NAME_SWIPE_RIGHT, "").toString()
        set(value) = prefs.edit { putString(APP_ACTIVITY_CLASS_NAME_SWIPE_RIGHT, value) }

    var appUserSwipeLeft: String
        get() = prefs.getString(APP_USER_SWIPE_LEFT, "").toString()
        set(value) = prefs.edit { putString(APP_USER_SWIPE_LEFT, value) }

    var appUserSwipeRight: String
        get() = prefs.getString(APP_USER_SWIPE_RIGHT, "").toString()
        set(value) = prefs.edit { putString(APP_USER_SWIPE_RIGHT, value) }

    var clockAppPackage: String
        get() = prefs.getString(CLOCK_APP_PACKAGE, "").toString()
        set(value) = prefs.edit { putString(CLOCK_APP_PACKAGE, value) }

    var clockAppUser: String
        get() = prefs.getString(CLOCK_APP_USER, "").toString()
        set(value) = prefs.edit { putString(CLOCK_APP_USER, value) }

    var clockAppClassName: String?
        get() = prefs.getString(CLOCK_APP_CLASS_NAME, "").toString()
        set(value) = prefs.edit { putString(CLOCK_APP_CLASS_NAME, value) }

    var calendarAppPackage: String
        get() = prefs.getString(CALENDAR_APP_PACKAGE, "").toString()
        set(value) = prefs.edit { putString(CALENDAR_APP_PACKAGE, value) }

    var calendarAppUser: String
        get() = prefs.getString(CALENDAR_APP_USER, "").toString()
        set(value) = prefs.edit { putString(CALENDAR_APP_USER, value) }

    var calendarAppClassName: String?
        get() = prefs.getString(CALENDAR_APP_CLASS_NAME, "").toString()
        set(value) = prefs.edit { putString(CALENDAR_APP_CLASS_NAME, value) }

    var isShortcut1: Boolean
        get() = prefs.getBoolean(IS_SHORTCUT_1, false)
        set(value) = prefs.edit().putBoolean(IS_SHORTCUT_1, value).apply()
    var shortcutId1: String
        get() = prefs.getString(SHORTCUT_ID_1, "").toString()
        set(value) = prefs.edit().putString(SHORTCUT_ID_1, value).apply()
    var isShortcut2: Boolean
        get() = prefs.getBoolean(IS_SHORTCUT_2, false)
        set(value) = prefs.edit().putBoolean(IS_SHORTCUT_2, value).apply()
    var shortcutId2: String
        get() = prefs.getString(SHORTCUT_ID_2, "").toString()
        set(value) = prefs.edit().putString(SHORTCUT_ID_2, value).apply()
    var isShortcut3: Boolean
        get() = prefs.getBoolean(IS_SHORTCUT_3, false)
        set(value) = prefs.edit().putBoolean(IS_SHORTCUT_3, value).apply()
    var shortcutId3: String
        get() = prefs.getString(SHORTCUT_ID_3, "").toString()
        set(value) = prefs.edit().putString(SHORTCUT_ID_3, value).apply()
    var isShortcut4: Boolean
        get() = prefs.getBoolean(IS_SHORTCUT_4, false)
        set(value) = prefs.edit().putBoolean(IS_SHORTCUT_4, value).apply()
    var shortcutId4: String
        get() = prefs.getString(SHORTCUT_ID_4, "").toString()
        set(value) = prefs.edit().putString(SHORTCUT_ID_4, value).apply()
    var isShortcut5: Boolean
        get() = prefs.getBoolean(IS_SHORTCUT_5, false)
        set(value) = prefs.edit().putBoolean(IS_SHORTCUT_5, value).apply()
    var shortcutId5: String
        get() = prefs.getString(SHORTCUT_ID_5, "").toString()
        set(value) = prefs.edit().putString(SHORTCUT_ID_5, value).apply()
    var isShortcut6: Boolean
        get() = prefs.getBoolean(IS_SHORTCUT_6, false)
        set(value) = prefs.edit().putBoolean(IS_SHORTCUT_6, value).apply()
    var shortcutId6: String
        get() = prefs.getString(SHORTCUT_ID_6, "").toString()
        set(value) = prefs.edit().putString(SHORTCUT_ID_6, value).apply()
    var isShortcut7: Boolean
        get() = prefs.getBoolean(IS_SHORTCUT_7, false)
        set(value) = prefs.edit().putBoolean(IS_SHORTCUT_7, value).apply()
    var shortcutId7: String
        get() = prefs.getString(SHORTCUT_ID_7, "").toString()
        set(value) = prefs.edit().putString(SHORTCUT_ID_7, value).apply()
    var isShortcut8: Boolean
        get() = prefs.getBoolean(IS_SHORTCUT_8, false)
        set(value) = prefs.edit().putBoolean(IS_SHORTCUT_8, value).apply()
    var shortcutId8: String
        get() = prefs.getString(SHORTCUT_ID_8, "").toString()
        set(value) = prefs.edit().putString(SHORTCUT_ID_8, value).apply()
    var isShortcut9: Boolean
        get() = prefs.getBoolean(IS_SHORTCUT_9, false)
        set(value) = prefs.edit().putBoolean(IS_SHORTCUT_9, value).apply()
    var shortcutId9: String
        get() = prefs.getString(SHORTCUT_ID_9, "").toString()
        set(value) = prefs.edit().putString(SHORTCUT_ID_9, value).apply()
    var isShortcut10: Boolean
        get() = prefs.getBoolean(IS_SHORTCUT_10, false)
        set(value) = prefs.edit().putBoolean(IS_SHORTCUT_10, value).apply()
    var shortcutId10: String
        get() = prefs.getString(SHORTCUT_ID_10, "").toString()
        set(value) = prefs.edit().putString(SHORTCUT_ID_10, value).apply()

    // Swipe left/right shortcut support
    var shortcutIdSwipeLeft: String
        get() = prefs.getString(SHORTCUT_ID_SWIPE_LEFT, "").toString()
        set(value) = prefs.edit().putString(SHORTCUT_ID_SWIPE_LEFT, value).apply()

    var isShortcutSwipeLeft: Boolean
        get() = prefs.getBoolean(IS_SHORTCUT_SWIPE_LEFT, false)
        set(value) = prefs.edit().putBoolean(IS_SHORTCUT_SWIPE_LEFT, value).apply()

    var shortcutIdSwipeRight: String
        get() = prefs.getString(SHORTCUT_ID_SWIPE_RIGHT, "").toString()
        set(value) = prefs.edit().putString(SHORTCUT_ID_SWIPE_RIGHT, value).apply()

    var isShortcutSwipeRight: Boolean
        get() = prefs.getBoolean(IS_SHORTCUT_SWIPE_RIGHT, false)
        set(value) = prefs.edit().putBoolean(IS_SHORTCUT_SWIPE_RIGHT, value).apply()

    fun getAppName(location: Int): String {
        return when (location) {
            1 -> prefs.getString(APP_NAME_1, "").toString()
            2 -> prefs.getString(APP_NAME_2, "").toString()
            3 -> prefs.getString(APP_NAME_3, "").toString()
            4 -> prefs.getString(APP_NAME_4, "").toString()
            5 -> prefs.getString(APP_NAME_5, "").toString()
            6 -> prefs.getString(APP_NAME_6, "").toString()
            7 -> prefs.getString(APP_NAME_7, "").toString()
            8 -> prefs.getString(APP_NAME_8, "").toString()
            9 -> prefs.getString(APP_NAME_9, "").toString()
            10 -> prefs.getString(APP_NAME_10, "").toString()
            in 11..15 -> prefs.getString("APP_NAME_$location", "").toString()
            else -> ""
        }
    }

    var showHomeApps: Boolean
        get() = prefs.getBoolean(SHOW_HOME_APPS, true)
        set(value) {
            prefs.edit { putBoolean(SHOW_HOME_APPS, value) }
            emitHomescreenPrefs()
        }

    fun getAppPackage(location: Int): String {
        return when (location) {
            1 -> prefs.getString(APP_PACKAGE_1, "").toString()
            2 -> prefs.getString(APP_PACKAGE_2, "").toString()
            3 -> prefs.getString(APP_PACKAGE_3, "").toString()
            4 -> prefs.getString(APP_PACKAGE_4, "").toString()
            5 -> prefs.getString(APP_PACKAGE_5, "").toString()
            6 -> prefs.getString(APP_PACKAGE_6, "").toString()
            7 -> prefs.getString(APP_PACKAGE_7, "").toString()
            8 -> prefs.getString(APP_PACKAGE_8, "").toString()
            9 -> prefs.getString(APP_PACKAGE_9, "").toString()
            10 -> prefs.getString(APP_PACKAGE_10, "").toString()
            in 11..15 -> prefs.getString("APP_PACKAGE_$location", "").toString()
            else -> ""
        }
    }

    fun getAppActivityClassName(location: Int): String {
        return when (location) {
            1 -> prefs.getString(APP_ACTIVITY_CLASS_NAME_1, "").toString()
            2 -> prefs.getString(APP_ACTIVITY_CLASS_NAME_2, "").toString()
            3 -> prefs.getString(APP_ACTIVITY_CLASS_NAME_3, "").toString()
            4 -> prefs.getString(APP_ACTIVITY_CLASS_NAME_4, "").toString()
            5 -> prefs.getString(APP_ACTIVITY_CLASS_NAME_5, "").toString()
            6 -> prefs.getString(APP_ACTIVITY_CLASS_NAME_6, "").toString()
            7 -> prefs.getString(APP_ACTIVITY_CLASS_NAME_7, "").toString()
            8 -> prefs.getString(APP_ACTIVITY_CLASS_NAME_8, "").toString()
            9 -> prefs.getString(APP_ACTIVITY_CLASS_NAME_9, "").toString()
            10 -> prefs.getString(APP_ACTIVITY_CLASS_NAME_10, "").toString()
            in 11..15 -> prefs.getString("APP_ACTIVITY_CLASS_NAME_$location", "").toString()
            else -> ""
        }
    }

    fun getAppUser(location: Int): String {
        return when (location) {
            1 -> prefs.getString(APP_USER_1, "").toString()
            2 -> prefs.getString(APP_USER_2, "").toString()
            3 -> prefs.getString(APP_USER_3, "").toString()
            4 -> prefs.getString(APP_USER_4, "").toString()
            5 -> prefs.getString(APP_USER_5, "").toString()
            6 -> prefs.getString(APP_USER_6, "").toString()
            7 -> prefs.getString(APP_USER_7, "").toString()
            8 -> prefs.getString(APP_USER_8, "").toString()
            9 -> prefs.getString(APP_USER_9, "").toString()
            10 -> prefs.getString(APP_USER_10, "").toString()
            in 11..15 -> prefs.getString("APP_USER_$location", "").toString()
            else -> ""
        }
    }

    fun getShortcutId(location: Int): String {
        return when (location) {
            1 -> shortcutId1
            2 -> shortcutId2
            3 -> shortcutId3
            4 -> shortcutId4
            5 -> shortcutId5
            6 -> shortcutId6
            7 -> shortcutId7
            8 -> shortcutId8
            9 -> shortcutId9
            10 -> shortcutId10
            in 11..15 -> prefs.getString("SHORTCUT_ID_$location", "").toString()
            else -> ""
        }
    }

    fun getIsShortcut(location: Int): Boolean {
        return when (location) {
            1 -> isShortcut1
            2 -> isShortcut2
            3 -> isShortcut3
            4 -> isShortcut4
            5 -> isShortcut5
            6 -> isShortcut6
            7 -> isShortcut7
            8 -> isShortcut8
            9 -> isShortcut9
            10 -> isShortcut10
            in 11..15 -> prefs.getBoolean("IS_SHORTCUT_$location", false)
            else -> false
        }
    }

    fun getAppRenameLabel(appPackage: String): String = prefs.getString(appPackage, "").toString()

    fun setAppRenameLabel(appPackage: String, renameLabel: String) = prefs.edit().putString(appPackage, renameLabel).apply()

    fun swapAppLocations(loc1: Int, loc2: Int) {
        if (loc1 == loc2) return

        val appName1 = getAppName(loc1)
        val appPackage1 = getAppPackage(loc1)
        val appClassName1 = getAppActivityClassName(loc1)
        val appUser1 = getAppUser(loc1)
        val isShortcut1 = getIsShortcut(loc1)
        val shortcutId1 = getShortcutId(loc1)

        val appName2 = getAppName(loc2)
        val appPackage2 = getAppPackage(loc2)
        val appClassName2 = getAppActivityClassName(loc2)
        val appUser2 = getAppUser(loc2)
        val isShortcut2 = getIsShortcut(loc2)
        val shortcutId2 = getShortcutId(loc2)

        setAppAtLocation(loc1, appName2, appPackage2, appClassName2, appUser2, isShortcut2, shortcutId2)
        setAppAtLocation(loc2, appName1, appPackage1, appClassName1, appUser1, isShortcut1, shortcutId1)
    }

    fun setAppAtLocation(
        location: Int,
        appName: String,
        appPackage: String,
        appClassName: String?,
        appUser: String,
        isShortcut: Boolean,
        shortcutId: String
    ) {
        when (location) {
            1 -> {
                this.appName1 = appName
                this.appPackage1 = appPackage
                this.appActivityClassName1 = appClassName
                this.appUser1 = appUser
                this.isShortcut1 = isShortcut
                this.shortcutId1 = shortcutId
            }
            2 -> {
                this.appName2 = appName
                this.appPackage2 = appPackage
                this.appActivityClassName2 = appClassName
                this.appUser2 = appUser
                this.isShortcut2 = isShortcut
                this.shortcutId2 = shortcutId
            }
            3 -> {
                this.appName3 = appName
                this.appPackage3 = appPackage
                this.appActivityClassName3 = appClassName
                this.appUser3 = appUser
                this.isShortcut3 = isShortcut
                this.shortcutId3 = shortcutId
            }
            4 -> {
                this.appName4 = appName
                this.appPackage4 = appPackage
                this.appActivityClassName4 = appClassName
                this.appUser4 = appUser
                this.isShortcut4 = isShortcut
                this.shortcutId4 = shortcutId
            }
            5 -> {
                this.appName5 = appName
                this.appPackage5 = appPackage
                this.appActivityClassName5 = appClassName
                this.appUser5 = appUser
                this.isShortcut5 = isShortcut
                this.shortcutId5 = shortcutId
            }
            6 -> {
                this.appName6 = appName
                this.appPackage6 = appPackage
                this.appActivityClassName6 = appClassName
                this.appUser6 = appUser
                this.isShortcut6 = isShortcut
                this.shortcutId6 = shortcutId
            }
            7 -> {
                this.appName7 = appName
                this.appPackage7 = appPackage
                this.appActivityClassName7 = appClassName
                this.appUser7 = appUser
                this.isShortcut7 = isShortcut
                this.shortcutId7 = shortcutId
            }
            8 -> {
                this.appName8 = appName
                this.appPackage8 = appPackage
                this.appActivityClassName8 = appClassName
                this.appUser8 = appUser
                this.isShortcut8 = isShortcut
                this.shortcutId8 = shortcutId
            }
            9 -> {
                this.appName9 = appName
                this.appPackage9 = appPackage
                this.appActivityClassName9 = appClassName
                this.appUser9 = appUser
                this.isShortcut9 = isShortcut
                this.shortcutId9 = shortcutId
            }
            10 -> {
                this.appName10 = appName
                this.appPackage10 = appPackage
                this.appActivityClassName10 = appClassName
                this.appUser10 = appUser
                this.isShortcut10 = isShortcut
                this.shortcutId10 = shortcutId
            }
            in 11..15 -> {
                prefs.edit()
                    .putString("APP_NAME_$location", appName)
                    .putString("APP_PACKAGE_$location", appPackage)
                    .putString("APP_ACTIVITY_CLASS_NAME_$location", appClassName)
                    .putString("APP_USER_$location", appUser)
                    .putBoolean("IS_SHORTCUT_$location", isShortcut)
                    .putString("SHORTCUT_ID_$location", shortcutId)
                    .apply()
            }
        }
    }

    fun replaceHomeApps(apps: List<HomeAppSlot>, maxSlots: Int = 10) {
        val limit = maxSlots.coerceIn(0, 10)
        val dense = apps.take(limit)
        prefs.edit(commit = true) {
            for (slot in 1..10) {
                val app = dense.getOrNull(slot - 1)
                putString("APP_NAME_$slot", app?.label.orEmpty())
                putString("APP_PACKAGE_$slot", app?.packageName.orEmpty())
                putString("APP_ACTIVITY_CLASS_NAME_$slot", app?.activityClassName.orEmpty())
                putString("APP_USER_$slot", app?.userString.orEmpty())
                putBoolean("IS_SHORTCUT_$slot", app?.isShortcut == true)
                putString("SHORTCUT_ID_$slot", app?.shortcutId.orEmpty())
            }
        }
    }

    /** Independent clock section alignment (Gravity.START / CENTER_HORIZONTAL / END). */
    var clockAlignment: Int
        get() = prefs.getInt(CLOCK_ALIGNMENT, Gravity.START)
        set(value) {
            prefs.edit { putInt(CLOCK_ALIGNMENT, value) }
            emitHomescreenPrefs()
        }

    /** Independent clock section vertical alignment (Gravity.TOP / CENTER_VERTICAL / BOTTOM). */
    var clockVerticalAlignment: Int
        get() = prefs.getInt(CLOCK_VERTICAL_ALIGNMENT, Gravity.BOTTOM)
        set(value) {
            prefs.edit { putInt(CLOCK_VERTICAL_ALIGNMENT, value) }
            emitHomescreenPrefs()
        }

    /** Clock section weight (default 0.35 = 35% clock / 65% apps). */
    var clockSectionWeight: Float
        get() = safeFloat(CLOCK_SECTION_WEIGHT, HomeLayoutHelper.DEFAULT_CLOCK_WEIGHT)
            .coerceIn(HomeLayoutHelper.MIN_CLOCK_WEIGHT, HomeLayoutHelper.MAX_CLOCK_WEIGHT)
        set(value) {
            prefs.edit {
                putFloat(
                    CLOCK_SECTION_WEIGHT,
                    value.coerceIn(HomeLayoutHelper.MIN_CLOCK_WEIGHT, HomeLayoutHelper.MAX_CLOCK_WEIGHT)
                )
            }
            emitHomescreenPrefs()
        }

    /** Enable/disable Private Space integration. */
    var privateSpaceEnabled: Boolean
        get() = prefs.getBoolean(PRIVATE_SPACE_ENABLED, true)
        set(value) = prefs.edit { putBoolean(PRIVATE_SPACE_ENABLED, value) }

    /** Left swipe action: "notification_summary", "widgets", or "notes". */
    var leftSwipeAction: String
        get() = safeString(LEFT_SWIPE_ACTION, SwipeAction.WIDGETS)
        set(value) = prefs.edit { putString(LEFT_SWIPE_ACTION, value) }

    /** Right swipe action: "notification_summary", "widgets", or "notes". */
    var rightSwipeAction: String
        get() = safeString(RIGHT_SWIPE_ACTION, SwipeAction.NOTIFICATION_SUMMARY)
        set(value) = prefs.edit { putString(RIGHT_SWIPE_ACTION, value) }

    /** Set of pinned widget provider component names (flattenToString). */
    var pinnedWidgets: Set<String>
        get() = safeStringSet("PINNED_WIDGETS")
        set(value) = prefs.edit { putStringSet("PINNED_WIDGETS", value.toSet()) }

    /** Set of widget resizing options encoded as "provider|spanX|spanY" */
    var widgetSpans: Set<String>
        get() = safeStringSet("WIDGET_SPANS")
        set(value) = prefs.edit { putStringSet("WIDGET_SPANS", value.toSet()) }

    /** Widget heights encoded as "provider|heightDp". */
    var widgetHeights: Set<String>
        get() = safeStringSet("WIDGET_HEIGHTS")
        set(value) = prefs.edit { putStringSet("WIDGET_HEIGHTS", value.toSet()) }

    /** Ordered widget providers, encoded as a pipe-delimited string. */
    var widgetOrder: List<String>
        get() = safeStringNullable("WIDGET_ORDER")
            ?.split('|')
            ?.filter(String::isNotBlank)
            ?: emptyList()
        set(value) = prefs.edit { putString("WIDGET_ORDER", value.joinToString("|")) }

    var showWidgetLabels: Boolean
        get() = safeBoolean("SHOW_WIDGET_LABELS", true)
        set(value) = prefs.edit { putBoolean("SHOW_WIDGET_LABELS", value) }

    /** Allocated AppWidget IDs encoded as "provider|appWidgetId" */
    var widgetAllocatedIds: Set<String>
        get() = safeStringSet("WIDGET_ALLOCATED_IDS")
        set(value) = prefs.edit { putStringSet("WIDGET_ALLOCATED_IDS", value.toSet()) }
        
    var maxHomeApps: Int
        get() = resolvedMaxHomeApps()
        set(value) {
            persistResolvedMaxHomeApps(value)
            emitHomescreenPrefs()
        }

    var privateSpacePlacement: String
        get() = safeString(PRIVATE_SPACE_PLACEMENT, PrivateSpacePlacement.BOTTOM)
        set(value) {
            val next = if (value == PrivateSpacePlacement.SEARCH_BAR) {
                PrivateSpacePlacement.SEARCH_BAR
            } else {
                PrivateSpacePlacement.BOTTOM
            }
            prefs.edit { putString(PRIVATE_SPACE_PLACEMENT, next) }
            emitHomescreenPrefs()
        }

    var animationSpeed: String
        get() = safeString(ANIMATION_SPEED, AnimationSpeed.STANDARD)
        set(value) {
            val next = when (value) {
                AnimationSpeed.FAST, AnimationSpeed.SLOW -> value
                else -> AnimationSpeed.STANDARD
            }
            prefs.edit { putString(ANIMATION_SPEED, next) }
            emitHomescreenPrefs()
        }

    var contentSwipeToBack: Boolean
        get() = prefs.getBoolean(CONTENT_SWIPE_TO_BACK, true)
        set(value) {
            prefs.edit { putBoolean(CONTENT_SWIPE_TO_BACK, value) }
            emitHomescreenPrefs()
        }

    var showAlphabetCategories: Boolean
        get() = prefs.getBoolean(SHOW_ALPHABET_CATEGORIES, true)
        set(value) = prefs.edit { putBoolean(SHOW_ALPHABET_CATEGORIES, value) }

    /** Swipe action constants. */
    object SwipeAction {
        const val NOTIFICATION_SUMMARY = "notification_summary"
        const val WIDGETS = "widgets"
        const val NOTES = "notes"
        const val NOTIFICATIONS = "notifications"
        const val APP = "app"
        const val ACCESSIBILITY = "accessibility"
        const val NONE = "none"
    }

    object PrivateSpacePlacement {
        const val BOTTOM = "bottom"
        const val SEARCH_BAR = "search_bar"
    }

    object AnimationSpeed {
        const val FAST = "fast"
        const val STANDARD = "standard"
        const val SLOW = "slow"
    }

    var clockSizeScale: Float
        get() = safeFloat(CLOCK_SIZE_SCALE, 1.0f).coerceIn(HomeStyle.MIN_SIZE_SCALE, HomeStyle.MAX_CLOCK_SIZE_SCALE)
        set(value) {
            prefs.edit { putFloat(CLOCK_SIZE_SCALE, value.coerceIn(HomeStyle.MIN_SIZE_SCALE, HomeStyle.MAX_CLOCK_SIZE_SCALE)) }
            emitHomescreenPrefs()
        }

    var dateSizeScale: Float
        get() = safeFloat(DATE_SIZE_SCALE, 1.0f).coerceIn(HomeStyle.MIN_SIZE_SCALE, HomeStyle.MAX_CLOCK_SIZE_SCALE)
        set(value) {
            prefs.edit { putFloat(DATE_SIZE_SCALE, value.coerceIn(HomeStyle.MIN_SIZE_SCALE, HomeStyle.MAX_CLOCK_SIZE_SCALE)) }
            emitHomescreenPrefs()
        }

    var screenTimeSizeScale: Float
        get() = safeFloat(SCREEN_TIME_SIZE_SCALE, 1.0f).coerceIn(HomeStyle.MIN_SIZE_SCALE, HomeStyle.MAX_CLOCK_SIZE_SCALE)
        set(value) {
            prefs.edit { putFloat(SCREEN_TIME_SIZE_SCALE, value.coerceIn(HomeStyle.MIN_SIZE_SCALE, HomeStyle.MAX_CLOCK_SIZE_SCALE)) }
            emitHomescreenPrefs()
        }

    var homeSectionOrder: String
        get() = safeString(HOME_SECTION_ORDER, "clock_first")
            .takeUnless { it != "apps_first" } ?: "clock_first"
        set(value) {
            prefs.edit { putString(HOME_SECTION_ORDER, if (value == "apps_first") value else "clock_first") }
            emitHomescreenPrefs()
        }

    var enableGestures: Boolean
        get() = prefs.getBoolean(ENABLE_GESTURES, true)
        set(value) {
            prefs.edit { putBoolean(ENABLE_GESTURES, value) }
            emitHomescreenPrefs()
        }

    var enableSwipeDownNotifications: Boolean
        get() = prefs.getBoolean(ENABLE_SWIPE_DOWN_NOTIFICATIONS, true)
        set(value) {
            prefs.edit { putBoolean(ENABLE_SWIPE_DOWN_NOTIFICATIONS, value) }
            emitHomescreenPrefs()
        }

    var enableNotificationSummary: Boolean
        get() = prefs.getBoolean(ENABLE_NOTIFICATION_SUMMARY, true)
        set(value) = prefs.edit { putBoolean(ENABLE_NOTIFICATION_SUMMARY, value) }

    var enableWidgets: Boolean
        get() = prefs.getBoolean(ENABLE_WIDGETS, true)
        set(value) = prefs.edit { putBoolean(ENABLE_WIDGETS, value) }

    var enableNotes: Boolean
        get() = prefs.getBoolean(ENABLE_NOTES, true)
        set(value) = prefs.edit { putBoolean(ENABLE_NOTES, value) }

    var notesTitleAlignment: Int
        get() = prefs.getInt(NOTES_TITLE_ALIGNMENT, Gravity.START)
        set(value) = prefs.edit { putInt(NOTES_TITLE_ALIGNMENT, value) }

    var leftSwipeAppPackage: String
        get() = prefs.getString(APP_PACKAGE_SWIPE_LEFT, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_SWIPE_LEFT, value) }

    var rightSwipeAppPackage: String
        get() = prefs.getString(APP_PACKAGE_SWIPE_RIGHT, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_SWIPE_RIGHT, value) }

    var appSpacingDp: Float
        get() = safeFloat(APP_SPACING_DP, 16f).coerceIn(0f, HomeStyle.MAX_APP_SPACING)
        set(value) = prefs.edit { putFloat(APP_SPACING_DP, value.coerceIn(0f, HomeStyle.MAX_APP_SPACING)) }

}
