# 0.25 Part 8A — Strength coaching and analytics investigation

## Status

- **Scope:** investigation and planning only. No production code, version, CI configuration or release changed.
- **Starting point:** main `1f493bc9` ("Race Day Dreams 0.24.0-test1: strength and mobility"); `app/build.gradle` versionCode 37 / versionName `0.24.0-test1`; release tag `development` → `1f493bc9`.
- **Branch:** `feature/0.25-strength-coaching`, created from that commit. The older remote branch `ccr-60f602a7-tfmok3` holds unrelated earlier history, so the AGENTS.md "dedicated feature branch" convention was used instead.

**Documents in this folder**

| Document | Contents |
|---|---|
| `FINDINGS_REGISTER.md` | F25-01…F25-26 with severity, priority, evidence and acceptance criteria |
| `STRENGTH_ANALYTICS_INVENTORY.md` | Every existing strength metric, what is derivable and parity |
| `COACHING_SIMULATION_BASELINE.md` | Simulation method and results, plus the generated `coaching-simulation-baseline.txt` and `catalogue-coaching-audit.csv` |
| `IMPLEMENTATION_PLAN.md` | Revised 8B–8H plan and roadmap amendments |
| `PART_8E_HANDOVER_CONTRACT.md` | Codex metadata contract for Q-Rope and the six candidates |

**Evidence types used below**
- **Confirmed:** reproduced by `CoachingBaseline025Test` or read directly in the source.
- **Suspected:** a plausible cause with no reproduction.
- **Estimate:** a judgement.

## Data flow in brief

1. Stored sets (`StrengthSession` → `ExerciseSets` → `SetEntry`, now with optional `setting`, `dropSet`, `countBasis`, `loadBasis`) are read by `SharedCoachSnapshotReader` and the strength coordinators.
2. They then pass through pure sharedDomain engines:
   - `GymProgrammeGenerator`;
   - `GymNowWorkouts`;
   - `ExerciseSubstitutionEngine`;
   - `TrainingRecovery`;
   - `StrengthAnalytics` (legacy records and context);
   - `StrengthRecords`;
   - `StrengthVolume`;
   - `DashboardAnalytics`;
   - `StrengthProgressionAdvisor`;
   - `StrengthTargetProgression`.
3. The results are drawn by shared Compose screens (`SharedGymNowScreen`, `SharedStrengthRecordsScreen`, `SharedStrengthAnalyticsScreen`, `StrengthProgression.kt`, `SharedDashboards`, `SharedExerciseDetail`), which the Android activity and the iOS host (`IosScreens.kt`) both show.

Catalogue metadata comes from:
- `ExerciseCatalog`: definitions, generation and analytics eligibility, legacy duplicates;
- `ExerciseMetadataCatalog`: roles, legacy `BodyArea` groups, suitability, equipment;
- `MuscleTargetCatalog`: 23 anatomical regions plus neck;
- `ExerciseConventions` and `SetDetailsPolicy`: count and load basis, settings.

## A. Coaching architecture by area

For each area:
- **Current:** how it works now.
- **Files / rules:** where it lives and the rules it uses.
- **Tests:** existing coverage.
- **Deficiencies:** problems found.
- **Approach:** the recommended change.

### A1. Programme generation

- **Current:** deterministic six-week block.
  - Templates by frequency: 1–3 full body; 4 upper/lower; 5 U/L/Push/Pull/L; 6 PPL.
  - Each slot picks the first compatible ID from a **fixed list** (for example back squat → goblet → deadlift → bodyweight squat).
  - Sets, reps, RPE and rest come from goal, experience and priority.
  - A permutation search places sessions on the allowed days and penalises lower-body work next to demanding runs or recorded hard lower-body days.
- **Files / rules:** `GymProgrammeGenerator.kt` (`template`, `prescriptions`, `prescriptionsForIds`, `Search.permute`, `schedulingPenalty`, `conflicts`, `available`).
- **Tests:** `GymProgrammeTestSuite`, `GymProgrammeAllocationTestSuite`, `StrengthProgrammeGenerationContractTest`, `ExerciseExclusionTestSuite`.
- **Deficiencies:**
  - no vertical pull ever (F25-09);
  - about 20 candidate IDs out of 311;
  - suitability ignored (F25-10);
  - long sessions under-filled (F25-11);
  - history ignored (F25-13);
  - full-body-only templates for hybrid athletes (F25-14);
  - no race-week reduction (F25-15).
- **Approach:** keep the entry points, output types and scheduling search. Replace the fixed lists with metadata-driven role slots plus an eligibility table (8D).

### A2. Gym Now

