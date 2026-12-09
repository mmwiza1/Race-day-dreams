# 0.23 implementation plan (Parts 6B–6E)

This is a proposed sequence for owner approval. Each part is developed on `feature/0.23-native-ios`, in the single 0.23 draft PR. Each part stops for owner review. Production code starts only after 6A is approved.

**Sequence change from the brief.** The process-scoped session runtime (N23-09) moves **into 6B**. It is a precondition for hosting several Compose controllers, so the shell cannot be built without it. 6D keeps notification routing and the recording-ownership decisions. The rest of the brief's order is unchanged.

## Part 6B: native iOS application shell

**Status: implemented for owner review** — see [PART_6B_IMPLEMENTATION.md](PART_6B_IMPLEMENTATION.md) and [NATIVE_SHELL_VERIFICATION.md](NATIVE_SHELL_VERIFICATION.md). The app-delegate adaptor (scope item 8) moves to 6D with the notification delegate that needs it.

- **Classification:** MAJOR (iOS host architecture). There is no shared-domain or Android navigation change.
- **Scope.**
  1. **Runtime.** `IosAppRuntime` is a process-scoped owner of `AppleCoachSession`, with a readiness state. Restore keeps its close-and-reopen and resets the stacks.
  2. **Routes.** `IosRoute` is a sealed type replacing `ApplePage` and its ID variables. Each route carries its title and arguments.
  3. **Coordinator.** `IosNavigationCoordinator` owns one `UITabBarController` and five `UINavigationController`s, created once. Tab roots are created lazily on first selection. It handles push, pop and present, and pop-to-root on reselection.
  4. **Hosted screens.** A per-route `ComposeUIViewController` factory hosts the existing `Apple*` and `Shared*` composables. Each has its own `onFocusBehavior` and navigation-bar title.
  5. **Shared code.** `LocalHostProvidesNavigation` (commonMain, default false) hides in-content Back and title rows on iOS only.
  6. **Bar items.**
     - Tab items use SF Symbols with the existing labels.
     - Each tab root has a Settings gear and a Record bar button.
     - Settings opens as a page sheet. Recording opens full screen, with `isModalInPresentation` while active or finishing.
  7. **Presenters.** Backup and document presentation uses the topmost presenter.
  8. **Swift.** `RaceDayRoot` returns the coordinator's root, and an app-delegate adaptor is added; the delegate is wired in 6D.
  9. **CI pin.** Xcode 26.x is pinned in the Apple CI jobs, if the owner approves (N23-13).
- **Expected files.**
  - `sharedUi/src/iosMain/.../application/AppleAppHost.kt`, largely replaced by `IosAppRuntime.kt`, `IosNavigationCoordinator.kt`, `IosRoute.kt` and `IosScreens.kt`.
  - New: `sharedUi/src/commonMain/.../coach/HostNavigation.kt`.
  - Small edits to the shared screens that draw "Back" or titles: 21 files, read-only conditionals.
  - `iosApp/RaceDayDreams.swift`.
  - `iosApp/UITests/RunningWorkoutPersistenceTests.swift`: tab queries.
  - `.github/workflows/multiplatform.yml`: only the Xcode pin, if approved.
