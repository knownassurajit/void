package com.knownassurajit.app.launcher.voidlauncher.ui.screen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class AppDrawerScrollTest {
    private val pull = 300f
    private val velocity = 3000f

    @Test
    fun aLongPullPastTheTopClosesTheDrawer() {
        assertTrue(
            DrawerScrollConnection.shouldClose(
                pulledPx = 320f,
                releaseVelocityY = 0f,
                closePullPx = pull,
                closeVelocityPx = velocity,
            ),
        )
    }

    @Test
    fun aShortPullClosesOnlyWhenReleasedFastDownward() {
        assertTrue(
            DrawerScrollConnection.shouldClose(
                pulledPx = 40f,
                releaseVelocityY = 3500f,
                closePullPx = pull,
                closeVelocityPx = velocity,
            ),
        )
        assertFalse(
            DrawerScrollConnection.shouldClose(
                pulledPx = 40f,
                releaseVelocityY = 800f,
                closePullPx = pull,
                closeVelocityPx = velocity,
            ),
        )
    }

    @Test
    fun aFastFlingThatNeverPulledAtTheTopDoesNotClose() {
        // Flinging down from the middle of the list only scrolls it to the top.
        assertFalse(
            DrawerScrollConnection.shouldClose(
                pulledPx = 0f,
                releaseVelocityY = 9000f,
                closePullPx = pull,
                closeVelocityPx = velocity,
            ),
        )
    }

    @Test
    fun filterAndGroupSorted_preservesSortedBucketOrderWithoutReSorting() {
        val entries =
            listOf(
                "1Password" to "1password",
                "Alpha" to "alpha",
                "Apex" to "apex",
                "Beta" to "beta",
                "Camera" to "camera",
            )
        val grouped =
            filterAndGroupSorted(
                items = entries,
                labelOf = { it.first },
                lowercaseOf = { it.second },
                query = "",
                locale = Locale.US,
            )
        assertEquals(listOf("1", "A", "B", "C"), grouped.keys.toList())
        assertEquals(listOf("Alpha", "Apex"), grouped.getValue("A").map { it.first })
    }

    @Test
    fun filterAndGroupSorted_filtersUsingPreIndexedLowercase() {
        val entries =
            listOf(
                "Browser" to "browser",
                "Camera" to "camera",
                "Messages" to "messages",
            )
        val grouped =
            filterAndGroupSorted(
                items = entries,
                labelOf = { it.first },
                lowercaseOf = { it.second },
                query = "  CAM ",
                locale = Locale.US,
            )
        assertEquals(listOf("C"), grouped.keys.toList())
        assertEquals(listOf("Camera"), grouped.getValue("C").map { it.first })
    }

    @Test
    fun disambiguateKeys_keepsUniqueIdsStableAndOnlySuffixesDuplicates() {
        val keys =
            disambiguateKeys(
                rawIds = listOf("pkg.a", "pkg.b", "pkg.a", "pkg.c", "pkg.a"),
                prefix = "drawer_P",
            )
        assertEquals(
            listOf(
                "drawer_P_pkg.a",
                "drawer_P_pkg.b",
                "drawer_P_pkg.a#1",
                "drawer_P_pkg.c",
                "drawer_P_pkg.a#2",
            ),
            keys,
        )
    }

    @Test
    fun disambiguateKeys_neverCollidesWithRawIdsContainingHashSuffix() {
        val keys =
            disambiguateKeys(
                rawIds = listOf("pkg_0_sc", "pkg_0_sc", "pkg_0_sc#1", "pkg_0_sc#1"),
                prefix = "drawer_S",
            )
        assertEquals(keys.size, keys.toSet().size)
        assertEquals(
            listOf(
                "drawer_S_pkg_0_sc",
                "drawer_S_pkg_0_sc#1",
                "drawer_S_pkg_0_sc#1#1",
                "drawer_S_pkg_0_sc#1#2",
            ),
            keys,
        )
    }

    @Test
    fun filterAndGroupSorted_usesFullUnicodeCodePointForAstralPrefixes() {
        val entries =
            listOf(
                "🚀Rocket" to "🚀rocket",
                "🔥Fire" to "🔥fire",
                "Alpha" to "alpha",
            )
        val grouped =
            filterAndGroupSorted(
                items = entries,
                labelOf = { it.first },
                lowercaseOf = { it.second },
                query = "",
                locale = Locale.US,
            )
        assertEquals(listOf("🚀", "🔥", "A"), grouped.keys.toList())
    }
}
