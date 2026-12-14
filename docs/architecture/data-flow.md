# Data flow

```text
UI (Compose) → ViewModel → StateFlow → Repository/Prefs/Helpers → System
```

## Rules

- Unidirectional flow only.
- Never mutate UI state inside composables (except ephemeral gesture/local UI state).
- Business logic lives in ViewModels/helpers.
- Prefer `StateFlow` for reactive UI and collect with `collectAsStateWithLifecycle()` in composables.
- Use `NavigationBackHandler` (`androidx.navigationevent.compose`) for local back/dismiss gestures.
- SharedPreferences access only through `Prefs`.

## Key types

- `MainUiState` / `MainUiViewModel` — `@Immutable` home apps and layout state, plus isolated `HomeClockState` (`MainUiViewModel.clockState`) whose minute/second tick loop pauses when unsubscribed and only recomposes leaf clock/date/battery/screen-time composables
- `Prefs` / `HomescreenPreferences` — persistence + reactive homescreen stream, including `Prefs.homeAppsVersion` (`HOME_APPS_VERSION`) for atomic home-app slot reload tracking across `replaceHomeApps`, `swapAppLocations`, `setAppAtLocation`, and `MainViewModel.saveHomeApp`
- `AppCacheManager` — drawer app list cache, published already ordered by label (the drawer does not sort it again), throttled via `AppCacheManager.syncIfNeeded` (dirty flag + 5-minute `DEFAULT_MIN_INTERVAL_MS` interval under `Mutex`), persisted atomically via `kotlinx.serialization` (`apps_cache.json`), and kept refreshed weekly via `LibraryUpdateScheduler` / `LibraryUpdateWorker` when connected to a network
- `NoteRepository` — shared singleton store (`NoteRepository.get(context)`) coordinating `NoteStore` JSON parsing, serialization, and sorting off the main thread on `Dispatchers.IO` under a `Mutex` so `NotesScreen` and `NoteReminderReceiver` stay coherent
- `NotificationService` / `NotificationSummaryViewModel` — `NotificationService` serializes snapshot updates through a conflated `Channel` on `Dispatchers.Default` with package-broadcast label cache invalidation and route-scoped `collectAsStateWithLifecycle()` in `NotificationPanelRoute`; `NotificationSummaryViewModel` batches text extraction and `LocalNotificationSummarizer` calls on `Dispatchers.Default` with a `250 ms` debounce and snapshot-scoped dismissal tracking under `Mutex`
- `ScreenTimeSource` / `ScreenTimeMath` — today's foreground time per app from usage access; `MainUiViewModel` sums it for the Home line and `AppDrawerViewModel` hands the per-app figures to the app library, both read off the main thread
- Feature helpers — `PrivateSpaceHelper`, `LocalNotificationSummarizer`, `VoidAppWidgetHost` (an `AppWidgetHost`) in `WidgetsViewModel`
