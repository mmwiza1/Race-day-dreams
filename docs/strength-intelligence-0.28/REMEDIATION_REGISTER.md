# 0.28 remediation register

Draft PR [#82](https://github.com/mmwiza1/Race-day-dreams/pull/82), branch
`feature/0.28-strength-intelligence`. Sources: technical audit PR #72 (`619465d6`), interactive
audit PR #73 (`ba9a1899`), 0.26 preparation findings. Status values: **Resolved**, **Mitigated**
(a coaching or catalogue limit remains and is stated), **Open**.

Simulation evidence: `simulation/before-*.tsv` (0.27 baseline) and `simulation/after-*.tsv`,
produced by `StrengthIntelligence028SimulationTest` (725 Gym Now and 4,410 programme sessions).

## Checkpoint 11A — strength coaching intelligence

| Ref | Sev. | Root cause (confirmed) | Change | Tests | Status | Remaining / device check |
|---|---|---|---|---|---|---|
| PA26-001 | Medium | Gym Now header and Home/Today showed the requested minutes ("up to 60 min"); several estimators. | `WorkoutDuration` (built on `ProgrammeTime`, swaps reserved preparation for the chosen plan, no double count). Gym Now header shows the estimate and the requested length when different; Home, Today and next-session use the session estimate; recomputed after a swap. Authored programmes keep their persisted `StrengthWorkoutBudget` minutes (stored value is checked on load). | `FocusedOneOffWorkoutTest`, simulation | Resolved | Check header on device in light/dark/large text. |
| PA26-002 | High | Fixed caps (8 exercises, 21 sets), 2–3 sets regardless of length, 4-round focused limit and 0.85 budget, and a note that blamed equipment. | Duration/experience limits (`maxExercises`, `maxSessionSets`, `maxSetsPerExercise`), a set-fill pass, long-session accessory slots, focused budget 0.95, accurate reason for every session below 75 % (beginner limit, running-first, pool exhausted, 20-minute rule, compact session, time). | Simulation; `Generation025Test`; Java `GymProgrammeTestSuite` | Resolved (generation) / Mitigated (bodyweight-only) | Gym Now below 75 %: 73 % → 34 %, all with a reason (was 0 %). Programmes: 33 % → 18 %, unexplained 216 → 0. Beginners are deliberately capped at 16 sets. |
| PA26-003 | Medium | Every Q-Rope and rowing exercise was excluded from automatic generation, so the chips did nothing. | Four rep-counted Q-Rope exercises approved (curl, pressdown, chest press, squat; setting, never kg). Hand-over-hand draws stay retained (total-pull counting). Rower: never strength sets; optional easy rowing offered when time remains, not in the estimate. Unused Q-Rope is explained. | Simulation (Q-Rope used in 37 Gym Now sessions), `Generation025Test` | Resolved / Mitigated | Q-Rope exercises are intermediate, so beginners are told why it is unused. |
| PA26-004 | Medium | Bodyweight-only upper pool is six push-up/scapular moves; no bodyweight arms or pulling exercise exists. | No safety rules removed. Q-Rope approvals help when owned; arms-only preparation fixed. | Simulation | Mitigated | Catalogue limit. Proposed additions (owner decision, not built): pike push-up, bench/chair dip, doorframe or towel row, bodyweight triceps extension, isometric towel curl. |
| PA26-027 | High | Progression used a 2.5 % rise rounded to 0.5 kg, so 2–9.5 kg loads never moved; missing-effort wording appeared even when effort was recorded. | Next load is a real equipment step (`WarmUpSetPlanner.progressionStepKg`: bar 2.5, dumbbell 2, kettlebell 4, machine 5 kg, user increments when known). When the step is over 15 % of the load, advice is to build repetitions first (HOLD, no kg). Bodyweight: harder variation or reps. Separate recorded vs missing-effort reasons. | `Progression028Test` (2, 5, 8, 9.5, 10, 20 kg, bar/dumbbell/machine, effort/no effort, failed reps, high effort, interrupted, bodyweight, timed), contract tests | Resolved | — |
| PA26-028 | Medium | Gym Now alternatives required the same measurement, so a loaded row could not become a band row at home. | Same task type allowed (reps↔reps, time↔time); the engine labels "Measurement changes", the button says "measured differently", load is never carried, preparation and estimate are recalculated. | `HomeSubstitution028Test` | Resolved | — |
| F26-27 | Low | Arms-only sessions had no preparation movement for biceps/triceps areas, so Quick was empty. | Arm work is prepared through shoulders and forearms. | `ArmsPreparation028Test` | Resolved | — |
| F26-28 | Medium | Q-Rope sessions underfilled because rope exercises were never generated. | Resolved by PA26-002/003 generator changes, not by padding preparation. | Simulation (q-rope+bodyweight programme median 0.61 → 0.85) | Resolved | — |

## Checkpoint 11B — workout execution and logging

Pending.
