# 0.37 checkpoint 23A: how coaching works today, and what goes wrong

Baseline: 0.36.0-test1 (54), `main` at `a88285e07`. Nothing in the app was changed for this checkpoint.
Paths are under `sharedDomain/src/commonMain/kotlin/org/racedaydreams/domain/` unless another module is named.
All athletes, dates, loads and races are invented.

## 1. The short version

- The app has one planner for running, one for strength, and one that turns some strength days into HYROX days. Each
  reads what the one before it made. That order works and is kept.
- The planners share dates, but not what a day asks of the body. The strength planner already keeps demanding leg work
  away from hard runs, **except** when the athlete has a leg goal. Then it protects the whole session, not only the goal lift.
- Advice about the week is written afterwards. It cannot see a season without a rest day, because it only looks for seven
  *demanding* days in seven.
- All seven findings are reproduced. Six are defects in shared code, so both platforms have them.
- Three suspicions from 0.36 are **not** defects: weekly set totals, warm-up time, and most weeks without stations.
- Two new problems were found: single-leg work has almost gone for hybrid athletes, and the reason given for a
  week without stations is wrong.

## 2. How it fits together

```mermaid
flowchart LR
  subgraph Athlete
    G[Goals, races, priorities] ; A[Days and time] ; R[Recorded training and effort] ; C[Check-ins] ; H[Health readings]
  end
  G & A & R --> RS[RaceSeasonPlanner] --> RP[OriginalTrainingPlanGenerator]
  RP -->|demanding run dates| SG[StrengthProgrammeGenerator]
  G & A & R --> SG
  SG --> HX[HyroxProgramme]
  RP -->|leg-loading run dates| HX
  G & R --> HX
  RP & SG & HX --> S[Saved programmes]
  S & R --> HC[HybridCoordination: advice]
  C & H --> CG[CheckInGuidance: choices]
  HC & CG --> HOME[Home]
  CG -->|accepted| AA[AcceptedAdjustment] --> S
  R --> WC[WeeklyCoaching] --> HOME
```

| Question | One authority | Notes |
| --- | --- | --- |
| Which races are built towards | `coaching/RaceSeasonPlanner.kt` | Main, second main after recovery, or inside training |
| Weekly running and long runs | `coaching/OriginalTrainingPlanGenerator.kt` | Growth about 7% a week, every fourth week lighter |
| Is a run demanding | `strength/RunConflicts.demanding` | Long, intervals, threshold, race pace, progression, race, time trial |
| Is a lifting session hard on the legs | `strength/TrainingExposure.kt` | Sets weighted by the exercise's own demand; a calf raise counts little |
| Which exercises, how many sets | `strength/ProgrammeGeneration.kt`, `ProgrammeSlots.kt`, `SessionLength.kt` | 0.36 architecture |
| Strength goals | `strength/StrengthGoalCoaching.kt` | Placed on sessions before the dates are chosen |
| HYROX days | `hyrox/HyroxProgramme.kt` | Replaces a strength day; never adds one |
| Recovery after a race | `coaching/PostRaceRecovery.kt` | Easy days, then no hard session |
| Several sports in a week | `recovery/HybridCoordination.kt` | Advice only |
| How someone feels | `wellbeing/CheckInGuidance.kt` | Choices only; nothing changes until accepted |
| Accepted changes after a rebuild | `sharedUi/.../application/CheckInCarryOver.kt` | Applied again, or explained |
| Missed sessions, lighter weeks | `strength/MissedStrengthSessions.kt`, `strength/ProgrammeAdaptation.kt`, `coaching/WeeklyCoaching.kt` | |
| Watch readings | `recovery/RecoverySignals.kt` | Personal baselines; may only prompt a question |

## 3. The seven findings, reproduced

| Finding | What happens in 0.36 | Root cause |
| --- | --- | --- |
| COACH-01 | 127 days in a row with training; no note | `HybridCoordination.noEasierDay` needs all of the next 7 days to be demanding. One easy run hides it |
| COACH-02 | 24.0 → 32.3 → **43.1 km** in the third and second weeks before HYROX, above the season's earlier 41.5 | A later block gets its own ceiling from a projected baseline. It is not told what the season has already reached, nor what the recovery weeks were |
| COACH-03 | Marathon 45.2 km and 20.3 km long run at both 16 and 24 weeks; half 40.0 and 16.0 | One ceiling for the whole plan, from the first week's running. It is reached in about week 13 and then held |
| COACH-04 | 800–1,200 m of running inside HYROX workouts; no part simulation, and nothing says so | A part simulation needs the last free day of a certain week. If it is blocked, nothing is recorded |
| DATA-01 | 14.5 km recorded against a "week" of 6.7 km when a plan starts on a Friday | `DashboardAnalytics.plannedWeek` adds only planned runs; the screen compares them with the whole week |
| UX-02 | "Still learning your training" and "0 / 0 planned runs completed" beside 20 km of recorded running | `HomeCoachingSummary` and `WeeklyReviewData` treat "no plan that week" as "nothing known" |
| NAV-03 | Calendar opens on a list called "Recorded runs · list view" | `calendarView` starts as "List", which is the run history |

