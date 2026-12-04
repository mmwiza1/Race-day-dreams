# 0.21 Part 4C — Verification

## Delayed provider measurements

The API 28 software emulator used synthetic records, the real command runner and SQLite, and an injected provider delay. The Android instrumentation command reproduced both waits after a temporary workspace reset. The original, uncommitted capture files were lost in the reset.

| Injected wait | Cache published by | Batch of local reads and commands | Provider elapsed | Activity transaction | Transaction and snapshot publication |
| ---: | ---: | ---: | ---: | ---: | ---: |
| 5 s | 166 ms | 911 ms | 5,034 ms | 84 ms | 181 ms |
| 30 s | 134 ms | 690 ms | 30,015 ms | 85 ms | 183 ms |

Each row is one observation. The cache measurement ends when the provider fixture enters its delayed request, after local state publication. The local batch included cached history and detail reads, an unrelated setting change, run-note and shoe edits, duplicate selection, a strength workout save and native time-only run finalisation. The last column includes the activity transaction, command scheduling and the new read-model delivery. Both samples published the new run before the optional body failure. The first usable rendered frame, per-action p90, real provider waits and Galaxy S24 timing remain open. The opt-in `healthDelayBenchmark=true` argument reproduces the waits. Ordinary regression runs use explicit test barriers.

## Coverage

Foreground opening and return, coalescing and manual bypass, permission changes during staged writes, one necessary follow-up, unchanged checkpoint-only updates, provider failure, cancellation/restart, local history replacement, edits to notes/shoes/duplicates, a strength workout save and time-only native finalisation. The test publishes a newly committed run before an injected optional body failure. The original Strength editor regressions cover the local exercise-draft interaction separately.

## Rendered Activity calendar

| State | Light | Dark at 200% text |
| --- | --- | --- |
| Checking with cached history | [Capture](evidence/health-checking-light.png) | [Capture](evidence/health-checking-dark-200.png) |
| New run published with optional body failure | [Capture](evidence/health-published-light.png) | [Capture](evidence/health-published-dark-200.png) |

These are 480 × 768 Android Compose captures of the production calendar content with synthetic data. The light captures show the local row and the newly imported row with distinct source attribution. The dark captures show readable wrapped text and separate run and body results. The header and status take more vertical space at 200%, so reaching the list requires scrolling. The UI tests scroll to and use the cache and refresh controls during the checking state and locate the new record after publication. This was a targeted display and interaction check. TalkBack, hardware themes and the complete production navigation journey remain release verification.

## Focused verification commands

The recovered Android and instrumentation APKs compiled. All 44 focused Android instrumentation tests passed on API 28. All 26 shared health JVM tests and 28 SQLite activity-repository tests passed. The Python schema suite passed all 78 checks, and all 20 shared architecture boundaries passed. The verification source includes the staged body-import callback correction at `fcfb7c68a7ba049955aff0653e29e2b0ea5bb5dc`.

The shared checks use the repository Gradle wrapper with the local Android SDK and JDK 17. The storage suite exercises the JDBC implementation against production schemas and synthetic fixtures.

```sh
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest :sharedHealth:jvmTest :sharedStorage:jvmTest --tests '*JdbcActivityRepositoryTest'
```

Run the Android classes `SharedHealthCoordinatorTest`, `HealthConnectGatewayTest`, `CoachSnapshotReaderTest`, `ActivityHistoryReadinessTest`, `SharedAppleHealthGatewayTest` and `SharedRunningEvidenceCoordinatorTest`. The runner accepts `healthDelayBenchmark=true` for the two real-delay samples and `healthVisualEvidence=true` to save the four history screenshots. Normal runs use controllable barriers and skip the screenshots.

The draft [PR checks](https://github.com/mmwiza1/Race-day-dreams/pull/60/checks) provide Android API 35 and Apple coverage. The complete device matrix, canonical captures and 0.21 upgrade measurements remain release work for Part 4E. Part 4C does not establish physical-device latency or a percentile estimate from single samples. The [acceptance plan](ACCEPTANCE_TEST_PLAN.md) describes the Galaxy S24 procedure and separates publication timing from provider, transaction and display timing.
