# Feature inventory (post-0.26 product assurance audit)

Baseline: published 0.26.0-test1 / 39, production source `3ac6a252` (main also has the documentation-only `17f1f880`).

The inventory comes from the actual navigation graphs, not from documentation:
- 51 Android `NavHost` destinations in `app/src/main/java/org/racedaydreams/coach/navigation/*.kt`;
- 37 iOS routes in `sharedUi/src/iosMain/kotlin/org/racedaydreams/coach/application/IosRoute.kt`;
- the Android manifest components;
- the shared domain packages.

Every feature has an explicit audit status.

> **Checkpoint A6 (final):** each Audit outcome below has been checked against the evidence actually collected in A2–A5 and updated where the journeys added evidence. A feature marked *Inspected* or *Unverified* is not counted as passing.

Outcome values:

| Outcome | Meaning |
|---|---|
| **Executed** | Run in this audit through production code: a domain, persistence or integration test, or a journey. |
| **CI-executed** | Run through production UI by the CI instrumentation and screenshot suites on this exact source (`16c4ed25` and main `3ac6a252`). The audit inspected the recorded evidence and did not rerun it. |
| **Inspected** | Source review only. |
| **Unverified** | Not examined beyond identification, or needs a physical device. |

## Abbreviations

| Platform | Meaning |
|---|---|
| A | Android |
| I | iOS |
| S | Shared Kotlin code, with platform hosts |

| Tests | Meaning |
|---|---|
| AT | Android instrumentation (`app/src/androidTest`) |
| ST | Shared JVM or common tests |
| JS | Retained Java suites (`:domain:domainTest`) |
| XC | iOS XCTest |

## 1. Navigation shell and cross-cutting

| ID | Feature | Purpose | Entry points | Main source | Platforms | Persistence | Tests | Audit method | Audit outcome |
|---|---|---|---|---|---|---|---|---|---|
| F-001 | Bottom navigation: Home, Plan, Calendar, Progress, Strength | Primary destinations | App launch | `CoachActivity.kt`, `navigation/BackStack.kt`, `IosRoute.kt` (`IosTab`) | A+I | – | AT `NavigationBackStackTest`, `FeatureNavigationTest`; XC `NativeShellTests` | Inspection, CI evidence | CI-executed: pass |
| F-002 | Back navigation and back stack | Predictable Back | Everywhere | `BackStack.kt`, `IosNavigationCoordinator.kt` | A+I | Saved state | AT `NavigationBackStackTest`; ST `IosNavigationCoordinatorTest` | Inspection | CI-executed: pass |
| F-003 | First-run welcome and starting path | Choose running, strength or both | First launch | `HomeNavigation.kt` `welcome`; `SharedStartingPath` | A (native onboarding) / I (shared starting path) | `onboarding_draft`, `user_profile` | AT `CoachOnboardingTest`, `OnboardingDraftTest`, `PrimaryFocusOnboardingTest` | Inspection, screenshots | CI-executed: pass (parity difference, PA26 register) |
| F-004 | Discipline colours and themes (light and dark) | Visual identity | Global | `theme/`, `DisciplineColours.kt` | A+I | `settings` | AT `MaterialThemeTest`, `Part4AppearanceTest` | Screenshots | CI-executed: pass |
| F-005 | Reminders routing from notifications | Open the right screen | Notification tap | `ReminderNavigation.kt`, `IosReminderRoutingTest` | A+I | – | AT `ReminderRoutingTest`; ST | Inspection | CI-executed: pass |

## 2. Home and planning

