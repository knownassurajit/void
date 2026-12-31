package com.knownassurajit.app.launcher.voidlauncher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.knownassurajit.app.launcher.voidlauncher.data.AppModel
import com.knownassurajit.app.launcher.voidlauncher.helper.FocusModeHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.LauncherCallbacksMonitor
import com.knownassurajit.app.launcher.voidlauncher.helper.NotificationService
import com.knownassurajit.app.launcher.voidlauncher.helper.PrivateSpaceHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.SystemPanelHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.getUserHandleFromString
import com.knownassurajit.app.launcher.voidlauncher.helper.openCalendar
import com.knownassurajit.app.launcher.voidlauncher.ui.gesture.homeSwipeGate
import com.knownassurajit.app.launcher.voidlauncher.ui.screen.AppDrawerScreen
import com.knownassurajit.app.launcher.voidlauncher.ui.screen.LauncherPagerShell
import com.knownassurajit.app.launcher.voidlauncher.ui.screen.NotesScreen
import com.knownassurajit.app.launcher.voidlauncher.ui.screen.NotificationSummaryScreen
import com.knownassurajit.app.launcher.voidlauncher.ui.screen.NotificationsScreen
import com.knownassurajit.app.launcher.voidlauncher.ui.screen.SettingsScreen
import com.knownassurajit.app.launcher.voidlauncher.ui.screen.WidgetsScreen
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.LocalContentSwipeToBack
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.NavMotion
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.NavPanel
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.NavRouteKind
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.PanelOrigin
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidAppTheme
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidDimens
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.rememberVoidMotionScheme
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.shouldPopPanel

import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import android.content.Context
import android.content.Intent

/** Real top system inset: status bar + cutout when visible, cutout only when hidden/Focus Mode. */
val LocalFixedStatusBarHeight = compositionLocalOf<Dp> { 0.dp }

class MainActivity : ComponentActivity() {
    private lateinit var launcherCallbacksMonitor: LauncherCallbacksMonitor

