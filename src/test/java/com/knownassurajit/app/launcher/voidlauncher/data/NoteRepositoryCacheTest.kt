package com.knownassurajit.app.launcher.voidlauncher.data

import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteRepositoryCacheTest {

    private class FakeSharedPreferences(initial: Map<String, Any?> = emptyMap()) : SharedPreferences {
        private val data = LinkedHashMap<String, Any?>(initial)
        private val listeners = LinkedHashSet<SharedPreferences.OnSharedPreferenceChangeListener>()

        @Synchronized
        override fun getAll(): MutableMap<String, *> = LinkedHashMap(data)

        @Synchronized
        override fun getString(key: String?, defValue: String?): String? =
            (data[key] as? String) ?: defValue

        @Suppress("UNCHECKED_CAST")
        @Synchronized
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (data[key] as? Set<String>)?.toMutableSet() ?: defValues

        @Synchronized
        override fun getInt(key: String?, defValue: Int): Int = (data[key] as? Int) ?: defValue

        @Synchronized
        override fun getLong(key: String?, defValue: Long): Long = (data[key] as? Long) ?: defValue

        @Synchronized
        override fun getFloat(key: String?, defValue: Float): Float = (data[key] as? Float) ?: defValue

        @Synchronized
        override fun getBoolean(key: String?, defValue: Boolean): Boolean =
            (data[key] as? Boolean) ?: defValue

        @Synchronized
        override fun contains(key: String?): Boolean = data.containsKey(key)

        override fun edit(): SharedPreferences.Editor = EditorImpl()

        override fun registerOnSharedPreferenceChangeListener(
            listener: SharedPreferences.OnSharedPreferenceChangeListener?,
        ) {
            if (listener != null) listeners.add(listener)
        }

        override fun unregisterOnSharedPreferenceChangeListener(
            listener: SharedPreferences.OnSharedPreferenceChangeListener?,
        ) {
            if (listener != null) listeners.remove(listener)
        }

        private inner class EditorImpl : SharedPreferences.Editor {
            private val pending = LinkedHashMap<String, Any?>()
            private val removals = LinkedHashSet<String>()
            private var clearAll = false

            override fun putString(key: String?, value: String?): SharedPreferences.Editor = apply {
                if (key != null) {
                    removals.remove(key)
                    pending[key] = value
                }
            }

            override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = apply {
                if (key != null) {
                    removals.remove(key)
                    pending[key] = values?.toSet()
                }
            }

            override fun putInt(key: String?, value: Int): SharedPreferences.Editor = apply {
                if (key != null) {
                    removals.remove(key)
                    pending[key] = value
                }
            }

            override fun putLong(key: String?, value: Long): SharedPreferences.Editor = apply {
                if (key != null) {
                    removals.remove(key)
                    pending[key] = value
                }
            }

            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = apply {
                if (key != null) {
                    removals.remove(key)
                    pending[key] = value
                }
            }

            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = apply {
                if (key != null) {
                    removals.remove(key)
                    pending[key] = value
                }
            }

            override fun remove(key: String?): SharedPreferences.Editor = apply {
                if (key != null) {
                    pending.remove(key)
                    removals.add(key)
                }
            }

            override fun clear(): SharedPreferences.Editor = apply {
                clearAll = true
                pending.clear()
                removals.clear()
            }

            override fun commit(): Boolean {
                applyChanges()
                return true
            }

            override fun apply() {
                applyChanges()
            }

            private fun applyChanges() {
                synchronized(this@FakeSharedPreferences) {
                    if (clearAll) data.clear()
                    removals.forEach { data.remove(it) }
                    pending.forEach { (k, v) -> data[k] = v }
                }
            }
        }
    }

    @Test
    fun warmUp_parsesAndSortsNotesAndSkipsCorruptedEntries() = runBlocking {
        val rawNotes = listOf(
            NoteItem(id = 1L, text = "Done task", isCompleted = true, isStarred = true, priority = 10, createdAt = 100L),
            NoteItem(id = 2L, text = "Normal high", isCompleted = false, isStarred = false, priority = 5, createdAt = 200L),
            NoteItem(id = 3L, text = "Starred", isCompleted = false, isStarred = true, priority = 1, createdAt = 300L),
        )
        // Inject a malformed entry alongside valid JSON entries
        val json = """
            [
              {"id": 1, "text": "Done task", "isCompleted": true, "isStarred": true, "priority": 10, "createdAt": 100},
              {"id": 0, "text": "missing id"},
              {"id": 99, "text": "   "},
              {"id": 2, "text": "Normal high", "isCompleted": false, "isStarred": false, "priority": 5, "createdAt": 200},
              {"id": 3, "text": "Starred", "isCompleted": false, "isStarred": true, "priority": 1, "createdAt": 300}
            ]
        """.trimIndent()
        val prefs = FakeSharedPreferences(mapOf(NoteStore.KEY_NOTES to json))
        val store = NoteStore(prefs, Dispatchers.IO)
        val repo = NoteRepository(store)

        assertTrue(repo.notesFlow.value.isEmpty())

        repo.warmUp()

        val loaded = repo.notesFlow.value
        assertEquals(listOf(3L, 2L, 1L), loaded.map { it.id })
        assertEquals(rawNotes.size, loaded.size)
        assertEquals(loaded, repo.getAllNotes())
    }

    @Test
    fun mutations_updateFlowImmediatelyAndPersistSerializedOnIo() = runBlocking {
        val prefs = FakeSharedPreferences()
        val store = NoteStore(prefs, Dispatchers.IO)
        val repoA = NoteRepository(store)
        val repoB = NoteRepository(store)

        repoA.warmUp()

        val added = repoA.addNote("Buy coffee")
        // Synchronous immediate update on shared notesFlow before async disk write completes
        assertEquals(listOf("Buy coffee"), repoB.notesFlow.value.map { it.text })
        assertSame(repoA.notesFlow, repoB.notesFlow)

        repoA.toggleStarred(added.id)
        repoA.updateNoteText(added.id, "Buy espresso")
        repoA.updateNoteReminder(added.id, 123_456L)
        repoA.toggleComplete(added.id)

        val inMemory = repoB.notesFlow.value.single()
        assertEquals("Buy espresso", inMemory.text)
        assertTrue(inMemory.isStarred)
        assertTrue(inMemory.isCompleted)
        assertEquals(123_456L, inMemory.reminderTime)

        repoA.awaitPendingWrites()

        val persistedJson = prefs.getString(NoteStore.KEY_NOTES, "[]")!!
        val reparsed = NoteCodec.parseNotes(persistedJson).single()
        assertEquals(inMemory, reparsed)
    }

    @Test
    fun deleteAndRestore_preserveIdAndMetadata() = runBlocking {
        val prefs = FakeSharedPreferences()
        val repo = NoteRepository(NoteStore(prefs, Dispatchers.IO))
        repo.warmUp()

        val note = repo.addNote("Keep me")
        repo.toggleStarred(note.id)
        repo.updateNoteReminder(note.id, 999_000L)
        val snapshot = repo.notesFlow.value.single()

        repo.deleteNote(snapshot.id)
        assertTrue(repo.notesFlow.value.isEmpty())

        repo.restoreNote(snapshot)
        val restored = repo.notesFlow.value.single()
        assertEquals(snapshot.id, restored.id)
        assertTrue(restored.isStarred)
        assertEquals(999_000L, restored.reminderTime)

        repo.awaitPendingWrites()
        val persisted = NoteCodec.parseNotes(prefs.getString(NoteStore.KEY_NOTES, "[]")!!)
        assertEquals(listOf(snapshot), persisted)
    }

    @Test
    fun codec_handlesInvalidJsonGracefullyAndRoundTripsNullableReminder() {
        assertTrue(NoteCodec.parseNotes("not json").isEmpty())
        assertTrue(NoteCodec.parseNotes("{}").isEmpty())

        val items = listOf(
            NoteItem(id = 10L, text = "Plain", createdAt = 10L, reminderTime = null),
            NoteItem(id = 11L, text = "Timed", createdAt = 11L, reminderTime = 5000L),
        )
        val decoded = NoteCodec.parseNotes(NoteCodec.encodeNotes(items))
        assertEquals(2, decoded.size)
        assertNull(decoded[0].reminderTime)
        assertNotNull(decoded[1].reminderTime)
        assertEquals(5000L, decoded[1].reminderTime)
    }

    @Test
    fun addNote_concurrentAndSameMillisecondAddsProduceUniqueIdsAndSelectiveDelete() = runBlocking {
        val prefs = FakeSharedPreferences()
        val repo = NoteRepository(NoteStore(prefs, Dispatchers.IO))
        repo.warmUp()

        val created = (1..25).map { idx ->
            async(Dispatchers.Default) {
                repo.addNote("Note $idx")
            }
        }.awaitAll()

        val ids = created.map { it.id }
        assertEquals(25, ids.toSet().size)
        assertEquals(25, repo.notesFlow.value.size)

        val targetToDelete = created[12]
        repo.deleteNote(targetToDelete.id)

        val remaining = repo.notesFlow.value
        assertEquals(24, remaining.size)
        assertTrue(remaining.none { it.id == targetToDelete.id })

        repo.awaitPendingWrites()
        val persisted = NoteCodec.parseNotes(prefs.getString(NoteStore.KEY_NOTES, "[]")!!)
        assertEquals(24, persisted.size)
        assertTrue(persisted.none { it.id == targetToDelete.id })
    }

    @Test
    fun codec_skipsNonPrimitiveAndNullFieldsWithoutCrashing() {
        val malformedJson = """
            [
              {"id": [1, 2], "text": "Array id"},
              {"id": 2, "text": {"nested": true}},
              {"id": 3, "text": null},
              {"id": 4, "text": 12345},
              "raw_string_element",
              42,
              null,
              {
                "id": 100,
                "text": "Valid note with bad optionals",
                "isCompleted": [true],
                "isStarred": {"bad": true},
                "priority": "high",
                "createdAt": null,
                "reminderTime": {"ts": 1}
              }
            ]
        """.trimIndent()

        val parsed = NoteCodec.parseNotes(malformedJson)

        assertEquals(1, parsed.size)
        val valid = parsed.single()
        assertEquals(100L, valid.id)
        assertEquals("Valid note with bad optionals", valid.text)
        assertEquals(false, valid.isCompleted)
        assertEquals(false, valid.isStarred)
        assertEquals(0, valid.priority)
        assertEquals(100L, valid.createdAt)
        assertNull(valid.reminderTime)
    }
}
