package com.knownassurajit.app.launcher.voidlauncher.ui.screen

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ShortcutInfo
import android.os.Build
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Shortcut
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.knownassurajit.app.launcher.voidlauncher.LocalFixedStatusBarHeight
import com.knownassurajit.app.launcher.voidlauncher.R
import com.knownassurajit.app.launcher.voidlauncher.data.AppModel
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs
import com.knownassurajit.app.launcher.voidlauncher.helper.AppCacheManager
import com.knownassurajit.app.launcher.voidlauncher.helper.AppContextActionId
import com.knownassurajit.app.launcher.voidlauncher.helper.AppContextMenuCapabilities
import com.knownassurajit.app.launcher.voidlauncher.helper.AppContextMenuHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.FeatureAvailability
import com.knownassurajit.app.launcher.voidlauncher.helper.HiddenAppsHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.HiddenAppsSecurityQuestion
import com.knownassurajit.app.launcher.voidlauncher.helper.PrivateSpaceHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.SearchRanker
import com.knownassurajit.app.launcher.voidlauncher.helper.ToggleOutcome
import com.knownassurajit.app.launcher.voidlauncher.helper.WidgetCacheManager
import com.knownassurajit.app.launcher.voidlauncher.helper.usageStats.ScreenTimeEngine
import com.knownassurajit.app.launcher.voidlauncher.helper.usageStats.ScreenTimeRepository
import com.knownassurajit.app.launcher.voidlauncher.helper.deletePinnedShortcut
import com.knownassurajit.app.launcher.voidlauncher.helper.showToast
import com.knownassurajit.app.launcher.voidlauncher.ui.components.PinDialogMode
import com.knownassurajit.app.launcher.voidlauncher.ui.components.PinPasscodeDialog
import com.knownassurajit.app.launcher.voidlauncher.ui.components.PrivateSpaceControls
import com.knownassurajit.app.launcher.voidlauncher.ui.components.PrivateSpaceHeader
import com.knownassurajit.app.launcher.voidlauncher.ui.components.SecurityQuestionResetDialog
import com.knownassurajit.app.launcher.voidlauncher.ui.components.SecurityQuestionsSetupDialog
import com.knownassurajit.app.launcher.voidlauncher.ui.components.VoidSectionDivider
import com.knownassurajit.app.launcher.voidlauncher.ui.components.privateSpaceColors
import com.knownassurajit.app.launcher.voidlauncher.ui.components.screenBackSwipe
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.HomeColor
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidDimens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.text.Collator
import java.util.Random

internal data class SelectedAppMenuTarget(
    val app: AppModel,
    val isPrivateProfile: Boolean,
)

internal data class DrawerHideTarget(
    val appLabel: String,
    val appPackage: String,
    val userString: String,
)

internal fun AppModel.toHideTarget(): DrawerHideTarget = DrawerHideTarget(
    appLabel = appLabel,
    appPackage = appPackage,
    userString = user.toString(),
)

internal enum class DrawerHideStep {
    NONE,
    VERIFY_PIN,
    FORGOT_PIN_RESET_QUESTION,
    CREATE_PIN,
    SETUP_SECURITY_QUESTIONS,
}

internal data class DrawerHideFlowState(
    val pendingTarget: DrawerHideTarget? = null,
    val step: DrawerHideStep = DrawerHideStep.NONE,
    val pendingNewPin: String? = null,
    val resetQuestion: HiddenAppsSecurityQuestion? = null,
) {
    fun start(target: DrawerHideTarget, hasPin: Boolean): DrawerHideFlowState =
        if (hasPin) {
            DrawerHideFlowState(pendingTarget = target, step = DrawerHideStep.VERIFY_PIN)
        } else {
            DrawerHideFlowState(pendingTarget = target, step = DrawerHideStep.CREATE_PIN)
        }

    fun onForgotPin(
        configuredQuestions: List<HiddenAppsSecurityQuestion>,
        random: Random = java.security.SecureRandom(),
    ): DrawerHideFlowState {
        val question = HiddenAppsHelper.pickRandomQuestion(configuredQuestions, random)
            ?: return cancel()
        return copy(step = DrawerHideStep.FORGOT_PIN_RESET_QUESTION, resetQuestion = question)
    }

    fun onResetQuestionVerified(): DrawerHideFlowState =
        copy(
            step = DrawerHideStep.CREATE_PIN,
            resetQuestion = null,
            pendingNewPin = null,
        )

    fun onCreatePinSuccess(newPin: String): DrawerHideFlowState =
        copy(
            step = DrawerHideStep.SETUP_SECURITY_QUESTIONS,
            pendingNewPin = newPin,
        )

    fun cancel(): DrawerHideFlowState = DrawerHideFlowState()
}

