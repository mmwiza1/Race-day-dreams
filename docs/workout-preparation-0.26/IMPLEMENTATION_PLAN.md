# 0.26 implementation plan — Intelligent Workout Preparation

- Target release: 0.26.0-test1 / 39, subject to approval.
- One draft PR, sequential work, `[skip ci]` checkpoints.
- Full CI only in 9G, following the CI batching policy in AGENTS.md.

| Part | Objective | Complexity |
|---|---|---|
| 9A | Investigation and architecture (this checkpoint) | — |
| 9B | Shared preparation engine | Medium |
| 9C | Running preparation | Medium |
| 9D | Strength preparation and ramp sets | Medium–High |
| 9E | Execution and UI integration | Medium–High |
| 9F | Analytics correctness, reliability and parity | Medium |
| 9G | Final validation and publication | Medium (process) |

**Efficiency recommendation.** Run 9B+9C+9D as one continuous authorisation; all three are pure
shared-domain work tested by the same simulation harness. Run 9E+9F as a second one. That gives
three owner checkpoints in total, plus 9G.

## 9B — Shared preparation engine

- **Source areas:** new `sharedDomain/.../preparation/` package containing:
  - `PreparationLevel`, `PreparationPhase`, `PreparationItem`, `PreparationPlan`;
  - `PreparationSuitability` (derived table);
  - `PreparationEngine` (skeleton dispatch);
  - time accounting delegated to `ProgrammeTime`.
- **Dependencies:** none (approved architecture).
- **Tasks:**
  - models and the suitability table (from the CSV in this directory);
  - time-accounting rules R1–R3;
  - the preference model;
  - decide the stored marker location (D-4).
- **Tests:**
  - `PreparationSuitabilityTest` — IDs exist, not hidden, guides and art complete;
  - `PreparationTimeContractTest` — U2;
  - determinism tests;
  - simulation harness skeleton.
- **Acceptance:** engine compiles on all targets (`compileIosMainKotlinMetadata`); U2, U7 and
  determinism pass.
- **Risks:**
  - Over-engineering. Mitigate by keeping plans as pure values, with no persistence.

## 9C — Running preparation

- **Source areas:** `PreparationEngine.forRun`; `RunningRoutines` (optional `catalogueId`, no ID
  changes); reads `WorkoutSegment`, `WorkoutCategory` and the experience/recovery summaries.
- **Tasks:**
  - the policy table in architecture §4 and the modifiers;
  - jog de-duplication (F26-05);
  - race note (F26-09);
  - treadmill variant (F26-08).
- **Tests:**
  - scenarios R1–R12;
  - U1, U9;
  - `RunningRoutineContractTest` unchanged;
  - `WorkoutExecutionEngine`, `RunScoreEngine` and dedupe tests unchanged.
- **Acceptance:**
  - planned km and minutes identical with and without preparation;
  - no new activity records;
  - no new routine IDs.
- **Risks:**
  - Changing routine contents alters existing UI text. Mitigate by changing content
    parameters only, and re-baselining the affected screenshots in 9G.

## 9D — Strength preparation and progressive ramp sets

- **Source areas:** `PreparationEngine.forStrength`, `GymWarmup` (extended),
  `MassText.warmup` (equipment-aware variant), catalogue metadata and conventions.
- **Tasks:**
  - RAMP blocks;
  - pattern-level ramps;
  - evidence rule without RPE (F26-02);
  - equipment rounding and labels (F26-03);
  - qualitative rules for setting, bodyweight, timed, assisted and power exercises;
  - unknown-configuration fallback.
- **Tests:**
  - scenarios S1–S14;
  - U3–U6;
  - extended `GymWarmupContractTest`;
  - `MassTextTest`;
  - an 8D programme-duration regression check, to confirm generated sessions are unchanged.
- **Acceptance:**
  - no kg on setting-based exercises;
  - ramps are loadable and lighter than the working load;
  - 20-minute sessions keep their duration.
