package com.knownassurajit.app.launcher.voidlauncher.ui.screen

import android.app.Application
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.drawToBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.knownassurajit.app.launcher.voidlauncher.LocalFixedStatusBarHeight
import com.knownassurajit.app.launcher.voidlauncher.R
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs
import com.knownassurajit.app.launcher.voidlauncher.data.WidgetInfo
import com.knownassurajit.app.launcher.voidlauncher.helper.FeatureAvailability
import com.knownassurajit.app.launcher.voidlauncher.helper.PinnedWidgetQuery
import com.knownassurajit.app.launcher.voidlauncher.helper.WidgetBindHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.WidgetGrid
import com.knownassurajit.app.launcher.voidlauncher.helper.WidgetHostHolder
import com.knownassurajit.app.launcher.voidlauncher.helper.WidgetIds
import com.knownassurajit.app.launcher.voidlauncher.helper.WidgetLayoutHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.getApplicationInfoCompat
import com.knownassurajit.app.launcher.voidlauncher.helper.resolveActivityCompat
import com.knownassurajit.app.launcher.voidlauncher.ui.components.RevealHeaderConnection
import com.knownassurajit.app.launcher.voidlauncher.ui.components.RevealHeaderState
import com.knownassurajit.app.launcher.voidlauncher.ui.components.RevealPullZone
import com.knownassurajit.app.launcher.voidlauncher.ui.components.VoidSearchField
import com.knownassurajit.app.launcher.voidlauncher.ui.components.revealHeader
import com.knownassurajit.app.launcher.voidlauncher.ui.components.revealHeaderDrag
import com.knownassurajit.app.launcher.voidlauncher.ui.components.screenBackSwipe
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.LocalContentSwipeToBack
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.LocalPanelSettled
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidAlpha
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidAppTheme
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidBlack
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidDimens
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.stoppingAtOnePixel
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.withTabularFigures
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

private const val PREVIEW_CACHE_SIZE = 64
private const val TAG = "WidgetsViewModel"

data class PendingWidgetBinding(
    val widget: WidgetInfo,
    val appWidgetId: Int,
    val configureIntent: Intent,
)

sealed interface PinWidgetResult {
    data object Added : PinWidgetResult

    data class NeedsBind(
        val widget: WidgetInfo,
        val appWidgetId: Int,
        val bindIntent: Intent,
    ) : PinWidgetResult

    data class NeedsConfiguration(
        val binding: PendingWidgetBinding,
    ) : PinWidgetResult

    data object Denied : PinWidgetResult
}

private sealed interface WidgetGrant {
    data class Bind(
        val widget: WidgetInfo,
        val appWidgetId: Int,
    ) : WidgetGrant

    data class Configure(
        val binding: PendingWidgetBinding,
    ) : WidgetGrant
}

// ── ViewModel ──

class WidgetsViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val ctx = application.applicationContext
    private val prefs = Prefs.get(ctx)

    /** The launcher's one widget host: it and the views it built outlive this screen ([WidgetHostHolder]). */
    val appWidgetHost: AppWidgetHost = WidgetHostHolder.host(ctx)

    private val _allWidgets = MutableStateFlow<List<WidgetInfo>>(emptyList())
    val allWidgets: StateFlow<List<WidgetInfo>> = _allWidgets.asStateFlow()

    private val _pinnedWidgets = MutableStateFlow<List<WidgetInfo>>(emptyList())
    val pinnedWidgets: StateFlow<List<WidgetInfo>> = _pinnedWidgets.asStateFlow()

    private val _widgetIds = MutableStateFlow<Map<String, Int>>(emptyMap())
    val widgetIds: StateFlow<Map<String, Int>> = _widgetIds.asStateFlow()

    private val _widgetSpans = MutableStateFlow<Map<String, WidgetLayoutHelper.WidgetSpan>>(emptyMap())
    val widgetSpans: StateFlow<Map<String, WidgetLayoutHelper.WidgetSpan>> = _widgetSpans.asStateFlow()

    private val _widgetPositions = MutableStateFlow<Map<String, WidgetGrid.Cell>>(emptyMap())
    val widgetPositions: StateFlow<Map<String, WidgetGrid.Cell>> = _widgetPositions.asStateFlow()

    private val _gridConfig = MutableStateFlow(prefs.widgetGridConfig)
    val gridConfig: StateFlow<WidgetLayoutHelper.GridConfig> = _gridConfig.asStateFlow()

    // Where a widget dropped from the picker goes once the bind/configure round trip finishes.
    private val pendingCells = mutableMapOf<String, WidgetGrid.Cell>()

    // The provider of every pinned widget and, once the picker needs them, of every widget on the device.
    private val known = LinkedHashMap<String, WidgetInfo>()
    private var providersJob: Job? = null

    /** True until the pinned widgets are known; false at once when they were read before (this or an earlier screen, or the pre-build). */
    private val _isLoading = MutableStateFlow(WidgetHostHolder.lastPinned == null)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    /** True while the provider list for the picker loads. */
    private val _isLoadingProviders = MutableStateFlow(false)
    val isLoadingProviders: StateFlow<Boolean> = _isLoadingProviders.asStateFlow()

    init {
        // The widgets read last time are laid out on the first frame (reading prefs is in memory), and
        // the system is asked again in the background in case one went away.
        WidgetHostHolder.lastPinned?.let { cached ->
            cached.forEach { known[it.key] = it }
            refreshPinnedAndIds()
        }
        loadPinnedWidgets()
    }

    // Asking the system for the provider of each widget that is bound takes a few milliseconds; listing
    // every provider on the device and loading its label is left to the picker.
    private fun loadPinnedWidgets() =
        viewModelScope.launch {
            val pinned = withContext(Dispatchers.IO) { PinnedWidgetQuery.query(ctx, prefs) }
            pinned.forEach { known[it.widget.key] = it.widget }
            refreshPinnedAndIds()
            _isLoading.value = false
        }

    /**
     * Lists every provider for the picker. It is heavy (each label is loaded), so it runs once, off
     * the main thread; later calls do nothing.
     */
    fun loadProviders() {
        if (providersJob != null) return
        providersJob =
            viewModelScope.launch {
                _isLoadingProviders.value = true
                val all = withContext(Dispatchers.IO) { queryWidgets() }
                // A pinned widget keeps the provider it was bound with.
                all.forEach { known.putIfAbsent(it.key, it) }
                _allWidgets.value = all
                _isLoadingProviders.value = false
            }
    }

    private val previewBitmaps = android.util.LruCache<String, ImageBitmap>(PREVIEW_CACHE_SIZE)

    /** The preview bitmap the picker shows for [widget]: decoded off the main thread once with bounded pixel dimensions, then cached. */
    suspend fun previewBitmapFor(widget: WidgetInfo): ImageBitmap? {
        previewBitmaps.get(widget.key)?.let { return it }
        val drawable =
            withContext(Dispatchers.IO) {
                runCatching { widget.provider.loadPreviewImage(ctx, ctx.resources.displayMetrics.densityDpi) }.getOrNull()
                    ?: runCatching { ctx.packageManager.getApplicationIcon(widget.provider.provider.packageName) }.getOrNull()
            } ?: return null
        val bitmap =
            withContext(Dispatchers.Default) {
                decodeBoundedPreviewBitmap(drawable, widget, ctx.resources.displayMetrics.density)
            } ?: return null
        previewBitmaps.put(widget.key, bitmap)
        return bitmap
    }

    fun cachedPreviewBitmap(widget: WidgetInfo): ImageBitmap? = previewBitmaps.get(widget.key)

    private fun decodeBoundedPreviewBitmap(
        drawable: Drawable,
        widget: WidgetInfo,
        density: Float,
    ): ImageBitmap? {
        val previewHeightDp = VoidDimens.widgetPreviewCardHeight.value.toInt()
        val previewWidthDp =
            WidgetLayoutHelper.previewCardWidthDp(
                minWidthDp = widget.provider.minWidth,
                minHeightDp = widget.provider.minHeight,
                previewHeightDp = previewHeightDp,
            )
        val safeDensity = density.coerceAtLeast(1f)
        val maxWidthPx = (previewWidthDp * safeDensity).roundToInt().coerceAtLeast(1)
        val maxHeightPx = (previewHeightDp * safeDensity).roundToInt().coerceAtLeast(1)
        val intrinsicW = drawable.intrinsicWidth
        val intrinsicH = drawable.intrinsicHeight
        val (targetW, targetH) =
            if (intrinsicW <= 0 || intrinsicH <= 0) {
                maxWidthPx to maxHeightPx
            } else {
                val scale = minOf(maxWidthPx.toFloat() / intrinsicW, maxHeightPx.toFloat() / intrinsicH, 1f)
                val w = (intrinsicW * scale).roundToInt().coerceAtLeast(1)
                val h = (intrinsicH * scale).roundToInt().coerceAtLeast(1)
                w to h
            }
        return runCatching {
            drawable.toBitmap(width = targetW, height = targetH, config = Bitmap.Config.ARGB_8888).asImageBitmap()
        }.getOrNull()
    }

    private fun appNameOf(
        packageName: String,
        appNames: MutableMap<String, String>,
    ): String =
        appNames.getOrPut(packageName) {
            val pm = ctx.packageManager
            runCatching { pm.getApplicationLabel(pm.getApplicationInfoCompat(packageName, 0)).toString() }.getOrDefault(packageName)
        }

    private fun queryWidgets(): List<WidgetInfo> =
        try {
            val manager = AppWidgetManager.getInstance(ctx)
            val pm = ctx.packageManager
            val appNames = HashMap<String, String>()
            val started = android.os.SystemClock.elapsedRealtime()
            val all =
                manager.installedProviders
                    .mapNotNull { info ->
                        try {
                            WidgetInfo(
                                provider = info,
                                label = info.loadLabel(pm),
                                appName = appNameOf(info.provider.packageName, appNames),
                            )
                        } catch (_: Exception) {
                            null
                        }
                    }.sortedBy { it.appName }
            Log.d(TAG, "widget_providers_loaded count=${all.size} ms=${android.os.SystemClock.elapsedRealtime() - started}")
            all
        } catch (e: Exception) {
            Log.w(TAG, "widget_providers_failed reason=${e.javaClass.simpleName}")
            emptyList()
        }

    private fun refreshPinnedAndIds() {
        var pinned = prefs.pinnedWidgets
        val idMap = WidgetIds.parse(prefs.widgetAllocatedIds)

        // Drop pinned entries that have no allocated ID (e.g., migrating from old version)
        val orphans = pinned.filter { key -> !idMap.containsKey(key) }
        if (orphans.isNotEmpty()) {
            pinned = pinned.toMutableSet().also { it.removeAll(orphans.toSet()) }
            prefs.pinnedWidgets = pinned
        }

        val orderedKeys = prefs.widgetOrder
        _pinnedWidgets.value =
            known.values
                .filter { widget ->
                    idMap.containsKey(widget.key) && pinned.contains(widget.key)
                }.sortedBy { widget ->
                    val index = orderedKeys.indexOf(widget.key)
                    if (index < 0) Int.MAX_VALUE else index
                }
        _widgetIds.value = idMap
        WidgetHostHolder.lastPinned = _pinnedWidgets.value
        refreshSpans()
    }

    private fun refreshSpans(pinned: List<WidgetInfo> = _pinnedWidgets.value) {
        val gridCols = _gridConfig.value.columns
        val stored = prefs.widgetSpans.mapNotNull { WidgetLayoutHelper.parseSpan(it, gridCols) }.toMap()
        val pinnedKeys = pinned.map { it.key }.toSet()
        _widgetSpans.value = stored.filterKeys { it in pinnedKeys }
        _widgetPositions.value =
            prefs.widgetPositions
                .mapNotNull(WidgetGrid::parseCell)
                .toMap()
                .filterKeys { it in pinnedKeys }
    }

    fun refreshGridConfig() {
        val latest = prefs.widgetGridConfig
        if (latest != _gridConfig.value) {
            _gridConfig.value = latest
            refreshSpans()
        }
    }

    /** Starts adding [widget]; [cell] is where it was dropped on the grid, `null` for the first free cell. */
    fun beginPinWidget(
        widget: WidgetInfo,
        cell: WidgetGrid.Cell? = null,
    ): PinWidgetResult {
        val key = widget.provider.provider.flattenToString()
        if (prefs.pinnedWidgets.contains(key)) return PinWidgetResult.Added
        if (cell != null) pendingCells[key] = cell else pendingCells.remove(key)

        val manager = AppWidgetManager.getInstance(ctx)
        val appWidgetId = appWidgetHost.allocateAppWidgetId()

        return try {
            val bound = manager.bindAppWidgetIdIfAllowed(appWidgetId, widget.provider.provider)
            if (bound) {
                afterBound(widget, appWidgetId)
            } else {
                val bindIntent =
                    WidgetBindHelper.createBindIntent(
                        appWidgetId = appWidgetId,
                        provider = widget.provider.provider,
                        profile = widget.provider.profile,
                    )
                val canRequest = ctx.packageManager.resolveActivityCompat(bindIntent, 0) != null
                if (!canRequest) {
                    appWidgetHost.deleteAppWidgetId(appWidgetId)
                    PinWidgetResult.Denied
                } else {
                    PinWidgetResult.NeedsBind(widget, appWidgetId, bindIntent)
                }
            }
        } catch (_: Exception) {
            try {
                appWidgetHost.deleteAppWidgetId(appWidgetId)
            } catch (_: Exception) {
            }
            PinWidgetResult.Denied
        }
    }

    fun afterBound(
        widget: WidgetInfo,
        appWidgetId: Int,
    ): PinWidgetResult {
        val configure = widget.provider.configure
        return if (configure == null) {
            commitPin(widget, appWidgetId)
            PinWidgetResult.Added
        } else {
            PinWidgetResult.NeedsConfiguration(
                PendingWidgetBinding(
                    widget = widget,
                    appWidgetId = appWidgetId,
                    configureIntent =
                        Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
                            .setComponent(configure)
                            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId),
                ),
            )
        }
    }

    fun releaseAllocatedId(
        appWidgetId: Int,
        widget: WidgetInfo? = null,
    ) {
        widget?.let { pendingCells.remove(it.key) }
        WidgetHostHolder.forget(appWidgetId)
        try {
            appWidgetHost.deleteAppWidgetId(appWidgetId)
        } catch (_: Exception) {
        }
    }

    fun commitPendingPin(binding: PendingWidgetBinding) {
        commitPin(binding.widget, binding.appWidgetId)
    }

    fun cancelPendingPin(binding: PendingWidgetBinding) {
        pendingCells.remove(binding.widget.key)
        try {
            appWidgetHost.deleteAppWidgetId(binding.appWidgetId)
        } catch (_: Exception) {
        }
    }

    private fun commitPin(
        widget: WidgetInfo,
        appWidgetId: Int,
    ) {
        val key = widget.key
        known[key] = widget
        val ids = prefs.widgetAllocatedIds.toMutableSet()
        ids.removeAll { it.startsWith("$key|") }
        ids.add("$key|$appWidgetId")
        prefs.widgetAllocatedIds = ids

        val pins = prefs.pinnedWidgets.toMutableSet()
        pins.add(key)
        prefs.pinnedWidgets = pins
        prefs.widgetOrder = (prefs.widgetOrder + key).distinct()
        // The grid screen re-checks the cell against the current layout and moves it to a free one if needed.
        pendingCells.remove(key)?.let { cell -> persistPosition(key, cell) }
        refreshPinnedAndIds()
    }

    fun unpinWidget(widget: WidgetInfo) {
        val key = widget.provider.provider.flattenToString()
        prefs.widgetAllocatedIds
            .find { it.startsWith("$key|") }
            ?.substringAfterLast('|')
            ?.toIntOrNull()
            ?.let { id ->
                WidgetHostHolder.forget(id)
                try {
                    appWidgetHost.deleteAppWidgetId(id)
                } catch (_: Exception) {
                }
            }

        prefs.widgetAllocatedIds =
            prefs.widgetAllocatedIds
                .toMutableSet()
                .also { it.removeAll { e -> e.startsWith("$key|") } }
        prefs.pinnedWidgets = prefs.pinnedWidgets.toMutableSet().also { it.remove(key) }
        prefs.widgetSpans =
            prefs.widgetSpans.toMutableSet().also { entries ->
                entries.removeAll { WidgetLayoutHelper.parseSpan(it)?.first == key }
            }
        prefs.widgetPositions = prefs.widgetPositions.filterNot { WidgetGrid.parseCell(it)?.first == key }.toSet()
        prefs.widgetOrder = prefs.widgetOrder - key
        refreshPinnedAndIds()
    }

    /** Saves where widgets sit, after a move or after the grid resolved missing or colliding cells. */
    fun savePlacements(placements: List<WidgetGrid.Placement>) {
        val cells = placements.associate { it.key to it.cell }
        if (cells == _widgetPositions.value) return
        val others =
            prefs.widgetPositions.filterNot { entry ->
                WidgetGrid.parseCell(entry)?.first in cells.keys
            }
        prefs.widgetPositions = others.toSet() + cells.map { (key, cell) -> WidgetGrid.encodeCell(key, cell) }
        _widgetPositions.value = _widgetPositions.value + cells
    }

    private fun persistPosition(
        key: String,
        cell: WidgetGrid.Cell,
    ) {
        prefs.widgetPositions = prefs.widgetPositions.filterNot { WidgetGrid.parseCell(it)?.first == key }.toSet() +
            WidgetGrid.encodeCell(key, cell)
    }

    fun isPinned(widget: WidgetInfo): Boolean = prefs.pinnedWidgets.contains(widget.provider.provider.flattenToString())

    fun defaultSpan(
        widget: WidgetInfo,
        cellDp: Int = WidgetLayoutHelper.CELL_DP,
        cellHeightDp: Int = cellDp,
        gridColumns: Int = _gridConfig.value.columns,
    ): WidgetLayoutHelper.WidgetSpan = WidgetLayoutHelper.defaultSpanFor(widget.provider, cellDp, cellHeightDp, gridColumns)

    fun setWidgetSpan(
        widget: WidgetInfo,
        span: WidgetLayoutHelper.WidgetSpan,
    ) {
        val next = WidgetLayoutHelper.clampSpan(span, _gridConfig.value.columns)
        val current = _widgetSpans.value[widget.key]
        if (current == next) return
        persistSpan(widget.key, next)
        _widgetSpans.value = _widgetSpans.value + (widget.key to next)
    }

    fun commitGridConfig(
        nextConfig: WidgetLayoutHelper.GridConfig,
        baselinePlacements: List<WidgetGrid.Placement>,
        baselineColumns: Int,
        screenWidthDp: Int,
    ) {
        val coerced = nextConfig.coerceForWidth(screenWidthDp, VoidDimens.screenPadding.value)
        val rescaled =
            if (baselinePlacements.isNotEmpty() && coerced.columns != _gridConfig.value.columns) {
                WidgetGrid.rescalePlacements(baselinePlacements, baselineColumns, coerced.columns)
            } else {
                null
            }
        prefs.widgetGridConfig = coerced
        _gridConfig.value = coerced
        if (rescaled != null) {
            val rescaledKeys = rescaled.mapTo(HashSet()) { it.key }
            val nextSpansMap = rescaled.associate { it.key to it.span }
            val nextPosMap = rescaled.associate { it.key to it.cell }
            val otherSpanEntries = prefs.widgetSpans.filterNot { WidgetLayoutHelper.parseSpan(it, coerced.columns)?.first in rescaledKeys }
            val otherPosEntries = prefs.widgetPositions.filterNot { WidgetGrid.parseCell(it)?.first in rescaledKeys }
            val encodedSpans = otherSpanEntries.toSet() + nextSpansMap.map { (key, span) -> WidgetLayoutHelper.encodeSpan(key, span) }
            val encodedPositions = otherPosEntries.toSet() + nextPosMap.map { (key, cell) -> WidgetGrid.encodeCell(key, cell) }
            prefs.saveWidgetLayout(encodedSpans, encodedPositions)
            _widgetSpans.value = _widgetSpans.value + nextSpansMap
            _widgetPositions.value = _widgetPositions.value + nextPosMap
        }
    }

    private fun persistSpan(
        key: String,
        span: WidgetLayoutHelper.WidgetSpan,
    ) {
        val values = prefs.widgetSpans.toMutableSet()
        values.removeAll { WidgetLayoutHelper.parseSpan(it)?.first == key }
        values.add(WidgetLayoutHelper.encodeSpan(key, span))
        prefs.widgetSpans = values
    }
}

// ── Screen ──

/**
 * Structural metadata for the widget currently held under the finger: one from the picker ([isNew],
 * not pinned yet) or a pinned one being moved. High-frequency pointer updates live on
 * [WidgetDragState] so moving the finger never recomposes [WidgetsScreen], [WidgetGridCanvas], or
 * any [LiveWidgetItem].
 */
@Immutable
private data class WidgetDragSession(
    val widget: WidgetInfo,
    val span: WidgetLayoutHelper.WidgetSpan,
    val isNew: Boolean,
    val grab: Offset,
    val snapshot: ImageBitmap? = null,
)

