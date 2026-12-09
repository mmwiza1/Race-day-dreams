# Native iOS architecture proposal (0.23)

> **Approved and implemented (Part 6B).** The owner approved Option C with targeted D controls and decisions 1–9. Differences from this proposal, as built: the first tab stays **Home**; the minimised-recording affordance is an interim banner (the iOS 26 tab accessory is deferred to 6D); content does not scroll under the bars; the app-delegate adaptor is left to 6D. See [PART_6B_IMPLEMENTATION.md](PART_6B_IMPLEMENTATION.md).

**Governing rule:** one application, one coaching engine, one shared data architecture, two native platform experiences. This is a proposal for owner review. Nothing here is implemented.

## Summary

**Recommendation: Option C with a few targeted additions from Option D.**

- **The shell.** Each tab gets a native UIKit `UITabBarController` and its own `UINavigationController`.
  - The shell is created **once** and driven by a small Kotlin `iosMain` coordinator.
  - It is entered from the existing SwiftUI `App`, so the Swift entry point stays.
- **Screens.** Each destination is an existing shared Compose screen hosted in its own `ComposeUIViewController`.
- **Session.** The `AppleCoachSession` moves from the root composition to a process-scoped runtime that all hosted screens share.
- **Liquid Glass.** On iOS 26 and later it comes automatically from the system bars, with no glass code in the app.
- **iOS 16–25** get the same native bars in their standard appearance.
- **Android** navigation, icons and Material 3 appearance are untouched.
- **Shared code** changes are limited to an opt-in CompositionLocal that hides in-content Back and title rows when a native bar is present. On Android it defaults to off.

## Options compared

Ratings: ✓ good, ~ mixed, ✗ poor.

| Criterion | A · Keep shared Compose navigation | B · SwiftUI `TabView` + `NavigationStack` shell | C · UIKit `UITabBarController` + `UINavigationController` shell (Kotlin-coordinated) | D · Selective native screens only |
| --- | --- | --- | --- | --- |
| Native visual quality | ✗ Material bar on iOS | ✓ | ✓ | ~ only the replaced screens |
| Liquid Glass (iOS 26+) | ✗ imitation only | ✓ automatic | ✓ automatic | ✗ for navigation |
| iOS 16–25 fallback | n/a | ~ `Tab` API is iOS 18+, so needs `tabItem` or availability branches; `NavigationStack` is iOS 16+ | ✓ the same code on every version | n/a |
| Back gesture and Back button | ✗ none today; Compose back handlers exist in newer CMP | ✓ | ✓ including the long-press back menu | ✗ |
| Per-tab state, scroll and stack preservation | ✗ lost on tab switch today | ✓ | ✓ each tab's controllers stay alive | ✗ |
| Tab reselection | ✗ | ~ custom | ✓ pop-to-root is system behaviour; scroll-to-top needs a Compose hook | ✗ |
| Deep links and reminder routing | ~ | ~ Swift route types must mirror Kotlin routes | ✓ routes stay Kotlin values; the coordinator pushes them | ~ |
| Accessibility | ~ | ✓ native tab and bar semantics | ✓ native tab and bar semantics | ✓ where native |
| Keyboard | ~ | ~ representable inside SwiftUI layout | ✓ each controller manages its own layout; `onFocusBehavior` per controller | ✓ where native |
| Lifecycle ownership | ✓ single owner (composition) | ~ SwiftUI decides when representables are rebuilt, which is the H22-06 class of risk | ✓ explicit controller lifetimes owned by the coordinator | ✓ |
| Recording continuity | ✓ recorder session-owned | ✓ with a process-scoped session | ✓ with a process-scoped session; modal presentation can block dismissal | ✓ |
| Shared logic reuse | ✓ | ✓ | ✓ | ~ rewritten screens duplicate presentation |
| Testability | ✓ | ~ navigation logic in Swift, tested only by XCUITest | ✓ navigation logic in Kotlin, unit-testable in `iosTest`, plus XCUITest | ~ |
| Maintenance cost | ✓ lowest | ~ needs Swift and Kotlin route models in step | ✓ one route model (Kotlin); Swift stays a few lines | ✗ grows per screen |
| Android regression risk | none | low | low | low |
| Development complexity | low | medium | medium (Kotlin/Native UIKit interop) | high if broad |