| ID | Feature | Purpose | Entry points | Main source | Platforms | Persistence | Tests | Audit method | Audit outcome |
|---|---|---|---|---|---|---|---|---|---|
| F-010 | Home (Today) | Next action, countdown, week at a glance | Tab | `HomeScreen.kt`, `SharedHomeScreen.kt` | A+I | Read-only | AT `SharedHomeScreenTest`; ST `HomeCountdownTest`, `WeekAtAGlanceTest` | Screenshots, journeys | CI-executed: pass |
| F-011 | Race goal creation and editing | One race goal | Home, Plan, `goals` | `GoalFormScreen.kt` | A+I | `race_goal`, `user_profile` | AT `OnboardingGoalCardsTest`; ST `RaceNameDistanceCheckTest` | Journeys R1–R3 | Executed (R2/R3 journeys): single goal only; post-race regeneration defect PA26-007, PA26-025 |
| F-012 | Running plan generation | Periodised plan to race day | Plan, goal save | `OriginalTrainingPlanGenerator`, `RunningPlanCoordinator` | S | `training_plans`, `coach_plan_versions` | ST `RunningPlanGenerationContractTest`; JS `CoachingTestSuite` | Journeys R1–R3 | Executed |
| F-013 | Plan screen (running plan and gym programme) | View and act on the plan | Tab | `PlanScreens.kt`, `SharedTrainingPlanScreen.kt` | A+I | Read-only | AT `SharedTrainingPlanScreenTest` | Screenshots | CI-executed: pass |
| F-014 | Planned workout detail with preparation | Run session detail, preparation and start | Plan, Calendar, Home | `SharedPlannedWorkoutScreen.kt` | A+I | `planned_workouts` | AT `CoachingScreenshotTest` | Screenshots, source | CI-executed: pass |
| F-015 | Weekly review and adaptive coaching | Weekly options such as easier week or return | Home, `weekly` | `WeeklyCoaching`, `ReviewAndWeightScreens.kt` | A+I | `coach_proposals`, `plan_adjustments` | JS `WeeklyCoachingTestSuite`; ST `AdaptiveAthleteSimulationTest` | Journeys | Executed (R1–R3 journeys); policy note PA26-030; headline wording PA26-029 |
| F-016 | Session-level adjustment proposals | Adjust a session after a hard or missed run | Run detail | `AdaptiveCoaching`, `AdjustmentCard` | A only (I: not on run detail) | `coach_proposals` | JS | Source | Inspected: parity gap |
| F-017 | Availability and unavailable days | Training days and blackouts | Goals and preferences | `availability_day` | A+I | `availability_day` | ST | Source | Inspected |
| F-018 | Calendar (month and week) | Planned and recorded training | Tab | `CalendarScreen.kt`, `SharedActivityCalendarScreen.kt` | A+I | Read-only | AT `SharedCalendarScreenTest`, `CalendarAccessibilityTest` | Screenshots, source | CI-executed: pass (no climbing, PA26 register) |
| F-019 | Training plan feasibility and readiness wording | Honest readiness | Plan | `PlanFeasibility`, `RaceReadiness` | S | – | ST | Journeys | Executed |

## 3. Running execution and evidence