@Stable
private class WidgetDragState {
    var session: WidgetDragSession? by mutableStateOf(null)
    var pointerInRoot: Offset by mutableStateOf(Offset.Zero)
    var scrollTick: Int by mutableIntStateOf(0)

    fun start(
        session: WidgetDragSession,
        initialPointer: Offset,
    ) {
        pointerInRoot = initialPointer
        this.session = session
    }

    fun updatePointer(pointer: Offset) {
        pointerInRoot = pointer
    }

    fun clear() {
        session = null
    }
}

/** Grid geometry for the current width: [columns] columns of [cellWidthDp] × [cellHeightDp] cells with [spacingDp] gaps. */
@Immutable
internal data class GridMetrics(
    val columns: Int,
    val cellWidthDp: Int,
    val cellHeightDp: Int,
    val spacingDp: Int,
) {
    val stepXDp: Float get() = (cellWidthDp + spacingDp).toFloat()
    val stepYDp: Float get() = (cellHeightDp + spacingDp).toFloat()
}

/**
 * Where things are on screen, read while a widget is held. Plain fields, not state: they change on
 * every scroll frame, and as state they recomposed every widget host view each frame.
 */
private class WidgetLayoutRefs {
    var screenOrigin: Offset = Offset.Zero
    var gridOrigin: Offset = Offset.Zero
    var viewport: Rect = Rect.Zero

    /** Where each pinned widget is, by key; read only when a widget is picked, to scroll it clear of the edit bar. */
    val coordinates: MutableMap<String, LayoutCoordinates> = HashMap()
}

private const val AUTO_SCROLL_STEP_PX = 18f
private const val AUTO_SCROLL_FRAME_MS = 16L
private const val GHOST_SCALE = 1.04f
private const val SELECTED_SCALE = 1.02f
private const val PICKER_SHEET_MAX_HEIGHT_FRACTION = 0.88f

