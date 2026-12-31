package com.knownassurajit.app.launcher.voidlauncher.ui.screen

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.format.DateUtils
import android.util.Log
import android.view.Gravity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AlignHorizontalLeft
import androidx.compose.material.icons.outlined.AlignVerticalCenter
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Brightness6
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatColorFill
import androidx.compose.material.icons.outlined.FormatLineSpacing
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.LineWeight
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.MoreTime
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.Padding
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.SortByAlpha
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.material.icons.outlined.SwipeDown
import androidx.compose.material.icons.outlined.SwipeLeft
import androidx.compose.material.icons.outlined.SwipeRight
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.VerticalAlignCenter
import androidx.compose.material.icons.outlined.VerticalSplit
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.knownassurajit.app.launcher.voidlauncher.BuildConfig
import com.knownassurajit.app.launcher.voidlauncher.LocalFixedStatusBarHeight
import com.knownassurajit.app.launcher.voidlauncher.MainUiState
import com.knownassurajit.app.launcher.voidlauncher.R
import com.knownassurajit.app.launcher.voidlauncher.data.AppModel
import com.knownassurajit.app.launcher.voidlauncher.data.ConfigBackupCodec
import com.knownassurajit.app.launcher.voidlauncher.data.ConfigImportError
import com.knownassurajit.app.launcher.voidlauncher.data.ConfigImportResult
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs
import com.knownassurajit.app.launcher.voidlauncher.data.PrefsGuardrails
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs.SwipeAction
import com.knownassurajit.app.launcher.voidlauncher.data.font.FontAvailability
import com.knownassurajit.app.launcher.voidlauncher.data.font.FontCatalog
import com.knownassurajit.app.launcher.voidlauncher.data.font.FontCoverage
import com.knownassurajit.app.launcher.voidlauncher.data.font.fontAvailability
import com.knownassurajit.app.launcher.voidlauncher.data.font.stateOf
import com.knownassurajit.app.launcher.voidlauncher.helper.AppCacheManager
import com.knownassurajit.app.launcher.voidlauncher.helper.FeatureAvailability
import com.knownassurajit.app.launcher.voidlauncher.helper.FocusModeScheduler
import com.knownassurajit.app.launcher.voidlauncher.helper.FontRepository
import com.knownassurajit.app.launcher.voidlauncher.helper.HiddenAppsHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.HiddenAppsSecurityQuestion
import com.knownassurajit.app.launcher.voidlauncher.helper.HomeLayoutHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.PrivateSpaceHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.CompatibilityWarningId
import com.knownassurajit.app.launcher.voidlauncher.helper.ScheduledBackupWorker
import com.knownassurajit.app.launcher.voidlauncher.helper.ScreenLockHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.SearchRanker
import com.knownassurajit.app.launcher.voidlauncher.helper.SecurityCompatibilityHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.VoidSyncLogger
import com.knownassurajit.app.launcher.voidlauncher.helper.defaultLauncherIntent
import com.knownassurajit.app.launcher.voidlauncher.helper.getAppsList
import com.knownassurajit.app.launcher.voidlauncher.helper.isDefaultLauncher
import com.knownassurajit.app.launcher.voidlauncher.ui.components.FontPicker
import com.knownassurajit.app.launcher.voidlauncher.ui.components.HomePreviewContent
import com.knownassurajit.app.launcher.voidlauncher.ui.components.PinDialogMode
import com.knownassurajit.app.launcher.voidlauncher.ui.components.PinPasscodeDialog
import com.knownassurajit.app.launcher.voidlauncher.ui.components.ScaledScreenPreview
import com.knownassurajit.app.launcher.voidlauncher.ui.components.SecurityQuestionResetDialog
import com.knownassurajit.app.launcher.voidlauncher.ui.components.SecurityQuestionsSetupDialog
import com.knownassurajit.app.launcher.voidlauncher.ui.components.LocalSegmentPosition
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
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidDimens
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.font.rememberFontResolution
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.rememberVoidMotionScheme
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "SettingsScreen"

val LocalSettingsPrefs = staticCompositionLocalOf<Prefs> { error("LocalSettingsPrefs missing") }

