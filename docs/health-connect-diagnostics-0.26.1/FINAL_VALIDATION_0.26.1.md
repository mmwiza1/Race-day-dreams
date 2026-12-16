# Final validation: 0.26.1-test1 / 40

This is the evidence for the owner's single authorisation, "0.26.1 — Final validation, merge and
publication". It records the pre-release checks, the comprehensive CI run, the signed upgrade,
the merge, the publication and the verification of the published files. Sections are filled in
as each stage completes.

## 1. Targeted pre-release checks (local, before CI)

### 1.1 Reproduction against the original 0.26.0 implementation

| Step | Result |
|---|---|
| Isolation | Temporary `git worktree` at `17f1f880` (published 0.26.0 source) in a scratch directory. Main and the PR branch were not modified; the worktree was removed afterwards. |
| Change made in the worktree | Test only: the same-time heart-rate scenario, adapted to the 0.26.0 test helpers ([patch](evidence/old-code-reproduction-test.patch)). No production code changed. |
| Run on 0.26.0 code (API 28 emulator) | **FAILED**: `AssertionFailedError: expected:<SUCCESS> but was:<FAILED>` ([result](evidence/old-code-0.26.0-result.xml)). |
| Run on the corrected branch (API 28 emulator) | **PASSED**: `testInstantaneousHeartRateRecordNoLongerBlocksLaterRuns`, plus 35 other focused tests, 36/36 ([result](evidence/branch-focused-instrumentation-result.xml)). |

This proves that the 0.26.0 import fails on a valid same-time heart-rate record, and that the fix
corrects it. It does not prove that this record is what the owner's Galaxy S24 contains; that
needs the physical-device check (USER-BUG-001 stays open).

### 1.2 Required behaviours and their tests

All tests in this table passed in the focused instrumentation run (36/36), or in the shared JVM
suites. Tests marked **new** were added in this stage.

| Requirement | Evidence |
|---|---|
| A malformed or unsupported record cannot permanently block later valid imports. | `testMalformedProviderRecordsAreSkippedAndCountedInsteadOfFailingTheImport`: rejected records are counted and the cursor advances. `testUnreadableDeferredRunIsDroppedInsteadOfBlockingImports`. `testInstantaneousHeartRateRecordNoLongerBlocksLaterRuns`. |
| Valid runs are not silently discarded by broad exception handling. | The same malformed-batch test: the valid run in the batch is imported, and only the two malformed records appear in `rejected`, each with its reason. Rejections are per record and counted in the diagnostic report, never swallowed in bulk. |
| Optional heart-rate and distance failures do not prevent import. | `testOptionalMetricFailureImportsRunThenRetriesOnNextCheck`: heart rate and distance come from the same aggregate request, which fails. The run is still imported (status PARTIAL, distance empty). `testMovedSessionUpdatesItsExactBoundsWhileMissingHeartRateRetainsPreviousValue`. |
| Missing optional data is retried and recovered without duplicates. | Same test, second check: distance is filled in, the retry list empties, and the run is still a single row. |
| The full-import fallback keeps existing activities and reconciles. | `testOversizedChangeFeedFallsBackToFullReReadWithoutDuplicates`; `testRepeatedFeedFailuresForceSafeFullReReadAndRecordAttempts`. Existing rows are kept, missed rows are added once, and the import counts match. |
| A successful fallback restores normal incremental sync. | **New** `testSuccessfulFallbackReturnsToIncrementalSyncOnTheNextCheck`: the next two checks read only the change feed, with no window read, no new anchor and mode `incremental`. |
| Failed persistence does not advance import state. | `testPageFailurePermissionChangeCancellationAndTransactionFailureKeepLastGoodCursor`. **New** `testFailedPersistenceDoesNotAdvanceCursorOrRecordSuccess`: the cursor is unchanged, no rows are added, the failure is counted, the last success is not moved, and a later check recovers. |
| Concurrent startup and manual refresh cannot create duplicates. | **New** `testConcurrentStartupAndManualChecksImportEachRunOnce`: two gateways sync the same store at the same time. There is one upsert and one feed read from the shared cursor, because the process-wide `SYNC_LOCK` serialises them. `SharedHealthCoordinatorTest` covers coordinator triggers. |
| Diagnostic recording failures cannot affect the app. | `DiagnosticsContractTest.noSinkIsANoOpAndSinkFailuresNeverReachTheCaller`. **New** `testBrokenDiagnosticSinkCannotAffectAnImport`: with a sink whose clock and writes throw, an import still succeeds. The Android sink runs every write inside `runCatching` on its own thread. |
| Retention, storage limits and sanitisation work as documented. | `DiagnosticsContractTest`: `countLimitEvictsOldestInfoBeforeFailures`, `byteBudgetIsEnforced`, `eventsOlderThanRetentionAgeAreDropped`, `identicalEventsCoalesceWithRepeatCountAndNewestTime`, `sanitiserRemovesPersonalAndRecordIdentifiers`, `sanitiserKeepsShortDiagnosticTextAndTruncatesLongText`, `replaceAllRestoresOrderAndAppliesLimits`. On device: `DiagnosticExportContractTest.eventsPersistOutsideBackupsExportSanitisedAndClearIndependently`. |
| Clearing diagnostic history leaves training data and preferences alone. | **New** `DiagnosticExportContractTest.clearingDiagnosticHistoryLeavesTrainingDataAndPreferencesUntouched`: run-sensor and live-coach preferences, an app file and the database bytes are unchanged, and only diagnostic events are removed. |

