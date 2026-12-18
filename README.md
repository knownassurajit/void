<p align="center">
  <img src="fastlane/metadata/android/en-US/images/icon.png" alt="VOID Launcher" width="128" height="128" style="border-radius: 20%;">
</p>

<h1 align="center">VOID</h1>

<p align="center">
  <em>A radically minimalist, high-performance Android launcher designed to combat digital addiction.</em>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-green?style=flat-square&logo=android" alt="Platform">
  <img src="https://img.shields.io/badge/Min%20SDK-26%20(Oreo)-blue?style=flat-square" alt="Min SDK">
  <img src="https://img.shields.io/badge/Target%20SDK-37%20(Android%2017)-blue?style=flat-square" alt="Target SDK">
  <img src="https://img.shields.io/badge/Language-Kotlin-purple?style=flat-square&logo=kotlin" alt="Language">
  <img src="https://img.shields.io/badge/UI-Jetpack_Compose-orange?style=flat-square&logo=jetpack-compose" alt="UI">
  <img src="https://img.shields.io/badge/License-GPLv3-red?style=flat-square" alt="License">
</p>

---

## 🌑 Philosophy

**VOID** is built on the principle of intentionality. By stripping away colorful icons, notification badges, and complex grid layouts, VOID eliminates the psychological triggers that lead to mindless scrolling. It provides a hyper-clean, text-based interface where you are in control of your phone, not the other way around.

---

## ✨ Core Features