/** A section's rows; each becomes one segment of its [SettingsSection]. */
private typealias SettingRows = MutableList<@Composable () -> Unit>

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onEnterFocusMode: () -> Unit = onBack,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val prefs = remember { Prefs.get(context) }

    var maxHomeApps by remember { mutableIntStateOf(prefs.maxHomeApps) }
    var showClock by remember { mutableStateOf(prefs.showClockWidget) }
    var showDate by remember { mutableStateOf(prefs.showDateWidget) }
    var clockHorizontalAlignment by remember { mutableIntStateOf(prefs.clockAlignment) }
    var clockVerticalAlignment by remember { mutableIntStateOf(prefs.clockVerticalAlignment) }
    var appHorizontalAlignment by remember { mutableIntStateOf(prefs.homeAlignment) }
    var appVerticalAlignment by remember { mutableIntStateOf(prefs.homeVerticalAlignment) }
    var showScreenTime by remember { mutableStateOf(prefs.showScreenTimeWidget) }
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
    var doubleTapToLock by remember { mutableStateOf(prefs.doubleTapToLockEnabled) }
    var focusModeEnabled by remember { mutableStateOf(prefs.focusModeEnabled) }
    var enableSummary by remember { mutableStateOf(prefs.enableNotificationSummary) }
    var enableWidgets by remember { mutableStateOf(prefs.enableWidgets) }
    var enableNotes by remember { mutableStateOf(prefs.enableNotes) }
    var notesTitleAlignment by remember { mutableIntStateOf(prefs.notesTitleAlignment) }
    var animationSpeed by remember { mutableStateOf(prefs.animationSpeed) }
    var contentSwipeToBack by remember { mutableStateOf(prefs.contentSwipeToBack) }
    var privateSpacePlacement by remember { mutableStateOf(prefs.privateSpacePlacement) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf<SettingsGroupKey?>(null) }
    var showFocusEnableGuide by remember { mutableStateOf(false) }
    var showPrivacyPinGate by remember { mutableStateOf(false) }
    var showSetupPinForPrivacy by remember { mutableStateOf(false) }
    var pendingSetupPin by remember { mutableStateOf<String?>(null) }
    var showVerifyCurrentPinForChange by remember { mutableStateOf(false) }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var showVerifyCurrentPinForReset by remember { mutableStateOf(false) }
    var activeResetQuestion by remember { mutableStateOf<HiddenAppsSecurityQuestion?>(null) }
    var hasPrivacyPin by remember { mutableStateOf(prefs.hasHiddenAppsPin) }
    var isDefaultHome by remember { mutableStateOf(context.isDefaultLauncher()) }
    val defaultLauncherPrompt = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        isDefaultHome = context.isDefaultLauncher()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        isDefaultHome = context.isDefaultLauncher()
    }
    val openDefaultLauncherPicker: () -> Unit = {
        runCatching {
            defaultLauncherPrompt.launch(context.defaultLauncherIntent())
        }.onFailure {
            context.startSafely(
                Intent(android.provider.Settings.ACTION_HOME_SETTINGS),
                fallback = Intent(android.provider.Settings.ACTION_SETTINGS)
            )
        }
    }
    var privacyUnlocked by remember { mutableStateOf(false) }
    var hiddenAppsList by remember { mutableStateOf<List<AppModel>>(emptyList()) }
    var pendingImport by remember { mutableStateOf<ConfigImportResult.Success?>(null) }
    val coroutineScope = rememberCoroutineScope()

    fun refreshHiddenApps() {
        coroutineScope.launch {
            hiddenAppsList = getAppsList(context, prefs, includeRegularApps = false, includeHiddenApps = true)
        }
    }

    LaunchedEffect(selectedGroup, searchQuery, privacyUnlocked) {
        if (shouldAutoLockPrivacy(privacyUnlocked, selectedGroup, searchQuery)) {
            privacyUnlocked = false
            hiddenAppsList = emptyList()
        } else if (selectedGroup == SettingsGroupKey.PRIVACY && privacyUnlocked && searchQuery.isBlank()) {
            refreshHiddenApps()
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        privacyUnlocked = false
        hiddenAppsList = emptyList()
        showPrivacyPinGate = false
        showSetupPinForPrivacy = false
        pendingSetupPin = null
        showVerifyCurrentPinForChange = false
        showChangePinDialog = false
        showVerifyCurrentPinForReset = false
        activeResetQuestion = null
    }

    fun reloadFromPrefs() {
        maxHomeApps = prefs.maxHomeApps
        showClock = prefs.showClockWidget
        showDate = prefs.showDateWidget
        clockHorizontalAlignment = prefs.clockAlignment
        clockVerticalAlignment = prefs.clockVerticalAlignment
        appHorizontalAlignment = prefs.homeAlignment
        appVerticalAlignment = prefs.homeVerticalAlignment
        showScreenTime = prefs.showScreenTimeWidget
        autoShowKeyboard = prefs.autoShowKeyboard
        showAlphabetCategories = prefs.showAlphabetCategories
        showStatusBar = prefs.showStatusBar
        homeTextSize = prefs.homeTextSizeScale
        drawerTextSize = prefs.appDrawerTextSizeScale
        appSpacing = prefs.appSpacingDp
        leftSwipeAction = prefs.leftSwipeAction
        rightSwipeAction = prefs.rightSwipeAction
        leftSwipeApp = prefs.leftSwipeAppPackage
        rightSwipeApp = prefs.rightSwipeAppPackage
        clockSectionWeight = prefs.clockSectionWeight
        clockSizeScale = prefs.clockSizeScale
        dateSizeScale = prefs.dateSizeScale
        screenTimeSizeScale = prefs.screenTimeSizeScale
        showHomeApps = prefs.showHomeApps
        homeSectionOrder = prefs.homeSectionOrder
        privateSpaceEnabled = prefs.privateSpaceEnabled
        privateSpaceIconColor = prefs.privateSpaceIconColor
        appFont = prefs.appFont
        use24HourClock = prefs.use24HourClock
        showSeconds = prefs.showClockSeconds
        clockOpacity = prefs.clockOpacity
        homeAppsOpacity = prefs.homeAppsOpacity
        clockColor = prefs.clockColor
        homeAppsColor = prefs.homeAppsColor
        clockFontWeight = prefs.clockFontWeight
        homeAppsFontWeight = prefs.homeAppsFontWeight
        homeSidePadding = prefs.homeSidePaddingDp
        enableGestures = prefs.enableGestures
        enableSwipeDownNotifications = prefs.enableSwipeDownNotifications
        doubleTapToLock = prefs.doubleTapToLockEnabled
        focusModeEnabled = prefs.focusModeEnabled
        enableSummary = prefs.enableNotificationSummary
        enableWidgets = prefs.enableWidgets
        enableNotes = prefs.enableNotes
        notesTitleAlignment = prefs.notesTitleAlignment
        animationSpeed = prefs.animationSpeed
        contentSwipeToBack = prefs.contentSwipeToBack
        privateSpacePlacement = prefs.privateSpacePlacement
        hasPrivacyPin = prefs.hasHiddenAppsPin
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val message = withContext(Dispatchers.IO) {
                runCatching {
                    val payload = prefs.exportConfigJson(BuildConfig.VERSION_NAME)
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(payload.json.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: error("Output stream unavailable")
                    resources.getString(R.string.settings_export_success, payload.settingsCount)
                }.getOrElse {
                    Log.w(TAG, "config_export_failed error=${it.javaClass.simpleName}")
                    resources.getString(R.string.settings_export_failed)
                }
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val result = withContext(Dispatchers.IO) {
                readBoundedUtf8(context, uri, PrefsGuardrails.MAX_BACKUP_BYTES)
            }
            if (result == null) {
                snackbarHostState.showSnackbar(resources.getString(R.string.settings_import_read_failed))
                return@launch
            }
            if (result.tooLarge) {
                snackbarHostState.showSnackbar(resources.getString(R.string.settings_import_error_too_large))
                return@launch
            }
            when (val decoded = withContext(Dispatchers.Default) { ConfigBackupCodec.decode(result.text) }) {
                is ConfigImportResult.Success -> pendingImport = decoded
                is ConfigImportResult.Failure -> {
                    Log.w(TAG, "config_import_rejected reason=${decoded.error}")
                    snackbarHostState.showSnackbar(resources.getString(importErrorStringRes(decoded.error)))
                }
            }
        }
    }

    val privateSpaceSnapshot by PrivateSpaceHelper.stateFlow.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        if (!privateSpaceSnapshot.initialized) {
            PrivateSpaceHelper.refreshState(context, prefs)
        }
    }
    val isPrivateSpaceConfigured = privateSpaceSnapshot.hasProfile
    val privateSpaceAvailable = privateSpaceSnapshot.isAvailable

    if (showDeveloperInfo) {
        DeveloperInfoDialog(onDismiss = { showDeveloperInfo = false })
    }

    if (showFocusEnableGuide) {
        val holdSec = prefs.focusModeHoldSeconds
        AlertDialog(
            onDismissRequest = { showFocusEnableGuide = false },
            title = { Text(stringResource(R.string.focus_enable_guide_title)) },
            text = { Text(stringResource(R.string.focus_enable_guide_body, holdSec)) },
            dismissButton = {
                TextButton(onClick = { showFocusEnableGuide = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showFocusEnableGuide = false
                        prefs.startFocusModeManually()
                        FocusModeScheduler.syncAndSchedule(context)
                        focusModeEnabled = prefs.focusModeEnabled
                        onEnterFocusMode()
                    }
                ) {
                    Text(stringResource(R.string.focus_enable_confirm))
                }
            }
        )
    }

    if (showSetupPinForPrivacy) {
        PinPasscodeDialog(
            title = stringResource(R.string.hidden_pin_create_title),
            mode = PinDialogMode.CREATE,
            onDismiss = {
                showSetupPinForPrivacy = false
                pendingSetupPin = null
            },
            onSuccess = { newPin ->
                pendingSetupPin = newPin
                showSetupPinForPrivacy = false
            }
        )
    }

    pendingSetupPin?.let { chosenPin ->
        SecurityQuestionsSetupDialog(
            onDismiss = { pendingSetupPin = null },
            onSave = { answers ->
                prefs.setHiddenAppsPinWithQuestions(chosenPin, answers)
                pendingSetupPin = null
                hasPrivacyPin = prefs.hasHiddenAppsPin
                searchQuery = ""
                privacyUnlocked = true
                selectedGroup = SettingsGroupKey.PRIVACY
            }
        )
    }

    fun startSecurityQuestionReset() {
        HiddenAppsHelper.pickRandomQuestion(prefs.configuredSecurityQuestions())?.let { question ->
            activeResetQuestion = question
        }
    }

    if (showPrivacyPinGate) {
        val canUseForgotPin = shouldShowForgotPinOnPrivacyGate(prefs.hasSecurityQuestions)
        PinPasscodeDialog(
            title = stringResource(R.string.settings_group_privacy),
            mode = PinDialogMode.VERIFY,
            onDismiss = { showPrivacyPinGate = false },
            onVerify = { prefs.verifyHiddenAppsPin(it) },
            onSuccess = {
                showPrivacyPinGate = false
                searchQuery = ""
                privacyUnlocked = true
                selectedGroup = SettingsGroupKey.PRIVACY
            },
            forgotActionLabel = if (canUseForgotPin) stringResource(R.string.hidden_pin_forgot) else null,
            onForgotClick = if (canUseForgotPin) {
                {
                    showPrivacyPinGate = false
                    startSecurityQuestionReset()
                }
            } else {
                null
            }
        )
    }

    activeResetQuestion?.let { question ->
        SecurityQuestionResetDialog(
            question = question,
            onDismiss = { activeResetQuestion = null },
            onVerifyAnswer = { shownQuestion, answer ->
                prefs.verifySecurityAnswer(shownQuestion, answer)
            },
            onVerified = {
                activeResetQuestion = null
                prefs.resetPinAndSecurityQuestions()
                hasPrivacyPin = prefs.hasHiddenAppsPin
                privacyUnlocked = false
                hiddenAppsList = emptyList()
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(resources.getString(R.string.hidden_pin_reset_done))
                }
            }
        )
    }

    if (showVerifyCurrentPinForChange) {
        val canUseForgotPin = shouldShowForgotPinOnPrivacyGate(prefs.hasSecurityQuestions)
        PinPasscodeDialog(
            title = stringResource(R.string.settings_hidden_apps_change_pin),
            subtitle = stringResource(R.string.hidden_pin_verify_current_prompt),
            mode = PinDialogMode.VERIFY,
            onDismiss = { showVerifyCurrentPinForChange = false },
            onVerify = { prefs.verifyHiddenAppsPin(it) },
            onSuccess = {
                showVerifyCurrentPinForChange = false
                showChangePinDialog = true
            },
            forgotActionLabel = if (canUseForgotPin) stringResource(R.string.hidden_pin_forgot) else null,
            onForgotClick = if (canUseForgotPin) {
                {
                    showVerifyCurrentPinForChange = false
                    startSecurityQuestionReset()
                }
            } else {
                null
            }
        )
    }

    if (showChangePinDialog) {
        PinPasscodeDialog(
            title = stringResource(R.string.settings_hidden_apps_change_pin),
            subtitle = stringResource(R.string.hidden_pin_create_prompt),
            mode = PinDialogMode.CREATE,
            onDismiss = { showChangePinDialog = false },
            onSuccess = { newPin ->
                prefs.setHiddenAppsPin(newPin)
                hasPrivacyPin = prefs.hasHiddenAppsPin
                showChangePinDialog = false
                coroutineScope.launch { snackbarHostState.showSnackbar(resources.getString(R.string.done)) }
            }
        )
    }

    if (showVerifyCurrentPinForReset) {
        PinPasscodeDialog(
            title = stringResource(R.string.settings_hidden_apps_reset),
            subtitle = stringResource(R.string.hidden_pin_verify_current_prompt),
            mode = PinDialogMode.VERIFY,
            onDismiss = { showVerifyCurrentPinForReset = false },
            onVerify = { prefs.verifyHiddenAppsPin(it) },
            onSuccess = {
                showVerifyCurrentPinForReset = false
                prefs.resetPinAndSecurityQuestions()
                hasPrivacyPin = prefs.hasHiddenAppsPin
                privacyUnlocked = false
                hiddenAppsList = emptyList()
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(resources.getString(R.string.hidden_pin_reset_done))
                }
            }
        )
    }

    pendingImport?.let { candidate ->
        ImportConfigConfirmDialog(
            settingsCount = candidate.preferences.size,
            renamesCount = candidate.appRenames.size,
            skippedCount = candidate.skippedCount,
            onDismiss = { pendingImport = null },
            onConfirm = {
                pendingImport = null
                coroutineScope.launch {
                    val applied = withContext(Dispatchers.IO) { prefs.applyConfigImport(candidate) }
                    reloadFromPrefs()
                    val msg = if (applied.skippedCount > 0) {
                        resources.getString(
                            R.string.settings_import_success_with_skipped,
                            applied.settingsCount,
                            applied.skippedCount
                        )
                    } else {
                        resources.getString(R.string.settings_import_success, applied.settingsCount)
                    }
                    snackbarHostState.showSnackbar(msg)
                }
            }
        )
    }

    // Everything the previews draw, as Settings holds it right now (before Home has re-read Prefs).
    val previewState = MainUiState(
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
        homeSidePaddingDp = homeSidePadding
    )
    val holdHome: (Boolean) -> Unit = { holding -> activePreviewTarget = if (holding) SettingsPreviewTarget.HOME else null }
    val holdDrawer: (Boolean) -> Unit = { holding -> activePreviewTarget = if (holding) SettingsPreviewTarget.DRAWER else null }

    val handleSettingsBack: () -> Unit = {
        when {
            showFontPicker -> showFontPicker = false
            selectedGroup != null -> selectedGroup = null
            else -> onBack()
        }
    }

    BackHandler(enabled = selectedGroup != null && !showFontPicker) {
        selectedGroup = null
    }

    CompositionLocalProvider(LocalSettingsPrefs provides prefs) {
        Box(
            modifier = Modifier
                .padding(top = LocalFixedStatusBarHeight.current)
                .navigationBarsPadding()
                .screenBackSwipe(
                    onBack = handleSettingsBack,
                    enabled = LocalContentSwipeToBack.current && !showFontPicker
                )
        ) {
            Scaffold(
                // The picker overlay covers Settings: hide it from TalkBack and from keyboard focus while it is open.
                modifier = if (showFontPicker) {
                    Modifier.clearAndSetSemantics {}.focusProperties { canFocus = false }
                } else {
                    Modifier
                },
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0.dp),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
            ) { paddingValues ->
                val search = evaluateSettingsSearch(searchQuery, privateSpaceAvailable, privacyUnlocked)
                val isSearching = searchQuery.isNotBlank()
                val hubScrollState = rememberScrollState()
                val contentScrollState = if (selectedGroup == null && !isSearching) {
                    hubScrollState
                } else {
                    remember(selectedGroup, isSearching) { ScrollState(0) }
                }
                val visibleGroups = when {
                    isSearching -> search.orderedGroups
                    selectedGroup != null -> listOf(selectedGroup!!)
                    else -> emptyList()
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(contentScrollState)
                        .padding(horizontal = VoidDimens.sectionSpacing, vertical = VoidDimens.sectionSpacing)
                ) {
                    if (selectedGroup != null && !isSearching) {
                        SettingsSubpageHeader(
                            title = settingsGroupTitle(selectedGroup!!),
                            onBack = { selectedGroup = null }
                        )
                    } else {
                        SettingsHeader(
                            onShowCredits = { showDeveloperInfo = true },
                            onOpenSystemSettings = { context.startSafely(Intent(android.provider.Settings.ACTION_SETTINGS)) }
                        )
                        VoidSearchField(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            hint = stringResource(R.string.settings_search_hint),
                            leadingIconDescription = stringResource(R.string.search)
                        )
                    }

                    if (!isSearching && selectedGroup == null) {
                        SettingsSection(
                            title = null,
                            items = listOf {
                                SettingActionItem(
                                    title = stringResource(R.string.change_default_launcher),
                                    subtitle = stringResource(
                                        if (isDefaultHome) R.string.default_launcher_active
                                        else R.string.default_launcher_set_prompt
                                    ),
                                    icon = {
                                        Icon(
                                            if (isDefaultHome) Icons.Outlined.CheckCircle else Icons.AutoMirrored.Outlined.OpenInNew,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = openDefaultLauncherPicker
                                )
                            }
                        )
                        SettingsHubSection(
                            onOpenGroup = { group ->
                                if (group == SettingsGroupKey.PRIVACY) {
                                    when (resolvePrivacySettingsStage(hasPrivacyPin, privacyUnlocked)) {
                                        PrivacySettingsStage.SETUP -> showSetupPinForPrivacy = true
                                        PrivacySettingsStage.LOCKED -> showPrivacyPinGate = true
                                        PrivacySettingsStage.UNLOCKED -> selectedGroup = group
                                    }
                                } else {
                                    selectedGroup = group
                                }
                            }
                        )
                    }

                    visibleGroups.forEach { group ->
                        when (group) {
                            SettingsGroupKey.DEFAULT_LAUNCHER -> {
                                SettingsSection(
                                    title = null,
                                    items = listOf {
                                        SettingActionItem(
                                            title = stringResource(R.string.change_default_launcher),
                                            subtitle = stringResource(
                                                if (isDefaultHome) R.string.default_launcher_active
                                                else R.string.default_launcher_set_prompt
                                            ),
                                            icon = {
                                                Icon(
                                                    if (isDefaultHome) Icons.Outlined.CheckCircle else Icons.AutoMirrored.Outlined.OpenInNew,
                                                    contentDescription = null
                                                )
                                            },
                                            onClick = openDefaultLauncherPicker
                                        )
                                    }
                                )
                            }

                            // ── Appearance ──
                            SettingsGroupKey.APPEARANCE -> {
                                if (isSearching) SettingsGroupHeader(stringResource(R.string.settings_group_appearance))
                                FontStyleSection(appFont = appFont, onOpenFontPicker = { showFontPicker = true })
                                SettingsSection(
                                    title = stringResource(R.string.settings_section_system_bars),
                                    items = listOf {
                                        SettingToggleItem(
                                            title = stringResource(R.string.notification_bar),
                                            subtitle = stringResource(R.string.settings_status_bar_subtitle),
                                            icon = { Icon(Icons.Outlined.Smartphone, contentDescription = null) },
                                            checked = showStatusBar,
                                            onCheckedChange = { showStatusBar = it; prefs.showStatusBar = it }
                                        )
                                    }
                                )
                                SettingsSection(
                                    title = stringResource(R.string.settings_section_motion),
                                    items = listOf {
                                        SettingChoiceItem(
                                            title = stringResource(R.string.animation_speed),
                                            subtitle = stringResource(R.string.animation_speed_subtitle),
                                            icon = { Icon(Icons.Outlined.Animation, contentDescription = null) },
                                            selected = animationSpeed,
                                            options = listOf(
                                                Prefs.AnimationSpeed.FAST to stringResource(R.string.animation_speed_fast),
                                                Prefs.AnimationSpeed.STANDARD to stringResource(R.string.animation_speed_standard),
                                                Prefs.AnimationSpeed.SLOW to stringResource(R.string.animation_speed_slow)
                                            ),
                                            onSelected = { animationSpeed = it; prefs.animationSpeed = it }
                                        )
                                    }
                                )
                            }

                            // ── Home screen ──
                            SettingsGroupKey.HOME -> {
                                if (isSearching) SettingsGroupHeader(stringResource(R.string.settings_group_home))
                                HomePreviewCard(state = previewState)
                                search.orderedHomeSubsections.forEach { subsection ->
                                    when (subsection) {
                                        HomeSubsectionKey.LAYOUT -> {
                                            HomeLayoutSection(
                                                showClock = showClock,
                                                onShowClockChange = { showClock = it; prefs.showClockWidget = it },
                                                showDate = showDate,
                                                onShowDateChange = { showDate = it; prefs.showDateWidget = it },
                                                showScreenTime = showScreenTime,
                                                onShowScreenTimeChange = { showScreenTime = it; prefs.showScreenTimeWidget = it },
                                                showHomeApps = showHomeApps,
                                                onShowHomeAppsChange = { showHomeApps = it; prefs.showHomeApps = it },
                                                homeSectionOrder = homeSectionOrder,
                                                onHomeSectionOrderChange = { homeSectionOrder = it; prefs.homeSectionOrder = it },
                                                clockSectionWeight = clockSectionWeight,
                                                onClockSectionWeightChange = { clockSectionWeight = it; prefs.clockSectionWeight = it },
                                                homeSidePadding = homeSidePadding,
                                                onHomeSidePaddingChange = { homeSidePadding = it; prefs.homeSidePaddingDp = it },
                                                snackbarHostState = snackbarHostState,
                                                holdHome = holdHome
                                            )
                                        }
                                        HomeSubsectionKey.CLOCK -> {
                                            val rows: SettingRows = mutableListOf()
                                            rows += {
                                                SettingToggleItem(
                                                    title = stringResource(R.string.settings_24_hour),
                                                    subtitle = stringResource(R.string.settings_24_hour_subtitle),
                                                    icon = { Icon(Icons.Outlined.MoreTime, contentDescription = null) },
                                                    checked = use24HourClock,
                                                    onCheckedChange = { use24HourClock = it; prefs.use24HourClock = it }
                                                )
                                            }
                                            rows += {
                                                SettingToggleItem(
                                                    title = stringResource(R.string.settings_show_seconds),
                                                    subtitle = stringResource(R.string.settings_show_seconds_subtitle),
                                                    icon = { Icon(Icons.Outlined.Timer, contentDescription = null) },
                                                    checked = showSeconds,
                                                    onCheckedChange = { showSeconds = it; prefs.showClockSeconds = it }
                                                )
                                            }
                                            rows += {
                                                SettingChoiceItem(
                                                    title = stringResource(R.string.settings_clock_horizontal),
                                                    icon = { Icon(Icons.Outlined.AlignHorizontalLeft, contentDescription = null) },
                                                    selected = clockHorizontalAlignment,
                                                    options = horizontalOptions(),
                                                    onSelected = { clockHorizontalAlignment = it; prefs.clockAlignment = it }
                                                )
                                            }
                                            rows += {
                                                SettingChoiceItem(
                                                    title = stringResource(R.string.settings_clock_vertical),
                                                    icon = { Icon(Icons.Outlined.AlignVerticalCenter, contentDescription = null) },
                                                    selected = clockVerticalAlignment,
                                                    options = verticalOptions(),
                                                    onSelected = { clockVerticalAlignment = it; prefs.clockVerticalAlignment = it }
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
                                                    onChanged = { clockSizeScale = it; prefs.clockSizeScale = it }
                                                )
                                            }
                                            rows += {
                                                SettingSliderItem(
                                                    title = stringResource(R.string.date_size),
                                                    subtitle = stringResource(R.string.settings_date_size_subtitle),
                                                    icon = { Icon(Icons.Outlined.EditCalendar, contentDescription = null) },
                                                    value = dateSizeScale,
                                                    range = HomeStyle.MIN_SIZE_SCALE..HomeStyle.MAX_CLOCK_SIZE_SCALE,
                                                    valueText = ::scaleText,
                                                    onHoldingChanged = holdHome,
                                                    onChanged = { dateSizeScale = it; prefs.dateSizeScale = it }
                                                )
                                            }
                                            rows += {
                                                SettingSliderItem(
                                                    title = stringResource(R.string.screen_time_size),
                                                    subtitle = stringResource(R.string.settings_screen_time_size_subtitle),
                                                    icon = { Icon(Icons.Outlined.DataUsage, contentDescription = null) },
                                                    value = screenTimeSizeScale,
                                                    range = HomeStyle.MIN_SIZE_SCALE..HomeStyle.MAX_CLOCK_SIZE_SCALE,
                                                    valueText = ::scaleText,
                                                    onHoldingChanged = holdHome,
                                                    onChanged = { screenTimeSizeScale = it; prefs.screenTimeSizeScale = it }
                                                )
                                            }
                                            addTextStyleRows(
                                                rows = rows,
                                                style = TextStyleRows(
                                                    weightTitle = R.string.settings_clock_weight,
                                                    colorTitle = R.string.settings_clock_color,
                                                    opacityTitle = R.string.settings_clock_opacity,
                                                    weightIcon = Icons.Outlined.FormatBold,
                                                    colorIcon = Icons.Outlined.Palette,
                                                    opacityIcon = Icons.Outlined.Opacity,
                                                ),
                                                fontWeight = clockFontWeight,
                                                color = clockColor,
                                                opacity = clockOpacity,
                                                onFontWeightChange = { clockFontWeight = it; prefs.clockFontWeight = it },
                                                onColorChange = { clockColor = it; prefs.clockColor = it },
                                                onOpacityChange = { clockOpacity = it; prefs.clockOpacity = it },
                                                holdHome = holdHome
                                            )
                                            SettingsSection(stringResource(R.string.settings_section_clock), rows)
                                        }
                                        HomeSubsectionKey.HOME_APPS -> {
                                            val rows: SettingRows = mutableListOf()
                                            rows += {
                                                SettingCounterItem(
                                                    title = stringResource(R.string.settings_max_home_apps),
                                                    subtitle = stringResource(R.string.settings_max_home_apps_subtitle),
                                                    icon = { Icon(Icons.Outlined.GridView, contentDescription = null) },
                                                    value = maxHomeApps,
                                                    range = 1..10,
                                                    onChange = { maxHomeApps = it; prefs.maxHomeApps = it }
                                                )
                                            }
                                            rows += {
                                                SettingChoiceItem(
                                                    title = stringResource(R.string.settings_apps_horizontal),
                                                    icon = { Icon(Icons.AutoMirrored.Outlined.FormatAlignLeft, contentDescription = null) },
                                                    selected = appHorizontalAlignment,
                                                    options = horizontalOptions(),
                                                    onSelected = { appHorizontalAlignment = it; prefs.homeAlignment = it }
                                                )
                                            }
                                            rows += {
                                                SettingChoiceItem(
                                                    title = stringResource(R.string.settings_apps_vertical),
                                                    icon = { Icon(Icons.Outlined.VerticalAlignCenter, contentDescription = null) },
                                                    selected = appVerticalAlignment,
                                                    options = verticalOptions(),
                                                    onSelected = { appVerticalAlignment = it; prefs.homeVerticalAlignment = it }
                                                )
                                            }
                                            rows += {
                                                SettingSliderItem(
                                                    title = stringResource(R.string.settings_app_spacing),
                                                    subtitle = stringResource(R.string.settings_app_spacing_subtitle),
                                                    icon = { Icon(Icons.Outlined.FormatLineSpacing, contentDescription = null) },
                                                    value = appSpacing,
                                                    range = 0f..HomeStyle.MAX_APP_SPACING,
                                                    valueText = { "${it.roundToInt()}" },
                                                    onHoldingChanged = holdHome,
                                                    onChanged = { appSpacing = it; prefs.appSpacingDp = it }
                                                )
                                            }
                                            rows += {
                                                SettingSliderItem(
                                                    title = stringResource(R.string.home_text_size),
                                                    subtitle = stringResource(R.string.settings_home_text_size_subtitle),
                                                    icon = { Icon(Icons.Outlined.FormatSize, contentDescription = null) },
                                                    value = homeTextSize,
                                                    range = HomeStyle.MIN_SIZE_SCALE..HomeStyle.MAX_APP_SIZE_SCALE,
                                                    valueText = ::scaleText,
                                                    onHoldingChanged = holdHome,
                                                    onChanged = { homeTextSize = it; prefs.homeTextSizeScale = it }
                                                )
                                            }
                                            addTextStyleRows(
                                                rows = rows,
                                                style = TextStyleRows(
                                                    weightTitle = R.string.settings_apps_weight,
                                                    colorTitle = R.string.settings_apps_color,
                                                    opacityTitle = R.string.settings_apps_opacity,
                                                    weightIcon = Icons.Outlined.LineWeight,
                                                    colorIcon = Icons.Outlined.FormatColorFill,
                                                    opacityIcon = Icons.Outlined.Contrast,
                                                ),
                                                fontWeight = homeAppsFontWeight,
                                                color = homeAppsColor,
                                                opacity = homeAppsOpacity,
                                                onFontWeightChange = { homeAppsFontWeight = it; prefs.homeAppsFontWeight = it },
                                                onColorChange = { homeAppsColor = it; prefs.homeAppsColor = it },
                                                onOpacityChange = { homeAppsOpacity = it; prefs.homeAppsOpacity = it },
                                                holdHome = holdHome
                                            )
                                            SettingsSection(stringResource(R.string.settings_section_home_apps), rows)
                                        }
                                    }
                                }
                            }

                            // ── App drawer ──
                            SettingsGroupKey.APP_DRAWER -> {
                                if (isSearching) SettingsGroupHeader(stringResource(R.string.settings_group_app_drawer))
                                SettingsSection(
                                    title = stringResource(R.string.settings_section_app_list),
                                    items = listOf(
                                        {
                                            SettingToggleItem(
                                                title = stringResource(R.string.settings_show_alphabet),
                                                subtitle = stringResource(R.string.settings_show_alphabet_subtitle),
                                                icon = { Icon(Icons.Outlined.SortByAlpha, contentDescription = null) },
                                                checked = showAlphabetCategories,
                                                onCheckedChange = { showAlphabetCategories = it; prefs.showAlphabetCategories = it }
                                            )
                                        },
                                        {
                                            SettingToggleItem(
                                                title = stringResource(R.string.auto_show_keyboard),
                                                subtitle = stringResource(R.string.settings_auto_keyboard_subtitle),
                                                icon = { Icon(Icons.Outlined.Keyboard, contentDescription = null) },
                                                checked = autoShowKeyboard,
                                                onCheckedChange = { autoShowKeyboard = it; prefs.autoShowKeyboard = it }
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
                                                onChanged = { drawerTextSize = it; prefs.appDrawerTextSizeScale = it }
                                            )
                                        }
                                    )
                                )
                                PrivateSpaceSection(
                                    privateSpaceEnabled = privateSpaceEnabled,
                                    onPrivateSpaceEnabledChange = { privateSpaceEnabled = it; prefs.privateSpaceEnabled = it },
                                    privateSpacePlacement = privateSpacePlacement,
                                    onPrivateSpacePlacementChange = { privateSpacePlacement = it; prefs.privateSpacePlacement = it },
                                    iconColor = privateSpaceIconColor,
                                    onIconColorChange = { privateSpaceIconColor = it; prefs.privateSpaceIconColor = it },
                                    isPrivateSpaceConfigured = isPrivateSpaceConfigured,
                                    privateSpaceAvailable = privateSpaceAvailable,
                                    snackbarHostState = snackbarHostState
                                )
                            }

                            // ── Gestures ──
                            SettingsGroupKey.GESTURES -> {
                                if (isSearching) SettingsGroupHeader(stringResource(R.string.gestures))
                                GesturesSection(
                                    enableGestures = enableGestures,
                                    onEnableGesturesChange = { enableGestures = it; prefs.enableGestures = it },
                                    enableSwipeDownNotifications = enableSwipeDownNotifications,
                                    onEnableSwipeDownNotificationsChange = {
                                        enableSwipeDownNotifications = it
                                        prefs.enableSwipeDownNotifications = it
                                    },
                                    doubleTapToLock = doubleTapToLock,
                                    onDoubleTapToLockChange = { enabled ->
                                        doubleTapToLock = enabled
                                        prefs.doubleTapToLockEnabled = enabled
                                        if (enabled) {
                                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P &&
                                                !ScreenLockHelper.isAccessibilityLockEnabled(context)
                                            ) {
                                                context.startSafely(ScreenLockHelper.accessibilitySettingsIntent())
                                                coroutineScope.launch {
                                                    snackbarHostState.showSnackbar(resources.getString(R.string.lock_needs_accessibility))
                                                }
                                            } else if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.P) {
                                                coroutineScope.launch {
                                                    snackbarHostState.showSnackbar(resources.getString(R.string.lock_unsupported_api))
                                                }
                                            }
                                        }
                                    },
                                    panels = EnabledPanels(enableSummary, enableWidgets, enableNotes),
                                    left = SwipeSide(leftSwipeAction, leftSwipeApp),
                                    onLeftSwipeActionChange = {
                                        leftSwipeAction = it
                                        prefs.leftSwipeAction = it
                                        if (it == SwipeAction.APP) showAppPicker = "left"
                                    },
                                    right = SwipeSide(rightSwipeAction, rightSwipeApp),
                                    onRightSwipeActionChange = {
                                        rightSwipeAction = it
                                        prefs.rightSwipeAction = it
                                        if (it == SwipeAction.APP) showAppPicker = "right"
                                    },
                                    contentSwipeToBack = contentSwipeToBack,
                                    onContentSwipeToBackChange = { contentSwipeToBack = it; prefs.contentSwipeToBack = it },
                                    snackbarHostState = snackbarHostState
                                )
                            }

                            // ── Features (Panels) ──
                            SettingsGroupKey.FEATURES -> {
                                if (isSearching) SettingsGroupHeader(stringResource(R.string.settings_group_features))
                                FeaturesSection(
                                    panels = EnabledPanels(enableSummary, enableWidgets, enableNotes),
                                    onEnableSummaryChange = { enableSummary = it; prefs.enableNotificationSummary = it },
                                    onEnableWidgetsChange = { enableWidgets = it; prefs.enableWidgets = it },
                                    onEnableNotesChange = { enableNotes = it; prefs.enableNotes = it },
                                    notesTitleAlignment = notesTitleAlignment,
                                    onNotesTitleAlignmentChange = { notesTitleAlignment = it; prefs.notesTitleAlignment = it },
                                    snackbarHostState = snackbarHostState
                                )
                            }

                            // ── Focus mode (dedicated screen) ──
                            SettingsGroupKey.FOCUS_MODE -> {
                                if (isSearching) SettingsGroupHeader(stringResource(R.string.settings_group_focus))
                                FocusModeConfigContent(
                                    prefs = prefs,
                                    onEnterFocusMode = onEnterFocusMode,
                                    onRequestEnableFocusMode = { showFocusEnableGuide = true },
                                )
                            }

                            // ── Privacy & hidden apps ──
                            SettingsGroupKey.PRIVACY -> {
                                if (isSearching) SettingsGroupHeader(stringResource(R.string.settings_group_privacy))
                                when (resolvePrivacySettingsStage(hasPrivacyPin, privacyUnlocked)) {
                                    PrivacySettingsStage.SETUP -> {
                                        SettingsSection(
                                            title = null,
                                            items = listOf {
                                                SettingActionItem(
                                                    title = stringResource(R.string.hidden_pin_create_title),
                                                    subtitle = stringResource(R.string.settings_hidden_apps_subtitle),
                                                    icon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                                                    onClick = { showSetupPinForPrivacy = true }
                                                )
                                            }
                                        )
                                    }
                                    PrivacySettingsStage.LOCKED -> {
                                        SettingsSection(
                                            title = null,
                                            items = listOf {
                                                SettingActionItem(
                                                    title = stringResource(R.string.hidden_pin_verify_title),
                                                    subtitle = stringResource(R.string.settings_hidden_apps_subtitle),
                                                    icon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                                                    onClick = { showPrivacyPinGate = true }
                                                )
                                            }
                                        )
                                    }
                                    PrivacySettingsStage.UNLOCKED -> {
                                        HiddenAppsSection(
                                            hiddenApps = hiddenAppsList,
                                            hasPin = hasPrivacyPin,
                                            onUnhide = { app ->
                                                prefs.unhideApp(app.appPackage, app.user.toString())
                                                refreshHiddenApps()
                                                coroutineScope.launch {
                                                    AppCacheManager.syncCache(context)
                                                    snackbarHostState.showSnackbar(
                                                        resources.getString(R.string.app_unhidden_toast, app.appLabel)
                                                    )
                                                }
                                            },
                                            onChangePin = { showVerifyCurrentPinForChange = true },
                                            onResetCredentials = {
                                                if (prefs.hasSecurityQuestions) {
                                                    startSecurityQuestionReset()
                                                } else {
                                                    showVerifyCurrentPinForReset = true
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            // ── Backup & restore ──
                            SettingsGroupKey.BACKUP -> {
                                if (isSearching) SettingsGroupHeader(stringResource(R.string.settings_group_backup))
                                BackupRestoreSection(
                                    onExportClick = {
                                        val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                                        exportLauncher.launch("void-launcher-config-$stamp.json")
                                    },
                                    onImportClick = {
                                        importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    }
                                )
                            }

                            // ── Permissions ──
                            SettingsGroupKey.PERMISSIONS -> {
                                if (isSearching) SettingsGroupHeader(stringResource(R.string.permissions))
                                PermissionsSection()
                            }
                        }
                    }

                    if (isSearching && !search.anyVisible) {
                        Text(
                            text = stringResource(R.string.settings_no_matches),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(VoidDimens.sectionSpacing)
                        )
                    }

                    Spacer(modifier = Modifier.height(VoidDimens.sectionSpacing * 2))
                }
            }

            val motion = rememberVoidMotionScheme(animationSpeed)
            AnimatedVisibility(
                visible = showFontPicker,
                modifier = Modifier.fillMaxSize(),
                enter = NavMotion.enter(PanelEdge.None, motion),
                exit = NavMotion.popExit(PanelEdge.None, motion)
            ) {
                FontPicker(
                    selectedId = FontCatalog.displayedId(appFont),
                    onFontSelected = { id ->
                        prefs.appFont = id
                        appFont = id
                        showFontPicker = false
                    },
                    onDismiss = { showFontPicker = false }
                )
            }

            AnimatedVisibility(
                visible = activePreviewTarget != null,
                modifier = Modifier.fillMaxSize(),
                enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
                exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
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
                    }
                )
            }
        }
    }
}

/** Starts [intent], or [fallback] when nothing handles it; a missing activity is never a crash. */
private fun Context.startSafely(intent: Intent, fallback: Intent? = null) {
    try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: android.content.ActivityNotFoundException) {
        Log.w(TAG, "settings_intent_unavailable action=${intent.action}")
        fallback?.let { runCatching { startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    } catch (e: SecurityException) {
        Log.w(TAG, "settings_intent_denied action=${intent.action}")
    }
}

internal enum class SettingsGroupKey {
    DEFAULT_LAUNCHER,
    APPEARANCE,
    HOME,
    APP_DRAWER,
    GESTURES,
    FEATURES,
    FOCUS_MODE,
    PRIVACY,
    BACKUP,
    PERMISSIONS,
}

internal enum class HomeSubsectionKey {
    LAYOUT,
    CLOCK,
    HOME_APPS,
}

internal data class SettingsSearchEntry(
    val group: SettingsGroupKey,
    val primaries: List<String>,
    val related: List<String>,
    val homeSubsection: HomeSubsectionKey? = null,
)

internal data class SettingsSearchFlags(
    val orderedGroups: List<SettingsGroupKey>,
    val orderedHomeSubsections: List<HomeSubsectionKey>,
) {
    val anyVisible: Boolean get() = orderedGroups.isNotEmpty()
}

internal fun rankSettingsSearch(
    query: String,
    entries: List<SettingsSearchEntry>,
): SettingsSearchFlags {
    if (query.isBlank()) {
        return SettingsSearchFlags(
            orderedGroups = SettingsGroupKey.entries,
            orderedHomeSubsections = HomeSubsectionKey.entries,
        )
    }
    val scoredHome = mutableListOf<Triple<HomeSubsectionKey, Int, SearchRanker.MatchRank>>()
    val bestGroupRank = LinkedHashMap<SettingsGroupKey, Pair<Int, SearchRanker.MatchRank>>()
    entries.forEachIndexed { index, entry ->
        val match = SearchRanker.rank(query, entry.primaries, entry.related) ?: return@forEachIndexed
        if (entry.homeSubsection != null) {
            scoredHome += Triple(entry.homeSubsection, index, match)
        }
        val existing = bestGroupRank[entry.group]
        if (existing == null || match < existing.second) {
            bestGroupRank[entry.group] = (existing?.first ?: index) to match
        }
    }
    val orderedGroups = bestGroupRank.entries
        .sortedWith(
            compareBy<Map.Entry<SettingsGroupKey, Pair<Int, SearchRanker.MatchRank>>> { it.value.second }
                .thenBy { it.value.first }
        )
        .map { it.key }
    val orderedHome = scoredHome
        .sortedWith(compareBy<Triple<HomeSubsectionKey, Int, SearchRanker.MatchRank>> { it.third }.thenBy { it.second })
        .map { it.first }
    return SettingsSearchFlags(
        orderedGroups = orderedGroups,
        orderedHomeSubsections = orderedHome,
    )
}

internal enum class PrivacySettingsStage {
    SETUP,
    LOCKED,
    UNLOCKED,
}

internal fun resolvePrivacySettingsStage(
    hasHiddenAppsPin: Boolean,
    privacyUnlocked: Boolean,
): PrivacySettingsStage = when {
    !hasHiddenAppsPin -> PrivacySettingsStage.SETUP
    !privacyUnlocked -> PrivacySettingsStage.LOCKED
    else -> PrivacySettingsStage.UNLOCKED
}

internal fun shouldAutoLockPrivacy(
    privacyUnlocked: Boolean,
    selectedGroup: SettingsGroupKey?,
    searchQuery: String,
): Boolean {
    if (!privacyUnlocked) return false
    if (selectedGroup != SettingsGroupKey.PRIVACY) return true
    return searchQuery.isNotBlank()
}

internal fun shouldShowForgotPinOnPrivacyGate(hasSecurityQuestions: Boolean): Boolean =
    hasSecurityQuestions

internal fun filterPrivacySearchTerms(
    privacyUnlocked: Boolean,
    baseTerms: List<String>,
    unlockedOnlyTerms: List<String>,
): List<String> = if (privacyUnlocked) baseTerms + unlockedOnlyTerms else baseTerms

internal data class PickerCandidate(
    val appLabel: String,
    val appPackage: String,
    val userString: String,
    val isShortcut: Boolean,
)

internal fun filterPickerCandidates(
    candidates: List<PickerCandidate>,
    hiddenKeys: Set<String>,
): List<Pair<String, String>> = candidates
    .asSequence()
    .filterNot { it.isShortcut }
    .filterNot { HiddenAppsHelper.isHidden(it.appPackage, it.userString, hiddenKeys) }
    .map { it.appLabel to it.appPackage }
    .distinctBy { it.second }
    .sortedBy { it.first.lowercase(Locale.getDefault()) }
    .toList()

internal fun filterPickerApps(
    apps: List<AppModel>,
    hiddenKeys: Set<String>,
): List<Pair<String, String>> = filterPickerCandidates(
    candidates = apps.map { app ->
        PickerCandidate(
            appLabel = app.appLabel,
            appPackage = app.appPackage,
            userString = app.user.toString(),
            isShortcut = app is AppModel.PinnedShortcut,
        )
    },
    hiddenKeys = hiddenKeys,
)

@Composable
private fun evaluateSettingsSearch(
    query: String,
    privateSpaceAvailable: Boolean,
    privacyUnlocked: Boolean,
): SettingsSearchFlags {
    val appearanceTitle = stringResource(R.string.settings_group_appearance)
    val appearanceTerms = listOf(
        stringResource(R.string.settings_section_font_style),
        stringResource(R.string.settings_launcher_font),
        stringResource(R.string.settings_system_display),
        stringResource(R.string.settings_system_wallpaper),
        stringResource(R.string.settings_section_system_bars),
        stringResource(R.string.notification_bar),
        stringResource(R.string.settings_status_bar_subtitle),
        stringResource(R.string.settings_section_motion),
        stringResource(R.string.animation_speed),
        stringResource(R.string.animation_speed_subtitle)
    ) + FontCatalog.searchTerms
    val homeTitle = stringResource(R.string.settings_group_home)
    val homeLayoutTitle = stringResource(R.string.settings_section_home_layout)
    val homeLayoutTerms = listOf(
        homeTitle,
        stringResource(R.string.settings_show_clock),
        stringResource(R.string.show_date_time),
        stringResource(R.string.screen_time),
        stringResource(R.string.settings_show_home_apps),
        stringResource(R.string.settings_section_order),
        stringResource(R.string.clock_first),
        stringResource(R.string.apps_first),
        stringResource(R.string.clock_section_weight),
        stringResource(R.string.settings_side_padding)
    )
    val clockTitle = stringResource(R.string.settings_section_clock)
    val clockTerms = listOf(
        homeTitle,
        stringResource(R.string.settings_24_hour),
        stringResource(R.string.settings_show_seconds),
        stringResource(R.string.settings_clock_horizontal),
        stringResource(R.string.settings_clock_vertical),
        stringResource(R.string.clock_size),
        stringResource(R.string.date_size),
        stringResource(R.string.screen_time_size),
        stringResource(R.string.settings_clock_weight),
        stringResource(R.string.settings_clock_color),
        stringResource(R.string.settings_clock_opacity)
    )
    val homeAppsTitle = stringResource(R.string.settings_section_home_apps)
    val homeAppsTerms = listOf(
        homeTitle,
        stringResource(R.string.settings_max_home_apps),
        stringResource(R.string.settings_apps_horizontal),
        stringResource(R.string.settings_apps_vertical),
        stringResource(R.string.settings_app_spacing),
        stringResource(R.string.home_text_size),
        stringResource(R.string.settings_apps_weight),
        stringResource(R.string.settings_apps_color),
        stringResource(R.string.settings_apps_opacity)
    )
    val appDrawerTitle = stringResource(R.string.settings_group_app_drawer)
    val appDrawerTerms = buildList {
        add(stringResource(R.string.settings_section_app_list))
        add(stringResource(R.string.settings_show_alphabet))
        add(stringResource(R.string.auto_show_keyboard))
        add(stringResource(R.string.app_drawer_text_size))
        add(stringResource(R.string.private_space))
        add(stringResource(R.string.settings_enable_private_space))
        add(stringResource(R.string.settings_private_space_icon_color))
        if (privateSpaceAvailable) {
            add(stringResource(R.string.private_space_placement))
            add(stringResource(R.string.private_space_placement_bottom))
            add(stringResource(R.string.private_space_placement_search_bar))
        }
    }
    val gesturesTitle = stringResource(R.string.gestures)
    val gesturesTerms = listOf(
        stringResource(R.string.settings_enable_gestures),
        stringResource(R.string.left_swipe_action),
        stringResource(R.string.right_swipe_action),
        stringResource(R.string.swipe_down_notifications),
        stringResource(R.string.content_swipe_to_back),
        stringResource(R.string.swipe_action_notification_summary),
        stringResource(R.string.swipe_action_widgets),
        stringResource(R.string.swipe_action_notes),
        stringResource(R.string.swipe_action_system_notifications),
        stringResource(R.string.swipe_action_open_app),
        stringResource(R.string.settings_double_tap_lock),
        stringResource(R.string.settings_double_tap_lock_subtitle),
    )
    val featuresTitle = stringResource(R.string.settings_group_features)
    val featuresTerms = listOf(
        stringResource(R.string.swipe_action_notification_summary),
        stringResource(R.string.swipe_action_widgets),
        stringResource(R.string.swipe_action_notes),
        stringResource(R.string.settings_notes_title_alignment),
    )
    val focusTitle = stringResource(R.string.settings_group_focus)
    val focusTerms = listOf(
        stringResource(R.string.settings_focus_mode),
        stringResource(R.string.settings_focus_mode_subtitle),
        stringResource(R.string.focus_schedules_section),
        stringResource(R.string.focus_add_schedule),
        stringResource(R.string.focus_hold_duration_title),
        stringResource(R.string.focus_mode_repeat),
        stringResource(R.string.focus_mode_custom),
    )
    val privacyTitle = stringResource(R.string.settings_group_privacy)
    val privacyTerms = filterPrivacySearchTerms(
        privacyUnlocked = privacyUnlocked,
        baseTerms = listOf(
            stringResource(R.string.hidden_apps),
            stringResource(R.string.settings_hidden_apps_subtitle),
        ),
        unlockedOnlyTerms = listOf(
            stringResource(R.string.settings_hidden_apps_change_pin),
            stringResource(R.string.settings_hidden_apps_reset),
        ),
    )
    val backupTitle = stringResource(R.string.settings_group_backup)
    val backupTerms = listOf(
        stringResource(R.string.settings_export_config),
        stringResource(R.string.settings_export_config_subtitle),
        stringResource(R.string.settings_import_config),
        stringResource(R.string.settings_import_config_subtitle),
        stringResource(R.string.settings_backup_search_terms),
    )
    val permissionsTitle = stringResource(R.string.permissions)
    val permissionsTerms = listOf(
        stringResource(R.string.permissions_intro),
        stringResource(R.string.perm_notification_listener),
        stringResource(R.string.perm_usage_access),
        stringResource(R.string.perm_accessibility),
        stringResource(R.string.perm_default_home),
        stringResource(R.string.perm_query_apps),
        stringResource(R.string.perm_widgets),
        stringResource(R.string.perm_private_space)
    )
    val defaultLauncherTitle = stringResource(R.string.change_default_launcher)
    val defaultLauncherSubtitle = stringResource(R.string.manage_default_home_settings)
    return rankSettingsSearch(
        query = query,
        entries = listOf(
            SettingsSearchEntry(
                group = SettingsGroupKey.DEFAULT_LAUNCHER,
                primaries = listOf(defaultLauncherTitle),
                related = listOf(defaultLauncherSubtitle),
            ),
            SettingsSearchEntry(
                group = SettingsGroupKey.APPEARANCE,
                primaries = listOf(appearanceTitle),
                related = appearanceTerms,
            ),
            SettingsSearchEntry(
                group = SettingsGroupKey.HOME,
                primaries = listOf(homeLayoutTitle),
                related = homeLayoutTerms,
                homeSubsection = HomeSubsectionKey.LAYOUT,
            ),
            SettingsSearchEntry(
                group = SettingsGroupKey.HOME,
                primaries = listOf(clockTitle),
                related = clockTerms,
                homeSubsection = HomeSubsectionKey.CLOCK,
            ),
            SettingsSearchEntry(
                group = SettingsGroupKey.HOME,
                primaries = listOf(homeAppsTitle),
                related = homeAppsTerms,
                homeSubsection = HomeSubsectionKey.HOME_APPS,
            ),
            SettingsSearchEntry(
                group = SettingsGroupKey.APP_DRAWER,
                primaries = listOf(appDrawerTitle),
                related = appDrawerTerms,
            ),
            SettingsSearchEntry(
                group = SettingsGroupKey.GESTURES,
                primaries = listOf(gesturesTitle),
                related = gesturesTerms,
            ),
            SettingsSearchEntry(
                group = SettingsGroupKey.FEATURES,
                primaries = listOf(featuresTitle),
                related = featuresTerms,
            ),
            SettingsSearchEntry(
                group = SettingsGroupKey.FOCUS_MODE,
                primaries = listOf(focusTitle),
                related = focusTerms,
            ),
            SettingsSearchEntry(
                group = SettingsGroupKey.PRIVACY,
                primaries = listOf(privacyTitle),
                related = privacyTerms,
            ),
            SettingsSearchEntry(
                group = SettingsGroupKey.BACKUP,
                primaries = listOf(backupTitle),
                related = backupTerms,
            ),
            SettingsSearchEntry(
                group = SettingsGroupKey.PERMISSIONS,
                primaries = listOf(permissionsTitle),
                related = permissionsTerms,
            ),
        ),
    )
}

@Composable
private fun DeveloperInfoDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.developer_credits)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(VoidDimens.sectionSpacing)) {
                Text(stringResource(R.string.credits_made_by), style = MaterialTheme.typography.bodyMedium)
                CreditRow(Icons.Outlined.Person, stringResource(R.string.credits_author)) {
                    context.startSafely(Intent(Intent.ACTION_VIEW, "https://www.linkedin.com/in/knownassurajit/".toUri()))
                }
                CreditRow(Icons.Outlined.Code, stringResource(R.string.credits_repository)) {
                    context.startSafely(Intent(Intent.ACTION_VIEW, "https://github.com/knownassurajit/void".toUri()))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        }
    )
}

