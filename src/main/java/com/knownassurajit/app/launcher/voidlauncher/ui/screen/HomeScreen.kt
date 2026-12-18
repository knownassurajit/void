package com.knownassurajit.app.launcher.voidlauncher.ui.screen

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import android.view.Gravity
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.knownassurajit.app.launcher.voidlauncher.HomeApp
import com.knownassurajit.app.launcher.voidlauncher.HomeClockState
import com.knownassurajit.app.launcher.voidlauncher.LocalFixedStatusBarHeight
import com.knownassurajit.app.launcher.voidlauncher.MainUiState
import com.knownassurajit.app.launcher.voidlauncher.R
import com.knownassurajit.app.launcher.voidlauncher.data.AppModel
import com.knownassurajit.app.launcher.voidlauncher.data.Constants
import com.knownassurajit.app.launcher.voidlauncher.data.HomeAppSlot
import com.knownassurajit.app.launcher.voidlauncher.data.HomeAppsCap
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs
import com.knownassurajit.app.launcher.voidlauncher.helper.AppCacheManager
import com.knownassurajit.app.launcher.voidlauncher.helper.HomeLayoutHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.HomeReorderHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.getAppsList
import com.knownassurajit.app.launcher.voidlauncher.helper.resolveActivityCompat
import com.knownassurajit.app.launcher.voidlauncher.ui.components.VoidSearchField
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
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.HomeColor
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.HomeStyle
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.NavRouteKind
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.PanelEdge
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidAlpha
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidAppTheme
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidDimens
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.rememberVoidMotionScheme
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.resolve
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

private const val APP_PICKER_MAX_HEIGHT_FRACTION = 0.92f
private const val DRAG_SCALE_FACTOR = 1.05f
private const val DRAG_ELEVATION_Z = 10f

// ── Alignment helpers ──

private fun gravityToAlignment(gravity: Int): Alignment.Horizontal =
    when (gravity) {
        Gravity.CENTER, Gravity.CENTER_HORIZONTAL -> Alignment.CenterHorizontally
        Gravity.END, Gravity.RIGHT -> Alignment.End
        else -> Alignment.Start
    }

fun gravityToVerticalArrangement(gravity: Int): Arrangement.Vertical =
    when (gravity) {
        Gravity.TOP -> Arrangement.Top
        Gravity.BOTTOM -> Arrangement.Bottom
        else -> Arrangement.Center
    }

private fun gravityToVerticalContentAlignment(gravity: Int): Alignment.Vertical =
    when (gravity) {
        Gravity.TOP -> Alignment.Top
        Gravity.BOTTOM -> Alignment.Bottom
        else -> Alignment.CenterVertically
    }

private fun gravityToTextAlign(gravity: Int): TextAlign =
    when (gravity) {
        Gravity.CENTER, Gravity.CENTER_HORIZONTAL -> TextAlign.Center
        Gravity.END, Gravity.RIGHT -> TextAlign.End
        else -> TextAlign.Start
    }

internal fun isClockSectionEnabled(state: MainUiState): Boolean = state.showClock || state.showDate || state.showScreenTime

internal fun uniqueAppKeys(
    apps: List<AppModel>,
    prefix: String,
): ImmutableList<String> = disambiguateKeys(apps.map { it.id }, prefix)

internal fun homeAppIdentityKey(app: HomeApp): String = "${app.packageName}|${app.userString}|${app.isShortcut}|${app.shortcutId}"

internal fun appModelIdentityKey(app: AppModel): String =
    when (app) {
        is AppModel.App -> "${app.appPackage}|${app.user}|false|"
        is AppModel.PinnedShortcut -> "${app.appPackage}|${app.user}|true|${app.shortcutId}"
    }

