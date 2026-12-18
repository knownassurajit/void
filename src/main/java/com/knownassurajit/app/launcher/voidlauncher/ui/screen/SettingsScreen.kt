package com.knownassurajit.app.launcher.voidlauncher.ui.screen

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.view.Gravity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Accessibility
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.AppSettingsAlt
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Brightness4
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatLineSpacing
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.HorizontalSplit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.SortByAlpha
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.material.icons.outlined.SwipeDown
import androidx.compose.material.icons.outlined.SwipeLeft
import androidx.compose.material.icons.outlined.SwipeRight
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Timelapse
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VerticalAlignCenter
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.WidthNormal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.knownassurajit.app.launcher.voidlauncher.BuildConfig
import com.knownassurajit.app.launcher.voidlauncher.LocalFixedStatusBarHeight
import com.knownassurajit.app.launcher.voidlauncher.MainUiState
import com.knownassurajit.app.launcher.voidlauncher.R
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs.SwipeAction
import com.knownassurajit.app.launcher.voidlauncher.data.font.FontAvailability
import com.knownassurajit.app.launcher.voidlauncher.data.font.FontCatalog
import com.knownassurajit.app.launcher.voidlauncher.data.font.FontCoverage
import com.knownassurajit.app.launcher.voidlauncher.data.font.fontAvailability
import com.knownassurajit.app.launcher.voidlauncher.data.font.stateOf
import com.knownassurajit.app.launcher.voidlauncher.helper.FeatureAvailability
import com.knownassurajit.app.launcher.voidlauncher.helper.FontRepository
import com.knownassurajit.app.launcher.voidlauncher.helper.HomeLayoutHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.PrivateSpaceHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.WidgetGrid
import com.knownassurajit.app.launcher.voidlauncher.helper.WidgetLayoutHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.getApplicationInfoCompat
import com.knownassurajit.app.launcher.voidlauncher.helper.queryIntentActivitiesCompat
import com.knownassurajit.app.launcher.voidlauncher.ui.components.FontPicker
import com.knownassurajit.app.launcher.voidlauncher.ui.components.HomePreviewContent
import com.knownassurajit.app.launcher.voidlauncher.ui.components.ScaledScreenPreview
import com.knownassurajit.app.launcher.voidlauncher.ui.components.SettingActionItem
import com.knownassurajit.app.launcher.voidlauncher.ui.components.SettingChoiceItem
import com.knownassurajit.app.launcher.voidlauncher.ui.components.SettingColorItem
import com.knownassurajit.app.launcher.voidlauncher.ui.components.SettingCounterItem
import com.knownassurajit.app.launcher.voidlauncher.ui.components.SettingSliderItem
import com.knownassurajit.app.launcher.voidlauncher.ui.components.SettingToggleItem
import com.knownassurajit.app.launcher.voidlauncher.ui.components.SettingsGroupHeader
import com.knownassurajit.app.launcher.voidlauncher.ui.components.SettingsPreviewPane
import com.knownassurajit.app.launcher.voidlauncher.ui.components.SettingsPreviewTarget
import com.knownassurajit.app.launcher.voidlauncher.ui.components.SettingsSection
import com.knownassurajit.app.launcher.voidlauncher.ui.components.VoidSearchField
import com.knownassurajit.app.launcher.voidlauncher.ui.components.screenBackSwipe
import com.knownassurajit.app.launcher.voidlauncher.ui.components.weightLabelRes
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.HomeColor
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.HomeStyle
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.LocalContentSwipeToBack
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.NavMotion
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.PanelEdge
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidAppTheme
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidDimens
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.font.rememberFontResolution
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.rememberVoidMotionScheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt
import android.provider.Settings as AndroidSettings

private const val TAG = "SettingsScreen"
private const val HOME_PREVIEW_CARD_SCALE = 0.42f
private const val TRANSITION_SLIDE_FRACTION = 4
private const val APP_PICKER_HEIGHT_FRACTION = 0.88f
private const val WIDGET_GRID_CONNECTED_MAX_OPTIONS = 5

val LocalSettingsPrefs = staticCompositionLocalOf<Prefs> { error("LocalSettingsPrefs missing") }

/** A section's rows; each becomes one segment of its [SettingsSection]. */
private typealias SettingRows = MutableList<@Composable () -> Unit>

/** Top-level functional categories for settings navigation. */
enum class SettingsCategory {
    APPEARANCE,
    HOME_SCREEN,
    APP_DRAWER,
    GESTURES,
    PANELS,
    PERMISSIONS,
    ABOUT,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { Prefs.get(context) }

    var maxHomeApps by remember { mutableIntStateOf(prefs.maxHomeApps) }
    var showClock by remember { mutableStateOf(prefs.showClockWidget) }
    var showDate by remember { mutableStateOf(prefs.showDateWidget) }
    var clockHorizontalAlignment by remember { mutableIntStateOf(prefs.clockAlignment) }
    var clockVerticalAlignment by remember { mutableIntStateOf(prefs.clockVerticalAlignment) }
    var appHorizontalAlignment by remember { mutableIntStateOf(prefs.homeAlignment) }
    var appVerticalAlignment by remember { mutableIntStateOf(prefs.homeVerticalAlignment) }
    var showScreenTime by remember { mutableStateOf(prefs.showScreenTimeWidget) }
    var showAppScreenTime by remember { mutableStateOf(prefs.showAppScreenTime) }
    var autoShowKeyboard by remember { mutableStateOf(prefs.autoShowKeyboard) }
    var showAlphabetCategories by remember { mutableStateOf(prefs.showAlphabetCategories) }
    var showStatusBar by remember { mutableStateOf(prefs.showStatusBar) }
    var homeTextSize by remember { mutableFloatStateOf(prefs.homeTextSizeScale) }
    var drawerTextSize by remember { mutableFloatStateOf(prefs.appDrawerTextSizeScale) }
    var appSpacing by remember { mutableFloatStateOf(prefs.appSpacingDp) }
    var leftSwipeAction by remember { mutableStateOf(prefs.leftSwipeAction) }
    var rightSwipeAction by remember { mutableStateOf(prefs.rightSwipeAction) }
    var leftSwipeApp by remember { mutableStateOf(prefs.leftSwipeAppPackage) }
    var rightSwipeApp by remember { mutableStateOf(prefs.rightSwipeAppPackage) }
    var clockSectionWeight by remember { mutableFloatStateOf(prefs.clockSectionWeight) }
    var clockSizeScale by remember { mutableFloatStateOf(prefs.clockSizeScale) }
    var dateSizeScale by remember { mutableFloatStateOf(prefs.dateSizeScale) }
    var screenTimeSizeScale by remember { mutableFloatStateOf(prefs.screenTimeSizeScale) }
    var showHomeApps by remember { mutableStateOf(prefs.showHomeApps) }
    var homeSectionOrder by remember { mutableStateOf(prefs.homeSectionOrder) }
    var privateSpaceEnabled by remember { mutableStateOf(prefs.privateSpaceEnabled) }
    var privateSpaceIconColor by remember { mutableStateOf(prefs.privateSpaceIconColor) }
    val snackbarHostState = remember { SnackbarHostState() }
    var showAppPicker by remember { mutableStateOf<String?>(null) }
    var showDeveloperInfo by remember { mutableStateOf(false) }
    var appFont by remember { mutableStateOf(prefs.appFont) }
    var showFontPicker by remember { mutableStateOf(false) }
    var use24HourClock by remember { mutableStateOf(prefs.use24HourClock) }
    var showSeconds by remember { mutableStateOf(prefs.showClockSeconds) }
    var activePreviewTarget by remember { mutableStateOf<SettingsPreviewTarget?>(null) }
    var clockOpacity by remember { mutableFloatStateOf(prefs.clockOpacity) }
    var homeAppsOpacity by remember { mutableFloatStateOf(prefs.homeAppsOpacity) }
    var clockColor by remember { mutableStateOf(prefs.clockColor) }
    var homeAppsColor by remember { mutableStateOf(prefs.homeAppsColor) }
    var clockFontWeight by remember { mutableIntStateOf(prefs.clockFontWeight) }
    var homeAppsFontWeight by remember { mutableIntStateOf(prefs.homeAppsFontWeight) }
    var homeSidePadding by remember { mutableFloatStateOf(prefs.homeSidePaddingDp) }