@Composable
private fun CreditRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = VoidDimens.compactSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(VoidDimens.sectionSpacing - VoidDimens.compactSpacing))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsHeader(
    onShowCredits: () -> Unit,
    onOpenSystemSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = VoidDimens.compactSpacing, bottom = VoidDimens.sectionSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.settings_title_subtitle).uppercase(Locale.ROOT),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 2.sp
            )
        }
        IconButton(onClick = onShowCredits) {
            Icon(Icons.Outlined.Info, contentDescription = stringResource(R.string.developer_credits))
        }
        IconButton(onClick = onOpenSystemSettings) {
            Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.settings_system_settings))
        }
    }
}

@Composable
private fun FontStyleSection(appFont: String, onOpenFontPicker: () -> Unit) {
    val context = LocalContext.current
    val resolution = rememberFontResolution(appFont)
    val repository = remember(context) { FontRepository.get(context) }
    val states by repository.states.collectAsState()
    val saved = FontCatalog.find(appFont)
    // A saved downloadable font that is not usable yet says why: still loading, failed, or no provider.
    val currentFontName = when (fontAvailability(resolution.reason, states.stateOf(appFont, FontCoverage.Full))) {
        FontAvailability.Available -> resolution.spec.displayName
        FontAvailability.Loading -> stringResource(R.string.font_subtitle_loading, saved?.displayName.orEmpty())
        FontAvailability.NotDownloaded -> stringResource(R.string.font_subtitle_not_downloaded, saved?.displayName.orEmpty())
        FontAvailability.NeedsPlayServices -> stringResource(R.string.font_subtitle_needs_play_services, saved?.displayName.orEmpty())
    }
    SettingsSection(
        title = stringResource(R.string.settings_section_font_style),
        items = listOf(
            {
                SettingActionItem(
                    title = stringResource(R.string.settings_launcher_font),
                    subtitle = currentFontName,
                    icon = { Icon(Icons.Outlined.FontDownload, contentDescription = null) },
                    onClick = onOpenFontPicker
                )
            },
            {
                SettingActionItem(
                    title = stringResource(R.string.settings_system_display),
                    subtitle = stringResource(R.string.settings_system_display_subtitle),
                    icon = { Icon(Icons.Outlined.Brightness6, contentDescription = null) },
                    onClick = { context.startSafely(Intent(android.provider.Settings.ACTION_DISPLAY_SETTINGS)) }
                )
            },
            {
                SettingActionItem(
                    title = stringResource(R.string.settings_system_wallpaper),
                    subtitle = stringResource(R.string.settings_system_wallpaper_subtitle),
                    icon = { Icon(Icons.Outlined.Wallpaper, contentDescription = null) },
                    onClick = { context.startSafely(Intent(Intent.ACTION_SET_WALLPAPER)) }
                )
            }
        )
    )
}

