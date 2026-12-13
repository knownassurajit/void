package com.knownassurajit.app.launcher.voidlauncher.ui.screen

import android.content.SharedPreferences
import com.knownassurajit.app.launcher.voidlauncher.data.NoteItem
import com.knownassurajit.app.launcher.voidlauncher.data.NoteRepository
import com.knownassurajit.app.launcher.voidlauncher.data.NoteStore
import com.knownassurajit.app.launcher.voidlauncher.ui.components.dismissDirection
import com.knownassurajit.app.launcher.voidlauncher.ui.gesture.SwipeAxis
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.PanelEdge
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class NotesScreenTest {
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

    /** The physical way a note row is swiped to delete it: `-1` is left, `+1` is right. */
    private fun deleteSign(
        edge: PanelEdge,
        rtl: Boolean,
    ): Int {
        val fromStartToEnd = noteDeleteFromStartToEnd(edge, rtl)
        // Start to end is a swipe right in LTR and a swipe left in RTL.
        return if (fromStartToEnd != rtl) 1 else -1
    }

    @Test
    fun notesFromTheLeft_deleteWithASwipeRightInLtr() {
        assertTrue(noteDeleteFromStartToEnd(PanelEdge.Left, rtl = false))
    }

    @Test
    fun notesFromTheRightOrWithoutALeftEdge_deleteWithASwipeLeftInLtr() {
        listOf(PanelEdge.Right, PanelEdge.Top, PanelEdge.Bottom, PanelEdge.None).forEach { edge ->
            assertFalse("$edge", noteDeleteFromStartToEnd(edge, rtl = false))
        }
    }

    @Test
    fun startAndEndFlipInRtlSoTheSwipeStaysOnTheSamePhysicalSide() {
        PanelEdge.entries.forEach { edge ->
            assertEquals("$edge", !noteDeleteFromStartToEnd(edge, rtl = false), noteDeleteFromStartToEnd(edge, rtl = true))
            assertEquals("$edge", deleteSign(edge, rtl = false), deleteSign(edge, rtl = true))
        }
    }

    @Test
    fun deletingANote_isNeverTheSwipeThatClosesNotes() {
        // Regression: a note row consumes the drag first, so closing Notes with a finger over a row
        // used to delete that note when both were a swipe left.
        listOf(false, true).forEach { rtl ->
            PanelEdge.entries.forEach { edge ->
                val closing = dismissDirection(edge)
                val closesHorizontally = closing.axis == SwipeAxis.Horizontal
                assertFalse("$edge rtl=$rtl", closesHorizontally && closing.sign == deleteSign(edge, rtl))
            }
        }
    }

    @Test
    fun clearReminder_isOfferedOnlyForANoteWithAReminder() {
        val plain = NoteItem(id = 1L, text = "milk")
        assertFalse(NoteAction.ClearReminder in noteActionsFor(plain))
        assertTrue(NoteAction.ClearReminder in noteActionsFor(plain.copy(reminderTime = 1_000L)))
        assertEquals(NoteAction.Delete, noteActionsFor(plain).last())
    }

    @Test
    fun reminderTime_keepsThePickedDayWestOfUtc() {
        // Regression: the date picker returns midnight UTC; read in Toronto time that is the previous evening,
        // so a reminder picked for 15 Oct used to be set for 14 Oct.
        val previous = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("America/Toronto"))
            val utcMidnight15Oct =
                Calendar
                    .getInstance(TimeZone.getTimeZone("UTC"))
                    .apply {
                        clear()
                        set(2026, Calendar.OCTOBER, 15)
                    }.timeInMillis
            val trigger = Calendar.getInstance().apply { timeInMillis = reminderTriggerTime(utcMidnight15Oct, 9, 30) }
            assertEquals(15, trigger.get(Calendar.DAY_OF_MONTH))
            assertEquals(9, trigger.get(Calendar.HOUR_OF_DAY))
            assertEquals(30, trigger.get(Calendar.MINUTE))
        } finally {
            TimeZone.setDefault(previous)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun notesUiController_performsAsyncCrudAndRestoreViaRepository() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val prefs = FakeSharedPreferences()
            val store = NoteStore(prefs = prefs, ioDispatcher = dispatcher, logWarn = {})
            val repo = NoteRepository(store)
            val controller = NotesUiController(repo = repo, scope = this)

            controller.load()
            assertTrue(controller.notes.value.isEmpty())

            controller.addNote("   ")
            advanceUntilIdle()
            assertTrue(controller.notes.value.isEmpty())

            controller.addNote("  Buy milk  ")
            advanceUntilIdle()
            assertEquals(1, controller.notes.value.size)
            val added = controller.notes.value.single()
            assertEquals("Buy milk", added.text)

            controller.toggleStarred(added.id)
            advanceUntilIdle()
            val starred = controller.notes.value.single()
            assertTrue(starred.isStarred)

            controller.updateNoteText(added.id, "Buy oat milk")
            advanceUntilIdle()
            val updated = controller.notes.value.single()
            assertEquals("Buy oat milk", updated.text)

            controller.updateNoteReminder(added.id, 12_345L)
            advanceUntilIdle()
            val withReminder = controller.notes.value.single()
            assertEquals(12_345L, withReminder.reminderTime)

            controller.updateNoteReminder(added.id, null)
            advanceUntilIdle()
            val clearedReminder = controller.notes.value.single()
            assertNull(clearedReminder.reminderTime)

            controller.toggleComplete(added.id)
            advanceUntilIdle()
            val completedNote = controller.notes.value.single()
            assertTrue(completedNote.isCompleted)

            controller.deleteNote(completedNote.id)
            advanceUntilIdle()
            assertTrue(controller.notes.value.isEmpty())

            controller.restoreNote(completedNote)
            advanceUntilIdle()
            assertEquals(listOf(completedNote), controller.notes.value)
        }
}
