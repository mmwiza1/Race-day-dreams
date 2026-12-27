# 0.36 checkpoint 22A: investigation, baselines and target architecture

Baseline: 0.35.1-test1 (53), `main` at `84a7b5671`. Paths are under
`sharedDomain/src/commonMain/kotlin/org/racedaydreams/domain/` unless another module is named.

## 1. The short version

- The app has two generators, two programme types, two editors and two stores. They have different
  strengths, and neither is good enough alone.
- The **older** one builds the better *session*. It fills the time, eases off near races, rebuilds
  after a break and keeps heavy leg work away from hard runs. Gym Now is built on it.
- The **current** one builds the better *plan*. It has phases, templates, any length to 26 weeks,
  drafts, revisions, reviewed edits and season awareness. Its sessions are a fixed list of exercises
  with a fixed number of sets. It can only take work away, never add it.
- That is the cause of COACH-05. A beginner gets 13–26 minutes whether they ask for 30 or 90.
- The programme type and store of the current system, with the session building of the older one,
  is the target. Neither generator survives as it is.

## 2. What exists

| Part | Older (six-week blocks) | Current |
| --- | --- | --- |
| Generator | `strength/GymProgrammeGenerator.kt` (965 lines) and `ProgrammeSlots.kt` (592) | `strength/StrengthProgrammeGenerator.kt` (763) |
| Type | `GymProgramme.kt` (318) | `StrengthProgramme.kt` (286) |
| Session time | `ProgrammeTime.kt` | `StrengthWorkoutBudget.kt` (58): a second, different estimate |
| Edits | `GymPlanEditor.kt` (186), `MissedStrengthSessions.kt` (144) | `StrengthProgrammeEditor`, `ConcreteStrengthProgrammeEditor`, `StrengthProgrammeDraft` |
| Commands | `SharedGymProgrammeOperations`, `StrengthCoordinator`, Android `GymProgrammeOperations` | `SharedStrengthGenerationCoordinator`, `SharedStrengthProgrammeCoordinator` |
| Screens | Android `GymProgrammeScreens.kt`; iPhone `AppleLegacyProgramme` | `SharedStrengthGenerationScreen`, `SharedStrengthProgrammeBuilderScreen`, `AuthoredProgrammeOverview` |
| Store | `gym_plan_versions`, `gym_current`, `gym_progression_decisions` | `strength_programme_*` (revisions, blocks, sessions, current, decisions, drafts) |

Only one programme can be active: starting a current one clears `gym_current`. Since 0.35.1 nobody can
start a *new* older block from a first-time screen, but someone who has one can still regenerate,
move, skip, reduce and swap on Android. On iPhone they can only read it.

```mermaid
flowchart TD
  subgraph Screens
    CP[Create programme] ; BP[Build programme] ; OLD[Older block screens, Android] ; GN[Gym Now]
  end
  CP --> SG[StrengthProgrammeGenerator]
  BP --> DR[Programme drafts]
  OLD --> GG[GymProgrammeGenerator]
  GN --> GW[GymNowWorkouts] --> GG
  GG --> PS[ProgrammeSlots] & PT[ProgrammeTime] & PA[ProgrammeAdaptation]
  SG --> SB[StrengthWorkoutBudget]
  GN --> CC[ConditioningCoach] --> GW
  SG --> HP[HyroxProgramme] --> HS[HyroxSessions]
  SG & DR --> T2[(strength_programme tables)]
  GG --> T1[(gym_plan tables)]
  T1 & T2 --> SR[SharedCoachSnapshotReader]
  SR --> A[gymProgramme] & B[authoredGymProgramme]
  A & B --> USE[Today, Plan, calendar, Strength, widgets, goals, recovery, history]
  WD[WorkoutDuration, the time people see] --> USE
  PT --> WD
```

## 3. Who uses them

Every reader below handles both types, usually as "current one, or else the older one".