| ID | Feature | Purpose | Entry points | Main source | Platforms | Persistence | Tests | Audit method | Audit outcome |
|---|---|---|---|---|---|---|---|---|---|
| F-020 | Run Now (quick targets, custom workouts, favourites, repeat) | Unplanned or structured run | Home, Plan | `RunNowScreen.kt`; iOS Record page | A+I | `settings`, favourites | AT `RecordingAvailabilityTest` | Screenshots, source | CI-executed: pass |
| F-021 | GPS run recording (foreground service) | Record a run | Run Now, planned workout | `RunRecordingService.kt`, `RecordingSessionCoordinator.kt`, `LocationSource.kt`; `AppleRecordingScreen.kt` | A+I | `recording_sessions`, `recording_points`, `recording_events` | JS `GpsReliabilityTestSuite` (46,316 checks), `RunEngineTestSuite`; AT `RecordingSessionCoordinatorTest` | JS execution, synthetic traces | Executed (synthetic); physical GPS unverified |
| F-022 | Pause, resume, auto-pause and screen lock | Reliable control | Recorder | `RunMetricsEngine`, `ActiveRunPanel.kt` | A+I | `recording_events` | JS `RunEngineTestSuite`; AT `ActiveRunPanelTest` | JS | Executed (synthetic) |
| F-023 | Recording recovery after process death | No lost runs | App restart | `RecordingSessionCoordinator`, `RecordingCoordinationStoreTest` | A+I | `recording_sessions` | AT `RunRecordingStoreTest`, `Release081ReliabilityTest`; ST `RecordingFinalisationTest` | Source | Inspected; covered by tests |
| F-024 | Structured workout execution and cues | Segments, pace cues, audio | Planned workout start | `RecordingCueCoordinator`, `CoachAudio.kt` | A+I | – | ST | Source | Inspected |
| F-025 | Treadmill and manual run logging | Indoor and unrecorded runs | Calendar, Run Now | `TreadmillEntryTest`, `ActivityScreens.kt` | A+I | `activities` | AT `TreadmillEntryTest` | Source | CI-executed: pass |
| F-026 | Activity detail: summary, splits, route, HR, notes, shoes, GPX export | Review a run | History, Calendar | `ActivityScreens.kt`; `AppleRunDetails` | A+I | `activities`, `activity_annotations` | AT `RecordedWorkoutPresentationTest`, `RunSummaryPresentationTest` | Screenshots | CI-executed: pass |
| F-027 | Activity editing and deletion | Correct mistakes | Activity detail | `ActivityScreens.kt`, `SharedActivityRepository` | A+I | `activities` | AT `SharedActivityRepositoryTest` | Persistence tests | Executed |
| F-028 | Run comparison, Run Score and run feedback | Read-only analysis | Activity detail | `RunComparisonScreen.kt`, `SharedRunFeedbackCard` | A+I | `run_feedback`, `run_responses` | AT `RunComparisonTest`, `SharedRunFeedbackCardTest` | Screenshots | CI-executed: pass |
| F-029 | Long-run durability card | Long-run fade | Activity detail | `SharedRunDurabilityCard` | A only | – | AT `SharedRunDurabilityCardTest` | Source | Inspected: parity gap |
| F-030 | Linking an unplanned run to a plan workout | Plan credit | Activity detail | `SharedSpontaneousAssociation` | A+I (A has extra manual link) | `planned_workouts` links | AT | Source | Inspected |
| F-031 | Race day page and race run | Race execution and result | Home, Plan | `RaceScreen.kt` | A+I | `manual_results` | AT `Release08UiTest` | Journeys R1–R3 | Executed (domain) |
| F-032 | Baseline (derived), manual baseline and assessment run | Starting fitness | Onboarding, Plan | `BaselineScreens.kt`, `BaselineEngine` | A+I | `baseline_state`, `assessment_results` | AT `SharedBaselineCoordinatorTest`; ST `SharedBaselineEngineContractTest` | Journeys | Executed |
| F-033 | Running preparation (Quick, Standard, Extended, Skip) | Workout-specific warm-up | Planned workout, Run Now, race | `domain/preparation`, `RunningPreparationPanel` | A+I | `settings` (progress) | ST `preparation026`; AT `CoachingScreenshotTest` | Executed in 9G | Executed |
| F-034 | Routine library (warm-ups and mobility) | Guided routines | Plan › View routines | `SupportingTrainingScreens.kt`, `RunningRoutines` | A+I | – | AT `SharedRunningRoutineScreenTest` | Screenshots | CI-executed: pass |
| F-035 | Shoe tracking | Mileage per shoe | Progress › Shoes | `ShoesScreen`, `SharedShoesScreen.kt` | A+I | `shoes` | AT `SharedShoeHistoryCardTest`; ST `ShoeJsonTest` | Source | Inspected |
| F-036 | Running history and filters | All runs | Progress, `history?kind=` | `WorkoutHistoryScreen.kt`, `SharedActivityHistoryScreen.kt` | A+I | Read-only | AT `ActivityHistoryReadinessTest` | Screenshots | CI-executed: pass |
| F-037 | Running PBs, best efforts, entered results | Records | Progress | `best_efforts`, `manual_results` | A+I | `best_efforts`, `preserved_best_efforts` | ST | Analytics fixtures | Executed |
| F-038 | Training trends (running) | Volume and intensity charts | Progress | `TrainingTrendsScreenTest` | A+I | Read-only | AT `TrainingTrendsScreenTest` | Screenshots | CI-executed: pass |
| F-039 | Dream Routes (virtual city routes) | Motivation, distance art | Home, run detail | `DreamRouteExperience.kt`, `DreamRouteArtwork.kt` | A+I | `settings` | AT `DreamRoutePresentationTest`; JS `GeographicDreamRouteTestSuite` | Screenshots | CI-executed: pass |
| F-040 | Live recorded route map | Route while recording | Recorder | `LiveRecordedRoute.kt` | A (I via shared) | `recording_points` | AT `LiveRunReviewTest` | Source | Inspected |
| F-041 | BLE heart-rate sensor | Live HR | Recorder | `BleHeartRateSource.kt`, `RecordingSensors.kt` | A (I: HealthKit or accessory) | – | AT `RecordingSensorCoordinatorTest` | Source | Unverified (needs a device) |