### Why not A

It cannot deliver system Liquid Glass, native back, or per-tab state without re-implementing platform behaviour in Compose, which JetBrains and Apple both advise against. The confirmed findings N23-01 to N23-04 stay unresolved.

### Why C over B

1. **Navigation logic already lives in Kotlin.** The `ApplePage` graph has more than 34 destinations with ID-carrying callbacks. Under C it becomes a Kotlin `IosRoute` sealed type, consumed by a Kotlin coordinator and testable in `sharedUi/iosTest`. Under B the same graph would have to be mirrored in Swift, with `NavigationPath` bridging. The repository has one Swift file and no Swift test target beyond XCUITest.
2. **Explicit controller lifetime.** H22-06 concerned host recreation. UIKit lets the coordinator create the tab bar controller and its navigation controllers exactly once and decide when hosted Compose controllers are released. With SwiftUI representables, those decisions belong to SwiftUI. External reports also note Liquid Glass glitches when a `UITabBarController` is recreated.
3. **No version branches.** `UITabBarController` and `UINavigationController` behave identically from iOS 16 to 26, and only the system appearance differs. B's modern `Tab` API needs iOS 18.
4. **JetBrains documents both B and C** (its "Skip SwiftUI and drive UIKit from Kotlin" alternative). Apple states that UIKit bars adopt Liquid Glass. Neither choice is unsupported.

B remains a reasonable fallback if the owner prefers Swift-owned navigation. Its trade-offs are listed above.

### Where D applies

Only where shared Compose presentation conflicts with an iOS convention and a native control is materially better. These are scheduled in 6C:

- native date pickers instead of typed `YYYY-MM-DD` fields;
- native alerts for **destructive** confirmations;
- presenting Settings, recording and the backup document flows with native modal presentation.

No whole screen is rewritten in SwiftUI.

## Proposed structure

**Conceptual diagram. Not implemented.**

```mermaid
flowchart TD
  App["SwiftUI App (kept) + UIApplicationDelegateAdaptor"] -->|willFinishLaunching| ND["UNUserNotificationCenter.delegate = Kotlin IosNotificationRouter"]
  App --> Root["RaceDayRoot: UIViewControllerRepresentable returns the coordinator's root (created once)"]
  Root --> RT["IosAppRuntime (process scope): AppleCoachSession, readiness state, pending route"]
  RT --> CO["IosNavigationCoordinator (Kotlin iosMain)"]
  CO --> TBC["UITabBarController (Liquid Glass on iOS 26+)"]
  TBC --> N1["UINavigationController · Home"] --> H1["ComposeUIViewController(HomeRoot)"]
  TBC --> N2["UINavigationController · Plan"] --> H2["ComposeUIViewController(PlanRoot)"]
  TBC --> N3["UINavigationController · Calendar"] --> H3["ComposeUIViewController(CalendarRoot)"]
  TBC --> N4["UINavigationController · Progress"] --> H4["ComposeUIViewController(ProgressRoot)"]
  TBC --> N5["UINavigationController · Strength"] --> H5["ComposeUIViewController(StrengthRoot)"]
  N4 -. push .-> D1["ComposeUIViewController(RunDetail id)"]
  N5 -. push .-> D2["ComposeUIViewController(ExerciseLibrary)"]
  CO -. present full screen .-> RV["Recording (modal, isModalInPresentation while active or finishing)"]
  CO -. present page sheet .-> SV["Settings in its own UINavigationController (Done)"]
  H1 & H2 & D1 --> SH["Shared Compose screens + coordinators (unchanged)"]
  SH --> RT
```

### Responsibilities