private const val HOME_PREVIEW_CARD_SCALE = 0.42f

/** The live Home preview at the top of the Home screen group: it redraws on every change below it. */
@Composable
private fun HomePreviewCard(state: MainUiState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = VoidDimens.rowSpacing),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ScaledScreenPreview(scale = HOME_PREVIEW_CARD_SCALE) {
            HomePreviewContent(state = state)
        }
        Text(
            text = stringResource(R.string.preview_hold_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = VoidDimens.rowSpacing)
        )
    }
}

@Composable
private fun HomeLayoutSection(
    showClock: Boolean,
    onShowClockChange: (Boolean) -> Unit,
    showDate: Boolean,
    onShowDateChange: (Boolean) -> Unit,
    showScreenTime: Boolean,
    onShowScreenTimeChange: (Boolean) -> Unit,
    showHomeApps: Boolean,
    onShowHomeAppsChange: (Boolean) -> Unit,
    homeSectionOrder: String,
    onHomeSectionOrderChange: (String) -> Unit,
    clockSectionWeight: Float,
    onClockSectionWeightChange: (Float) -> Unit,
    homeSidePadding: Float,
    onHomeSidePaddingChange: (Float) -> Unit,
    snackbarHostState: SnackbarHostState,
    holdHome: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val usageRedirected = stringResource(R.string.settings_usage_access_redirected)
    val screenTimeEnabled = stringResource(R.string.settings_screen_time_enabled)
    SettingsSection(
        title = stringResource(R.string.settings_section_home_layout),
        items = listOf(
            {
                SettingToggleItem(
                    title = stringResource(R.string.settings_show_clock),
                    subtitle = stringResource(R.string.settings_show_clock_subtitle),
                    icon = { Icon(Icons.Outlined.Schedule, contentDescription = null) },
                    checked = showClock,
                    onCheckedChange = onShowClockChange
                )
            },
            {
                SettingToggleItem(
                    title = stringResource(R.string.show_date_time),
                    subtitle = stringResource(R.string.settings_show_date_subtitle),
                    icon = { Icon(Icons.Outlined.CalendarToday, contentDescription = null) },
                    checked = showDate,
                    onCheckedChange = onShowDateChange
                )
            },
            {
                SettingToggleItem(
                    title = stringResource(R.string.screen_time),
                    subtitle = stringResource(R.string.settings_screen_time_subtitle),
                    icon = { Icon(Icons.Outlined.QueryStats, contentDescription = null) },
                    checked = showScreenTime,
                    onCheckedChange = { enabled ->
                        onShowScreenTimeChange(enabled)
                        if (!enabled) return@SettingToggleItem
                        if (FeatureAvailability.isUsageAccessGranted(context)) {
                            scope.launch { snackbarHostState.showSnackbar(screenTimeEnabled) }
                        } else {
                            context.startSafely(Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS))
                            scope.launch { snackbarHostState.showSnackbar(usageRedirected) }
                        }
                    }
                )
            },
            {
                SettingToggleItem(
                    title = stringResource(R.string.settings_show_home_apps),
                    subtitle = stringResource(R.string.settings_show_home_apps_subtitle),
                    icon = { Icon(Icons.Outlined.Apps, contentDescription = null) },
                    checked = showHomeApps,
                    onCheckedChange = onShowHomeAppsChange
                )
            },
            {
                SettingChoiceItem(
                    title = stringResource(R.string.settings_section_order),
                    icon = { Icon(Icons.Outlined.ViewAgenda, contentDescription = null) },
                    selected = homeSectionOrder,
                    options = listOf(
                        "clock_first" to stringResource(R.string.clock_first),
                        "apps_first" to stringResource(R.string.apps_first)
                    ),
                    onSelected = onHomeSectionOrderChange
                )
            },
            {
                val clockPct = (clockSectionWeight * 100).roundToInt()
                SettingSliderItem(
                    title = stringResource(R.string.clock_section_weight),
                    subtitle = stringResource(R.string.settings_split_subtitle, clockPct, 100 - clockPct),
                    icon = { Icon(Icons.Outlined.VerticalSplit, contentDescription = null) },
                    value = clockSectionWeight,
                    range = HomeLayoutHelper.MIN_CLOCK_WEIGHT..HomeLayoutHelper.MAX_CLOCK_WEIGHT,
                    valueText = { "${(it * 100).roundToInt()}%" },
                    onHoldingChanged = holdHome,
                    onChanged = onClockSectionWeightChange
                )
            },
            {
                SettingSliderItem(
                    title = stringResource(R.string.settings_side_padding),
                    subtitle = stringResource(R.string.settings_side_padding_subtitle),
                    icon = { Icon(Icons.Outlined.Padding, contentDescription = null) },
                    value = homeSidePadding,
                    range = HomeStyle.MIN_SIDE_PADDING_DP..HomeStyle.MAX_SIDE_PADDING_DP,
                    valueText = { "${it.roundToInt()} dp" },
                    onHoldingChanged = holdHome,
                    onChanged = onHomeSidePaddingChange
                )
            }
        )
    )
}