private fun openScreenTimeDestination(context: Context) {
    val packageManager = context.packageManager

    val usageAccessIntent =
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    val appDetailsIntent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    val candidateIntents =
        listOfNotNull(
            Intent().apply {
                setClassName(
                    Constants.DIGITAL_WELLBEING_PACKAGE_NAME,
                    "com.google.android.apps.wellbeing.settings.TopLevelSettingsActivity",
                )
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            Intent().apply {
                setClassName(
                    Constants.DIGITAL_WELLBEING_PACKAGE_NAME,
                    "com.google.android.apps.wellbeing.home.TopLevelSettingsActivity",
                )
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            Intent("com.google.android.apps.wellbeing.VIEW_APP_USAGE").apply {
                setPackage(Constants.DIGITAL_WELLBEING_PACKAGE_NAME)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            Intent("android.settings.DIGITAL_WELLBEING_SETTINGS").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            Intent().apply {
                setClassName(
                    Constants.DIGITAL_WELLBEING_SAMSUNG_PACKAGE_NAME,
                    Constants.DIGITAL_WELLBEING_SAMSUNG_ACTIVITY,
                )
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            context.packageManager
                .getLaunchIntentForPackage(Constants.DIGITAL_WELLBEING_PACKAGE_NAME)
                ?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) },
            usageAccessIntent,
            appDetailsIntent,
        )

    val resolvedIntent =
        candidateIntents.firstOrNull { intent ->
            packageManager.resolveActivityCompat(intent, PackageManager.MATCH_DEFAULT_ONLY) != null
        }

    if (resolvedIntent != null) {
        val launchedFallback =
            resolvedIntent.action == Settings.ACTION_USAGE_ACCESS_SETTINGS ||
                resolvedIntent.action == Settings.ACTION_APPLICATION_DETAILS_SETTINGS
        if (launchedFallback) {
            Toast.makeText(context, R.string.screen_time_fallback_opened, Toast.LENGTH_SHORT).show()
        }
        context.startActivity(resolvedIntent)
        return
    }

    Toast.makeText(context, R.string.screen_time_no_destination, Toast.LENGTH_SHORT).show()
}

// ── Main Home Screen ──

@Composable
fun HomeScreen(
    state: MainUiState,
    clockStateFlow: StateFlow<HomeClockState>? = null,
    swipeGate: HomeSwipeGate = HomeSwipeGate.Open,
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
    onHomeAppsChanged: () -> Unit = {},
) {
    val context = LocalContext.current
    val prefs = remember(context) { Prefs.get(context) }

    var showAppPicker by remember { mutableStateOf(false) }
    var isDraggingGlobal by remember { mutableStateOf(false) }
    val isDraggingGlobalLatest = rememberUpdatedState(isDraggingGlobal)
    val latestState = rememberUpdatedState(state)
    val swipeState = remember { HomeSwipeState() }
    val motion = rememberVoidMotionScheme(state.animationSpeed)

    val swipesActive = swipeGate.isOpen
    val edgeSettings =
        remember(
            swipesActive,
            state.leftSwipeAction,
            state.rightSwipeAction,
            state.enableGestures,
            state.enableSwipeDownNotifications,
        ) { homeSwipeSettings(state, prefs) }

    // Consume back press only while home is the current destination.
    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = swipeGate.isOnTop,
        onBackCompleted = {},
    )

    HomeSwipeRestore(state = swipeState, gate = swipeGate, motion = motion)

    val swipeModifier =
        Modifier.homeSwipe(
            state = swipeState,
            gate = swipeGate,
            motion = motion,
            isReordering = { isDraggingGlobalLatest.value },
            targetFor = { edge -> homeSwipeSettings(latestState.value, prefs).targetFor(edge) },
            onCommit = { target ->
                dispatchSwipeTarget(
                    target = target,
                    onOpenApps = onOpenApps,
                    onOpenNotificationSummary = onOpenNotificationSummary,
                    onOpenWidgets = onOpenWidgets,
                    onOpenNotes = onOpenNotes,
                    onOpenNotifications = onOpenNotifications,
                    onLaunchApp = onLaunchSwipeApp,
                )
            },
        )

    HomeScreenContent(
        state = state,
        clockStateFlow = clockStateFlow,
        swipeState = swipeState,
        swipeModifier = swipeModifier,
        showLeftExclusion = swipesActive && edgeSettings.targetFor(PanelEdge.Left) != SwipeTarget.None,
        showRightExclusion = swipesActive && edgeSettings.targetFor(PanelEdge.Right) != SwipeTarget.None,
        onAppClick = onAppClick,
        onClockClick = {
            try {
                context.startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS))
            } catch (_: Exception) {
                onClockClick()
            }
        },
        onDateClick = {
            try {
                val builder = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
                context.startActivity(Intent(Intent.ACTION_VIEW).setData(builder.build()))
            } catch (_: Exception) {
                onDateClick()
            }
        },
        onScreenTimeClick = { openScreenTimeDestination(context) },
        onShowAppPicker = { showAppPicker = true },
        onDraggingGlobalChanged = { isDraggingGlobal = it },
        onPersistHomeAppOrder = { ordered ->
            prefs.replaceHomeApps(
                apps =
                    ordered.map { app ->
                        HomeAppSlot(
                            label = app.label,
                            packageName = app.packageName,
                            activityClassName = app.activityClassName,
                            userString = app.userString,
                            isShortcut = app.isShortcut,
                            shortcutId = app.shortcutId,
                        )
                    },
                maxSlots = prefs.maxHomeApps.coerceIn(1, HomeAppsCap.MAX_SLOTS),
            )
            onHomeAppsChanged()
        },
    )

    if (showAppPicker) {
        HomeAppPickerSheet(
            currentApps = state.homeApps.toImmutableList(),
            maxApps = state.homeAppsCount.coerceIn(1, HomeAppsCap.MAX_SLOTS),
            onDismiss = { showAppPicker = false },
            onHomeAppsChanged = onHomeAppsChanged,
        )
    }
}

