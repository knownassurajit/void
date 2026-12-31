package com.knownassurajit.app.launcher.voidlauncher.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.core.content.edit
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.File
import java.io.IOException

private const val DATASTORE_NAME = "void_settings"

// IMPORTANT: Do NOT attach SharedPreferencesMigration here — it deletes every migrated key from
// the source SharedPreferences file (breaking Prefs.kt). DataStore is kept as a non-destructive
// async mirror + metadata store.
private val Context.voidPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = DATASTORE_NAME,
)

/**
 * Pure-Kotlin merge planner for lossless recovery from DataStore back into [SharedPreferences].
 */
object DataStoreRecoveryLogic {
    private val INTERNAL_METADATA_PREFIX = "void_"

    fun isRecoverableUserKey(key: String): Boolean =
        key.isNotBlank() && !key.startsWith(INTERNAL_METADATA_PREFIX)

    /**
     * Selects entries to restore from [dataStoreAll] back into [activeAll].
     *
     * - If [activeAll] appears wiped (no meaningful user prefs), restores every recoverable key.
     * - Otherwise restores only recoverable keys that are currently missing in [activeAll], so
     *   partial losses (such as HIDDEN_APPS_* or WIDGET_ALLOCATED_IDS) recover without clobbering
     *   newer user changes.
     */
    fun entriesToRestore(
        activeAll: Map<String, *>,
        dataStoreAll: Map<String, Any>,
    ): Map<String, Any> {
        val activeWiped = !PrefsGuardrails.hasMeaningfulUserPrefs(activeAll)
        val result = LinkedHashMap<String, Any>()
        dataStoreAll.forEach { (key, value) ->
            if (!isRecoverableUserKey(key)) return@forEach
            if (activeWiped || key !in activeAll) {
                result[key] = value
            }
        }
        return result
    }
}

/**
 * Lightweight, async, main-thread-safe DataStore layer behind [Prefs].
 *
 * Mirrors user preferences non-destructively and stores sync/backup metadata timestamps so
 * background workers and UI flows observe updates reactively without main-thread blocking.
 */
object VoidDataStore {
    private const val TAG = "VoidDataStore"
    private const val RECOVERY_DONE_KEY = "DATASTORE_REVERSE_RECOVERY_DONE"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _preferencesFlow = MutableStateFlow(emptyPreferences())
    val preferencesFlow: StateFlow<Preferences> = _preferencesFlow.asStateFlow()

    @Volatile
    private var started = false

    val KEY_LAST_APPS_SYNC_MS = longPreferencesKey("void_last_apps_sync_ms")
    val KEY_LAST_WIDGETS_SYNC_MS = longPreferencesKey("void_last_widgets_sync_ms")
    val KEY_LAST_SCREEN_TIME_SYNC_MS = longPreferencesKey("void_last_screen_time_sync_ms")
    val KEY_LAST_AUTO_BACKUP_MS = longPreferencesKey("void_last_auto_backup_ms")
    val KEY_BACKUP_SCHEDULE_MODE = stringPreferencesKey("void_backup_schedule_mode")
    val KEY_BACKUP_TREE_URI = stringPreferencesKey("void_backup_tree_uri")
    val KEY_BACKUP_RETENTION_COUNT = intPreferencesKey("void_backup_retention_count")