/** Titles of the weight, color and opacity rows of one Home text block (clock or apps). */
private data class TextStyleRows(
    val weightTitle: Int,
    val colorTitle: Int,
    val opacityTitle: Int,
    val weightIcon: ImageVector,
    val colorIcon: ImageVector,
    val opacityIcon: ImageVector,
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
    holdHome: (Boolean) -> Unit
) {
    rows += {
        SettingChoiceItem(
            title = stringResource(style.weightTitle),
            icon = { Icon(style.weightIcon, contentDescription = null) },
            selected = fontWeight,
            options = HomeStyle.fontWeights.map { weight -> weight to stringResource(weight.weightLabelRes()) },
            onSelected = onFontWeightChange
        )
    }
    rows += {
        SettingColorItem(
            title = stringResource(style.colorTitle),
            subtitle = "",
            icon = { Icon(style.colorIcon, contentDescription = null) },
            color = HomeColor.parse(color),
            onPick = { onColorChange(it.key) }
        )
    }
    rows += {
        SettingSliderItem(
            title = stringResource(style.opacityTitle),
            subtitle = "",
            icon = { Icon(style.opacityIcon, contentDescription = null) },
            value = opacity,
            range = HomeStyle.MIN_OPACITY..HomeStyle.MAX_OPACITY,
            valueText = { "${(it * 100).roundToInt()}%" },
            onHoldingChanged = holdHome,
            onChanged = onOpacityChange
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
    snackbarHostState: SnackbarHostState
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
            subtitle = stringResource(
                if (isPrivateSpaceConfigured) R.string.settings_private_space_subtitle else R.string.settings_private_space_not_configured
            ),
            icon = { Icon(Icons.Outlined.Shield, contentDescription = null) },
            checked = active,
            onCheckedChange = {
                if (!isPrivateSpaceConfigured) {
                    scope.launch { snackbarHostState.showSnackbar(notConfigured) }
                } else {
                    onPrivateSpaceEnabledChange(it)
                    scope.launch { snackbarHostState.showSnackbar(if (it) enabledMessage else disabledMessage) }
                }
            }
        )
    }
    // Placement and icon color only matter once the space is configured and turned on.
    if (active && privateSpaceAvailable) {
        rows += {
            SettingChoiceItem(
                title = stringResource(R.string.private_space_placement),
                subtitle = stringResource(R.string.private_space_placement_subtitle),
                icon = { Icon(Icons.Outlined.Place, contentDescription = null) },
                selected = privateSpacePlacement,
                options = listOf(
                    Prefs.PrivateSpacePlacement.BOTTOM to stringResource(R.string.private_space_placement_bottom),
                    Prefs.PrivateSpacePlacement.SEARCH_BAR to stringResource(R.string.private_space_placement_search_bar)
                ),
                onSelected = onPrivateSpacePlacementChange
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
                onPick = { onIconColorChange(it.key) }
            )
        }
    }
    SettingsSection(stringResource(R.string.private_space), rows)
}

