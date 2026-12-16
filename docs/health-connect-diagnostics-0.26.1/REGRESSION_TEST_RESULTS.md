# Regression test results: 0.26.1 branch (local, 16 Dec 2026)

Host: Linux container, JDK 21, Gradle `--offline`. Emulator: `rdd28` (API 28, x86_64, software
rendering). **No GitHub CI was triggered.**

## Shared and JVM suites

Command: `./gradlew --offline --continue :sharedDomain:jvmTest :sharedHealth:jvmTest
:sharedStorage:compileCommonMainKotlinMetadata :sharedUi:compileIosMainKotlinMetadata
:sharedStorage:jvmTest :domain:check :domain:domainTest :sharedUi:testDebugUnitTest
:app:assembleDebug :app:assembleRelease :app:assembleDebugAndroidTest :app:lintDebug`
→ **BUILD SUCCESSFUL** (exit 0).

| Suite | Result |
|---|---|
| sharedDomain jvmTest | **904 / 904** passed. Includes the 11 new `DiagnosticsContractTest` tests. Whether this run also discovered the overhead tests, added while it was running, was not separated, so the difference from earlier reported totals is not reconciled here. |
| sharedDomain overhead measurement | 2 / 2 passed (`DiagnosticsOverheadMeasurementTest`, run separately) |
| sharedHealth jvmTest | 26 / 26 |
| sharedStorage jvmTest | 712 / 712 |
| sharedUi testDebugUnitTest | 64 / 64 |
| Retained Java suites (`:domain:domainTest`) | 48 suites, all passed. These include CoachingTestSuite (29,763 checks), GpsReliabilityTestSuite (46,316), GymNowWorkoutsTestSuite (24,502), ExerciseSubstitutionEngineTestSuite (246,871) and RunEngineTestSuite (1,059). |
| Linux iOS metadata (`:sharedUi:compileIosMainKotlinMetadata`, `:sharedStorage:compileCommonMainKotlinMetadata`) | Compiled |
| Android `assembleDebug`, `assembleRelease` (R8) and `assembleDebugAndroidTest` | Built |
| `lintDebug` | Passed |

## Focused instrumentation (emulator API 28)

`connectedDebugAndroidTest` with classes `HealthConnectGatewayTest`, `SharedHealthCoordinatorTest`
and `DiagnosticExportContractTest`: **31 / 31 passed**.

New or changed regression tests:

| Test | Covers |
|---|---|
| `testInstantaneousHeartRateRecordNoLongerBlocksLaterRuns` | The root-cause record shape |
| `testMalformedProviderRecordsAreSkippedAndCountedInsteadOfFailingTheImport` | Blank writer, invalid interval, changed writer |
| `testOversizedChangeFeedFallsBackToFullReReadWithoutDuplicates` | Feed overflow, then a snapshot with no duplicates |
| `testOptionalMetricFailureImportsRunThenRetriesOnNextCheck` | PARTIAL status, `metricRetry`, retry on the next check |
| `testRepeatedFeedFailuresForceSafeFullReReadAndRecordAttempts` | Forced snapshot after two failures, attempt history |
| `testRateLimitIsClassifiedSanitisedAndKeepsCursor` | Classification and sanitisation; the cursor is preserved |
| `testUnreadableDeferredRunIsDroppedInsteadOfBlockingImports` | Deferred read failure |
| `testExportedSyncStateContainsNoRecordIdentifiersOrCursors` | Privacy |
| `foregroundWaitsForCacheAndCoalescesManualRequests` (extended) | startup, manual and foreground triggers; `lastAttempted` |
| `DiagnosticExportContractTest` | Persistence under `noBackupFilesDir`, version 4 shape, sanitisation, coalescing, parse on restart, clear |

The existing gateway tests (cursor preservation on page, permission, cancellation and transaction
failures; snapshot repair; duplicates; deletions; history access) pass unchanged.

## Not executed locally

| Item | Reason |
|---|---|
| API 35, 36 and 37 instrumentation | No image or KVM here (API 35/36 run in CI during release validation). No API 37 image exists. |
| Apple simulator tests and framework link | No macOS. Only the Linux metadata compilation was run. |
| GPS and coaching on device | Covered by the JVM suites above; nothing changed in those algorithms. |
| Full GitHub CI | Not authorised at this checkpoint |
| Galaxy S24 import | Owner acceptance; see PHYSICAL_DEVICE_ACCEPTANCE.md |

## Release validation (CI), 16 December 2026

The items above that could not run locally have since run in CI on the validated source `8d92f779`
and on main `b5c3d2de`:

- API 28, 35 and 36: 942 instrumentation tests each.
- Optimised release (API 35): 897 tests.
- Focused classes (28 / 35 / 36): 25 each.
- Apple: shared Kotlin/Native simulator tests, plus 25 iOS UI tests.
- Signed upgrade 39 → 40.

All passed, some after single-job infrastructure retries. Details are in
[FINAL_VALIDATION_0.26.1.md](FINAL_VALIDATION_0.26.1.md). API 37 and the Galaxy S24 import
remain owner-device checks.
