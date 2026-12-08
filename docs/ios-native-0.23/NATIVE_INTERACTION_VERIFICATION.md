# 0.23 Part 6C: native interaction verification

The evidence for [PART_6C_IMPLEMENTATION.md](PART_6C_IMPLEMENTATION.md). All results come from
real CI runs of the existing workflows on `feature/0.23-native-ios` (draft PR #64). The toolchain
is unchanged from 6B ([NATIVE_SHELL_VERIFICATION.md](NATIVE_SHELL_VERIFICATION.md)):
- Xcode 26.6 (17F113), pinned;
- an iOS 26 iPhone simulator;
- Kotlin 2.1.21 and Compose 1.8.2;
- iOS 16.0 deployment target.

## CI runs

| Run | Head | Result | What it showed |
| --- | --- | --- | --- |
| 47938855767 (attempt 1) | 35a20333 | Infrastructure | The Apple runner was lost. |
| 47938855767 (attempt 2) | 35a20333 | Apple failed | The first keyboard design (an in-Compose Done bar above the keyboard) made `testLiveCoachAdvancesATimedRecoveryWithoutGPSDistance` fail: the page stopped scrolling with the keyboard up, so "Save step" was unreachable. Three new tests used a wrong button name, and one read a Compose field's text from `value` rather than `label`. |
| 47961297126 | 6a8cf1ec | Apple failed (3) | The native Done bar item restored the 6B layout: the strength test and the route keyboard test passed. The three builder tests failed: a Compose dialog covers the navigation bar, so the bar item was present but not hittable. |
| 47972452521 | 6fcc3a98 | Passed, but **no UI suite** | The draft-PR scope check skipped the suite: a broken pipe under `pipefail` with 587 changed files. Fixed in 24d93a68. |
| 47977957084 | 24d93a68 | Apple failed (3) | Dialogs now draw their own Done and the tests tap it, but it did not hide the keyboard: it had captured the route's focus manager, not the dialog's. |
| 47987342461 | eae7f916 | Apple failed (3) | Done hides the keyboard and keeps the value. The tests then saved a minimum-only repetition target, which the domain correctly rejects (both bounds are required). The tests now type a maximum too. |
| **47997734589** | **0830e9ba** | **Passed** | All 21 UI tests: 4 workout, 1 favourite relaunch, 15 `NativeShellTests` and the lifecycle test. 34 review screenshots exported. |
| 48009465508 | 0830e9ba | **Passed** | PR ready: `apple-shared` (the full UI suite again) and `apple-device` (unsigned iPhone build). |
| 48009465653 (attempt 1) | 0830e9ba | API 28 failed | See "Android regression" below. |
| **48009465653 (attempt 2)** | 0830e9ba | **Passed** | Full Android matrix: API 28, 35 and 36, formatting, guidance completeness and canonical screenshots. |
| **48009623860** | 0830e9ba | **Passed** | Dispatch with `optimised_android` (API 35): the focused Android classes against the R8-optimised build. |

The canonical job then pushed 8b57cd4f (re-capture). PR #64 was marked ready once for the matrix
and returned to draft afterwards.

## Unit tests

| Test | What it proves |
| --- | --- |
| `HostDateTextTest.isoTextIsZeroPaddedAndRoundTrips` | ISO text is zero-padded and survives a round trip. |
| `HostDateTextTest.onlyOneExactValidDateIsAccepted` | Only a real `YYYY-MM-DD` day is accepted (surrounding spaces are trimmed). Unpadded, DD/MM/YYYY, 30 Feb, 29 Feb 2025, month 13 and date-time text are rejected. |
| `IosHostPresentationTest.dateOnlyValuesRoundTripInEveryTimeZone` | Seven days go through the picker's `NSDate` and back unchanged in six zones: UTC, Europe/London, America/Los_Angeles, Pacific/Kiritimati (+14), Pacific/Pago_Pago (−11) and Australia/Lord_Howe (30-minute DST). The days include the European and North American DST change days, 29 Feb 2024 and the last day of the year. |
| `…invalidTextHasNoDate` | Blank, "Not set", 30 Feb and DD/MM/YYYY text have no date and no label. |
| `…todayIsTheDevicesOwnCalendarDay` | One instant is the 29th in London and Kiritimati and the 28th in Los Angeles and Pago Pago: "today" follows the device's zone. |
| `…labelsFollowTheLocaleButNeverShiftTheDay` | In UTC−11, en_GB reads "7 Dec 2026" and en_US "Dec 7, 2026": the locale changes the label, never the day. |
| `…onceRunsOnlyTheFirstCallback` | A confirmation callback fires at most once. |
| `…aConfirmationWithoutAVisibleHostIsCancelledExactlyOnce` | With no presenter, the request is cancelled exactly once and nothing is destroyed. |

## UI tests (new in 6C)

`NativeShellTests` (15 tests in total). New or extended in 6C:

| Test | What it proves |
| --- | --- |
| `testRaceDateUsesTheNativePickerAndCancelKeepsTheValue` | The race date opens a native `UIDatePicker` sheet with hittable Cancel and Done. Cancel after changing the day keeps the old value; Done sets exactly the chosen day; Clear date removes it; one session. |
| `testResultDateUsesTheNativePickerOnAPushedScreen` | The same on a pushed screen; Back still pops normally after the sheet. |
| `testKeyboardDoneKeepsTheStepAndSaveStepReachable` | Route-level native Done ("Hide keyboard" bar item): hides the number pad, keeps the typed value, disappears afterwards, never saves; "Save step" stays reachable. |
| `testKeyboardDoneAndNativeConfirmationInTheWorkoutBuilder` | Dialog Done in the exercise editor hides the keyboard, keeps the value and submits nothing. "New workout" shows a native alert: Cancel keeps the draft; the destructive action clears it once. |
| `testCalendarReselectScrollsTheWeekToTop` | N23-17: in the Calendar week view, reselecting the tab scrolls back to "Week at a glance". |
| `testInteractionTourLight`, `testInteractionTourDark` | The screenshot tour below, with assertions at every step. |
| `testSettingsSheetKeepsItsOwnStackAndCloses` (extended) | N23-23: no duplicate "Settings" heading under the native title. |

Every 6B assertion is kept. Two test changes, neither a weakening:
- `hasValue` now accepts the text as `label` or `value`, because Compose exposes a field's text as
  its accessibility label;
- the builder tests type both repetition bounds, as the domain requires.

`RunningWorkoutPersistenceTests.testLiveCoachAdvancesATimedRecoveryWithoutGPSDistance` is unchanged
and passes. It is the regression check for keyboard layout (N23-21).

## Lifecycle and memory (N23-14, N23-19)

`testLifecycleCheckpoints`, run 47997734589:

| Checkpoint | Sessions | Hosts | Compositions | Footprint | Alerts | Date pickers |
| --- | --- | --- | --- | --- | --- | --- |
| created | 1 | 1 | 1 | 52 MB | 0 | 0 |
| all tabs visited | 1 | 5 | 5 | 68 MB | 0 | 0 |
| 20 tab switches | 1 | 5 | 5 | 69 MB | 0 | 0 |
| 10 push/pop | 1 | 5 | 5 | 72 MB | 0 | 0 |
| 5 Settings cycles | 1 | 5 | 5 | 74 MB | 0 | 0 |
| 3 recording open/close | 1 | 5 | 5 | 74 MB | 0 | 0 |
| end | 1 | 5 | 5 | 74 MB | 0 | 0 |

The 6B figures were 52 → 73 MB. The new `alerts=` and `datePickers=` diagnostics return to 0, so no
alert or picker controller is left behind. N23-19 (no comparison with the 0.22 host) and N23-18
(iPad at build level only) still stand.

## Screenshots

Exported by `testInteractionTour{Light,Dark}` and the 6B tours:
- in the job log of `apple-shared` job 147245110065 (run 47997734589), as
  `IOS_SHELL_SCREENSHOT {"name", "base64"}` lines;
- in the `ios-review-screenshots` artifact (ID 16145410082, 9.8 MB) of the same run.

The 6C set, light and dark:

| Name | Shows | Checked |
| --- | --- | --- |
| `ios-shell-date-race-*` | Plan › goal form, race date sheet | Native inline calendar, Cancel (✕) and Done (✓), today selected. |
| `ios-shell-date-result-*` | Progress › Running PBs › Record a result, pushed | Native sheet over a pushed screen. The green band is the green date field behind showing through the sheet. |
| `ios-shell-alert-*` | Workout builder, "Start a new workout draft?" | `UIAlertController`: "Keep editing", destructive red "New draft". |
| `ios-shell-keyboard-done-*` | Exercise editor with the number pad | The dialog's Done at the top end; the field keeps "8"; the layout is unchanged. |
| `ios-shell-strength-logging-*` | Gym workout logging (iOS's equivalent of Android's historical form) | Set row, Swap exercise and Add exercise intact. |
| `ios-shell-workout-builder-*` | Exercise editor before typing | Unchanged layout. |
| `ios-shell-settings-*` | Settings root | Native title only; no duplicate heading (N23-23). |
| `ios-shell-settings-subpage-*` | Settings › Body measurements | Pushed with native Back. |

## Android regression (§13)

- **Matrix.** API 28 attempt 1 failed one test:
  `CoachOnboardingTest.officialResultIsStoredSeparatelyFromActivitiesAndProgressSurvivesRecreation`
  timed out after 15 s waiting for Android's date dialog ("Choose date"), at test 38 of 918.
  - 6C changed nothing in `app/src/main`, where that dialog lives (`FriendlyUi.kt`).
  - The log shows no ANR, and the same suite passed on API 35 and API 36.
  - The test already records this as a slow-emulator wait on API 28.
  - Re-running only the failed job, once, passed, so it is classed as the known API 28 timing
    flake, not a regression.
- **Optimised API 35 gate.** Passed (48009623860).
- **Canonical screenshots.** The re-capture 8b57cd4f changed the bytes of all 524 PNGs and the two
  source files. A pixel comparison against `main` found **524 identical, 0 different, 0 new**. The
  byte changes are PNG encoding only.
- **APK size.** Unsigned release APK: **22,865,321 bytes**, identical to the reference. The debug
  APK grew by 65,536 bytes (62,579,468 → 62,645,004), from the shared host hooks; debug builds are
  not shipped.

## Not verified

- **Full VoiceOver acceptance.** Labels and roles are asserted through XCUI accessibility. The broad
  audit is 0.24.
- **iPad** (N23-18).
- **Physical devices.** `apple-device` builds the unsigned iPhone app only.