    var enableGestures by remember { mutableStateOf(prefs.enableGestures) }
    var enableSwipeDownNotifications by remember { mutableStateOf(prefs.enableSwipeDownNotifications) }
    var enableSummary by remember { mutableStateOf(prefs.enableNotificationSummary) }
    var enableWidgets by remember { mutableStateOf(prefs.enableWidgets) }
    var enableNotes by remember { mutableStateOf(prefs.enableNotes) }
    var notesTitleAlignment by remember { mutableIntStateOf(prefs.notesTitleAlignment) }
    var widgetGridColumns by remember { mutableIntStateOf(prefs.widgetGridColumns) }
    var widgetGridRowHeightDp by remember { mutableIntStateOf(prefs.widgetGridRowHeightDp) }
    var widgetGridSpacingDp by remember { mutableIntStateOf(prefs.widgetGridSpacingDp) }
    var baselineGridColumns by remember { mutableIntStateOf(prefs.widgetGridColumns) }
    var baselineWidgetPlacements by remember { mutableStateOf(snapshotWidgetPlacements(prefs, prefs.widgetGridColumns)) }
    var animationSpeed by remember { mutableStateOf(prefs.animationSpeed) }
    var contentSwipeToBack by remember { mutableStateOf(prefs.contentSwipeToBack) }
    var privateSpacePlacement by remember { mutableStateOf(prefs.privateSpacePlacement) }
    var searchQuery by remember { mutableStateOf("") }
    var currentCategory by rememberSaveable { mutableStateOf<SettingsCategory?>(null) }

    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val currentCols = prefs.widgetGridColumns
        widgetGridColumns = currentCols
        widgetGridRowHeightDp = prefs.widgetGridRowHeightDp
        widgetGridSpacingDp = prefs.widgetGridSpacingDp
        baselineGridColumns = currentCols
        baselineWidgetPlacements = snapshotWidgetPlacements(prefs, currentCols)
    }

    val isPrivateSpaceConfigured = remember(context) { PrivateSpaceHelper.getPrivateSpaceProfile(context) != null }
    val privateSpaceAvailable = remember(context) { FeatureAvailability.isPrivateSpaceAvailable(context) }

    if (showDeveloperInfo) {
        DeveloperInfoDialog(
            onDismiss = { showDeveloperInfo = false },
            onOpenAuthor = {
                context.startSafely(Intent(Intent.ACTION_VIEW, "https://www.linkedin.com/in/knownassurajit/".toUri()))
            },
            onOpenRepository = {
                context.startSafely(Intent(Intent.ACTION_VIEW, "https://github.com/knownassurajit/void".toUri()))
            },
        )
    }

    val previewState =
        remember(
            showClock,
            showDate,
            showScreenTime,
            showHomeApps,
            maxHomeApps,
            clockHorizontalAlignment,
            clockVerticalAlignment,
            appHorizontalAlignment,
            appVerticalAlignment,
            clockSectionWeight,
            clockSizeScale,
            dateSizeScale,
            screenTimeSizeScale,
            homeSectionOrder,
            homeTextSize,
            drawerTextSize,
            appSpacing,
            appFont,
            use24HourClock,
            showSeconds,
            clockOpacity,
            homeAppsOpacity,
            clockColor,
            homeAppsColor,
            clockFontWeight,
            homeAppsFontWeight,
            homeSidePadding,
        ) {
            MainUiState(
                showClock = showClock,
                showDate = showDate,
                showScreenTime = showScreenTime,
                showHomeApps = showHomeApps,
                homeAppsCount = maxHomeApps,
                clockHorizontalAlignment = clockHorizontalAlignment,
                clockVerticalAlignment = clockVerticalAlignment,
                appHorizontalAlignment = appHorizontalAlignment,
                appVerticalAlignment = appVerticalAlignment,
                clockSectionWeight = clockSectionWeight,
                clockSizeScale = clockSizeScale,
                dateSizeScale = dateSizeScale,
                screenTimeSizeScale = screenTimeSizeScale,
                homeSectionOrder = homeSectionOrder,
                homeTextSizeScale = homeTextSize,
                appDrawerTextSizeScale = drawerTextSize,
                appSpacingDp = appSpacing,
                appFont = appFont,
                use24HourClock = use24HourClock,
                showSeconds = showSeconds,
                clockOpacity = clockOpacity,
                homeAppsOpacity = homeAppsOpacity,
                clockColor = clockColor,
                homeAppsColor = homeAppsColor,
                clockFontWeight = clockFontWeight,
                homeAppsFontWeight = homeAppsFontWeight,
                homeSidePaddingDp = homeSidePadding,
            )
        }
    val holdHome: (Boolean) -> Unit =
        remember { { holding -> activePreviewTarget = if (holding) SettingsPreviewTarget.HOME else null } }
    val holdDrawer: (Boolean) -> Unit =
        remember { { holding -> activePreviewTarget = if (holding) SettingsPreviewTarget.DRAWER else null } }

    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = searchQuery.isNotBlank() || currentCategory != null,
        onBackCompleted = {
            if (searchQuery.isNotBlank()) searchQuery = "" else currentCategory = null
        },
    )

    val onShowStatusBarChange: (Boolean) -> Unit = {
        showStatusBar = it
        prefs.showStatusBar = it
    }
    val onAnimationSpeedChange: (String) -> Unit = {
        animationSpeed = it
        prefs.animationSpeed = it
    }
    val onShowClockChange: (Boolean) -> Unit = {
        showClock = it
        prefs.showClockWidget = it
    }
    val onShowDateChange: (Boolean) -> Unit = {
        showDate = it
        prefs.showDateWidget = it
    }
    val onShowHomeAppsChange: (Boolean) -> Unit = {
        showHomeApps = it
        prefs.showHomeApps = it
    }
    val onHomeSectionOrderChange: (String) -> Unit = {
        homeSectionOrder = it
        prefs.homeSectionOrder = it
    }
    val onClockSectionWeightChange: (Float) -> Unit = {
        clockSectionWeight = it
        prefs.clockSectionWeight = it
    }
    val onHomeSidePaddingChange: (Float) -> Unit = {
        homeSidePadding = it
        prefs.homeSidePaddingDp = it
    }
    val onShowScreenTimeChange: (Boolean) -> Unit = {
        showScreenTime = it
        prefs.showScreenTimeWidget = it
    }
    val onShowAppScreenTimeChange: (Boolean) -> Unit = {
        showAppScreenTime = it
        prefs.showAppScreenTime = it
    }
    val onScreenTimeSizeScaleChange: (Float) -> Unit = {
        screenTimeSizeScale = it
        prefs.screenTimeSizeScale = it
    }
    val onUse24HourClockChange: (Boolean) -> Unit = {
        use24HourClock = it
        prefs.use24HourClock = it
    }
    val onShowSecondsChange: (Boolean) -> Unit = {
        showSeconds = it
        prefs.showClockSeconds = it
    }
    val onClockHorizontalAlignmentChange: (Int) -> Unit = {
        clockHorizontalAlignment = it
        prefs.clockAlignment = it
    }
    val onClockVerticalAlignmentChange: (Int) -> Unit = {
        clockVerticalAlignment = it
        prefs.clockVerticalAlignment = it
    }
    val onClockSizeScaleChange: (Float) -> Unit = {
        clockSizeScale = it
        prefs.clockSizeScale = it
    }
    val onDateSizeScaleChange: (Float) -> Unit = {
        dateSizeScale = it
        prefs.dateSizeScale = it
    }
    val onClockFontWeightChange: (Int) -> Unit = {
        clockFontWeight = it
        prefs.clockFontWeight = it
    }
    val onClockColorChange: (String) -> Unit = {
        clockColor = it
        prefs.clockColor = it
    }
    val onClockOpacityChange: (Float) -> Unit = {
        clockOpacity = it
        prefs.clockOpacity = it
    }
    val onMaxHomeAppsChange: (Int) -> Unit = {
        maxHomeApps = it
        prefs.maxHomeApps = it
    }
    val onAppHorizontalAlignmentChange: (Int) -> Unit = {
        appHorizontalAlignment = it
        prefs.homeAlignment = it
    }
    val onAppVerticalAlignmentChange: (Int) -> Unit = {
        appVerticalAlignment = it
        prefs.homeVerticalAlignment = it
    }
    val onAppSpacingChange: (Float) -> Unit = {
        appSpacing = it
        prefs.appSpacingDp = it
    }
    val onHomeTextSizeChange: (Float) -> Unit = {
        homeTextSize = it
        prefs.homeTextSizeScale = it
    }
    val onHomeAppsFontWeightChange: (Int) -> Unit = {
        homeAppsFontWeight = it
        prefs.homeAppsFontWeight = it
    }
    val onHomeAppsColorChange: (String) -> Unit = {
        homeAppsColor = it
        prefs.homeAppsColor = it
    }
    val onHomeAppsOpacityChange: (Float) -> Unit = {
        homeAppsOpacity = it
        prefs.homeAppsOpacity = it
    }
    val onShowAlphabetCategoriesChange: (Boolean) -> Unit = {
        showAlphabetCategories = it
        prefs.showAlphabetCategories = it
    }
    val onAutoShowKeyboardChange: (Boolean) -> Unit = {
        autoShowKeyboard = it
        prefs.autoShowKeyboard = it
    }
    val onDrawerTextSizeChange: (Float) -> Unit = {
        drawerTextSize = it
        prefs.appDrawerTextSizeScale = it
    }
    val onPrivateSpaceEnabledChange: (Boolean) -> Unit = {
        privateSpaceEnabled = it
        prefs.privateSpaceEnabled = it
    }
    val onPrivateSpacePlacementChange: (String) -> Unit = {
        privateSpacePlacement = it
        prefs.privateSpacePlacement = it
    }
    val onPrivateSpaceIconColorChange: (String) -> Unit = {
        privateSpaceIconColor = it
        prefs.privateSpaceIconColor = it
    }
    val onEnableGesturesChange: (Boolean) -> Unit = {
        enableGestures = it
        prefs.enableGestures = it
    }
    val onEnableSwipeDownNotificationsChange: (Boolean) -> Unit = {
        enableSwipeDownNotifications = it
        prefs.enableSwipeDownNotifications = it
    }
    val onLeftSwipeActionChange: (String) -> Unit = {
        leftSwipeAction = it
        prefs.leftSwipeAction = it
        if (it == SwipeAction.APP) showAppPicker = "left"
    }
    val onRightSwipeActionChange: (String) -> Unit = {
        rightSwipeAction = it
        prefs.rightSwipeAction = it
        if (it == SwipeAction.APP) showAppPicker = "right"
    }
    val onContentSwipeToBackChange: (Boolean) -> Unit = {
        contentSwipeToBack = it
        prefs.contentSwipeToBack = it
    }
    val onEnableSummaryChange: (Boolean) -> Unit = {
        enableSummary = it
        prefs.enableNotificationSummary = it
    }
    val onEnableWidgetsChange: (Boolean) -> Unit = {
        enableWidgets = it
        prefs.enableWidgets = it
    }
    val onEnableNotesChange: (Boolean) -> Unit = {
        enableNotes = it
        prefs.enableNotes = it
    }
    val onNotesTitleAlignmentChange: (Int) -> Unit = {
        notesTitleAlignment = it
        prefs.notesTitleAlignment = it
    }
    val onWidgetGridConfigChange: (WidgetLayoutHelper.GridConfig) -> Unit = { next ->
        val coerced = next.coerceForWidth(screenWidthDp, VoidDimens.screenPadding.value)
        val previousCols = widgetGridColumns
        widgetGridColumns = coerced.columns
        widgetGridRowHeightDp = coerced.rowHeightDp
        widgetGridSpacingDp = coerced.spacingDp
        prefs.widgetGridConfig = coerced
        if (coerced.columns != previousCols && baselineWidgetPlacements.isNotEmpty()) {
            val rescaled = WidgetGrid.rescalePlacements(baselineWidgetPlacements, baselineGridColumns, coerced.columns)
            val rescaledKeys = rescaled.mapTo(HashSet()) { it.key }
            val otherSpans = prefs.widgetSpans.filterNot { WidgetLayoutHelper.parseSpan(it, coerced.columns)?.first in rescaledKeys }
            val otherPositions = prefs.widgetPositions.filterNot { WidgetGrid.parseCell(it)?.first in rescaledKeys }
            val encodedSpans = otherSpans.toSet() + rescaled.map { WidgetLayoutHelper.encodeSpan(it.key, it.span) }
            val encodedPositions = otherPositions.toSet() + rescaled.map { WidgetGrid.encodeCell(it.key, it.cell) }
            prefs.saveWidgetLayout(encodedSpans, encodedPositions)
        }
    }

    val searchIndex = rememberSettingsSearchIndex(privateSpaceAvailable)
    val motion = rememberVoidMotionScheme(animationSpeed)

    CompositionLocalProvider(LocalSettingsPrefs provides prefs) {
        Box(
            modifier =
                Modifier
                    .padding(top = LocalFixedStatusBarHeight.current)
                    .navigationBarsPadding()
                    .imePadding()
                    .screenBackSwipe(
                        onBack = {
                            when {
                                showFontPicker -> showFontPicker = false
                                searchQuery.isNotBlank() -> searchQuery = ""
                                currentCategory != null -> currentCategory = null
                                else -> onBack()
                            }
                        },
                        enabled = LocalContentSwipeToBack.current && !showFontPicker,
                    ),
        ) {
            Scaffold(
                modifier =
                    if (showFontPicker) {
                        Modifier.clearAndSetSemantics {}.focusProperties { canFocus = false }
                    } else {
                        Modifier
                    },
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0.dp),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            ) { paddingValues ->
                val isSearching = searchQuery.isNotBlank()

                if (isSearching) {
                    val search =
                        remember(searchQuery, searchIndex) {
                            evaluateSettingsSearch(searchQuery, searchIndex)
                        }
                    SettingsSearchResultsContent(
                        paddingValues = paddingValues,
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        search = search,
                        previewState = previewState,
                        appFont = appFont,
                        showStatusBar = showStatusBar,
                        onShowStatusBarChange = onShowStatusBarChange,
                        animationSpeed = animationSpeed,
                        onAnimationSpeedChange = onAnimationSpeedChange,
                        showClock = showClock,
                        onShowClockChange = onShowClockChange,
                        showDate = showDate,
                        onShowDateChange = onShowDateChange,
                        showHomeApps = showHomeApps,
                        onShowHomeAppsChange = onShowHomeAppsChange,
                        homeSectionOrder = homeSectionOrder,
                        onHomeSectionOrderChange = onHomeSectionOrderChange,
                        clockSectionWeight = clockSectionWeight,
                        onClockSectionWeightChange = onClockSectionWeightChange,
                        homeSidePadding = homeSidePadding,
                        onHomeSidePaddingChange = onHomeSidePaddingChange,
                        showScreenTime = showScreenTime,
                        onShowScreenTimeChange = onShowScreenTimeChange,
                        showAppScreenTime = showAppScreenTime,
                        onShowAppScreenTimeChange = onShowAppScreenTimeChange,
                        screenTimeSizeScale = screenTimeSizeScale,
                        onScreenTimeSizeScaleChange = onScreenTimeSizeScaleChange,
                        use24HourClock = use24HourClock,
                        onUse24HourClockChange = onUse24HourClockChange,
                        showSeconds = showSeconds,
                        onShowSecondsChange = onShowSecondsChange,
                        clockHorizontalAlignment = clockHorizontalAlignment,
                        onClockHorizontalAlignmentChange = onClockHorizontalAlignmentChange,
                        clockVerticalAlignment = clockVerticalAlignment,
                        onClockVerticalAlignmentChange = onClockVerticalAlignmentChange,
                        clockSizeScale = clockSizeScale,
                        onClockSizeScaleChange = onClockSizeScaleChange,
                        dateSizeScale = dateSizeScale,
                        onDateSizeScaleChange = onDateSizeScaleChange,
                        clockFontWeight = clockFontWeight,
                        onClockFontWeightChange = onClockFontWeightChange,
                        clockColor = clockColor,
                        onClockColorChange = onClockColorChange,
                        clockOpacity = clockOpacity,
                        onClockOpacityChange = onClockOpacityChange,
                        maxHomeApps = maxHomeApps,
                        onMaxHomeAppsChange = onMaxHomeAppsChange,
                        appHorizontalAlignment = appHorizontalAlignment,
                        onAppHorizontalAlignmentChange = onAppHorizontalAlignmentChange,
                        appVerticalAlignment = appVerticalAlignment,
                        onAppVerticalAlignmentChange = onAppVerticalAlignmentChange,
                        appSpacing = appSpacing,
                        onAppSpacingChange = onAppSpacingChange,
                        homeTextSize = homeTextSize,
                        onHomeTextSizeChange = onHomeTextSizeChange,
                        homeAppsFontWeight = homeAppsFontWeight,
                        onHomeAppsFontWeightChange = onHomeAppsFontWeightChange,
                        homeAppsColor = homeAppsColor,
                        onHomeAppsColorChange = onHomeAppsColorChange,
                        homeAppsOpacity = homeAppsOpacity,
                        onHomeAppsOpacityChange = onHomeAppsOpacityChange,
                        showAlphabetCategories = showAlphabetCategories,
                        onShowAlphabetCategoriesChange = onShowAlphabetCategoriesChange,
                        autoShowKeyboard = autoShowKeyboard,
                        onAutoShowKeyboardChange = onAutoShowKeyboardChange,
                        drawerTextSize = drawerTextSize,
                        onDrawerTextSizeChange = onDrawerTextSizeChange,
                        privateSpaceEnabled = privateSpaceEnabled,
                        onPrivateSpaceEnabledChange = onPrivateSpaceEnabledChange,
                        privateSpacePlacement = privateSpacePlacement,
                        onPrivateSpacePlacementChange = onPrivateSpacePlacementChange,
                        privateSpaceIconColor = privateSpaceIconColor,
                        onPrivateSpaceIconColorChange = onPrivateSpaceIconColorChange,
                        isPrivateSpaceConfigured = isPrivateSpaceConfigured,
                        privateSpaceAvailable = privateSpaceAvailable,
                        enableGestures = enableGestures,
                        onEnableGesturesChange = onEnableGesturesChange,
                        enableSwipeDownNotifications = enableSwipeDownNotifications,
                        onEnableSwipeDownNotificationsChange = onEnableSwipeDownNotificationsChange,
                        panels = EnabledPanels(enableSummary, enableWidgets, enableNotes),
                        leftSwipe = SwipeSide(leftSwipeAction, leftSwipeApp),
                        onLeftSwipeActionChange = onLeftSwipeActionChange,
                        rightSwipe = SwipeSide(rightSwipeAction, rightSwipeApp),
                        onRightSwipeActionChange = onRightSwipeActionChange,
                        contentSwipeToBack = contentSwipeToBack,
                        onContentSwipeToBackChange = onContentSwipeToBackChange,
                        onEnableSummaryChange = onEnableSummaryChange,
                        onEnableWidgetsChange = onEnableWidgetsChange,
                        onEnableNotesChange = onEnableNotesChange,
                        notesTitleAlignment = notesTitleAlignment,
                        onNotesTitleAlignmentChange = onNotesTitleAlignmentChange,
                        widgetGridConfig =
                            WidgetLayoutHelper.GridConfig(
                                columns = widgetGridColumns,
                                rowHeightDp = widgetGridRowHeightDp,
                                spacingDp = widgetGridSpacingDp,
                            ),
                        onWidgetGridConfigChange = onWidgetGridConfigChange,
                        snackbarHostState = snackbarHostState,
                        holdHome = holdHome,
                        holdDrawer = holdDrawer,
                        onOpenFontPicker = { showFontPicker = true },
                        onShowCredits = { showDeveloperInfo = true },
                        onOpenSystemSettings = { context.startSafely(Intent(AndroidSettings.ACTION_SETTINGS)) },
                        onOpenDefaultLauncher = {
                            context.startSafely(
                                Intent(AndroidSettings.ACTION_HOME_SETTINGS),
                                fallback = Intent(AndroidSettings.ACTION_SETTINGS),
                            )
                        },
                    )
                } else {
                    AnimatedContent(
                        targetState = currentCategory,
                        transitionSpec = {
                            if (targetState != null && initialState == null) {
                                val enter =
                                    fadeIn(animationSpec = motion.defaultEffectsSpec()) +
                                        slideInHorizontally(animationSpec = motion.defaultSpatialSpec()) {
                                            it / TRANSITION_SLIDE_FRACTION
                                        }
                                val exit =
                                    fadeOut(animationSpec = motion.defaultEffectsSpec()) +
                                        slideOutHorizontally(animationSpec = motion.defaultSpatialSpec()) {
                                            -it / TRANSITION_SLIDE_FRACTION
                                        }
                                enter.togetherWith(exit)
                            } else if (targetState == null && initialState != null) {
                                val enter =
                                    fadeIn(animationSpec = motion.defaultEffectsSpec()) +
                                        slideInHorizontally(animationSpec = motion.defaultSpatialSpec()) {
                                            -it / TRANSITION_SLIDE_FRACTION
                                        }
                                val exit =
                                    fadeOut(animationSpec = motion.defaultEffectsSpec()) +
                                        slideOutHorizontally(animationSpec = motion.defaultSpatialSpec()) {
                                            it / TRANSITION_SLIDE_FRACTION
                                        }
                                enter.togetherWith(exit)
                            } else {
                                fadeIn(animationSpec = motion.defaultEffectsSpec())
                                    .togetherWith(fadeOut(animationSpec = motion.defaultEffectsSpec()))
                            }
                        },
                        label = "SettingsCategoryContent",
                    ) { category ->
                        SettingsCategoryContent(
                            category = category,
                            paddingValues = paddingValues,
                            searchQuery = searchQuery,
                            onSearchQueryChange = { searchQuery = it },
                            onSelectCategory = { currentCategory = it },
                            onBackToHub = { currentCategory = null },
                            previewState = previewState,
                            appFont = appFont,
                            showStatusBar = showStatusBar,
                            onShowStatusBarChange = onShowStatusBarChange,
                            animationSpeed = animationSpeed,
                            onAnimationSpeedChange = onAnimationSpeedChange,
                            showClock = showClock,
                            onShowClockChange = onShowClockChange,
                            showDate = showDate,
                            onShowDateChange = onShowDateChange,
                            showHomeApps = showHomeApps,
                            onShowHomeAppsChange = onShowHomeAppsChange,
                            homeSectionOrder = homeSectionOrder,
                            onHomeSectionOrderChange = onHomeSectionOrderChange,
                            clockSectionWeight = clockSectionWeight,
                            onClockSectionWeightChange = onClockSectionWeightChange,
                            homeSidePadding = homeSidePadding,
                            onHomeSidePaddingChange = onHomeSidePaddingChange,
                            showScreenTime = showScreenTime,
                            onShowScreenTimeChange = onShowScreenTimeChange,
                            showAppScreenTime = showAppScreenTime,
                            onShowAppScreenTimeChange = onShowAppScreenTimeChange,
                            screenTimeSizeScale = screenTimeSizeScale,
                            onScreenTimeSizeScaleChange = onScreenTimeSizeScaleChange,
                            use24HourClock = use24HourClock,
                            onUse24HourClockChange = onUse24HourClockChange,
                            showSeconds = showSeconds,
                            onShowSecondsChange = onShowSecondsChange,
                            clockHorizontalAlignment = clockHorizontalAlignment,
                            onClockHorizontalAlignmentChange = onClockHorizontalAlignmentChange,
                            clockVerticalAlignment = clockVerticalAlignment,
                            onClockVerticalAlignmentChange = onClockVerticalAlignmentChange,
                            clockSizeScale = clockSizeScale,
                            onClockSizeScaleChange = onClockSizeScaleChange,
                            dateSizeScale = dateSizeScale,
                            onDateSizeScaleChange = onDateSizeScaleChange,
                            clockFontWeight = clockFontWeight,
                            onClockFontWeightChange = onClockFontWeightChange,
                            clockColor = clockColor,
                            onClockColorChange = onClockColorChange,
                            clockOpacity = clockOpacity,
                            onClockOpacityChange = onClockOpacityChange,
                            maxHomeApps = maxHomeApps,
                            onMaxHomeAppsChange = onMaxHomeAppsChange,
                            appHorizontalAlignment = appHorizontalAlignment,
                            onAppHorizontalAlignmentChange = onAppHorizontalAlignmentChange,
                            appVerticalAlignment = appVerticalAlignment,
                            onAppVerticalAlignmentChange = onAppVerticalAlignmentChange,
                            appSpacing = appSpacing,
                            onAppSpacingChange = onAppSpacingChange,
                            homeTextSize = homeTextSize,
                            onHomeTextSizeChange = onHomeTextSizeChange,
                            homeAppsFontWeight = homeAppsFontWeight,
                            onHomeAppsFontWeightChange = onHomeAppsFontWeightChange,
                            homeAppsColor = homeAppsColor,
                            onHomeAppsColorChange = onHomeAppsColorChange,
                            homeAppsOpacity = homeAppsOpacity,
                            onHomeAppsOpacityChange = onHomeAppsOpacityChange,
                            showAlphabetCategories = showAlphabetCategories,
                            onShowAlphabetCategoriesChange = onShowAlphabetCategoriesChange,
                            autoShowKeyboard = autoShowKeyboard,
                            onAutoShowKeyboardChange = onAutoShowKeyboardChange,
                            drawerTextSize = drawerTextSize,
                            onDrawerTextSizeChange = onDrawerTextSizeChange,
                            privateSpaceEnabled = privateSpaceEnabled,
                            onPrivateSpaceEnabledChange = onPrivateSpaceEnabledChange,
                            privateSpacePlacement = privateSpacePlacement,
                            onPrivateSpacePlacementChange = onPrivateSpacePlacementChange,
                            privateSpaceIconColor = privateSpaceIconColor,
                            onPrivateSpaceIconColorChange = onPrivateSpaceIconColorChange,
                            isPrivateSpaceConfigured = isPrivateSpaceConfigured,
                            privateSpaceAvailable = privateSpaceAvailable,
                            enableGestures = enableGestures,
                            onEnableGesturesChange = onEnableGesturesChange,
                            enableSwipeDownNotifications = enableSwipeDownNotifications,
                            onEnableSwipeDownNotificationsChange = onEnableSwipeDownNotificationsChange,
                            panels = EnabledPanels(enableSummary, enableWidgets, enableNotes),
                            leftSwipe = SwipeSide(leftSwipeAction, leftSwipeApp),
                            onLeftSwipeActionChange = onLeftSwipeActionChange,
                            rightSwipe = SwipeSide(rightSwipeAction, rightSwipeApp),
                            onRightSwipeActionChange = onRightSwipeActionChange,
                            contentSwipeToBack = contentSwipeToBack,
                            onContentSwipeToBackChange = onContentSwipeToBackChange,
                            onEnableSummaryChange = onEnableSummaryChange,
                            onEnableWidgetsChange = onEnableWidgetsChange,
                            onEnableNotesChange = onEnableNotesChange,
                            notesTitleAlignment = notesTitleAlignment,
                            onNotesTitleAlignmentChange = onNotesTitleAlignmentChange,
                            widgetGridConfig =
                                WidgetLayoutHelper.GridConfig(
                                    columns = widgetGridColumns,
                                    rowHeightDp = widgetGridRowHeightDp,
                                    spacingDp = widgetGridSpacingDp,
                                ),
                            onWidgetGridConfigChange = onWidgetGridConfigChange,
                            snackbarHostState = snackbarHostState,
                            holdHome = holdHome,
                            holdDrawer = holdDrawer,
                            onOpenFontPicker = { showFontPicker = true },
                            onShowCredits = { showDeveloperInfo = true },
                            onOpenSystemSettings = { context.startSafely(Intent(AndroidSettings.ACTION_SETTINGS)) },
                            onOpenDefaultLauncher = {
                                context.startSafely(
                                    Intent(AndroidSettings.ACTION_HOME_SETTINGS),
                                    fallback = Intent(AndroidSettings.ACTION_SETTINGS),
                                )
                            },
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = showFontPicker,
                modifier = Modifier.fillMaxSize(),
                enter = NavMotion.enter(PanelEdge.None, motion),
                exit = NavMotion.popExit(PanelEdge.None, motion),
            ) {
                FontPicker(
                    selectedId = FontCatalog.displayedId(appFont),
                    onFontSelected = { id ->
                        prefs.appFont = id
                        appFont = id
                        showFontPicker = false
                    },
                    onDismiss = { showFontPicker = false },
                )
            }

            AnimatedVisibility(
                visible = activePreviewTarget != null,
                modifier = Modifier.fillMaxSize(),
                enter = fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                exit = fadeOut(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
            ) {
                activePreviewTarget?.let { target ->
                    SettingsPreviewPane(target = target, state = previewState)
                }
            }

            showAppPicker?.let { side ->
                SettingsAppPickerSheet(
                    onDismiss = { showAppPicker = null },
                    onAppSelected = { pkg ->
                        if (side == "left") {
                            prefs.leftSwipeAppPackage = pkg
                            leftSwipeApp = pkg
                        } else {
                            prefs.rightSwipeAppPackage = pkg
                            rightSwipeApp = pkg
                        }
                        showAppPicker = null
                    },
                )
            }
        }
    }
}

@Composable
internal fun SettingsHubContent(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (SettingsCategory) -> Unit,
    onShowCredits: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onOpenDefaultLauncher: () -> Unit,
    paddingValues: PaddingValues = PaddingValues(0.dp),
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = VoidDimens.screenPadding, vertical = VoidDimens.sectionSpacing),
    ) {
        SettingsHeader(
            onShowCredits = onShowCredits,
            onOpenSystemSettings = onOpenSystemSettings,
        )
        VoidSearchField(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            hint = stringResource(R.string.settings_search_hint),
            leadingIconDescription = stringResource(R.string.search),
            clearDescription = stringResource(R.string.font_search_clear),
        )

        SettingsSection(
            title = null,
            items =
                listOf {
                    SettingActionItem(
                        title = stringResource(R.string.change_default_launcher),
                        subtitle = stringResource(R.string.manage_default_home_settings),
                        icon = { Icon(Icons.Outlined.Home, contentDescription = null) },
                        external = true,
                        onClick = onOpenDefaultLauncher,
                    )
                },
        )

        SettingsSection(
            title = null,
            items =
                listOf(
                    {
                        SettingActionItem(
                            title = stringResource(R.string.settings_group_appearance),
                            subtitle = stringResource(R.string.settings_category_appearance_subtitle),
                            icon = { Icon(Icons.Outlined.Palette, contentDescription = null) },
                            onClick = { onSelectCategory(SettingsCategory.APPEARANCE) },
                        )
                    },
                    {
                        SettingActionItem(
                            title = stringResource(R.string.settings_group_home),
                            subtitle = stringResource(R.string.settings_category_home_subtitle),
                            icon = { Icon(Icons.Outlined.Home, contentDescription = null) },
                            onClick = { onSelectCategory(SettingsCategory.HOME_SCREEN) },
                        )
                    },
                    {
                        SettingActionItem(
                            title = stringResource(R.string.settings_group_app_drawer),
                            subtitle = stringResource(R.string.settings_category_app_drawer_subtitle),
                            icon = { Icon(Icons.Outlined.Apps, contentDescription = null) },
                            onClick = { onSelectCategory(SettingsCategory.APP_DRAWER) },
                        )
                    },
                    {
                        SettingActionItem(
                            title = stringResource(R.string.settings_group_gestures_navigation),
                            subtitle = stringResource(R.string.settings_category_gestures_subtitle),
                            icon = { Icon(Icons.Outlined.Swipe, contentDescription = null) },
                            onClick = { onSelectCategory(SettingsCategory.GESTURES) },
                        )
                    },
                    {
                        SettingActionItem(
                            title = stringResource(R.string.settings_group_panels),
                            subtitle = stringResource(R.string.settings_category_panels_subtitle),
                            icon = { Icon(Icons.Outlined.Widgets, contentDescription = null) },
                            onClick = { onSelectCategory(SettingsCategory.PANELS) },
                        )
                    },
                    {
                        SettingActionItem(
                            title = stringResource(R.string.permissions),
                            subtitle = stringResource(R.string.settings_category_permissions_subtitle),
                            icon = { Icon(Icons.Outlined.Security, contentDescription = null) },
                            onClick = { onSelectCategory(SettingsCategory.PERMISSIONS) },
                        )
                    },
                    {
                        SettingActionItem(
                            title = stringResource(R.string.settings_group_about),
                            subtitle = stringResource(R.string.settings_category_about_subtitle),
                            icon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                            onClick = { onSelectCategory(SettingsCategory.ABOUT) },
                        )
                    },
                ),
        )

        Spacer(modifier = Modifier.height(VoidDimens.sectionBottomSpacer))
    }
}

