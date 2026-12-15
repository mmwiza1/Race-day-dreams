# Emulator environment and acceptance gate (E0)

## Environment

| Item | Value |
|---|---|
| Host | Linux cloud container, 4 vCPU, 15 GB RAM, **no KVM / no hardware virtualisation** (`/dev/kvm` absent, CPU has no vmx/svm flags) |
| Emulator | Android Emulator 37.3.10.0, headless (`-no-window`) |
| CPU acceleration | **None** — QEMU TCG software emulation (`-accel off`, `ANDROID_I_WANT_MY_TCG=yes`) |
| Rendering | SwiftShader software GPU (`-gpu swiftshader_indirect`) |
| System image | Android 9 (API 28) x86_64 "default" — the only image installed; API 28 is the app's minimum SDK |
| Device profile | 1080 × 2280 px, 440 dpi (≈ 393 × 829 dp; a typical modern 6.2″ phone width) |
| Emulated RAM | 3 GB; data partition 6 GB, wiped at boot (`-wipe-data`) |
| Animations | Disabled (window, transition, animator scales 0) to reduce load |
| Build under test | **Published** `Race-Day-Dreams-0.26.0-test1.apk`, downloaded from the `development` release; SHA-256 `49c4213d47b1dbb0a3316e8061f388ee54c0c2914911cdb6b6ec17957938077b` (matches the published checksum); versionName 0.26.0-test1, versionCode 39, minSdk 28, targetSdk 35; release-signed |
| Driving method | `adb shell input` taps/text/keys plus `uiautomator dump` to locate controls by visible text or accessibility description ([`scripts/audit/ui.py`](../../scripts/audit/ui.py), development-only, not packaged) |

## Limitations that affect the audit

- **Speed.** Without hardware acceleration the emulator runs many times slower than a phone. The first launch triggered a *System UI isn't responding* dialog from Android itself, and screens take seconds to settle after a tap. These are artefacts of software emulation: **no timing, frame-rate or responsiveness observation from this emulator is evidence about real-device performance.** Logcat "Skipped frames" and "Davey" lines are expected here and are not reported as findings.
- **One API level.** Only API 28 was available. API 35/36 system images were not installed; downloading one (~1.5 GB) and booting it under TCG was judged impractical within the disk allowance. Behaviour specific to Android 13+ (notification permission prompt, Health Connect as a system module, predictive back, 14+ foreground-service types) is therefore **not** covered interactively.
- **No Google Play services, no Health Connect provider.** The app correctly reports that Health Connect needs installing; imports from Health Connect/Samsung Health cannot be exercised.
- **No compact-width or physical-device run.** Large text and narrow width are tested by changing font scale and display size on the same emulator (E3).
- **iOS.** No macOS host or simulator is available. Interactive iOS functionality is **unverified** in this audit; prior Apple CI evidence from 0.26 is preserved but not re-run.

## Acceptance gate

| # | Requirement | Result | Evidence |
|---|---|---|---|
| 1 | Boot the emulator | Pass (after freeing disk and switching to `-accel off`; earlier attempts failed on disk space and an obsolete flag) | `sys.boot_completed=1` |
| 2 | Install Race Day Dreams | Pass — published APK, `adb install` Success (110 s) | `dumpsys package`: 0.26.0-test1 / 39 |
| 3 | Launch the app | Pass — `CoachActivity` resumed | [e0-02-starting-path](screens/e0-02-starting-path.webp) |
| 4 | Capture a screenshot | Pass | all `screens/` |
| 5 | Interact with a visible control | Pass — tapped "Train for a race", checkboxes, "Continue" | [e0-03-after-tap](screens/e0-03-after-tap.webp), [e0-05b](screens/e0-05b.webp) |
| 6 | Navigate between screens | Pass — onboarding steps 1–4, then Home, Plan, Calendar, Progress, Strength tabs | `e1-r1-tab-*.webp` |
| 7 | Enter information into a form | Pass — goal, approach, runs per week, running days, review, "Create my programme" | [e0-04-form-entry](screens/e0-04-form-entry.webp), [e1-onb-05-step4](screens/e1-onb-05-step4.webp) |
| 8 | Read application logs | Pass — `adb logcat --pid` | [evidence/e0-logcat-sample.txt](evidence/e0-logcat-sample.txt) |
| 9 | Reset an isolated profile | Pass — `pm clear org.racedaydreams`, relaunch shows the first-run starting path | [e0-06-after-reset](screens/e0-06-after-reset.webp) |

The gate is passed. The audit continues with real interaction on this emulator, labelled as such.

## Data seeding

Long histories are seeded through the app's **own supported restore path**: a complete backup ZIP is produced by the production backup encoder (`SqliteApplicationBackup`) from a synthetic database in a development-only JVM fixture, pushed to the emulator's Downloads folder, and restored through *Settings → Restore* in the UI. Everything else is entered through the UI. Each journey states which data came from which route.
