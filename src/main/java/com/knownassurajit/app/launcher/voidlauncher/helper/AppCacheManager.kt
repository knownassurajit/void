package com.knownassurajit.app.launcher.voidlauncher.helper

import android.content.Context
import android.os.Build
import android.util.Log
import com.knownassurajit.app.launcher.voidlauncher.data.AppModel
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object AppCacheManager {
    private val _appCacheFlow = MutableStateFlow<List<AppModel>>(emptyList())
    val appCacheFlow: StateFlow<List<AppModel>> = _appCacheFlow.asStateFlow()

    private const val TAG = "AppCacheManager"
    private const val CACHE_FILE_NAME = "apps_cache.json"

    private val syncMutex = Mutex()
    @Volatile
    private var hasSynced = false

    suspend fun initializeCache(context: Context) {
        val appContext = context.applicationContext
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                if (hasSynced) return@withLock
                val cacheFile = File(appContext.filesDir, CACHE_FILE_NAME)
                if (!cacheFile.exists()) return@withLock
                try {
                    val hiddenApps = Prefs.get(appContext).hiddenApps
                    val jsonStr = cacheFile.readText()
                    val jsonArray = JSONArray(jsonStr)
                    val list = mutableListOf<AppModel>()
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        val type = obj.optString("type", "")
                        val appPackage = obj.optString("appPackage", "")
                        val userString = obj.optString("user", "")
                        if (appPackage.isBlank()) continue
                        if (HiddenAppsHelper.isHidden(appPackage, userString, hiddenApps)) continue

                        if (type == "App") {
                            val activityClassName = when {
                                !obj.has("activityClassName") || obj.isNull("activityClassName") -> null
                                else -> obj.optString("activityClassName").takeIf { it.isNotBlank() && it != "null" }
                            }
                            list.add(
                                AppModel.App(
                                    appLabel = obj.optString("appLabel", ""),
                                    appPackage = appPackage,
                                    activityClassName = activityClassName,
                                    user = getUserHandleFromString(appContext, userString),
                                    key = null,
                                    isNew = obj.optBoolean("isNew", false)
                                )
                            )
                        } else if (type == "PinnedShortcut" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            list.add(
                                AppModel.PinnedShortcut(
                                    appLabel = obj.optString("appLabel", ""),
                                    appPackage = appPackage,
                                    shortcutId = obj.optString("shortcutId", ""),
                                    user = getUserHandleFromString(appContext, userString),
                                    key = null
                                )
                            )
                        }
                    }
                    _appCacheFlow.value = list
                } catch (e: Exception) {
                    Log.w(TAG, "cache_init_failed reason=${e.javaClass.simpleName}")
                }
            }
        }
    }

    suspend fun syncCache(context: Context) {
        val appContext = context.applicationContext
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                try {
                    val prefs = Prefs.get(appContext)
                    val hiddenApps = prefs.hiddenApps
                    val freshApps: List<AppModel> = getAppsList(
                        appContext,
                        prefs,
                        includeRegularApps = true,
                        includeHiddenApps = false
                    ).filterNot { app ->
                        HiddenAppsHelper.isHidden(app.appPackage, app.user.toString(), hiddenApps)
                    }

                    val cacheFile = File(appContext.filesDir, CACHE_FILE_NAME)
                    val previous = _appCacheFlow.value
                    val unchanged = sameAppList(previous, freshApps)
                    hasSynced = true
                    if (unchanged && cacheFile.exists()) {
                        return@withLock
                    }
                    if (!unchanged) {
                        _appCacheFlow.value = freshApps
                    }

                    val jsonArray = JSONArray()
                    freshApps.forEach { app ->
                        val obj = JSONObject()
                        obj.put("appLabel", app.appLabel)
                        obj.put("appPackage", app.appPackage)
                        obj.put("user", app.user.toString())
                        when (app) {
                            is AppModel.App -> {
                                obj.put("type", "App")
                                obj.put("activityClassName", app.activityClassName)
                                obj.put("isNew", app.isNew)
                            }
                            is AppModel.PinnedShortcut -> {
                                obj.put("type", "PinnedShortcut")
                                obj.put("shortcutId", app.shortcutId)
                            }
                        }
                        jsonArray.put(obj)
                    }
                    cacheFile.writeText(jsonArray.toString())
                } catch (e: Exception) {
                    Log.w(TAG, "cache_sync_failed reason=${e.javaClass.simpleName}")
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
}
