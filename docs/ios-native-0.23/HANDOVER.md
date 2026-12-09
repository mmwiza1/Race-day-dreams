# 0.23 native iOS handover

## Current state

- **Part 6E (final verification and publication) is in progress under the owner's release authorisation.** See [PART_6E_RELEASE.md](PART_6E_RELEASE.md).
  - Final production source: `20b740a9`. After it come only the canonical bot commit `8acd80b3` and documentation commits.
  - Version 0.23.0-test1 / 36; release notes in [RELEASE_0_23_0.md](../RELEASE_0_23_0.md).
  - N23-28 resolved. Gym rest alerts keep their 0.22 behaviour. N23-29 reviewed and partly addressed.
  - The authentic signed upgrade from the published 0.22 APK now runs **before** publication, in the publish job.
  - The Android gates passed (run 48146644434). The Apple shared job was **not fully green**: it is accepted under an **owner-approved exception for 0.23 only**, on combined evidence from three attempts (N23-30). All 24 UI tests passed at least once on `20b740a9`.
  - Publication results are recorded below once the post-merge run finishes.
- **Part 6D (platform integration and recording lifecycle) is complete** for owner review. See [PART_6D_IMPLEMENTATION.md](PART_6D_IMPLEMENTATION.md) and [PLATFORM_INTEGRATION_VERIFICATION.md](PLATFORM_INTEGRATION_VERIFICATION.md).
  - Reminder taps open the planned workout on Home once (cold, warm, foreground), or Home with a notice; 0.22 reminders still route; foreground banners.
  - Finish & save is owned by the session: navigation cannot cancel it, at most one save, failures keep the run for retry.
  - The heart-rate connection belongs to the recording; the iOS 26 native bottom accessory returns to a minimised run (banner below iOS 26).
  - Android unchanged (no Android-compiled file changed); release APK 22,865,321 bytes.
  - Started from the approved 6C head `f2f88954`. Final code head `8947f1ed`.
- **Part 6C (native interactions and presentation) is complete** for owner review. See [PART_6C_IMPLEMENTATION.md](PART_6C_IMPLEMENTATION.md) and [NATIVE_INTERACTION_VERIFICATION.md](NATIVE_INTERACTION_VERIFICATION.md).
  - Native `UIDatePicker` sheets for the date-only fields; `UIAlertController` for destructive confirmations; a native keyboard Done (a navigation-bar item on routes, an in-dialog Done in dialogs that cover the bar).
  - No duplicate Settings heading (N23-23); Calendar scrolls to top on reselect (N23-17).
  - All host hooks default to `null`, so Android is unchanged: 524 canonical images pixel-identical to main, unsigned release APK still 22,865,321 bytes.
  - Started from the approved 6B head `48804743`. Final 6C code head `0830e9ba`, then the canonical re-capture `8b57cd4f` and the 6C docs.
- **Part 6B (native iOS shell) is complete** and approved at `48804743`. See [PART_6B_IMPLEMENTATION.md](PART_6B_IMPLEMENTATION.md) and [NATIVE_SHELL_VERIFICATION.md](NATIVE_SHELL_VERIFICATION.md).
  - A UIKit `UITabBarController` with five `UINavigationController`s, coordinated from Kotlin (`IosAppRuntime`, `IosRoute`, `IosNavigationCoordinator`, `IosScreens`), hosting the shared Compose screens.
  - One session owned by the runtime; Settings is a page sheet; recording is full screen and minimisable with a "Return to recording" banner.
  - Xcode 26.6 (17F113) pinned in the existing Apple jobs. Android unchanged.
- Part 6A (investigation and architecture) was approved at `c7df2219`.
- **Branch:** `feature/0.23-native-ios`, from main `ebd2226383d1086b8bb7d4b526ca162c90ec3592`. It also carries the final 0.22 handover, cherry-picked from `85ead3ff`.
- **One PR (#64)** covers the whole 0.23 programme.
- **Published build before 6E:** 0.22.0-test1 / 35 (APK 22,912,796 bytes). **Target:** 0.23.0-test1 / 36.

## Read first

1. [Investigation](PART_6A_INVESTIGATION.md): method, visual-evidence limits, and the workflow audit.
2. [Current iOS architecture](CURRENT_IOS_ARCHITECTURE.md).
3. [Apple design standards](APPLE_DESIGN_STANDARDS.md): sources with dates.
4. [Architecture proposal](NATIVE_IOS_ARCHITECTURE_PROPOSAL.md): options A–D, the recommendation, tabs, notifications, lifecycle, compatibility, Android protection, and decisions.
5. [Findings register](FINDINGS_REGISTER.md): N23-01 to N23-30, with the 6B, 6C, 6D and 6E status of each.
6. [Implementation plan](IMPLEMENTATION_PLAN.md): 6B–6E.
7. [Acceptance test plan](ACCEPTANCE_TEST_PLAN.md).
8. [Part 6B implementation](PART_6B_IMPLEMENTATION.md) and [verification](NATIVE_SHELL_VERIFICATION.md).
9. [Part 6C implementation](PART_6C_IMPLEMENTATION.md) and [verification](NATIVE_INTERACTION_VERIFICATION.md).
10. [Part 6D implementation](PART_6D_IMPLEMENTATION.md) and [verification](PLATFORM_INTEGRATION_VERIFICATION.md).
11. [Part 6E release record](PART_6E_RELEASE.md).

## Recommendation in one paragraph

Build a native UIKit shell: one `UITabBarController` with a `UINavigationController` per tab, created once and coordinated from Kotlin `iosMain`.

- **Screens.** It hosts the existing shared Compose screens, one `ComposeUIViewController` per destination.
- **Session.** The `AppleCoachSession` moves to a process-scoped runtime.
- **Liquid Glass** comes from the system on iOS 26+. The same code gives the standard native appearance on iOS 16–25.
- **Minimum iOS** stays 16.0, and no dependency upgrade is needed.
- **Android** is protected by an opt-in, default-off `CompositionLocal`, identical canonical screenshots, and unchanged suites and APK size.

## Next steps (after owner approval only)

- ~~Part 6B~~: approved.
- ~~6C~~: done, awaiting owner review. The broad VoiceOver audit stays in 0.24.
- ~~6D~~: accepted.
- **6E:** release gates and publication, authorised by the owner.
- **0.24 (not started):**
  - issue #61;
  - lunge variants;
  - gym sessions;
  - iOS strength-history parity;
  - the accessibility audit;
  - strength usability;
  - Apple CI reliability (N23-30) as technical debt.

Each part stops for owner review.

The Android canonical-screenshot digest includes `sharedUi/src/iosMain`, so every iOS or shared UI change after the 6D capture (`f435a053`) makes it stale. The ready-PR run before merging re-captures and commits it automatically, as in 6B; main requires it to match.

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
- leave H22-05 partially verified (architecture fixed in 6D) and H22-06 not reproduced until physical evidence exists.

## Physical checks outstanding

- iPhone on iOS 26: Liquid Glass, swipe-back, long-press Back history, the Settings sheet, minimise and return through the bottom accessory during a real GPS run, locked-screen recording and heart rate, real reminder taps from Notification Centre and the Lock Screen (cold, warm, foreground), foreground banners under Focus, finish and save when iOS suspends or ends the app, HealthKit, VoiceOver and Dynamic Type.
- iPad: the shell is only build-checked (N23-18).
- An older iPhone, for the fallback appearance.
- All 0.22 physical items, listed in the [0.22 release record](../hardening-0.22/PART_5E_RELEASE.md#physical-acceptance-still-open-owner-tasks).