    private val viewModel: MainUiViewModel by viewModels()
    private val mainViewModel: MainViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            com.knownassurajit.app.launcher.voidlauncher.helper.AppCacheManager.initializeCache(this@MainActivity)
        }

        // Native LauncherApps.Callback + profile availability monitor on a dedicated HandlerThread.
        launcherCallbacksMonitor = LauncherCallbacksMonitor(
            context = this,
            onAppsChanged = {
                lifecycleScope.launch {
                    com.knownassurajit.app.launcher.voidlauncher.helper.AppCacheManager.syncCache(this@MainActivity)
                }
                lifecycleScope.launch {
                    com.knownassurajit.app.launcher.voidlauncher.helper.WidgetCacheManager.refresh(this@MainActivity)
                }
            },
            onProfilesChanged = {
                lifecycleScope.launch {
                    PrivateSpaceHelper.refreshState(
                        this@MainActivity,
                        com.knownassurajit.app.launcher.voidlauncher.data.Prefs.get(this@MainActivity),
                    )
                }
            },
        ).also { it.start() }

        enableEdgeToEdge()
        setContent {
            val navController = rememberNavController()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            VoidAppTheme(appFont = uiState.appFont) {
                val topInsetDp = if (uiState.showStatusBar) {
                    WindowInsets.statusBars.union(WindowInsets.displayCutout)
                        .asPaddingValues()
                        .calculateTopPadding()
                } else {
                    WindowInsets.displayCutout
                        .asPaddingValues()
                        .calculateTopPadding()
                }

                CompositionLocalProvider(LocalFixedStatusBarHeight provides topInsetDp) {
                val currentBackStackEntry by navController.currentBackStackEntryAsState()
                val notifications by NotificationService.notificationsState
                    .collectAsStateWithLifecycle(initialValue = emptyList())
                val currentRoute = currentBackStackEntry.routeKind()
                val allowTopEdgeNotificationExpansion =
                    uiState.showStatusBar && (currentRoute == NavRouteKind.Home)

                LaunchedEffect(uiState.showStatusBar) {
                    val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
                    if (uiState.showStatusBar) {
                        windowInsetsController.show(WindowInsetsCompat.Type.statusBars())
                        windowInsetsController.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
                    } else {
                        windowInsetsController.hide(WindowInsetsCompat.Type.statusBars())
                        windowInsetsController.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    }
                }

                val density = LocalDensity.current
                val motion = rememberVoidMotionScheme(uiState.animationSpeed)
                val predictiveBackEdgeMarginPx = with(density) { VoidDimens.predictiveBackEdgeMargin.toPx() }

                // Redirect straight to Home when Focus Mode activates (including scheduled starts)
                // or if a restricted route is ever entered/restored while Focus Mode is active.
                var previousFocusMode by remember { mutableStateOf<Boolean?>(null) }
                LaunchedEffect(uiState.focusModeEnabled, currentRoute) {
                    if (FocusModeHelper.shouldNavigateHomeForFocusMode(
                            previousFocusMode = previousFocusMode,
                            focusModeEnabled = uiState.focusModeEnabled,
                            currentRoute = currentRoute,
                        )
                    ) {
                        navController.popBackStack(HomeRoute, inclusive = false)
                    }
                    previousFocusMode = uiState.focusModeEnabled
                }

                // Settings writes its preferences straight to Prefs, so Home reads them again whenever
                // Settings is left: by its own back arrow, the Back key, TalkBack, a swipe or the
                // system back gesture (which no longer passes through a callback of the screen).
                LaunchedEffect(Unit) {
                    var previousRoute: NavRouteKind? = null
                    snapshotFlow { currentBackStackEntry.routeKind() }.collect { route ->
                        if (NavRouteKind.settingsClosed(previousRoute, route)) viewModel.refreshFromPrefs()
                        previousRoute = route
                    }
                }
                val leftRoute = NavRouteKind.forSwipeAction(uiState.leftSwipeAction)
                val rightRoute = NavRouteKind.forSwipeAction(uiState.rightSwipeAction)
                fun edgeOf(route: NavRouteKind?) = PanelOrigin.resolve(route, leftRoute, rightRoute)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (allowTopEdgeNotificationExpansion) {
                                Modifier.pointerInput(topInsetDp) {
                                    val topEdgePx = topInsetDp.toPx() * 1.5f
                                    awaitEachGesture {
                                        val down = awaitFirstDown(pass = PointerEventPass.Initial)
                                        if (down.position.y >= topEdgePx) {
                                            return@awaitEachGesture
                                        }
                                        var totalY = 0f
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            val change = event.changes.firstOrNull() ?: break
                                            totalY += change.position.y - change.previousPosition.y
                                            if (totalY > 120f) {
                                                SystemPanelHelper.expandNotifications(this@MainActivity)
                                                break
                                            }
                                            if (!change.pressed) break
                                        }
                                    }
                                }
                            } else {
                                Modifier
                            }
                        )
                ) {
                    CompositionLocalProvider(
                        LocalContentSwipeToBack provides uiState.contentSwipeToBack
                    ) {
                    // All four transitions are keyed on the PANEL, the screen opening or closing:
                    // targetState on a push, initialState on a pop. The screen under the panel
                    // plays exit/popEnter with the panel's edge so both layers move together.
                    NavHost(
                        navController = navController,
                        startDestination = HomeRoute,
                        enterTransition = { NavMotion.enter(edgeOf(targetState.routeKind()), motion) },
                        exitTransition = { NavMotion.exit(edgeOf(targetState.routeKind()), motion) },
                        popEnterTransition = { NavMotion.popEnter(edgeOf(initialState.routeKind()), motion) },
                        popExitTransition = { NavMotion.popExit(edgeOf(initialState.routeKind()), motion) },
                        // The system back gesture (Android 14+) plays the Material predictive-back
                        // animation for every route, and so does a Back key press that lasts longer
                        // than a frame (the platform starts the same predictive back for it, with
                        // the left edge, and the lambdas cannot tell them apart). API 26-33 and
                        // in-app pops (the back arrow, a swipe in a panel, TalkBack's Dismiss) play
                        // the pop pair above.
                        predictivePopEnterTransition = { NavMotion.predictivePopEnter(motion) },
                        predictivePopExitTransition = { swipeEdge ->
                            NavMotion.predictivePopExit(swipeEdge, motion, predictiveBackEdgeMarginPx)
                        }
                    ) {
                        composable<HomeRoute> { homeEntry ->
                            // What the navigation controller says about this entry, read here and
                            // not captured from the outer composition (the builder lambda of the graph
                            // is not necessarily called again for a destination that is composed):
                            // on top of the back stack, and resumed once no transition moves it any
                            // more. A swipe that starts while a panel is still leaving would stack a
                            // second panel on top.
                            val topEntry by navController.currentBackStackEntryFlow.collectAsState(navController.currentBackStackEntry)
                            val homeLifecycle by homeEntry.lifecycle.currentStateAsState()
                            val prefs = remember { com.knownassurajit.app.launcher.voidlauncher.data.Prefs.get(this@MainActivity) }
                            LauncherPagerShell(
                                state = uiState,
                                prefs = prefs,
                                baseSwipeGate = homeSwipeGate(
                                    isOnTop = topEntry?.id == homeEntry.id,
                                    isResumed = homeLifecycle.isAtLeast(Lifecycle.State.RESUMED)
                                ),
                                onOpenSettings = {
                                    if (!uiState.focusModeEnabled) {
                                        navController.navigate(SettingsRoute) { launchSingleTop = true }
                                    }
                                },
                                onOpenNotifications = {
                                    SystemPanelHelper.expandNotifications(this@MainActivity)
                                },
                                onOpenNotificationSummaryRoute = { navController.navigate(NotificationSummaryRoute) { launchSingleTop = true } },
                                onOpenWidgetsRoute = { navController.navigate(WidgetsRoute) { launchSingleTop = true } },
                                onOpenNotesRoute = { navController.navigate(NotesRoute) { launchSingleTop = true } },
                                onLaunchSwipeApp = { packageName, enterFrom ->
                                    mainViewModel.launchSwipeApp(packageName, enterFrom)
                                },
                                onAppClick = { app -> launchHomeApp(app) },
                                onClockClick = { mainViewModel.setDefaultClockApp() },
                                onDateClick = { openCalendar(this@MainActivity) },
                                onHomeAppsChanged = { viewModel.refreshFromPrefs() },
                                drawerContent = { onDrawerBack, onDrawerSettings, onDrawerWidgets ->
                                    AppDrawerScreen(
                                        onBack = onDrawerBack,
                                        onAppClick = { app ->
                                            mainViewModel.selectedApp(app, com.knownassurajit.app.launcher.voidlauncher.data.Constants.FLAG_LAUNCH_APP)
                                        },
                                        onOpenSettings = onDrawerSettings,
                                        onOpenWidgets = onDrawerWidgets,
                                        privateSpacePlacement = uiState.privateSpacePlacement,
                                    )
                                },
                            )
                        }
                    composable<AppDrawerRoute> { backStackEntry ->
                        NavPanel(edgeOf(NavRouteKind.AppDrawer)) {
                            AppDrawerScreen(
                                onBack = { navController.popPanel(backStackEntry) },
                                onAppClick = { app ->
                                    mainViewModel.selectedApp(app, com.knownassurajit.app.launcher.voidlauncher.data.Constants.FLAG_LAUNCH_APP)
                                },
                                onOpenSettings = {
                                    if (!uiState.focusModeEnabled) {
                                        navController.navigate(SettingsRoute) { launchSingleTop = true }
                                    }
                                },
                                onOpenWidgets = { navController.navigate(WidgetsRoute) { launchSingleTop = true } },
                                privateSpacePlacement = uiState.privateSpacePlacement
                            )
                        }
                    }
                    composable<SettingsRoute> { backStackEntry ->
                        NavPanel(edgeOf(NavRouteKind.Settings)) {
                            SettingsScreen(
                                onBack = { navController.popPanel(backStackEntry) },
                                onEnterFocusMode = {
                                    // Clear AppDrawer + Settings so Focus Mode starts directly on Home.
                                    navController.popBackStack(HomeRoute, inclusive = false)
                                }
                            )
                        }
                    }
                    composable<NotificationPanelRoute> { backStackEntry ->
                        NavPanel(edgeOf(NavRouteKind.NotificationPanel)) {
                            NotificationsScreen(
                                notifications = notifications,
                                onBack = { navController.popPanel(backStackEntry) }
                            )
                        }
                    }
                    composable<NotificationSummaryRoute> { backStackEntry ->
                        NavPanel(edgeOf(NavRouteKind.NotificationSummary)) {
                            NotificationSummaryScreen(
                                onBack = { navController.popPanel(backStackEntry) }
                            )
                        }
                    }
                    composable<WidgetsRoute> { backStackEntry ->
                        NavPanel(edgeOf(NavRouteKind.Widgets)) {
                            WidgetsScreen(
                                onBack = { navController.popPanel(backStackEntry) }
                            )
                        }
                    }
                    composable<NotesRoute> { backStackEntry ->
                        NavPanel(edgeOf(NavRouteKind.Notes)) {
                            NotesScreen(onBack = { navController.popPanel(backStackEntry) })
                        }
                    }
                    }
                    }
                }
            } // end CompositionLocalProvider
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshFromPrefs()
        viewModel.refreshScreenTime(force = true)
        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            com.knownassurajit.app.launcher.voidlauncher.helper.FocusModeScheduler.syncAndSchedule(this@MainActivity)
        }
        lifecycleScope.launch { com.knownassurajit.app.launcher.voidlauncher.helper.AppCacheManager.syncCache(this@MainActivity) }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::launcherCallbacksMonitor.isInitialized) {
            launcherCallbacksMonitor.stop()
        }
    }

    private fun launchHomeApp(app: HomeApp) {
        val userHandle = getUserHandleFromString(this, app.userString)
        val appModel = if (app.isShortcut) {
            AppModel.PinnedShortcut(
                appLabel = app.label,
                key = null,
                appPackage = app.packageName,
                shortcutId = app.shortcutId,
                user = userHandle
            )
        } else {
            AppModel.App(
                appLabel = app.label,
                key = null,
                appPackage = app.packageName,
                activityClassName = app.activityClassName,
                user = userHandle
            )
        }
        mainViewModel.selectedApp(appModel, com.knownassurajit.app.launcher.voidlauncher.data.Constants.FLAG_LAUNCH_APP)
    }

}

