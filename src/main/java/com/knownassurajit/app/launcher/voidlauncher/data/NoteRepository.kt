package com.knownassurajit.app.launcher.voidlauncher.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.knownassurajit.app.launcher.voidlauncher.data.db.NoteDao
import com.knownassurajit.app.launcher.voidlauncher.data.db.NoteEntity
import com.knownassurajit.app.launcher.voidlauncher.data.db.VoidDatabase
import com.knownassurajit.app.launcher.voidlauncher.helper.SyncLogStatus
import com.knownassurajit.app.launcher.voidlauncher.helper.VoidSyncLogger
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.util.WeakHashMap

internal class NoteStore(
    private val prefs: SharedPreferences,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val noteDao: NoteDao? = null,
) {
    private val lock = Any()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val writerScope = CoroutineScope(SupervisorJob() + ioDispatcher.limitedParallelism(1))

    private val _notesFlow = MutableStateFlow<List<NoteItem>>(emptyList())
    val notesFlow: StateFlow<List<NoteItem>> = _notesFlow.asStateFlow()

    private val rawNotes = mutableListOf<NoteItem>()

    @Volatile
    private var initialized = false

    @Volatile
    private var observingRoom = false

    private var latestPendingSnapshot: List<NoteItem>? = null
    private var lastWriteJob: Job? = null

    suspend fun warmUp() {
        val dao = noteDao
        if (dao != null) {
            withContext(ioDispatcher) {
                val startedMs = System.currentTimeMillis()
                val existingCount = runCatching { dao.count() }.getOrDefault(0)
                if (existingCount == 0) {
                    val legacyJson = prefs.getString(KEY_NOTES, "[]") ?: "[]"
                    val legacyNotes = NoteCodec.parseNotes(legacyJson)
                    if (legacyNotes.isNotEmpty()) {
                        runCatching { dao.upsertAll(legacyNotes.map { it.toEntity() }) }
                        VoidSyncLogger.record(
                            source = "notes",
                            status = SyncLogStatus.UPDATED,
                            durationMs = System.currentTimeMillis() - startedMs,
                            itemCount = legacyNotes.size,
                            summary = "migrated_from_prefs",
                        )
                    }
                }
                val loaded = runCatching { dao.getAll().map { it.toModel() } }.getOrNull()
                if (loaded != null) {
                    synchronized(lock) {
                        rawNotes.clear()
                        rawNotes.addAll(loaded)
                        _notesFlow.value = NoteCodec.sortNotes(rawNotes)
                        initialized = true
                    }
                } else {
                    synchronized(lock) { ensureLoadedLocked() }
                }
                startRoomObserverIfNeeded(dao)
            }
            return
        }
        if (initialized) return
        withContext(ioDispatcher) {
            synchronized(lock) {
                ensureLoadedLocked()
            }
        }
    }

    private fun startRoomObserverIfNeeded(dao: NoteDao) {
        if (observingRoom) return
        synchronized(lock) {
            if (observingRoom) return
            observingRoom = true
        }
        writerScope.launch {
            dao.observeAll().collect { entities ->
                val items = entities.map { it.toModel() }
                synchronized(lock) {
                    if (latestPendingSnapshot == null) {
                        rawNotes.clear()
                        rawNotes.addAll(items)
                        _notesFlow.value = NoteCodec.sortNotes(items)
                        initialized = true
                    }
                }
            }
        }
    }

    fun getAllNotes(): List<NoteItem> = synchronized(lock) {
        ensureLoadedLocked()
        _notesFlow.value
    }

    fun addNote(text: String): NoteItem = synchronized(lock) {
        ensureLoadedLocked()
        val highestPriority = rawNotes.maxOfOrNull { it.priority } ?: 0
        val candidate = NoteItem(
            text = text,
            priority = highestPriority + 1,
        )
        val note = if (candidate.id <= 0L || rawNotes.any { it.id == candidate.id }) {
            val nextId = maxOf(
                System.currentTimeMillis(),
                (rawNotes.maxOfOrNull { it.id } ?: 0L) + 1L,
            )
            candidate.copy(id = nextId)
        } else {
            candidate
        }
        rawNotes.add(note)
        commitInMemoryAndSchedulePersistLocked()
        note
    }

    fun toggleComplete(id: Long) = synchronized(lock) {
        ensureLoadedLocked()
        val index = rawNotes.indexOfFirst { it.id == id }
        if (index != -1) {
            rawNotes[index] = rawNotes[index].copy(isCompleted = !rawNotes[index].isCompleted)
            commitInMemoryAndSchedulePersistLocked()
        }
    }

    fun toggleStarred(id: Long) = synchronized(lock) {
        ensureLoadedLocked()
        val index = rawNotes.indexOfFirst { it.id == id }
        if (index != -1) {
            rawNotes[index] = rawNotes[index].copy(isStarred = !rawNotes[index].isStarred)
            commitInMemoryAndSchedulePersistLocked()
        }
    }

    fun restoreNote(note: NoteItem) = synchronized(lock) {
        ensureLoadedLocked()
        rawNotes.removeAll { it.id == note.id }
        rawNotes.add(note)
        commitInMemoryAndSchedulePersistLocked()
    }

    fun deleteNote(id: Long) = synchronized(lock) {
        ensureLoadedLocked()
        val removed = rawNotes.removeAll { it.id == id }
        if (removed) {
            commitInMemoryAndSchedulePersistLocked()
        }
    }

    fun updateNoteText(id: Long, newText: String) = synchronized(lock) {
        ensureLoadedLocked()
        val index = rawNotes.indexOfFirst { it.id == id }
        if (index != -1) {
            rawNotes[index] = rawNotes[index].copy(text = newText)
            commitInMemoryAndSchedulePersistLocked()
        }
    }

    fun updateNoteReminder(id: Long, triggerTime: Long?) = synchronized(lock) {
        ensureLoadedLocked()
        val index = rawNotes.indexOfFirst { it.id == id }
        if (index != -1) {
            rawNotes[index] = rawNotes[index].copy(reminderTime = triggerTime)
            commitInMemoryAndSchedulePersistLocked()
        }
    }

    internal suspend fun awaitPendingWrites() {
        val job = synchronized(lock) { lastWriteJob }
        job?.join()
    }

    private fun ensureLoadedLocked() {
        if (initialized) return
        val json = prefs.getString(KEY_NOTES, "[]") ?: "[]"
        val parsed = NoteCodec.parseNotes(json)
        rawNotes.clear()
        rawNotes.addAll(parsed)
        _notesFlow.value = NoteCodec.sortNotes(rawNotes)
        initialized = true
    }

    private fun commitInMemoryAndSchedulePersistLocked() {
        val snapshot = rawNotes.toList()
        _notesFlow.value = NoteCodec.sortNotes(snapshot)
        latestPendingSnapshot = snapshot
        val previousJob = lastWriteJob
        lastWriteJob = writerScope.launch {
            previousJob?.join()
            val toWrite = synchronized(lock) {
                val next = latestPendingSnapshot
                latestPendingSnapshot = null
                next
            } ?: return@launch
            val encoded = NoteCodec.encodeNotes(toWrite)
            val dao = noteDao
            if (dao != null) {
                runCatching {
                    val existingIds = dao.getAll().mapTo(HashSet()) { it.id }
                    val newIds = toWrite.mapTo(HashSet()) { it.id }
                    dao.upsertAll(toWrite.map { it.toEntity() })
                    existingIds.filterNot { it in newIds }.forEach { dao.deleteById(it) }
                }.onFailure {
                    Log.w(TAG, "notes_room_write_failed reason=${it.javaClass.simpleName}")
                }
            }
            prefs.edit().putString(KEY_NOTES, encoded).commit()
        }
    }

    companion object {
        const val KEY_NOTES = "notes_json"
        private const val TAG = "NoteStore"
    }
}

