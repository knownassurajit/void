package com.knownassurajit.app.launcher.voidlauncher.ui.screen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsCategoryTest {
    private val sampleIndex =
        SettingsSearchIndex(
            defaultLauncherTerms = listOf("Change default launcher", "Manage default home app settings"),
            appearanceTerms = listOf("Appearance", "Launcher font", "Google Sans", "Animation speed"),
            homeLayoutTerms = listOf("Home", "Layout", "Show clock", "Side margins"),
            screenTimeTerms = listOf("Home", "Screen time", "Usage access"),
            clockTerms = listOf("Home", "Clock & date", "24-hour format", "Show seconds"),
            homeAppsTerms = listOf("Home", "Home apps", "App spacing"),
            appDrawerTerms = listOf("App drawer", "Show alphabet categories", "Private Space"),
            gesturesTerms = listOf("Gestures & navigation", "Side swipes", "Swipe left"),
            featuresTerms =
                listOf(
                    "Panels & features",
                    "Widgets",
                    "Notes",
                    "Widget grid",
                    "Columns",
                    "Row height",
                    "Cell spacing",
                ),
            permissionsTerms = listOf("Permissions", "Notification listener", "Accessibility"),
            aboutTerms = listOf("About & system", "Developer credits", "Version"),
        )

    @Test
    fun allExpectedCategoriesArePresent() {
        val categories = SettingsCategory.entries.map { it.name }
        val expected =
            listOf(
                "APPEARANCE",
                "HOME_SCREEN",
                "APP_DRAWER",
                "GESTURES",
                "PANELS",
                "PERMISSIONS",
                "ABOUT",
            )
        assertEquals(expected, categories)
    }

    @Test
    fun categoryCountIsSeven() {
        assertEquals(7, SettingsCategory.entries.size)
    }

    @Test
    fun blankQuery_shortCircuitsToAllVisible() {
        val emptyResult = evaluateSettingsSearch("", sampleIndex)
        val whitespaceResult = evaluateSettingsSearch("   \t  ", sampleIndex)
        assertSame(SettingsSearchFlags.ALL_VISIBLE, emptyResult)
        assertSame(SettingsSearchFlags.ALL_VISIBLE, whitespaceResult)
        assertTrue(emptyResult.anyVisible)
    }

    @Test
    fun specificQuery_matchesOnlyRelevantSectionsCaseInsensitively() {
        val result = evaluateSettingsSearch("  seconds ", sampleIndex)
        assertTrue(result.clock)
        assertTrue(result.homeHeader)
        assertFalse(result.appearance)
        assertFalse(result.homeLayout)
        assertFalse(result.appDrawer)
        assertFalse(result.gestures)
        assertFalse(result.features)
        assertFalse(result.permissions)
        assertFalse(result.about)
        assertTrue(result.anyVisible)
    }

    @Test
    fun unmatchedQuery_reportsNoVisibleSections() {
        val result = evaluateSettingsSearch("zzzz_nonexistent_setting", sampleIndex)
        assertFalse(result.anyVisible)
        assertFalse(result.homeHeader)
    }

    @Test
    fun widgetGridQuery_matchesPanelsSection() {
        for (query in listOf("widget grid", "columns", "row height", "cell spacing")) {
            val result = evaluateSettingsSearch(query, sampleIndex)
            assertTrue("query '$query' should match features", result.features)
            assertTrue("query '$query' should expose panels visibility", result.anyVisible)
        }
    }
}
