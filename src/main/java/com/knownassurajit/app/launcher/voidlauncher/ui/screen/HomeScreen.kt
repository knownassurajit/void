package com.knownassurajit.app.launcher.voidlauncher.ui.screen

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.Settings
import android.provider.CalendarContract
import android.view.Gravity
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.knownassurajit.app.launcher.voidlauncher.LocalFixedStatusBarHeight
import com.knownassurajit.app.launcher.voidlauncher.BuildConfig
import com.knownassurajit.app.launcher.voidlauncher.HomeApp
import com.knownassurajit.app.launcher.voidlauncher.MainUiState
import com.knownassurajit.app.launcher.voidlauncher.R
import com.knownassurajit.app.launcher.voidlauncher.data.AppModel
import com.knownassurajit.app.launcher.voidlauncher.data.HomeAppSlot
import com.knownassurajit.app.launcher.voidlauncher.data.HomeAppsCap
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs
import com.knownassurajit.app.launcher.voidlauncher.helper.AppCacheManager
import com.knownassurajit.app.launcher.voidlauncher.helper.FocusModeHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.FocusModeScheduler
import com.knownassurajit.app.launcher.voidlauncher.helper.HiddenAppsHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.HomeLayoutHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.HomeReorderHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.ScreenLockHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.ScreenLockResult
import com.knownassurajit.app.launcher.voidlauncher.helper.SearchRanker
import com.knownassurajit.app.launcher.voidlauncher.ui.components.VoidSectionDivider
import com.knownassurajit.app.launcher.voidlauncher.ui.gesture.HomeEdgeExclusionStrips
import com.knownassurajit.app.launcher.voidlauncher.ui.gesture.HomeSwipeGate
import com.knownassurajit.app.launcher.voidlauncher.ui.gesture.HomeSwipeRestore
import com.knownassurajit.app.launcher.voidlauncher.ui.gesture.HomeSwipeSettings
import com.knownassurajit.app.launcher.voidlauncher.ui.gesture.HomeSwipeState
import com.knownassurajit.app.launcher.voidlauncher.ui.gesture.SwipeFeatureFlags
import com.knownassurajit.app.launcher.voidlauncher.ui.gesture.SwipeTarget
import com.knownassurajit.app.launcher.voidlauncher.ui.gesture.homeSwipe
import com.knownassurajit.app.launcher.voidlauncher.ui.gesture.homeSwipeOffset
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.NavRouteKind
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.PanelEdge
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidDimens
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.rememberVoidMotionScheme
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.HomeStyle
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.HomeColor
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.resolve
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.activity.compose.BackHandler

// ── Alignment helpers ──

private fun gravityToAlignment(gravity: Int): Alignment.Horizontal = when (gravity) {
    Gravity.CENTER, Gravity.CENTER_HORIZONTAL -> Alignment.CenterHorizontally
    Gravity.END, Gravity.RIGHT -> Alignment.End
    else -> Alignment.Start
}

fun gravityToVerticalArrangement(gravity: Int): Arrangement.Vertical {
    return when (gravity) {
        Gravity.TOP -> Arrangement.Top
        Gravity.BOTTOM -> Arrangement.Bottom
        else -> Arrangement.Center
    }
}

private fun gravityToVerticalContentAlignment(gravity: Int): Alignment.Vertical {
    return when (gravity) {
        Gravity.TOP -> Alignment.Top
        Gravity.BOTTOM -> Alignment.Bottom
        else -> Alignment.CenterVertically
    }
}

private fun gravityToTextAlign(gravity: Int): TextAlign = when (gravity) {
    Gravity.CENTER, Gravity.CENTER_HORIZONTAL -> TextAlign.Center
    Gravity.END, Gravity.RIGHT -> TextAlign.End
    else -> TextAlign.Start
}