## 4. Strength

| ID | Feature | Purpose | Entry points | Main source | Platforms | Persistence | Tests | Audit method | Audit outcome |
|---|---|---|---|---|---|---|---|---|---|
| F-050 | Strength Today dashboard and links | Strength hub | Tab | `StrengthTodayScreen.kt`, `SharedStrengthTodayScreen.kt` | A+I | Read-only | AT `StrengthTodayScreenTest` | Screenshots | CI-executed: pass |
| F-051 | Gym Now (immediate workout) | Equipment, time and focus generator | Strength | `GymNowScreen.kt`, `GymNowWorkouts` | A+I | `strength_workout_preferences` | AT `GymNowScreenTest`; JS `GymNowWorkoutsTestSuite` | Journeys S1–S3, durations | Executed (A2 sweep, S1/S2 journeys): length PA26-001/002; home replacement PA26-028 |
| F-052 | Programme generation (templates) | Six-week blocks | Strength › Programme | `StrengthGenerationScreen.kt`, `GymProgrammeGenerator` | A+I | `strength_programme_*` | JS `GymProgrammeTestSuite`, `StrengthProgrammeTestSuite` | Journeys | Executed |
| F-053 | Programme builder (authored) and review | Custom programmes | Strength | `StrengthProgrammeBuilderScreen.kt` | A+I | `strength_programme_drafts` | AT `StrengthProgrammeBuilderScreenTest` | Source | CI-executed: pass |
| F-054 | Scheduled (dated) gym sessions | Planned sessions | Plan, Calendar | `GymSessionScreen`, `gym/session/{id}` | A+I | `gym_plan_versions` | AT `GymProgrammeOperationsTest` | Source | CI-executed: pass |
| F-055 | Live workout logging | Sets, reps, load, effort | Gym session, Gym Now | `GymWorkoutScreen.kt`, `SharedGymWorkoutScreen.kt` | A+I | `strength_executions`, `strength_execution_sets` | AT `GymNowScreenTest`; JS `GymExecutionTestSuite` | Journeys | Executed (domain); CI-executed UI |
| F-056 | Historical workout logging | Past sessions | Strength › Log | `HistoricalStrengthWorkoutForm.kt`; `SharedHistoricalStrengthLog` | A+I | `strength_sessions` | ST `HistoricalStrengthLogTest`, `HistoricalLogDraftTest` | Journeys S3 | Executed |
| F-057 | Workout drafts and restoration | Survive interruptions | Live and historical forms | `strength_user_state`, draft repositories | A+I | Drafts | AT `StrengthDraftActivationRepositoryTest`; ST | Persistence tests | Executed |
| F-058 | Exercise library: search, filters, favourites, exclusions | Find exercises | Strength › Exercises | `ExerciseBrowseScreen.kt`, `ExerciseSearchPolicy` | A+I | `strength_exclusions` | AT `ExerciseBrowseScreenTest`; JS `ExerciseExclusionTestSuite` | Catalogue sweep | Executed |
| F-059 | Exercise guide: text, illustration, anatomical map | Technique | Library, workout | `SharedExerciseDetail`, `MuscleMapGeometry` | A+I | – | JS `TechniqueGuidanceTestSuite`; AT `SharedExerciseDetailTest` | Catalogue sweep and visual sample | Executed (automated) + sample reviewed |
| F-060 | Exercise replacement and substitution | Swap an exercise | Workout, programme | `ExerciseSubstitution` | A+I | Revisions | JS `ExerciseSubstitutionEngineTestSuite` (246,871 checks) | Journeys | Executed (S1/S2 journeys): empty list for home equipment PA26-028 |
| F-061 | Equipment selection and configurations (including Q-Rope, rower, Overhead March) | Equipment-aware logic | Gym Now, programme, logging | `EquipmentRequirement`, `ExerciseConfigurations` | A+I | Preferences | AT `ExerciseConfigurationPickerTest` | Journeys S1–S3 | Executed |
| F-062 | Set types: warm-up, drop set, unilateral, timed, distance, setting-only, assisted, band | Logging conventions | Workout | `SetDetailsPolicy`, `ExerciseConventions` | A+I | `strength_execution_sets` | ST `SetDetailsJsonTest`; JS | Analytics fixtures | Executed |
| F-063 | Strength preparation and warm-up sets (`WarmUpSetPlanner`) | Progressive warm-ups | Live workout, Gym Now | `domain/preparation` | A+I | Preparation progress | ST `preparation026` | Durations | Executed |
| F-064 | Rest timer and alarm | Rest between sets | Live workout | `GymRestTimer`, `GymRestAlarmReceiver` | A+I | `gym_rest_timers` | ST `GymRestTimerTest` | Source | Executed (domain) |
| F-065 | Workout completion and cancellation | Finish or discard | Live workout | `GymWorkoutSessionCoordinator` | A+I | Executions | JS `GymWorkoutSessionCoordinatorTestSuite` | Source | Executed (JS) |
| F-066 | Strength history and recorded session view | Past workouts | Strength › History | `StrengthScreens.kt`; `AppleStrengthRecord` | A+I | Read-only | AT | Screenshots | CI-executed: pass |
| F-067 | PB records, progression and historical (manual) PB entry | Records | Strength › PBs | `SharedStrengthRecordsScreen.kt`, `SharedHistoricalPbScreen.kt` | A+I | `strength_sessions` (manual) | ST `HistoricalPbFormTest`; JS `StrengthRecordsTestSuite` | Fixtures | Executed |
| F-068 | Strength analytics: dashboard, trends, muscle exposure, balance | Analytics | Strength, Progress | `StrengthAnalytics`, `SharedStrengthAnalyticsScreen.kt` | A+I | Read-only | AT `StrengthAnalyticsScreenTest`; JS `StrengthVolumeTestSuite` | Fixtures | Executed |
| F-069 | Exercise-specific analytics (Progress tab) | Per-exercise trends | Exercise detail | `ExerciseProgress` | A+I | Read-only | AT | Fixtures | Executed (domain) |
| F-070 | Progression recommendations | Next load or reps | Workout, programme | `StrengthTargetProgression` | A+I | `gym_progression_decisions` | JS `StrengthTargetProgressionTestSuite` | Journeys | Executed (S1–S3 journeys): no increase at ≤9.5 kg PA26-027 |
| F-071 | Training recovery and balance | Optional guidance and programme proposals | Strength › Recovery | `TrainingRecovery`, `TrainingRecoveryScreen.kt` | A+I | – | JS `TrainingRecoveryTestSuite`; AT | Hybrid fixtures | Executed |
| F-072 | Custom exercises | User-defined exercises | Library | `CustomStrengthExerciseScreen.kt` | A+I | `strength_custom_exercises` | AT `CustomStrengthExerciseScreenTest` | Source | CI-executed: pass |
| F-073 | Mobility routines and post-strength mobility shortcut | Mobility | Workout finish, routines | `RunningRoutines`, 0.26 D-6 | A+I | – | AT | Screenshots | CI-executed: pass |
| F-074 | Gym association (link a recorded workout to a planned session) | Plan credit | Recorded workout | `GymWorkoutAssociation` | A+I | `strength_association_*` | JS `GymWorkoutAssociationTestSuite`; AT `GymAssociationScreenTest` | Source | Executed (JS) |

