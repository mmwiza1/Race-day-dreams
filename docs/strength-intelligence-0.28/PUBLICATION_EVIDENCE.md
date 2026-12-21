# 0.28.0-test1 / 43 — publication evidence

Published 21 December 2026 as the Latest Development Build (`development` pre-release). Not a stable release.

## Merge

- PR [#82](https://github.com/mmwiza1/Race-day-dreams/pull/82) squash-merged as `989a306d958d795f87e5d242cfff2894f408fd9b`.
- Merge title: "0.28.0-test1 — Strength intelligence and workout execution (#82)". The title and body were supplied explicitly and contain no CI-skip marker.
- The `main` push run [50833562634](https://github.com/mmwiza1/Race-day-dreams/actions/runs/50833562634) started on the merge, as the AGENTS.md release-merge rule requires.

## Release CI

| Check | PR head `b982e0a64` | `main` `989a306d9` |
|---|---|---|
| Android API 28 / 35 / 36 full instrumented suites (967 tests) | passed, 0 failures | passed |
| `GymNowScreenTest.manualRowingAndCariocaSaveOnlyTheEnteredMeasurements` | passed on API 28 (5 s), 35 and 36 (6 s) | passed |
| Optimised release build and focused classes | passed | passed |
| Formatting, lint and guidance completeness | passed | passed |
| Apple device compilation (`AppleGymScreen.kt`, `AppleExerciseLibrary.kt`) | passed | passed |
| Apple shared tests and iOS simulator UI tests | passed | passed on attempt 3 (see below) |
| Canonical screenshots | passed (bot commit `8d71b24e7`, screenshots only) | not applicable |
| Signed in-place upgrade 42 → 43 | not applicable | passed on attempt 2 (see below) |

The only skipped instrumented test is `CoachSnapshotReaderTest`'s opt-in diagnostic. It requires a fixture directory and is always skipped.

### Retries (infrastructure only)

- **iOS UI, attempt 1.** Two dark-mode tests failed:
  - `testInteractionTourDark`: the discard alert did not appear within 10 s.
  - `testRecordingMinimisesAndReturnsToTheSameRunDark`: exceeded XCTest's 5-minute allowance.

  The light variants passed, and both dark tests passed on the PR run with identical source.
- **iOS UI, attempt 2.** The interaction tour passed. The recording test exceeded the allowance again. In both attempts the simulator missed three "app animations complete" notifications, each a 60-second idle wait. The app's lifecycle diagnostics were healthy: 1 session, 93–97 MB footprint, return control present. On the PR run the same test passed in 144 s with no missed notifications. 0.28 does not touch the recording path; its iOS changes are confined to the gym screens.
- **iOS UI, attempt 3.** All tests passed.
- **Publish, attempt 1.** `adb root` failed with "unable to connect for root: closed", an emulator adbd race. The failure came after the package and certificate checks and before any data comparison. Attempt 2 passed in full.

This recording-test stall is further evidence for the existing Apple CI reliability debt; it does not resolve it.

## Signed in-place upgrade (published 0.27.0-test1 / 42 → candidate 43)

```
SIGNED_UPGRADE both APKs are org.racedaydreams, signed by e7af758a8ff6732ee5fd2e19ab34a85bad1d283ec8b277d83813d7c66afd929d; versionCode 42 -> 43
SIGNED_UPGRADE baseline 42 launched, showed its window and did not crash
UPGRADE_SNAPSHOT 1 databases, 70 tables, 45 rows, 2 preference files; integrity ok and 0 foreign-key violations
SIGNED_UPGRADE updated in place: uid 10148 and first install 2026-12-21 19:24:51 kept
UPGRADE_COMPARE identical: all 45 existing rows and every preference kept
SIGNED_UPGRADE candidate 43 launched, showed its window and did not crash
UPGRADE_SNAPSHOT 1 databases, 70 tables, 45 rows, 2 preference files; integrity ok and 0 foreign-key violations
UPGRADE_COMPARE preserved: all 45 existing rows and every preference kept
SIGNED_UPGRADE PASSED 42 -> 43
```

There is no schema change in 0.28, and no migration ran.

Backup compatibility is covered by the instrumented `GymExecutionBackupTest` and the `BackupManagerTest` suites (all passing on API 28/35/36):

- supported older envelopes restore;
- new backups round-trip;
- a live-corrected workout, saved after every command, round-trips without duplicates;
- SHA-256 integrity rejects tampering;
- a failed restore leaves existing data untouched.

## Published artifacts (verified by download)

| Artifact | Bytes | SHA-256 |
|---|---|---|
| `Race-Day-Dreams-0.28.0-test1.apk` | 29,728,887 | `d6d8eaa243d0c7733a023dcd2a4f435dbe8ef49661b3be5c946b4892c7d5f2ac` |
| `Race-Day-Dreams-0.28.0-test1-unsigned.ipa` | 52,517,383 | `0a1be58fd9ab629342268c69e8acfb54346a38ebd5a875463fcafc340240a82d` |
| `Race-Day-Dreams-0.28.0-test1-iphoneos-unsigned.zip` | 52,510,399 | `a3b0e8d15100c36acec928dd6aa7fcf2eab6f75ef0c28e83bdee6a305588cd2c` |
| `Race-Day-Dreams-0.28.0-test1-ios-simulator.zip` | 82,852,300 | `76942b3d580f3ba32ef4ee28301bfe6dadf55c99d1221162f995d483a1d66ba3` |

- **APK:** the downloaded file hashes to the value above, which matches its `.sha256` file. `aapt2` reports `org.racedaydreams`, versionCode 43, versionName 0.28.0-test1. `apksigner` reports signer certificate `e7af758a…929d`, the pinned certificate.
- **`Race-Day-Dreams-latest-update.json`:**
  - points to the 0.28.0-test1 APK, with the same size and SHA-256;
  - versionCode 43;
  - commit `989a306d9`;
  - minSdk 28;
  - the pinned certificate.
- **Rolling aliases:** `latest-test.apk`, `latest-unsigned.ipa`, `latest-iphoneos-unsigned.zip`, `latest-ios-simulator.zip` and `latest-build-info.txt` carry exactly the 0.28 digests.

## Size against 0.27.0-test1

| Artifact | 0.27 | 0.28 | Change |
|---|---|---|---|
| APK | 29,712,503 | 29,728,887 | +16,384 (+0.06%) |
| Unsigned IPA | 52,442,775 | 52,517,383 | +74,608 (+0.14%) |
| iPhoneOS zip | 52,435,791 | 52,510,399 | +74,608 (+0.14%) |
| iOS simulator zip | 82,693,816 | 82,852,300 | +158,484 (+0.19%) |

## Still outstanding (not resolved by publication)

- **Physical-device acceptance:** see `ACCEPTANCE_CHECKLISTS.md`, including TalkBack/VoiceOver checks of live set correction.
- **Carried-over items:** USER-BUG-001, Android 17, physical GPS permission, Android widgets, iOS widget distribution, device accessibility and performance, iOS recording recovery, and Apple CI reliability debt.
- **Finding status:** PA26-003 and PA26-004 remain **Mitigated**, as classified in `REMEDIATION_REGISTER.md`. The five proposed catalogue additions are kept for future review.
- **Downgrade:** 0.27 cannot read the new correction events. Android blocks the versionCode downgrade; a 0.28 backup containing a corrected workout is refused as a whole by 0.27.
