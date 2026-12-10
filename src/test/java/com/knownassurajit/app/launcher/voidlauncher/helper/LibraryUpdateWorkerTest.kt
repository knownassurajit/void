package com.knownassurajit.app.launcher.voidlauncher.helper

import androidx.work.ListenableWorker.Result
import com.knownassurajit.app.launcher.voidlauncher.data.font.FontCatalog
import com.knownassurajit.app.launcher.voidlauncher.data.font.FontFailure
import com.knownassurajit.app.launcher.voidlauncher.data.font.FontLoadState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryUpdateWorkerTest {

    @Test
    fun bundledFont_syncsAppsAndSkipsFontDownload() = runTest {
        var synced = false
        var loadedFont = false
        val infoLogs = mutableListOf<String>()

        val result = LibraryUpdateWorker.executeUpdate(
            syncApps = { synced = true },
            activeFontId = { FontCatalog.DEFAULT_ID },
            isGmsAvailable = { true },
            loadFont = {
                loadedFont = true
                FontLoadState.Ready
            },
            logInfo = { infoLogs += it },
            logWarn = {}
        )

        assertEquals(Result.success(), result)
        assertTrue(synced)
        assertFalse(loadedFont)
        assertEquals(listOf("weekly_library_update_ok font=local"), infoLogs)
    }

    @Test
    fun downloadableFont_withGmsAvailable_downloadsAndSucceeds() = runTest {
        var loadedId: String? = null
        val infoLogs = mutableListOf<String>()

        val result = LibraryUpdateWorker.executeUpdate(
            syncApps = {},
            activeFontId = { "roboto" },
            isGmsAvailable = { true },
            loadFont = { spec ->
                loadedId = spec.id
                FontLoadState.Ready
            },
            logInfo = { infoLogs += it },
            logWarn = {}
        )

        assertEquals(Result.success(), result)
        assertEquals("roboto", loadedId)
        assertEquals(listOf("weekly_library_update_ok font=roboto"), infoLogs)
    }

    @Test
    fun downloadableFont_whenDownloadFails_requestsRetry() = runTest {
        val warnLogs = mutableListOf<String>()

        val result = LibraryUpdateWorker.executeUpdate(
            syncApps = {},
            activeFontId = { "roboto" },
            isGmsAvailable = { true },
            loadFont = { FontLoadState.Failed(FontFailure.Timeout) },
            logInfo = {},
            logWarn = { warnLogs += it }
        )

        assertEquals(Result.retry(), result)
        assertEquals(listOf("weekly_library_update_retry font=roboto reason=Timeout"), warnLogs)
    }

    @Test
    fun downloadableFont_withoutGmsProvider_skipsDownloadAndSucceeds() = runTest {
        var loadedFont = false
        val infoLogs = mutableListOf<String>()

        val result = LibraryUpdateWorker.executeUpdate(
            syncApps = {},
            activeFontId = { "roboto" },
            isGmsAvailable = { false },
            loadFont = {
                loadedFont = true
                FontLoadState.Ready
            },
            logInfo = { infoLogs += it },
            logWarn = {}
        )

        assertEquals(Result.success(), result)
        assertFalse(loadedFont)
        assertEquals(listOf("weekly_library_update_ok font=local"), infoLogs)
    }

    @Test
    fun appSyncException_requestsRetry() = runTest {
        val warnLogs = mutableListOf<String>()

        val result = LibraryUpdateWorker.executeUpdate(
            syncApps = { throw IllegalStateException("io failure") },
            activeFontId = { FontCatalog.DEFAULT_ID },
            isGmsAvailable = { false },
            loadFont = { FontLoadState.Ready },
            logInfo = {},
            logWarn = { warnLogs += it }
        )

        assertEquals(Result.retry(), result)
        assertEquals(listOf("weekly_library_update_failed reason=IllegalStateException"), warnLogs)
    }

    @Test(expected = CancellationException::class)
    fun cancellationException_isRethrown() = runTest {
        LibraryUpdateWorker.executeUpdate(
            syncApps = { throw CancellationException("cancelled") },
            activeFontId = { FontCatalog.DEFAULT_ID },
            isGmsAvailable = { false },
            loadFont = { FontLoadState.Ready },
            logInfo = {},
            logWarn = {}
        )
    }
}
