package com.knownassurajit.app.launcher.voidlauncher.ui.screen

import android.app.Application
import com.knownassurajit.app.launcher.voidlauncher.MainUiState
import com.knownassurajit.app.launcher.voidlauncher.data.AppNotificationSummary
import com.knownassurajit.app.launcher.voidlauncher.data.NotificationGroup
import com.knownassurajit.app.launcher.voidlauncher.helper.LocalNotificationSummarizer
import com.knownassurajit.app.launcher.voidlauncher.helper.WidgetLayoutHelper
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidDimens
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.text.Collator
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt

@OptIn(ExperimentalCoroutinesApi::class)
class UiChallengerProbeTest {
    private val mainDispatcher = StandardTestDispatcher()

    private data class ProbeItem(
        val label: String,
        val lowercaseLabel: String,
    )

    private val fullSettingsIndex =
        SettingsSearchIndex(
            defaultLauncherTerms = listOf("Change default launcher", "Manage default home app settings"),
            appearanceTerms = listOf("Appearance", "Launcher font", "Google Sans", "Notification bar", "Animation speed"),
            homeLayoutTerms = listOf("Home", "Layout", "Show clock", "Show date", "Side margins"),
            screenTimeTerms = listOf("Home", "Screen time", "Usage access", "Screen time size"),
            clockTerms = listOf("Home", "Clock & date", "24-hour format", "Show seconds", "Clock opacity"),
            homeAppsTerms = listOf("Home", "Home apps", "App spacing", "Max home apps"),
            appDrawerTerms = listOf("App drawer", "Show alphabet categories", "Private Space", "Drawer text size"),
            gesturesTerms = listOf("Gestures & navigation", "Side swipes", "Swipe left", "Swipe right"),
            featuresTerms = listOf("Panels & features", "Widgets", "Notes", "Notification summary"),
            permissionsTerms = listOf("Permissions", "Notification listener", "Accessibility", "Usage access"),
            aboutTerms = listOf("About & system", "Developer credits", "Version", "Source code"),
        )

    @Before
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun naiveReferenceFilterAndGroup(
        items: List<ProbeItem>,
        query: String,
        locale: Locale,
    ): Map<String, List<ProbeItem>> {
        val needle = query.trim().lowercase(locale)
        return items
            .filter { needle.isEmpty() || it.lowercaseLabel.contains(needle) }
            .groupBy { it.label.firstOrNull()?.uppercase(locale) ?: "#" }
            .toSortedMap()
    }

    private fun referenceEvaluateSettingsSearch(
        query: String,
        index: SettingsSearchIndex,
    ): SettingsSearchFlags {
        val needle = query.trim()
        if (needle.isEmpty()) return SettingsSearchFlags.ALL_VISIBLE
        val matches: (List<String>) -> Boolean = { terms -> terms.any { it.contains(needle, ignoreCase = true) } }
        return SettingsSearchFlags(
            defaultLauncher = matches(index.defaultLauncherTerms),
            appearance = matches(index.appearanceTerms),
            homeLayout = matches(index.homeLayoutTerms),
            screenTime = matches(index.screenTimeTerms),
            clock = matches(index.clockTerms),
            homeApps = matches(index.homeAppsTerms),
            appDrawer = matches(index.appDrawerTerms),
            gestures = matches(index.gesturesTerms),
            features = matches(index.featuresTerms),
            permissions = matches(index.permissionsTerms),
            about = matches(index.aboutTerms),
        )
    }

    private fun notificationGroup(
        pkg: String,
        label: String = pkg,
        timestamp: Long = 1_000L,
        childCount: Int = 1,
    ): NotificationGroup =
        NotificationGroup(
            groupKey = pkg,
            packageName = pkg,
            appLabel = label,
            latestTimestamp = timestamp,
            childCount = childCount,
            highestImportance = 3,
            notifications = emptyList(),
        )