internal data class RankedDrawerSections<T>(
    val appsBeforePrivateSpace: List<T> = emptyList(),
    val showPrivateSpaceRow: Boolean = false,
    val appsAfterPrivateSpace: List<T> = emptyList(),
)

internal fun <T> buildRankedDrawerSections(
    apps: List<T>,
    query: String,
    hasPrivateSpace: Boolean,
    privateSpaceLabel: String,
    collator: Collator,
    labelOf: (T) -> String,
    packageOf: (T) -> String,
    isHiddenOrAddEntry: (T) -> Boolean,
): RankedDrawerSections<T> {
    if (query.isBlank()) return RankedDrawerSections()
    val labelTieBreaker = compareBy<Pair<T, SearchRanker.MatchRank>> { it.second }
        .thenComparator { a, b -> collator.compare(labelOf(a.first), labelOf(b.first)) }
    val scored = apps
        .filterNot(isHiddenOrAddEntry)
        .mapNotNull { app ->
            val match = SearchRanker.rank(
                query = query,
                primary = labelOf(app),
                related = SearchRanker.packageKeywords(packageOf(app)),
            ) ?: return@mapNotNull null
            app to match
        }
        .sortedWith(labelTieBreaker)
    val privateRowRank = if (hasPrivateSpace) {
        SearchRanker.rank(query = query, primary = privateSpaceLabel)
    } else {
        null
    }
    return if (privateRowRank == null) {
        RankedDrawerSections(
            appsBeforePrivateSpace = scored.map { it.first },
            showPrivateSpaceRow = false,
            appsAfterPrivateSpace = emptyList(),
        )
    } else {
        val splitAt = scored.indexOfFirst { it.second > privateRowRank }.let { if (it < 0) scored.size else it }
        RankedDrawerSections(
            appsBeforePrivateSpace = scored.take(splitAt).map { it.first },
            showPrivateSpaceRow = true,
            appsAfterPrivateSpace = scored.drop(splitAt).map { it.first },
        )
    }
}

internal fun <T> filterVisiblePrivateApps(
    privateApps: List<T>,
    query: String,
    collator: Collator,
    labelOf: (T) -> String,
    packageOf: (T) -> String,
    isAddEntry: (T) -> Boolean,
): List<T> {
    val visible = privateApps.filterNot(isAddEntry)
    if (query.isBlank()) return visible
    return SearchRanker.filterAndSort(
        items = visible,
        query = query,
        primary = labelOf,
        related = { SearchRanker.packageKeywords(packageOf(it)) },
        tieBreaker = compareBy(collator) { labelOf(it) },
    )
}

internal fun resolveDrawerMenuActions(
    capabilities: AppContextMenuCapabilities,
    hasOnOpenWidgets: Boolean,
): List<AppContextActionId> =
    AppContextMenuHelper.resolveActions(
        capabilities.copy(hasAppWidgets = capabilities.hasAppWidgets && hasOnOpenWidgets)
    )

internal fun <T> groupAppsAlphabetically(
    apps: List<T>,
    labelOf: (T) -> String,
    isHiddenOrAddEntry: (T) -> Boolean,
): Map<String, List<T>> =
    apps
        .filterNot(isHiddenOrAddEntry)
        .groupBy { labelOf(it).firstOrNull()?.uppercase() ?: "#" }
        .toSortedMap()

internal fun groupAppsForDrawer(
    allApps: List<AppModel>,
    hiddenApps: Set<String>,
): Map<String, List<AppModel>> =
    groupAppsAlphabetically(
        apps = allApps,
        labelOf = { it.appLabel },
        isHiddenOrAddEntry = {
            PrivateSpaceHelper.isAddEntry(it) ||
                HiddenAppsHelper.isHidden(it.appPackage, it.user.toString(), hiddenApps)
        },
    )

