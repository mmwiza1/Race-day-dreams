# Part 6E: final verification and publication (0.23.0-test1 / 36)

Owner brief: "Race Day Dreams — 0.23 Part 6E: Final Verification and Publication" (MEDIUM). Part 6D was accepted at `aa39b4e4` (final tested 6D head `1861c8b5`, last 6D production code `8947f1ed`).

- **Final production source:** `20b740a9`. The canonical bot commit `8acd80b3` and the documentation commits after it change only `docs/`.
- **Integration PR:** #64 on `feature/0.23-native-ios`.

## Changes in 6E

| Area | Change | Commit |
| --- | --- | --- |
| N23-28 | A calendar detail opened as its own native page (from Home, Plan, Strength or a reminder) relies on the native Back. It no longer shows the in-page "Back to calendar"; a workout chosen inside the Calendar tab keeps it. The change is `calendarDetailNeedsInPageBack(hostProvidesNavigation, openedAsPage)` in `AppleCalendar.kt`, iOS only, and is covered by a unit test and a UI assertion in `testReminderOpensThePlannedWorkoutOnHome`. Android is unchanged. | `54989179` |
| Gym rest alerts | The behaviour was compared with 0.22. 0.22 had no notification delegate, so iOS showed nothing while the app was open; 6D's `foregroundPresentation` returns no options for `org.racedaydreams.gym.rest`. The 0.22 behaviour is unchanged, and the regression test `gymRestAlertsKeepTheir022BehaviourWhileTheAppIsOpen` holds it. | `54989179` |
| N23-29 | All 30 canonical differences were reviewed individually: 28 outside the status bar (see the [register](FINDINGS_REGISTER.md)), plus the clock. SystemUI demo mode was tried as a deterministic-capture improvement and reverted, because it breaks the API 28 permission-rationale capture (run 48137462693). The test is unchanged and nothing is masked. The residual differences are recorded as future work. | `54989179`, reverted in `20b740a9` |
| Version | Android `versionCode 36`, `versionName 0.23.0-test1`; iOS `CFBundleShortVersionString 0.23.0`, `CFBundleVersion 36`. | `54989179` |
| Release notes | [docs/RELEASE_0_23_0.md](../RELEASE_0_23_0.md) passes `scripts/test-release-notes.py`. | `54989179` |
| Authentic signed upgrade before publication | See [below](#authentic-signed-upgrade-before-publication). | `54989179` |

## Authentic signed upgrade before publication

The 0.22 release verified its signed upgrade after publication. 0.23 moves the check before publication, inside the existing publish job and signing boundary. No new keys are created, the production key is never used in PR workflows, and the production APK is not modified, re-signed or made debuggable.

1. **Seed export.** The API 35 instrumented job runs `scripts/verify-android-upgrade.sh` with `RDD_UPGRADE_SEED_OUT`. That run seeds 0.22-era data in the test-signed old build and exports the app's databases, shared preferences and files as `upgrade-seed-api-35`.
2. **Published baseline.** After signing, the publish job downloads `Race-Day-Dreams-latest-update.json` and the APK that the manifest names. It checks both with `development-assets.py verify_update_manifest` against the pinned certificate.
3. **Emulator check.** On an API 35 emulator, `scripts/verify-signed-upgrade.sh` runs against the published baseline, the newly signed candidate and the seed. It checks:
   - the same package (`org.racedaydreams`) and the pinned certificate on both APKs, with a higher versionCode;
   - the baseline launches with the seeded data, after which databases and preferences are snapshotted;
   - `adb install -r` with no uninstall: firstInstallTime and the app uid are kept, and the data is identical before launch;
   - the candidate launches (`am start -W`, a focused window, no crash);
   - every earlier row and preference value is still present;
   - the database integrity check returns `ok`, with no foreign-key violations.
4. **Publication.** Only after this passes does the publish step upload the exact verified file and update the aliases and manifest. A failure stops the job before anything is published, so the 0.22 release and manifest stay in place.

The same script runs on every ready PR against the test-signed builds. On `20b740a9`, Android run 48146644434 (API 35) printed `SIGNED_UPGRADE PASSED 9000 -> 9001`, with the uid and first install time kept and all 43 seeded rows and every preference preserved. Its negative self-tests (`scripts/test-upgrade-snapshot.py`, 5 cases) show the check failing on a removed or changed preference, a removed or changed row, rows added before launch, and a foreign-key violation.

## Final gates on `20b740a9`

| Gate | Result |
| --- | --- |
| Android API 28, 35, 36 (shared, storage, backup, coaching, optimised API 35, test-signed upgrade, signed-upgrade script, canonical screenshots) | **Passed**, run 48146644434 |
| Formatting, guidance completeness, N23-25 scope test | **Passed** |
| Canonical screenshots | **Passed**. The bot commit `8acd80b3` changes only `docs/screenshots/` (524 images and the source metadata). |
| Unsigned iPhone build (`apple-device`) | **Passed**, run 48146644415 attempt 1 |
| Apple shared job (`apple-shared`) | **Not fully green.** No single attempt passed. Accepted under the [owner-approved exception](#owner-approved-exception-apple-shared-job). |
| Unsigned release APK (local build) | 22,865,321 bytes, the same as the reference |

## Owner-approved exception: Apple shared job

**This exception applies to 0.23 only.** It does not change the CI acceptance standard, and it is not a claim that the Apple shared job passed. The owner approved accepting the combined evidence from three attempts of `apple-shared` in run 48146644415 on the exact final production source `20b740a9`. Under the same approval, an equivalent Apple infrastructure failure in post-merge verification may be accepted if the production source is identical and no new functional failure appears. No timeout was changed, no test was disabled and no assertion was weakened.

### Attempts

| Attempt | Runner and timing | Outcome |
| --- | --- | --- |
| 1 (19:58–21:28 UTC) | `macos-26-intel`, Xcode 26.6 | Shared Apple tests, shared UI tests and the launch and database check **passed**. 22 of 24 UI tests passed; 2 failed on simulator stalls (below). |
| 2 (21:29–23:24) | `macos-26-intel`, 1.5–2× slower (compile 19:17 vs 11:06, link 9:38 vs 6:10, toolchain check 2:18 vs 0:30) | Shared Apple tests and shared UI tests **passed**. The launch check hit its 19-minute step limit, and the job's 110-minute limit stopped the UI tests at 49 minutes with no test reported failed. GitHub kept no log for this job. |
| 3 (23:27–01:20) | `macos-26-intel`, compile 19:40 | Shared Apple tests, shared UI tests and the launch and database check (13:23) **passed**. The UI tests ran from 00:21 until the 110-minute limit stopped the job at 01:17. |

### Individual failures and their later results

| Test | Failure | Later result |
| --- | --- | --- |
| `RunningWorkoutPersistenceTests.testGymNowExposesSharedRestAndWarmupControls` | Attempt 1: after the Strength tab tap, "App event loop idle notification not received" for 60 s, then "Failed to get matching snapshots: Timed out while evaluating UI query". | **Passed** in attempt 3 (170.7 s). |
| `NativeShellTests.testRecordingMinimisesAndReturnsToTheSameRunDark` | Attempt 1: each tap waited 60 s for "App animations complete", and the test exceeded the 5-minute allowance; XCTest restarted the runner. | **Passed** in attempt 3 (269.1 s). |
| `NativeShellTests.testInteractionTourLight` | Attempt 3: "Failed to terminate org.racedaydreams.ios" (simulator). | **Passed** in attempt 1 (196.0 s), and on XCTest's retry in attempt 3 (296.0 s). |
| `NativeShellTests.testKeyboardDoneAndNativeConfirmationInTheWorkoutBuilder` | Attempt 3: "Failed to launch" (simulator). | **Passed** in attempt 1 (102.8 s), and on retry in attempt 3 (166.5 s). |
| `NativeShellTests.testInteractionTourDark` | Attempt 3: passed in 308.2 s after the 5-minute allowance warning. | **Passed** in attempts 1 and 3. |
| `NativeShellTests.testRecordingMinimisesAndReturnsToTheSameRunLight` | Attempt 3: exceeded the 5-minute allowance; the job limit was reached during the restart. | **Passed** in attempt 1 (170.5 s). |

None of these is an assertion failure about the app's behaviour. Every failure is a simulator stall, a launch or terminate error, or a time limit.

### Every UI test on `20b740a9`

| Test | Attempt 1 | Attempt 3 |
| --- | --- | --- |
| NativeShell `testCalendarReselectScrollsTheWeekToTop` | passed | passed |
| NativeShell `testColdStartReminderForAMissingWorkoutOpensHomeWithANotice` | passed | passed |
| NativeShell `testInteractionTourDark` | passed | passed |
| NativeShell `testInteractionTourLight` | passed | failed (terminate), then passed |
| NativeShell `testKeyboardDoneAndNativeConfirmationInTheWorkoutBuilder` | passed | failed (launch), then passed |
| NativeShell `testKeyboardDoneKeepsTheStepAndSaveStepReachable` | passed | passed |
| NativeShell `testLifecycleCheckpoints` | passed | not reached |
| NativeShell `testRaceDateUsesTheNativePickerAndCancelKeepsTheValue` | passed | passed |
| NativeShell `testRecordingMinimisesAndReturnsToTheSameRunDark` | allowance exceeded | passed |
| NativeShell `testRecordingMinimisesAndReturnsToTheSameRunLight` | passed | allowance exceeded |
| NativeShell `testRecordingReturnBannerFallback` | passed | not reached |
| NativeShell `testReminderOpensThePlannedWorkoutOnHome` (includes the N23-28 assertion) | passed | not reached |
| NativeShell `testReselectScrollsTheRootToTopAndSwitchingKeepsTheScrollPosition` | passed | not reached |
| NativeShell `testResultDateUsesTheNativePickerOnAPushedScreen` | passed | not reached |
| NativeShell `testScreenshotTourDark` | passed | not reached |
| NativeShell `testScreenshotTourLight` | passed | not reached |
| NativeShell `testSettingsSheetKeepsItsOwnStackAndCloses` | passed | not reached |
| NativeShell `testSwipeBackAndACancelledSwipeBack` | passed | not reached |
| NativeShell `testTabsAreNativeAndKeepTheirOwnStacks` | passed | not reached |
| RunningWorkout `testAppleHealthRequiresAnExplicitReadChoice` | passed | passed |
| RunningWorkout `testFavouriteSurvivesRelaunchWithoutLocationPermission` | passed | passed |
| RunningWorkout `testGymNowExposesSharedRestAndWarmupControls` | snapshot timeout | passed |
| RunningWorkout `testLiveCoachAdvancesATimedRecoveryWithoutGPSDistance` | passed | passed |
| RunningWorkout `testSharedNavigationOpensTrainingProgress` | passed | passed |

**All 24 UI tests passed at least once on `20b740a9`.** The required Apple shared steps also passed:

- the Kotlin/Native `iosTest` suites, including the new `IosReminderRoutingTest` cases, passed in all three attempts;
- the shared UI and native document decoder tests passed in all three attempts;
- the simulator launch and database startup check passed in attempts 1 and 3;
- the unsigned iPhone build passed.

The complete Apple suite last passed in a single run on the 6D head `1861c8b5` (run 48112388981).

Lifecycle checkpoint in attempt 1: `sessions=1 closed=0 hosts=5 onStacks=5 compositions=5 footprintMB=74 minimised=false finalisation=idle hrSources=0 alerts=0 datePickers=0 notices=0`.

### Future technical debt (N23-30)

Investigate the reliability of the Apple CI job. Hosted `macos-26-intel` runners vary by up to about 2× in speed. At the slow end, the 24 UI tests alone take more than 60 minutes; the XCTest 5-minute allowance and the 110-minute job limit are reached, and XCTest reports idle and animation waits of 60 s per interaction. Options to evaluate, each needing owner approval:

- an Apple Silicon runner;
- splitting the UI suite across jobs;
- reducing idle waits in the tests;
- recording per-test duration trends.

## Architecture verification

- **One runtime and one session.** `IosAppRuntime` owns a single `AppleCoachSession`. The lifecycle checkpoint shows `sessions=1 closed=0`. `AppleCoachSession.close()` cancels and joins its owner scope, then closes the database, under `NonCancellable`.
- **Five stacks and 34 destinations.** The tab bar has 5 navigation stacks (`onStacks=5`). `IosRoute.legacyPages.size == 34`, held by `IosNavigationCoordinatorTest.everyFormerApplePageHasExactlyOneRouteKind`.
- **Deployment targets** are unchanged from 0.22: iOS 16.0 for the app, 16.4 for the UI test target, and `TARGETED_DEVICE_FAMILY "1,2"`. The iOS 26 accessory is guarded by `#available(iOS 26.0, *)` and `@available(iOS 26.0, *)`.
- **Xcode 26.6 (17F113)** is pinned in the existing Apple jobs.
- **Kotlin 2.1.21 and Compose Multiplatform 1.8.2** are unchanged, with no dependency upgrades.
- **Recording integrity, notifications, heart rate and HealthKit** are as verified in [6D](PLATFORM_INTEGRATION_VERIFICATION.md):
  - session-owned finish;
  - consume-once reminder routing;
  - heart rate owned by the recording;
  - an explicit HealthKit read choice (`testAppleHealthRequiresAnExplicitReadChoice` passed in attempts 1 and 3).
- **Memory against the 0.22 host** was not practical: the 0.22 host has no diagnostics, and measuring it would need instrumentation added to a released build plus a CI change. **N23-19 is retained**, with the 6D lifecycle measurements (52 → 74 MB).
- **Older iOS and iPad.** The hosted runners provide only iOS 26.x simulator runtimes. No large SDK was downloaded and CI was not changed, as the brief requires. Older-iOS fallback remains build-checked, behind availability guards. iPad remains at build level (N23-18); no workflow input selects an iPad destination.

## Android regression protection

- **Production code.** Android-compiled code has no functional change. The only shared-source change in 6E is in `iosMain` (`AppleCalendar.kt`, `AppleGymServices.kt`).
- **Unsigned release APK:** 22,865,321 bytes, identical to the reference. SHA-256 `e52a60a838fec030ca7a9df10b56494bdf5b8bc50271a4cef3c6abe3b6a4dab0`, versionCode 36.
- **Signed APK.** It is compared after publication with the published signed 0.22 APK (22,912,796 bytes): see [publication](#publication).
- **Canonical screenshots:** the residual time-dependent differences are described under N23-29.

## Merge and post-merge verification

- **Merge.** PR #64 was squash-merged into main as `524a33576a62c7adabc64097e25db8f1f9a8de6d`, with the merge message set explicitly so that no `[skip ci]` was inherited. The merged tree (`54c34202`) is identical to the branch head `e70b3195`. Its production source is identical to the tested `20b740a9`: the only later differences are in `docs/` and `CONTINUE_CODEX.md`.
- **Main run 48244776209: fully passed, with every job green.**
  - Android API 28, 35 and 36 (including the test-signed upgrade, the signed-upgrade script and the seed export);
  - formatting and guidance completeness;
  - the Apple shared job, which ran **fully green**, all 24 UI tests in one attempt on a fast runner, so the 0.23 exception was not needed after the merge;
  - the unsigned iPhone and simulator builds;
  - `publish-test-release`.

## Publication

Published to the rolling `development` prerelease on 2026-12-09 at 07:58 UTC. The `development` tag points to `524a3357`.

**Authentic signed upgrade (before the upload step):**

```
c1f229158652d5ad7eddf405cf3f3c07ce0eb4337b6b29656038e7b32e61ba89  build/upgrade-baseline/published.apk   (published 0.22.0-test1)
SIGNED_UPGRADE both APKs are org.racedaydreams, signed by e7af758a8ff6732ee5fd2e19ab34a85bad1d283ec8b277d83813d7c66afd929d; versionCode 35 -> 36
SIGNED_UPGRADE baseline 35 launched, showed its window and did not crash
UPGRADE_SNAPSHOT 1 databases, 70 tables, 43 rows, 1 preference files; integrity ok and 0 foreign-key violations
SIGNED_UPGRADE updated in place: uid 10148 and first install 2026-12-09 07:57:49 kept
UPGRADE_COMPARE identical: all 43 existing rows and every preference kept
SIGNED_UPGRADE candidate 36 launched, showed its window and did not crash
UPGRADE_COMPARE preserved: all 43 existing rows and every preference kept
SIGNED_UPGRADE PASSED 35 -> 36
```

The step ran from 07:56:31 to 07:57:56. Publication followed, from 07:57:56 to 07:58:19.

**Published Android APK** (downloaded through the API and checked independently):

| Check | Result |
| --- | --- |
| File | `Race-Day-Dreams-0.23.0-test1.apk`, 22,912,796 bytes. That is the same as the published signed 0.22 APK; see the size comparison below. |
| SHA-256 | `4893dbf752a55af11e385e2cb946229e613c8e5390d580fb535e89751ffbc91f`. Byte-identical to `Race-Day-Dreams-latest-test.apk`; both `.sha256` files match. |
| Signature | APK Signature Scheme v3, one signer, certificate SHA-256 `e7af758a8ff6732ee5fd2e19ab34a85bad1d283ec8b277d83813d7c66afd929d` (the pinned certificate). The scheme is the same as 0.22. |
| Package | `org.racedaydreams`, versionCode 36, versionName `0.23.0-test1`, minSdk 28, targetSdk 35, compileSdk 36 |
| ABIs | arm64-v8a, armeabi-v7a, x86, x86_64 |
| Debuggable | No: there is no `android:debuggable` attribute, and the CI `assert-not-debuggable` reported `debuggable=false` |
| Permissions | 30, identical to 0.22 |
| Components | Activities, services, receivers and providers identical to 0.22 |
| Contents | 430 entries with the same names as 0.22. `assets/dream-art` (20) and `assets/dream-basemaps` (6) are present, as are `assets/licences` (8) and the library notices. Only `classes.dex` (6,458,872 bytes uncompressed, 8,472 more than 0.22) and the baseline profile differ. The dex growth comes from the shared host hooks added in 6B–6D, which are `null` on Android. Every resource and asset is the same size as in 0.22. |
| Illustrations and guidance | Instructional coverage was verified by `guidance-completeness` and by the publish job's step that requires complete coverage before publication |
| R8 mapping | Kept as the CI artifact `Race-Day-Dreams-0.23.0-test1-release-mapping-api-35` (5,499,512 bytes) |

**APK size, compared like for like:**

| Build | 0.22 | 0.23 |
| --- | --- | --- |
| Unsigned release (local build) | 22,865,321 | 22,865,321 |
| Signed, published | 22,912,796 | 22,912,796 |

**Update manifest** (`Race-Day-Dreams-latest-update.json`):

- It records apkName `Race-Day-Dreams-0.23.0-test1.apk`, apkBytes 22,912,796, the SHA-256 above, the pinned certificate, versionCode 36, minSdk 28, commit `524a3357` and the release notes.
- `development-assets.py verify_update_manifest` accepts it against the downloaded APK and the pin.
- For an installed 0.22.0-test1 (versionCode 35, the same certificate, on Android 9 or later), `AppUpdates.evaluate` returns **Available** for 36, unless the user skipped or snoozed that version.

**Apple archives** (unsigned; no Apple signing):

| File | SHA-256 | Bytes |
| --- | --- | --- |
| `Race-Day-Dreams-0.23.0-test1-ios-simulator.zip` (universal arm64 + x86_64) | `14fcd55983d66a4f755fb16dbb253fd46f6f080b2569ff4988f00b3c1e4b56d3` | 72,554,387 |
| `Race-Day-Dreams-0.23.0-test1-iphoneos-unsigned.zip` | `8c8320fbcd74d10ce375831308e7fc80d509302b8a4a96c56e589afde3fbe3a2` | 44,478,608 |
| `Race-Day-Dreams-0.23.0-test1-unsigned.ipa` | `e8e757f856f6a1de166e5e5bb99324fecfe6466225c850486c3b41e3d0ad390e` | 44,483,512 |

For all three archives:

- each `.sha256` file and its `latest` alias matches;
- `Info.plist` reads 0.23.0 / 36, `MinimumOSVersion` 16.0 and `UIDeviceFamily` [1, 2];
- there is no `_CodeSignature` or provisioning profile.

`Race-Day-Dreams-0.23.0-test1-build-info.txt` (identical to the `latest` build info) names commit `524a3357`, run 48244776209 and all four SHA-256 values. The earlier versioned assets, including 0.22.0-test1, remain in the release.

## Physical acceptance (outstanding; does not block publication)

The development release is **not** physically accepted.

- **Apple:**
  - iPhone on iOS 26: Liquid Glass, swipe-back, long-press Back history, the Settings sheet, and minimise and return through the bottom accessory during a real GPS run;
  - recording and heart rate on a locked screen;
  - real reminder taps (cold, warm and foreground) and banners under Focus;
  - finish and save when the operating system suspends or ends the app;
  - HealthKit, VoiceOver and Dynamic Type;
  - an older iPhone for the fallback appearance;
  - iPad.
- **Android:**
  - S24 GPS and Samsung Health;
  - notification taps;
  - the signed upgrade 0.22 → 0.23 on a phone;
  - battery, size and startup;
  - TalkBack;
  - long iOS background periods (H22-06).

## Kept for 0.24

Do not begin these in 0.23:

- issue #61;
- lunge variants;
- gym sessions;
- iOS strength-history parity;
- the accessibility audit;
- strength usability.
