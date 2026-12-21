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
| PA26-002 | High | Fixed caps (8 exercises, 21 sets), 2–3 sets regardless of length, 4-round focused limit and 0.85 budget, and a note that blamed equipment. | Duration/experience limits (`maxExercises`, `maxSessionSets`, `maxSetsPerExercise`), a set-fill pass, long-session accessory slots, focused budget 0.95, accurate reason for every session below 75 % (beginner limit, running-first, pool exhausted, 20-minute rule, compact session, time). | Simulation; `Generation025Test`; Java `GymProgrammeTestSuite` | Resolved (generation) / Mitigated (bodyweight-only) | Gym Now below 75 %: 73 % → 35 %, all with a reason (was 0 %). Programmes: 33 % → 18 %, unexplained 216 → 0. Beginners are deliberately capped at 16 sets. |
| PA26-003 | Medium | Every Q-Rope and rowing exercise was excluded from automatic generation, so the chips did nothing. | Four rep-counted Q-Rope exercises approved (curl, pressdown, chest press, squat; setting, never kg). Hand-over-hand draws stay retained (total-pull counting). Rower: never strength sets; optional easy rowing offered when time remains, not in the estimate. Unused Q-Rope is explained. | Simulation (Q-Rope used in Gym Now sessions), `Generation025Test` | Resolved / Mitigated | Beginners get the Q-Rope hammer curl and triceps pressdown; the pulls, rows, press and squat stay intermediate for coordination and loop handling, and the reason is shown. |
| PA26-004 | Medium | Bodyweight-only upper pool is six push-up/scapular moves; no bodyweight arms or pulling exercise exists. | No safety rules removed. Q-Rope approvals help when owned; arms-only preparation fixed. | Simulation | Mitigated | Catalogue limit. Proposed additions (owner decision, not built): pike push-up, bench/chair dip, doorframe or towel row, bodyweight triceps extension, isometric towel curl. |
| PA26-027 | High | Progression used a 2.5 % rise rounded to 0.5 kg, so 2–9.5 kg loads never moved; missing-effort wording appeared even when effort was recorded. | Next load is a real equipment step (`WarmUpSetPlanner.progressionStepKg`: bar 2.5, dumbbell 2, kettlebell 4, machine 5 kg, user increments when known). When the step is over 15 % of the load, advice is to build repetitions first (HOLD, no kg). Bodyweight: harder variation or reps. Separate recorded vs missing-effort reasons. | `Progression028Test` (2, 5, 8, 9.5, 10, 20 kg, bar/dumbbell/machine, effort/no effort, failed reps, high effort, interrupted, bodyweight, timed), `LowLoadProgression028Test` (longitudinal 8 → 10 kg), contract tests | Resolved | After the top of the range plus two repetitions, a trial of the next weight at the bottom of the range is offered, so light loads are never stuck. |
| PA26-028 | Medium | Gym Now alternatives required the same measurement, so a loaded row could not become a band row at home. | Same task type allowed (reps↔reps, time↔time); the engine labels "Measurement changes", the button says "measured differently", load is never carried, preparation and estimate are recalculated. | `HomeSubstitution028Test` | Resolved | — |
| F26-27 | Low | Arms-only sessions had no preparation movement for biceps/triceps areas, so Quick was empty. | Arm work is prepared through shoulders and forearms. | `ArmsPreparation028Test` | Resolved | — |
| F26-28 | Medium | Q-Rope sessions underfilled because rope exercises were never generated. | Resolved by PA26-002/003 generator changes, not by padding preparation. | Simulation (q-rope+bodyweight programme median 0.61 → 0.85) | Resolved | — |

## Checkpoint 11B — workout execution and logging

| Ref | Severity | Confirmed root cause | Implementation | Regression tests | Status | Remaining limitations / device acceptance |
|---|---|---|---|---|---|---|
| UX26-032 | Medium | Saved sets were append-only during a live workout; the event log had no correction event. | `GymExecution` gains `SET_EDITED` and `SET_REMOVED` events (validated: each needs an earlier save; a removed id is never reused). Tap a saved row to load it into the entry row ("Save correction" / "Cancel correction"); "Remove set N" asks first, and also removes that set's drop stages so none are orphaned. Counts, PBs, volume and analytics read the corrected log. No schema change (the event log is stored as JSON). | `LiveSetCorrection028Test` (edit, remove, drop stages, reuse rejected, round trip); instrumented `SharedGymNowCoordinatorTest.liveSetCorrectionEditsAndRemovesSavedSets` | Resolved | TalkBack/VoiceOver: edit and remove actions on a saved row. |
| UX26-011 | Medium | Invalid entries disabled Save with no reason; "62,5" was rejected. | `EntryNumbers`: one decimal comma accepted (no silent unit conversion, no new limits); `setProblem` gives the reason, shown under the entry row as a polite live region (`strength-set-entry-problem`) and Save stays disabled until fixed. | `EntryNumbers028Test`; instrumented test saves "62,5" | Resolved | Check announcement with a screen reader. |
| UX26-033 | Low | Load wording said "each weight" / "/implement" for single-implement exercises. | `SetDetailsPolicy.singleImplement`; qualifier "single weight" and no per-implement suffix, on Android, iOS and history. | `SingleImplementWording028Test`; `Accessibility7eContractTest` covers both cases | Resolved | — |
| UX26-015 | Low | No way to see the next exercise or its illustration from the live workout. | A "Next: name" chip selects the next exercise with unfinished sets (never auto-advances); the approved guide thumbnail is shown in the exercise header and opens the guide (Android and iOS). | Compile (Android, iOS metadata); screenshots in 11C | Resolved | Device check of thumbnail at large text. |
| UX26-014 | Medium | The generated preview stayed in state after its workout finished, so Done returned to a preview that could start a duplicate. | When a GENERATED or QUICK workout finishes, the preview, swap, preparation and estimate are cleared; Done lands on the Gym Now designer. | Instrumented `finishedGeneratedWorkoutDoesNotLeaveAnActionablePreview` | Resolved | — |
| UX26-021 | Low | The Android programme preview rendered below the fold; the move picker defaulted to and offered the session's own date. | Previews (new programme and one-off change) scroll into view; the move picker starts empty, excludes the session date and past dates, and explains when no new date is chosen. | Instrumented `MoveDate028Test` | Resolved | Android-only screen (iOS uses the shared builder). |
| UX26-024 | Low | Two label sources (wizard lower case, Gym Now title case); removing the only chip left nothing selected while the summary said bodyweight only. | `EquipmentChoices` is the single label and selection source for both screens; an empty selection is bodyweight and stays visibly selected. | `EquipmentChoices028Test` | Resolved | Screenshot check in 11C. |


## Commits

| Checkpoint | Commits |
|---|---|
| 11A | `6a7edc736` baseline simulation and release-merge rule; `88bc37ba9` duration-aware generation, shared estimate, Q-Rope and rower; `8037634d8` progression, home substitutions, arms preparation |
| 11B | `43a7be16b` live set correction, validation, wording, next exercise; `9d85d174d` navigation, programme preview, move picker, equipment labels |
| 11C | `b50ef726a` screenshots, report, policy, checklists, architecture; final handover commit |

Platform coverage: all fixes are in shared Kotlin (Android and iOS) except UX26-021, which is the
Android-only programme screen. iOS compilation is verified only by release CI.