@Composable
fun AppDrawerScreen(
    onBack: () -> Unit,
    onAppClick: (AppModel) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenWidgets: (() -> Unit)? = null,
    privateSpacePlacement: String = Prefs.PrivateSpacePlacement.BOTTOM
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val prefs = remember { Prefs.get(context) }
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var selectedAppForMenu by remember { mutableStateOf<SelectedAppMenuTarget?>(null) }
    var hideFlowState by remember { mutableStateOf(DrawerHideFlowState()) }
    var hiddenAppsSnapshot by remember { mutableStateOf<Set<String>>(prefs.hiddenApps.toSet()) }
    val allApps by AppCacheManager.appCacheFlow.collectAsStateWithLifecycle(emptyList())
    val allWidgets by WidgetCacheManager.allWidgetsFlow.collectAsStateWithLifecycle(emptyList())
    val widgetsFeatureAvailable = remember(context) { FeatureAvailability.isWidgetsAvailable(context) }
    val privateSpaceSnapshot by PrivateSpaceHelper.stateFlow.collectAsStateWithLifecycle()
    var privateSpaceEnabled by remember { mutableStateOf(prefs.privateSpaceEnabled) }
    var showAlphabetCategories by remember { mutableStateOf(prefs.showAlphabetCategories) }
    var appDrawerTextSizeScale by remember { mutableStateOf(prefs.appDrawerTextSizeScale) }
    var privateIconColor by remember { mutableStateOf(HomeColor.parse(prefs.privateSpaceIconColor)) }
    val focusRequester = remember { FocusRequester() }
    val collator = remember { Collator.getInstance() }

    val hasPrivateSpace = privateSpaceSnapshot.hasProfile
    val isPrivateSpaceLocked = privateSpaceSnapshot.isLocked
    val privateApps = privateSpaceSnapshot.apps
    val privateSpaceActive = privateSpaceSnapshot.isAvailable && privateSpaceEnabled
    var refreshJob by remember { mutableStateOf<Job?>(null) }
    var toggleJob by remember { mutableStateOf<Job?>(null) }

    val refreshPrivateSpace: () -> Unit = remember {
        {
            refreshJob?.cancel()
            refreshJob = scope.launch {
                PrivateSpaceHelper.refreshState(context, prefs)
            }
        }
    }

    // A lock/unlock request only asks the system; it never decides what the UI shows. An unlock
    // that needs credentials returns without changing anything (the system prompt is the feedback),
    // so the outcome is used only to report a refused request, then the real state is re-read.
    val onTogglePrivateSpace: () -> Unit = remember {
        {
            if (toggleJob?.isActive != true) {
                toggleJob = scope.launch {
                    val outcome = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                        PrivateSpaceHelper.togglePrivateSpace(context)
                    } else {
                        ToggleOutcome.FAILED
                    }
                    if (outcome == ToggleOutcome.FAILED) {
                        context.showToast(R.string.private_space_toggle_failed)
                    }
                    refreshPrivateSpace()
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!privateSpaceSnapshot.initialized) {
            refreshPrivateSpace()
        }
    }

    // Profile broadcasts are deferred while the process is cached, so also re-query on resume.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hiddenAppsSnapshot = prefs.hiddenApps.toSet()
        privateSpaceEnabled = prefs.privateSpaceEnabled
        showAlphabetCategories = prefs.showAlphabetCategories
        appDrawerTextSizeScale = prefs.appDrawerTextSizeScale
        privateIconColor = HomeColor.parse(prefs.privateSpaceIconColor)
        refreshPrivateSpace()
    }

    // Fail closed on backgrounding/screen-lock so pending hide/PIN/reset flows never linger.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        selectedAppForMenu = null
        hideFlowState = hideFlowState.cancel()
    }

    DisposableEffect(privateSpaceActive) {
        // Nothing is registered below API 35 or when the feature is off, so there is nothing to
        // unregister either.
        if (!privateSpaceActive || Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            return@DisposableEffect onDispose {}
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                refreshPrivateSpace()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PROFILE_AVAILABLE)
            addAction(Intent.ACTION_PROFILE_UNAVAILABLE)
            addAction(Intent.ACTION_PROFILE_ACCESSIBLE)
            addAction(Intent.ACTION_PROFILE_INACCESSIBLE)
            addAction(Intent.ACTION_PROFILE_ADDED)
            addAction(Intent.ACTION_PROFILE_REMOVED)
        }
        // Profile broadcasts come from the system, which still reaches a non-exported receiver.
        androidx.core.content.ContextCompat.registerReceiver(context, receiver, filter, androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    val privateInSearchBar = privateSpacePlacement == Prefs.PrivateSpacePlacement.SEARCH_BAR
    val privateSpaceLabel = stringResource(R.string.private_space)
    val isSearching = searchQuery.isNotBlank()
    val rankedSearchResults by remember(privateSpaceLabel, hiddenAppsSnapshot, hasPrivateSpace, allApps, collator) {
        derivedStateOf {
            buildRankedDrawerSections(
                apps = allApps,
                query = searchQuery,
                hasPrivateSpace = hasPrivateSpace,
                privateSpaceLabel = privateSpaceLabel,
                collator = collator,
                labelOf = { it.appLabel },
                packageOf = { it.appPackage },
                isHiddenOrAddEntry = {
                    PrivateSpaceHelper.isAddEntry(it) ||
                        HiddenAppsHelper.isHidden(
                            it.appPackage, it.user.toString(), hiddenAppsSnapshot
                        )
                },
            )
        }
    }
    val filteredPrivateApps by remember(privateApps, collator) {
        derivedStateOf {
            filterVisiblePrivateApps(
                privateApps = privateApps,
                query = searchQuery,
                collator = collator,
                labelOf = { it.appLabel },
                packageOf = { it.appPackage },
                isAddEntry = { PrivateSpaceHelper.isAddEntry(it) },
            )
        }
    }
    // Derived from the unfiltered list so a search query never hides the settings action.
    val privateSettingsEntry by remember(privateApps) {
        derivedStateOf { privateApps.firstOrNull { PrivateSpaceHelper.isAddEntry(it) } }
    }
    val groupedApps by remember(allApps, hiddenAppsSnapshot) {
        derivedStateOf {
            groupAppsForDrawer(allApps, hiddenAppsSnapshot)
        }
    }

    val hasPrivateSpaceSettings by remember(privateSettingsEntry, privateSpaceSnapshot) {
        derivedStateOf { privateSettingsEntry != null || privateSpaceSnapshot.isAvailable }
    }
    val onOpenPrivateSpaceSettings: () -> Unit = remember {
        {
            val entry = privateSettingsEntry
            if (entry != null) {
                onAppClick(entry)
            } else {
                try {
                    context.startActivity(Intent("android.settings.PRIVATE_SPACE_SETTINGS").apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    })
                } catch (_: Exception) {
                    try {
                        context.startActivity(Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        })
                    } catch (_: Exception) {}
                }
            }
        }
    }

    fun hideAppAndSync(target: DrawerHideTarget) {
        prefs.hideApp(target.appPackage, target.userString)
        AppCacheManager.removePackageFromCache(target.appPackage, target.userString)
        hiddenAppsSnapshot = prefs.hiddenApps.toSet()
        scope.launch { AppCacheManager.syncCache(context) }
        context.showToast(resources.getString(R.string.app_hidden_toast, target.appLabel))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = LocalFixedStatusBarHeight.current)
            .navigationBarsPadding()
            .imePadding()
            .screenBackSwipe(onBack)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AppDrawerSearchBar(
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                focusRequester = focusRequester,
                onOpenSettings = onOpenSettings,
                showPrivateSpaceControls = privateInSearchBar && hasPrivateSpace && privateSpaceEnabled,
                isPrivateSpaceLocked = isPrivateSpaceLocked,
                onTogglePrivateSpace = onTogglePrivateSpace,
                hasPrivateSpaceSettings = hasPrivateSpaceSettings,
                onOpenPrivateSpaceSettings = onOpenPrivateSpaceSettings,
                privateIconColor = privateIconColor
            )

            LaunchedEffect(Unit) {
                if (!prefs.autoShowKeyboard) return@LaunchedEffect
                // Wait until the search field FocusRequester is attached to avoid
                // IllegalStateException during the drawer enter transition.
                kotlinx.coroutines.delay(320)
                try {
                    focusRequester.requestFocus()
                } catch (_: IllegalStateException) {
                    // FocusRequester not ready — degrade silently
                } catch (_: Exception) {
                    // Ignore soft-keyboard focus failures
                }
            }

            AppDrawerAppList(
                groupedApps = groupedApps,
                isSearching = isSearching,
                rankedSearchResults = rankedSearchResults,
                showAlphabetCategories = showAlphabetCategories,
                isPrivateSpaceLocked = isPrivateSpaceLocked,
                hasPrivateSpace = hasPrivateSpace,
                filteredPrivateApps = filteredPrivateApps,
                hasPrivateSpaceSettings = hasPrivateSpaceSettings,
                privateSpaceEnabled = privateSpaceEnabled,
                appDrawerTextSizeScale = appDrawerTextSizeScale,
                showBottomPrivateHeader = !privateInSearchBar,
                onAppClick = onAppClick,
                onAppLongClick = { app, isPrivate ->
                    selectedAppForMenu = SelectedAppMenuTarget(app = app, isPrivateProfile = isPrivate)
                },
                onTogglePrivateSpace = onTogglePrivateSpace,
                onOpenPrivateSpaceSettings = onOpenPrivateSpaceSettings,
                privateIconColor = privateIconColor,
                onCloseByPull = onBack
            )
        }
    }

    selectedAppForMenu?.let { target ->
        val hasAppWidgets = remember(
            target,
            onOpenWidgets,
            allWidgets,
            widgetsFeatureAvailable,
        ) {
            onOpenWidgets != null &&
                widgetsFeatureAvailable &&
                !target.isPrivateProfile &&
                target.app !is AppModel.PinnedShortcut &&
                allWidgets.any { it.provider.provider.packageName == target.app.appPackage }
        }
        AppContextMenuSheet(
            target = target,
            hasAppWidgets = hasAppWidgets,
            hasOnOpenWidgets = onOpenWidgets != null,
            onDismiss = { selectedAppForMenu = null },
            onShortcutClick = { shortcut ->
                selectedAppForMenu = null
                if (!AppContextMenuHelper.launchShortcut(context, shortcut)) {
                    context.showToast(R.string.app_action_unavailable)
                }
            },
            onActionClick = { action ->
                selectedAppForMenu = null
                when (action) {
                    AppContextActionId.HIDE_APP -> {
                        if (!target.isPrivateProfile) {
                            hideFlowState = hideFlowState.start(
                                target = target.app.toHideTarget(),
                                hasPin = prefs.hasHiddenAppsPin,
                            )
                        }
                    }
                    AppContextActionId.REMOVE_SHORTCUT -> {
                        val shortcut = target.app as? AppModel.PinnedShortcut
                        if (shortcut != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
                            context.deletePinnedShortcut(
                                shortcut.appPackage,
                                shortcut.shortcutId,
                                shortcut.user,
                            )
                            AppCacheManager.removeShortcutFromCache(
                                shortcut.appPackage,
                                shortcut.shortcutId,
                                shortcut.user.toString(),
                            )
                            scope.launch { AppCacheManager.syncCache(context) }
                        }
                    }
                    AppContextActionId.WIDGETS -> {
                        onOpenWidgets?.invoke()
                    }
                    AppContextActionId.APP_INFO,
                    AppContextActionId.NOTIFICATIONS,
                    AppContextActionId.BUBBLES,
                    AppContextActionId.PAUSE_APP,
                    AppContextActionId.OPEN_BY_DEFAULT,
                    AppContextActionId.APP_LANGUAGE,
                    AppContextActionId.UNINSTALL -> {
                        if (!AppContextMenuHelper.launchAction(context, action, target.app)) {
                            context.showToast(R.string.app_action_unavailable)
                        }
                    }
                }
            },
        )
    }

    val pendingHideTarget = hideFlowState.pendingTarget
    if (pendingHideTarget != null) {
        when (hideFlowState.step) {
            DrawerHideStep.VERIFY_PIN -> {
                val canUseForgotPin = prefs.hasSecurityQuestions
                PinPasscodeDialog(
                    title = stringResource(R.string.hidden_pin_hide_title, pendingHideTarget.appLabel),
                    mode = PinDialogMode.VERIFY,
                    onDismiss = { hideFlowState = hideFlowState.cancel() },
                    onVerify = { prefs.verifyHiddenAppsPin(it) },
                    onSuccess = {
                        hideAppAndSync(pendingHideTarget)
                        hideFlowState = hideFlowState.cancel()
                    },
                    forgotActionLabel = if (canUseForgotPin) stringResource(R.string.hidden_pin_forgot) else null,
                    onForgotClick = if (canUseForgotPin) {
                        {
                            hideFlowState = hideFlowState.onForgotPin(prefs.configuredSecurityQuestions())
                        }
                    } else {
                        null
                    },
                )
            }

            DrawerHideStep.FORGOT_PIN_RESET_QUESTION -> {
                val resetQuestion = hideFlowState.resetQuestion
                if (resetQuestion != null) {
                    SecurityQuestionResetDialog(
                        question = resetQuestion,
                        onDismiss = { hideFlowState = hideFlowState.cancel() },
                        onVerifyAnswer = { question, answer ->
                            prefs.verifySecurityAnswer(question, answer)
                        },
                        onVerified = {
                            prefs.resetPinAndSecurityQuestions()
                            context.showToast(R.string.hidden_pin_reset_done)
                            hideFlowState = hideFlowState.onResetQuestionVerified()
                        },
                    )
                }
            }

            DrawerHideStep.CREATE_PIN -> {
                PinPasscodeDialog(
                    title = stringResource(R.string.hidden_pin_create_title),
                    mode = PinDialogMode.CREATE,
                    onDismiss = { hideFlowState = hideFlowState.cancel() },
                    onSuccess = { newPin ->
                        hideFlowState = hideFlowState.onCreatePinSuccess(newPin)
                    },
                )
            }

            DrawerHideStep.SETUP_SECURITY_QUESTIONS -> {
                val chosenPin = hideFlowState.pendingNewPin
                if (chosenPin != null) {
                    SecurityQuestionsSetupDialog(
                        onDismiss = { hideFlowState = hideFlowState.cancel() },
                        onSave = { answers ->
                            prefs.setHiddenAppsPinWithQuestions(chosenPin, answers)
                            hideAppAndSync(pendingHideTarget)
                            hideFlowState = hideFlowState.cancel()
                        },
                    )
                }
            }

            DrawerHideStep.NONE -> Unit
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppContextMenuSheet(
    target: SelectedAppMenuTarget,
    hasAppWidgets: Boolean,
    hasOnOpenWidgets: Boolean,
    onDismiss: () -> Unit,
    onShortcutClick: (ShortcutInfo) -> Unit,
    onActionClick: (AppContextActionId) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var capabilities by remember(target) {
        mutableStateOf(
            AppContextMenuHelper.baseCapabilities(
                context = context,
                app = target.app,
                isPrivateProfile = target.isPrivateProfile,
            )
        )
    }
    var shortcuts by remember(target) { mutableStateOf<List<ShortcutInfo>>(emptyList()) }
    val screenTimeSnapshot by ScreenTimeRepository.snapshot.collectAsStateWithLifecycle()

    LaunchedEffect(target) {
        if (!target.isPrivateProfile) {
            launch(Dispatchers.IO) { ScreenTimeRepository.refresh(context, force = false) }
        }
        if (!WidgetCacheManager.hasLoadedFlow.value) {
            launch(Dispatchers.IO) { WidgetCacheManager.warmUp(context) }
        }
        shortcuts = AppContextMenuHelper.loadAppShortcuts(
            context = context,
            app = target.app,
            limit = 4,
        )
    }

    LaunchedEffect(target, hasAppWidgets) {
        capabilities = AppContextMenuHelper.resolveCapabilities(
            context = context,
            app = target.app,
            hasAppWidgets = hasAppWidgets,
            isPrivateProfile = target.isPrivateProfile,
        )
    }

    val actions = remember(capabilities, hasOnOpenWidgets) {
        resolveDrawerMenuActions(capabilities, hasOnOpenWidgets = hasOnOpenWidgets)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = VoidDimens.screenPadding, vertical = VoidDimens.rowSpacing),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = target.app.appLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (target.isPrivateProfile) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "${stringResource(R.string.private_space)} · ${target.app.appPackage}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = stringResource(R.string.screen_time_private_space_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                } else {
                    Text(
                        text = target.app.appPackage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (screenTimeSnapshot.permissionGranted && target.app !is AppModel.PinnedShortcut) {
                        val todayUsage = screenTimeSnapshot.usageMillisFor(target.app.appPackage)
                        Text(
                            text = stringResource(
                                R.string.screen_time_today_app,
                                ScreenTimeEngine.formatDuration(todayUsage),
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }

            if (shortcuts.isNotEmpty()) {
                VoidSectionDivider()
                Text(
                    text = stringResource(R.string.app_shortcuts_section),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        horizontal = VoidDimens.screenPadding,
                        vertical = VoidDimens.compactSpacing,
                    ),
                )
                shortcuts.take(4).forEach { shortcut ->
                    val label = shortcut.shortLabel?.toString()?.takeIf { it.isNotBlank() }
                        ?: shortcut.longLabel?.toString()?.takeIf { it.isNotBlank() }
                        ?: shortcut.id
                    ListItem(
                        headlineContent = {
                            Text(
                                text = label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingContent = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Shortcut,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        colors = ListItemDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ),
                        modifier = Modifier.clickable { onShortcutClick(shortcut) },
                    )
                }
                VoidSectionDivider()
            } else {
                VoidSectionDivider()
            }

            actions.forEach { action ->
                val (icon, labelRes) = appContextActionPresentation(action)
                val destructive = action == AppContextActionId.UNINSTALL
                val isPausedBadge = action == AppContextActionId.PAUSE_APP && capabilities.isPackageSuspended
                ListItem(
                    headlineContent = {
                        Text(
                            text = stringResource(labelRes),
                            color = if (destructive) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    },
                    leadingContent = {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (destructive) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    },
                    trailingContent = if (isPausedBadge) {
                        {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            ) {
                                Text(
                                    text = stringResource(R.string.app_action_paused_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    } else {
                        null
                    },
                    colors = ListItemDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
                    modifier = Modifier.clickable { onActionClick(action) },
                )
            }
            Spacer(modifier = Modifier.height(VoidDimens.sectionSpacing))
        }
    }
}

private fun appContextActionPresentation(action: AppContextActionId) = when (action) {
    AppContextActionId.HIDE_APP -> Icons.Outlined.VisibilityOff to R.string.drawer_hide_app
    AppContextActionId.APP_INFO -> Icons.Outlined.Info to R.string.app_action_app_info
    AppContextActionId.NOTIFICATIONS -> Icons.Outlined.Notifications to R.string.app_action_notifications
    AppContextActionId.BUBBLES -> Icons.Outlined.ChatBubbleOutline to R.string.app_action_bubbles
    AppContextActionId.PAUSE_APP -> Icons.Outlined.HourglassEmpty to R.string.app_action_pause_app
    AppContextActionId.OPEN_BY_DEFAULT -> Icons.AutoMirrored.Outlined.OpenInNew to R.string.app_action_open_by_default
    AppContextActionId.APP_LANGUAGE -> Icons.Outlined.Translate to R.string.app_action_language
    AppContextActionId.WIDGETS -> Icons.Outlined.Widgets to R.string.app_action_widgets
    AppContextActionId.REMOVE_SHORTCUT -> Icons.Outlined.DeleteOutline to R.string.app_action_remove_shortcut
    AppContextActionId.UNINSTALL -> Icons.Outlined.DeleteOutline to R.string.app_action_uninstall
}

@Composable
private fun AppDrawerSearchBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    focusRequester: FocusRequester,
    onOpenSettings: () -> Unit,
    showPrivateSpaceControls: Boolean,
    isPrivateSpaceLocked: Boolean,
    onTogglePrivateSpace: () -> Unit,
    hasPrivateSpaceSettings: Boolean,
    onOpenPrivateSpaceSettings: () -> Unit,
    privateIconColor: HomeColor
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = VoidDimens.screenPadding, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(VoidDimens.sectionSpacing)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
                placeholder = {
                    Text(
                        stringResource(R.string.search),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                singleLine = true,
                shape = MaterialTheme.shapes.extraLarge,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.outline,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
            if (showPrivateSpaceControls) {
                PrivateSpaceControls(
                    isLocked = isPrivateSpaceLocked,
                    hasSettings = hasPrivateSpaceSettings,
                    onToggle = onTogglePrivateSpace,
                    onOpenSettings = onOpenPrivateSpaceSettings,
                    iconColor = privateIconColor
                )
            }
            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.settings),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        VoidSectionDivider()
    }
}

@Composable
private fun ColumnScope.AppDrawerAppList(
    groupedApps: Map<String, List<AppModel>>,
    isSearching: Boolean,
    rankedSearchResults: RankedDrawerSections<AppModel>,
    showAlphabetCategories: Boolean,
    isPrivateSpaceLocked: Boolean,
    hasPrivateSpace: Boolean,
    filteredPrivateApps: List<AppModel>,
    hasPrivateSpaceSettings: Boolean,
    privateSpaceEnabled: Boolean,
    appDrawerTextSizeScale: Float,
    showBottomPrivateHeader: Boolean,
    onAppClick: (AppModel) -> Unit,
    onAppLongClick: (AppModel, Boolean) -> Unit,
    onTogglePrivateSpace: () -> Unit,
    onOpenPrivateSpaceSettings: () -> Unit,
    privateIconColor: HomeColor,
    onCloseByPull: () -> Unit
) {
    val privateOnly = filteredPrivateApps.filterNot { PrivateSpaceHelper.isAddEntry(it) }
    val showPrivateSection = privateSpaceEnabled && hasPrivateSpace
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val closeLatest = rememberUpdatedState(onCloseByPull)
    val scrollConnection = remember(density) {
        DrawerScrollConnection(
            closePullPx = with(density) { VoidDimens.drawerClosePull.toPx() },
            closeVelocityPx = with(density) { VoidDimens.drawerCloseVelocity.toPx() },
            onUserScroll = {
                // Scrolling means browsing, not typing: the keyboard goes away even when it opened by itself.
                keyboard?.hide()
                focusManager.clearFocus()
            },
            onClose = { closeLatest.value() }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .nestedScroll(scrollConnection)
            .padding(horizontal = VoidDimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        if (isSearching) {
            itemsIndexed(
                items = rankedSearchResults.appsBeforePrivateSpace,
                key = { index, app ->
                    "search_pre_${app.appPackage}_${app.user}_${app.id}_$index"
                }
            ) { _, app ->
                AppDrawerItem(
                    app = app,
                    textSizeScale = appDrawerTextSizeScale,
                    onClick = { onAppClick(app) },
                    onLongClick = { onAppLongClick(app, false) }
                )
            }
            if (rankedSearchResults.showPrivateSpaceRow) {
                item(key = "private_search_result") {
                    AppDrawerPrivateSpaceSearchRow(
                        isLocked = isPrivateSpaceLocked,
                        iconColor = privateIconColor,
                        onClick = onTogglePrivateSpace
                    )
                    VoidSectionDivider()
                }
            }
            itemsIndexed(
                items = rankedSearchResults.appsAfterPrivateSpace,
                key = { index, app ->
                    "search_post_${app.appPackage}_${app.user}_${app.id}_$index"
                }
            ) { _, app ->
                AppDrawerItem(
                    app = app,
                    textSizeScale = appDrawerTextSizeScale,
                    onClick = { onAppClick(app) },
                    onLongClick = { onAppLongClick(app, false) }
                )
            }
        } else {
            groupedApps.forEach { (letter, apps) ->
                if (showAlphabetCategories) {
                    item(key = "header_$letter") {
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.60f),
                            modifier = Modifier.padding(top = 24.dp, bottom = 4.dp)
                        )
                    }
                }
                itemsIndexed(
                    items = apps,
                    key = { index, app ->
                        "drawer_${letter}_${app.appPackage}_${app.user}_${app.id}_$index"
                    }
                ) { _, app ->
                    AppDrawerItem(
                        app = app,
                        textSizeScale = appDrawerTextSizeScale,
                        onClick = { onAppClick(app) },
                        onLongClick = { onAppLongClick(app, false) }
                    )
                }
            }
        }

        if (showPrivateSection) {
            // Bottom placement: the header carries the controls. Search-bar placement: the controls sit
            // next to the search field and the header only labels the private apps while they show.
            if (showBottomPrivateHeader || !isPrivateSpaceLocked) {
                item(key = "private_divider") {
                    VoidSectionDivider()
                }
                item(key = "private_header") {
                    PrivateSpaceHeader(
                        iconColor = privateIconColor,
                        controls = if (showBottomPrivateHeader) {
                            {
                                PrivateSpaceControls(
                                    isLocked = isPrivateSpaceLocked,
                                    hasSettings = hasPrivateSpaceSettings,
                                    onToggle = onTogglePrivateSpace,
                                    onOpenSettings = onOpenPrivateSpaceSettings,
                                    iconColor = privateIconColor
                                )
                            }
                        } else {
                            null
                        }
                    )
                }
            }
            if (!isPrivateSpaceLocked) {
                itemsIndexed(
                    items = privateOnly,
                    key = { index, app -> "private_${app.id}#$index" }
                ) { _, app ->
                    AppDrawerItem(
                        app = app,
                        textSizeScale = appDrawerTextSizeScale,
                        isPrivate = true,
                        privateIconColor = privateIconColor,
                        onClick = { onAppClick(app) },
                        onLongClick = { onAppLongClick(app, true) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppDrawerItem(
    app: AppModel,
    textSizeScale: Float,
    isPrivate: Boolean = false,
    privateIconColor: HomeColor = HomeColor.Default,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val longClickLabel = stringResource(R.string.app_options)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        onClick = onClick,
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            keyboard?.hide()
                            focusManager.clearFocus()
                            onLongClick()
                        },
                        onLongClickLabel = longClickLabel,
                    )
                } else {
                    Modifier.clickable(onClick = onClick)
                }
            )
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = app.appLabel,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = MaterialTheme.typography.bodyLarge.fontSize * textSizeScale
            ),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.87f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (isPrivate) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = stringResource(R.string.private_app),
                tint = privateSpaceColors(privateIconColor).accent
            )
        }
    }
}

@Composable
private fun AppDrawerPrivateSpaceSearchRow(
    isLocked: Boolean,
    iconColor: HomeColor,
    onClick: () -> Unit
) {
    val accent = privateSpaceColors(iconColor).accent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Shield,
            contentDescription = null,
            tint = accent
        )
        Spacer(modifier = Modifier.width(VoidDimens.rowSpacing))
        Column {
            Text(
                text = stringResource(R.string.private_space),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(if (isLocked) R.string.private_space_tap_to_unlock else R.string.private_space_tap_to_lock),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        Icon(
            imageVector = if (isLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
            contentDescription = null,
            tint = accent
        )
    }
}

// ── Private Space helpers moved to PrivateSpaceHelper ──

/**
 * Hides the keyboard as soon as the user scrolls the list, and closes the drawer when the user pulls
 * down past the top of the list: farther than [closePullPx], or released fast downward after pulling
 * at the top. A fling that only reaches the top on its own never closes it, because only a drag at
 * the top counts as a pull.
 */
internal class DrawerScrollConnection(
    private val closePullPx: Float,
    private val closeVelocityPx: Float,
    private val onUserScroll: () -> Unit,
    private val onClose: () -> Unit
) : NestedScrollConnection {
    private var pullPx = 0f

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput && available.y != 0f) onUserScroll()
        return Offset.Zero
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        // Down movement the list could not use: the list is at its top and the finger keeps pulling.
        if (source == NestedScrollSource.UserInput) {
            pullPx = if (available.y > 0f) pullPx + available.y else 0f
        }
        return Offset.Zero
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        val pulled = pullPx
        pullPx = 0f
        if (shouldClose(pulled, available.y, closePullPx, closeVelocityPx)) onClose()
        return Velocity.Zero
    }

    companion object {
        fun shouldClose(pulledPx: Float, releaseVelocityY: Float, closePullPx: Float, closeVelocityPx: Float): Boolean =
            pulledPx >= closePullPx || (pulledPx > 0f && releaseVelocityY >= closeVelocityPx)
    }
}
