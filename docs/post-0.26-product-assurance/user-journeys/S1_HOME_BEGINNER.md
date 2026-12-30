# Journey S1 — Home workout beginner

Audit checkpoint A5. The step codes are defined in [R1](R1_BEGINNER_RUNNER.md#how-the-steps-were-executed).

**Tests:** `sharedDomain/.../audit/Audit026StrengthJourneysTest.kt` (`s1HomeBeginner`, `s1ReplacementDiagnostics`).

The simulated athlete logs every generated session for the whole journey through the production code:
- the programme generator, regenerated with recorded history at each block end;
- `StrengthProgressionAdvisor` before every exercise;
- `StrengthPreparation` for each session;
- Gym Now and its alternatives;
- `StrengthAnalyticsEngine`, the dashboard and `StrengthTodaySummary`.

Output: [`evidence/journeys-strength.txt`](../evidence/journeys-strength.txt).

## Profile and goals

| Item | Detail |
|---|---|
| Age | 30 |
| Strength history | None |
| Equipment | Adjustable dumbbells, resistance bands, band anchor. No bench. |
| Sessions | 3 a week (Mon/Wed/Fri) of 30 min. The athlete has 20–30 minutes, and the app offers 20/30/45/60/75. |
| Starting load | 8 kg |
| Duration | 12 weeks, with week 7 missed |

**Expected experience:** usable without gym knowledge, with clear guidance, sensible preparation, easy substitutions and visible progress.

## Steps

| # | Step | Method | Result |
|---|---|---|---|
| 1 | Equipment selection and programme setup | UI-CI (`gym-programme-setup`, `exercise-filters-refined`) + Domain | Two 6-week blocks. Note: "No vertical push exercise suited to beginner experience fits this equipment, so a more complex variation is used." |
| 2 | First programme | Domain | 3 full-body sessions of about 10 exercises: goblet squat, dumbbell floor press, banded row, plank, glute bridges, tall-kneeling press, dead bug, split squat, side plank. Estimated 25–29 min for a 30-min request. **No session fell below 75% of the requested time.** |
| 3 | Exercise guidance | UI-CI (`exercise-*-howto`, `exercise-detail-tabs-refined`) + A2 catalogue sweep | Every exercise has a guide, illustration and muscle map. |
| 4 | Preparation | Domain | Quick 201–219 s, Standard 249–342 s, Extended 651–945 s. In session 1 the ramp is qualitative (no history); from session 3 it is numeric (goblet squat 4 kg × 8, then 6 kg × 4, for 8 kg working). Correct. |
| 5 | Resistance logging | Domain | Paired dumbbells are logged per hand, following the per-exercise load convention. |
| 6 | **Progression over 12 weeks** | Domain | **0 load increases suggested.** The advisor gave HOLD 144 times and GATHER_EVIDENCE 10 times, even though the athlete hit the top of the rep range at the intended effort in every session. |
| 7 | Missed week (week 7) | Domain | Programme unaffected. The advisor's 28-day window keeps the evidence. |
| 8 | Short Gym Now workout (20 min) | Domain | Full body: 3 exercises (goblet squat, floor press, banded row). Upper body: 3 exercises. |
| 9 | **Replace an exercise in Gym Now** | Domain | **0 alternatives** for goblet squat, dumbbell floor press and banded row. The UI says "No compatible alternative fits the chosen equipment and target" (`SharedGymNowScreen.kt:895`). |
| 10 | Historical logging and personal bests | Domain + UI-CI (`strength-log-*`, `strength-pbs`) | 33 workouts, 308 working sets, 18 record points. The dashboard and engine agree (33 / 308). |
| 11 | Backup and restore | Persistence (S3 and B2 round-trips use the same production paths) | Data is preserved. |

## Root causes

**PA26-027 (Medium, coaching correctness): no increases for light loads.**
- The suggested increase is `floor(load × 1.025 × 2 + 0.5) / 2` (`StrengthProgressionAdvisor.kt:204`).
- For any load of 9.5 kg or less, this rounds back to the same weight, so `canIncrease` is false and the advisor holds forever.
- Its reason text says "missing effort is not assumed to be easy", but effort *was* recorded.
- For loads above 10 kg, the 0.5 kg step is finer than most dumbbells allow.
- Light loads (beginners, lateral raises, rehab work) are the ones affected.

**PA26-028 (Medium, UX): empty replacement list for home users.**
- The substitution engine accepts measurement-changing alternatives and flags them (`ExerciseSubstitutionEngine.rank` → `Suggestion.measurementChanged`).
- Gym Now's `alternatives()` then discards every candidate whose measurement differs (`GymNowWorkouts.kt:477–480`).
- For this equipment, the only candidates are bodyweight versions (bodyweight squat, push-up, knee push-up), so nothing is left.
- The programme "Equipment busy" path does show bodyweight alternatives (UI-CI `gym-equipment-alternatives.png`: Knee Push-Up offered for Bench Press). The two paths are inconsistent.
- Banded row has no eligible beginner alternative at all with this equipment.

## Assessment

Programme setup, session length and guidance work well for a home beginner. Two problems stand out:
- Progression, which is the main feedback for a beginner, never moves at the light loads they use.
- Replacing an exercise, which is the main escape hatch at home, offers nothing.

**Journey score: 66 / 100.** Confidence: high for the domain results.