@Composable
internal fun HomeScreenContent(
    state: MainUiState,
    clockStateFlow: StateFlow<HomeClockState>? = null,
    swipeState: HomeSwipeState = remember { HomeSwipeState() },
    swipeModifier: Modifier = Modifier,
    showLeftExclusion: Boolean = false,
    showRightExclusion: Boolean = false,
    onAppClick: (HomeApp) -> Unit = {},
    onClockClick: () -> Unit = {},
    onDateClick: () -> Unit = {},
    onScreenTimeClick: () -> Unit = {},
    onShowAppPicker: () -> Unit = {},
    onDraggingGlobalChanged: (Boolean) -> Unit = {},
    onPersistHomeAppOrder: (List<HomeApp>) -> Unit = {},
) {
    val clockAlign = remember(state.clockHorizontalAlignment) { gravityToAlignment(state.clockHorizontalAlignment) }
    val appAlign = remember(state.appHorizontalAlignment) { gravityToAlignment(state.appHorizontalAlignment) }
    val clockVertical = remember(state.clockVerticalAlignment) { gravityToVerticalArrangement(state.clockVerticalAlignment) }
    val appVertical = remember(state.appVerticalAlignment) { gravityToVerticalContentAlignment(state.appVerticalAlignment) }
    val clockTextAlign = remember(state.clockHorizontalAlignment) { gravityToTextAlign(state.clockHorizontalAlignment) }
    val appTextAlign = remember(state.appHorizontalAlignment) { gravityToTextAlign(state.appHorizontalAlignment) }

    val clockEnabled = isClockSectionEnabled(state)
    val appsEnabled = state.showHomeApps
    val bothEnabled = clockEnabled && appsEnabled
    val weights =
        remember(clockEnabled, appsEnabled, state.clockSectionWeight) {
            HomeLayoutHelper.sectionWeights(
                clockEnabled = clockEnabled,
                appsEnabled = appsEnabled,
                requestedClockWeight = state.clockSectionWeight,
            )
        }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(top = LocalFixedStatusBarHeight.current)
                .navigationBarsPadding()
                .then(swipeModifier),
    ) {
        Column(modifier = Modifier.fillMaxSize().homeSwipeOffset(swipeState)) {
            if (state.homeSectionOrder == "apps_first") {
                if (appsEnabled) {
                    HomeAppsSection(
                        state = state,
                        clockStateFlow = clockStateFlow,
                        appAlign = appAlign,
                        appVertical = appVertical,
                        appTextAlign = appTextAlign,
                        weight = weights.apps,
                        onAppClick = onAppClick,
                        onDraggingGlobalChanged = onDraggingGlobalChanged,
                        onShowAppPicker = onShowAppPicker,
                        onPersistHomeAppOrder = onPersistHomeAppOrder,
                    )
                }
                if (bothEnabled) {
                    HomeSectionDivider(sidePaddingDp = state.homeSidePaddingDp)
                }
                if (clockEnabled) {
                    HomeClockSection(
                        state = state,
                        clockStateFlow = clockStateFlow,
                        clockAlign = clockAlign,
                        clockVertical = clockVertical,
                        clockTextAlign = clockTextAlign,
                        weight = weights.clock,
                        onClockClick = onClockClick,
                        onDateClick = onDateClick,
                        onScreenTimeClick = onScreenTimeClick,
                        onShowAppPicker = onShowAppPicker,
                    )
                }
            } else {
                if (clockEnabled) {
                    HomeClockSection(
                        state = state,
                        clockStateFlow = clockStateFlow,
                        clockAlign = clockAlign,
                        clockVertical = clockVertical,
                        clockTextAlign = clockTextAlign,
                        weight = weights.clock,
                        onClockClick = onClockClick,
                        onDateClick = onDateClick,
                        onScreenTimeClick = onScreenTimeClick,
                        onShowAppPicker = onShowAppPicker,
                    )
                }
                if (bothEnabled) {
                    HomeSectionDivider(sidePaddingDp = state.homeSidePaddingDp)
                }
                if (appsEnabled) {
                    HomeAppsSection(
                        state = state,
                        clockStateFlow = clockStateFlow,
                        appAlign = appAlign,
                        appVertical = appVertical,
                        appTextAlign = appTextAlign,
                        weight = weights.apps,
                        onAppClick = onAppClick,
                        onDraggingGlobalChanged = onDraggingGlobalChanged,
                        onShowAppPicker = onShowAppPicker,
                        onPersistHomeAppOrder = onPersistHomeAppOrder,
                    )
                }
            }
        }

        HomeEdgeExclusionStrips(
            left = showLeftExclusion,
            right = showRightExclusion,
        )
    }
}

@Composable
private fun HomeSectionDivider(sidePaddingDp: Float) {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = sidePaddingDp.dp),
        thickness = VoidDimens.hairlineDividerThickness,
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = VoidAlpha.homeDivider),
    )
}

