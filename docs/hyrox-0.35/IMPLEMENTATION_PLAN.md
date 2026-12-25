# 0.35 HYROX competition coaching: plan and state

Authorised by the owner on 25 December 2026: 19A to 19H, one draft PR, merge and publication of 0.35.0-test1 / 52 when the mandatory checks
pass. No approval stops between checkpoints. `[skip ci]` until 19H. Branch `feature/0.35-hyrox`. A full product audit follows separately; do not start it here.

Baseline: published 0.34.1-test1 / 51, built from `c17c8aa6f`; `main` at `6e6ab1865`. Exact sizes: APK 37,517,785; IPA 63,376,847; widget IPA 64,085,281 bytes.

| Part | Content | State |
| --- | --- | --- |
| 19A | Rules, research, policy, architecture | Done: `19A-RESEARCH-AND-POLICY.md`, `HyroxStandards` |
| 19B | HYROX races in the season, assessment, feasibility | Done: `HyroxRace`, `HyroxAssessment`, `HyroxFeasibility`, race form on both platforms, database 25, backup 18 |
| 19C | Programme: phases, weeks, progress, recovery | Next |
| 19D | Station coaching, substitutes, benchmarks | |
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
