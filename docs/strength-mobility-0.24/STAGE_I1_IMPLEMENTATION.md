# Stage I-1 — Muscle map component, guide foundation and pilot

Status: **implemented, awaiting owner review.** Branch `feature/0.24-strength-mobility`, draft
PR #66. Started from `fd32fe85`. Only Stage I-1 is authorised; I-2 (catalogue rewrite) has not
started. No CI was triggered, nothing was merged or published, version unchanged
(0.23.0-test1 / 36).

Decisions applied: M-1 to M-5 from
[INSTRUCTION_AND_MUSCLE_MAP_AUDIT.md](INSTRUCTION_AND_MUSCLE_MAP_AUDIT.md), with the owner's
validation conditions.

## 1. What was built

| Part | Where | Notes |
|---|---|---|
| Fine muscle regions, roles, targets, consistency policy | `sharedDomain/.../strength/MuscleTargets.kt` | `MuscleRegion` (23), `BodySide`, `MuscleRole` (primary, secondary, stretched), `MuscleTargets`, `MuscleTargetPolicy`, `MuscleTargetCatalog` (pilot) |
| Structured guide fields and generated logging text | `sharedDomain/.../strength/ExerciseInstructions.kt` | `ExerciseInstructions`, `ExerciseInstructionCatalog` (pilot), `ExerciseLoggingGuidance` |
| Shared geometry (generated) | `sharedUi/.../coach/anatomy/MuscleMapGeometry.kt` | 93 shapes, one coordinate space for front and back |
| Reusable component | `sharedUi/.../coach/anatomy/MuscleMap.kt` | `MuscleMapFigure` (geometry + any `roleOf` function), `MuscleMapLegend`, `ExerciseMuscleMap`, `MuscleMapPalette` |
| New guide layout | `sharedUi/.../coach/SharedTechniqueScreens.kt` | Used only when an exercise has structured instructions; every other exercise keeps the existing layout unchanged |
| Callers | Android `TechniqueScreens.kt`, iOS `AppleExerciseLibrary.kt` | Pass the exercise ID; no other host change |
| Geometry tooling | `scripts/muscle_map/` | Licence copies, upstream paths, mapping script, Kotlin generator, README |
| Attribution | `THIRD_PARTY.md` = `app/src/main/assets/third_party.md`; Android Settings licence text | iOS bundles the same `third_party.md` file, so both platforms show it under About and licences |

Everything is in common code: the same geometry, mappings and text drive Android and iOS. No
dependency, permission, deployment target or CI change. The Compose path parser already in
Compose UI draws the shapes; no 3D, no per-exercise images.

`MuscleMapFigure` takes any `(region, side) -> role` function, so a future workout summary or
coverage view can reuse it without exercise-specific code. Nothing like that was built.

## 2. Licence verification (M-1)

- Source: https://github.com/vulovix/body-muscles, commit
  `15c8085ee97cb94c51f92c75224416b15f955b5c` (Ivan Vulović, 16 Apr 2026), `package.json`
  version 1.0.0, `"license": "Apache-2.0"`.
- The extracted path data was compared with the upstream TypeScript sources at that commit:
  identical for both views. The npm 1.0.0 tarball does not contain the path data, so the
  repository commit is the asset source, not npm.
- `LICENSE` and `NOTICE` copied byte-for-byte (`scripts/muscle_map/body-muscles-LICENSE.txt`,
  `body-muscles-NOTICE.txt`).
- Apache-2.0 obligations met: licence text bundled (`apache-2.0.txt` already ships), NOTICE text
  reproduced in `THIRD_PARTY.md`, modifications stated there and in the generated file's header.
  Compatible with the project's MIT distribution.
- The owner's benchmark image was not received in this session either (no upload present), so
  the design follows the written description: simplified figure, front and back side by side,
  dark outlines, grey neutral regions, strong red primary, light red secondary. Nothing was
  copied from any other anatomy chart.

## 3. Regions (M-2)

