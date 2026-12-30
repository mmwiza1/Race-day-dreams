# Strength audit (checkpoint A2)

Baseline: 0.26.0-test1 / 39 (`3ac6a252`).

Evidence comes from these audit tests in `sharedDomain/src/jvmTest/kotlin/org/racedaydreams/audit/`:
- `Audit026StrengthDurationTest`
- `Audit026GymNowContentTest`
- `Audit026CatalogueSweepTest`

Their outputs are in `evidence/` (`gymnow-durations.tsv`, `programme-durations.tsv`, `gymnow-content.tsv`, `catalogue-sweep.tsv`). Those audit runs are the Domain execution class. The 0.26 CI instrumentation and screenshots were reviewed for UI (UI-CI).

## 1. What works (confirmed)

| Area | Evidence | Result |
|---|---|---|
| Programme generation across equipment, goals, experience levels, 2, 3 and 5 days, and 20–75 min | 1,500 generated sessions (5 equipment sets × 3 goals × 2 experience levels × 3 frequencies × 5 durations) | All generated. **None exceeds the requested length.** |
| Gym Now generation | 375 requests (5 equipment sets × 5 focuses × 3 experience levels × 5 durations) | 365 generated. The 10 rejections are bodyweight-only or Q-Rope "arms" for a beginner, which show a clear message: "No exercise fits the selected muscle groups, equipment and experience" |
| Catalogue integrity (all 382 entries) | `catalogue-sweep.tsv` | 382 guides. 382 artwork assets, all packaged under `app/src/main/res/drawable-nodpi`. 0 anatomical contradictions. 0 duplicate names. 0 alias–name collisions. 0 aliases shared between entries. Every packaged `guide_*` file is referenced (the 8 not referenced by the catalogue are used by configuration artwork or preparation routines). 369 distinct images; 3 images shared by 3 entries each, all documented "identical visible position" variants |
| Retained structural suites | Baseline run: ExerciseMetadata 5,322, TechniqueGuidance 2,382, ExerciseSubstitutionEngine 246,871, GymNowWorkouts 24,502, GymProgramme 37,307, StrengthProgramme 389,025, StrengthRecords 34, StrengthVolume 1,043 checks | All pass |
| Warm-up and preparation engine | 9G `WorkoutDuration026Test` plus this audit's rerun | Quick and Standard never lengthen the session or remove working exercises. Extended is labelled with its extra time |
| Specialist equipment safeguard | `GymNowWorkouts.capabilities` | "full gym" never implies an endless rope machine, Q-Rope or rower |
| Swap alternatives | `gymnow-content.tsv`, SWAP rows | Swaps honour selected equipment, and Q-Rope swaps appear (for example push-up → `q-rope-split-stance-chest-press`) |
| Analytics exclusions | Sweep: 64 entries `countsTowardsStrengthAnalytics=false` (mobility, stretch, preparation) | Matches the approved 7C and 9G policy |

## 2. Complete session duration against the requested duration

Method: the production `ProgrammeTime` model. Total = preparation + working sets (about 3 s per repetition + 15 s set-up) + rest + transitions (60 s, or 120 s for barbell loading). Preparation is at the Standard level for Gym Now. This is an estimate, not elapsed user time.

**Gym Now, intermediate, estimated total minutes (share of request):**

| Equipment / focus | 30 min | 60 min | 75 min |
|---|---|---|---|
| Full gym, full body | 25.3 (84 %) | 57.8 (96 %) | **57.8 (77 %)** |
| Full gym, lower | 24.0 (80 %) | 46.0 (77 %) | **46.0 (61 %)** |
| Full gym, arms | 17.8 (59 %) | 23.0 (38 %) | **23.0 (31 %)** |
| Home dumbbells + bands, upper | 25.8 (86 %) | 44.8 (75 %) | 44.8 (60 %) |
| Bodyweight, full body | 23.5 (78 %) | 31.0 (52 %) | 31.0 (41 %) |
| Bodyweight, upper | 13.0 (43 %) | 13.0 (22 %) | **13.0 (17 %)** |
| Q-Rope + bodyweight, upper | 13.0 (43 %) | 13.0 (22 %) | 13.0 (17 %) |

