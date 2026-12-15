# 0.26 Part 9A — Intelligent Workout Preparation: investigation

Status: **investigation and architecture only — no production code changed.**
Branch: `feature/0.26-workout-preparation`. Baseline: published 0.25.0-test1 / 38 source on
`main` at `76c8db99`, plus the final 0.25 handover documentation (commit `1b77ae98`, a
cherry-pick of `a3031008` from `feature/0.25-strength-coaching`).

Companion documents in this directory:

| Document | Purpose |
|---|---|
| [PREPARATION_RESEARCH.md](PREPARATION_RESEARCH.md) | Evidence review, sources, app-pattern review |
| [PREPARATION_ARCHITECTURE.md](PREPARATION_ARCHITECTURE.md) | Proposed shared engine, policies, accounting, UX flows, persistence |
| [CATALOGUE_SUITABILITY_INVENTORY.md](CATALOGUE_SUITABILITY_INVENTORY.md) + [catalogue-preparation-suitability.csv](catalogue-preparation-suitability.csv) | Catalogue reuse and gaps |
| [PREPARATION_SIMULATION_PLAN.md](PREPARATION_SIMULATION_PLAN.md) | Reproducible scenarios and acceptance criteria |
| [FINDINGS_REGISTER.md](FINDINGS_REGISTER.md) | F26-xx findings |
| [IMPLEMENTATION_PLAN.md](IMPLEMENTATION_PLAN.md) | Parts 9B–9G |

## 1. Repository state verified

| Item | Result |
|---|---|
| `origin/main` | `76c8db99` — "Race Day Dreams 0.25.0-test1: strength coaching and analytics (#67)" |
| Published build | 0.25.0-test1 / versionCode 38, APK 29,104,772 B (see `docs/strength-coaching-0.25/PART_8H_VALIDATION.md`) |
| Version declarations | Unchanged by this branch (no version edit in 9A) |
| 0.25 final docs on main? | **No.** The post-publication handover commit `a3031008` (CONTINUE_CODEX, FINDINGS_REGISTER, IMPLEMENTATION_PLAN, PART_8H_VALIDATION, RELEASE_ACCEPTANCE_0.25) existed only on `feature/0.25-strength-coaching`. It was cherry-picked unchanged as the first commit of this branch, so the evidence reaches `main` with the 0.26 merge. The old branch was not modified. |
| Outstanding branches | `feature/0.25-strength-coaching` (merged, docs-only delta now carried here), `feature/0.25-exercise-preparation` / PR #68 (Codex, untouched) |
| Schema | Version 20 (unchanged since 0.23) |

## 2. Inventory of existing preparation-related functionality

"Exists" means code paths verified by reading source at the baseline; file paths are relative to
`sharedDomain/src/commonMain/kotlin/org/racedaydreams/domain/` unless prefixed.

### 2.1 Strength

