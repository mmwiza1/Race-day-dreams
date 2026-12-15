# S1 — Home beginner (dumbbells)

Interactive journey on the published 0.26.0-test1 APK, Android API 28 emulator.

**Profile.** Beginner with bodyweight and a pair of dumbbells, 30 minutes, general fitness.

**Starting state.** Fresh profile from R1 (no strength programme).

**Data origin.** Every record in this journey was entered through the application UI on the emulator on a single calendar day (emulator date Tuesday 15 December 2026), except where a step changes a session date through the app's own date control. The profiles are synthetic. This journey is **not** months of real use: multi-week behaviour (progression, missed weeks, long-term trends) is assessed from the plan the app generated and from the first technical audit's simulations (PR #72), and is labelled as such.

## Steps executed

| # | Step | What happened | Screenshots (screens/) |
|---|---|---|---|
| 1 | Strength | Clear empty state: Gym now, Log workout, Gym programme, 'Create programme' | e4-s1-01-strength-fresh |
| 2 | Gym Now | 'Train your way' hub; Design a workout for me | e4-s1-02-gymnow |
| 3 | Design | 30 min preselected; equipment chips (Bodyweight + Dumbbells); Full body; General fitness; Beginner; 'Review suggested workout' (three screens of options) | e4-s1-03 to e4-s1-06 |
| 4 | Suggestion | Goblet Squat, Dumbbell Floor Press (no bench, correct), Standing Single-Arm Staggered-Stance Dumbbell Row, Plank; 2 × 6–10; 'about 30 min' | e4-s1-07, e4-s1-08 |
| 5 | Replace | Row: 'No compatible alternative fits the chosen equipment and target' although other dumbbell rows exist (PA26-028 reproduced) | e4-s1-09-replace |
| 6 | Start | Live workout; target shows 'RPE 5–8/10' to a beginner; no Preparation section (UX26-001, fifth occurrence) | e4-s1-10-started, e4-s1-11-warmup, e4-s1-15-optional-warmup |
| 7 | Log set | 10 × 8 in 4 inputs; saved row reads '10 each' for a one-dumbbell exercise (UX26-033); analytics use 10 kg (volume 80 kg) | e4-s1-12, e4-s1-13 |
| 8 | Finish early | Clear 'Finish this workout early?' dialog; summary 'Best 10 kg each × 8 reps', optional mobility routine | e4-s1-16-finish, e4-s1-17-saved |
| 9 | Done | Returns to the finished workout's preview; three Back taps to Strength (UX26-014) | e4-b1-01 to e4-b1-04 |

**Interaction cost.** Strength → first saved set: 13 taps and 2 entries (including 7 option taps on the design screen). Tap counts are from the emulator run; emulator automation speed is not human task time.

## Findings encountered

- UX26-001 (no strength preparation)
- PA26-028 (no alternatives)
- UX26-033 ('each' on single-implement exercises)
- UX26-014 (Done returns to preview)
- PA26-001/002 (duration wording)

## What worked well

- Equipment-aware selection (floor press when no bench)
- Balanced squat/push/pull/core session
- Clear early-finish dialog and saved summary
- Correct single-implement volume

## Scores

| Dimension | Weight | Score |
|---|---|---|
| Task completion | 20% | 84 |
| Discoverability | 10% | 74 |
| Ease of use | 15% | 72 |
| Functional correctness | 20% | 68 |
| Coaching suitability | 10% | 62 |
| Analytical usefulness | 10% | 80 |
| Reliability | 10% | 76 |
| Error recovery | 5% | 68 |
| **Weighted total** | | **74** |

Previous (synthetic, PR #72): **66**. Higher than 66 because interaction showed a coherent, equipment-correct first session; deductions remain for missing preparation and alternatives.