/** Which optional panels are switched on (a swipe can only open an enabled one). */
private data class EnabledPanels(val summary: Boolean, val widgets: Boolean, val notes: Boolean)

/** The action of one swipe direction and the app it opens when the action is "open an app". */
private data class SwipeSide(val action: String, val appPackage: String)

@Composable
private fun GesturesSection(
    enableGestures: Boolean,
    onEnableGesturesChange: (Boolean) -> Unit,
    enableSwipeDownNotifications: Boolean,
    onEnableSwipeDownNotificationsChange: (Boolean) -> Unit,
    doubleTapToLock: Boolean,
    onDoubleTapToLockChange: (Boolean) -> Unit,
    panels: EnabledPanels,
    left: SwipeSide,
    onLeftSwipeActionChange: (String) -> Unit,
    right: SwipeSide,
    onRightSwipeActionChange: (String) -> Unit,
    contentSwipeToBack: Boolean,
    onContentSwipeToBackChange: (Boolean) -> Unit,
    snackbarHostState: SnackbarHostState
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
            onCheckedChange = onEnableGesturesChange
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
                onChanged = onLeftSwipeActionChange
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
                onChanged = onRightSwipeActionChange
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
                    context.startSafely(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    scope.launch { snackbarHostState.showSnackbar(grantNotificationAccess) }
                }
                onEnableSwipeDownNotificationsChange(enabled)
            }
        )
    }
    SettingsSection(stringResource(R.string.settings_section_swipes), rows)
    SettingsSection(
        title = stringResource(R.string.settings_section_navigation),
        items = listOf(
            {
                SettingToggleItem(
                    title = stringResource(R.string.settings_double_tap_lock),
                    subtitle = stringResource(R.string.settings_double_tap_lock_subtitle),
                    icon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                    checked = doubleTapToLock,
                    onCheckedChange = onDoubleTapToLockChange
                )
            },
            {
                SettingToggleItem(
                    title = stringResource(R.string.content_swipe_to_back),
                    subtitle = stringResource(R.string.content_swipe_to_back_subtitle),
                    icon = { Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = null) },
                    checked = contentSwipeToBack,
                    onCheckedChange = onContentSwipeToBackChange
                )
            }
        )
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
    snackbarHostState: SnackbarHostState
) {
    val context = LocalContext.current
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
                // The summary reads notifications: without access it is turned on only after the user grants it.
                if (enabled && !FeatureAvailability.isNotificationListenerEnabled(context)) {
                    context.startSafely(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    scope.launch { snackbarHostState.showSnackbar(grantSummaryAccess) }
                    return@SettingToggleItem
                }
                onEnableSummaryChange(enabled)
            }
        )
    }
    rows += {
        SettingToggleItem(
            title = stringResource(R.string.swipe_action_widgets),
            subtitle = stringResource(R.string.settings_widgets_subtitle),
            icon = { Icon(Icons.Outlined.Widgets, contentDescription = null) },
            checked = panels.widgets,
            onCheckedChange = onEnableWidgetsChange
        )
    }
    rows += {
        SettingToggleItem(
            title = stringResource(R.string.swipe_action_notes),
            subtitle = stringResource(R.string.settings_notes_subtitle),
            icon = { Icon(Icons.Outlined.EditNote, contentDescription = null) },
            checked = panels.notes,
            onCheckedChange = onEnableNotesChange
        )
    }
    if (panels.notes) {
        rows += {
            SettingChoiceItem(
                title = stringResource(R.string.settings_notes_title_alignment),
                icon = { Icon(Icons.AutoMirrored.Outlined.FormatAlignLeft, contentDescription = null) },
                selected = notesTitleAlignment,
                options = horizontalOptions(),
                onSelected = onNotesTitleAlignmentChange
            )
        }
    }
    SettingsSection(stringResource(R.string.settings_section_panels), rows)
}