IDs are the lowercase enum names and are stable. Every region exists on both sides of both
figures where it is visible, and each side can be coloured independently.

| ID | Shown as | Existing broad group | Drawn in |
|---|---|---|---|
| `neck` | Neck | — (no broad group) | front, back |
| `trapezius_upper` | Upper trapezius | Upper back | front, back |
| `upper_back` | Mid back (middle/lower trapezius, rhomboid area) | Upper back | back |
| `latissimus` | Lats | Lats | back |
| `lower_back` | Lower back (erectors) | Trunk | back |
| `deltoid_anterior` | Front shoulders | Shoulders | front |
| `deltoid_lateral` | Side shoulders | Shoulders | front, back |
| `deltoid_posterior` | Rear shoulders | Shoulders | back |
| `pectorals` | Chest | Chest | front |
| `biceps` | Biceps | Biceps | front |
| `triceps` | Triceps | Triceps | back |
| `forearm_flexors` | Forearm flexors | Forearms | front (medial), back |
| `forearm_extensors` | Forearm extensors and brachioradialis | Forearms | front (thumb side), back |
| `rectus_abdominis` | Abs | Trunk | front |
| `obliques` | Obliques | Trunk | front |
| `hip_flexors` | Hip flexors | Hip flexors | front |
| `glute_max` | Glutes | Glutes | back |
| `glute_med` | Side glutes | Glutes | back |
| `quadriceps` | Quads | Quads | front |
| `adductors` | Inner thighs | Hip adductors | front |
| `hamstrings` | Hamstrings | Hamstrings | back |
| `calves` | Calves | Calves | back |
| `tibialis_anterior` | Shins | Lower leg | front |

Label verification: several upstream labels did not match the drawing (for example the upstream
"lats-upper" shape sits on the rear deltoid, "deltoid-rear" on the side deltoid, "abs-upper" on
the obliques and "serratus-anterior"/"obliques"/"abs-lower" on the abdominal wall). Every path was
reassigned by eye from numbered renders; upstream IDs are not used anywhere. The full table is in
`scripts/muscle_map/build_master_geometry.py`.

- **Deltoids:** front-view shoulder split into anterior (inner) and lateral (outer); back view
  carries the posterior and the back of the lateral head. Confirmed against the drawing.
- **Upper vs lower back:** trapezius upper fibres are `trapezius_upper`; middle/lower trapezius
  `upper_back`; the erector and quadratus lumborum shapes `lower_back`; the lats are separate.
- **Glutes, thighs, calves, shins:** gluteus maximus and medius are separate shapes; quads front,
  hamstrings back, adductors front inner thigh; calves back; the front lower-leg shape is the
  tibialis region.

Palette (luminance-stepped so the levels differ in brightness as well as hue):

| Role | Light | Dark |
|---|---|---|
| Primary | `#C81E24` | `#FF5A5A` |
| Secondary | `#F47C7C` | `#B35656` |
| Stretched (reserved for 7C mobility) | `#7FA8E0` | `#4C78B5` |
| Neutral muscle | `#D6D6D6` | `#4E4E4E` |
| Non-muscle body | `#EEEEEE` | `#3A3A3A` |
| Outline | `#303030` | `#0B0B0B` |

Known limitations (documented, not hidden):

- Deep muscles are never drawn by colouring an unrelated surface shape. The brachialis (all
  curls), the deep hip rotators and transverse abdominis are named in the exercise's deep-muscle
  note instead.
- Serratus anterior has no separate shape; it is not drawn.
- The side deltoid is a thin strip at phone size.
- The front tibialis shape also covers part of the inner calf as drawn upstream.
- One of the three biceps sub-shapes sits laterally and may visually include brachialis.
- The figure style is slightly angular compared with a hand-drawn chart.

## 4. Canonical relationship with the existing groups (M-3)

The existing `BodyArea` primary/secondary groups stay the single source for programmes,
substitutions, recovery, volume, history, custom exercises and backups. They were **not
changed.** Each fine region names the broad group it belongs to, and `MuscleTargetPolicy`
enforces:

