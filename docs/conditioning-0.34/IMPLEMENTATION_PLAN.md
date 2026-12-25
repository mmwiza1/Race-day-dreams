# 0.34 Conditioning and functional fitness: plan and state

Authorised by the owner on 24 December 2026: 18A to 18G, one draft PR, merge and publication of 0.34.0-test1 / 50 when the mandatory
checks pass. No approval stops between checkpoints. `[skip ci]` until 18G. Branch `feature/0.34-conditioning`.

Baseline: published 0.33.0-test1 / 49, built from `6a08598be`, released as `f0396f210`; `main` at `09cf2498d`.

| Part | Content | State |
| --- | --- | --- |
| 18A | Research, policy, architecture, measurements | Done: `18A-RESEARCH-AND-POLICY.md` |
| 18B | Several measurements in one effort | Done: `SetMeasures`, `ExerciseMeasurements`; both forms, both encoders. Android device tests passed in 18G |
| 18C | Blocks, circuits, AMRAP, EMOM, intervals, ladders, for time | Done: `WorkoutStructure`, block events in `GymExecutionEngine`, `BlockRecord` in the finished workout, ladders, one shared encoder (`WorkoutStructureJson`) |
| 18D | Time-first builder, templates, live workout, history | Done: `SessionPlan`, `WorkoutLayout`, saved structures (schema 24, backup 17), `SharedGymBlockBuilder`, `SharedGymBlockLive`, `HistoricalBlocks`; clock rules in `TIMERS.md`; the four owner sessions in `OwnerSessions034Test`. Device screens passed in 18G |
| 18E | Conditioning progress and personal bests | Done: four record kinds in `StrengthRecords`, `ConditioningAnalytics` (summaries, repeated blocks, report), Conditioning view in Progress for people who have done some. Health write-back unchanged: one record a workout, no energy use |
| 18F | Coaching, catalogue gaps, simulations | Done: [simulations](18F-SIMULATIONS.md) |
| 18G | Checks, signed 49 to 50, merge, publish | Done, published 25 December 2026: `PUBLICATION_EVIDENCE.md`, `18G-VALIDATION.md`, `screenshots/`. Device runs found and fixed a 0.33 fault (active goals stopped programmes and Gym Now) |

## Conditioning records (18E)

- **Efforts:** fastest over one exact distance; furthest and most repetitions in one exact time; heaviest over one exact distance. Machines
  stay on one exercise; each load, equipment set-up and "sled included" answer has its own history.
- **Blocks:** AMRAP and timed blocks by whole rounds, then repetitions; blocks for time by time. Two results compare only when the kind, times,
  rounds, exercises, targets and used loads are identical (`ConditioningAnalytics.definition`, version 1). A name does not matter. Stopped, capped
  or short attempts are kept and never win.
- **Counting:** efforts in AMRAP, EMOM, interval, for-time, conditioning and finisher blocks are efforts, not strength facts: they add no working
  sets, muscle sets or tonnage to Strength. Timed blocks of ordinary exercises, circuits and sets keep counting. The rule is in one place
  (`ConditioningAnalytics.conditioningSets`, read by `StrengthSetFacts`). One workout is one workout in every total.
- **Weight suggestions** read `ConditioningAnalytics.strengthOnly`, so a finisher never raises or lowers a suggested weight or a goal.
- **Bikes, ropes, jumps and shadow boxing** have only the records of one exact distance or time.
- **Unknown stays unknown:** rest and active time are shown only when an effort was timed or an interval was answered.

Out of scope: everything HYROX-specific (0.35).

## Conditioning coaching (18F)

- **One engine:** `ConditioningCoach.suggest` returns the same `GymNowWorkouts.Suggestion` that Gym Now already previews, swaps and starts. Strength
  sets inside it come from the existing generator, with goals first. Goal lifts never enter a circuit.
- **Gym Now:** "Design a workout for me" has Strength (default, unchanged) and Conditioning. Quick workout is unchanged. A suggestion can open in the builder.
- **Programmes:** `ConditioningProgramme.weekly` changes one workout a week of a preview, only when asked. Editing such a workout keeps its blocks.
- **Recovery:** a conditioning-only workout with recorded effort now counts; whole rounds of a timed block count once each; planned timed blocks
  count the rounds they are likely to hold.
- **Safety:** pain or illness gives no workout; race weeks and great tiredness give an easy one; two hard conditioning workouts in a week, or one in two
  days, keep the next moderate.
