package com.knownassurajit.app.launcher.voidlauncher.helper

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.UserHandle
import android.util.Log
import com.knownassurajit.app.launcher.voidlauncher.data.AppModel
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
internal data class CachedAppEntry(
    val type: String = "",
    val appLabel: String = "",
    val appPackage: String = "",
    val user: String = "",
    val activityClassName: String? = null,
    val isNew: Boolean = false,
    val shortcutId: String = "",
)

object AppCacheManager {
    private const val TAG = "AppCacheManager"
    private const val CACHE_FILE_NAME = "apps_cache.json"
    private const val CACHE_TEMP_FILE_NAME = "apps_cache.json.tmp"
    const val DEFAULT_MIN_INTERVAL_MS = 5 * 60_000L

    private val json = Json { ignoreUnknownKeys = true }
    private val syncMutex = Mutex()

    private val _appCacheFlow = MutableStateFlow<List<AppModel>>(emptyList())
    val appCacheFlow: StateFlow<List<AppModel>> = _appCacheFlow.asStateFlow()

    @Volatile
    private var lastSyncedElapsedMs: Long = 0L

    @Volatile
    private var dirty: Boolean = false

    @Volatile
    internal var elapsedTimeProvider: () -> Long = { SystemClock.elapsedRealtime() }

    @Volatile
    internal var currentTimeMillisProvider: () -> Long = { System.currentTimeMillis() }

    fun markDirty() {
        dirty = true
    }

    internal fun shouldSync(
        elapsedMs: Long,
        minIntervalMs: Long = DEFAULT_MIN_INTERVAL_MS,
        force: Boolean = false,
    ): Boolean {
        if (force || dirty) return true
        val last = lastSyncedElapsedMs
        if (last <= 0L) return true
        val delta = elapsedMs - last
        return delta < 0L || delta >= minIntervalMs
    }

    internal fun encodeEntries(entries: List<CachedAppEntry>): String = json.encodeToString(entries)

    internal fun decodeEntries(jsonStr: String): List<CachedAppEntry> = json.decodeFromString<List<CachedAppEntry>>(jsonStr)

    internal fun modelsToEntries(models: List<AppModel>): List<CachedAppEntry> =
        models.map { app ->
            when (app) {
                is AppModel.App ->
                    CachedAppEntry(
                        type = "App",
                        appLabel = app.appLabel,
                        appPackage = app.appPackage,
                        user = app.user.toString(),
                        activityClassName = app.activityClassName,
                        isNew = app.isNew,
                    )
                is AppModel.PinnedShortcut ->
                    CachedAppEntry(
                        type = "PinnedShortcut",
                        appLabel = app.appLabel,
                        appPackage = app.appPackage,
                        user = app.user.toString(),
                        shortcutId = app.shortcutId,
                    )
            }
        }

    internal fun entriesToModels(
        entries: List<CachedAppEntry>,
        sdkInt: Int = Build.VERSION.SDK_INT,
        resolveUser: (String) -> UserHandle,
    ): List<AppModel> =
        entries.mapNotNull { entry ->
            when (entry.type) {
                "App" -> {
                    val cleanClassName =
                        entry.activityClassName
                            ?.takeIf { it.isNotBlank() && it != "null" }
                    AppModel.App(
                        appLabel = entry.appLabel,
                        appPackage = entry.appPackage,
                        activityClassName = cleanClassName,
                        user = resolveUser(entry.user),
                        key = null,
                        isNew = entry.isNew,
                    )
                }
                "PinnedShortcut" -> {
                    if (sdkInt >= Build.VERSION_CODES.O) {
                        AppModel.PinnedShortcut(
                            appLabel = entry.appLabel,
                            appPackage = entry.appPackage,
                            shortcutId = entry.shortcutId,
                            user = resolveUser(entry.user),
                            key = null,
                        )
                    } else {
                        null
                    }
                }
                else -> null
            }
        }

    internal fun writeCacheFileAtomically(
        filesDir: File,
        payload: String,
    ) {
        val cacheFile = File(filesDir, CACHE_FILE_NAME)
        val tempFile = File(filesDir, CACHE_TEMP_FILE_NAME)
        tempFile.writeText(payload)
        if (!tempFile.renameTo(cacheFile)) {
            cacheFile.writeText(payload)
            tempFile.delete()
        }
    }

