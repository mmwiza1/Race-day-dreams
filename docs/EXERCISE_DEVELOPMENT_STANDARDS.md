# Exercise development standards

Permanent rules for adding or changing a built-in exercise in Race Day Dreams. Established in 0.24
(Stages I-1 to I-4). A future agent should be able to follow this page without any earlier
conversation. Automated checks enforce most of it; the rest is review.

## 1. What a built-in exercise is made of

Every built-in exercise has five layers. All live in `sharedDomain`, so Android and iOS share one
copy; nothing is duplicated per platform.

| Layer | Purpose | Where |
|---|---|---|
| Catalogue definition | Stable ID, display name, aliases, category, mode, measurement profile | `ExerciseCatalog.kt` (and `CatalogueAdditions024.kt` for the 0.24 additions) |
| Coaching metadata | Roles, coarse `BodyArea` groups, suitability, equipment alternatives | `ExerciseMetadataCatalog.kt` / `ExerciseMetadata` |
| Structured guide | Overview, equipment, setup, numbered steps, cues, mistakes, breathing, safety | `Guides*.kt` family files, registered in `ExerciseGuideLibrary.kt` |
| Anatomical targets | Primary, secondary and stretched `MuscleRegion`s, optional deep-muscle note | Same `guide(...)` call as the structured guide |
| Movement artwork | One WebP plus accessible description and phase captions | `app/src/main/res/drawable-nodpi/guide_*.webp`; `TechniqueIllustrations` / `CatalogueTechniqueIllustrations` |
| Wiki article (0.43) | Purpose, benefits, corrections, easier, harder, sports, when not | `ExerciseLessons` and the `Lessons*.kt` families; [standard](exercise-wiki-0.43/STANDARD.md). Every exercise that can be chosen needs one: `ExerciseLessonsTest` |

Logging guidance is **generated**, not written: `ExerciseLoggingGuidance.forExercise(id)` builds it
from the measurement profile and `ExerciseConventions` (count and load rules), so the text can
never disagree with how a set is recorded.

## 2. Identity rules

- An exercise ID is permanent. Never rename, reuse or delete one: history, PBs, programmes,
  drafts and backups refer to it.
- Append new IDs after the existing ones; never reorder. Tests pin the order.
- A visible rename keeps the ID and moves the old name into aliases, and the old definition is
  added to `priorDefinitions` so earlier records are still recognised.
- A redundant entry is hidden with `legacyDuplicates` (still resolvable, still shown to anyone who
  already uses it), never removed.
- Aliases must not equal another entry's display name or another entry's alias (tested).

## 3. Instruction standard

Write original text. Do not copy third-party descriptions. Prioritise accuracy and clarity over
length: simple exercises are usually 60-100 words, complex compound lifts may need 200+ (the test
bound is 50-320 words). No filler, no medical claims.

| Field | Content |
|---|---|
| `overview` | What the exercise is and its defining characteristic: what makes it different from its nearest variation. Never just the name. |
| `equipment` | Exactly what is needed, including attachment, bench angle, anchor point or machine set-up. |
| `setup` | Starting position: feet, grip orientation, alignment, equipment and band anchoring, initial load position. |
| `steps` | Numbered, sequential, complete movement for a beginner: direction, joints, range, grip changes, alternating limbs, pauses, eccentric phase, holds, return to start, and how sides are completed. |
| `cues` | Short, exercise-specific technique cues. Avoid boilerplate repeated across the catalogue. |
| `mistakes` | The most relevant mistakes for this exercise. |
| `breathing` | One of the `Breathing` constants (`BRACE`, `STEADY`, `PULL`, `CURL`, `HOLD`, `BRACED_HOLD`, `CORE`, `POWER`, `RHYTHM`, `CARRY`, `MOBILITY`). They are deliberately different; pick the one that matches the load and movement. |
| `safety` | Only an exercise-specific precaution, or null. |

Never prescribe sets, reps, tempo or hold durations: the workout or programme sets those. "About
three to five seconds" is allowed only where the slow lowering *defines* the exercise (eccentric
variations).

Variations that look alike must state their difference explicitly in the text: for example the
Zottman curl says palms up on the way up, turn at the top, palms down on the way down; the shrimp
squat holds the rear foot while the skater squat does not; the clock lunge counts one round of
three lunges as one rep. The artwork must not be the only place a defining detail appears.

## 4. Anatomical muscle model

### 4.1 The drawing and its licence

