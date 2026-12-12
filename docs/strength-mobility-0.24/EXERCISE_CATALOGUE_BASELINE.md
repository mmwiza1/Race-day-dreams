# Exercise catalogue baseline (0.24 Part 7A)

Audited on 9 December 2026 against `main` at `524a3357` (0.23.0-test1 / 36).

## How the numbers were produced

The counts come from running the catalogue code, not from keyword searches.

- A temporary JVM test (not committed) called `ExerciseCatalog.definitions()`,
  `ExerciseMetadataCatalog.find`, `TechniqueGuide.forExercise` and
  `TechniqueIllustrations.forExercise` for every entry, then wrote one JSON row per exercise.
- [`exercise-catalogue-baseline.csv`](exercise-catalogue-baseline.csv) is that export: one row
  per exercise with ID, name, category, equipment set-ups, region, mode, measurement, roles, body
  areas, suitability, aliases, guide and illustration.
- To reproduce it, run the same four calls from any `sharedDomain` JVM test. The export takes
  about a minute offline.

## Sources of truth

| Data | Source | Platforms |
|---|---|---|
| Exercise identity, name, category, equipment label, aliases, mode, measurement | `sharedDomain/.../strength/ExerciseCatalog.kt` (220 inline `add(...)` calls) plus `FocusedCatalogueAdditions.kt` (26 entries that bundle definition, metadata, guide and art) | Android and iOS (shared Kotlin) |
| Roles, body areas, suitability, equipment requirement | `ExerciseMetadataCatalog.kt` (and `FocusedCatalogueAdditions`) | Both |
| Technique copy | `TechniqueGuide.kt` → `FocusedCatalogueAdditions`, `ExpandedExerciseGuides`, `CatalogueTechniqueGuides`, `UpperBodyTechniqueGuides`, `LowerBodyTechniqueGuides`, `AdditionalTechniqueGuides` | Both |
| Illustration mapping and accessible description | `TechniqueIllustrations.kt`, `CatalogueTechniqueIllustrations.kt`, `ExpandedExerciseGuides`, `FocusedCatalogueAdditions` | Both |
| Illustration files | `app/src/main/res/drawable-nodpi/guide_*.webp` (247 files) | Android loads them as drawables. The iOS Xcode project bundles the **same folder** as a folder reference ("Guidance artwork"), and `AppleBundledIllustration` loads it. |
| Provenance | `docs/exercise-artwork/asset-provenance.json`, verified by `scripts/verify-guidance-assets.py` | Both |
| Running warm-up and mobility movements | `sharedDomain/.../support/RunningRoutines.kt` (14 movements, 14 routines) | Both |
| User custom exercises | SQLite `strength_exercises` table (JSON payload), `CustomStrengthExercise` | Both (per device) |

**Duplication between platforms:** none. Both platforms compile the same `sharedDomain` catalogue
and read the same image folder, and the exercise library screen is shared
(`SharedExerciseBrowseScreen`). The only duplicated catalogue logic is the
**per-hand load rule**. It is hard-coded to `farmers-carry` and `suitcase-carry` in
`StrengthSetTable.kt:72` (shared), and again in Android's `HistoricalStrengthWorkoutForm.kt:382`
(finding F24-07).

Within the domain, metadata is spread across three files, keyed by ID, and joined at runtime. The
`FocusedCatalogueAdditions` pattern (one entry holds everything) is the cleaner model for new work.

## Headline counts

| Measure | Count |
|---|---|
| Unique exercise IDs | **246** |
| Displayed catalogue entries | **246** (no hidden or legacy IDs exist today) |
| Unique display names | 246 |
| Entries with search aliases | 92 |
| Aliases in total | 172 (one duplicate: "Air Squat" appears twice on `bodyweight-squat`) |
| Base movement families (heuristic) | ~157 |
| Variations within a family | ~89 (see the note below) |
| Entries with metadata | 246/246 |
| Entries with a technique guide | 246/246 |
| Entries with an illustration | 246/246, using 236 distinct images |
| Entries that estimate 1RM | 14 |

