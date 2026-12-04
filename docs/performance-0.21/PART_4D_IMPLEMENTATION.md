# 0.21 Part 4D — Local application performance

Part 4D starts from accepted Part 4C `647f5e2c420dd13ac7b631484efa0f40d5e1113e` on `feature/0.21-performance`, [draft PR #60](https://github.com/mmwiza1/Race-day-dreams/pull/60). The release comparison remains published 0.20.0-test1 / 33 at `e1f8a020b4a35f1ab7935ed9cbbc6cfcfd362406`.

## Production boundary

The shared application root gives the serial snapshot reader a read-only SQLite projection for activity summaries, actual strength sessions and running plan versions. Each refresh queries committed rows. It reuses decoded objects only when the complete SQL row matches, including annotations and the joined planned-workout association. The current plan pointer is read in the same transaction as its versions. The current version shares the decoded plan already present in history. If a workout, plan or annotation changes, only affected rows need decoding. The existing command runner still publishes one authoritative snapshot after local writes.

The snapshot remembers one generation per collection, with a ceiling of 4,096 rows and 1,000,000 text characters per collection. A larger collection uses the normal decode and clears its retained generation. Cache lifetime follows the application reader. Matching uses structural equality of SQL values without timestamps or lossy hashes. Committed changes from legacy Android writers, the recording service, provider synchronisation, iOS writers, backup restore and reset are therefore visible without requiring each writer to send an invalidation event. New snapshots read results, manual baseline inputs, proposals, responses and other supporting inputs normally. Derived coaching and readiness still run with fresh dates and inputs. Strength Today reuses the time-independent PB progression for exactly equal actual sessions. Its future-workout, 28-day PB and week filters still use the current time. The PB memo retains at most one input and result of 4,096 entries each. Each reader pass shares its date, assessments, manual-baseline timestamp and workout decisions.

The existing 28-day, 12-activity and 60,000-point limits for coaching detail still apply. The SQLite reader calculates the recent sample counts in one grouped query and still reads selected points in bounded pages. It takes the counts and details from one transaction. Raw recording points are neither memoised nor attached to rows outside the existing coaching window. History pagination, single-activity detail and the provider-only reconciliation query retain their separate paths.

## Deliberate scope decisions

- Preserve the exact analytics, historical set selection and calculation functions. Progress, shoe and strength charts already key their projections to underlying values. The previous benchmark did not establish a dashboard arithmetic bottleneck, and the 30-row history query was already bounded and inexpensive.
- Keep existing view-model lifetimes and one read-model publication boundary. Cold start still constructs the populated coaching projection, and this work does not split it into staged screens. Cached-first presentation and the Android foreground provider coordinator retain the independent Part 4C paths.
- Keep existing drafts and historical gym entry. The final save benefits from reading unchanged running and plan rows without decoding them again. Part 4D does not claim that a draft save, a Compose redraw or a physical Android or iOS frame is faster without evidence.
- Retain explicit HealthKit import, existing recording and permission behaviour, and the published package and version. The stored schema, backup formats and provider change protocol are unchanged.

## Focused regression results

- Passed 700 shared domain, 26 shared health and 698 shared storage JVM tests. The retained Java coaching and strength suites, 78 SQL schema tests, all 20 shared migration boundaries and 24 draft-coverage checks passed.
- Both Android APKs built. The API 28 suite passed 54 targeted tests with the opt-in Android snapshot fixtures and delayed-provider cases enabled. It exercised the activity and strength evidence paths, state equality with and without reuse, app-root storage off the main dispatcher, retention of optional proposals, stale replacement, Health Connect work counts and shared explicit Apple imports with test data.
- The first draft Apple compile exposed JVM-specific date arithmetic in the new shared rollover test. The test now creates the same instants through the shared time API. The assertions and production source are unchanged by that correction.
- The complete Android and Apple gates for release, physical-device health timing, measured navigation budgets and physical accessibility remain for later verification. [Draft CI](https://github.com/mmwiza1/Race-day-dreams/pull/60/checks)

## Source and verification

- [Shared reader and projection lifetime](../../sharedUi/src/commonMain/kotlin/org/racedaydreams/coach/application/SharedCoachSnapshotReader.kt) · [SQLite snapshot projection](../../sharedStorage/src/commonMain/kotlin/org/racedaydreams/storage/SqliteCoachSnapshotReads.kt) · [Recent detail bounds](../../sharedStorage/src/commonMain/kotlin/org/racedaydreams/storage/SqliteActivities.kt)
- [Exact-row, ownership and date regression tests](../../sharedStorage/src/jvmTest/kotlin/org/racedaydreams/storage/SqliteCoachSnapshotReadsTest.kt) · [Android snapshot equality tests](../../app/src/androidTest/java/org/racedaydreams/coach/CoachSnapshotReaderTest.kt) · [Strength cutoff tests](../../sharedDomain/src/commonTest/kotlin/org/racedaydreams/domain/PresentationProjectionContractTest.kt)
- [Benchmark results and verification](PART_4D_BENCHMARK_RESULTS.md) · [Acceptance plan](ACCEPTANCE_TEST_PLAN.md)