| Area | Where | Uses |
| --- | --- | --- |
| Today, Strength | `SharedHomeScreen`, `SharedDashboards`, `StrengthTodaySummary`, `StrengthCoachingNotes` | both |
| Plan, calendar | `SharedTrainingPlanScreen`, `SharedActivityCalendarScreen`, `CalendarData`, `SharedPlannedWorkoutScreen`, `AppleCalendar` | both |
| Gym Now | `SharedGymNowCoordinator` (start, swap, preparation, today's session) | both; **generates** with the older |
| Running, recovery | `WorkoutContext`, `TrainingRecovery`, `HybridCoordination`, `TrainingSessions`, `CheckInCarryOver` | both; rules borrowed from the older generator |
| Conditioning | `ConditioningCoach.strengthBlock` | Gym Now, so the older generator |
| HYROX | `HyroxProgramme`, `HyroxSessions`, `HyroxActions`, `HyroxRaceDay` | current only |
| Bouldering | `SharedStrengthGenerationCoordinator` keeps climbing days clear | current only |
| Goals | `StrengthGoalPolicy`, `StrengthGoalText`, `SharedStrengthGoals` | both |
| Health | no direct use; reaches strength through recovery and the check-in | neither |
| Preparation, execution | `StrengthPreparation`, `GymWorkoutAdapter`, `GymWorkoutSourceValidator`, `StartingLoad`, `WarmUpSetPlanner` | both |
| History, Progress | `GymWorkoutAssociation`, `programmeLinks`, `rememberProgrammeCompletion` | both, by programme key |
| Widgets | `WidgetSnapshot`, `TrainingWidget` | both |
| Backup | `LegacyGymProgrammeArchiveJson`, `StrengthProgrammingArchiveJson`, `SqliteApplicationBackupRestore` | both |
| Diagnostics | `DiagnosticExport`, `AppleSettingsScreen` | both (yes or no only) |

Hidden dependencies: `GymProgramme`'s goal, priority, experience and effort choices and its equipment
names are the app's vocabulary. `GymProgramme.Prescription` is the older generator's output.
`expectedMinutes` in every stored current workout is checked against `StrengthWorkoutBudget` when a
change is activated, so that estimate cannot simply be deleted. Finished workouts point to an older
block by `id:vN`; that evidence must stay readable for good.

## 4. What each can do

**Better** marks behaviour to keep. 

| Area | Older generator | Current generator |
| --- | --- | --- |
| Experience | Sets, exercise difficulty, limits | Exercise count (4/6/7) and sets |
| Equipment | Named kit | Exact capabilities. **Better** |
| Eligibility | Ordered choices with fallbacks. **Better** | Strict suitability, then first by name |
| Movement patterns | Full slot list, extra slots from 60 min. **Better** | 4–7 patterns |
| Muscle groups | Lower/upper emphasis, focused muscle groups. **Better** | By split only |
| Substitutions | Same category only | Substitution engine with reasons. **Better** |
| Strength goals | Placements in the week. **Better** | Goal slots inside phases |
| General, muscle, endurance | Repetitions by goal; no endurance | Same goals, repetitions by phase. **Better** |
| Running support | Priority, conflict checks. **Better** | Avoids demanding days |
| Climbing | None | Keeps climbing days clear. **Better** |
| HYROX, conditioning | None | HYROX days added on top. **Better** |
| Programme length | Always six weeks | 1–26 weeks, phases, templates. **Better** |
| Session length | Fills time within limits. **Better** | Cuts to fit, never adds |
| Progression | Load reference on one session | Reviewed progression. **Better** |
| Recovery | Lighter week from recent training. **Better** | Planned recovery weeks |
| Races | Race and adjacent weeks from the run plan. **Better** | One set less in a race week; whole season known |
| After a break | Rebuilds after 21 days, more after 56. **Better** | None |
| Scheduling | Spreads days | Avoids runs, races, climbing. **Better** |
| History | Used. **Better** | Not used |
| Preferences | Favourites, exclusions | Favourites, exclusions |
| Editing | Move, skip, fewer sets, swap (Android) | Full editing with drafts; no quick move or skip |
| Missed sessions | Advice | **None** |
| Data | One JSON text per version | Normalised, revisions, decisions. **Better** |

Not worth keeping: the fixed six weeks, the lengths limited to 75 minutes, swaps by category alone,
lower-case phase names, the second time estimate, and an alphabetical last resort.

## 5. Baselines, reproduced on 0.35.1

`AuditDuration035Test` was run again on this branch. Both tables are **identical** to the audit's.
`SessionLength036Test` adds conditioning, HYROX and where the minutes go:
[`data/baseline-0.35.1-session-length.tsv`](data/baseline-0.35.1-session-length.tsv).

Planned minutes, mean (shortest–longest), across bodyweight, dumbbells and a full gym:

| Asked | Programme: beginner | intermediate | experienced | Gym Now: beginner | intermediate | experienced |
| --- | --- | --- | --- | --- | --- | --- |
| 20 | 18 (11–22) | 21 (18–25) | 21 (18–25) | 18 (17–19) | 18 (17–19) | 18 (17–19) |
| 30 | 21 (13–26) | 31 (23–37) | 31 (23–37) | 30 (29–30) | 29 (26–30) | 29 (26–30) |
| 45 | 21 (13–26) | 42 (28–52) | 45 (28–54) | 40 (34–44) | 42 (35–45) | 42 (35–45) |
| 60 | 21 (13–26) | 42 (28–52) | 46 (28–57) | 41 (35–45) | 50 (35–60) | 51 (35–60) |
| 75 | 21 (13–26) | 42 (28–52) | 46 (28–57) | 41 (35–45) | 52 (35–67) | 56 (35–75) |
| 90 | 21 (13–26) | 42 (28–52) | 46 (28–57) | cannot be asked for | | |

The audit's figures of 44, 45 and 45 minutes for a full gym were for one athlete type (running
first, beginner); others reach 60 to 75. Conditioning gives 50–58 minutes for 60 and 67–86 for 90.
HYROX for 60 minutes: runs and stations 24 (first race) or 30, stations 31 or 38, part simulation
36 or 41.

