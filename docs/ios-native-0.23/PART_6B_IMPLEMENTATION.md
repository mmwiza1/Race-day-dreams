# 0.23 Part 6B: native iOS application shell

**Status:** implemented on `feature/0.23-native-ios` (draft PR #64), for owner review. The starting
checkpoint was the approved 6A head `c7df2219`. Results of the CI and UI-test verification are in
[NATIVE_SHELL_VERIFICATION.md](NATIVE_SHELL_VERIFICATION.md).

Owner decisions applied: Option C (a UIKit shell coordinated from Kotlin) with targeted native
controls; the first tab stays **Home**; full-screen, minimisable recording; Settings as a page sheet
with Done and its own stack; green Progress and amber Settings accents where contrast allows; Xcode
26.x pinned; reselect pops to root or scrolls to top; the tab bar is never auto-hidden.

## Architecture

```
SwiftUI @main (unchanged entry, now .ignoresSafeArea())
└─ RaceDayRoot → raceDayViewController(databasePath, bundleIdentifier)   [AppleAppHost.kt]
   ├─ IosAppRuntime      process-scoped owner of the one AppleCoachSession
   ├─ IosNavigationCoordinator  pure Kotlin route logic (open, back, replace, reselect, restore reset)
   └─ IosShell (IosShellPort)   the UIKit side, created once
      └─ IosShellRootController (window root)
         ├─ UITabBarController
         │  └─ 5 × UINavigationController (Home, Plan, Calendar, Progress, Strength)
         │     └─ IosRouteHost (one per screen) → ComposeUIViewController → IosRouteScreen(route)
         ├─ "Recording in progress · Return" banner (while a recording is minimised)
         └─ minimised recording navigation controller (child, off screen)
      Settings: UINavigationController presented as a page sheet (own stack, Done)
      Recording: UINavigationController presented full screen (Minimise / Close)
```

| File | Role |
| --- | --- |
| `iosMain/.../application/IosRoute.kt` | `IosTab` (title, SF Symbol and fallback, root, bar accent) and the sealed `IosRoute` with all 34 former `ApplePage` destinations, their arguments, titles, accent discipline and presentation (tab root, push, Settings sheet, full screen). |
| `IosNavigationCoordinator.kt` | The only navigation logic. Works against `IosShellPort`/`IosStackPort`, so it is tested without UIKit. Entries carry ids; a stale or duplicate Back is ignored. |
| `IosAppRuntime.kt` | Opening → Ready(session, generation) / Failed(message) / Restoring. `start()` is idempotent, `retry()` only after a failure, `restore()` closes and reopens as 0.22 did, then the coordinator resets every stack. |
| `IosScreens.kt` | `IosRouteScreen`: a port of every `ApplePage` branch of the old `AppleAppContent`, calling the same `Apple*`/`Shared*` composables with the same callbacks, mapped to routes. Also the iOS Home, quick-route mapping and HealthKit controls (moved unchanged). |
| `IosShell.kt` | The UIKit shell: tab and navigation controllers, bar items, Settings sheet, recording presentation and minimise, the return banner, per-screen Compose hosting, accents, UI-test diagnostics. |
| `AppleAppHost.kt` | Swift's entry point (same name). Builds the runtime (once per process), shell and coordinator and wires restore. `ApplePage`/`AppleAppContent` are removed. |
| `commonMain/.../coach/HostNavigation.kt` | `LocalHostProvidesNavigation` (default false) and `LocalHostScrollToTopRequests` (default null). Android never provides them. |

No navigation graph exists in Swift; Swift still only creates the window root. No screen was
rewritten. There is no second implementation of any business logic: every screen calls the same
session services as before.

## Session ownership (N23-09)

- The session belongs to `IosAppRuntime`, held in a process-level variable, not to any composition
  or controller. Tab switches, pushes, sheets, controller release and recomposition never open or
  close it. UI-test diagnostics report `sessions=` (opened) and `closed=`; every UI test asserts
  `sessions=1`.
- Screens see the session only through `runtime.state`. While Opening or Restoring they show a
  placeholder; on Failed they show the message and **Try again** (`retry()`).
- Each hosted screen records the session generation it was created for. If the generation changes
  (after a restore), it renders nothing from the old session; the coordinator then replaces every
  stack with fresh roots on the new session, and dismisses Settings and any recording screen.
- Restore: the reviewed backup is restored into the open session under `serialiseDraftWrite`, the
  reviewed file is always closed, the old session is closed, a new one is opened, and only then are
  stacks reset. A failed restore leaves the session Ready and shows the error in Settings.
- Schema and backup formats are unchanged. **H22-06 stays "not reproduced"**: its ownership
  precondition is removed, but no physical observation exists.

## Tabs, stacks and Back

- Tabs: Home `house`, Plan `list.bullet.rectangle`, Calendar `calendar`, Progress
  `chart.line.uptrend.xyaxis`, Strength `dumbbell` (SF Symbols 4), each with a fallback symbol if
  the system cannot resolve it (Strength: `bolt`). All are available on iOS 16. Labels and accessibility labels are the tab
  titles. Android icons are untouched.
- The tab bar controller and its five navigation controllers are created once. Each tab's root
  screen is created the first time the tab is selected (Home at launch).
- Push, native Back and edge swipe-back are UIKit's. Compose's own back gesture is disabled
  (`enableBackGesture = false`) so UIKit's interactive pop wins; no shared screen uses a Compose
  `BackHandler`. A cancelled swipe leaves the stack unchanged because the coordinator always reads
  the stack back from `UINavigationController.viewControllers`.
- Reselecting the selected tab pops to its root; at the root it scrolls to the top (CoachPage-based
  roots, via `LocalHostScrollToTopRequests`).
- Navigation from one tab to another tab's root selects that tab (its stack is kept). A push from a
  screen goes onto that screen's own stack. A push from the recording screen (the saved run)
  closes the recording and pushes onto the selected tab.
- The tab bar is hidden only by the full-screen recording and the Settings sheet; it is never hidden
  on scroll.

### Redundant Back and titles (N23-08)

Where a shared or Apple screen draws a Back that only returns to the previous screen, it is hidden
under `LocalHostProvidesNavigation` (iOS shell only); Android's default keeps it:

- `appBarBack` (already a parameter) is now passed `LocalHostProvidesNavigation.current` on iOS for
  Body measurements, Achievements and Gym Now; Bouldering, Training recovery and custom exercises
  already received it from the host.
- Hidden on iOS: Running trends Back, Results Back, Strength programmes loading Back, Exercise
  library "Back to Gym", strength record Back, Strength analytics "Back to Strength", programme
  builder root Back.
- Kept: in-content controls that move between sections of one screen ("Back to calendar",
  "Back to plan", "Back to Gym Now", "Saved drafts", "Back to history", "Back to exercise
  library") and the programme builder's preview/edit section buttons. These are not navigation-stack
  Backs.

Screen headings inside content are kept; the navigation bar shows a standard (not large) title, so
there is no duplicated large title.

## Settings

- The gear (`gearshape`, accessibility label "Settings") and **Record** are bar buttons on every tab
  root. Settings is hidden during the first-run choice, as before.
- Settings is a page sheet with its own navigation stack and **Done**. Its subpages (Body
  measurements, Your shoes) push inside the sheet, so **Settings › Body measurements › Back returns
  to Settings** (N23-01). Done (or Back at the Settings root) dismisses the sheet.
- `isModalInPresentation` is set so a downward Compose scroll inside the sheet cannot dismiss it
  with unsaved edits; Done is always present.
- Document pickers (backup export/restore, GPX export) are presented from the hosting screen
  controller, which is the topmost presenter in its context, including inside the sheet (N23-11).
- No settings were added.

## Recording

- **Record**, Home's record actions and planned-workout starts open the recording full screen
  (`isModalInPresentation`, so no swipe dismissal).
- The leading bar button is **Close** (`xmark`) when idle and **Minimise recording**
  (`chevron.down`) while a recording is active. It is disabled while finishing or saving
  (`AppleRecordingScreen.onBusyChanged`), so finishing cannot be interrupted by navigation.
- Minimise dismisses the full-screen presentation but keeps the same navigation controller as a
  child of the root controller, so its composition (and the finish command scope) stays alive and
  there is exactly one recorder (the session's). A red **Recording in progress · Return** banner
  (accessibility label "Return to recording") appears above the tab bar (above the home indicator on
  iPad); content gets matching extra bottom safe area. Tapping it presents the same controller
  again. Opening Record while minimised also returns to it.
- This banner is the interim affordance; the iOS 26 tab accessory is deferred to 6D with the
  finish-ownership and heart-rate decisions. No GPS, background-mode or permission changes.

## Liquid Glass, appearance and compatibility

- Bars are plain `UITabBarController`/`UINavigationController` bars with system appearance: on iOS
  26 they take Liquid Glass from the system. No custom glass, no blur, no compatibility opt-out, no
  minimum-iOS change (16.0; UI tests 16.4).
- Accents: the tab bar tint follows the selected discipline only for Progress (green); the Settings
  sheet bar tint is amber; screen-level discipline accents follow the old mapping. Colours are
  dynamic light/dark pairs from `AccentColour.roles` (green `#356534`/`#A4D49B`, amber
  `#755600`/`#F5C768`), which meet 4.5:1 against the system backgrounds. Glass surfaces are never
  filled with colour.
- Content uses `safeDrawingPadding`: it does not scroll under the bars. This is a known limitation
  (no scroll-edge effect behind glass, N23-15); content stays fully legible.
- iPad: the target family stays 1,2. The shell uses the standard iPad tab bar (top on iPadOS 18+);
  the banner positions itself above the home indicator there. Only a build-level check is made in
  CI; no iPad simulator run.

## Memory and lifecycle

Compose Multiplatform 1.8.2 creates a controller's composition when it enters the window hierarchy
and disposes it when it leaves (checked every 0.5 s), keeping only `rememberSaveable` state. In the
shell:

- screens covered by a push, and other tabs' stacks, remain in the hierarchy and keep their state
  (including scroll position);
- popped screens and dismissed sheets leave it and are disposed;
- the minimised recording is a child of the root controller, so it stays alive.

Measurement: UI-test launches (`RDD_UI_TEST_DATABASE` set) show a hidden diagnostics label
(`rdd-shell-diagnostics`): sessions opened/closed, live `IosRouteHost` objects (created minus those
freed, counted by a Kotlin `Cleaner`; the label refreshes every 3 s and requests, without forcing
on the main thread, a collection every fourth refresh), hosts on stacks, active compositions,
`phys_footprint` in MB, and the minimised flag. `NativeShellTests.testLifecycleCheckpoints` records
it after creation, after visiting every tab, after 20 tab switches, after 10 push/pop cycles,
after 5 Settings open/close cycles and after 3 recording open/close cycles, and fails if released
screens do not come back down. A baseline against the 0.22 single-controller host was not feasible
in the same run (the old host cannot be built alongside); the comparison is the in-run delta.
Restore is covered by `IosAppRuntimeTest` and `IosNavigationCoordinatorTest`, not by a UI restore
(the document picker cannot be driven reliably).

## Xcode pin

The runner image (`macos-26` 20260824.0517) installs Xcode 26.0.1–26.6; 26.6 (17F113) is the
default and the version every previous Apple run used. `apple-shared` and `apple-device` set
`DEVELOPER_DIR=/Applications/Xcode_26.6.app/Contents/Developer` and fail immediately if
`xcodebuild -version` does not report build 17F113. No job, Kotlin, Compose or library upgrade.

## Tests

- `sharedUi/src/iosTest/.../IosNavigationCoordinatorTest.kt` (14) and `IosAppRuntimeTest.kt` (5):
  route coverage and arguments, Settings Back to Settings, single sheet, independent stacks, tab
  links, reselect pop/scroll, stale and duplicate Back, replace, recording minimise/identity, saved
  run, restore reset; one session, failed start and retry, restore order, failed restore, restore
  without a session.
- `iosApp/UITests/NativeShellTests.swift` (9): native tabs and stacks, swipe-back and cancelled
  swipe-back, scroll preservation and scroll-to-top, Settings sheet stack and Done, recording
  minimise and return (light and dark), screenshot tours (light and dark), lifecycle checkpoints.
  Run as a third XCTest invocation with its own result bundle.
- `RunningWorkoutPersistenceTests.swift`: tabs are selected through `app.tabBars.buttons[...]` and
  Record/Settings through `app.navigationBars.buttons[...]`; every assertion is kept.

## Defects found and fixed in CI

- **Launch stall in UI-test launches.** Kotlin/Native does not see protocols that UIKit adopts in
  Objective-C categories, so casting the diagnostics `UIView` to
  `UIAccessibilityIdentificationProtocol` threw `ClassCastException` on every launch with the
  diagnostics label. A main-thread `sample` taken in CI showed the time in
  `ThrowTypeCastException`. The identifier is now set by key-value coding. Normal launches never
  created the label.
- **Keyboard handled twice.** `ComposeUIViewController` defaults to `OnFocusBehavior.FocusableAboveKeyboard`,
  which slides the whole view up while the hosted content already pads by the keyboard inset
  (`safeDrawingPadding`). Under a native navigation bar, the end of a long form ("Save step" in the
  workout builder) stayed behind the number pad. Each host now sets `OnFocusBehavior.DoNothing`; the
  insets alone keep focused fields clear.
- **Test-only corrections.** Body measurements sits inside the collapsed "Health and connected data"
  group (as on Android). Compose keeps off-screen rows of a scrolling column in the accessibility
  tree, so scroll assertions check the frame lies between the bars. The cancelled swipe-back is
  released slowly with a hold, because a release at the default drag speed is a flick that UIKit
  completes. No assertion was removed or loosened.

## Out of scope (unchanged)

Native date pickers and broad alerts (6C), foreground banners, reminder routing, session-owned
finish and heart-rate ownership, the final recording accessory (6D), coaching, recording and health
architecture, schemas, the catalogue, analytics, broad accessibility work and signing.
