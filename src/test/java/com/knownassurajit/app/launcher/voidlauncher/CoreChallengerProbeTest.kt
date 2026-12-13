package com.knownassurajit.app.launcher.voidlauncher

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.view.Gravity
import com.knownassurajit.app.launcher.voidlauncher.data.HomeAppSlot
import com.knownassurajit.app.launcher.voidlauncher.data.HomescreenPreferences
import com.knownassurajit.app.launcher.voidlauncher.data.NoteItem
import com.knownassurajit.app.launcher.voidlauncher.data.NoteRepository
import com.knownassurajit.app.launcher.voidlauncher.data.NoteStore
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs
import com.knownassurajit.app.launcher.voidlauncher.helper.AppCacheManager
import com.knownassurajit.app.launcher.voidlauncher.helper.NotificationService
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalCoroutinesApi::class)
class CoreChallengerProbeTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private class FakeSharedPreferences : SharedPreferences {
        private val data = linkedMapOf<String, Any?>()
        private val listeners = CopyOnWriteArrayList<SharedPreferences.OnSharedPreferenceChangeListener>()

        fun seed(vararg entries: Pair<String, Any?>) {
            synchronized(data) {
                entries.forEach { (key, value) ->
                    if (value == null) data.remove(key) else data[key] = value
                }
            }
        }

        override fun getAll(): MutableMap<String, *> = synchronized(data) { data.toMutableMap() }

        override fun getString(
            key: String?,
            defValue: String?,
        ): String? = synchronized(data) { (data[key] as? String) ?: defValue }

        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(
            key: String?,
            defValues: MutableSet<String>?,
        ): MutableSet<String>? = synchronized(data) { (data[key] as? Set<String>)?.toMutableSet() ?: defValues }

        override fun getInt(
            key: String?,
            defValue: Int,
        ): Int = synchronized(data) { (data[key] as? Int) ?: defValue }

        override fun getLong(
            key: String?,
            defValue: Long,
        ): Long = synchronized(data) { (data[key] as? Long) ?: defValue }

        override fun getFloat(
            key: String?,
            defValue: Float,
        ): Float = synchronized(data) { (data[key] as? Float) ?: defValue }

        override fun getBoolean(
            key: String?,
            defValue: Boolean,
        ): Boolean = synchronized(data) { (data[key] as? Boolean) ?: defValue }

        override fun contains(key: String?): Boolean = synchronized(data) { data.containsKey(key) }

        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {
            if (listener != null && !listeners.contains(listener)) {
                listeners.add(listener)
            }
        }

        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {
            listeners.remove(listener)
        }

        override fun edit(): SharedPreferences.Editor =
            object : SharedPreferences.Editor {
                private val pending = linkedMapOf<String, Any?>()
                private var clearAll = false

                override fun putString(
                    key: String?,
                    value: String?,
                ): SharedPreferences.Editor = apply { if (key != null) pending[key] = value }

                override fun putStringSet(
                    key: String?,
                    values: MutableSet<String>?,
                ): SharedPreferences.Editor = apply { if (key != null) pending[key] = values?.toSet() }

                override fun putInt(
                    key: String?,
                    value: Int,
                ): SharedPreferences.Editor = apply { if (key != null) pending[key] = value }

                override fun putLong(
                    key: String?,
                    value: Long,
                ): SharedPreferences.Editor = apply { if (key != null) pending[key] = value }

                override fun putFloat(
                    key: String?,
                    value: Float,
                ): SharedPreferences.Editor = apply { if (key != null) pending[key] = value }

                override fun putBoolean(
                    key: String?,
                    value: Boolean,
                ): SharedPreferences.Editor = apply { if (key != null) pending[key] = value }

                override fun remove(key: String?): SharedPreferences.Editor = apply { if (key != null) pending[key] = null }

                override fun clear(): SharedPreferences.Editor = apply { clearAll = true }

                override fun commit(): Boolean {
                    apply()
                    return true
                }