## 5. Bouldering

| ID | Feature | Purpose | Entry points | Main source | Platforms | Persistence | Tests | Audit method | Audit outcome |
|---|---|---|---|---|---|---|---|---|---|
| F-080 | Bouldering home (summary, highest send, distribution, recent) | Climbing hub | Strength › Bouldering link; Progress tab (only once a session exists) | `SharedBouldering.kt`, `ClimbingAnalytics` | A+I | `climbing_sessions` | AT `SharedBoulderingScreenTest` | Journeys B1–B3, screenshots | Executed |
| F-081 | Live session logging (timer, problems, grade, attempts, outcome) | Record a session | Bouldering home | `SharedBoulderingSession`, `SharedBoulderingCoordinator.kt` | A+I | `climbing_session_draft` | ST `BoulderingTimerTest`; ST `ClimbingContractTest` | Journeys | Executed (B1–B3 persistence journeys); CI-executed UI |
| F-082 | Review and save; manual past session | Save or log afterwards | Session | `SharedBoulderingReview` | A+I | `climbing_sessions` | ST `ClimbingRepositoryContract` | Journeys | Executed |
| F-083 | Session detail, correction (edit) and deletion | Fix history | History | `SharedBoulderingDetail` | A+I | `climbing_sessions` | ST | Journeys | Executed (B1–B3: edit, delete, repeated save) |
| F-084 | Bouldering history | All sessions | Bouldering home | `SharedBoulderingHistory` | A+I | Read-only | AT | Journeys | Executed |
| F-085 | Grade systems (V-scale and Font) with approximate conversion | Grades | Preferences | `Climbing.kt` | A+I | `climbing_preferences` | ST `ClimbingContractTest` | Journeys | Executed |
| F-086 | Bouldering backup and restore | Portability | Backup | `AndroidClimbingBackup.kt` | A+I | Backup | ST `ClimbingRepositoryContract`, backup contracts | Journeys | Executed (B1–B3 round-trips; restore refused over unsaved draft) |

