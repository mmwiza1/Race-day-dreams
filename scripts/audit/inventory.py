#!/usr/bin/env python3
"""Audit only: the feature and screen inventories of the post-0.35 audit, as data.

SCREENS: id | name | kind | reach | android route or opener | iphone route | source | needs
kind: screen, tab, dialog, sheet, menu, form, step, widget, system. reach: R reachable, C conditional, U unreachable.
platform is derived: A when the iphone field is '-', I when the android field is '-', otherwise both.
"""
SCREENS = [l.split("|") for l in """
S001|Starting choice|step|C|welcome|welcome in IosScreens|Release08Screens.kt, shared|first start
S002|Baseline: running you already do|step|C|baseline|Baseline|BaselineScreens.kt, SharedBaseline*|running start
S003|Baseline: fill gaps|form|R|manual|ManualBaseline|SharedManualBaselineScreen.kt|
S004|Baseline: optional assessment|form|R|assessment|Assessment|SharedAssessment*|
S005|Goal setup 1: goal|step|R|goals|goal form|OnboardingView.java (Android), shared form (iPhone)|
S006|Goal setup 2: approach|step|R|goals|goal form|OnboardingView.java, shared|
S007|Goal setup 3: week|step|R|goals|goal form|OnboardingView.java, shared|
S008|Goal setup 4: review and verdict|step|R|goals|goal form|OnboardingView.java, shared|
S009|Date picker|dialog|R|FriendlyUi.kt|shared date picker|FriendlyUi.kt|
S010|Home (Today)|tab|R|home|Home|SharedHomeScreen.kt|
S011|How am I doing (check-in)|form|R|check-in|CheckIn|SharedCheckIn.kt|
S012|Weekly coaching review|screen|R|weekly|Weekly|SharedWeeklyReviewContent.kt|
S013|Preview plan change|dialog|C|weekly|Weekly|SharedWeeklyReviewContent.kt|a proposal
S014|Easier alternative after recovery|dialog|C|home|Home|SharedRecoveryContextCard.kt|recent hard training
S020|Plan (this week)|tab|R|plan|Plan|SharedTrainingPlanScreen.kt|
S021|Whole running plan|screen|C|running-plan|Plan|SharedTrainingPlanScreen.kt|a plan
S022|Rebuild remaining programme|dialog|C|plan|Plan|SharedTrainingPlanScreen.kt|a plan
S023|Planned workout|screen|C|workout/{id}|PlannedWorkout|SharedPlannedWorkoutScreen.kt|a plan
S024|Choose recorded run|dialog|C|workout/{id}|PlannedWorkout|SharedPlannedWorkoutScreen.kt|a plan and a run
S030|Calendar: list|tab|R|calendar|Calendar|SharedActivityCalendarScreen.kt|
S031|Calendar: week|tab|R|calendar|Calendar|SharedActivityCalendarScreen.kt|
S032|Calendar: month|tab|R|calendar|Calendar|SharedActivityCalendarScreen.kt|
S033|Calendar: day details|sheet|R|calendar|Calendar|SharedActivityCalendarScreen.kt|
S040|Races (season)|screen|R|races|Races|SharedRaceSeason.kt|
S041|Add or edit a race|form|R|races|Races|SharedRaceSeason.kt|
S042|Rebuild for the season|dialog|C|races|Races|SharedRaceSeason.kt|a plan
S043|Remove race|dialog|C|races|Races|SharedRaceSeason.kt|a race
S044|Race day (running)|screen|C|race?id=|RaceDay|SharedRaceDay.kt|a race
S045|HYROX set-up|form|C|races|Races|HyroxRaceForm.kt|a HYROX race
S046|HYROX: Overview|screen|C|race?id=|RaceDay|HyroxRaceDay.kt|a HYROX race
S047|HYROX: Stations|screen|C|race?id=|RaceDay|HyroxRaceDay.kt|a HYROX race
S048|HYROX: Pacing|screen|C|race?id=|RaceDay|HyroxRaceDay.kt|a HYROX race
S049|HYROX: Practice|screen|C|race?id=|RaceDay|HyroxRaceDay.kt|a HYROX race
S050|HYROX: Race day|screen|C|race?id=|RaceDay|HyroxRaceDay.kt|a HYROX race
S051|HYROX: Result|form|C|race?id=|RaceDay|HyroxRaceDay.kt|a HYROX race
S060|Run Now|screen|R|run-now|Recording (choices on its first page)|RunNowScreen.kt, AppleRecordingScreen.kt|
S061|Run Now: step editor|dialog|C|run-now|-|RunNowScreen.kt|custom workout
S062|Record a run: ready|screen|R|spontaneous-run, record-run, execute/|Recording|RecordingScreen.kt, AppleRecordingScreen.kt|
S063|Location permission notice|system|C|record-run|Recording|RecordingReadiness.kt|permission denied
S064|Record a run: live|screen|C|record-run|Recording|SharedActiveRunPanel.kt|location permission
S065|Finish this run|dialog|C|record-run|Recording|SharedActiveRunPanel.kt|a live run
S066|Discard this run|dialog|C|record-run|Recording|SharedActiveRunPanel.kt|a live run
S067|Interrupted recording|dialog|C|record-run|Recording|RecordingScreen.kt, AppleRecordingScreen.kt|a recording cut short
S068|Treadmill or manual run|form|R|run-now|Recording|shared indoor run form|
S069|How did it feel|form|C|after a run|after a run|RunFeedbackScreen.kt|a finished run
S070|Race run|screen|C|race-run/|Recording|RecordingScreen.kt|race day
S080|Run detail|screen|C|activity/{id}|Activity|ActivityScreens.kt, SharedRunDetailSections.kt|a run
S081|Correct distance or time|dialog|C|activity/{id}|Activity|SharedRunManagement.kt|a run
S082|Delete this run|dialog|C|activity/{id}|Activity|SharedRunManagement.kt|a run
S083|Assign a shoe|dialog|C|activity/{id}|Activity|ActivityScreens.kt|a run and a shoe
S084|Compare runs|screen|C|activity/{id}|Activity|SharedRunComparison*.kt|two runs
S085|Link run to plan|dialog|C|activity/{id}|Activity|SharedSpontaneousAssociation.kt|a plan and a run
S086|Workout and run history|screen|R|history?kind=|Results|WorkoutHistoryScreen.kt|
S090|Progress|tab|R|progress|Progress|DashboardScreens.kt, SharedDashboards.kt|
S091|Personal bests (running)|screen|R|progress/pbs|Results|ProgressScreens.kt|
S092|Training trends|screen|R|progress/trends|RunningTrends|SharedDashboards.kt|
S093|Recorded milestones|screen|R|achievements|Achievements|shared|
S094|Shoes|screen|R|shoes|Shoes|SupportingTrainingScreens.kt|
S100|Weight|screen|R|progress/weight, progress/body|Body|body/|
S101|Height and healthy-range settings|form|R|progress/body|Body|body/|
S102|Health|screen|R|progress/health|Health|HealthScreens.kt|
S103|Health measure detail|screen|C|progress/health/{measure}|HealthDetail|HealthScreens.kt|health data
S110|Strength|tab|R|strength|Strength|SharedStrengthTodayScreen.kt|
S111|Gym Now: design a workout|screen|R|gym-now|Gym|SharedGymNowScreen.kt|
S112|Gym Now: preview|screen|R|gym-now|Gym|SharedGymNowScreen.kt|
S113|Replace an exercise|sheet|C|gym-now, gym-workout|Gym|SharedGymSubstitutionSheet.kt|a workout
S114|Live strength workout|screen|C|gym-workout|Gym|SharedGymWorkoutScreen.kt|a started workout
S115|Live timed block|screen|C|gym-workout|Gym|SharedGymBlockLive.kt|a block
S116|End block and round editing|dialog|C|gym-workout|Gym|SharedGymBlockLive.kt|a block
S117|Runs and stations, one part at a time|screen|C|gym-workout|Gym|SharedGymPartsLive.kt|a mixed workout
S118|Add an exercise|dialog|C|gym-workout|Gym|SharedGymWorkoutScreen.kt|a started workout
S119|Finish early|dialog|C|gym-workout|Gym|SharedGymWorkoutScreen.kt|a started workout
S120|Discard unfinished workout|dialog|C|gym-workout|Gym|SharedGymWorkoutScreen.kt|a started workout
S121|Workout summary|screen|C|gym-workout|Gym|SharedGymWorkoutScreen.kt|a finished workout
S122|Write failed: reload|dialog|C|gym-workout|Gym|SharedGymWorkoutScreen.kt|a storage error
S123|Plate calculator|dialog|C|gym-workout|Gym|PlateCalculatorDialog.kt|a barbell exercise
S124|Build a workout|screen|R|gym-workout-builder|Gym(builder)|SharedGymWorkoutBuilderScreen.kt|
S125|Build a workout: blocks|form|R|gym-workout-builder|Gym(builder)|SharedGymBlockBuilder.kt|
S126|Build a workout: exercise target|dialog|C|gym-workout-builder|Gym(builder)|SharedGymWorkoutBuilderScreen.kt|an exercise
S127|Saved templates|screen|R|gym-workout-builder|Gym(builder)|SharedGymBlockBuilder.kt|
S128|Choose exercise|dialog|R|ExercisePicker.kt|shared picker|ExercisePicker.kt|
S130|Log a past workout|form|R|strength/log, strength?date=|StrengthLog|SharedHistoricalStrengthForm.kt|
S131|Past workout: conditioning block|dialog|R|strength/log|StrengthLog|HistoricalBlocks.kt|
S132|Past workout: guard dialogs|dialog|C|strength/log|StrengthLog|SharedHistoricalStrengthForm.kt|unsaved changes
S133|Strength workout detail|screen|C|strength/source/{id}|StrengthRecord|StrengthScreens.kt|a workout
S134|Strength workout list|screen|C|strength/history|StrengthHistory|StrengthScreens.kt|iPhone only in practice: nothing opens the Android route
S140|Strength programme|screen|R|gym|Programmes|GymProgrammeScreens.kt|
S141|Programme wizard|form|R|gym-programme-templates|Programmes|SharedStrengthGenerationScreen.kt|
S142|Programme preview|screen|C|gym-programme-review/{id}|Programmes|SharedStrengthGenerationScreen.kt|a draft
S143|Swap, progression and history of an exercise|dialog|C|gym-programme-review/|Programmes|SharedProgramme*Dialogs.kt|a draft
S144|Build my own programme|screen|R|gym-programme-builder|Programmes|SharedStrengthProgrammeBuilderScreen.kt|
S145|Activate programme|dialog|C|gym-programme-review/|Programmes|SharedStrengthGenerationScreen.kt|a draft
S146|Planned strength session|screen|C|gym/session/{id}|Gym(date)|GymProgrammeScreens.kt|a programme
S147|Move or skip a session|dialog|C|gym/session/{id}|Gym(date)|GymProgrammeScreens.kt|a programme
S148|Keep as extra workout|dialog|C|gym-workout|Gym|SharedGymAssociationCard.kt|a programme
S150|Strength progress|screen|R|strength/analytics|StrengthAnalytics|SharedDashboards.kt, StrengthInsights.kt|
S151|Strength personal bests|screen|R|strength/pbs|StrengthRecords|shared|
S152|Earlier personal bests (typed in)|form|R|strength/pbs/history|StrengthHistoricalPbs|SharedHistoricalPbScreen.kt|
S153|Strength goals|screen|R|strength/goals|StrengthGoals|SharedStrengthGoals.kt|
S154|Strength goal detail|screen|C|strength/goal/{id}|StrengthGoal|SharedStrengthGoals.kt|a goal
S155|Strength goal form|form|R|strength/goal-form|StrengthGoalForm|SharedStrengthGoals.kt|
S156|Delete goal|dialog|C|strength/goal/{id}|StrengthGoal|SharedStrengthGoals.kt|a goal
S157|Recovery and muscle work|screen|R|strength/recovery|TrainingRecovery|shared|
S160|Exercise library|screen|R|exercises|Exercises|SharedExerciseBrowseScreen.kt|
S161|Custom exercise|form|R|strength-custom-exercise|Exercises|SharedExerciseBrowseScreen.kt|
S162|Exercise: Overview|screen|R|exercise/{id}|ExerciseProgress|SharedExerciseDetail.kt|
S163|Exercise: How to|screen|R|exercise/{id}?section=|ExerciseProgress|SharedExerciseDetail.kt|
S164|Exercise: Progress|screen|R|exercise/{id}?section=|ExerciseProgress|SharedExerciseDetail.kt|
S165|Exclude an exercise|dialog|R|exercise/{id}|ExerciseProgress|ExerciseExclusionControl.kt|
S166|Routines|screen|R|routines|Routines|SupportingTrainingScreens.kt|
S167|Routine|screen|R|routine/{id}|Routine|SupportingTrainingScreens.kt|
S170|Bouldering home|screen|R|bouldering|Bouldering|SharedBouldering.kt|
S171|Bouldering session|screen|R|bouldering/session|BoulderingSession|SharedBouldering.kt|
S172|Add or edit problem|dialog|C|bouldering/session|BoulderingSession|SharedBouldering.kt|a session
S173|Bouldering review|form|C|bouldering/review|BoulderingReview|SharedBouldering.kt|a session
S174|Bouldering detail|screen|C|bouldering/detail/{id}|BoulderingDetail|SharedBouldering.kt|a saved session
S175|Bouldering history|screen|R|bouldering/history|BoulderingHistory|SharedBouldering.kt|
S176|Climbing projects|screen|R|bouldering/projects|ClimbingProjects|SharedClimbingProjects.kt|
S177|Climbing project|screen|C|bouldering/project/{id}|ClimbingProject|SharedClimbingProjects.kt|a project
S178|Project editor|dialog|R|bouldering/projects|ClimbingProjects|SharedClimbingProjects.kt|
S179|Plan a climbing day|dialog|R|bouldering|Bouldering|SharedClimbingProjects.kt|
S180|Gym colour grades|form|R|bouldering|Bouldering|GymScaleScreens.kt|
S190|Settings|screen|R|settings|Settings sheet|SettingsScreen.kt, AppleSettingsScreen.kt|
S191|Settings: training|screen|R|settings|Settings sheet|SettingsScreen.kt, AppleSettingsScreen.kt|
S192|Settings: health connection|screen|R|settings|Settings sheet|SettingsScreen.kt, AppleSettingsScreen.kt|
S193|Settings: reminders|screen|R|settings|Settings sheet|SettingsScreen.kt, AppleSettingsScreen.kt|
S194|Settings: appearance and updates|screen|R|settings|Settings sheet|AppUpdatesSettings.kt|
S195|Settings: training words|dialog|R|settings|Settings sheet|TrainingGlossaryDialog.kt|
S196|Settings: backup and restore|screen|R|settings|Settings sheet|SettingsScreen.kt, AppleSettingsScreen.kt|
S197|Restore confirmation and result|dialog|C|settings|Settings sheet|CoachActivity.kt, AppleSettingsScreen.kt|a file
S198|Diagnostics review and export|dialog|R|settings|Settings sheet|DiagnosticReview.kt, DiagnosticExport.kt|
S199|Storage and recording detail|screen|R|settings/storage|Settings sheet|StorageManagementScreen.kt|
S200|Delete local data|dialog|R|settings|Settings sheet|CoachActivity.kt|
S201|Privacy, safety and licences|screen|R|settings|Settings sheet|SettingsScreen.kt|
S202|Widget settings list|screen|R|settings/widgets|Widgets|WidgetScreens.kt|
S203|Widget set-up with preview|screen|C|settings/widgets/{id}|WidgetSetup|WidgetScreens.kt, WidgetSetup.kt|a placed widget (standard set-up always)
S204|Widget set-up from the launcher|system|C|WidgetConfigureActivity|widget edit menu|WidgetScreens.kt|a launcher
S210|Widget: Stride|widget|C|StrideWidget.kt|TrainingWidget.swift|widgets/|a launcher; iPhone needs the widget build
S211|Widget: Clear|widget|C|ClearWidget.kt|TrainingWidget.swift|widgets/|a launcher
S212|Widget: Agenda|widget|C|AgendaWidget.kt|TrainingWidget.swift|widgets/|a launcher
S213|Lock Screen widget|widget|C|-|TrainingWidget.swift|iosApp/TrainingWidget|iPhone widget build
S220|Health permission rationale|system|C|HealthPermissionRationaleActivity|-|HealthPermissionRationaleActivity.kt|Health Connect
S221|Recording notification|system|C|RunRecordingService|-|RunRecordingService.kt|a live run
S222|Rest and reminder notifications|system|C|GymRestAlarmReceiver, reminders|local notifications|reminders|permission
S223|Old main activity|screen|U|ui.MainActivity|-|ui/MainActivity.java|nothing starts it
""".strip().splitlines()]

