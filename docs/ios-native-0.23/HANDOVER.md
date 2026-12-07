# 0.23 native iOS handover

## Current state

- **Part 6B (native iOS shell) is complete** for owner review. See [PART_6B_IMPLEMENTATION.md](PART_6B_IMPLEMENTATION.md) and [NATIVE_SHELL_VERIFICATION.md](NATIVE_SHELL_VERIFICATION.md).
  - A UIKit `UITabBarController` with five `UINavigationController`s, coordinated from Kotlin (`IosAppRuntime`, `IosRoute`, `IosNavigationCoordinator`, `IosScreens`), hosting the shared Compose screens.
  - One session owned by the runtime; Settings is a page sheet; recording is full screen and minimisable with a "Return to recording" banner.
  - Xcode 26.6 (17F113) pinned in the existing Apple jobs. Android unchanged.
- Part 6A (investigation and architecture) was approved at `c7df2219`.
- **Branch:** `feature/0.23-native-ios`, from main `ebd2226383d1086b8bb7d4b526ca162c90ec3592`. It also carries the final 0.22 handover, cherry-picked from `85ead3ff`.
- **One draft PR** covers the whole 0.23 programme.
- **Published build:** 0.22.0-test1 / 35 (APK 22,912,796 bytes). **Target:** 0.23.0-test1 / 36, not bumped.

## Read first

1. [Investigation](PART_6A_INVESTIGATION.md): method, visual-evidence limits, and the workflow audit.
2. [Current iOS architecture](CURRENT_IOS_ARCHITECTURE.md).
3. [Apple design standards](APPLE_DESIGN_STANDARDS.md): sources with dates.
4. [Architecture proposal](NATIVE_IOS_ARCHITECTURE_PROPOSAL.md): options A–D, the recommendation, tabs, notifications, lifecycle, compatibility, Android protection, and decisions.
5. [Findings register](FINDINGS_REGISTER.md): N23-01 to N23-21, with the 6B status of each.
6. [Implementation plan](IMPLEMENTATION_PLAN.md): 6B–6E.
7. [Acceptance test plan](ACCEPTANCE_TEST_PLAN.md).
8. [Part 6B implementation](PART_6B_IMPLEMENTATION.md) and [verification](NATIVE_SHELL_VERIFICATION.md).

## Recommendation in one paragraph

Build a native UIKit shell: one `UITabBarController` with a `UINavigationController` per tab, created once and coordinated from Kotlin `iosMain`.

- **Screens.** It hosts the existing shared Compose screens, one `ComposeUIViewController` per destination.
- **Session.** The `AppleCoachSession` moves to a process-scoped runtime.
- **Liquid Glass** comes from the system on iOS 26+. The same code gives the standard native appearance on iOS 16–25.
- **Minimum iOS** stays 16.0, and no dependency upgrade is needed.
- **Android** is protected by an opt-in, default-off `CompositionLocal`, identical canonical screenshots, and unchanged suites and APK size.

## Next steps (after owner approval only)

- ~~Part 6B~~: done, awaiting owner review.
- **6C:** native date pickers, destructive alerts, keyboard and accessibility foundations. Also check keyboard layouts on a device after the `OnFocusBehavior` change (N23-21).
- **6D:** reminder routing, foreground banners, session-owned finish and save, heart-rate ownership while minimised, and the iOS 26 recording accessory in place of the interim banner.
- **6E:** release gates and publication.

Each part stops for owner review.

The Android canonical-screenshot digest includes `sharedUi/src/iosMain`, so every iOS change after the 6B capture (`a0dd59da`) makes it stale. The ready-PR run before merging re-captures and commits it automatically, as in 6B; main requires it to match.

## Constraints to preserve

Keep these unchanged:

- the shared coaching, storage, health and recording-evidence semantics;
- Android Material 3 and its icons;
- Dream Routes, offline use, and backup compatibility;
- the API 35 optimised release gate and the pinned Android signer;
- the unsigned Apple archives.

Also:

- add no Apple signing requirement, no new schema, and no dependency upgrades without approval;
- leave issue #61 for 0.24;
- leave H22-05 partially verified and H22-06 not reproduced until physical evidence exists.

## Physical checks outstanding

- iPhone on iOS 26: Liquid Glass, swipe-back, long-press Back history, the Settings sheet, minimise and return during a real GPS run, locked-screen recording, reminder taps, HealthKit, VoiceOver and Dynamic Type.
- iPad: the shell is only build-checked (N23-18).
- An older iPhone, for the fallback appearance.
- All 0.22 physical items, listed in the [0.22 release record](../hardening-0.22/PART_5E_RELEASE.md#physical-acceptance-still-open-owner-tasks).
