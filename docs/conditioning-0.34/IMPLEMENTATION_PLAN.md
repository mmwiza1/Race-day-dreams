# 0.34 Conditioning and functional fitness: plan and state

Authorised by the owner on 24 December 2026: 18A to 18G, one draft PR, merge and publication of 0.34.0-test1 / 50 when the mandatory
checks pass. No approval stops between checkpoints. `[skip ci]` until 18G. Branch `feature/0.34-conditioning`.

Baseline: published 0.33.0-test1 / 49, built from `6a08598be`, released as `f0396f210`; `main` at `09cf2498d`.

| Part | Content | State |
| --- | --- | --- |
| 18A | Research, policy, architecture, measurements | Done: `18A-RESEARCH-AND-POLICY.md` |
| 18B | Several measurements in one effort | Done: `SetMeasures`, `ExerciseMeasurements`; both forms, both encoders. Android device test written, run in 18G |
| 18C | Blocks, circuits, AMRAP, EMOM, intervals, ladders, for time | Done: `WorkoutStructure`, block events in `GymExecutionEngine`, `BlockRecord` in the finished workout, ladders, one shared encoder (`WorkoutStructureJson`) |
| 18D | Time-first builder, templates, live workout, history | Done: `SessionPlan`, `WorkoutLayout`, saved structures (schema 24, backup 17), `SharedGymBlockBuilder`, `SharedGymBlockLive`, `HistoricalBlocks`; clock rules in `TIMERS.md`; the four owner sessions in `OwnerSessions034Test`. Device screens run in 18G |
| 18E | Conditioning progress and personal bests | |
| 18F | Coaching, catalogue gaps, simulations | |
| 18G | Checks, signed 49 to 50, merge, publish | |

Out of scope: everything HYROX-specific (0.35).