## 4. The season with three half marathons

Synthetic: 32 km a week, runs on Sunday, Tuesday, Thursday and Saturday, gym on Monday, Wednesday and Friday, squat goal
100 kg × 10 from 87 kg, halves on 9, 16 (main) and 30 May, HYROX on 26 June. Tables: `data/before/`.

**Why there is no rest day.** The athlete chose four running days and three gym days that never overlap, so all seven are
taken. The app respects that and says nothing. The days are not all hard: an ordinary week has five demanding leg days and two easy runs.

**Consecutive hard days.** Sunday long run, Monday squats, Tuesday threshold, Wednesday stations: four demanding leg days in
a row, in most weeks from January to April. Thursday and Saturday are easy runs.

**Leg work before hard runs.** 19 gym sessions with demanding leg work fall the day before a hard run. The 99 leg sets
counted earlier are 55 heavy or demanding ones; the rest are lighter. All 19 are the Monday squat day before Tuesday's run. None
falls before the long run. For athletes **without** a leg goal the count is 0: the planner already avoids it.

**Weeks without stations.** 11 May, 18 May and 1 June. Each is within a few days of a half marathon. Leaving stations out there is
right, but the note says "because of goal lifts or hard runs close by. Another gym day would make room", which is wrong.

**Recovery between halves.** Two days without running after each race, then easy running only; strength drops to one easy
set. The plan does not try to build. This is sound. The day after a race is a short upper-body gym session, not a rest day.

## 5. Other athletes

| Athlete | Rest days | Longest without one | Hard leg days in a row | Single-leg sets |
| --- | ---: | ---: | ---: | ---: |
| Three halves, balanced, 26 weeks | 9 | 127 | 4 | 14 |
| Experienced runner, 5 runs and 2 gym days, 24 weeks | 1 | 166 | 2 | 160 |
| Strength first, 3 runs and 4 gym days, 12 weeks | 0 | 84 | 2 | 106 |
| HYROX first, 16 weeks | 16 | 6 | 2 | 21 |
| Squat and bench goals, half, 16 weeks | 16 | 6 | 4 | 36 |
| Beginner, dumbbells or running only | 12–48 | 1–6 | 1–2 | 0–101 |

**Weekly sets.** In the busiest usual week, direct sets are at most 17 for any muscle (glutes), 16 for lats, 12–13 for quads and 11
for chest. Triceps get 0 direct sets and are involved in 21; front shoulders 4 and 14. Involvement is not the same as
direct training, so the two are shown apart. This is within the range studied for trained adults and under the app's own
limits. **No new limit is justified.**

**Single-leg work.** The drop from 669 to 484 in 0.36 had two parts. One-arm rows became two-arm rows, which costs runners
nothing. But hybrid athletes with a full gym fell from 4.6 one-sided exercises a week to 1.0, and the season above has 14 single-leg leg sets
in 26 weeks. The full-body template puts a single-leg exercise only on hinge days, which a squat goal and a HYROX day both take away.
**This is worth fixing** for people who run.

**Warm-up time.** For a 60-minute session with six loaded lifts the plan holds 13.8 minutes: 2 of easy movement, 2.5 of mobility and 9.3 of
lighter sets for six lifts. A 45-minute session holds 10.7–12, a 30-minute one 5.4–6, and a HYROX day 7. The lighter sets are the largest part, they are
counted once, and they fit the time set aside (14.0 minutes). There is no inflation and no double count. **No change.**
There are no recorded real workouts here to compare with, so real durations stay a question for the owner's phone.

## 6. What each part does not know

| Part | Does not know | Effect |
| --- | --- | --- |
| Running planner | Which gym days are hard on the legs; the season's earlier peak | Hard runs after squat days; COACH-02 |
| Strength planner | That a goal lift can stay while the rest of the session changes | 19 clashes |
| HYROX planner | Why a day was blocked | Wrong reason; COACH-04 not said |
| Coordination advice | Rest days; anything beyond 7 days; runs of hard leg days | COACH-01 |
| Accepting advice | It can only be kept or opened in the calendar | Nothing to accept, undo or remember |
| Home and weekly review | The difference between "no plan" and "no training" | UX-02 |

## 7. What already protects the athlete, and stays

Growth and long-run limits; lighter fourth weeks; tapers by race; recovery by race and reported effort; unknown effort shown as unknown; no
combined fatigue score; watch readings only ask a question; completed work never rewritten; accepted changes survive a rebuild; races never
moved or cancelled.

## 8. Where to intervene

1. Keep the goal lift before a hard run but move the other demanding leg work of that session elsewhere.
2. Notice weeks without a rest day and runs of hard leg days; offer a change that can be accepted, undone and remembered.
3. Tell later blocks what the season reached, and let long plans develop in steps.
4. Bring longer runs into HYROX workouts when time allows, and say what was left out and why.
5. Bring back one single-leg exercise a week for people who run.
6. Fix the three adherence and navigation findings.

Nothing here needs a new planner, programme type, table of scores or screen.
