# Final validation for 0.26.2-test1 / 41

The owner approved the Android designs in PR #76. The approved visual source is `9b29eea9a294e9329ea1b7c9f05798a765bfd741`, with review renders committed at `c73b8e78427d1da1b1ac07161535f65bf030745e`. [Visual review](screenshots/README.md)

## Release verification

The final release checks cover Android API 28, 35 and 36, the API 35 optimised build, canonical screenshots, the shared and Apple suites, the standard unsigned iPhone and simulator packages and the optional WidgetKit extension build and embedding check. The publication workflow installs the authentic signed 0.26.1 baseline and verifies an in-place upgrade with representative data before publishing. Release status and artifact identities are recorded after those jobs complete.

The widget integration test checks Android provider registration, the actual RemoteViews payload after parcel transport, the full timed strength exercise and prescription in a shallow enlarged tile, the two hybrid tap targets and the strength workout estimate. The checked-in framework previews cover ten rendering scenarios using synthetic schedules. Those PNGs live under `docs/`. They are review assets.

The pre-merge batch on `cdd9c87` passed all three widget integration cases on API 28 and in both API 35 builds. An unrelated legacy diagnostic export test failed against the optimised build at its 4 KB baseline report assertion. The test now clears and drains its diagnostic fixture first, preserving the privacy and size assertions. API 36 encountered a Maven HTTP 429, and GitHub could not assign a hosted runner to Apple Shared. Apple Device built the standard app packages and separately verified WidgetKit extension embedding for both the iPhone and simulator SDKs. [Android batch](https://github.com/mmwiza1/Race-day-dreams/actions/runs/50352586363) · [Apple batch](https://github.com/mmwiza1/Race-day-dreams/actions/runs/50352586302)

The next batch on `f4665e0` passed Android API 28, 35 and 36, the optimised API 35 build, and the 530 required canonical captures. Local API 28 instrumentation also passed the corrected diagnostic test and three widget cases. Apple Device again verified both WidgetKit packages. Apple Shared reached the XCTest suite and twice failed at the same historical strength navigation assertion. In both runs the log recorded a tap on the Compose text after scrolling, followed by failure to find the Personal bests screen. The targeted XCTest adjustment moves the row clear of the native tab bar before tapping and includes the view hierarchy in failure output. Persistence and edit/delete assertions remain required. [Android verification](https://github.com/mmwiza1/Race-day-dreams/actions/runs/50400725377) · [Apple attempts](https://github.com/mmwiza1/Race-day-dreams/actions/runs/50400725394)

Both Android widget sizes were installed concurrently on the API 28 emulator's Launcher3 home screen. The screenshot uses synthetic widget data and the release candidate debug APK. It shows the compact small running and medium hybrid layouts with ordinary launcher icons. The optional iOS widget has build and embedding evidence. WidgetKit rendering and App Group provisioning on a physical iPhone remain open. [Android launcher capture](screenshots/android-launcher/api28-small-running-medium-hybrid.png)

Final head `e529d81c85cc1e2f4542c649880564a827d674a5` passed the full Android matrix, including the 900-case optimised API 35 suite and 530 required canonical screenshots. Apple passed compilation, simulator startup, shared tests, all 25 XCTest cases and optional extension embedding on both SDKs. The historical strength case also passed. GitHub squash-merged the identical tree as `0a06aeaa995468023e14d85e558c51eeb516085b`. GitHub's default squash message inherited a CI-skip marker from development checkpoints. The documentation-only follow-up starts the normal main publication workflow from the same app source. [Final Android checks](https://github.com/mmwiza1/Race-day-dreams/actions/runs/50418730497) · [Final Apple checks](https://github.com/mmwiza1/Race-day-dreams/actions/runs/50418730500)

## Physical-device acceptance

### Android

1. Upgrade from 0.26.1 over the existing installation. Confirm a known workout, plan and preference remain available.
2. Add **Next training** and **Training ahead** from the launcher. Inspect light, dark and increased system text, including a long timed strength prescription. Check that TalkBack announces the full exercise and prescription.
3. On a hybrid day, tap each tile from a cold launch and again with the app running. Complete or reschedule a workout, then check the next launcher refresh. Check rest, an empty programme and a return after local midnight.
4. Keep the existing Galaxy S24 Health Connect check separate. USER-BUG-001 remains open.

### iOS

1. Install the standard app using the existing re-signing process and check startup and retained data. The standard IPA is the app-only variant.
2. For a widget check, use a build provisioned with the same App Group on the host and extension. Add systemSmall and systemMedium from the gallery. Check light, dark, supported tinting, Dynamic Type and VoiceOver.
3. Tap both parts of a hybrid widget. Change or complete a workout and inspect the next WidgetKit refresh. Check rest, an empty schedule and a local date rollover. Refresh delivery is controlled by iOS.

[Widget architecture and provisioning](IMPLEMENTATION.md)
