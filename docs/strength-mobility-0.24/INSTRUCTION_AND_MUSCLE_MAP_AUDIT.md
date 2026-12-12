# Exercise instructions and anatomical muscle map: audit and design (0.24)

Checkpoint: audit and design approval. Written on 10 December 2026 against
`feature/0.24-strength-mobility` at `f88a85bb` (0.23.0-test1 / 36). No app code, production
artwork, version or CI was changed. Only documentation and a development proof of concept
under `docs/` were added.

**Classification: MAJOR.** This is mostly content work: about 300 exercises need guides
rewritten to a new standard and muscle targets assigned. The code change is moderate: one
shared composable, one metadata type, and new guide fields. The volume of reviewed text
matches the 7B.2 catalogue expansion.

## 1. How the audit was done

- **Guide export.** A temporary JVM test (deleted, not committed) called
  `ExerciseCatalog.definitions()`, `TechniqueGuide.forExercise`, `ExerciseMetadataCatalog.find`,
  `ExerciseConventions` and `TechniqueIllustrations.forExercise` for every catalogue ID. It
  exported each guide with its metadata.
- **Staged entries.** The 54 staged 7B.2 entries were read from `7b2-staged-definitions.json`.
- **Per-exercise results.** [`instruction-audit.csv`](instruction-audit.csv) has one row per
  exercise (302 rows) with the classification and reasons.
- **Detail screens.** I read `SharedTechniqueContent`
  (`sharedUi/.../SharedTechniqueScreens.kt`), Android `TechniqueSection` and iOS
  `AppleExerciseLibrary`.
- **Assets.** Candidate anatomy assets were downloaded from npm and the source repositories
  were cloned. Each was inspected in an isolated scratch directory.

The counts are confirmed results from running the catalogue code. The size and effort figures
in §8 and §9 are estimates.

## 2. Catalogue findings

### 2.1 Counts

| Measure | Count |
|---|---|
| Catalogue IDs today | **248** (243 offered; 5 hidden legacy duplicates: `forward-lunge`, `dumbbell-lunge`, `lunge`, `calf-raise`, `row`) |
| Staged 7B.2 additions | **54** |
| Total to bring to the new standard | **302** |
| Guides present | 248 / 248 (ExerciseGuidanceAudit) |
| Illustrated | 248 / 248 today; 56 new or corrected images accepted for integration |

### 2.2 What a guide holds today

`TechniqueGuide` has seven fields:

| Field | Typical length (median) | Range |
|---|---|---|
| `pattern` | a word, not shown | — |
| `setup` | 17 words | 10–41 |
| `movement` | 18 words | 10–45 |
| `cues` | 3 items | 1–4 |
| `mistakes` | 3 items | 1–4 |
| `muscles` | 4 words of free text | — |
| `alternatives` | 2 names | — |

The detail screen shows:
- setup and movement as two steps, "1." and "2.";
- the cues and mistakes;
- a panel reading "Primary muscles: …" and "Alternatives: …";
- a general disclaimer.

**No exercise meets the new standard as written.** The guide has no field for:
- an overview;
- explicit equipment set-up (separate from the starting position);
- numbered multi-step execution;
- breathing;
- exercise-specific safety;
- logging conventions.

So every exercise needs some work. I classified the existing content by how much rewriting it
needs:

| Class | Catalogue | Staged 7B.2 | Total | Meaning |
|---|---|---|---|---|
| Already meets the standard | 0 | 0 | **0** | No guide has an overview, breathing, safety or logging fields |
| Minor | **184** | 0 | **184** | Setup and execution are accurate and specific, with at least 3 distinct cues and 3 distinct mistakes. Work needed: split execution into numbered steps, add an overview, add breathing, safety and logging text, and keep the accurate wording. |
| Substantial | **64** | **54** | **118** | One or more of: only 1 cue or 1 mistake (28 catalogue, all 54 staged); setup, execution, cues or mistakes copied word for word between variants (26); execution under 14 words (16); text describes a different variant (1). |

### 2.3 Examples of deficiencies (confirmed)