- **Current:** two paths.
  - **Focus requests** reuse the generator with a reference date and copy one session.
  - **Muscle-group requests** filter the catalogue by equipment, suitability, exclusions and the #65 gate, then round-robin through the groups in favourite → primary-strength → **alphabetical** order.
  - Time is fitted conservatively.
- **Files:** `GymNowWorkouts.kt`, `SharedGymNowCoordinator`, `SharedGymNowScreen`.
- **Tests:** `GymNowWorkoutsTestSuite`, `FocusedOneOffWorkoutTest`, `GymNowScreenTest` (Android UI).
- **Deficiencies:**
  - the rope-machine option is rejected (F25-01, confirmed defect);
  - alphabetical bias (F25-16);
  - generator deficiencies are inherited by focus requests.
- **Visibility assertion:** F25-19 is classified as a **suspected test synchronisation issue**, not resolved.
  - The failure was `GymNowScreenTest.openWorkoutSavesOnlyEnteredActualsAndPauseRequiresExplicitResume` at line 178, in post-merge run 48967869324, attempt 1, API 35.
  - Line 177's `performScrollTo().assertIsDisplayed()` on the same node passed immediately before.
  - So the saved-set row left the viewport between two consecutive assertions. Most likely the keyboard closed (the focused RIR field is replaced on save) or the rest timer appeared, shifting the layout.
  - The emulator logged GPU buffer errors at the time. The data assertions (65 kg, 7 reps, RIR 3) are not the failing line.
  - A production defect is unlikely on this evidence but not excluded. 8G should reproduce it with repetitions.

### A3. Eligibility and substitution

- **Current:**
  - `ExerciseCatalog.excludedFromAutomaticGeneration` excludes 63 entries (the 0.24 additions and mobility) from generation. They stay selectable and substitutable.
  - `ExerciseSubstitutionEngine.rank` scores role overlap, primary `BodyArea` overlap, equipment and suitability, with goal-specific rules: MUSCLE uses primary-area overlap; SUPPORT_RUNNING and POWER use role overlap.
- **Deficiency:** substitution quality depends directly on the legacy `BodyArea` groups (F25-17). For example, with the MUSCLE goal a deadlift is matched on quads + glutes rather than the posterior chain.
- **Approach:** 8B corrects the groups, with a substitution diff in the report; 8D adds the eligibility table.

### A4. Equipment

- **Current:**
  - Settings labels map to `Equipment` capabilities (`GymNowWorkouts.capabilities`). "Full gym" and "machines" never imply specialist equipment (0.24 F24-20).
  - The generator also has hand-written per-ID equipment rules in `available()`.
- **Deficiency:** two parallel equipment systems: per-ID rules and metadata `EquipmentRequirement`. The rope label is missing from validation (F25-01).
- **Approach:** 8D uses metadata only and retires the per-ID rules, keeping behaviour through tests.

### A5. Objectives, experience and ability

- **Current:** goal sets rep ranges and rest. Experience sets beginners to two sets and RPE 5–7. Priority sets the sets for frequent running-first plans and the conflict weight.
- **Deficiency:** experience doesn't influence exercise choice in programmes (F25-10). There is no ability measure beyond logged loads.
- **Approach:** 8D.

### A6. Historical performance and progressive overload

- **Current:** progression is advisory only, through two overlapping engines:
  - `StrengthProgressionAdvisor`: two sessions at the top of the rep range at the intended effort → optional small increase;
  - `StrengthTargetProgression`: task-specific, optional.

  Both require recorded effort ("missing effort is unknown"). Generation never uses loads.
- **Tests:** `StrengthTargetProgressionTestSuite`, `StrengthRecommendationContractTest`.
- **Deficiency:** users who don't log effort never progress (F25-23).
- **Approach:** an effort-optional path, labelled as such, and one advisor (8D).

### A7. Duration and available time

- **Current:** 30/45/60/75 minutes. The per-exercise cost is about sets × (rest + 1 min) + 1.
- **Deficiencies:** under-fill (F25-11); 20 minutes unsupported (F25-12).

### A8. Muscle targeting, volume, fatigue and recovery

- **Current:**
  - Volume splits each working set equally across its legacy primary `BodyArea`s, with secondary exposure counted separately (`StrengthVolume`).
  - Recovery (`TrainingRecovery.review`) is **effort-evidence based**: RPE ≥ 9 / RIR ≤ 1 sets or session RPE ≥ 8, runs RPE ≥ 8 within 48 h, and corroborating health trends.
  - Conflicts are computed for the next 21 days (same day, day before, day after, race week).