private fun NoteItem.toEntity() = NoteEntity(
    id = id,
    text = text,
    isCompleted = isCompleted,
    isStarred = isStarred,
    priority = priority,
    createdAt = createdAt,
    reminderTime = reminderTime,
)

private fun NoteEntity.toModel() = NoteItem(
    id = id,
    text = text,
    isCompleted = isCompleted,
    isStarred = isStarred,
    priority = priority,
    createdAt = createdAt,
    reminderTime = reminderTime,
)

internal object NoteCodec {
    private const val TAG = "NoteRepository"
    private val jsonParser = Json { ignoreUnknownKeys = true }

    fun sortNotes(notes: List<NoteItem>): List<NoteItem> = notes.sortedWith(
        compareBy<NoteItem> { it.isCompleted }
            .thenByDescending { it.isStarred }
            .thenByDescending { it.priority }
            .thenByDescending { it.createdAt }
    )

    fun encodeNotes(notes: List<NoteItem>): String {
        val arr = buildJsonArray {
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
                    }
                )
            }
        }
        return arr.toString()
    }

    fun parseNotes(json: String): List<NoteItem> {
        val arr = try {
            jsonParser.parseToJsonElement(json) as? JsonArray
        } catch (_: Exception) {
            safeWarn("notes_parse_failed scope=array")
            return emptyList()
        } ?: run {
            safeWarn("notes_parse_failed scope=array")
            return emptyList()
        }

        val list = mutableListOf<NoteItem>()
        for (i in 0 until arr.size) {
            val obj = arr[i] as? JsonObject
            val id = (obj?.get("id") as? JsonPrimitive)?.longOrNull ?: 0L
            val textPrimitive = obj?.get("text") as? JsonPrimitive
            val text = if (textPrimitive != null && textPrimitive.isString) textPrimitive.content else ""
            if (obj == null || id <= 0L || text.isBlank()) {
                safeWarn("notes_parse_skipped index=$i")
                continue
            }
            list.add(
                NoteItem(
                    id = id,
                    text = text,
                    isCompleted = (obj["isCompleted"] as? JsonPrimitive)?.booleanOrNull ?: false,
                    isStarred = (obj["isStarred"] as? JsonPrimitive)?.booleanOrNull ?: false,
                    priority = (obj["priority"] as? JsonPrimitive)?.intOrNull ?: 0,
                    createdAt = (obj["createdAt"] as? JsonPrimitive)?.longOrNull ?: id,
                    reminderTime = (obj["reminderTime"] as? JsonPrimitive)?.longOrNull,
                )
            )
        }
        return list
    }

    private fun safeWarn(message: String) {
        runCatching { Log.w(TAG, message) }
    }
}

