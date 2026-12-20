# 0.27 remediation register

Draft PR [#79](https://github.com/mmwiza1/Race-day-dreams/pull/79), branch
`feature/0.27-core-functionality-correctness`. Original registers are preserved in the audit
branches (`audit/post-0.26-interactive-product-review` for UX26, `audit/post-0.26-product-assurance`
for PA26) and draft PRs #72 and #73.

Statuses follow the 0.27 brief. Nothing is marked closed: every finding still needs final release
CI, and the ones marked below need physical-device acceptance.

"Executed" means the test ran locally in this session: JVM, or the API 28 emulator (software
acceleration, no KVM). iOS code was not compiled here (Linux container); see
[IMPLEMENTATION_REPORT.md § iOS limitations](IMPLEMENTATION_REPORT.md#ios-compilation-and-execution-limitations).

| ID | Original severity | Status | Platforms |
| --- | --- | --- | --- |
| UX26-001 | High | Implementation complete, platform validation outstanding | Shared (Android executed, iOS uncompiled) |
| PA26-025 | High | Confirmed and resolved (shared domain); release CI outstanding | Shared |
| UX26-002 | Medium | Implementation complete, platform validation outstanding | Android executed, iOS uncompiled |
| UX26-030 | Medium | Implementation complete, platform validation outstanding | Android executed, iOS uncompiled |
| PA26-026 | Medium | Confirmed and resolved (shared domain) | Shared |
| PA26-005 | Medium | Implementation complete, platform validation outstanding | iOS only (uncompiled) |
| UX26-008 | Low | Implementation complete, platform validation outstanding | Android |
| UX26-020 | Low | Confirmed and resolved | Shared |
| UX26-012 | Low | Confirmed and resolved | Shared |
| UX26-013 | Low | Implementation complete, platform validation outstanding | Shared; widget on Android and iOS |
| PA26-006 | Low | Confirmed and resolved | Shared |
| PA26-015 | Low | Confirmed and resolved | Shared and Android writer |
| PA26-024 | Low | Confirmed and resolved | Shared |
| PA26-017 | Low (unverified concern) | Confirmed by test and resolved narrowly | Shared |

---

## UX26-001 — Strength preparation never appears in live strength workouts (High)

- **Root cause (confirmed).** `SharedGymNowCoordinator` asked `recentActual(40)` for preparation
  history, but the repository accepts 1–20. It threw `Choose 1–20 recent actual workouts` on every
  live workout, so the preparation section never rendered. Confirmed by tracing the exception.
- **Reproduction evidence.** `SharedGymNowCoordinatorTest.liveWorkoutDeliversStrengthPreparationWithRampUpSets`
  fails with limit 40 and passes with 20.
- **Implementation.** `PREPARATION_HISTORY_LIMIT = 20`, inside the repository contract. Commit `5c007003d`.
- **Regression tests.** The end-to-end coordinator test above (retained, as requested). It seeds a
  real back-squat session, finishes it early, starts a new workout and waits for slot-specific
  ramp-up steps. Executed on API 28: OK (4/4 in class).
- **Remaining limitations.** Executed on one emulator image (API 28) only. API 35/36 and a phone are
  not covered.
- **Physical device.** Start a programmed workout with a loaded lift and confirm ramp-up sets appear.

## PA26-025 — Regenerated plan ignores post-race recovery (High)

- **Root cause (confirmed).** The generator had no notion of a completed race. Regenerating the day
  after a half marathon produced a tempo the next day and a ~20 km long run inside the window the
  app's own post-race advice protects.
- **Reproduction evidence.** `PostRaceRecoveryTest.auditScenarioWithoutTheConstraintStillPrescribesHardWorkInsideTheWindow`
  is a control that reproduces the audited plan without the constraint.
- **Implementation.** `PostRaceRecovery` (windows: marathon 14 easy-only / 21 no-hard days, caps
  6/16 km; half 7/10, 8/12 km; 10K 5/5; 5K 3/3). It reads the most recent past race from saved plan
  versions and is applied after generation. It converts structured runs to easy runs, caps easy and
  long runs, leaves any RACE workout untouched and adds a "Post-race recovery: …" note.
  Commit `f0cd3e698`. The regeneration decision is recorded in diagnostics
  (`postRaceRecovery` = distance or `none`; no dates). Commit `1a671c3ed`.
- **Regression tests (executed, 5/5).**
  - `halfMarathonRecoveryIsEasyForAWeekAndHasNoHardSessionForTenDays`
  - `eachDistanceUsesItsOwnWindowAndAnOldRaceIsIgnored`
  - `recoveryHoldsAcrossRepeatedRegeneration`: three chained regenerations, each reading the saved history.
  - `marathonRaceSpecificBlockYieldsToTaperAndRecovery`: taper dates and taper workouts are identical with and without the race.
- **Remaining limitations.** The race date comes from the saved goal. A race the runner did not
  enter as a goal is not detected.
- **Physical device.** Not required beyond release CI. Owner spot-check: regenerate the day after a
  goal race and confirm the first week is easy.

## UX26-002 — Recorded runs cannot be deleted or corrected (Medium)

- **Root cause.** No delete or correct operation existed for saved runs.
- **Implementation.**
  - "Manage this run" on Android and iOS run detail. Delete has a confirmation and no undo.
  - Correction covers distance and/or moving time, for runs entered or recorded in the app only.
  - Imported runs are read-only and keep their reported values. The UI says so.
  - Deleting an imported run excludes it from future imports (incremental and full-history).
  - Deletion removes its responses, feedback and best efforts.
  - Distance correction is refused when GPS evidence was incomplete. It empties the samples, so
    splits and split-based best efforts are not derived from GPS that no longer matches.
  - The Android route card hides GPS kilometre markers and kilometre paces after a distance
    correction and says why (`fe3b135d5`).
  - Diagnostics: `run_delete` / `run_correct` (provider only).
  - Commits `99c7eb2ac`, `fe3b135d5`.
- **Regression tests (executed).**
  - `ActivityRepositoryContract` (JDBC, 31/31): exclusion across incremental, full-history and other providers; app-run delete; correction rules.
  - `CoreBackupRestoreRepositoryContract`: the exclusion survives backup and restore.
  - Android `SharedActivityRepositoryTest.deletedImportStaysExcludedThroughTheAndroidImportPath`: Java import path; a fresh repository instance, as after a restart.
  - `RunManagementTest` (2), `TrainingWidgetTest` (deletion re-opens the widget day).
- **Accepted limitations.** Imported runs are read-only. Deletion cannot be undone. A corrected
  run's map keeps its recorded line without kilometre markers.
- **Physical device.** Delete a Health Connect run, sync again, and confirm it does not return.
  Correct a GPS run and check the totals, PBs and map note.

## UX26-030 — A live recording cannot be discarded (Medium)

- **Implementation.**
  - "Discard run" on the live panel, behind a confirmation. The dialog notes when less than 100 m was recorded.
  - Android `RunRecordingService.DISCARD` and iOS `AppleRunRecorder.discardActive()`.
  - The recorder checkpoints a `discarded` diagnostic.
  - Commit `5c007003d`.
- **Tests (executed).** `ActiveRunPanelTest.discardNeedsConfirmationAndWarnsUnderOneHundredMetres`.
- **Physical device.** Start a free run, discard it, and confirm nothing is saved and the notification clears.

## PA26-026 — Mid-block regeneration collapses the marathon race-specific phase (Medium)

- **Root cause (confirmed).** Phases were proportioned from the regeneration date. A plan rebuilt
  mid-block got 15 race-specific days instead of about 28.
- **Implementation.**
  - A per-distance race-specific minimum (marathon 28, half 21, 10K/5K 14 days) is reserved backwards from the taper.
  - It is capped at 60% of the remaining preparation, so taper and feasibility rules win.
  - Commit `b868d9de4`.
- **Tests (executed).**
  - `RaceSpecificPhaseTest` (2): fails without the fix.
  - `PostRaceRecoveryTest.marathonRaceSpecificBlockYieldsToTaperAndRecovery`.

## PA26-005 — iOS cannot recover a time-only interrupted recording (Medium)

- **Implementation.** The iOS recovery card always offers to save. With fewer than two GPS points it
  says "Save as time-only run" and explains that no route was kept. Commit `1bd00a3d8`.
- **Tests.**
  - Executed: shared storage contract `recoveredRunWithFewerThanTwoPointsSavesAsTimeOnly` (JDBC).
  - **Not compiled or executed:** the iOS screen change. Requires Apple CI.
- **Physical device.** Kill the app during an indoor recording on iPhone, reopen, and save as time-only.

## UX26-008 — GPS permission warning stays after permission is granted (Low)

- **Implementation.** The warning is cleared on resume once permission is granted. Commit `5c007003d`.
- **Physical device.** Deny precise location, start recording, grant it in Settings, and return.

## UX26-020 — Warm-up message lists three causes instead of the real one (Low)

- **Implementation.** `warmUpUnavailableReason` returns one specific reason: still generating, not
  loaded, already worked today, or not planned. Tests `WarmupReasonTest` (2/2). Commit `5c007003d`.

## UX26-012 — Working-set count differs between summary and history (Low)

- **Implementation.** One definition, `SetEntry.countsAsWorkingSet()`, used by every counter.
  Commit `b868d9de4`.
- **Tests (executed).** `WorkingSetDefinition027Test` (3).
  - `dropStagesKeepTheirVolumeAndRecordsButNoEstimate`: a valid drop stage is not a working set,
    but still adds its repetitions and load volume (80×10 + 60×8 kg) and its load/rep records, never e1RM.

## UX26-013 — Early-finished workout labelled "Completed" (Low)

- **Implementation.** The partial status is consumed consistently:
  - Calendar: "Partially completed".
  - Training widget: new `PARTIAL` status ("Partly done today"), also accepted by the iOS widget contract.
  - Strength "Programmed sessions done": for example "2 / 3 · 1 partly".
  - The session still counts as attended in adherence, as before.
  - Commits `553773f11`, `b8ba2d4da`.
- **Tests (executed).**
  - `PresentationProjectionContractTest.earlyFinishedStrengthWorkoutIsPartiallyCompletedInCalendar`
  - `TrainingWidgetTest` (status, snapshot rebuild, encode/decode, week count)
  - `SharedGymNowCoordinatorTest` (partial finish recorded)
- **Limitation.** The iOS widget Swift change is uncompiled. Requires Apple CI.
- **Physical device.** Finish a workout early and check the calendar, the widget and the Strength week figure.

## PA26-006 — e1RM not continuous between legacy and visible twins (Low)

- **Implementation.**
  - The visible twins (barbell-lunge, barbell-row, standing-calf-raise) now estimate e1RM like their legacy IDs.
  - Exercise analytics read the legacy history under the visible identity, so there is one best per record kind.
  - Stored records are unchanged.
  - Commit `d1f63a395`.
- **Tests (executed).** `LegacyTwinAnalytics027Test` (2). The `CatalogueCorrectionsContractTest`
  assertion that pinned the old behaviour was updated, with a comment.

## PA26-015 — Backups have no integrity check (Low)

- **Implementation.**
  - New optional envelope field `integrity: "sha256:<hex>"` over the canonical data section, written by both the shared and Android writers.
  - Both readers verify it before any validation or replacement. A mismatch refuses the whole file with "This backup has been changed or damaged since it was created, so it was not restored."
  - Pre-0.27 files (no field) are accepted. No version bump.
  - Rejections are recorded (`backup_validate`, category only).
  - Commits `126c0ba98`, `bd6a8f994`, `1a671c3ed`.
- **Tests (executed).**
  - `BackupEnvelopeJsonTest`: 15, including tamper, old-file acceptance, whitespace independence and the diagnostic.
  - Android `BackupManagerTest`: 14, including an Android export verified by the shared reader and an edited export refused with data intact.
  - All JDBC backup/restore contracts.
- **Compatibility note.** A 0.27 backup restored into 0.26.x is refused by the older app's strict
  envelope-field check. Downgrade restore was never supported.

## PA26-024 — Preparation panel coverage depends on the calendar date (Low)

- **Implementation.** The upcoming-versus-past decision is now a pure `PlannedRunPreparationGate`,
  tested on fixed dates (`PlannedRunPreparationGateTest`, 2). The screenshot test still accepts both
  states on the live date and points to the pinned test. Commit `126c0ba98`.

## PA26-017 — Implausible imported summaries count in weekly distance (Low, unverified)

- **Confirmed by test.** A 100 km in 10 minutes import counted toward weekly distance.
- **Implementation (narrow).** Only an imported or manual summary whose whole-run average speed
  exceeds 12 m/s is affected. That is the limit live recording already enforces, faster than any
  human running pace.
  - Its distance is treated as unknown in weekly totals, PBs, comparisons and plan inputs.
  - The run, date and duration are kept and shown, and the run summary explains why.
  - Unusual but possible runs are untouched, for example a 2:00 /km kilometre.
  - Commit `4e8346e73`.
- **Tests (executed).** `ImplausibleImportedSummaryTest` (2).

## Cross-cutting: intermittent Strength screenshot test

`CoachingScreenshotTest.capturesV3StrengthProgressionVolumeAndWorkload` now waits for chart state
(`awaitTag`) instead of asserting on the first frame after a range change. Executed: OK. Commit `bd6a8f994`.
