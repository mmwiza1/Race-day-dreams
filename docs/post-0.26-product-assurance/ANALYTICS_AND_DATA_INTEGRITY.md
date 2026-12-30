# Analytics and data integrity (checkpoint A3)

Baseline: published 0.26.0-test1 / 39 source (`3ac6a252`). Every result below states how it was obtained, using the execution classes in `AUDIT_SCOPE_AND_METHODOLOGY.md`. Everything here ran on desktop JVM with synthetic fixtures; no owner data was used.

## 1. Summary

| Area | Result | Class |
|---|---|---|
| Strength analytics agreement (Today, Strength, Progress) | Hand-calculated fixture matched on every screen path | Domain |
| Warm-up exclusion, drop stages, unilateral volume | Correct as documented | Domain |
| Local-week assignment across time zones | Correct (session at 00:30 Monday UTC+02 counts in the local week) | Domain |
| Existing analytics regression suites | 893 sharedDomain tests pass, including `Analytics025Test` and `Analytics8FTest` | Domain |
| Backup restore: 600 corrupted files | 0 cases changed data after a failure; integrity check ok; 0 foreign-key violations | Persistence |
| Backup restore: renamed optional keys | 18 of 100 accepted, with the renamed optional field dropped | Persistence |
| Schema version | 20, unchanged since 0.25 | Source |
| Implausible imported summaries (H22-09) | Still counted in weekly distance | Source |
| Running dashboard on 5 years (1,872 records) | 3.3 ms; matches the reference weekly totals | Domain |

No High or Critical analytics or data-integrity defect was found.

## 2. Strength analytics fixture

**Evidence:** `sharedDomain/src/jvmTest/kotlin/org/racedaydreams/audit/Audit026AnalyticsFixtureTest.kt` and `evidence/analytics-fixture.txt`. I wrote the expected values by hand before running.

| Session | Content | Expected | Observed |
|---|---|---|---|
| s1, Mon wk 1 | Bench: 2 warm-ups (40×5, 60×3), then 3 × 5 @ 80 kg total | 3 working sets, 1,200 kg; warm-ups excluded | Matches |
| s2, Thu wk 1 | One-arm dumbbell row: 2 × 10 each side @ 20 kg (single dumbbell) | 2 sets, 20 kg × 20 reps × 2 = 800 kg, not doubled to 40 kg | Matches |
| s3, Mon wk 2 00:30 local, UTC+02 (Sun 22:30 UTC) | Bench 85 × 5, then a drop stage 60 × 8 | Local week 2; 1 working set and 1 drop stage; 425 + 480 = 905 kg | Matches |

Totals across paths:

| Figure | StrengthReport (Progress) | DashboardAnalytics (Strength) | StrengthTodaySummary (Today) |
|---|---|---|---|
| Workouts | 3 | 3 | 1 this week (correct for week 2) |
| Working sets | 6 | 6 (5 + 1 by week) | – |
| Volume | 2,905 kg | 2,000 + 905 by week | – |
| New records | 1 (85 kg; first-week 80 kg is the starting record) | 1 | 1 recent PB exercise |

Drop stages count toward volume but not toward working sets. This matches the 0.25 convention (`ANALYTICAL_CONVENTIONS`). The audit found no disagreement between screens.

## 3. Running analytics

