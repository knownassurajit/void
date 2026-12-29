package com.knownassurajit.app.launcher.voidlauncher.ui.screen

import com.knownassurajit.app.launcher.voidlauncher.data.font.FontCatalog
import com.knownassurajit.app.launcher.voidlauncher.data.font.FontSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchPriorityIntegrationTest {

    private val settingsEntries = listOf(
        SettingsSearchEntry(
            group = SettingsGroupKey.DEFAULT_LAUNCHER,
            primaries = listOf("Change default launcher"),
            related = listOf("Manage default home app settings"),
        ),
        SettingsSearchEntry(
            group = SettingsGroupKey.APPEARANCE,
            primaries = listOf("Appearance"),
            related = listOf("Font & style", "Launcher font", "Google Sans", "Animation speed"),
        ),
        SettingsSearchEntry(
            group = SettingsGroupKey.HOME,
            primaries = listOf("Home layout"),
            related = listOf("Home", "Show clock", "Show date", "Screen time"),
            homeSubsection = HomeSubsectionKey.LAYOUT,
        ),
        SettingsSearchEntry(
            group = SettingsGroupKey.HOME,
            primaries = listOf("Clock & date"),
            related = listOf("Home", "24-hour format", "Show seconds", "Clock size"),
            homeSubsection = HomeSubsectionKey.CLOCK,
        ),
        SettingsSearchEntry(
            group = SettingsGroupKey.HOME,
            primaries = listOf("Home apps"),
            related = listOf("Home", "Max apps", "App spacing"),
            homeSubsection = HomeSubsectionKey.HOME_APPS,
        ),
        SettingsSearchEntry(
            group = SettingsGroupKey.PERMISSIONS,
            primaries = listOf("Permissions"),
            related = listOf("Default home", "Widgets", "Private Space"),
        ),
    )

    @Test
    fun settingsSearch_blankQueryKeepsDefaultOrder() {
        val result = rankSettingsSearch("   ", settingsEntries)
        assertEquals(SettingsGroupKey.entries, result.orderedGroups)
        assertEquals(HomeSubsectionKey.entries, result.orderedHomeSubsections)
        assertTrue(result.anyVisible)
    }

    @Test
    fun settingsSearch_exactPrimaryTitleRanksAboveRelatedTerms() {
        val result = rankSettingsSearch("clock", settingsEntries)
        assertEquals(listOf(SettingsGroupKey.HOME), result.orderedGroups)
        assertEquals(
            listOf(HomeSubsectionKey.CLOCK, HomeSubsectionKey.LAYOUT),
            result.orderedHomeSubsections,
        )
    }

    @Test
    fun settingsSearch_homeQueryPrioritizesHomeSectionsBeforeRelatedGroups() {
        val result = rankSettingsSearch("home", settingsEntries)
        assertEquals(SettingsGroupKey.HOME, result.orderedGroups.first())
        // "Home apps" (len 9) outranks "Home layout" (len 11) on tie; both outrank related-only "Clock & date".
        assertEquals(
            listOf(HomeSubsectionKey.HOME_APPS, HomeSubsectionKey.LAYOUT, HomeSubsectionKey.CLOCK),
            result.orderedHomeSubsections,
        )
        assertTrue(result.orderedGroups.indexOf(SettingsGroupKey.DEFAULT_LAUNCHER) > 0)
        assertTrue(result.orderedGroups.indexOf(SettingsGroupKey.PERMISSIONS) > 0)
    }

    @Test
    fun settingsSearch_unmatchedQueryReturnsEmpty() {
        val result = rankSettingsSearch("zzzz_no_setting", settingsEntries)
        assertFalse(result.anyVisible)
        assertTrue(result.orderedGroups.isEmpty())
    }

    @Test
    fun fontCatalog_queryOrdersExactWordMatchesByPositionAndLength() {
        val googleMatches = FontCatalog
            .groups(query = "sans", kind = null, gmsAvailable = true)
            .first { it.source == FontSource.GoogleFonts }
            .fonts
            .map { it.displayName }

        // "Work Sans" (pos 5, len 9) and "Open Sans" (pos 5, len 9) must outrank "Instrument Sans" (pos 11, len 15).
        assertTrue(googleMatches.indexOf("Open Sans") < googleMatches.indexOf("Instrument Sans"))
        assertTrue(googleMatches.indexOf("Work Sans") < googleMatches.indexOf("Instrument Sans"))
    }
}
