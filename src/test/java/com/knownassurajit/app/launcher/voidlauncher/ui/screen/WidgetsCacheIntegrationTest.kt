package com.knownassurajit.app.launcher.voidlauncher.ui.screen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetsCacheIntegrationTest {

    private data class FakeWidget(val key: String, val label: String)

    @Test
    fun warmCache_seedsAllAndPinnedWidgetsImmediatelyWithoutFastFallback() {
        val w1 = FakeWidget("pkg.a/.W1", "Weather")
        val w2 = FakeWidget("pkg.b/.W2", "Calendar")
        val w3 = FakeWidget("pkg.c/.W3", "Notes")
        var fastFallbackCalled = false

        val seed = WidgetsCacheIntegrationLogic.computeInitialSeed(
            cachedAll = listOf(w1, w2, w3),
            hasLoaded = true,
            pinnedKeys = setOf(w3.key, w1.key),
            allocatedIdEntries = setOf("${w1.key}|11", "${w3.key}|33"),
            widgetOrder = listOf(w3.key, w1.key),
            keySelector = { it.key },
            resolveFastPinned = {
                fastFallbackCalled = true
                emptyList()
            },
        )

        assertFalse(fastFallbackCalled)
        assertEquals(listOf(w1, w2, w3), seed.allWidgets)
        assertEquals(listOf(w3, w1), seed.pinnedWidgets)
        assertEquals(mapOf(w1.key to 11, w3.key to 33), seed.widgetIds)
        assertFalse(seed.isLoading)
        assertFalse(seed.isAllWidgetsLoading)
    }

    @Test
    fun coldStartWithPinnedWidgets_usesResolvePinnedFastAndSeparatesPickerLoading() {
        val fastWidget = FakeWidget("pkg.clock/.Analog", "Analog Clock")
        var fastFallbackCalled = false

        val seed = WidgetsCacheIntegrationLogic.computeInitialSeed(
            cachedAll = emptyList(),
            hasLoaded = false,
            pinnedKeys = setOf(fastWidget.key),
            allocatedIdEntries = setOf("${fastWidget.key}|7"),
            widgetOrder = listOf(fastWidget.key),
            keySelector = { it.key },
            resolveFastPinned = {
                fastFallbackCalled = true
                listOf(fastWidget)
            },
        )

        assertTrue(fastFallbackCalled)
        assertTrue(seed.allWidgets.isEmpty())
        assertEquals(listOf(fastWidget), seed.pinnedWidgets)
        assertFalse(seed.isLoading)
        assertTrue(seed.isAllWidgetsLoading)
    }

    @Test
    fun coldStartWithEmptyPinnedWidgets_isNotLoadingOnFrameZero() {
        var fastFallbackCalled = false

        val seed = WidgetsCacheIntegrationLogic.computeInitialSeed(
            cachedAll = emptyList(),
            hasLoaded = false,
            pinnedKeys = emptySet(),
            allocatedIdEntries = emptySet(),
            widgetOrder = emptyList(),
            keySelector = { it: FakeWidget -> it.key },
            resolveFastPinned = {
                fastFallbackCalled = true
                emptyList()
            },
        )

        assertFalse(fastFallbackCalled)
        assertTrue(seed.pinnedWidgets.isEmpty())
        assertFalse(seed.isLoading)
        assertTrue(seed.isAllWidgetsLoading)
    }

    @Test
    fun coldStartWithOnlyOrphanPinnedKeys_isNotLoadingOnFrameZero() {
        var fastFallbackCalled = false

        val seed = WidgetsCacheIntegrationLogic.computeInitialSeed(
            cachedAll = emptyList(),
            hasLoaded = false,
            pinnedKeys = setOf("pkg.orphan/.One", "pkg.orphan/.Two"),
            allocatedIdEntries = emptySet(),
            widgetOrder = listOf("pkg.orphan/.One"),
            keySelector = { it: FakeWidget -> it.key },
            resolveFastPinned = {
                fastFallbackCalled = true
                emptyList()
            },
        )

        assertFalse(fastFallbackCalled)
        assertTrue(seed.validPinnedKeys.isEmpty())
        assertTrue(seed.pinnedWidgets.isEmpty())
        assertFalse(seed.isLoading)
        assertTrue(seed.isAllWidgetsLoading)
    }

    @Test
    fun coldStartGuard_ignoresInitialEmptyEmissionSoFastPinnedIsNotClobbered() {
        assertFalse(
            WidgetsCacheIntegrationLogic.shouldApplyCacheUpdate(
                hasLoaded = false,
                allIsEmpty = true,
            )
        )
        assertTrue(
            WidgetsCacheIntegrationLogic.shouldApplyCacheUpdate(
                hasLoaded = false,
                allIsEmpty = false,
            )
        )
        assertTrue(
            WidgetsCacheIntegrationLogic.shouldApplyCacheUpdate(
                hasLoaded = true,
                allIsEmpty = true,
            )
        )
    }

    @Test
    fun backgroundRefreshDiff_updatesPinnedOrderAndPrunesOrphans() {
        val w1 = FakeWidget("pkg.a/.W1", "Alpha")
        val w2 = FakeWidget("pkg.b/.W2", "Beta")
        val w3 = FakeWidget("pkg.c/.W3", "Gamma")

        val seed = WidgetsCacheIntegrationLogic.computeInitialSeed(
            cachedAll = listOf(w1, w2),
            hasLoaded = false,
            pinnedKeys = setOf(w1.key, w3.key, "pkg.orphan/.MissingId"),
            allocatedIdEntries = setOf("${w1.key}|1", "${w3.key}|3"),
            widgetOrder = listOf(w3.key, w1.key),
            keySelector = { it.key },
            resolveFastPinned = { emptyList() },
        )

        // Orphan without an allocated ID is pruned immediately
        assertEquals(setOf(w1.key, w3.key), seed.validPinnedKeys)
        assertTrue(seed.isAllWidgetsLoading)

        // After WidgetCacheManager.refresh resolves w3 as well:
        val refreshedPinned = WidgetsCacheIntegrationLogic.resolvePinned(
            all = listOf(w1, w2, w3),
            validPinnedKeys = seed.validPinnedKeys,
            widgetOrder = listOf(w3.key, w1.key),
            keySelector = { it.key },
        )
        assertEquals(listOf(w3, w1), refreshedPinned)
    }
}