class NoteRepository internal constructor(
    private val store: NoteStore,
) {
    constructor(context: Context) : this(getOrCreateStore(context))

    val notesFlow: StateFlow<List<NoteItem>>
        get() = store.notesFlow

    suspend fun warmUp() {
        store.warmUp()
    }

    fun getAllNotes(): List<NoteItem> = store.getAllNotes()

    fun addNote(text: String): NoteItem = store.addNote(text)

    fun toggleComplete(id: Long) = store.toggleComplete(id)

    fun toggleStarred(id: Long) = store.toggleStarred(id)

    /** Puts back a note removed by [deleteNote] (undo), keeping its id, flags and reminder. */
    fun restoreNote(note: NoteItem) = store.restoreNote(note)

    fun deleteNote(id: Long) = store.deleteNote(id)

    fun updateNoteText(id: Long, newText: String) = store.updateNoteText(id, newText)

    fun updateNoteReminder(id: Long, triggerTime: Long?) = store.updateNoteReminder(id, triggerTime)

    internal suspend fun awaitPendingWrites() = store.awaitPendingWrites()

    companion object {
        private const val PREFS_NAME = "void_notes"
        private val stores = WeakHashMap<Context, NoteStore>()
        private val instances = WeakHashMap<Context, NoteRepository>()

        fun get(context: Context): NoteRepository {
            val appContext = context.applicationContext ?: context
            synchronized(this) {
                return instances.getOrPut(appContext) {
                    NoteRepository(getOrCreateStore(appContext))
                }
            }
        }

        private fun getOrCreateStore(context: Context): NoteStore {
            val appContext = context.applicationContext ?: context
            synchronized(this) {
                return stores.getOrPut(appContext) {
                    val dao = runCatching { VoidDatabase.get(appContext).noteDao() }.getOrNull()
                    NoteStore(
                        prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
                        noteDao = dao,
                    )
                }
            }
        }
    }
}
