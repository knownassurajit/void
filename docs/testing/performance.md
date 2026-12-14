# Performance & Compose Stability Benchmarks

Measured on `emulator-5554` (`Google_Pixel_8a_Virtual(AVD) - 17`, `sdk_gphone16k_arm64`, Android `17` / API `37`, `1080x2400`, density `420`, unlocked, `always_finish_activities` off) comparing the pre-optimization baseline (`94d268df`) against `develop` (`df9e72c2`).

## Cold-Start Launch Latency (`N = 5`, debug APK)

Measured after `am force-stop com.knownassurajit.app.launcher.voidlauncher.debug` via `am start -W`:

| Metric | Baseline (`94d268df`) | After Optimization (`df9e72c2`) | Delta |
|---|---:|---:|---|
| `TotalTime` min | `1314 ms` | `1236 ms` | `-78 ms` (`-5.9%`) |
| `TotalTime` **median** | **`1577 ms`** | **`1253 ms`** | **`-324 ms` (`-20.5%`)** |
| `TotalTime` max | `2316 ms` | `1496 ms` | **`-820 ms` (`-35.4%`)** |
| `WaitTime` min | `1316 ms` | `1238 ms` | `-78 ms` (`-5.9%`) |
| `WaitTime` **median** | **`1579 ms`** | **`1254 ms`** | **`-325 ms` (`-20.6%`)** |
| `WaitTime` max | `2319 ms` | `1501 ms` | **`-818 ms` (`-35.3%`)** |

## Frame Rendering & Scroll Smoothness (`dumpsys gfxinfo ... framestats`)

Each sequence started from a clean cold start followed by `dumpsys gfxinfo ... reset` and deterministic `adb shell input` gestures:

| Sequence | Phase | Total Frames | Janky Frames (Legacy %) | 50th %ile | 90th %ile | 95th %ile | 99th %ile |
|---|---|---:|---|---:|---:|---:|---:|
| **(a) Home → App Drawer → Scroll → Home** | Baseline | 151 | 105 (`69.54%` / `88.74%`) | `53 ms` | `105 ms` | `133 ms` | `150 ms` |
| **(a) Home → App Drawer → Scroll → Home** | **After** | 155 | 110 (`70.97%` / `90.32%`) | **`48 ms`** | **`93 ms`** | `150 ms` | `200 ms` |
| *(a) Delta* | | +4 | +5 (`+1.43 pp`) | **`-9.4%`** | **`-11.4%`** | `+12.8%` | `+33.3%` |
| **(b) Home → Settings → Home Cat. → Scroll → Home** | Baseline | 255 | 196 (`76.86%` / `81.96%`) | `57 ms` | `109 ms` | `150 ms` | `350 ms` |
| **(b) Home → Settings → Home Cat. → Scroll → Home** | **After** | 275 | 204 (`74.18%` / `83.64%`) | `57 ms` | **`101 ms`** | **`113 ms`** | **`150 ms`** |
| *(b) Delta* | | +20 | +8 (`-2.68 pp`) | `0%` | **`-7.3%`** | **`-24.7%`** | **`-57.1%`** |

Key breakdown improvements:
- **Drawer (`a`)**: `Slow UI thread` frames dropped from `77` to `69` (`-10.4%`), and median / 90th-percentile frame times improved by `-9.4%` and `-11.4%`.
- **Settings (`b`)**: `LazyColumn` + memoized `evaluateSettingsSearch` cut 95th-percentile frame times by **`-24.7%`** (`150 ms → 113 ms`) and 99th-percentile tail latency by **`-57.1%`** (`350 ms → 150 ms`).

## Compose Compiler Stability (`-Pvoid.composeReports=true`)

Captured via:

```bash
./gradlew compileReleaseKotlin -Pvoid.composeReports=true --rerun-tasks --no-daemon
```

Artifacts in `build/compose_compiler/release/VOID-module.json`, `VOID-classes.txt`, `VOID-composables.txt`, and `VOID-composables.csv`:

| Metric | Baseline | After Optimization (`df9e72c2`) | Delta |
|---|---:|---:|---|
| `totalClasses` | `150` | `159` | `+9` |
| `markedStableClasses` (`@Immutable`) | `4` | **`26`** | **`+22`** |
| `inferredStableClasses` | `94` | `92` | `-2` |
| `effectivelyStableClasses` | `98` (`65.3%`) | **`118` (`74.2%`)** | **`+20` (`+8.9 pp`)** |
| `inferredUnstableClasses` | `39` | **`37`** | `-2` |
| `inferredUncertainClasses` (`runtime`) | `13` | **`4`** | **`-9` (`-69.2%`)** |
| `totalComposables` | `544` | `696` | `+152` |
| `restartableComposables` | `522` | `677` | `+155` |
| `skippableComposables` | `402` (`73.9%`) | **`556` (`79.9%`)** | **`+154` (`+6.0 pp`)** |
| `knownStableArguments` | `6879` (`97.26%`) | **`8063` (`97.98%`)** | **`+1184` (`+0.72 pp`)** |
| `unknownStableArguments` | `160` | **`133`** | **`-27`** |
| `memoizedLambdas` / `totalLambdas` | `744 / 744` | `891 / 891` | `100%` |

Highlights:
- Resolved uncertain (`runtime`) status to `stable` on `MainUiState`, `AppModel`, `AppNotificationSummary`, `NotificationGroup`, `WidgetInfo`, `PinnedWidget`, `FontSpec`, `FontGroup`, `FontResolution`, `FontLoadEvent`, `HomeColor`, `NoteItem`, and `WidgetGrant.Bind`.
- `0` restartable non-skippable named composables (`VOID-composables.csv`); non-restartable helper composables reduced from `22` to `19`.

## Verification Summary (`df9e72c2`)

- `./gradlew ktlintCheck`: **PASS**
- `./gradlew testDebugUnitTest`: **PASS** — `58` suites, `585` tests (`0` failures, `0` skipped)
- `./gradlew lintDebug`: **PASS** — `0` errors (`237` warnings)
- `./gradlew assembleDebug` / `./gradlew assembleRelease`: **PASS** (`26.26 MiB` debug APK / `4.06 MiB` release APK)
- `./gradlew connectedDebugAndroidTest` (`emulator-5554`): `52` passed, `2` pre-existing failures (`LauncherSmokeTest.clockToggle_doesNotCollapseOrWipeHomeApps`, `RevealHeaderInstrumentedTest.aPullOnTheContentNeverOpensTheHeader`), `1` skipped (`FontProviderInstrumentedTest.downloadableFont_loadsFully_andCoversTheSample`, which passes **`3/3`** with `-Pandroid.testInstrumentationRunnerArguments.allowFontDownload=true`); total suite execution time dropped from `2m 10s` to `1m 26s` (`108.87s → 72.98s` summed XML time, `-33.0%`).
