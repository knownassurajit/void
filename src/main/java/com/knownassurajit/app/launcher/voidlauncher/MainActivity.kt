package com.knownassurajit.app.launcher.voidlauncher

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.WindowInsets
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.knownassurajit.app.launcher.voidlauncher.data.AppModel
import com.knownassurajit.app.launcher.voidlauncher.helper.AppCacheManager
import com.knownassurajit.app.launcher.voidlauncher.helper.LibraryUpdateScheduler
import com.knownassurajit.app.launcher.voidlauncher.helper.NotificationService
import com.knownassurajit.app.launcher.voidlauncher.helper.WidgetHostHolder
import com.knownassurajit.app.launcher.voidlauncher.helper.getUserHandleFromString
import com.knownassurajit.app.launcher.voidlauncher.helper.openCalendar
import com.knownassurajit.app.launcher.voidlauncher.ui.gesture.homeSwipeGate
import com.knownassurajit.app.launcher.voidlauncher.ui.screen.AppDrawerScreen
import com.knownassurajit.app.launcher.voidlauncher.ui.screen.HomeScreen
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Best-effort access to the hidden `StatusBarManager.expandNotificationsPanel` method.
 * The class and method are on Android's non-SDK greylist and may be blocked on
 * `targetSdk` 28+. We cache the result of the first lookup so we don't repeatedly
 * pay the reflection cost — and so a single failure permanently disables the path
 * instead of spamming the log on every gesture.
 */
private object StatusBarPanelOpener {
    private const val TAG = "StatusBarPanelOpener"

    @Volatile private var resolved = false

    @Volatile private var method: java.lang.reflect.Method? = null

    fun expandNotificationsPanel(context: Context) {
        if (!resolved) {
            synchronized(this) {
                if (!resolved) {
                    method =
                        try {
                            @Suppress("PrivateApi")
                            Class
                                .forName("android.app.StatusBarManager")
                                .getMethod("expandNotificationsPanel")
                        } catch (t: Throwable) {
                            Log.w(TAG, "StatusBarManager.expandNotificationsPanel unavailable: ${t.javaClass.simpleName}")
                            null
                        }
                    resolved = true
                }
            }
        }
        val m = method ?: return
        try {
            m.invoke(context.getSystemService("statusbar"))
        } catch (t: Throwable) {
            Log.w(TAG, "expandNotificationsPanel invoke failed: ${t.javaClass.simpleName}")
        }
    }
}

/** Physical status bar height, available to all screens regardless of bar visibility. */
val LocalFixedStatusBarHeight = compositionLocalOf<Dp> { 24.dp }

/** How long after launch the pinned widgets are built in the background: Home has drawn and settled by then. */
private const val WIDGET_PREWARM_DELAY_MS = 1_500L

