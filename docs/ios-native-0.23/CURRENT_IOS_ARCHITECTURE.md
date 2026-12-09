# Current iOS architecture (0.22.0-test1 / 35)

> **Superseded on `feature/0.23-native-ios` by Part 6B.** This page records the 0.22 host as inspected in 6A. The 6B native shell (UIKit tab bar and navigation stacks coordinated from Kotlin, process-scoped session, Xcode 26.6 pinned) is described in [PART_6B_IMPLEMENTATION.md](PART_6B_IMPLEMENTATION.md). Part 6C added native date pickers, destructive alerts and keyboard Done ([PART_6C_IMPLEMENTATION.md](PART_6C_IMPLEMENTATION.md)). Part 6D changes four statements below ([PART_6D_IMPLEMENTATION.md](PART_6D_IMPLEMENTATION.md)): reminders now carry `userInfo` and a `UNUserNotificationCenterDelegate` installed in `willFinishLaunching` routes taps and shows foreground banners; finish and save run in the session-owned `RecordingFinalisation`, not the screen's scope; the heart-rate connection belongs to the recording session; and on iOS 26 a minimised recording returns through the tab bar's native bottom accessory. Part 6E ([PART_6E_RELEASE.md](PART_6E_RELEASE.md)) removes the in-page "Back to calendar" from a calendar detail opened as its own native page (N23-28). It ships the native shell as 0.23.0-test1 / 36: deployment target iOS 16.0, five stacks, 34 destinations, one runtime and one session.

Source: main `ebd2226383d1086b8bb7d4b526ca162c90ec3592`, inspected in Part 6A. Each statement below names the file it comes from.

## Toolchain and versions

| Item | Value | Source |
| --- | --- | --- |
| Kotlin | 2.1.21 (Multiplatform, Android, Compose compiler plugins) | `build.gradle` |
| Compose Multiplatform | 1.8.2 (`compose.runtime`, `foundation`, `material3`) | `build.gradle`, `sharedUi/build.gradle` |
| Shared framework | `RaceDayShared`, **static**. It exports `sharedDomain`, `sharedHealth` and `sharedStorage`, for `iosArm64`, `iosSimulatorArm64` and `iosX64`. | `sharedUi/build.gradle` |
| App deployment target | **iOS 16.0**: set at project level, and the app target inherits it | `iosApp/RaceDayDreams.xcodeproj/project.pbxproj` |
| UI test target | iOS 16.4 | same |
| Xcode in CI | **26.6** (build 17F113), iOS Simulator SDK 26.5; simulator runtimes 26.2, 26.4 and 26.5 on `macos-26-intel`. Not pinned: the runner image's default Xcode is used. | `apple-shared` log, run 47721663844; `.github/workflows/multiplatform.yml` |
| Swift | `SWIFT_VERSION = 5.0`; one Swift source file for the app | `project.pbxproj`, `iosApp/RaceDayDreams.swift` |
| Devices | iPhone and iPad (`TARGETED_DEVICE_FAMILY = "1,2"`) | `project.pbxproj` |
| Scenes | one; `UIApplicationSupportsMultipleScenes = false` | `iosApp/Info.plist` |
| Liquid Glass opt-out | `UIDesignRequiresCompatibility` is **absent**, so system components built with the iOS 26 SDK use the current design | `iosApp/Info.plist` |
| Background modes | audio, bluetooth-central, location | `iosApp/Info.plist` |
| Distribution | unsigned simulator zip, unsigned iPhone zip and unsigned `.ipa`; no Apple signing | `multiplatform.yml`, `android.yml` publish job |

## Layering

```mermaid
flowchart TD
  subgraph Swift["iosApp (Swift, 1 file)"]
    A["@main RaceDayDreamsApp: SwiftUI App"] --> W["WindowGroup"]
    W --> R["RaceDayRoot: UIViewControllerRepresentable"]
  end
  R -- "makeUIViewController (once)" --> H
  subgraph Kotlin["sharedUi iosMain (Kotlin/Native)"]
    H["raceDayViewController(): ONE ComposeUIViewController"] --> T["SharedRaceDayTheme"]
    T --> S["AppleCoachSession, held in remember{} of the root composition"]
    T --> C["AppleAppContent"]
    C --> P["page: ApplePage (one enum, 34 values, no back stack)"]
    C --> TB["CoachNavigationBar: Material 3 NavigationBar drawn by Compose"]
    C --> TOP["Row: 'Record' and 'Settings' TextButtons"]
    P --> SCR["Apple* page composables and Shared* screens (commonMain)"]
  end
  S --> DB["AppleSqliteDatabase (one connection)"]
  S --> REC["AppleRunRecorder (session scope)"]
  S --> HK["AppleHealthGateway (HealthKit)"]
  S --> REM["AppleCoachReminders, AppleEveningNotifications (UNUserNotificationCenter)"]
  SCR --> DOM["sharedDomain, sharedStorage, sharedHealth (shared with Android)"]
```

## What is native and what is Compose