@Composable
private fun ColumnScope.HomeClockSection(
    state: MainUiState,
    clockStateFlow: StateFlow<HomeClockState>?,
    clockAlign: Alignment.Horizontal,
    clockVertical: Arrangement.Vertical,
    clockTextAlign: TextAlign,
    weight: Float,
    onClockClick: () -> Unit,
    onDateClick: () -> Unit,
    onScreenTimeClick: () -> Unit,
    onShowAppPicker: () -> Unit,
) {
    val clockColor = remember(state.clockColor) { HomeColor.parse(state.clockColor) }
    val clockBase = clockColor.resolve()
    val typography = MaterialTheme.typography
    val clockTextStyle =
        remember(typography, state.clockSizeScale, state.showSeconds, state.clockFontWeight) {
            HomeStyle.clockStyle(
                typography = typography,
                sizeScale = state.clockSizeScale,
                showSeconds = state.showSeconds,
                weight = state.clockFontWeight,
            )
        }
    val dateTextStyle =
        remember(typography, state.dateSizeScale) {
            HomeStyle.dateStyle(typography, state.dateSizeScale)
        }
    val screenTimeTextStyle =
        remember(typography, state.screenTimeSizeScale) {
            HomeStyle.screenTimeStyle(typography, state.screenTimeSizeScale)
        }

    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .weight(weight)
                .clipToBounds(),
    ) {
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onLongPress = { onShowAppPicker() },
                        )
                    },
        )
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .align(
                        when (clockVertical) {
                            Arrangement.Top -> Alignment.TopCenter
                            Arrangement.Bottom -> Alignment.BottomCenter
                            else -> Alignment.Center
                        },
                    ).padding(horizontal = state.homeSidePaddingDp.dp, vertical = VoidDimens.sectionSpacing),
            horizontalAlignment = clockAlign,
            verticalArrangement = Arrangement.spacedBy(VoidDimens.compactSpacing),
        ) {
            if (state.showClock) {
                HomeClockText(
                    clockStateFlow = clockStateFlow,
                    fallbackTime = state.currentTime,
                    style = clockTextStyle,
                    color = clockBase.copy(alpha = state.clockOpacity),
                    textAlign = clockTextAlign,
                    onClick = onClockClick,
                )
            }

            if (state.showDate) {
                HomeDateText(
                    clockStateFlow = clockStateFlow,
                    fallbackDate = state.currentDate,
                    style = dateTextStyle,
                    color = clockBase.copy(alpha = VoidAlpha.homeDate * state.clockOpacity),
                    textAlign = clockTextAlign,
                    onClick = onDateClick,
                )
            }

            if (state.showScreenTime) {
                val screenTimeBase =
                    if (clockColor == HomeColor.Default) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        clockBase
                    }
                HomeScreenTimeText(
                    clockStateFlow = clockStateFlow,
                    fallbackScreenTime = state.screenTime,
                    style = screenTimeTextStyle,
                    color = screenTimeBase.copy(alpha = VoidAlpha.homeScreenTime * state.clockOpacity),
                    textAlign = clockTextAlign,
                    onClick = onScreenTimeClick,
                )
            }
        }
    }
}