- **Risks:**
  - Ramp heuristics can feel wrong to experienced lifters. Mitigate by making ramps
    editable, skippable and conservative.

## 9E — Execution and UI integration

- **Source areas:**
  - shared: `SharedGymWarmupGuidance` (becomes a preparation card), a new
    `SharedPreparationSheet`, `SharedPlannedWorkoutScreen`, `SharedRaceDay`,
    `SharedGymNowCoordinator`, `SharedGymRestControls`, and Settings;
  - Android hosts: `GymPreparationCards`, `RunNowScreen`;
  - iOS hosts: `AppleGymScreen`, `AppleRunningPlan`, `AppleSupportingRoutine`.
- **Tasks:**
  - level chips;
  - preparation sheet with guide links;
  - checklist state in the gym draft;
  - warm-up rest transition (F26-10);
  - "Preparation suggestions" preference (F26-13).
- **Tests:**
  - shared UI tests;
  - Android instrumentation compiled (and run locally if available);
  - accessibility semantics: headings, labels, 48 dp targets, 200 % text;
  - screenshots in light, dark and large text.
- **Acceptance:**
  - Start remains the primary action;
  - preparation never blocks;
  - skip and edit work;
  - iOS metadata compile passes.
- **Risks:**
  - Gym Now UI changes touch the F25-19 flaky test. Mitigate by keeping assertions stable
    and tracking the pass count.

## 9F — Analytics correctness, reliability and parity

- **Tasks:**
  - Prove U8 end to end: working sets, PBs, volume, exposure, recovery and completion do not
    change with preparation.
  - Lifecycle: interrupt and resume.
  - Backup round-trips, including cross-version checks A10/A11.
  - Off-UI-thread generation.
  - Performance benchmark (target well under 5 ms on JVM at 12,480 sets).
  - iOS parity checks (F26-15).
- **Tests:**
  - scenarios A1–A12;
  - storage JSON tests;
  - benchmark test.
- **Acceptance:** every invariant green; no schema change; 0.25 backups restore.

## 9G — Final validation and publication

- **Tasks:**
  - version 0.26.0-test1 / 39;
  - one comprehensive CI cycle (Android API 28/35/36, optimised, Apple shared, iOS UI, device
    build, screenshots);
  - signed upgrade 38 → 39 with data preserved;
  - merge, publish, verify artifacts;
  - documentation and owner checklists (S24 and iPhone, preparation sheet added to the
    accessibility checklist).
- **Acceptance:** follows the 0.25 release acceptance model; no Apple CI exception unless the
  owner grants one explicitly.

## Explicit exclusions

- Running or strength programme redesign;
- app-wide UI redesign;
- new anatomical model;
- catalogue expansion or new artwork (unless decision D-5 approves a small drill set);
- Wear OS, cloud sync, embedded AI;
- broad APK optimisation;
- stable release.

## Owner decisions required before 9B

| ID | Decision | Recommendation |
|---|---|---|
| D-1 | Default preparation level | STANDARD shown collapsed; one tap to start without it |
| D-2 | Global "Preparation suggestions" preference (Show / Quick by default / Hide) | Approve |
| D-3 | A separately recorded race warm-up jog counts as real running but is not linked to the race (F26-09) | Approve (honest distance) |
| D-4 | Store an optional "preparation done" marker per session | Approve, optional, backup-tolerant; or decline and store nothing |
| D-5 | Add a small running-drill set (A-skip, B-skip, butt kicks, carioca) via a Codex catalogue task | Defer to a later release unless wanted now |
| D-6 | Strength cool-down | Defer (weak evidence); keep running cool-downs as today |
| D-7 | Relax the RPE requirement for numeric ramps (F26-02) | Approve, with conservative rules |
| D-8 | Combine 9B–9D, and 9E–9F, into two continuous authorisations | Approve |