### 1.3 Pre-CI repository checks

| Check | Result |
|---|---|
| `format-code.py --check` | Initially **failed**: 12 files from the 0.26.1 implementation were not in house format. Fixed with `--apply`; the changes are whitespace and line wrapping only. Now passes. |
| `test-android-gate.py` | Initially **failed**: the new `DiagnosticExportContractTest` was not in `RDD_FOCUSED_CLASSES`. Added to the list in `multiplatform.yml`; nothing was excluded or weakened. Now passes (28 tests). |
| `test-schema.py`, `shared-schema.py --check`, `test-release-notes.py`, `test-development-assets.py`, `test-showcase.py`, `test-upgrade-snapshot.py`, `verify-guidance-assets.py`, `test-screenshot-source.py`, `test-ios-ui-scope.py`, `test-format-code.py` | Pass. |
| `release-notes.py --development` render of `docs/RELEASE_0_26_1.md` | Pass. |
| Gradle: sharedDomain jvmTest, sharedHealth jvmTest, sharedStorage jvmTest and metadata, sharedUi iOS metadata and testDebugUnitTest, domain check, assembleDebug, assembleRelease, assembleDebugAndroidTest, lintDebug | BUILD SUCCESSFUL. sharedDomain 906, sharedHealth 26, sharedStorage 712, sharedUi 64; 0 failures and 0 skipped. |
| `test-domain.sh` (retained Java suites) | Pass. |

### 1.4 Version identifiers

- The published Latest Development Build is 0.26.0-test1 / 39 (`3ac6a252`).
- 40 is the next unused version code. `0.26.1-test1` follows the development naming used since
  0.15.4-test1. The repository has only the rolling `development` tag, so no tag conflicts.
- Android `versionCode 40`, `versionName '0.26.1-test1'`; iOS `CFBundleShortVersionString 0.26.1`,
  `CFBundleVersion 40`. Workflow artifact names follow the version.
- Database schema 20 and the backup envelope are unchanged.

### 1.5 Android 17 (API 37)

- The local SDK has no API 37 system image, and the CI matrix pins API 28, 35 and 36.
- Adding an API 37 emulator would change CI infrastructure and was not authorised. API 37
  behaviour is therefore checked only on the owner's Galaxy S24 (PHYSICAL_DEVICE_ACCEPTANCE.md).
- This does not block publication, per the owner's instruction.

## 2. Comprehensive CI

### 2.1 Cycle 1: head `c06eefd3` (version bump)

Android run 49636446464; Apple run 49636446460 (cancelled once superseded).

| Job | Result | Cause | Classification |
|---|---|---|---|
| build (28), build (36) | Failed | `SupportingScreensReviewTest.reviewRefinedRunningAndSettingsScreens` waited for the label "Review basic diagnostics". The approved 0.26.1 change renamed the Settings row to "Review diagnostics". | Stale test expectation caused by approved behaviour. The test now waits for the new label; nothing else changed. |
| build (35) | Failed (process crash) | "connection pool has been closed" from `PreparationProgressStore.clearUnless`. The `SharedCoachApplicationServicesTest` fixture closed its in-memory database straight after `scope.cancel()`, while background storage work was still finishing. | Test teardown race. Production never closes the shared database outside the user-confirmed reset. The fixture now joins the cancelled scope (20 s limit) before closing. |