- **Text-Only Home Screen**: Pin up to 10 of your most essential apps as clean text labels. No icons, no distractions.
- **Smart Notification Grouping**: A dedicated screen that groups system notifications by app with concise local summaries, categorized by conversation. Each app is a card: tap its header to show all of its notifications, swipe it either way (or use TalkBack's Dismiss action) to clear them. Without notification access the panel says why it is empty and links to the system page, and fills in as soon as you come back.
- **Offline Notification Summaries**: Summaries are generated locally from notification text; no AI model, cloud service, or GenAI SDK is required.
- **Integrated Quick Notes**: Fast, text-based checklist with stars, reminders and undoable swipe-to-delete; long-press a note for edit, reminder, copy, share and delete.
- **Granular Widget Grid**: A full-screen customizable widget grid (`4..8` columns dynamically capped per screen width, independent `Square` or `40..120 dp` row height, `0..16 dp` cell spacing, up to `12` rows): drag down or tap the strip at the top to bring in the header (title, Grid, Add widget), hold a widget in the picker and drag it onto the grid, or customize geometry live from the low-obstruction Grid sheet and **Settings → Panels → Widget grid**. Widgets are kept live and prewarmed after the first Home frame commits. See [`docs/features/widgets.md`](docs/features/widgets.md).
- **Granular Home Styling**: Per-block (clock, home apps) size, weight, any color (spectrum picker, hex codes, theme colors) and opacity, plus spacing, side margins and the clock/apps split, with a live preview in Settings.
- **Material 3 Expressive**: `material3` `1.5.0` Expressive APIs throughout — `MaterialExpressiveTheme`, expressive motion scheme and shapes, emphasized typography roles, `SegmentedListItem` (`ListItemDefaults.segmentedShapes`), `ButtonDefaults.shapes()`, `FilledTonalIconButton`, `FilledTonalIconToggleButton`, `FilledTonalButton`, M3 `TimePickerDialog`, `BottomSheetDefaults.DragHandle()`, `LoadingIndicator` / `ContainedLoadingIndicator`, and connected button groups (`ButtonGroupDefaults.ConnectedSpaceBetween`), backed by `31` `@Preview` functions across `19` UI files.
- **Deep Android 15 Integration**: Full support for Private Space, allowing you to access hidden and secure apps directly from the drawer.
- **Digital Wellbeing**: Today's screen time sits under the clock, and the app library can show each app's usage next to its name (Settings → Home screen → Screen time: show on Home, show in app library, usage access status and the size of the Home line). Both read the same usage-access data, so the per-app figures add up to the total; nothing is shown or queried until usage access is allowed.
- **Fluid Gestures**: Swipe up for apps, swipe down for the in-app notification list (toggle in Settings), and custom left/right actions. Panels move the way you swipe: swipe right and the panel slides in from the left edge, swipe up and the drawer rises from the bottom, while Home follows your finger and moves the same way underneath. Letting go after 56 dp or a quick flick opens it, moving back cancels it, swipes that start right at a screen edge work, and an app set as a swipe action opens at once while Home carries the swipe on, pushed aside and dimmed (Android 11 and earlier also slide the app in from the same side). Motion uses Material 3 spring physics that the animation-speed setting scales. The system back gesture (Android 14+) shows the Material predictive-back preview on every screen, and a swipe inside a screen toward its edge also leaves it (56 dp or a quick flick). See [`docs/architecture/motion.md`](docs/architecture/motion.md).
- **Modern UI**: Built with 100% Jetpack Compose and Material 3. Choose from 36 launcher fonts in a searchable picker: six bundled families that work offline (Google Sans default, DM Sans, Geist, Inter, Manrope, Plus Jakarta Sans), 29 Google Fonts families downloaded on demand by Google Play services (Poppins, Work Sans, Karla, Raleway, Inconsolata, Roboto, Source Serif 4, and more), and the system font. See [`docs/features/fonts.md`](docs/features/fonts.md).
- **Accessible by design**: every panel title, Settings group and section, app-library letter and picker group is a heading for TalkBack's heading navigation; swipe-only actions (dismiss a notification, delete a note, resize or move a widget) also exist as TalkBack actions; expandable cards and toggles say their state; touch targets are at least 48 dp; small text never uses transparency; all text is in string resources.
- **Searchable settings**: Grouped Look / Home / App library / Gestures & motion / Features / Permissions, with animation speed and content swipe-to-back.

---

## 📱 Screen Flow & Navigation

Navigate your device with a simple, gesture-based mental model:

```mermaid
graph TD
    A[Home Screen] -- Swipe Up --> B[App Drawer]
    A -- Swipe Left (finger moves left) --> D[Custom Action, enters from the right]
    A -- Swipe Right (finger moves right) --> E[Custom Action, enters from the left]
    A -- Double Tap --> F[Lock Screen]
    B -- Settings icon --> C[Settings]
    C -- Back --> B
    B -- Click App --> G[Launch App]
    B -- Back --> A
```

---

## 🛠 Technical Architecture

VOID Launcher leverages the latest Android development stack for maximum performance and a minimal footprint.

- **UI Framework**: [Jetpack Compose](https://developer.android.com/compose) with [Material 3 Expressive](https://m3.material.io/) (`material3` `1.5.0` on Compose BOM `2026.12.00`), `kotlinx-collections-immutable` `0.5.2`, `@Immutable` UI/data models, lifecycle-aware `collectAsStateWithLifecycle()`, and `androidx.navigationevent` predictive back handling (`NavigationBackHandler`).
- **Programming Language**: 100% Kotlin (targeting JDK 17 / Android SDK 37, using `java.time` and API 33+ `PackageManager` typed-flags compat helpers).
- **State Management & Performance**: Single-Activity (`MainActivity`) with `ViewModel` state holders, Kotlin Coroutines, and `StateFlow`:
  - **Clock Isolation**: `HomeClockState` (`MainUiViewModel.clockState`) isolates clock/date/battery/screen-time ticks so updates only recompose leaf composables in `HomeScreen` and pause when unsubscribed.
  - **Notification Pipeline**: `NotificationService.notificationsState` is collected route-scoped in `NotificationPanelRoute` (avoiding root recomposition) and serialized onto a conflated `Channel` on `Dispatchers.Default`, while `NotificationSummaryViewModel` batches local text extraction on `Dispatchers.Default`.
  - **App Cache & Drawer**: `AppCacheManager` uses `syncIfNeeded` (dirty flag + 5-minute interval throttling) with atomic `kotlinx.serialization` persistence (`apps_cache.json`), and `AppDrawerViewModel` provides pre-indexed search with Unicode Collator-order grouping.
  - **Notes, Settings & Widgets**: `NoteRepository` runs JSON parsing and persistence off the main thread on `Dispatchers.IO` under a `Mutex`; `SettingsScreen` renders long sections and search results in `LazyColumn` with memoized search (`evaluateSettingsSearch`); `WidgetsScreen` caches decoded `ImageBitmap` picker previews in an `LruCache` (`WidgetsViewModel.previewBitmapFor`) with isolated `WidgetDragState`.
- **Notification Processing**: Deterministic summaries run entirely on-device without an AI service or network request.
- **Background Tasks**: Powered by `WorkManager` for reliable, low-impact operations including note reminders and weekly network-connected library/font refreshes (`LibraryUpdateScheduler` / `LibraryUpdateWorker`).
- **Persistence**: Hybrid approach using `SharedPreferences` (accessed solely through `Prefs.kt`, with `Prefs.homeAppsVersion` for atomic slot tracking) and atomic `kotlinx.serialization` JSON files for lightweight, fast data access.

---

## 🚀 Getting Started

### Prerequisites
- **Android Studio Koala** (or newer)
- **JDK 17** or **JDK 21**
- **Android SDK Platform 37**

### Building from Source

```bash
# Clone the repository
git clone https://github.com/knownassurajit/void.git
cd void

# Single-variant open-source build (full features)
./gradlew clean assembleDebug
./gradlew assembleRelease
./gradlew bundleRelease
```

Output APKs land under `build/outputs/apk/debug/` or `build/outputs/apk/release/`.

### Environment & Configuration

- **Single-Variant OSS Build**: `src/main` is the sole runtime source set (`applicationId = "com.knownassurajit.app.launcher.voidlauncher"`, `.debug` suffix on debug builds). Platform capabilities (Widgets, Private Space, Notification Listener, Google Fonts provider) are gated at runtime via `FeatureAvailability` rather than build flavors.
- **SDK & Toolchain**: Gradle `9.9.4`, AGP `9.5.3`, Kotlin `2.5.0`, `minSdk = 26`, `compileSdk`/`targetSdk = 37` (`minorApiLevel = 1`), JDK `17`.
- **Local Setup**: Ensure Android SDK Platform 37 is installed (`ANDROID_HOME` or `local.properties` `sdk.dir=...`). No API keys or `.env` files are required for local debug or release builds.

### Testing & Static Analysis

```bash
# Code formatting check (ktlint)
./gradlew ktlintCheck

# Unit tests (58 suites, 585 tests)
./gradlew testDebugUnitTest

# Android Lint
./gradlew lintDebug

# Compose compiler stability & skippability reports (build/compose_compiler/)
./gradlew compileReleaseKotlin -Pvoid.composeReports=true

# Instrumentation tests (with a connected device or emulator)
./gradlew connectedDebugAndroidTest
```

> **Static Analysis Note**: `ktlintCheck` and `lintDebug` are enforced in CI. `detekt` is omitted because `detekt 1.23.8` is incompatible with Kotlin `2.5.0` / AGP `9.5.3`.

See [`docs/`](docs/) for architecture, features, settings, testing guides, [performance benchmarks](docs/testing/performance.md), and bug fix notes.

### Troubleshooting

- **Missing SDK 37 / Build Tools**: Install Android SDK Platform 37 and recent Build-Tools via Android Studio SDK Manager (`sdkmanager`), and verify `JAVA_HOME` points to JDK 17.
- **Play Services / Font Download Instrumentation Tests**: `FontProviderInstrumentedTest` skips the network font download test unless Play Services is present and `-Pandroid.testInstrumentationRunnerArguments.allowFontDownload=true` is passed.
- **Permission-Gated Panels**: Notification panels and per-app screen time remain empty until **Notification access** or **Usage access** is granted in Android Settings; VOID re-checks permissions on resume.
- **Transition Jank in Debug Builds**: Debug builds disable R8/minification and omit AOT baseline profiles; verify startup and transition performance on `assembleRelease`.

### Known limitations

- **`detekt` static analysis is omitted.** `detekt 1.23.8` is incompatible with Kotlin `2.5.0` and AGP `9.5.3`; formatting and static checks are enforced via `./gradlew ktlintCheck` and `./gradlew lintDebug` in CI instead.

- **Downloadable fonts need Google Play services.** The 29 Google Fonts families are fetched by the Play services font provider, not by VOID's own code. Without it, or offline before the first download, those families are unavailable and the picker says so; the six bundled families and the system font always work. A saved downloadable font renders in the default font until its download has finished in the current session.
- **Swipes inside a screen only close it from regions that do not scroll or slide.** A swipe toward a screen's edge closes it from headers, gaps and empty areas, but the drawer, the notification list and Settings lists scroll instead, and a note row slides to delete. The system back gesture (a preview of the screen underneath on Android 14+), the Back key and TalkBack's back or Dismiss action are the reliable ways out of scrolling screens. See [`docs/architecture/motion.md`](docs/architecture/motion.md).
- **The launch animation of a swipe app depends on the Android version.** On Android 12 and later the app's own entrance animation is system-owned and a third-party launcher cannot choose its direction (the public API has no way to; a custom window animation is ignored for a launch in a new task), so an app opened by a swipe uses the system's own animation there; VOID starts the launch the moment you let go and Home keeps moving in the direction of the swipe, pushed aside and dimmed, until the app takes over. Android 11 and earlier slide the app in from the side of the swipe. See [`docs/architecture/motion.md`](docs/architecture/motion.md).
- **Edge-origin swipes depend on the system.** A swipe that starts right at a screen edge reaches VOID because Home asks the system to leave those strips to it (`systemGestureExclusion`). Android grants this for the home activity (VOID as the default launcher) and may still relax it, and some OEM gesture implementations ignore it; a swipe the system keeps arrives cancelled and does nothing, while a swipe starting a little further in always works. The panel itself appears on release, not under the finger: Home follows the finger and the panel springs in after the commit. See [`docs/architecture/motion.md`](docs/architecture/motion.md).
- **Debug builds are much slower than release builds.** A debug APK is not minified or ahead-of-time compiled and carries the Compose tooling, so screen transitions stutter that run smoothly in a release build (`assembleRelease`, R8, with the baseline profile in `src/main/baseline-prof.txt`). Judge transition smoothness on a release build.
- **Widgets apply their views on a background thread only on Android 12 and later.** Android 11 and earlier have no option for it, so the widget views are still inflated on the main thread, one per frame after the slide-in.
- **A notification card cannot open its notification.** The in-app list and the summary show and clear notifications; to act on one (reply, open the app), use the system shade.
- Six requested names (Brogman, Volkga, Disttopian, Stanza, Vangura Sans, Noria) are commercial or personal-use fonts and are not offered; see [`docs/features/fonts.md`](docs/features/fonts.md) for alternatives.

> **Note:** The former `integrated` / `disintegrated` product flavors were removed. VOID ships as one OSS build with runtime capability gates. See [`docs/architecture/flavor-decision.md`](docs/architecture/flavor-decision.md).

---

## 🔄 CI/CD & Release Flow

Two workflows cover the branch pipeline, each scoped to a single concern:

| File | Trigger | Purpose |
|---|---|---|
| `.github/workflows/ci-cd.yml` | push to `develop`/`master`, PRs targeting `master` | develop/master pipeline (see below) |
| `.github/workflows/stage.yml` | push to `stage` | debug build → GitHub pre-release (`actions/setup-java` `6.3.0`) |

**`ci-cd.yml` jobs:**
- **`test`** — `./gradlew ktlintCheck`, `./gradlew testDebugUnitTest`, and `./gradlew lintDebug`, containerized (`eclipse-temurin:17-jdk-jammy`). Runs on every push to `develop`/`master` and on every pull request targeting `master`.
- **`debug-release`** (push to `develop` only, needs `test`) — re-runs `ktlintCheck`, unit tests, and lint, then builds and uploads a debug APK as a GitHub pre-release tagged `develop-v$version-$run_number`.
- **`pr-summary`** (pull requests targeting `master`, needs `test`) — re-runs unit tests and lint, then posts a `$GITHUB_STEP_SUMMARY` plus a sticky PR comment with test/lint results and a changelog preview since the last stable release tag.
- **`stable-release`** (push to `master` only, needs `test`) — **the single release path**: runs `ktlintCheck`, unit tests, and lint, builds `assembleRelease` + `bundleRelease`, signs via `r0adkll/sign-android-release@v1` (the only signing step — no unused keystore-decode step), renames to `void-release-v$version.{apk,aab}`, creates/pushes a `release/void/$version` branch for rollback tracking, publishes a GitHub stable release tagged `v$version`, and optionally publishes to the Google Play internal track.

Jobs run inside `container: image: eclipse-temurin:17-jdk-jammy`; each job installs `unzip`/`curl`/`git` via `apt-get` and sets up the Android SDK with `android-actions/setup-android@v3` before invoking Gradle.

**Google Play publishing** is gated on `secrets.PLAY_CONSOLE_JSON` being present. This fixes a bug in the old `play-release.yml`, which gated on `env.PLAY_CONSOLE_JSON != ''` — an env var that was never actually set before that condition was evaluated, making the gate either a permanent no-op or (if evaluated differently) capable of firing an unintended production Play publish on every push to `develop`. The fixed workflow resolves the secret in an earlier `play_console_check` step (a step's own `env:` is visible to its `run:`, just not to its own `if:`) and downstream steps gate on that step's output, so the Play publish step is a safe no-op with no `PLAY_CONSOLE_JSON` secret configured, and only runs on push to `master` when it is.

Required secrets for `stable-release`: `SIGNING_KEY`, `ALIAS`, `KEY_STORE_PASSWORD`, `KEY_PASSWORD` (APK/AAB signing, required), `PLAY_CONSOLE_JSON` (optional — enables Play Console publish).

---

## 🛡 Privacy & Security

VOID is designed with privacy as a first-class citizen:
- **No Ads. No Tracking.**
- **Local Summaries**: Notification summaries are generated on-device from notification text. Your notification data never leaves your phone.
- **Open Source**: The code is fully transparent and open for audit.

---

## 📄 License & Credits

VOID is a heavily restructured and modernized fork of **Olauncher**. We credit the original project for the foundational concept of a minimalist, text-based launcher.

- **License**: This project is licensed under the [GNU General Public License v3.0](https://www.gnu.org/licenses/gpl-3.0.en.html).
- **Original Base**: [Olauncher](https://github.com/tanujnotes/olauncher) by Tanuj.
- **Typography**: all six bundled families are under the SIL Open Font License 1.1, with the copyright notice kept in each font file: Google Sans (Copyright 2025 The Google Sans Project Authors), DM Sans (Copyright 2014 The DM Sans Project Authors, https://github.com/googlefonts/dm-fonts), Geist (Copyright 2024 The Geist Project Authors, https://github.com/vercel/geist-font), Inter (Copyright 2016 The Inter Project Authors), Manrope (Copyright 2019 The Manrope Project Authors, https://github.com/sharanda/manrope), and Plus Jakarta Sans (Copyright 2020 The Plus Jakarta Sans Project Authors, https://github.com/tokotype/PlusJakartaSans). The bundled Google Sans is a Latin/Cyrillic variable subset of the Google Fonts release and Geist is the unmodified upstream variable font (see [`docs/features/fonts.md`](docs/features/fonts.md); licence texts in [`docs/licenses/fonts/`](docs/licenses/fonts/)). The downloadable families come from Google Fonts, are licensed under the OFL by their authors, and are delivered by Google Play services; they are not part of the APK.
- **Icons**: Material Symbols (Google).

---

<p align="center">
  <em>“Are you using your phone, or is your phone using you?”</em>
</p>