- `DashboardHistoryPerformanceTest` (re-run) compares the linear weekly totals with the earlier quadratic reference implementation at 1, 3 and 5 years with duplicates present (another app's copy, a manual duplicate, a second run the same day, a run without distance). The totals are identical. Timings are in `evidence/running-dashboard-benchmark.txt`.
- Separate warm-up mileage (2 km plus a 21.1 km half marathon counted as 23.1 km weekly, with the race result kept at 21.1 km) is covered by `PreparationEngine026Test` (asserts 23,100 m weekly and a 21,100 m race), which still passes in the baseline run.
- **H22-09 (carried forward, Low): implausible provider summaries are still counted.** `PhysicalRunSessions.counted` and `RecordingEvidence.countsDistance` (`RecordingQuality.kt:186–192`) filter on evidence quality, not on pace. So an imported summary such as 100 km in 10 minutes would count toward weekly distance. `ComparableRuns.plausible` (100–3600 ms/m) protects comparisons, and live recording rejects jumps above 12 m/s (`SampleSeries.kt:74`, `RunMetricsEngine.kt:354`). I verified this through source inspection only and did not run a probe. It is tracked as **PA26-017** (Unverified concern, Low): the previous deferral stands and no new evidence raises the severity.

## 4. Persistence and backup

### 4.1 Corrupted-backup fuzzing

**Evidence:** `sharedStorage/src/jvmTest/kotlin/org/racedaydreams/storage/audit/Audit026BackupFuzzTest.kt` and `evidence/backup-fuzz.txt`.

The test builds a real populated database, encodes a real complete backup, then tries to restore 600 corrupted copies into a second populated database:

| Corruption | Cases | Outcome |
|---|---|---|
| Truncation at a random byte | 200 | All rejected |
| Three random byte flips | 200 | All rejected (UTF-8 or JSON errors) |
| One JSON key renamed | 100 | 82 rejected; **18 accepted** |
| One number replaced with −99,999,999,999 | 100 | All rejected (value validation) |

After every rejection the target database was byte-for-byte unchanged (`changed_after_failure=0`). `PRAGMA integrity_check` returned `ok` and there were no foreign-key violations.

The 18 accepted files all renamed an **optional** field: `startOffset`, `movingTime`, `manualBaseline`, `manualBaselineRecordedAt`, `distanceMetres`, `unit`, `rpe`, `profile`, `draft`, `current`, `cadence` or `averageHeartRate`. The restore treated the renamed field as absent, so the value was silently dropped. Two renames of required containers produced the wrong exception type (`IllegalStateException` for `rows`, `NoSuchElementException` for `settings`), but they were still rejected safely.

**Interpretation.** Backups carry no checksum or content-integrity marker, so a hand-edited or partly corrupted file that is still valid JSON can restore with less data than it held. The app does not create such files itself. Real truncation and bit-rot are rejected. This is **PA26-015** (Data integrity, Low, theoretical; confidence High for the behaviour, Low for real-world likelihood).

### 4.2 Version compatibility

- Envelopes from a newer version are rejected before any database access (`ApplicationBackupRestoreRepositoryContract`, passing).
- Restoring a 0.26 backup that contains `ROWER` into 0.25 is documented as unsupported (9G). This audit did not install 0.25, so whether 0.25 rejects the file rather than silently dropping the rower preference is **unverified here**. 9G did verify a real backup produced by the published 0.25 APK restoring into 0.26.

### 4.3 Transactions and repeated saves

These were confirmed through source and existing tests, not re-executed:

- Activity upsert and strength programming commands run inside single transactions (`SqliteActivities`, `SqliteStrengthProgramming`; `StrengthProgrammingCommandsContract.decisionAndPointerFailuresRollBackNewVersionsAndChildren`).
- Repeated save presses are guarded by a `busy` state in the shared forms (for example `SharedBouldering.kt`, `SharedShoesScreen.kt`). A rapid double-tap was not executed in UI here.
- Restore replaces every section together inside one transaction and refuses to replace an active or recoverable run or gym state (`allApplicationSectionsReplaceTogether…`, `activePausedAndRecoverableRunOrGymStatesCannotBeReplaced`).

## 5. Time zones and dates

- Strength: the local date comes from the stored offset (fixture s3 above, Domain).
- Running: `ActivityLocalDatingTest` and `HistoryPoliciesTest` pass in the baseline run.
- The reminder receiver handles `TIME_SET` and `TIMEZONE_CHANGED` (manifest), confirmed through source.
- A device time-zone change during a live recording was **not executable** here (no emulator). The recording engine stores per-fix offsets (Source).

## 6. Findings from this area

| ID | Title | Class | Severity |
|---|---|---|---|
| PA26-015 | Backups have no integrity check; a renamed optional key restores with the field dropped | Data integrity | Low |
| PA26-017 | Implausible imported run summaries still count toward weekly distance (H22-09) | Unverified concern | Low |

Full records are in `FINDINGS_REGISTER.md`.
