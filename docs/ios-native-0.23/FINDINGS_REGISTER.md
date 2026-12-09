# 0.23 findings register (native iOS)

Source: main `ebd22263` (Part 6A). Part 6B status is in the table [below](#part-6b-status); its evidence is in [NATIVE_SHELL_VERIFICATION.md](NATIVE_SHELL_VERIFICATION.md).

**Evidence types:**

- **Confirmed (source):** the behaviour follows directly from code that was inspected.
- **Confirmed (test):** an existing test shows it.
- **Risk:** plausible but not observed.
- **Unverified:** needs a simulator or a physical device.

No iOS simulator was available in Part 6A, so no finding is "confirmed by running". See the [investigation](PART_6A_INVESTIGATION.md#visual-evidence).

## Confirmed design and usability shortcomings

| ID | Finding | Evidence | Impact | Proposed part |
| --- | --- | --- | --- | --- |
| N23-01 | **No back stack or system back.** Navigation is one `page` variable. Return targets are hard-coded or remembered once. There is no edge-swipe Back and no Back in a navigation bar. Example: Settings › Body measurements › Back lands on **Home**, not Settings. | Confirmed (source): `AppleAppHost.kt`, `ApplePage` (34 values) and `AppleBodyMeasurements(back = { page = START })`; no `BackHandler` in `iosMain` | Medium: disorientation, and an unexpected destination after Back | 6B |
| N23-02 | **Tab bar is a Compose-drawn Material 3 `NavigationBar`.** It cannot take Liquid Glass and uses Android's selection indicator and icons. It shows on every page, including Record and Settings, with no tab selected there. | Confirmed (source): `CoachNavigationBar` rendered unconditionally in `AppleAppContent`; `route` is `null` for non-tab pages | Medium: looks non-native, and unclear location on detail pages | 6B |
| N23-03 | **Tab switches discard per-tab state.** The nested page, scroll position and in-screen selections are lost. Example: Strength › Exercises, then Plan, then Strength returns to Strength home. Reselecting a tab does not pop to root. | Confirmed (source): single `page` state, no `SaveableStateHolder`; `selectTab` assigns root pages | Medium | 6B |
| N23-04 | **No navigation bar or titles.** A plain row of "Record" and "Settings" text buttons sits above every page. | Confirmed (source): the `Row` in `AppleAppContent` | Low–medium: non-native chrome, and the actions compete with content | 6B |
| N23-05 | **Dates are typed as `YYYY-MM-DD` text on iOS** in six places. Android substitutes a date picker for the same labels. | Confirmed (source): `AppleRunningPlan.kt:102`, `SharedPlannedWorkoutScreen.kt:440`, `AppleScheduleSettings.kt:82`, `AppleRecordedResults.kt:74`, `AppleAssessmentScreen.kt:30`, `AppleAppHost.kt:336`; Android `CoachInput` and `CoachField` route these labels to `DateInput` | Medium: error-prone entry, and a parity gap | 6C |
| N23-06 | **Reminder taps do not route (carried from 0.22).** Requests carry no `userInfo`, and no `UNUserNotificationCenterDelegate` exists, so a tap opens the app at its current page or Home. Reminders due in the foreground are not shown. | Confirmed (source): `AppleEveningNotifications.kt` content and identifier `org.racedaydreams.evening.<id>`; no delegate in `iosApp` or `iosMain` | Medium: a parity gap with the Android 0.22 fix | 6D |
| N23-07 | **Destructive confirmations use Material dialogs.** About 35 Compose `AlertDialog` call sites, including destructive ones. | Confirmed (source) | Low: convention mismatch only | 6C (destructive confirmations only) |
| N23-08 | **Shared screens draw their own "Back" buttons and headings.** 31 "Back" texts in 21 files. Under a native navigation bar these would duplicate Back. | Confirmed (source) | Blocks a clean native bar unless hidden on iOS | 6B (opt-in `CompositionLocal`) |

## Architectural preconditions and risks

| ID | Item | Evidence | Assessment |
| --- | --- | --- | --- |
| N23-09 | The session is owned by the root composition (`remember` in `raceDayViewController`). A shell with several Compose controllers needs process-scoped ownership. | Confirmed (source) | **Precondition** for 6B. It is also the remedy 5C named for H22-06. H22-06 itself stays **not reproduced**. |
| N23-10 | **Recording finish and save run in the Record screen's composition scope.** Today the tab bar and Settings stay tappable during finish, so leaving mid-finish could cancel the command. | Confirmed (source): `AppleRecordingScreen` `rememberCoroutineScope`, tab bar always rendered | **Risk** (H22-05 class). H22-05 remains **partially verified**. Mitigate with a non-dismissible modal while active or finishing (6B and 6D); session-scope ownership is an owner decision. |
| N23-11 | **The backup document picker is presented from the root controller.** In a native shell the topmost presenter differs. | Confirmed (source): `AppleBackupDocuments.kt:143,185` | Risk: a presentation failure if not adapted. 6B and 6C. |
| N23-12 | **Heart-rate scanning stops when the Record page leaves the composition.** A minimisable recording modal would trigger the same disposal. | Confirmed (source): `DisposableEffect(recorder) { onDispose { recorder.stopHeartRateScan() } }` | Behaviour decision in 6D. Recording itself is unaffected. |
| N23-13 | **Apple CI uses the runner's default Xcode** (26.6 today). Third-party reports say Xcode 27 is released. A default switch could break Kotlin/Native 2.1.21, or change the design SDK, without warning. | Confirmed (source): no `xcode-select` or `DEVELOPER_DIR` in `multiplatform.yml`; Xcode 27 status unverified | Risk. Propose pinning Xcode 26.x (owner approval). |
| N23-14 | **Memory and rendering cost of several live `ComposeUIViewController`s** (5 tab roots plus pushed screens). | Unverified | Measure in 6B on the simulator; create tab roots lazily on first selection. |
| N23-15 | **Compose content does not get UIKit's scroll-to-top or scroll edge effects** under glass bars. | Unverified | Accept, or add a coordinator scroll-to-top hook (6B). |
| N23-16 | **XCUITest helpers match by label (`firstMatch`).** Native tab buttons and content headings can share labels ("Progress"). | Confirmed (source): `control()` in `RunningWorkoutPersistenceTests.swift` | Test adaptation in 6B: query `app.tabBars.buttons[...]`. This must not weaken assertions. |

## Observations (not defects)

- **O-1.** The first tab is labelled "Home" on both platforms; the 0.23 brief calls it "Today". This is an owner decision; see the [proposal](NATIVE_IOS_ARCHITECTURE_PROPOSAL.md#decisions-for-the-owner).
- **O-2.** `UIDesignRequiresCompatibility` is absent, and CI builds with the iOS 26 SDK. Any native UIKit or SwiftUI component added in 0.23 takes Liquid Glass on iOS 26+ without extra work.
- **O-3.** iOS navigation is already separate from Android's (`ApplePage` versus Jetpack `NavHost`). Replacing it does not touch Android navigation.
- **O-4.** iOS's existing strengths:
  - the same shared coaching, storage, health and recording-evidence semantics as Android;
  - a session-owned recorder that survives page changes;
  - a single scene, which keeps the lifecycle simple;
  - 24+ shared screens;
  - Dynamic Type capping on chrome;
  - native HealthKit, CoreLocation, Bluetooth, speech and document-picker integrations;
  - an XCUITest suite that exercises shared navigation and persistence.

## Carried 0.22 findings

| ID | Status entering 0.23 | 0.23 effect |
| --- | --- | --- |
| H22-05 | Partially verified | Presentation mitigation in 6B and 6D; physical verification still needed |
| H22-06 | Not reproduced | The ownership precondition is removed by the process-scoped runtime (6B); still needs physical iPhone observation |
| iOS reminder-tap parity | Open (carried from 0.22) | N23-06, 6D |
| Issue #61 (exercise catalogue) | Planned for 0.24 | Out of scope |

## Part 6B status

| ID | 6B outcome |
| --- | --- |
| N23-01 | **Resolved in 6B.** Native stacks with Back and swipe-back; Settings › Body measurements › Back returns to Settings (coordinator test and `NativeShellTests`). |
| N23-02 | **Resolved in 6B.** Native `UITabBarController`; hidden only under the Settings sheet and full-screen recording. |
| N23-03 | **Resolved in 6B.** Independent stacks kept across tab switches; reselect pops to root or scrolls to top. |
| N23-04 | **Resolved in 6B.** Native navigation bars with titles; Settings and Record are bar buttons on tab roots. |
| N23-05 | Open, 6C. |
| N23-06 | Open, 6D. |
| N23-07 | Open, 6C. |
| N23-08 | **Resolved in 6B** for stack Backs (hidden on iOS through `LocalHostProvidesNavigation`; Android default unchanged). In-screen section controls are kept by design. |
| N23-09 | **Resolved in 6B.** `IosAppRuntime` owns the one session; UI tests assert `sessions=1`. H22-06 stays **not reproduced**. |
| N23-10 | **Mitigated in 6B.** Full-screen recording cannot be swiped away; Minimise/Close is disabled while finishing; a minimised recording stays composed. Session-owned finish remains 6D. H22-05 stays partially verified. |
| N23-11 | **Resolved in 6B.** Pickers present from the hosting screen controller, including inside the Settings sheet. |
| N23-12 | Unchanged: the minimised recording stays composed, so heart-rate scanning continues; the ownership decision is 6D. |
| N23-13 | **Resolved in 6B.** Xcode 26.6 (17F113) pinned and verified in `apple-shared` and `apple-device`. |
| N23-14 | **Measured in 6B** ([NATIVE_SHELL_VERIFICATION.md](NATIVE_SHELL_VERIFICATION.md)). Hosts return to 5 after push/pop, Settings and recording cycles; footprint 52 → 73 MB over the whole lifecycle test. In-run deltas only; no baseline against the old host. |
| N23-15 | **Partly addressed.** Coordinator scroll-to-top for CoachPage roots. Content does not scroll under the bars (`safeDrawingPadding`): no scroll-edge effect. |
| N23-16 | **Resolved in 6B.** UI tests use `app.tabBars.buttons[...]` and `app.navigationBars.buttons[...]`; no assertion removed. |

New in 6B:

| ID | Finding | Status |
| --- | --- | --- |
| N23-17 | Scroll-to-top on reselection works only for roots built on `CoachPage` (shared `verticalScroll`). Screens with their own `LazyColumn` do not scroll to top. | Known limitation; extend if the owner wants it. |
| N23-18 | iPad is verified at build level only (no iPad simulator run in CI). | Owner or later part. |
| N23-19 | Memory comparison with the 0.22 single-controller host was not feasible in one run. | Accepted; in-run release checks instead. |
| N23-20 | Kotlin/Native casts to protocols that UIKit adopts in Objective-C categories throw at run time (the diagnostics label stalled UI-test launches). | **Fixed in 6B** (key-value coding). Avoid such casts. |
| N23-21 | `ComposeUIViewController`'s default `FocusableAboveKeyboard` slid content up on top of the keyboard insets, leaving the end of long forms behind the keyboard. | **Fixed in 6B** (`OnFocusBehavior.DoNothing`); 6C should still check keyboard layouts on device. |
| N23-22 | The interim "Return to recording" banner used white headline text on `systemRed` (3.4–3.55:1). | **Fixed in 6B**: #D70015, 5.38:1 in light and dark. The 6D accessory replaces it. |
| N23-23 | The Settings sheet shows the native title "Settings" and the shared screen's own "Settings" heading. | Minor; left for 6C with other in-screen headings (N23-08 kept section controls by design). |

## Part 6C status

| ID | 6C outcome |
| --- | --- |
| N23-05 | **Resolved in 6C.** Native `UIDatePicker` sheets for all date-only fields on hosted iOS screens (eight fields, including two strength start dates). Cancel never changes the value; dates are date-only in every zone and across DST. Android unchanged. |
| N23-07 | **Resolved in 6C for destructive confirmations.** `UIAlertController` with a destructive action and a safe Cancel, presented from the topmost controller, at most once. Informational, choice and form dialogs stay Compose, deliberately. |
| N23-15 | **Accepted.** No scroll-edge effect: content stays inside the safe area. No custom glass. |
| N23-17 | **Resolved in 6C.** Calendar (list, week and month) scrolls to top on reselect; the other four roots already did. |
| N23-18 | Unchanged: iPad at build level only. |
| N23-19 | Unchanged and accepted. 6C lifecycle: 52 → 74 MB (6B 52 → 73 MB), `alerts=0`, `datePickers=0` at every checkpoint. |
| N23-21 | **Follow-up done in 6C.** `OnFocusBehavior.DoNothing` kept. Numeric keyboards get a native Done; the timed-recovery "Save step" test still passes. A physical-device check is still worthwhile. |
| N23-23 | **Resolved in 6C.** The Settings sheet shows only the native title. |

New in 6C:

| ID | Finding | Status |
| --- | --- | --- |
| N23-24 | Compose dialogs are drawn above the route's navigation bar on iOS, so a bar item is present but not hittable while a dialog is up. An in-Compose Done bar above the keyboard on a route froze scrolling (run 47938855767). | **Resolved in 6C.** Routes use a native bar item; the four dialogs with fields draw their own Done, which reads the dialog's own focus manager. |
| N23-25 | The draft-PR iOS UI scope check failed silently on large PRs: `printf … \| grep -q` under `pipefail` gave a broken pipe, so the suite was skipped (run 47972452521). | **Fixed in 6C** (`multiplatform.yml`, here-string). |
| N23-26 | API 28 can register Android's date dialog later than the 15 s wait in `CoachOnboardingTest.officialResultIsStored…` (run 48009465653 attempt 1). Re-run passed; 6C did not touch the dialog. | Known flake, also noted in the test. Raise the wait or wait on the dialog window if it recurs. |


## Part 6D status

| ID | 6D outcome |
| --- | --- |
| N23-06 | **Resolved in 6D.** A `UNUserNotificationCenterDelegate` installed in `willFinishLaunching` routes reminder taps (cold, warm, foreground) to the planned workout on Home, once, after the session and shell are ready; 0.22 reminders without `userInfo` resolve from their identifier. Foreground reminders are shown as banners. Tested with simulated activation through the delegate's router; operating-system delivery is not exercised by CI. |
| N23-10 | **Resolved in 6D (architecture).** Finish and save run in the session-owned `RecordingFinalisation`, not the screen's scope; at most one finish per recording; navigation and screen disposal cannot cancel it; restore is refused while a finish is active. |
| N23-12 | **Resolved in 6D.** The heart-rate connection belongs to the recording session: minimising keeps it, finishing or closing releases it, and it reconnects only to the chosen sensor (no scan after start). |
| N23-18 | Unchanged: iPad at build level only (the accessory's iPad placement is UIKit's). |
| N23-19 | Unchanged and accepted. 6D lifecycle measurements are in [PLATFORM_INTEGRATION_VERIFICATION.md](PLATFORM_INTEGRATION_VERIFICATION.md). |
| N23-22 | **Superseded on iOS 26** by the native bottom accessory; the #D70015 banner remains below iOS 26. |
| N23-25 | **Regression check added in 6D** (`scripts/test-ios-ui-scope.py`, run in the existing schema step; no new job). |
| N23-26 | Not recurred in 6D runs so far; no change made. |

Carried 0.22 findings after 6D:

| ID | Status after 6D |
| --- | --- |
| H22-05 | **Partially verified (architecture fixed).** Session-owned finalisation; real-SQLite tests demonstrate screen disposal, repeated requests, cancellation before and after commit, failure then retry, diagnostics failure after commit, planned-workout association, recovery and database integrity. Not demonstrated: the operating system ending the process during a save on a physical iPhone, and storage-full or I/O errors on device. |
| H22-06 | **Not reproduced.** No new evidence. |
| iOS reminder-tap parity | **Resolved** (N23-06). |
| Issue #61 | Planned for 0.24. |

New in 6D:

| ID | Finding | Status |
| --- | --- | --- |
| N23-27 | The Settings sheet's Compose host is released asynchronously after dismissal, so a host count read straight after Done can still include it (first 6D UI run, `testRecordingMinimisesAndReturnsToTheSameRunLight`: 7 then 6). | Observation, not a leak. The minimise-cycle test takes its baseline after one cycle and requires that cycles add no hosts. |
| N23-28 | A planned workout opened from a reminder sits on the Home stack, but the shared screen's own section control still reads "Back to calendar" (screenshot `ios-reminder-workout-light`). The native Back returns to Home correctly. | **Resolved in 6E.** A calendar detail opened as its own page (from Home, Plan, Strength or a reminder) relies on the native Back and no longer shows "Back to calendar"; a workout chosen inside the Calendar tab keeps it. iOS only (`calendarDetailNeedsInPageBack`); Android unchanged. Unit test and the reminder UI test. |
| N23-29 | Canonical Android screenshots are not time-invariant: the status-bar clock, capture-time text ("07:42"), relative dates and emulator navigation-bar state change between captures, so a re-capture differs from the last one even with no Android change (f435a053 against 8b57cd4f). | **Partly addressed in 6E.** Each of the 28 images that differed outside the status bar (8b57cd4f against f435a053) was inspected: capture-time text (8), the emulator's three-button navigation bar spacing or keyboard-dismiss animation (13), landscape status bar (2), a running timer second (1), a keyboard text underline (1), one pixel (1) and a 5-pixel scroll offset with the top-bar divider on two live-run captures (2). None is an Android presentation change. Freezing the status-bar clock with SystemUI demo mode was tried in 6E and reverted: on API 28 the permission-rationale capture waits for legible status-bar icons, which demo mode changes (ready-PR run 48137462693). Residual: the status-bar clock (409 images), app-rendered capture times, navigation-bar state, the timer and the live-run scroll offset (future work). |

## Part 6E status

| ID | 6E outcome |
| --- | --- |
| N23-18 | **Retained.** iPad stays build-checked only. The hosted runners offer no workflow input for an iPad destination, and CI was not changed. |
| N23-19 | **Retained.** A memory comparison with the 0.22 host was not practical: the 0.22 host has no diagnostics, and measuring it would need instrumentation in a released build plus a CI change. The 6D measurements (52 → 74 MB) remain the reference. |
| N23-28 | **Resolved in 6E** (see above). |
| N23-29 | **Partly addressed in 6E** (see above). |
| Older iOS | **Not checked at runtime.** The runners provide only iOS 26.x simulators; no large SDK was downloaded. The fallback is guarded by `#available` and build-checked at the iOS 16.0 deployment target. |

New in 6E:

| ID | Finding | Status |
| --- | --- | --- |
| N23-30 | The `apple-shared` job is unreliable on hosted `macos-26-intel` runners. Runner speed varies by up to about 2×. On slow runners, XCTest waits 60 s for idle or animations after each interaction, tests pass the 5-minute allowance, the simulator fails to launch or terminate the app, and the job reaches its 110-minute limit. On `20b740a9`, no single attempt of run 48146644415 passed. All 24 UI tests passed at least once across attempts 1 and 3, and no failure was a functional assertion ([PART_6E_RELEASE.md](PART_6E_RELEASE.md#owner-approved-exception-apple-shared-job)). | **Future technical debt.** The owner approved a release-specific exception for 0.23 only; the CI acceptance standard is unchanged. After the merge, `apple-shared` passed fully in main run 48244776209 on a fast runner, which supports the infrastructure diagnosis. Options to investigate, with approval: an Apple Silicon runner, splitting the UI suite, fewer idle waits, per-test duration trends. |
