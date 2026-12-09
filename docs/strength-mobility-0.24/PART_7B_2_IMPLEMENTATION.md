# 0.24 Part 7B.2 — Strength catalogue expansion

**Status: awaiting artwork.** All work that does not depend on artwork is done, tested locally and
pushed. 51 new entries and 4 corrections are fully staged and wait only for their illustrations. This
checkpoint is **not complete** until those images are supplied, reviewed and integrated.

- Branch `feature/0.24-strength-mobility`, draft PR #66, started from handover commit `217694ac`.
- Production code commit: `3f44e68e` (`[skip ci]`). Documentation commits follow, also `[skip ci]`.
- Version unchanged (0.23.0-test1 / 36). Main (`524a3357`) and the published release are unchanged.
- **No full CI was triggered** (AGENTS.md CI batching policy, `c7820d1b`). Full verification is in 7F.

## 1. What changed in code

| Change | Files |
|---|---|
| Specialist equipment safeguard: `Equipment.specialist()`; `ENDLESS_ROPE_MACHINE` is specialist | `ExerciseMetadata.kt` |
| "full gym", "machines" and "cables" capabilities exclude specialist equipment | `GymNowWorkouts.kt` (`capabilities`) |
| The legacy generator's "full gym" shortcut checks catalogue metadata against the same capabilities | `GymProgrammeGenerator.kt` (`available`) |
| New `bodyweight-bulgarian-split-squat` and `bodyweight-walking-lunge` | `FocusedCatalogueAdditions.kt` |
| F24-05: Banded Pallof Press category "Trunk" → "Core" (display only) | `FocusedCatalogueAdditions.kt` |
| Lateral band walk cue: band shown above the knees; at the ankles each step is harder (matrix row 48) | `FocusedCatalogueAdditions.kt` |
| Tests | `SpecialistEquipmentContractTest.kt` (new, 7 tests); pinned counts and order in 5 existing test files; `FocusedOneOffWorkoutTest` capability expectations |

### 1.1 Specialist equipment safeguard

The broad labels used by Gym Now and the legacy programme ("full gym", "machines", "cables") used to
expand to *every* equipment value in the group. Once rope entries exist, "machines" would have offered
endless-rope exercises to anyone with ordinary machines (F24-15).

- `Equipment` gained a `specialistOnly` flag. Only `ENDLESS_ROPE_MACHINE` is specialist.
  `INCLINE_CHEST_PRESS_MACHINE` is deliberately **not** specialist: it is an ordinary selectorised
  machine and is still offered through "machines".
- `GymNowWorkouts.capabilities()` drops specialist values from every broad expansion.
- `GymProgrammeGenerator.available()` used to accept any catalogue ID when "full gym" was chosen; it
  now also requires the ID's metadata to be satisfiable by those capabilities. Its fixed exercise lists
  contain no specialist entries, so today's output is unchanged (all domain suites pass unchanged).
- Explicit-checkbox paths (programme generator configuration, substitution engine, builder, swap
  sheet) already require the person to tick each equipment item and have no select-all, so a rope
  machine is offered there only when ticked.
