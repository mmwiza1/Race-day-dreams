# 0.23 Part 6C: native iOS interactions and presentation

**Status:** implemented on `feature/0.23-native-ios` (draft PR #64), for owner review. Starting
checkpoint: the approved 6B head `48804743`. The verification evidence is in
[NATIVE_INTERACTION_VERIFICATION.md](NATIVE_INTERACTION_VERIFICATION.md).

The principle: use native controls where they clearly make iOS easier to use, and keep the shared
screens, the 6B shell and Android exactly as they were.

## How it is built

All three interactions are **host hooks**. A shared screen asks the host for a native control. If
the host provides none (Android, and any iOS screen outside a hosted route), the screen shows
exactly what it showed before.

| File | Role |
| --- | --- |
| `commonMain/.../coach/HostPresentation.kt` (new) | `LocalHostConfirmations` + `DestructiveConfirmation`, `LocalHostDateInput` + `HostFormattedDateField`, `LocalHostKeyboardEditing` + `Modifier.hostKeyboardDone()`, the dialog Done (`rememberHostDialogKeyboard`, `Modifier.hostDialogKeyboard`, `HostDialogKeyboardDone`, `HostDialogTitle`), and the ISO helpers `isoDateText()` / `isoDateOrNull()`. Every local defaults to `null`. |
| `iosMain/.../application/IosHostPresentation.kt` (new) | `IosConfirmations` (UIAlertController), `IosDateInput` and its picker sheet (UIDatePicker), `IosDateOnly` (date-only conversion), `IosOnce`, `topmostPresenter`, `AppleDateField`, `IosKeyboardEditing`. |
| `IosShell.kt` | `IosHostedRoute` provides the three hooks to every hosted screen and reports focus in the route. `IosRouteHost` owns its trailing bar items and swaps in the keyboard Done item while editing. Diagnostics add `alerts=` and `datePickers=`. |
| `HostNavigation.kt` | `HostScrollToTop(LazyListState)`, next to the existing `ScrollState` form. |

Unchanged: the single `IosAppRuntime` and session, the tab bar and five stacks, typed routes, Back
and swipe-back, scroll and draft preservation, the Settings sheet, the minimisable recording, the
interim banner, discipline colours, the Xcode 26.6 pin and the iOS 16.0 deployment target. There is
no new navigation authority. The presenters are found from the route's own host, held weakly, so
no controller or session is retained.

## Native date pickers (§3, N23-05)

**Fields.** On a hosted iOS screen, each date-only field below is a button that reads
"Label: 7 Dec 2026". The date is shown in the device locale. VoiceOver reads it as
"Label, 7 Dec 2026". Tapping the button opens a page sheet containing an inline `UIDatePicker`:

- The sheet has **Cancel**, **Done** and a grabber, with medium and large detents.
- It also has **Clear date** when the field is optional and has a value.
- The picker sits in a scroll view, so large Dynamic Type sizes never clip it.

| Field | Where | Optional | Default |
| --- | --- | --- | --- |
| Race date | Plan › goal form (`AppleRunningPlan`) | yes | none |
| Unavailable date | Settings › Training (`AppleScheduleSettings`) | no | today |
| Result date | Progress › Running PBs › Record a result (`AppleRecordedResults`) | no | today |
| Completed run date | Assessment (`AppleAssessmentScreen`) | no | one hour ago |
| Purchase date | Shoes (`IosScreens`) | yes | none |
| Start date | Record › manual treadmill entry (`SharedPlannedWorkoutScreen` through `AppleRecordingScreen`) | no | today |
| Start date | Strength › programme builder (`SharedStrengthProgrammeBuilderScreen`) | no | draft start |
| Start date | Strength › generated programme (`SharedGenerationConfiguration`) | no | read-only (disabled) on a regeneration |

The last two were typed as DD/MM/YYYY on both platforms. On iOS, `HostFormattedDateField` converts
them through the screen's own `parseInputDate`/`formatInputDate`. The screen's state and its
validation are unchanged. Android still shows its text field.

"Find activity date (e.g. 19 October, optional)" is a search box, not a date, and stays as text.

**Date-only safety.**

- The picker runs on the Gregorian calendar in **UTC**, and a stored `YYYY-MM-DD` is converted to
  noon UTC of that day. The day shown and the day returned are therefore the same in every time
  zone and across daylight-saving changes.
- Only "today" uses the device's own zone, and only to pick the default. iOS tests cover this
  (see verification).
- Labels come from `NSDateFormatter` (medium style, current locale). The picker uses the current
  locale and follows light/dark appearance.

**Semantics kept.**

- **Cancel**, swiping the sheet away and tapping outside it never call `onChange`. Only **Done**
  (the chosen day) and **Clear date** (blank) change the value.
- Each screen keeps its own validation on save, for example "A completed race result cannot be in
  the future." These rules were never enforced in the old typed fields either, so the picker sets
  no minimum or maximum. That keeps validation messages exactly where they were.
- One sheet per field at a time: a second tap while it is showing is ignored.

Android is unchanged: `LocalHostDateInput` is never provided there.

## Native destructive confirmations (§4, N23-07)

`DestructiveConfirmation(title, message, confirm, cancel, onConfirm, onCancel) { material }`
replaces each Material `AlertDialog` below. The original dialog is kept verbatim as the `material`
fallback, so Android, and an iOS screen without a host, render exactly the old dialog.

On iOS, `IosConfirmations` presents a `UIAlertController`:

- It has the same title and explanation, a **destructive** action and a **Cancel** action (system
  cancel style).
- It is presented from the topmost controller above the route, which works inside the Settings
  sheet and its pushed pages and the recording screen.
- It is shown once for as long as the screen asks for it (a `DisposableEffect` keyed on the host,
  so recomposition never presents it again).
- Exactly one of confirm or cancel runs, once (`IosOnce`).
- If the screen leaves while the alert is still up, the alert is withdrawn without running either.
- If the host is not in a window (a covered tab), the request counts as cancelled, so nothing
  happens.
- Every action, including the destructive one when the screen was busy, clears the screen's
  pending flag. While busy, the destructive action performs nothing, matching the disabled button
  in the Material dialog.

| Confirmation | Screen | Destructive action |
| --- | --- | --- |
| Discard this session? | Bouldering draft | Discard |
| Delete this session? | Bouldering session | Delete |
| Delete this preview? | Strength generation | Delete preview |
| Discard this unfinished workout? | Gym Now | Discard workout |
| Discard this unfinished workout? | Gym workout | Discard workout |
| Start a new workout draft? | Workout builder (discards unsaved exercises) | New draft |
| Remove local recording? | Run comparison | Remove copy |
| Remove entered result? | Recorded results (iOS) | Remove result |
| Discard interrupted recording? | Recording (iOS) | Discard |
| Replace app data? | Settings › restore backup (iOS) | Replace app data |
| Remove detailed recordings? | Settings › recording detail (iOS) | Remove recording detail |

**Kept as Compose dialogs, deliberately:**

- **"Delete draft" and "Stop programming"** (`ProgrammeConfirmation`): these show the save error
  inside the dialog and stay open while busy. A native alert closes on any tap, which would lose
  that.
- **"Finish this workout early?"**: it saves; it is not destructive.
- **"Save … retention?"**: saving the choice deletes nothing.
- **"Reload saved evidence?"** and all informational, choice and form dialogs.
- **Strength logging keeps its multi-action flow.** Save, Include exercise, Discard and Cancel are
  untouched, and each step stays a Compose control.

**Not applicable on iOS:**

- **Delete activity** and **reset app data** have no iOS screen.
- **Remove shoe** is a "Retired" checkbox, not a removal.
- **Historical strength logging** (`HistoricalStrengthWorkoutForm`) is Android-only; iOS logs
  strength through the gym workout and builder screens above.

## Keyboard (§5, N23-21 follow-up)

Compose Multiplatform 1.8 gives no way to attach a UIKit `inputAccessoryView` to its text fields, so
an accessory on the keyboard itself is not possible without replacing the fields. The smallest
reliable native alternative is the standard iOS editing pattern: a **system Done bar item** in the
route's own navigation bar while a text field has focus.

- **When it shows.** It is state-based: `Modifier.hostKeyboardDone()` reports focus inside a region
  (`onFocusChanged`, no timers). `IosHostedRoute` covers every route.
- **Dialogs.** Compose dialogs are drawn above the navigation bar, so the bar item is present but
  not hittable behind them (run 47961297126: three builder tests failed with "No keyboard Done
  control"). The four dialogs with fields therefore draw their own Done, labelled "Hide keyboard",
  while one of their fields has focus (`rememberHostDialogKeyboard`, `hostDialogKeyboard`):
  - the three AlertDialog forms (programme forms, custom exercise, add exercise) show it at the end
    of the title row (`HostDialogTitle`);
  - the workout builder's full-screen exercise editor overlays it at the top end.
  It is the same action: clear focus, hide the keyboard, never save. The button reads the focus
  manager where it is drawn, inside the dialog: a dialog has its own focus owner (run 47977957084
  showed that the route's focus manager cannot clear it). The layout below it is
  unchanged. On Android all four helpers are no-ops and the title is the old `Text`.
- **What Done does.** It clears focus and hides the keyboard. It never saves or submits, and typed
  values stay in their fields. The route's own trailing items (Record and Settings on tab roots,
  Done on the Settings root) are hidden while editing and come back when focus clears.
- **VoiceOver.** The item is a system `UIBarButtonSystemItemDone` labelled "Hide keyboard", which
  keeps it distinct from the Settings sheet's own Done.
- **Layout.** None: the Compose layout is exactly 6B's. The keyboard inset is still applied once, by
  the hosted route's `safeDrawingPadding`, and `OnFocusBehavior.DoNothing` (6B) is kept.
- **Why not an in-Compose bar.** The first 6C attempt drew a Done bar above the keyboard inside the
  route. On CI (run 47938855767, attempt 2) pages stopped scrolling while the keyboard was up and the
  focused field stayed pinned to the bottom edge, so "Save step" became unreachable in the existing
  `testLiveCoachAdvancesATimedRecoveryWithoutGPSDistance`. The native bar item removes that layout
  change completely.
- **Memory.** No retained controllers: `IosKeyboardEditing` holds the host weakly, the bar action
  captures a weak reference, the dialog control is plain composition state, and `DisposableEffect` withdraws a region's entry on disposal.

## Shell presentation (§6)

- **N23-23 (resolved).** The Settings sheet no longer repeats "Settings" under the native title.
  The explanatory line stays. Android's Settings is a different screen and is unchanged.
- **N23-17 (resolved for Calendar).** The Calendar root now scrolls to top on reselect in all three
  views: the list (its `LazyColumn` state is hoisted) and the week and month views (their
  `ScrollState` is hoisted). The other four roots already did this through `CoachPage`. Exceptions:
  - pushed screens: reselect pops them to root first, by design;
  - the month day sheet: it is its own modal.
- **N23-15 (unchanged, accepted).** No scroll-edge effect: content stays inside the safe area
  rather than under the glass bars, which avoids clipping and double padding. No custom glass was
  added.

## Sheets and menus (§7)

- The date sheet has Cancel and Done, and Clear date when optional.
- The Settings sheet keeps its Done. Date pickers and alerts from Settings pages are presented above
  the sheet (topmost presenter).
- `UIMenu` was not adopted: no overflow menu exists where it would be clearly better, and replacing
  Compose chips with menus would change shared screens.
- The gym substitution sheet stays a Compose dialog, as allowed.

## Accessibility (§8)

What the new controls provide:

| Control | Accessibility |
| --- | --- |
| Date field | One button with label and value. |
| Picker | Labelled with the field name. |
| Alerts | System `UIAlertController` with the destructive role. |
| Keyboard Done | System Done bar item on routes, a Done button in dialogs; both labelled "Hide keyboard". |

Focus moves into the alert and the picker sheet and returns on dismissal, as UIKit modal
presentation does. Contrast, Dynamic Type, Reduce Motion and Reduce Transparency follow the system
controls, including the keyboard Done item. The shared semantics were not removed.

This is not a full VoiceOver acceptance: the broad audit is 0.24.

## Android (§13)

- **What changed in shared code.**
  - Hooks that are never provided on Android.
  - Calendar hoists its `LazyListState` and `ScrollState`: the same states Compose created internally.
  - The builder's exercise editor wraps its unchanged scrolling column in a `Box`, so the iOS-only
    Done can overlay it.
  - The three alert forms call `HostDialogTitle`, which on Android is the old `Text(title)`.
- **Result.** No Android behaviour or appearance change. The canonical re-capture (8b57cd4f) is
  pixel-identical to main in all 524 images. The unsigned release APK is unchanged at 22,865,321
  bytes. The details are in the verification document.

## CI fix found during 6C

Draft runs decide whether the iOS UI suite is needed from the PR's changed files. With `pipefail`,
`printf … | grep -q` failed with a broken pipe once the list was long (587 files), so run
47972452521 skipped the suite. `multiplatform.yml` now matches a here-string (24d93a68). Ready PRs,
main and manual runs always ran the suite and are unaffected.

## Not in 6C

None of the following was touched:

- reminder routing, foreground banners or session-owned finish;
- heart-rate ownership, the final recording accessory, or the recording and health architecture;
- coaching policies, the schema or the catalogue;
- strength analytics;
- a broad accessibility redesign;
- dependency or toolchain upgrades, or signing.

Issue #61 stays in 0.24.
