package com.knownassurajit.app.launcher.voidlauncher.ui.screen

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Velocity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.knownassurajit.app.launcher.voidlauncher.LocalFixedStatusBarHeight
import com.knownassurajit.app.launcher.voidlauncher.R
import com.knownassurajit.app.launcher.voidlauncher.data.AppModel
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs
import com.knownassurajit.app.launcher.voidlauncher.helper.FeatureAvailability
import com.knownassurajit.app.launcher.voidlauncher.helper.PrivateSpaceHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.ScreenTimeMath
import com.knownassurajit.app.launcher.voidlauncher.helper.ToggleOutcome
import com.knownassurajit.app.launcher.voidlauncher.helper.showToast
import com.knownassurajit.app.launcher.voidlauncher.ui.components.PrivateSpaceControls
import com.knownassurajit.app.launcher.voidlauncher.ui.components.PrivateSpaceHeader
import com.knownassurajit.app.launcher.voidlauncher.ui.components.VoidSearchField
import com.knownassurajit.app.launcher.voidlauncher.ui.components.VoidSectionDivider
import com.knownassurajit.app.launcher.voidlauncher.ui.components.privateSpaceColors
import com.knownassurajit.app.launcher.voidlauncher.ui.components.screenBackSwipe
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.HomeColor
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.LocalPanelSettled
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidAppTheme
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidDimens
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun AppDrawerScreen(
    onBack: () -> Unit,
    onAppClick: (AppModel) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    privateSpacePlacement: String = Prefs.PrivateSpacePlacement.BOTTOM,
    showAppScreenTime: Boolean = false,
    viewModel: AppDrawerViewModel = viewModel(),
) {
    val context = LocalContext.current
    val prefs = remember(context) { Prefs.get(context) }
    val scope = rememberCoroutineScope()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val groupedApps by viewModel.groupedApps.collectAsStateWithLifecycle()
    val drawerPrefs by viewModel.drawerPrefs.collectAsStateWithLifecycle()
    val usage by viewModel.usage.collectAsStateWithLifecycle()

    // Only apps of this user have usage in our figures; a Private Space or work app of the same package has its own.
    val ownUser = remember { Process.myUserHandle() }
    val panelSettled by LocalPanelSettled.current
    val privateApps = remember { mutableStateListOf<AppModel>() }
    var isPrivateSpaceLocked by remember { mutableStateOf(true) }
    var hasPrivateSpace by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    val privateSpaceAvailable = remember(context) { FeatureAvailability.isPrivateSpaceAvailable(context) }
    val privateSpaceActive = privateSpaceAvailable && drawerPrefs.privateSpaceEnabled
    var refreshJob by remember { mutableStateOf<Job?>(null) }
    var toggleJob by remember { mutableStateOf<Job?>(null) }

    val refreshPrivateSpace: () -> Unit =
        remember(context, prefs, scope) {
            {
                refreshJob?.cancel()
                refreshJob =
                    scope.launch {
                        val locked =
                            if (PrivateSpaceHelper.isEnabled(context, prefs)) {
                                PrivateSpaceHelper.queryLocked(context)
                            } else {
                                null
                            }
                        val apps =
                            if (locked == false) {
                                PrivateSpaceHelper.loadPrivateSpaceApps(context, prefs)
                            } else {
                                emptyList()
                            }
                        hasPrivateSpace = locked != null
                        isPrivateSpaceLocked = locked ?: true
                        privateApps.clear()
                        privateApps.addAll(apps)
                    }
            }
        }

    val onTogglePrivateSpace: () -> Unit =
        remember(context, scope, refreshPrivateSpace) {
            {
                if (toggleJob?.isActive != true) {
                    toggleJob =
                        scope.launch {
                            val outcome =
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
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

    LaunchedEffect(Unit) { refreshPrivateSpace() }

    LaunchedEffect(showAppScreenTime) { viewModel.refreshUsage(showAppScreenTime) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshPrefs()
        refreshPrivateSpace()
        viewModel.refreshUsage(showAppScreenTime)
    }

    DisposableEffect(privateSpaceActive) {
        if (!privateSpaceActive || Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            return@DisposableEffect onDispose {}
        }
        val receiver =
            object : BroadcastReceiver() {
                override fun onReceive(
                    ctx: Context?,
                    intent: Intent?,
                ) {
                    refreshPrivateSpace()
                }
            }
        val filter =
            IntentFilter().apply {
                addAction(Intent.ACTION_PROFILE_AVAILABLE)
                addAction(Intent.ACTION_PROFILE_UNAVAILABLE)
                addAction(Intent.ACTION_PROFILE_ACCESSIBLE)
                addAction(Intent.ACTION_PROFILE_INACCESSIBLE)
                addAction(Intent.ACTION_PROFILE_ADDED)
                addAction(Intent.ACTION_PROFILE_REMOVED)
            }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
                // Already unregistered
            }
        }
    }

    val privateInSearchBar = privateSpacePlacement == Prefs.PrivateSpacePlacement.SEARCH_BAR
    val filteredPrivateApps by remember {
        derivedStateOf { filterPrivateApps(privateApps.toList(), searchQuery) }
    }
    val privateSettingsEntry by remember {
        derivedStateOf { privateApps.firstOrNull { PrivateSpaceHelper.isAddEntry(it) } }
    }
    val showPrivateSpaceInSearch by remember {
        derivedStateOf {
            hasPrivateSpace &&
                searchQuery.isNotBlank() &&
                "private space".contains(searchQuery, ignoreCase = true)
        }
    }
    val hasPrivateSpaceSettings by remember {
        derivedStateOf { privateSettingsEntry != null || PrivateSpaceHelper.isPrivateSpaceSupported(context) }
    }
    val onOpenPrivateSpaceSettings: () -> Unit =
        remember(context, onAppClick) {
            {
                val entry = privateSettingsEntry
                if (entry != null) {
                    onAppClick(entry)
                } else {
                    try {
                        context.startActivity(
                            Intent("android.settings.PRIVATE_SPACE_SETTINGS").apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            },
                        )
                    } catch (_: Exception) {
                        try {
                            context.startActivity(
                                Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                },
                            )
                        } catch (_: Exception) {
                        }
                    }
                }
            }
        }

    LaunchedEffect(panelSettled, drawerPrefs.autoShowKeyboard) {
        if (!panelSettled || !drawerPrefs.autoShowKeyboard) return@LaunchedEffect
        try {
            focusRequester.requestFocus()
        } catch (_: IllegalStateException) {
            // FocusRequester not ready — degrade silently
        } catch (_: Exception) {
            // Ignore soft-keyboard focus failures
        }
    }

    AppDrawerContent(
        searchQuery = searchQuery,
        onSearchQueryChange = viewModel::updateSearchQuery,
        groupedApps = groupedApps,
        drawerPrefs = drawerPrefs,
        showPrivateSpaceInSearch = showPrivateSpaceInSearch,
        isPrivateSpaceLocked = isPrivateSpaceLocked,
        hasPrivateSpace = hasPrivateSpace,
        filteredPrivateApps = filteredPrivateApps,
        hasPrivateSpaceSettings = hasPrivateSpaceSettings,
        showBottomPrivateHeader = !privateInSearchBar,
        showControlsInSearchBar = privateInSearchBar && hasPrivateSpace && drawerPrefs.privateSpaceEnabled,
        usage = usage,
        ownUser = ownUser,
        focusRequester = focusRequester,
        onBack = onBack,
        onAppClick = onAppClick,
        onOpenSettings = onOpenSettings,
        onTogglePrivateSpace = onTogglePrivateSpace,
        onOpenPrivateSpaceSettings = onOpenPrivateSpaceSettings,
    )
}

