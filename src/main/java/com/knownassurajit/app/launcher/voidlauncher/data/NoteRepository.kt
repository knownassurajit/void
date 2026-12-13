package com.knownassurajit.app.launcher.voidlauncher.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

internal class NoteStore(
    private val prefs: SharedPreferences,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val logWarn: (String) -> Unit = { message -> Log.w(TAG, message) },
) {
    private val mutex = Mutex()

    @Volatile
    private var cachedNotes: List<NoteItem>? = null

    suspend fun loadAllNotes(): List<NoteItem> =
        withContext(ioDispatcher) {
            mutex.withLock {
                readOrLoadSortedLocked()
            }
        }

    suspend fun addNoteAsync(text: String): List<NoteItem> =
        withContext(ioDispatcher) {
            mutex.withLock {
                val current = readOrLoadSortedLocked().toMutableList()
                val highestPriority = current.maxOfOrNull { it.priority } ?: 0
                val now = System.currentTimeMillis()
                val existingMaxId = current.maxOfOrNull { it.id } ?: 0L
                val noteId = if (current.any { it.id == now }) maxOf(now, existingMaxId) + 1L else now
                val note =
                    NoteItem(
                        id = noteId,
                        text = text,
                        priority = highestPriority + 1,
                        createdAt = now,
                    )
                current.add(note)
                saveAndSortLocked(current)
            }
        }

    suspend fun toggleCompleteAsync(id: Long): List<NoteItem> =
        withContext(ioDispatcher) {
            mutex.withLock {
                val current = readOrLoadSortedLocked().toMutableList()
                val index = current.indexOfFirst { it.id == id }
                if (index != -1) {
                    current[index] = current[index].copy(isCompleted = !current[index].isCompleted)
                    saveAndSortLocked(current)
                } else {
                    current
                }
            }
        }

    suspend fun toggleStarredAsync(id: Long): List<NoteItem> =
        withContext(ioDispatcher) {
            mutex.withLock {
                val current = readOrLoadSortedLocked().toMutableList()
                val index = current.indexOfFirst { it.id == id }
                if (index != -1) {
                    current[index] = current[index].copy(isStarred = !current[index].isStarred)
                    saveAndSortLocked(current)
                } else {
                    current
                }
            }
        }

    suspend fun restoreNoteAsync(note: NoteItem): List<NoteItem> =
        withContext(ioDispatcher) {
            mutex.withLock {
                val current = readOrLoadSortedLocked().filterNot { it.id == note.id } + note
                saveAndSortLocked(current)
            }
        }

    suspend fun deleteNoteAsync(id: Long): List<NoteItem> =
        withContext(ioDispatcher) {
            mutex.withLock {
                val current = readOrLoadSortedLocked().toMutableList()
                if (current.removeAll { it.id == id }) {
                    saveAndSortLocked(current)
                } else {
                    current
                }
            }
        }

    suspend fun updateNoteTextAsync(
        id: Long,
        newText: String,
    ): List<NoteItem> =
        withContext(ioDispatcher) {
            mutex.withLock {
                val current = readOrLoadSortedLocked().toMutableList()
                val index = current.indexOfFirst { it.id == id }
                if (index != -1) {
                    current[index] = current[index].copy(text = newText)
                    saveAndSortLocked(current)
                } else {
                    current
                }
            }
        }

    suspend fun updateNoteReminderAsync(
        id: Long,
        triggerTime: Long?,
    ): List<NoteItem> =
        withContext(ioDispatcher) {
            mutex.withLock {
                val current = readOrLoadSortedLocked().toMutableList()
                val index = current.indexOfFirst { it.id == id }
                if (index != -1) {
                    current[index] = current[index].copy(reminderTime = triggerTime)
                    saveAndSortLocked(current)
                } else {
                    current
                }
            }
        }

    fun getAllNotesSync(): List<NoteItem> =
        runBlocking {
            mutex.withLock {
                readOrLoadSortedLocked()
            }
        }

    fun addNoteSync(text: String): NoteItem =
        runBlocking {
            mutex.withLock {
                val current = readOrLoadSortedLocked().toMutableList()
                val highestPriority = current.maxOfOrNull { it.priority } ?: 0
                val now = System.currentTimeMillis()
                val existingMaxId = current.maxOfOrNull { it.id } ?: 0L
                val noteId = if (current.any { it.id == now }) maxOf(now, existingMaxId) + 1L else now
                val note =
                    NoteItem(
                        id = noteId,
                        text = text,
                        priority = highestPriority + 1,
                        createdAt = now,
                    )
                current.add(note)
                saveAndSortLocked(current)
                note
            }
        }

    fun toggleCompleteSync(id: Long) {
        runBlocking {
            mutex.withLock {
                val current = readOrLoadSortedLocked().toMutableList()
                val index = current.indexOfFirst { it.id == id }
                if (index != -1) {
                    current[index] = current[index].copy(isCompleted = !current[index].isCompleted)
                    saveAndSortLocked(current)
                }
            }
        }
    }

    fun toggleStarredSync(id: Long) {
        runBlocking {
            mutex.withLock {
                val current = readOrLoadSortedLocked().toMutableList()
                val index = current.indexOfFirst { it.id == id }
                if (index != -1) {
                    current[index] = current[index].copy(isStarred = !current[index].isStarred)
                    saveAndSortLocked(current)
                }
            }
        }
    }

    fun restoreNoteSync(note: NoteItem) {
        runBlocking {
            mutex.withLock {
                val current = readOrLoadSortedLocked().filterNot { it.id == note.id } + note
                saveAndSortLocked(current)
            }
        }
    }

    fun deleteNoteSync(id: Long) {
        runBlocking {
            mutex.withLock {
                val current = readOrLoadSortedLocked().toMutableList()
                if (current.removeAll { it.id == id }) {
                    saveAndSortLocked(current)
                }
            }
        }
    }

    fun updateNoteTextSync(
        id: Long,
        newText: String,
    ) {
        runBlocking {
            mutex.withLock {
                val current = readOrLoadSortedLocked().toMutableList()
                val index = current.indexOfFirst { it.id == id }
                if (index != -1) {
                    current[index] = current[index].copy(text = newText)
                    saveAndSortLocked(current)
                }
            }
        }
    }

    fun updateNoteReminderSync(
        id: Long,
        triggerTime: Long?,
    ) {
        runBlocking {
            mutex.withLock {
                val current = readOrLoadSortedLocked().toMutableList()
                val index = current.indexOfFirst { it.id == id }
                if (index != -1) {
                    current[index] = current[index].copy(reminderTime = triggerTime)
                    saveAndSortLocked(current)
                }
            }
        }
    }

    private fun readOrLoadSortedLocked(): List<NoteItem> {
        cachedNotes?.let { return it }
        val rawJson = prefs.getString(KEY_NOTES, "[]") ?: "[]"
        return sortNotes(parseNotes(rawJson)).also { cachedNotes = it }
    }

    private fun saveAndSortLocked(notes: List<NoteItem>): List<NoteItem> {
        val sorted = sortNotes(notes)
        val encoded = serializeNotes(sorted)
        cachedNotes = sorted
        prefs.edit().putString(KEY_NOTES, encoded).apply()
        return sorted
    }

    private fun sortNotes(notes: List<NoteItem>): List<NoteItem> = notes.sortedWith(NOTE_COMPARATOR)

    private fun serializeNotes(notes: List<NoteItem>): String =
        buildJsonArray {
            notes.forEach { note ->
                add(
                    buildJsonObject {
                        put("id", note.id)
                        put("text", note.text)
                        put("isCompleted", note.isCompleted)
                        put("isStarred", note.isStarred)
                        put("priority", note.priority)
                        put("createdAt", note.createdAt)
                        if (note.reminderTime != null) {
                            put("reminderTime", note.reminderTime)
                        }
                    },
                )
            }
        }.toString()

    /**
     * Parses each entry on its own: one corrupted entry is skipped instead of dropping every note
     * after it, which the next save would then have made permanent.
     */
    private fun parseNotes(rawJson: String): List<NoteItem> {
        val arr =
            try {
                json.parseToJsonElement(rawJson) as? JsonArray
            } catch (_: Exception) {
                null
            }
        if (arr == null) {
            logWarn("notes_parse_failed scope=array")
            return emptyList()
        }
        val list = mutableListOf<NoteItem>()
        for (i in arr.indices) {
            try {
                val obj = arr[i] as? JsonObject
                val id = obj?.get("id")?.jsonPrimitive?.longOrNull ?: 0L
                val text =
                    obj
                        ?.get("text")
                        ?.jsonPrimitive
                        ?.contentOrNull
                        .orEmpty()
                if (obj == null || id == 0L || text.isBlank()) {
                    logWarn("notes_parse_skipped index=$i")
                    continue
                }
                list.add(
                    NoteItem(
                        id = id,
                        text = text,
                        isCompleted = obj["isCompleted"]?.jsonPrimitive?.booleanOrNull ?: false,
                        isStarred = obj["isStarred"]?.jsonPrimitive?.booleanOrNull ?: false,
                        priority = obj["priority"]?.jsonPrimitive?.intOrNull ?: 0,
                        createdAt = obj["createdAt"]?.jsonPrimitive?.longOrNull ?: id,
                        reminderTime = obj["reminderTime"]?.jsonPrimitive?.longOrNull,
                    ),
                )
            } catch (_: Exception) {
                logWarn("notes_parse_skipped index=$i")
            }
        }
        return list
    }

    companion object {
        private const val TAG = "NoteRepository"
        private const val KEY_NOTES = "notes_json"
        private val json = Json { ignoreUnknownKeys = true }

        private val NOTE_COMPARATOR: Comparator<NoteItem> =
            compareBy<NoteItem> { it.isCompleted }
                .thenByDescending { it.isStarred }
                .thenByDescending { it.priority }
                .thenByDescending { it.createdAt }
    }
}

