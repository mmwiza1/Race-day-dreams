# 0.31 architecture review

Read from the code at `24f510c7d`. Only problems with a practical cost are listed as debt
(TECHNICAL_DEBT_REGISTER.md); size alone is not one.

## Overall

The shared modules hold the rules (`sharedDomain`), the database (`sharedStorage`), health import
(`sharedHealth`) and most screens (`sharedUi`). That split is sound and needs no rewrite. The remaining
cost is on Android, where older Java repositories still carry their own SQL beside the shared version.

| Area | State | Concern |
| --- | --- | --- |
| Shared domain | Pure, no platform code; 989 JVM tests | None |
| Platform boundaries | One SQL interface; Android and iPhone supply connections | Java repositories bypass it (TD-01 to TD-03) |
| Running programme, multi-race planning | `RaceSeasonPlanner` over `OriginalTrainingPlanGenerator` | Large generator, well covered. Leave |
| Strength generation and analytics | Shared; one snapshot reused by screens | None confirmed |
| Hybrid recovery | `HybridCoordination`, pure; one session list | None |
| Fatigue adjustments | `CheckInCoordinator` is the only writer; `CheckInCarryOver` keeps choices through a rebuild in the same transaction | None |
| Climbing projects | Links only; attempts always counted from sessions | None |
| Preparation | One engine (`WarmUpSetPlanner` for ramps) | None |
| Health import | One policy (`HealthImportPolicy.commitIncremental`) for both platforms | Needs real devices |
| Backup and restore | Shared format 15; Android also validates in Java | Two readers must agree (TD-02) |
| Widget snapshot | One shared projection | WIDGET_ARCHITECTURE_REVIEW.md |
| Diagnostics | One facade with an allow-list | iPhone has no receiver (PM31-02) |
| Startup | History read once off the main thread; later reads reuse decoded rows | None confirmed |
| Navigation and state | Android graph, iPhone route stack, one shared `CoachUiState` | Two route lists, needed by each platform |

## Changed in 14A

1. **Live workouts and session matching on Android now use the shared storage.**
   `SqliteGymExecutionRepository` and `SqliteGymAssociationRepository` keep their public methods but pass
   them to `SqliteGymExecutions` and `SqliteGymAssociations`, which iPhone already used, and which
   Android already used for editing and deleting. Before, saving came from one implementation and
   correcting from another. Same tables, same transactions, no format change.
2. **`CalendarData.RecordedRuns`** groups the run history once and serves many days.

Tests named "original matches shared" now compare the shared code with itself for these methods. The
fixed expected values in `GymExecutionRepositoryTest`, `GymAssociationRepositoryTest` and the published
backup test still judge the result independently.

## One source for each fact

| Fact | Source | Result |
| --- | --- | --- |
| Races | `season_races`, written by `SqliteSeason` | Single |
| Older race row (`race_goal`) | Written for old formats; both profile stores return the season's race instead | Compatible, never competing |
| Running programme | Current version in `coach_plan_versions` | Single |
| Taper and race recovery | `RaceSeasonPlanner`, `PostRaceRecovery` | Single |
| Fatigue changes | `wellbeing_adjustments` | Single |
| Working sets | Not warm-up, in `StrengthAnalyticsEngine` and `StrengthVolume`; `GymExecutionEngine` counts the live workout | One rule, read in several places; no difference found |
| Strength volume and PBs | `StrengthAnalyticsEngine` | Single |
| Running PBs | `PersonalBestCalculator` over counted runs | Single |
| Progression | `StrengthProgressionAdvisor` advises; `StrengthProgression` and `StrengthTargetProgression` apply programme targets | Separate jobs |
| Workout duration | `WorkoutDuration`, used by every estimate | Single |
| Preparation | Shared engine | Single |
| Equipment | `ExerciseMetadata.Equipment`, choices in `EquipmentChoices` | Single |
| Muscles | `MuscleTargetCatalog` | Single. Two display groupings named `MuscleGroup` exist; TD-08 |
| Climbing attempts and projects | Logged problems | Single |
| Home and Calendar status | Calendar entries and `WeekAtAGlance` read the same state | Two projections; agreement is tested for planned, done, partial, rested |
| Live workout storage | Shared, since 14A | Was two, now single |
| Widget | `TrainingWidget.build` | Single |
| Backup integrity | SHA-256 in `BackupEnvelopeJson`, plus Java validation on Android | TD-02 |

## Race season (brief section 6)

| Question | Answer |
| --- | --- |
| Is the season the authority? | Yes. `season_races` is written only by `SqliteSeason`, migration and restore |
| Can old state compete? | No. `race_goal` is written but its race is never read for display or planning |
| Can a cancelled or finished race return as the goal? | No. The goal is worked out for today on every read (`SeasonRepositoryContract`) |
| Do screens agree? | Yes. Home, Race Day, strength and widgets use `currentGoal` or `goalFor(workout, races)` |
| Do adjustments survive a rebuild? | Yes. `CarryOver030Test`, reopening the database after each step |
| Do runs stay linked to their race? | Yes, by stored activity id |
| Does a backup keep race identity? | Yes. The strict `season` section keeps ids |
| Which compatibility code can go, and when? | The `race_goal` row and the single `raceGoal()` field, once backups older than format 15 are no longer accepted. Not before |

No season code was changed.