/** How long to wait for the grid to grow under the edit bar before a picked widget is scrolled clear. */
private const val EDIT_SCROLL_WAIT_MS = 400L

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WidgetsScreen(
    onBack: () -> Unit,
    viewModel: WidgetsViewModel = viewModel(),
) {
    val context = LocalContext.current
    val widgetBindDenied = stringResource(R.string.widget_bind_denied)
    if (!FeatureAvailability.isWidgetsAvailable(context)) {
        FeatureUnavailableScreen(
            stringResource(R.string.widgets),
            stringResource(R.string.widget_unavailable_body),
            onBack,
        )
        return
    }

    val pinnedWidgets by viewModel.pinnedWidgets.collectAsStateWithLifecycle()
    val allWidgets by viewModel.allWidgets.collectAsStateWithLifecycle()
    val widgetIds by viewModel.widgetIds.collectAsStateWithLifecycle()
    val widgetSpans by viewModel.widgetSpans.collectAsStateWithLifecycle()
    val widgetPositions by viewModel.widgetPositions.collectAsStateWithLifecycle()
    val committedGridConfig by viewModel.gridConfig.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val isLoadingProviders by viewModel.isLoadingProviders.collectAsStateWithLifecycle()
    var showPicker by remember { mutableStateOf(false) }
    var showGridSheet by remember { mutableStateOf(false) }
    var isGridScrubbing by remember { mutableStateOf(false) }
    var baselinePlacements by remember { mutableStateOf<List<WidgetGrid.Placement>>(emptyList()) }
    var baselineColumns by remember { mutableIntStateOf(committedGridConfig.columns) }
    var draftGridConfig by remember(committedGridConfig) { mutableStateOf(committedGridConfig) }
    var widgetToRemove by remember { mutableStateOf<WidgetInfo?>(null) }
    var selectedWidgetKey by remember { mutableStateOf<String?>(null) }
    var pendingGrant by remember { mutableStateOf<WidgetGrant?>(null) }
    var followUpIntent by remember { mutableStateOf<Intent?>(null) }
    val dragState = remember { WidgetDragState() }
    val dragSession = dragState.session
    val refs = remember { WidgetLayoutRefs() }
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scrollState = rememberScrollState()
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val committedConfig =
        remember(committedGridConfig, screenWidthDp) {
            committedGridConfig.coerceForWidth(screenWidthDp, VoidDimens.screenPadding.value)
        }
    val committedMetrics =
        remember(committedConfig, screenWidthDp) {
            val cellWidth = committedConfig.resolvedCellWidthDp(screenWidthDp, VoidDimens.screenPadding.value)
            val cellHeight = committedConfig.resolvedRowHeightDp(cellWidth)
            GridMetrics(
                columns = committedConfig.columns,
                cellWidthDp = cellWidth,
                cellHeightDp = cellHeight,
                spacingDp = committedConfig.spacingDp,
            )
        }
    val effectiveGridConfig =
        remember(showGridSheet, draftGridConfig, committedConfig, screenWidthDp) {
            if (showGridSheet) {
                draftGridConfig.coerceForWidth(screenWidthDp, VoidDimens.screenPadding.value)
            } else {
                committedConfig
            }
        }
    val metrics =
        remember(effectiveGridConfig, screenWidthDp) {
            val cellWidth = effectiveGridConfig.resolvedCellWidthDp(screenWidthDp, VoidDimens.screenPadding.value)
            val cellHeight = effectiveGridConfig.resolvedRowHeightDp(cellWidth)
            GridMetrics(
                columns = effectiveGridConfig.columns,
                cellWidthDp = cellWidth,
                cellHeightDp = cellHeight,
                spacingDp = effectiveGridConfig.spacingDp,
            )
        }
    val metricsLatest = rememberUpdatedState(metrics)

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshGridConfig()
    }

    val activityLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.StartActivityForResult(),
        ) { result ->
            when (val grant = pendingGrant) {
                is WidgetGrant.Bind -> {
                    if (result.resultCode == android.app.Activity.RESULT_OK) {
                        when (val next = viewModel.afterBound(grant.widget, grant.appWidgetId)) {
                            is PinWidgetResult.NeedsConfiguration -> {
                                pendingGrant = WidgetGrant.Configure(next.binding)
                                followUpIntent = next.binding.configureIntent
                                return@rememberLauncherForActivityResult
                            }
                            else -> Unit
                        }
                    } else {
                        viewModel.releaseAllocatedId(grant.appWidgetId, grant.widget)
                    }
                    pendingGrant = null
                }
                is WidgetGrant.Configure -> {
                    if (result.resultCode == android.app.Activity.RESULT_OK) {
                        viewModel.commitPendingPin(grant.binding)
                    } else {
                        viewModel.cancelPendingPin(grant.binding)
                    }
                    pendingGrant = null
                }
                null -> Unit
            }
        }

    LaunchedEffect(followUpIntent) {
        val intent = followUpIntent ?: return@LaunchedEffect
        followUpIntent = null
        activityLauncher.launch(intent)
    }

    // The host listens while widgets are pinned; an open screen also needs it for the first pin.
    DisposableEffect(Unit) {
        WidgetHostHolder.onScreenOpened(context)
        onDispose { WidgetHostHolder.onScreenClosed(context) }
    }

    fun pin(
        widget: WidgetInfo,
        cell: WidgetGrid.Cell?,
    ) {
        when (val result = viewModel.beginPinWidget(widget, cell)) {
            PinWidgetResult.Added -> Unit
            is PinWidgetResult.NeedsBind -> {
                pendingGrant = WidgetGrant.Bind(result.widget, result.appWidgetId)
                activityLauncher.launch(result.bindIntent)
            }
            is PinWidgetResult.NeedsConfiguration -> {
                pendingGrant = WidgetGrant.Configure(result.binding)
                activityLauncher.launch(result.binding.configureIntent)
            }
            PinWidgetResult.Denied -> Toast.makeText(context, widgetBindDenied, Toast.LENGTH_LONG).show()
        }
    }

    val spans =
        remember(pinnedWidgets, widgetSpans, committedMetrics) {
            pinnedWidgets.associate { widget ->
                val raw =
                    widgetSpans[widget.key]
                        ?: viewModel.defaultSpan(
                            widget = widget,
                            cellDp = committedMetrics.cellWidthDp,
                            cellHeightDp = committedMetrics.cellHeightDp,
                            gridColumns = committedMetrics.columns,
                        )
                widget.key to WidgetLayoutHelper.clampSpan(raw, committedMetrics.columns)
            }
        }
    val pinnedKeys = remember(pinnedWidgets) { pinnedWidgets.map { it.key }.toImmutableSet() }
    val immutableAllWidgets = remember(allWidgets) { allWidgets.toImmutableList() }
    val orderedKeys = remember(pinnedWidgets) { pinnedWidgets.map { it.key } }
    val pinnedByKey = remember(pinnedWidgets) { pinnedWidgets.associateBy { it.key } }
    val committedPlacements =
        remember(orderedKeys, spans, widgetPositions, committedMetrics.columns) {
            WidgetGrid.resolve(orderedKeys, widgetPositions, spans, committedMetrics.columns)
        }
    val placements =
        remember(showGridSheet, baselinePlacements, baselineColumns, effectiveGridConfig.columns, committedPlacements) {
            if (showGridSheet && baselinePlacements.isNotEmpty()) {
                WidgetGrid.rescalePlacements(baselinePlacements, baselineColumns, effectiveGridConfig.columns)
            } else {
                committedPlacements
            }
        }
    val placementsLatest = rememberUpdatedState(placements)
    // Widgets without a stored cell or span (new, older layouts, collisions) get theirs saved once.
    LaunchedEffect(committedPlacements, showGridSheet) {
        if (showGridSheet) return@LaunchedEffect
        viewModel.savePlacements(committedPlacements)
        pinnedWidgets.forEach { widget ->
            if (widgetSpans[widget.key] == null) spans[widget.key]?.let { viewModel.setWidgetSpan(widget, it) }
        }
    }

    // Isolated from root composition: dropCell is computed inside derivedStateOf and read only
    // in WidgetGridCanvas's draw phase, WidgetDragGhost's offset lambda, and drop commit.
    val dropCellState =
        remember(dragState, density) {
            derivedStateOf {
                val current = dragState.session ?: return@derivedStateOf null
                dragState.scrollTick
                val m = metricsLatest.value
                val topLeft = dragState.pointerInRoot - current.grab - refs.gridOrigin
                val wanted =
                    WidgetGrid.cellAt(
                        xDp = with(density) { topLeft.x.toDp().value },
                        yDp = with(density) { topLeft.y.toDp().value },
                        stepXDp = m.stepXDp,
                        stepYDp = m.stepYDp,
                        span = current.span,
                        columns = m.columns,
                    )
                val currentPlacements = placementsLatest.value
                val others = currentPlacements.filterNot { it.key == current.widget.key }
                WidgetGrid.nearestFreeCell(others, current.widget.key, current.span, wanted, m.columns)
            }
        }

    fun endDrag(commit: Boolean) {
        val current = dragState.session ?: return
        val cell = dropCellState.value
        dragState.clear()
        if (!commit || cell == null) return
        haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
        if (current.isNew) {
            showPicker = false
            pin(current.widget, cell)
        } else {
            viewModel.savePlacements(placements.map { if (it.key == current.widget.key) it.copy(cell = cell) else it })
        }
    }

    // While a widget is held near the top or bottom of the grid, scroll the grid toward that edge.
    LaunchedEffect(dragSession != null) {
        if (dragSession == null) return@LaunchedEffect
        val edge = with(density) { VoidDimens.widgetAutoScrollEdge.toPx() }
        while (isActive && dragState.session != null) {
            val y = dragState.pointerInRoot.y
            val step =
                when {
                    y > refs.viewport.bottom - edge -> AUTO_SCROLL_STEP_PX
                    y < refs.viewport.top + edge -> -AUTO_SCROLL_STEP_PX
                    else -> 0f
                }
            if (step != 0f && scrollState.scrollBy(step) != 0f) dragState.scrollTick++
            delay(AUTO_SCROLL_FRAME_MS)
        }
    }

    val editing = dragSession != null || selectedWidgetKey != null
    val motion = MaterialTheme.motionScheme
    val scope = rememberCoroutineScope()
    val panelSettled by LocalPanelSettled.current
    val selectedWidget = pinnedWidgets.firstOrNull { it.key == selectedWidgetKey }
    // The edit bar slides out with the widget it showed, so it keeps that widget until it has left.
    val barWidget = remember { arrayOfNulls<WidgetInfo>(1) }
    if (selectedWidget != null) barWidget[0] = selectedWidget

    // Nothing to hide a header from when there is no widget: the header stays out and offers Add widget.
    val headerPinnedOpen = !isLoading && pinnedWidgets.isEmpty()
    val headerState = remember { RevealHeaderState() }
    val settleSpec = motion.defaultSpatialSpec<Float>()
    val settleSpecLatest = rememberUpdatedState(settleSpec)
    val headerEnabled by rememberUpdatedState(!editing && !showPicker && !showGridSheet && !headerPinnedOpen)
    val flingVelocityPx = with(density) { VoidDimens.widgetHeaderFlingVelocity.toPx() }
    val revealConnection =
        remember(headerState, flingVelocityPx) {
            RevealHeaderConnection(
                state = headerState,
                flingVelocityPx = flingVelocityPx,
                settleSpec = { settleSpecLatest.value },
                isEnabled = { headerEnabled },
            )
        }
    // It is out while the screen is empty and nothing else is going on, away while a widget is being
    // customized or added, and otherwise (a screen with widgets) opened from the strip at the top.
    val headerForcedOpen = headerPinnedOpen && !editing && !showPicker && !showGridSheet
    LaunchedEffect(headerForcedOpen, editing, showPicker, showGridSheet) {
        if (headerForcedOpen) headerState.show(settleSpec) else headerState.hide(settleSpec)
    }

    fun openGridSheet() {
        baselinePlacements = committedPlacements
        baselineColumns = committedConfig.columns
        draftGridConfig = committedConfig
        selectedWidgetKey = null
        scope.launch { headerState.hide(settleSpec) }
        showGridSheet = true
    }

    fun commitAndCloseGridSheet() {
        isGridScrubbing = false
        viewModel.commitGridConfig(
            nextConfig = draftGridConfig,
            baselinePlacements = baselinePlacements,
            baselineColumns = baselineColumns,
            screenWidthDp = screenWidthDp,
        )
        showGridSheet = false
    }

    // Leaving customize mode with the system Back puts the widget down instead of leaving the screen,
    // and an open header closes first, the way a sheet does.
    val headerHidden by remember { derivedStateOf { headerState.isHidden } }
    val canDismissEditMode = selectedWidgetKey != null && dragSession == null
    val canDismissHeader = !headerHidden && headerEnabled
    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = canDismissEditMode || canDismissHeader,
        onBackCompleted = {
            when {
                canDismissEditMode -> selectedWidgetKey = null
                canDismissHeader -> scope.launch { headerState.hide(settleSpec) }
            }
        },
    )
    // The picker's provider list is the heavy part of this screen. It loads in the background once the
    // panel has arrived, so it is ready by the time Add widget is tapped.
    LaunchedEffect(panelSettled, showPicker) {
        if (panelSettled || showPicker) viewModel.loadProviders()
    }
    // Kept and pre-built views show on the first frame; the others are built one per frame. On Android
    // 12 and later a view inflates off the main thread, so that starts at once; before it the inflation
    // is on the main thread and waits for the slide-in (see [rememberStagedKeys]).
    val builtKeys =
        rememberStagedKeys(
            keys = placements.map { it.key },
            enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S || panelSettled,
            isReady = { key -> widgetIds[key]?.let { WidgetHostHolder.isReady(it, context) } == true },
        )
    // The size buttons of the edit bar and the screen reader's resize actions offer the same steps.
    val selectedPlacement = placements.firstOrNull { it.key == selectedWidgetKey }
    val selectedSteps =
        selectedPlacement?.let { placement ->
            val provider = selectedWidget?.provider
            WidgetGrid.resizeSteps(
                others = placements.filterNot { it.key == placement.key },
                placement = placement,
                resizesHorizontally = provider != null && provider.resizeMode and AppWidgetProviderInfo.RESIZE_HORIZONTAL != 0,
                resizesVertically = provider != null && provider.resizeMode and AppWidgetProviderInfo.RESIZE_VERTICAL != 0,
                columns = effectiveGridConfig.columns,
            )
        }
    // The bar's measured height, so a picked widget can be scrolled clear of it.
    var editBarHeightPx by remember { mutableIntStateOf(0) }
    val editBarReservePx = if (editBarHeightPx > 0) editBarHeightPx.toFloat() else with(density) { VoidDimens.widgetEditBarReserve.toPx() }
    // A widget picked for customizing may sit under the bar: bring it into the clear part of the screen.
    LaunchedEffect(selectedWidgetKey) {
        val key = selectedWidgetKey ?: return@LaunchedEffect
        val bounds = refs.coordinates[key]?.takeIf { it.isAttached }?.boundsInRoot() ?: return@LaunchedEffect
        val margin = with(density) { VoidDimens.sectionSpacing.toPx() }
        val clearTop = refs.viewport.top + margin
        val clearBottom = refs.viewport.bottom - editBarReservePx - margin
        val delta =
            when {
                // Never past the widget's own top: one taller than the clear space stays where it is.
                bounds.bottom > clearBottom -> minOf(bounds.bottom - clearBottom, bounds.top - clearTop).coerceAtLeast(0f)
                bounds.top < clearTop -> bounds.top - clearTop
                else -> 0f
            }
        // The room under the last widget appears with the next layout: scroll once the range has it.
        if (delta > 0f) {
            withTimeoutOrNull(EDIT_SCROLL_WAIT_MS) { snapshotFlow { scrollState.maxValue }.first { it >= scrollState.value + delta } }
        }
        if (delta != 0f) scrollState.animateScrollBy(delta, motion.defaultSpatialSpec())
    }

    val showOptionsLabel = stringResource(R.string.widget_header_show)
    val statusBarHeight = LocalFixedStatusBarHeight.current
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .onGloballyPositioned { refs.screenOrigin = it.positionInRoot() },
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(top = statusBarHeight)
                    .navigationBarsPadding()
                    .screenBackSwipe(onBack, enabled = LocalContentSwipeToBack.current && !editing),
        ) {
            BoxWithConstraints(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onGloballyPositioned { refs.viewport = it.boundsInRoot() }
                        .nestedScroll(revealConnection),
            ) {
                val visibleRows = ((maxHeight - VoidDimens.sectionSpacing * 2).value / metrics.stepYDp).toInt().coerceAtLeast(1)
                val rows by remember(placements, editing, showGridSheet, visibleRows, dragSession) {
                    derivedStateOf {
                        maxOf(
                            WidgetGrid.rowCount(placements) + if (editing || showGridSheet) 1 else 0,
                            dropCellState.value?.let { it.row + (dragSession?.span?.rows ?: 1) } ?: 0,
                            if (editing || showGridSheet) visibleRows else 0,
                        )
                    }
                }
                val rowsLatest = rememberUpdatedState(rows)

                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState, enabled = dragSession == null),
                ) {
                    WidgetGridCanvas(
                        rowsProvider = { rowsLatest.value },
                        metricsProvider = { metricsLatest.value },
                        showCells = editing || showGridSheet,
                        dropCellProvider = { dropCellState.value },
                        dropSpan = dragSession?.span,
                        onBackgroundTap = {
                            selectedWidgetKey = null
                            // A tap beside the widgets also puts a header that was pulled out away.
                            if (headerEnabled) scope.launch { headerState.hide(settleSpec) }
                        },
                        // The grid starts below the strip that opens the header, so a widget never sits under it.
                        modifier =
                            Modifier
                                .padding(
                                    start = VoidDimens.screenPadding,
                                    end = VoidDimens.screenPadding,
                                    top = VoidDimens.revealPullZoneHeight,
                                    bottom = VoidDimens.sectionSpacing,
                                ).onGloballyPositioned { refs.gridOrigin = it.positionInRoot() },
                    ) {
                        placements.forEach { placement ->
                            val widget = pinnedByKey[placement.key] ?: return@forEach
                            val widgetId = widgetIds[placement.key] ?: return@forEach
                            val committedPlacement = committedPlacements.firstOrNull { it.key == placement.key } ?: placement
                            key(placement.key) {
                                LiveWidgetItem(
                                    widget = widget,
                                    widgetId = widgetId,
                                    placement = placement,
                                    committedSpan = committedPlacement.span,
                                    committedMetrics = committedMetrics,
                                    isScrubbing = isGridScrubbing,
                                    metricsProvider = { metricsLatest.value },
                                    viewBuilt = placement.key in builtKeys.value,
                                    resizeSteps = if (selectedWidgetKey == widget.key) selectedSteps else null,
                                    selected = selectedWidgetKey == widget.key,
                                    dimmed = selectedWidgetKey != null && selectedWidgetKey != widget.key,
                                    lifted = dragSession?.widget?.key == widget.key,
                                    onPositioned = { coordinates -> refs.coordinates[widget.key] = coordinates },
                                    onSelected = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        selectedWidgetKey = widget.key
                                    },
                                    onDeselect = { selectedWidgetKey = null },
                                    onMoveStart = { grab, pointer, snapshot ->
                                        dragState.start(
                                            session =
                                                WidgetDragSession(
                                                    widget = widget,
                                                    span = placement.span,
                                                    isNew = false,
                                                    grab = grab,
                                                    snapshot = snapshot,
                                                ),
                                            initialPointer = pointer,
                                        )
                                    },
                                    onMove = dragState::updatePointer,
                                    onMoveEnd = { endDrag(commit = true) },
                                    onMoveBy = { columns, rowsDelta ->
                                        val others = placements.filterNot { it.key == widget.key }
                                        WidgetGrid.moved(others, placement, columns, rowsDelta, effectiveGridConfig.columns)?.let { cell ->
                                            viewModel.savePlacements(
                                                placements.map { if (it.key == widget.key) it.copy(cell = cell) else it },
                                            )
                                        }
                                    },
                                    onResize = { span -> viewModel.setWidgetSpan(widget, span) },
                                )
                            }
                        }
                    }
                    // Room under the last widget for the edit bar, so any widget can be scrolled clear of it.
                    if (selectedWidgetKey != null || showGridSheet) {
                        Spacer(Modifier.height(with(density) { editBarReservePx.toDp() }))
                    }
                }

                when {
                    isLoading && pinnedWidgets.isEmpty() -> LoadingIndicator(modifier = Modifier.align(Alignment.Center))
                    pinnedWidgets.isEmpty() && dragSession == null ->
                        Column(
                            modifier =
                                Modifier
                                    .align(Alignment.Center)
                                    .padding(VoidDimens.screenPadding),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                stringResource(R.string.widget_empty),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(VoidDimens.compactSpacing))
                            Text(
                                stringResource(R.string.widget_empty_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                }
            }
        }

        // The strip under the status bar that opens the header: drag down on it or tap it. The grid
        // starts below it, so it never competes with a widget for a touch.
        val stripActive by remember { derivedStateOf { !headerState.isFullyShown } }
        if (!headerPinnedOpen && !editing && !showPicker && !showGridSheet && stripActive) {
            RevealPullZone(
                state = headerState,
                description = showOptionsLabel,
                flingVelocityPx = flingVelocityPx,
                settleSpec = settleSpec,
                onToggle = {
                    scope.launch {
                        if (headerState.isHidden) headerState.show(settleSpec) else headerState.hide(settleSpec)
                    }
                },
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = statusBarHeight),
            )
        }
        // The header floats over the grid so that showing it never moves a widget, and it is dragged up
        // to close like a sheet. It is composed while it is hidden (it must be measured), so it is also
        // kept from a screen reader and from keyboard focus then; nobody opens it during the slide-in,
        // so it is composed once the panel has arrived.
        val headerDrag = rememberDraggableState { delta -> headerState.dragBy(delta) }
        if (panelSettled) {
            WidgetsHeader(
                onAddWidget = { showPicker = true },
                onOpenGrid = ::openGridSheet,
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .revealHeader(headerState)
                        .revealHeaderDrag(headerState, headerDrag, flingVelocityPx, settleSpec)
                        .then(
                            if (headerHidden) Modifier.clearAndSetSemantics {}.focusProperties { canFocus = false } else Modifier,
                        ),
            )
        }

        AnimatedVisibility(
            visible = selectedWidget != null && dragSession == null && !showGridSheet,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = VoidDimens.rowSpacing)
                    .onSizeChanged { editBarHeightPx = it.height },
            enter =
                slideInVertically(motion.defaultSpatialSpec<IntOffset>().stoppingAtOnePixel()) { it } +
                    fadeIn(motion.defaultEffectsSpec()),
            exit =
                slideOutVertically(motion.fastSpatialSpec<IntOffset>().stoppingAtOnePixel()) { it } +
                    fadeOut(motion.fastEffectsSpec()),
        ) {
            val barTarget = barWidget[0]
            if (barTarget != null) {
                val widgetId = widgetIds[barTarget.key]
                val barSpan =
                    placements.firstOrNull { it.key == barTarget.key }?.span
                        ?: WidgetLayoutHelper.WidgetSpan(1, 1)
                WidgetEditBar(
                    title = stringResource(R.string.widget_edit_title, barTarget.label),
                    span = barSpan,
                    resizesHorizontally = barTarget.provider.resizeMode and AppWidgetProviderInfo.RESIZE_HORIZONTAL != 0,
                    resizesVertically = barTarget.provider.resizeMode and AppWidgetProviderInfo.RESIZE_VERTICAL != 0,
                    steps = selectedSteps ?: WidgetGrid.ResizeSteps(null, null, null, null),
                    hasSettings = barTarget.provider.configure != null && widgetId != null,
                    onResize = { span -> viewModel.setWidgetSpan(barTarget, span) },
                    onOpenGrid = ::openGridSheet,
                    onSettings = {
                        val configure = barTarget.provider.configure
                        if (configure != null && widgetId != null) {
                            activityLauncher.launch(
                                Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
                                    .setComponent(configure)
                                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId),
                            )
                        }
                    },
                    onRemove = { widgetToRemove = barTarget },
                    onDone = { selectedWidgetKey = null },
                )
            }
        }

        WidgetGridCustomizeSheet(
            visible = showGridSheet,
            config = effectiveGridConfig,
            maxColumns =
                WidgetLayoutHelper.maxColumnsForWidth(
                    screenWidthDp = screenWidthDp,
                    sidePaddingDp = VoidDimens.screenPadding.value,
                    spacingDp = effectiveGridConfig.spacingDp,
                ),
            resolvedCellWidthDp = metrics.cellWidthDp,
            onDraftChange = { next, scrubbing ->
                isGridScrubbing = scrubbing
                draftGridConfig = next
            },
            onCommit = { next ->
                isGridScrubbing = false
                draftGridConfig = next
                viewModel.commitGridConfig(
                    nextConfig = next,
                    baselinePlacements = baselinePlacements,
                    baselineColumns = baselineColumns,
                    screenWidthDp = screenWidthDp,
                )
            },
            onReset = {
                val resetConfig = WidgetLayoutHelper.GridConfig()
                isGridScrubbing = false
                draftGridConfig = resetConfig
                viewModel.commitGridConfig(
                    nextConfig = resetConfig,
                    baselinePlacements = baselinePlacements,
                    baselineColumns = baselineColumns,
                    screenWidthDp = screenWidthDp,
                )
            },
            onDismiss = ::commitAndCloseGridSheet,
        )

        WidgetPickerPanel(
            visible = showPicker,
            dragging = dragSession?.isNew == true,
            isLoading = isLoadingProviders,
            allWidgets = immutableAllWidgets,
            pinnedKeys = pinnedKeys,
            loadPreview = viewModel::previewBitmapFor,
            cachedPreview = viewModel::cachedPreviewBitmap,
            ghostSizeFor = { widget ->
                val span =
                    viewModel.defaultSpan(
                        widget = widget,
                        cellDp = metrics.cellWidthDp,
                        cellHeightDp = metrics.cellHeightDp,
                        gridColumns = metrics.columns,
                    )
                with(density) {
                    Size(
                        WidgetGrid.extentDp(span.columns, metrics.cellWidthDp, metrics.spacingDp).dp.toPx(),
                        WidgetGrid.extentDp(span.rows, metrics.cellHeightDp, metrics.spacingDp).dp.toPx(),
                    )
                }
            },
            onDismiss = { showPicker = false },
            onAdd = { widget ->
                showPicker = false
                pin(widget, null)
            },
            onDragStart = { widget, pointer, ghost ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                selectedWidgetKey = null
                dragState.start(
                    session =
                        WidgetDragSession(
                            widget = widget,
                            span =
                                viewModel.defaultSpan(
                                    widget = widget,
                                    cellDp = metrics.cellWidthDp,
                                    cellHeightDp = metrics.cellHeightDp,
                                    gridColumns = metrics.columns,
                                ),
                            isNew = true,
                            grab = Offset(ghost.width / 2f, ghost.height / 2f),
                        ),
                    initialPointer = pointer,
                )
            },
            onDrag = dragState::updatePointer,
            onDragEnd = { endDrag(commit = true) },
            onDragCancel = { endDrag(commit = false) },
        )

        dragSession?.let { current ->
            WidgetDragGhost(
                widget = current.widget,
                snapshot = current.snapshot,
                preview = viewModel.cachedPreviewBitmap(current.widget),
                offsetProvider = {
                    val topLeft = dragState.pointerInRoot - current.grab - refs.screenOrigin
                    IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt())
                },
                widthDp = WidgetGrid.extentDp(current.span.columns, metrics.cellWidthDp, metrics.spacingDp),
                heightDp = WidgetGrid.extentDp(current.span.rows, metrics.cellHeightDp, metrics.spacingDp),
            )
        }
    }

    widgetToRemove?.let { widget ->
        AlertDialog(
            onDismissRequest = { widgetToRemove = null },
            title = {
                Text(
                    stringResource(R.string.widget_remove_title),
                    style = MaterialTheme.typography.titleLargeEmphasized,
                )
            },
            text = {
                Text(
                    stringResource(R.string.widget_remove_message, widget.label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.unpinWidget(widget)
                        selectedWidgetKey = null
                        widgetToRemove = null
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(R.string.remove), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { widgetToRemove = null },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

/**
 * The grid area: rows of [GridMetrics.cellWidthDp] × [GridMetrics.cellHeightDp] cells. While editing
 * ([showCells]) a subtle monochrome micro-dot matrix marks cell intersections, and the cell a held
 * widget would land on ([dropCellProvider], [dropSpan]) is highlighted in the draw phase.
 * Reading [metricsProvider] and [rowsProvider] inside [Modifier.layout] and [Modifier.drawWithCache]
 * lets live grid slider scrubs skip the Composition phase entirely.
 */
@Composable
private fun WidgetGridCanvas(
    rowsProvider: () -> Int,
    metricsProvider: () -> GridMetrics,
    showCells: Boolean,
    dropCellProvider: () -> WidgetGrid.Cell?,
    dropSpan: WidgetLayoutHelper.WidgetSpan?,
    onBackgroundTap: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val dotColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = VoidAlpha.gridGuideDot)
    val dropColor = MaterialTheme.colorScheme.primary
    val onBackgroundTapLatest = rememberUpdatedState(onBackgroundTap)
    val showCellsLatest = rememberUpdatedState(showCells)
    val dropSpanLatest = rememberUpdatedState(dropSpan)
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .layout { measurable, constraints ->
                    val rows = rowsProvider()
                    val m = metricsProvider()
                    val heightDp = if (rows > 0) WidgetGrid.extentDp(rows, m.cellHeightDp, m.spacingDp) else 0
                    val heightPx = heightDp.dp.roundToPx().coerceAtLeast(0)
                    val placeable = measurable.measure(constraints.copy(minHeight = heightPx, maxHeight = heightPx))
                    layout(placeable.width, heightPx) {
                        placeable.placeRelative(0, 0)
                    }
                }.pointerInput(Unit) { detectTapGestures { onBackgroundTapLatest.value() } }
                .drawWithCache {
                    val radius = CornerRadius(VoidDimens.sectionSpacing.toPx())
                    val dotRadius = VoidDimens.gridGuideDotRadius.toPx()
                    val dropFill = dropColor.copy(alpha = VoidAlpha.dropCellFill)
                    val dropStroke = Stroke(VoidDimens.widgetOutlineWidth.toPx())
                    onDrawBehind {
                        val m = metricsProvider()
                        val rows = rowsProvider()
                        val stepX = m.stepXDp.dp.toPx()
                        val stepY = m.stepYDp.dp.toPx()
                        val spacingPx = m.spacingDp.dp.toPx()
                        if (showCellsLatest.value && rows > 0) {
                            val halfGap = spacingPx / 2f
                            for (row in 0..rows) {
                                val y =
                                    when (row) {
                                        0 -> dotRadius
                                        rows -> (size.height - dotRadius).coerceAtLeast(dotRadius)
                                        else -> (row * stepY - halfGap).coerceIn(dotRadius, size.height - dotRadius)
                                    }
                                for (column in 0..m.columns) {
                                    val x =
                                        when (column) {
                                            0 -> dotRadius
                                            m.columns -> (size.width - dotRadius).coerceAtLeast(dotRadius)
                                            else -> (column * stepX - halfGap).coerceIn(dotRadius, size.width - dotRadius)
                                        }
                                    drawCircle(
                                        color = dotColor,
                                        radius = dotRadius,
                                        center = Offset(x, y),
                                    )
                                }
                            }
                        }
                        val dropCell = dropCellProvider()
                        val activeDropSpan = dropSpanLatest.value
                        if (dropCell != null && activeDropSpan != null) {
                            val width = WidgetGrid.extentDp(activeDropSpan.columns, m.cellWidthDp, m.spacingDp).dp.toPx()
                            val height = WidgetGrid.extentDp(activeDropSpan.rows, m.cellHeightDp, m.spacingDp).dp.toPx()
                            val topLeft = Offset(dropCell.column * stepX, dropCell.row * stepY)
                            drawRoundRect(
                                color = dropFill,
                                topLeft = topLeft,
                                size = Size(width, height),
                                cornerRadius = radius,
                            )
                            drawRoundRect(
                                color = dropColor,
                                topLeft = topLeft,
                                size = Size(width, height),
                                cornerRadius = radius,
                                style = dropStroke,
                            )
                        }
                    }
                },
    ) {
        content()
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LiveWidgetItem(
    widget: WidgetInfo,
    widgetId: Int,
    placement: WidgetGrid.Placement,
    committedSpan: WidgetLayoutHelper.WidgetSpan,
    committedMetrics: GridMetrics,
    isScrubbing: Boolean,
    metricsProvider: () -> GridMetrics,
    viewBuilt: Boolean,
    resizeSteps: WidgetGrid.ResizeSteps?,
    selected: Boolean,
    dimmed: Boolean,
    lifted: Boolean,
    onPositioned: (LayoutCoordinates) -> Unit,
    onSelected: () -> Unit,
    onDeselect: () -> Unit,
    onMoveStart: (grab: Offset, pointerInRoot: Offset, snapshot: ImageBitmap?) -> Unit,
    onMove: (pointerInRoot: Offset) -> Unit,
    onMoveEnd: () -> Unit,
    onMoveBy: (columns: Int, rows: Int) -> Unit,
    onResize: (WidgetLayoutHelper.WidgetSpan) -> Unit,
) {
    val span = placement.span
    val committedWidthDp = WidgetGrid.extentDp(committedSpan.columns, committedMetrics.cellWidthDp, committedMetrics.spacingDp)
    val committedHeightDp = WidgetGrid.extentDp(committedSpan.rows, committedMetrics.cellHeightDp, committedMetrics.spacingDp)
    val density = LocalDensity.current
    val motion = MaterialTheme.motionScheme
    val shape = MaterialTheme.shapes.largeIncreased
    val outlineColor = MaterialTheme.colorScheme.primary
    val selectedLatest = rememberUpdatedState(selected)
    val onPositionedLatest = rememberUpdatedState(onPositioned)
    val onSelectedLatest = rememberUpdatedState(onSelected)
    val onDeselectLatest = rememberUpdatedState(onDeselect)
    val onMoveStartLatest = rememberUpdatedState(onMoveStart)
    val onMoveLatest = rememberUpdatedState(onMove)
    val onMoveEndLatest = rememberUpdatedState(onMoveEnd)
    val onMoveByLatest = rememberUpdatedState(onMoveBy)
    val onResizeLatest = rememberUpdatedState(onResize)
    // The item stays in place while held (a snapshot follows the finger), so its coordinates stay valid.
    val coordinates = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val hostView = remember { arrayOfNulls<View>(1) }
    val glideOffset = remember { Animatable(IntOffset.Zero, IntOffset.VectorConverter) }
    var previousCell by remember { mutableStateOf(placement.cell) }
    val glideSpec = motion.defaultSpatialSpec<IntOffset>().stoppingAtOnePixel()
    LaunchedEffect(placement.cell) {
        if (previousCell != placement.cell) {
            val m = metricsProvider()
            val dx = with(density) { ((previousCell.column - placement.cell.column) * m.stepXDp).dp.roundToPx() }
            val dy = with(density) { ((previousCell.row - placement.cell.row) * m.stepYDp).dp.roundToPx() }
            previousCell = placement.cell
            glideOffset.snapTo(IntOffset(dx, dy) + glideOffset.value)
            glideOffset.animateTo(IntOffset.Zero, glideSpec)
        }
    }
    // Picking a widget lifts it a little and quiets the others, so the one being customized is obvious.
    val lift by animateFloatAsState(if (selected) SELECTED_SCALE else 1f, motion.defaultSpatialSpec(), label = "widget_lift")
    val quiet by animateFloatAsState(if (dimmed) VoidAlpha.widgetSelectedDim else 1f, motion.defaultEffectsSpec(), label = "widget_quiet")
    val outline by animateFloatAsState(if (selected) 1f else 0f, motion.defaultEffectsSpec(), label = "widget_outline")
    // A kept or pre-built view shows at once, fully drawn. A view built now fades in quickly over a tile
    // of its size, so nothing jumps while the provider draws it.
    val viewAlpha = remember { Animatable(if (viewBuilt) 1f else 0f) }
    val viewFade = motion.fastEffectsSpec<Float>()
    LaunchedEffect(viewBuilt) {
        if (viewBuilt) viewAlpha.animateTo(1f, viewFade)
    }

    val customizeLabel = stringResource(R.string.widget_action_customize)
    val widerLabel = stringResource(R.string.widget_action_wider)
    val narrowerLabel = stringResource(R.string.widget_action_narrower)
    val tallerLabel = stringResource(R.string.widget_action_taller)
    val shorterLabel = stringResource(R.string.widget_action_shorter)
    val leftLabel = stringResource(R.string.widget_action_move_left)
    val rightLabel = stringResource(R.string.widget_action_move_right)
    val upLabel = stringResource(R.string.widget_action_move_up)
    val downLabel = stringResource(R.string.widget_action_move_down)

    Box(
        modifier =
            Modifier
                .offset {
                    val m = metricsProvider()
                    IntOffset(
                        (placement.cell.column * m.stepXDp).dp.roundToPx(),
                        (placement.cell.row * m.stepYDp).dp.roundToPx(),
                    ) + glideOffset.value
                }.layout { measurable, _ ->
                    val m = metricsProvider()
                    val widthPx =
                        WidgetGrid
                            .extentDp(span.columns, m.cellWidthDp, m.spacingDp)
                            .dp
                            .roundToPx()
                            .coerceAtLeast(1)
                    val heightPx =
                        WidgetGrid
                            .extentDp(span.rows, m.cellHeightDp, m.spacingDp)
                            .dp
                            .roundToPx()
                            .coerceAtLeast(1)
                    val placeable = measurable.measure(Constraints.fixed(widthPx, heightPx))
                    layout(widthPx, heightPx) {
                        placeable.placeRelative(0, 0)
                    }
                }.zIndex(if (selected) 1f else 0f)
                .graphicsLayer {
                    alpha = (if (lifted) VoidAlpha.widgetLifted else 1f) * quiet
                    scaleX = lift
                    scaleY = lift
                }.onGloballyPositioned {
                    coordinates[0] = it
                    onPositionedLatest.value(it)
                }.drawWithContent {
                    drawContent()
                    if (outline > 0f) {
                        drawOutline(
                            outline = shape.createOutline(size, layoutDirection, this),
                            color = outlineColor.copy(alpha = outline),
                            style = Stroke(width = VoidDimens.widgetOutlineWidth.toPx()),
                        )
                    }
                }
                // A screen reader has no long press and no drag: the same customizing is offered as actions.
                .semantics {
                    val actions = mutableListOf<CustomAccessibilityAction>()
                    if (!selected) {
                        actions +=
                            CustomAccessibilityAction(customizeLabel) {
                                onSelectedLatest.value()
                                true
                            }
                    } else {
                        // The same steps as the edit bar's buttons: only the sizes that fit.
                        resizeSteps?.wider?.let { span ->
                            actions +=
                                CustomAccessibilityAction(widerLabel) {
                                    onResizeLatest.value(span)
                                    true
                                }
                        }
                        resizeSteps?.narrower?.let { span ->
                            actions +=
                                CustomAccessibilityAction(narrowerLabel) {
                                    onResizeLatest.value(span)
                                    true
                                }
                        }
                        resizeSteps?.taller?.let { span ->
                            actions +=
                                CustomAccessibilityAction(tallerLabel) {
                                    onResizeLatest.value(span)
                                    true
                                }
                        }
                        resizeSteps?.shorter?.let { span ->
                            actions +=
                                CustomAccessibilityAction(shorterLabel) {
                                    onResizeLatest.value(span)
                                    true
                                }
                        }
                        actions +=
                            CustomAccessibilityAction(leftLabel) {
                                onMoveByLatest.value(-1, 0)
                                true
                            }
                        actions +=
                            CustomAccessibilityAction(rightLabel) {
                                onMoveByLatest.value(1, 0)
                                true
                            }
                        actions +=
                            CustomAccessibilityAction(upLabel) {
                                onMoveByLatest.value(0, -1)
                                true
                            }
                        actions +=
                            CustomAccessibilityAction(downLabel) {
                                onMoveByLatest.value(0, 1)
                                true
                            }
                    }
                    customActions = actions
                }.pointerInput(widget.key) {
                    awaitEachGesture {
                        val down = awaitFirstDown(pass = PointerEventPass.Initial, requireUnconsumed = false)
                        val wasSelected = selectedLatest.value
                        if (!wasSelected) {
                            // Only a still finger held for the long-press time lifts the widget: a tap belongs to the
                            // widget, and a finger that moves first is scrolling the grid or the widget itself.
                            val released =
                                withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                    var gaveUp = false
                                    while (!gaveUp) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                        gaveUp = change == null ||
                                            !change.pressed ||
                                            (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                                    }
                                    true
                                }
                            if (released != null) return@awaitEachGesture
                            onSelectedLatest.value()
                        }
                        currentEvent.changes.forEach { it.consume() }
                        val toRoot: (Offset) -> Offset = { local -> coordinates[0]?.localToRoot(local) ?: local }
                        var moving = false
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            event.changes.forEach { it.consume() }
                            if (!change.pressed) break
                            if (!moving && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                                moving = true
                                val snapshot = runCatching { hostView[0]?.drawToBitmap()?.asImageBitmap() }.getOrNull()
                                onMoveStartLatest.value(down.position, toRoot(change.position), snapshot)
                            }
                            if (moving) onMoveLatest.value(toRoot(change.position))
                        }
                        when {
                            moving -> onMoveEndLatest.value()
                            wasSelected -> onDeselectLatest.value()
                        }
                    }
                },
    ) {
        if (viewAlpha.value < 1f) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = 1f - viewAlpha.value }
                        .clip(shape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            )
        }
        if (viewBuilt) {
            AndroidView(
                factory = { ctx ->
                    try {
                        // The view kept from an earlier visit (or built ahead of time) comes back as it was.
                        WidgetHostHolder.obtainView(ctx, widgetId, widget.provider).also { view ->
                            WidgetHostHolder.applySize(view, widgetId, committedWidthDp, committedHeightDp)
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "widget_view_failed reason=${e.javaClass.simpleName}")
                        android.widget.FrameLayout(ctx)
                    }.also { hostView[0] = it }
                },
                modifier =
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = viewAlpha.value }
                        .clip(shape),
                // Compose leaves a released view inside its old holder; take it out so the next visit can
                // put the kept view back (WidgetHostHolder only reuses a view without a parent).
                onRelease = { view -> (view.parent as? ViewGroup)?.removeView(view) },
                update = { view ->
                    // Options go out only when not scrubbing and size actually changed (avoids Binder IPC floods).
                    if (isScrubbing) return@AndroidView
                    val host = view as? AppWidgetHostView ?: return@AndroidView
                    WidgetHostHolder.applySize(host, widgetId, committedWidthDp, committedHeightDp)
                },
            )
        }
        if (dimmed) {
            // While another widget is being customized a tap picks this one; it must not open the app behind it.
            // Drags still pass through, so the grid scrolls over it.
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .pointerInput(widget.key) { detectTapGestures { onSelectedLatest.value() } },
            )
        }
    }
}