class NoteRepository internal constructor(
    private val store: NoteStore,
) {
    constructor(context: Context) : this(sharedStore(context))

    companion object {
        private const val PREFS_NAME = "void_notes"

        @Volatile
        private var sharedStoreInstance: NoteStore? = null

        @Volatile
        private var sharedRepoInstance: NoteRepository? = null

        private fun sharedStore(context: Context): NoteStore {
            sharedStoreInstance?.let { return it }
            return synchronized(this) {
                sharedStoreInstance ?: run {
                    val appContext = context.applicationContext ?: context
                    val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    NoteStore(prefs).also { sharedStoreInstance = it }
                }
            }
        }

        fun get(context: Context): NoteRepository {
            sharedRepoInstance?.let { return it }
            return synchronized(this) {
                sharedRepoInstance ?: NoteRepository(sharedStore(context)).also { sharedRepoInstance = it }
            }
        }

        internal fun resetSharedForTest() {
            synchronized(this) {
                sharedStoreInstance = null
                sharedRepoInstance = null
            }
        }
    }

    suspend fun loadAllNotes(): List<NoteItem> = store.loadAllNotes()

    suspend fun addNoteAsync(text: String): List<NoteItem> = store.addNoteAsync(text)

    suspend fun toggleCompleteAsync(id: Long): List<NoteItem> = store.toggleCompleteAsync(id)

    suspend fun toggleStarredAsync(id: Long): List<NoteItem> = store.toggleStarredAsync(id)

    suspend fun deleteNoteAsync(id: Long): List<NoteItem> = store.deleteNoteAsync(id)

    suspend fun restoreNoteAsync(note: NoteItem): List<NoteItem> = store.restoreNoteAsync(note)

    suspend fun updateNoteTextAsync(
        id: Long,
        newText: String,
    ): List<NoteItem> = store.updateNoteTextAsync(id, newText)

    suspend fun updateNoteReminderAsync(
        id: Long,
        triggerTime: Long?,
    ): List<NoteItem> = store.updateNoteReminderAsync(id, triggerTime)

    fun getAllNotes(): List<NoteItem> = store.getAllNotesSync()

    fun addNote(text: String): NoteItem = store.addNoteSync(text)

    fun toggleComplete(id: Long) = store.toggleCompleteSync(id)

    fun toggleStarred(id: Long) = store.toggleStarredSync(id)

    /** Puts back a note removed by [deleteNote] (undo), keeping its id, flags and reminder. */
    fun restoreNote(note: NoteItem) = store.restoreNoteSync(note)

    fun deleteNote(id: Long) = store.deleteNoteSync(id)

    fun updateNoteText(
        id: Long,
        newText: String,
    ) = store.updateNoteTextSync(id, newText)

    fun updateNoteReminder(
        id: Long,
        triggerTime: Long?,
    ) = store.updateNoteReminderSync(id, triggerTime)
}