**Variations are not a modelled concept.** Every variation has its own ID. The "family" figure
groups names after removing equipment and position words (for example "barbell", "seated",
"incline", "single-leg"). It is an estimate to show catalogue shape, not a stored property.

## Distributions

### By measurement profile

| Profile | Count | Meaning |
|---|---|---|
| `LOAD_REPS` | 157 | kg × reps |
| `REPS_ONLY` | 65 | reps, no load allowed |
| `DURATION` | 11 | seconds |
| `LOAD_DURATION` | 4 | kg × seconds (weighted plank, weighted side plank, weighted wall sit, Pallof hold) |
| `LOAD_DISTANCE` | 8 | kg × metres (carries, sled) |
| `DISTANCE` | 1 | metres (bear crawl) |

### By mode

`WEIGHTED` 164, `BODYWEIGHT` 77, `WEIGHTED_BODYWEIGHT` 5. `BODYWEIGHT` really means "no external
kg is recorded". It also covers the six resistance-band exercises and the two conditioning
machines (finding F24-06).

### By region

Lower 96, Upper 84, Full 66.

### By category label (as shown in the library)

Core 31, Chest 26, Squat/quad 24, Hinge/posterior chain 20, Unilateral 20, Back 20,
Shoulders 19, Functional 17, Power 12, Calves/lower leg 10, Biceps 9, Hamstrings 8, Triceps 7,
Hips/glutes 6, Hips/inner thigh 5, Conditioning 4, Loaded carries 2, and seven single-entry labels
from the band additions (Upper-body pull, Arms, Shoulder-blade control, Hip stability, Hip
extension, Trunk). The single-entry labels split categories that already exist, for example
"Trunk" versus "Core" (finding F24-05).

### By primary role (movement pattern)

Isolation 33, Core 30, Power 24, Squat 23, Horizontal push 22, Unilateral 20, Hinge 14,
Horizontal pull 12, Calf 10, Hip extension 9, Vertical push 9, Hamstring 8, Vertical pull 8,
Conditioning 7, Carry 6, Shoulder-blade control 5, External rotation 2, Hip stability 2, Grip 1,
Internal rotation 1.

### By primary body area (an exercise can have several)

Glutes 94, Quads 73, Trunk 39, Upper back 35, Shoulders 35, Chest 27, Hamstrings 22, Lats 20,
Triceps 11, Biceps 10, Calves 9, Inner thigh 6, Hip flexors 5, Forearms/grip 3, Lower leg 1.
**There is no area for the neck, feet or wrists specifically.**

### By equipment

| Equipment group | Exercises needing it (any set-up) |
|---|---|
| Barbell | 54 (plus squat rack 25) |
| Dumbbells | 40 |
| Cable station | 21 |
| Bench / adjustable bench | 29 |
| Kettlebells | 8 |
| Machines (all specific machines) | ~34 |
| Resistance band | 6 (2 also need a secure anchor) |
| Equipment-free | 37 |
| Four entries have more than one equivalent set-up (for example barbell or dumbbells) | |

`EquipmentRequirement` forbids combining an equipment-free set-up with alternatives. So
"bodyweight or kettlebell" must be two entries, which shapes several 0.24 proposals.

### By suitability

Beginner-friendly 128, Intermediate 86, Technical 32.

## Coverage by training type

| Type | Current coverage | Notes |
|---|---|---|
| Strength (loaded) | Broad: 164 weighted entries across all major patterns | |
| Bodyweight strength | 77 entries | Push-up family (7), squat family, lunges, core, pistol and supported single-leg squat |
| Functional fitness | 17 "Functional", 12 "Power", 4 "Conditioning" entries; carries and sled | Thruster is dumbbell-only; no kettlebell or barbell thruster |
| Mobility and flexibility | **None in the exercise catalogue** | Stretches exist only as 14 running-routine movements, which are not exercise IDs and cannot be logged as sets |
| Activation | Implicit only: band pull-apart, lateral band walk, scapular push-up and pull-up, prone Y raise, glute bridges | No "activation" role exists |
| Balance and stability | Hip airplane, Copenhagen planks, single-leg work | No "balance" role exists |
| Bouldering | Not an exercise catalogue. Bouldering logs graded problems (`ClimbingProblem`, `ClimbingSession`) | Wrist, finger and shoulder preparation would come from the mobility catalogue |