@Composable
private fun SettingsCategoryContent(
    category: SettingsCategory?,
    paddingValues: PaddingValues,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (SettingsCategory) -> Unit,
    onBackToHub: () -> Unit,
    previewState: MainUiState,
    appFont: String,
    showStatusBar: Boolean,
    onShowStatusBarChange: (Boolean) -> Unit,
    animationSpeed: String,
    onAnimationSpeedChange: (String) -> Unit,
    showClock: Boolean,
    onShowClockChange: (Boolean) -> Unit,
    showDate: Boolean,
    onShowDateChange: (Boolean) -> Unit,
    showHomeApps: Boolean,
    onShowHomeAppsChange: (Boolean) -> Unit,
    homeSectionOrder: String,
    onHomeSectionOrderChange: (String) -> Unit,
    clockSectionWeight: Float,
    onClockSectionWeightChange: (Float) -> Unit,
    homeSidePadding: Float,
    onHomeSidePaddingChange: (Float) -> Unit,
    showScreenTime: Boolean,
    onShowScreenTimeChange: (Boolean) -> Unit,
    showAppScreenTime: Boolean,
    onShowAppScreenTimeChange: (Boolean) -> Unit,
    screenTimeSizeScale: Float,
    onScreenTimeSizeScaleChange: (Float) -> Unit,
    use24HourClock: Boolean,
    onUse24HourClockChange: (Boolean) -> Unit,
    showSeconds: Boolean,
    onShowSecondsChange: (Boolean) -> Unit,
    clockHorizontalAlignment: Int,
    onClockHorizontalAlignmentChange: (Int) -> Unit,
    clockVerticalAlignment: Int,
    onClockVerticalAlignmentChange: (Int) -> Unit,
    clockSizeScale: Float,
    onClockSizeScaleChange: (Float) -> Unit,
    dateSizeScale: Float,
    onDateSizeScaleChange: (Float) -> Unit,
    clockFontWeight: Int,
    onClockFontWeightChange: (Int) -> Unit,
    clockColor: String,
    onClockColorChange: (String) -> Unit,
    clockOpacity: Float,
    onClockOpacityChange: (Float) -> Unit,
    maxHomeApps: Int,
    onMaxHomeAppsChange: (Int) -> Unit,
    appHorizontalAlignment: Int,
    onAppHorizontalAlignmentChange: (Int) -> Unit,
    appVerticalAlignment: Int,
    onAppVerticalAlignmentChange: (Int) -> Unit,
    appSpacing: Float,
    onAppSpacingChange: (Float) -> Unit,
    homeTextSize: Float,
    onHomeTextSizeChange: (Float) -> Unit,
    homeAppsFontWeight: Int,
    onHomeAppsFontWeightChange: (Int) -> Unit,
    homeAppsColor: String,
    onHomeAppsColorChange: (String) -> Unit,
    homeAppsOpacity: Float,
    onHomeAppsOpacityChange: (Float) -> Unit,
    showAlphabetCategories: Boolean,
    onShowAlphabetCategoriesChange: (Boolean) -> Unit,
    autoShowKeyboard: Boolean,
    onAutoShowKeyboardChange: (Boolean) -> Unit,
    drawerTextSize: Float,
    onDrawerTextSizeChange: (Float) -> Unit,
    privateSpaceEnabled: Boolean,
    onPrivateSpaceEnabledChange: (Boolean) -> Unit,
    privateSpacePlacement: String,
    onPrivateSpacePlacementChange: (String) -> Unit,
    privateSpaceIconColor: String,
    onPrivateSpaceIconColorChange: (String) -> Unit,
    isPrivateSpaceConfigured: Boolean,
    privateSpaceAvailable: Boolean,
    enableGestures: Boolean,
    onEnableGesturesChange: (Boolean) -> Unit,
    enableSwipeDownNotifications: Boolean,
    onEnableSwipeDownNotificationsChange: (Boolean) -> Unit,
    panels: EnabledPanels,
    leftSwipe: SwipeSide,
    onLeftSwipeActionChange: (String) -> Unit,
    rightSwipe: SwipeSide,
    onRightSwipeActionChange: (String) -> Unit,
    contentSwipeToBack: Boolean,
    onContentSwipeToBackChange: (Boolean) -> Unit,
    onEnableSummaryChange: (Boolean) -> Unit,
    onEnableWidgetsChange: (Boolean) -> Unit,
    onEnableNotesChange: (Boolean) -> Unit,
    notesTitleAlignment: Int,
    onNotesTitleAlignmentChange: (Int) -> Unit,
    widgetGridConfig: WidgetLayoutHelper.GridConfig,
    onWidgetGridConfigChange: (WidgetLayoutHelper.GridConfig) -> Unit,
    snackbarHostState: SnackbarHostState,
    holdHome: (Boolean) -> Unit,
    holdDrawer: (Boolean) -> Unit,
    onOpenFontPicker: () -> Unit,
    onShowCredits: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onOpenDefaultLauncher: () -> Unit,
) {
    when (category) {
        null -> {
            SettingsHubContent(
                searchQuery = searchQuery,
                onSearchQueryChange = onSearchQueryChange,
                onSelectCategory = onSelectCategory,
                onShowCredits = onShowCredits,
                onOpenSystemSettings = onOpenSystemSettings,
                onOpenDefaultLauncher = onOpenDefaultLauncher,
                paddingValues = paddingValues,
            )
        }
        SettingsCategory.APPEARANCE -> {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = VoidDimens.screenPadding, vertical = VoidDimens.sectionSpacing),
            ) {
                CategoryDetailHeader(
                    title = stringResource(R.string.settings_group_appearance),
                    onBack = onBackToHub,
                )
                FontStyleSection(appFont = appFont, onOpenFontPicker = onOpenFontPicker)
                SettingsSection(
                    title = stringResource(R.string.settings_section_system_bars),
                    items =
                        listOf {
                            SettingToggleItem(
                                title = stringResource(R.string.notification_bar),
                                subtitle = stringResource(R.string.settings_status_bar_subtitle),
                                icon = { Icon(Icons.Outlined.SignalCellularAlt, contentDescription = null) },
                                checked = showStatusBar,
                                onCheckedChange = onShowStatusBarChange,
                            )
                        },
                )
                SettingsSection(
                    title = stringResource(R.string.settings_section_motion),
                    items =
                        listOf {
                            SettingChoiceItem(
                                title = stringResource(R.string.animation_speed),
                                subtitle = stringResource(R.string.animation_speed_subtitle),
                                icon = { Icon(Icons.Outlined.Animation, contentDescription = null) },
                                selected = animationSpeed,
                                options =
                                    listOf(
                                        Prefs.AnimationSpeed.FAST to stringResource(R.string.animation_speed_fast),
                                        Prefs.AnimationSpeed.STANDARD to stringResource(R.string.animation_speed_standard),
                                        Prefs.AnimationSpeed.SLOW to stringResource(R.string.animation_speed_slow),
                                    ),
                                onSelected = onAnimationSpeedChange,
                            )
                        },
                )
                Spacer(modifier = Modifier.height(VoidDimens.sectionBottomSpacer))
            }
        }
        SettingsCategory.HOME_SCREEN -> {
            LazyColumn(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                contentPadding = PaddingValues(horizontal = VoidDimens.screenPadding, vertical = VoidDimens.sectionSpacing),
            ) {
                item(key = "home_header", contentType = "category_header") {
                    CategoryDetailHeader(
                        title = stringResource(R.string.settings_group_home),
                        onBack = onBackToHub,
                    )
                }
                item(key = "home_preview", contentType = "home_preview") {
                    HomePreviewCard(state = previewState)
                }
                item(key = "home_layout", contentType = "settings_section") {
                    HomeLayoutSection(
                        showClock = showClock,
                        onShowClockChange = onShowClockChange,
                        showDate = showDate,
                        onShowDateChange = onShowDateChange,
                        showHomeApps = showHomeApps,
                        onShowHomeAppsChange = onShowHomeAppsChange,
                        homeSectionOrder = homeSectionOrder,
                        onHomeSectionOrderChange = onHomeSectionOrderChange,
                        clockSectionWeight = clockSectionWeight,
                        onClockSectionWeightChange = onClockSectionWeightChange,
                        homeSidePadding = homeSidePadding,
                        onHomeSidePaddingChange = onHomeSidePaddingChange,
                        holdHome = holdHome,
                    )
                }
                item(key = "clock_format", contentType = "settings_section") {
                    ClockFormatSection(
                        use24HourClock = use24HourClock,
                        onUse24HourClockChange = onUse24HourClockChange,
                        showSeconds = showSeconds,
                        onShowSecondsChange = onShowSecondsChange,
                        clockHorizontalAlignment = clockHorizontalAlignment,
                        onClockHorizontalAlignmentChange = onClockHorizontalAlignmentChange,
                        clockVerticalAlignment = clockVerticalAlignment,
                        onClockVerticalAlignmentChange = onClockVerticalAlignmentChange,
                        clockSizeScale = clockSizeScale,
                        onClockSizeScaleChange = onClockSizeScaleChange,
                        dateSizeScale = dateSizeScale,
                        onDateSizeScaleChange = onDateSizeScaleChange,
                        holdHome = holdHome,
                    )
                }
                item(key = "clock_style", contentType = "settings_section") {
                    ClockStyleSection(
                        clockFontWeight = clockFontWeight,
                        onClockFontWeightChange = onClockFontWeightChange,
                        clockColor = clockColor,
                        onClockColorChange = onClockColorChange,
                        clockOpacity = clockOpacity,
                        onClockOpacityChange = onClockOpacityChange,
                        holdHome = holdHome,
                    )
                }
                item(key = "home_apps_layout", contentType = "settings_section") {
                    HomeAppsLayoutSection(
                        maxHomeApps = maxHomeApps,
                        onMaxHomeAppsChange = onMaxHomeAppsChange,
                        appHorizontalAlignment = appHorizontalAlignment,
                        onAppHorizontalAlignmentChange = onAppHorizontalAlignmentChange,
                        appVerticalAlignment = appVerticalAlignment,
                        onAppVerticalAlignmentChange = onAppVerticalAlignmentChange,
                        appSpacing = appSpacing,
                        onAppSpacingChange = onAppSpacingChange,
                        holdHome = holdHome,
                    )
                }
                item(key = "home_apps_style", contentType = "settings_section") {
                    HomeAppsStyleSection(
                        homeTextSize = homeTextSize,
                        onHomeTextSizeChange = onHomeTextSizeChange,
                        homeAppsFontWeight = homeAppsFontWeight,
                        onHomeAppsFontWeightChange = onHomeAppsFontWeightChange,
                        homeAppsColor = homeAppsColor,
                        onHomeAppsColorChange = onHomeAppsColorChange,
                        homeAppsOpacity = homeAppsOpacity,
                        onHomeAppsOpacityChange = onHomeAppsOpacityChange,
                        holdHome = holdHome,
                    )
                }
                item(key = "screen_time", contentType = "settings_section") {
                    ScreenTimeSection(
                        showScreenTime = showScreenTime,
                        onShowScreenTimeChange = onShowScreenTimeChange,
                        showAppScreenTime = showAppScreenTime,
                        onShowAppScreenTimeChange = onShowAppScreenTimeChange,
                        screenTimeSizeScale = screenTimeSizeScale,
                        onScreenTimeSizeScaleChange = onScreenTimeSizeScaleChange,
                        snackbarHostState = snackbarHostState,
                        holdHome = holdHome,
                    )
                }
                item(key = "home_bottom_spacer", contentType = "spacer") {
                    Spacer(modifier = Modifier.height(VoidDimens.sectionBottomSpacer))
                }
            }
        }
        SettingsCategory.APP_DRAWER -> {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = VoidDimens.screenPadding, vertical = VoidDimens.sectionSpacing),
            ) {
                CategoryDetailHeader(
                    title = stringResource(R.string.settings_group_app_drawer),
                    onBack = onBackToHub,
                )
                AppDrawerListSection(
                    showAlphabetCategories = showAlphabetCategories,
                    onShowAlphabetCategoriesChange = onShowAlphabetCategoriesChange,
                    autoShowKeyboard = autoShowKeyboard,
                    onAutoShowKeyboardChange = onAutoShowKeyboardChange,
                    drawerTextSize = drawerTextSize,
                    onDrawerTextSizeChange = onDrawerTextSizeChange,
                    showAppScreenTime = showAppScreenTime,
                    showScreenTime = showScreenTime,
                    onShowAppScreenTimeChange = onShowAppScreenTimeChange,
                    holdDrawer = holdDrawer,
                )
                PrivateSpaceSection(
                    privateSpaceEnabled = privateSpaceEnabled,
                    onPrivateSpaceEnabledChange = onPrivateSpaceEnabledChange,
                    privateSpacePlacement = privateSpacePlacement,
                    onPrivateSpacePlacementChange = onPrivateSpacePlacementChange,
                    iconColor = privateSpaceIconColor,
                    onIconColorChange = onPrivateSpaceIconColorChange,
                    isPrivateSpaceConfigured = isPrivateSpaceConfigured,
                    privateSpaceAvailable = privateSpaceAvailable,
                    snackbarHostState = snackbarHostState,
                )
                Spacer(modifier = Modifier.height(VoidDimens.sectionBottomSpacer))
            }
        }
        SettingsCategory.GESTURES -> {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = VoidDimens.screenPadding, vertical = VoidDimens.sectionSpacing),
            ) {
                CategoryDetailHeader(
                    title = stringResource(R.string.settings_group_gestures_navigation),
                    onBack = onBackToHub,
                )
                GesturesSection(
                    enableGestures = enableGestures,
                    onEnableGesturesChange = onEnableGesturesChange,
                    enableSwipeDownNotifications = enableSwipeDownNotifications,
                    onEnableSwipeDownNotificationsChange = onEnableSwipeDownNotificationsChange,
                    panels = panels,
                    left = leftSwipe,
                    onLeftSwipeActionChange = onLeftSwipeActionChange,
                    right = rightSwipe,
                    onRightSwipeActionChange = onRightSwipeActionChange,
                    contentSwipeToBack = contentSwipeToBack,
                    onContentSwipeToBackChange = onContentSwipeToBackChange,
                    snackbarHostState = snackbarHostState,
                )
                Spacer(modifier = Modifier.height(VoidDimens.sectionBottomSpacer))
            }
        }
        SettingsCategory.PANELS -> {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = VoidDimens.screenPadding, vertical = VoidDimens.sectionSpacing),
            ) {
                CategoryDetailHeader(
                    title = stringResource(R.string.settings_group_panels),
                    onBack = onBackToHub,
                )
                FeaturesSection(
                    panels = panels,
                    onEnableSummaryChange = onEnableSummaryChange,
                    onEnableWidgetsChange = onEnableWidgetsChange,
                    onEnableNotesChange = onEnableNotesChange,
                    notesTitleAlignment = notesTitleAlignment,
                    onNotesTitleAlignmentChange = onNotesTitleAlignmentChange,
                    widgetGridConfig = widgetGridConfig,
                    onWidgetGridConfigChange = onWidgetGridConfigChange,
                    snackbarHostState = snackbarHostState,
                )
                Spacer(modifier = Modifier.height(VoidDimens.sectionBottomSpacer))
            }
        }
        SettingsCategory.PERMISSIONS -> {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = VoidDimens.screenPadding, vertical = VoidDimens.sectionSpacing),
            ) {
                CategoryDetailHeader(
                    title = stringResource(R.string.permissions),
                    onBack = onBackToHub,
                )
                PermissionsSection()
                Spacer(modifier = Modifier.height(VoidDimens.sectionBottomSpacer))
            }
        }
        SettingsCategory.ABOUT -> {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = VoidDimens.screenPadding, vertical = VoidDimens.sectionSpacing),
            ) {
                CategoryDetailHeader(
                    title = stringResource(R.string.settings_group_about),
                    onBack = onBackToHub,
                )
                AboutSection(onShowCredits = onShowCredits)
                Spacer(modifier = Modifier.height(VoidDimens.sectionBottomSpacer))
            }
        }
    }
}