/**
 * The keys of [keys] whose widget view may be on screen. A view that is ready ([isReady]: kept from
 * an earlier visit or built ahead of time) is there from the first frame. The others are built one
 * per frame once [enabled], in order: building a view asks the provider for its content on the main
 * thread, so building them all in one frame would stall it by the sum. It is state so that only the
 * items read it: each release recomposes the grid, not the whole screen.
 */
@Composable
private fun rememberStagedKeys(
    keys: List<String>,
    enabled: Boolean,
    isReady: (String) -> Boolean,
): State<Set<String>> {
    val released = remember { mutableStateOf(keys.filter(isReady).toSet()) }
    LaunchedEffect(enabled, keys) {
        val ready = keys.filter { it !in released.value && isReady(it) }
        if (ready.isNotEmpty()) released.value = released.value + ready
        if (!enabled) return@LaunchedEffect
        for (key in keys) {
            if (key in released.value) continue
            released.value = released.value + key
            withFrameNanos { }
        }
    }
    return released
}

/**
 * What follows the finger while a widget is held: a snapshot of the widget itself when it is a pinned
 * one, else its preview, at the size it will take on the grid. Positioned via [offsetProvider] in the
 * layout phase so pointer movement does not recompose the ghost or screen.
 */
@Composable
private fun WidgetDragGhost(
    widget: WidgetInfo,
    snapshot: ImageBitmap?,
    preview: ImageBitmap?,
    offsetProvider: () -> IntOffset,
    widthDp: Int,
    heightDp: Int,
) {
    Surface(
        shape = MaterialTheme.shapes.largeIncreased,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        border = BorderStroke(VoidDimens.widgetOutlineWidth, MaterialTheme.colorScheme.primary),
        shadowElevation = VoidDimens.rowSpacing,
        modifier =
            Modifier
                .offset { offsetProvider() }
                .size(widthDp.dp, heightDp.dp)
                .graphicsLayer {
                    alpha = VoidAlpha.ghost
                    scaleX = GHOST_SCALE
                    scaleY = GHOST_SCALE
                }.zIndex(10f),
    ) {
        if (snapshot != null) {
            Image(
                bitmap = snapshot,
                contentDescription = widget.label,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Column(modifier = Modifier.padding(VoidDimens.rowSpacing)) {
                WidgetPreviewThumb(
                    bitmap = preview,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                )
                Text(
                    text = widget.label,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = VoidDimens.compactSpacing),
                )
            }
        }
    }
}

