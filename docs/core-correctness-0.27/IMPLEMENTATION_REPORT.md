# 0.27 consolidated implementation and validation report

Draft PR [#79](https://github.com/mmwiza1/Race-day-dreams/pull/79) · branch `feature/0.27-core-functionality-correctness`.
Per-finding detail: [REMEDIATION_REGISTER.md](REMEDIATION_REGISTER.md). Screenshots: [screenshots/](screenshots/README.md).
Checklists: [ACCEPTANCE_CHECKLISTS.md](ACCEPTANCE_CHECKLISTS.md).

No version change, release CI, merge or publication.

## Policies

- **Run editing.**
  - Runs entered or recorded in the app can have their distance and/or moving time corrected. A distance correction is refused when GPS evidence was incomplete.
  - Imported runs are read-only and keep their source values. Any run can be deleted after confirmation, with no undo. The UI states both limitations.
- **Imported reconciliation.** A deleted import is excluded per provider record by the setting `import.excluded.<provider>/<recordId>`. Both import paths respect it for incremental and full-history imports, and it survives restart and backup.
- **Discard.** A live recording can be discarded after confirmation. The dialog warns when less than 100 m was recorded.
- **Coaching.**
  - Post-race recovery is applied after every regeneration.
  - The race-specific block is reserved from the taper, capped at 60% of the remaining time.
  - Taper and feasibility rules are not weakened.
- **Partial completion.** The session still counts as attended. It is labelled partial in Calendar, the widget and the Strength week figure.
- **PA26-017.** Only an impossible average speed (over 12 m/s, an existing limit) treats an imported distance as unknown. The run is kept and the reason is shown. No other filter was added.

## Data and compatibility

- No schema migration. No backup version bump. The backup envelope gains an optional `integrity` field. Older backups are accepted; 0.26.x cannot read 0.27 backups (downgrade restore was never supported).
- The widget snapshot gains the `PARTIAL` status. The Android cache file is rewritten on the next state; the iOS contract accepts it (uncompiled).
- Exclusions live in the existing settings table, so they are backed up with no format change.
- Stored strength records are untouched. The PA26-006 merge happens in analytics only.

## Diagnostics added

- `run_delete`, `run_correct` (provider only).
- Recorder `discarded` checkpoint.
- Preparation failure (existing PREPARATION events).
- `running_plan_generation` context `postRaceRecovery`.
- `backup_validate` FAILED with category `integrity` or `validation`.

No health records, routes or identifiers are logged. Apple diagnostic parity is out of scope.

## Consolidated local validation (executed in this session)

| Suite | Result |
| --- | --- |
| `:sharedDomain:jvmTest` | 921 tests, 0 failures |
| `:sharedStorage:jvmTest` (JDBC contracts) | 720 tests, 0 failures (721 after the later diagnostics test) |
| `:sharedUi:testDebugUnitTest` | 75 tests, 0 failures |
| Android `assembleDebug` + `assembleDebugAndroidTest` | Compiled |
| Instrumentation, API 28 emulator (software CPU): BackupManagerTest | 14/14 |
| SharedActivityRepositoryTest | 8/8 |
| RunManagementTest | 2/2 |
| ActiveRunPanelTest | 3/3 |
| SharedGymNowCoordinatorTest (incl. retained UX26-001 end-to-end) | 4/4 |
| SharedCalendarScreenTest | 3/3 |
| SharedHomeAndStrengthTodayTest | 4/4 |
| SharedHomeScreenTest | 10/10 |
| CoachingScreenshotTest#capturesV3StrengthProgressionVolumeAndWorkload | 1/1 |
| CoreCorrectness027ScreenshotTest | 7/7 |
| GymNowScreenTest | **Not conclusive locally**, see below |

The owner's seven validation focus points map to these tests:

- GPS correction versus pace, route and splits: storage correction contract; samples cleared, so no stale splits; route-card markers hidden; pace from the corrected distance.
- Exclusions across sync, fallback, restart and backup: JDBC contract, backup contract, Android cross-implementation test.
- Deletion effects: PBs and best efforts (contract), weekly totals (derived), programme completion (link removed with the activity), coaching inputs (responses and feedback deleted), widget snapshot (`TrainingWidgetTest`).
- Drop sets: `WorkingSetDefinition027Test.dropStagesKeepTheirVolumeAndRecordsButNoEstimate`.
- Repeated regeneration and taper precedence: `PostRaceRecoveryTest` (5).
- Partial completion: Calendar contract and `TrainingWidgetTest` (widget plus adherence).

**GymNowScreenTest on this emulator.**

- In the full-class run, `multiGroupPreviewCanReplaceAnExerciseBeforeStarting` hit a Compose-internal crash ("LayoutNode should be attached to an owner"). Run alone, it passed twice.
- Run singly, `overviewLeads…` passed. `openWorkoutSavesOnlyEnteredActualsAndPauseRequiresExplicitResume` failed with Espresso `RootViewWithoutFocusException`, a window-focus timeout, not an assertion.
- This emulator has no KVM and runs about ten times slower than CI. The remaining tests were not completed before the container restarted.
- This class **must pass in release CI**. It is not claimed as passing here.

## iOS compilation and execution limitations

Nothing iOS was compiled or run here (Linux). Final Apple CI must compile and exercise:

- `sharedUi/src/iosMain/.../AppleRunRecorder.kt` (`discardActive`).
- `AppleRecordingScreen.kt`: DISCARD dispatch, time-only recovery card.
- `AppleHistoryScreen.kt`: run management.
- `AppleCalendar.kt` (unchanged call sites).
- `IosScreens.kt`: `partlyDoneThisWeek`.
- `iosApp/TrainingWidget/WidgetContract.swift` and `TrainingWidget.swift`: `PARTIAL` status.
- Shared commonMain changes compile for iOS targets only in CI (`BackupEnvelopeJson` uses the existing `archiveSha256` expect/actual).

## Size and performance

Not measured. Debug builds only; a signed release APK is produced in CI. The changes are small
Kotlin/Java code and no assets. The integrity check adds one SHA-256 pass over the backup data on
export and restore (32 MiB maximum).

## Outstanding

- Release CI.
- iOS compile and tests.
- GymNowScreenTest on CI.
- Physical-device checklist.
- Carried-forward owner items: USER-BUG-001, Android 17, widget device acceptance, iOS widget distribution.