Where 60 minutes went in a full gym, balanced priority, minutes:

| | Total | Preparation | Ramp-ups | Work | Rest | Changes | Conditioning | Cooldown |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Programme, beginner | 20 | 5 | 1 | 7 | 4 | 4 | – | – |
| Programme, intermediate | 49 | 5 | 6 | 16 | 13 | 9 | – | – |
| Gym Now, beginner | 44 | 5 | 9 | 11 | 11 | 8 | – | – |
| Gym Now, intermediate | 60 | 5 | 9 | 15 | 21 | 10 | – | – |
| Conditioning, beginner | 50 | 8 | – | – | – | 4 | 33 | 5 |
| HYROX runs and stations, first race | 24 | 10 | – | – | – | – | 11 | 3 |

No maker plans optional accessories as such, and no lifting session includes a cooldown.

### Why sessions are short

| Cause | Where it applies |
| --- | --- |
| Fixed exercise count | Current programmes: 4, 6 or 7 by level. The main cause |
| Fixed sets | Current programmes: 2 or 3, fewer in the first and recovery weeks |
| Generator design | Current programmes only reduce. HYROX lists sizes from large to small and stops at the first that fits, and its largest is 4 rounds of 4 stations |
| Set limits | Gym Now: 16 sets for beginners and for running first, 3 sets each |
| Equipment and missing patterns | Bodyweight: few eligible exercises, so 35 minutes is the most |
| Eligibility | Beginners with bodyweight lose the pulling pattern (COACH-06) |
| Goal limits | Power keeps to 5 exercises |
| Recovery safeguards | Conditioning blocks stop at 10 or 14 minutes each; race and recovery weeks |
| Time estimate | Programmes used one estimate to plan and another to display, up to 7 min apart. It also let 20 and 30 minute sessions run **over**: 25 for 20, 37 for 30 |
| Presentation | The preview repeats the length asked for, and never says that the session is shorter |

## 6. Target architecture