@Composable
private fun SettingsSearchResultsContent(
    paddingValues: PaddingValues,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    search: SettingsSearchFlags,
    previewState: MainUiState,
    appFont: String,
    showStatusBar: Boolean,
    onShowStatusBarChange: (Boolean) -> Unit,
    animationSpeed: String,
    onAnimationSpeedChange: (String) -> Unit,
    showClock: Boolean,
    onShowClockChange: (Boolean) -> Unit,
    showDate: Boolean,
    onShowDateChange: (Boolean) -> Unit,
    showHomeApps: Boolean,
    onShowHomeAppsChange: (Boolean) -> Unit,
    homeSectionOrder: String,
    onHomeSectionOrderChange: (String) -> Unit,
    clockSectionWeight: Float,
    onClockSectionWeightChange: (Float) -> Unit,
    homeSidePadding: Float,
    onHomeSidePaddingChange: (Float) -> Unit,
    showScreenTime: Boolean,
    onShowScreenTimeChange: (Boolean) -> Unit,
    showAppScreenTime: Boolean,
    onShowAppScreenTimeChange: (Boolean) -> Unit,
    screenTimeSizeScale: Float,
    onScreenTimeSizeScaleChange: (Float) -> Unit,
    use24HourClock: Boolean,
    onUse24HourClockChange: (Boolean) -> Unit,
    showSeconds: Boolean,
    onShowSecondsChange: (Boolean) -> Unit,
    clockHorizontalAlignment: Int,
    onClockHorizontalAlignmentChange: (Int) -> Unit,
    clockVerticalAlignment: Int,
    onClockVerticalAlignmentChange: (Int) -> Unit,
    clockSizeScale: Float,
    onClockSizeScaleChange: (Float) -> Unit,
    dateSizeScale: Float,
    onDateSizeScaleChange: (Float) -> Unit,
    clockFontWeight: Int,
    onClockFontWeightChange: (Int) -> Unit,
    clockColor: String,
    onClockColorChange: (String) -> Unit,
    clockOpacity: Float,
    onClockOpacityChange: (Float) -> Unit,
    maxHomeApps: Int,
    onMaxHomeAppsChange: (Int) -> Unit,
    appHorizontalAlignment: Int,
    onAppHorizontalAlignmentChange: (Int) -> Unit,
    appVerticalAlignment: Int,
    onAppVerticalAlignmentChange: (Int) -> Unit,
    appSpacing: Float,
    onAppSpacingChange: (Float) -> Unit,
    homeTextSize: Float,
    onHomeTextSizeChange: (Float) -> Unit,
    homeAppsFontWeight: Int,
    onHomeAppsFontWeightChange: (Int) -> Unit,
    homeAppsColor: String,
    onHomeAppsColorChange: (String) -> Unit,
    homeAppsOpacity: Float,
    onHomeAppsOpacityChange: (Float) -> Unit,
    showAlphabetCategories: Boolean,
    onShowAlphabetCategoriesChange: (Boolean) -> Unit,
    autoShowKeyboard: Boolean,
    onAutoShowKeyboardChange: (Boolean) -> Unit,
    drawerTextSize: Float,
    onDrawerTextSizeChange: (Float) -> Unit,
    privateSpaceEnabled: Boolean,
    onPrivateSpaceEnabledChange: (Boolean) -> Unit,
    privateSpacePlacement: String,
    onPrivateSpacePlacementChange: (String) -> Unit,
    privateSpaceIconColor: String,
    onPrivateSpaceIconColorChange: (String) -> Unit,
    isPrivateSpaceConfigured: Boolean,
    privateSpaceAvailable: Boolean,
    enableGestures: Boolean,
    onEnableGesturesChange: (Boolean) -> Unit,
    enableSwipeDownNotifications: Boolean,
    onEnableSwipeDownNotificationsChange: (Boolean) -> Unit,
    panels: EnabledPanels,
    leftSwipe: SwipeSide,
    onLeftSwipeActionChange: (String) -> Unit,
    rightSwipe: SwipeSide,
    onRightSwipeActionChange: (String) -> Unit,
    contentSwipeToBack: Boolean,
    onContentSwipeToBackChange: (Boolean) -> Unit,
    onEnableSummaryChange: (Boolean) -> Unit,
    onEnableWidgetsChange: (Boolean) -> Unit,
    onEnableNotesChange: (Boolean) -> Unit,
    notesTitleAlignment: Int,
    onNotesTitleAlignmentChange: (Int) -> Unit,
    widgetGridConfig: WidgetLayoutHelper.GridConfig,
    onWidgetGridConfigChange: (WidgetLayoutHelper.GridConfig) -> Unit,
    snackbarHostState: SnackbarHostState,
    holdHome: (Boolean) -> Unit,
    holdDrawer: (Boolean) -> Unit,
    onOpenFontPicker: () -> Unit,
    onShowCredits: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onOpenDefaultLauncher: () -> Unit,
) {
    LazyColumn(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(paddingValues),
        contentPadding = PaddingValues(horizontal = VoidDimens.screenPadding, vertical = VoidDimens.sectionSpacing),
    ) {
        item(key = "search_header", contentType = "settings_header") {
            SettingsHeader(
                onShowCredits = onShowCredits,
                onOpenSystemSettings = onOpenSystemSettings,
            )
        }
        item(key = "search_field", contentType = "search_field") {
            VoidSearchField(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                hint = stringResource(R.string.settings_search_hint),
                leadingIconDescription = stringResource(R.string.search),
                clearDescription = stringResource(R.string.font_search_clear),
            )
        }

        if (search.defaultLauncher) {
            item(key = "search_default_launcher", contentType = "settings_section") {
                SettingsSection(
                    title = null,
                    items =
                        listOf {
                            SettingActionItem(
                                title = stringResource(R.string.change_default_launcher),
                                subtitle = stringResource(R.string.manage_default_home_settings),
                                icon = { Icon(Icons.Outlined.Home, contentDescription = null) },
                                external = true,
                                onClick = onOpenDefaultLauncher,
                            )
                        },
                )
            }
        }

        if (search.appearance) {
            item(key = "search_appearance_header", contentType = "group_header") {
                SettingsGroupHeader(stringResource(R.string.settings_group_appearance))
            }
            item(key = "search_appearance_font", contentType = "settings_section") {
                FontStyleSection(appFont = appFont, onOpenFontPicker = onOpenFontPicker)
            }
            item(key = "search_appearance_bars", contentType = "settings_section") {
                SettingsSection(
                    title = stringResource(R.string.settings_section_system_bars),
                    items =
                        listOf {
                            SettingToggleItem(
                                title = stringResource(R.string.notification_bar),
                                subtitle = stringResource(R.string.settings_status_bar_subtitle),
                                icon = { Icon(Icons.Outlined.SignalCellularAlt, contentDescription = null) },
                                checked = showStatusBar,
                                onCheckedChange = onShowStatusBarChange,
                            )
                        },
                )
            }
            item(key = "search_appearance_motion", contentType = "settings_section") {
                SettingsSection(
                    title = stringResource(R.string.settings_section_motion),
                    items =
                        listOf {
                            SettingChoiceItem(
                                title = stringResource(R.string.animation_speed),
                                subtitle = stringResource(R.string.animation_speed_subtitle),
                                icon = { Icon(Icons.Outlined.Animation, contentDescription = null) },
                                selected = animationSpeed,
                                options =
                                    listOf(
                                        Prefs.AnimationSpeed.FAST to stringResource(R.string.animation_speed_fast),
                                        Prefs.AnimationSpeed.STANDARD to stringResource(R.string.animation_speed_standard),
                                        Prefs.AnimationSpeed.SLOW to stringResource(R.string.animation_speed_slow),
                                    ),
                                onSelected = onAnimationSpeedChange,
                            )
                        },
                )
            }
        }

        if (search.homeHeader) {
            item(key = "search_home_header", contentType = "group_header") {
                SettingsGroupHeader(stringResource(R.string.settings_group_home))
            }
            item(key = "search_home_preview", contentType = "home_preview") {
                HomePreviewCard(state = previewState)
            }
        }
        if (search.homeLayout) {
            item(key = "search_home_layout", contentType = "settings_section") {
                HomeLayoutSection(
                    showClock = showClock,
                    onShowClockChange = onShowClockChange,
                    showDate = showDate,
                    onShowDateChange = onShowDateChange,
                    showHomeApps = showHomeApps,
                    onShowHomeAppsChange = onShowHomeAppsChange,
                    homeSectionOrder = homeSectionOrder,
                    onHomeSectionOrderChange = onHomeSectionOrderChange,
                    clockSectionWeight = clockSectionWeight,
                    onClockSectionWeightChange = onClockSectionWeightChange,
                    homeSidePadding = homeSidePadding,
                    onHomeSidePaddingChange = onHomeSidePaddingChange,
                    holdHome = holdHome,
                )
            }
        }
        if (search.screenTime) {
            item(key = "search_screen_time", contentType = "settings_section") {
                ScreenTimeSection(
                    showScreenTime = showScreenTime,
                    onShowScreenTimeChange = onShowScreenTimeChange,
                    showAppScreenTime = showAppScreenTime,
                    onShowAppScreenTimeChange = onShowAppScreenTimeChange,
                    screenTimeSizeScale = screenTimeSizeScale,
                    onScreenTimeSizeScaleChange = onScreenTimeSizeScaleChange,
                    snackbarHostState = snackbarHostState,
                    holdHome = holdHome,
                )
            }
        }
        if (search.clock) {
            item(key = "search_clock_format", contentType = "settings_section") {
                ClockFormatSection(
                    use24HourClock = use24HourClock,
                    onUse24HourClockChange = onUse24HourClockChange,
                    showSeconds = showSeconds,
                    onShowSecondsChange = onShowSecondsChange,
                    clockHorizontalAlignment = clockHorizontalAlignment,
                    onClockHorizontalAlignmentChange = onClockHorizontalAlignmentChange,
                    clockVerticalAlignment = clockVerticalAlignment,
                    onClockVerticalAlignmentChange = onClockVerticalAlignmentChange,
                    clockSizeScale = clockSizeScale,
                    onClockSizeScaleChange = onClockSizeScaleChange,
                    dateSizeScale = dateSizeScale,
                    onDateSizeScaleChange = onDateSizeScaleChange,
                    holdHome = holdHome,
                )
            }
            item(key = "search_clock_style", contentType = "settings_section") {
                ClockStyleSection(
                    clockFontWeight = clockFontWeight,
                    onClockFontWeightChange = onClockFontWeightChange,
                    clockColor = clockColor,
                    onClockColorChange = onClockColorChange,
                    clockOpacity = clockOpacity,
                    onClockOpacityChange = onClockOpacityChange,
                    holdHome = holdHome,
                )
            }
        }
        if (search.homeApps) {
            item(key = "search_home_apps_layout", contentType = "settings_section") {
                HomeAppsLayoutSection(
                    maxHomeApps = maxHomeApps,
                    onMaxHomeAppsChange = onMaxHomeAppsChange,
                    appHorizontalAlignment = appHorizontalAlignment,
                    onAppHorizontalAlignmentChange = onAppHorizontalAlignmentChange,
                    appVerticalAlignment = appVerticalAlignment,
                    onAppVerticalAlignmentChange = onAppVerticalAlignmentChange,
                    appSpacing = appSpacing,
                    onAppSpacingChange = onAppSpacingChange,
                    holdHome = holdHome,
                )
            }
            item(key = "search_home_apps_style", contentType = "settings_section") {
                HomeAppsStyleSection(
                    homeTextSize = homeTextSize,
                    onHomeTextSizeChange = onHomeTextSizeChange,
                    homeAppsFontWeight = homeAppsFontWeight,
                    onHomeAppsFontWeightChange = onHomeAppsFontWeightChange,
                    homeAppsColor = homeAppsColor,
                    onHomeAppsColorChange = onHomeAppsColorChange,
                    homeAppsOpacity = homeAppsOpacity,
                    onHomeAppsOpacityChange = onHomeAppsOpacityChange,
                    holdHome = holdHome,
                )
            }
        }

        if (search.appDrawer) {
            item(key = "search_drawer_header", contentType = "group_header") {
                SettingsGroupHeader(stringResource(R.string.settings_group_app_drawer))
            }
            item(key = "search_drawer_list", contentType = "settings_section") {
                AppDrawerListSection(
                    showAlphabetCategories = showAlphabetCategories,
                    onShowAlphabetCategoriesChange = onShowAlphabetCategoriesChange,
                    autoShowKeyboard = autoShowKeyboard,
                    onAutoShowKeyboardChange = onAutoShowKeyboardChange,
                    drawerTextSize = drawerTextSize,
                    onDrawerTextSizeChange = onDrawerTextSizeChange,
                    showAppScreenTime = showAppScreenTime,
                    showScreenTime = showScreenTime,
                    onShowAppScreenTimeChange = onShowAppScreenTimeChange,
                    holdDrawer = holdDrawer,
                )
            }
            item(key = "search_drawer_private", contentType = "settings_section") {
                PrivateSpaceSection(
                    privateSpaceEnabled = privateSpaceEnabled,
                    onPrivateSpaceEnabledChange = onPrivateSpaceEnabledChange,
                    privateSpacePlacement = privateSpacePlacement,
                    onPrivateSpacePlacementChange = onPrivateSpacePlacementChange,
                    iconColor = privateSpaceIconColor,
                    onIconColorChange = onPrivateSpaceIconColorChange,
                    isPrivateSpaceConfigured = isPrivateSpaceConfigured,
                    privateSpaceAvailable = privateSpaceAvailable,
                    snackbarHostState = snackbarHostState,
                )
            }
        }

        if (search.gestures) {
            item(key = "search_gestures_header", contentType = "group_header") {
                SettingsGroupHeader(stringResource(R.string.settings_group_gestures_navigation))
            }
            item(key = "search_gestures_section", contentType = "settings_section") {
                GesturesSection(
                    enableGestures = enableGestures,
                    onEnableGesturesChange = onEnableGesturesChange,
                    enableSwipeDownNotifications = enableSwipeDownNotifications,
                    onEnableSwipeDownNotificationsChange = onEnableSwipeDownNotificationsChange,
                    panels = panels,
                    left = leftSwipe,
                    onLeftSwipeActionChange = onLeftSwipeActionChange,
                    right = rightSwipe,
                    onRightSwipeActionChange = onRightSwipeActionChange,
                    contentSwipeToBack = contentSwipeToBack,
                    onContentSwipeToBackChange = onContentSwipeToBackChange,
                    snackbarHostState = snackbarHostState,
                )
            }
        }

        if (search.features) {
            item(key = "search_features_header", contentType = "group_header") {
                SettingsGroupHeader(stringResource(R.string.settings_group_panels))
            }
            item(key = "search_features_section", contentType = "settings_section") {
                FeaturesSection(
                    panels = panels,
                    onEnableSummaryChange = onEnableSummaryChange,
                    onEnableWidgetsChange = onEnableWidgetsChange,
                    onEnableNotesChange = onEnableNotesChange,
                    notesTitleAlignment = notesTitleAlignment,
                    onNotesTitleAlignmentChange = onNotesTitleAlignmentChange,
                    widgetGridConfig = widgetGridConfig,
                    onWidgetGridConfigChange = onWidgetGridConfigChange,
                    snackbarHostState = snackbarHostState,
                )
            }
        }

        if (search.permissions) {
            item(key = "search_permissions_header", contentType = "group_header") {
                SettingsGroupHeader(stringResource(R.string.permissions))
            }
            item(key = "search_permissions_section", contentType = "settings_section") {
                PermissionsSection()
            }
        }

        if (search.about) {
            item(key = "search_about_header", contentType = "group_header") {
                SettingsGroupHeader(stringResource(R.string.settings_group_about))
            }
            item(key = "search_about_section", contentType = "settings_section") {
                AboutSection(onShowCredits = onShowCredits)
            }
        }

        if (!search.anyVisible) {
            item(key = "search_no_matches", contentType = "empty") {
                Text(
                    text = stringResource(R.string.settings_no_matches),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = VoidDimens.sectionSpacing),
                )
            }
        }

        item(key = "search_bottom_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(VoidDimens.sectionBottomSpacer))
        }
    }
}

