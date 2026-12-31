package com.knownassurajit.app.launcher.voidlauncher.helper

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.drawable.Drawable
import android.os.SystemClock
import android.util.Log
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs
import com.knownassurajit.app.launcher.voidlauncher.data.VoidDataStore
import com.knownassurajit.app.launcher.voidlauncher.data.WidgetInfo
import com.knownassurajit.app.launcher.voidlauncher.data.db.CachedWidgetEntity
import com.knownassurajit.app.launcher.voidlauncher.data.db.VoidDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Pure-Kotlin widget ordering, ID parsing, orphan pruning, and provider diff logic for JVM tests.
 */
object WidgetCacheLogic {
    data class ProviderFingerprint(
        val key: String,
        val label: String,
        val appName: String,
    )

    fun parseWidgetIdMap(entries: Set<String>): Map<String, Int> {
        val map = linkedMapOf<String, Int>()
        entries.forEach { entry ->
            val idx = entry.lastIndexOf('|')
            if (idx > 0) {
                val key = entry.substring(0, idx)
                val id = entry.substring(idx + 1).toIntOrNull()
                if (key.isNotBlank() && id != null) {
                    map[key] = id
                }
            }
        }
        return map
    }

    fun pruneOrphanPinned(
        pinnedKeys: Set<String>,
        allocatedIds: Map<String, Int>,
    ): Set<String> = pinnedKeys.filterTo(linkedSetOf()) { it in allocatedIds }

    fun <T> orderPinned(
        items: List<T>,
        widgetOrder: List<String>,
        keySelector: (T) -> String,
    ): List<T> {
        if (items.size <= 1) return items
        val orderIndex = HashMap<String, Int>(widgetOrder.size)
        widgetOrder.forEachIndexed { index, key ->
            orderIndex.putIfAbsent(key, index)
        }
        return items.sortedBy { item ->
            orderIndex[keySelector(item)] ?: Int.MAX_VALUE
        }
    }

    fun orderPinnedKeys(
        pinnedKeys: Set<String>,
        widgetOrder: List<String>,
    ): List<String> = orderPinned(pinnedKeys.toList(), widgetOrder) { it }

    fun hasProviderListChanged(
        previous: List<ProviderFingerprint>,
        fresh: List<ProviderFingerprint>,
    ): Boolean = previous != fresh

    class PreviewCache<V : Any>(private val maxSize: Int) {
        private val map = object : LinkedHashMap<String, V>(maxSize, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, V>?): Boolean =
                size > maxSize
        }

        @Synchronized
        fun get(key: String): V? = map[key]

        @Synchronized
        fun put(key: String, value: V): V? = map.put(key, value)

        @Synchronized
        fun size(): Int = map.size

        @Synchronized
        fun clear() = map.clear()
    }
}

object WidgetCacheManager {
    const val WIDGET_HOST_ID = 1024
    const val PREVIEW_CACHE_SIZE = 96
    private const val TAG = "WidgetCacheManager"

    private val _allWidgetsFlow = MutableStateFlow<List<WidgetInfo>>(emptyList())
    val allWidgetsFlow: StateFlow<List<WidgetInfo>> = _allWidgetsFlow.asStateFlow()

    private val _hasLoadedFlow = MutableStateFlow(false)
    val hasLoadedFlow: StateFlow<Boolean> = _hasLoadedFlow.asStateFlow()

    private val refreshMutex = Mutex()
    private val previews = WidgetCacheLogic.PreviewCache<Drawable>(PREVIEW_CACHE_SIZE)

    @Volatile
    private var appWidgetHost: AppWidgetHost? = null

    fun getHost(context: Context): AppWidgetHost {
        return appWidgetHost ?: synchronized(this) {
            appWidgetHost ?: AppWidgetHost(context.applicationContext, WIDGET_HOST_ID).also {
                appWidgetHost = it
            }
        }
    }

    fun cachedPreview(widgetKey: String): Drawable? = previews.get(widgetKey)

    fun cachedPreview(widget: WidgetInfo): Drawable? = cachedPreview(widget.key)

