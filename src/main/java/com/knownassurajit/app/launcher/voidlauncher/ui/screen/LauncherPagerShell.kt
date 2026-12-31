package com.knownassurajit.app.launcher.voidlauncher.ui.screen

import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.knownassurajit.app.launcher.voidlauncher.HomeApp
import com.knownassurajit.app.launcher.voidlauncher.MainUiState
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs
import com.knownassurajit.app.launcher.voidlauncher.helper.FocusModeHelper
import com.knownassurajit.app.launcher.voidlauncher.ui.gesture.HomeSwipeGate
import com.knownassurajit.app.launcher.voidlauncher.ui.gesture.SwipeTarget
import com.knownassurajit.app.launcher.voidlauncher.ui.gesture.homeSwipeGate
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.LocalContentSwipeToBack
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.NavPanel
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.NavRouteKind
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.PanelEdge
import kotlinx.coroutines.launch

/**
 * Pure-Kotlin topology resolver for [LauncherPagerShell].
 *
 * Places `Home` at the center and attaches only configured *internal* swipe panels (`Widgets`,
 * `Notes`, `NotificationSummary`) as adjacent pager pages so `beyondViewportPageCount = 1` keeps
 * them hot in memory before the user swipes—while external-app swipes and notifications keep
 * their native edge-drag / status-bar behavior.
 */
data class LauncherPagerTopology(
    val pages: List<NavRouteKind>,
    val homePageIndex: Int,
    val leftPanel: NavRouteKind?,
    val rightPanel: NavRouteKind?,
) {
    val hasLeftPagerPanel: Boolean get() = leftPanel != null
    val hasRightPagerPanel: Boolean get() = rightPanel != null

    companion object {
        private val INTERNAL_PANELS = setOf(
            NavRouteKind.Widgets,
            NavRouteKind.Notes,
            NavRouteKind.NotificationSummary,
        )

        fun resolve(
            leftSwipeAction: String,
            rightSwipeAction: String,
            gesturesEnabled: Boolean,
            enableWidgets: Boolean,
            enableNotes: Boolean,
            enableSummary: Boolean,
            focusModeEnabled: Boolean,
        ): LauncherPagerTopology {
            fun allowed(route: NavRouteKind?): NavRouteKind? {
                if (!gesturesEnabled || route == null || route !in INTERNAL_PANELS) return null
                val featureEnabled = when (route) {
                    NavRouteKind.Widgets -> enableWidgets
                    NavRouteKind.Notes -> enableNotes
                    NavRouteKind.NotificationSummary -> enableSummary
                    else -> false
                }
                if (!featureEnabled) return null
                val effective = FocusModeHelper.effectiveSwipeTarget(
                    SwipeTarget.Panel(route, PanelEdge.Right),
                    focusModeEnabled = focusModeEnabled,
                )
                return (effective as? SwipeTarget.Panel)?.route
            }

            // Note: finger "right swipe" pulls the left panel in; finger "left swipe" pulls the right panel in.
            val leftPage = allowed(NavRouteKind.forSwipeAction(rightSwipeAction))
            val rightPage = allowed(NavRouteKind.forSwipeAction(leftSwipeAction))
                ?.takeIf { it != leftPage }

            val pages = buildList {
                if (leftPage != null) add(leftPage)
                add(NavRouteKind.Home)
                if (rightPage != null) add(rightPage)
            }
            val homeIndex = if (leftPage != null) 1 else 0
            return LauncherPagerTopology(
                pages = pages,
                homePageIndex = homeIndex,
                leftPanel = leftPage,
                rightPanel = rightPage,
            )
        }
    }
}