    private fun createSummaryViewModel(
        flow: MutableStateFlow<List<NotificationGroup>>,
        scope: TestScope,
        dismissed: MutableList<String> = mutableListOf(),
        textsByGroup: (NotificationGroup) -> List<String> = { listOf("${it.appLabel}: msg@${it.latestTimestamp}") },
    ): NotificationSummaryViewModel =
        NotificationSummaryViewModel(
            application = Application(),
            notificationsFlow = flow,
            summarizer = LocalNotificationSummarizer(),
            dismissPackageAction = { dismissed += it },
            computeDispatcher = StandardTestDispatcher(scope.testScheduler),
            debounceMs = NotificationSummaryViewModel.SUMMARY_DEBOUNCE_MS,
            groupTextExtractor = textsByGroup,
            groupKeyExtractor = { setOf("${it.packageName}:${it.latestTimestamp}") },
            summarizeAction = { texts ->
                texts
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .takeIf { it.isNotEmpty() }
                    ?.joinToString("\n") { "• $it" }
            },
        )

    // ---- Target 1: AppDrawerViewModel (filterAndGroupSorted & disambiguateKeys) ----

    @Test
    fun filterAndGroupSorted_matchesSortedMapReferenceOnAscii550ItemsAndQueries() {
        val locale = Locale.US
        val labels =
            buildList {
                add("")
                add("#Notes")
                add("1Password")
                for (i in 0 until 550) {
                    val letter = ('A' + (i % 26))
                    add("$letter-App-${i.toString().padStart(3, '0')}")
                }
            }.sorted()
        val entries = labels.map { ProbeItem(label = it, lowercaseLabel = it.lowercase(locale)) }

        for (query in listOf("", "   \t ", "app", "Z-App-5", "1pass", "zzz_no_match")) {
            val actual =
                filterAndGroupSorted(
                    items = entries,
                    labelOf = { it.label },
                    lowercaseOf = { it.lowercaseLabel },
                    query = query,
                    locale = locale,
                )
            val expected = naiveReferenceFilterAndGroup(entries, query, locale)
            assertEquals("Key order mismatch for query='$query'", expected.keys.toList(), actual.keys.toList())
            for ((k, expectedList) in expected) {
                assertEquals("Bucket mismatch for key='$k', query='$query'", expectedList, actual[k])
            }
        }
    }

    @Test
    fun filterAndGroupSorted_preservesCollatorOrderAndBucketsForUnicodeLabels() {
        val locale = Locale.US
        val collator = Collator.getInstance(locale)
        val labels =
            listOf(
                "",
                "Apple",
                "Äpple",
                "Banana",
                "Éclair",
                "Fossil",
                "日本語",
            ).sortedWith(collator)
        val entries = labels.map { ProbeItem(label = it, lowercaseLabel = it.lowercase(locale)) }

        val actual =
            filterAndGroupSorted(
                items = entries,
                labelOf = { it.label },
                lowercaseOf = { it.lowercaseLabel },
                query = "",
                locale = locale,
            )

        assertTrue("Empty label should bucket under '#'", actual.containsKey("#"))
        assertTrue("Japanese label should bucket under '日'", actual.containsKey("日"))
        // LinkedHashMap preserves Collator order: Ä stays before B, unlike UTF-16 toSortedMap()
        val keys = actual.keys.toList()
        assertTrue("Expected Ä before B in Collator-ordered keys=$keys", keys.indexOf("Ä") < keys.indexOf("B"))
        assertTrue("Expected É before F in Collator-ordered keys=$keys", keys.indexOf("É") < keys.indexOf("F"))

        // Differential check: UTF-16 toSortedMap() disagrees on accented key placement
        val naiveKeys = naiveReferenceFilterAndGroup(entries, "", locale).keys.toList()
        assertTrue("Naive toSortedMap places Ä after F in UTF-16 order", naiveKeys.indexOf("Ä") > naiveKeys.indexOf("F"))
    }

