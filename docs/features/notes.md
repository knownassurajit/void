# Notes

Checklist-style notes with optional reminders (`NotesScreen`, `NoteRepository`, WorkManager reminder worker).

- Swipe dismiss / priority ordering
- Notification summaries apply only to notification text; notes remain plain text
- Reachable via configurable swipe actions from home

## Options, persistence, and deletion

- Swipe a note toward the start edge (right to left; left to right only when Notes opens from the left edge, where right to left closes the panel) to delete it. Nothing is drawn behind a resting row; a tint shows only while the row moves.
- Every deletion offers **Undo** (snackbar), restoring the note and re-arming a future reminder.
- Long-press a note for `NoteOptionsSheet` (`BottomSheetDefaults.DragHandle()` + `SegmentedListItem` actions: Edit, Star/Unstar, Mark done, Set/Change reminder, Clear reminder, Copy, Share, Delete). Tapping a note edits it. TalkBack exposes Delete as a custom action.
- Reminders use Material 3's `DatePickerDialog` and `TimePickerDialog` (`NoteReminderDialogs`) and are scheduled by `NoteReminderScheduler`: exact alarms when the user granted them (Android 12+), otherwise an inexact alarm. The receiver re-reads the note through the shared `NoteRepository.get(context)` singleton, so a deleted or completed note never fires.
- All note JSON parsing, sorting, and persistence run asynchronously off the main thread via `NoteRepository` (`Dispatchers.IO` under a `Mutex`), keeping `NotesScreen` and `NoteReminderReceiver` synchronized.

## Layout

Notes use the same Material 3 Expressive segmented list as Settings (`SegmentedListItem`, `ListItemDefaults.segmentedShapes`) with `contentType` hints in `LazyColumn`: active notes form one rounded group and completed notes a second group under "Completed (n)".
