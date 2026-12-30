# Hybrid training audit (checkpoint A2)

## 1. Running and strength (integrated)

Evidence:
- **Domain:** TrainingRecoveryTestSuite (321 checks), SixMonthAthleteTestSuite (4,226), CoachingTestSuite (29,763), Generation025Test (hybrid notes, race weeks), and the 8G coaching simulations, all passing at baseline.
- **Source:** `domain/recovery/TrainingRecovery.kt` and `GymProgrammeGenerator` (`lowerConflict`, race-week `ProgrammeAdaptation.weekAdjustments`).

Behaviour:
- Hard lower-body strength sessions are kept apart from demanding runs. The simulation invariant requires demanding runs to be 2 days apart and holds in all retained simulations.
- Race weeks lighten strength.
- Recovery notes reference recent leg training.
- Running preparation reads recent leg training (`RunningPreparationSignals`).
- Strength sets never count towards running mileage, and runs never count towards strength volume. This is asserted in the 0.25 and 0.26 tests.

Journey R2 (A5) re-executes this over 20 weeks with three races. Hybrid running plus strength is the best-integrated cross-discipline path in the app.

## 2. Bouldering and anything else (not integrated)

Climbing is invisible to every other discipline (Source):
- it creates no recovery demand;
- it adds no Calendar or Today entry;
- it is never considered by run scheduling or strength generation.

Consequences:
- **No incorrect cross-effects.** Climbing never completes another discipline's workout, changes a PB or adds strength volume. This is correct.
- **No useful cross-effects either.** A climber who also lifts (B2, B3) can be given heavy pulling or grip work the day after a hard session, with no note. Weekly workload shown anywhere in the app excludes climbing.

This is classified as a **feature gap (PA26-008)**, not a defect. The application has no climbing intensity data (no RPE), so any integration would need a simple, explainable rule, for example "climbing session yesterday → avoid heavy pulling today, or say so". It should not be a speculative fatigue model.

## 3. All three disciplines

There is no combined weekly workload view across running, strength and climbing. Progress shows each discipline separately. This is also part of PA26-008 and is evaluated in journey B3.

## 4. Mobility, preparation and rowing

These are verified by the 9G evidence and remain consistent:
- they never count as working sets, PBs, strength volume or running mileage;
- warm-ups add no recovery demand (F26-21, a documented convention).