```mermaid
flowchart TD
  CP[Create programme] --> PG
  GN[Gym Now] --> SC
  PG[StrengthProgrammeGenerator<br/>the one way to make a programme] --> PL[Plan rules: phases, days, races, climbing, breaks]
  PL --> SC[SessionComposer<br/>the one way to make a lifting session]
  SC --> SL[Slots and exercise choice] & PR[Sets, repetitions, rest] & LEN[Length policy]
  CC[ConditioningCoach] --> SC
  CC & HS[HyroxSessions] --> LEN
  LEN --> WD[WorkoutDuration, the one estimate]
  PG --> HP[HyroxProgramme] --> HS
  PG & BP[Build programme] --> ED[One draft, one editor] --> ST[(strength_programme tables)]
  ST --> P[One programme in the app state] --> USE[All screens, widgets, recovery, goals]
  OLDT[(older tables, read-only)] -- converted once --> ST
```

| Component | Owns | Must not |
| --- | --- | --- |
| `StrengthProgramme` | What a programme is | Know how it was made |
| `StrengthProgrammeGenerator` | Weeks, phases, days, races, climbing, breaks | Choose exercises or count minutes |
| `SessionComposer` (new, from the older generator) | Slots, choice, sets, filling the time, reasons when short | Know dates or storage |
| `SessionLength` (new) | Requested, estimated, hard limit, the 15% band, reasons | Invent work |
| `WorkoutDuration` / `ProgrammeTime` | The only time estimate | – |
| `ExerciseSubstitutionEngine` | Every alternative | – |
| `StrengthProgressionAdvisor`, goal guides | Every load or repetition step | – |
| `ProgrammeAdaptation`, `TrainingRecovery` | Lighter weeks, rebuilding, run conflicts | – |
| `ConditioningCoach`, `HyroxSessions` | Their own work rules | Keep their own time or storage rules |
| `SqliteStrengthProgramming` | The active programme and its history | Hold older blocks as active |

Conditioning and HYROX keep their own rules: rounds, stations and race order are different work from
sets. They share length, time, storage and editing.

### Moving older programmes

- One function converts an active older block, in one transaction, when the database is opened and
  after a backup is restored. It does nothing when there is none, so it is safe to repeat.
- The new programme's identity is derived from the old one. Session identities, dates, titles,
  exercises, sets, repetitions, effort, rest and load references are copied exactly. Nothing is
  regenerated.
- The older versions and decisions stay in their tables, read-only. Finished workouts keep pointing at
  them, and links to the older identity count for the converted programme. That keeps completed
  sessions done and protected from edits.
- A workout in progress keeps its older source and can still be finished.
- If anything in a block cannot be converted, the transaction is undone, the block stays as it was,
  and diagnostics record a category without personal data.
- Two rules must widen first: a programme week may be empty (all its sessions skipped), and a session
  the athlete moved to another day may stay there when something else is edited.

### Expected removal

`GymProgrammeGenerator`, `GymPlanEditor`, `SharedGymProgrammeOperations`, the older half of
`StrengthCoordinator`, Android `GymProgrammeOperations` and `GymProgrammeScreens`, iPhone
`AppleLegacyProgramme`, the "or else the older one" branches in every reader, and the older write
paths. **Kept**, with the reason: `GymProgramme` as vocabulary and the record of past blocks; its
payload readers for history, linked workouts and old backups; `StrengthWorkoutBudget` only if stored
values need it.

### Risks

| Risk | Answer |
| --- | --- |
| Losing or changing someone's programme | Real-database tests, repeat and interruption tests, signed upgrade |
| Completed sessions shown as not done | Links tested before and after conversion, and in a backup |
| Old backups | Restore tests from every programme shape |
| Longer sessions that are too much | Weekly set limits and level caps, from 22B; simulations |
| Gym Now changes unexpectedly | Before and after tables for every length and level |
| HYROX and goals built on current sessions | Their simulations run unchanged |

### Tests

Composer and length rules in common tests; every maker at every length (`SessionLength036Test`);
conversion on the real SQLite store with a before and after comparison; backup round trips; journeys
in `CriticalJourneysTest`; the existing 0.28, 0.33, 0.34 and 0.35 simulations; the permanent signed
upgrade with an older programme and a HYROX race.

## 7. Limits of this investigation

Times are estimates by the app's own model, not recordings of people training. The model is reviewed
in 22B. No phone was used.
