# Quality-of-life features (14D)

All three are optional and shared by Android and iPhone. Database schema (21) and backup format (15) are unchanged.

## Plate calculator

- **Where:** **Plates** beside a set, in a live workout and in the past-workout form. Offered only where the weight is a
  whole bar loaded on both sides, and for custom exercises. Not for dumbbells, machines or landmines.
- **What it does:** target total, bar weight, and how many plates of each size. It shows the plates for each side. If the
  target cannot be made exactly it says so and offers the nearest lighter and heavier loads.
- **Rules:** no bar weight is assumed; the lifter enters it. Kilogram and pound plates are kept apart. Sums use whole
  hundredths, so nothing is rounded. The set changes only through **Use**.
- **Plates to start with:** six of each common size, shown under **Plates available** to correct.
- **Code:** `PlateCalculator.kt`, `PlateSettings.kt` (setting `strength.plates`), `PlateCalculatorDialog.kt`.

## Training words

- **Where:** Settings, a planned run, race week, set effort options, exercise trends and Bouldering. A link shows the words
  that matter there first, then all of them.
- **One source:** `TrainingGlossary.kt`. Screens must not write their own definitions.
- Estimates (e1RM, RIR, grade conversions) are described as estimates.

## Gym grades

- **Where:** Bouldering, **Grades**. The climber names a gym's grades, gives each an optional colour and puts them in order.
  They can then be used for climbs, projects, history and charts.
- **Never converted**, and never compared with another gym. Charts show one scale and say what they leave out.
- **Colour is never alone:** the name is always shown, and screen readers hear the name, colour and place in the order.
- **Storage:** scales are one setting (`climbing.gym_scales`), so every backup carries them. Each climb and project also
  keeps its own copy of the grade, so it stays readable if the scale is changed or deleted.
- **Old records:** a climb with a V-scale, Fontainebleau or no grade is stored exactly as before (version 1). Only a
  session or project with a gym grade is version 2. No migration is needed.
- **Limit:** 0.30 and earlier refuse a backup that contains gym grades, and change nothing.
- Renaming or reordering a grade also applies to climbs already recorded with it. A gym that changes its grades needs a
  new scale; the editor says so.

## Supersets: not in 0.31

Better as a release of its own. It would need:

- a group of exercises in the programme, frozen workout, live workout and history, with stable identities;
- a schema change, a backup format change and upgrade tests;
- live order by round, with rest after the round rather than the set, including after an interruption;
- duration estimates, substitutions and progression that understand a group;
- both logging forms and the widgets, on both platforms.

It depends on deciding whether programme storage moves to shared code first (TD-01).

## Also not in 0.31

Q-Rope pulls and rower as strength sets (PA26-003), and more bodyweight exercises (PA26-004, with PR #87).

## Checks

Shared tests: `GymScalesContractTest`, `PlateCalculatorTest`, `TrainingGlossaryTest`, `ClimbingRepositoryContract`,
the backup round trip, `GymGrades031Test`. To run in 14E: `QualityOfLife031Test` (Android 28, 35 and 36, with
normal and doubled text) and `testTrainingWordsOpenFromSettings` (iPhone simulator).