| Area | Existing functionality | Source | Tests | Limitations |
|---|---|---|---|---|
| Warm-up / working set distinction | `StrengthSession.SetEntry.warmUp: Boolean`, persisted in sessions, drafts (`GymExecutionSnapshotJson`), backups | `strength/StrengthSession.kt` | `SetDetailsJsonTest`, `GymExecutionSnapshotJsonTest`, `StrengthEvidenceJsonTest` | None for the flag itself |
| Analytics exclusion of warm-ups | Warm-up sets are excluded from working sets, PB eligibility, completed reps, external load, volume, direct/indirect exposure, recovery, progression, starting load, supersets, workout association and completion | `strength/StrengthSetFacts.kt` (~L330: `working = strength && !warmUp && !dropStage`), `TrainingExposure.kt:59`, `TrainingRecovery.kt:95`, `StrengthVolume.kt:172`, `StrengthAnalyticsEngine`, `ExerciseAnalytics`, `DashboardAnalytics`, `StrengthProgressionAdvisor`, `StartingLoad`, `GymWorkoutAssociation.kt:237`, `GymExecution.kt:407`, `GymExecutionEngine.kt:287` | `StrengthVolumePolicyTest`, `StrengthRecordPolicyTest`, `TrainingRecoveryContractTest`, `GymAssociationContractTest`, `DashboardAnalyticsContractTest` | Warm-up workload is invisible (no separate "preparation work" figure) — acceptable |
| Warm-up-set UI | "Warm-up set" toggle in live logging and historical logging; "Warm-up" label in set tables | `sharedUi/.../strength/SharedGymWorkoutScreen.kt` (~L516–527), `SharedHistoricalStrengthLog.kt:289`, `app/.../HistoricalStrengthWorkoutForm.kt:628`, `StrengthSetTable` | `GymNowScreenTest` (Android) | — |
| Progressive warm-up suggestion | `GymWarmup.suggest`: ramps 40 %×6 then 65 %×4 (beginner) or ×3, only for `PRIMARY_STRENGTH`, rep-based, weighted, non-power exercises; needs ≥2 recent (28 d) exact-exercise working sets with kg > 0, reps 3–12 **and RPE 4–8**; uses the lowest such load (capped by the slot target); < 10 kg → qualitative; skipped when working sets already exist or a related primary pattern was already worked | `strength/GymWarmup.kt` | `GymWarmupContractTest` | F26-02, F26-03, F26-04 |
| Warm-up card | `GymWarmupGuidanceCard`, shown on Android and iOS; "prepare" stages an editable warm-up set with `warmUp = true` | `sharedUi/.../strength/SharedGymWarmupGuidance.kt`, `app/.../GymPreparationCards.kt:84`, `sharedUi/src/iosMain/.../AppleGymScreen.kt:136`, `SharedGymNowCoordinator.prepareWarmup` (~L735–775) | — | Card has no per-implement/total label (F26-03) |
| Warm-up rounding | `MassText.warmup` floors to one plate step (2.5 kg / 5 lb), never below one step | `presentation/MassText.kt:49–60` | `MassTextTest` | Not equipment-aware (F26-03) |
| Time budget | `ProgrammeTime`: general warm-up 180 s (≤ 20 min sessions) or 300 s, plus 90 s ramp per loaded non-accessory lift; used by `GymProgrammeGenerator` and Gym Now's `conservativeTimeBudget` | `strength/ProgrammeTime.kt`, `GymNowWorkouts.kt` | Programme duration tests (8D) | **Time is reserved but no general warm-up content is offered** (F26-01) |
| Rest timer | Optional `GymRestTimer`; after any set the suggestion uses the slot's prescribed rest | `strength/GymRestTimer.kt`, `sharedUi/.../SharedGymRestControls.kt` | rest timer tests (6E) | Suggests full working rest after a warm-up set (F26-10) |
| Mobility exercises | 57 Mobility-category catalogue entries; roles `DYNAMIC_MOBILITY` (30), `STATIC_STRETCH` (26), `ACTIVATION` (1); excluded from strength analytics per exercise | `strength/MobilityCatalogue024.kt`, `MobilityCatalogue025.kt`, `ExerciseMetadata.Role`, `ExerciseCatalog.countsTowardsStrengthAnalytics` | catalogue completeness tests | No grouping into routines for strength sessions |
| Exercise guidance | Full written guides, anatomical map (incl. stretched-muscle mode), artwork for all 375 exercises | guide model, `MuscleMap` | strict completeness tests (I-4) | Reusable as-is for preparation items |
| Gym Now / programmes | Generated sessions respect minutes (20–75) using `ProgrammeTime` | `GymNowWorkouts.kt`, `GymProgrammeGenerator.kt` | 8D/8G simulations | — |

### 2.2 Running