## 6. Progress, analytics and records

| ID | Feature | Purpose | Entry points | Main source | Platforms | Persistence | Tests | Audit method | Audit outcome |
|---|---|---|---|---|---|---|---|---|---|
| F-090 | Progress dashboard (Overview, Running, Strength, Bouldering tabs) | Cross-discipline progress | Tab | `SharedDashboards.kt`, `DashboardAnalytics` | A+I | Read-only | ST `DashboardAnalyticsContractTest`; AT `SharedDashboardScreenTest` | Fixtures, screenshots | Executed |
| F-091 | Achievements and milestones | Recognition | Progress | `SharedAchievementsScreen.kt` | A+I | `training_milestones` | AT `AchievementsScreenTest` | Screenshots | CI-executed: pass |
| F-092 | Body measurements, weight and protein guidance | Body tracking | Progress › Body | `BodyMeasurementsScreen.kt` | A+I | `body_heights`, `health_observations` | AT `BodyMeasurementsScreenTest` | Screenshots | CI-executed: pass |
| F-093 | Race results and prediction | Race outcomes | Progress | `RacePrediction`, `manual_results` | A+I | `manual_results` | ST | Journeys | Executed |
| F-094 | Weekly summaries and recorded week aggregation | Week totals | Home, Progress | `RecordedWeekAggregation` | S | – | ST `RecordedWeekAggregationContractTest` | Fixtures | Executed |