@Composable
private fun settingsGroupTitle(group: SettingsGroupKey): String = stringResource(
    when (group) {
        SettingsGroupKey.DEFAULT_LAUNCHER -> R.string.change_default_launcher
        SettingsGroupKey.APPEARANCE -> R.string.settings_group_appearance
        SettingsGroupKey.HOME -> R.string.settings_group_home
        SettingsGroupKey.APP_DRAWER -> R.string.settings_group_app_drawer
        SettingsGroupKey.GESTURES -> R.string.gestures
        SettingsGroupKey.FEATURES -> R.string.settings_group_features
        SettingsGroupKey.FOCUS_MODE -> R.string.settings_group_focus
        SettingsGroupKey.PRIVACY -> R.string.settings_group_privacy
        SettingsGroupKey.BACKUP -> R.string.settings_group_backup
        SettingsGroupKey.PERMISSIONS -> R.string.permissions
    }
)

@Composable
private fun SettingsSubpageHeader(
    title: String,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = VoidDimens.rowSpacing),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(VoidDimens.compactSpacing)
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.settings_back),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SettingsHubSection(
    onOpenGroup: (SettingsGroupKey) -> Unit,
) {
    SettingsSection(
        title = stringResource(R.string.settings_hub_group_personalize),
        items = listOf(
            {
                SettingActionItem(
                    title = stringResource(R.string.settings_group_appearance),
                    subtitle = stringResource(R.string.settings_hub_appearance_sub),
                    icon = { Icon(Icons.Outlined.Palette, contentDescription = null) },
                    onClick = { onOpenGroup(SettingsGroupKey.APPEARANCE) }
                )
            },
            {
                SettingActionItem(
                    title = stringResource(R.string.settings_group_home),
                    subtitle = stringResource(R.string.settings_hub_home_sub),
                    icon = { Icon(Icons.Outlined.Home, contentDescription = null) },
                    onClick = { onOpenGroup(SettingsGroupKey.HOME) }
                )
            },
            {
                SettingActionItem(
                    title = stringResource(R.string.settings_group_app_drawer),
                    subtitle = stringResource(R.string.settings_hub_drawer_sub),
                    icon = { Icon(Icons.Outlined.Apps, contentDescription = null) },
                    onClick = { onOpenGroup(SettingsGroupKey.APP_DRAWER) }
                )
            },
        )
    )
    SettingsSection(
        title = stringResource(R.string.settings_hub_group_behavior),
        items = listOf(
            {
                SettingActionItem(
                    title = stringResource(R.string.gestures),
                    subtitle = stringResource(R.string.settings_hub_gestures_sub),
                    icon = { Icon(Icons.Outlined.TouchApp, contentDescription = null) },
                    onClick = { onOpenGroup(SettingsGroupKey.GESTURES) }
                )
            },
            {
                SettingActionItem(
                    title = stringResource(R.string.settings_group_features),
                    subtitle = stringResource(R.string.settings_hub_features_sub),
                    icon = { Icon(Icons.Outlined.DashboardCustomize, contentDescription = null) },
                    onClick = { onOpenGroup(SettingsGroupKey.FEATURES) }
                )
            },
            {
                SettingActionItem(
                    title = stringResource(R.string.settings_group_focus),
                    subtitle = stringResource(R.string.settings_hub_focus_sub),
                    icon = { Icon(Icons.Outlined.CenterFocusStrong, contentDescription = null) },
                    onClick = { onOpenGroup(SettingsGroupKey.FOCUS_MODE) }
                )
            },
        )
    )
    SettingsSection(
        title = stringResource(R.string.settings_hub_group_system),
        items = listOf(
            {
                SettingActionItem(
                    title = stringResource(R.string.settings_group_privacy),
                    subtitle = stringResource(R.string.settings_hub_privacy_sub),
                    icon = { Icon(Icons.Outlined.VisibilityOff, contentDescription = null) },
                    onClick = { onOpenGroup(SettingsGroupKey.PRIVACY) }
                )
            },
            {
                SettingActionItem(
                    title = stringResource(R.string.settings_group_backup),
                    subtitle = stringResource(R.string.settings_hub_backup_sub),
                    icon = { Icon(Icons.Outlined.FolderOpen, contentDescription = null) },
                    onClick = { onOpenGroup(SettingsGroupKey.BACKUP) }
                )
            },
            {
                SettingActionItem(
                    title = stringResource(R.string.permissions),
                    subtitle = stringResource(R.string.settings_hub_permissions_sub),
                    icon = { Icon(Icons.Outlined.Shield, contentDescription = null) },
                    onClick = { onOpenGroup(SettingsGroupKey.PERMISSIONS) }
                )
            },
        )
    )
}