    internal fun recordSyncedForTest(elapsedMs: Long) {
        lastSyncedElapsedMs = elapsedMs
        dirty = false
    }

    internal fun resetForTest() {
        lastSyncedElapsedMs = 0L
        dirty = false
        _appCacheFlow.value = emptyList()
        elapsedTimeProvider = { SystemClock.elapsedRealtime() }
        currentTimeMillisProvider = { System.currentTimeMillis() }
    }

    internal suspend fun initializeFromDirWith(
        filesDir: File,
        onLogWarn: (String) -> Unit = { msg -> Log.w(TAG, msg) },
        onEntriesLoaded: suspend (List<CachedAppEntry>) -> Boolean,
        onSyncFallback: suspend () -> Unit,
    ): Boolean =
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                var loadedFromCache = false
                val cacheFile = File(filesDir, CACHE_FILE_NAME)
                if (cacheFile.exists()) {
                    try {
                        val jsonStr = cacheFile.readText()
                        if (jsonStr.isNotBlank()) {
                            val entries = decodeEntries(jsonStr)
                            if (onEntriesLoaded(entries)) {
                                val ageMs = currentTimeMillisProvider() - cacheFile.lastModified()
                                if (ageMs in 0 until DEFAULT_MIN_INTERVAL_MS && !dirty) {
                                    lastSyncedElapsedMs = elapsedTimeProvider()
                                }
                                loadedFromCache = true
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        onLogWarn("cache_init_failed reason=${e.javaClass.simpleName}")
                    }
                }
                if (!loadedFromCache) {
                    onSyncFallback()
                }
                loadedFromCache
            }
        }

    internal suspend fun initializeFromDir(
        filesDir: File,
        sdkInt: Int = Build.VERSION.SDK_INT,
        resolveUser: (String) -> UserHandle,
        onLogWarn: (String) -> Unit = { msg -> Log.w(TAG, msg) },
        onSyncFallback: suspend () -> Unit,
    ): Boolean =
        initializeFromDirWith(
            filesDir = filesDir,
            onLogWarn = onLogWarn,
            onEntriesLoaded = { entries ->
                val userCache = HashMap<String, UserHandle>()
                val list =
                    entriesToModels(entries, sdkInt) { userStr ->
                        userCache.getOrPut(userStr) { resolveUser(userStr) }
                    }
                if (list.isNotEmpty()) {
                    _appCacheFlow.value = list
                    true
                } else {
                    false
                }
            },
            onSyncFallback = onSyncFallback,
        )

    suspend fun initializeCache(context: Context) {
        val appContext = context.applicationContext ?: context
        initializeFromDir(
            filesDir = appContext.filesDir,
            resolveUser = { userStr -> getUserHandleFromString(appContext, userStr) },
            onSyncFallback = { syncLocked(appContext) },
        )
    }

    internal suspend fun syncIfNeededWith(
        minIntervalMs: Long = DEFAULT_MIN_INTERVAL_MS,
        force: Boolean = false,
        onSync: suspend () -> Unit,
    ): Boolean =
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                if (!shouldSync(elapsedTimeProvider(), minIntervalMs, force)) {
                    return@withLock false
                }
                onSync()
                true
            }
        }

    suspend fun syncIfNeeded(
        context: Context,
        minIntervalMs: Long = DEFAULT_MIN_INTERVAL_MS,
        force: Boolean = false,
    ) {
        val appContext = context.applicationContext ?: context
        syncIfNeededWith(minIntervalMs, force) {
            syncLocked(appContext)
        }
    }

    suspend fun syncCache(context: Context) {
        val appContext = context.applicationContext ?: context
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                syncLocked(appContext)
            }
        }
    }

    private suspend fun syncLocked(appContext: Context) {
        try {
            val prefs = Prefs.get(appContext)
            val freshApps: List<AppModel> =
                getAppsList(
                    appContext,
                    prefs,
                    includeRegularApps = true,
                    includeHiddenApps = false,
                )
            _appCacheFlow.value = freshApps
            lastSyncedElapsedMs = elapsedTimeProvider()
            dirty = false

            val payload = encodeEntries(modelsToEntries(freshApps))
            writeCacheFileAtomically(appContext.filesDir, payload)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "cache_sync_failed reason=${e.javaClass.simpleName}")
        }
    }
}
