# 0.22 Part 5E: final verification, integration and publication

0.22.0-test1 / 35 is published on the rolling `development` prerelease from main `ebd2226383d1086b8bb7d4b526ca162c90ec3592`. The published, production-signed APK was upgraded in place over a seeded, published 0.21.0-test1 / 34 install, with every existing row preserved. Physical-device acceptance is still open and is listed [below](#physical-acceptance-still-open-owner-tasks).

## Integration

| Step | Commit | Evidence |
| --- | --- | --- |
| Tested source (PR #62 head before the bot's screenshot commit) | `08975dcd` | [Android run 47678590208](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47678590208) and [shared run 47678590179](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47678590179) passed. The canonical-screenshot job then added `c3b7a90b`, which changes only screenshots. |
| PR #62 merged (owner-authorised, subject to the release gates) | `5f00d6ab` | [Main run 47686766453](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47686766453) **failed the release gate**. Nothing was published; the `development` tag stayed at 0.21's `28a75779`. |
| PR #63, test-only fix (owner approved "Option 1") | head `ffa5b3a7`, merged as `ebd22263` | [Android run 47715925090](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47715925090) and [shared run 47715925101](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47715925101) passed. |
| Post-merge release run | `ebd22263` | [Main run 47721663844](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47721663844), attempt 3, passed and published. |

### Release-gate failure on `5f00d6ab` and its correction

- **Failure.** The new API 35 optimised gate (`scripts/optimised-android-gate.sh`) failed `CoachingInteractionTest.historicalDraftKeepsMultipleExercisesUntilWorkoutFinishes`, in both attempts with the same error. The "2 exercises · 2 sets" summary was not displayed when asserted.
- **Infrastructure-only failures in attempt 1.** The API 36 formatter got HTTP 429, and `apple-shared` timed out on an artifact. Both passed in attempt 2.
- **Root cause.** The test pressed Finish while the Duration field still held the soft keyboard. On the R8 build, the "Include the current exercise?" dialog and the resizing form had not settled when the summary was scrolled to and asserted once. This is a test timing race. There was no product defect: the debug gate and the PR's optimised runs passed, and the summary text is produced correctly.
- **Correction (PR #63, test-only).** Close the keyboard before Finish. Then scroll and assert the two summary lines inside a bounded `waitUntil` of 10 s.
- **Reproduced in isolation.** The failing test was reproduced and fixed before the matrix ran again: `:app:compileDebugAndroidTestKotlin` and `scripts/test-android-gate.py` (28 of 28) passed locally, then PR #63's full CI passed. Production code is unchanged.

### Post-merge run 47721663844

| Attempt | Result | Cause and action |
| --- | --- | --- |
| 1 | `apple-shared` failed: "hosted runner lost communication with the server". Every other job passed, including the API 35 optimised gate. | Infrastructure; `apple-shared` had passed on the same code in PR #63. Re-ran the failed job once. |
| 2 | `apple-shared` passed. `publish-test-release` failed in its first step, before signing: Maven Central returned HTTP 429 for `error_prone_annotations:2.3.1`. | Infrastructure (dependency rate limit). Confirmed that no 0.22 asset existed and the tag was unchanged, then re-ran the failed job once. |
| 3 | `publish-test-release` passed. | Published. |

## Gates passed on `ebd22263`

- **Android, debug instrumented suites on CI emulators.**
  - API 28: 919 tests, plus the 25-test suite.
  - API 35: 919 tests, plus the 25-test suite.
  - API 36: 919 tests, plus the 25-test suite.
- **Optimised API 35.** `OPTIMISED_GATE 166 focused classes against the optimised build` ran 876 tests on the R8 `optimisedTest` build. This is the release-gate job in the publication path. It verifies optimised code compiled from the same source; it is **not** a complete test of the distributed binary. That binary was checked separately below.
- **Upgrade gate.** The test-signed `UPGRADE_CHECK` passed:
  - 9000 → 9001 updated in place with identical data;
  - the in-app verifier accepted 9002 and rejected key B;
  - Android refused the differently signed build and the older build, with data unchanged.
- **Debuggable checks.** The debug APK is debuggable, as expected. The release APK is `debuggable=false`.
- **Apple.** `apple-shared` passed, including shared Kotlin/Native tests and the XCTest UI suites. `apple-device` built the unsigned iPhone app.
- **Other jobs.** `formatting` and `guidance-completeness` passed. The publish job re-checked canonical screenshot coverage: 524 required.

## Published artifacts (verified by download)

All assets were downloaded through the GitHub REST API, and every downloaded size matched the listed size. The `development` prerelease is still a prerelease named "Latest Development Build", and its tag points at `ebd22263`. No stable tag was created.

| Asset | Bytes | SHA-256 |
| --- | ---: | --- |
| `Race-Day-Dreams-0.22.0-test1.apk` (= `Race-Day-Dreams-latest-test.apk`) | 22,912,796 | `c1f229158652d5ad7eddf405cf3f3c07ce0eb4337b6b29656038e7b32e61ba89` |
| `Race-Day-Dreams-0.22.0-test1-ios-simulator.zip` (= latest) | 71,892,201 | `a576c43ccdc6c016c892fb7bec802bac4af673eb9746662be780720ac07b0dd6` |
| `Race-Day-Dreams-0.22.0-test1-iphoneos-unsigned.zip` (= latest) | 44,160,962 | `4cf288ebc8516da45e85d2e1f739b5a4068f3e0f45a0e236b3b24e74ee68f2d8` |
| `Race-Day-Dreams-0.22.0-test1-unsigned.ipa` (= latest) | 44,165,866 | `7055e0bd370c89bfa25fb025712777564ebd55c2866753993f921f4f9357120c` |

- **Checksums.** Each `.sha256` file matches the computed digest. Versioned and `latest-*` files are byte-identical for the APK and all three Apple archives. Both build-info files are identical; they name `ebd22263`, run 47721663844 and the same four digests.
- **APK identity.**
  - `apksigner` verifies the APK with the v3 scheme, one signer, certificate `e7af758a8ff6732ee5fd2e19ab34a85bad1d283ec8b277d83813d7c66afd929d`. This equals `config/android-signing-certificate.sha256` and the 0.21 signer.
  - Package `org.racedaydreams`, versionCode 35, versionName `0.22.0-test1`, minSdk 28, targetSdk 35. No `debuggable` attribute.
- **Contents.** Permissions and the 11 components are identical to 0.21. The 247 `guide_*` exercise drawables are present in the resource table. Badging is identical to the 5D local candidate except for the version line, and differs from 0.21 only by the dropped 120 dpi launcher density.
- **Manifest (`Race-Day-Dreams-latest-update.json`).** schema 1, versionCode 35, versionName `0.22.0-test1`, `apkName` and `apkUrl` naming the versioned APK, `apkBytes` 22,912,796, the SHA-256 above, the pinned certificate, minSdk 28, commit `ebd22263`, and the release notes.
- **Updater decision.** `AppUpdates.evaluate` compares only versionCode: 35 > 34, minSdk 28, and the certificate equals the installed one. An installed 0.21.0-test1 therefore receives `Available`, and `ApkVerifier` accepts the higher code.
- **Mapping.** `Race-Day-Dreams-0.22.0-test1-release-mapping-api-35` (5,491,360 bytes) is retained as a run artifact. It is not a public release asset.

## Signed upgrade: published 0.21 → published 0.22 (API 28 software emulator)

The owner chose to verify immediately after publication. Both APKs are the downloaded release assets, signed with the production key. The device is the API 28 x86_64 software emulator; this is not a physical device.

1. **Starting state.** Published 0.21.0-test1 / 34 (uid 10109) held the seeded fixture: an active race plan "Upgrade Half", activities, strength history and settings. The app had been launched on 0.21. Pre-install dump == 0.21 baseline. `integrity_check` returned `ok`; `foreign_key_check` found 0 violations.
2. **Install.** `adb install -r` of the published 0.22 returned `Success`, with no uninstall. versionCode went from 34 to 35. `firstInstallTime` was unchanged (2026-12-06 20:09:54) and `lastUpdateTime` was updated. Android accepted it as a same-signer update.
3. **Before launch.** The table-by-table dump of all 69 tables was byte-identical to the 0.21 baseline. Preferences were identical. Integrity `ok`, 0 foreign-key violations.
4. **Launch.** `am start -W` returned `Status: ok`. Today rendered the seeded plan "Upgrade Half", the next-7-days summary and all bottom destinations. Logcat showed no `FATAL EXCEPTION` and no app process crash.
5. **After launch.** Every existing row was unchanged. Exactly one row was added: the `WEEKLY_REVIEW` evidence for the week of 2026-11-30. The baseline was captured on Sunday 6 December and the launch ran on Monday 7 December, so this is the app's normal weekly review of the completed week. It matches the 5D launch check. Integrity `ok`, 0 foreign-key violations.

## Final APK size

| APK | Bytes | MB | MiB | DEX | Resources | Assets | Native libs | Other |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Published 0.21.0-test1 (signed) | 50,395,827 | 50.40 | 48.06 | 33,765,608 (4 files) | 13,085,317 | 3,336,529 | 37,392 | 69,942 |
| **Published 0.22.0-test1 (signed)** | **22,912,796** | **22.91** | **21.85** | 6,450,400 (1 file) | 12,926,740 | 3,332,551 | 37,392 | 66,499 |

Sizes are compressed sizes within the ZIP, measured on the downloaded files. "Other" includes the signature files.

- **Against published 0.21 (50,395,827):** 27,483,031 bytes smaller, a reduction of **54.53%**.
- **Against the 5D matched unoptimised build (50,359,252):** 27,446,456 bytes smaller (54.50%).
- **Against the 5D local candidate (22,865,325):** the published file is 47,471 bytes larger.
  - **Production signing adds about 43.8 KB.** The release-key signing step adds an 8,192-byte APK Signing Block, plus v1 JAR signature entries (`MANIFEST.MF`, `RACE-DAY.SF`, `RACE-DAY.RSA`) of about 35.6 KB including ZIP headers. The 5D candidate was unsigned. 0.21 carries the same signature structure (8,192 bytes plus about 38.9 KB).
  - **The remaining ~3.7 KB is version content and its ZIP headers:** `classes.dex` grew 252 bytes (version and release metadata), `baseline.prof` grew 1,127 bytes, and the manifest and version-control info also differ.
  - Excluding each file's APK Signing Block, the published APK is the same size as the test-signed release build from 5D's upgrade check: 22,904,604 bytes.

No further optimisation was attempted. Startup, memory, battery and installed size were **not measured**, and no improvement is claimed for them.

## Findings at release

| ID | Status at 0.22.0-test1 |
| --- | --- |
| H22-01 | Fixed and verified: recorded-offset week consistency (5B). |
| H22-02 | Fixed and verified at the real Android notification boundary (5C). Two related corrections ship with it: the update notification no longer crashes when it arrives before the navigation graph exists (5C), and routing now waits for the graph (5D). |
| H22-03 | Fixed and verified: original-horizon wording (5B). |
| H22-04 | Fixed and verified: repeated treadmill submission (5B). |
| H22-05 | **Partially verified.** Native persistence is recoverable across cancellation. Active-recorder navigation is unconfirmed. |
| H22-06 | **Not reproduced** through a supported iOS lifecycle. There is no production change; long background periods need a physical iPhone. |
| H22-07, H22-09 | **Deferred** by owner decision. |
| H22-08 | Fixed at the dependency level: Guava 33.7.2-android is outside the three recorded advisory ranges. This makes no claim of prior exploitability and is not an independent advisory verification. |
| H22-10 | Verified: the affected transaction rollback check passed (5B). |
| H22-11 | Fixed and verified: R8 and resource shrinking ship, at 22,912,796 bytes signed. |
| H22-12 | Unchanged: physical, scope-deferred and parity items. |

**Carried forward.** iOS reminder-tap routing goes to **0.23**, and [issue #61](https://github.com/mmwiza1/Race-day-dreams/issues/61) to **0.24**. 0.23 has not been started.

## Physical acceptance still open (owner tasks)

No physical-device result is claimed. These remain for the owner:

1. **Galaxy S24 GPS recording:** outdoor GPS, locked-screen recording continuity, and interruption and permission changes.
2. **Samsung Health:** compare an S24 run with Samsung Health, and measure Health Connect visibility latency after a Samsung Health save.
3. **Notification taps on the S24:** reminder and update notifications, from the shade and the lock screen, with the app stopped, backgrounded and open.
4. **Signed upgrade on a physical device:** 0.21.0-test1 → 0.22.0-test1 through the in-app updater, with your own data preserved.
5. **Device measurements:** battery, installed size and startup on comparable workloads.
6. **TalkBack** on Android.
7. **iPhone:** installation with your own signing, **VoiceOver**, HealthKit and BLE, and **long iOS background periods** (H22-06).