    @Test
    fun filterAndGroupSorted_doesNotEmitUnpairedSurrogateBucketKeyForAstralUnicode() {
        val locale = Locale.US
        val entries =
            listOf(
                ProbeItem("🚀Rocket", "🚀rocket"),
                ProbeItem("🔥Fire", "🔥fire"),
            )

        val actual =
            filterAndGroupSorted(
                items = entries,
                labelOf = { it.label },
                lowercaseOf = { it.lowercaseLabel },
                query = "",
                locale = locale,
            )

        for (key in actual.keys) {
            val isLoneSurrogate = key.length == 1 && Character.isSurrogate(key[0])
            assertFalse("Bucket key '${key.map { "\\u%04X".format(it.code) }}' is an unpaired UTF-16 surrogate", isLoneSurrogate)
        }
        assertEquals("Distinct astral emojis must not collapse into the same surrogate bucket", 2, actual.size)
    }

    @Test
    fun disambiguateKeys_handlesEmptyUniqueAndDuplicateShortcutsWithoutIndexChurn() {
        assertEquals(emptyList<String>(), disambiguateKeys(emptyList(), prefix = "drawer_A"))

        val unique = disambiguateKeys(listOf("pkg.a|0", "pkg.b|0", "pkg.c|0"), prefix = "drawer_A")
        assertEquals(listOf("drawer_A_pkg.a|0", "drawer_A_pkg.b|0", "drawer_A_pkg.c|0"), unique)

        val mixed =
            disambiguateKeys(
                rawIds = listOf("pkg.a_0_sc1", "pkg.b|0", "pkg.a_0_sc1", "pkg.c_0_sc2", "pkg.a_0_sc1"),
                prefix = "private",
            )
        assertEquals(
            listOf(
                "private_pkg.a_0_sc1",
                "private_pkg.b|0",
                "private_pkg.a_0_sc1#1",
                "private_pkg.c_0_sc2",
                "private_pkg.a_0_sc1#2",
            ),
            mixed,
        )
        assertEquals(mixed.size, mixed.toSet().size)
    }

    @Test
    fun disambiguateKeys_neverCollidesWhenRawShortcutIdAlreadyContainsHashSuffix() {
        val keys =
            disambiguateKeys(
                rawIds = listOf("pkg_0_sc", "pkg_0_sc", "pkg_0_sc#1"),
                prefix = "drawer_S",
            )
        assertEquals("Key collision detected in $keys", keys.size, keys.toSet().size)
    }

    // ---- Target 2: SettingsScreen (evaluateSettingsSearch) ----

    @Test
    fun evaluateSettingsSearch_matchesReferenceAcrossBlankGarbageAndTargetedQueries() {
        for (blank in listOf("", " ", "\t\n  ")) {
            assertSame(SettingsSearchFlags.ALL_VISIBLE, evaluateSettingsSearch(blank, fullSettingsIndex))
        }

        for (garbage in listOf("zzzz_unmatched_xyz", "###$$$%%%")) {
            val flags = evaluateSettingsSearch(garbage, fullSettingsIndex)
            assertEquals(referenceEvaluateSettingsSearch(garbage, fullSettingsIndex), flags)
            assertFalse(flags.anyVisible)
            assertFalse(flags.homeHeader)
        }

        val probeQueries =
            listOf(
                "  seconds ",
                "GOOGLE SANS",
                "Private Space",
                "swipe left",
                "widgets",
                "accessibility",
                "credits",
                "default launcher",
                "usage access",
                "Home",
            )
        for (query in probeQueries) {
            val actual = evaluateSettingsSearch(query, fullSettingsIndex)
            val expected = referenceEvaluateSettingsSearch(query, fullSettingsIndex)
            assertEquals("Mismatch for query='$query'", expected, actual)
        }
    }

    // ---- Target 3: HomeScreen (isClockSectionEnabled) ----

