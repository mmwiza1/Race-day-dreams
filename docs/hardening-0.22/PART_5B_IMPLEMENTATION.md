# 0.22 Part 5B — data integrity and error recovery

Baseline `6b4ec8526a0f9d864d0cf820671ad8b694177f7f` on `feature/0.22-hardening`. Production main and the published signed 0.21.0-test1 / 34 baseline are `28a75779f7be9ee67a305a52d5e372171216d79a`. Part 5B covers the authorized fixes and explicitly scoped persistence investigations only.

## H22-01 — recorded activity dates

Part 5A reproduced a Monday 00:30 recording in UTC+10 that appeared on Sunday in Progress on a UTC−8 device. Calendar dates runs using the complete activity; Dashboard, Trends and Home reduced the record to the instant before dating it. Those projections now use `ActivityDates.localDate(record, fallback)` and the existing placeholder rule. Weekly aggregation, trend charts and their drill-downs, and Home's week strip date the selected physical-run record consistently. Device-zone projection is still the fallback for unknown offsets, including legacy RDD/GPX Z and offset-less HealthKit. Explicit UTC from a provider remains UTC. The explicit-display-zone JVM compatibility API retains its semantics; production shared views use the record-aware path.

The tests cover the original imported travel case, weekly and recent summaries, positive and negative offsets, explicit UTC, unknown and placeholder offsets, travel across the year boundary, and timezone changes. Existing DST, calendar and coaching tests remain in the gate. There is no storage rewrite and no change to workout prescriptions, race forecasts or weekly coaching policies.

## H22-03 — original build-up duration

The feasibility reason now says “Your original plan allows … before race day.” It still uses the original plan start and race date with the same threshold. The domain safety test keeps the original rating assertions. The Android Plan-screen case opens the reason on the original date and then moves the viewing date two weeks forward at 200% text in dark mode. Existing thresholds, ratings, alternates, forecasts and plan generation are unchanged.

## H22-04 — repeated treadmill save

The unchanged application with a temporary instrumentation probe reproduced two saves on API 28. The probe invoked the visible Compose Save accessibility action twice on one UI turn, before the screen could redraw. Both handlers entered the real application command runner. The test received two completion callbacks. The synthetic SQLite file contained two different manual IDs, both 5,100 m and 33:30, with no samples and no PB rows. Existing same-writer rules count those two runs separately, so a single logical entry supplied two coaching observations and 10.2 km of mileage. The test host remained on the form to observe callbacks; real navigation cannot retract the queued write.

The shared completion form now guards the input synchronously and saves a separate attempt ID alongside its existing form fields. The coordinator looks for that ID while holding the existing command boundary before the planned-workout check or write. A saved attempt opens the existing manual record, even if a previous snapshot or navigation callback failed. It does not recompute the finish time or rewrite notes, shoes or links. A fresh form or deliberately separate attempt has its own ID. No schema, content-based deduplication or provider grouping change. The app still preserves planned completion guards for independent submissions.

The Android regression uses the same visible action, deliberately fails first result delivery and restores the Compose instance before retrying. It also checks model evidence and an imported provider copy. The coordinator regression fails the post-write snapshot, edits the stored annotation, retries and verifies the unchanged committed result. A new ID produces a second legitimate identical workout.

## H22-05 — Apple finalisation cancellation

The new Kotlin/Native test uses the real Apple SQLite database and `SqliteRecordingStageRepository` through a held IO dispatcher. It cancels just before dispatch and again after the durable time-only commit and before result delivery, then replays finalisation. This directly exercises Native coroutine and SQLite handoff behaviour. It cannot alone establish what the active `AppleRunRecorder` or screen displays after a navigation cancellation. The existing Apple simulator workout suite covers recording, saved route and interrupted-session UI under real UI navigation. Active finish cancellation, repeated navigation during a commit and diagnostic failure remain separate cases if a controlled active-workflow reproduction is unavailable. No Apple recorder production change is made based solely on a component probe.

## H22-10 — related storage and failure boundaries

The existing SQLite tests remain in scope. In particular `SharedRunningEvidenceCoordinatorTest` aborts planned feedback inside the transaction and asserts that activity, response and feedback all roll back, with the original plan retained. Backup/restore, Health Connect scope/replay, and recording quality tests remain unchanged. No schema, provider eligibility, destructive-confirmation, interrupted time-only or GPS calculation change is included.

## Verification

Part 5B local shared JVM gate passed 702 domain, 26 health, and 698 storage tests. This includes the mixed date fixtures and existing coaching, backup, recording quality and duplicate evidence suites. The initial changed weekly fixture grouped two observations of the same physical run; the fixture now measures each separately and tests both explicit-source and fallback behaviour. Android and Apple results are recorded per platform below after execution.


## Implementation commits

- `a36a1c624e96d39ed4fb69fc6b3bd813d5a69761` — H22-01, H22-03 and their shared/Android tests.
- `4de4cc0efb39b4e4e7efc716c4706b93c5e8fdf6` — Apple Native SQLite cancellation test.
- `1046aa2fd33decf71ea7fabebd8a081e6ef120c0` — H22-04 and Android regressions.
