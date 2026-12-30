# Security and privacy audit (checkpoint A3)

This is a defensive review of the published 0.26 source (`3ac6a252`) and the 9G release evidence, organised by the OWASP MASVS categories (STORAGE, CRYPTO, AUTH, NETWORK, PLATFORM, CODE, RESILIENCE, PRIVACY) and by the Android and Apple platform guidance on exported components, backups, health data and location.

Method: Source inspection, plus Persistence testing for import validation. Nothing was uploaded and no external system was tested. **No automated dependency vulnerability scan was possible**: osv.dev and similar services cannot be reached from this environment, and no offline vulnerability database is installed. That is an audit limitation, not a finding.

## 1. Summary

**No confirmed vulnerability** was found. Two Low items and one limitation are recorded:

| ID | Title | Class | Severity |
|---|---|---|---|
| PA26-015 | Backups have no integrity check; a renamed optional key restores with the field silently dropped | Data integrity | Low |
| PA26-016 | On Android, complete backup and restore sit on "Record a run" and not in Settings; iOS puts them in Settings | UI/UX friction / parity | Low |
| – | Dependency CVE scan not executed (no network access to vulnerability databases) | Audit limitation | – |

## 2. Platform and components (MASVS-PLATFORM)

**Evidence:** `app/src/main/AndroidManifest.xml`.

| Component | Exported | Assessment |
|---|---|---|
| `CoachActivity` (launcher) | Yes, required | It handles only an update-open flag and reminder deep links. `ReminderNavigation.consume` requires the exact scheme, authority and a single path segment, and opens only an existing workout ID. Malformed input is ignored (Source, A1). Benign. |
| `HealthPermissionRationaleActivity` | Yes, required by Health Connect | Shows the privacy rationale only. |
| `ViewHealthPermissions` alias | Yes | Protected by `START_VIEW_PERMISSION_USAGE`, a system-only permission. Correct. |
| `RunRecordingService`, `GymRestAlarmReceiver`, `UpdateInstallReceiver`, `ReminderReceiver`, `MainActivity` | No | `ReminderReceiver` receives the system broadcasts `BOOT_COMPLETED`, `TIME_SET` and `TIMEZONE_CHANGED`, which are delivered even when the component is not exported. |

There is no `ContentProvider`, no `FileProvider` and no implicit-intent service. Pending intents for reminders and rest alarms target explicit components (Source).

## 3. Permissions (MASVS-PRIVACY)

All 29 declared permissions map to an existing feature, confirmed in A1:

- Health Connect reads (exercise, distance, heart rate, HRV, resting HR, sleep, steps, weight, height, history) are used by `HealthConnectGateway` and `HealthIntelligenceGateway`.
- The writes (`WRITE_EXERCISE`, `WRITE_DISTANCE`) are used by `RecordedRunWriter`.
- Location, foreground service (location and connected device), wake lock, activity recognition and the battery-optimisation request support GPS recording.
- The Bluetooth permissions support heart-rate straps. `BLUETOOTH_SCAN` carries `neverForLocation`, and the legacy permissions are capped at SDK 30.
- `INTERNET` and `REQUEST_INSTALL_PACKAGES` support the in-app update only.
- Notifications, boot and vibration support reminders and the rest timer.

No permission is unused. Health permissions are requested at the point of use with a rationale screen (Source).

## 4. Data storage (MASVS-STORAGE)

- `allowBackup="false"` and `fullBackupContent="false"` are set. `data_extraction_rules.xml` excludes every domain from both cloud backup and device transfer. Health and location data therefore never leave the device through Android backup.
- The database lives in app-private storage. It is not encrypted at rest. This relies on Android file-based encryption, which is the platform norm for apps without a threat model requiring otherwise.
- **User exports.** App and complete backups and GPX files are written through the Storage Access Framework to a location the user chooses. They are **not encrypted**, and the app says so: "Exported backups are not encrypted by the app" (`SettingsScreen.kt:210`). This is disclosed behaviour, not a vulnerability.
- **Diagnostics** (`DiagnosticExport.kt`). The user reviews the JSON before anything is exported. Recording reports state that coordinates and routes are excluded. They contain device and app information, permissions, session time and GPS delivery statistics.
- **Logging.** The Android production code has two `Log.w` calls: a missing offline basemap ID and a rest-alert scheduling failure. No health values, coordinates or identifiers are logged. The shared modules have no `println` in production code.