    @Test
    fun isClockSectionEnabled_exhaustiveEightBooleanCombinations() {
        val booleans = listOf(false, true)
        for (showClock in booleans) {
            for (showDate in booleans) {
                for (showScreenTime in booleans) {
                    val expected = showClock || showDate || showScreenTime
                    val emptyTextState =
                        MainUiState(
                            showClock = showClock,
                            showDate = showDate,
                            showScreenTime = showScreenTime,
                            currentTime = "",
                            currentDate = "",
                            screenTime = "",
                        )
                    val populatedTextState =
                        emptyTextState.copy(
                            currentTime = "10:08",
                            currentDate = "SUN, 13 DEC",
                            screenTime = "Screen time: 2h",
                        )
                    assertEquals(
                        "Failed for ($showClock, $showDate, $showScreenTime) with empty texts",
                        expected,
                        isClockSectionEnabled(emptyTextState),
                    )
                    assertEquals(
                        "Failed for ($showClock, $showDate, $showScreenTime) with populated texts",
                        expected,
                        isClockSectionEnabled(populatedTextState),
                    )
                }
            }
        }
    }

    // ---- Target 4: NotificationSummaryViewModel (concurrency & boundary) ----

    @Test
    fun notificationSummary_emptyFlowRemainsEmpty() =
        runTest(mainDispatcher) {
            val flow = MutableStateFlow<List<NotificationGroup>>(emptyList())
            val vm = createSummaryViewModel(flow, this)
            advanceUntilIdle()
            assertTrue(vm.summaries.value.isEmpty())

            flow.value = emptyList()
            advanceUntilIdle()
            assertTrue(vm.summaries.value.isEmpty())
        }

    @Test
    fun notificationSummary_dismissOnePackageWhileAnotherUpdates() =
        runTest(mainDispatcher) {
            val flow =
                MutableStateFlow(
                    listOf(
                        notificationGroup("com.pkg.a", "App A", timestamp = 1_000L),
                        notificationGroup("com.pkg.b", "App B", timestamp = 900L),
                    ),
                )
            val dismissed = mutableListOf<String>()
            val vm = createSummaryViewModel(flow, this, dismissed)
            advanceUntilIdle()
            assertEquals(listOf("com.pkg.a", "com.pkg.b"), vm.summaries.value.map { it.packageName })

            // Dismiss App A while App B updates (and App A is still present at the dismissed snapshot before cancellation lands)
            vm.dismissApp("com.pkg.a")
            flow.value =
                listOf(
                    notificationGroup("com.pkg.a", "App A", timestamp = 1_000L),
                    notificationGroup("com.pkg.b", "App B", timestamp = 2_000L),
                )
            advanceUntilIdle()

            assertEquals(listOf("com.pkg.a"), dismissed)
            val remaining = vm.summaries.value
            assertEquals(listOf("com.pkg.b"), remaining.map { it.packageName })
            val item = remaining.single()
            assertEquals(2_000L, item.latestTimestamp)
            assertFalse(item.isLoading)
            val summaryText = item.summary.orEmpty()
            assertTrue(summaryText.contains("2000"))

            // Upstream drops App A; App B remains updated
            flow.value = listOf(notificationGroup("com.pkg.b", "App B", timestamp = 2_500L))
            advanceUntilIdle()
            val afterDrop = vm.summaries.value
            assertEquals(listOf("com.pkg.b"), afterDrop.map { it.packageName })
            assertEquals(2_500L, afterDrop.single().latestTimestamp)
        }