- **Variants share text.** `back-squat`, `front-squat` and `leg-press` share one template.
  `lunge`, `forward-lunge`, `reverse-lunge`, `walking-lunge`, `split-squat`, `step-up` and
  `barbell-lunge` share cues and mistakes. Examples:
  - `walking-lunge` lists "Using an unstable support" and "Use a manageable step or support
    height", which are step-up text.
  - `walking-lunge` never says how far to step, whether to pause, or that the back foot comes
    through.
- **Wrong variant described.** `pistol-squat` describes holding a support and using it to
  return. That is the assisted variant. The accepted 7B.2 artwork shows the unsupported
  movement (the correction deferred from 7B.1).
- **One cue and one mistake** on 28 entries. Examples: `banded-row`, `banded-curl`,
  `band-pull-apart`, `box-jump`, `squat-jump`, `decline-push-up`, `diamond-push-up`,
  `wide-grip-push-up`, `ski-erg`, `bodyweight-walking-lunge`.
- **Execution too thin.** 16 entries describe the movement in under 14 words, for example:
  - `pull-up`: "Pull until your chin approaches the bar, then lower to a controlled hang."
  - `lat-pulldown`, `overhead-press`, `front-raise`, `farmers-carry`, `hanging-leg-raise`.

  None says where the elbows travel, how wide the grip is, or where the movement finishes.
- **Defining characteristic only implied.** Some curl and plank variants rely on the name:
  - `hammer-curl` does say "palms facing inwards".
  - The staged `zottman-curl` text is correct (palms up on the way up, rotate at the top,
    lower palms down, rotate back at the bottom) but has one cue and one mistake.
- **Repeated generic cues** across unrelated exercises:

  | Cue | Number of guides |
  |---|---|
  | "Keep the bar close" | 13 |
  | "Keep ribs controlled" | 11 |
  | "Keep feet planted" | 10 |
  | "Rushing the return" | 9 |
  | "Control both directions" | 9 |

### 2.4 Muscle metadata quality

There are two independent sources of muscle information, and they disagree:
- **Free text:** `TechniqueGuide.muscles`, which is displayed.
- **Structured:** `ExerciseMetadata.primaryAreas` and `secondaryAreas` (`BodyArea`, 15 values).
  These drive generators, substitution, recovery, volume, the browse filter and custom
  exercises.

Confirmed issues:
- **Contradictions.**
  - `deadlift` metadata says primary = quads + glutes, with hamstrings secondary. Its guide says
    "Glutes, hamstrings and back extensors".
  - In 28 entries, mainly Olympic lifts, carries and presses, the free text omits a structured
    primary area or uses vague words such as "Legs, hips".
- **Too coarse to draw.**
  - `SHOULDERS` cannot separate front, side and rear deltoids, so lateral raise, face pull and
    overhead press look identical.
  - `TRUNK` merges abs, obliques and lower back.
  - There is no lower-back area: the back extensors are folded into `TRUNK` or `UPPER_BACK`.
  - `FOREARMS` merges grip flexors and extensors.
  - `LOWER_LEG` holds only the tibialis raise.
- **Gaps.**
  - 52 exercises have no secondary area.
  - Mobility and stretching movements have no way to mark "stretched region" separately from
    "strengthened muscle" (the 7C eligibility policy depends on this).
  - There is no neck area; D-10 already approved one for 7C.

### 2.5 Logging-convention findings

- **Count rules are never explained.** `ExerciseConventions` sets them:

  | Convention | Exercises |
  |---|---|
  | `STANDARD` | 178 |
  | `EACH_SIDE` | 69 |
  | `EACH_DIRECTION` | 1 |

  No guide tells the person what one repetition is. Four `EACH_SIDE` entries have no wording
  about sides at all: `walking-lunge`, `high-step-up`, `kettlebell-snatch` and
  `cable-glute-kickback`.
- **Timed entries** (15) say "end the hold when control becomes difficult". This is good, and
  it correctly prescribes no duration.
- **Load conventions** (`EACH_IMPLEMENT` on 48 entries) are not explained either. Display and
  the equipment-dependent rule are already scheduled for 7D (F24-19).
