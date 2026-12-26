package com.knownassurajit.app.launcher.voidlauncher.ui.screen

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class NotificationSummaryCacheTest {

    private data class FakeNotificationGroup(
        val packageName: String,
        val entries: List<Pair<String, Long>>,
    )

    @Before
    fun setUp() {
        NotificationSummaryCache.clear()
    }

    @After
    fun tearDown() {
        NotificationSummaryCache.clear()
    }

    @Test
    fun fingerprintFromEntries_isDeterministicAndSensitiveToKeysAndPostTimes() {
        val fp1 = NotificationSummaryCache.fingerprintFromEntries(
            listOf("0|pkg|1|tag|0" to 1_000L, "0|pkg|2|tag|0" to 2_000L)
        )
        val fpSame = NotificationSummaryCache.fingerprintFromEntries(
            listOf("0|pkg|1|tag|0" to 1_000L, "0|pkg|2|tag|0" to 2_000L)
        )
        val fpNewPostTime = NotificationSummaryCache.fingerprintFromEntries(
            listOf("0|pkg|1|tag|0" to 1_000L, "0|pkg|2|tag|0" to 2_500L)
        )
        val fpExtraItem = NotificationSummaryCache.fingerprintFromEntries(
            listOf("0|pkg|1|tag|0" to 1_000L, "0|pkg|2|tag|0" to 2_000L, "0|pkg|3|tag|0" to 3_000L)
        )

        assertEquals(fp1, fpSame)
        assertNotEquals(fp1, fpNewPostTime)
        assertNotEquals(fp1, fpExtraItem)
    }

    @Test
    fun fingerprintFromEntries_isCollisionResistantAgainstDelimiterCharactersInKeys() {
        val twoEntries = NotificationSummaryCache.fingerprintFromEntries(
            listOf("a" to 1L, "b" to 2L)
        )
        val embeddedSeparators = NotificationSummaryCache.fingerprintFromEntries(
            listOf("a@1|b" to 2L)
        )
        val prefixedColon = NotificationSummaryCache.fingerprintFromEntries(
            listOf("1:a" to 1L, "b" to 2L)
        )

        assertNotEquals(twoEntries, embeddedSeparators)
        assertNotEquals(twoEntries, prefixedColon)
        assertNotEquals(embeddedSeparators, prefixedColon)
    }

    @Test
    fun resolveSummariesWithCache_reusesCachedSummaryWithoutReinferenceWhenUnchanged() {
        val chatGroup = FakeNotificationGroup(
            packageName = "com.example.chat",
            entries = listOf("key1" to 10_000L),
        )
        val mailGroup = FakeNotificationGroup(
            packageName = "com.example.mail",
            entries = listOf("key2" to 20_000L),
        )

        val chatFp = NotificationSummaryCache.fingerprintFromEntries(chatGroup.entries)
        val mailFp = NotificationSummaryCache.fingerprintFromEntries(mailGroup.entries)
        NotificationSummaryCache.put(chatGroup.packageName, chatFp, "• Alice: On my way")
        NotificationSummaryCache.put(mailGroup.packageName, mailFp, "• Receipt #42")

        // Simulate navigating back and reopening NotificationSummaryScreen with identical notifications.
        val resolved = resolveSummariesWithCache(
            groups = listOf(mailGroup, chatGroup),
            packageSelector = { it.packageName },
            fingerprintSelector = { NotificationSummaryCache.fingerprintFromEntries(it.entries) },
        )

        assertEquals(2, resolved.size)
        assertEquals("• Receipt #42", resolved[0].cachedSummary)
        assertEquals("• Alice: On my way", resolved[1].cachedSummary)
    }

    @Test
    fun resolveSummariesWithCache_invalidatesOnlyChangedPackageAndEvictsRemovedPackages() {
        val pkgA = "com.example.a"
        val pkgB = "com.example.b"
        val pkgStale = "com.example.stale"

        val fpA = NotificationSummaryCache.fingerprintFromEntries(listOf("a1" to 100L))
        val fpBOld = NotificationSummaryCache.fingerprintFromEntries(listOf("b1" to 200L))
        val fpStale = NotificationSummaryCache.fingerprintFromEntries(listOf("s1" to 300L))

        NotificationSummaryCache.put(pkgA, fpA, "• Unchanged A")
        NotificationSummaryCache.put(pkgB, fpBOld, "• Old B")
        NotificationSummaryCache.put(pkgStale, fpStale, "• Gone")

        val updatedGroups = listOf(
            FakeNotificationGroup(pkgA, listOf("a1" to 100L)),
            FakeNotificationGroup(pkgB, listOf("b1" to 200L, "b2" to 400L)),
        )

        val resolved = resolveSummariesWithCache(
            groups = updatedGroups,
            packageSelector = { it.packageName },
            fingerprintSelector = { NotificationSummaryCache.fingerprintFromEntries(it.entries) },
        )

        // Package A remains a cache hit; Package B misses so inference runs for B only.
        assertEquals("• Unchanged A", resolved[0].cachedSummary)
        assertNull(resolved[1].cachedSummary)

        // Stale package no longer in activePackages is evicted immediately.
        assertFalse(NotificationSummaryCache.containsPackage(pkgStale))
        assertTrue(NotificationSummaryCache.containsPackage(pkgA))
    }

    @Test
    fun remove_evictsOnlyDismissedPackage() {
        val fpA = NotificationSummaryCache.fingerprintFromEntries(listOf("a1" to 100L))
        val fpB = NotificationSummaryCache.fingerprintFromEntries(listOf("b1" to 200L))
        NotificationSummaryCache.put("com.example.a", fpA, "• A")
        NotificationSummaryCache.put("com.example.b", fpB, "• B")

        NotificationSummaryCache.remove("com.example.a")

        assertFalse(NotificationSummaryCache.containsPackage("com.example.a"))
        assertEquals("• B", NotificationSummaryCache.get("com.example.b", fpB))
        assertEquals(1, NotificationSummaryCache.size())
    }
}