class MainActivity : ComponentActivity() {
    private val appReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context?,
                intent: Intent?,
            ) {
                val ctx = context ?: return
                if (intent?.action == Intent.ACTION_PACKAGE_CHANGED || intent?.action == Intent.ACTION_PACKAGE_REMOVED) {
                    NotificationService.invalidateAppLabelCache(intent.data?.schemeSpecificPart)
                }
                AppCacheManager.markDirty()
                lifecycleScope.launch { AppCacheManager.syncCache(ctx) }
            }
        }

    private val viewModel: MainUiViewModel by viewModels()
    private val mainViewModel: MainViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            AppCacheManager.initializeCache(this@MainActivity)
        }
        lifecycleScope.launch(Dispatchers.Default) {
            LibraryUpdateScheduler.scheduleWeekly(this@MainActivity)
        }

        val pkgFilter =
            IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addAction(Intent.ACTION_PACKAGE_CHANGED)
                addDataScheme("package")
            }
        // Registered once (it used to be registered twice, so every package change synced the cache twice).
        // Package broadcasts come from the system, which still reaches a non-exported receiver.
        androidx.core.content.ContextCompat.registerReceiver(
            this,
            appReceiver,
            pkgFilter,
            androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        enableEdgeToEdge()
        val statusBarHeightDp = resolveStatusBarHeightDp()
        // Widgets are built once and kept while this activity lives (WidgetHostHolder). Build the pinned
        // ones while Home is idle after launch, so the first open of Widgets shows them at once.
        lifecycleScope.launch {
            delay(WIDGET_PREWARM_DELAY_MS)
            WidgetHostHolder.prewarm(this@MainActivity)
        }
        setContent {
            val navController = rememberNavController()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            VoidAppTheme(appFont = uiState.appFont, animationSpeed = uiState.animationSpeed) {
                val density = LocalDensity.current

                CompositionLocalProvider(LocalFixedStatusBarHeight provides statusBarHeightDp) {
                    val currentBackStackEntry by navController.currentBackStackEntryAsState()
                    val allowTopEdgeNotificationExpansion by remember(uiState.showStatusBar) {
                        derivedStateOf {
                            uiState.showStatusBar && currentBackStackEntry.routeKind() == NavRouteKind.Home
                        }
                    }

                    LaunchedEffect(uiState.showStatusBar) {
                        val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
                        if (uiState.showStatusBar) {
                            windowInsetsController.show(WindowInsetsCompat.Type.statusBars())
                            windowInsetsController.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
                        } else {
                            windowInsetsController.hide(WindowInsetsCompat.Type.statusBars())
                            windowInsetsController.systemBarsBehavior =
                                androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        }
                    }

                    val motion = rememberVoidMotionScheme(uiState.animationSpeed)
                    val predictiveBackEdgeMarginPx = with(density) { VoidDimens.predictiveBackEdgeMargin.toPx() }

                    // Settings writes its preferences straight to Prefs, so Home reads them again whenever
                    // Settings is left: by its own back arrow, the Back key, TalkBack, a swipe or the
                    // system back gesture (which no longer passes through a callback of the screen).
                    LaunchedEffect(Unit) {
                        var previousRoute: NavRouteKind? = null
                        navController.currentBackStackEntryFlow.collect { entry ->
                            val route = entry.routeKind()
                            if (NavRouteKind.settingsClosed(previousRoute, route)) viewModel.refreshFromPrefs()
                            previousRoute = route
                        }
                    }
                    val leftRoute = NavRouteKind.forSwipeAction(uiState.leftSwipeAction)
                    val rightRoute = NavRouteKind.forSwipeAction(uiState.rightSwipeAction)

                    fun edgeOf(route: NavRouteKind?) = PanelOrigin.resolve(route, leftRoute, rightRoute)

                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .then(
                                    if (allowTopEdgeNotificationExpansion) {
                                        Modifier.pointerInput(statusBarHeightDp) {
                                            val topEdgePx = statusBarHeightDp.toPx() * 1.5f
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
                                                        StatusBarPanelOpener.expandNotificationsPanel(this@MainActivity)
                                                        break
                                                    }
                                                    if (!change.pressed) break
                                                }
                                            }
                                        }
                                    } else {
                                        Modifier
                                    },
                                ),
                    ) {
                        CompositionLocalProvider(
                            LocalContentSwipeToBack provides uiState.contentSwipeToBack,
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
                                },
                            ) {
                                composable<HomeRoute> { homeEntry ->
                                    // What the navigation controller says about this entry, read here and
                                    // not captured from the outer composition (the builder lambda of the graph
                                    // is not necessarily called again for a destination that is composed):
                                    // on top of the back stack, and resumed once no transition moves it any
                                    // more. A swipe that starts while a panel is still leaving would stack a
                                    // second panel on top.
                                    val topEntry by navController.currentBackStackEntryFlow
                                        .collectAsStateWithLifecycle(navController.currentBackStackEntry)
                                    val homeLifecycle by homeEntry.lifecycle.currentStateAsState()
                                    HomeScreen(
                                        state = uiState,
                                        clockStateFlow = viewModel.clockState,
                                        swipeGate =
                                            homeSwipeGate(
                                                isOnTop = topEntry?.id == homeEntry.id,
                                                isResumed = homeLifecycle.isAtLeast(Lifecycle.State.RESUMED),
                                            ),
                                        onOpenApps = { navController.navigate(AppDrawerRoute) { launchSingleTop = true } },
                                        onOpenSettings = { navController.navigate(SettingsRoute) { launchSingleTop = true } },
                                        onOpenNotifications = {
                                            StatusBarPanelOpener.expandNotificationsPanel(this@MainActivity)
                                        },
                                        onOpenNotificationSummary = {
                                            navController.navigate(NotificationSummaryRoute) {
                                                launchSingleTop =
                                                    true
                                            }
                                        },
                                        onOpenWidgets = { navController.navigate(WidgetsRoute) { launchSingleTop = true } },
                                        onOpenNotes = { navController.navigate(NotesRoute) { launchSingleTop = true } },
                                        onLaunchSwipeApp = { packageName, enterFrom ->
                                            mainViewModel.launchSwipeApp(packageName, enterFrom)
                                        },
                                        onAppClick = { app -> launchHomeApp(app) },
                                        onClockClick = { mainViewModel.setDefaultClockApp() },
                                        onDateClick = { openCalendar(this@MainActivity) },
                                        onHomeAppsChanged = { viewModel.refreshFromPrefs() },
                                    )
                                }
                                composable<AppDrawerRoute> { backStackEntry ->
                                    NavPanel(edgeOf(NavRouteKind.AppDrawer)) {
                                        AppDrawerScreen(
                                            onBack = { navController.popPanel(backStackEntry) },
                                            onAppClick = { app ->
                                                mainViewModel.selectedApp(
                                                    app,
                                                    com.knownassurajit.app.launcher.voidlauncher.data.Constants.FLAG_LAUNCH_APP,
                                                )
                                            },
                                            onOpenSettings = { navController.navigate(SettingsRoute) { launchSingleTop = true } },
                                            privateSpacePlacement = uiState.privateSpacePlacement,
                                            // Per-app usage is part of screen time: it follows the Home switch as well as its own.
                                            showAppScreenTime = uiState.showScreenTime && uiState.showAppScreenTime,
                                        )
                                    }
                                }
                                composable<SettingsRoute> { backStackEntry ->
                                    NavPanel(edgeOf(NavRouteKind.Settings)) {
                                        SettingsScreen(onBack = { navController.popPanel(backStackEntry) })
                                    }
                                }
                                composable<NotificationPanelRoute> { backStackEntry ->
                                    val notifications by NotificationService.notificationsState
                                        .collectAsStateWithLifecycle(initialValue = emptyList())
                                    NavPanel(edgeOf(NavRouteKind.NotificationPanel)) {
                                        NotificationsScreen(
                                            notifications = notifications,
                                            onBack = { navController.popPanel(backStackEntry) },
                                        )
                                    }
                                }
                                composable<NotificationSummaryRoute> { backStackEntry ->
                                    NavPanel(edgeOf(NavRouteKind.NotificationSummary)) {
                                        NotificationSummaryScreen(
                                            onBack = { navController.popPanel(backStackEntry) },
                                        )
                                    }
                                }
                                composable<WidgetsRoute> { backStackEntry ->
                                    NavPanel(edgeOf(NavRouteKind.Widgets)) {
                                        WidgetsScreen(
                                            onBack = { navController.popPanel(backStackEntry) },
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

    override fun onStart() {
        super.onStart()
        // The kept widget views stay current while the launcher is visible.
        WidgetHostHolder.onActivityStarted(this)
    }

    override fun onStop() {
        WidgetHostHolder.onActivityStopped(this)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch { AppCacheManager.syncIfNeeded(this@MainActivity) }
    }

    override fun onDestroy() {
        // The kept widget views hold this activity: let them go with it.
        WidgetHostHolder.onActivityDestroyed(this)
        super.onDestroy()
        unregisterReceiver(appReceiver)
    }

    private fun resolveStatusBarHeightDp(): Dp {
        val heightPx =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val insetsTop =
                    windowManager.currentWindowMetrics.windowInsets
                        .getInsetsIgnoringVisibility(
                            WindowInsets.Type.statusBars() or WindowInsets.Type.displayCutout(),
                        ).top
                if (insetsTop > 0) insetsTop else resolveLegacyStatusBarHeightPx()
            } else {
                resolveLegacyStatusBarHeightPx()
            }
        val density = resources.displayMetrics.density
        return if (heightPx > 0 && density > 0f) (heightPx / density).dp else 24.dp
    }

    @SuppressLint("DiscouragedApi")
    private fun resolveLegacyStatusBarHeightPx(): Int {
        val resourceId = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resourceId > 0) resources.getDimensionPixelSize(resourceId) else 0
    }

    private fun launchHomeApp(app: HomeApp) {
        val userHandle = getUserHandleFromString(this, app.userString)
        val appModel =
            if (app.isShortcut) {
                AppModel.PinnedShortcut(
                    appLabel = app.label,
                    key = null,
                    appPackage = app.packageName,
                    shortcutId = app.shortcutId,
                    user = userHandle,
                )
            } else {
                AppModel.App(
                    appLabel = app.label,
                    key = null,
                    appPackage = app.packageName,
                    activityClassName = app.activityClassName,
                    user = userHandle,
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