- **No contradictions found** between existing text and count rules. The four STANDARD entries
  that mention alternating (`high-knees`, `sled-push`, `sled-pull`, `bear-crawl`) are timed or
  distance entries, so no repetition count is implied.

### 2.6 Artwork and instruction consistency (the 56 accepted images)

The independent review (artwork-review/INDEPENDENT_REVIEW.md) checked each of the 56 images
against its spec. Each spec was written from the staged setup and movement text and its phase
labels, so the images agree with today's staged text. The new instructions will be longer, so
**every rewritten guide for those 56 must be re-checked against its image** for start and
finish position, grip, direction, limb position and sides (§9, stage I-3).

Known points where text must resolve what the art cannot show:
- **Zottman curl.** At card size the rotation reads only from the phase labels. The text must
  say explicitly when the forearms rotate.
- **Clock lunge.** The direction order must be in the text.
- **Kettlebell tandem pass.** The hand-over side must be in the text.
- **Single-leg plank.** Lift height is about a few centimetres. The art shows it slightly
  higher, which is a minor point recorded in the review.

No accepted image needs regenerating.

### 2.7 Detail screens

Android and iOS render the same shared composable (`SharedTechniqueContent`), so there is no
platform drift to fix. Order today:
1. image
2. phase labels
3. "How to do it" (2 steps)
4. Key cues / Common mistakes (side by side when the font scale is at most 1.15 and the width
   is at least 350 dp)
5. Primary muscles / Alternatives panel
6. "About this guidance"

## 3. Proposed permanent instruction standard (data shape)

Extend `TechniqueGuide` with new optional fields. Keeping them optional means the existing
`ExerciseGuidanceAudit` and stored copy keep working while content is migrated; the audit
becomes stricter at the end.

| Field | Content | Required |
|---|---|---|
| `overview` | 1–2 sentences: what it trains and what defines this variant | yes |
| `equipmentSetup` | attachment, bench angle, anchor height, machine set-up | when equipment needs set-up |
| `setup` | starting position (existing field, kept) | yes |
| `steps` | 3–6 numbered execution steps, replacing single-sentence `movement` | yes |
| `cues` | 3–4, exercise-specific | yes |
| `mistakes` | 3–4, exercise-specific | yes |
| `breathing` | one line, variant-appropriate (e.g. brace and hold for a heavy squat, steady breathing for a plank) | when meaningful |
| `safety` | one or two exercise-specific precautions; no medical claims | when meaningful |
| `logging` | **generated** from `ExerciseConventions` + measurement profile; never hand-written | always |

- **`logging` is generated, not authored.** This guarantees the text matches the app's
  behaviour. Templates:

  | Situation | Text |
  |---|---|
  | `EACH_SIDE` + reps | "One rep = one side. Log each side's reps; the count is per side." |
  | Alternating `EACH_SIDE` | "Count one rep each time the working side completes the movement." |
  | `DURATION` | "Log the time you held with good form." |

  The exact wording will be fixed in I-1.
- **No sets, reps, tempo or hold durations** are written into guides; the programme decides
  those.
- `muscles` (free text) is **retired from display** and replaced by structured targets (§5).
  The field stays in the class while legacy code reads it.

## 4. Anatomical asset research

| Candidate | Licence (verified from the LICENSE file) | Format and granularity | Verdict |
|---|---|---|---|
| **body-muscles 1.0.0** (vulovix/body-muscles, commit `15c8085e`, 16 Apr 2026) | **Apache-2.0**, NOTICE "Copyright 2024 Ivan Vulović" | Front and back SVG path data, 89 regions, left and right separate. Includes tibialis, forearm flexors and extensors, glute medius, adductors, hip flexors, lower-back erectors and QL, upper/mid/lower traps, triceps heads. About 14 KB of path data. | **Recommended base** (with remapping, see below) |
| react-body-highlighter 2.0.5 (GV79) | MIT | Coarse polygons, about 20 regions. No side deltoid. Left/right only for soleus. | Rejected: too coarse and blocky |
| react-muscle-highlighter 1.2.0 | MIT | The npm package was published **without its built files**, so I couldn't assess it | Not usable as published |
| wger and Wikimedia muscle diagrams | Generally CC-BY-SA (not verified per file) | Separate image per muscle, or single images | Not used: share-alike terms are hard to meet inside an MIT app, and they aren't one addressable master |
| The benchmark image the owner attached | **Not received in this session** (no upload was present) | — | I followed the written description: simplified anatomy, separate regions, front and back views side by side, dark outlines, grey, red and pink. Please re-attach it if a direct comparison is wanted. |