- **Tests:** `TrainingRecoveryTestSuite`, `TrainingRecoveryContractTest`, `StrengthVolumeTestSuite`, `StrengthVolumePolicyTest`.
- **Deficiencies:**
  - unlogged effort gives no signal (F25-07);
  - inconsistent definitions (F25-08);
  - classification gaps (F25-17, F25-18).
- **What the current design does well:** it never claims a physiological fatigue measurement, and every output is explained with its limitations. 8B should keep that stance.

### A9. Running and strength interactions; races

- **Current:**
  - The generator penalises lower-body work on or the day before demanding runs (full weight) and the day after (one third), and writes a trade-off note per conflict.
  - `StrengthAnalytics.hardLowerBodyDates` (≥ 3 hard lower-body sets with effort) feeds the running planners: `OriginalTrainingPlanGenerator`, `WeeklyCoaching`, `WorkoutContext`, `AdaptiveCoaching`.
  - `TrainingRecovery.conflicts` adds race week.
- **Deficiencies:**
  - content isn't adapted, and the notes repeat (P4: 29 notes in six weeks, F25-14);
  - the generator doesn't consider race week (F25-15);
  - the planners aren't warned without logged effort (F25-07).

### A10. Missed workouts and returns

- **Current:** none in strength generation. The running side has its own return logic.
- **Deficiency:** F25-13.

## B. Muscle classification (F24-23 → F25-17)

The four concepts are separated as follows:

| Concept | Meaning | Current representation | Proposed (8B) |
|---|---|---|---|
| Anatomical involvement | Muscles that visibly participate | `MuscleTargetCatalog` primary/secondary/stretched (0.24) | Unchanged |
| Training stimulus | Regions that receive meaningful training from a working set | Implicitly the legacy primary `BodyArea`s | Explicit `primaryStimulus` ⊆ anatomical primary, plus `supporting` |
| Recovery demand | How much lower-body or systemic demand a set adds | Region + RPE only | `recoveryDemand` class by pattern and loading, with overrides |
| Suitability | Programming fit for goal, level and substitution | Roles + `Suitability` + `BodyArea` overlap | Roles + suitability + stimulus regions |

**Assessment of the catalogue (311 exercises)**

- 210 exercises differ from the coaching groups (202 of 302 in 0.24; +8 from the 0.24 mobility entries and the newest additions).
- **154 are granularity or secondary-only differences**: the anatomy names more regions, or the coaching secondary is broader. These are legitimate and need no change.
- **56 disagree on primary** (48 excluding mobility). They need a per-exercise decision in 8B. Confirmed example:
  - `deadlift`: coaching glutes + quads; anatomy glute max + hamstrings + lower back.

  Hamstring and lower-back working sets are therefore missing from deadlift volume and from MUSCLE-goal substitution matching.
- Lat pulldown and pull-up list upper back as a coaching primary where the anatomy has lats only. This is a defensible coaching choice (rhomboid and mid-trapezius work); it is likely to be retained with a note.

**Downstream effects confirmed in code**

- **Volume and muscle coverage:** primary shares.
- **Gym Now muscle focus:** `MuscleGroup.matches` uses primary areas.
- **MUSCLE-goal substitution:** primary-area overlap.
- **Run conflicts:** `meaningfulLower`; 7 exercises have lower anatomical primaries but no lower coaching primary (F25-18).

**Not affected**

- Recovery review: effort-based, not muscle-based.
- Generator exercise choice: fixed lists.

**Proposed sustainable architecture**

- One maintained classification: anatomical targets plus the stimulus subset and the demand class.
- The legacy groups become a derived projection, so new exercises need no second hand classification and 8E inherits it automatically.
- No activation percentages. Recovery wording stays "exposure", not "fatigue".

## C. Personal bests and volume (F24-32 and related)

Confirmed behaviour (baseline Part 4):

| Case | Current | Correct? |
|---|---|---|
| 2 × 27 kg dumbbells, basis EACH_IMPLEMENT | PB shown as 27 kg (per dumbbell) | Display fine, but its history is shared with TOTAL sets (F25-02) |
| Barbell 60 kg and dumbbells 27 kg each, same exercise | One history; 60 "beats" 27 | No (F25-02) |
| Single-arm 27 kg row | Stored 27 EACH_IMPLEMENT; never doubled | Correct today. Any future "total load" needs an implement count (F25-25) |
| Machine or band setting, 0 kg | "10 reps at 0 kg" record | No (F25-03) |
| Resistance band category | Label only, never kg | Correct |
| Assisted exercises | None in the catalogue | Rule needed for the future (8C) |
| Bodyweight exercises | Bodyweight-reps record | Correct |
| Weighted bodyweight | "Added load" (legacy) / load records (Records) | Correct as added load; not bodyweight-relative |
| Duration and distance | Duration/distance records keyed by load | Correct |
| Drop sets | Working sets; can create rep-at-load records | Policy needed (F25-06) |
| Warm-ups | Excluded everywhere | Correct |
| Edits, deletions, imports | Recomputed from stored sets on every read | Correct |
| Manual historical PBs | `HistoricalStrengthRecord` merged in `StrengthProgression.timeline`; Android entry only | iOS gap (F25-20) |
| Backup and restore | Sets round-trip with optional fields (0.24 7D) | Correct |
| Two engines | Legacy and Records disagree (stretches, categories) | No (F25-04) |
| Volume | kg × reps as entered | Not comparable (F25-05) |