    @Test
    fun notificationSummary_rapid100EventBurstDebouncedToSingleFinalBatch() =
        runTest(mainDispatcher) {
            val flow = MutableStateFlow<List<NotificationGroup>>(emptyList())
            val extractionCalls = AtomicInteger(0)
            val vm =
                createSummaryViewModel(
                    flow = flow,
                    scope = this,
                    textsByGroup = { group ->
                        extractionCalls.incrementAndGet()
                        listOf("${group.appLabel}@${group.latestTimestamp}")
                    },
                )
            val emissions = mutableListOf<ImmutableList<AppNotificationSummary>>()
            val collectJob = launch { vm.summaries.collect { emissions += it } }
            runCurrent()

            for (step in 1..100) {
                flow.value =
                    listOf(
                        notificationGroup("com.pkg.a", "App A", timestamp = step.toLong()),
                        notificationGroup("com.pkg.b", "App B", timestamp = step.toLong() + 1_000L),
                    )
                advanceTimeBy(5L)
                runCurrent()
            }

            // Still inside the 250ms debounce window after event 100
            advanceTimeBy(200L)
            runCurrent()
            assertEquals(0, extractionCalls.get())

            // Past debounce: exactly 1 batch of 2 packages extracted (not 200)
            advanceUntilIdle()
            assertEquals(2, extractionCalls.get())

            val nonEmpty = emissions.filter { it.isNotEmpty() }
            assertEquals(2, nonEmpty.size)
            assertTrue(nonEmpty[0].all { it.isLoading })
            assertTrue(nonEmpty[1].none { it.isLoading })
            assertEquals(listOf("com.pkg.b", "com.pkg.a"), nonEmpty[1].map { it.packageName })
            assertEquals(1_100L, nonEmpty[1][0].latestTimestamp)
            assertEquals(100L, nonEmpty[1][1].latestTimestamp)

            collectJob.cancel()
        }

    // ---- Target 5: WidgetsScreen (preview sizing & bounded dimension invariants) ----

    @Test
    fun widgetPreviewSizing_boundsZeroNegativeAndOversizedDimensions() {
        val previewHeightDp = VoidDimens.widgetPreviewCardHeight.value.toInt()
        assertEquals(96, previewHeightDp)

        val zeroWidth = WidgetLayoutHelper.previewCardWidthDp(0, 0, previewHeightDp)
        val negativeWidth = WidgetLayoutHelper.previewCardWidthDp(-1, 40, previewHeightDp)
        val oversizedSquare = WidgetLayoutHelper.previewCardWidthDp(8000, 8000, previewHeightDp)
        val oversizedWide = WidgetLayoutHelper.previewCardWidthDp(8000, 1, previewHeightDp)
        val oversizedTall = WidgetLayoutHelper.previewCardWidthDp(1, 8000, previewHeightDp)

        for (widthDp in listOf(zeroWidth, negativeWidth, oversizedSquare, oversizedWide, oversizedTall)) {
            assertTrue("previewCardWidthDp=$widthDp out of [96, 220]", widthDp in 96..220)
        }

        // Verify the exact bounded target pixel math used by WidgetsViewModel.decodeBoundedPreviewBitmap
        val densities = listOf(0.75f, 1f, 3f, 4f)
        val intrinsicCases = listOf(0 to 0, -1 to 40, 8000 to 8000)
        for (density in densities) {
            val safeDensity = density.coerceAtLeast(1f)
            val maxWidthPx = (oversizedWide * safeDensity).roundToInt().coerceAtLeast(1)
            val maxHeightPx = (previewHeightDp * safeDensity).roundToInt().coerceAtLeast(1)
            for ((intrinsicW, intrinsicH) in intrinsicCases) {
                val (targetW, targetH) =
                    if (intrinsicW <= 0 || intrinsicH <= 0) {
                        maxWidthPx to maxHeightPx
                    } else {
                        val scale = minOf(maxWidthPx.toFloat() / intrinsicW, maxHeightPx.toFloat() / intrinsicH, 1f)
                        (intrinsicW * scale).roundToInt().coerceAtLeast(1) to (intrinsicH * scale).roundToInt().coerceAtLeast(1)
                    }
                assertTrue("targetW=$targetW must be >= 1", targetW >= 1)
                assertTrue("targetH=$targetH must be >= 1", targetH >= 1)
                assertTrue("targetW=$targetW exceeds maxWidthPx=$maxWidthPx", targetW <= maxWidthPx)
                assertTrue("targetH=$targetH exceeds maxHeightPx=$maxHeightPx", targetH <= maxHeightPx)
            }
        }
    }
}