### 4.1 Why body-muscles, and what had to change

- **Licence fit.** Apache-2.0 allows commercial use, modification and redistribution inside an
  MIT app. We must:
  1. ship the licence text;
  2. keep the NOTICE attribution;
  3. state that the files were modified.

  An "Open-source licences" entry in Settings → About, or a licence asset, satisfies 1 and 2;
  the geometry file header satisfies 3. This is compatible with MIT distribution.
- **Visual fit with the described benchmark.** It is simplified, with clearly separated regions
  and outlined shapes, front and back. It is more angular than a hand-drawn chart. I consider
  it acceptable at card size; see the renders.
- **Upstream labels are unreliable.** I checked a numbered index render of every path, and
  several labels don't match their shapes:
  - "shoulder-front" is a trapezius sliver at clavicle level;
  - "shoulder-side" is the whole front deltoid cap, made of two subpaths;
  - "serratus-anterior" and "obliques" are rows of the rectus abdominis;
  - "abs-upper" is the lateral oblique panel;
  - "lats-upper" is the rear shoulder / scapular wedge.

  So the app must **not** use upstream IDs. `build_master_geometry.py` reassigns every path to
  our own canonical region and splits the front shoulder cap into lateral and anterior
  deltoid. The result is one master: `muscle-map-geometry.json` (91 paths, 23 regions).

## 5. Proposed canonical muscle regions

Stable IDs; in production these become a shared Kotlin enum `MuscleRegion`. Every muscle
region can be addressed for each side (`left` / `right`) for future unilateral display.

| Region ID | Display name | Views | Maps from existing `BodyArea` |
|---|---|---|---|
| `neck` | Neck | front, back | (new; D-10) |
| `trapezius_upper` | Upper trapezius | front, back | UPPER_BACK |
| `upper_back` | Mid back (mid/lower trapezius, rhomboid area) | back | UPPER_BACK |
| `latissimus` | Lats | back | LATS |
| `lower_back` | Lower back (erectors, QL) | back | TRUNK / UPPER_BACK (split) |
| `deltoid_anterior` | Front shoulders | front | SHOULDERS |
| `deltoid_lateral` | Side shoulders | front strip + back sliver | SHOULDERS |
| `deltoid_posterior` | Rear shoulders | back | SHOULDERS / UPPER_BACK |
| `pectorals` | Chest | front | CHEST |
| `biceps` | Biceps | front | BICEPS |
| `triceps` | Triceps | back | TRICEPS |
| `forearm_flexors` | Forearm flexors (grip) | front, back | FOREARMS |
| `forearm_extensors` | Forearm extensors | back | FOREARMS |
| `rectus_abdominis` | Abs | front | TRUNK |
| `obliques` | Obliques | front | TRUNK |
| `hip_flexors` | Hip flexors | front | HIP_FLEXORS |
| `glute_max` | Glutes | back | GLUTES |
| `glute_med` | Side glutes (lateral hip / abductors) | back | GLUTES |
| `quadriceps` | Quads | front | QUADS |
| `adductors` | Inner thighs | front | HIP_ADDUCTORS |
| `hamstrings` | Hamstrings | back | HAMSTRINGS |
| `calves` | Calves | back | CALVES |
| `tibialis_anterior` | Shins | front | LOWER_LEG |

**Anatomical limitations (documented, not hidden):**
- **Deep muscles are not drawn.** These include brachialis, the rotator cuff (apart from the
  posterior shoulder region), transverse abdominis, multifidus, iliopsoas (only the superficial
  hip-flexor area is shown) and gluteus minimus. Exercises targeting them highlight the
  **visible region they belong to** and name the deep muscle in the accessible text only:

  | Deep muscle | Highlighted region |
  |---|---|
  | Brachialis | `biceps` |
  | Rotator cuff | `deltoid_posterior` |
  | Transverse abdominis | `rectus_abdominis` |

  The guide text never claims the drawing shows the deep muscle.
