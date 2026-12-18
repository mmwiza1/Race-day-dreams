# Widget review and local verification

## Android

- The amended Android widgets compiled at `dcd5297dc7a4ba3d8316e86d1270240effc68964` with `:app:assembleDebug :sharedUi:testDebugUnitTest`. The test task reused the passing 71 tests from the clean run on the identical shared inputs, including seven widget tests on scheduling, prescriptions, completion, signature selection, cache rollover and missing references. The subsequent widget Kotlin formatting adjustment changes whitespace only.
- The pinned formatter passed for all 1,291 configured source files. The modified renderer was formatted separately using the same Kotlin formatter. Static layout checks confirmed the matching header, title, prescription and signature order in the compact Android runtime and gallery layouts, and the placement of the day-status heading above the activity tiles.
- The debug APK is 70,866,988 bytes. It retains package `org.racedaydreams`, min API 28 and `0.26.1-test1 / 40`. Its 19 named widget XML files occupy 11,500 compressed bytes. A matched release APK comparison remains a release check.
- Earlier genuine launcher captures showed the jade/violet light hybrid view, dark strength, rest and empty states on Android 9. The 200% capture exposed a clipped per-side prescription. The amended design reorders the compact content to protect that line and caps each field’s system scaling to keep it usable. A fresh API 28 launcher capture was blocked before installation of the amended APK. The software emulator did not reach a stable home screen, and its system log reported `WATCHDOG KILLING SYSTEM PROCESS: Blocked in handler on ActivityManager` during startup.

## Capture handover

Use a disposable emulator with both native widgets pinned to the launcher. Seed the debug app's `no_backup/training-widget.json` with synthetic schedules matching the shared snapshot contract and refresh the providers using the widget rollover broadcast. Capture light hybrid (small running and medium running plus strength), dark strength, rest, empty and strength at 200% system font size. Verify both the long signature label and the whole time-per-side prescription on the actual home screen. Save genuine PNGs here and link them in draft PR #76. The original owner-supplied image remains the before reference.

## Apple

The project references, plists, entitlement separation and embedding script passed static checks. Apple compilation, rendering and App Group provisioning remain open. [WidgetKit preview fixtures](../../../iosApp/TrainingWidget/TrainingWidget.swift)

[Visual references, implementation and physical-device checklist](../IMPLEMENTATION.md)