- Gym Now has no label for a rope machine, so it never offers rope exercises. Adding an opt-in label
  would change the stored Settings list, which this checkpoint does not do (F24-20, for 7D or #65).
- No generator redesign (issue #65).

### 1.2 New entries integrated now

Only two new entries have an existing illustration that shows exactly their technique:

| ID | Name | Profile | Equipment | Count / load | Art reused |
|---|---|---|---|---|---|
| `bodyweight-bulgarian-split-squat` | Bodyweight Bulgarian Split Squat | REPS_ONLY, bodyweight mode | bench | EACH_SIDE / NONE | `guide_bulgarian_split_squat` (hands on hips, no load) |
| `bodyweight-walking-lunge` | Bodyweight Walking Lunge | REPS_ONLY, bodyweight mode | none | EACH_SIDE / NONE | `guide_walking_lunge` (no load) |

Both are appended to the end of the catalogue, so every existing position and ID is unchanged. The
loaded originals (`split-squat`, `walking-lunge`) keep their IDs, names, WEIGHTED mode, LOAD_REPS
profile, history and PBs (tested). Existing `walking-lunge` still shows the bodyweight image until
batch 1 #1 arrives (F24-01); at that point the current file is renamed for the bodyweight entry.

## 2. Staged, awaiting art (not in the catalogue)

[7b2-staged-definitions.json](7b2-staged-definitions.json) holds every field for 51 entries and 4
corrections: ID, name, aliases, category, region, mode, profile, roles, primary and secondary areas,
suitability, equipment alternatives and label, intended count and load conventions, guide (pattern,
setup, movement, cue, mistake, alternatives), asset name, phases, accessible description, matrix rows,
illustration batch and notes. Integration is mechanical once art is accepted.

Checks already run on the staged data: 51 unique IDs, none already in use; no name or alias collides
with an existing catalogue string or another staged entry (one collision, "Side Lunge", removed); every
alternative names an existing or staged exercise.

| Group | IDs |
|---|---|
| Arms, shoulders, chest | `zottman-curl`, `cable-rear-delt-fly`, `tall-kneeling-overhead-press`, `half-kneeling-single-arm-press`, `incline-machine-chest-press` |
| Thrusters | `plate-squat-to-press`, `kettlebell-thruster`, `barbell-thruster` |
| Core and hips | `kettlebell-tandem-around-the-body-pass`, `high-plank`, `single-leg-plank`, `single-leg-wall-sit`, `clamshell`, `banded-clamshell`, `reverse-clamshell`, `anchored-band-flutter-kick`, `anchored-band-straight-leg-hold`, `lateral-squat-walk` |
| Endless rope machine | `seated-rope-pull`, `standing-rope-pull`, `seated-incline-rope-pull`, `standing-incline-rope-pull`, `standing-horizontal-rope-pull`, `side-on-rope-pull`, `timed-seated-rope-pull`, `timed-standing-rope-pull` |
| Lunges and split squats | `bodyweight-forward-lunge`, `dumbbell-forward-lunge`, `barbell-reverse-lunge`, `dumbbell-walking-lunge`, `bodyweight-lateral-lunge`, `bodyweight-curtsy-lunge`, `bodyweight-deficit-reverse-lunge`, `overhead-dumbbell-lunge`, `overhead-plate-lunge`, `overhead-barbell-lunge`, `jumping-lunge`, `slider-reverse-lunge`, `slider-lateral-lunge`, `lunge-with-rotation`, `medicine-ball-rotational-lunge`, `stationary-split-squat`, `bodyweight-split-squat`, `clock-lunge` |
| Pistol progressions | `box-pistol-squat`, `elevated-pistol-squat`, `counterbalance-pistol-squat`, `eccentric-pistol-squat`, `weighted-pistol-squat`, `shrimp-squat`, `skater-squat` |

Corrections staged (batch 1 art): `walking-lunge` (barbell art and guide), `pistol-squat`
(unsupported), `cossack-squat` (barbell art and guide; spec revised), `tibialis-raise` (loaded; kept
per D-13). Each changes guide and art only, never the ID, profile, mode or stored meaning.

### 2.1 Integration steps per accepted batch

1. Convert and add the WebP; add the provenance entry (bytes, SHA-256, creation, licence).
2. Register the staged entries (catalogue definition, metadata, guide and artwork). Entries with a
   load need the general `ExerciseCatalog` / `ExerciseMetadataCatalog` path or an extended `Entry`,
   because `FocusedCatalogueAdditions.Entry` is bodyweight, single-setup and single-role only.
3. Add `single-leg-plank` to the each-side exceptions if it has no UNILATERAL role, and
   `lateral-squat-walk` to the each-direction set; assert every staged count and load convention.
4. Append the IDs to `CatalogueCorrectionsContractTest.added7b2`, update pinned counts and the
   frozen-order test, and assert that rope entries are never available through broad labels.
5. Run the focused suites in §5 and the guidance audit (must remain N/N).

## 3. Measurement conventions (staged entries)

| Rule | How it is met |
|---|---|
| Rope counts are total hand-over-hand pulls | All rope entries are REPS_ONLY, count STANDARD (side-on: per side). Guide text says "Count every hand-over-hand pull." |
| Timed rope variants are distinct | Separate IDs `timed-seated-rope-pull` / `timed-standing-rope-pull`, DURATION, CONDITIONING role, "Timed" in the name. One ID cannot hold both pulls and time (a set's fields must match its profile). |
| Machine settings are never kilograms | Rope entries use bodyweight mode and REPS_ONLY/DURATION, so no load field exists; the optional setting arrives in 7D (D-2). |
| Counterweight is not progression | `counterbalance-pistol-squat` is REPS_ONLY; the counterweight goes in the 7D setting field (D-7). `weighted-pistol-squat` is the separate loaded entry. |
| Unilateral counts | Every unilateral entry is EACH_SIDE; `lateral-squat-walk` and the tandem pass are EACH_DIRECTION; `jumping-lunge` counts total landings (STANDARD, POWER role, not UNILATERAL). |
| Single vs paired implements | Paired: `dumbbell-forward-lunge`, `dumbbell-walking-lunge`, `stationary-split-squat`, `tall-kneeling-overhead-press`, `kettlebell-thruster`, `zottman-curl` (load = one implement of the pair). Single: `half-kneeling-single-arm-press`, `overhead-dumbbell-lunge`, `weighted-pistol-squat`, tandem pass (load = the one implement). Single-kettlebell thrusters and suitcase lunges are not mixed into paired IDs. |
| Historical values unchanged | No existing ID changes profile, mode, name or position. Display of conventions stays in 7D. |

## 4. Historical compatibility evidence

- `CatalogueCorrectionsContractTest.noPublishedIdentityIsRemoved…` now asserts that every 0.23 ID
  remains, that the published IDs keep their exact order at the front of the catalogue, and that the
  only additions are the two 7B.2 IDs.
- `StrengthEvidenceModelsTest` keeps `forward-step-down` at index 245 and appends the new entries.
- `SpecialistEquipmentContractTest.loadedOriginalsKeepTheirMeaning`: `split-squat` and
  `walking-lunge` stay WEIGHTED / LOAD_REPS with their original names.
- All 7B.1 continuity tests (snapshots, programmes, PBs, volume, backups with legacy IDs, drafts) pass
  unchanged; storage suites pass unchanged (701 tests).
- The only changed expectation outside counts is `FocusedOneOffWorkoutTest`: "full gym" and
  "machines" no longer include the rope machine. That is the intended safeguard.

## 5. Local test results (all passed)

| Suite | Result |
|---|---|
| `:sharedDomain:jvmTest` | 719 tests, 0 failures (7 new) |
| `:sharedStorage:jvmTest` | 701 tests, 0 failures |
| `:sharedHealth:jvmTest` | 26 tests, 0 failures |
| `:domain:domainTest`, `:domain:check` | all suites passed, including GymNowWorkouts (19,720 checks), GymProgramme (25,847), GymProgrammeAllocation (30,390), StrengthProgramme (381,525), StrengthVolume (769), StrengthRecords (34), TechniqueGuidance (1,578); Release05: 248 exercises, 248 guides |
| `ExerciseGuidanceAudit` | 248/248 canonical guides, 14/14 routines, nothing missing |
| `verify-guidance-assets.py` | 247 assets, provenance verified (no new assets) |
| `format-code.py --check` | clean |

Not run (7F, per policy): Android API 28/35/36 instrumentation, optimised Android, Apple shared, iOS UI,
device build, canonical screenshots. No UI code changed; the new entries reach both platforms through
the shared catalogue. Screenshot evidence for the new entries and search is a 7F capture item.

## 6. Artwork

| Received | Accepted | Rejected | Outstanding |
|---|---|---|---|
| 0 | 0 (2 existing images reused) | 0 | 53 images: 49 new, 4 replacements |

Specifications: batch 1 in [PART_7B_1_IMPLEMENTATION.md §13](PART_7B_1_IMPLEMENTATION.md#13-first-illustration-batch-specifications-for-7b2)
(revised in the specs file), batches 2–5 in [ILLUSTRATION_SPECS_7B2.md](ILLUSTRATION_SPECS_7B2.md).
Estimated size: 49 new images at the current average of about 48.6 KB is **about +2.4 MB** to the APK
and Apple archive; replacements are size-neutral.

## 7. Remaining dependencies and clarifications

- **Artwork** for batches 1–5 (the only blocker).
- Incline rope set-up: a photo or model of the owner's machine, or acceptance of the generic spec.
- D-6 confirmation at art review (elevated = deficit pistol set-up).
- C-1 kneeling adductor slide and C-2 upward rope pull stay deferred for owner input.
- Row 82 "Suitcase Lunge": not recommended now (single and paired loads would share a PB history).
- F24-20: Gym Now opt-in label for a rope machine (7D or #65).

## 8. Catalogue size

| | Count |
|---|---|
| 0.23 baseline | 246 |
| Integrated now | **248** (243 offered for new selection; 5 legacy hidden) |
| After all 7B.2 art | 299 |
| Projected after 7C (about 60 mobility identities) | **about 359** (revised from about 356) |

## 9. Owner decisions after the 7B.2 report (9 December)

The non-artwork portion is **accepted**; the checkpoint remains **awaiting artwork**.

| Item | Decision |
|---|---|
| Incline rope pulls | Generic machine illustrations approved, provided the mechanics are verified at review (rope follows its incline; seated pulls towards the lower chest, standing towards the hips). |
| Elevated / deficit pistol | One ID approved where set-up and mechanics are equivalent (standing on a raised surface, free leg drops below it). Split before integration if the supplied art shows a different movement. |
| C-1 kneeling adductor slide, C-2 upward rope pull | Deferred until reliable movement references are available. |
| Suitcase lunge (row 82) | Deferred. |
| Cossack squat | Revised barbell illustration spec approved; the stored barbell meaning (TOTAL load) is preserved. |
| Gym Now rope machine option (F24-20) | Scheduled for 7D: an explicit opt-in equipment option, never implied by broad labels. |
| Equipment-dependent load conventions (F24-19) | Scheduled for 7D: a mixed-equipment exercise must never label barbell weight as per-dumbbell weight. 7D investigates the smallest safe per-set, equipment-specific representation and preserves historical values, PBs and backup compatibility. |

No full CI, merge, publication or version change is authorised. Next action: review the first artwork
batch when supplied.

## 10. Artwork production proof of concept

See [ARTWORK_PRODUCTION_POC.md](ARTWORK_PRODUCTION_POC.md): three original programmatic images (pistol squat, Zottman curl, tall-kneeling press), reviewed against their specs, with options for autonomous production. Not integrated.