- **Merged or partial regions:**
  - Serratus anterior is not separate.
  - The front-view tibialis region includes part of the medial calf.
  - The abductor function is shown as `glute_med`; TFL is not separate.
- **Lateral deltoid from the front** is a thin strip, so a lateral raise reads mainly from the
  strip plus the back sliver. It is accurate but small.

### 5.1 Proposed structured targets

Add to the shared metadata, one source for both platforms:

```
MuscleTargets(
  primary:   Set<MuscleRegion>,   // main intended targets
  secondary: Set<MuscleRegion>,   // meaningful supporting involvement only
  stretched: Set<MuscleRegion>,   // mobility/stretch movements: regions being lengthened (7C)
)
```

- No percentages and no activation claims. The UI says "Primary" and "Secondary". For
  mobility it says "**Stretches**" or "**Mobilises**", drawn in a separate neutral-blue hatch
  so it is never shown as strength training.
- **`BodyArea` is kept unchanged.** It is persisted in custom exercises and backups and used by
  generators, substitution, recovery and volume. A test enforces that each exercise's
  `MuscleTargets` agrees with its `BodyArea` sets through the mapping table above. That keeps
  analytics and programmes exactly as they are while the display gains detail.
- **Custom exercises** (user-defined `BodyArea` only) get a default map derived from their
  `BodyArea` set. No new stored field, no backup change.
- Contradictions such as `deadlift` are resolved at the moment `MuscleTargets` is authored. Any
  resulting `BodyArea` change goes through the existing generator and substitution regression
  tests and is listed in the findings register.

### 5.2 Proof-of-concept configurations and their basis

The variations are those named. Targets follow standard strength-and-conditioning anatomy
references (NSCA *Essentials of Strength Training and Conditioning*, 4th ed.; ExRx.net
kinesiology tables; EMG review literature summarised there). They are intended targets, not
measured activation.

| Exercise | Primary | Secondary |
|---|---|---|
| Barbell back squat | quadriceps, glute_max | adductors (adductor magnus is a major hip extensor at depth), lower_back (isometric) |
| Barbell bench press, flat | pectorals | deltoid_anterior, triceps |
| Conventional deadlift | glute_max, hamstrings, lower_back | quadriceps, adductors, trapezius_upper, upper_back, latissimus, forearm_flexors (grip) |
| Dumbbell biceps curl, supinated | biceps (brachialis is deep; shown in text) | forearm_flexors |

## 6. Rendering approach

- **One shared Compose Multiplatform composable** in `sharedUi` (`MuscleMap`). It draws the
  master paths with `androidx.compose.ui.graphics.vector.PathParser` onto a `Canvas`.
  `PathParser` is already part of Compose and works on Android and iOS, so no dependency is
  added.
- **Geometry lives once** in a `sharedUi` Kotlin source file generated from
  `muscle-map-geometry.json` by the build script, so the two can't drift. The fill colour
  comes from a `(region, side) → role` map. Front and back views sit side by side in a single
  drawing.
- **Fully offline**, with no images, no 3D and no animation. Taps are not needed now. The
  composable takes a `Map<MuscleRegion, Role>`, which also suits future weekly-coverage or
  programme summaries. Those must be labelled as training distribution, never activation or
  recovery.

### 6.1 Colours and accessibility

Starting colours were adjusted after measurement. With the owner's starting palette, secondary
and neutral were only 1.11 : 1 apart in brightness. That separation depends on hue alone, so
people with red–green colour blindness would see them as the same. The proposal steps
brightness clearly:

| Theme | Neutral | Secondary | Primary | Outline | Primary/neutral | Secondary/neutral |
|---|---|---|---|---|---|---|
| Light | #D6D6D6 | #F47C7C | #C81E24 | #303030 | 3.9 : 1 | 1.8 : 1 |
| Dark | #4E4E4E | #B35656 | #FF5A5A | #0B0B0B | 2.7 : 1 | 1.7 : 1 |