@Composable
internal fun AppDrawerContent(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    groupedApps: ImmutableMap<String, ImmutableList<AppModel>>,
    drawerPrefs: AppDrawerPrefsState,
    showPrivateSpaceInSearch: Boolean = false,
    isPrivateSpaceLocked: Boolean = true,
    hasPrivateSpace: Boolean = false,
    filteredPrivateApps: ImmutableList<AppModel> = persistentListOf(),
    hasPrivateSpaceSettings: Boolean = false,
    showBottomPrivateHeader: Boolean = true,
    showControlsInSearchBar: Boolean = false,
    usage: ImmutableMap<String, Long> = persistentMapOf(),
    ownUser: UserHandle = remember { Process.myUserHandle() },
    focusRequester: FocusRequester = remember { FocusRequester() },
    onBack: () -> Unit = {},
    onAppClick: (AppModel) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onTogglePrivateSpace: () -> Unit = {},
    onOpenPrivateSpaceSettings: () -> Unit = {},
) {
    val listState = rememberLazyListState()
    val showStickyDivider by remember { derivedStateOf { listState.canScrollBackward } }
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(top = LocalFixedStatusBarHeight.current)
                .navigationBarsPadding()
                .imePadding()
                .screenBackSwipe(onBack),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AppDrawerSearchBar(
                searchQuery = searchQuery,
                onSearchQueryChange = onSearchQueryChange,
                focusRequester = focusRequester,
                onOpenSettings = onOpenSettings,
                showPrivateSpaceControls = showControlsInSearchBar,
                isPrivateSpaceLocked = isPrivateSpaceLocked,
                onTogglePrivateSpace = onTogglePrivateSpace,
                hasPrivateSpaceSettings = hasPrivateSpaceSettings,
                onOpenPrivateSpaceSettings = onOpenPrivateSpaceSettings,
                privateIconColor = drawerPrefs.privateSpaceIconColor,
                showStickyDivider = showStickyDivider,
            )

            AppDrawerAppList(
                listState = listState,
                groupedApps = groupedApps,
                showAlphabetCategories = drawerPrefs.showAlphabetCategories,
                showPrivateSpaceInSearch = showPrivateSpaceInSearch,
                isPrivateSpaceLocked = isPrivateSpaceLocked,
                hasPrivateSpace = hasPrivateSpace,
                filteredPrivateApps = filteredPrivateApps,
                hasPrivateSpaceSettings = hasPrivateSpaceSettings,
                privateSpaceEnabled = drawerPrefs.privateSpaceEnabled,
                appDrawerTextSizeScale = drawerPrefs.appDrawerTextSizeScale,
                showBottomPrivateHeader = showBottomPrivateHeader,
                usage = usage,
                ownUser = ownUser,
                onAppClick = onAppClick,
                onTogglePrivateSpace = onTogglePrivateSpace,
                onOpenPrivateSpaceSettings = onOpenPrivateSpaceSettings,
                privateIconColor = drawerPrefs.privateSpaceIconColor,
                onCloseByPull = onBack,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
    privateIconColor: HomeColor,
    showStickyDivider: Boolean,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    // The Settings button draws its glyph inset in its target: less end padding puts the glyph
                    // on the same edge as the list below.
                    .padding(
                        start = VoidDimens.screenPadding,
                        end = VoidDimens.screenPadding - VoidDimens.iconButtonGlyphInset,
                        top = VoidDimens.rowSpacing + VoidDimens.compactSpacing,
                        bottom = VoidDimens.rowSpacing + VoidDimens.compactSpacing,
                    ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VoidSearchField(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                hint = stringResource(R.string.search),
                modifier =
                    Modifier
                        .weight(1f)
                        .focusRequester(focusRequester),
                leadingIconDescription = stringResource(R.string.search),
                clearDescription = stringResource(R.string.font_search_clear),
            )
            if (showPrivateSpaceControls) {
                Spacer(modifier = Modifier.width(VoidDimens.widgetPickerRowGap))
                PrivateSpaceControls(
                    isLocked = isPrivateSpaceLocked,
                    hasSettings = hasPrivateSpaceSettings,
                    onToggle = onTogglePrivateSpace,
                    onOpenSettings = onOpenPrivateSpaceSettings,
                    iconColor = privateIconColor,
                )
            } else {
                Spacer(modifier = Modifier.width(VoidDimens.compactSpacing))
            }
            IconButton(
                onClick = onOpenSettings,
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.settings),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (showStickyDivider) {
            VoidSectionDivider(modifier = Modifier.padding(horizontal = VoidDimens.screenPadding))
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ColumnScope.AppDrawerAppList(
    listState: LazyListState,
    groupedApps: ImmutableMap<String, ImmutableList<AppModel>>,
    showAlphabetCategories: Boolean,
    showPrivateSpaceInSearch: Boolean,
    isPrivateSpaceLocked: Boolean,
    hasPrivateSpace: Boolean,
    filteredPrivateApps: ImmutableList<AppModel>,
    hasPrivateSpaceSettings: Boolean,
    privateSpaceEnabled: Boolean,
    appDrawerTextSizeScale: Float,
    showBottomPrivateHeader: Boolean,
    usage: ImmutableMap<String, Long>,
    ownUser: UserHandle,
    onAppClick: (AppModel) -> Unit,
    onTogglePrivateSpace: () -> Unit,
    onOpenPrivateSpaceSettings: () -> Unit,
    privateIconColor: HomeColor,
    onCloseByPull: () -> Unit,
) {
    val showPrivateSection = privateSpaceEnabled && hasPrivateSpace
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val closeLatest = rememberUpdatedState(onCloseByPull)
    val scrollConnection =
        remember(density) {
            DrawerScrollConnection(
                closePullPx = with(density) { VoidDimens.drawerClosePull.toPx() },
                closeVelocityPx = with(density) { VoidDimens.drawerCloseVelocity.toPx() },
                onUserScroll = {
                    // Scrolling means browsing, not typing: the keyboard goes away even when it opened by itself.
                    keyboard?.hide()
                    focusManager.clearFocus()
                },
                onClose = { closeLatest.value() },
            )
        }

    LazyColumn(
        state = listState,
        modifier =
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .nestedScroll(scrollConnection)
                .padding(horizontal = VoidDimens.screenPadding),
    ) {
        if (showPrivateSpaceInSearch) {
            item(key = "private_search_result", contentType = "private_search") {
                AppDrawerPrivateSpaceSearchRow(
                    isLocked = isPrivateSpaceLocked,
                    iconColor = privateIconColor,
                    onClick = onTogglePrivateSpace,
                )
            }
        }

        groupedApps.forEach { (letter, apps) ->
            if (showAlphabetCategories) {
                item(key = "header_$letter", contentType = "letter_header") {
                    // A heading, so a screen reader can jump letter by letter through a long list.
                    Text(
                        text = letter,
                        style = MaterialTheme.typography.labelMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier =
                            Modifier
                                .padding(
                                    top = VoidDimens.sectionSpacing + VoidDimens.rowSpacing,
                                    bottom = VoidDimens.compactSpacing,
                                ).semantics { heading() },
                    )
                }
            }
            val rowKeys = disambiguateAppKeys(apps, prefix = "drawer_$letter")
            itemsIndexed(
                items = apps,
                key = { index, _ -> rowKeys[index] },
                contentType = { _, _ -> "app_row" },
            ) { _, app ->
                AppDrawerItem(
                    app = app,
                    textSizeScale = appDrawerTextSizeScale,
                    usageLabel = usageLabelFor(app, usage, ownUser),
                    onClick = { onAppClick(app) },
                )
            }
        }

        if (showPrivateSection) {
            // Bottom placement: the header carries the controls. Search-bar placement: the controls sit
            // next to the search field and the header only labels the private apps while they show.
            if (showBottomPrivateHeader || !isPrivateSpaceLocked) {
                item(key = "private_spacer", contentType = "private_spacer") {
                    Spacer(modifier = Modifier.height(VoidDimens.sectionSpacing))
                }
                item(key = "private_header", contentType = "private_header") {
                    PrivateSpaceHeader(
                        iconColor = privateIconColor,
                        controls =
                            if (showBottomPrivateHeader) {
                                {
                                    PrivateSpaceControls(
                                        isLocked = isPrivateSpaceLocked,
                                        hasSettings = hasPrivateSpaceSettings,
                                        onToggle = onTogglePrivateSpace,
                                        onOpenSettings = onOpenPrivateSpaceSettings,
                                        iconColor = privateIconColor,
                                    )
                                }
                            } else {
                                null
                            },
                    )
                }
            }
            if (!isPrivateSpaceLocked) {
                val privateKeys = disambiguateAppKeys(filteredPrivateApps, prefix = "private")
                itemsIndexed(
                    items = filteredPrivateApps,
                    key = { index, _ -> privateKeys[index] },
                    contentType = { _, _ -> "private_app_row" },
                ) { _, app ->
                    AppDrawerItem(
                        app = app,
                        textSizeScale = appDrawerTextSizeScale,
                        isPrivate = true,
                        privateIconColor = privateIconColor,
                        onClick = { onAppClick(app) },
                    )
                }
            }
        }
    }
}

/**
 * What to show next to [app]: today's usage when the library shows usage at all (it hands over a
 * non-empty [usage]) and the app is a plain app of the current user. Pinned shortcuts are not apps
 * and an app of another profile has usage this launcher cannot read, so both show nothing.
 */
internal fun usageLabelFor(
    app: AppModel,
    usage: Map<String, Long>,
    ownUser: UserHandle,
): String? {
    if (usage.isEmpty() || app !is AppModel.App || app.user != ownUser) return null
    return ScreenTimeMath.appLabel(usage[app.appPackage] ?: 0L)
}

@Composable
private fun AppDrawerItem(
    app: AppModel,
    textSizeScale: Float,
    usageLabel: String? = null,
    isPrivate: Boolean = false,
    privateIconColor: HomeColor = HomeColor.Default,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                // At least a touch target tall even at the smallest app-library text size.
                .heightIn(min = VoidDimens.minTouchTarget)
                .clickable(onClick = onClick)
                .padding(vertical = VoidDimens.drawerRowPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The usage sits right after the title; only the title gives way (it ends in an ellipsis) when the row is full.
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = app.appLabel,
                style =
                    MaterialTheme.typography.bodyLarge.copy(
                        fontSize = MaterialTheme.typography.bodyLarge.fontSize * textSizeScale,
                    ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (usageLabel != null) {
                val spoken = stringResource(R.string.drawer_usage_today, usageLabel)
                Text(
                    text = usageLabel,
                    style =
                        MaterialTheme.typography.labelMedium.copy(
                            fontSize = MaterialTheme.typography.labelMedium.fontSize * textSizeScale,
                        ),
                    // Small text: the full variant color, never a transparent one, keeps it at a readable contrast.
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier =
                        Modifier
                            .padding(start = VoidDimens.rowSpacing)
                            .semantics { contentDescription = spoken },
                )
            }
        }
        if (isPrivate) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = stringResource(R.string.private_app),
                tint = privateSpaceColors(privateIconColor).accent,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppDrawerPrivateSpaceSearchRow(
    isLocked: Boolean,
    iconColor: HomeColor,
    onClick: () -> Unit,
) {
    val accent = privateSpaceColors(iconColor).accent
    ListItem(
        onClick = onClick,
        shapes = ListItemDefaults.shapes(shape = MaterialTheme.shapes.largeIncreased),
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        leadingContent = {
            Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = null,
                tint = accent,
            )
        },
        supportingContent = {
            Text(
                text = stringResource(if (isLocked) R.string.private_space_tap_to_unlock else R.string.private_space_tap_to_lock),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        trailingContent = {
            Icon(
                imageVector = if (isLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                contentDescription = null,
                tint = accent,
            )
        },
        modifier = Modifier.padding(vertical = VoidDimens.rowSpacing),
    ) {
        Text(
            text = stringResource(R.string.private_space),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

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
    private val onClose: () -> Unit,
) : NestedScrollConnection {
    private var pullPx = 0f

    override fun onPreScroll(
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        if (source == NestedScrollSource.UserInput && available.y != 0f) onUserScroll()
        return Offset.Zero
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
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
        fun shouldClose(
            pulledPx: Float,
            releaseVelocityY: Float,
            closePullPx: Float,
            closeVelocityPx: Float,
        ): Boolean = pulledPx >= closePullPx || (pulledPx > 0f && releaseVelocityY >= closeVelocityPx)
    }
}

// ── Previews ──

private fun previewGroupedApps(user: UserHandle): ImmutableMap<String, ImmutableList<AppModel>> =
    persistentMapOf(
        "B" to persistentListOf(AppModel.App("Browser", null, "com.android.browser", null, user = user)),
        "C" to
            persistentListOf(
                AppModel.App("Calculator", null, "com.android.calculator2", null, user = user),
                AppModel.App("Camera", null, "com.android.camera", null, user = user),
            ),
        "M" to persistentListOf(AppModel.App("Messages", null, "com.android.messaging", null, user = user)),
        "P" to persistentListOf(AppModel.App("Phone", null, "com.android.dialer", null, user = user)),
    )

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun AppDrawerWithoutPrivateSpacePreview() {
    val user = Process.myUserHandle()
    VoidAppTheme(dynamicColor = false) {
        AppDrawerContent(
            searchQuery = "",
            onSearchQueryChange = {},
            groupedApps = previewGroupedApps(user),
            drawerPrefs = AppDrawerPrefsState(),
            hasPrivateSpace = false,
            ownUser = user,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun AppDrawerWithPrivateSpacePreview() {
    val user = Process.myUserHandle()
    VoidAppTheme(dynamicColor = false) {
        AppDrawerContent(
            searchQuery = "",
            onSearchQueryChange = {},
            groupedApps = previewGroupedApps(user),
            drawerPrefs = AppDrawerPrefsState(privateSpaceEnabled = true),
            hasPrivateSpace = true,
            isPrivateSpaceLocked = false,
            filteredPrivateApps =
                persistentListOf(
                    AppModel.App("Vault Notes", null, "com.example.vault", null, user = user),
                ),
            hasPrivateSpaceSettings = true,
            showBottomPrivateHeader = true,
            ownUser = user,
        )
    }
}