## Status (updated after Part 9G)

| Part | Status | Evidence |
|---|---|---|
| 9A | Approved | `PART_9A_INVESTIGATION.md` |
| 9B | Implemented, locally verified | `PART_9B_IMPLEMENTATION.md` |
| 9C | Implemented, locally verified | `PART_9C_IMPLEMENTATION.md` |
| 9D | Implemented, locally verified | `PART_9D_IMPLEMENTATION.md`, `SIMULATION_RESULTS.md`, `representative-outputs.md` |
| 9E–9F | Approved | `PART_9E_IMPLEMENTATION.md`, `PART_9F_IMPLEMENTATION.md` |
| 9G | **Published and verified** as 0.26.0-test1 / 39 from main `3ac6a252`. Owner and physical-device acceptance outstanding | `PART_9G_VALIDATION.md`, `RELEASE_ACCEPTANCE_0.26.md` |

Owner decisions D-1 to D-8 were approved with Prompt 2. D-3, D-4 and D-5 were amended. Their
implementation is recorded in the part documents. D-5 needs a further decision: see
`CATALOGUE_INTEGRATION_CONTRACT.md`.

### Requirements carried into 9E–9F (from 9B–9D)

- **Preparation section** in planned workouts, Run Now and Gym Now: collapsed, with Start as the
  primary action. Level chips come from `PreparationOptions.levels`.
- **Preference:**
  - The Settings row uses `PreparationPreferences.read/write`.
  - The per-workout override uses `PreparationProgress.choose`.
- **Progress:**
  - Stored with `PreparationProgressStore`, keyed by the planned workout ID or a Gym Now draft ID.
  - Cleared when the workout is saved or discarded.
- **Warm-up sets:**
  - Pre-fill the existing warm-up set entry from `WarmUpStep`: kg in the `loadLabel` basis, reps, and the `warmUp = true` flag.
  - Show "assumed increments" when `incrementsAssumed`.
- **Rest timer:** after a warm-up set, suggest `RestGuidance.suggestedSeconds` (F26-10).
- **Switch-over:** move the 0.25 warm-up card from `GymWarmup.suggest` to `WarmUpSetPlanner` (F26-19).
- **Running context:**
  - Derive runner status from the existing returning-runner signals.
  - Derive recent lower-body strength from `TrainingExposure` or recovery (48 h).
  - Ask the indoor choice in the preparation sheet.
- **Race note:** a recorded warm-up jog is its own activity.
- **Threading:** generate off the UI thread (F26-20).
- **9F:**
  - Backup round trip with the preference and progress keys (A10).
  - Draft restore (A4).
  - Historical editing shows no preparation (A6).
  - Accessibility labels for each item, dose and level.
  - Mobile timing.
  - The optional "logged warm-up ≥ working load" hint (no analytics change).
- **D-6:** investigate a post-strength shortcut to the existing mobility routines in 9E. No
  recovery claims.

## Progress after Parts 9E–9F

- **9E: done.** Commits `302ce21f`, `6c717177`, `53c24200`; see `PART_9E_IMPLEMENTATION.md`.
- **9F: done locally.** Commit `603c0519` plus documentation; see `PART_9F_IMPLEMENTATION.md`.
  - Device, emulator and Xcode validation moves to 9G and the owner checklists.
- **Next (owner approval required):**
  1. Targeted integration of the PR #70 catalogue additions, against the requirements in PART_9F §9.
  2. Part 9G, following `RELEASE_ACCEPTANCE_0.26.md`.

## Targeted catalogue integration before 9G

Seven additions from PR #70 are integrated in draft PR #69, with the shared preparation and logging rules recorded in [the integration checkpoint](CATALOGUE_INTEGRATION_IMPLEMENTATION.md). Part 9G remains a separate release-validation step with the existing physical-device findings, owner artwork and preparation review, signed upgrade and full estimated workout duration checks.
