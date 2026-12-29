package com.knownassurajit.app.launcher.voidlauncher.helper

import com.knownassurajit.app.launcher.voidlauncher.helper.WidgetCacheLogic.ProviderFingerprint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetCacheManagerTest {

    @Test
    fun parseWidgetIdMap_parsesValidEntriesAndSkipsMalformedOnes() {
        val entries = setOf(
            "com.example.pkg/.WidgetProvider|101",
            "com.example.other/.Provider|extra|202",
            "missing_separator",
            "|303",
            "com.example.bad/.Provider|not_an_int",
        )

        val parsed = WidgetCacheLogic.parseWidgetIdMap(entries)

        assertEquals(
            mapOf(
                "com.example.pkg/.WidgetProvider" to 101,
                "com.example.other/.Provider|extra" to 202,
            ),
            parsed,
        )
    }

    @Test
    fun pruneOrphanPinned_dropsEntriesWithoutAllocatedIds() {
        val pinned = setOf("a/.W1", "b/.W2", "c/.W3")
        val allocated = mapOf("a/.W1" to 1, "c/.W3" to 3, "d/.W4" to 4)

        val valid = WidgetCacheLogic.pruneOrphanPinned(pinned, allocated)

        assertEquals(setOf("a/.W1", "c/.W3"), valid)
    }

    @Test
    fun orderPinned_respectsWidgetOrderAndAppendsUnordered() {
        val items = listOf("c", "a", "d", "b")
        val order = listOf("b", "c")

        val ordered = WidgetCacheLogic.orderPinned(items, order) { it }

        assertEquals(listOf("b", "c", "a", "d"), ordered)
    }

    @Test
    fun orderPinnedKeys_sortsPinnedSetByConfiguredOrder() {
        val pinned = linkedSetOf("w3", "w1", "w2")
        val order = listOf("w2", "w3")

        val ordered = WidgetCacheLogic.orderPinnedKeys(pinned, order)

        assertEquals(listOf("w2", "w3", "w1"), ordered)
    }

    @Test
    fun hasProviderListChanged_detectsIdenticalVsChangedLists() {
        val a = listOf(
            ProviderFingerprint("k1", "Clock", "System"),
            ProviderFingerprint("k2", "Notes", "VOID"),
        )
        val same = listOf(
            ProviderFingerprint("k1", "Clock", "System"),
            ProviderFingerprint("k2", "Notes", "VOID"),
        )
        val renamed = listOf(
            ProviderFingerprint("k1", "Analog Clock", "System"),
            ProviderFingerprint("k2", "Notes", "VOID"),
        )
        val reordered = listOf(
            ProviderFingerprint("k2", "Notes", "VOID"),
            ProviderFingerprint("k1", "Clock", "System"),
        )

        assertFalse(WidgetCacheLogic.hasProviderListChanged(a, same))
        assertTrue(WidgetCacheLogic.hasProviderListChanged(a, renamed))
        assertTrue(WidgetCacheLogic.hasProviderListChanged(a, reordered))
        assertTrue(WidgetCacheLogic.hasProviderListChanged(a, a.take(1)))
    }

    @Test
    fun previewCache_supportsHitMissAndLruEviction() {
        val cache = WidgetCacheLogic.PreviewCache<String>(maxSize = 2)

        assertNull(cache.get("k1"))
        cache.put("k1", "p1")
        cache.put("k2", "p2")
        // Touch k1 so k2 becomes least-recently-used
        assertEquals("p1", cache.get("k1"))

        cache.put("k3", "p3")

        assertEquals(2, cache.size())
        assertEquals("p1", cache.get("k1"))
        assertNull(cache.get("k2"))
        assertEquals("p3", cache.get("k3"))
    }

    @Test
    fun cacheManagerConstantsAndInitialState_matchContract() {
        assertEquals(1024, WidgetCacheManager.WIDGET_HOST_ID)
        assertEquals(96, WidgetCacheManager.PREVIEW_CACHE_SIZE)
        assertFalse(WidgetCacheManager.hasLoadedFlow.value)
        assertTrue(WidgetCacheManager.allWidgetsFlow.value.isEmpty())
        assertNull(WidgetCacheManager.cachedPreview("non_existent_widget_key"))
    }
}
