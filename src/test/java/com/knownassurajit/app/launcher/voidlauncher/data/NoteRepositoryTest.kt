package com.knownassurajit.app.launcher.voidlauncher.data

import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteRepositoryTest {
    private class FakeSharedPreferences : SharedPreferences {
        private val data = linkedMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = data.toMutableMap()

        override fun getString(
            key: String?,
            defValue: String?,
        ): String? = (data[key] as? String) ?: defValue

        override fun getStringSet(
            key: String?,
            defValues: MutableSet<String>?,
        ): MutableSet<String>? = defValues

        override fun getInt(
            key: String?,
            defValue: Int,
        ): Int = (data[key] as? Int) ?: defValue

        override fun getLong(
            key: String?,
            defValue: Long,
        ): Long = (data[key] as? Long) ?: defValue

        override fun getFloat(
            key: String?,
            defValue: Float,
        ): Float = (data[key] as? Float) ?: defValue

        override fun getBoolean(
            key: String?,
            defValue: Boolean,
        ): Boolean = (data[key] as? Boolean) ?: defValue

        override fun contains(key: String?): Boolean = data.containsKey(key)

        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        override fun edit(): SharedPreferences.Editor =
            object : SharedPreferences.Editor {
                private val pending = linkedMapOf<String, Any?>()
                private var clearAll = false

                override fun putString(
                    key: String?,
                    value: String?,
                ): SharedPreferences.Editor =
                    apply {
                        if (key != null) pending[key] = value
                    }

                override fun putStringSet(
                    key: String?,
                    values: MutableSet<String>?,
                ): SharedPreferences.Editor = this

                override fun putInt(
                    key: String?,
                    value: Int,
                ): SharedPreferences.Editor = this

                override fun putLong(
                    key: String?,
                    value: Long,
                ): SharedPreferences.Editor = this

                override fun putFloat(
                    key: String?,
                    value: Float,
                ): SharedPreferences.Editor = this

                override fun putBoolean(
                    key: String?,
                    value: Boolean,
                ): SharedPreferences.Editor = this

                override fun remove(key: String?): SharedPreferences.Editor =
                    apply {
                        if (key != null) pending[key] = null
                    }

                override fun clear(): SharedPreferences.Editor = apply { clearAll = true }

                override fun commit(): Boolean {
                    apply()
                    return true
                }

                override fun apply() {
                    synchronized(data) {
                        if (clearAll) data.clear()
                        pending.forEach { (k, v) ->
                            if (v == null) data.remove(k) else data[k] = v
                        }
                    }
                }
            }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private fun createRepo(prefs: SharedPreferences = FakeSharedPreferences()): Pair<NoteStore, NoteRepository> {
        val store =
            NoteStore(
                prefs = prefs,
                ioDispatcher = UnconfinedTestDispatcher(),
                logWarn = {},
            )
        return store to NoteRepository(store)
    }

    @Test
    fun asyncCrud_preservesSortOrderAndPersistsAcrossReload() =
        runTest {
            val prefs = FakeSharedPreferences()
            val (_, repo) = createRepo(prefs)

            assertTrue(repo.loadAllNotes().isEmpty())

            val afterFirst = repo.addNoteAsync("First note")
            val firstId = afterFirst.single().id

            val afterSecond = repo.addNoteAsync("Second note")
            val secondId = afterSecond.first { it.text == "Second note" }.id
            assertEquals(listOf("Second note", "First note"), afterSecond.map { it.text })

            // Star first note -> should sort ahead of unstarred second note
            val afterStar = repo.toggleStarredAsync(firstId)
            assertEquals(listOf("First note", "Second note"), afterStar.map { it.text })
            assertTrue(afterStar.first().isStarred)

            // Complete first note -> completed notes always sort after active notes
            val afterComplete = repo.toggleCompleteAsync(firstId)
            assertEquals(listOf("Second note", "First note"), afterComplete.map { it.text })
            assertTrue(afterComplete.last().isCompleted)

            // Update text and reminder
            val afterText = repo.updateNoteTextAsync(secondId, "Updated second")
            assertEquals("Updated second", afterText.first().text)

            val afterReminder = repo.updateNoteReminderAsync(secondId, 9_999_999L)
            assertEquals(9_999_999L, afterReminder.first().reminderTime)

            val afterClearReminder = repo.updateNoteReminderAsync(secondId, null)
            assertNull(afterClearReminder.first().reminderTime)

            // Delete & restore
            val removed = afterClearReminder.first { it.id == secondId }
            val afterDelete = repo.deleteNoteAsync(secondId)
            assertEquals(1, afterDelete.size)
            assertFalse(afterDelete.any { it.id == secondId })

            val afterRestore = repo.restoreNoteAsync(removed)
            assertEquals(2, afterRestore.size)

            // Fresh NoteStore backed by same prefs reads identical persisted state
            val (_, freshRepo) = createRepo(prefs)
            val reloaded = freshRepo.loadAllNotes()
            assertEquals(afterRestore, reloaded)
        }

    @Test
    fun parseNotes_skipsCorruptEntryWithoutDroppingValidNotes() =
        runTest {
            val prefs = FakeSharedPreferences()
            prefs
                .edit()
                .putString(
                    "notes_json",
                    """
                    [
                      {"id": 100, "text": "Valid one", "isStarred": true, "priority": 2, "createdAt": 100},
                      {"id": 0, "text": "Invalid zero id"},
                      {"id": 200, "text": "   "},
                      "not-an-object",
                      {"id": 300, "text": "Valid two", "isCompleted": true, "reminderTime": 5000}
                    ]
                    """.trimIndent(),
                ).apply()

            val (_, repo) = createRepo(prefs)
            val notes = repo.loadAllNotes()
            assertEquals(2, notes.size)
            assertEquals(100L, notes[0].id)
            assertTrue(notes[0].isStarred)
            assertEquals(300L, notes[1].id)
            assertTrue(notes[1].isCompleted)
            assertEquals(5000L, notes[1].reminderTime)
        }

    @Test
    fun parseNotes_corruptArray_returnsEmptyList() =
        runTest {
            val prefs = FakeSharedPreferences()
            prefs.edit().putString("notes_json", "{not-an-array").apply()

            val (_, repo) = createRepo(prefs)
            assertTrue(repo.loadAllNotes().isEmpty())
        }

    @Test
    fun sharedStoreCoherence_syncAndAsyncSeeSameCache() =
        runTest {
            val prefs = FakeSharedPreferences()
            val (store, repoA) = createRepo(prefs)
            val repoB = NoteRepository(store)

            repoA.addNoteAsync("Shared note")
            val seenByB = repoB.loadAllNotes()
            assertEquals(1, seenByB.size)
            assertEquals("Shared note", seenByB.single().text)

            repoB.toggleComplete(seenByB.single().id)
            assertTrue(repoA.loadAllNotes().single().isCompleted)
        }

    @Test
    fun concurrentAddNoteAsync_isMutexSerializedWithZeroLostUpdates() =
        runTest {
            val prefs = FakeSharedPreferences()
            val store =
                NoteStore(
                    prefs = prefs,
                    ioDispatcher = Dispatchers.Default,
                    logWarn = {},
                )
            val repo = NoteRepository(store)

            val jobs =
                (1..20).map { index ->
                    async(Dispatchers.Default) {
                        repo.addNoteAsync("Note #$index")
                    }
                }
            jobs.awaitAll()

            val finalNotes = repo.loadAllNotes()
            assertEquals(20, finalNotes.size)
            assertEquals(20, finalNotes.map { it.id }.toSet().size)
            assertEquals(20, finalNotes.map { it.text }.toSet().size)
        }

    @Test
    fun concurrentMixedSyncAndAsync_isSerializedWithZeroLostUpdates() =
        runTest {
            val prefs = FakeSharedPreferences()
            val store =
                NoteStore(
                    prefs = prefs,
                    ioDispatcher = Dispatchers.Default,
                    logWarn = {},
                )
            val repo = NoteRepository(store)

            val jobs =
                (1..20).map { index ->
                    async(Dispatchers.Default) {
                        if (index % 2 == 0) {
                            repo.addNoteAsync("Async #$index")
                        } else {
                            repo.addNote("Sync #$index")
                        }
                    }
                }
            jobs.awaitAll()

            val finalNotes = repo.getAllNotes()
            assertEquals(20, finalNotes.size)
            assertEquals(20, finalNotes.map { it.id }.toSet().size)
        }
}