- **`IosRoute`** (Kotlin `iosMain`): a sealed type replacing `ApplePage` plus its ID variables. Each value carries its own arguments, such as `RunDetail(activityId)`, `DatedGym(date)` and `PlannedWorkout(workoutId)`, and a title for the navigation bar. It is iOS-only, so Android is unaffected.
- **`IosNavigationCoordinator`:**
  - owns the tab bar controller and the five navigation controllers;
  - pushes, pops and presents;
  - converts the existing callbacks (`openWorkout`, `openRun`, `back`) into stack operations;
  - selects tabs, and pops to root on reselection;
  - finds the topmost presenter for native pickers.
- **`IosAppRuntime`:**
  - opens `AppleCoachSession` once per process, and closes or reopens it only for restore (as today);
  - exposes a readiness state. Hosted screens show the existing "Opening local training data…" placeholder until it is ready;
  - after restore, the coordinator resets every stack to its root.
- **Hosted screens.** Each `ComposeUIViewController` wraps `SharedRaceDayTheme` and `DisciplineAppearance`, then one destination composable. In-content Back and title rows are hidden through `LocalHostProvidesNavigation` (see [shared code](#shared-code-preservation)).

## Native tab navigation

| Tab | Label (existing) | Android icon (unchanged) | Proposed iOS SF Symbol (unselected / selected) | Root |
| --- | --- | --- | --- | --- |
| Home | **Home** | `CoachDestinationIcon("home")` | `house` / `house.fill` | Home (Today) dashboard |
| Plan | Plan | `"plan"` | `list.bullet.rectangle` / `list.bullet.rectangle.fill` | Running plan |
| Calendar | Calendar | `"calendar"` | `calendar` | Calendar |
| Progress | Progress | `"progress"` | `chart.line.uptrend.xyaxis` | Progress dashboard |
| Strength | Strength | `"strength"` | `dumbbell` / `dumbbell.fill` | Strength home; Gym Now, the exercise library and Bouldering push within this tab |

- **Labels.** The brief names the first tab "Today". The app calls it **Home** on both platforms (`coachTabs` in `CoachShell.kt`). This proposal keeps "Home" to avoid changing the information architecture. Renaming it is an owner decision.
- **Icons** are SF Symbols on iOS only. The Android vectors stay in `CoachDestinationIcon.kt`. Symbol names are checked against the SF Symbols catalogue in 6B, and a symbol missing on iOS 16 falls back to the nearest available one.
- **Selection.** Native selected and unselected states. VoiceOver announces "Progress, tab, 4 of 5, selected" automatically.
- **Colour.** The tab bar keeps the system's default monochrome glass, with the brand accent as `tintColor`. Per HIG, tab labels should not compete with colourful content. Discipline colours stay in the content (`DisciplineAppearance`) and may tint the navigation-bar buttons of the Progress stack (green) and Settings (amber). That tinting is an owner decision.
- **Visibility.** The tab bar shows on all pushed screens. It is covered only by modals, as HIG allows: recording and Settings.
- **Record.** A prominent primary action on Home (already present), plus a `record.circle` bar button on tab roots. Recording opens **full screen**.
  - While a run is active or finishing, `isModalInPresentation` blocks swipe-dismiss.
  - A visible "Minimise" control returns to the tabs while recording continues. The recorder is already session-owned.
  - While minimised, a "Recording · 12:34" return affordance appears:
    - on iOS 26, as the native tab bar accessory (`UITabBarController.bottomAccessory`, per WWDC25 session 284);
    - on iOS 16–25, as a compact banner at the top of the tab roots.
  - The UIKit API and its availability are to be confirmed in 6B against Apple's reference page. That page was not retrieved in 6A.
- **Settings.** A gear bar button (accessibility label "Settings") on each tab root. It opens Settings as a page sheet with its own navigation controller and a Done button. This keeps Settings out of the tab stacks and makes restore, which reopens the session, a clean dismiss-and-reset.
- **Workout, exercise and run details** push within the current tab. A route opened from Plan therefore returns to Plan, which corrects N23-01.
- **Dream Routes** keep their existing entry points: Record, and Settings › Dream Routes.
- **Bouldering** pushes within Strength.
- **Reselection.** Tapping the selected tab pops to its root (system behaviour). Tapping it again at the root scrolls to the top through a coordinator callback to the root screen's scroll state. Compose does not respond to the status-bar or tab scroll-to-top that `UIScrollView` gets for free.
- **State preservation.** Tab stacks and their Compose controllers persist while the process lives, so scroll position, form drafts and selections survive tab switches (N23-03). Restoring state after the process is killed is **out of scope**; durable drafts already persist through the session.
- **Tab bar minimisation** on iOS 26 (`tabBarMinimizeBehavior`) is not proposed by default, because it hides navigation during long dashboards. Optional, as an owner decision.
- **iPad.** The app targets iPad too. On iPadOS 26 the system shows the tab bar at the top. The sidebar-adaptable mode is not proposed for 0.23.

## Shared code preservation

| Layer | Change in 0.23 |
| --- | --- |
| `sharedDomain`, `sharedStorage`, `sharedHealth` | **None** |
| Shared coordinators (`SharedCoachApplicationServices`, recording finalisation, gym and strength coordinators) | **None** expected. Only an explicit owner decision on finish-command ownership in 6D. |
| `sharedUi/commonMain` screens | One opt-in `staticCompositionLocalOf { false }`, `LocalHostProvidesNavigation`. Screens that draw "Back" or a page title skip them when it is true. **Default false preserves Android exactly.** Optionally, a scroll-to-top request hook for tab roots. |
| `CoachShell`, `CoachNavigationBar`, `CoachDestinationIcon` | **Unchanged**; Android continues to use them. iOS stops rendering `CoachNavigationBar`. |
| `sharedUi/iosMain` | Replace `AppleAppHost`'s page switch with the runtime, coordinator, route type and per-screen controller factories. The `Apple*` page composables are reused. |
| `iosApp` Swift | `@UIApplicationDelegateAdaptor` to assign the notification delegate early; `RaceDayRoot` returns the coordinator's root controller. |
| Database schema, backup format, signing, Android packaging | **None** |

## Native interaction priorities (6C)

Ordered by usability value. "Confirmed" means the issue was observed in source code.

1. **Date entry (confirmed).** Six iOS fields take typed `YYYY-MM-DD` text:
   - race date and plan start (`AppleRunningPlan`, `SharedPlannedWorkoutScreen`);
   - unavailable date (`AppleScheduleSettings`);
   - result date (`AppleRecordedResults`);
   - assessment run date (`AppleAssessmentScreen`);
   - shoe purchase date (`AppleAppHost`).

   Android replaces these labels with a date picker (`PlanScreens.kt`, `BaselineScreens.kt`). Proposal: a native `UIDatePicker`, either inline compact or presented by the coordinator. Validation stays shared.
2. **Back and dismissal (confirmed).** Native Back and swipe-back come with the 6B shell. Hide in-content Back on iOS. Sheets get "Done" or "Cancel" in the native bar.
3. **Destructive confirmations.** About 35 Material `AlertDialog` call sites exist. Only destructive confirmations would move to `UIAlertController`, with a destructive style and Cancel: delete activity, discard workout or exercise, remove shoe, reset and restore, and leave an active recording. A host-provided "confirm" abstraction keeps the Material dialog on Android. Informational dialogs stay Compose.
4. **Keyboard.**
   - Set `onFocusBehavior` deliberately per hosted controller.
   - Provide keyboard dismissal by tapping outside, scrolling, or a "Done" accessory on numeric fields. Numeric keypads have no return key.
   - Verify that `imePadding` screens (gym builder, programme builder, coach components) don't double-inset under a navigation controller.
   - The 0.22 optimised-gate keyboard race shows that keyboard transitions are timing-sensitive, so tests must wait for them.
5. **Menus.** The two `DropdownMenu`s become native `UIMenu` pull-down menus only if the interop is simple. Otherwise they stay.
6. **Sheets.** The one `ModalBottomSheet` (gym substitution) stays Compose in 0.23 unless 6B shows that it conflicts with the native bars.
7. **Safe areas.** Hosted controllers take the safe area from UIKit. Remove the root-level `safeDrawingPadding` on iOS, and check content scrolling under the glass bars on iOS 26: system scroll edge effects apply only to `UIScrollView`.
8. **Touch targets.** Keep the existing ≥ 48 dp Material targets, which exceed Apple's 44 pt minimum.

## Notification routing (6D)

The design applies the Android 0.22 lessons — a distinct identity per workout, a single consumed request, resolution after readiness against the current plan, and a safe fallback — without copying Android code.

1. **Payload.** Add `userInfo = {"rdd.kind": "planned-workout", "rdd.workoutId": id, "rdd.v": 1}` to new requests.
   - Legacy 0.22 requests carry no `userInfo`, but their identifier is `org.racedaydreams.evening.<workoutId>`, so the router also accepts that prefix.
   - Identifiers are already distinct per workout, so the Android shared-payload problem does not exist on iOS.
2. **Delegate.** A Kotlin `IosNotificationRouter` (an `NSObject` implementing `UNUserNotificationCenterDelegateProtocol`), assigned in `application(_:willFinishLaunchingWithOptions:)` through the SwiftUI app-delegate adaptor. Apple requires the delegate to be assigned before launching finishes.
3. **Activation.** `didReceive` records **one** pending request (the latest replaces earlier ones) and calls the completion handler immediately. Cold, warm and foreground taps all take this path.
4. **Readiness.** Once `IosAppRuntime` reports the session open, the plan loaded and the coordinator installed, the request is consumed exactly once and resolved against the current plan:
   - the workout exists and is still planned: select Plan and push that planned workout's detail;
   - completed: push its recorded detail;
   - moved or replaced: open the workout's current position if identity is preserved, otherwise fall back;
   - deleted, or the plan was deleted: select Home with a short note, as on Android.
5. **Never start, complete or change a workout** from a tap. Repeated taps are idempotent.
6. **Foreground presentation.** `willPresent` returns banner, list and sound for reminders. Today they are silently dropped in the foreground. This changes behaviour, so it needs owner confirmation.
7. **Navigation ownership.** Routing goes through the coordinator only, never through Compose state, so a tap can't race the per-screen composition. This mirrors the Android "wait for the navigation graph" correction.

## Lifecycle and recording (6B and 6D)

- **Session.**
  - Moving the session to `IosAppRuntime` makes ownership process-scoped, which is the remedy 5C named for H22-06.
  - H22-06 stays **not reproduced**: the change removes the precondition (one composition owning the database) rather than fixing an observed defect.
  - Closing on process termination is not needed; SQLite is closed by the OS. Restore keeps its explicit close-and-reopen.
- **Controller lifetime.**
  - The coordinator creates the tab controller once.
  - Pushed Compose controllers are released when popped, which disposes their compositions. Their state belongs to coordinators, not controllers.
  - Memory is checked in 6B, because each hosted Compose controller has its own rendering surface.
- **Recording.**
  - No change to `AppleRunRecorder`, location, background modes or HealthKit.
  - Presentation changes: recording becomes a full-screen modal, with dismissal blocked while active or finishing. This closes the current path by which a tab or Settings tap could leave the Record page during "finish".
  - That is the H22-05 exposure. H22-05 stays **partially verified** until physical-device checks.
  - Optionally, finish and save could run in the session scope, so leaving the screen cannot cancel them. That is an ownership change inside existing coordinators and needs owner approval. It is not a new recording architecture.
- **Heart-rate scanning** currently stops when the Record page leaves the composition. With a minimisable modal, the same `DisposableEffect` would stop scanning on minimise. 6D must decide, and test, whether scanning should continue while a run is active. Recording itself is unaffected.
- **Background and foreground:** `AppleAppVisibility` is unchanged.
- **Presenters.**
  - `AppleBackupDocuments` currently presents from the root controller. In the shell it must present from the coordinator's topmost presented controller, which is the Settings sheet.
  - The same applies to native alerts and pickers.

## Compatibility

- **Minimum iOS stays 16.0.** No raise is proposed.
- **Liquid Glass on iOS 26 and later** comes automatically from native bars, sheets and controls when built with the iOS 26 SDK. CI is already on Xcode 26.6 / SDK 26.5.
- **Standard native fallback on iOS 16–25,** from the same code. Availability checks (`#available` in Swift, a runtime version check in Kotlin) are needed **only** for iOS 26-only extras: the tab bar accessory and minimise behaviour.
- **Compose Multiplatform 1.8.2 and Kotlin 2.1.21** are compatible with hosting `ComposeUIViewController` inside UIKit containers. JetBrains' UIKit example predates 1.8. **No dependency upgrade is required** for 0.23.
  - JetBrains recommends Kotlin 2.2.20 for iOS and the latest CMP (1.13.0) for iOS 14+. Upgrading is **not** proposed; Part 6A found no blocker.
- **Toolchain risk (N23-13).** CI uses the runner image's default Xcode. Third-party reports say iOS 27 / Xcode 27 shipped in September 2026. If the image's default moves to Xcode 27, Kotlin/Native 2.1.21 may not support it, and the build would change design SDK at the same time.
  - Recommendation: pin Xcode 26.x explicitly in the Apple jobs, through `DEVELOPER_DIR` or `xcode-select`, in 6B. That is a one-line workflow change and needs owner approval.
- **Packaging is unchanged:** the unsigned simulator zip, unsigned iPhone zip and unsigned `.ipa`. No Apple signing or paid membership is required. The new Swift delegate adaptor needs no entitlement.

## Android regression protection

| Protected item | How |
| --- | --- |
| Material 3 appearance, bottom navigation icons, `CoachShell` | Not modified. iOS stops using `CoachNavigationBar`; Android code paths are unchanged. |
| Android navigation (`app/.../navigation/*`), notification routing | Not touched; iOS-only files. |
| Shared screens | Only additive opt-in `CompositionLocal` reads with Android-preserving defaults. The canonical API 35 screenshots (524) must be pixel-identical. |
| Dream Routes, recording, coaching, strength logging, Health Connect, backup and restore | No shared logic changes are planned. The existing instrumented suites at API 28, 35 and 36 and the API 35 optimised gate must pass unchanged. |
| R8 and resource shrinking, artwork, permissions, minSdk 28 | Untouched. The release APK must remain about 22,912,796 bytes. iOS-only code is not in the APK, so any increase over a few KB must be explained. |
| Tests | No test is removed or weakened. The iOS UI tests are updated only where labels move from content to native bars. |

## Accessibility foundations (in scope)

- Native tab and bar items with labels, so VoiceOver announces tab, position and selection.
- After a push or pop, VoiceOver focus moves to the new screen. UIKit posts screen-changed for navigation-controller transitions; verify this with Compose content.
- Modal focus is contained, and dismissal is reachable through a Done or Cancel button, the escape gesture and Back.
- Dynamic Type: system bars scale. Compose content keeps its existing behaviour.
- Reduce Motion and Reduce Transparency: system components adapt, and no custom effects are added.
- Contrast: brand tint on glass is checked in light, dark and Increase Contrast.
- The app-wide accessibility audit remains in **0.24**.

## Decisions for the owner

1. Approve the architecture: Option C (UIKit shell coordinated from Kotlin) plus targeted Option D, or prefer Option B.
2. Tab label: keep "Home", or rename it to "Today" on both platforms or on iOS only.
3. Recording presentation: full-screen modal, minimisable, with the iOS 26 tab accessory and an older-iOS banner.
4. Settings presentation: a page sheet with Done, or a push within the current tab.
5. Discipline colours: navigation-bar tints for Progress (green) and Settings (amber), or system default.
6. Foreground reminder banners (a new behaviour) through `willPresent`.
7. Finish-command ownership: whether to move recording finish and save to the session scope (6D), or rely on blocking modal dismissal.
8. Pin Xcode 26.x in the Apple CI jobs.
9. Optional extras: tab bar minimisation, scroll-to-top on reselect.