@Composable
private fun HomeClockText(
    clockStateFlow: StateFlow<HomeClockState>?,
    fallbackTime: String,
    style: androidx.compose.ui.text.TextStyle,
    color: androidx.compose.ui.graphics.Color,
    textAlign: TextAlign,
    onClick: () -> Unit,
) {
    val currentTime =
        if (clockStateFlow != null) {
            val clockState = clockStateFlow.collectAsStateWithLifecycle()
            remember(clockState) { derivedStateOf { clockState.value.currentTime } }.value
        } else {
            fallbackTime
        }
    Text(
        text = currentTime,
        style = style,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        color = color,
        textAlign = textAlign,
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@Composable
private fun HomeDateText(
    clockStateFlow: StateFlow<HomeClockState>?,
    fallbackDate: String,
    style: androidx.compose.ui.text.TextStyle,
    color: androidx.compose.ui.graphics.Color,
    textAlign: TextAlign,
    onClick: () -> Unit,
) {
    val currentDate =
        if (clockStateFlow != null) {
            val clockState = clockStateFlow.collectAsStateWithLifecycle()
            remember(clockState) { derivedStateOf { clockState.value.currentDate } }.value
        } else {
            fallbackDate
        }
    val locale = LocalLocale.current.platformLocale
    Text(
        text = currentDate.uppercase(locale),
        style = style,
        color = color,
        textAlign = textAlign,
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@Composable
private fun HomeScreenTimeText(
    clockStateFlow: StateFlow<HomeClockState>?,
    fallbackScreenTime: String,
    style: androidx.compose.ui.text.TextStyle,
    color: androidx.compose.ui.graphics.Color,
    textAlign: TextAlign,
    onClick: () -> Unit,
) {
    val screenTime =
        if (clockStateFlow != null) {
            val clockState = clockStateFlow.collectAsStateWithLifecycle()
            remember(clockState) { derivedStateOf { clockState.value.screenTime } }.value
        } else {
            fallbackScreenTime
        }
    if (screenTime.isBlank()) return
    val locale = LocalLocale.current.platformLocale
    Text(
        text = screenTime.uppercase(locale),
        style = style,
        color = color,
        textAlign = textAlign,
        modifier =
            Modifier
                .padding(top = VoidDimens.screenTimeTopPadding)
                .clickable(onClick = onClick),
    )
}

@Composable
private fun ColumnScope.HomeAppsSection(
    state: MainUiState,
    clockStateFlow: StateFlow<HomeClockState>?,
    appAlign: Alignment.Horizontal,
    appVertical: Alignment.Vertical,
    appTextAlign: TextAlign,
    weight: Float,
    onAppClick: (HomeApp) -> Unit,
    onDraggingGlobalChanged: (Boolean) -> Unit,
    onShowAppPicker: () -> Unit,
    onPersistHomeAppOrder: (List<HomeApp>) -> Unit,
) {
    val haptic: HapticFeedback = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val screenHeightDp = configuration.screenHeightDp
    val computedSpacing =
        remember(screenHeightDp, state.homeApps.size, state.appSpacingDp) {
            HomeStyle.appSpacingDp(screenHeightDp, state.homeApps.size, state.appSpacingDp)
        }
    val appColor = remember(state.homeAppsColor) { HomeColor.parse(state.homeAppsColor) }
    val appBase = appColor.resolve()
    val typography = MaterialTheme.typography
    val appLabelTextStyle =
        remember(typography, state.homeTextSizeScale, state.homeAppsFontWeight) {
            HomeStyle.appLabelStyle(
                typography = typography,
                sizeScale = state.homeTextSizeScale,
                weight = state.homeAppsFontWeight,
            )
        }

    val reorderList = remember { mutableStateListOf<HomeApp>() }
    var isDragging by remember { mutableStateOf(false) }
    var draggedKey by remember { mutableStateOf<HomeReorderHelper.ReorderKey?>(null) }
    var dragY by remember { mutableFloatStateOf(0f) }
    val itemHeights = remember { FloatArray(HomeAppsCap.MAX_SLOTS + 1) }
    val density = LocalDensity.current
    val spacingPx = with(density) { computedSpacing.dp.toPx() }

    fun homeAppKey(app: HomeApp): HomeReorderHelper.ReorderKey =
        HomeReorderHelper.ReorderKey(
            packageName = app.packageName,
            userString = app.userString,
            isShortcut = app.isShortcut,
            shortcutId = app.shortcutId,
        )

    // Non-snapshot holders so onDrag in the same frame as onDragStart sees the index.
    val liveDragIndex = remember { intArrayOf(-1) }
    val liveDragList = remember { mutableListOf<HomeApp>() }
    val liveDragKey = remember { arrayOfNulls<HomeReorderHelper.ReorderKey>(1) }

    fun resolveDraggedIndex(): Int {
        val key = liveDragKey[0] ?: draggedKey ?: return -1
        val list = if (liveDragList.isNotEmpty()) liveDragList else reorderList
        return list.indexOfFirst { homeAppKey(it) == key }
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

    fun commitReorder() {
        if (reorderList.isEmpty()) return
        onPersistHomeAppOrder(reorderList.toList())
    }

    fun handleDragDelta(deltaY: Float) {
        val fromKey = resolveDraggedIndex()
        val index =
            when {
                fromKey >= 0 -> fromKey
                liveDragIndex[0] >= 0 -> liveDragIndex[0]
                else -> -1
            }
        if (index < 0) return
        val previousIndex = index
        val workingList = if (liveDragList.isNotEmpty()) liveDragList.toList() else reorderList.toList()
        val (newList, newIndex, remaining) =
            HomeReorderHelper.applyDragCascade(
                list = workingList,
                draggedIndex = index,
                dragY = dragY + deltaY,
                itemHeights = itemHeights,
                keyOf = ::homeAppKey,
            )
        if (newIndex != previousIndex || newList != workingList) {
            reorderList.clear()
            reorderList.addAll(newList)
            liveDragList.clear()
            liveDragList.addAll(newList)
            liveDragIndex[0] = newIndex
            if (newIndex in newList.indices) {
                val movedKey = homeAppKey(newList[newIndex])
                draggedKey = movedKey
                liveDragKey[0] = movedKey
            }
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        dragY = remaining
    }

    val onDragDelta = rememberUpdatedState<(Float) -> Unit>(::handleDragDelta)
    val onDragEndLatest =
        rememberUpdatedState<() -> Unit> {
            commitReorder()
            isDragging = false
            draggedKey = null
            liveDragIndex[0] = -1
            liveDragKey[0] = null
            liveDragList.clear()
            dragY = 0f
            onDraggingGlobalChanged(false)
        }

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .weight(weight)
                .padding(horizontal = state.homeSidePaddingDp.dp, vertical = VoidDimens.rowSpacing),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clipToBounds(),
        ) {
            Box(
                modifier =
                    Modifier
                        .matchParentSize()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onLongPress = {
                                    if (isDragging) return@detectTapGestures
                                    onShowAppPicker()
                                },
                            )
                        },
            )
            val displayApps = if (isDragging) reorderList else state.homeApps

            val appArrangement =
                remember(computedSpacing, appVertical) {
                    Arrangement.spacedBy(computedSpacing.dp, appVertical)
                }

            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = VoidDimens.rowSpacing, bottom = VoidDimens.homeVerticalPadding),
                horizontalAlignment = appAlign,
                verticalArrangement = appArrangement,
            ) {
                displayApps.forEachIndexed { index, app ->
                    val itemKey = homeAppKey(app)
                    key(itemKey) {
                        val isThisDragged = isDragging && draggedKey == itemKey

                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .zIndex(if (isThisDragged) DRAG_ELEVATION_Z else 0f)
                                    .onGloballyPositioned { coords ->
                                        if (index in itemHeights.indices) {
                                            itemHeights[index] = coords.size.height.toFloat() + spacingPx
                                        }
                                    }.graphicsLayer {
                                        if (isThisDragged) {
                                            translationY = dragY
                                            scaleX = DRAG_SCALE_FACTOR
                                            scaleY = DRAG_SCALE_FACTOR
                                            alpha = VoidAlpha.homeDragged
                                        }
                                    },
                        ) {
                            Text(
                                text = app.label,
                                style = appLabelTextStyle,
                                color =
                                    when {
                                        isThisDragged -> MaterialTheme.colorScheme.primary
                                        isDragging -> appBase.copy(alpha = VoidAlpha.homeDimmed * state.homeAppsOpacity)
                                        else -> appBase.copy(alpha = state.homeAppsOpacity)
                                    },
                                textAlign = appTextAlign,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .pointerInput(itemKey) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    onDraggingGlobalChanged(true)
                                                    isDragging = true
                                                    reorderList.clear()
                                                    reorderList.addAll(state.homeApps)
                                                    liveDragList.clear()
                                                    liveDragList.addAll(state.homeApps)
                                                    draggedKey = itemKey
                                                    liveDragKey[0] = itemKey
                                                    liveDragIndex[0] =
                                                        liveDragList
                                                            .indexOfFirst { homeAppKey(it) == itemKey }
                                                            .let { resolved -> if (resolved >= 0) resolved else index }
                                                    dragY = 0f
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                },
                                                onDrag = { change, amount ->
                                                    change.consume()
                                                    onDragDelta.value(amount.y)
                                                },
                                                onDragEnd = {
                                                    onDragEndLatest.value()
                                                },
                                                onDragCancel = {
                                                    if (reorderList.isNotEmpty() && reorderList.toList() != state.homeApps) {
                                                        commitReorder()
                                                    }
                                                    isDragging = false
                                                    draggedKey = null
                                                    liveDragIndex[0] = -1
                                                    liveDragKey[0] = null
                                                    liveDragList.clear()
                                                    dragY = 0f
                                                    onDraggingGlobalChanged(false)
                                                },
                                            )
                                        }.then(
                                            if (!isDragging) {
                                                Modifier.clickable { onAppClick(app) }
                                            } else {
                                                Modifier
                                            },
                                        ).padding(vertical = VoidDimens.sectionSpacing),
                            )
                        }
                    }
                }
            }

            if (isDragging) {
                Text(
                    text = stringResource(R.string.home_reorder_release_hint),
                    style = MaterialTheme.typography.labelSmall,
                    // An instruction, so full variant color: at 40% small text fell under readable contrast.
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(bottom = VoidDimens.compactSpacing),
                )
            }
        }

        HomeFooterBlock(
            clockStateFlow = clockStateFlow,
            fallbackBatteryLevel = state.batteryLevel,
            alignment = appAlign,
            appTextAlign = appTextAlign,
        )
    }
}

