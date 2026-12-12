# Part 8E handover contract (Codex: Q-Rope and catalogue expansion)

Prepared in Part 8A by Claude. Codex starts 8E only after the owner approves it, on the same 0.25 branch and draft PR. **8E must start after 8B and 8C have merged into the branch**, because both change the metadata fields below.

## 1. What must be preserved

- **Endless rope entries:** keep the eight existing endless rope entries and their IDs:
  - `standing-rope-pull`
  - `seated-rope-pull`
  - `standing-horizontal-rope-pull`
  - `standing-incline-rope-pull`
  - `seated-incline-rope-pull`
  - `side-on-rope-pull`
  - `timed-standing-rope-pull`
  - `timed-seated-rope-pull`
  - their history, PBs, programmes and backups.

  Don't rename an ID. A display rename keeps the old name as an alias.
- **Standards:** follow `docs/EXERCISE_DEVELOPMENT_STANDARDS.md` in full:
  - guide fields;
  - anatomical targets;
  - the strict completeness tests;
  - artwork workflow and reference library;
  - provenance.

## 2. Research rules

- **Sources:** research the manufacturer's public exercise demonstrations (Q-Rope / endless rope machines, e.g. the Select Fitness guide already cited in issue #61) and record dated, attributable sources in the 8E report.
- **What counts as an entry:** add an entry only for a genuinely distinct movement (different body position, pull direction, plane or primary region). Grip or stance trivia becomes an alias or a guide note.
- **Not a quota:** the preliminary list of 23 is not a target. Deduplicate against the catalogue first: an existing equivalent gains equipment compatibility (`EquipmentRequirement` alternative) or an alias instead of a new ID.
- **Search terms:** "Q-Rope", "QRope", "Q Rope" and "Endless rope" must find the family (`ExerciseSearch` aliases or equipment text).
- **Settings:** a rope resistance setting is never kilograms. Rope exercises log total pulls (`SetDetailsPolicy.countsPulls`) or time, plus the optional setting label.

## 3. Metadata contract per new exercise

| Field | Rule |
|---|---|
| ID | kebab-case, unique, stable; never reuse a retired ID |
| Name, aliases | Canonical name; aliases for brand names and common variants |
| `StrengthExercise` | region, mode (WEIGHTED / BODYWEIGHT / WEIGHTED_BODYWEIGHT), `estimateOneRepMax` true only for stable loaded lifts where Epley is meaningful; measurement profile |
| Conventions | count STANDARD / EACH_SIDE / EACH_DIRECTION; load TOTAL / EACH_IMPLEMENT / NONE; **implement count 1 or 2 for EACH_IMPLEMENT** (added in 8C, F25-25) |
| `ExerciseMetadata` | roles, legacy coaching primary/secondary `BodyArea`s **as corrected under the 8B rules**, suitability, `EquipmentRequirement` (specialist equipment flagged so "full gym" never implies it) |
| Training-stimulus tier | per 8B: primary-stimulus regions, supporting regions, recovery-demand class (none / low / moderate / high) and pattern demand. Never activation percentages |
| Muscle targets | anatomical primary / secondary / stretched regions (`MuscleTargetCatalog`); `LegacyClassificationDifferencesTest` CSV regenerated and every new difference justified in the 8E report |
| Generation eligibility | default **excluded** from automatic generation unless the 8D eligibility table lists it with goals and levels; record the reason |
| Analytics eligibility | counts toward strength analytics unless it is a mobility/stretch entry |
| Guide | overview, equipment, setup, numbered steps, cues, mistakes, breathing, safety; logging text generated, not hand-written |
| Artwork | WebP from the approved pipeline, reviewed against the spec, provenance recorded; no placeholder |

## 4. The six additional candidates

Check each against existing equivalents before adding.

1. **Double-Elevated Single-Leg Hip Thrust.** The confirmed specification:
   - upper back supported on a larger box or bench;
   - working foot on a **separate smaller box**;
   - non-working leg raised with the knee bent;
   - starts with the hips lowered and finishes at full hip extension;
   - EACH_SIDE reps; optional load (load TOTAL, e.g. a dumbbell on the hip);
   - **not** the floor-based foot-elevated single-leg glute bridge.

   The illustration must show both elevated supports clearly.
2. **Foot-Elevated Single-Leg Glute Bridge:** floor-based, shoulders on the floor, one foot on a box. A distinct entry from (1) unless an existing entry matches.
3. **Medicine Ball Dead Bug:** check against `dead-bug`. A new entry only if ball-transfer mechanics differ; otherwise add an equipment alternative and a guide note.
4. **Standing Staggered-Stance Dumbbell Row:** check against `dumbbell-row` and the single-arm rows. Implement count 1.
5. **Overhead March:** clarify the load (dumbbell/plate/kettlebell overhead) and the count (EACH_SIDE steps vs time); a duration or reps decision with its reasoning.
6. **Jumping Lunge and Jump Squat Combination:** a complex sequence. Count one full sequence as one rep; POWER/CONDITIONING roles; TECHNICAL or INTERMEDIATE suitability; excluded from beginner generation.

## 5. Acceptance criteria for 8E

- All strict catalogue tests pass:
  - guide completeness;
  - artwork resources;
  - muscle targets;
  - legacy CSV;
  - search;
  - conventions.
- `CoachingBaseline025Test` is regenerated. The diff shows only the expected `catalogue-coaching-audit.csv` rows and no programme changes, unless the 8D eligibility table opted entries in.
- No existing ID, history, PB or backup changes meaning; the backup round-trip tests pass.
- The 8E report lists:
  - every new ID and every candidate rejected or merged, with the reason;
  - sources;
  - artwork provenance;
  - the catalogue count before and after.
- Local tests only, with `[skip ci]` commits, per the CI batching policy in AGENTS.md.
