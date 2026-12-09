# Exercise requirements matrix (0.24 Part 7A)

This matrix covers every movement requested in [issue #61](https://github.com/mmwiza1/Race-day-dreams/issues/61):
- the body (5 December whiteboard);
- the lunge follow-up (5 December);
- the three clarifications (8 December);
- the crab walk addition and its confirmation (8 December);
- the mobility list (8 December);
- the 25 further mobility movements (8 December);
- the pistol expansion (9 December).

The owner's clarifications are applied as written and are not reopened:
- the kettlebell tightrope rotation is a low, tandem-stance pass;
- the anchored band flutter and the band hold are separate exercises;
- the rope pull is an endless rope machine;
- crab walks are upright lateral walks.

Machine-readable source: [`exercise-requirements-matrix.csv`](exercise-requirements-matrix.csv).
It has one row per requested item, with the same columns as below. Generate the tables from the
CSV rather than editing both.

## 7B.2 status

The CSV now has a `status_7b2` column for every 7B.2 row:
- rows 31 and 57: **integrated** (`bodyweight-bulgarian-split-squat`, `bodyweight-walking-lunge`), reusing existing art;
- row 40: split into `seated-incline-rope-pull` and `standing-incline-rope-pull` (C-3);
- rows 38 and 39 also gain timed entries (`timed-seated-rope-pull`, `timed-standing-rope-pull`, D-3);
- row 48: placement cue done;
- rows 10 (C-1) and 42 (C-2): deferred; row 82 (suitcase lunge): not recommended now;
- every other 7B.2 row: **staged, awaiting art**, with its batch and IDs.

Full staged fields: [7b2-staged-definitions.json](7b2-staged-definitions.json). Record:
[PART_7B_2_IMPLEMENTATION.md](PART_7B_2_IMPLEMENTATION.md).

## Classification key

| Class | Meaning |
|---|---|
| **Supported** | An existing ID already represents the movement correctly. |
| **Alias** | An existing (or proposed) ID represents it; only a search alias and, at most, a guide note are needed. |
| **Correction** | An existing entry has the wrong equipment, measurement, guide or art for this movement. |
| **New** | A genuinely new exercise ID with its own guide and (usually) a new illustration. |
| **Logging** | Accurate logging needs a capability the set model lacks (shown as a secondary flag). |
| **Clarify** | The owner's intent is ambiguous. Nothing is added until the owner confirms. |
| **Not recommended** | Excluded, with the justification given. |

"Count" is the counting convention the guide and set table must state: total, per side, per
direction, per arm, or per dumbbell for load.

## Summary

| Measure | Value |
|---|---|
| Requested items (matrix rows) | **156** (the issue's estimate was about 158) |
| Already supported | 21 |
| Alias only | 18 |
| Correction as the main action | 5, plus 13 rows that also need a correction |
| **Genuinely new IDs** | **106**: 51 strength and functional, 55 mobility, activation and stretching |
| Need clarification | 4 (hip circles, toe raises, kneeling adductor slide, deficit pistol). Only the kneeling adductor slide would add an ID. |
| Not recommended | 2 (BOSU rope pull, front-rack lunge IDs) |
| Need new logging capability (secondary flag) | 9 rows, grouped into six capabilities (L-1 to L-6 below) |
| Projected catalogue size | **352 IDs** (246 + 106), or 353 if the kneeling slide is confirmed. **347 displayed** if the five legacy duplicates are hidden (D-4). |
| Mobility identities after 0.24 | **60**: 55 new plus 5 existing given mobility or activation roles. This is within the 60–70 target. |
| New illustrations | **96**. Ten new entries reuse an existing image (seven routine images, plus the walking-lunge, cossack and Bulgarian images where their pose already matches). |

New IDs by type: 34 strength, 26 dynamic mobility, 25 static stretch, 9 activation,
6 conditioning (rope machine), 4 functional and 2 balance.

## Logging capabilities the matrix depends on

These are separate from catalogue additions and are planned for 7D, not 7B.

| ID | Capability | Needed by | Smallest safe approach |
|---|---|---|---|
| L-1 | Counting convention shown per exercise (per side, per direction, per arm, total pulls) | 78 new entries, plus the 52 existing entries with the unilateral role. Examples: single-leg wall sit 1 min/leg; tandem pass 10 each direction | **Catalogue-level** field, with no storage change. The set table and guide show "reps per side" and similar. Values entered keep today's meaning. |
| L-2 | Load convention (per dumbbell or per hand versus total) | All dumbbell and kettlebell pairs; today only farmer's and suitcase carry show "per hand" | Catalogue-level field replacing the hard-coded ID check in `StrengthSetTable.kt:72` and Android's `HistoricalStrengthWorkoutForm.kt:382` |
| L-3 | Band resistance level | Banded clamshell, anchored band flutter and hold, banded lateral walk, band pull-apart, all six existing band exercises | **Optional set-level field.** The stored-set decoder accepts only an exact set of fields (`StrengthEvidenceJson.readAcceptedSession`), so this needs a coordinated codec, backup and migration change (D-2). |
| L-4 | Machine resistance setting (unitless) for the endless rope machine | 7 rope entries | Same optional field as L-3, labelled "setting". Never kg. |
| L-5 | Weight reduction / drop sets | Plate squat to overhead press, owner's finisher | **Already loggable** as consecutive sets at lower load. A drop-set marker and rest-timer suppression are an optional enhancement (D-11). |
| L-6 | Assisted or counterbalance load | Counterbalance pistol, supported or suspension pistol | Recommend reps only, with assistance described by the equipment. Negative or assistive load would make load PBs misleading (D-7). |

## Owner's 5 December session: can each item be logged after 0.24?

| Item | Logged as | Before 0.24 | After 7B (catalogue) | After 7D (logging) |
|---|---|---|---|---|
| Incline DB press 10/8/6/4 | `incline-dumbbell-press` | Yes. The load label does not say "per dumbbell". | Yes | Load convention shown (L-2) |
| Seated rear delt fly 12–14 | `rear-delt-fly` + alias | Yes, but not findable as "seated" or "reverse fly" | Yes | — |
| Adductor sliders 6–8 | `slider-lateral-lunge` | **No** | Yes, per side | Per-side label (L-1) |
| Side clamshells 12 | `clamshell` | **No** | Yes | Per side |
| Optional rope pulldowns 20 | `seated-rope-pull` | **No** (cable rope pressdown is a different movement) | Yes, 20 pulls | Resistance setting (L-4) |
| Zottman curls 8–10 | `zottman-curl` | **No** | Yes | Per dumbbell |
| Bulgarian split squats 8–10 | `split-squat` | Yes (per-leg convention implicit) | Yes | Per side shown |
| KB tightrope rotation 10 each side | `kettlebell-tandem-around-the-body-pass` | **No** | Yes, 10 per direction | Direction stated (L-1) |
| Kneeling overhead press 8–10 | half- or tall-kneeling press | **No** | Yes (stance to confirm, D-9) | — |
| Single-leg wall sit 1 min/leg | `single-leg-wall-sit` | **No** | Yes, 60 s per side | Per-side label |
| Plank 2-minute block: 1 min with 10 kg vest, brief rest, 1 min without | `weighted-plank` 10 kg × 60 s, then `plank` × 60 s (or `weighted-plank` 0 kg × 60 s) | Partly: possible, but the vest is not an equipment option | Yes, vest added | — |
| Band flutter 1 min, then hold 1 min | the two anchored-band entries | **No** | Yes (60 s each) | Band level (L-3) |
| Plate squat to OHP with weight reduction | `plate-squat-to-press` | **No** | Yes, as sets at decreasing load | Drop marker optional (L-5); timing to confirm |

Before 0.24, only **3 of 13 items** can be logged without substitutes or invented values, plus the plank block in part (the vest is not an equipment option). The other **9 need new catalogue entries**. After 7B, all
13 can be logged. After 7D, the conventions and resistance are explicit as well.

## Decisions referenced (see the [implementation plan](IMPLEMENTATION_PLAN.md#decisions-requiring-owner-approval))

D-1 illustration production, D-2 optional resistance field, D-3 rope-pull measurement,
D-4 legacy duplicates, D-5 thruster display name, D-6 elevated vs deficit pistol, D-7 counterbalance
logging, D-8 deep squat hold entry, D-9 kneeling-press stance, D-10 new body areas (neck, feet),
D-11 drop-set marker.

## Owner decisions (9 December) and 7B.1 revisions

The owner approved 7A with the decisions below. **This section overrides the 7A rows where they
differ.** The CSV's `status_7b1` column gives every row's current status. Details are in
[PART_7B_1_IMPLEMENTATION.md](PART_7B_1_IMPLEMENTATION.md).

| Decision | Ruling | Effect on the matrix |
|---|---|---|
| D-1 | Approved | Art produced by the owner or an approved tool from Claude's specs; the first batch is in the implementation doc §13 |
| D-2 | Approved (7D) | Optional band or machine setting; never kilograms, never a PB |
| D-3 | **Amended** | Rope pulls: `REPS_ONLY` total pulls for every variant, plus `DURATION` entries for the standing and seated setups (+2 entries) |
| D-4 | Approved | **Done in 7B.1** |
| D-5 | Approved | **Done in 7B.1** |
| D-6 | Conditional | Mechanics judged equivalent, so row 88 becomes an alias of `elevated-pistol-squat` (provisional until the art confirms the stance) |
| D-7 | **Amended** | Counterbalance pistol: reps, with the counterweight in the D-2 setting field (never progressive load) |
| D-8 | Conditional | **Condition not met:** the deep squat hold is a distinct mobility position, so row 120 becomes NEW in 7C |
| D-9 | Both stances | 7B.2 adds tall-kneeling and half-kneeling overhead presses |
| D-10 | Approved | Neck body area in 7C |
| D-11 | Approved (7D) | Drop-set marker, persisted |
| D-12 | Approved | 7B.1 / 7B.2 split |
| D-13 | Keep the loaded entry | `tibialis-raise` stays loaded (new art in 7B.2). Row 131 becomes a NEW bodyweight wall tibialis raise in 7C. |

**Row status after 7B.1** (156 rows):

| Status | Rows |
|---|---|
| Done in 7B.1 | 11: aliases on rows 4, 5, 7, 8, 46, 80 and 84; alternatives and aliases on rows 33, 55, 63 and 85 |
| 7B.2 | 62 (new strength entries, the aliases that ship with them, and the row 48 guide cue) |
| 7C | 59 (mobility, including rows 96, 120, 126 and 131) |
| Supported, unchanged | 21 |
| Not recommended | 2 |
| Deferred | 1 (row 10, kneeling adductor slide, C-1) |

**Revised classifications:**
- row 88: Clarify → Alias;
- row 96: Clarify → New;
- row 120: Alias → New;
- row 131: Clarify → New.

**Revised net new estimate:**
- 7A estimated 106 new entries;
- +2 (rows 96 and 131);
- +1 (row 120);
- +2 rope-pull duration entries (D-3);
- −1 (row 88, now an alias);
- row 10 still deferred.

That gives about **110** before the 7B.2 and 7C reviews, so the projected catalogue is about 356 IDs. The final count is set entry by entry in each batch.

## Matrix

### Zottman curl

| # | Requested | Existing ID | Class | Proposed name (ID) | Equipment | Primary / secondary | Measure · count | Type | Art | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| 1 | Zottman curl (standing) | — | New | Zottman Curl (`zottman-curl`)<br>Aliases: Zottman Curls; Standing Zottman Curl | dumbbells | Biceps / Forearms / grip | LOAD_REPS · per dumbbell | strength | new | Supinated lift, pronated lowering. Load convention: per dumbbell. |
| 2 | Zottman curl (seated) | — | Alias | Zottman Curl (`zottman-curl`)<br>Aliases: Seated Zottman Curl | dumbbells + bench | Biceps / Forearms / grip | LOAD_REPS · per dumbbell | strength | none (guide note) | Same mechanics; seated removes leg drive. Guide mentions the seated option. |
| 3 | Zottman curl (alternating) | — | Alias | Zottman Curl (`zottman-curl`)<br>Aliases: Alternating Zottman Curl | dumbbells | Biceps / Forearms / grip | LOAD_REPS · per arm | strength | none | Alternating is a performance option; reps counted per arm (guide states it). |

### Rear delt fly

| # | Requested | Existing ID | Class | Proposed name (ID) | Equipment | Primary / secondary | Measure · count | Type | Art | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| 4 | Seated dumbbell rear delt fly | `rear-delt-fly` | Alias + Correction | Rear-Delt Fly (`rear-delt-fly`)<br>Aliases: Seated Rear Delt Fly; Seated Reverse Fly | dumbbells (+bench) | Shoulders / Upper back | LOAD_REPS · per dumbbell | strength | existing | Owner's 5 Dec movement. Guide adds the seated, chest-over-knees option; equipment alternative with bench. |
| 5 | Bent-over dumbbell rear delt fly | `rear-delt-fly` | Alias | Rear-Delt Fly (`rear-delt-fly`)<br>Aliases: Bent-Over Rear Delt Fly; Reverse Fly; Rear Delt Raise | dumbbells | Shoulders / Upper back | LOAD_REPS · per dumbbell | strength | existing | Existing entry has no aliases. |
| 6 | Cable rear delt fly | — | New | Cable Rear-Delt Fly (`cable-rear-delt-fly`)<br>Aliases: Cable Reverse Fly; Cable Rear Delt Crossover | cables (two handles or cable ends) | Shoulders / Upper back | LOAD_REPS · per stack | strength | new | Distinct equipment and resistance curve. |
| 7 | Band rear delt fly | `band-pull-apart` | Alias | Band Pull-Apart (`band-pull-apart`)<br>Aliases: Band Reverse Fly; Band Rear Delt Fly | resistance band | Upper back; Shoulders / — | REPS_ONLY · total | activation | existing | Same horizontal-abduction mechanics as a pull-apart; alias avoids a duplicate ID. |
| 8 | Reverse pec deck | `reverse-pec-deck` | Alias | Reverse Pec Deck (`reverse-pec-deck`)<br>Aliases: Rear Delt Machine Fly; Reverse Fly Machine | reverse pec deck machine | Shoulders / Upper back | LOAD_REPS · machine stack | strength | existing | Supported; add aliases only. |

### Adductor slider

| # | Requested | Existing ID | Class | Proposed name (ID) | Equipment | Primary / secondary | Measure · count | Type | Art | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| 9 | Standing lateral adductor slide (slider lateral lunge) | — | New | Slider Lateral Lunge (`slider-lateral-lunge`)<br>Aliases: Adductor Slider; Adductor Slide; Lateral Slide-Out; Sliding Lateral Lunge | sliders + smooth floor | Inner thigh; Glutes / Quads | REPS_ONLY · per side | strength | new | Owner 5 Dec 'adductor sliders 6-8'. Also covers the sliding lateral lunge request (one ID). |
| 10 | Kneeling adductor slide | — | Clarify | Kneeling Adductor Slide (proposed) (`kneeling-adductor-slide`) | slider + mat | Inner thigh / Trunk | REPS_ONLY · per side | strength | new | Issue asks for 'validated kneeling variants'. Mechanics not yet confirmed; owner to confirm before adding. |

### Clamshell

| # | Requested | Existing ID | Class | Proposed name (ID) | Equipment | Primary / secondary | Measure · count | Type | Art | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| 11 | Clamshell (bodyweight) | — | New | Clamshell (`clamshell`)<br>Aliases: Side Clamshell; Side-Lying Clamshell; Clams | bodyweight (mat) | Glutes / — | REPS_ONLY · per side | activation | new | Owner 5 Dec 'side clamshells 12'. |
| 12 | Banded clamshell | — | New + Logging | Banded Clamshell (`banded-clamshell`)<br>Aliases: Clamshell with Band; Mini Band Clamshell | loop band | Glutes / — | REPS_ONLY · per side | activation | new | Separate ID: band changes loading; an equipment-free setup cannot have alternatives in EquipmentRequirement. Band level needs logging support (7D). |
| 13 | Reverse clamshell | — | New | Reverse Clamshell (`reverse-clamshell`)<br>Aliases: Side-Lying Hip Internal Rotation | bodyweight (mat) | Glutes / — | REPS_ONLY · per side | activation | new | Hip internal rotation; distinct mechanics. |

### Kettlebell tandem pass

| # | Requested | Existing ID | Class | Proposed name (ID) | Equipment | Primary / secondary | Measure · count | Type | Art | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| 14 | Kettlebell tightrope rotation | — | New + Logging | Kettlebell Tandem-Stance Around-the-Body Pass (`kettlebell-tandem-around-the-body-pass`)<br>Aliases: KB Tightrope Rotation; Tightrope Rotation; Tandem Stance Around the World | kettlebell | Trunk / Shoulders; Forearms / grip | LOAD_REPS · per direction | balance/stability | new | Owner definition 8 Dec: tandem stance, arms low, hand-to-hand pass. Not a halo. Direction and lead foot recorded by convention (10 each direction; switch lead foot) until a set-level side tag exists. |

### Kneeling overhead press

| # | Requested | Existing ID | Class | Proposed name (ID) | Equipment | Primary / secondary | Measure · count | Type | Art | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| 15 | Half-kneeling overhead press (single-arm, DB or KB) | — | New | Half-Kneeling Single-Arm Press (`half-kneeling-single-arm-press`)<br>Aliases: Half-Kneeling Kettlebell Press; Half-Kneeling Dumbbell Press; Kneeling Overhead Press | dumbbell OR kettlebell (+mat) | Shoulders / Triceps; Trunk | LOAD_REPS · per arm | strength | new | DB and KB share the ID through equipment alternatives (single implement, comparable load). |
| 16 | Tall-kneeling overhead press (two DB or KB) | — | New | Tall-Kneeling Overhead Press (`tall-kneeling-overhead-press`)<br>Aliases: Tall-Kneeling Dumbbell Press; Tall-Kneeling Kettlebell Press | two dumbbells OR two kettlebells (+mat) | Shoulders / Triceps; Trunk | LOAD_REPS · per dumbbell | strength | new | Owner 5 Dec 'kneeling overhead press 8-10': which kneeling stance was used is unconfirmed (decision D-9). |

### Wall sit

| # | Requested | Existing ID | Class | Proposed name (ID) | Equipment | Primary / secondary | Measure · count | Type | Art | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| 17 | Wall sit (standard) | `wall-sit` | Supported | Wall Sit (`wall-sit`) | wall | Quads / Glutes | DURATION · total | strength | existing | Supported. |
| 18 | Single-leg wall sit | — | New | Single-Leg Wall Sit (`single-leg-wall-sit`)<br>Aliases: One-Leg Wall Sit | wall | Quads; Glutes / Trunk | DURATION · per side | strength | new | Owner 5 Dec '1 min/leg'. Per-side duration convention required. |
| 19 | Weighted wall sit | `weighted-wall-sit` | Supported + Correction | Weighted Wall Sit (`weighted-wall-sit`)<br>Aliases: Plate Wall Sit; Weighted Vest Wall Sit | weight plate OR weighted vest OR dumbbells (+wall) | Quads / Glutes | LOAD_DURATION · total | strength | existing | Equipment is plate-only today; add vest and dumbbell alternatives. |

### Plank

| # | Requested | Existing ID | Class | Proposed name (ID) | Equipment | Primary / secondary | Measure · count | Type | Art | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| 20 | Forearm plank | `plank` | Supported | Plank (`plank`)<br>Aliases: (Forearm Plank already an alias) | bodyweight | Trunk / — | DURATION · total | strength | existing | Supported. |
| 21 | High plank | — | New | High Plank (`high-plank`)<br>Aliases: Straight-Arm Plank; Push-Up Plank Hold | bodyweight | Trunk / Shoulders | DURATION · total | strength | new | Hands under shoulders; different support and shoulder demand from the forearm plank. |
| 22 | Side plank | `side-plank` | Supported | Side Plank (`side-plank`) | bodyweight | Trunk / — | DURATION · per side | strength | existing | Supported; per-side convention should be explicit. |
| 23 | Weighted plank (vest) | `weighted-plank` | Supported + Correction | Weighted Plank (`weighted-plank`)<br>Aliases: Weighted Vest Plank; Plate-Loaded Plank | weight plate OR weighted vest | Trunk / — | LOAD_DURATION · total | strength | existing | Owner's finisher uses a 10 kg vest; equipment is plate-only. Add the vest alternative and guidance. |
| 24 | Single-leg plank | — | New | Single-Leg Plank (`single-leg-plank`)<br>Aliases: Three-Point Plank; Plank with Leg Lift | bodyweight | Trunk / Glutes | DURATION · per side | strength | new |  |

### Anchored band core

| # | Requested | Existing ID | Class | Proposed name (ID) | Equipment | Primary / secondary | Measure · count | Type | Art | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| 25 | Anchored resistance-band flutter kicks | — | New + Logging | Anchored Band Flutter Kick (`anchored-band-flutter-kick`)<br>Aliases: Band Flutter Kicks; Resistance Band Flutter | resistance band + secure anchor | Trunk / Hip flexors; Lats | DURATION · total | strength | new | Owner definition 8 Dec: supine, band anchored behind head, arms extended under tension, alternate raised legs. Band level: 7D. |
| 26 | Anchored resistance-band straight-leg hold | — | New + Logging | Anchored Band Straight-Leg Hold (`anchored-band-straight-leg-hold`)<br>Aliases: Band Hollow Leg Hold; Resistance Band Leg Hold | resistance band + secure anchor | Trunk / Hip flexors; Lats | DURATION · total | strength | new | Isometric partner of the flutter kick; acceptance 60 s flutter then 60 s hold. |

### Thrusters

| # | Requested | Existing ID | Class | Proposed name (ID) | Equipment | Primary / secondary | Measure · count | Type | Art | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| 27 | Plate squat to overhead press | — | New + Logging, Clarify | Plate Squat to Overhead Press (`plate-squat-to-press`)<br>Aliases: Plate Thruster; Plate Squat Press | weight plate | Quads; Shoulders / Glutes; Trunk; Triceps | LOAD_REPS · total | functional | new | Weight reduction logged as a following set at lower load; drop-set marker is a 7D question. Owner's timing for the reduction still to confirm (issue body). |
| 28 | Dumbbell thruster | `thruster` | Supported + Alias | Thruster (dumbbell) (`thruster`)<br>Aliases: Dumbbell Thruster; DB Thruster | dumbbells | Shoulders; Quads; Glutes / Triceps; Trunk | LOAD_REPS · per dumbbell | functional | existing | Existing 'Thruster' is dumbbell-only. Keep the ID; display-name change is decision D-5. |
| 29 | Kettlebell thruster | — | New | Kettlebell Thruster (`kettlebell-thruster`)<br>Aliases: KB Thruster; Double Kettlebell Thruster | kettlebell(s) | Shoulders; Quads; Glutes / Triceps; Trunk | LOAD_REPS · per kettlebell | functional | new | Rack position differs from dumbbells. |
| 30 | Barbell thruster | — | New | Barbell Thruster (`barbell-thruster`)<br>Aliases: Barbell Squat to Press | barbell | Shoulders; Quads; Glutes / Triceps; Trunk | LOAD_REPS · total | functional | new | Separate ID keeps barbell totals apart from per-dumbbell loads. |

### Bulgarian split squat

| # | Requested | Existing ID | Class | Proposed name (ID) | Equipment | Primary / secondary | Measure · count | Type | Art | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| 31 | Bulgarian split squat (bodyweight) | `split-squat` | New | Bodyweight Bulgarian Split Squat (`bodyweight-bulgarian-split-squat`)<br>Aliases: Bodyweight BSS; Bodyweight Rear-Foot Elevated Split Squat | bench | Quads; Glutes / Hamstrings; Trunk | REPS_ONLY · per side | strength | reuse guide_split_squat (check) | Existing split-squat is WEIGHTED; unloaded sets would be stored as 0 kg and produce load PBs at 0 kg. |
| 32 | Bulgarian split squat (dumbbell) | `split-squat` | Supported | Bulgarian Split Squat (`split-squat`)<br>Aliases: (existing) | dumbbells + bench | Quads; Glutes / Hamstrings; Trunk | LOAD_REPS · per side | strength | existing | Owner 5 Dec '8-10'. Reps-per-leg convention must be explicit. |
| 33 | Bulgarian split squat (kettlebell) | `split-squat` | Correction + Alias | Bulgarian Split Squat (`split-squat`)<br>Aliases: Kettlebell Bulgarian Split Squat | kettlebells + bench | Quads; Glutes / Hamstrings; Trunk | LOAD_REPS · per side | strength | existing | Add KB equipment alternative. |
| 34 | Bulgarian split squat (barbell) | `split-squat` | Supported | Bulgarian Split Squat (`split-squat`)<br>Aliases: (existing) | barbell + rack + bench | Quads; Glutes / Hamstrings; Trunk | LOAD_REPS · per side | strength | existing | Existing ID already mixes barbell and dumbbell loads (pre-existing; not split, to preserve history). |

### Incline press

| # | Requested | Existing ID | Class | Proposed name (ID) | Equipment | Primary / secondary | Measure · count | Type | Art | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| 35 | Incline dumbbell press | `incline-dumbbell-press` | Supported | Incline Dumbbell Press (`incline-dumbbell-press`)<br>Aliases: Incline DB Press | dumbbells + adjustable bench | Chest / Shoulders; Triceps | LOAD_REPS · per dumbbell | strength | existing | Owner 5 Dec 10/8/6/4. Load convention (per dumbbell) must be shown. |
| 36 | Incline barbell press | `incline-bench-press` | Supported | Incline Bench Press (`incline-bench-press`) | barbell | Chest / Shoulders; Triceps | LOAD_REPS · total | strength | existing | Supported. |
| 37 | Incline machine press | — | New | Incline Machine Chest Press (`incline-machine-chest-press`)<br>Aliases: Incline Chest Press Machine; Machine Incline Press | incline chest press machine | Chest / Shoulders; Triceps | LOAD_REPS · machine stack | strength | new | Smith incline already exists separately. |

### Endless rope pull

| # | Requested | Existing ID | Class | Proposed name (ID) | Equipment | Primary / secondary | Measure · count | Type | Art | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| 38 | Seated rope climb | — | New + Logging | Seated Rope Pull (`seated-rope-pull`)<br>Aliases: Seated Rope Climb; Rope Pulldown (Endless Rope); Rope Climber Seated | endless rope pull machine (new equipment) | Lats; Upper back / Biceps; Forearms / grip | REPS_ONLY · total pulls | conditioning | new | Owner 5 Dec 'rope pulldowns 20'. Measurement is decision D-3 (total hand-over-hand pulls recommended); never kg; optional resistance setting needs 7D. |
| 39 | Standing rope pull | — | New + Logging | Standing Rope Pull (`standing-rope-pull`)<br>Aliases: Standing Rope Climb | endless rope pull machine (new equipment) | Lats; Upper back / Biceps; Forearms / grip; Trunk | REPS_ONLY · total pulls | conditioning | new |  |
| 40 | Seated / standing incline rope climb | — | New + Clarify | Incline Rope Pull (`incline-rope-pull`)<br>Aliases: Seated Incline Rope Climb; Standing Incline Rope Pull | endless rope pull machine (new equipment) | Lats; Upper back / Biceps; Forearms / grip | REPS_ONLY · total pulls | conditioning | new | One ID for both incline set-ups recommended; mechanics differ mainly by machine/bench angle. Owner to confirm. |
| 41 | Standing horizontal rope pull row | — | New + Logging | Standing Horizontal Rope Pull (`standing-horizontal-rope-pull`)<br>Aliases: Horizontal Rope Row; Rope Pull Row | endless rope pull machine (new equipment) | Upper back; Lats / Biceps; Forearms / grip; Trunk | REPS_ONLY · total pulls | conditioning | new | Select Fitness guide names the standing horizontal row (search summary, 9 Dec 2026). |
| 42 | Vertical decline / upward rope pull (low pulley) | — | New + Clarify | Upward Rope Pull (`upward-rope-pull`)<br>Aliases: Low-Pulley Rope Pull; Decline Rope Pull | endless rope pull machine (new equipment) | Upper back; Shoulders / Biceps; Forearms / grip | REPS_ONLY · total pulls | conditioning | new | Could not verify mechanics from accessible sources (reference page blocked here). Owner to confirm with a photo or description before illustration. |
| 43 | Cross-lateral / side-on rope pull | — | New | Side-On Rope Pull (`side-on-rope-pull`)<br>Aliases: Cross-Lateral Rope Pull; Rotational Rope Pull | endless rope pull machine (new equipment) | Lats; Trunk / Upper back; Forearms / grip | REPS_ONLY · total pulls per side | conditioning | new | Rotational trunk demand makes it distinct. |
| 44 | Single-leg balance rope pull | `standing-rope-pull` | Alias | Standing Rope Pull (`standing-rope-pull`)<br>Aliases: Single-Leg Rope Pull | endless rope pull machine (new equipment) | — | REPS_ONLY · total pulls | conditioning | none | Recommend a technique option and alias, not a new ID (avoids combinatorial variants). Owner may promote it. |
| 45 | BOSU balance rope pull | — | Not recommended | — | — | — | — | — |  | Unstable-surface variant of an already grip-limited pull; adds a niche equipment type and fall risk for little logging value. Record as a note. |

### Crab walk

| # | Requested | Existing ID | Class | Proposed name (ID) | Equipment | Primary / secondary | Measure · count | Type | Art | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| 46 | Banded upright lateral crab walk | `lateral-band-walk` | Alias + Correction | Lateral Band Walk (`lateral-band-walk`)<br>Aliases: Banded Crab Walk; Banded Lateral Squat Walk; Monster Side Step (not Monster Walk) | loop band | Glutes / Quads | REPS_ONLY · steps per direction | activation | existing | Existing aliases already include 'Crab Walk with Band'. Monster walk (forward/diagonal) is not aliased. |
| 47 | Unbanded upright lateral crab walk | — | New | Lateral Squat Walk (`lateral-squat-walk`)<br>Aliases: Crab Walk (upright); Side Squat Walk; Bodyweight Lateral Walk | bodyweight | Glutes / Quads | REPS_ONLY · steps per direction | activation | new | Owner confirmed upright, not floor crab walk. Guide must say so; alias 'Crab Walk' could otherwise mislead. |
| 48 | Band placement above knee / at ankles | `lateral-band-walk` | Correction | Lateral Band Walk (`lateral-band-walk`) | loop band | — | — | — | none (guide text) | Technique variants in the guide, not new IDs. |

### Lunge

| # | Requested | Existing ID | Class | Proposed name (ID) | Equipment | Primary / secondary | Measure · count | Type | Art | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| 49 | Forward lunge (bodyweight) | — | New | Bodyweight Forward Lunge (`bodyweight-forward-lunge`)<br>Aliases: Forward Lunge (Bodyweight); Front Lunge | bodyweight | Quads; Glutes / Hamstrings; Trunk | REPS_ONLY · per side | strength | new |  |
| 50 | Forward lunge (dumbbell) | — | New | Dumbbell Forward Lunge (`dumbbell-forward-lunge`)<br>Aliases: DB Forward Lunge; Kettlebell Forward Lunge | dumbbells OR kettlebells | Quads; Glutes / Hamstrings; Trunk | LOAD_REPS · per side; load per hand | strength | new |  |
| 51 | Forward lunge (kettlebell) | — | Alias | Dumbbell Forward Lunge (`dumbbell-forward-lunge`)<br>Aliases: Kettlebell Forward Lunge | kettlebells | — | LOAD_REPS · per side | strength | none | Equipment alternative on the DB forward lunge. |
| 52 | Forward lunge (barbell) | `barbell-lunge` | Supported + Correction | Barbell Lunge (`barbell-lunge`)<br>Aliases: Barbell Forward Lunge | barbell | Quads; Glutes / Hamstrings; Trunk | LOAD_REPS · per side | strength | existing | 'lunge' and 'forward-lunge' duplicate barbell-lunge exactly (same guide, art, equipment). Keep the IDs; hide them as legacy duplicates (D-4). |
| 53 | Reverse lunge (bodyweight) | `reverse-lunge-bodyweight` | Supported | Bodyweight Reverse Lunge (`reverse-lunge-bodyweight`) | bodyweight | Quads; Glutes / Trunk | REPS_ONLY · per side | strength | existing |  |
| 54 | Reverse lunge (dumbbell) | `reverse-lunge` | Supported + Correction | Reverse Lunge (`reverse-lunge`)<br>Aliases: Dumbbell Reverse Lunge | dumbbells | Quads; Glutes / Hamstrings; Trunk | LOAD_REPS · per side | strength | existing | 'dumbbell-lunge' is the same dumbbell reverse lunge (guide and art). Hide as legacy duplicate (D-4). |
| 55 | Reverse lunge (kettlebell) | `reverse-lunge` | Correction + Alias | Reverse Lunge (`reverse-lunge`)<br>Aliases: Kettlebell Reverse Lunge | kettlebells | — | LOAD_REPS · per side | strength | none | Add KB equipment alternative. |
| 56 | Reverse lunge (barbell) | — | New | Barbell Reverse Lunge (`barbell-reverse-lunge`)<br>Aliases: Back-Loaded Reverse Lunge | barbell + rack | Quads; Glutes / Hamstrings; Trunk | LOAD_REPS · per side | strength | new |  |
| 57 | Walking lunge (bodyweight) | `walking-lunge` | New | Bodyweight Walking Lunge (`bodyweight-walking-lunge`) | bodyweight | Quads; Glutes / Hamstrings; Trunk | REPS_ONLY · per side | strength | reuse guide_walking_lunge | Existing walking-lunge art already shows a bodyweight lunge. |
| 58 | Walking lunge (dumbbell) | — | New | Dumbbell Walking Lunge (`dumbbell-walking-lunge`)<br>Aliases: DB Walking Lunge; Kettlebell Walking Lunge | dumbbells OR kettlebells | Quads; Glutes / Hamstrings; Trunk | LOAD_REPS · per side | strength | new |  |
| 59 | Walking lunge (kettlebell) | — | Alias | Dumbbell Walking Lunge (`dumbbell-walking-lunge`)<br>Aliases: Kettlebell Walking Lunge | kettlebells | — | LOAD_REPS · per side | strength | none |  |
| 60 | Walking lunge (barbell) | `walking-lunge` | Supported + Correction | Walking Lunge (`walking-lunge`)<br>Aliases: Barbell Walking Lunge | barbell | Quads; Glutes / Hamstrings; Trunk | LOAD_REPS · per side | strength | new (barbell) | Equipment says barbell but guide and art show bodyweight; correct guide and art to barbell. |
| 61 | Lateral lunge (bodyweight) | — | New | Bodyweight Lateral Lunge (`bodyweight-lateral-lunge`)<br>Aliases: Side Lunge | bodyweight | Quads; Glutes; Inner thigh / Trunk | REPS_ONLY · per side | strength | new | Also useful as dynamic adductor preparation (7C link). |
| 62 | Lateral lunge (dumbbell) | `lateral-lunge` | Supported | Lateral Lunge (`lateral-lunge`)<br>Aliases: Dumbbell Lateral Lunge | dumbbells | Quads; Glutes / Trunk; Inner thigh | LOAD_REPS · per side | strength | existing |  |
| 63 | Lateral lunge (kettlebell) | `lateral-lunge` | Correction + Alias | Lateral Lunge (`lateral-lunge`)<br>Aliases: Kettlebell Lateral Lunge; Goblet Lateral Lunge | kettlebell | — | LOAD_REPS · per side | strength | none | Add KB alternative. |
| 64 | Curtsy lunge (bodyweight) | — | New | Bodyweight Curtsy Lunge (`bodyweight-curtsy-lunge`) | bodyweight | Glutes; Quads / Inner thigh | REPS_ONLY · per side | strength | new |  |
| 65 | Curtsy lunge (dumbbell) | `curtsy-lunge` | Supported | Curtsy Lunge (`curtsy-lunge`)<br>Aliases: Dumbbell Curtsy Lunge | dumbbells | Quads; Glutes / Trunk; Inner thigh | LOAD_REPS · per side | strength | existing |  |
| 66 | Deficit reverse lunge (bodyweight) | — | New | Bodyweight Deficit Reverse Lunge (`bodyweight-deficit-reverse-lunge`) | stable step | Quads; Glutes / Hamstrings | REPS_ONLY · per side | strength | new |  |
| 67 | Deficit reverse lunge (weighted) | `deficit-reverse-lunge` | Supported | Deficit Reverse Lunge (`deficit-reverse-lunge`) | dumbbells + step | Quads; Glutes / Hamstrings; Trunk | LOAD_REPS · per side | strength | existing |  |
| 68 | Overhead lunge (dumbbell) | — | New | Overhead Dumbbell Lunge (`overhead-dumbbell-lunge`)<br>Aliases: Single-Arm Overhead Lunge; Overhead Kettlebell Lunge | dumbbell(s) OR kettlebell(s) | Quads; Glutes / Shoulders; Trunk | LOAD_REPS · per side; load per hand | strength | new |  |
| 69 | Overhead lunge (kettlebell) | — | Alias | Overhead Dumbbell Lunge (`overhead-dumbbell-lunge`)<br>Aliases: Overhead Kettlebell Lunge | kettlebell | — | LOAD_REPS · per side | strength | none |  |
| 70 | Overhead lunge (plate) | — | New | Overhead Plate Lunge (`overhead-plate-lunge`)<br>Aliases: Plate Overhead Lunge | weight plate | Quads; Glutes / Shoulders; Trunk | LOAD_REPS · per side | strength | new | Two-hand plate load is not comparable with per-hand dumbbells. |
| 71 | Overhead lunge (barbell) | — | New | Overhead Barbell Lunge (`overhead-barbell-lunge`) | barbell | Quads; Glutes / Shoulders; Trunk | LOAD_REPS · per side | strength | new | Technical; suitability TECHNICAL. |
| 72 | Jumping lunge | — | New | Jumping Lunge (`jumping-lunge`)<br>Aliases: Split Jump; Lunge Jump | bodyweight | Quads; Glutes / Calves | REPS_ONLY · total (alternating) | strength | new | Plyometric; count convention: total alternating landings. |
| 73 | Sliding reverse lunge | — | New | Slider Reverse Lunge (`slider-reverse-lunge`)<br>Aliases: Sliding Reverse Lunge | slider + smooth floor | Quads; Glutes / Hamstrings | REPS_ONLY · per side | strength | new |  |
| 74 | Sliding lateral lunge | — | Alias | Slider Lateral Lunge (`slider-lateral-lunge`)<br>Aliases: Sliding Lateral Lunge | slider | — | REPS_ONLY · per side | strength | none | Same ID as the adductor slider row. |
| 75 | Rotational lunge (bodyweight) | — | New | Lunge with Rotation (`lunge-with-rotation`)<br>Aliases: Rotational Lunge; Lunge and Twist | bodyweight | Quads; Glutes / Trunk | REPS_ONLY · per side | dynamic mobility | new | Also useful as warm-up preparation. |
| 76 | Rotational lunge (medicine ball) | — | New | Medicine Ball Rotational Lunge (`medicine-ball-rotational-lunge`)<br>Aliases: Med Ball Lunge with Twist | medicine ball | Quads; Glutes / Trunk; Shoulders | LOAD_REPS · per side | functional | new | Separate ID: equipment-free setups cannot have alternatives. |
| 77 | Stationary lunge / split squat (dumbbell) | — | New + Alias | Split Squat (`stationary-split-squat`)<br>Aliases: Stationary Lunge; Static Lunge; Dumbbell Split Squat | dumbbells OR kettlebells | Quads; Glutes / Hamstrings; Trunk | LOAD_REPS · per side | strength | new | No floor split squat exists: ID 'split-squat' is the Bulgarian (rear-foot elevated) variant, which must keep its ID. |
| 78 | Stationary lunge / split squat (bodyweight) | — | New | Bodyweight Split Squat (`bodyweight-split-squat`)<br>Aliases: Bodyweight Stationary Lunge | bodyweight | Quads; Glutes / Trunk | REPS_ONLY · per side | strength | new |  |
| 79 | Multidirectional / clock lunge | — | New | Clock Lunge (`clock-lunge`)<br>Aliases: Multidirectional Lunge; Around-the-Clock Lunge | bodyweight | Quads; Glutes; Inner thigh / Trunk | REPS_ONLY · per side (one full clock) | balance/stability | new | Count convention: one rep = forward, side and reverse step on one leg. |
| 80 | Goblet loading | — | Alias | (on reverse/forward/lateral entries)<br>Aliases: Goblet Reverse Lunge; Goblet Lateral Lunge | kettlebell or dumbbell | — | — | — | none | Alias plus guide note; separate IDs would be combinatorial. |
| 81 | Front-rack loading | — | Not recommended | — | — | — | — | — |  | Record via barbell or double-KB entries with a note; a front-rack ID per lunge direction is combinatorial duplication. |
| 82 | Suitcase loading | — | Alias | (on dumbbell entries)<br>Aliases: Suitcase Lunge; Single-Dumbbell Lunge | one dumbbell | — | — | — | none | Alias and guide note; load recorded as the single implement. |

### Pistol squat

| # | Requested | Existing ID | Class | Proposed name (ID) | Equipment | Primary / secondary | Measure · count | Type | Art | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| 83 | Bodyweight pistol squat | `pistol-squat` | Supported + Correction | Pistol Squat (`pistol-squat`)<br>Aliases: Single-Leg Squat; Pistol | bodyweight | Quads; Glutes / Trunk | REPS_ONLY · per side | strength | fix | Guide and art describe holding a support (an assisted pistol). Correct to an unsupported pistol with support as the regression. |
| 84 | Assisted pistol squat | `supported-single-leg-squat` | Alias | Supported Single-Leg Squat (`supported-single-leg-squat`)<br>Aliases: Assisted Pistol Squat (Supported Pistol Squat exists) | squat rack upright | Quads; Glutes / Trunk | REPS_ONLY · per side | strength | existing | Keyword search missed this: the alias 'Supported Pistol Squat' already exists. |
| 85 | TRX / suspension-assisted pistol squat | `supported-single-leg-squat` | Correction + Alias | Supported Single-Leg Squat (`supported-single-leg-squat`)<br>Aliases: TRX Pistol Squat; Suspension-Assisted Pistol Squat | squat rack upright OR suspension trainer (new equipment) | — | REPS_ONLY · per side | strength | none (guide text) | Same assistance mechanics via straps; add equipment alternative. |
| 86 | Pistol squat to box | — | New | Box Pistol Squat (`box-pistol-squat`)<br>Aliases: Pistol Squat to Box; Single-Leg Box Squat | plyometric box or bench | Quads; Glutes / Trunk | REPS_ONLY · per side | strength | new |  |
| 87 | Elevated pistol squat | — | New + Clarify | Elevated Pistol Squat (`elevated-pistol-squat`)<br>Aliases: Box-Standing Pistol Squat | stable box or step | Quads; Glutes / Trunk | REPS_ONLY · per side | strength | new | Standing on a box edge so the free leg can drop below foot level. Decision D-6: merge with deficit? |
| 88 | Deficit pistol squat | — | Clarify + Alias | Elevated Pistol Squat (`elevated-pistol-squat`)<br>Aliases: Deficit Pistol Squat | stable box or plate | — | REPS_ONLY · per side | strength | none | Same stance as elevated; differs only in intended depth beyond floor level. Recommend an alias to avoid duplicate mechanics (D-6). |
| 89 | Counterbalance pistol squat | — | New + Logging | Counterbalance Pistol Squat (`counterbalance-pistol-squat`)<br>Aliases: Counterweight Pistol Squat | light plate or kettlebell | Quads; Glutes / Trunk | REPS_ONLY · per side | strength | new | A heavier counterweight makes it easier, so a load PB would mislead. Recommend reps only with counterweight in notes (D-7). |
| 90 | Eccentric pistol squat | — | New | Eccentric Pistol Squat (`eccentric-pistol-squat`)<br>Aliases: Negative Pistol Squat | bodyweight | Quads; Glutes / Trunk | REPS_ONLY · per side | strength | new | Lower on one leg, stand on two. |
| 91 | Dumbbell pistol squat | — | New | Weighted Pistol Squat (`weighted-pistol-squat`)<br>Aliases: Dumbbell Pistol Squat; Goblet Pistol Squat | dumbbell OR kettlebell | Quads; Glutes / Trunk | LOAD_REPS · per side | strength | new | Mode WEIGHTED_BODYWEIGHT (added load). |
| 92 | Kettlebell pistol squat | — | Alias | Weighted Pistol Squat (`weighted-pistol-squat`)<br>Aliases: Kettlebell Pistol Squat | kettlebell | — | LOAD_REPS · per side | strength | none |  |
| 93 | Shrimp squat | — | New | Shrimp Squat (`shrimp-squat`) | bodyweight | Quads; Glutes / Trunk | REPS_ONLY · per side | strength | new | Rear foot held behind; rear knee lowers to the floor. |
| 94 | Skater squat | — | New | Skater Squat (`skater-squat`) | bodyweight | Quads; Glutes / Hamstrings; Trunk | REPS_ONLY · per side | strength | new | Rear leg free, arms forward, more hip hinge than a shrimp squat. |

### Mobility - hips/glutes

| # | Requested | Existing ID | Class | Proposed name (ID) | Equipment | Primary / secondary | Measure · count | Type | Art | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| 95 | 90/90 hip switches | — | New | 90/90 Hip Switch (`ninety-ninety-hip-switch`)<br>Aliases: 90-90 Hip Switch; Hip Switches | bodyweight (mat) | Glutes; Hip flexors / Inner thigh | REPS_ONLY · total | dynamic mobility | new |  |
| 96 | Hip circles | — | Clarify + Alias | Standing Hip CARs (`standing-hip-cars`)<br>Aliases: Hip Circles; Standing Hip Circle | bodyweight | Glutes; Hip flexors / Trunk | REPS_ONLY · per side, each direction | dynamic mobility | none | 'Hip circles' can mean pelvic circles or knee circles. Recommend an alias of Standing Hip CARs unless the owner means pelvic circles. |
| 97 | Hip flexor stretch | routine:hip | New | Half-Kneeling Hip Flexor Stretch (`half-kneeling-hip-flexor-stretch`)<br>Aliases: Hip Flexor Stretch; Kneeling Hip Flexor Stretch | bodyweight (mat) | Hip flexors / Quads | DURATION · per side | static stretch | reuse guide_hip_flexor | Exists only as a running-routine movement, not a catalogue exercise. |
| 98 | Pigeon stretch | — | New | Pigeon Stretch (`pigeon-stretch`)<br>Aliases: Pigeon Pose | bodyweight (mat) | Glutes / Hip flexors | DURATION · per side | static stretch | new | Offer a figure-four regression for knee comfort. |
| 99 | Butterfly stretch | — | New | Butterfly Stretch (`butterfly-stretch`)<br>Aliases: Seated Butterfly; Bound Angle Stretch | bodyweight | Inner thigh / — | DURATION · total | static stretch | new |  |
| 100 | Figure-four / lying glute stretch | — | New | Supine Figure-Four Stretch (`supine-figure-four-stretch`)<br>Aliases: Lying Glute Stretch; Figure-Four Stretch; Supine Piriformis Stretch | bodyweight (mat) | Glutes / — | DURATION · per side | static stretch | new |  |
| 101 | Seated glute stretch (routine movement) | routine:glute | New | Seated Figure-Four Stretch (`seated-figure-four-stretch`)<br>Aliases: Seated Glute Stretch; Chair Figure-Four | stable chair | Glutes / — | DURATION · per side | static stretch | reuse guide_seated_glute | Promotes an existing routine movement so routines and catalogue share an identity (#65 prep). |
| 102 | Standing hip CARs | — | New | Standing Hip CARs (`standing-hip-cars`)<br>Aliases: Hip Controlled Articular Rotations; Hip CARs | bodyweight (+support) | Glutes; Hip flexors / Trunk | REPS_ONLY · per side, each direction | dynamic mobility | new | From the 25-item list; slow, controlled full-range rotations. |
| 103 | Lying windshield wipers | — | New | Lying Windshield Wipers (`lying-windshield-wipers`)<br>Aliases: Supine Hip Windshield Wipers | bodyweight (mat) | Glutes; Hip flexors / Trunk | REPS_ONLY · per side | dynamic mobility | new | Knees-bent hip rotation (not the hanging core exercise). |

### Mobility - hamstrings/quads

| # | Requested | Existing ID | Class | Proposed name (ID) | Equipment | Primary / secondary | Measure · count | Type | Art | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| 104 | Bodyweight good morning | `good-morning` | New | Bodyweight Good Morning (`bodyweight-good-morning`)<br>Aliases: Unloaded Good Morning; Hinge Drill; Hip Hinge Drill | bodyweight | Hamstrings; Glutes / Trunk | REPS_ONLY · total | dynamic mobility | new | Owner-named. Distinct from the loaded barbell good-morning (strength); not an alias of it. |
| 105 | Standing hamstring stretch | — | New | Standing Hamstring Stretch (`standing-hamstring-stretch`)<br>Aliases: Elevated Heel Hamstring Stretch | low step (optional) | Hamstrings / — | DURATION · per side | static stretch | new |  |
| 106 | Seated hamstring stretch | — | New | Seated Hamstring Stretch (`seated-hamstring-stretch`)<br>Aliases: Seated Forward Fold (one leg) | bodyweight (mat) | Hamstrings / — | DURATION · per side | static stretch | new |  |
| 107 | Hamstring sweeps | — | New | Hamstring Sweep (`hamstring-sweep`)<br>Aliases: Hamstring Scoops; Walking Hamstring Sweep | bodyweight | Hamstrings / Calves | REPS_ONLY · per side | dynamic mobility | new |  |
| 108 | Standing quad stretch | routine:quad | New | Standing Quad Stretch (`standing-quad-stretch`)<br>Aliases: Supported Quad Stretch; Standing Quadriceps Stretch | wall or rail | Quads / Hip flexors | DURATION · per side | static stretch | reuse guide_quad_stretch | Promotes the routine movement. |
| 109 | Couch stretch | — | New | Couch Stretch (`couch-stretch`)<br>Aliases: Rear-Foot Elevated Hip Flexor Stretch | wall or bench + mat | Quads; Hip flexors / — | DURATION · per side | static stretch | new | Use a pad; offer the half-kneeling stretch as regression. |

### Mobility - adductors

| # | Requested | Existing ID | Class | Proposed name (ID) | Equipment | Primary / secondary | Measure · count | Type | Art | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| 110 | Adductor rockbacks | — | New | Adductor Rockback (`adductor-rockback`)<br>Aliases: Quadruped Adductor Rock; Adductor Rock-Back | bodyweight (mat) | Inner thigh / Glutes | REPS_ONLY · per side | dynamic mobility | new |  |
| 111 | Frog stretch | — | New | Frog Stretch (`frog-stretch`)<br>Aliases: Frog Pose | bodyweight (mat) | Inner thigh / — | DURATION · total | static stretch | new | Gentle range; knees padded. |
| 112 | Cossack squat (bodyweight mobility) | `cossack-squat` | New + Correction | Bodyweight Cossack Squat (`bodyweight-cossack-squat`)<br>Aliases: Cossack Squat (Bodyweight); Side-to-Side Squat | bodyweight | Inner thigh; Quads; Glutes / Trunk | REPS_ONLY · per side | dynamic mobility | reuse guide_cossack_squat (check) | Existing cossack-squat says barbell+rack and WEIGHTED, but its guide says 'without added load'. Correct its metadata to goblet DB/KB, and add the bodyweight entry. |

### Mobility - spine/thoracic

| # | Requested | Existing ID | Class | Proposed name (ID) | Equipment | Primary / secondary | Measure · count | Type | Art | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| 113 | Cat-cow | — | New | Cat-Cow (`cat-cow`)<br>Aliases: Cat Cow; Cat-Camel; Quadruped Spinal Flexion-Extension | bodyweight (mat) | Trunk / — | REPS_ONLY · total | dynamic mobility | new | Owner-named. |
| 114 | Thoracic rotations | — | New | Quadruped Thoracic Rotation (`quadruped-thoracic-rotation`)<br>Aliases: Thoracic Rotation; T-Spine Rotation; Thread the Needle (open) | bodyweight (mat) | Upper back / Trunk; Shoulders | REPS_ONLY · per side | dynamic mobility | new |  |
| 115 | Open book rotations | — | New | Open Book Rotation (`open-book-rotation`)<br>Aliases: Side-Lying Open Book | bodyweight (mat) | Upper back / Chest; Trunk | REPS_ONLY · per side | dynamic mobility | new |  |
| 116 | Child's pose | — | New | Child's Pose (`childs-pose`)<br>Aliases: Child Pose; Balasana | bodyweight (mat) | Lats; Trunk / Glutes | DURATION · total | static stretch | new |  |
| 117 | Supine spinal twist | — | New | Supine Spinal Twist (`supine-spinal-twist`)<br>Aliases: Lying Spinal Twist; Supine Twist | bodyweight (mat) | Trunk / Glutes; Chest | DURATION · per side | static stretch | new |  |
| 118 | Kneeling thoracic extension | — | New | Kneeling Thoracic Extension (`kneeling-thoracic-extension`)<br>Aliases: Bench T-Spine Extension; Kneeling Bench Lat Stretch | bench + mat | Upper back / Lats; Shoulders | DURATION · total | static stretch | new | Elbows on a bench, hips back; check mechanics against owner intent (could be dynamic reps). |
| 119 | Deep squat rotations | — | New | Deep Squat Rotation (`deep-squat-rotation`)<br>Aliases: Squat with T-Spine Rotation; Deep Squat Reach | bodyweight | Upper back; Inner thigh / Trunk; Quads | REPS_ONLY · per side | dynamic mobility | new |  |
| 120 | Deep squat hold | `static-squat-hold` | Alias + Correction | Static Squat Hold (`static-squat-hold`)<br>Aliases: Deep Squat Hold; Resting Squat | bodyweight | Quads; Glutes / Inner thigh | DURATION · total | dynamic mobility | existing | Existing hold allows a 'controllable depth'. Alias plus a mobility role and guide note for a deep, supported hold (D-8 if the owner wants a separate entry). |
| 121 | World's greatest stretch | — | New | World's Greatest Stretch (`worlds-greatest-stretch`)<br>Aliases: Lunge with Rotation and Reach; WGS | bodyweight | Hip flexors; Upper back / Hamstrings; Glutes | REPS_ONLY · per side | dynamic mobility | new |  |
| 122 | Inchworms | — | New | Inchworm (`inchworm`)<br>Aliases: Inchworms; Walkout | bodyweight | Hamstrings; Shoulders / Trunk | REPS_ONLY · total | dynamic mobility | new |  |
| 123 | Downward-facing dog | — | New | Downward-Facing Dog (`downward-facing-dog`)<br>Aliases: Down Dog; Downward Dog | bodyweight (mat) | Hamstrings; Calves / Shoulders; Lats | DURATION · total | static stretch | new |  |

### Mobility - ankles/calves/feet

| # | Requested | Existing ID | Class | Proposed name (ID) | Equipment | Primary / secondary | Measure · count | Type | Art | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| 124 | Ankle circles | routine:circles | New | Ankle Circles (`ankle-circles`)<br>Aliases: Ankle Rotations | bodyweight (+rail) | Lower leg / — | REPS_ONLY · per side, each direction | dynamic mobility | reuse guide_ankle_circles | Promotes the routine movement. |
| 125 | Knee-to-wall mobility | routine:ankle | New | Knee-to-Wall Ankle Mobility (`knee-to-wall-ankle-mobility`)<br>Aliases: Knee to Wall; Ankle Dorsiflexion Rock | wall (or half-kneeling) | Lower leg; Calves / — | REPS_ONLY · per side | dynamic mobility | reuse guide_ankle_rocks | Consolidates with ankle rocks (owner example). |
| 126 | Ankle rocks | routine:ankle | Alias | Knee-to-Wall Ankle Mobility (`knee-to-wall-ankle-mobility`)<br>Aliases: Ankle Rocks; Half-Kneeling Ankle Rock | — | — | REPS_ONLY · per side | dynamic mobility | none | Equivalent movement; alias (owner suggested consolidation). |
| 127 | Straight-knee calf stretch | routine:calf-stretch | New | Straight-Knee Calf Stretch (`straight-knee-calf-stretch`)<br>Aliases: Wall Calf Stretch; Gastrocnemius Stretch | wall | Calves / — | DURATION · per side | static stretch | reuse guide_calf_stretch |  |
| 128 | Bent-knee calf stretch | — | New | Bent-Knee Calf Stretch (`bent-knee-calf-stretch`)<br>Aliases: Soleus Stretch | wall | Calves; Lower leg / — | DURATION · per side | static stretch | new |  |
| 129 | Toe yoga | — | New | Toe Yoga (`toe-yoga`)<br>Aliases: Toe Lifts (big toe / lesser toes) | bodyweight | Lower leg / — | REPS_ONLY · per side | activation | new | Body area: feet. Proposal maps feet to 'Lower leg' to avoid a new BodyArea (D-10). |
| 130 | Short foot exercise | — | New | Short Foot Exercise (`short-foot-exercise`)<br>Aliases: Short Foot; Foot Doming | bodyweight | Lower leg / — | DURATION · per side | activation | new | Hold-based; reps of short holds also common. Duration recommended. |
| 131 | Toe raises | `tibialis-raise` | Clarify + Alias | Tibialis Raise (`tibialis-raise`)<br>Aliases: Toe Raises; Wall Toe Raise | wall | Lower leg / — | LOAD_REPS · total | activation | existing | Ambiguous: 'toe raises' can mean tibialis raises (toes up) or calf raises (heels up). Existing tibialis-raise is bodyweight in its guide but WEIGHTED LOAD_REPS in metadata (correction needed either way). |
| 132 | Plantar fascia stretch | — | New | Plantar Fascia Stretch (`plantar-fascia-stretch`)<br>Aliases: Toe Extension Stretch; Foot Arch Stretch | bodyweight | Lower leg / — | DURATION · per side | static stretch | new | Gentle; not treatment advice. |
| 133 | Ankle inversion / eversion | — | New | Ankle Inversion and Eversion (`ankle-inversion-eversion`)<br>Aliases: Ankle Tilts; Ankle In and Out | bodyweight (seated) | Lower leg / — | REPS_ONLY · per side, each direction | activation | new | Banded progression would be a separate entry later if wanted. |

### Mobility - shoulders/chest/back

| # | Requested | Existing ID | Class | Proposed name (ID) | Equipment | Primary / secondary | Measure · count | Type | Art | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| 134 | Arm circles | — | New | Arm Circles (`arm-circles`)<br>Aliases: Shoulder Circles | bodyweight | Shoulders / Upper back | REPS_ONLY · each direction | dynamic mobility | new |  |
| 135 | Wall slides | — | New | Wall Slide (`wall-slide`)<br>Aliases: Wall Angels; Scapular Wall Slide | wall | Shoulders; Upper back / — | REPS_ONLY · total | activation | new | Wall angels treated as an alias; confirm (they differ slightly in arm path). |
| 136 | Band pull-aparts | `band-pull-apart` | Supported + Correction | Band Pull-Apart (`band-pull-apart`) | resistance band | Upper back; Shoulders / — | REPS_ONLY · total | activation | existing | Add the activation role so future warm-ups (#65) can find it. |
| 137 | Shoulder pass-throughs | — | New | Shoulder Pass-Through (`shoulder-pass-through`)<br>Aliases: Band Dislocates; Dowel Pass-Through | resistance band (or dowel) | Shoulders / Chest; Upper back | REPS_ONLY · total | dynamic mobility | new | Wide grip; never forced. |
| 138 | Doorway chest stretch | — | New | Doorway Chest Stretch (`doorway-chest-stretch`)<br>Aliases: Doorway Pec Stretch | doorway or upright | Chest / Shoulders | DURATION · per side | static stretch | new |  |
| 139 | Overhead lat stretch | — | New | Overhead Lat Stretch (`overhead-lat-stretch`)<br>Aliases: Standing Lat Stretch; Side Bend Lat Stretch | bodyweight (or rack upright) | Lats / Trunk | DURATION · per side | static stretch | new |  |
| 140 | Scapular push-ups | `scapular-push-up` | Supported + Correction | Scapular Push-Up (`scapular-push-up`) | bodyweight | Shoulders / Upper back; Trunk | REPS_ONLY · total | activation | existing | Add activation role. |
| 141 | Scapular pull-ups | `scapular-pull-up` | Supported + Correction | Scapular Pull-Up (`scapular-pull-up`) | pull-up bar | Upper back / Shoulders; Forearms / grip | REPS_ONLY · total | activation | existing | Add activation role. |
| 142 | Shoulder CARs | — | New | Shoulder CARs (`shoulder-cars`)<br>Aliases: Shoulder Controlled Articular Rotations | bodyweight | Shoulders / Upper back | REPS_ONLY · per side, each direction | dynamic mobility | new |  |
| 143 | Cross-body shoulder stretch | — | New | Cross-Body Shoulder Stretch (`cross-body-shoulder-stretch`)<br>Aliases: Posterior Shoulder Stretch | bodyweight | Shoulders / Upper back | DURATION · per side | static stretch | new |  |
| 144 | Sleeper stretch | — | New | Sleeper Stretch (`sleeper-stretch`)<br>Aliases: Side-Lying Internal Rotation Stretch | bodyweight (mat) | Shoulders / — | DURATION · per side | static stretch | new | Gentle pressure only; stop with pinching or pain. |

### Mobility - wrists

| # | Requested | Existing ID | Class | Proposed name (ID) | Equipment | Primary / secondary | Measure · count | Type | Art | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| 145 | Wrist circles | — | New | Wrist Circles (`wrist-circles`)<br>Aliases: Wrist Rotations | bodyweight | Forearms / grip / — | REPS_ONLY · each direction | dynamic mobility | new | Bouldering preparation (#65). |
| 146 | Wrist flexor stretch | — | New | Wrist Flexor Stretch (`wrist-flexor-stretch`)<br>Aliases: Forearm Flexor Stretch | bodyweight | Forearms / grip / — | DURATION · per side | static stretch | new |  |
| 147 | Wrist extensor stretch | — | New | Wrist Extensor Stretch (`wrist-extensor-stretch`)<br>Aliases: Forearm Extensor Stretch | bodyweight | Forearms / grip / — | DURATION · per side | static stretch | new |  |

### Mobility - neck

| # | Requested | Existing ID | Class | Proposed name (ID) | Equipment | Primary / secondary | Measure · count | Type | Art | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| 148 | Controlled neck rotations | — | New | Neck Rotation (`neck-rotation`)<br>Aliases: Controlled Neck Rotations; Neck Turns | bodyweight | Neck (new area, D-10) / — | REPS_ONLY · each direction | dynamic mobility | new | Slow, pain-free range; no rolling the head backwards. |
| 149 | Neck lateral flexion | — | New | Neck Side Bend (`neck-side-bend`)<br>Aliases: Neck Lateral Flexion | bodyweight | Neck (new area) / — | REPS_ONLY · each direction | dynamic mobility | new |  |
| 150 | Chin tucks | — | New | Chin Tuck (`chin-tuck`)<br>Aliases: Chin Tucks; Cervical Retraction | bodyweight | Neck (new area) / — | REPS_ONLY · total | activation | new |  |
| 151 | Upper trapezius stretch | — | New | Upper Trapezius Stretch (`upper-trapezius-stretch`)<br>Aliases: Upper Trap Stretch | bodyweight | Neck (new area) / Shoulders | DURATION · per side | static stretch | new | Static, hand-assisted; distinct from the active side bend. |
| 152 | Levator scapulae stretch | — | New | Levator Scapulae Stretch (`levator-scapulae-stretch`)<br>Aliases: Levator Stretch | bodyweight | Neck (new area) / Upper back | DURATION · per side | static stretch | new |  |

### Mobility - dynamic running preparation

| # | Requested | Existing ID | Class | Proposed name (ID) | Equipment | Primary / secondary | Measure · count | Type | Art | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| 153 | Forward / backward leg swings | routine:swing | New | Forward Leg Swing (`forward-leg-swing`)<br>Aliases: Leg Swings; Front-to-Back Leg Swings | rail or wall | Hip flexors; Hamstrings / Glutes | REPS_ONLY · per side | dynamic mobility | reuse guide_leg_swings | Promotes the routine movement. |
| 154 | Lateral leg swings | — | New | Lateral Leg Swing (`lateral-leg-swing`)<br>Aliases: Side-to-Side Leg Swings | rail or wall | Inner thigh; Glutes / — | REPS_ONLY · per side | dynamic mobility | new |  |
| 155 | Walking knee hugs | — | New | Walking Knee Hug (`walking-knee-hug`)<br>Aliases: Knee Hugs; Knee-to-Chest Walk | bodyweight | Glutes; Hamstrings / Calves | REPS_ONLY · per side | dynamic mobility | new |  |
| 156 | Walking quadriceps stretch | — | New | Walking Quad Stretch (`walking-quad-stretch`)<br>Aliases: Walking Quad Pull | bodyweight | Quads; Hip flexors / Calves | REPS_ONLY · per side | dynamic mobility | new |  |