One reusable front and back drawing, derived from **Body Muscles 1.0.0** by Ivan Vulović
(https://github.com/vulovix/body-muscles, commit `15c8085ee97cb94c51f92c75224416b15f955b5c`),
**Apache License 2.0**. Required notices are in `THIRD_PARTY.md` (mirrored byte-for-byte to
`app/src/main/assets/third_party.md`, shown in Settings → About) and the copied LICENSE/NOTICE and
extraction scripts are in `scripts/muscle_map/`. Modifications: paths re-labelled to the app's
regions, front shoulder and forearm shapes split. Never add per-exercise muscle images; every
exercise reuses this geometry.

### 4.2 Regions

Stable IDs are the lower-case enum names (`MuscleRegion.id()`); left and right are separately
addressable through `BodySide`. Each region maps to one coarse coaching `BodyArea` (or none).

| Region ID | Label | Coaching `BodyArea` |
|---|---|---|
| `neck` | Neck | none |
| `trapezius_upper` | Upper trapezius | UPPER_BACK |
| `upper_back` | Mid back | UPPER_BACK |
| `latissimus` | Lats | LATS |
| `lower_back` | Lower back | TRUNK |
| `deltoid_anterior` | Front shoulders | SHOULDERS |
| `deltoid_lateral` | Side shoulders | SHOULDERS |
| `deltoid_posterior` | Rear shoulders | SHOULDERS |
| `pectorals` | Chest | CHEST |
| `biceps` | Biceps | BICEPS |
| `triceps` | Triceps | TRICEPS |
| `forearm_flexors` | Forearm flexors | FOREARMS |
| `forearm_extensors` | Forearm extensors and brachioradialis | FOREARMS |
| `rectus_abdominis` | Abs | TRUNK |
| `obliques` | Obliques | TRUNK |
| `hip_flexors` | Hip flexors | HIP_FLEXORS |
| `glute_max` | Glutes | GLUTES |
| `glute_med` | Side glutes | GLUTES |
| `quadriceps` | Quads | QUADS |
| `adductors` | Inner thighs | HIP_ADDUCTORS |
| `hamstrings` | Hamstrings | HAMSTRINGS |
| `calves` | Calves | CALVES |
| `tibialis_anterior` | Shins | LOWER_LEG |

### 4.3 Known limitations

- Deep muscles are **never** shown by highlighting an unrelated surface muscle. Use the `deep`
  note instead (`DeepMuscles.BRACHIALIS`, `ROTATOR_CUFF`, `DEEP_HIP`, `TRANSVERSUS`, `SERRATUS`,
  `SOLEUS`, or a custom sentence).
- Serratus anterior has no shape of its own; the side deltoid is a thin strip at phone size.
- The figure is simplified and slightly angular; it shows intended targets, not measured
  activation.

### 4.4 Mapping conventions

- `primary`: the muscles the exercise is chosen to train. `secondary`: meaningful supporting or
  stabilising involvement. Do not list every muscle that contributes marginally.
- No activation percentages, ever.
- `stretched` is for mobility and stretching: regions being lengthened. A region must not be both
  stretched and trained. Stretching is never presented as strength work.
- Unilateral exercises draw both sides unless a specific side matters; per-side highlighting is
  available through `BodySide` for future use.

### 4.5 Anatomy is not coaching

The anatomical targets describe involvement. The coaching `BodyArea` groups in
`ExerciseMetadata` drive programmes, substitution, recovery and volume. They are related but not
the same, and **changing coaching groups changes analytics and generated programmes**, so it
needs a separate owner decision.

- `MuscleTargetPolicy.contradictions` (hard, test fails): no primary or stretched region; a region
  both primary and secondary; a region both stretched and trained; a coaching primary group with
  nothing drawn for it.
- `MuscleTargetPolicy.legacyDifferences` (soft): where the map is more complete than the coaching
  groups. Recorded in `docs/strength-mobility-0.24/legacy-classification-differences.csv`, kept in
  sync by `LegacyClassificationDifferencesTest` (regenerate with `REGENERATE_LEGACY_CSV=1`).
  Proposed coaching corrections go to the findings register, never silently into metadata.

### 4.5a Mobility, stretching and analytics (0.24 Part 7C)

- Purpose roles `DYNAMIC_MOBILITY`, `STATIC_STRETCH`, `ACTIVATION`, `BALANCE` describe what an
  entry is for. They never decide analytics.
- Analytics eligibility is per exercise ID: `ExerciseCatalog.countsTowardsStrengthAnalytics(id)`
  is false only for the explicit set in `MobilityCatalogue024.analyticsExcluded()`. Excluded sets
  are saved, shown in history and count as completed work, but never feed PBs, e1RM, volume,
  workload, recovery or progression. Never add a pre-0.24 ID to the set; never store eligibility
  on workout snapshots.
- A stretch maps the lengthened tissue with `stretched`, not `primary`. The map shows it in the
  "Stretch / mobility" colour and screen readers say "stretched or mobilised, not strength work".
  A dynamic mobility drill that is also genuine muscular work (for example the bodyweight Cossack
  squat) may have trained primaries plus stretched regions, but never the same region in both.
- New mobility entries stay out of Gym Now and generated programmes until issue #65.

### 4.5b Set details and conventions (0.24 Part 7D)

- `ExerciseConventions` (count and load) describe how a **new** set is entered. They are stamped on
  the set (`countBasis`, `loadBasis`) by `SetDetailsPolicy.stamp`; never derive them for stored
  sets, which keep a null basis and their original meaning.
- A new exercise with both a barbell and a hand-held alternative automatically offers the
  each/total choice (`SetDetailsPolicy.loadBasisChoice`); check its label reads correctly.
- Band, machine, cable and counterbalance entries accept a free-text `setting`. It is a label only:
  never kilograms, volume or a PB.
- New optional set fields must be written only when present so older backups stay identical, and
  added to both the Kotlin and Java strict codecs.

### 4.6 Custom exercises

Custom exercises have no guide, no targets and no generated logging text; the detail screen omits
those sections. Never invent targets for them.

## 5. Rendering

- One shared Compose implementation in `sharedUi`: `coach/anatomy/MuscleMapGeometry.kt` (paths)
  and `coach/anatomy/MuscleMap.kt` (`MuscleMapFigure`, `MuscleMapLegend`, `ExerciseMuscleMap`).
  Geometry is separate from exercise data so the component can later show workout summaries or
  weekly coverage without new artwork.
- Colours (`MuscleMapPalette`): light primary `#C81E24`, secondary `#F47C7C`, neutral `#D6D6D6`,
  outline `#303030`; dark primary `#FF5A5A`, secondary `#B35656`, neutral `#4E4E4E`. Levels differ
  in brightness, not only hue, and a legend always accompanies the map.
- Accessibility: the figure carries `MuscleTargets.accessibleDescription`; muscle names are in a
  collapsed "Muscle names" section, not a permanent list.
- Android: `app/.../TechniqueScreens.kt` hosts `SharedTechniqueContent`. iOS:
  `sharedUi/src/iosMain/.../AppleExerciseLibrary.kt` hosts the same composable inside the native
  shell. Both draw with Compose; there is no platform-specific anatomy code.
- Detail screen order: name and classification, illustration, overview, muscle map, setup and
  numbered steps (always visible), cues and mistakes, then breathing, safety and logging.

## 6. Movement artwork

- Follow `docs/exercise-artwork/reference-library/README.md` and `WORKFLOW.md`. The minimum
  quality benchmark is `guide_bulgarian_split_squat.webp`.
- Packaged images are 1200 × 800 WebP in `app/src/main/res/drawable-nodpi/`, named `guide_<id>.webp`
  (underscores). Each needs an entry in `docs/exercise-artwork/asset-provenance.json` with size,
  SHA-256 and provenance; `scripts/verify-guidance-assets.py` checks this in CI.
- The reference library, rejected candidates, studies and reviews stay under `docs/` and are never
  packaged (`GuideArtworkResourcesTest` checks build files and resources).
- If an image is replaced, keep any other exercise that used it on its old art (rename the old
  file, as was done for `guide_bodyweight_walking_lunge.webp`).
- The production `guide_bird_dog.webp` is pinned by hash.

## 7. Adding or amending an exercise (checklist)

1. Confirm it is genuinely distinct (different mechanics, equipment or logging) and not an alias.
2. Add the definition (ID appended), aliases, mode and measurement profile.
3. Add coaching metadata: roles, coarse body areas, suitability, equipment alternatives. Mark
   specialist equipment so "full gym" does not imply it.
4. Check `ExerciseConventions` gives the intended count (standard, each side, each direction) and
   load (total, each implement, none); add an exception set entry if not.
5. Write the structured guide and anatomical targets in the right `Guides*.kt` family file.
6. Produce or select artwork through the reference library workflow, review it, add provenance.
7. Decide generator eligibility explicitly. New 0.24 entries are excluded from Gym Now and the
   programme generator until issue #65 (`CatalogueAdditions024.excludedFromAutomaticGeneration`).
8. Check that artwork, written steps and anatomical targets agree (start and finish positions,
   equipment, grip, direction, limbs, sides).
9. Update pinned counts in the catalogue contract tests deliberately, and run the local checks
   below.

## 8. Validation

Run locally (see `AGENTS.md` for the CI batching policy):

```
./gradlew :sharedDomain:jvmTest --offline
python3 scripts/format-code.py --check
sh scripts/test-domain.sh && java -cp domain/build/offline-tests scripts/ExerciseGuidanceAudit.java
python3 scripts/verify-guidance-assets.py
ANDROID_HOME=/opt/android-sdk ./gradlew :sharedUi:testDebugUnitTest :app:compileDebugKotlin --offline
```

Key tests: `BuiltInGuideCompletenessTest` (strict standard for every built-in ID, no duplicate
variation text, custom exercises exempt), `MuscleTargetsAndInstructionsTest`,
`LegacyClassificationDifferencesTest`, `CatalogueAdditions024ContractTest`,
`GuideArtworkResourcesTest`, `CatalogueCorrectionsContractTest`, `MuscleMapGeometryTest`.
Completeness tests do not prove accuracy: every new or changed guide still needs a human-quality
read against the artwork and a reputable technique reference.
