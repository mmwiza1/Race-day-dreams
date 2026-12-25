# 0.35 HYROX competition coaching: plan and state

Authorised by the owner on 25 December 2026: 19A to 19H, one draft PR, merge and publication of 0.35.0-test1 / 52 when the mandatory checks
pass. No approval stops between checkpoints. `[skip ci]` until 19H. Branch `feature/0.35-hyrox`. A full product audit follows separately; do not start it here.

Baseline: published 0.34.1-test1 / 51, built from `c17c8aa6f`; `main` at `6e6ab1865`. Exact sizes: APK 37,517,785; IPA 63,376,847; widget IPA 64,085,281 bytes.

| Part | Content | State |
| --- | --- | --- |
| 19A | Rules, research, policy, architecture | Done: `19A-RESEARCH-AND-POLICY.md`, `HyroxStandards` |
| 19B | HYROX races in the season, assessment, feasibility | Done: `HyroxRace`, `HyroxAssessment`, `HyroxFeasibility`, race form on both platforms, database 25, backup 18 |
| 19C | Programme: phases, weeks, progress, recovery | Done: `HyroxSessions`, `HyroxProgramme`, "Add/Update HYROX workouts" in the programme preview |
| 19D | Station coaching, substitutes, benchmarks | Next |
| 19E | Runs and stations in one workout | |
| 19F | Simulations, pacing, time plan, taper, recovery | |
| 19G | Progress, results, race day, widgets | |
| 19H | Simulations, checks, signed 51 to 52, merge, publish | Update test data extended early (structured workouts and saved structures) |

## 19B notes

- A HYROX race is a `SeasonRace` with distance `HYROX` and a `HyroxRace` part. Neither exists without the other, in code and in the database.
- Results live in that part and only on a completed race. A missing split stays missing; totals appear only when every part is known.
- `RaceDistance.HYROX` is 8 km of running, never a pace: `PacePolicy.targetPace` refuses it, and it cannot be recorded as a run.
- Assessment reads recorded sets from the last 120 days. A sled counts as race weight only when the athlete said the sled itself is included.
- Checks: 2,288 shared tests, the schema and other Python checks, and a type check of all iPhone code. The new migration also ran on a
  database made by the 0.34.1 test build: races unchanged, integrity check clean. Not yet done: phone screens and native iPhone tests (19H).

## 19C notes

- There is no second programme builder. `HyroxProgramme.apply` turns some gym days of an ordinary strength preview into station or mixed days.
  At least one ordinary strength day stays, and goal lifts are never removed.
- The same action updates a future revision. Finished days, days the athlete edited and all other days stay as they are. Applying it twice changes nothing.
- `HyroxProgramme.reasons` lists why an update is worthwhile: race date, equipment, missed or very hard workouts, better results. It never changes the plan itself.
- A run inside a workout is `RunSegment`, not a catalogue exercise. It never counts as strength work. Storage accepts only the app's own definition.
- Only what the athlete reports eases the plan. Watch readings do not.
- **Two faults in published 0.34 were found by the new journeys and fixed here:** a programme with conditioning could be previewed but not
  activated, because storage compared its time with a sum that ignores blocks; and "fewer sets" and "lighter week" dropped the blocks of a workout.
- Checks: 2,295 shared tests, Python checks, Android test sources compile, iPhone type check. The journeys
  `aHyroxRaceLeadsToAPlanAWorkoutAndAnUpdate` and `aProgrammeWithConditioningCanBeActivated` use real storage. Phone screens: 19H.