| Area | Existing functionality | Source | Tests | Limitations |
|---|---|---|---|---|
| Structured segments | `WorkoutSegment.Kind` = WARM_UP, RUN, WALK, RECOVERY, COOL_DOWN | `WorkoutSegment.kt` | segment tests | — |
| Quality-session warm-up/cool-down | Warm-up and cool-down distance are **inside** the planned km: `warmUp = km − coolDown − work − recoveries×recoveryKm`; min warm-up 1–2 km, cool-down 0.8–1.0 km; cue "Easy jog, then a few relaxed strides." | `coaching/QualityWorkouts.kt` (~L150–275, 340–380) | `QualityWorkouts` tests | Good — mileage already honest |
| Beginner runs | Non-established runners get 5-min walk WARM_UP and COOL_DOWN segments | `coaching/OriginalTrainingPlanGenerator.kt` (~L723/740) | plan generator tests | — |
| Strides | `QualityWorkouts.strides(km)` adds 0.4 km of 6 × 20 s strides to easy runs | `coaching/QualityWorkouts.kt` | — | — |
| Live execution | `WorkoutExecutionEngine.from(workout)` turns every segment, including WARM_UP, into a live recorder step | `execution/WorkoutExecutionEngine.kt` (~L270–310) | execution tests | — |
| Scoring | `RunScoreEngine` counts RUN segments for rep completion; warm-up does not affect interval scoring | `coaching/RunScoreEngine.kt` (~L195–215) | — | — |
| Preparation routines | `RunningRoutines`: hard-coded movements (jog, ankle, circles, calf, swing, lunge, march, stride, bridge, hip, glute, sit, calf-stretch, quad, walk) and routines `warm-easy` (3 min), `warm-quality` (8), `warm-long` (5), `warm-race-short` (10), `warm-race-half` (6), `warm-race-marathon` (3), `cool-easy` (3), `cool-demanding` (6), `mobility-five`, `mobility-ten`, `hips`, `ankles`, `post-long`. `warmup(category, raceKm)` picks by category/race distance only | `support/RunningRoutines.kt` | `RunningRoutineContractTest` | F26-05, F26-06, F26-12 |
| Routine display | Planned workout, race day, training plan (shared); `AppleRunningPlan`/`AppleSupportingRoutine` (iOS); `SupportingTrainingScreens` (Android) | `sharedUi/.../SharedPlannedWorkoutScreen.kt` (~L125), `SharedRaceDay.kt:237`, `SharedTrainingPlanScreen.kt:161` | screen tests | — |
| Routine completion | Persisted as a `coach_support` row of kind `routine`; backup restore validates IDs with `RunningRoutines.get` and rejects unknown IDs | `sharedStorage/.../SqliteRunningSupportArchives.completeRoutine`, `SupportArchiveJson` (ROUTINE) | archive JSON tests | New routine IDs would not restore on 0.25 (F26-11) |
| Categories | RECOVERY_RUN, EASY_RUN, ZONE_2_RUN, STEADY_RUN, LONG_RUN, PROGRESSION_RUN, TEMPO_THRESHOLD_RUN, INTERVALS, RACE_PACE_RUN, TIME_TRIAL, RACE, CUSTOM_RUN; quality templates THRESHOLD, INTERVALS_5K, INTERVALS_10K, HALF_PACE, MARATHON_PACE, PROGRESSION | `WorkoutCategory`, `QualityWorkouts` | — | No hill category (F26-07) |
| Treadmill | Only an `ActivityRecord` source/type (TREADMILL / INDOOR) after recording/import; not a planned-session attribute | activity model, health import | import tests | F26-08 |
| Mileage integrity | Activities link to plans only by explicit `plannedWorkoutId`; `PhysicalRunSessions` dedupes multi-source records; preparation routines never create activity records | `activity/PhysicalRunSessions.kt` | dedupe tests | A separately recorded race warm-up jog is a real, unlinked activity (F26-09) |
| Run Now | Home quick start "Run now" (shared) launches recording; Android `RunNowScreen` provides a custom segment editor with WARM_UP/RUN/RECOVERY/COOL_DOWN chips | `sharedUi/.../SharedHomeScreen.kt:348`, `app/.../RunNowScreen.kt` | Android tests | iOS custom-segment parity not verified in 9A (validation dependency F26-15) |
| Cool-downs | Segment COOL_DOWN inside planned km; optional `cool-easy`/`cool-demanding` routines | as above | as above | — |

### 2.3 Cross-cutting

| Area | Finding |
|---|---|
| Recovery assessment | Strength recovery uses working sets only (`TrainingRecovery`); running load uses recorded activities only. Preparation adds nothing to either today — consistent with the requirement that light preparation must not distort recovery. |
| Historical logging | Historical strength logs support the warm-up toggle on both platforms (0.24/0.25 parity). Running history has no "preparation" notion and needs none. |
| Workout summaries | Strength summaries count working sets; warm-up sets are shown but labelled. |
| Drafts | Live gym drafts persist warm-up sets via `GymExecutionSnapshot`. No running-routine draft exists (routines are guidance plus a "done" tick). |

## 3. Conclusions

1. **Most of the data plumbing already exists.** A reliable, persisted, analytics-excluded
   warm-up flag exists for strength; running warm-up distance is already counted once, inside
   planned km; preparation routines never create activities. 0.26 does **not** need a schema
   change to keep preparation out of PBs, volume, exposure, progression or mileage.
2. **What is genuinely missing** is the *decision layer*: a deterministic, shared engine that
   chooses preparation by session demand, experience, time, equipment, history and recent
   load, and presents it as optional Quick / Standard / Extended / Skip choices. Strength
   sessions currently reserve warm-up time without offering content.
3. **Running preparation selection is too coarse** (category only) and its "jog" movement
   overlaps the planned WARM_UP segment.
4. **Warm-up-set suggestions are too narrow** (RPE-gated, primary lifts only, plate-only
   rounding, no per-implement label, nothing qualitative for machine/band/Q-Rope/bodyweight).
5. Cool-down evidence is weak; keep cool-downs optional and minimal (see research).

Findings are registered in [FINDINGS_REGISTER.md](FINDINGS_REGISTER.md); the proposed design is
in [PREPARATION_ARCHITECTURE.md](PREPARATION_ARCHITECTURE.md).

## 4. Local checks performed in 9A

Documentation-only checkpoint. No Gradle task or CI was run because no source changed. The
catalogue counts come from the committed 0.25 audit export
`docs/strength-coaching-0.25/catalogue-coaching-audit.csv` (375 rows, generated from the live
catalogue in 8H), re-processed into `catalogue-preparation-suitability.csv` with a one-off
script (logic described in the inventory document).
