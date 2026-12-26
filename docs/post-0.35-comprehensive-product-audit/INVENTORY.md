# Features and screens

Made by `scripts/audit/coverage.py` from `scripts/audit/inventory.py`. The same rows are in `data/` as CSV and JSON.

## Features

| ID | Feature | Purpose | Screens | Main code |
| --- | --- | --- | --- | --- |
| F01 | Onboarding and starting choice | Start with one sport; everything stays available | S001 S002 S003 S004 S005 S006 S007 S008 S009 | SharedStartingPath, OnboardingView |
| F02 | Today | What to do now, next seven days, unfinished work, quick starts | S010 S014 | SharedHomeScreen |
| F03 | Fatigue check-in | One question with reversible choices | S011 | domain/wellbeing |
| F04 | Weekly review and adjustments | Read the week, offer changes | S012 S013 | AdaptiveCoach, SharedWeeklyReviewContent |
| F05 | Running plan | Generated race or fitness plan | S020 S021 S022 S023 S024 | OriginalTrainingPlanGenerator, RaceSeasonPlanner |
| F06 | Calendar | All sports by day | S030 S031 S032 S033 | SharedActivityCalendarScreen |
| F07 | Race goals and seasons | Several races with priorities | S040 S041 S042 S043 S044 | RaceSeason, SqliteSeason |
| F08 | HYROX race and division | Division, standards, experience, stations | S045 S046 S047 | domain/hyrox |
| F09 | HYROX programme | Station work inside the strength programme | S049 | HyroxProgramme |
| F10 | HYROX pacing and race day | Splits, plan and checklist | S048 S050 | HyroxPacing |
| F11 | HYROX results and simulations | Results, comparison, simulation review | S051 | HyroxResults |
| F12 | Run Now | Start or build a run | S060 S061 | RunNowScreen, SpontaneousRun |
| F13 | GPS run recording and Live Coach | Record with spoken coaching | S062 S063 S064 S065 S066 S067 S070 S221 | RunRecordingService, AppleRunRecorder |
| F14 | Treadmill and past runs | Enter without GPS | S068 | shared indoor form |
| F15 | Run detail and editing | Splits, route, feeling, correction | S069 S080 S081 S082 S083 S085 | SharedRunDetailSections |
| F16 | Run comparison | Compare similar runs | S084 | SharedRunComparison |
| F17 | Running imports | Health Connect, Apple Health, GPX and FIT | S192 S086 | sharedHealth |
| F18 | Running progress | Trends, PBs, milestones, shoes | S090 S091 S092 S093 S094 | RunningAnalytics |
| F19 | Gym Now | Workout from time, equipment and recovery | S110 S111 S112 S113 | SharedGymNowCoordinator |
| F20 | Live strength workout | Sets, rest, correction, plates | S114 S118 S119 S120 S121 S122 S123 | GymExecutionEngine |
| F21 | Workout builder and templates | Own workouts, saved for reuse | S124 S125 S126 S127 S128 | GymPlanEditor, SqliteStructureTemplates |
| F22 | Structured conditioning | Supersets, circuits, AMRAP, EMOM, intervals, ladders | S115 S116 S125 | WorkoutStructure, ConditioningCoach |
| F23 | Mixed running and station workouts | Runs and stations one part at a time | S117 | BlockParts, RunSegment |
| F24 | Multi-metric logging | Load, reps, time, distance, calories | S114 S130 | ExerciseMeasurements |
| F25 | Past workout logging | Enter and edit history | S130 S131 S132 S133 | SharedHistoricalStrengthForm |
| F26 | Strength programme | Wizard, preview, session, moves | S140 S141 S142 S143 S145 S146 S147 S148 | StrengthProgrammeGenerator |
| F27 | Build my own programme | Manual programme editor | S144 | ConcreteStrengthProgrammeEditor, GymProgrammeGenerator |
| F28 | Strength goals | Target, feasibility, adjustment | S153 S154 S155 S156 | StrengthGoalPolicy |
| F29 | Strength progress | Volume, muscles, exercise trends | S150 S164 | StrengthAnalyticsEngine |
| F30 | Strength and conditioning personal bests | Recognised records and typed-in ones | S151 S152 | StrengthRecordPolicy |
| F31 | Recovery and muscle work | What was trained and how recently | S157 | TrainingRecovery |
| F32 | Exercise library and search | 511 exercises | S160 S161 S165 | ExerciseCatalog, ExerciseSearch |
| F33 | Exercise guides and muscle maps | Picture, steps, cues, muscles | S162 S163 | ExerciseGuideLibrary |
| F34 | Preparation, mobility and cooldown | Warm-ups and routines | S166 S167 | WarmUpSetPlanner, preparation |
| F35 | Bouldering sessions | Timer, problems, grades | S170 S171 S172 S173 S174 S175 S179 | domain/climbing |
| F36 | Climbing projects | Problems tried over time | S176 S177 S178 | ClimbingProjects |
| F37 | Gym colour grades | A gym's own scale | S180 | GymScale |
| F38 | Health data | Sleep, heart and body readings | S102 S103 S192 | HealthSignals |
| F39 | Weight and height | Entry and trend | S100 S101 | SqliteBodyMeasurements |
| F40 | Hybrid coordination | Spacing of hard days across sports | S010 S020 S030 | HybridCoordination |
| F41 | Widgets | Home Screen widgets and set-up | S202 S203 S204 S210 S211 S212 S213 | WidgetSnapshot |
| F42 | Reminders and notifications | Evening-before, rest timer | S193 S222 | reminders |
| F43 | Settings, units and appearance | Preferences | S190 S191 S194 S195 S201 | Settings |
| F44 | Backup and restore | Local and complete files | S196 S197 | SqliteBackupRepository, SqliteCompleteBackup |
| F45 | Storage and retention | Remove detailed recordings | S199 | RetentionPolicy |
| F46 | Diagnostics | Reviewed export, no personal content | S198 | DiagnosticStore |
| F47 | Application updates | Signed update check in the app | S194 | AppUpdateManifest |
| F48 | Delete local data | Erase everything on the phone | S200 | SqliteDataLifecycle |
| F49 | Training glossary | Plain meanings | S195 | TrainingGlossary |
| F50 | Dream route map | A city route shown on Home while preparing | S010 | DreamRouteExperience |
| F51 | Writing to Health Connect and Apple Health | Save finished runs and workouts | S192 | SharedHealthExportPanel |