/**
 * Persistent shell hosting `Home` + adjacent pre-loaded side panels in a [HorizontalPager]
 * (`beyondViewportPageCount = 1`) and an idle pre-warmed App Library overlay so single swipes
 * respond immediately with zero `NavHost` destination creation delay.
 *
 * Every non-Home surface is wrapped in [NavPanel] so its opaque OLED black background prevents
 * Home bleed-through and [LocalPanelEdge] matches the presentation edge.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LauncherPagerShell(
    state: MainUiState,
    prefs: Prefs,
    baseSwipeGate: HomeSwipeGate,
    onOpenSettings: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenNotificationSummaryRoute: () -> Unit,
    onOpenWidgetsRoute: () -> Unit,
    onOpenNotesRoute: () -> Unit,
    onLaunchSwipeApp: (String, PanelEdge) -> Boolean,
    onAppClick: (HomeApp) -> Unit,
    onClockClick: () -> Unit,
    onDateClick: () -> Unit,
    onHomeAppsChanged: () -> Unit,
    drawerContent: @Composable (onBack: () -> Unit, onOpenSettings: () -> Unit, onOpenWidgets: () -> Unit) -> Unit,
) {
    val topology = remember(
        state.leftSwipeAction,
        state.rightSwipeAction,
        state.enableGestures,
        state.focusModeEnabled,
        prefs.enableWidgets,
        prefs.enableNotes,
        prefs.enableNotificationSummary,
    ) {
        LauncherPagerTopology.resolve(
            leftSwipeAction = state.leftSwipeAction,
            rightSwipeAction = state.rightSwipeAction,
            gesturesEnabled = state.enableGestures,
            enableWidgets = prefs.enableWidgets,
            enableNotes = prefs.enableNotes,
            enableSummary = prefs.enableNotificationSummary,
            focusModeEnabled = state.focusModeEnabled,
        )
    }

    val pagerState = rememberPagerState(
        initialPage = topology.homePageIndex,
        pageCount = { topology.pages.size },
    )
    val scope = rememberCoroutineScope()
    var widgetDragActive by remember { mutableStateOf(false) }
    var drawerOpen by remember { mutableStateOf(false) }
    var drawerWarmed by remember { mutableStateOf(false) }

    // Pre-warm App Library off the cold-start frame once the main queue goes idle.
    LaunchedEffect(state.focusModeEnabled) {
        if (state.focusModeEnabled) {
            drawerOpen = false
        } else if (!drawerWarmed) {
            Looper.myQueue().addIdleHandler {
                drawerWarmed = true
                false
            }
        }
    }

    // Keep pager centered on Home when topology changes (e.g. swipes edited in Settings)
    // or when Focus Mode activates.
    val previousHomeIndex = remember { intArrayOf(topology.homePageIndex) }
    LaunchedEffect(state.focusModeEnabled, topology.homePageIndex, topology.pages.size) {
        val topologyShifted = previousHomeIndex[0] != topology.homePageIndex
        previousHomeIndex[0] = topology.homePageIndex
        if (pagerState.currentPage >= topology.pages.size || topologyShifted) {
            pagerState.scrollToPage(topology.homePageIndex)
        } else if (state.focusModeEnabled && drawerOpen) {
            drawerOpen = false
            pagerState.scrollToPage(topology.homePageIndex)
        }
    }

    BackHandler(enabled = drawerOpen || pagerState.currentPage != topology.homePageIndex) {
        if (drawerOpen) {
            drawerOpen = false
        } else {
            scope.launch { pagerState.animateScrollToPage(topology.homePageIndex) }
        }
    }

    val onHomePage = pagerState.currentPage == topology.homePageIndex
    val homeSwipeGate = homeSwipeGate(
        isOnTop = baseSwipeGate.isOnTop && onHomePage && !drawerOpen,
        isResumed = baseSwipeGate.isOpen,
    )

    Box(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            userScrollEnabled = !drawerOpen && !widgetDragActive && topology.pages.size > 1,
            key = { index -> topology.pages[index].name },
            modifier = Modifier
                .fillMaxSize()
                .then(if (drawerOpen) Modifier.clearAndSetSemantics {} else Modifier),
        ) { pageIndex ->
            when (topology.pages[pageIndex]) {
                NavRouteKind.Home -> {
                    // Let HorizontalPager own horizontal drags for internal panels so HomeSwipe yields cleanly
                    // instead of consuming those drags as SwipeTarget.None.
                    val pagerOwnedEdges = remember(topology.hasLeftPagerPanel, topology.hasRightPagerPanel) {
                        buildSet {
                            if (topology.hasLeftPagerPanel) add(PanelEdge.Left)
                            if (topology.hasRightPagerPanel) add(PanelEdge.Right)
                        }
                    }
                    HomeScreen(
                        state = state,
                        swipeGate = homeSwipeGate,
                        pagerOwnedEdges = pagerOwnedEdges,
                        onOpenApps = {
                            if (!state.focusModeEnabled) {
                                drawerWarmed = true
                                drawerOpen = true
                            }
                        },
                        onOpenSettings = {
                            if (!state.focusModeEnabled) onOpenSettings()
                        },
                        onOpenNotifications = onOpenNotifications,
                        onOpenNotificationSummary = {
                            val idx = topology.pages.indexOf(NavRouteKind.NotificationSummary)
                            if (idx >= 0) scope.launch { pagerState.animateScrollToPage(idx) }
                            else onOpenNotificationSummaryRoute()
                        },
                        onOpenWidgets = {
                            val idx = topology.pages.indexOf(NavRouteKind.Widgets)
                            if (idx >= 0) scope.launch { pagerState.animateScrollToPage(idx) }
                            else onOpenWidgetsRoute()
                        },
                        onOpenNotes = {
                            val idx = topology.pages.indexOf(NavRouteKind.Notes)
                            if (idx >= 0) scope.launch { pagerState.animateScrollToPage(idx) }
                            else onOpenNotesRoute()
                        },
                        onLaunchSwipeApp = onLaunchSwipeApp,
                        onAppClick = onAppClick,
                        onClockClick = onClockClick,
                        onDateClick = onDateClick,
                        onHomeAppsChanged = onHomeAppsChanged,
                    )
                }

                NavRouteKind.Widgets -> {
                    val edge = if (pageIndex < topology.homePageIndex) PanelEdge.Left else PanelEdge.Right
                    // HorizontalPager drives interactive side-panel swipes, so disable duplicate screenBackSwipe.
                    NavPanel(edge) {
                        CompositionLocalProvider(LocalContentSwipeToBack provides false) {
                            WidgetsScreen(
                                onBack = { scope.launch { pagerState.animateScrollToPage(topology.homePageIndex) } },
                                onDragActiveChanged = { widgetDragActive = it },
                            )
                        }
                    }
                }

                NavRouteKind.Notes -> {
                    val edge = if (pageIndex < topology.homePageIndex) PanelEdge.Left else PanelEdge.Right
                    NavPanel(edge) {
                        CompositionLocalProvider(LocalContentSwipeToBack provides false) {
                            NotesScreen(
                                onBack = { scope.launch { pagerState.animateScrollToPage(topology.homePageIndex) } },
                            )
                        }
                    }
                }

                NavRouteKind.NotificationSummary -> {
                    val edge = if (pageIndex < topology.homePageIndex) PanelEdge.Left else PanelEdge.Right
                    NavPanel(edge) {
                        CompositionLocalProvider(LocalContentSwipeToBack provides false) {
                            NotificationSummaryScreen(
                                onBack = { scope.launch { pagerState.animateScrollToPage(topology.homePageIndex) } },
                            )
                        }
                    }
                }

                else -> Unit
            }
        }

        // Pre-warmed App Library overlay (opaque NavPanel prevents Home bleed-through; never mounted in Focus Mode).
        if (!state.focusModeEnabled && drawerWarmed) {
            AnimatedVisibility(
                visible = drawerOpen,
                enter = slideInVertically(
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    initialOffsetY = { it },
                ) + fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                exit = slideOutVertically(
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    targetOffsetY = { it },
                ) + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
            ) {
                NavPanel(PanelEdge.Bottom) {
                    val shieldInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = shieldInteraction,
                                indication = null,
                                onClick = {},
                            )
                    ) {
                        drawerContent(
                            { drawerOpen = false },
                            {
                                if (!state.focusModeEnabled) {
                                    drawerOpen = false
                                    onOpenSettings()
                                }
                            },
                            {
                                drawerOpen = false
                                val idx = topology.pages.indexOf(NavRouteKind.Widgets)
                                if (idx >= 0) scope.launch { pagerState.animateScrollToPage(idx) }
                                else onOpenWidgetsRoute()
                            },
                        )
                    }
                }
            }
        }
    }
}