FEATURES = [l.split("|") for l in """
F01|Onboarding and starting choice|Start with one sport; everything stays available|S001 S002 S003 S004 S005 S006 S007 S008 S009|SharedStartingPath, OnboardingView
F02|Today|What to do now, next seven days, unfinished work, quick starts|S010 S014|SharedHomeScreen
F03|Fatigue check-in|One question with reversible choices|S011|domain/wellbeing
F04|Weekly review and adjustments|Read the week, offer changes|S012 S013|AdaptiveCoach, SharedWeeklyReviewContent
F05|Running plan|Generated race or fitness plan|S020 S021 S022 S023 S024|OriginalTrainingPlanGenerator, RaceSeasonPlanner
F06|Calendar|All sports by day|S030 S031 S032 S033|SharedActivityCalendarScreen
F07|Race goals and seasons|Several races with priorities|S040 S041 S042 S043 S044|RaceSeason, SqliteSeason
F08|HYROX race and division|Division, standards, experience, stations|S045 S046 S047|domain/hyrox
F09|HYROX programme|Station work inside the strength programme|S049|HyroxProgramme
F10|HYROX pacing and race day|Splits, plan and checklist|S048 S050|HyroxPacing
F11|HYROX results and simulations|Results, comparison, simulation review|S051|HyroxResults
F12|Run Now|Start or build a run|S060 S061|RunNowScreen, SpontaneousRun
F13|GPS run recording and Live Coach|Record with spoken coaching|S062 S063 S064 S065 S066 S067 S070 S221|RunRecordingService, AppleRunRecorder
F14|Treadmill and past runs|Enter without GPS|S068|shared indoor form
F15|Run detail and editing|Splits, route, feeling, correction|S069 S080 S081 S082 S083 S085|SharedRunDetailSections
F16|Run comparison|Compare similar runs|S084|SharedRunComparison
F17|Running imports|Health Connect, Apple Health, GPX and FIT|S192 S086|sharedHealth
F18|Running progress|Trends, PBs, milestones, shoes|S090 S091 S092 S093 S094|RunningAnalytics
F19|Gym Now|Workout from time, equipment and recovery|S110 S111 S112 S113|SharedGymNowCoordinator
F20|Live strength workout|Sets, rest, correction, plates|S114 S118 S119 S120 S121 S122 S123|GymExecutionEngine
F21|Workout builder and templates|Own workouts, saved for reuse|S124 S125 S126 S127 S128|GymPlanEditor, SqliteStructureTemplates
F22|Structured conditioning|Supersets, circuits, AMRAP, EMOM, intervals, ladders|S115 S116 S125|WorkoutStructure, ConditioningCoach
F23|Mixed running and station workouts|Runs and stations one part at a time|S117|BlockParts, RunSegment
F24|Multi-metric logging|Load, reps, time, distance, calories|S114 S130|ExerciseMeasurements
F25|Past workout logging|Enter and edit history|S130 S131 S132 S133|SharedHistoricalStrengthForm
F26|Strength programme|Wizard, preview, session, moves|S140 S141 S142 S143 S145 S146 S147 S148|StrengthProgrammeGenerator
F27|Build my own programme|Manual programme editor|S144|ConcreteStrengthProgrammeEditor, GymProgrammeGenerator
F28|Strength goals|Target, feasibility, adjustment|S153 S154 S155 S156|StrengthGoalPolicy
F29|Strength progress|Volume, muscles, exercise trends|S150 S164|StrengthAnalyticsEngine
F30|Strength and conditioning personal bests|Recognised records and typed-in ones|S151 S152|StrengthRecordPolicy
F31|Recovery and muscle work|What was trained and how recently|S157|TrainingRecovery
F32|Exercise library and search|511 exercises|S160 S161 S165|ExerciseCatalog, ExerciseSearch
F33|Exercise guides and muscle maps|Picture, steps, cues, muscles|S162 S163|ExerciseGuideLibrary
F34|Preparation, mobility and cooldown|Warm-ups and routines|S166 S167|WarmUpSetPlanner, preparation
F35|Bouldering sessions|Timer, problems, grades|S170 S171 S172 S173 S174 S175 S179|domain/climbing
F36|Climbing projects|Problems tried over time|S176 S177 S178|ClimbingProjects
F37|Gym colour grades|A gym's own scale|S180|GymScale
F38|Health data|Sleep, heart and body readings|S102 S103 S192|HealthSignals
F39|Weight and height|Entry and trend|S100 S101|SqliteBodyMeasurements
F40|Hybrid coordination|Spacing of hard days across sports|S010 S020 S030|HybridCoordination
F41|Widgets|Home Screen widgets and set-up|S202 S203 S204 S210 S211 S212 S213|WidgetSnapshot
F42|Reminders and notifications|Evening-before, rest timer|S193 S222|reminders
F43|Settings, units and appearance|Preferences|S190 S191 S194 S195 S201|Settings
F44|Backup and restore|Local and complete files|S196 S197|SqliteBackupRepository, SqliteCompleteBackup
F45|Storage and retention|Remove detailed recordings|S199|RetentionPolicy
F46|Diagnostics|Reviewed export, no personal content|S198|DiagnosticStore
F47|Application updates|Signed update check in the app|S194|AppUpdateManifest
F48|Delete local data|Erase everything on the phone|S200|SqliteDataLifecycle
F49|Training glossary|Plain meanings|S195|TrainingGlossary
F50|Dream route map|A city route shown on Home while preparing|S010|DreamRouteExperience
F51|Writing to Health Connect and Apple Health|Save finished runs and workouts|S192|SharedHealthExportPanel
""".strip().splitlines()]
JOURNEYS = [l.split("|") for l in """
J01|New runner sets up and gets a plan
J02|New strength athlete starts without running questions
J03|New climber records a first session
J04|Hybrid athlete restores a history and builds a plan
J05|Record a GPS run and review it
J06|Log a treadmill run
J07|Gym Now: design, start, finish, see it in Progress
J08|Build a timed workout, do it, reuse it
J09|Log a past workout, edit it, delete it
J10|Create a strength programme and activate it
J11|Set a strength goal and see it change the programme
J12|Enter three half marathons and a HYROX
J13|HYROX preparation from set-up to pacing
J14|HYROX result
J15|Check in when tired and accept a change
J16|Weekly review
J17|Find an exercise and learn it
J18|Bouldering session with a project
J19|Move and skip sessions
J20|Interrupted workout is recovered
J21|Back up, erase, restore
J22|Widget is set up and matches the app
J23|Update from the previous version
J24|Health data connected, denied and revoked
J25|Returning after a break
J26|Large text and small screen
J27|Diagnostics exported and reviewed
J28|Season of several years stays usable
""".strip().splitlines()]

def screens():
    for i, name, kind, reach, a, ios, src, need in SCREENS:
        p = "Android" if ios == "-" else "iPhone" if a == "-" else "Android and iPhone"
        yield dict(id=i, name=name, kind=kind, reach={"R": "Reachable", "C": "Conditional", "U": "Unreachable"}[reach], platforms=p, android=a, iphone=ios, source=src, needs=need)