    /**
     * One-time lossless recovery for devices affected by the earlier `SharedPreferencesMigration`
     * move. Reads `files/datastore/void_settings.preferences_pb` read-only and copies any missing
     * (or all, when wiped) user keys back into [activePrefs], including `Set<String>` and
     * `HIDDEN_APPS_*`. Never logs secret values.
     */
    fun restoreIntoSharedPrefsIfNeeded(context: Context, activePrefs: SharedPreferences): Int {
        val appContext = context.applicationContext
        val pbFile = File(appContext.filesDir, "datastore/$DATASTORE_NAME.preferences_pb")
        if (!pbFile.exists() || pbFile.length() == 0L) return 0

        val alreadyRecovered = activePrefs.getBoolean(RECOVERY_DONE_KEY, false)
        val activeWiped = !PrefsGuardrails.hasMeaningfulUserPrefs(activePrefs.all)
        if (alreadyRecovered && !activeWiped) return 0

        val dataStoreSnapshot: Preferences = runCatching {
            runBlocking(Dispatchers.IO) {
                appContext.voidPreferencesDataStore.data
                    .catch { cause -> if (cause is IOException) emit(emptyPreferences()) else throw cause }
                    .first()
            }
        }.getOrElse {
            Log.w(TAG, "datastore_recovery_read_failed reason=${it.javaClass.simpleName}")
            return 0
        }

        _preferencesFlow.value = dataStoreSnapshot
        val dsMap = LinkedHashMap<String, Any>()
        dataStoreSnapshot.asMap().forEach { (key, value) ->
            dsMap[key.name] = value
        }
        val toRestore = DataStoreRecoveryLogic.entriesToRestore(activePrefs.all, dsMap)
        val editor = activePrefs.edit()
        toRestore.forEach { (key, value) ->
            when (value) {
                is Boolean -> editor.putBoolean(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is Float -> editor.putFloat(key, value)
                is String -> editor.putString(key, value)
                is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
            }
        }
        editor.putBoolean(RECOVERY_DONE_KEY, true)
        val ok = editor.commit()
        if (ok) {
            Log.i(TAG, "prefs_restored_from_datastore count=${toRestore.size}")
        }
        return if (ok) toRestore.size else 0
    }

    fun ensureStarted(context: Context) {
        if (started) return
        val appContext = context.applicationContext
        synchronized(this) {
            if (started) return
            started = true
            scope.launch {
                appContext.voidPreferencesDataStore.data
                    .catch { cause ->
                        if (cause is IOException) emit(emptyPreferences()) else throw cause
                    }
                    .collect { prefs ->
                        _preferencesFlow.value = prefs
                    }
            }
        }
    }

    suspend fun warmUp(context: Context): Preferences {
        ensureStarted(context)
        return runCatching {
            context.applicationContext.voidPreferencesDataStore.data
                .catch { cause -> if (cause is IOException) emit(emptyPreferences()) else throw cause }
                .first()
                .also { _preferencesFlow.value = it }
        }.getOrDefault(emptyPreferences())
    }

    fun mirrorValueAsync(context: Context, key: String, value: Any?) {
        if (value == null) return
        ensureStarted(context)
        val appContext = context.applicationContext
        scope.launch {
            runCatching {
                appContext.voidPreferencesDataStore.edit { prefs ->
                    when (value) {
                        is Boolean -> prefs[booleanPreferencesKey(key)] = value
                        is Int -> prefs[intPreferencesKey(key)] = value
                        is Long -> prefs[longPreferencesKey(key)] = value
                        is Float -> prefs[floatPreferencesKey(key)] = value
                        is String -> prefs[stringPreferencesKey(key)] = value
                        is Set<*> -> prefs[stringSetPreferencesKey(key)] = value.filterIsInstance<String>().toSet()
                    }
                }
            }
        }
    }

    fun setLongAsync(context: Context, key: Preferences.Key<Long>, value: Long) {
        ensureStarted(context)
        val appContext = context.applicationContext
        scope.launch {
            runCatching {
                appContext.voidPreferencesDataStore.edit { it[key] = value }
            }
        }
    }

    fun setStringAsync(context: Context, key: Preferences.Key<String>, value: String?) {
        ensureStarted(context)
        val appContext = context.applicationContext
        scope.launch {
            runCatching {
                appContext.voidPreferencesDataStore.edit {
                    if (value.isNullOrBlank()) it.remove(key) else it[key] = value
                }
            }
        }
    }

    fun setIntAsync(context: Context, key: Preferences.Key<Int>, value: Int) {
        ensureStarted(context)
        val appContext = context.applicationContext
        scope.launch {
            runCatching {
                appContext.voidPreferencesDataStore.edit { it[key] = value }
            }
        }
    }

    fun getLong(key: Preferences.Key<Long>, default: Long = 0L): Long =
        _preferencesFlow.value[key] ?: default

    fun getString(key: Preferences.Key<String>, default: String = ""): String =
        _preferencesFlow.value[key] ?: default

    fun getInt(key: Preferences.Key<Int>, default: Int = 0): Int =
        _preferencesFlow.value[key] ?: default
}