                override fun apply() {
                    val changedKeys = mutableListOf<String>()
                    synchronized(data) {
                        if (clearAll) {
                            changedKeys.addAll(data.keys)
                            data.clear()
                        }
                        pending.forEach { (key, value) ->
                            if (value == null) {
                                data.remove(key)
                            } else {
                                data[key] = value
                            }
                            changedKeys.add(key)
                        }
                    }
                    listeners.forEach { listener ->
                        changedKeys.forEach { key ->
                            listener.onSharedPreferenceChanged(this@FakeSharedPreferences, key)
                        }
                    }
                }
            }
    }

    private class FakePrefsApplication(
        private val sharedPrefs: SharedPreferences,
    ) : Application() {
        override fun getApplicationContext(): Context = this

        override fun getSharedPreferences(
            name: String?,
            mode: Int,
        ): SharedPreferences = sharedPrefs
    }

    private fun createPrefs(sharedPrefs: FakeSharedPreferences = FakeSharedPreferences()): Prefs {
        sharedPrefs.seed(
            "SWIPE_SIDES_BY_FINGER" to true,
            "MAX_HOME_APPS" to 10,
        )
        val constructor = Prefs::class.java.getDeclaredConstructor(Context::class.java)
        constructor.isAccessible = true
        return constructor.newInstance(FakePrefsApplication(sharedPrefs))
    }

    private fun createNoteRepo(sharedPrefs: FakeSharedPreferences = FakeSharedPreferences()): Pair<NoteStore, NoteRepository> {
        val store =
            NoteStore(
                prefs = sharedPrefs,
                ioDispatcher = UnconfinedTestDispatcher(),
                logWarn = {},
            )
        return store to NoteRepository(store)
    }

    @Before
    fun setUp() {
        AppCacheManager.resetForTest()
        NotificationService.invalidateAppLabelCache(null)
    }

    @After
    fun tearDown() {
        AppCacheManager.resetForTest()
        NotificationService.invalidateAppLabelCache(null)
    }

    // -------------------------------------------------------------------------
    // 1. Prefs (HOME_APPS_VERSION reactivity & atomicity)
    // -------------------------------------------------------------------------

    @Test
    fun homescreenPreferences_equalsAndCopySemantics_trackHomeAppsVersion() {
        val base =
            HomescreenPreferences(
                appHorizontalAlignment = Gravity.START,
                appVerticalAlignment = Gravity.BOTTOM,
                clockHorizontalAlignment = Gravity.START,
                clockVerticalAlignment = Gravity.BOTTOM,
                showClock = true,
                showDate = true,
                showScreenTime = true,
                showHomeApps = true,
                maxApps = 10,
                clockSectionWeight = 0.35f,
                clockSizeScale = 1.0f,
                dateSizeScale = 1.0f,
                screenTimeSizeScale = 1.0f,
                homeSectionOrder = "clock_first",
                homeTextSizeScale = 1.0f,
                appDrawerTextSizeScale = 1.0f,
                appSpacingDp = 16f,
                showStatusBar = false,
                leftSwipeAction = Prefs.SwipeAction.WIDGETS,
                rightSwipeAction = Prefs.SwipeAction.NOTIFICATION_SUMMARY,
                enableGestures = true,
                enableSwipeDownNotifications = true,
                appFont = "google_sans",
                use24HourClock = false,
                showSeconds = false,
                privateSpacePlacement = Prefs.PrivateSpacePlacement.BOTTOM,
                animationSpeed = Prefs.AnimationSpeed.STANDARD,
                contentSwipeToBack = true,
            )

        val bumped = base.copy(homeAppsVersion = 42L)
        assertNotEquals(base, bumped)
        assertEquals(0L, base.homeAppsVersion)
        assertEquals(42L, bumped.homeAppsVersion)
        assertEquals(base.copy(homeAppsVersion = 42L), bumped)
        assertEquals(base.maxApps, bumped.maxApps)
        assertEquals(base.appFont, bumped.appFont)

        val uiBefore = MainUiState(currentTime = "11:11", batteryLevel = 77)
        val uiAfter = uiBefore.withHomescreenPreferences(bumped)
        assertEquals("11:11", uiAfter.currentTime)
        assertEquals(77, uiAfter.batteryLevel)
        assertEquals(10, uiAfter.homeAppsCount)
    }

    @Test
    fun setAppAtLocation_respectsBumpVersionFlag() {
        val prefs = createPrefs()
        val initialVersion = prefs.homescreenPreferences.value.homeAppsVersion

        prefs.setAppAtLocation(
            location = 1,
            appName = "Alpha",
            appPackage = "com.example.alpha",
            appClassName = "com.example.alpha.Main",
            appUser = "UserHandle{0}",
            isShortcut = false,
            shortcutId = "",
            bumpVersion = false,
        )
        assertEquals("Alpha", prefs.getAppName(1))
        assertEquals(initialVersion, prefs.homescreenPreferences.value.homeAppsVersion)
        assertEquals(initialVersion, prefs.currentHomescreenPreferences().homeAppsVersion)

        prefs.setAppAtLocation(
            location = 2,
            appName = "Beta",
            appPackage = "com.example.beta",
            appClassName = null,
            appUser = "UserHandle{0}",
            isShortcut = true,
            shortcutId = "sc_beta",
            bumpVersion = true,
        )
        assertEquals("Beta", prefs.getAppName(2))
        assertTrue(prefs.getIsShortcut(2))
        assertEquals("sc_beta", prefs.getShortcutId(2))
        assertEquals(initialVersion + 1L, prefs.homescreenPreferences.value.homeAppsVersion)
    }

    @Test
    fun swapAppLocations_bumpsHomeAppsVersionOnceAndSwapsWithoutTornState() =
        runTest(UnconfinedTestDispatcher()) {
            val prefs = createPrefs()
            prefs.setAppAtLocation(
                location = 1,
                appName = "First",
                appPackage = "com.first",
                appClassName = "com.first.Main",
                appUser = "UserHandle{0}",
                isShortcut = false,
                shortcutId = "",
                bumpVersion = false,
            )
            prefs.setAppAtLocation(
                location = 5,
                appName = "Fifth Shortcut",
                appPackage = "com.fifth",
                appClassName = null,
                appUser = "UserHandle{10}",
                isShortcut = true,
                shortcutId = "sc_5",
                bumpVersion = false,
            )

            val observedStates = mutableListOf<Triple<Long, String, String>>()
            val collectJob =
                launch {
                    prefs.homescreenPreferences.collect { hs ->
                        observedStates += Triple(hs.homeAppsVersion, prefs.getAppName(1), prefs.getAppName(5))
                    }
                }

            val startVersion = prefs.homescreenPreferences.value.homeAppsVersion
            prefs.swapAppLocations(1, 5)

            // Same-slot swap is a pure no-op and must not bump version.
            prefs.swapAppLocations(3, 3)

            assertEquals(
                listOf(
                    Triple(startVersion, "First", "Fifth Shortcut"),
                    Triple(startVersion + 1L, "Fifth Shortcut", "First"),
                ),
                observedStates,
            )
            assertEquals("com.fifth", prefs.getAppPackage(1))
            assertTrue(prefs.getIsShortcut(1))
            assertEquals("sc_5", prefs.getShortcutId(1))
            assertEquals("UserHandle{10}", prefs.getAppUser(1))

            assertEquals("com.first", prefs.getAppPackage(5))
            assertEquals("com.first.Main", prefs.getAppActivityClassName(5))
            assertFalse(prefs.getIsShortcut(5))
            assertEquals("", prefs.getShortcutId(5))

            collectJob.cancel()
        }

    @Test
    fun swapAppLocations_withOutOfBoundsLocation_doesNotCorruptValidSlot() {
        val prefs = createPrefs()
        prefs.setAppAtLocation(
            location = 1,
            appName = "Protected",
            appPackage = "com.protected",
            appClassName = "com.protected.Main",
            appUser = "UserHandle{0}",
            isShortcut = false,
            shortcutId = "",
            bumpVersion = true,
        )
        val versionBefore = prefs.homescreenPreferences.value.homeAppsVersion

        prefs.swapAppLocations(0, 1)

        assertEquals("Protected", prefs.getAppName(1))
        assertEquals("com.protected", prefs.getAppPackage(1))
        assertEquals(versionBefore, prefs.homescreenPreferences.value.homeAppsVersion)
    }

    @Test
    fun replaceHomeApps_handlesMaxListAndEmptyListAtomically() =
        runTest(UnconfinedTestDispatcher()) {
            val prefs = createPrefs()
            val emissions = mutableListOf<Long>()
            val collectJob =
                launch {
                    prefs.homescreenPreferences.collect { emissions += it.homeAppsVersion }
                }

            val twelveSlots =
                (1..12).map { index ->
                    HomeAppSlot(
                        label = "App $index",
                        packageName = "com.pkg.$index",
                        activityClassName = if (index % 2 == 0) null else "com.pkg.$index.Main",
                        userString = "UserHandle{0}",
                        isShortcut = index % 2 == 0,
                        shortcutId = if (index % 2 == 0) "sc_$index" else "",
                    )
                }

            prefs.replaceHomeApps(twelveSlots, maxSlots = 10)
            for (slot in 1..10) {
                assertEquals("App $slot", prefs.getAppName(slot))
                assertEquals("com.pkg.$slot", prefs.getAppPackage(slot))
            }
            assertEquals("", prefs.getAppName(11))

            prefs.replaceHomeApps(emptyList(), maxSlots = 10)
            for (slot in 1..10) {
                assertEquals("", prefs.getAppName(slot))
                assertEquals("", prefs.getAppPackage(slot))
                assertFalse(prefs.getIsShortcut(slot))
                assertEquals("", prefs.getShortcutId(slot))
            }

            assertEquals(listOf(0L, 1L, 2L), emissions)
            collectJob.cancel()
        }

    // -------------------------------------------------------------------------
    // 2. MainUiViewModel (HomeClockState, boundary delays, date rollover)
    // -------------------------------------------------------------------------

    @Test
    fun computeNextClockDelayMillis_exactBoundariesAreAlwaysAtLeastOneMilli() {
        val zone = ZoneId.of("UTC")
        val exactMinuteStart = ZonedDateTime.of(2026, 12, 13, 0, 0, 0, 0, zone)
        assertEquals(1_000L, MainUiViewModel.computeNextClockDelayMillis(exactMinuteStart, showSeconds = true))
        assertEquals(60_000L, MainUiViewModel.computeNextClockDelayMillis(exactMinuteStart, showSeconds = false))

        val endOfMinute999Ms = ZonedDateTime.of(2026, 12, 13, 23, 59, 59, 999_000_000, zone)
        assertEquals(1L, MainUiViewModel.computeNextClockDelayMillis(endOfMinute999Ms, showSeconds = true))
        assertEquals(1L, MainUiViewModel.computeNextClockDelayMillis(endOfMinute999Ms, showSeconds = false))

        val endOfMinuteMaxNano = ZonedDateTime.of(2026, 12, 13, 23, 59, 59, 999_999_999, zone)
        assertEquals(1L, MainUiViewModel.computeNextClockDelayMillis(endOfMinuteMaxNano, showSeconds = true))
        assertEquals(1L, MainUiViewModel.computeNextClockDelayMillis(endOfMinuteMaxNano, showSeconds = false))

        val nanosToProbe = listOf(0, 1, 500_000_000, 999_000_000, 999_999_999)
        for (sec in 0..59) {
            for (nano in nanosToProbe) {
                val instant = ZonedDateTime.of(2026, 12, 13, 12, 0, sec, nano, zone)
                val secDelay = MainUiViewModel.computeNextClockDelayMillis(instant, showSeconds = true)
                val minDelay = MainUiViewModel.computeNextClockDelayMillis(instant, showSeconds = false)
                assertTrue("secDelay=$secDelay out of bounds for sec=$sec nano=$nano", secDelay in 1L..1_000L)
                assertTrue("minDelay=$minDelay out of bounds for sec=$sec nano=$nano", minDelay in 1L..60_000L)
            }
        }
    }

    @Test
    fun formatTimeAndDate_handles12h24hAndMidnightRollover() {
        val zone = ZoneId.of("UTC")
        val beforeMidnight = ZonedDateTime.of(2026, 12, 13, 23, 59, 59, 0, zone)
        val atMidnight = ZonedDateTime.of(2026, 12, 14, 0, 0, 0, 0, zone)
        val atNoon = ZonedDateTime.of(2026, 12, 14, 12, 0, 0, 0, zone)
        val yearEndBefore = ZonedDateTime.of(2026, 12, 31, 23, 59, 59, 0, zone)
        val newYearAfter = ZonedDateTime.of(2027, 1, 1, 0, 0, 0, 0, zone)

        assertEquals("11:59 PM", MainUiViewModel.formatTime(beforeMidnight, use24HourClock = false, showSeconds = false, Locale.US))
        assertEquals("11:59:59 PM", MainUiViewModel.formatTime(beforeMidnight, use24HourClock = false, showSeconds = true, Locale.US))
        assertEquals("23:59", MainUiViewModel.formatTime(beforeMidnight, use24HourClock = true, showSeconds = false, Locale.US))
        assertEquals("23:59:59", MainUiViewModel.formatTime(beforeMidnight, use24HourClock = true, showSeconds = true, Locale.US))
        assertEquals("SUN, 13 DEC", MainUiViewModel.formatDate(beforeMidnight, Locale.US))

        assertEquals("12:00 AM", MainUiViewModel.formatTime(atMidnight, use24HourClock = false, showSeconds = false, Locale.US))
        assertEquals("12:00:00 AM", MainUiViewModel.formatTime(atMidnight, use24HourClock = false, showSeconds = true, Locale.US))
        assertEquals("00:00", MainUiViewModel.formatTime(atMidnight, use24HourClock = true, showSeconds = false, Locale.US))
        assertEquals("00:00:00", MainUiViewModel.formatTime(atMidnight, use24HourClock = true, showSeconds = true, Locale.US))
        assertEquals("MON, 14 DEC", MainUiViewModel.formatDate(atMidnight, Locale.US))

        assertEquals("12:00 PM", MainUiViewModel.formatTime(atNoon, use24HourClock = false, showSeconds = false, Locale.US))
        assertEquals("12:00", MainUiViewModel.formatTime(atNoon, use24HourClock = true, showSeconds = false, Locale.US))

        assertEquals("THU, 31 DEC", MainUiViewModel.formatDate(yearEndBefore, Locale.US))
        assertEquals("FRI, 1 JAN", MainUiViewModel.formatDate(newYearAfter, Locale.US))

        val clockState = HomeClockState(currentTime = "12:00 AM", currentDate = "MON, 14 DEC", batteryLevel = 88, screenTime = "1h 2m")
        assertNotEquals(HomeClockState(), clockState)
        assertEquals(clockState, clockState.copy())
    }

    // -------------------------------------------------------------------------
    // 3. AppCacheManager (0.0.0.11 JSON upgrade & concurrency)
    // -------------------------------------------------------------------------

    @Test
    fun decodeEntries_handlesLegacy00011OmittedFieldsUnknownKeysAndNullActivityClass() {
        val legacyJson =
            """
            [
              {
                "type": "App",
                "appLabel": "NoActivity",
                "appPackage": "com.example.noactivity",
                "user": "UserHandle{0}",
                "extraV11Key": "legacy-value",
                "nestedUnknown": {"a": 1}
              },
              {
                "type": "App",
                "appLabel": "NullActivity",
                "appPackage": "com.example.nullactivity",
                "user": "UserHandle{0}",
                "activityClassName": null
              },
              {
                "type": "PinnedShortcut",
                "appLabel": "QuickNote",
                "appPackage": "com.example.notes",
                "user": "UserHandle{0}"
              }
            ]
            """.trimIndent()

        val entries = AppCacheManager.decodeEntries(legacyJson)
        assertEquals(3, entries.size)

        assertNull(entries[0].activityClassName)
        assertFalse(entries[0].isNew)
        assertEquals("", entries[0].shortcutId)

        assertNull(entries[1].activityClassName)
        assertFalse(entries[1].isNew)

        assertEquals("PinnedShortcut", entries[2].type)
        assertEquals("", entries[2].shortcutId)
        assertNull(entries[2].activityClassName)
    }

    @Test
    fun initializeFromDirWith_malformedArrayElement_triggersFallbackCleanly() =
        runTest {
            val dir = tempFolder.newFolder("malformed_element_cache")
            File(dir, "apps_cache.json").writeText(
                """
                [
                  {"type": "App", "appLabel": "Good", "appPackage": "com.good", "user": "UserHandle{0}"},
                  "corrupt-element",
                  {"type": "App", "appLabel": "After", "appPackage": "com.after", "user": "UserHandle{0}"}
                ]
                """.trimIndent(),
            )

            val warnings = mutableListOf<String>()
            var fallbackCalls = 0
            val loaded =
                AppCacheManager.initializeFromDirWith(
                    filesDir = dir,
                    onLogWarn = { warnings += it },
                    onEntriesLoaded = { true },
                    onSyncFallback = { fallbackCalls++ },
                )

            assertFalse(loaded)
            assertEquals(1, fallbackCalls)
            assertEquals(1, warnings.size)
            assertTrue(warnings.single().startsWith("cache_init_failed"))
        }

    @Test
    fun syncIfNeededWith_markDirtyOverridesFreshCacheAndClockSkewTriggersResync() =
        runTest {
            val dir = tempFolder.newFolder("dirty_override_cache")
            val cacheFile = File(dir, "apps_cache.json")
            cacheFile.writeText("""[{"type": "App", "appLabel": "Cached"}]""")

            val nowMs = 2_000_000L
            cacheFile.setLastModified(nowMs - 5_000L)
            AppCacheManager.currentTimeMillisProvider = { nowMs }

            var elapsed = 100_000L
            AppCacheManager.elapsedTimeProvider = { elapsed }

            // Mark dirty before cold init finishes: fresh cache must NOT suppress pending sync.
            AppCacheManager.markDirty()
            var fallbackCalls = 0
            val loaded =
                AppCacheManager.initializeFromDirWith(
                    filesDir = dir,
                    onLogWarn = {},
                    onEntriesLoaded = { entries -> entries.isNotEmpty() },
                    onSyncFallback = { fallbackCalls++ },
                )
            assertTrue(loaded)
            assertEquals(0, fallbackCalls)

            var syncCalls = 0
            assertTrue(
                AppCacheManager.syncIfNeededWith(minIntervalMs = AppCacheManager.DEFAULT_MIN_INTERVAL_MS) {
                    syncCalls++
                    AppCacheManager.recordSyncedForTest(elapsed)
                },
            )
            assertEquals(1, syncCalls)

            // Within interval and clean -> throttled.
            elapsed = 150_000L
            assertFalse(
                AppCacheManager.syncIfNeededWith(minIntervalMs = AppCacheManager.DEFAULT_MIN_INTERVAL_MS) {
                    syncCalls++
                    AppCacheManager.recordSyncedForTest(elapsed)
                },
            )
            assertEquals(1, syncCalls)

            // Backwards elapsed clock skew (delta < 0) -> triggers sync.
            elapsed = 50_000L
            assertTrue(
                AppCacheManager.syncIfNeededWith(minIntervalMs = AppCacheManager.DEFAULT_MIN_INTERVAL_MS) {
                    syncCalls++
                    AppCacheManager.recordSyncedForTest(elapsed)
                },
            )
            assertEquals(2, syncCalls)
        }

    @Test
    fun concurrentInitializeAndTenSyncIfNeededCalls_areMutexSerializedWithoutDuplicateSync() =
        runTest {
            val dir = tempFolder.newFolder("concurrent_multi_sync")
            AppCacheManager.elapsedTimeProvider = { 75_000L }

            val syncCalls = AtomicInteger(0)
            val fallbackStarted = CompletableDeferred<Unit>()
            val allowFallbackFinish = CompletableDeferred<Unit>()

            val initJob =
                async(Dispatchers.Default) {
                    AppCacheManager.initializeFromDirWith(
                        filesDir = dir,
                        onLogWarn = {},
                        onEntriesLoaded = { false },
                        onSyncFallback = {
                            fallbackStarted.complete(Unit)
                            allowFallbackFinish.await()
                            syncCalls.incrementAndGet()
                            AppCacheManager.recordSyncedForTest(75_000L)
                        },
                    )
                }

            fallbackStarted.await()
            val waitingSyncJobs =
                (1..10).map {
                    async(Dispatchers.Default) {
                        AppCacheManager.syncIfNeededWith(minIntervalMs = AppCacheManager.DEFAULT_MIN_INTERVAL_MS) {
                            syncCalls.incrementAndGet()
                            AppCacheManager.recordSyncedForTest(75_000L)
                        }
                    }
                }
            withContext(Dispatchers.Default) { delay(25) }
            allowFallbackFinish.complete(Unit)

            assertFalse(initJob.await())
            assertTrue(waitingSyncJobs.awaitAll().none { it })
            assertEquals(1, syncCalls.get())
        }

    // -------------------------------------------------------------------------
    // 4. NoteRepository (stress & corrupt resilience)
    // -------------------------------------------------------------------------

    @Test
    fun parseNotes_skipsCorruptFieldTypesWithoutCrashingOrDroppingValidNotes() =
        runTest {
            val prefs = FakeSharedPreferences()
            prefs
                .edit()
                .putString(
                    "notes_json",
                    """
                    [
                      {"id": 100, "text": "Valid first", "priority": 1, "createdAt": 100},
                      {"id": [1], "text": "Corrupt array id"},
                      {"id": 200, "text": ["Corrupt array text"]},
                      {"id": 300, "text": "Corrupt reminder object", "reminderTime": {"nested": 1}},
                      {"id": 400, "text": "Valid second", "isStarred": true, "priority": 2, "createdAt": 400}
                    ]
                    """.trimIndent(),
                ).apply()

            val (_, repo) = createNoteRepo(prefs)
            val notes = repo.loadAllNotes()
            assertEquals(listOf(400L, 100L), notes.map { it.id })
        }

    @Test
    fun reminderUpdateAndToggleComplete_preservesSortInvariants() =
        runTest {
            val prefs = FakeSharedPreferences()
            val (_, repo) = createNoteRepo(prefs)

            val afterA = repo.addNoteAsync("Note A")
            val idA = afterA.single().id
            val afterB = repo.addNoteAsync("Note B")
            val idB = afterB.first { it.text == "Note B" }.id
            val afterC = repo.addNoteAsync("Note C")
            val idC = afterC.first { it.text == "Note C" }.id

            // Star A so order is [A (starred), C (priority 3), B (priority 2)].
            val starred = repo.toggleStarredAsync(idA)
            assertEquals(listOf(idA, idC, idB), starred.map { it.id })

            // Adding or clearing reminder on C must NOT change sort order.
            val reminded = repo.updateNoteReminderAsync(idC, 123_456_789L)
            assertEquals(listOf(idA, idC, idB), reminded.map { it.id })
            assertEquals(123_456_789L, reminded.first { it.id == idC }.reminderTime)

            // Completing A moves it after all active notes while keeping isStarred; uncompleting restores top position.
            val completedA = repo.toggleCompleteAsync(idA)
            assertEquals(listOf(idC, idB, idA), completedA.map { it.id })
            assertTrue(completedA.last().isCompleted)

            val completedC = repo.toggleCompleteAsync(idC)
            assertEquals(listOf(idB, idA, idC), completedC.map { it.id })
            assertEquals(123_456_789L, completedC.last().reminderTime)

            val uncompletedC = repo.toggleCompleteAsync(idC)
            assertEquals(listOf(idC, idB, idA), uncompletedC.map { it.id })
            assertEquals(123_456_789L, uncompletedC.first().reminderTime)
        }

    @Test
    fun concurrent50WayMixedSyncAndAsyncOperations_maintainCacheAndPersistenceCoherence() =
        runTest {
            val prefs = FakeSharedPreferences()
            val store =
                NoteStore(
                    prefs = prefs,
                    ioDispatcher = Dispatchers.IO,
                    logWarn = {},
                )
            val repo = NoteRepository(store)

            val seedIds = (1..10).map { idx -> repo.addNote("Seed #$idx").id }

            val jobs =
                (1..50).map { index ->
                    async(Dispatchers.Default) {
                        when (index % 5) {
                            0 -> {
                                repo.addNoteAsync("Added Async #$index")
                                Unit
                            }
                            1 -> {
                                repo.addNote("Added Sync #$index")
                                Unit
                            }
                            2 -> {
                                val target = seedIds[index % seedIds.size]
                                if (index % 2 == 0) repo.toggleCompleteAsync(target) else repo.toggleComplete(target)
                            }
                            3 -> {
                                val target = seedIds[index % seedIds.size]
                                if (index % 2 == 0) {
                                    repo.updateNoteReminderAsync(target, 50_000L + index)
                                } else {
                                    repo.updateNoteReminder(target, 50_000L + index)
                                }
                            }
                            else -> {
                                val target = seedIds[index % seedIds.size]
                                if (index % 2 == 0) repo.toggleStarredAsync(target) else repo.toggleStarred(target)
                            }
                        }
                    }
                }
            jobs.awaitAll()

            val expectedComparator =
                compareBy<NoteItem> { it.isCompleted }
                    .thenByDescending { it.isStarred }
                    .thenByDescending { it.priority }
                    .thenByDescending { it.createdAt }

            val finalNotes = repo.loadAllNotes()
            // 10 seeded + 20 added (index % 5 == 0 or 1 for 1..50 -> 10 + 10 = 20)
            assertEquals(30, finalNotes.size)
            assertEquals(30, finalNotes.map { it.id }.toSet().size)
            assertEquals(finalNotes.sortedWith(expectedComparator), finalNotes)

            // Fresh store reading from the same SharedPreferences must match the in-memory cache bit-for-bit.
            val (_, freshRepo) = createNoteRepo(prefs)
            assertEquals(finalNotes, freshRepo.loadAllNotes())
        }

    // -------------------------------------------------------------------------
    // 5. NotificationService (label cache invalidation & unbound safety)
    // -------------------------------------------------------------------------

    @Test
    fun notificationService_unboundDismissAndCacheInvalidation_areSafe() {
        assertTrue(NotificationService.notificationsState.value.isEmpty())
        NotificationService.dismissNotification("non-existent-key")
        NotificationService.dismissNotificationsForPackage("com.example.missing")
        NotificationService.dismissAll()

        NotificationService.invalidateAppLabelCache("com.example.app")
        NotificationService.invalidateAppLabelCache("")
        NotificationService.invalidateAppLabelCache("   ")
        NotificationService.invalidateAppLabelCache(null)
        assertTrue(NotificationService.notificationsState.value.isEmpty())
    }
}
