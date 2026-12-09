# 0.23 Part 6B: native shell verification

The evidence for the native iOS shell described in
[PART_6B_IMPLEMENTATION.md](PART_6B_IMPLEMENTATION.md). All results come from real CI runs of the
existing `Shared Android and iOS checks` workflow on `feature/0.23-native-ios` (draft PR #64).
No new jobs were added.

## Toolchain

| Item | Value |
| --- | --- |
| Runner image | `macos-26` 20260824.0517 (Intel) |
| Xcode | 26.6, build 17F113, pinned through `DEVELOPER_DIR`; the job fails if the build differs |
| Simulator | iPhone, 402 × 874 pt, iOS 26 |
| Kotlin / Compose | 2.1.21 / 1.8.2 (unchanged) |
| Deployment target | iOS 16.0, device family 1,2 (unchanged) |

## CI runs

| Run | Head | Result | What it showed |
| --- | --- | --- | --- |
| 47821518155 | ec281c6f | Apple failed | UI-test launches never went idle. A main-thread `sample` showed `ThrowTypeCastException` from the diagnostics protocol cast (N23-20). |
| 47838946362 | a74aa2e9 | Apple failed | Launch fixed. Four shell-test mistakes: a collapsed Settings group, and `exists` staying true for off-screen Compose rows. |
| 47855775830 | 53a352e8 | Apple failed | All 9 shell tests passed. The workout test's "Save step" was behind the number pad: the keyboard was handled twice (N23-21). |
| 47871688594 | 211ba590 | Apple failed | The keyboard fix works: all 5 workout and Health tests passed. 8 of 9 shell tests passed; the cancelled swipe-back was released as a flick by the test. |
| 47892629860 | 6ffe174b | Apple failed (time limit only) | All 4 workout tests, the favourite test and all 9 shell tests passed. The lifecycle test took 382 s against the shell invocation's 300 s allowance, so xcodebuild reported it as failing; it now runs in its own invocation with 600 s (as the favourite test has 420 s). `apple-device` (unsigned iPhone build) passed. |
| 47904167922 | 603cf69e | **Passed** | All 4 workout tests, the favourite test and all 9 shell tests (lifecycle in its own invocation: 497 s within 600 s). Light and dark review screenshots exported and inspected. |
| 47922342332 | 293fe0e7 | **Passed (final)** | Re-run after the banner contrast fix. All 14 UI tests passed (5 `RunningWorkoutPersistenceTests` including the favourite relaunch, 9 `NativeShellTests`); `android-shared` passed. The minimised-recording screenshots show the banner at (216, 0, 21) ≈ #D70015 in light and dark. |
| 47891816461 | 6ffe174b | Passed | Dispatch with `optimised_android` (API 35): the focused Android classes against the R8-optimised build. |
| 47892630088 | 6ffe174b | Passed | Full Android matrix (PR marked ready with owner approval): API 28, 35 and 36, formatting, guidance completeness and canonical screenshots. |

## UI tests

`NativeShellTests` (9 tests, third XCTest invocation, own result bundle):

| Test | What it proves |
| --- | --- |
| `testTabsAreNativeAndKeepTheirOwnStacks` | Five native tab buttons; a pushed screen survives switching tabs; reselect pops to root; native Back; no Back on roots; one session. |
| `testSwipeBackAndACancelledSwipeBack` | A slow, released-early edge drag leaves the detail and the stack unchanged; a full swipe pops exactly one screen. |
| `testReselectScrollsTheRootToTopAndSwitchingKeepsTheScrollPosition` | Scroll position survives tab switches; reselecting a root scrolls it back to the top. |
| `testSettingsSheetKeepsItsOwnStackAndCloses` | Settings opens as a sheet over the tab bar; Body measurements › Back returns to Settings; Done closes it. |
| `testRecordingMinimisesAndReturnsToTheSameRun{Light,Dark}` | Recording is full screen; Minimise shows "Return to recording"; returning reaches the same run. |
| `testScreenshotTour{Light,Dark}` | Captures the review screenshots below. |
| `testLifecycleCheckpoints` | The memory and release checkpoints below. |

`RunningWorkoutPersistenceTests` (5, including the favourite-relaunch test, which runs in its own invocation) keep every assertion. They now
reach tabs through `app.tabBars.buttons[...]` and Settings/Record through
`app.navigationBars.buttons[...]`.

## Memory and lifecycle

From `testLifecycleCheckpoints` in run 47871688594 (run 47904167922 repeated it: 52 / 67 / 68 / 72 / 74 / 74 MB, hosts back to 5 at every checkpoint) (the label only exists in UI-test launches):

| Checkpoint | Sessions | Closed | Live hosts | On stacks | Compositions | Footprint |
| --- | --- | --- | --- | --- | --- | --- |
| Created | 1 | 0 | 1 | 1 | 1 | 52 MB |
| All five tabs visited | 1 | 0 | 5 | 5 | 5 | 68 MB |
| After 20 tab switches | 1 | 0 | 5 | 5 | 5 | 69 MB |
| After 10 push/pop cycles | 1 | 0 | 5 | 5 | 5 | 71 MB |
| After 5 Settings open/close | 1 | 0 | 5 | 5 | 5 | 73 MB |
| After 3 recording open/close | 1 | 0 | 5 | 5 | 5 | 73 MB |

- "Live hosts" counts `IosRouteHost` objects created minus those a Kotlin `Cleaner` saw freed. It
  coming back to 5 after each cycle proves that popped screens, dismissed Settings sheets and
  closed recordings were released, not just removed from view. The test waits for that and fails
  otherwise.
- The footprint grows by about 5 MB across 18 open/close cycles and then levels off (73 → 73 MB
  across the recording cycles). That is consistent with caches warming, not a per-cycle leak, but
  this is a simulator measurement and not proof that nothing leaks.
- The earlier run (47855775830) gave 51 / 68 / 68 / 74 MB at the same points.
- No baseline against the 0.22 single-controller host (N23-19).
- Restore close-and-reopen and the stack reset are covered by `IosAppRuntimeTest` and
  `IosNavigationCoordinatorTest`, not by a UI restore.

## Screenshots

22 screenshots from run 47904167922 (iPhone simulator, iOS 26, light and dark), each inspected:

| Screen | Light and dark review |
| --- | --- |
| Home, Plan, Calendar, Progress, Strength | Native Liquid Glass tab bar with SF Symbols and labels; the selected tab is tinted. Native navigation bar with the title, a Record glass button and a Settings gear on every root; no Back button on roots. Content starts below the bar and ends above the tab bar; nothing is clipped. Progress keeps green and Strength purple; both are legible in dark mode. |
| Pushed detail (Progress › Race results) | Native glass Back button and title; the shared screen's own Back is hidden; the tab bar stays visible. |
| Settings sheet | Page sheet over a dimmed app, title "Settings" and a native Done (rendered as the iOS 26 checkmark); the tab bar is hidden underneath. The shared screen also shows its own "Settings" heading (N23-23). |
| Settings › Body measurements | Pushed inside the sheet's own stack with a native Back; Back returns to Settings (UI test). |
| Recording, idle | Full screen with a Close (×) button; no tab bar. |
| Recording, active | Full screen with a Minimise (chevron) button; Pause and Finish & save stay above the home indicator. |
| Minimised recording | Plan tab with a "Recording in progress · Return" banner above the tab bar. White on `systemRed` measured 3.55:1 (light) and 3.41:1 (dark), below 4.5:1 for 17 pt text. Fixed to #D70015 (5.38:1); the re-run screenshots confirm it (N23-22). |

Observations, not defects:
- Calendar, Progress and Strength titles sit at the leading edge and Home and Plan are centred: UIKit moves a centred title that would collide with the trailing Record and Settings buttons.
- The simulator status bar shows real times (8:59–9:05); no status-bar override was used.

## Where the evidence is

Use run **47922342332** (the final head before this document's commit).

- **Artifact `ios-review-screenshots`** of run 47922342332, folder `shell/`: the full-resolution
  `ios-shell-*-light.png` and `-dark.png` attachments plus `manifest.json`, and the
  `ios-shell-lifecycle` text attachment.
- **`apple-shared` job log** of the same run, step "Export named iOS review screenshots": one
  `IOS_SHELL_SCREENSHOT {"name", "base64"}` line per screenshot (900 px JPEG). The artifact blob host
  is blocked in the development container, so the review below used these lines.
- **Artifact `experimental-ios-workout-ui-results`**: the xcresult bundles, uploaded only on failure.

## Android

Android is unchanged in behaviour and appearance:

- **Full matrix** (run 47892630088 on `6ffe174b`): API 28, 35 and 36 each passed 919 instrumentation tests (plus the 25 persistence and draft tests); formatting and guidance completeness passed.
- **Canonical screenshots:** 524 of 524 verified on every API level. Because shared UI source changed, the `canonical-screenshots` job re-captured them and committed `a0dd59da`. Every one of the 524 PNGs is **pixel-identical** to main (`ebd22263`); only the PNG encoding bytes differ.
- **Optimised gate** (run 47891816461, API 35, R8-optimised build): passed.
- **APK size:** the unsigned release APK is **22,865,321 bytes**, the same as main's build (run 47721663844). That build, signed, was the published 22,912,796-byte 0.22.0-test1 APK. The debug APK grew by 16,384 bytes (62,563,084 → 62,579,468), from `HostNavigation.kt` in shared code.
- Shared-code change seen by Android: the `LocalHostProvidesNavigation` default (`false`) keeps every Back button. No Android source, icon or resource changed.