/** Header shown at the top of an individual settings category sub-screen. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CategoryDetailHeader(
    title: String,
    onBack: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(bottom = VoidDimens.sectionSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(onClick = onBack, shapes = IconButtonDefaults.shapes()) {
            Icon(
                Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.navigate_back),
            )
        }
        Spacer(modifier = Modifier.width(VoidDimens.rowSpacing))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
    }
}

/** Starts [intent], or [fallback] when nothing handles it; a missing activity is never a crash. */
private fun Context.startSafely(
    intent: Intent,
    fallback: Intent? = null,
) {
    try {
        startActivity(intent)
    } catch (_: Exception) {
        if (fallback != null) {
            try {
                startActivity(fallback)
            } catch (_: Exception) {
                Log.w(TAG, "failed to start fallback activity")
            }
        } else {
            Log.w(TAG, "failed to start activity")
        }
    }
}

@Immutable
internal data class SettingsSearchIndex(
    val defaultLauncherTerms: List<String>,
    val appearanceTerms: List<String>,
    val homeLayoutTerms: List<String>,
    val screenTimeTerms: List<String>,
    val clockTerms: List<String>,
    val homeAppsTerms: List<String>,
    val appDrawerTerms: List<String>,
    val gesturesTerms: List<String>,
    val featuresTerms: List<String>,
    val permissionsTerms: List<String>,
    val aboutTerms: List<String>,
)

@Immutable
internal data class SettingsSearchFlags(
    val defaultLauncher: Boolean,
    val appearance: Boolean,
    val homeLayout: Boolean,
    val screenTime: Boolean,
    val clock: Boolean,
    val homeApps: Boolean,
    val appDrawer: Boolean,
    val gestures: Boolean,
    val features: Boolean,
    val permissions: Boolean,
    val about: Boolean,
) {
    val homeHeader: Boolean get() = homeLayout || screenTime || clock || homeApps
    val anyVisible: Boolean
        get() = defaultLauncher || appearance || homeHeader || appDrawer || gestures || features || permissions || about

    companion object {
        val ALL_VISIBLE =
            SettingsSearchFlags(
                defaultLauncher = true,
                appearance = true,
                homeLayout = true,
                screenTime = true,
                clock = true,
                homeApps = true,
                appDrawer = true,
                gestures = true,
                features = true,
                permissions = true,
                about = true,
            )
    }
}

@Composable
private fun rememberSettingsSearchIndex(privateSpaceAvailable: Boolean): SettingsSearchIndex {
    val resources = LocalResources.current
    val locale = LocalConfiguration.current.locales[0]
    return remember(resources, locale, privateSpaceAvailable) {
        val homeTitle = resources.getString(R.string.settings_group_home)
        SettingsSearchIndex(
            defaultLauncherTerms =
                listOf(
                    resources.getString(R.string.change_default_launcher),
                    resources.getString(R.string.manage_default_home_settings),
                ),
            appearanceTerms =
                listOf(
                    resources.getString(R.string.settings_group_appearance),
                    resources.getString(R.string.settings_section_font_style),
                    resources.getString(R.string.settings_launcher_font),
                    resources.getString(R.string.settings_system_display),
                    resources.getString(R.string.settings_system_wallpaper),
                    resources.getString(R.string.settings_section_system_bars),
                    resources.getString(R.string.notification_bar),
                    resources.getString(R.string.settings_status_bar_subtitle),
                    resources.getString(R.string.settings_section_motion),
                    resources.getString(R.string.animation_speed),
                    resources.getString(R.string.animation_speed_subtitle),
                ) + FontCatalog.searchTerms,
            homeLayoutTerms =
                listOf(
                    homeTitle,
                    resources.getString(R.string.settings_section_home_layout),
                    resources.getString(R.string.settings_show_clock),
                    resources.getString(R.string.show_date_time),
                    resources.getString(R.string.settings_show_home_apps),
                    resources.getString(R.string.settings_section_order),
                    resources.getString(R.string.clock_first),
                    resources.getString(R.string.apps_first),
                    resources.getString(R.string.clock_section_weight),
                    resources.getString(R.string.settings_side_padding),
                ),
            screenTimeTerms =
                listOf(
                    homeTitle,
                    resources.getString(R.string.screen_time),
                    resources.getString(R.string.settings_screen_time_home),
                    resources.getString(R.string.settings_screen_time_apps),
                    resources.getString(R.string.settings_screen_time_apps_subtitle),
                    resources.getString(R.string.perm_usage_access),
                    resources.getString(R.string.screen_time_size),
                ),
            clockTerms =
                listOf(
                    homeTitle,
                    resources.getString(R.string.settings_section_clock),
                    resources.getString(R.string.settings_section_clock_style),
                    resources.getString(R.string.settings_24_hour),
                    resources.getString(R.string.settings_show_seconds),
                    resources.getString(R.string.settings_clock_horizontal),
                    resources.getString(R.string.settings_clock_vertical),
                    resources.getString(R.string.clock_size),
                    resources.getString(R.string.date_size),
                    resources.getString(R.string.settings_clock_weight),
                    resources.getString(R.string.settings_clock_color),
                    resources.getString(R.string.settings_clock_opacity),
                ),
            homeAppsTerms =
                listOf(
                    homeTitle,
                    resources.getString(R.string.settings_section_home_apps),
                    resources.getString(R.string.settings_section_apps_layout),
                    resources.getString(R.string.settings_section_apps_style),
                    resources.getString(R.string.settings_max_home_apps),
                    resources.getString(R.string.settings_apps_horizontal),
                    resources.getString(R.string.settings_apps_vertical),
                    resources.getString(R.string.settings_app_spacing),
                    resources.getString(R.string.home_text_size),
                    resources.getString(R.string.settings_apps_weight),
                    resources.getString(R.string.settings_apps_color),
                    resources.getString(R.string.settings_apps_opacity),
                ),
            appDrawerTerms =
                buildList {
                    add(resources.getString(R.string.settings_group_app_drawer))
                    add(resources.getString(R.string.settings_section_app_list))
                    add(resources.getString(R.string.settings_show_alphabet))
                    add(resources.getString(R.string.auto_show_keyboard))
                    add(resources.getString(R.string.app_drawer_text_size))
                    add(resources.getString(R.string.settings_screen_time_apps))
                    add(resources.getString(R.string.private_space))
                    add(resources.getString(R.string.settings_enable_private_space))
                    add(resources.getString(R.string.settings_private_space_icon_color))
                    if (privateSpaceAvailable) {
                        add(resources.getString(R.string.private_space_placement))
                        add(resources.getString(R.string.private_space_placement_bottom))
                        add(resources.getString(R.string.private_space_placement_search_bar))
                    }
                },
            gesturesTerms =
                listOf(
                    resources.getString(R.string.settings_group_gestures_navigation),
                    resources.getString(R.string.settings_enable_gestures),
                    resources.getString(R.string.left_swipe_action),
                    resources.getString(R.string.right_swipe_action),
                    resources.getString(R.string.swipe_down_notifications),
                    resources.getString(R.string.content_swipe_to_back),
                    resources.getString(R.string.swipe_action_notification_summary),
                    resources.getString(R.string.swipe_action_widgets),
                    resources.getString(R.string.swipe_action_notes),
                    resources.getString(R.string.swipe_action_system_notifications),
                    resources.getString(R.string.swipe_action_open_app),
                ),
            featuresTerms =
                listOf(
                    resources.getString(R.string.settings_group_panels),
                    resources.getString(R.string.swipe_action_notification_summary),
                    resources.getString(R.string.swipe_action_widgets),
                    resources.getString(R.string.swipe_action_notes),
                    resources.getString(R.string.settings_notes_title_alignment),
                    resources.getString(R.string.widget_grid_title),
                    resources.getString(R.string.widget_grid_columns),
                    resources.getString(R.string.widget_grid_row_height),
                    resources.getString(R.string.widget_grid_spacing),
                ),
            permissionsTerms =
                listOf(
                    resources.getString(R.string.permissions),
                    resources.getString(R.string.permissions_intro),
                    resources.getString(R.string.settings_section_core_permissions),
                    resources.getString(R.string.settings_section_feature_permissions),
                    resources.getString(R.string.perm_notification_listener),
                    resources.getString(R.string.perm_usage_access),
                    resources.getString(R.string.perm_accessibility),
                    resources.getString(R.string.perm_default_home),
                    resources.getString(R.string.perm_query_apps),
                    resources.getString(R.string.perm_widgets),
                    resources.getString(R.string.perm_private_space),
                ),
            aboutTerms =
                listOf(
                    resources.getString(R.string.settings_group_about),
                    resources.getString(R.string.about),
                    resources.getString(R.string.developer_credits),
                    resources.getString(R.string.credits_author),
                    resources.getString(R.string.credits_repository),
                    resources.getString(R.string.settings_source_code),
                    resources.getString(R.string.settings_version),
                    resources.getString(R.string.settings_system_settings),
                ),
        )
    }
}

