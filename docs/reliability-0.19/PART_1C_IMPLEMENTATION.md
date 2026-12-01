# Part 1C · Recording quality, data integrity and final GPS hardening

**Scope.** Branch `feature/0.19-running-reliability`, from `52b2172904732618b42625fc05b41bd6800dc64b`.

**Commits:**
- [`9736e2f6`](https://github.com/mmwiza1/Race-day-dreams/commit/9736e2f6): implementation;
- [`4ca50bf2`](https://github.com/mmwiza1/Race-day-dreams/commit/4ca50bf2): Android instrumentation, iOS contract and wording;
- the documentation commit that adds this file.

**Status.** Implemented and verified in code, on an API 28 emulator and on shared JVM tests. iOS
verification is in CI (section 9). GPS reliability in real use is **not** proven: that needs the
owner's run (section 11). Nothing has been merged to main, the version is unchanged and nothing is
published. Stop for owner review before Part 1D or Part 2.

## 1. Summary of changes

| Area | Change |
|---|---|
| Live coaching (3A) | `Status.coachingMetres()` is distance observed live. Workout steps, splits and race cues use it. A late batch adds to the saved route but never moves the workout cursor or replays a cue. Thresholds it crosses are marked as passed, so later fresh evidence cannot release them. A `LATE_DISTANCE` event marks step evidence as not reliable. |
| Finish (3B) | `RunMetricsEngine.finishAt(time)` sets the finish boundary. Android API 31+ calls `LocationManager.requestFlush` and waits at most 3 s. Older versions continue immediately. Fixes observed before Finish are kept; later ones are rejected as `GPS_FIX_AFTER_FINISH`. A repeated Finish does nothing, and the store saves a session exactly once. |
| Pause (3C) | Late fixes observed before a pause and delivered while paused stay in their segment (from 1B). A fix observed before a resume that is already committed is rejected as `GPS_FIX_BEFORE_RESUME`: it is not reconstructed. Movement observed during a manual pause never counts. |
| Lifecycle (3D) | A failed provider registration is fenced and removed (`removeUpdates`) before falling back, so no orphaned listener can feed the fallback. The notification reads "Recording · no GPS signal" during sustained loss (no usable fix for over 15 s). It is posted once per change with `setOnlyAlertOnce`. Native GPS remains the default. There is no restart loop and no Play services. |
| Quality model (4) | `RecordingQuality` (Measured, Partial, Time only) is assessed once at finish, on Android and in the shared (iOS) finalisation, and stored with the activity. "Legacy" means a native run saved before Part 1C. Imports are never assessed. |
| Eligibility (5) | Partial and Time-only runs have **no counted distance**. The observed distance stays in the quality record and the samples. `SampleSeries` refuses their samples. A shared policy (`RecordingEvidence`) answers what counts. |
| Reconciliation (6) | An incomplete native run never wins duplicate selection by source priority. The counted import keeps the native run's workout and shoe links. The existing comparison choices stay reversible. |
| Time only (7) | Explicit "Save as time-only run" on the live screen (both platforms) and on Android recovery. Refused without that choice. |
| UX (8) | A summary notice states the facts observed. Comparison rows name "Incomplete GPS · N km observed" and "Time only". The 1B readiness card and Battery Saver warning are unchanged. |
| Storage (9) | Additive, optional `recordingQuality` object in the activity JSON (Android `FeatureJson`, shared `ActivityJson`). No schema migration. |
| Removed | The Part 1B sample-derived `RecordingCoverage` check (it reclassified imports) and the 30 min/km pace suppression. |

## 2. Part 1B residual defects corrected

1. **Historical cues and cursor.** Late distance could complete distance steps, announce splits and
   trigger race cues. These now use live distance only (shared, so Android and iOS both). Tests:
   `RecordingQualityTest.aLateBatchNeverReplays…` and `…delayedDistanceNeverMovesTheWorkoutCursor…`.
2. **Pending observations at Finish.** Finish stopped location at once. It now sets a boundary and
   flushes, bounded to 3 s.
3. **Unclear pause-boundary rejection.** It is now `GPS_FIX_BEFORE_RESUME`.
4. **Orphan on failed registration.** The failed listener is removed before fallback.
5. **Notification silent during loss.** It now shows the loss, once per change.
6. **Short-run tolerance.** The unconditional 120 s tolerance is gone: a five-minute run now
   tolerates 30 s.
7. **Imports judged by native assumptions.** Imports are no longer judged by native-recording
   assumptions.
8. **Slow activities hidden.** Valid slow activities were hidden by the 30 min/km rule; they are now
   shown.
9. **Test regression from 1B.** `RunRecordingStoreTest` asserted the old late-fix rejection. It
   failed once instrumentation was run here and is corrected.

## 3. Quality definitions and thresholds

All times are active (moving) time. Paused intervals, taken from the recorded `PAUSE` and `RESUME`
events, are neither covered nor uncovered.

| Quantity | Definition |
|---|---|
| Acquisition | Active time from start to the first fix. Stored separately and never shown as recorded distance. |
| Covered | Sum of intervals between consecutive fixes of one segment. The engine never joins fixes more than 15 s apart. |
| Gaps | Intervals that start a new segment, plus the trailing span from the last fix to Finish (or to the last checkpoint for a recovered run). |
| Uncovered | Gaps plus acquisition beyond the 60 s grace. |

| Level | Rule | Rationale |
|---|---|---|
| Time only | Fewer than 2 fixes, **or** covered < 30 s **and** covered < half the run | No usable route. A fully covered 10 s recording is still measured. |
| Partial | Uncovered > allowance, **or** any single gap (or acquisition excess) > 120 s | Allowance is 5% of active time, clamped to 30–300 s. A 5-minute run tolerates 30 s, not 2 minutes. An hour tolerates 3 minutes in short gaps. 120 s at running pace is about 300–400 m, material at any length. |
| Measured | Otherwise | — |

Further notes:
- **Acquisition grace (60 s).** It covers a normal satellite cold start while the runner stands
  still. Beyond it the runner may be moving, so the excess is uncovered.
- **Pace is never an input.** A continuous 15 min/km walk is measured, and a fast run with gaps is
  partial.
- **Late but valid observations count as covered.** They are judged by observation time, so a
  ten-minute batch that fills a silence leaves the run measured.
- **Interrupted or recovered runs** carry `interrupted = true`. Their unknown tail after the last
  checkpoint is not invented; the span from the last fix to the checkpoint counts as uncovered.

Boundary tests are in `RecordingQualityTest`:
- 30 s versus 31 s on a 5-minute run;
- 177 s versus 236 s of short gaps in an hour;
- a single gap of 119 s versus 121 s;
- acquisition of 50 s versus 3 minutes;
- a 3-minute trailing gap;
- pauses;
- time-only edges;
- slow walking;
- the 30 November shape;
- a late batch that fills the silence.

## 4. Downstream eligibility matrix

The mechanism is the same for every consumer: a Partial or Time-only run has `distanceMetres = null`.
Every consumer below already treats null as unknown, not zero. Sample-based consumers go through
`SampleSeries`, which refuses limited runs. The rows marked † needed an explicit change.

| Consumer | Partial / Time only | Mechanism |
|---|---|---|
| Weekly, monthly and annual mileage, dashboards | Counted as a run; distance unknown | `RecordedWeekAggregation` counts unknowns; dashboards skip null |
| Shoe mileage | No distance added; the run still counts as a use | `ShoeMileage` skips null |
| Personal bests (rolling) | None | `SampleSeries` refuses limited runs † |
| Splits, durability, milestones | None | `SampleSeries` † |
| Distance achievements and milestones | None | null distance |
| Performance trends | Excluded | null distance |
| Running baseline | Week distance becomes unknown | `BaselineEngine` marks the week as missing distance |
| Block reassessment (adaptive coaching) | Week distance unknown, not lower | `BlockReassessment` † |
| Weekly coaching ("shortened" runs) | Not judged shortened | null distance |
| Distance-based workout completion | Not inferred from missing distance; judged by time where planned | `RunScoreEngine` † |
| Step evidence (pace adherence) | Not reliable | Android `SupportStore` and shared finalisation † (also any `LATE_DISTANCE`) |
| Race prediction | Excluded | null distance; rolling results come from `SampleSeries` |
| Comparable runs | Excluded | `ComparableRuns.plausible` † |
| Run Analysis distance and pace scores | Not scored | `RunScoreEngine` † |
| Health Connect write-back | Session only, no distance record | `RecordedRunWriter` skips null (no change needed) |
| HealthKit write-back | Not applicable: iOS does not write back | — |
| Dream Routes progress | No distance added | finalisation † |

Duration (elapsed and moving) always counts: run counts, training time and consistency.

## 5. Reconciliation

- **Grouping is unchanged.** The existing `PhysicalRunSessions` grouping (different sources
  overlapping at least 50%) is used as is.
- **Preference.** A limited native run is now ranked after any complete record (†). When an import
  is counted automatically instead, the native run's `plannedWorkoutId` and `shoeId` are carried
  over, as already happened after an explicit choice.
- **Both records are retained.** The native route stays on the native record.
- **Choices.**
  - **Count the native run:** the athlete can choose it with the existing "Count this run". It then
    counts as duration only.
  - **Undo:** "Use automatic selection" removes the choice.
  - **Source shown:** the existing comparison card shows the counted source.
  - **Row label:** a limited row now reads "Incomplete GPS · N km observed" or "Time only".
- **Not inferred.**
  - Interval completion comes only from the native session's own execution events, never from an
    import's totals.
  - GPS-based PBs come only from measured samples.
- **Platforms.** Android uses Health Connect; iOS uses the same shared code (`SharedRunComparison`).

## 6. Storage, migration, backup and rollback

- **No schema change.** `recordingQuality` is an optional key in the activity payload JSON, written
  only for native runs saved from Part 1C on. Activity payloads travel in the normal backup, the
  complete backup and raw-detail retention, so the decision survives sample pruning, export and
  restore. Verified by `RecordingQualityStorageContract` (JVM and iOS) and
  `RecordingQualityAndroidTest`.
- **Rebuilds.** Every Android rebuild of an activity (notes, RPE, shoe, workout links, sample
  pruning) now carries the field. Shared code uses `copy`.
- **Older versions and downgrade.** Android blocks installing a lower version code over a newer
  one. The realistic path is restoring a 0.19 backup into 0.18:
  - 0.18 ignores the unknown key;
  - because partial and time-only runs were saved **without a distance**, 0.18 still cannot count
    their mileage, pace, PBs or achievements;
  - **limitation:** 0.18 would rebuild samples for a partial run and could derive rolling efforts
    from its genuinely continuous segments.
- **No mass rescoring.** Historical activities are unchanged; native ones read as Legacy.
- **Rollback.** Revert `4ca50bf2` and `9736e2f6`. Saved partial and time-only runs keep a null
  distance, which is safe. Their observed distance remains in the raw recording tables.

## 7. Files

**Shared domain.**
- New: `activity/RecordingQuality.kt` (model, assessor, `RecordingEvidence` policy).
- Changed: `ActivityRecord`, `SampleSeries`, `PhysicalRunSessions`, `ComparableRuns`,
  `RunScoreEngine`, `BlockReassessment`, `RunMetricsEngine`, `RecordingTimeline`,
  `RecordingCueCoordinator`, `WorkoutExecutionCoordinator`.

**Shared storage and UI.**
- Storage: `ActivityJson`, `SqliteActivities`, `SqliteRecordingFinalisation`.
- UI: `SharedRecordedRunSummary`, `SharedActiveRunPanel`, `SharedRunComparison`,
  `SharedRecordingSessionCoordinator`, `SqliteRecordingStageRepository`, `AppleRunRecorder`,
  `AppleRecordingScreen`.

**Android.**
- Data: `FeatureJson`, `RecordingStore`, `SqliteActivityRepository`, `SupportStore`.
- Recording: `LocationSource`, `RecordingSessionCoordinator`, `RunRecordingService`.
- Screens: `RecordingScreen`.

## 8. Tests and results

| Suite | Result |
|---|---|
| `:sharedDomain:jvmTest` | 656 passed (new `RecordingQualityTest`, 19 tests; updated `LateEvidenceReplayTest` and `RecordingMetricsContractTest` to the more specific behaviour) |
| `:sharedStorage:jvmTest` | 692 passed (new `RecordingQualityStorageContract`, 4 tests) |
| `:sharedUi:testDebugUnitTest` | 44 passed (new presentation and time-only tests) |
| `:domain:test` | all suites passed, `GpsReliabilityTestSuite` 46,316 checks |
| Formatting check | passed |

**Android instrumentation, API 28 emulator (no hardware acceleration), on the final build.**
- Final build, 39 tests passed:
  - `RecordingQualityAndroidTest`;
  - `RunRecordingStoreTest`;
  - `RecordingSessionCoordinatorTest`;
  - `AppPrivacyTest`;
  - `LiveRunningRefinementTest`;
  - `ActivityHistoryReadinessTest`.
- Earlier in this checkpoint, 92 recording and storage tests also passed:
  - `RecordingCoordinationStoreTest`, `DetailRetentionRepositoryTest`,
    `RecordingInventoryRepositoryTest`;
  - `SharedActivityCodecTest`, `SharedActivityRepositoryTest`, `SharedDetailRetentionArchiveTest`,
    `SharedShoeCodecTest`;
  - `BackupManagerTest`, `LiveCoachStoreTest`;
  - `RecordingDiagnosticsTest`;
  - `LiveRunReviewTest`, `RecordedWorkoutPresentationTest`, `SharedShoeHistoryCardTest`,
    `SharedHealthCoordinatorTest`, `Release08StoreTest`.

**`RecordingAvailabilityTest`** fails on this emulator: the first-run page is shown instead of
Today. It fails identically on the Part 1A baseline `c7b2e9cc`, built and run here, so it is
pre-existing and environmental rather than caused by 1B or 1C. It is left unchanged for CI to
confirm.

**Coverage of the section 10 list:**

| Area | Where tested |
|---|---|
| 25 Nov delayed delivery | `LateEvidenceReplayTest`, quality "late batch fills the silence" |
| 30 Nov starvation | Replay, assessor, storage, Android |
| Coaching separation | Shared; iOS uses the same coordinators |
| Pause, resume and finish boundaries | `RecordingQualityTest` |
| Pending batch finalisation | Engine boundary, plus the Android flush path on API 28 |
| Short and slow runs, gaps, all four classes | `RecordingQualityTest` |
| Raw retention | `RecordingQualityAndroidTest` |
| Backup JSON round-trip | Android and shared |
| Eligibility categories | Mechanism tests (PB, splits, shoes, comparisons, sessions); null handling is existing behaviour |
| Reconciliation and undo | `RecordingQualityTest` |
| Provider fallback and cleanup | `RecordingQualityAndroidTest` (fallback on API 28); orphan removal by code review |
| API 28 | The emulator above |

**Not executed locally.**
- iOS: Kotlin/Native and Xcode are unavailable on Linux.
- Android API 31+ flush on a real provider.

## 9. CI triggered and why

- **One manual run** of "Shared Android and iOS checks" (`multiplatform.yml`, `workflow_dispatch`)
  on `4ca50bf2`, because iOS cannot be compiled or tested here:
  [run 46674568745](https://github.com/mmwiza1/Race-day-dreams/actions/runs/46674568745).
- **What it covers:**
  - shared Kotlin/Native tests, including the new iOS storage contract;
  - the Compose framework link;
  - shared UI iOS tests;
  - the simulator app build and iOS UI tests;
  - the focused Android shared job with lint.
- **What was not run:** no PR, no full Android matrix and no screenshot regeneration.
- **Result.** The first run (46674568745, on `4ca50bf2`) failed on two test-only issues:
  - `RecordingQualityTest` used the JVM-only `LocalDate.of`, which does not compile on Kotlin/Native;
  - the new Android test class was missing from `RDD_FOCUSED_CLASSES`.
- **Fix.** Both were fixed in
  [`4c31465e`](https://github.com/mmwiza1/Race-day-dreams/commit/4c31465e). The re-run,
  [46678548517](https://github.com/mmwiza1/Race-day-dreams/actions/runs/46678548517), **passed**:
  - **android-shared:** the JVM and domain suites, the schema and backup protections, the app and
    instrumentation build, lint and the focused emulator gate. The gate includes
    `RecordingQualityAndroidTest`, and `RecordingAvailabilityTest` passed there, which confirms its
    local failure is specific to this emulator;
  - **apple-shared:** the shared Kotlin/Native tests (including `AppleRecordingQualityStorageTest`),
    the framework link, the shared UI iOS tests, the simulator app build and the iOS UI suite;
  - **apple-device:** skipped, because it was not requested.

## 10. Known limitations

- **Late distance is lost to live coaching.** A distance step can run longer than planned after a
  late batch: the cursor waits for live distance rather than guessing which step the delayed
  distance belongs to. Step evidence is then marked not reliable.
- **Weekly coaching's "hold volume" figure** sums known distances only. With a partial run in the
  window it is lower, which errs towards caution.
- **iOS has no flush.** Core Location has no equivalent; the boundary still prevents extension.
- **Admitting pre-pause fixes after a resume** would need reordering committed segments, so they are
  rejected with a reason.
- **Older app versions:** see section 6.

## 11. Physical acceptance (staged)

**Initial run (owner's normal routine).**
- **Set-up:**
  - Galaxy S24 on Android 17, with this build;
  - phone locked in a pocket, normal outdoor run;
  - Samsung Health recording at the same time;
  - Battery Saver off;
  - Race Day Dreams battery exemption allowed;
  - native GPS.
- **Afterwards:** export diagnostics. Compare:
  - distance against Samsung Health;
  - callback continuity (heartbeat `sinceCallbackMillis`);
  - the longest GPS gap;
  - the quality level saved;
  - wake-lock continuity (no `wake_lock_expired`);
  - the recorded power state (`saver`, `locationSaver`, `screen`, `idle`);
  - battery use;
  - training history (the run counted once, and the duplicate with Samsung Health handled).

**Then.**
- If satisfactory, validate during ordinary use.
- If it still fails, use the heartbeat and process-exit evidence to choose the smallest follow-up,
  including trying the platform fused provider (Settings › Diagnostics).
- **Staged later:**
  - longer runs, Battery Saver on, other manufacturers;
  - iPhone background with Low Power Mode;
  - permission changes, recovery.

GPS reliability is not claimed fixed until this evidence exists.

## 12. Test build delivery (proposal, not implemented)

**Blocker.**
- Release signing runs only on pushes to main and version tags (`android.yml`
  `publish-test-release`).
- Pull-request and branch builds produce debug-signed or unsigned APKs. The owner's installed app
  is signed with the release key, so installing those would fail without uninstalling first, and
  uninstalling deletes training history.

**Proposed smallest mechanism, for owner approval.**
1. Add a manual `workflow_dispatch` job, "owner test candidate", restricted to this repository's
   branches and to the owner as actor.
2. Protect it with a GitHub environment that requires the owner's approval before the signing
   secrets are exposed. Branch code runs with the release key, so this approval is the safeguard.
3. Build the non-debuggable release APK from the branch with a **test version**, for example
   `0.19.0-test0`, version code 32, so it installs over 31 and keeps all data. The next published
   build must then use 33 or higher.
4. Sign it with the existing release key; the verified fingerprint check is unchanged.
5. Upload it only as a private workflow artifact, never to the `development` release, the update
   manifest or main.

**Alternative.** Merge to main after review to obtain a published 0.19 test build. That is not
authorised at this checkpoint.

## 13. Part 1D and Part 2

Not started. Excluded per the brief:
- programme scheduling and coaching intelligence;
- Health Connect performance;
- iOS floating tab navigation;
- strength logging;
- unrelated audit items.