## Warm-up and activation movements that already exist

- **Running routines** (`RunningRoutines.MOVEMENTS`): easy walk or jog, ankle rocks, ankle
  circles, calf raises, supported leg swings, walking lunges, controlled marching, controlled
  strides, glute bridges, hip-flexor stretch, seated glute stretch, calf stretch, supported quad
  stretch and easy walk. Each has an illustration (`TechniqueIllustrations.forRoutine`). Two reuse
  exercise art (walking lunge, glute bridge).
- **Gym warm-up guidance** (`SharedGymWarmupGuidance`, `GymWarmup`): optional ramp-up practice
  sets for the main lift. These are never recorded as working sets, PBs or progression evidence,
  and can be skipped.

## Illustration and guidance coverage

- 246/246 entries have a full guide (pattern, set-up, movement, cues, mistakes, muscles,
  alternatives) and an illustration with a written description of at least one sentence.
- 247 WebP files total 12,000,072 bytes: mean 48.6 KB, median 49.7 KB, range 8–94 KB. 223 are
  1200×800; the rest are smaller panels.
- **Seven images are shared by several IDs:**
  - `guide_back_squat`: back squat, high-bar squat, pause squat;
  - `guide_barbell_lunge`: forward lunge, barbell lunge, lunge;
  - `guide_reverse_lunge`: reverse lunge, dumbbell lunge;
  - `guide_step_up`: step-up, box step-up;
  - `guide_machine_calf_raise`: calf raise, standing calf raise;
  - `guide_barbell_row`: row, barbell row;
  - `guide_bodyweight_squat`: bodyweight squat, squat pulse, static squat hold.
- `scripts/ExerciseGuidanceAudit.java` and `verify-guidance-assets.py` fail the build if an
  exercise lacks a guide or art, or if any file's hash differs from its provenance record.

## Search and discoverability

- `ExerciseSearch` ranks: exact name, name prefix, word prefix, substring, alias substring, then
  category substring.
- **Equipment and body-area words do not match** unless they appear in the name, an alias or the
  category. Typing "kettlebell" finds only entries with "Kettlebell" in the name. Equipment, body
  area and role are instead filter chips in `SharedExerciseBrowseScreen`, which both platforms use.
- 154 of 246 entries have no aliases. Common gym synonyms are missing, for example "Reverse Fly"
  for `rear-delt-fly` and "Barbell Forward Lunge" (finding F24-04).

## Duplicate or substantially equivalent entries

| IDs | Evidence | Recommendation |
|---|---|---|
| `lunge`, `forward-lunge`, `barbell-lunge` | Same set-up, movement, cues, illustration and equipment (barbell) | Keep all IDs for history. Show `barbell-lunge` only and resolve the others as legacy duplicates (D-4). |
| `dumbbell-lunge`, `reverse-lunge` | Both are a dumbbell reverse lunge (same art; the guide says "illustrated reverse variation") | Same as above |
| `row`, `barbell-row` | Same guide and art | Same as above |
| `calf-raise`, `standing-calf-raise` | Same machine, guide and art | Same as above |
| `step-up`, `box-step-up` | Same equipment and art, different aliases | Keep both. The difference is box height; clarify it in the guide. |

**Metadata inconsistencies found:**

- `walking-lunge`: equipment is barbell, but the guide and art show a bodyweight lunge.
- `cossack-squat`: equipment is barbell + rack and the entry is weighted, but the guide says
  "without added load".
- `tibialis-raise`: the guide and equipment describe a wall raise, but the entry is
  `WEIGHTED LOAD_REPS`.
- `pistol-squat`: the guide and art describe holding a support, which is an assisted pistol.
- `weighted-plank`: lists a plate only, though a weighted vest is the common load.

These are F24-01 to F24-03.

## Android and iOS availability

Both platforms show the same 246 entries, filters, guides and images. The differences are in the
strength screens around the catalogue, not the catalogue itself (see
[STRENGTH_USABILITY_AND_PARITY.md](STRENGTH_USABILITY_AND_PARITY.md)).