Non-muscle anatomy (head, hands, feet, knees, elbows, spine) uses a lighter body tone, so the
regions stand out.

**Not relying on colour alone:**
- a legend with the words **Primary** and **Secondary** followed by the region names;
- the whole drawing has one screen-reader description, for example "Muscles worked by Barbell
  back squat. Primary: Quads, Glutes. Secondary: Inner thighs, Lower back.";
- the legend text scales with the system font while the drawing keeps its size (see the 200%
  render);
- deep muscles are named in the description only.

This meets WCAG 1.4.1 (use of colour) because the information is also given as text. Screen
reader behaviour must be checked on a device at the implementation checkpoint; this static
render cannot prove it.

### 6.2 Proposed detail-screen order

1. **Name** and classification (category, equipment chip): existing header.
2. **Illustration** with phase labels: existing.
3. **Overview**: one short paragraph.
4. **Muscle map.** It replaces the "Primary muscles" text. Front and back views are about
   176 dp wide (about 230 dp tall), with a two-line legend underneath. On wide screens the
   legend sits beside the map.
5. **How to do it**:
   - equipment set-up (if any);
   - starting position;
   - numbered steps.

   This is always visible, never collapsed.
6. **Key cues / Common mistakes**: existing component.
7. **Breathing · Safety · Logging**: one compact panel.
8. **Alternatives** and "About this guidance": collapsed (existing `WhyDetails`).

No new navigation, no nested cards, and no change to logging screens.

## 7. Proof of concept (development only)

Folder: [`muscle-map-poc/`](muscle-map-poc/)

| File | Purpose |
|---|---|
| `body-muscles-geometry.json`, `body-muscles-LICENSE.txt`, `body-muscles-NOTICE.txt` | Unmodified upstream path data and its licence |
| `build_master_geometry.py` | Builds the one master `muscle-map-geometry.json` (remapped, split, modification notice in the header) |
| `render_muscle_map_poc.py` + `render_pages.js` | Render the **same master** with four configuration maps (the only thing that changes per exercise) |
| `muscle-map-poc-light.webp`, `muscle-map-poc-dark.webp` | Four exercises side by side, light and dark |
| `muscle-map-poc-phone-light.webp`, `-phone-dark.webp` | Phone size: a 176 dp diagram in a 328 dp card at 3× density |
| `muscle-map-poc-phone-largetext.webp` | 200% text: the legend wraps and the drawing stays legible |

**My review of the renders:**
- **Readability.** Regions are distinct at phone size, and the front and back views read
  without explanation.
- **Highlighting.** Primary and secondary are clearly different in both themes.
- **Correctness.** The four configurations highlight anatomically correct regions after
  remapping.

**Weaknesses:**
- The figure is angular, more "low-poly" than a smooth medical chart.
- At 176 dp the hands and feet are tiny.
- The lateral-deltoid strip is thin.

None of these blocks use. Smoothing the outline would be a later, optional geometry pass.

**Package size (estimate):**
- About 14 KB of path text compiled as string constants, plus the composable. The estimate is
  **+15–30 KB** to the APK and a similar amount to the Apple framework.
- No image assets are added.
- The proof-of-concept folder is in `docs/` and is **not** packaged; no build file references
  `docs/`.

The size will be measured at the first build checkpoint.

## 8. Implementation proposal

| Area | Change | Size |
|---|---|---|
| Data model | `MuscleRegion` enum + `MuscleTargets` on metadata (shared). New optional `TechniqueGuide` fields: `overview`, `equipmentSetup`, `steps`, `breathing`, `safety`. Generated `logging`. No database, backup or stored-workout change. | Small–medium |
| UI | `MuscleMap` composable and legend. `SharedTechniqueContent` reordered (§6.2). The "Primary muscles" text is removed from display. The licence notice is added to About. | Medium |
| Content | 302 guides to the new standard: 184 minor, 118 substantial. About 300 `MuscleTargets` entries. | **Large**: the main cost |
| Docs | AGENTS.md "adding an exercise" checklist, a muscle-map README (licence, regions, mapping, validation), guide standard | Small |