Across all 365 generated Gym Now sessions:
- 229 (63 %) are estimated at under 75 % of the requested length.
- 0 exceed it.

Across 1,500 programme sessions:
- 604 (40 %) are under 75 % of the requested length.
- 0 exceed it.

**Root cause (Source).** Two hard caps limit every session at 60 minutes and above:
- `ProgrammeTime.MAX_EXERCISES = 8` and `MAX_SESSION_SETS = 21`;
- every Gym Now slot uses 3 sets (`gymnow-content.tsv`).

So 60- and 75-minute full-gym requests produce **the identical session** (7 exercises, 21 sets). Focused requests (arms, core) and small exercise pools (bodyweight, Q-Rope) stop much earlier.

Two different questions:
- **Short sessions as such.** A deliberate cap on working sets is a defensible coaching policy. Fewer, higher-quality sets is a reasonable choice and is not a defect.
- **How the shortfall is communicated.** This is where the problems are:
  1. The **Gym Now preview header shows the requested length, not the estimate.** `SharedGymNowScreen.kt:852` reads "Your workout · N exercises · about $minutes min", where `minutes` is the chip selection (line 607). A 75-minute bodyweight upper-body request reads "2 exercises · about 75 min" for an estimated 13-minute session. **Confirmed defect, PA26-001.**
  2. **Gym Now gives no shortfall note.** Programmes add one only below 70 % (`GymProgrammeGenerator.kt:106–110`). Its wording blames equipment ("because few suitable exercises fit the selected equipment"), but the full-gym 75-minute programme sessions under 70 % are capped by set count, not equipment. **PA26-002** (coaching and communication; widens F26-28).

## 3. Equipment selection without effect

Choosing **Q-Rope** or **rowing machine** in Gym Now produces exactly the bodyweight-only workout (`gymnow-content.tsv`: `q-rope`, `q-rope+bw`, `rower+bw` and `bodyweight` rows are identical). This follows the approved 0.25 and 0.26 policy that Q-Rope hand-draw and rower entries are manual-selection only (`GenerationReview.kt:118–125`). However, the chip itself gives no hint of this. A Q-Rope owner gets a 2-exercise, 13-minute upper-body session whatever duration they pick, and Q-Rope work is reachable only through **Swap**. **PA26-003** (UX friction, Medium).

The **bodyweight exercise pool** for upper body produces 2 exercises (push-up, prone Y raise) at every duration. Arms produces 1 exercise, or none for a beginner. **PA26-004** (coaching or feature limitation; overlaps the accepted F25-27).

## 4. Logging, conventions and records

- **F24-14 still present** (Domain probe): hidden `lunge`, `row` and `calf-raise` estimate e1RM; their visible twins `barbell-lunge`, `barbell-row` and `standing-calf-raise` do not. A user who moves to the twin loses e1RM continuity. Only 14 of 382 entries estimate e1RM (by design). **PA26-006** (Low).
- **F24-35 resolved:** the iOS historical log persists its draft (`IosScreens.kt`, `session.gym.historicalLogDraft`).
- Equipment-specific resistance, drop sets, warm-up flags, unilateral counting and configuration histories are covered by the retained suites and the 0.25 and 0.26 tests (all passing). A3 re-tests cross-screen analytics agreement with independent fixtures.

## 5. Durations requested by the owner (20/30/45/60/75 min)

All five durations are covered in `gymnow-durations.tsv` (every equipment set, focus and experience level) and `programme-durations.tsv` (every goal, experience level and frequency).

- **20 minutes:** Gym Now reaches 75–90 % of the request except focused upper/arms/core with small pools.
- **30 and 45 minutes:** mostly 70–95 % with full or home equipment.
- **60 and 75 minutes:** limited by the caps (§2).

The 9G finding that Quick and Standard preparation never push a session over its length is **reconfirmed**.

## 6. Status of earlier strength findings

- F26-27 (arms Quick empty) is unchanged and accepted.
- F26-28 is unchanged. This audit shows it is broader than "very limited equipment" (§2) and merges it into PA26-002.
- F25-27 is unchanged and accepted.
- F24-25 is unchanged and accepted.