    suspend fun loadPreview(context: Context, widget: WidgetInfo): Drawable? {
        previews.get(widget.key)?.let { return it }
        val appContext = context.applicationContext
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                widget.provider.loadPreviewImage(appContext, appContext.resources.displayMetrics.densityDpi)
            }.getOrNull() ?: runCatching {
                appContext.packageManager.getApplicationIcon(widget.provider.provider.packageName)
            }.getOrNull()
        }
        loaded?.let { previews.put(widget.key, it) }
        return loaded
    }

    suspend fun warmUp(context: Context) {
        if (_hasLoadedFlow.value) return
        refresh(context)
    }

    suspend fun refresh(context: Context) {
        val appContext = context.applicationContext
        withContext(Dispatchers.IO) {
            refreshMutex.withLock {
                val startedMs = System.currentTimeMillis()
                try {
                    val fresh = queryWidgets(appContext)
                    val previous = _allWidgetsFlow.value
                    val fp = ChangeGate.fingerprintOf(
                        fresh.map { "${it.key}|${it.label}|${it.appName}" }
                    )
                    val gateChanged = VoidSyncLogger.gate.shouldApply("widgets_cache", fp, startedMs)
                    val listChanged = WidgetCacheLogic.hasProviderListChanged(
                        previous = previous.map { WidgetCacheLogic.ProviderFingerprint(it.key, it.label, it.appName) },
                        fresh = fresh.map { WidgetCacheLogic.ProviderFingerprint(it.key, it.label, it.appName) },
                    )
                    if (!_hasLoadedFlow.value || gateChanged || listChanged) {
                        _allWidgetsFlow.value = fresh
                        val prefs = Prefs.get(appContext)
                        val pinned = prefs.pinnedWidgets
                        val idMap = WidgetCacheLogic.parseWidgetIdMap(prefs.widgetAllocatedIds)
                        val entities = fresh.map { info ->
                            val span = WidgetLayoutHelper.defaultSpan(
                                minWidthDp = info.provider.minWidth,
                                minHeightDp = info.provider.minHeight,
                                targetCellWidth = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                    info.provider.targetCellWidth
                                } else 0,
                                targetCellHeight = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                    info.provider.targetCellHeight
                                } else 0,
                            )
                            CachedWidgetEntity(
                                widgetKey = info.key,
                                packageName = info.provider.provider.packageName,
                                className = info.provider.provider.className,
                                label = info.label,
                                appName = info.appName,
                                isPinned = info.key in pinned,
                                appWidgetId = idMap[info.key],
                                spanColumns = span.columns,
                                spanRows = span.rows,
                                gridColumn = null,
                                gridRow = null,
                                updatedAtMillis = startedMs,
                            )
                        }
                        runCatching {
                            VoidDatabase.get(appContext).cachedWidgetDao().replaceAll(entities)
                        }
                        WidgetImageCache.pruneExpiredSnapshots(appContext, idMap.values.toSet(), startedMs)
                        VoidDataStore.setLongAsync(appContext, VoidDataStore.KEY_LAST_WIDGETS_SYNC_MS, startedMs)
                        VoidSyncLogger.record(
                            source = "widgets_cache",
                            status = SyncLogStatus.UPDATED,
                            durationMs = System.currentTimeMillis() - startedMs,
                            itemCount = fresh.size,
                        )
                    } else {
                        VoidSyncLogger.record(
                            source = "widgets_cache",
                            status = SyncLogStatus.NO_CHANGE,
                            durationMs = System.currentTimeMillis() - startedMs,
                            itemCount = fresh.size,
                        )
                    }
                    _hasLoadedFlow.value = true
                } catch (e: Exception) {
                    Log.w(TAG, "widget_refresh_failed reason=${e.javaClass.simpleName}")
                    VoidSyncLogger.record(
                        source = "widgets_cache",
                        status = SyncLogStatus.ERROR,
                        durationMs = System.currentTimeMillis() - startedMs,
                        summary = e.javaClass.simpleName,
                    )
                }
            }
        }
    }

    /**
     * Cold-start fast path: resolves only pinned widget IDs directly via
     * [AppWidgetManager.getAppWidgetInfo] without scanning every installed provider.
     */
    fun resolvePinnedFast(context: Context, prefs: Prefs): List<WidgetInfo> {
        val pinned = prefs.pinnedWidgets
        if (pinned.isEmpty()) return emptyList()
        val idMap = WidgetCacheLogic.parseWidgetIdMap(prefs.widgetAllocatedIds)
        val validKeys = WidgetCacheLogic.pruneOrphanPinned(pinned, idMap)
        if (validKeys.isEmpty()) return emptyList()
        val orderedKeys = WidgetCacheLogic.orderPinnedKeys(validKeys, prefs.widgetOrder)

        val appContext = context.applicationContext
        val manager = runCatching { AppWidgetManager.getInstance(appContext) }.getOrNull() ?: return emptyList()
        val pm = appContext.packageManager
        val appNames = HashMap<String, String>()

        return orderedKeys.mapNotNull { key ->
            val appWidgetId = idMap[key] ?: return@mapNotNull null
            runCatching {
                val info = manager.getAppWidgetInfo(appWidgetId) ?: return@mapNotNull null
                val pkg = info.provider.packageName
                val appName = appNames.getOrPut(pkg) {
                    runCatching {
                        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                    }.getOrDefault(pkg)
                }
                WidgetInfo(
                    provider = info,
                    label = info.loadLabel(pm),
                    appName = appName,
                    isPinned = true,
                )
            }.getOrNull()
        }
    }

    private fun queryWidgets(context: Context): List<WidgetInfo> {
        return try {
            val manager = AppWidgetManager.getInstance(context)
            val pm = context.packageManager
            val appNames = HashMap<String, String>()
            val started = SystemClock.elapsedRealtime()
            val all = manager.installedProviders.mapNotNull { info ->
                try {
                    val pkg = info.provider.packageName
                    val appName = appNames.getOrPut(pkg) {
                        runCatching {
                            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                        }.getOrDefault(pkg)
                    }
                    WidgetInfo(
                        provider = info,
                        label = info.loadLabel(pm),
                        appName = appName,
                    )
                } catch (_: Exception) {
                    null
                }
            }.sortedBy { it.appName }
            Log.d(TAG, "widget_providers_loaded count=${all.size} ms=${SystemClock.elapsedRealtime() - started}")
            all
        } catch (e: Exception) {
            Log.w(TAG, "widget_providers_failed reason=${e.javaClass.simpleName}")
            emptyList()
        }
    }
}
