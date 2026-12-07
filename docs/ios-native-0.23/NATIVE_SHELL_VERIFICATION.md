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
| FINAL_RUN | FINAL_HEAD | FINAL_RESULT | Final verification run. |
| OPT_RUN | OPT_HEAD | OPT_RESULT | Focused Android classes against the R8-optimised build, API 35. |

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

`RunningWorkoutPersistenceTests` (5) and the favourite-relaunch test keep every assertion. They now
reach tabs through `app.tabBars.buttons[...]` and Settings/Record through
`app.navigationBars.buttons[...]`.

## Memory and lifecycle

From `testLifecycleCheckpoints` in run 47871688594 (the label only exists in UI-test launches):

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

SCREENSHOT_REVIEW

## Where the evidence is

- **Artifact `ios-review-screenshots`** of run FINAL_RUN, folder `shell/`: the full-resolution
  `ios-shell-*-light.png` and `-dark.png` attachments plus `manifest.json`, and the
  `ios-shell-lifecycle` text attachment.
- **`apple-shared` job log** of the same run, step "Export named iOS review screenshots": one
  `IOS_SHELL_SCREENSHOT {"name", "base64"}` line per screenshot (900 px JPEG). The artifact blob host
  is blocked in the development container, so the review below used these lines.
- **Artifact `experimental-ios-workout-ui-results`**: the xcresult bundles, uploaded only on failure.

## Android

ANDROID_SECTION