internal fun evaluateSettingsSearch(
    query: String,
    index: SettingsSearchIndex,
): SettingsSearchFlags {
    val needle = query.trim()
    if (needle.isEmpty()) return SettingsSearchFlags.ALL_VISIBLE
    return SettingsSearchFlags(
        defaultLauncher = matchesSettingsQuery(needle, index.defaultLauncherTerms),
        appearance = matchesSettingsQuery(needle, index.appearanceTerms),
        homeLayout = matchesSettingsQuery(needle, index.homeLayoutTerms),
        screenTime = matchesSettingsQuery(needle, index.screenTimeTerms),
        clock = matchesSettingsQuery(needle, index.clockTerms),
        homeApps = matchesSettingsQuery(needle, index.homeAppsTerms),
        appDrawer = matchesSettingsQuery(needle, index.appDrawerTerms),
        gestures = matchesSettingsQuery(needle, index.gesturesTerms),
        features = matchesSettingsQuery(needle, index.featuresTerms),
        permissions = matchesSettingsQuery(needle, index.permissionsTerms),
        about = matchesSettingsQuery(needle, index.aboutTerms),
    )
}

internal fun matchesSettingsQuery(
    trimmedNeedle: String,
    terms: List<String>,
): Boolean {
    if (trimmedNeedle.isEmpty()) return true
    return terms.any { it.contains(trimmedNeedle, ignoreCase = true) }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun DeveloperInfoDialog(
    onDismiss: () -> Unit,
    onOpenAuthor: () -> Unit = {},
    onOpenRepository: () -> Unit = {},
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.developer_credits), style = MaterialTheme.typography.titleLargeEmphasized) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(VoidDimens.rowSpacing)) {
                Text(stringResource(R.string.credits_made_by), style = MaterialTheme.typography.bodyMedium)
                Column(verticalArrangement = Arrangement.spacedBy(VoidDimens.segmentGap)) {
                    val segmentColors =
                        ListItemDefaults.segmentedColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        )
                    SegmentedListItem(
                        onClick = onOpenAuthor,
                        shapes = ListItemDefaults.segmentedShapes(0, 2),
                        colors = segmentColors,
                        leadingContent = {
                            Icon(Icons.Outlined.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                    ) {
                        Text(
                            text = stringResource(R.string.credits_author),
                            style = MaterialTheme.typography.bodyLargeEmphasized,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    SegmentedListItem(
                        onClick = onOpenRepository,
                        shapes = ListItemDefaults.segmentedShapes(1, 2),
                        colors = segmentColors,
                        leadingContent = {
                            Icon(Icons.Outlined.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                    ) {
                        Text(
                            text = stringResource(R.string.credits_repository),
                            style = MaterialTheme.typography.bodyLargeEmphasized,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.close)) }
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsHeader(
    onShowCredits: () -> Unit,
    onOpenSystemSettings: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(bottom = VoidDimens.sectionSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) { heading() },
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.settings_title_subtitle).uppercase(Locale.ROOT),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = HomeStyle.SUBTITLE_LETTER_SPACING_SP.sp,
            )
        }
        IconButton(onClick = onShowCredits, shapes = IconButtonDefaults.shapes()) {
            Icon(Icons.Outlined.Info, contentDescription = stringResource(R.string.developer_credits))
        }
        IconButton(onClick = onOpenSystemSettings, shapes = IconButtonDefaults.shapes()) {
            Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.settings_system_settings))
        }
    }
}

@Composable
private fun FontStyleSection(
    appFont: String,
    onOpenFontPicker: () -> Unit,
) {
    val context = LocalContext.current
    val resolution = rememberFontResolution(appFont)
    val repository = remember(context) { FontRepository.get(context) }
    val states by repository.states.collectAsStateWithLifecycle()
    val saved = remember(appFont) { FontCatalog.find(appFont) }
    val currentFontName =
        when (fontAvailability(resolution.reason, states.stateOf(appFont, FontCoverage.Full))) {
            FontAvailability.Available -> resolution.spec.displayName
            FontAvailability.Loading -> stringResource(R.string.font_subtitle_loading, saved?.displayName.orEmpty())
            FontAvailability.NotDownloaded -> stringResource(R.string.font_subtitle_not_downloaded, saved?.displayName.orEmpty())
            FontAvailability.NeedsPlayServices -> stringResource(R.string.font_subtitle_needs_play_services, saved?.displayName.orEmpty())
        }
    SettingsSection(
        title = stringResource(R.string.settings_section_font_style),
        items =
            listOf(
                {
                    SettingActionItem(
                        title = stringResource(R.string.settings_launcher_font),
                        subtitle = currentFontName,
                        icon = { Icon(Icons.Outlined.FontDownload, contentDescription = null) },
                        onClick = onOpenFontPicker,
                    )
                },
                {
                    SettingActionItem(
                        title = stringResource(R.string.settings_system_display),
                        subtitle = stringResource(R.string.settings_system_display_subtitle),
                        icon = { Icon(Icons.Outlined.Brightness4, contentDescription = null) },
                        external = true,
                        onClick = { context.startSafely(Intent(AndroidSettings.ACTION_DISPLAY_SETTINGS)) },
                    )
                },
                {
                    SettingActionItem(
                        title = stringResource(R.string.settings_system_wallpaper),
                        subtitle = stringResource(R.string.settings_system_wallpaper_subtitle),
                        icon = { Icon(Icons.Outlined.Wallpaper, contentDescription = null) },
                        external = true,
                        onClick = { context.startSafely(Intent(Intent.ACTION_SET_WALLPAPER)) },
                    )
                },
            ),
    )
}

/** The live Home preview at the top of the Home screen group: it redraws on every change below it. */
@Composable
private fun HomePreviewCard(state: MainUiState) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = VoidDimens.rowSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ScaledScreenPreview(scale = HOME_PREVIEW_CARD_SCALE) {
            HomePreviewContent(state = state)
        }
        Text(
            text = stringResource(R.string.preview_hold_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = VoidDimens.rowSpacing),
        )
    }
}

@Composable
private fun HomeLayoutSection(
    showClock: Boolean,
    onShowClockChange: (Boolean) -> Unit,
    showDate: Boolean,
    onShowDateChange: (Boolean) -> Unit,
    showHomeApps: Boolean,
    onShowHomeAppsChange: (Boolean) -> Unit,
    homeSectionOrder: String,
    onHomeSectionOrderChange: (String) -> Unit,
    clockSectionWeight: Float,
    onClockSectionWeightChange: (Float) -> Unit,
    homeSidePadding: Float,
    onHomeSidePaddingChange: (Float) -> Unit,
    holdHome: (Boolean) -> Unit,
) {
    SettingsSection(
        title = stringResource(R.string.settings_section_home_layout),
        items =
            listOf(
                {
                    SettingToggleItem(
                        title = stringResource(R.string.settings_show_clock),
                        subtitle = stringResource(R.string.settings_show_clock_subtitle),
                        icon = { Icon(Icons.Outlined.AccessTime, contentDescription = null) },
                        checked = showClock,
                        onCheckedChange = onShowClockChange,
                    )
                },
                {
                    SettingToggleItem(
                        title = stringResource(R.string.show_date_time),
                        subtitle = stringResource(R.string.settings_show_date_subtitle),
                        icon = { Icon(Icons.Outlined.DateRange, contentDescription = null) },
                        checked = showDate,
                        onCheckedChange = onShowDateChange,
                    )
                },
                {
                    SettingToggleItem(
                        title = stringResource(R.string.settings_show_home_apps),
                        subtitle = stringResource(R.string.settings_show_home_apps_subtitle),
                        icon = { Icon(Icons.AutoMirrored.Outlined.ViewList, contentDescription = null) },
                        checked = showHomeApps,
                        onCheckedChange = onShowHomeAppsChange,
                    )
                },
                {
                    SettingChoiceItem(
                        title = stringResource(R.string.settings_section_order),
                        icon = { Icon(Icons.Outlined.SwapVert, contentDescription = null) },
                        selected = homeSectionOrder,
                        options =
                            listOf(
                                "clock_first" to stringResource(R.string.clock_first),
                                "apps_first" to stringResource(R.string.apps_first),
                            ),
                        onSelected = onHomeSectionOrderChange,
                    )
                },
                {
                    val clockPct = (clockSectionWeight * 100).roundToInt()
                    SettingSliderItem(
                        title = stringResource(R.string.clock_section_weight),
                        subtitle = stringResource(R.string.settings_split_subtitle, clockPct, 100 - clockPct),
                        icon = { Icon(Icons.Outlined.HorizontalSplit, contentDescription = null) },
                        value = clockSectionWeight,
                        range = HomeLayoutHelper.MIN_CLOCK_WEIGHT..HomeLayoutHelper.MAX_CLOCK_WEIGHT,
                        valueText = { "${(it * 100).roundToInt()}%" },
                        onHoldingChanged = holdHome,
                        onChanged = onClockSectionWeightChange,
                    )
                },
                {
                    SettingSliderItem(
                        title = stringResource(R.string.settings_side_padding),
                        subtitle = stringResource(R.string.settings_side_padding_subtitle),
                        icon = { Icon(Icons.Outlined.WidthNormal, contentDescription = null) },
                        value = homeSidePadding,
                        range = HomeStyle.MIN_SIDE_PADDING_DP..HomeStyle.MAX_SIDE_PADDING_DP,
                        valueText = { "${it.roundToInt()} dp" },
                        onHoldingChanged = holdHome,
                        onChanged = onHomeSidePaddingChange,
                    )
                },
            ),
    )
}

@Composable
private fun ClockFormatSection(
    use24HourClock: Boolean,
    onUse24HourClockChange: (Boolean) -> Unit,
    showSeconds: Boolean,
    onShowSecondsChange: (Boolean) -> Unit,
    clockHorizontalAlignment: Int,
    onClockHorizontalAlignmentChange: (Int) -> Unit,
    clockVerticalAlignment: Int,
    onClockVerticalAlignmentChange: (Int) -> Unit,
    clockSizeScale: Float,
    onClockSizeScaleChange: (Float) -> Unit,
    dateSizeScale: Float,
    onDateSizeScaleChange: (Float) -> Unit,
    holdHome: (Boolean) -> Unit,
) {
    val rows: SettingRows = mutableListOf()
    rows += {
        SettingToggleItem(
            title = stringResource(R.string.settings_24_hour),
            subtitle = stringResource(R.string.settings_24_hour_subtitle),
            icon = { Icon(Icons.Outlined.AccessTime, contentDescription = null) },
            checked = use24HourClock,
            onCheckedChange = onUse24HourClockChange,
        )
    }
    rows += {
        SettingToggleItem(
            title = stringResource(R.string.settings_show_seconds),
            subtitle = stringResource(R.string.settings_show_seconds_subtitle),
            icon = { Icon(Icons.Outlined.Timer, contentDescription = null) },
            checked = showSeconds,
            onCheckedChange = onShowSecondsChange,
        )
    }
    rows += {
        SettingChoiceItem(
            title = stringResource(R.string.settings_clock_horizontal),
            icon = { Icon(Icons.AutoMirrored.Outlined.FormatAlignLeft, contentDescription = null) },
            selected = clockHorizontalAlignment,
            options = horizontalOptions(),
            onSelected = onClockHorizontalAlignmentChange,
        )
    }
    rows += {
        SettingChoiceItem(
            title = stringResource(R.string.settings_clock_vertical),
            icon = { Icon(Icons.Outlined.VerticalAlignCenter, contentDescription = null) },
            selected = clockVerticalAlignment,
            options = verticalOptions(),
            onSelected = onClockVerticalAlignmentChange,
        )
    }
    rows += {
        SettingSliderItem(
            title = stringResource(R.string.clock_size),
            subtitle = stringResource(R.string.settings_clock_size_subtitle),
            icon = { Icon(Icons.Outlined.TextFields, contentDescription = null) },
            value = clockSizeScale,
            range = HomeStyle.MIN_SIZE_SCALE..HomeStyle.MAX_CLOCK_SIZE_SCALE,
            valueText = ::scaleText,
            onHoldingChanged = holdHome,
            onChanged = onClockSizeScaleChange,
        )
    }
    rows += {
        SettingSliderItem(
            title = stringResource(R.string.date_size),
            subtitle = stringResource(R.string.settings_date_size_subtitle),
            icon = { Icon(Icons.Outlined.DateRange, contentDescription = null) },
            value = dateSizeScale,
            range = HomeStyle.MIN_SIZE_SCALE..HomeStyle.MAX_CLOCK_SIZE_SCALE,
            valueText = ::scaleText,
            onHoldingChanged = holdHome,
            onChanged = onDateSizeScaleChange,
        )
    }
    SettingsSection(stringResource(R.string.settings_section_clock), rows)
}

@Composable
private fun ClockStyleSection(
    clockFontWeight: Int,
    onClockFontWeightChange: (Int) -> Unit,
    clockColor: String,
    onClockColorChange: (String) -> Unit,
    clockOpacity: Float,
    onClockOpacityChange: (Float) -> Unit,
    holdHome: (Boolean) -> Unit,
) {
    val rows: SettingRows = mutableListOf()
    addTextStyleRows(
        rows = rows,
        style = TextStyleRows(R.string.settings_clock_weight, R.string.settings_clock_color, R.string.settings_clock_opacity),
        fontWeight = clockFontWeight,
        color = clockColor,
        opacity = clockOpacity,
        onFontWeightChange = onClockFontWeightChange,
        onColorChange = onClockColorChange,
        onOpacityChange = onClockOpacityChange,
        holdHome = holdHome,
    )
    SettingsSection(stringResource(R.string.settings_section_clock_style), rows)
}

@Composable
private fun HomeAppsLayoutSection(
    maxHomeApps: Int,
    onMaxHomeAppsChange: (Int) -> Unit,
    appHorizontalAlignment: Int,
    onAppHorizontalAlignmentChange: (Int) -> Unit,
    appVerticalAlignment: Int,
    onAppVerticalAlignmentChange: (Int) -> Unit,
    appSpacing: Float,
    onAppSpacingChange: (Float) -> Unit,
    holdHome: (Boolean) -> Unit,
) {
    val rows: SettingRows = mutableListOf()
    rows += {
        SettingCounterItem(
            title = stringResource(R.string.settings_max_home_apps),
            subtitle = stringResource(R.string.settings_max_home_apps_subtitle),
            icon = { Icon(Icons.Outlined.FormatListNumbered, contentDescription = null) },
            value = maxHomeApps,
            range = 1..10,
            onChange = onMaxHomeAppsChange,
        )
    }
    rows += {
        SettingChoiceItem(
            title = stringResource(R.string.settings_apps_horizontal),
            icon = { Icon(Icons.AutoMirrored.Outlined.FormatAlignLeft, contentDescription = null) },
            selected = appHorizontalAlignment,
            options = horizontalOptions(),
            onSelected = onAppHorizontalAlignmentChange,
        )
    }
    rows += {
        SettingChoiceItem(
            title = stringResource(R.string.settings_apps_vertical),
            icon = { Icon(Icons.Outlined.VerticalAlignCenter, contentDescription = null) },
            selected = appVerticalAlignment,
            options = verticalOptions(),
            onSelected = onAppVerticalAlignmentChange,
        )
    }
    rows += {
        SettingSliderItem(
            title = stringResource(R.string.settings_app_spacing),
            subtitle = stringResource(R.string.settings_app_spacing_subtitle),
            icon = { Icon(Icons.Outlined.FormatLineSpacing, contentDescription = null) },
            value = appSpacing,
            range = 0f..HomeStyle.MAX_APP_SPACING,
            valueText = { it.roundToInt().toString() },
            onHoldingChanged = holdHome,
            onChanged = onAppSpacingChange,
        )
    }
    SettingsSection(stringResource(R.string.settings_section_apps_layout), rows)
}

@Composable
private fun HomeAppsStyleSection(
    homeTextSize: Float,
    onHomeTextSizeChange: (Float) -> Unit,
    homeAppsFontWeight: Int,
    onHomeAppsFontWeightChange: (Int) -> Unit,
    homeAppsColor: String,
    onHomeAppsColorChange: (String) -> Unit,
    homeAppsOpacity: Float,
    onHomeAppsOpacityChange: (Float) -> Unit,
    holdHome: (Boolean) -> Unit,
) {
    val rows: SettingRows = mutableListOf()
    rows += {
        SettingSliderItem(
            title = stringResource(R.string.home_text_size),
            subtitle = stringResource(R.string.settings_home_text_size_subtitle),
            icon = { Icon(Icons.Outlined.TextFields, contentDescription = null) },
            value = homeTextSize,
            range = HomeStyle.MIN_SIZE_SCALE..HomeStyle.MAX_APP_SIZE_SCALE,
            valueText = ::scaleText,
            onHoldingChanged = holdHome,
            onChanged = onHomeTextSizeChange,
        )
    }
    addTextStyleRows(
        rows = rows,
        style = TextStyleRows(R.string.settings_apps_weight, R.string.settings_apps_color, R.string.settings_apps_opacity),
        fontWeight = homeAppsFontWeight,
        color = homeAppsColor,
        opacity = homeAppsOpacity,
        onFontWeightChange = onHomeAppsFontWeightChange,
        onColorChange = onHomeAppsColorChange,
        onOpacityChange = onHomeAppsOpacityChange,
        holdHome = holdHome,
    )
    SettingsSection(stringResource(R.string.settings_section_apps_style), rows)
}