| Area | Native (UIKit, SwiftUI, Apple framework) | Shared or iOS-only Compose |
| --- | --- | --- |
| App entry and lifecycle | SwiftUI `App` and `WindowGroup`; one `UIViewControllerRepresentable` | — |
| Window content | — | **Everything** inside one `ComposeUIViewController` |
| Tab bar | — | Material 3 `NavigationBar` (`CoachNavigationBar`, `CoachShell.kt`) with custom vector icons (`CoachDestinationIcon.kt`) |
| Navigation and back | — | Assignments to `page` in `AppleAppHost.kt`; in-content "Back" buttons (31 occurrences across 21 files). No back stack, no `BackHandler`, no edge-swipe back. |
| Top chrome | — | A `Row` holding "Record" and "Settings" `TextButton`s, with no title and no navigation bar |
| Dialogs and sheets | Document picker (`UIDocumentPickerViewController`, `AppleBackupDocuments.kt`) | Material `AlertDialog` (35 call sites), one `ModalBottomSheet`, two `DropdownMenu`s |
| Forms | — | `OutlinedTextField` (24), `Checkbox` (13); dates are typed as `YYYY-MM-DD` text in 6 iOS places |
| Data, recording and health | SQLite (C), CoreLocation, CoreBluetooth, HealthKit, AVSpeech and UserNotifications, through Kotlin/Native interop | Shared coordinators and policies |
| Appearance | System light or dark through `isSystemInDarkTheme()` | `SharedRaceDayTheme`, plus discipline colours (`DisciplineAppearance`) |

## Ownership and lifetimes

- **View controller.** SwiftUI calls `makeUIViewController` once per scene. There is one scene, so there is one Compose controller for the life of the process. `updateUIViewController` is empty.
- **Session and database.** `AppleCoachSession.open` runs in a `LaunchedEffect` of the root composition. It owns one SQLite connection and one `SupervisorJob` scope (`Dispatchers.Main.immediate`) for coordinators, the recorder and reminders.
  - `close()` cancels and joins the scope, then closes the database. It is called **only** by backup restore, before reopening.
  - No `DisposableEffect` closes the session if the root composition is disposed. This is the context of H22-06, which was not reproduced in 0.22 (see the [5C record](../hardening-0.22/PART_5C_IMPLEMENTATION.md#h22-06--ios-host-resources-not-reproduced)).
- **Navigation state.** Remembered variables in `AppleAppHost.kt` (24 `mutableStateOf`) hold page, return targets and selected IDs. Leaving a page disposes its composables and their `remember`ed state, including scroll position. There is no `SaveableStateHolder`.
- **Recording.** `AppleRunRecorder` is session-owned, so recording continues when the person leaves the Record page.
  - `AppleRecordingScreen` launches finish and save commands in its own `rememberCoroutineScope()`, which is cancelled when the page leaves the composition. This is the H22-05 boundary: partially verified in 0.22.
  - Leaving the page also stops heart-rate scanning (`DisposableEffect`).
- **Foreground and background.** `AppleAppVisibility` observes `UIApplicationDidEnterBackground` and `WillEnterForeground` through `NSNotificationCenter`. No `scenePhase` or app delegate is used.

## Navigation map (iOS)

- **Tabs.** Home (`START`), Plan (`PLAN`), Calendar (`HISTORY`), Progress (`PROGRESS`) and Strength (`STRENGTH_HOME`, and also `GYM`, `DATED_GYM` and `BOULDERING*`). The bar is drawn on **every** page. On non-tab pages, such as Record, Settings and run detail, no tab is selected.
- **Always visible above the content:** Record, and Settings (hidden on first run and inside Settings).
- **Destinations.**
  - Run detail: `ACTIVITY`.
  - Workout detail: reached through Calendar (`calendarWorkout`).
  - Exercise library: `EXERCISES`.
  - Dated gym logging: `DATED_GYM`.
  - Bouldering: five pages.
  - Dream Routes: from Record and Settings (`AppleDreamSettings`, `AppleSavedDreamRoute`).
  - Shoes, Body, Results, Trends and Achievements.
- **Return targets** are hard-coded per page; a few are remembered (`returnFromDatedGym`, `returnFromRoutine`, `strengthRecordReturn`). Example: Body measurements opened from Settings returns to **Home**, because `AppleBodyMeasurements(back = { page = START })`.
- **Deep links.** None. There are no `CFBundleURLTypes` and no notification response handling.

## Notifications

`AppleEveningNotifications` schedules one `UNNotificationRequest` per planned workout, using the identifier `org.racedaydreams.evening.<workoutId>`. Each has a time-interval trigger, a title, a body and the default sound. **No `userInfo`** is set. **No `UNUserNotificationCenterDelegate`** is assigned anywhere, in Swift or Kotlin, so:

- tapping a reminder launches or foregrounds the app at its current page (Home on a cold start), not the workout;
- a reminder due while the app is in the foreground is not presented, which is the system default without a delegate.

## Android, for comparison

Android has its own host and navigation (`app/.../coach/navigation/*`, Jetpack Navigation `NavHost` in `CoachActivity`), and uses `CoachShell` (Material 3 top app bar, bottom bar or rail). iOS navigation is already a separate, iOS-only implementation (`ApplePage`). **A native iOS shell therefore replaces iOS-only code and does not touch Android navigation.** The shared parts are the screens' content composables, coordinators, domain, storage and health policies.

## Duplicated or competing ownership

- Navigation has two implementations (Android `NavHost`, iOS `ApplePage`) by design. Within iOS there is a single owner (`AppleAppContent`). No navigation ownership is duplicated within one platform.
- **Back is duplicated in content.** Shared screens draw their own "Back" buttons, which Android also shows beside its top-bar Back. Moving iOS to a native navigation bar would show two Back affordances unless iOS hides the in-content ones.
- **Session state** has one owner, but that owner is a composition rather than the process. That is acceptable for one controller. It does not suit a shell with several Compose controllers.
