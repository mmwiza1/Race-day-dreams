# Widget review and local verification

## Android

- A clean local run of `:app:assembleDebug :sharedUi:testDebugUnitTest` passed on `ce159aab9a4ab6680130afe6e2abf6a09f281c85`. The app source is `2c5739c669a0de216ed9c3bd9b77d15da11d03c6`. All 71 shared UI unit tests passed, including seven widget tests covering scheduling, actual prescriptions, completion, signature selection, substitutions, units, rollover and invalid or missing references.
- The rebuilt debug APK is 70,631,822 bytes. It retains package `org.racedaydreams`, min API 28 and `0.26.1-test1 / 40`. Its 19 named widget XML files occupy 11,529 compressed bytes. A matched release APK comparison remains a release check.
- Earlier genuine launcher captures showed the jade/violet light hybrid view, dark strength, rest and empty states on Android 9. The 200% capture exposed a clipped per-side prescription. The follow-up source permits another line for wide prescriptions and lets the compact signature label wrap. Temporary captures were lost on workspace restart. The replacement API 28 emulator booted and received the debug APK upload, then the cloud environment disconnected before installation and screenshot capture could be confirmed.

## Capture handover

Use a disposable emulator with both native widgets pinned to the launcher. Seed the debug app's `no_backup/training-widget.json` with synthetic schedules matching the shared snapshot contract and refresh the providers using the widget rollover broadcast. Capture light hybrid (small running and medium running plus strength), dark strength, rest, empty and strength at 200% system font size. Verify both the long signature label and the whole time-per-side prescription on the actual home screen. Save genuine PNGs here and link them in draft PR #76. The original owner-supplied image remains the before reference.

## Apple

The project references, plists, entitlement separation and embedding script passed static checks. Apple compilation, rendering and App Group provisioning remain open. [WidgetKit preview fixtures](../../../iosApp/TrainingWidget/TrainingWidget.swift)

[Visual references, implementation and physical-device checklist](../IMPLEMENTATION.md)
