# 0.23 Part 6D: platform integration verification

The evidence for [PART_6D_IMPLEMENTATION.md](PART_6D_IMPLEMENTATION.md). All results come from real
CI runs of the existing workflows on `feature/0.23-native-ios` (draft PR #64). The toolchain is
unchanged from 6B and 6C:
- Xcode 26.6 (17F113), pinned;
- an iOS 26 iPhone 17 Pro simulator;
- Kotlin 2.1.21 and Compose 1.8.2;
- iOS 16.0 deployment target.

**Simulator evidence only.** Nothing here is a physical-device result. Reminder taps in UI tests
are *simulated activations* through the same router the notification delegate feeds
(`RDD_UI_TEST_REMINDER`), not operating-system delivery from Notification Centre or the Lock
Screen.

## CI runs

| Run | Head | Result | What it showed |
| --- | --- | --- | --- |
| 48041843313 | 9c861e1e | Apple failed (2) | All new iOS unit tests and the Swift accessory build passed; 22 of 24 UI tests passed. `testRecordingMinimisesAndReturnsToTheSameRunLight`: the host count read straight after closing Settings still included the sheet's host (7, then 6 after the cycles: N23-27, not a leak). `testReminderOpensThePlannedWorkoutOnHome`: the test saved a three-runs goal with no available days, which the domain correctly rejects. |
| **48054004649** | **8947f1ed** | **Passed** | All 24 UI tests (5 workout persistence and favourite, 18 `NativeShellTests`, the lifecycle test), all iOS unit tests, `android-shared`. 49 review screenshots exported. |
| 48073268261 | 98b5ab74 | **Passed** | PR ready: full Android matrix (API 28, 35 and 36), formatting, guidance completeness, canonical screenshots (pushed f435a053). N23-26 did not recur on API 28. |
| 48073757177 | 98b5ab74 | **Passed** | Dispatch with `optimised_android` (API 35): the focused Android classes against the R8-optimised build. |
| 48073268214 (attempt 1) | 98b5ab74 | Infrastructure | `apple-device` (unsigned iPhone build) passed. `apple-shared`: the simulator's first-boot data migration failed after 10 minutes ("Data Migration Failed"), so the launch check and the UI-test build timed out. |
| 48073268214 (attempt 2) | 98b5ab74 | Infrastructure | Launch check passed; 22 UI tests passed, none failed; the job reached its 110-minute limit on a slow runner (shared compile 36 minutes instead of about 26) before the last two tests, which passed in 48054004649. |
| **48112388981** + 48112388930 | **1861c8b5** (final head) | **Passed** | Final-head full suite: iOS unit tests, all 24 UI tests (none failed; UI step 62 minutes), unsigned iPhone build; Android API 28/35/36, formatting, guidance and canonical screenshots (no new canonical commit). |

## Unit tests (new in 6D, `sharedUi` `iosTest`)

| Test | What it proves |
| --- | --- |
| `IosReminderRoutingTest.newRemindersCarryTheirWorkoutExplicitlyAndLegacyOnesResolveFromTheIdentifier` | New requests carry `rddWorkoutId` and `rddReminderVersion`; a 0.22 request (identifier only) resolves to the same workout. |
| `…onlyTheAppsOwnRemindersWithAWorkoutAreRouted` | Gym rest alerts, foreign and malformed identifiers are never routed. |
| `…onlyWorkoutRemindersUseTheSystemBannerWhileTheAppIsOpen` | Foreground presentation: banner, list and sound for workout reminders; nothing for others. |
| `…eachTapIsConsumedOnceAndALaterTapReplacesOneNotYetShown` | A tap is consumed once; a superseded tap can never be consumed. |
| `…aColdStartTapWaitsForTheSessionAndThePlanThenOpensTheWorkoutOnHome` | Cold start: nothing happens until the runtime is Ready and the plan has loaded; then Home is selected and the workout pushed once. |
| `…warmTapsInSuccessionEachOpenTheirOwnWorkoutOnceAboveWhatHomeShows` | Warm taps push above the existing Home stack (nothing popped); the same workout is never pushed twice. |
| `…aWorkoutNoLongerInThePlanOpensHomeWithAnExplanationAndNoOtherWorkout` | Unavailable workout: Home plus one notice. |
| `…settingsAndAFullScreenRecordingAreNeverCoveredOrClosedByATap` | The tap waits while Settings is open or a recording is full screen, and routes once Settings closes or the run is minimised. The recording is never closed. |
| `…aTapDuringARestoreWaitsForTheReplacementSession` | A restore leaves the tap queued for the new session. |
| `RecordingFinalisationTest.theScreenGoingAwayDuringAnAcceptedFinishNeitherCancelsNorRepeatsTheSave` | Screen disposal and repeated requests: one save, one activity. |
| `…closingTheSessionBeforeTheCommitStillCompletesItOnceAndCloseWaitsForIt` | Cancellation before commit: the session scope's cancel-and-join waits; the run is saved once. |
| `…cancellationAfterTheCommitButBeforeTheResultStillReportsTheSavedRun` | Cancellation after commit still reports `Saved`; a retry returns the same ID. |
| `…aFailedSaveKeepsTheEvidenceAndARetrySavesItOnce` | Failure keeps the staged run and finish snapshot; retry saves once. |
| `…aDiagnosticsFailureAfterTheDurableCommitIsNeverReportedAsAFailedSave` | A post-commit diagnostics failure is ignored; the state is `Saved`. |
| `…aProcessEndingBeforeTheCommitLeavesTheRunRecoverable` | Without a commit, the staged run is recoverable as interrupted. |
| `…theWorkoutContextTravelsWithTheCommittedRunAndItsIdIsRecoverable` | The planned-workout execution context is linked to the saved activity; the committed ID is recoverable from the staged identity. |
| `…aDifferentRecordingIsAcceptedOnceThePreviousSaveIsAcknowledged` | Success then recreation: a new recording is accepted only after acknowledgement. |
| All `RecordingFinalisationTest` cases | Run against real in-memory SQLite through the production repositories; `PRAGMA integrity_check` and `foreign_key_check` pass after each. No sleeps: a held dispatcher queue orders the steps. |
| `HeartRateLinkTest` (5 tests) | A drop reconnects to the same sensor without scanning; Bluetooth off then on reconnects once and never while off; release ends the connection and nothing reconnects; choosing another sensor releases the first; with no chosen sensor nothing is requested. |
| `RecordingAccessoryContentTest` (3 tests) | "0:12:34 · 2.4 km" (and miles); no distance before one is recorded; paused and saving titles; the accessibility value. |

**Architectural protection versus demonstrated coverage.** The tests above demonstrate the
in-process cases. Process termination by iOS during a save, storage-full and I/O errors on a device,
and Bluetooth behaviour on a locked screen are protected by design (non-cancellable session-owned
commit, idempotent finish, interrupted-recording recovery) but **not demonstrated**.

## UI tests (new or extended in 6D)

`NativeShellTests` (18 tests). New or extended:

| Test | What it proves |
| --- | --- |
| `testColdStartReminderForAMissingWorkoutOpensHomeWithANotice` | Cold-start simulated activation for a missing workout: the native "Workout unavailable" alert, once (`notices=1`); Home selected; no workout opened; one session. |
| `testReminderOpensThePlannedWorkoutOnHome` | Simulated activation for the first planned workout: "Planned workout" opens on Home, nothing starts recording; Back returns to Home and switching tabs does not reopen it (consumed once); one session. |
| `testRecordingMinimisesAndReturnsToTheSameRun{Light,Dark}` (extended) | iOS 26: `returnControl=native`; the accessory's value starts "Recording, 0:0…"; it is hittable on all five tabs and after Settings; five minimise/return cycles add no hosts; paused state "Recording paused…"; Finish & save; afterwards `returnControl=none`, `finalisation=idle`, `hrSources=0`, one session. |
| `testRecordingReturnBannerFallback` (new) | The same flow with the 6B banner forced (`RDD_UI_TEST_RETURN_CONTROL=banner`), standing in for iOS 16–25. |

## Lifecycle (simulator)

`testLifecycleCheckpoints`, run 48054004649:

| Checkpoint | Hosts | Footprint | Other |
| --- | --- | --- | --- |
| created | 1 | 52 MB | sessions=1 |
| all tabs visited | 5 | 68 MB | |
| after 10 push/pop | 5 | 73 MB | |
| after 20 tab switches | 5 | 69 MB | |
| after 5 Settings | 5 | 74 MB | |
| after 3 recording open/close | 5 | 74 MB | finalisation=idle, hrSources=0 |
| end | 5 | 74 MB | alerts=0, datePickers=0, notices=0, closed=0 |

6C ended at 74 MB and 6B at 73 MB. Minimise cycles: 6 hosts (5 roots plus the recording) at
80–81 MB with native or banner return; after saving, 6 hosts (the saved run's page) at 87–88 MB,
`finalisation=idle`, `hrSources=0`. N23-19 (no comparison with the 0.22 host) stands. **No
physical-device measurement** was taken.

## Screenshots

From `ios-review-screenshots` (run 48054004649), iPhone 17 Pro simulator, iOS 26:

| Screen | Light | Dark |
| --- | --- | --- |
| Active recording | `ios-shell-recording-light` | `ios-shell-recording-dark` |
| Minimised, native accessory | `ios-shell-recording-minimised-light` | `ios-shell-recording-minimised-dark` |
| Paused, minimised | `ios-shell-recording-paused-minimised-light` | `ios-shell-recording-paused-minimised-dark` |
| Saved (completion) | `ios-shell-recording-saved-light` | `ios-shell-recording-saved-dark` |
| Banner fallback (recording, minimised, paused, saved) | `ios-shell-recording-*-banner-light` | — |
| Reminder-opened workout | `ios-reminder-workout-light` | not captured |
| Unavailable fallback | `ios-reminder-unavailable-light` | not captured |
| Foreground notification | not capturable: XCUITest cannot post a real notification into the app without operating-system delivery | — |

The return screen is the active-recording capture after return (the same run, Pause visible).
Reviewed: the accessory uses the system material and Dynamic Type labels in both appearances, shows
elapsed time and the paused state, and no distance because the simulator recorded none; the banner
fallback is the 6B #D70015 banner.

## Other checks

- **HealthKit:** no HealthKit code changed in 6D. In run 48054004649 the UI test
  `testAppleHealthRequiresAnExplicitReadChoice`, the Apple tests `HealthKitDateInteropTest` and
  `HealthKitRunningImportTest`, and `SharedAppleHealthGatewayTest` on the Android emulator passed.
- **Accessibility:** the accessory is one button with label, hint and value; verified by label and
  value in the UI tests. VoiceOver, Dynamic Type at accessibility sizes, Reduce Motion and Reduce
  Transparency were not exercised (the broad audit is 0.24).
- **N23-25:** `scripts/test-ios-ui-scope.py` passed in the schema step of every 6D run.
- **N23-26:** did not recur (API 28 passed in 48073268261). No timeout or Android code changed.
- **Canonical screenshots:** f435a053 re-captured all 524 images. No Android-compiled file changed since the 6C capture, and the pixel comparison with it shows only capture-environment differences: 409 differ only in the status-bar clock, 85 by at most 2 of 255 per channel (antialiasing), and 30 in capture time or date text, emulator navigation-bar state, or a 5-pixel scroll offset under the top bar on two live-run captures (N23-29).
- **APK size:** the unsigned release APK built from this head is **22,865,321 bytes**, equal to the reference. Measured from a local `:app:assembleRelease` in the session container, because the CI artifact's storage host is not reachable from it. The CI release artifact zip is 19,166,689 bytes (6C: 19,166,688).
