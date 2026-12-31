package com.knownassurajit.app.launcher.voidlauncher.helper

import android.content.Context
import android.os.Build
import android.util.Log
import com.knownassurajit.app.launcher.voidlauncher.data.AppModel
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs
import com.knownassurajit.app.launcher.voidlauncher.data.VoidDataStore
import com.knownassurajit.app.launcher.voidlauncher.data.db.CachedAppEntity
import com.knownassurajit.app.launcher.voidlauncher.data.db.VoidDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File

/**
 * Offline-first SSOT app cache backed by Room (`cached_apps`) and gated by [VoidSyncLogger.gate]
 * so the UI only recomposes when the installed app list actually changes.
 *
 * Performs a one-time migration from legacy `apps_cache.json` on first run and removes the flat file.
 */
object AppCacheManager {
    private val _appCacheFlow = MutableStateFlow<List<AppModel>>(emptyList())
    val appCacheFlow: StateFlow<List<AppModel>> = _appCacheFlow.asStateFlow()

    private const val TAG = "AppCacheManager"
    private const val LOG_SOURCE = "apps_cache"
    private const val CACHE_FILE_NAME = "apps_cache.json"

    private val syncMutex = Mutex()

    @Volatile
    private var hasSynced = false

    suspend fun initializeCache(context: Context) {
        val appContext = context.applicationContext
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                if (hasSynced) return@withLock
                val startedMs = System.currentTimeMillis()
                try {
                    val hiddenApps = Prefs.get(appContext).hiddenApps
                    val dao = VoidDatabase.get(appContext).cachedAppDao()
                    var rows = dao.getAll()

                    // One-time migration from legacy flat JSON file.
                    if (rows.isEmpty()) {
                        val legacyFile = File(appContext.filesDir, CACHE_FILE_NAME)
                        if (legacyFile.exists()) {
                            val migrated = parseLegacyJson(legacyFile.readText(), startedMs)
                            if (migrated.isNotEmpty()) {
                                dao.replaceAll(migrated)
                                rows = migrated
                            }
                            runCatching { legacyFile.delete() }
                        }
                    }

                    val list = rows
                        .filterNot { HiddenAppsHelper.isHidden(it.appPackage, it.userString, hiddenApps) }
                        .mapNotNull { it.toAppModel(appContext) }

                    if (list.isNotEmpty()) {
                        _appCacheFlow.value = list
                        VoidSyncLogger.gate.shouldApply(LOG_SOURCE, fingerprint(list), startedMs)
                    }
                    VoidSyncLogger.record(
                        source = LOG_SOURCE,
                        status = if (list.isNotEmpty()) SyncLogStatus.UPDATED else SyncLogStatus.SKIPPED,
                        durationMs = System.currentTimeMillis() - startedMs,
                        itemCount = list.size,
                        summary = "warm_from_room",
                    )
                } catch (e: Exception) {
                    Log.w(TAG, "cache_init_failed reason=${e.javaClass.simpleName}")
                    VoidSyncLogger.record(
                        source = LOG_SOURCE,
                        status = SyncLogStatus.ERROR,
                        durationMs = System.currentTimeMillis() - startedMs,
                        summary = "init_${e.javaClass.simpleName}",
                    )
                }
            }
        }
    }

    suspend fun syncCache(context: Context) {
        val appContext = context.applicationContext
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                val startedMs = System.currentTimeMillis()
                try {
                    val prefs = Prefs.get(appContext)
                    val hiddenApps = prefs.hiddenApps
                    val freshApps: List<AppModel> = getAppsList(
                        appContext,
                        prefs,
                        includeRegularApps = true,
                        includeHiddenApps = false,
                    ).filterNot { app ->
                        HiddenAppsHelper.isHidden(app.appPackage, app.user.toString(), hiddenApps)
                    }

                    val fp = fingerprint(freshApps)
                    val changed = VoidSyncLogger.gate.shouldApply(LOG_SOURCE, fp, startedMs) ||
                        !sameAppList(_appCacheFlow.value, freshApps)
                    hasSynced = true

                    if (!changed) {
                        VoidSyncLogger.record(
                            source = LOG_SOURCE,
                            status = SyncLogStatus.NO_CHANGE,
                            durationMs = System.currentTimeMillis() - startedMs,
                            itemCount = freshApps.size,
                        )
                        return@withLock
                    }

                    _appCacheFlow.value = freshApps
                    val entities = freshApps.map { it.toEntity(startedMs) }
                    VoidDatabase.get(appContext).cachedAppDao().replaceAll(entities)
                    VoidDataStore.setLongAsync(appContext, VoidDataStore.KEY_LAST_APPS_SYNC_MS, startedMs)
                    VoidSyncLogger.record(
                        source = LOG_SOURCE,
                        status = SyncLogStatus.UPDATED,
                        durationMs = System.currentTimeMillis() - startedMs,
                        itemCount = freshApps.size,
                    )
                } catch (e: Exception) {
                    Log.w(TAG, "cache_sync_failed reason=${e.javaClass.simpleName}")
                    VoidSyncLogger.record(
                        source = LOG_SOURCE,
                        status = SyncLogStatus.ERROR,
                        durationMs = System.currentTimeMillis() - startedMs,
                        summary = "sync_${e.javaClass.simpleName}",
                    )
                }
            }
        }
    }

    fun removePackageFromCache(packageName: String, userString: String) {
        if (packageName.isBlank()) return
        _appCacheFlow.update { current ->
            current.filterNot { app ->
                app.appPackage == packageName &&
                    (userString.isBlank() || app.user.toString() == userString)
            }
        }
    }

    fun removeShortcutFromCache(packageName: String, shortcutId: String, userString: String) {
        if (packageName.isBlank() || shortcutId.isBlank()) return
        _appCacheFlow.update { current ->
            current.filterNot { app ->
                app is AppModel.PinnedShortcut &&
                    app.appPackage == packageName &&
                    app.shortcutId == shortcutId &&
                    (userString.isBlank() || app.user.toString() == userString)
            }
        }
    }

    internal fun sameAppList(previous: List<AppModel>, fresh: List<AppModel>): Boolean {
        if (previous.size != fresh.size) return false
        for (i in previous.indices) {
            val a = previous[i]
            val b = fresh[i]
            if (a::class != b::class ||
                a.id != b.id ||
                a.appLabel != b.appLabel ||
                a.isNew != b.isNew
            ) {
                return false
            }
        }
        return true
    }

    private fun fingerprint(apps: List<AppModel>): String =
        ChangeGate.fingerprintOf(
            apps.map { app ->
                when (app) {
                    is AppModel.App -> "A|${app.appPackage}|${app.activityClassName.orEmpty()}|${app.user}|${app.appLabel}|${app.isNew}"
                    is AppModel.PinnedShortcut -> "S|${app.appPackage}|${app.shortcutId}|${app.user}|${app.appLabel}"
                }
            }
        )

    private fun AppModel.toEntity(nowMillis: Long): CachedAppEntity = when (this) {
        is AppModel.App -> CachedAppEntity(
            cacheKey = "A|$appPackage|${activityClassName.orEmpty()}|$user",
            type = "App",
            appLabel = appLabel,
            appPackage = appPackage,
            activityClassName = activityClassName,
            shortcutId = "",
            userString = user.toString(),
            isNew = isNew,
            updatedAtMillis = nowMillis,
        )
        is AppModel.PinnedShortcut -> CachedAppEntity(
            cacheKey = "S|$appPackage|$shortcutId|$user",
            type = "PinnedShortcut",
            appLabel = appLabel,
            appPackage = appPackage,
            activityClassName = null,
            shortcutId = shortcutId,
            userString = user.toString(),
            isNew = false,
            updatedAtMillis = nowMillis,
        )
    }

    private fun CachedAppEntity.toAppModel(context: Context): AppModel? = when (type) {
        "App" -> AppModel.App(
            appLabel = appLabel,
            appPackage = appPackage,
            activityClassName = activityClassName?.takeIf { it.isNotBlank() && it != "null" },
            user = getUserHandleFromString(context, userString),
            key = null,
            isNew = isNew,
        )
        "PinnedShortcut" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            AppModel.PinnedShortcut(
                appLabel = appLabel,
                appPackage = appPackage,
                shortcutId = shortcutId,
                user = getUserHandleFromString(context, userString),
                key = null,
            )
        } else null
        else -> null
    }

    private fun parseLegacyJson(jsonStr: String, nowMillis: Long): List<CachedAppEntity> = runCatching {
        val arr = JSONArray(jsonStr)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val type = obj.optString("type", "")
                val pkg = obj.optString("appPackage", "")
                val userStr = obj.optString("user", "")
                if (pkg.isBlank()) continue
                when (type) {
                    "App" -> {
                        val activity = when {
                            !obj.has("activityClassName") || obj.isNull("activityClassName") -> null
                            else -> obj.optString("activityClassName").takeIf { it.isNotBlank() && it != "null" }
                        }
                        add(
                            CachedAppEntity(
                                cacheKey = "A|$pkg|${activity.orEmpty()}|$userStr",
                                type = "App",
                                appLabel = obj.optString("appLabel", ""),
                                appPackage = pkg,
                                activityClassName = activity,
                                shortcutId = "",
                                userString = userStr,
                                isNew = obj.optBoolean("isNew", false),
                                updatedAtMillis = nowMillis,
                            )
                        )
                    }
                    "PinnedShortcut" -> {
                        val shortcutId = obj.optString("shortcutId", "")
                        add(
                            CachedAppEntity(
                                cacheKey = "S|$pkg|$shortcutId|$userStr",
                                type = "PinnedShortcut",
                                appLabel = obj.optString("appLabel", ""),
                                appPackage = pkg,
                                activityClassName = null,
                                shortcutId = shortcutId,
                                userString = userStr,
                                isNew = false,
                                updatedAtMillis = nowMillis,
                            )
                        )
                    }
                }
            }
        }
    }.getOrDefault(emptyList())
}