/**
 * The widget picker, drawn in this window (not a dialog window) so a card held here can be dragged
 * onto the grid: while one is held ([dragging]) the panel turns invisible but stays composed, so the
 * gesture keeps reaching the card. A tap adds the widget to the first free cell.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WidgetPickerPanel(
    visible: Boolean,
    dragging: Boolean,
    isLoading: Boolean,
    allWidgets: ImmutableList<WidgetInfo>,
    pinnedKeys: ImmutableSet<String>,
    loadPreview: suspend (WidgetInfo) -> ImageBitmap?,
    cachedPreview: (WidgetInfo) -> ImageBitmap?,
    ghostSizeFor: (WidgetInfo) -> Size,
    onDismiss: () -> Unit,
    onAdd: (WidgetInfo) -> Unit,
    onDragStart: (WidgetInfo, Offset, Size) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
) {
    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = visible && !dragging,
        onBackCompleted = onDismiss,
    )
    var query by remember { mutableStateOf("") }
    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible && !dragging,
            enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
            exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 1f - VoidAlpha.coveredByPanel))
                        .pointerInput(Unit) { detectTapGestures { onDismiss() } },
            )
        }
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter =
                slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>().stoppingAtOnePixel()) { it } +
                    fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
            exit =
                slideOutVertically(MaterialTheme.motionScheme.fastSpatialSpec<IntOffset>().stoppingAtOnePixel()) { it } +
                    fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
        ) {
            WidgetPickerPanelContent(
                dragging = dragging,
                isLoading = isLoading,
                query = query,
                onQueryChange = { query = it },
                allWidgets = allWidgets,
                pinnedKeys = pinnedKeys,
                loadPreview = loadPreview,
                cachedPreview = cachedPreview,
                ghostSizeFor = ghostSizeFor,
                onAdd = onAdd,
                onDragStart = onDragStart,
                onDrag = onDrag,
                onDragEnd = onDragEnd,
                onDragCancel = onDragCancel,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun WidgetPickerPanelContent(
    dragging: Boolean,
    isLoading: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    allWidgets: ImmutableList<WidgetInfo>,
    pinnedKeys: ImmutableSet<String>,
    loadPreview: suspend (WidgetInfo) -> ImageBitmap?,
    cachedPreview: (WidgetInfo) -> ImageBitmap?,
    ghostSizeFor: (WidgetInfo) -> Size,
    onAdd: (WidgetInfo) -> Unit,
    onDragStart: (WidgetInfo, Offset, Size) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val groupedWidgets =
        remember(allWidgets, query) {
            val needle = query.trim()
            allWidgets
                .filter { widget ->
                    needle.isEmpty() ||
                        widget.label.contains(needle, ignoreCase = true) ||
                        widget.appName.contains(needle, ignoreCase = true)
                }.groupBy { it.appName }
                .toSortedMap(String.CASE_INSENSITIVE_ORDER)
                .mapValues { (_, list) -> list.toImmutableList() }
        }
    Surface(
        shape = MaterialTheme.shapes.extraLargeIncreased.copy(bottomStart = ZeroCornerSize, bottomEnd = ZeroCornerSize),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier =
            modifier
                .fillMaxWidth()
                .fillMaxHeight(PICKER_SHEET_MAX_HEIGHT_FRACTION)
                .graphicsLayer { alpha = if (dragging) 0f else 1f },
    ) {
        Column(modifier = Modifier.navigationBarsPadding().imePadding()) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                BottomSheetDefaults.DragHandle()
            }
            Text(
                stringResource(R.string.widget_picker_title),
                style = MaterialTheme.typography.titleLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                modifier =
                    Modifier
                        .padding(start = VoidDimens.screenPadding, end = VoidDimens.screenPadding, top = VoidDimens.rowSpacing)
                        .semantics { heading() },
            )
            Text(
                stringResource(R.string.widget_picker_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = VoidDimens.screenPadding),
            )
            VoidSearchField(
                query = query,
                onQueryChange = onQueryChange,
                hint = stringResource(R.string.widget_search_hint),
                modifier = Modifier.padding(horizontal = VoidDimens.screenPadding, vertical = VoidDimens.rowSpacing),
                clearDescription = stringResource(R.string.font_search_clear),
            )
            if (isLoading && allWidgets.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    ContainedLoadingIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = VoidDimens.sectionSpacing),
                ) {
                    groupedWidgets.forEach { (appName, widgets) ->
                        item(
                            key = "group_$appName",
                            contentType = "widget_app_group",
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = VoidDimens.rowSpacing)) {
                                Text(
                                    text = appName,
                                    style = MaterialTheme.typography.labelLargeEmphasized,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier =
                                        Modifier
                                            .padding(start = VoidDimens.screenPadding, bottom = VoidDimens.rowSpacing)
                                            .semantics { heading() },
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(VoidDimens.widgetPickerRowGap),
                                    contentPadding = PaddingValues(horizontal = VoidDimens.screenPadding),
                                ) {
                                    items(
                                        items = widgets,
                                        key = { it.key },
                                        contentType = { "widget_picker_card" },
                                    ) { widget ->
                                        WidgetPickerCard(
                                            widget = widget,
                                            pinned = widget.key in pinnedKeys,
                                            loadPreview = loadPreview,
                                            cachedPreview = cachedPreview,
                                            ghostSize = { ghostSizeFor(widget) },
                                            onAdd = { onAdd(widget) },
                                            onDragStart = { pointer, ghost -> onDragStart(widget, pointer, ghost) },
                                            onDrag = onDrag,
                                            onDragEnd = onDragEnd,
                                            onDragCancel = onDragCancel,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetPickerCard(
    widget: WidgetInfo,
    pinned: Boolean,
    loadPreview: suspend (WidgetInfo) -> ImageBitmap?,
    cachedPreview: (WidgetInfo) -> ImageBitmap?,
    ghostSize: () -> Size,
    onAdd: () -> Unit,
    onDragStart: (Offset, Size) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
) {
    val cardWidth =
        WidgetLayoutHelper.previewCardWidthDp(
            minWidthDp = widget.provider.minWidth,
            minHeightDp = widget.provider.minHeight,
            previewHeightDp = VoidDimens.widgetPreviewCardHeight.value.toInt(),
        )
    val preview by produceState(cachedPreview(widget), widget.key) { value = loadPreview(widget) }
    // The card stays where it is during the drag (the panel only turns invisible), so these stay valid.
    val coordinates = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val onDragStartLatest = rememberUpdatedState(onDragStart)
    val onDragLatest = rememberUpdatedState(onDrag)
    val onDragEndLatest = rememberUpdatedState(onDragEnd)
    val onDragCancelLatest = rememberUpdatedState(onDragCancel)
    val toRoot: (Offset) -> Offset = { local -> coordinates[0]?.localToRoot(local) ?: local }
    Column(
        modifier =
            Modifier
                .width(cardWidth.dp)
                .onGloballyPositioned { coordinates[0] = it }
                .clip(MaterialTheme.shapes.large)
                .clickable(enabled = !pinned, onClick = onAdd)
                .then(
                    if (pinned) {
                        Modifier
                    } else {
                        Modifier.pointerInput(widget.key) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { start -> onDragStartLatest.value(toRoot(start), ghostSize()) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    onDragLatest.value(toRoot(change.position))
                                },
                                onDragEnd = { onDragEndLatest.value() },
                                onDragCancel = { onDragCancelLatest.value() },
                            )
                        }
                    },
                ).padding(VoidDimens.compactSpacing),
    ) {
        Box {
            WidgetPreviewThumb(
                bitmap = preview,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(VoidDimens.widgetPreviewCardHeight),
            )
            if (pinned) {
                Icon(
                    Icons.Outlined.Check,
                    contentDescription = stringResource(R.string.widget_already_added),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(VoidDimens.compactSpacing)
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                            .padding(VoidDimens.compactSpacing / 2)
                            .size(FilterChipDefaults.IconSize),
                )
            }
        }
        Text(
            text = widget.label,
            style = MaterialTheme.typography.labelMedium,
            color = if (pinned) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = VoidDimens.widgetPickerLabelTop),
        )
    }
}

@Composable
private fun WidgetPreviewThumb(
    bitmap: ImageBitmap?,
    modifier: Modifier = Modifier,
) {
    val thumbModifier =
        modifier
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    if (bitmap == null) {
        Box(thumbModifier)
        return
    }
    Image(
        bitmap = bitmap,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = thumbModifier,
    )
}

@Preview(showBackground = true)
@Composable
private fun WidgetPickerPanelPreview() {
    VoidAppTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            WidgetPickerPanelContent(
                dragging = false,
                isLoading = true,
                query = "",
                onQueryChange = {},
                allWidgets = persistentListOf(),
                pinnedKeys = persistentSetOf(),
                loadPreview = { null },
                cachedPreview = { null },
                ghostSizeFor = { Size.Zero },
                onAdd = {},
                onDragStart = { _, _, _ -> },
                onDrag = {},
                onDragEnd = {},
                onDragCancel = {},
            )
        }
    }
}

/**
 * Low-obstruction live Widget Grid customization sheet: sits cleanly over the bottom edge with a
 * subtle scrim so 60%+ of the real widgets remain unobscured while adjusting columns, row height,
 * and cell spacing in real time.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WidgetGridCustomizeSheet(
    visible: Boolean,
    config: WidgetLayoutHelper.GridConfig,
    maxColumns: Int,
    resolvedCellWidthDp: Int,
    onDraftChange: (WidgetLayoutHelper.GridConfig, scrubbing: Boolean) -> Unit,
    onCommit: (WidgetLayoutHelper.GridConfig) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = visible,
        onBackCompleted = onDismiss,
    )
    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
            exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(VoidBlack.copy(alpha = VoidAlpha.liveSheetScrim))
                        .pointerInput(Unit) { detectTapGestures { onDismiss() } },
            )
        }
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter =
                slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>().stoppingAtOnePixel()) { it } +
                    fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
            exit =
                slideOutVertically(MaterialTheme.motionScheme.fastSpatialSpec<IntOffset>().stoppingAtOnePixel()) { it } +
                    fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
        ) {
            WidgetGridCustomizeSheetContent(
                config = config,
                maxColumns = maxColumns,
                resolvedCellWidthDp = resolvedCellWidthDp,
                onDraftChange = onDraftChange,
                onCommit = onCommit,
                onReset = onReset,
                onDismiss = onDismiss,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun WidgetGridCustomizeSheetContent(
    config: WidgetLayoutHelper.GridConfig,
    maxColumns: Int,
    resolvedCellWidthDp: Int,
    onDraftChange: (WidgetLayoutHelper.GridConfig, scrubbing: Boolean) -> Unit,
    onCommit: (WidgetLayoutHelper.GridConfig) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val columnOptions = (WidgetLayoutHelper.MIN_GRID_COLUMNS..maxColumns.coerceAtLeast(WidgetLayoutHelper.MIN_GRID_COLUMNS)).toList()
    val effectiveRowHeight = config.resolvedRowHeightDp(resolvedCellWidthDp)
    val rowHeightLabel =
        if (config.rowHeightDp <= 0) {
            stringResource(R.string.widget_grid_row_height_auto, resolvedCellWidthDp)
        } else {
            stringResource(R.string.widget_grid_row_height_dp, effectiveRowHeight)
        }
    val spacingLabel = stringResource(R.string.widget_grid_spacing_dp, config.spacingDp)

    Surface(
        shape = MaterialTheme.shapes.extraLargeIncreased.copy(bottomStart = ZeroCornerSize, bottomEnd = ZeroCornerSize),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(VoidDimens.hairlineBorderWidth, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier =
                Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = VoidDimens.screenPadding)
                    .padding(bottom = VoidDimens.sectionSpacing),
            verticalArrangement = Arrangement.spacedBy(VoidDimens.rowSpacing),
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                BottomSheetDefaults.DragHandle()
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(VoidDimens.rowSpacing),
            ) {
                Text(
                    text = stringResource(R.string.widget_grid_title),
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                TextButton(
                    onClick = onReset,
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(R.string.widget_grid_reset))
                }
                FilledTonalButton(
                    onClick = onDismiss,
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(R.string.done))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(VoidDimens.compactSpacing)) {
                Text(
                    text = stringResource(R.string.widget_grid_columns),
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                ) {
                    columnOptions.forEachIndexed { index, colCount ->
                        ToggleButton(
                            checked = config.columns == colCount,
                            onCheckedChange = { onCommit(config.copy(columns = colCount)) },
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .semantics { role = Role.RadioButton },
                            shapes =
                                when {
                                    columnOptions.size == 1 -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                    index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    index == columnOptions.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                },
                        ) {
                            Text(
                                text = "$colCount",
                                style = MaterialTheme.typography.labelLarge.withTabularFigures(),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.widget_grid_row_height),
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    if (config.rowHeightDp > 0) {
                        TextButton(
                            onClick = { onCommit(config.copy(rowHeightDp = 0)) },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(stringResource(R.string.widget_grid_square))
                        }
                    }
                    Text(
                        text = rowHeightLabel,
                        style = MaterialTheme.typography.labelLarge.withTabularFigures(),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                val rowRange =
                    WidgetLayoutHelper.MIN_ROW_HEIGHT_DP.toFloat()..WidgetLayoutHelper.MAX_ROW_HEIGHT_DP.toFloat()
                val rowSliderState =
                    remember(rowRange) {
                        SliderState(value = effectiveRowHeight.toFloat(), trackRange = rowRange)
                    }
                LaunchedEffect(effectiveRowHeight) {
                    if (rowSliderState.value.roundToInt() != effectiveRowHeight) {
                        rowSliderState.value = effectiveRowHeight.toFloat()
                    }
                }
                Slider(
                    state = rowSliderState,
                    onValueChange = { raw ->
                        rowSliderState.value = raw
                        onDraftChange(config.copy(rowHeightDp = raw.roundToInt()), true)
                    },
                    onValueChangeFinished = {
                        onCommit(config)
                    },
                    modifier = Modifier.semantics { stateDescription = rowHeightLabel },
                )
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.widget_grid_spacing),
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = spacingLabel,
                        style = MaterialTheme.typography.labelLarge.withTabularFigures(),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                val spacingRange =
                    WidgetLayoutHelper.MIN_GRID_SPACING_DP.toFloat()..WidgetLayoutHelper.MAX_GRID_SPACING_DP.toFloat()
                val spacingSliderState =
                    remember(spacingRange) {
                        SliderState(value = config.spacingDp.toFloat(), trackRange = spacingRange)
                    }
                LaunchedEffect(config.spacingDp) {
                    if (spacingSliderState.value.roundToInt() != config.spacingDp) {
                        spacingSliderState.value = config.spacingDp.toFloat()
                    }
                }
                Slider(
                    state = spacingSliderState,
                    onValueChange = { raw ->
                        spacingSliderState.value = raw
                        onDraftChange(config.copy(spacingDp = raw.roundToInt()), true)
                    },
                    onValueChangeFinished = {
                        onCommit(config)
                    },
                    modifier = Modifier.semantics { stateDescription = spacingLabel },
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun WidgetGridCustomizeSheetPreview() {
    VoidAppTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            WidgetGridCustomizeSheetContent(
                config = WidgetLayoutHelper.GridConfig(columns = 6, rowHeightDp = 56, spacingDp = 6),
                maxColumns = 8,
                resolvedCellWidthDp = 54,
                onDraftChange = { _, _ -> },
                onCommit = {},
                onReset = {},
                onDismiss = {},
            )
        }
    }
}
