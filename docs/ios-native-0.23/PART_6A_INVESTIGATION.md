# 0.23 Part 6A: native iOS investigation and architecture

**Classification:** MAJOR programme, investigation-only checkpoint. **No production code, version, workflow or release change** was made in 6A.

## Starting point (verified 7 December 2026)

- **Main:** `ebd2226383d1086b8bb7d4b526ca162c90ec3592`.
- **Published build:** `development` prerelease 0.22.0-test1 / 35. The manifest names commit `ebd22263` and an APK of 22,912,796 bytes. The `development` tag points at `ebd22263`.
- **Final 0.22 handover:** `85ead3ff` on `feature/0.22-hardening`, which is **not on main**. It was reviewed and cherry-picked onto the 0.23 branch as `afc21858` (documentation only, `[skip ci]`), so the 0.22 record reaches main with 0.23.
- **Integration branch:** `feature/0.23-native-ios`, created from main. There is one draft PR for the whole 0.23 programme.
- **Open draft PRs elsewhere** (#35, #50, #52) are unrelated and untouched.

## Method

1. **Source audit** of `iosApp/` (Swift, Info.plist, entitlements, Xcode project), `sharedUi/src/iosMain` (37 files, 6,851 lines), the shared shell (`CoachShell.kt`, `CoachDestinationIcon.kt`), the Android date-field helpers, and the Apple CI workflow. Toolchain versions come from the `apple-shared` log of release run 47721663844. See [current architecture](CURRENT_IOS_ARCHITECTURE.md).
2. **Guidance research** from Apple's documentation data endpoints and JetBrains' Kotlin Multiplatform documentation, with dates. See [Apple design standards](APPLE_DESIGN_STANDARDS.md).
3. **Options analysis** against the brief's criteria. See the [proposal](NATIVE_IOS_ARCHITECTURE_PROPOSAL.md).
4. **Findings** are classified as confirmed (source), risk or unverified. See the [register](FINDINGS_REGISTER.md).
5. **Plans:** see the [implementation plan](IMPLEMENTATION_PLAN.md) and the [acceptance test plan](ACCEPTANCE_TEST_PLAN.md).

## Visual evidence

Only one kind of evidence exists here: **actual application screenshots of iOS.**

- **No iOS simulator is available.** This environment is a Linux container with no Xcode, so no new iOS screenshots could be captured in 6A.
- **Existing iOS captures are in CI artifacts only.** Each Apple UI run exports five iOS screenshots to the `ios-review-screenshots` artifact: `ios-progress-empty`, `ios-progress-dashboard`, `ios-progress-dashboard-scrolled`, `ios-strength-dashboard` and `ios-strength-dashboard-scrolled`. The latest is in [run 47721663844](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47721663844), artifact ID 16022565914.
- **I could not download them.** The artifact storage host is blocked by this environment's network policy (HTTP 403 from the proxy). The owner can download them from the run page. **No iOS screenshot is reproduced or described here as if I had seen it.**
- **There are no iOS screenshots in the repository.** All 972 tracked PNGs are Android captures, design reviews or artwork. The canonical set in `docs/screenshots/` (524) shows shared Compose content **as rendered on Android**, inside Android chrome. These are not iOS evidence. The shared content composables are the same on iOS, but the host chrome differs, as listed below.
- **Proposed design diagrams:** the Mermaid diagrams in the [proposal](NATIVE_IOS_ARCHITECTURE_PROPOSAL.md#proposed-structure) are **conceptual**, not implemented.
- **No mock-ups** were produced. The first real Liquid Glass captures are an acceptance criterion of 6B.

**iOS chrome established from source, not from screenshots:**

- a Material 3 bottom bar on every page;
- a "Record" and "Settings" text-button row above content;
- no navigation bar or titles;
- in-content "Back" buttons;
- typed date fields.

These are the confirmed issues N23-01 to N23-08.

## Workflow interaction audit (source-based)

| Workflow | Entry point on iOS today | Conflicts with iOS conventions | Priority |
| --- | --- | --- | --- |
| Today dashboard (Home) | Tab | Text-button row instead of a navigation bar (N23-04); Material tab bar (N23-02) | 6B |
| Training plan | Tab | Race and plan-start dates typed (N23-05); workout opens Calendar with no Back to Plan (N23-01) | 6B, 6C |
| Calendar | Tab | Day selection is lost on tab switch (N23-03) | 6B |
| Run details and analysis | Pushed from Calendar, Progress or History via `activityId` | No system Back; the return target is the caller's page variable | 6B |
| Run recording and treadmill | Top "Record" button; Plan or Calendar start | Tab bar and Settings stay tappable during recording and finish (N23-10); Material dialogs for leave and discard | 6B, 6D |
| Workout completion | Within recording and the planned workout screen | Retry-safe save from 0.22 is preserved; presentation only | 6B |
| Dream Routes | Record, and Settings › Dream Routes | None beyond the shell | 6B |
| Strength dashboard, Gym Now and dated gym | Tab; Gym Now within Strength | Gym Now links are a row of `TextButton`s, not a list or navigation bar; state lost on tab switch | 6B |
| Exercise library and detail | Strength › "Exercises & technique" | In-content Back (N23-08) | 6B |
| Historical workout logging, set editing and drafts | Calendar › dated gym | Numeric keyboard dismissal; the keyboard and dialog timing race seen in 0.22 | 6C |
| Bouldering (5 pages) | Strength | Hard-coded return pages | 6B |
| Settings | Top "Settings" button | Opens in place of the current page; Body measurements Back goes to Home (N23-01) | 6B |
| HealthKit permissions and data sources | Settings and Body | System sheet (native); unchanged | — |
| Backup and restore | Settings | Picker presented from the root controller (N23-11) | 6B |
| Appearance, shoes, notifications, diagnostics | Settings | Shoe purchase date typed (N23-05); notification taps do not route (N23-06) | 6C, 6D |

**Accessibility notes:**

- Compose semantics map to native accessibility elements, and the shell caps chrome text at 1.2×.
- Tab and bar semantics will become native under 6B.
- Reduce Motion and Reduce Transparency are not consulted by Compose animations. Not verified; to be checked in 6C.
- The broader audit stays in 0.24.

## Answers to the brief's audit questions (summary)

- **Swift entry point:** `@main RaceDayDreamsApp`, a SwiftUI `App` with one `WindowGroup` and a `UIViewControllerRepresentable`.
- **Kotlin integration:** a static `RaceDayShared` framework; the representable calls `AppleAppHostKt.raceDayViewController`.
- **Versions:**
  - Compose Multiplatform 1.8.2 and Kotlin 2.1.21;
  - Xcode 26.6 and iOS SDK 26.5 in CI;
  - **minimum iOS 16.0** (UI tests 16.4).
- **Shared UI hosting:** a single `ComposeUIViewController`; no other `UIViewController` integration except the document picker and an error fallback.
- **Navigation, state and session ownership:** `AppleAppContent` (Compose) owns navigation and state. The session and database live in the root composition.
- **HealthKit, recording, notifications, deep links:**
  - HealthKit goes through `AppleHealthGateway`.
  - Recording is `AppleRunRecorder` in the session scope, with finish in the screen scope.
  - Notifications are scheduled without a delegate.
  - There are no deep links.
- **Safe area:** `safeDrawingPadding` at the root.
- **Keyboard:** `imePadding` in three shared screens; default `onFocusBehavior`.
- **Theme:** system light or dark, plus discipline colours.
- **Already native:** the app lifecycle, the system permission sheets, the document picker, and the HealthKit, location, Bluetooth, speech and notification frameworks. **Compose:** all visible UI.
- **Duplicated ownership:** none within iOS. Back is duplicated in content (N23-08). The session is owned by a composition (N23-09).

## Decisions requiring owner approval

These are listed in the [proposal](NATIVE_IOS_ARCHITECTURE_PROPOSAL.md#decisions-for-the-owner): architecture choice, tab label, recording presentation, Settings presentation, discipline tint, foreground reminder banners, finish-command ownership, the Xcode pin, and optional extras.

## Exclusions honoured

- No production code, schema, coaching, GPS, Health Connect, signing, dependency or Android APK changes.
- No version bump, merge or publication.
- Issue #61 and 0.24 work were not started.