### 8.1 Tests

All are fast shared JVM tests, plus the existing UI screenshot tests at 7F.

1. Every catalogue exercise has `MuscleTargets` with at least one primary and no region in both
   primary and secondary. Every `MuscleRegion` used exists in the geometry, and every geometry
   region is a valid enum.
2. `MuscleTargets` agrees with `BodyArea` primary and secondary through the mapping table (no
   contradictions).
3. Unknown or custom IDs get the derived default map, never invented regions.
4. Mobility entries with `stretched` regions are excluded from strength analytics (ties to the
   7C eligibility policy).
5. Guide completeness for the new standard:
   - overview present;
   - 3–6 steps;
   - 3+ cues and 3+ mistakes;
   - no cue or mistake text duplicated across more than one non-legacy variant, unless
     allow-listed;
   - no prescribed rep, set or duration numbers.
6. The generated logging text matches `ExerciseConventions.count` and the measurement profile
   for every ID.
7. Variant sentinels, extending the existing `explicitVariants…` test:
   - Zottman mentions both grip phases;
   - hammer mentions neutral grip;
   - reverse curl mentions overhand grip;
   - the pistol squat is unsupported, and its assisted variant says assisted;
   - walking, reverse and jumping lunges state their direction.
8. The screen-reader description lists every primary and secondary region name.
9. Compose screenshot captures at 7F: light, dark, 200% font, phone and tablet, Android and iOS.
   Packaging check: no `docs/` assets in the APK or IPA.

### 8.2 Risks

| Risk | Mitigation |
|---|---|
| Content volume and accuracy across 302 entries | Batches by movement family, each self-reviewed against its image and listed sources. The owner samples each batch. |
| Upstream geometry labels are wrong | We never use upstream IDs; the master build script is the only path in. |
| `BodyArea` corrections (e.g. deadlift) shift generator or substitution choices | Each correction is listed; the existing generator and substitution contract tests run locally. |
| Angular art style not to the owner's taste | Shown in this proof of concept before any code; a smoothing pass is possible without touching the IDs. |
| The benchmark image was not received | Owner to confirm the look from the renders, or re-send the image. |

## 9. Recommended stages and updated 0.24 plan

| Stage | Scope | Depends on |
|---|---|---|
| **I-1** | `MuscleRegion`, `MuscleTargets`, geometry source generation, `MuscleMap` composable, detail-screen reorder, new guide fields, generated logging text, licence notice, tests 1–3, 6 and 8. Pilot content: the four proof-of-concept exercises plus the 6 curl variants. | Owner approval of this checkpoint |
| **I-2** | Guide rewrites and muscle targets for the existing catalogue, in family batches (squat, lunge, hinge, push, pull, arms, core, carries and conditioning, power) | I-1 |
| **I-3** | Integrate the 56 accepted images with their new full guides and targets (the 7B.2 completion). Re-verify art against text. | I-1 (I-2 in parallel by family) |
| **I-4** | AGENTS.md and exercise development docs, stricter completeness audit (test 5), variant sentinels (test 7) | I-2, I-3 |
| then | 7C mobility (uses `stretched` + neck), 7D strength usability, 7E accessibility, 7F full CI and release, as already planned | — |

CI follows the batching policy in AGENTS.md: local shared tests only until 7F.

## 10. Decisions requested

- **M-1.** Adopt body-muscles (Apache-2.0) geometry, remapped and split, as the single
  anatomical master, with the attribution in Settings → About.
- **M-2.** Approve the 23 canonical regions and the adjusted palette (§6.1).
- **M-3.** Keep `BodyArea` as the persisted and analytics layer, and add `MuscleTargets` for
  display and future use (§5.1).
- **M-4.** Approve the guide standard fields (§3), including logging text generated from
  conventions rather than written by hand.
- **M-5.** Approve stages I-1 to I-4 (§9), starting with I-1 and its pilot content.
- **Open.** Re-attach the benchmark image if a direct side-by-side comparison is wanted.