private fun openScreenTimeDestination(context: android.content.Context) {
    val packageManager = context.packageManager

    val usageAccessIntent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val appDetailsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    val candidateIntents = listOf(
        Intent().apply {
            setClassName(
                com.knownassurajit.app.launcher.voidlauncher.data.Constants.DIGITAL_WELLBEING_PACKAGE_NAME,
                "com.google.android.apps.wellbeing.settings.TopLevelSettingsActivity"
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        },
        Intent().apply {
            setClassName(
                com.knownassurajit.app.launcher.voidlauncher.data.Constants.DIGITAL_WELLBEING_PACKAGE_NAME,
                "com.google.android.apps.wellbeing.home.TopLevelSettingsActivity"
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        },
        Intent("com.google.android.apps.wellbeing.VIEW_APP_USAGE").apply {
            setPackage(com.knownassurajit.app.launcher.voidlauncher.data.Constants.DIGITAL_WELLBEING_PACKAGE_NAME)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        },
        Intent("android.settings.DIGITAL_WELLBEING_SETTINGS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        },
        Intent().apply {
            setClassName(
                com.knownassurajit.app.launcher.voidlauncher.data.Constants.DIGITAL_WELLBEING_SAMSUNG_PACKAGE_NAME,
                com.knownassurajit.app.launcher.voidlauncher.data.Constants.DIGITAL_WELLBEING_SAMSUNG_ACTIVITY
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        },
        context.packageManager
            .getLaunchIntentForPackage(com.knownassurajit.app.launcher.voidlauncher.data.Constants.DIGITAL_WELLBEING_PACKAGE_NAME)
            ?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) },
        usageAccessIntent,
        appDetailsIntent
    ).filterNotNull()

    val resolvedIntent = candidateIntents.firstOrNull { intent ->
        packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY) != null
    }

    if (resolvedIntent != null) {
        val launchedFallback = resolvedIntent.action == Settings.ACTION_USAGE_ACCESS_SETTINGS ||
            resolvedIntent.action == Settings.ACTION_APPLICATION_DETAILS_SETTINGS
        if (launchedFallback) {
            Toast.makeText(
                context,
                "Digital Wellbeing not found. Opening a settings fallback.",
                Toast.LENGTH_SHORT
            ).show()
        }
        context.startActivity(resolvedIntent)
        return
    }

    Toast.makeText(
        context,
        "No screen-time destination available on this device.",
        Toast.LENGTH_SHORT
    ).show()
}

// ── Main Home Screen ──

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: MainUiState,
    swipeGate: HomeSwipeGate = HomeSwipeGate.Open,
    pagerOwnedEdges: Set<PanelEdge> = emptySet(),
    onOpenApps: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenNotificationSummary: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenNotes: () -> Unit,
    onLaunchSwipeApp: (packageName: String, enterFrom: PanelEdge) -> Boolean,
    onAppClick: (HomeApp) -> Unit,
    onClockClick: () -> Unit,
    onDateClick: () -> Unit,
    onHomeAppsChanged: () -> Unit = {}
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val prefs = remember { Prefs.get(context) }
    val haptic = LocalHapticFeedback.current
    val clockAlign = remember(state.clockHorizontalAlignment) { gravityToAlignment(state.clockHorizontalAlignment) }
    val appAlign = remember(state.appHorizontalAlignment) { gravityToAlignment(state.appHorizontalAlignment) }
    val clockVertical = remember(state.clockVerticalAlignment) { gravityToVerticalArrangement(state.clockVerticalAlignment) }
    val appVertical = remember(state.appVerticalAlignment) { gravityToVerticalContentAlignment(state.appVerticalAlignment) }

    val clockTextAlign = remember(state.clockHorizontalAlignment) { gravityToTextAlign(state.clockHorizontalAlignment) }
    val appTextAlign = remember(state.appHorizontalAlignment) { gravityToTextAlign(state.appHorizontalAlignment) }

    // ── Swipe gesture state ──
    var showAppPicker by remember { mutableStateOf(false) }
    var showExitFocusDialog by remember { mutableStateOf(false) }

    val triggerScreenLock: () -> Unit = {
        when (ScreenLockHelper.lockScreen(context)) {
            ScreenLockResult.LOCKED -> Unit
            ScreenLockResult.NEEDS_ACCESSIBILITY -> {
                Toast.makeText(context, resources.getString(R.string.lock_needs_accessibility), Toast.LENGTH_LONG).show()
                runCatching { context.startActivity(ScreenLockHelper.accessibilitySettingsIntent()) }
            }
            ScreenLockResult.UNSUPPORTED_API -> {
                Toast.makeText(context, resources.getString(R.string.lock_unsupported_api), Toast.LENGTH_LONG).show()
            }
        }
    }

    var isDraggingGlobal by remember { mutableStateOf(false) }
    val isDraggingGlobalLatest = rememberUpdatedState(isDraggingGlobal)
    val latestState = rememberUpdatedState(state)
    val swipeState = remember { HomeSwipeState() }
    val motion = rememberVoidMotionScheme(state.animationSpeed)

    // Swipes start only while Home is the screen on top and nothing moves it (see HomeSwipeGate).
    val swipesActive = swipeGate.isOpen
    // The edge strips are asked for again whenever Home becomes the current screen, so a change made in
    // Settings (a swipe app, a feature switch) is picked up; the gesture itself reads the preferences afresh.
    val edgeSettings = remember(
        swipesActive,
        state.leftSwipeAction,
        state.rightSwipeAction,
        state.enableGestures,
        state.enableSwipeDownNotifications
    ) { homeSwipeSettings(state, prefs) }

    // Consume back press only while home is the current destination.
    BackHandler(enabled = swipeGate.isOnTop) { /* home is the root */ }

    HomeSwipeRestore(state = swipeState, gate = swipeGate, motion = motion)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = LocalFixedStatusBarHeight.current)
            .navigationBarsPadding()
            // Chained after the padding, so a swipe never starts in the status or navigation bar area.
            // Home itself does not move under the finger: only the content below follows it.
            .homeSwipe(
                state = swipeState,
                gate = swipeGate,
                motion = motion,
                isReordering = { isDraggingGlobalLatest.value },
                yieldToParent = { edge -> edge in pagerOwnedEdges },
                targetFor = { edge ->
                    val raw = homeSwipeSettings(latestState.value, prefs).targetFor(edge)
                    FocusModeHelper.effectiveSwipeTarget(raw, latestState.value.focusModeEnabled)
                },
                onCommit = { target ->
                    if (latestState.value.focusModeEnabled &&
                        target is SwipeTarget.Panel &&
                        (target.route == NavRouteKind.AppDrawer || target.route == NavRouteKind.Settings)
                    ) {
                        false
                    } else {
                        dispatchSwipeTarget(
                            target = target,
                            onOpenApps = onOpenApps,
                            onOpenNotificationSummary = onOpenNotificationSummary,
                            onOpenWidgets = onOpenWidgets,
                            onOpenNotes = onOpenNotes,
                            onOpenNotifications = onOpenNotifications,
                            onLaunchApp = onLaunchSwipeApp
                        )
                    }
                }
            )
    ) {
        Column(modifier = Modifier.fillMaxSize().homeSwipeOffset(swipeState)) {
            val clockEnabled = state.showClock || state.showDate ||
                (state.showScreenTime && state.screenTime.isNotBlank())
            val appsEnabled = state.showHomeApps
            val bothEnabled = clockEnabled && appsEnabled
            val weights = HomeLayoutHelper.sectionWeights(
                clockEnabled = clockEnabled,
                appsEnabled = appsEnabled,
                requestedClockWeight = state.clockSectionWeight
            )
            val clockWeight = weights.clock
            val appsWeight = weights.apps

            @Composable
            fun Clock() {
                HomeClockSection(
                    state = state,
                    clockAlign = clockAlign,
                    clockVertical = clockVertical,
                    clockTextAlign = clockTextAlign,
                    weight = clockWeight,
                    onClockClick = onClockClick,
                    onDateClick = onDateClick,
                    onLockScreen = triggerScreenLock,
                    onShowAppPicker = { if (!state.focusModeEnabled) showAppPicker = true }
                )
            }

            @Composable
            fun Apps() {
                HomeAppsSection(
                    state = state,
                    appAlign = appAlign,
                    appVertical = appVertical,
                    appTextAlign = appTextAlign,
                    weight = appsWeight,
                    onAppClick = onAppClick,
                    onHomeAppsChanged = onHomeAppsChanged,
                    prefs = prefs,
                    haptic = haptic,
                    onDraggingGlobalChanged = { isDraggingGlobal = it },
                    onLockScreen = triggerScreenLock,
                    onRequestExitFocus = { showExitFocusDialog = true },
                    onShowAppPicker = { if (!state.focusModeEnabled) showAppPicker = true }
                )
            }

            @Composable
            fun Divider() {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = state.homeSidePaddingDp.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.25f)
                )
            }

            if (state.homeSectionOrder == "apps_first") {
                if (appsEnabled) Apps()
                if (bothEnabled) Divider()
                if (clockEnabled) Clock()
            } else {
                if (clockEnabled) Clock()
                if (bothEnabled) Divider()
                if (appsEnabled) Apps()
            }
        }

        HomeEdgeExclusionStrips(
            left = swipesActive && (PanelEdge.Left in pagerOwnedEdges || edgeSettings.targetFor(PanelEdge.Left) != SwipeTarget.None),
            right = swipesActive && (PanelEdge.Right in pagerOwnedEdges || edgeSettings.targetFor(PanelEdge.Right) != SwipeTarget.None)
        )
    }

    // ── App picker sheet ──
    if (showAppPicker && !state.focusModeEnabled) {
        HomeAppPickerSheet(
            currentApps = state.homeApps,
            maxApps = state.homeAppsCount.coerceIn(1, 10),
            onDismiss = { showAppPicker = false },
            onHomeAppsChanged = onHomeAppsChanged
        )
    }

    // ── Focus Mode Exit Confirmation ──
    if (showExitFocusDialog) {
        AlertDialog(
            onDismissRequest = { showExitFocusDialog = false },
            title = { Text(stringResource(R.string.focus_exit_title)) },
            text = { Text(stringResource(R.string.focus_exit_body)) },
            dismissButton = {
                TextButton(onClick = { showExitFocusDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitFocusDialog = false
                        prefs.exitFocusModeManually()
                        FocusModeScheduler.syncAndSchedule(context)
                        onHomeAppsChanged()
                    }
                ) {
                    Text(stringResource(R.string.focus_exit_confirm))
                }
            }
        )
    }
}

