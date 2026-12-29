package com.knownassurajit.app.launcher.voidlauncher.helper

import com.knownassurajit.app.launcher.voidlauncher.ui.gesture.SwipeTarget
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.NavRouteKind
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.PanelEdge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusModeHelperTest {

    @Test
    fun holdProgress_clampsToUnitInterval() {
        assertEquals(0f, FocusModeHelper.holdProgress(-500L), 0f)
        assertEquals(0f, FocusModeHelper.holdProgress(0L), 0f)
        assertEquals(0.5f, FocusModeHelper.holdProgress(5_000L), 0.0001f)
        assertEquals(1f, FocusModeHelper.holdProgress(10_000L), 0f)
        assertEquals(1f, FocusModeHelper.holdProgress(20_000L), 0f)
    }

    @Test
    fun shouldPromptExit_triggersOnlyAtTenSeconds() {
        assertFalse(FocusModeHelper.shouldPromptExit(9_999L))
        assertTrue(FocusModeHelper.shouldPromptExit(10_000L))
        assertTrue(FocusModeHelper.shouldPromptExit(12_000L))
    }

    @Test
    fun effectiveSwipeTarget_blocksAppDrawerAndSettingsOnlyWhenFocusModeIsEnabled() {
        val drawer = SwipeTarget.Panel(NavRouteKind.AppDrawer, PanelEdge.Bottom)
        val settings = SwipeTarget.Panel(NavRouteKind.Settings, PanelEdge.Left)
        val widgets = SwipeTarget.Panel(NavRouteKind.Widgets, PanelEdge.Right)
        val notes = SwipeTarget.Panel(NavRouteKind.Notes, PanelEdge.Left)
        val summary = SwipeTarget.Panel(NavRouteKind.NotificationSummary, PanelEdge.Left)

        assertEquals(drawer, FocusModeHelper.effectiveSwipeTarget(drawer, focusModeEnabled = false))
        assertEquals(SwipeTarget.None, FocusModeHelper.effectiveSwipeTarget(drawer, focusModeEnabled = true))
        assertEquals(SwipeTarget.None, FocusModeHelper.effectiveSwipeTarget(settings, focusModeEnabled = true))
        assertEquals(widgets, FocusModeHelper.effectiveSwipeTarget(widgets, focusModeEnabled = true))
        assertEquals(notes, FocusModeHelper.effectiveSwipeTarget(notes, focusModeEnabled = true))
        assertEquals(summary, FocusModeHelper.effectiveSwipeTarget(summary, focusModeEnabled = true))
        assertEquals(SwipeTarget.Notifications, FocusModeHelper.effectiveSwipeTarget(SwipeTarget.Notifications, focusModeEnabled = true))
    }

    @Test
    fun shouldNavigateHomeForFocusMode_redirectsOnScheduledStartAndRestrictedRoutes() {
        // Transition false -> true forces Home from any open panel/screen.
        listOf(
            NavRouteKind.AppDrawer,
            NavRouteKind.Settings,
            NavRouteKind.Widgets,
            NavRouteKind.Notes,
            NavRouteKind.NotificationSummary,
            NavRouteKind.NotificationPanel,
        ).forEach { route ->
            assertTrue(
                "Expected redirect from $route on activation",
                FocusModeHelper.shouldNavigateHomeForFocusMode(
                    previousFocusMode = false,
                    focusModeEnabled = true,
                    currentRoute = route,
                ),
            )
        }
        assertFalse(
            FocusModeHelper.shouldNavigateHomeForFocusMode(
                previousFocusMode = false,
                focusModeEnabled = true,
                currentRoute = NavRouteKind.Home,
            ),
        )

        // While already active, restricted routes still redirect to Home, while allowed panels stay open.
        assertTrue(
            FocusModeHelper.shouldNavigateHomeForFocusMode(
                previousFocusMode = true,
                focusModeEnabled = true,
                currentRoute = NavRouteKind.AppDrawer,
            ),
        )
        assertTrue(
            FocusModeHelper.shouldNavigateHomeForFocusMode(
                previousFocusMode = true,
                focusModeEnabled = true,
                currentRoute = NavRouteKind.Settings,
            ),
        )
        assertFalse(
            FocusModeHelper.shouldNavigateHomeForFocusMode(
                previousFocusMode = true,
                focusModeEnabled = true,
                currentRoute = NavRouteKind.Widgets,
            ),
        )
        assertFalse(
            FocusModeHelper.shouldNavigateHomeForFocusMode(
                previousFocusMode = true,
                focusModeEnabled = true,
                currentRoute = NavRouteKind.Notes,
            ),
        )
        assertFalse(
            FocusModeHelper.shouldNavigateHomeForFocusMode(
                previousFocusMode = true,
                focusModeEnabled = true,
                currentRoute = NavRouteKind.NotificationSummary,
            ),
        )
        assertFalse(
            FocusModeHelper.shouldNavigateHomeForFocusMode(
                previousFocusMode = false,
                focusModeEnabled = false,
                currentRoute = NavRouteKind.Settings,
            ),
        )
    }
}
