package com.knownassurajit.app.launcher.voidlauncher.ui.screen

import com.knownassurajit.app.launcher.voidlauncher.data.Prefs.SwipeAction
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.NavRouteKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LauncherPagerTopologyTest {

    @Test
    fun resolvesThreePageTopologyForInternalPanels() {
        val topology = LauncherPagerTopology.resolve(
            leftSwipeAction = SwipeAction.NOTIFICATION_SUMMARY,
            rightSwipeAction = SwipeAction.WIDGETS,
            gesturesEnabled = true,
            enableWidgets = true,
            enableNotes = true,
            enableSummary = true,
            focusModeEnabled = false,
        )
        assertEquals(
            listOf(NavRouteKind.Widgets, NavRouteKind.Home, NavRouteKind.NotificationSummary),
            topology.pages,
        )
        assertEquals(1, topology.homePageIndex)
        assertEquals(NavRouteKind.Widgets, topology.leftPanel)
        assertEquals(NavRouteKind.NotificationSummary, topology.rightPanel)
    }

    @Test
    fun excludesExternalAppsAndDisabledFeatures() {
        val topology = LauncherPagerTopology.resolve(
            leftSwipeAction = SwipeAction.APP,
            rightSwipeAction = SwipeAction.NOTES,
            gesturesEnabled = true,
            enableWidgets = true,
            enableNotes = false,
            enableSummary = true,
            focusModeEnabled = false,
        )
        assertEquals(listOf(NavRouteKind.Home), topology.pages)
        assertEquals(0, topology.homePageIndex)
        assertNull(topology.leftPanel)
        assertNull(topology.rightPanel)
    }

    @Test
    fun keepsAllowedPanelsInFocusMode_andDisablesWhenGesturesOff() {
        val focus = LauncherPagerTopology.resolve(
            leftSwipeAction = SwipeAction.NOTES,
            rightSwipeAction = SwipeAction.WIDGETS,
            gesturesEnabled = true,
            enableWidgets = true,
            enableNotes = true,
            enableSummary = true,
            focusModeEnabled = true,
        )
        assertEquals(listOf(NavRouteKind.Widgets, NavRouteKind.Home, NavRouteKind.Notes), focus.pages)

        val disabled = LauncherPagerTopology.resolve(
            leftSwipeAction = SwipeAction.NOTES,
            rightSwipeAction = SwipeAction.WIDGETS,
            gesturesEnabled = false,
            enableWidgets = true,
            enableNotes = true,
            enableSummary = true,
            focusModeEnabled = false,
        )
        assertEquals(listOf(NavRouteKind.Home), disabled.pages)
    }

    @Test
    fun deduplicatesWhenSamePanelAssignedToBothSides() {
        val topology = LauncherPagerTopology.resolve(
            leftSwipeAction = SwipeAction.WIDGETS,
            rightSwipeAction = SwipeAction.WIDGETS,
            gesturesEnabled = true,
            enableWidgets = true,
            enableNotes = true,
            enableSummary = true,
            focusModeEnabled = false,
        )
        assertEquals(listOf(NavRouteKind.Widgets, NavRouteKind.Home), topology.pages)
        assertEquals(1, topology.homePageIndex)
        assertNull(topology.rightPanel)
    }
}