Both fixed tests were re-run locally on the API 28 emulator: 5 of 5 passed, none skipped (fix commit `8d92f779`).

### 2.2 Cycle 2: head `8d92f779` (validated source)

Android run [49646374623](https://github.com/mmwiza1/Race-day-dreams/actions/runs/49646374623); Apple run [49646374384](https://github.com/mmwiza1/Race-day-dreams/actions/runs/49646374384).

| Job | Result | Tests |
|---|---|---|
| formatting | Pass | — |
| guidance-completeness | Pass | — |
| build (28) | Pass | 942 instrumentation and 25 focused tests; shared and Java suites; lint |
| build (35) | Pass on attempt 2 | 942 instrumentation, 897 optimised-release and 25 focused tests |
| build (36) | Pass | 942 instrumentation and 25 focused tests |
| canonical-screenshots | Pass; pushed `e5a55794`, which changes only `docs/screenshots/` (535 files, no source) | — |
| apple-device | Pass | Device build, unsigned |
| apple-shared | Pass on attempt 2 | Shared Kotlin/Native tests on the simulator; launch and SQLite schema 20 startup check; 25 iOS UI tests in four groups (5 + 1 + 18 + 1), 0 failures |

Retries were limited to single jobs; no run was repeated in full:

- **build (35), attempt 1:** all 942 tests passed. The step then failed with `adb: unable to connect for root: closed` after `UPGRADE_CHECK seeded`, which is an emulator infrastructure failure. Only this job was re-run (job 152939173968), and it passed.
- **apple-shared, attempt 1:** the macOS runner was slow, for example about 7 s per screenshot and over 2 minutes to install the app. As a result:
  - The startup frame check timed out ("First-run coaching screen is not visible"). The app was running, in the foreground and had created schema 20; there was no crash.
  - `NativeShellTests.testInteractionTourLight` passed every step it reached but went past the 5-minute XCTest limit. The same tour in dark mode passed in 188 s.
  - The workout step then hit its 75-minute step limit.

  On the iOS side, 0.26.1 changes only `Info.plist` version numbers. Only this job was re-run (job 152990226489), and it passed every step.
- No test was removed, skipped or weakened, and no CI timeout was changed.

The merged tree (`b5c3d2de`) is identical to the validated head `e5a55794`: `git diff` is empty.

## 3. Signed in-place upgrade (published 39 → candidate 40)

From `publish-test-release`, job 153106190974 (run 49683200431, attempt 3). The baseline is the APK actually published for 0.26.0-test1 / 39, downloaded from the release; the candidate is the re-signed 40.

```
SIGNED_UPGRADE both APKs are org.racedaydreams, signed by e7af758a…d929d; versionCode 39 -> 40
SIGNED_UPGRADE baseline 39 launched, showed its window and did not crash
UPGRADE_SNAPSHOT 1 databases, 70 tables, 45 rows, 1 preference files; integrity ok and 0 foreign-key violations
SIGNED_UPGRADE updated in place: uid 10148 and first install 2026-12-16 02:43:51 kept
UPGRADE_SNAPSHOT 1 databases, 70 tables, 45 rows, 1 preference files; integrity ok and 0 foreign-key violations
UPGRADE_COMPARE identical: all 45 existing rows and every preference kept
SIGNED_UPGRADE candidate 40 launched, showed its window and did not crash
UPGRADE_SNAPSHOT 1 databases, 70 tables, 45 rows, 1 preference files; integrity ok and 0 foreign-key violations
UPGRADE_COMPARE preserved: all 45 existing rows and every preference kept
SIGNED_UPGRADE PASSED 39 -> 40
```

| Requirement | Result |
|---|---|
| Identity and certificate | Unchanged: `org.racedaydreams`, `e7af758a…d929d` |
| In-place update, not reinstall | Same uid and first-install time |
| Data, settings, imported running history | All 45 seeded rows (including runs) and every preference kept, before and after launching 40 |
| Database integrity and foreign keys | `integrity ok`, 0 violations at every snapshot |
| Destructive migration | None: schema 20 unchanged and no rows lost |
| Launch | 40 launched, showed its window and did not crash |
| Diagnostics initialise safely | Startup of 40 creates the diagnostic store; the launch did not crash. `DiagnosticExportContractTest` also passed in the API 28/35/36 matrix. |
| Backup compatibility | The backup envelope is unchanged; the existing backup round-trip tests passed in the matrix. |

Attempt 2 of this job failed before any install with `adb: unable to connect for root: closed`, immediately after the identity line above. This is the same emulator infrastructure failure seen on PR job build (35). Nothing was published in that attempt; the release still held 0.26.0 when checked. Only this job was re-run.

## 4. Merge and publication

| Item | Value |
|---|---|
| PR | #74, squash-merged at validated head `e5a55794` |
| Merge commit | `b5c3d2de81bdcf7edb7972559b52da18640be0fd`; its tree is identical to `e5a55794` |
| Main run | [49683200431](https://github.com/mmwiza1/Race-day-dreams/actions/runs/49683200431), attempt 3: success |
| Release | Tag `development`, "Latest Development Build", pre-release; no stable release was created |

Retries on the main run (no test was changed between attempts):

- **build (28), attempt 1:** "Offline-compatible domain tests" failed when the formatter JAR download from Maven Central returned HTTP 429 three times. The `UPGRADE_COMPARE … FAILED` lines before it are the expected negative cases of `test-upgrade-snapshot.py`, which reported OK. Passed on re-run.
- **build (36), attempt 1:** 941 of 942 passed. `CoachingScreenshotTest.capturesV3StrengthProgressionVolumeAndWorkload` did not find the "Strength progression" heading straight after switching the range to one year.
  - The same tree passed this test on API 28, 35 and 36 in the PR run, and 0.26.1 does not change the Strength analytics UI or this test.
  - Classified as intermittent: the test asserts while the analytics section is still loading off the UI thread (F25-33). It passed on re-run.
  - Recorded below as a test-robustness follow-up; it was not changed in this release.
- **publish-test-release, attempt 2:** emulator `adb` infrastructure failure (see section 3). Passed on re-run.

## 5. Published artifact verification

Every file was downloaded from the release and checked locally.

| Check | Result |
|---|---|
| Version | `versionName 0.26.1-test1`, `versionCode 40` (aapt2) |
| Package | `org.racedaydreams`, minSdk 28, targetSdk 35 |
| Debuggable | No (`application-debuggable` absent) |
| Signature | APK Signature Scheme v3 verified; certificate SHA-256 `e7af758a8ff6732ee5fd2e19ab34a85bad1d283ec8b277d83813d7c66afd929d`, equal to `config/android-signing-certificate.sha256` |
| APK SHA-256 | `e1186404bb52a367c461c0374ce5178c7bb8fd391ca49d9537effd98db4a6279`, matching the published `.sha256`, `latest-update.json` and build info |
| Latest alias | `Race-Day-Dreams-latest-test.apk` is byte-identical (`cmp`) |
| Update manifest | `latest-update.json`: version 40, commit `b5c3d2de`, matching size, SHA-256 and certificate |
| iOS simulator zip | `8f6a8c1c…2f31`; checksum file matches; latest alias identical |
| iPhone unsigned zip | `94f57ff2…10e9`; checksum file matches; latest alias identical |
| Unsigned .ipa | `b23b11e2…38ad`; checksum file matches; latest alias identical |

### APK size

| | Bytes |
|---|---|
| 0.26.0-test1 / 39 (published) | 29,576,214 |
| 0.26.1-test1 / 40 (published) | 29,625,366 |
| Change | +49,152 (+0.166%) |

Compressed contribution by area: DEX +43,000; assets +1; resources, artwork and native libraries 0; signing metadata −4. The remainder is zip alignment and headers.

## 6. Follow-ups recorded (not fixed in this release)

- `CoachingScreenshotTest.capturesV3StrengthProgressionVolumeAndWorkload`: wait for the "Strength progression" section after a range change, instead of asserting straight away. This is test-only robustness, outside the 0.26.1 scope.
- Release-pipeline resilience: the formatter JAR download (HTTP 429) and `adb root` on the CI emulator each failed once. Both were cleared by single-job retries; no CI change was made.