1. the broad groups of the drawn primary regions equal the exercise's primary groups;
2. every drawn secondary region belongs to a primary or secondary group;
3. every secondary group is drawn somewhere;
4. a region is never both primary and secondary, and at least one primary is drawn.

Custom exercises and every exercise without fine targets show no map and no invented targets;
the existing guide (including its muscle text) is unchanged for them.

### Pilot mappings

| Exercise | Primary | Secondary | Deep-muscle note |
|---|---|---|---|
| Back squat | quads, glutes | lower back | — |
| Bench press | chest | front shoulders, triceps | — |
| Deadlift | glutes, quads | hamstrings, lower back, mid back, upper trapezius | — |
| Dumbbell, barbell, EZ-bar, incline dumbbell, preacher, concentration curl | biceps | forearm flexors | brachialis |
| Hammer curl | biceps | forearm extensors and brachioradialis | brachioradialis and brachialis |

### Confirmed inconsistencies and their downstream effect

- **Deadlift:** structured metadata says primary glutes + quads, secondary hamstrings, trunk,
  upper back. The old free-text line said "glutes, hamstrings and back extensors". The metadata
  is defensible for a conventional deadlift (gluteus maximus as target, quads as synergist in
  common references), so the metadata was kept and the new map follows it; the old text is no
  longer shown for this exercise. Downstream: volume already credited quads/glutes, so nothing
  changes; substitution ranks by movement role before muscle overlap, so the Romanian deadlift
  still ranks ahead of the squat; recovery and the Gym Now legs focus are unaffected. **No
  downstream defect.**
- **Enrichment proposals, not applied** (they would change volume splits and filters, so they
  need an owner decision): adductors for the back squat and deadlift; lats and forearms
  (grip) for the deadlift.
- The full audit of text-vs-metadata mismatches for the other 292 exercises is in
  `instruction-audit.csv`; they are resolved family by family in I-2, each with the same
  downstream check.

## 5. Guide structure and logging text (M-4)

`ExerciseInstructions` holds overview, equipment, setup, numbered steps, cues, mistakes and
optional breathing and safety. Logging text is never written by hand: `ExerciseLoggingGuidance`
builds it from the exercise's measurement profile, count convention, load convention, mode and
equipment, so it always matches what the logger records:

- standard reps: one rep is one complete movement and return;
- per-side reps: enter one side's reps and match the other (alternating explained);
- per-direction reps; timed and timed-per-side holds; distance;
- load: added weight only for weighted bodyweight; one dumbbell/kettlebell for paired hand-held
  implements; total bar and plates for bar-only exercises; neutral "the weight you use" where an
  exercise allows mixed equipment (the equipment-specific rule is scheduled for 7D, F24-19).