/**
 * Closes [panel], the screen the dismiss came from. The panel stays on screen and touchable while
 * its exit animation plays, so a second dismiss can arrive after the screen below it is already
 * the top entry; popping then would remove that screen too (or Home, leaving the `NavHost`
 * empty). It pops only while [panel] is the top entry and a screen is left under it.
 */
private fun NavController.popPanel(panel: NavBackStackEntry) {
    if (shouldPopPanel(panelIsTop = currentBackStackEntry == panel, hasEntryBelow = previousBackStackEntry != null)) {
        popBackStack()
    }
}

private fun NavBackStackEntry?.routeKind(): NavRouteKind? {
    val destination = this?.destination ?: return null
    return when {
        destination.hasRoute<HomeRoute>() -> NavRouteKind.Home
        destination.hasRoute<AppDrawerRoute>() -> NavRouteKind.AppDrawer
        destination.hasRoute<SettingsRoute>() -> NavRouteKind.Settings
        destination.hasRoute<NotificationPanelRoute>() -> NavRouteKind.NotificationPanel
        destination.hasRoute<NotificationSummaryRoute>() -> NavRouteKind.NotificationSummary
        destination.hasRoute<WidgetsRoute>() -> NavRouteKind.Widgets
        destination.hasRoute<NotesRoute>() -> NavRouteKind.Notes
        else -> null
    }
}