// ── Sub-composables ──

@Composable
private fun HomeFooterBlock(
    clockStateFlow: StateFlow<HomeClockState>?,
    fallbackBatteryLevel: Int,
    alignment: Alignment.Horizontal,
    appTextAlign: TextAlign,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = VoidDimens.rowSpacing, bottom = VoidDimens.homeVerticalPadding),
        horizontalAlignment = alignment,
    ) {
        HomeBatteryText(
            clockStateFlow = clockStateFlow,
            fallbackBatteryLevel = fallbackBatteryLevel,
            appTextAlign = appTextAlign,
        )
    }
}

@Composable
private fun HomeBatteryText(
    clockStateFlow: StateFlow<HomeClockState>?,
    fallbackBatteryLevel: Int,
    appTextAlign: TextAlign,
) {
    val batteryLevel =
        if (clockStateFlow != null) {
            val clockState = clockStateFlow.collectAsStateWithLifecycle()
            remember(clockState) { derivedStateOf { clockState.value.batteryLevel } }.value
        } else {
            fallbackBatteryLevel
        }
    val typography = MaterialTheme.typography
    val batteryTextStyle = remember(typography) { HomeStyle.batteryStyle(typography) }
    Text(
        text = "$batteryLevel%",
        style = batteryTextStyle,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = VoidAlpha.homeBattery),
        textAlign = appTextAlign,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = VoidDimens.compactSpacing),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeAppPickerSheet(
    currentApps: ImmutableList<HomeApp>,
    maxApps: Int,
    onDismiss: () -> Unit,
    onHomeAppsChanged: () -> Unit,
) {
    val context = LocalContext.current
    val prefs = remember(context) { Prefs.get(context) }
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    val cachedApps by AppCacheManager.appCacheFlow.collectAsStateWithLifecycle()
    var fallbackApps by remember { mutableStateOf<List<AppModel>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }

    LaunchedEffect(cachedApps) {
        if (cachedApps.isEmpty() && fallbackApps.isEmpty()) {
            isLoading = true
            fallbackApps = withContext(Dispatchers.IO) { getAppsList(context, prefs) }
            isLoading = false
        } else if (cachedApps.isNotEmpty()) {
            isLoading = false
        }
    }

    val allApps = if (cachedApps.isNotEmpty()) cachedApps else fallbackApps

    val selectedApps = remember { mutableStateListOf<HomeApp>() }
    LaunchedEffect(currentApps) {
        selectedApps.clear()
        selectedApps.addAll(currentApps)
    }

    val selectedAppKeys by remember {
        derivedStateOf {
            selectedApps.mapTo(HashSet(selectedApps.size)) { homeAppIdentityKey(it) }.toImmutableSet()
        }
    }
    val filtered by remember {
        derivedStateOf {
            val needle = search.trim()
            val list =
                if (needle.isEmpty()) {
                    allApps
                } else {
                    allApps.filter { it.appLabel.contains(needle, ignoreCase = true) }
                }
            list.toImmutableList()
        }
    }

    fun persistDense(ordered: List<HomeApp>) {
        val resolvedCap =
            HomeAppsCap.resolve(
                hasMaxKey = true,
                maxValue = prefs.maxHomeApps,
                hasLegacyKey = false,
                legacyValue = HomeAppsCap.DEFAULT,
                filledSlots = ordered.count { it.packageName.isNotBlank() },
            )
        val cap = resolvedCap.coerceIn(1, HomeAppsCap.MAX_SLOTS)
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
                    shortcutId = app.shortcutId,
                )
            },
            cap,
        )
        onHomeAppsChanged()
    }

    val sheetShape =
        MaterialTheme.shapes.extraLargeIncreased.copy(
            bottomStart = CornerSize(0.dp),
            bottomEnd = CornerSize(0.dp),
        )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = sheetShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        HomeAppPickerSheetContent(
            selectedApps = selectedApps.toImmutableList(),
            selectedAppKeys = selectedAppKeys,
            filteredApps = filtered,
            maxApps = maxApps,
            isLoading = isLoading && allApps.isEmpty(),
            search = search,
            onSearchChange = { search = it },
            onRemoveApp = { app ->
                val targetKey = homeAppIdentityKey(app)
                val remaining = selectedApps.filterNot { homeAppIdentityKey(it) == targetKey }
                persistDense(remaining)
            },
            onAddApp = { appModel ->
                persistDense(
                    selectedApps.toList() +
                        HomeApp(
                            position = selectedApps.size + 1,
                            label = appModel.appLabel,
                            packageName = appModel.appPackage,
                            activityClassName = appModel.activityClassName,
                            userString = appModel.user.toString(),
                            isShortcut = false,
                            shortcutId = "",
                        ),
                )
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun HomeAppPickerSheetContent(
    selectedApps: ImmutableList<HomeApp>,
    selectedAppKeys: ImmutableSet<String>,
    filteredApps: ImmutableList<AppModel>,
    maxApps: Int,
    isLoading: Boolean,
    search: String,
    onSearchChange: (String) -> Unit,
    onRemoveApp: (HomeApp) -> Unit,
    onAddApp: (AppModel.App) -> Unit,
    modifier: Modifier = Modifier,
) {
    val addLabel = stringResource(R.string.home_apps_add_action)
    val onHomeLabel = stringResource(R.string.home_apps_on_home)
    val itemKeys = remember(filteredApps) { uniqueAppKeys(filteredApps, prefix = "lib") }
    val itemColors =
        ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledTrailingContentColor = MaterialTheme.colorScheme.primary,
        )

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .fillMaxHeight(APP_PICKER_MAX_HEIGHT_FRACTION)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = VoidDimens.screenPadding),
    ) {
        Text(
            text = stringResource(R.string.home_apps_picker_title),
            style = MaterialTheme.typography.titleLargeEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = VoidDimens.rowSpacing),
        )
        Text(
            text = stringResource(R.string.home_apps_selected_count, selectedApps.size, maxApps),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = VoidDimens.compactSpacing, bottom = VoidDimens.rowSpacing),
        )
        if (selectedApps.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(VoidDimens.rowSpacing),
                verticalArrangement = Arrangement.spacedBy(VoidDimens.rowSpacing),
            ) {
                selectedApps.forEach { app ->
                    InputChip(
                        selected = true,
                        onClick = { onRemoveApp(app) },
                        label = {
                            Text(
                                text = app.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        trailingIcon = {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.remove),
                                modifier = Modifier.size(InputChipDefaults.IconSize),
                            )
                        },
                        shape = MaterialTheme.shapes.extraLarge,
                    )
                }
            }
            Spacer(modifier = Modifier.height(VoidDimens.rowSpacing))
        }
        VoidSearchField(
            query = search,
            onQueryChange = onSearchChange,
            hint = stringResource(R.string.search_apps_to_add),
            clearDescription = stringResource(R.string.font_search_clear),
        )
        Spacer(modifier = Modifier.height(VoidDimens.rowSpacing))
        if (isLoading) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                LoadingIndicator()
            }
        } else {
            val listState = rememberLazyListState()
            if (listState.canScrollBackward) {
                VoidSectionDivider()
            }
            LazyColumn(
                state = listState,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
                verticalArrangement = Arrangement.spacedBy(VoidDimens.segmentGap),
                contentPadding = PaddingValues(bottom = VoidDimens.sectionBottomSpacer),
            ) {
                itemsIndexed(
                    items = filteredApps,
                    key = { index, _ -> itemKeys[index] },
                    contentType = { _, _ -> "home_picker_app" },
                ) { index, app ->
                    val isOnHome = appModelIdentityKey(app) in selectedAppKeys
                    val appModel = app as? AppModel.App
                    val canAdd = !isOnHome && selectedApps.size < maxApps && appModel != null
                    SegmentedListItem(
                        onClick = {
                            if (canAdd) {
                                onAddApp(appModel)
                            }
                        },
                        enabled = canAdd,
                        shapes = ListItemDefaults.segmentedShapes(index, filteredApps.size),
                        colors = itemColors,
                        trailingContent =
                            when {
                                isOnHome -> {
                                    {
                                        Icon(
                                            Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                selectedApps.size < maxApps -> {
                                    {
                                        Icon(
                                            Icons.Outlined.Add,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                else -> null
                            },
                        modifier =
                            Modifier.semantics {
                                if (canAdd) onClick(label = addLabel, action = null)
                                if (isOnHome) stateDescription = onHomeLabel
                            },
                    ) {
                        Text(
                            text = app.appLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color =
                                if (isOnHome) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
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
private fun homeSwipeSettings(
    state: MainUiState,
    prefs: Prefs,
): HomeSwipeSettings =
    homeSwipeSettings(
        state = state,
        leftAppPackage = prefs.leftSwipeAppPackage,
        rightAppPackage = prefs.rightSwipeAppPackage,
        flags =
            SwipeFeatureFlags(
                notes = prefs.enableNotes,
                widgets = prefs.enableWidgets,
                notificationSummary = prefs.enableNotificationSummary,
            ),
    )

/** [homeSwipeSettings] with the preferences already read, so the mapping itself can be unit tested. */
internal fun homeSwipeSettings(
    state: MainUiState,
    leftAppPackage: String,
    rightAppPackage: String,
    flags: SwipeFeatureFlags,
): HomeSwipeSettings =
    HomeSwipeSettings(
        gesturesEnabled = state.enableGestures,
        swipeDownEnabled = state.enableSwipeDownNotifications,
        leftAction = state.leftSwipeAction,
        rightAction = state.rightSwipeAction,
        leftAppPackage = leftAppPackage,
        rightAppPackage = rightAppPackage,
        flags = flags,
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
    onLaunchApp: (packageName: String, enterFrom: PanelEdge) -> Boolean,
): Boolean {
    when (target) {
        is SwipeTarget.Panel ->
            when (target.route) {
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

// ── Previews ──

private fun previewHomeApps(): List<HomeApp> =
    listOf(
        HomeApp(1, "Phone", "com.android.dialer", null, "0"),
        HomeApp(2, "Messages", "com.android.messaging", null, "0"),
        HomeApp(3, "Camera", "com.android.camera", null, "0"),
        HomeApp(4, "Browser", "com.android.browser", null, "0"),
    )

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun HomeScreenClockFirstPreview() {
    VoidAppTheme(dynamicColor = false) {
        HomeScreenContent(
            state =
                MainUiState(
                    currentTime = "10:08",
                    currentDate = "SUN, 13 DEC",
                    screenTime = "Screen time: 2h 15m",
                    batteryLevel = 84,
                    homeApps = previewHomeApps(),
                    homeSectionOrder = "clock_first",
                ),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun HomeScreenAppsFirstPreview() {
    VoidAppTheme(dynamicColor = false) {
        HomeScreenContent(
            state =
                MainUiState(
                    currentTime = "10:08",
                    currentDate = "SUN, 13 DEC",
                    screenTime = "Screen time: 2h 15m",
                    batteryLevel = 84,
                    homeApps = previewHomeApps(),
                    homeSectionOrder = "apps_first",
                ),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF1C1C1C)
@Composable
private fun HomeAppPickerSheetContentPreview() {
    val user = android.os.Process.myUserHandle()
    val sampleApps =
        persistentListOf(
            AppModel.App("Browser", null, "com.android.browser", null, user = user),
            AppModel.App("Calculator", null, "com.android.calculator2", null, user = user),
            AppModel.App("Camera", null, "com.android.camera", null, user = user),
            AppModel.App("Messages", null, "com.android.messaging", null, user = user),
            AppModel.App("Phone", null, "com.android.dialer", null, user = user),
        )
    VoidAppTheme(dynamicColor = false) {
        val previewSelected =
            persistentListOf(
                HomeApp(1, "Phone", "com.android.dialer", null, user.toString()),
                HomeApp(2, "Messages", "com.android.messaging", null, user.toString()),
            )
        HomeAppPickerSheetContent(
            selectedApps = previewSelected,
            selectedAppKeys = previewSelected.map { homeAppIdentityKey(it) }.toImmutableSet(),
            filteredApps = sampleApps,
            maxApps = 6,
            isLoading = false,
            search = "",
            onSearchChange = {},
            onRemoveApp = {},
            onAddApp = {},
        )
    }
}