## 7. Settings, data and integrations

| ID | Feature | Purpose | Entry points | Main source | Platforms | Persistence | Tests | Audit method | Audit outcome |
|---|---|---|---|---|---|---|---|---|---|
| F-100 | Settings (units, appearance, preparation preference, reminders, data sources) | Configuration | Home menu | `SettingsScreen.kt`, `AppleSettingsScreen.kt` | A+I | `settings` | AT `SettingsRefinementTest` | Screenshots | CI-executed: pass |
| F-101 | Backup export and restore (complete ZIP) | Portability | Settings | `BackupManager.java`, `CompleteBackup.kt`, `AppleBackupDocuments` | A+I | All tables | ST backup contracts (JDBC); AT `BackupManagerTest` | Persistence tests, malformed fixtures | Executed |
| F-102 | Storage management and detail retention | Control stored detail | Settings › Storage | `StorageManagementScreen`, `DetailRetention` | A+I | `detail_retention_*` | JS `DetailRetentionTestSuite`; AT | Source | Executed (JS) |
| F-103 | Health Connect import (exercise, distance, HR, weight, height, sleep, HRV, steps) | Imported activities | Settings › Data sources | `HealthConnectGateway.kt` | A | `activities`, `health_observations`, `import_checkpoints` | AT `HealthConnectGatewayTest` | Source | Inspected; unverified on device |
| F-104 | Health Connect write (recorded runs) | Share runs | After recording | `RecordedRunWriter.kt` | A | – | AT | Source | Inspected |
| F-105 | Apple Health (HealthKit) running and body import | Imported activities | Settings | `SharedAppleHealthGateway`, `HealthKitRunningRepository` | I | `activities` | ST `JdbcHealthKitRunningTest`; AT `SharedAppleHealthGatewayTest` | Persistence tests | Executed (storage); unverified on device |
| F-106 | Health intelligence (HRV, steps, sleep trends) | Optional signals | Settings | `HealthIntelligenceScreen.kt` | A only | `health_observations` | AT | Source | Inspected: parity gap (documented) |
| F-107 | Duplicate activity reconciliation (recorded vs imported) | One physical run | Import | `PhysicalRunSessions`, `ActivityIdentity` | S | `activities` | ST `PhysicalRunSessionsTest` | Journeys R2 | Executed |
| F-108 | Evening reminders | Training nudges | Settings | `EveningReminders.java`, `AppleCoachReminders` | A+I | `settings` | AT `EveningRemindersTest`; ST `ReminderRulesContractTest` | Source | Inspected |
| F-109 | In-app updates (manifest check, verified download, installer) | Updates | Settings › App updates | `update/*` | A only | `release` | AT `AppUpdateTest` | Source, release verification | Inspected; verified in 9G |
| F-110 | Diagnostic export | Support | Settings | `DiagnosticExport.kt`, `DiagnosticReport.kt` | A+I | – | AT `RecordingDiagnosticsTest` | Security review | Inspected |
| F-111 | GPX import and export | Portability | Activity detail | `GpxFiles.kt`, `AppleGpxDecoder` | A+I | `activities` | ST `AppleGpxDecoderTest` | Source | Inspected |
| F-112 | Boot receiver (reschedule reminders) | Reliability | Device boot | `ReminderReceiver.java` | A | – | AT | Source | Inspected |
| F-113 | Native iOS recording accessory and banner | Lock-screen status | Recorder | `RecordingAccessoryContent` | I | – | ST `RecordingAccessoryContentTest` | Source | Unverified (needs a device) |
| F-114 | Health permission rationale activity | Health Connect policy | System | `HealthPermissionRationaleActivity.kt` | A | – | – | Security review | Inspected |

## Coverage summary

This is computed at A6 from the confirmed outcomes.
