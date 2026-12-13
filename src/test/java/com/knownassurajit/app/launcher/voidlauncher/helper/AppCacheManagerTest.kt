package com.knownassurajit.app.launcher.voidlauncher.helper

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

class AppCacheManagerTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Before
    fun setUp() {
        AppCacheManager.resetForTest()
    }

    @After
    fun tearDown() {
        AppCacheManager.resetForTest()
    }

    @Test
    fun decodeEntries_migratesLegacy00011SchemaAndIgnoresUnknownKeys() {
        val legacyJson =
            """
            [
              {
                "type": "App",
                "appLabel": "Calculator",
                "appPackage": "com.android.calculator2",
                "user": "UserHandle{0}",
                "activityClassName": "com.android.calculator2.Calculator",
                "isNew": false,
                "legacyExtra": "ignored"
              },
              {
                "type": "App",
                "appLabel": "Camera",
                "appPackage": "com.android.camera",
                "user": "UserHandle{0}",
                "activityClassName": "null"
              },
              {
                "type": "PinnedShortcut",
                "appLabel": "New Note",
                "appPackage": "com.example.notes",
                "user": "UserHandle{0}",
                "shortcutId": "shortcut_1"
              }
            ]
            """.trimIndent()

        val entries = AppCacheManager.decodeEntries(legacyJson)
        assertEquals(3, entries.size)

        assertEquals("App", entries[0].type)
        assertEquals("Calculator", entries[0].appLabel)
        assertEquals("com.android.calculator2", entries[0].appPackage)
        assertEquals("com.android.calculator2.Calculator", entries[0].activityClassName)
        assertFalse(entries[0].isNew)

        assertEquals("Camera", entries[1].appLabel)
        assertEquals("null", entries[1].activityClassName)

        assertEquals("PinnedShortcut", entries[2].type)
        assertEquals("shortcut_1", entries[2].shortcutId)
        assertNull(entries[2].activityClassName)
    }

    @Test
    fun encodeAndDecode_roundTripsEntries() {
        val original =
            listOf(
                CachedAppEntry(
                    type = "App",
                    appLabel = "Browser",
                    appPackage = "org.example.browser",
                    user = "UserHandle{0}",
                    activityClassName = "org.example.browser.MainActivity",
                    isNew = true,
                ),
                CachedAppEntry(
                    type = "PinnedShortcut",
                    appLabel = "Inbox",
                    appPackage = "org.example.mail",
                    user = "UserHandle{0}",
                    shortcutId = "inbox",
                ),
            )

        val encoded = AppCacheManager.encodeEntries(original)
        val decoded = AppCacheManager.decodeEntries(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun writeCacheFileAtomically_overwritesCleanlyWithoutLeavingTempFile() {
        val dir = tempFolder.newFolder("files")
        AppCacheManager.writeCacheFileAtomically(dir, "[]")
        AppCacheManager.writeCacheFileAtomically(dir, """[{"type":"App","appLabel":"Test"}]""")

        val cacheFile = File(dir, "apps_cache.json")
        val tempFile = File(dir, "apps_cache.json.tmp")
        assertTrue(cacheFile.exists())
        assertFalse(tempFile.exists())
        assertEquals("""[{"type":"App","appLabel":"Test"}]""", cacheFile.readText())
    }

    @Test
    fun initializeFromDir_whenMissingEmptyOrCorrupt_triggersSyncFallback() =
        runTest {
            val dir = tempFolder.newFolder("cache_init")

            var fallbackCalls = 0
            val missingLoaded =
                AppCacheManager.initializeFromDir(
                    filesDir = dir,
                    resolveUser = { error("unexpected") },
                    onLogWarn = {},
                    onSyncFallback = { fallbackCalls++ },
                )
            assertFalse(missingLoaded)
            assertEquals(1, fallbackCalls)

            File(dir, "apps_cache.json").writeText("   ")
            val emptyLoaded =
                AppCacheManager.initializeFromDir(
                    filesDir = dir,
                    resolveUser = { error("unexpected") },
                    onLogWarn = {},
                    onSyncFallback = { fallbackCalls++ },
                )
            assertFalse(emptyLoaded)
            assertEquals(2, fallbackCalls)

            File(dir, "apps_cache.json").writeText("{not-valid-json")
            val warnings = mutableListOf<String>()
            val corruptLoaded =
                AppCacheManager.initializeFromDir(
                    filesDir = dir,
                    resolveUser = { error("unexpected") },
                    onLogWarn = { warnings += it },
                    onSyncFallback = { fallbackCalls++ },
                )
            assertFalse(corruptLoaded)
            assertEquals(3, fallbackCalls)
            assertEquals(1, warnings.size)
            assertTrue(warnings.first().startsWith("cache_init_failed"))
        }

    @Test(expected = CancellationException::class)
    fun initializeFromDir_rethrowsCancellationException() =
        runTest {
            val dir = tempFolder.newFolder("cache_cancel")
            File(dir, "apps_cache.json").writeText("""[{"type":"App","appLabel":"A"}]""")
            AppCacheManager.initializeFromDir(
                filesDir = dir,
                resolveUser = { throw CancellationException("cancelled") },
                onLogWarn = {},
                onSyncFallback = {},
            )
        }

    @Test
    fun syncIfNeededWith_throttlesUntilIntervalExpiresOrMarkedDirtyOrForced() =
        runTest {
            var now = 1_000L
            AppCacheManager.elapsedTimeProvider = { now }

            var syncCount = 0
            // Initial sync (never synced yet)
            assertTrue(
                AppCacheManager.syncIfNeededWith(minIntervalMs = 300_000L) {
                    syncCount++
                    AppCacheManager.recordSyncedForTest(now)
                },
            )
            assertEquals(1, syncCount)

            // Within interval -> skipped
            now = 60_000L
            assertFalse(
                AppCacheManager.syncIfNeededWith(minIntervalMs = 300_000L) {
                    syncCount++
                    AppCacheManager.recordSyncedForTest(now)
                },
            )
            assertEquals(1, syncCount)

            // Marked dirty -> syncs immediately even within interval
            AppCacheManager.markDirty()
            assertTrue(
                AppCacheManager.syncIfNeededWith(minIntervalMs = 300_000L) {
                    syncCount++
                    AppCacheManager.recordSyncedForTest(now)
                },
            )
            assertEquals(2, syncCount)

            // Force = true -> syncs immediately even within interval
            now = 61_000L
            assertTrue(
                AppCacheManager.syncIfNeededWith(minIntervalMs = 300_000L, force = true) {
                    syncCount++
                    AppCacheManager.recordSyncedForTest(now)
                },
            )
            assertEquals(3, syncCount)

            // After interval expires -> syncs again
            now = 400_000L
            assertTrue(
                AppCacheManager.syncIfNeededWith(minIntervalMs = 300_000L) {
                    syncCount++
                    AppCacheManager.recordSyncedForTest(now)
                },
            )
            assertEquals(4, syncCount)
        }

    @Test
    fun concurrentInitializeAndSyncIfNeeded_freshCache_performsZeroSyncs() =
        runTest {
            val dir = tempFolder.newFolder("cold_fresh")
            val cacheFile = File(dir, "apps_cache.json")
            cacheFile.writeText("""[{"type":"App","appLabel":"Calculator"}]""")
            val nowMs = 1_000_000L
            cacheFile.setLastModified(nowMs - 10_000L)
            AppCacheManager.currentTimeMillisProvider = { nowMs }
            AppCacheManager.elapsedTimeProvider = { 50_000L }

            val syncCalls = AtomicInteger(0)
            val initEntered = CompletableDeferred<Unit>()
            val allowInitFinish = CompletableDeferred<Unit>()

            val initJob =
                async {
                    AppCacheManager.initializeFromDirWith(
                        filesDir = dir,
                        onLogWarn = {},
                        onEntriesLoaded = { entries ->
                            initEntered.complete(Unit)
                            allowInitFinish.await()
                            entries.isNotEmpty()
                        },
                        onSyncFallback = {
                            syncCalls.incrementAndGet()
                            AppCacheManager.recordSyncedForTest(50_000L)
                        },
                    )
                }

            initEntered.await()
            val syncJob =
                async {
                    AppCacheManager.syncIfNeededWith(minIntervalMs = 300_000L) {
                        syncCalls.incrementAndGet()
                        AppCacheManager.recordSyncedForTest(50_000L)
                    }
                }
            withContext(Dispatchers.Default) { delay(20) }
            allowInitFinish.complete(Unit)

            assertTrue(initJob.await())
            assertFalse(syncJob.await())
            assertEquals(0, syncCalls.get())
        }

    @Test
    fun concurrentInitializeAndSyncIfNeeded_missingCache_performsExactlyOneSync() =
        runTest {
            val dir = tempFolder.newFolder("cold_missing")
            AppCacheManager.elapsedTimeProvider = { 50_000L }

            val syncCalls = AtomicInteger(0)
            val fallbackStarted = CompletableDeferred<Unit>()
            val allowFallbackFinish = CompletableDeferred<Unit>()

            val initJob =
                async {
                    AppCacheManager.initializeFromDirWith(
                        filesDir = dir,
                        onLogWarn = {},
                        onEntriesLoaded = { false },
                        onSyncFallback = {
                            fallbackStarted.complete(Unit)
                            allowFallbackFinish.await()
                            syncCalls.incrementAndGet()
                            AppCacheManager.recordSyncedForTest(50_000L)
                        },
                    )
                }

            fallbackStarted.await()
            val syncJob =
                async {
                    AppCacheManager.syncIfNeededWith(minIntervalMs = 300_000L) {
                        syncCalls.incrementAndGet()
                        AppCacheManager.recordSyncedForTest(50_000L)
                    }
                }
            withContext(Dispatchers.Default) { delay(20) }
            allowFallbackFinish.complete(Unit)

            assertFalse(initJob.await())
            assertFalse(syncJob.await())
            assertEquals(1, syncCalls.get())
        }
}