@Composable
private fun ColumnScope.HomeClockSection(
    state: MainUiState,
    clockAlign: Alignment.Horizontal,
    clockVertical: Arrangement.Vertical,
    clockTextAlign: TextAlign,
    weight: Float,
    onClockClick: () -> Unit,
    onDateClick: () -> Unit,
    onLockScreen: () -> Unit,
    onShowAppPicker: () -> Unit
) {
    val context = LocalContext.current
    val doubleTapEnabledLatest = rememberUpdatedState(state.doubleTapToLockEnabled)
    val onLockLatest = rememberUpdatedState(onLockScreen)
    val onPickerLatest = rememberUpdatedState(onShowAppPicker)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .weight(weight)
            .clipToBounds()
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (doubleTapEnabledLatest.value) onLockLatest.value()
                        },
                        onLongPress = { onPickerLatest.value() }
                    )
                }
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(
                    when (clockVertical) {
                        Arrangement.Top -> Alignment.TopCenter
                        Arrangement.Bottom -> Alignment.BottomCenter
                        else -> Alignment.Center
                    }
                )
                .padding(horizontal = state.homeSidePaddingDp.dp, vertical = VoidDimens.sectionSpacing),
            horizontalAlignment = clockAlign,
            verticalArrangement = Arrangement.spacedBy(VoidDimens.compactSpacing)
        ) {
            val clockColor = HomeColor.parse(state.clockColor)
            val clockBase = clockColor.resolve()
            // ── Time ──
            if (state.showClock) {
                Text(
                    text = state.currentTime,
                    style = HomeStyle.clockStyle(
                        MaterialTheme.typography,
                        state.clockSizeScale,
                        state.showSeconds,
                        state.clockFontWeight
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = clockBase.copy(alpha = state.clockOpacity),
                    textAlign = clockTextAlign,
                    modifier = Modifier.clickable {
                            try {
                                context.startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS))
                            } catch (_: Exception) {
                                onClockClick()
                            }
                        }
                )
            }

            // ── Date ──
            if (state.showDate) {
                Text(
                    text = state.currentDate.uppercase(),
                    style = HomeStyle.dateStyle(MaterialTheme.typography, state.dateSizeScale),
                    color = clockBase.copy(alpha = 0.87f * state.clockOpacity),
                    textAlign = clockTextAlign,
                    modifier = Modifier.clickable {
                            try {
                                val builder = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
                                context.startActivity(Intent(Intent.ACTION_VIEW).setData(builder.build()))
                            } catch (_: Exception) {
                                onDateClick()
                            }
                        }
                )
            }

            // ── Screen Time ──
            if (state.showScreenTime && state.screenTime.isNotBlank()) {
                Text(
                    text = state.screenTime.uppercase(),
                    style = HomeStyle.screenTimeStyle(MaterialTheme.typography, state.screenTimeSizeScale),
                    color = (if (clockColor == HomeColor.Default) MaterialTheme.colorScheme.onSurfaceVariant else clockBase)
                        .copy(alpha = 0.45f * state.clockOpacity),
                    textAlign = clockTextAlign,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .clickable { openScreenTimeDestination(context) }
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.HomeAppsSection(
    state: MainUiState,
    appAlign: Alignment.Horizontal,
    appVertical: Alignment.Vertical,
    appTextAlign: TextAlign,
    weight: Float,
    onAppClick: (HomeApp) -> Unit,
    onHomeAppsChanged: () -> Unit,
    prefs: Prefs,
    haptic: HapticFeedback,
    onDraggingGlobalChanged: (Boolean) -> Unit,
    onLockScreen: () -> Unit,
    onRequestExitFocus: () -> Unit,
    onShowAppPicker: () -> Unit
) {
    // ── Dynamic app spacing based on screen real-estate ──
    val configuration = LocalConfiguration.current
    val screenHeightDp = configuration.screenHeightDp
    val computedSpacing = HomeStyle.appSpacingDp(screenHeightDp, state.homeApps.size, state.appSpacingDp)
    val appBase = HomeColor.parse(state.homeAppsColor).resolve()

    // ── Drag-to-reorder state ──
    val reorderList = remember { mutableStateListOf<HomeApp>() }
    var isDragging by remember { mutableStateOf(false) }
    var draggedKey by remember { mutableStateOf<HomeReorderHelper.ReorderKey?>(null) }
    var dragY by remember { mutableFloatStateOf(0f) }
    val measuredHeights = remember { mutableMapOf<HomeReorderHelper.ReorderKey, Float>() }
    val dragHeightsSnapshot = remember { mutableMapOf<HomeReorderHelper.ReorderKey, Float>() }
    val density = LocalDensity.current
    val spacingPx = with(density) { computedSpacing.dp.toPx() }
    val latestApps = rememberUpdatedState(state.homeApps)
    val latestSpacingPx = rememberUpdatedState(spacingPx)
    val doubleTapEnabledLatest = rememberUpdatedState(state.doubleTapToLockEnabled)
    val onLockLatest = rememberUpdatedState(onLockScreen)
    val onPickerLatest = rememberUpdatedState(onShowAppPicker)

    fun homeAppKey(app: HomeApp): HomeReorderHelper.ReorderKey =
        HomeReorderHelper.ReorderKey(
            packageName = app.packageName,
            userString = app.userString,
            isShortcut = app.isShortcut,
            shortcutId = app.shortcutId
        )

    // Non-snapshot holders so onDrag in the same frame as onDragStart sees the exact frozen snapshot.
    val liveDragIndex = remember { intArrayOf(-1) }
    val liveDragList = remember { mutableListOf<HomeApp>() }
    val liveDragKey = remember { arrayOfNulls<HomeReorderHelper.ReorderKey>(1) }

    fun resetDragState() {
        isDragging = false
        draggedKey = null
        liveDragIndex[0] = -1
        liveDragKey[0] = null
        liveDragList.clear()
        dragHeightsSnapshot.clear()
        dragY = 0f
        onDraggingGlobalChanged(false)
    }

    LaunchedEffect(isDragging) {
        onDraggingGlobalChanged(isDragging)
    }

    LaunchedEffect(state.homeApps) {
        if (!isDragging) {
            reorderList.clear()
            reorderList.addAll(state.homeApps)
        }
    }

    fun persistHomeAppOrder(ordered: List<HomeApp>) {
        // Keep temporarily hidden Home app slots so unhiding later restores them cleanly.
        val hiddenSet = prefs.hiddenApps
        val preservedHidden = buildList {
            for (slot in 1..10) {
                val label = prefs.getAppName(slot)
                val pkg = prefs.getAppPackage(slot)
                val user = prefs.getAppUser(slot)
                if (label.isNotBlank() && HiddenAppsHelper.isHidden(pkg, user, hiddenSet)) {
                    add(
                        HomeAppSlot(
                            label = label,
                            packageName = pkg,
                            activityClassName = prefs.getAppActivityClassName(slot),
                            userString = user,
                            isShortcut = prefs.getIsShortcut(slot),
                            shortcutId = prefs.getShortcutId(slot)
                        )
                    )
                }
            }
        }
        val visibleSlots = ordered.map { app ->
            HomeAppSlot(
                label = app.label,
                packageName = app.packageName,
                activityClassName = app.activityClassName,
                userString = app.userString,
                isShortcut = app.isShortcut,
                shortcutId = app.shortcutId
            )
        }
        val combined = visibleSlots + preservedHidden
        prefs.replaceHomeApps(
            apps = combined,
            maxSlots = maxOf(prefs.maxHomeApps, combined.size).coerceIn(1, 10)
        )
        onHomeAppsChanged()
    }

    fun commitReorder() {
        if (reorderList.isEmpty()) return
        persistHomeAppOrder(reorderList.toList())
    }

    fun handleDragStart(itemKey: HomeReorderHelper.ReorderKey) {
        val startApps = latestApps.value
        val resolvedIndex = startApps.indexOfFirst { homeAppKey(it) == itemKey }
        if (resolvedIndex < 0) return
        onDraggingGlobalChanged(true)
        isDragging = true
        reorderList.clear()
        reorderList.addAll(startApps)
        liveDragList.clear()
        liveDragList.addAll(startApps)
        dragHeightsSnapshot.clear()
        startApps.forEach { app ->
            val key = homeAppKey(app)
            measuredHeights[key]?.let { dragHeightsSnapshot[key] = it }
        }
        draggedKey = itemKey
        liveDragKey[0] = itemKey
        liveDragIndex[0] = resolvedIndex
        dragY = 0f
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun handleDragDelta(deltaY: Float) {
        val key = liveDragKey[0] ?: draggedKey ?: return
        val workingList = if (liveDragList.isNotEmpty()) liveDragList.toList() else reorderList.toList()
        val index = workingList.indexOfFirst { homeAppKey(it) == key }
        if (index < 0) return
        val (newList, newIndex, remaining) = HomeReorderHelper.applyDragCascadeByKey(
            list = workingList,
            draggedIndex = index,
            dragY = dragY + deltaY,
            heightsByKey = dragHeightsSnapshot,
            keyOf = ::homeAppKey
        )
        if (newIndex != index || newList != workingList) {
            reorderList.clear()
            reorderList.addAll(newList)
            liveDragList.clear()
            liveDragList.addAll(newList)
            liveDragIndex[0] = newIndex
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        dragY = remaining
    }

    val onDragStartLatest = rememberUpdatedState(::handleDragStart)
    val onDragDelta = rememberUpdatedState<(Float) -> Unit>(::handleDragDelta)
    val onDragEndLatest = rememberUpdatedState<() -> Unit> {
        if (reorderList.isNotEmpty() && reorderList.toList() != latestApps.value) {
            commitReorder()
        }
        resetDragState()
    }
    val onDragCancelLatest = rememberUpdatedState<() -> Unit> {
        // Cancel reverts instead of committing an accidental partial order.
        reorderList.clear()
        reorderList.addAll(latestApps.value)
        resetDragState()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .weight(weight)
            .padding(horizontal = state.homeSidePaddingDp.dp, vertical = VoidDimens.rowSpacing)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clipToBounds()
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (!isDragging && doubleTapEnabledLatest.value) {
                                    onLockLatest.value()
                                }
                            },
                            onLongPress = {
                                if (isDragging) return@detectTapGestures
                                onPickerLatest.value()
                            }
                        )
                    }
            )
            val displayApps = if (isDragging) reorderList else state.homeApps

            val appArrangement = remember(computedSpacing, appVertical) {
                Arrangement.spacedBy(computedSpacing.dp, appVertical)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 12.dp),
                horizontalAlignment = appAlign,
                verticalArrangement = appArrangement
            ) {
                displayApps.forEach { app ->
                    val itemKey = homeAppKey(app)
                    key(itemKey) {
                    val isThisDragged = isDragging && draggedKey == itemKey

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isThisDragged) 10f else 0f)
                            .onGloballyPositioned { coords ->
                                // Freeze measured heights during an active drag so swaps never destabilize math.
                                if (!isDragging) {
                                    measuredHeights[itemKey] = coords.size.height.toFloat() + latestSpacingPx.value
                                }
                            }
                            .graphicsLayer {
                                if (isThisDragged) {
                                    translationY = dragY
                                    scaleX = 1.05f
                                    scaleY = 1.05f
                                    alpha = 0.90f
                                }
                            }
                    ) {
                        Text(
                            text = app.label,
                            style = HomeStyle.appLabelStyle(
                                MaterialTheme.typography,
                                state.homeTextSizeScale,
                                state.homeAppsFontWeight
                            ),
                            color = when {
                                isThisDragged -> MaterialTheme.colorScheme.primary
                                isDragging -> appBase.copy(alpha = 0.35f * state.homeAppsOpacity)
                                else -> appBase.copy(alpha = state.homeAppsOpacity)
                            },
                            textAlign = appTextAlign,
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(itemKey) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            onDragStartLatest.value(itemKey)
                                        },
                                        onDrag = { change, amount ->
                                            change.consume()
                                            onDragDelta.value(amount.y)
                                        },
                                        onDragEnd = {
                                            onDragEndLatest.value()
                                        },
                                        onDragCancel = {
                                            onDragCancelLatest.value()
                                        }
                                    )
                                }
                                .then(
                                    if (!isDragging) {
                                        Modifier.clickable { onAppClick(app) }
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(vertical = 16.dp)
                        )
                    }
                    }
                }
            }

            if (isDragging) {
                Text(
                    text = stringResource(R.string.home_reorder_release_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.40f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 4.dp)
                )
            }
        }

        HomeFooterBlock(
            batteryLevel = state.batteryLevel,
            showLockIcon = state.doubleTapToLockEnabled,
            focusModeEnabled = state.focusModeEnabled,
            focusModeHoldSeconds = state.focusModeHoldSeconds,
            onLockScreen = onLockScreen,
            onRequestExitFocus = onRequestExitFocus
        )
    }
}