## Screens and surfaces

| ID | Surface | Kind | Reach | Android opens it by | iPhone route | Needs |
| --- | --- | --- | --- | --- | --- | --- |
| S001 | Starting choice | step | Conditional | `welcome` | `welcome in IosScreens` | first start |
| S002 | Baseline: running you already do | step | Conditional | `baseline` | `Baseline` | running start |
| S003 | Baseline: fill gaps | form | Reachable | `manual` | `ManualBaseline` |  |
| S004 | Baseline: optional assessment | form | Reachable | `assessment` | `Assessment` |  |
| S005 | Goal setup 1: goal | step | Reachable | `goals` | `goal form` |  |
| S006 | Goal setup 2: approach | step | Reachable | `goals` | `goal form` |  |
| S007 | Goal setup 3: week | step | Reachable | `goals` | `goal form` |  |
| S008 | Goal setup 4: review and verdict | step | Reachable | `goals` | `goal form` |  |
| S009 | Date picker | dialog | Reachable | `FriendlyUi.kt` | `shared date picker` |  |
| S010 | Home (Today) | tab | Reachable | `home` | `Home` |  |
| S011 | How am I doing (check-in) | form | Reachable | `check-in` | `CheckIn` |  |
| S012 | Weekly coaching review | screen | Reachable | `weekly` | `Weekly` |  |
| S013 | Preview plan change | dialog | Conditional | `weekly` | `Weekly` | a proposal |
| S014 | Easier alternative after recovery | dialog | Conditional | `home` | `Home` | recent hard training |
| S020 | Plan (this week) | tab | Reachable | `plan` | `Plan` |  |
| S021 | Whole running plan | screen | Conditional | `running-plan` | `Plan` | a plan |
| S022 | Rebuild remaining programme | dialog | Conditional | `plan` | `Plan` | a plan |
| S023 | Planned workout | screen | Conditional | `workout/{id}` | `PlannedWorkout` | a plan |
| S024 | Choose recorded run | dialog | Conditional | `workout/{id}` | `PlannedWorkout` | a plan and a run |
| S030 | Calendar: list | tab | Reachable | `calendar` | `Calendar` |  |
| S031 | Calendar: week | tab | Reachable | `calendar` | `Calendar` |  |
| S032 | Calendar: month | tab | Reachable | `calendar` | `Calendar` |  |
| S033 | Calendar: day details | sheet | Reachable | `calendar` | `Calendar` |  |
| S040 | Races (season) | screen | Reachable | `races` | `Races` |  |
| S041 | Add or edit a race | form | Reachable | `races` | `Races` |  |
| S042 | Rebuild for the season | dialog | Conditional | `races` | `Races` | a plan |
| S043 | Remove race | dialog | Conditional | `races` | `Races` | a race |
| S044 | Race day (running) | screen | Conditional | `race?id=` | `RaceDay` | a race |
| S045 | HYROX set-up | form | Conditional | `races` | `Races` | a HYROX race |
| S046 | HYROX: Overview | screen | Conditional | `race?id=` | `RaceDay` | a HYROX race |
| S047 | HYROX: Stations | screen | Conditional | `race?id=` | `RaceDay` | a HYROX race |
| S048 | HYROX: Pacing | screen | Conditional | `race?id=` | `RaceDay` | a HYROX race |
| S049 | HYROX: Practice | screen | Conditional | `race?id=` | `RaceDay` | a HYROX race |
| S050 | HYROX: Race day | screen | Conditional | `race?id=` | `RaceDay` | a HYROX race |
| S051 | HYROX: Result | form | Conditional | `race?id=` | `RaceDay` | a HYROX race |
| S060 | Run Now | screen | Reachable | `run-now` | `Recording (choices on its first page)` |  |
| S061 | Run Now: step editor | dialog | Conditional | `run-now` | `-` | custom workout |
| S062 | Record a run: ready | screen | Reachable | `spontaneous-run, record-run, execute/` | `Recording` |  |
| S063 | Location permission notice | system | Conditional | `record-run` | `Recording` | permission denied |
| S064 | Record a run: live | screen | Conditional | `record-run` | `Recording` | location permission |
| S065 | Finish this run | dialog | Conditional | `record-run` | `Recording` | a live run |
| S066 | Discard this run | dialog | Conditional | `record-run` | `Recording` | a live run |
| S067 | Interrupted recording | dialog | Conditional | `record-run` | `Recording` | a recording cut short |
| S068 | Treadmill or manual run | form | Reachable | `run-now` | `Recording` |  |
| S069 | How did it feel | form | Conditional | `after a run` | `after a run` | a finished run |
| S070 | Race run | screen | Conditional | `race-run/` | `Recording` | race day |
| S080 | Run detail | screen | Conditional | `activity/{id}` | `Activity` | a run |
| S081 | Correct distance or time | dialog | Conditional | `activity/{id}` | `Activity` | a run |
| S082 | Delete this run | dialog | Conditional | `activity/{id}` | `Activity` | a run |
| S083 | Assign a shoe | dialog | Conditional | `activity/{id}` | `Activity` | a run and a shoe |
| S084 | Compare runs | screen | Conditional | `activity/{id}` | `Activity` | two runs |
| S085 | Link run to plan | dialog | Conditional | `activity/{id}` | `Activity` | a plan and a run |
| S086 | Workout and run history | screen | Reachable | `history?kind=` | `Results` |  |
| S090 | Progress | tab | Reachable | `progress` | `Progress` |  |
| S091 | Personal bests (running) | screen | Reachable | `progress/pbs` | `Results` |  |
| S092 | Training trends | screen | Reachable | `progress/trends` | `RunningTrends` |  |
| S093 | Recorded milestones | screen | Reachable | `achievements` | `Achievements` |  |
| S094 | Shoes | screen | Reachable | `shoes` | `Shoes` |  |
| S100 | Weight | screen | Reachable | `progress/weight, progress/body` | `Body` |  |
| S101 | Height and healthy-range settings | form | Reachable | `progress/body` | `Body` |  |
| S102 | Health | screen | Reachable | `progress/health` | `Health` |  |
| S103 | Health measure detail | screen | Conditional | `progress/health/{measure}` | `HealthDetail` | health data |
| S110 | Strength | tab | Reachable | `strength` | `Strength` |  |
| S111 | Gym Now: design a workout | screen | Reachable | `gym-now` | `Gym` |  |
| S112 | Gym Now: preview | screen | Reachable | `gym-now` | `Gym` |  |
| S113 | Replace an exercise | sheet | Conditional | `gym-now, gym-workout` | `Gym` | a workout |
| S114 | Live strength workout | screen | Conditional | `gym-workout` | `Gym` | a started workout |
| S115 | Live timed block | screen | Conditional | `gym-workout` | `Gym` | a block |
| S116 | End block and round editing | dialog | Conditional | `gym-workout` | `Gym` | a block |
| S117 | Runs and stations, one part at a time | screen | Conditional | `gym-workout` | `Gym` | a mixed workout |
| S118 | Add an exercise | dialog | Conditional | `gym-workout` | `Gym` | a started workout |
| S119 | Finish early | dialog | Conditional | `gym-workout` | `Gym` | a started workout |
| S120 | Discard unfinished workout | dialog | Conditional | `gym-workout` | `Gym` | a started workout |
| S121 | Workout summary | screen | Conditional | `gym-workout` | `Gym` | a finished workout |
| S122 | Write failed: reload | dialog | Conditional | `gym-workout` | `Gym` | a storage error |
| S123 | Plate calculator | dialog | Conditional | `gym-workout` | `Gym` | a barbell exercise |
| S124 | Build a workout | screen | Reachable | `gym-workout-builder` | `Gym(builder)` |  |
| S125 | Build a workout: blocks | form | Reachable | `gym-workout-builder` | `Gym(builder)` |  |
| S126 | Build a workout: exercise target | dialog | Conditional | `gym-workout-builder` | `Gym(builder)` | an exercise |
| S127 | Saved templates | screen | Reachable | `gym-workout-builder` | `Gym(builder)` |  |
| S128 | Choose exercise | dialog | Reachable | `ExercisePicker.kt` | `shared picker` |  |
| S130 | Log a past workout | form | Reachable | `strength/log, strength?date=` | `StrengthLog` |  |
| S131 | Past workout: conditioning block | dialog | Reachable | `strength/log` | `StrengthLog` |  |
| S132 | Past workout: guard dialogs | dialog | Conditional | `strength/log` | `StrengthLog` | unsaved changes |
| S133 | Strength workout detail | screen | Conditional | `strength/source/{id}` | `StrengthRecord` | a workout |
| S134 | Strength workout list | screen | Conditional | `strength/history` | `StrengthHistory` | iPhone only in practice: nothing opens the Android route |
| S140 | Strength programme | screen | Reachable | `gym` | `Programmes` |  |
| S141 | Programme wizard | form | Reachable | `gym-programme-templates` | `Programmes` |  |
| S142 | Programme preview | screen | Conditional | `gym-programme-review/{id}` | `Programmes` | a draft |
| S143 | Swap, progression and history of an exercise | dialog | Conditional | `gym-programme-review/` | `Programmes` | a draft |
| S144 | Build my own programme | screen | Reachable | `gym-programme-builder` | `Programmes` |  |
| S145 | Activate programme | dialog | Conditional | `gym-programme-review/` | `Programmes` | a draft |
| S146 | Planned strength session | screen | Conditional | `gym/session/{id}` | `Gym(date)` | a programme |
| S147 | Move or skip a session | dialog | Conditional | `gym/session/{id}` | `Gym(date)` | a programme |
| S148 | Keep as extra workout | dialog | Conditional | `gym-workout` | `Gym` | a programme |
| S150 | Strength progress | screen | Reachable | `strength/analytics` | `StrengthAnalytics` |  |
| S151 | Strength personal bests | screen | Reachable | `strength/pbs` | `StrengthRecords` |  |
| S152 | Earlier personal bests (typed in) | form | Reachable | `strength/pbs/history` | `StrengthHistoricalPbs` |  |
| S153 | Strength goals | screen | Reachable | `strength/goals` | `StrengthGoals` |  |
| S154 | Strength goal detail | screen | Conditional | `strength/goal/{id}` | `StrengthGoal` | a goal |
| S155 | Strength goal form | form | Reachable | `strength/goal-form` | `StrengthGoalForm` |  |
| S156 | Delete goal | dialog | Conditional | `strength/goal/{id}` | `StrengthGoal` | a goal |
| S157 | Recovery and muscle work | screen | Reachable | `strength/recovery` | `TrainingRecovery` |  |
| S160 | Exercise library | screen | Reachable | `exercises` | `Exercises` |  |
| S161 | Custom exercise | form | Reachable | `strength-custom-exercise` | `Exercises` |  |
| S162 | Exercise: Overview | screen | Reachable | `exercise/{id}` | `ExerciseProgress` |  |
| S163 | Exercise: How to | screen | Reachable | `exercise/{id}?section=` | `ExerciseProgress` |  |
| S164 | Exercise: Progress | screen | Reachable | `exercise/{id}?section=` | `ExerciseProgress` |  |
| S165 | Exclude an exercise | dialog | Reachable | `exercise/{id}` | `ExerciseProgress` |  |
| S166 | Routines | screen | Reachable | `routines` | `Routines` |  |
| S167 | Routine | screen | Reachable | `routine/{id}` | `Routine` |  |
| S170 | Bouldering home | screen | Reachable | `bouldering` | `Bouldering` |  |
| S171 | Bouldering session | screen | Reachable | `bouldering/session` | `BoulderingSession` |  |
| S172 | Add or edit problem | dialog | Conditional | `bouldering/session` | `BoulderingSession` | a session |
| S173 | Bouldering review | form | Conditional | `bouldering/review` | `BoulderingReview` | a session |
| S174 | Bouldering detail | screen | Conditional | `bouldering/detail/{id}` | `BoulderingDetail` | a saved session |
| S175 | Bouldering history | screen | Reachable | `bouldering/history` | `BoulderingHistory` |  |
| S176 | Climbing projects | screen | Reachable | `bouldering/projects` | `ClimbingProjects` |  |
| S177 | Climbing project | screen | Conditional | `bouldering/project/{id}` | `ClimbingProject` | a project |
| S178 | Project editor | dialog | Reachable | `bouldering/projects` | `ClimbingProjects` |  |
| S179 | Plan a climbing day | dialog | Reachable | `bouldering` | `Bouldering` |  |
| S180 | Gym colour grades | form | Reachable | `bouldering` | `Bouldering` |  |
| S190 | Settings | screen | Reachable | `settings` | `Settings sheet` |  |
| S191 | Settings: training | screen | Reachable | `settings` | `Settings sheet` |  |
| S192 | Settings: health connection | screen | Reachable | `settings` | `Settings sheet` |  |
| S193 | Settings: reminders | screen | Reachable | `settings` | `Settings sheet` |  |
| S194 | Settings: appearance and updates | screen | Reachable | `settings` | `Settings sheet` |  |
| S195 | Settings: training words | dialog | Reachable | `settings` | `Settings sheet` |  |
| S196 | Settings: backup and restore | screen | Reachable | `settings` | `Settings sheet` |  |
| S197 | Restore confirmation and result | dialog | Conditional | `settings` | `Settings sheet` | a file |
| S198 | Diagnostics review and export | dialog | Reachable | `settings` | `Settings sheet` |  |
| S199 | Storage and recording detail | screen | Reachable | `settings/storage` | `Settings sheet` |  |
| S200 | Delete local data | dialog | Reachable | `settings` | `Settings sheet` |  |
| S201 | Privacy, safety and licences | screen | Reachable | `settings` | `Settings sheet` |  |
| S202 | Widget settings list | screen | Reachable | `settings/widgets` | `Widgets` |  |
| S203 | Widget set-up with preview | screen | Conditional | `settings/widgets/{id}` | `WidgetSetup` | a placed widget (standard set-up always) |
| S204 | Widget set-up from the launcher | system | Conditional | `WidgetConfigureActivity` | `widget edit menu` | a launcher |
| S210 | Widget: Stride | widget | Conditional | `StrideWidget.kt` | `TrainingWidget.swift` | a launcher; iPhone needs the widget build |
| S211 | Widget: Clear | widget | Conditional | `ClearWidget.kt` | `TrainingWidget.swift` | a launcher |
| S212 | Widget: Agenda | widget | Conditional | `AgendaWidget.kt` | `TrainingWidget.swift` | a launcher |
| S213 | Lock Screen widget | widget | Conditional | `-` | `TrainingWidget.swift` | iPhone widget build |
| S220 | Health permission rationale | system | Conditional | `HealthPermissionRationaleActivity` | `-` | Health Connect |
| S221 | Recording notification | system | Conditional | `RunRecordingService` | `-` | a live run |
| S222 | Rest and reminder notifications | system | Conditional | `GymRestAlarmReceiver, reminders` | `local notifications` | permission |
| S223 | Old main activity | screen | Unreachable | `ui.MainActivity` | `-` | nothing starts it |