- **Dependencies:** 6A approval and decisions 1–5 and 8 in the [proposal](NATIVE_IOS_ARCHITECTURE_PROPOSAL.md#decisions-for-the-owner).
- **Acceptance criteria.**
  - Five native tabs with labels and SF Symbols. Liquid Glass on the iOS 26.5 simulator, captured as a screenshot. Standard appearance on iOS 16–25, by build and owner check.
  - Every former `ApplePage` destination is reachable, and Back returns to the true previous screen. This fixes N23-01, including Settings › Body measurements › Back.
  - Switching tabs keeps each tab's stack and scroll position (N23-03). Reselection pops to root.
  - No duplicate Back or titles (N23-08). The tab bar is hidden only under modals.
  - Exactly one session per process, verified by a counter or assertion in a debug or test hook. Restore reopens it and resets the stacks.
  - Recording continues across minimise and return. Swipe-dismiss is blocked during finish.
  - Android: the canonical screenshots are unchanged, all instrumented suites and the API 35 optimised gate pass, and the APK is about 22.91 MB, with any difference over a few KB explained.
- **Focused tests.**
  - Kotlin `iosTest`: coordinator route mapping, push and pop, reselection, restore reset, and the runtime opening only once (with fake controllers where UIKit is not needed).
  - XCUITest, extended: tab switching with a preserved nested page, Back, swipe-back, Settings sheet open and close, the record modal, and screenshots in light and dark.
- **Risks.**
  - Memory with several Compose controllers (N23-14).
  - Keyboard insets inside navigation controllers.
  - Native and Compose scrolling interplay under the glass bars.
  - A Liquid Glass glitch if a tab controller is ever recreated. Mitigation: create it once.
- **Rollback.** The shell lives in new iOS-only files. Reverting the 6B commits restores `AppleAppHost`. The shared `CompositionLocal` is additive, with an Android default.
- **CI.** One full Apple run (`apple-shared` with the UI suite) and one full Android matrix. These are existing jobs. Iterate locally and with targeted dispatches. No new permanent jobs.

## Part 6C: native interactions and presentation

- **Classification:** MEDIUM.
- **Scope.**
  - Native date picking for the six typed-date fields (N23-05).
  - `UIAlertController` for destructive confirmations only (N23-07), through a host-provided confirm abstraction whose Android default is the existing Material dialog.
  - Keyboard dismissal and "Done" for numeric fields.
  - Sheet "Done" and "Cancel" in native bars.
  - Native `UIMenu` for the two dropdowns only if the interop is simple.
  - Accessibility foundations: focus after navigation and modal focus.
- **Expected files.** iOS host date-field and confirm providers in `iosMain`; small commonMain hooks with Android-preserving defaults; affected `Apple*` screens.
- **Dependencies:** 6B.
- **Acceptance criteria.**
  - No typed `YYYY-MM-DD` entry on iOS. Shared validation is unchanged.
  - Destructive actions use native alerts with Cancel.
  - The keyboard can always be dismissed, and fields stay visible above it.
  - VoiceOver announces each new screen and contains focus in modals.
  - Android is unchanged (canonical screenshots and suites).
- **Focused tests.** XCUITest covering date picking for the race date and result date, a destructive alert with cancel and confirm, and keyboard dismissal on a numeric field. Kotlin tests for date conversion with time zones.
- **Risks.**
  - The `UIDatePicker` interop inside Compose layout (`UIKitView` sizing).
  - Time-zone and date conversion.
  - The double-inset keyboard race seen in 0.22.
- **Rollback.** Providers fall back to the Compose implementations.
- **Outcome (6C, for owner review).** Implemented as planned, with these differences:
  - **Dates.** Eight date-only fields, including two strength start dates typed as DD/MM/YYYY.
    The picker is a page sheet, not an inline `UIKitView`, which avoids the sizing risk.
  - **Keyboard.** A native Done bar item on routes. Dialogs, which cover the bar, draw their own
    Done (N23-24).
  - **`UIMenu`.** Not adopted: the dropdowns stay Compose.
  - **VoiceOver.** Only the new controls' labels and roles were verified. Full VoiceOver focus
    acceptance moves to the 0.24 audit.
  - **CI.** Six Apple iterations (two test mistakes, one dialog layering issue, one focus-owner
    bug, one CI scope bug), one full Android matrix with one failed-job re-run, and one optimised
    gate. See [NATIVE_INTERACTION_VERIFICATION.md](NATIVE_INTERACTION_VERIFICATION.md).
- **CI.** One full Apple run and one full Android matrix.

## Part 6D: platform integration and lifecycle

**Status: implemented for owner review** — see [PART_6D_IMPLEMENTATION.md](PART_6D_IMPLEMENTATION.md) and [PLATFORM_INTEGRATION_VERIFICATION.md](PLATFORM_INTEGRATION_VERIFICATION.md). Finish ownership moved to the session (not a modal); heart-rate stays connected while minimised; the iOS 26 accessory replaces the banner on iOS 26 only. Two deviations are listed in the 6D record.

- **Classification:** MEDIUM–MAJOR (notification behaviour and recording presentation).
- **Scope.**
  1. Reminder routing (N23-06):
     - add `userInfo` to new requests;
     - legacy identifier parsing;
     - a Kotlin `UNUserNotificationCenterDelegate` assigned in `willFinishLaunching`;
     - a single consumed pending request, resolved after runtime readiness against the current plan;
     - fallback to Home with a note;
     - optional foreground presentation (decision 6).
  2. Recording continuity: the minimised-recording affordance (an iOS 26 tab accessory, or a banner on older iOS), the heart-rate scanning decision (N23-12), and the finish-ownership decision (decision 7).
  3. HealthKit and background regression protection. No permission or background-mode changes.
- **Expected files.** `AppleEveningNotifications.kt` (payload only), new `IosNotificationRouter.kt`, `IosAppRuntime.kt`, `AppleRecordingScreen.kt` (presentation only), and the Swift delegate adaptor.
- **Dependencies:** 6B (coordinator and runtime).
- **Acceptance criteria.**
  - Cold, warm and foreground taps open the intended current workout, or Home with a note when it was completed (opens its record), moved, replaced or deleted.
  - Repeated taps are idempotent. No tap starts or completes a workout.
  - Legacy 0.22 pending reminders route correctly.
  - Recording survives minimise, return, background and foreground. Finish cannot be cancelled by navigation.
- **Focused tests.**
  - Kotlin `iosTest` for router parsing (new and legacy), plan resolution for every case, the single-consumption rule, and readiness ordering.
  - XCUITest using a test-only launch environment that injects a notification response, gated like `RDD_UI_TEST_DATABASE`. This is because XCUITest cannot reliably tap system notifications.
  - Physical iPhone: real notification taps (owner).
- **Risks.** The delegate assigned too late (mitigated by doing it in `willFinishLaunching`); readiness races (mitigated by coordinator-only routing, which is the Android 0.22 lesson); recording continuity.
- **Rollback.** Revert the router and delegate. Notifications then behave as in 0.22.
- **CI.** One full Apple run and one full Android matrix.

## Part 6E: final verification and publication

- **Classification:** MEDIUM. The existing release process, with separate owner approval for merge and publication.
- **Scope.**
  - Version 0.23.0-test1 / 36 for Android, plus iOS 0.23.0 / 36.
  - Release notes.
  - The full Android and Apple gates, including the API 35 optimised gate.
  - Visual verification: iOS 26.5 simulator screenshots in light and dark, and Android canonical screenshots unchanged.
  - Compatibility: build for iOS 16.0; an older-runtime simulator check if available (see [acceptance](ACCEPTANCE_TEST_PLAN.md#older-ios-fallback)).
  - The signed Android upgrade 0.22 → 0.23, using the established post-publication emulator method.
  - Published-artifact verification and handover.
- **Acceptance criteria.** As for 0.22 5E:
  - checksums;
  - the pinned signer;
  - the manifest;
  - matching iOS archives;
  - data preserved through the upgrade;
  - no Android size regression beyond what is explained.
- **Rollback.** A forward release only, with a higher versionCode.
- **CI.** The existing post-merge release run.

**Outcome (6E):** see [PART_6E_RELEASE.md](PART_6E_RELEASE.md).

- The signed upgrade 0.22 → 0.23 now runs **before** publication, inside the existing publish job: the published 0.22 APK, the newly signed candidate, and the 0.22-era data exported by the API 35 job. It replaces the earlier post-publication method.
- The Apple shared job was accepted under an **owner-approved exception for 0.23 only**, on combined evidence from three attempts (N23-30). It is not described as green.
- Older-iOS and iPad runtime checks were unavailable on the hosted runners (N23-18).
- The memory comparison with the 0.22 host was not practical (N23-19).