// ── Sub-composables ──

@Composable
private fun HomeFooterBlock(
    batteryLevel: Int,
    showLockIcon: Boolean,
    focusModeEnabled: Boolean,
    focusModeHoldSeconds: Int,
    onLockScreen: () -> Unit,
    onRequestExitFocus: () -> Unit
) {
    // Battery % stays anchored on the start edge; Lock and Focus Mode icons stay on the right.
    // Keeping a 32.dp minimum height prevents Battery % from shifting when both icons are hidden.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 12.dp)
            .heightIn(min = 32.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BatteryLabel(batteryLevel)
        FooterControls(
            showLockIcon = showLockIcon,
            focusModeEnabled = focusModeEnabled,
            focusModeHoldSeconds = focusModeHoldSeconds,
            onLockScreen = onLockScreen,
            onRequestExitFocus = onRequestExitFocus
        )
    }
}

@Composable
private fun BatteryLabel(batteryLevel: Int) {
    Text(
        text = "$batteryLevel%",
        style = MaterialTheme.typography.bodySmall.copy(
            fontWeight = FontWeight.Normal,
            letterSpacing = 0.5.sp,
            fontFeatureSettings = "tnum"
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.50f)
    )
}

@Composable
private fun FooterControls(
    showLockIcon: Boolean,
    focusModeEnabled: Boolean,
    focusModeHoldSeconds: Int,
    onLockScreen: () -> Unit,
    onRequestExitFocus: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var holdProgress by remember { mutableFloatStateOf(0f) }
    val onExitLatest = rememberUpdatedState(onRequestExitFocus)
    val holdTargetMs = remember(focusModeHoldSeconds) { focusModeHoldSeconds.coerceAtLeast(1) * 1_000L }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(VoidDimens.compactSpacing)
    ) {
        if (showLockIcon) {
            IconButton(
                onClick = onLockScreen,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = stringResource(R.string.home_lock_screen),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.50f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        if (focusModeEnabled) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .pointerInput(holdTargetMs) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            val start = System.currentTimeMillis()
                            val ticker = scope.launch {
                                while (true) {
                                    val elapsed = System.currentTimeMillis() - start
                                    holdProgress = FocusModeHelper.holdProgress(elapsed, holdTargetMs)
                                    if (FocusModeHelper.shouldPromptExit(elapsed, holdTargetMs)) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onExitLatest.value()
                                        break
                                    }
                                    delay(50L)
                                }
                            }
                            try {
                                waitForUpOrCancellation()
                            } finally {
                                ticker.cancel()
                                holdProgress = 0f
                            }
                        }
                    }
            ) {
                if (holdProgress > 0f) {
                    CircularProgressIndicator(
                        progress = { holdProgress },
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onSurface,
                        trackColor = MaterialTheme.colorScheme.outlineVariant
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.CenterFocusStrong,
                    contentDescription = stringResource(R.string.focus_exit_button, focusModeHoldSeconds),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (holdProgress > 0f) 0.9f else 0.55f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun HomeAppPickerSheet(
    currentApps: List<HomeApp>,
    maxApps: Int,
    onDismiss: () -> Unit,
    onHomeAppsChanged: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { Prefs.get(context) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cachedApps by AppCacheManager.appCacheFlow.collectAsStateWithLifecycle()
    val allApps = remember(cachedApps) {
        val hiddenApps = prefs.hiddenApps
        cachedApps.filter { app ->
            app !is AppModel.PinnedShortcut &&
                !HiddenAppsHelper.isHidden(app.appPackage, app.user.toString(), hiddenApps)
        }
    }
    var search by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (AppCacheManager.appCacheFlow.value.isEmpty()) {
            AppCacheManager.initializeCache(context)
        }
        AppCacheManager.syncCache(context)
    }

    val selectedApps = remember { mutableStateListOf<HomeApp>().apply { addAll(currentApps) } }
    LaunchedEffect(currentApps) {
        if (selectedApps.toList() != currentApps) {
            selectedApps.clear()
            selectedApps.addAll(currentApps)
        }
    }
    val filtered = remember(allApps, search) {
        if (search.isBlank()) {
            allApps
        } else {
            SearchRanker.filterAndSort(
                items = allApps,
                query = search,
                primary = { it.appLabel },
                related = { SearchRanker.packageKeywords(it.appPackage) },
                tieBreaker = compareBy(String.CASE_INSENSITIVE_ORDER) { it.appLabel },
            )
        }
    }

    fun persistDense(ordered: List<HomeApp>) {
        val cap = HomeAppsCap.resolve(
            hasMaxKey = true,
            maxValue = prefs.maxHomeApps,
            hasLegacyKey = false,
            legacyValue = HomeAppsCap.DEFAULT,
            filledSlots = ordered.count { it.packageName.isNotBlank() }
        ).coerceIn(1, HomeAppsCap.MAX_SLOTS)
        val next = ordered.take(cap)
        selectedApps.clear()
        selectedApps.addAll(next)
        prefs.replaceHomeApps(
            next.map { app ->
                HomeAppSlot(
                    label = app.label,
                    packageName = app.packageName,
                    activityClassName = app.activityClassName,
                    userString = app.userString,
                    isShortcut = app.isShortcut,
                    shortcutId = app.shortcutId
                )
            },
            cap
        )
        onHomeAppsChanged()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(horizontal = VoidDimens.screenPadding)
        ) {
            Text(
                stringResource(R.string.home_apps_picker_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "${selectedApps.size} / $maxApps selected",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = VoidDimens.compactSpacing, bottom = VoidDimens.rowSpacing)
            )
            if (selectedApps.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(VoidDimens.rowSpacing),
                    verticalArrangement = Arrangement.spacedBy(VoidDimens.rowSpacing)
                ) {
                    selectedApps.forEach { app ->
                        Surface(
                            shape = MaterialTheme.shapes.extraLarge,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 12.dp)
                            ) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 140.dp)
                                )
                                IconButton(
                                    onClick = {
                                        val remaining = selectedApps.filterNot {
                                            it.packageName == app.packageName &&
                                                it.userString == app.userString
                                        }
                                        persistDense(remaining)
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.remove),
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }
            VoidSectionDivider(modifier = Modifier.padding(vertical = VoidDimens.rowSpacing))
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(stringResource(R.string.search_apps_to_add)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedBorderColor = MaterialTheme.colorScheme.outline,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
            Spacer(modifier = Modifier.height(VoidDimens.rowSpacing))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                itemsIndexed(
                    items = filtered,
                    key = { index, app -> "lib_${app.id}_$index" }
                ) { _, app ->
                    val isOnHome = selectedApps.any { it.packageName == app.appPackage }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (!isOnHome && selectedApps.size < maxApps) {
                                    val a = app as? AppModel.App ?: return@clickable
                                    persistDense(
                                        selectedApps.toList() + HomeApp(
                                            position = selectedApps.size + 1,
                                            label = a.appLabel,
                                            packageName = a.appPackage,
                                            activityClassName = a.activityClassName,
                                            userString = a.user.toString(),
                                            isShortcut = false,
                                            shortcutId = ""
                                        )
                                    )
                                }
                            }
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = app.appLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isOnHome) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isOnHome) {
                            Icon(
                                Icons.Outlined.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        } else if (selectedApps.size < maxApps) {
                            Icon(
                                Icons.Outlined.Add,
                                contentDescription = stringResource(R.string.add),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                item(key = "picker_bottom") {
                    Spacer(modifier = Modifier.height(VoidDimens.sectionSpacing))
                }
            }
        }
    }
}

/**
 * What each direction of a Home swipe opens, from the screen state and the preferences that are
 * not part of it (the optional screens' switches and the apps chosen for the sides). Read afresh
 * for every swipe, so a change made in Settings applies to the next one.
 */
private fun homeSwipeSettings(state: MainUiState, prefs: Prefs): HomeSwipeSettings = homeSwipeSettings(
    state = state,
    leftAppPackage = prefs.leftSwipeAppPackage,
    rightAppPackage = prefs.rightSwipeAppPackage,
    flags = SwipeFeatureFlags(
        notes = prefs.enableNotes,
        widgets = prefs.enableWidgets,
        notificationSummary = prefs.enableNotificationSummary
    )
)

/** [homeSwipeSettings] with the preferences already read, so the mapping itself can be unit tested. */
internal fun homeSwipeSettings(
    state: MainUiState,
    leftAppPackage: String,
    rightAppPackage: String,
    flags: SwipeFeatureFlags
): HomeSwipeSettings = HomeSwipeSettings(
    gesturesEnabled = state.enableGestures,
    swipeDownEnabled = state.enableSwipeDownNotifications,
    leftAction = state.leftSwipeAction,
    rightAction = state.rightSwipeAction,
    leftAppPackage = leftAppPackage,
    rightAppPackage = rightAppPackage,
    flags = flags
)

/**
 * Runs what a committed swipe resolved to ([HomeSwipeSettings.targetFor]) and says whether it
 * could, which decides between the confirming and the rejecting haptic cue. The panels start their
 * transition from the edge of their route, the app is launched with [SwipeTarget.App.edge] for the
 * window animation of the Android versions that play one (see `LaunchAnimation`).
 */
internal fun dispatchSwipeTarget(
    target: SwipeTarget,
    onOpenApps: () -> Unit,
    onOpenNotificationSummary: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenNotifications: () -> Unit,
    onLaunchApp: (packageName: String, enterFrom: PanelEdge) -> Boolean
): Boolean {
    when (target) {
        is SwipeTarget.Panel -> when (target.route) {
            NavRouteKind.AppDrawer -> onOpenApps()
            NavRouteKind.NotificationSummary -> onOpenNotificationSummary()
            NavRouteKind.Widgets -> onOpenWidgets()
            NavRouteKind.Notes -> onOpenNotes()
            // Never the target of a swipe (see HomeSwipeSettings.targetFor).
            NavRouteKind.Home, NavRouteKind.Settings, NavRouteKind.NotificationPanel -> return false
        }
        is SwipeTarget.App -> return onLaunchApp(target.packageName, target.edge)
        SwipeTarget.Notifications -> onOpenNotifications()
        SwipeTarget.None -> return false
    }
    return true
}