@Composable
private fun AppDrawerListSection(
    showAlphabetCategories: Boolean,
    onShowAlphabetCategoriesChange: (Boolean) -> Unit,
    autoShowKeyboard: Boolean,
    onAutoShowKeyboardChange: (Boolean) -> Unit,
    drawerTextSize: Float,
    onDrawerTextSizeChange: (Float) -> Unit,
    showAppScreenTime: Boolean,
    showScreenTime: Boolean,
    onShowAppScreenTimeChange: (Boolean) -> Unit,
    holdDrawer: (Boolean) -> Unit,
) {
    SettingsSection(
        title = stringResource(R.string.settings_section_app_list),
        items =
            listOf(
                {
                    SettingToggleItem(
                        title = stringResource(R.string.settings_show_alphabet),
                        subtitle = stringResource(R.string.settings_show_alphabet_subtitle),
                        icon = { Icon(Icons.Outlined.SortByAlpha, contentDescription = null) },
                        checked = showAlphabetCategories,
                        onCheckedChange = onShowAlphabetCategoriesChange,
                    )
                },
                {
                    SettingToggleItem(
                        title = stringResource(R.string.auto_show_keyboard),
                        subtitle = stringResource(R.string.settings_auto_keyboard_subtitle),
                        icon = { Icon(Icons.Outlined.Keyboard, contentDescription = null) },
                        checked = autoShowKeyboard,
                        onCheckedChange = onAutoShowKeyboardChange,
                    )
                },
                {
                    SettingSliderItem(
                        title = stringResource(R.string.app_drawer_text_size),
                        subtitle = stringResource(R.string.settings_drawer_text_size_subtitle),
                        icon = { Icon(Icons.Outlined.TextFields, contentDescription = null) },
                        value = drawerTextSize,
                        range = HomeStyle.MIN_SIZE_SCALE..HomeStyle.MAX_APP_SIZE_SCALE,
                        valueText = ::scaleText,
                        onHoldingChanged = holdDrawer,
                        onChanged = onDrawerTextSizeChange,
                    )
                },
                {
                    SettingToggleItem(
                        title = stringResource(R.string.settings_screen_time_apps),
                        subtitle = stringResource(R.string.settings_screen_time_apps_subtitle),
                        icon = { Icon(Icons.Outlined.Apps, contentDescription = null) },
                        checked = showAppScreenTime,
                        enabled = showScreenTime,
                        onCheckedChange = onShowAppScreenTimeChange,
                    )
                },
            ),
    )
}