**Keeping history comparable**

- Never rewrite stored sets. Pre-0.24 sets (null basis) form an "as recorded" history that is shown, not merged with known-basis histories.
- Comparable external load is computed only where the basis is known, and labelled. Unknown is "not comparable", never guessed.

## D. Issue #65 and Gym Now eligibility

- The 63 excluded entries stay excluded until the 8D eligibility table lists each with goals and levels.
- `catalogue-coaching-audit.csv` gives the inputs: roles, suitability (163 beginner-friendly, 110 intermediate, 38 technical), measurement, and conventions.
- **Proposed default rules for 8D:**
  - POWER/CONDITIONING roles only for POWER or GENERAL goals with intermediate-plus experience;
  - TECHNICAL never for beginners;
  - mobility never in strength slots;
  - rope-machine entries only when the rope label is selected;
  - unilateral variants are preferred for SUPPORT_RUNNING.
- The generator already considers equipment, the running calendar and recorded hard lower-body days.
- It does not consider pattern or muscle balance, complexity, recent history, repetition across sessions, progressive overload, race week, or available duration beyond a budget cut-off. Evidence: baseline Part 1.

## E. Analytics

See `STRENGTH_ANALYTICS_INVENTORY.md`.

- **Coverage:** all metrics come from stored sets, so history is covered and users don't start again.
- **Architecture:**
  - Feasible as a single sharedDomain facade, computed once per snapshot and memoised like the existing snapshot reader memo.
  - `DashboardHistoryPerformanceTest` is the guard for the 0.21 performance work.
- **Dashboard (8F.2):** action-oriented. Exposure and coverage use the existing `MuscleMap` component with new region tiers, and are kept visually separate from the effort/exposure observation.
- **Progress (8F.3):** analytical; P1 metrics are derivable. Muscle-specific "volume" is replaced by **direct and indirect working-set exposure** per region, because kg × reps across exercises isn't defensible.
- **Per-exercise analytics (8F.4):** feasible by extending `SharedExerciseDetail`, adapting to the measurement profile and conventions.

## F. Simulation baseline

See `COACHING_SIMULATION_BASELINE.md`.

- 9 profiles, 6 Gym Now requests and 10 scenario groups.
- 15 outcomes are deficient or defective, 3 are correct or acceptable, and 2 are open owner decisions.

## G. iOS and reliability

| Item | Automated / simulator | Physical device |
|---|---|---|
| F25-20 historical PB entry and history on iOS | Shared screen + iOS UI test | Acceptance tap-through |
| F25-21 draft persistence | Unit + iOS UI test (process relaunch) | Optional |
| TalkBack / VoiceOver | Semantics tests only | Required: never claimed without a device |
| Dynamic Type | Simulator large-text runs | Device spot check |
| iPhone acceptance | — | Required |
| F25-19 Gym Now assertion | Stability repetitions in CI (8H) | — |

## Tests run in 8A

- `./gradlew :sharedDomain:jvmTest --tests '*CoachingBaseline025Test*' --offline`: passes against the committed golden files. It is new and test-only.
- `python3 scripts/format-code.py --check`: run before commit.
- No other suite was run, because no production code changed.

## Risks and open questions

- **Correcting the coaching groups changes dashboard muscle figures and substitutions.** This is mitigated by the 8B diff report, and should be decided per exercise.
- **The exposure observation could read as a fatigue claim.** Mitigated by wording tests.
- **Splitting PB histories by basis may surprise users.** Mitigated by labels and an explanation.
- **Generator changes alter every new programme.** Existing programmes are never regenerated silently.
- **Owner decisions:** see `IMPLEMENTATION_PLAN.md` R-1…R-4, plus F25-06 (drop-set records), F25-12 (20-minute sessions), F25-18 (adductors as lower-body demand), F25-26 (deload), and the region-exposure counting method (full direct sets per primary-stimulus region instead of 1/n shares).