@Composable
private fun HiddenAppsSection(
    hiddenApps: List<AppModel>,
    hasPin: Boolean,
    onUnhide: (AppModel) -> Unit,
    onChangePin: () -> Unit,
    onResetCredentials: () -> Unit,
) {
    val rows: SettingRows = mutableListOf()
    if (hiddenApps.isEmpty()) {
        rows += {
            Text(
                text = stringResource(R.string.settings_hidden_apps_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(VoidDimens.sectionSpacing)
            )
        }
    } else {
        hiddenApps.forEach { app ->
            rows += {
                SettingActionItem(
                    title = app.appLabel,
                    subtitle = stringResource(R.string.adapter_show),
                    icon = { Icon(Icons.Outlined.VisibilityOff, contentDescription = null) },
                    onClick = { onUnhide(app) }
                )
            }
        }
    }
    SettingsSection(
        title = stringResource(R.string.hidden_apps),
        description = stringResource(R.string.settings_hidden_apps_subtitle),
        items = rows
    )
    SettingsSection(
        title = null,
        items = buildList {
            add {
                SettingActionItem(
                    title = stringResource(R.string.settings_hidden_apps_change_pin),
                    subtitle = stringResource(R.string.settings_hidden_apps_change_pin_subtitle),
                    icon = { Icon(Icons.Outlined.Password, contentDescription = null) },
                    onClick = onChangePin
                )
            }
            if (hasPin) {
                add {
                    SettingActionItem(
                        title = stringResource(R.string.settings_hidden_apps_reset),
                        subtitle = stringResource(R.string.settings_hidden_apps_reset_body),
                        icon = { Icon(Icons.Outlined.LockReset, contentDescription = null) },
                        onClick = onResetCredentials
                    )
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun BackupRestoreSection(
    onExportClick: () -> Unit,
    onImportClick: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { Prefs.get(context) }
    var scheduleMode by remember { mutableStateOf(prefs.backupScheduleMode) }
    var treeUri by remember { mutableStateOf(prefs.backupTreeUri) }
    var retention by remember { mutableIntStateOf(prefs.backupRetentionCount) }
    var lastBackupMs by remember { mutableStateOf(prefs.lastAutoBackupMillis) }
    var showLogsSheet by remember { mutableStateOf(false) }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flags)
        }
        val uriStr = uri.toString()
        treeUri = uriStr
        prefs.backupTreeUri = uriStr
        if (scheduleMode == "OFF") {
            scheduleMode = "WEEKLY"
            prefs.backupScheduleMode = "WEEKLY"
            ScheduledBackupWorker.applySchedule(context, "WEEKLY")
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        lastBackupMs = prefs.lastAutoBackupMillis
        scheduleMode = prefs.backupScheduleMode
        treeUri = prefs.backupTreeUri
        retention = prefs.backupRetentionCount
    }

    SettingsSection(
        title = null,
        description = stringResource(R.string.settings_backup_description),
        items = listOf(
            {
                SettingActionItem(
                    title = stringResource(R.string.settings_export_config),
                    subtitle = stringResource(R.string.settings_export_config_subtitle),
                    icon = { Icon(Icons.Outlined.FileUpload, contentDescription = null) },
                    onClick = onExportClick,
                )
            },
            {
                SettingActionItem(
                    title = stringResource(R.string.settings_import_config),
                    subtitle = stringResource(R.string.settings_import_config_subtitle),
                    icon = { Icon(Icons.Outlined.FileDownload, contentDescription = null) },
                    onClick = onImportClick,
                )
            },
        ),
    )

    val scheduleModes = listOf(
        "OFF" to R.string.backup_schedule_off,
        "WEEKLY" to R.string.backup_schedule_weekly,
        "DAILY" to R.string.backup_schedule_daily,
    )
    SettingsSection(
        title = stringResource(R.string.backup_auto_title),
        description = stringResource(R.string.backup_auto_desc),
        items = listOf(
            {
                val seg = LocalSegmentPosition.current
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = ListItemDefaults.segmentedShapes(seg.index, seg.count).shape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = VoidDimens.sectionSpacing, vertical = VoidDimens.rowSpacing),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                    ) {
                        scheduleModes.forEachIndexed { index, (mode, labelRes) ->
                            val shapes = when (index) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                scheduleModes.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            }
                            ToggleButton(
                                checked = scheduleMode == mode,
                                onCheckedChange = {
                                    scheduleMode = mode
                                    prefs.backupScheduleMode = mode
                                    ScheduledBackupWorker.applySchedule(context, mode)
                                },
                                shapes = shapes,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(text = stringResource(labelRes), maxLines = 1)
                            }
                        }
                    }
                }
            },
            {
                SettingActionItem(
                    title = stringResource(R.string.backup_folder_title),
                    subtitle = if (treeUri.isBlank()) {
                        stringResource(R.string.backup_folder_unset)
                    } else {
                        stringResource(R.string.backup_folder_set)
                    },
                    icon = { Icon(Icons.Outlined.FolderOpen, contentDescription = null) },
                    onClick = { folderPicker.launch(null) },
                )
            },
            {
                SettingCounterItem(
                    title = stringResource(R.string.backup_retention_title),
                    subtitle = stringResource(R.string.backup_retention_subtitle),
                    icon = { Icon(Icons.Outlined.History, contentDescription = null) },
                    value = retention,
                    range = 1..14,
                    onChange = {
                        retention = it
                        prefs.backupRetentionCount = it
                    },
                )
            },
            {
                val lastLabel = if (lastBackupMs > 0L) {
                    DateUtils.getRelativeTimeSpanString(
                        lastBackupMs,
                        System.currentTimeMillis(),
                        DateUtils.MINUTE_IN_MILLIS,
                    ).toString()
                } else {
                    stringResource(R.string.backup_never_run)
                }
                SettingActionItem(
                    title = stringResource(R.string.backup_run_now),
                    subtitle = stringResource(R.string.backup_last_run, lastLabel),
                    icon = { Icon(Icons.Outlined.Save, contentDescription = null) },
                    onClick = {
                        if (treeUri.isBlank()) {
                            folderPicker.launch(null)
                        } else {
                            ScheduledBackupWorker.runNow(context)
                        }
                    },
                )
            },
            {
                SettingActionItem(
                    title = stringResource(R.string.diagnostics_sync_log_title),
                    subtitle = stringResource(R.string.diagnostics_sync_log_subtitle),
                    icon = { Icon(Icons.AutoMirrored.Outlined.ReceiptLong, contentDescription = null) },
                    onClick = { showLogsSheet = true },
                )
            },
        ),
    )

    if (showLogsSheet) {
        val logEntries by remember(context) { VoidSyncLogger.observeRecent(context, 120) }
            .collectAsStateWithLifecycle(initialValue = emptyList())
        AlertDialog(
            onDismissRequest = { showLogsSheet = false },
            title = { Text(stringResource(R.string.diagnostics_sync_log_title)) },
            text = {
                if (logEntries.isEmpty()) {
                    Text(
                        text = stringResource(R.string.diagnostics_sync_log_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 400.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        val visibleLogs = logEntries.take(40)
                        visibleLogs.forEachIndexed { idx, entry ->
                            val time = remember(entry.timestampMillis) {
                                DateUtils.formatDateTime(
                                    context,
                                    entry.timestampMillis,
                                    DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_ALL,
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = entry.source,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = time,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = "${entry.status} · ${entry.itemCount} items · ${entry.durationMs}ms",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = if (entry.status == "ERROR") {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                                if (entry.summary.isNotBlank()) {
                                    Text(
                                        text = entry.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (idx < visibleLogs.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        scope.launch { VoidSyncLogger.clear(context) }
                    }
                ) {
                    Text(stringResource(R.string.clear_all))
                }
            },
            confirmButton = {
                Row {
                    TextButton(
                        onClick = {
                            val json = VoidSyncLogger.exportSanitizedJson(logEntries)
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("VOID Sync Log", json))
                        }
                    ) {
                        Text(stringResource(R.string.copy))
                    }
                    TextButton(onClick = { showLogsSheet = false }) {
                        Text(stringResource(R.string.close))
                    }
                }
            },
        )
    }
}

@Composable
private fun ImportConfigConfirmDialog(
    settingsCount: Int,
    renamesCount: Int,
    skippedCount: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_import_confirm_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(VoidDimens.compactSpacing)) {
                Text(
                    text = stringResource(R.string.settings_import_confirm_body, settingsCount, renamesCount),
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (skippedCount > 0) {
                    Text(
                        text = stringResource(R.string.settings_import_confirm_skipped, skippedCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.settings_import_action)) }
        },
    )
}

private data class BoundedReadResult(val text: String, val tooLarge: Boolean)

private fun readBoundedUtf8(context: Context, uri: Uri, maxBytes: Int): BoundedReadResult? = runCatching {
    context.contentResolver.openInputStream(uri)?.use { input ->
        val buffer = ByteArray(8 * 1024)
        val out = ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                return@use BoundedReadResult(text = "", tooLarge = true)
            }
            out.write(buffer, 0, read)
        }
        BoundedReadResult(text = out.toString(Charsets.UTF_8.name()), tooLarge = false)
    }
}.onFailure {
    Log.w(TAG, "config_import_read_failed error=${it.javaClass.simpleName}")
}.getOrNull()

private fun importErrorStringRes(error: ConfigImportError): Int = when (error) {
    ConfigImportError.EMPTY -> R.string.settings_import_error_empty
    ConfigImportError.TOO_LARGE -> R.string.settings_import_error_too_large
    ConfigImportError.INVALID_JSON -> R.string.settings_import_error_invalid_json
    ConfigImportError.UNSUPPORTED_FORMAT -> R.string.settings_import_error_format
    ConfigImportError.UNSUPPORTED_SCHEMA -> R.string.settings_import_error_schema
    ConfigImportError.NO_VALID_SETTINGS -> R.string.settings_import_error_empty_settings
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PermissionsSection() {
    val context = LocalContext.current
    var report by remember { mutableStateOf(SecurityCompatibilityHelper.inspect(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        report = SecurityCompatibilityHelper.inspect(context)
    }
    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        report = SecurityCompatibilityHelper.inspect(context)
    }
    val appDetails = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        .setData(Uri.fromParts("package", context.packageName, null))
    fun action(titleRes: Int, bodyRes: Int, icon: ImageVector, intent: () -> Intent, fallback: Intent? = null): @Composable () -> Unit = {
        SettingActionItem(
            title = stringResource(titleRes),
            subtitle = stringResource(bodyRes),
            icon = { Icon(icon, contentDescription = null) },
            onClick = { context.startSafely(intent(), fallback) }
        )
    }

    // Security Compatibility card (transparent explanation of banking/UPI app signals)
    SettingsSection(
        title = stringResource(R.string.security_compat_title),
        description = stringResource(R.string.security_compat_disclaimer),
        items = listOf {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = ListItemDefaults.segmentedShapes(0, 1).shape,
                modifier = Modifier.fillMaxWidth(),
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(VoidDimens.sectionSpacing),
                verticalArrangement = Arrangement.spacedBy(VoidDimens.compactSpacing),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (report.hasBankingRisk) {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                ) {
                    Text(
                        text = stringResource(
                            if (report.hasBankingRisk) R.string.security_compat_status_attention
                            else R.string.security_compat_status_clean
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                if (report.warnings.isEmpty()) {
                    Text(
                        text = stringResource(R.string.security_compat_all_clear),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    report.warnings.forEach { warning ->
                        val msgRes = when (warning) {
                            CompatibilityWarningId.DEBUG_BUILD -> R.string.security_warn_debug_build
                            CompatibilityWarningId.ACCESSIBILITY_ACTIVE -> R.string.security_warn_accessibility
                            CompatibilityWarningId.NOTIFICATION_LISTENER_ACTIVE -> R.string.security_warn_nls
                            CompatibilityWarningId.BATTERY_OPTIMIZED -> R.string.security_warn_battery
                            CompatibilityWarningId.NOT_DEFAULT_LAUNCHER -> R.string.security_warn_default_home
                        }
                        Text(
                            text = "• ${stringResource(msgRes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            }
        },
    )

    SettingsSection(
        title = null,
        description = stringResource(R.string.permissions_intro),
        items = listOf(
            action(R.string.settings_app_info, R.string.settings_app_info_subtitle, Icons.Outlined.Settings, { Intent(appDetails) }),
            action(R.string.perm_battery_title, R.string.perm_battery_body, Icons.Outlined.BatteryChargingFull, {
                Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            }, fallback = Intent(appDetails)),
            action(R.string.perm_notification_listener, R.string.perm_notification_listener_body, Icons.Outlined.Notifications, {
                Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            }),
            action(R.string.perm_usage_access, R.string.perm_usage_access_body, Icons.Outlined.QueryStats, {
                Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS)
            }),
            action(R.string.perm_accessibility, R.string.perm_accessibility_body, Icons.Outlined.AccessibilityNew, {
                Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
            }),
            {
                SettingActionItem(
                    title = stringResource(R.string.perm_default_home),
                    subtitle = stringResource(R.string.perm_default_home_body),
                    icon = { Icon(Icons.Outlined.Home, contentDescription = null) },
                    onClick = {
                        runCatching {
                            roleLauncher.launch(context.defaultLauncherIntent())
                        }.onFailure {
                            context.startSafely(Intent(android.provider.Settings.ACTION_HOME_SETTINGS))
                        }
                    }
                )
            },
            action(R.string.perm_query_apps, R.string.perm_query_apps_body, Icons.Outlined.Apps, { Intent(appDetails) }),
            action(R.string.perm_widgets, R.string.perm_widgets_body, Icons.Outlined.Widgets, { Intent(appDetails) }),
            action(
                R.string.perm_private_space,
                R.string.perm_private_space_body,
                Icons.Outlined.Shield,
                { Intent("android.settings.PRIVATE_SPACE_SETTINGS") },
                fallback = Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS)
            )
        )
    )
}

@Composable
private fun horizontalOptions(): List<Pair<Int, String>> = listOf(
    Gravity.START to stringResource(R.string.left),
    Gravity.CENTER_HORIZONTAL to stringResource(R.string.center),
    Gravity.END to stringResource(R.string.right)
)

@Composable
private fun verticalOptions(): List<Pair<Int, String>> = listOf(
    Gravity.TOP to stringResource(R.string.top),
    Gravity.CENTER_VERTICAL to stringResource(R.string.middle),
    Gravity.BOTTOM to stringResource(R.string.bottom)
)

private fun scaleText(value: Float): String = String.format(Locale.getDefault(), "%.1f×", value)

/**
 * The actions a swipe can run, in picker order. A panel whose feature is off is not offered, and a
 * panel already on the other swipe is not either (a panel enters from one edge). The accessibility
 * action is not offered: nothing runs it yet, so picking it would make the swipe do nothing.
 */
internal fun swipeActionChoices(
    excludeAction: String,
    enableSummary: Boolean,
    enableWidgets: Boolean,
    enableNotes: Boolean
): List<String> = buildList {
    if (enableSummary) add(SwipeAction.NOTIFICATION_SUMMARY)
    if (enableWidgets) add(SwipeAction.WIDGETS)
    if (enableNotes) add(SwipeAction.NOTES)
    add(SwipeAction.NOTIFICATIONS)
    add(SwipeAction.APP)
    add(SwipeAction.NONE)
}.filter { it != excludeAction || it == SwipeAction.NONE || it == SwipeAction.NOTIFICATIONS || it == SwipeAction.APP }

@Composable
private fun swipeActionLabel(action: String): String = stringResource(
    when (action) {
        SwipeAction.NOTIFICATION_SUMMARY -> R.string.swipe_action_notification_summary
        SwipeAction.WIDGETS -> R.string.swipe_action_widgets
        SwipeAction.NOTES -> R.string.swipe_action_notes
        SwipeAction.NOTIFICATIONS -> R.string.swipe_action_system_notifications
        SwipeAction.APP -> R.string.swipe_action_open_app
        else -> R.string.swipe_action_none
    }
)

@Composable
private fun SwipeActionSelector(
    label: String,
    hint: String,
    icon: @Composable () -> Unit,
    side: SwipeSide,
    excludeAction: String,
    panels: EnabledPanels,
    onChanged: (String) -> Unit
) {
    val context = LocalContext.current
    val choices = swipeActionChoices(excludeAction, panels.summary, panels.widgets, panels.notes)
    var showDialog by remember { mutableStateOf(false) }
    val cachedApps by AppCacheManager.appCacheFlow.collectAsStateWithLifecycle(emptyList())
    val cachedLabel = remember(side.appPackage, cachedApps) {
        if (side.appPackage.isBlank()) null
        else cachedApps.firstOrNull { it is AppModel.App && it.appPackage == side.appPackage }?.appLabel
    }
    val appLabel by produceState<String?>(initialValue = cachedLabel, side.appPackage, cachedLabel) {
        value = if (side.appPackage.isBlank()) {
            null
        } else if (cachedLabel != null) {
            cachedLabel
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val pm = context.packageManager
                    pm.getApplicationLabel(pm.getApplicationInfo(side.appPackage, 0)).toString()
                }.getOrNull()
            }
        }
    }
    val actionText = swipeActionLabel(side.action)
    val current = if (side.action == SwipeAction.APP && appLabel != null) "$actionText · $appLabel" else actionText

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(label) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    choices.forEach { action ->
                        val selected = action == side.action
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onChanged(action)
                                    showDialog = false
                                }
                                .padding(vertical = VoidDimens.compactSpacing),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selected, onClick = null)
                            Spacer(Modifier.width(VoidDimens.rowSpacing))
                            Text(
                                text = swipeActionLabel(action),
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDialog = false }) { Text(stringResource(R.string.close)) }
            }
        )
    }

    SettingActionItem(
        title = label,
        subtitle = "$current\n$hint",
        icon = icon,
        onClick = { showDialog = true }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsAppPickerSheet(
    onDismiss: () -> Unit,
    onAppSelected: (String) -> Unit
) {
    val context = LocalContext.current
    val prefs = LocalSettingsPrefs.current
    val cachedApps by AppCacheManager.appCacheFlow.collectAsStateWithLifecycle(emptyList())
    val hiddenKeys = remember { prefs.hiddenApps.toSet() }
    val apps = remember(cachedApps, hiddenKeys) {
        filterPickerApps(cachedApps, hiddenKeys)
    }
    var search by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        if (cachedApps.isEmpty()) {
            AppCacheManager.syncCache(context)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.padding(horizontal = VoidDimens.sectionSpacing, vertical = VoidDimens.rowSpacing)) {
            Text(
                stringResource(R.string.select_app),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = VoidDimens.rowSpacing)
            )
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(stringResource(R.string.search_apps)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = VoidDimens.rowSpacing),
                shape = MaterialTheme.shapes.extraLarge
            )
            val filtered = if (search.isBlank()) {
                apps
            } else {
                SearchRanker.filterAndSort(
                    items = apps,
                    query = search,
                    primary = { it.first },
                    related = { SearchRanker.packageKeywords(it.second) },
                    tieBreaker = compareBy(String.CASE_INSENSITIVE_ORDER) { it.first },
                )
            }
            LazyColumn {
                items(filtered.size) { i ->
                    val app = filtered[i]
                    Text(
                        text = app.first,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAppSelected(app.second) }
                            .padding(vertical = VoidDimens.sectionSpacing - VoidDimens.compactSpacing)
                    )
                }
            }
        }
    }
}