@Composable
private fun ScreenTimeSection(
    showScreenTime: Boolean,
    onShowScreenTimeChange: (Boolean) -> Unit,
    showAppScreenTime: Boolean,
    onShowAppScreenTimeChange: (Boolean) -> Unit,
    screenTimeSizeScale: Float,
    onScreenTimeSizeScaleChange: (Float) -> Unit,
    snackbarHostState: SnackbarHostState,
    holdHome: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val usageRedirected = stringResource(R.string.settings_usage_access_redirected)
    val screenTimeEnabled = stringResource(R.string.settings_screen_time_enabled)
    var usageAccessGranted by remember(context) { mutableStateOf(FeatureAvailability.isUsageAccessGranted(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        usageAccessGranted = FeatureAvailability.isUsageAccessGranted(context)
    }
    SettingsSection(
        title = stringResource(R.string.screen_time),
        description = stringResource(R.string.settings_screen_time_description),
        items =
            listOf(
                {
                    SettingToggleItem(
                        title = stringResource(R.string.settings_screen_time_home),
                        subtitle = stringResource(R.string.settings_screen_time_subtitle),
                        icon = { Icon(Icons.Outlined.Timelapse, contentDescription = null) },
                        checked = showScreenTime,
                        onCheckedChange = { enabled ->
                            onShowScreenTimeChange(enabled)
                            if (!enabled) return@SettingToggleItem
                            if (usageAccessGranted) {
                                scope.launch { snackbarHostState.showSnackbar(screenTimeEnabled) }
                            } else {
                                Log.i(TAG, "screen_time_usage_access_requested")
                                context.startSafely(Intent(AndroidSettings.ACTION_USAGE_ACCESS_SETTINGS))
                                scope.launch { snackbarHostState.showSnackbar(usageRedirected) }
                            }
                        },
                    )
                },
                {
                    SettingToggleItem(
                        title = stringResource(R.string.settings_screen_time_apps),
                        subtitle = stringResource(R.string.settings_screen_time_apps_subtitle),
                        icon = { Icon(Icons.Outlined.Apps, contentDescription = null) },
                        checked = showAppScreenTime,
                        enabled = showScreenTime,
                        onCheckedChange = onShowAppScreenTimeChange,
                    )
                },
                {
                    SettingActionItem(
                        title = stringResource(R.string.perm_usage_access),
                        subtitle =
                            stringResource(
                                if (usageAccessGranted) {
                                    R.string.settings_screen_time_access_granted
                                } else {
                                    R.string.settings_screen_time_access_needed
                                },
                            ),
                        icon = { Icon(Icons.Outlined.QueryStats, contentDescription = null) },
                        external = true,
                        onClick = { context.startSafely(Intent(AndroidSettings.ACTION_USAGE_ACCESS_SETTINGS)) },
                    )
                },
                {
                    SettingSliderItem(
                        title = stringResource(R.string.screen_time_size),
                        subtitle = stringResource(R.string.settings_screen_time_size_subtitle),
                        icon = { Icon(Icons.Outlined.TextFields, contentDescription = null) },
                        value = screenTimeSizeScale,
                        range = HomeStyle.MIN_SIZE_SCALE..HomeStyle.MAX_CLOCK_SIZE_SCALE,
                        valueText = ::scaleText,
                        onHoldingChanged = holdHome,
                        onChanged = onScreenTimeSizeScaleChange,
                    )
                },
            ),
    )
}

private data class TextStyleRows(
    val weightTitle: Int,
    val colorTitle: Int,
    val opacityTitle: Int,
)

private fun addTextStyleRows(
    rows: SettingRows,
    style: TextStyleRows,
    fontWeight: Int,
    color: String,
    opacity: Float,
    onFontWeightChange: (Int) -> Unit,
    onColorChange: (String) -> Unit,
    onOpacityChange: (Float) -> Unit,
    holdHome: (Boolean) -> Unit,
) {
    rows += {
        SettingChoiceItem(
            title = stringResource(style.weightTitle),
            icon = { Icon(Icons.Outlined.FormatBold, contentDescription = null) },
            selected = fontWeight,
            options = HomeStyle.fontWeights.map { weight -> weight to stringResource(weight.weightLabelRes()) },
            onSelected = onFontWeightChange,
        )
    }
    rows += {
        SettingColorItem(
            title = stringResource(style.colorTitle),
            subtitle = "",
            icon = { Icon(Icons.Outlined.Palette, contentDescription = null) },
            color = HomeColor.parse(color),
            onPick = { onColorChange(it.key) },
        )
    }
    rows += {
        SettingSliderItem(
            title = stringResource(style.opacityTitle),
            subtitle = "",
            icon = { Icon(Icons.Outlined.Opacity, contentDescription = null) },
            value = opacity,
            range = HomeStyle.MIN_OPACITY..HomeStyle.MAX_OPACITY,
            valueText = { "${(it * 100).roundToInt()}%" },
            onHoldingChanged = holdHome,
            onChanged = onOpacityChange,
        )
    }
}

@Composable
private fun PrivateSpaceSection(
    privateSpaceEnabled: Boolean,
    onPrivateSpaceEnabledChange: (Boolean) -> Unit,
    privateSpacePlacement: String,
    onPrivateSpacePlacementChange: (String) -> Unit,
    iconColor: String,
    onIconColorChange: (String) -> Unit,
    isPrivateSpaceConfigured: Boolean,
    privateSpaceAvailable: Boolean,
    snackbarHostState: SnackbarHostState,
) {
    val scope = rememberCoroutineScope()
    val notConfigured = stringResource(R.string.settings_private_space_not_configured)
    val enabledMessage = stringResource(R.string.settings_private_space_enabled)
    val disabledMessage = stringResource(R.string.settings_private_space_disabled)
    val active = privateSpaceEnabled && isPrivateSpaceConfigured
    val rows: SettingRows = mutableListOf()
    rows += {
        SettingToggleItem(
            title = stringResource(R.string.settings_enable_private_space),
            subtitle =
                stringResource(
                    if (isPrivateSpaceConfigured) {
                        R.string.settings_private_space_subtitle
                    } else {
                        R.string.settings_private_space_not_configured
                    },
                ),
            icon = { Icon(Icons.Outlined.Security, contentDescription = null) },
            checked = active,
            onCheckedChange = {
                if (!isPrivateSpaceConfigured) {
                    scope.launch { snackbarHostState.showSnackbar(notConfigured) }
                } else {
                    onPrivateSpaceEnabledChange(it)
                    scope.launch { snackbarHostState.showSnackbar(if (it) enabledMessage else disabledMessage) }
                }
            },
        )
    }
    if (active && privateSpaceAvailable) {
        rows += {
            SettingChoiceItem(
                title = stringResource(R.string.private_space_placement),
                subtitle = stringResource(R.string.private_space_placement_subtitle),
                icon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                selected = privateSpacePlacement,
                options =
                    listOf(
                        Prefs.PrivateSpacePlacement.BOTTOM to stringResource(R.string.private_space_placement_bottom),
                        Prefs.PrivateSpacePlacement.SEARCH_BAR to stringResource(R.string.private_space_placement_search_bar),
                    ),
                onSelected = onPrivateSpacePlacementChange,
            )
        }
    }
    if (active) {
        rows += {
            SettingColorItem(
                title = stringResource(R.string.settings_private_space_icon_color),
                subtitle = stringResource(R.string.settings_private_space_icon_color_subtitle),
                icon = { Icon(Icons.Outlined.Palette, contentDescription = null) },
                color = HomeColor.parse(iconColor),
                onPick = { onIconColorChange(it.key) },
            )
        }
    }
    SettingsSection(stringResource(R.string.private_space), rows)
}

private data class EnabledPanels(
    val summary: Boolean,
    val widgets: Boolean,
    val notes: Boolean,
)

private data class SwipeSide(
    val action: String,
    val appPackage: String,
)

@Composable
private fun GesturesSection(
    enableGestures: Boolean,
    onEnableGesturesChange: (Boolean) -> Unit,
    enableSwipeDownNotifications: Boolean,
    onEnableSwipeDownNotificationsChange: (Boolean) -> Unit,
    panels: EnabledPanels,
    left: SwipeSide,
    onLeftSwipeActionChange: (String) -> Unit,
    right: SwipeSide,
    onRightSwipeActionChange: (String) -> Unit,
    contentSwipeToBack: Boolean,
    onContentSwipeToBackChange: (Boolean) -> Unit,
    snackbarHostState: SnackbarHostState,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val grantNotificationAccess = stringResource(R.string.grant_notification_access)
    val rows: SettingRows = mutableListOf()
    rows += {
        SettingToggleItem(
            title = stringResource(R.string.settings_enable_gestures),
            subtitle = stringResource(R.string.settings_enable_gestures_subtitle),
            icon = { Icon(Icons.Outlined.Swipe, contentDescription = null) },
            checked = enableGestures,
            onCheckedChange = onEnableGesturesChange,
        )
    }
    if (enableGestures) {
        rows += {
            SwipeActionSelector(
                label = stringResource(R.string.left_swipe_action),
                hint = stringResource(R.string.swipe_left_hint),
                icon = { Icon(Icons.Outlined.SwipeLeft, contentDescription = null) },
                side = left,
                excludeAction = right.action,
                panels = panels,
                onChanged = onLeftSwipeActionChange,
            )
        }
        rows += {
            SwipeActionSelector(
                label = stringResource(R.string.right_swipe_action),
                hint = stringResource(R.string.swipe_right_hint),
                icon = { Icon(Icons.Outlined.SwipeRight, contentDescription = null) },
                side = right,
                excludeAction = left.action,
                panels = panels,
                onChanged = onRightSwipeActionChange,
            )
        }
    }
    rows += {
        SettingToggleItem(
            title = stringResource(R.string.swipe_down_notifications),
            subtitle = stringResource(R.string.swipe_down_notifications_subtitle),
            icon = { Icon(Icons.Outlined.SwipeDown, contentDescription = null) },
            checked = enableSwipeDownNotifications,
            onCheckedChange = { enabled ->
                if (enabled && !FeatureAvailability.isNotificationListenerEnabled(context)) {
                    context.startSafely(Intent(AndroidSettings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    scope.launch { snackbarHostState.showSnackbar(grantNotificationAccess) }
                }
                onEnableSwipeDownNotificationsChange(enabled)
            },
        )
    }
    SettingsSection(stringResource(R.string.settings_section_swipes), rows)
    SettingsSection(
        title = stringResource(R.string.settings_section_navigation),
        items =
            listOf {
                SettingToggleItem(
                    title = stringResource(R.string.content_swipe_to_back),
                    subtitle = stringResource(R.string.content_swipe_to_back_subtitle),
                    icon = { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null) },
                    checked = contentSwipeToBack,
                    onCheckedChange = onContentSwipeToBackChange,
                )
            },
    )
}

@Composable
private fun FeaturesSection(
    panels: EnabledPanels,
    onEnableSummaryChange: (Boolean) -> Unit,
    onEnableWidgetsChange: (Boolean) -> Unit,
    onEnableNotesChange: (Boolean) -> Unit,
    notesTitleAlignment: Int,
    onNotesTitleAlignmentChange: (Int) -> Unit,
    widgetGridConfig: WidgetLayoutHelper.GridConfig,
    onWidgetGridConfigChange: (WidgetLayoutHelper.GridConfig) -> Unit,
    snackbarHostState: SnackbarHostState,
) {
    val context = LocalContext.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val scope = rememberCoroutineScope()
    val grantSummaryAccess = stringResource(R.string.settings_summary_needs_access)
    val rows: SettingRows = mutableListOf()
    rows += {
        SettingToggleItem(
            title = stringResource(R.string.swipe_action_notification_summary),
            subtitle = stringResource(R.string.settings_summary_subtitle),
            icon = { Icon(Icons.Outlined.Summarize, contentDescription = null) },
            checked = panels.summary,
            onCheckedChange = { enabled ->
                if (enabled && !FeatureAvailability.isNotificationListenerEnabled(context)) {
                    context.startSafely(Intent(AndroidSettings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    scope.launch { snackbarHostState.showSnackbar(grantSummaryAccess) }
                    return@SettingToggleItem
                }
                onEnableSummaryChange(enabled)
            },
        )
    }
    rows += {
        SettingToggleItem(
            title = stringResource(R.string.swipe_action_widgets),
            subtitle = stringResource(R.string.settings_widgets_subtitle),
            icon = { Icon(Icons.Outlined.Widgets, contentDescription = null) },
            checked = panels.widgets,
            onCheckedChange = onEnableWidgetsChange,
        )
    }
    rows += {
        SettingToggleItem(
            title = stringResource(R.string.swipe_action_notes),
            subtitle = stringResource(R.string.settings_notes_subtitle),
            icon = { Icon(Icons.Outlined.EditNote, contentDescription = null) },
            checked = panels.notes,
            onCheckedChange = onEnableNotesChange,
        )
    }
    if (panels.notes) {
        rows += {
            SettingChoiceItem(
                title = stringResource(R.string.settings_notes_title_alignment),
                icon = { Icon(Icons.AutoMirrored.Outlined.FormatAlignLeft, contentDescription = null) },
                selected = notesTitleAlignment,
                options = horizontalOptions(),
                onSelected = onNotesTitleAlignmentChange,
            )
        }
    }
    SettingsSection(stringResource(R.string.settings_section_panels), rows)

    if (panels.widgets) {
        val effectiveGrid = widgetGridConfig.coerceForWidth(screenWidthDp, VoidDimens.screenPadding.value)
        val maxColumns = WidgetLayoutHelper.maxColumnsForWidth(screenWidthDp, VoidDimens.screenPadding.value, effectiveGrid.spacingDp)
        val cellWidthDp = effectiveGrid.resolvedCellWidthDp(screenWidthDp, VoidDimens.screenPadding.value)
        val effectiveRowHeightDp = effectiveGrid.resolvedRowHeightDp(cellWidthDp)
        val columnOptions = (WidgetLayoutHelper.MIN_GRID_COLUMNS..maxColumns).map { it to "$it" }
        val gridRows: SettingRows = mutableListOf()
        gridRows += {
            SettingChoiceItem(
                title = stringResource(R.string.widget_grid_columns),
                subtitle = stringResource(R.string.widget_grid_columns_subtitle, maxColumns),
                icon = { Icon(Icons.Outlined.GridView, contentDescription = null) },
                selected = effectiveGrid.columns,
                options = columnOptions,
                maxConnectedOptions = WIDGET_GRID_CONNECTED_MAX_OPTIONS,
                onSelected = { cols -> onWidgetGridConfigChange(effectiveGrid.copy(columns = cols)) },
            )
        }
        gridRows += {
            SettingToggleItem(
                title = stringResource(R.string.widget_grid_square),
                subtitle = stringResource(R.string.widget_grid_row_height_auto, cellWidthDp),
                icon = { Icon(Icons.Outlined.CheckBoxOutlineBlank, contentDescription = null) },
                checked = effectiveGrid.rowHeightDp <= 0,
                onCheckedChange = { square ->
                    val nextHeight =
                        if (square) {
                            0
                        } else {
                            cellWidthDp.coerceIn(
                                WidgetLayoutHelper.MIN_ROW_HEIGHT_DP,
                                WidgetLayoutHelper.MAX_ROW_HEIGHT_DP,
                            )
                        }
                    onWidgetGridConfigChange(effectiveGrid.copy(rowHeightDp = nextHeight))
                },
            )
        }
        gridRows += {
            val resources = LocalResources.current
            val rowAutoLabel = stringResource(R.string.widget_grid_row_height_auto, cellWidthDp)
            SettingSliderItem(
                title = stringResource(R.string.widget_grid_row_height),
                subtitle = stringResource(R.string.widget_grid_row_height_subtitle),
                icon = { Icon(Icons.Outlined.SwapVert, contentDescription = null) },
                value = effectiveRowHeightDp.toFloat(),
                range = WidgetLayoutHelper.MIN_ROW_HEIGHT_DP.toFloat()..WidgetLayoutHelper.MAX_ROW_HEIGHT_DP.toFloat(),
                valueText = { raw ->
                    if (effectiveGrid.rowHeightDp <= 0) {
                        rowAutoLabel
                    } else {
                        resources.getString(R.string.widget_grid_row_height_dp, raw.roundToInt())
                    }
                },
                onChanged = { raw ->
                    onWidgetGridConfigChange(effectiveGrid.copy(rowHeightDp = raw.roundToInt()))
                },
            )
        }
        gridRows += {
            val resources = LocalResources.current
            SettingSliderItem(
                title = stringResource(R.string.widget_grid_spacing),
                subtitle = stringResource(R.string.widget_grid_spacing_subtitle),
                icon = { Icon(Icons.Outlined.FormatLineSpacing, contentDescription = null) },
                value = effectiveGrid.spacingDp.toFloat(),
                range = WidgetLayoutHelper.MIN_GRID_SPACING_DP.toFloat()..WidgetLayoutHelper.MAX_GRID_SPACING_DP.toFloat(),
                valueText = { raw ->
                    resources.getString(R.string.widget_grid_spacing_dp, raw.roundToInt())
                },
                onChanged = { raw ->
                    onWidgetGridConfigChange(effectiveGrid.copy(spacingDp = raw.roundToInt()))
                },
            )
        }
        SettingsSection(stringResource(R.string.widget_grid_title), gridRows)
    }
}

@Composable
private fun PermissionsSection() {
    val context = LocalContext.current
    val appDetails =
        Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.fromParts("package", context.packageName, null))

    fun action(
        titleRes: Int,
        bodyRes: Int,
        icon: ImageVector,
        intent: () -> Intent,
        fallback: Intent? = null,
    ): @Composable () -> Unit =
        {
            SettingActionItem(
                title = stringResource(titleRes),
                subtitle = stringResource(bodyRes),
                icon = { Icon(icon, contentDescription = null) },
                external = true,
                onClick = { context.startSafely(intent(), fallback) },
            )
        }
    SettingsSection(
        title = stringResource(R.string.settings_section_core_permissions),
        description = stringResource(R.string.permissions_intro),
        items =
            listOf(
                action(R.string.perm_default_home, R.string.perm_default_home_body, Icons.Outlined.Home, {
                    Intent(AndroidSettings.ACTION_HOME_SETTINGS)
                }),
                action(R.string.settings_app_info, R.string.settings_app_info_subtitle, Icons.Outlined.AppSettingsAlt, {
                    Intent(appDetails)
                }),
                action(R.string.perm_query_apps, R.string.perm_query_apps_body, Icons.Outlined.Apps, {
                    Intent(appDetails)
                }),
            ),
    )
    SettingsSection(
        title = stringResource(R.string.settings_section_feature_permissions),
        items =
            listOf(
                action(R.string.perm_notification_listener, R.string.perm_notification_listener_body, Icons.Outlined.Notifications, {
                    Intent(AndroidSettings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                }),
                action(R.string.perm_usage_access, R.string.perm_usage_access_body, Icons.Outlined.QueryStats, {
                    Intent(AndroidSettings.ACTION_USAGE_ACCESS_SETTINGS)
                }),
                action(R.string.perm_accessibility, R.string.perm_accessibility_body, Icons.Outlined.Accessibility, {
                    Intent(AndroidSettings.ACTION_ACCESSIBILITY_SETTINGS)
                }),
                action(R.string.perm_widgets, R.string.perm_widgets_body, Icons.Outlined.Widgets, { Intent(appDetails) }),
                action(
                    R.string.perm_private_space,
                    R.string.perm_private_space_body,
                    Icons.Outlined.Security,
                    { Intent("android.settings.PRIVATE_SPACE_SETTINGS") },
                    fallback = Intent(AndroidSettings.ACTION_SECURITY_SETTINGS),
                ),
            ),
    )
}

@Composable
private fun AboutSection(onShowCredits: () -> Unit) {
    val context = LocalContext.current
    SettingsSection(
        title = stringResource(R.string.settings_system_settings),
        items =
            listOf(
                {
                    SettingActionItem(
                        title = stringResource(R.string.change_default_launcher),
                        subtitle = stringResource(R.string.manage_default_home_settings),
                        icon = { Icon(Icons.Outlined.Home, contentDescription = null) },
                        external = true,
                        onClick = {
                            context.startSafely(
                                Intent(AndroidSettings.ACTION_HOME_SETTINGS),
                                fallback = Intent(AndroidSettings.ACTION_SETTINGS),
                            )
                        },
                    )
                },
                {
                    SettingActionItem(
                        title = stringResource(R.string.settings_system_settings),
                        subtitle = stringResource(R.string.settings_app_info_subtitle),
                        icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                        external = true,
                        onClick = { context.startSafely(Intent(AndroidSettings.ACTION_SETTINGS)) },
                    )
                },
            ),
    )
    SettingsSection(
        title = stringResource(R.string.about),
        items =
            listOf(
                {
                    SettingActionItem(
                        title = stringResource(R.string.developer_credits),
                        subtitle = stringResource(R.string.settings_credits_subtitle),
                        icon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                        onClick = onShowCredits,
                    )
                },
                {
                    SettingActionItem(
                        title = stringResource(R.string.credits_repository),
                        subtitle = stringResource(R.string.settings_source_code_subtitle),
                        icon = { Icon(Icons.Outlined.Code, contentDescription = null) },
                        external = true,
                        onClick = {
                            context.startSafely(Intent(Intent.ACTION_VIEW, "https://github.com/knownassurajit/void".toUri()))
                        },
                    )
                },
                {
                    SettingActionItem(
                        title = stringResource(R.string.settings_version),
                        subtitle = BuildConfig.VERSION_NAME,
                        icon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                        trailing = null,
                        onClick = {},
                    )
                },
            ),
    )
}

@Composable
private fun horizontalOptions(): List<Pair<Int, String>> =
    listOf(
        Gravity.START to stringResource(R.string.left),
        Gravity.CENTER_HORIZONTAL to stringResource(R.string.center),
        Gravity.END to stringResource(R.string.right),
    )

@Composable
private fun verticalOptions(): List<Pair<Int, String>> =
    listOf(
        Gravity.TOP to stringResource(R.string.top),
        Gravity.CENTER_VERTICAL to stringResource(R.string.middle),
        Gravity.BOTTOM to stringResource(R.string.bottom),
    )

private fun scaleText(value: Float): String = String.format(Locale.getDefault(), "%.1f×", value)

/**
 * The actions a swipe can run, in picker order. A panel whose feature is off is not offered, and a
 * panel already on the other swipe is not either (a panel enters from one edge).
 */
internal fun swipeActionChoices(
    excludeAction: String,
    enableSummary: Boolean,
    enableWidgets: Boolean,
    enableNotes: Boolean,
): List<String> =
    buildList {
        if (enableSummary) add(SwipeAction.NOTIFICATION_SUMMARY)
        if (enableWidgets) add(SwipeAction.WIDGETS)
        if (enableNotes) add(SwipeAction.NOTES)
        add(SwipeAction.NOTIFICATIONS)
        add(SwipeAction.APP)
        add(SwipeAction.NONE)
    }.filter { it != excludeAction || it == SwipeAction.NONE || it == SwipeAction.NOTIFICATIONS || it == SwipeAction.APP }

@Composable
private fun swipeActionLabel(action: String): String =
    stringResource(
        when (action) {
            SwipeAction.NOTIFICATION_SUMMARY -> R.string.swipe_action_notification_summary
            SwipeAction.WIDGETS -> R.string.swipe_action_widgets
            SwipeAction.NOTES -> R.string.swipe_action_notes
            SwipeAction.NOTIFICATIONS -> R.string.swipe_action_system_notifications
            SwipeAction.APP -> R.string.swipe_action_open_app
            else -> R.string.swipe_action_none
        },
    )

@Composable
private fun SwipeActionSelector(
    label: String,
    hint: String,
    icon: @Composable () -> Unit,
    side: SwipeSide,
    excludeAction: String,
    panels: EnabledPanels,
    onChanged: (String) -> Unit,
) {
    val context = LocalContext.current
    val choices =
        remember(excludeAction, panels) {
            swipeActionChoices(excludeAction, panels.summary, panels.widgets, panels.notes).toImmutableList()
        }
    var showDialog by remember { mutableStateOf(false) }
    val appLabel =
        remember(side.appPackage) {
            if (side.appPackage.isBlank()) {
                null
            } else {
                runCatching {
                    val pm = context.packageManager
                    pm.getApplicationLabel(pm.getApplicationInfoCompat(side.appPackage, 0)).toString()
                }.getOrNull()
            }
        }
    val actionText = swipeActionLabel(side.action)
    val current = if (side.action == SwipeAction.APP && appLabel != null) "$actionText · $appLabel" else actionText

    if (showDialog) {
        SwipeActionSelectorDialog(
            label = label,
            selectedAction = side.action,
            choices = choices,
            onSelect = { action ->
                onChanged(action)
                showDialog = false
            },
            onDismiss = { showDialog = false },
        )
    }

    SettingActionItem(
        title = label,
        subtitle = "$current\n$hint",
        icon = icon,
        onClick = { showDialog = true },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SwipeActionSelectorDialog(
    label: String,
    selectedAction: String,
    choices: ImmutableList<String>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val segmentColors =
        ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(label, style = MaterialTheme.typography.titleLargeEmphasized) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(VoidDimens.segmentGap),
            ) {
                choices.forEachIndexed { index, action ->
                    val selected = action == selectedAction
                    SegmentedListItem(
                        selected = selected,
                        onClick = { onSelect(action) },
                        shapes = ListItemDefaults.segmentedShapes(index, choices.size),
                        colors = segmentColors,
                        leadingContent = { RadioButton(selected = selected, onClick = null) },
                    ) {
                        Text(
                            text = swipeActionLabel(action),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.close)) }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsAppPickerSheet(
    onDismiss: () -> Unit,
    onAppSelected: (String) -> Unit,
) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<ImmutableList<Pair<String, String>>>(persistentListOf()) }
    var isLoading by remember { mutableStateOf(true) }
    var search by remember { mutableStateOf("") }
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )

    LaunchedEffect(Unit) {
        isLoading = true
        apps =
            withContext(Dispatchers.IO) {
                val pm = context.packageManager
                val intent = Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
                val activities = pm.queryIntentActivitiesCompat(intent, 0)
                activities
                    .map { it.loadLabel(pm).toString() to it.activityInfo.packageName }
                    .distinctBy { it.second }
                    .sortedBy { it.first.lowercase(Locale.getDefault()) }
                    .toImmutableList()
            }
        isLoading = false
    }

    val filtered =
        remember(apps, search) {
            val needle = search.trim()
            if (needle.isEmpty()) {
                apps
            } else {
                apps.filter { it.first.contains(needle, ignoreCase = true) }.toImmutableList()
            }
        }
    val sheetShape =
        MaterialTheme.shapes.extraLargeIncreased.copy(
            bottomStart = CornerSize(0.dp),
            bottomEnd = CornerSize(0.dp),
        )
    val itemColors =
        ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = sheetShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(APP_PICKER_HEIGHT_FRACTION)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = VoidDimens.screenPadding, vertical = VoidDimens.rowSpacing),
        ) {
            Text(
                text = stringResource(R.string.select_app),
                style = MaterialTheme.typography.titleLargeEmphasized,
                modifier = Modifier.padding(bottom = VoidDimens.rowSpacing),
            )
            VoidSearchField(
                query = search,
                onQueryChange = { search = it },
                hint = stringResource(R.string.search_apps),
                clearDescription = stringResource(R.string.font_search_clear),
                modifier = Modifier.padding(bottom = VoidDimens.rowSpacing),
            )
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
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(VoidDimens.segmentGap),
                    contentPadding = PaddingValues(bottom = VoidDimens.sectionBottomSpacer),
                ) {
                    itemsIndexed(
                        items = filtered,
                        key = { _, app -> app.second },
                        contentType = { _, _ -> "settings_picker_app" },
                    ) { index, app ->
                        SegmentedListItem(
                            onClick = { onAppSelected(app.second) },
                            shapes = ListItemDefaults.segmentedShapes(index, filtered.size),
                            colors = itemColors,
                        ) {
                            Text(
                                text = app.first,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun snapshotWidgetPlacements(
    prefs: Prefs,
    columns: Int,
): List<WidgetGrid.Placement> {
    val pinned = prefs.pinnedWidgets
    if (pinned.isEmpty()) return emptyList()
    val spans = prefs.widgetSpans.mapNotNull { WidgetLayoutHelper.parseSpan(it, columns) }.toMap()
    val positions = prefs.widgetPositions.mapNotNull { WidgetGrid.parseCell(it) }.toMap()
    return pinned.mapNotNull { key ->
        val span = spans[key] ?: return@mapNotNull null
        val cell = positions[key] ?: return@mapNotNull null
        WidgetGrid.Placement(key = key, cell = cell, span = span)
    }
}

// ── Previews ──

@Preview(showBackground = true, backgroundColor = 0xFF0A0A0A)
@Composable
private fun SettingsHubContentPreview() {
    VoidAppTheme(dynamicColor = false) {
        SettingsHubContent(
            searchQuery = "",
            onSearchQueryChange = {},
            onSelectCategory = {},
            onShowCredits = {},
            onOpenSystemSettings = {},
            onOpenDefaultLauncher = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0A0A0A)
@Composable
private fun SwipeActionSelectorDialogPreview() {
    VoidAppTheme(dynamicColor = false) {
        SwipeActionSelectorDialog(
            label = "Swipe left",
            selectedAction = SwipeAction.WIDGETS,
            choices =
                persistentListOf(
                    SwipeAction.NOTIFICATION_SUMMARY,
                    SwipeAction.WIDGETS,
                    SwipeAction.NOTES,
                    SwipeAction.NOTIFICATIONS,
                    SwipeAction.APP,
                    SwipeAction.NONE,
                ),
            onSelect = {},
            onDismiss = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0A0A0A)
@Composable
private fun DeveloperInfoDialogPreview() {
    VoidAppTheme(dynamicColor = false) {
        DeveloperInfoDialog(onDismiss = {})
    }
}
