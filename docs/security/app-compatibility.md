# App Security & Banking Compatibility

## Why Some Banking, UPI, or Security Apps Flag Third-Party Launchers

Android provides **no API** for an app to whitelist itself inside *other* apps' runtime security (RASP) checks, Play Integrity, or anti-fraud SDKs. Those checks are enforced independently by each financial or enterprise app.

Common triggers in VOID and how they are handled:

| Signal | Trigger Details | VOID Status & Mitigation |
| --- | --- | --- |
| **Debug / debug-signed APK** | Debug APKs *are* signed—using the generic `CN=Android Debug` certificate—and set `android:debuggable="true"` without R8 minification. Security SDKs immediately flag sideloaded debuggable builds. | The `stage` branch continues shipping debug APKs for testing. For daily-driver phones running banking/UPI apps, install a **signed release build from `master`**. Settings → Permissions → **Security compatibility** flags debug builds live. |
| **Accessibility Service** | `MyAccessibilityService` enables biometric-safe screen lock and public-SDK shade expansion (API 28+). Even with `canRetrieveWindowContent="false"`, banking apps often block *any* active third-party accessibility service. | Strictly **opt-in**. VOID never spoofs `isAccessibilityTool="true"`. Turn it off in System Accessibility settings if a banking app complains. |
| **Device Admin (`BIND_DEVICE_ADMIN`)** | Previously used as a legacy Android 8.0–8.1 lock fallback, frequently flagged by scanners. | **Removed** (`DeviceAdmin.kt`, `policies.xml`, and `BIND_DEVICE_ADMIN` deleted). |
| **Notification Listener** | Used only for live notification summaries/panel. Malware abuses this permission to read OTPs. | Strictly **opt-in**; zero logging of notification titles, text, or keys. |
| **`QUERY_ALL_PACKAGES` / `PACKAGE_USAGE_STATS`** | Required for app drawer enumeration (`ROLE_HOME`) and Digital-Wellbeing-aligned Screen Time. | Kept strictly scoped to core launcher functionality; ignored privileged permissions (`MANAGE_USERS`, `MODIFY_QUIET_MODE`, `INTERACT_ACROSS_PROFILES`) were removed. |
| **Battery Optimization Whitelist** | Aggressive OEM task killers can interrupt Focus Mode schedules and `WorkManager` periodic sync/backups. | Settings → Permissions links directly to `ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` (without declaring Play-restricted `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`). |
| **Transitive `INTERNET` Permission** | VOID declares **no** `INTERNET` permission and omits `coil-network-*` (Coil 3 runs strictly offline RAM + 32 MB disk cache). However, `com.google.android.datatransport:transport-backend-cct` (pulled transitively by ML Kit GenAI) merges `android.permission.INTERNET` into the final manifest. | Documented transparently here; VOID itself performs zero network calls, analytics uploads, or remote logging. |

## Recommended Setup for Strict Banking / UPI Apps

1. Install a **signed release APK** built from `master` (not a `stage` / `develop` debug APK).
2. Keep **Accessibility Service** disabled unless you actively need double-tap / footer screen lock.
3. Open **Settings → Permissions → Security compatibility** to verify the live compatibility checklist.
4. Optionally open **Battery optimization** from Settings → Permissions to exclude VOID from background killing so Focus Mode schedules and weekly SAF backups stay reliable.