Detail order for exercises with structured guides: name and classification (existing header),
illustration with phase labels, overview, **Muscles worked** (map, legend, collapsed "Muscle
names"), **How to do it** (equipment, starting position, numbered steps — always visible), key
cues, common mistakes, then one panel with breathing, safety and logging. Alternatives and the
general disclaimer stay collapsed.

Pilot word counts (all sections): curls 131–171; back squat 250, deadlift 243, bench press 232.
The three barbell lifts are above the indicative 100–200 range because their setup (rack,
hooks, safeties, unracking) is essential. They can be trimmed if the owner prefers; this is
noted as review point R-1.

## 6. Tests and checks (all local)

| Check | Result |
|---|---|
| `:sharedDomain:jvmTest` (all) | 731 tests, 0 failures (12 new in `MuscleTargetsAndInstructionsTest`) |
| `:sharedUi:testDebugUnitTest` | 50 tests, 0 failures (3 new in `MuscleMapGeometryTest`) |
| `:sharedUi:compileDebugKotlinAndroid` | passed |
| `:app:compileDebugKotlin` | passed |
| `scripts/format-code.py --check` | passed (1102 Kotlin, 95 Java files) |
| `cmp THIRD_PARTY.md app/src/main/assets/third_party.md` | identical |
| `scripts/test-domain.sh` | passed |
| `scripts/ExerciseGuidanceAudit.java` | 248/248 exercise guides, 14/14 routines; no completeness rule weakened or tightened |

New tests cover: valid, unique, round-tripping region IDs; broad-group mapping; pilot coverage of
exact catalogue IDs; agreement with existing groups for every pilot exercise; detection of
contradictory, overlapping and empty targets; primary/secondary highlighting including the
hammer-vs-standard forearm difference; independent left/right; screen-reader text naming every
highlighted muscle; no invented targets, guides or logging text for custom/unknown IDs while the
legacy guide stays available; guide completeness and no prescribed reps/sets/durations;
grip wording differences; generated logging text for per-side, bar, dumbbell, timed and
weighted-bodyweight cases; every region drawn on both sides from parseable paths.

iOS was not compiled (no Xcode here). The iOS change is one extra argument in an existing call;
it is recorded for the 7F Apple run.

## 7. Screenshots

[`stage-i1-screenshots/`](stage-i1-screenshots/) — rendered from the **real shared composables**
(`SharedExerciseDetail` → "How to do it" tab → `SharedTechniqueContent`) with the app theme and
real artwork, at 412 dp width and 2× density, using a temporary desktop test target that was
removed before committing (`GuideShots.kt.txt` keeps the harness for reference). They are not
device captures; device/emulator screenshots come with 7F.

| File | Shows |
|---|---|
| `back-squat-light.webp`, `back-squat-dark.webp` | full screen, both themes |
| `bench-press-light.webp` | front-dominant map |
| `deadlift-dark.webp` | back-dominant map, breathing/safety/logging panel |
| `deadlift-light-large.webp` | 130% font scale, muscle names expanded |
| `hammer-curl-light-names.webp` | grip-based variant, muscle names and deep note expanded |
| `hammer-curl-light-large.webp` | 130% font scale |
| `plank-legacy-light.webp` | non-pilot exercise: existing layout unchanged |

## 8. Size

| | Value | Kind |
|---|---|---|
| Generated geometry source | 23 KB | measured |
| Compiled UI classes (anatomy package, debug, uncompressed) | 92 KB | measured |
| Compiled domain classes (targets, guides, logging; mostly pilot text) | 80 KB | measured |
| APK increase after R8 and compression | about 40–60 KB | **estimate**; measured APK size in 7F |

## 9. Accessibility

- The map has one content description listing primary, secondary and stretched muscles, the
  side restriction and the deep-muscle note; the "Front"/"Back" labels are hidden from screen
  readers to avoid noise.
- Meaning does not depend on colour alone: legend with words, the collapsible names list, and
  the spoken description. Primary and secondary also differ in brightness.
- Text scales with system font size (checked at 130%).
- **Outstanding:** TalkBack and VoiceOver on a device were not tested; contrast was measured
  from the palette values only.

## 10. Proposed I-2 family batches

1. Squats (bodyweight, goblet, front, box, belt, hack, split-squat families)
2. Lunges and split squats
3. Hinges (deadlift variants, RDL, good morning, hip thrust, bridges)
4. Horizontal and vertical pushes (presses, push-ups, dips)
5. Pulls (rows, pull-ups, pulldowns, face pulls)
6. Arms (remaining curls, triceps)
7. Core (planks, anti-rotation, crunch family)
8. Carries and conditioning
9. Power and plyometrics
10. Calves, tibialis and lower-leg work

Each batch: structured guide, fine targets passing `MuscleTargetPolicy`, the text-vs-metadata
check with its downstream effect, focused tests, and a screenshot sample.

## 11. Review points for the owner

- **R-1:** accept the three barbell guides at ~230–250 words, or trim them.
- **R-2:** decide the enrichment proposals in §4 (adductors for squat/deadlift; lats and grip
  for deadlift). Not applied.
- **R-3:** re-attach the anatomical benchmark image if you want a direct visual comparison.