## 5. Network and update integrity (MASVS-NETWORK, MASVS-CODE)

- `usesCleartextTraffic="false"`. The only remote hosts are `github.com` release downloads (`AppUpdates`, the update manifest and APK). There is no analytics SDK, crash reporter, advertising or third-party API. Maps use offline basemap assets.
- **Update verification** (`ApkVerifier.kt:73–110`). An update is installed only if all of the following hold:
  - the SHA-256 of the downloaded APK equals the manifest value;
  - the package name matches;
  - the version code equals the announced one and is newer than the installed one;
  - the signer certificate equals the installed certificate, the manifest certificate **and** the pinned release certificate built into the app (`RELEASE_CERTIFICATE_SHA256`).

  The APK size is bounded at 1–300 MB (`AppUpdates.kt:26–27`). A compromised manifest alone cannot install a differently signed APK, and Android would refuse such an install anyway. This was verified at 9G with the real published artifacts.
- Signing keys exist only in CI secrets. No keystore or secret is committed (repository scan in A1).

## 6. Input validation and import (MASVS-CODE)

- **Backup restore** was fuzzed with 600 corrupted files (`ANALYTICS_AND_DATA_INTEGRITY.md` §4). Every rejection left the database unchanged and there were no integrity or foreign-key violations. Future versions and incomplete files are rejected before any database access. The one weakness is PA26-015: an edited file that is still valid can drop optional fields.
- **GPX import.** The parser accepts only the GPX 1.0 and 1.1 namespaces. XML external entities: `GpxFiles.kt:25–30` uses `XmlPullParser` with `FEATURE_PROCESS_DOCDECL` disabled and rejects any `DOCDECL` event and any entity reference outside the five predefined ones (Source). **No XXE exposure identified.**
- **Health Connect and Apple Health records** are structurally validated in `ActivityRecord`. Implausible-but-valid summaries remain the carried-forward H22-09 / PA26-017.
- **Manual entry** fields are bounded: climbing attempts 1–999, session 60 s–24 h, at most 300 problems; strength reps and load are validated in the domain constructors (Source and existing contract tests).

## 7. Release configuration (MASVS-RESILIENCE)

- Release builds set `debuggable false` and `minifyEnabled true` (R8). 9G verified the published APK as non-debuggable.
- No debug menu, test hook or screenshot harness is reachable in the release build. The desktop screenshot targets and audit tests are test source sets only.
- There is no root, tamper or anti-debug detection. That is appropriate for a personal training app with no server secrets.

## 8. iOS (Source only)

- The iOS app is unsigned for distribution (development artifacts), so platform signing assurances apply only once it is installed through the owner's own provisioning.
- HealthKit and location usage strings are present (9G verified the `.ipa` `Info.plist`).
- Backup and export go through `AppleBackupDocuments`, using the system document picker, and are disclosed as unencrypted in the same way as on Android.

## 9. Dependencies (MASVS-CODE)

The production dependency set is small and first-party. On Android: AndroidX Activity, Lifecycle and Navigation Compose, the Compose BOM 2025.07.00 with Material 3, Health Connect client 1.1.0, kotlinx-coroutines 1.9.0, and Guava 33.7.2-android (narrowed in 0.22). The shared modules use Compose Multiplatform and kotlinx-serialization. There are no networking, analytics or native third-party libraries; the native libraries total 37,392 bytes and are unchanged since 0.25. A CVE scan **was not executed** (§ intro). Recommended remediation: a periodic offline-capable dependency scan in CI. That is a process recommendation (Group 5), not a finding.

## 10. Backup discoverability (PA26-016)

- **Android:** the Settings backup card (`SettingsScreen.kt:181`, `SharedBackupSettings(state.busy, export, restore)`) offers only the app backup and restore. **Complete backup** and **Restore complete backup**, which are the only backups that include route and recording detail, appear in `RecordingFiles` on the **Record a run** screen (`RecordingScreen.kt:111`). Help text in `AppUpdatesSettings.kt` and `StorageManagementScreen.kt:203` points users there.
- **iOS:** `AppleSettingsScreen.kt:203–207` passes `completeExport` to the same shared card, so complete backup is in Settings.

A user preparing to change phones naturally looks in Settings and may make an app backup without the GPS routes. This is not a vulnerability. It is a **UI/UX friction and parity gap, Low**, recorded because it affects data portability.
