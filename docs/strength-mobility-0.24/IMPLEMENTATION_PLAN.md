# 0.24 implementation plan: Parts 7B–7F

Status: **7F complete. PR #66 merged and 0.24.0-test1 / 37 was published and verified on 12 December 2026.**
Parts 7B–7E are implemented and accepted. Physical-device accessibility checks remain open.
See the [7F verification record](PART_7F_VERIFICATION.md) for merge and publication evidence.

The plan builds on:
- [EXERCISE_REQUIREMENTS_MATRIX.md](EXERCISE_REQUIREMENTS_MATRIX.md);
- [STRENGTH_USABILITY_AND_PARITY.md](STRENGTH_USABILITY_AND_PARITY.md);
- [ACCESSIBILITY_AUDIT.md](ACCESSIBILITY_AUDIT.md);
- [FINDINGS_REGISTER.md](FINDINGS_REGISTER.md).

## Principles kept from earlier releases

- **Identity and data:**
  - Existing exercise IDs, sessions, PBs, programmes, drafts and backups are never rewritten.
  - Every session stores its own copy of the exercise definition (`StrengthEvidenceJson`), so
    history keeps its original name and measurement.
- **Design:**
  - Material 3 on Android, and the native 0.23 iOS shell. No shell redesign; navigation, tab icons
    and discipline colours are unchanged.
  - Offline-first, with no new permissions, accounts, network calls or libraries.
- **Process:**
  - One draft integration PR for the whole release.
  - Checkpoint commits are coherent and few. Docs-only commits use `[skip ci]`.
  - The squash-merge message is set explicitly so `[skip ci]` cannot leak into it (the 0.23
    lesson).
  - CI, deployment targets and the release gate stay as they are, including the pre-publication
    signed upgrade.
  - **Testing follows the owner-amended strategy** (9 December, during 7B.1). Checkpoints 7B.1 to
    7E use focused local tests and push with `[skip ci]`; full CI runs once, in 7F. See
    [Testing and CI strategy](#testing-and-ci-strategy-owner-amended-9-december).

## Data model assessment

| Need | Current model | Verdict | Smallest safe change |
|---|---|---|---|
| Repetitions | `SetEntry.reps` | Adequate | — |
| Repetitions per side | Reps stored; meaning implicit | **Convention missing** | Catalogue-level `CountConvention` (TOTAL, PER_SIDE, PER_DIRECTION, PER_ARM, TOTAL_PULLS). Display only; no storage change. |
| Duration and duration per side | `durationSeconds`; same convention gap | Adequate + convention | Same as above |
| External load | `kilograms` with `LOAD_*` profiles | Adequate | Add a catalogue-level `LoadConvention` (TOTAL, PER_IMPLEMENT) to replace the hard-coded per-hand IDs. |
| Bodyweight | `Mode.BODYWEIGHT`, 0 kg | Adequate | Document that `BODYWEIGHT` means "no external kg recorded" (bands and conditioning machines use it). |
| Assisted movements | No negative or assistive load | Not modelled. Not recommended for 0.24. | Reps only, with assistance shown by equipment (D-7). |
| Weighted isometric holds | `LOAD_DURATION` | Adequate | Add equipment alternatives (vest). |
| Resistance bands | No field | **Missing** | Optional set-level `resistance` label (D-2). Needs a codec change. |
| Machine resistance settings | No field | **Missing** | Same optional field, labelled "setting" |
| Distance and steps | `distanceMetres`; steps as reps | Adequate | Steps counted per direction by convention |
| Movement direction / lead foot | None | Convention only | `PER_DIRECTION`. A set-level side tag is optional (E-3). |
| Equipment alternatives | `EquipmentRequirement` (list of complete set-ups) | Adequate, with one rule | An equipment-free set-up cannot have alternatives. Keep the rule and use separate entries. |
| Training type (strength, dynamic mobility, static stretch, activation, balance, functional, preparation) | `Role` covers strength patterns, conditioning, power and core. **No mobility, stretch, activation or balance roles.** | **Missing** | Add four `Role` values: `DYNAMIC_MOBILITY`, `STATIC_STRETCH`, `ACTIVATION`, `BALANCE`. Functional uses the existing `POWER`, `CARRY` and `CONDITIONING`. Exercise-specific preparation is a #65 concern. |
| Body areas | 15 areas; no neck, feet or wrists | Gap for neck | Add `NECK` (D-10). Map feet → `LOWER_LEG` and wrists → `FOREARMS`. |
| Warm-up suitability | Not modelled | Derivable | Derive it: dynamic mobility and activation are suitable; static stretch is not suitable before power or high-force work. No stored flag; #65 consumes it. |
| Progression and substitution | `Suitability`, guide "alternatives", `ExerciseSubstitutionEngine` | Mostly adequate | An optional catalogue-only `ExerciseProgressions` list of ordered ladders (pistol, lunge, push-up, plank). Tests check the IDs exist. No storage. |
| Duplicates | None hidden | Gap | Catalogue-level `legacyDuplicateOf` map. Browse and search hide the ID; history, PBs and programmes still resolve it (D-4). |

**What needs no schema change:**
- The four roles, `NECK`, the new equipment values, the conventions, progressions and
  legacy-duplicate mapping are catalogue code only.
- Persisted **enum names stay valid**. Only new values are added.

Custom exercises persist `role`, `bodyArea` and equipment. New enum values are additive, but an
**older app** reading a backup made with them would reject it. Downgrade is not supported today,
so this matches existing policy. It is recorded so it is not a surprise.

**What does need a storage change:**
- Only D-2, the optional `resistance` set field.
- Sets are JSON payloads (`strength_sessions.payload`, `strength_execution_sets.payload`), so no
  SQL migration is needed.
- `StrengthEvidenceJson.readAcceptedSession` and `GymStoredJson.fields(...)` accept an exact set
  of keys. The change must:
  1. accept the key as optional (absent means legacy);
  2. write it only when set;
  3. bump the backup archive format with an import path for old archives;
  4. add round-trip, legacy-fixture and corrupt-fixture tests;
  5. never use the field in PBs, volume or e1RM.

  `PRAGMA user_version` stays 20 unless a table changes.

## Illustration strategy

- **Requirement.** Every new entry ships with original, reviewed art and an accessible description,
  in the existing house style (filled athlete, blue panel). This keeps the strict audits
  (`ExerciseGuidanceAudit`, `verify-guidance-assets.py`, 246/246 today) unweakened. The audits are
  not relaxed to allow missing art.
- **Production (D-1).** The existing art was generated with OpenAI image generation from original
  written specifications, then reviewed and recorded with a SHA-256 provenance entry. **This Claude
  session has no image-generation tool.** Options:
  1. **Recommended.** The owner, or an owner-approved tool or session, generates batches from the
     movement specifications that 7B and 7C will write for each exercise. Claude reviews every
     image against its spec (start and finish position, equipment, resistance direction, side),
     rejects mismatches, packages the WebP, writes the provenance entry and integrates it.
  2. Programmatically drawn figures. These are original but clash with the house style, and are
     not recommended.
- **Formats:**
  - Two- or three-phase movements use the 1200×800 sequence (mean 52 KB).
  - Single-pose holds and stretches use the compact panel format already in use (about 506×340,
    mean 15 KB).
  - Reuse an existing image only where pose and equipment truly match (10 cases in the matrix).
- **Needs research or owner input before art:**
  - upward low-pulley rope pull;
  - incline rope pull set-up;
  - kneeling adductor slide;
  - kneeling thoracic extension (static or dynamic);
  - hip circles;
  - toe raises;
  - kettlebell tandem pass (owner-defined; the art must show arms low, not a halo);
  - band flutter and hold anchor position (behind the head, arms up, under tension).

## Size impact estimate

| Item | Estimate | Basis |
|---|---|---|
| New images | 96 | Matrix |
| If all full-size | ~5.0 MB | 96 × 52.2 KB (measured mean of 223 full-size images) |
| Mixed formats (recommended) | **~3.4 MB** | About 51 sequences × 52 KB, plus about 45 compact single-pose panels × 16 KB |
| Catalogue code and copy | ~0.1–0.2 MB in the APK | Inferred from 0.11, where 46 entries plus art added 2.5 MB, almost all of it art |
| **Android APK** | 22.9 MB → about **26.4 MB (+15%)**, or 28.0 MB (+22%) if all full-size | Images are already compressed, so APK compression gains little |
| **Apple archives** | A similar image increase (the same folder is bundled), plus a small Kotlin/Native code increase | Measure in 7F; not estimated precisely here |

Size must be **measured** in 7B, 7C and 7F against the 0.23 baseline (22,912,796 bytes, signed).

## Instruction standard and muscle map (added 10 December)

Before the 56 accepted guides are integrated, the owner asked for:
1. a permanent instruction standard across the whole catalogue;
2. one reusable anatomical muscle map.

The audit, design, proof of concept and stages I-1 to I-4 are in
[INSTRUCTION_AND_MUSCLE_MAP_AUDIT.md](INSTRUCTION_AND_MUSCLE_MAP_AUDIT.md).

- I-1 (model, composable, pilot content) comes first.
- I-2 (catalogue rewrites by family) and I-3 (the 7B.2 integration of the 56 images, with full
  guides) follow.
- I-4 (docs and stricter audits) comes after I-2 and I-3.
- 7C then uses the `stretched` targets and the neck region.

CI batching is unchanged: local tests only until 7F.

**Status (7C–7E workstream, authorised 10 December):** 7C implemented — 9 mobility entries with
accurate existing images (catalogue 311), purpose roles, neck area, stretched-layer highlighting,
per-ID analytics exclusion, Mobility library category; 49 candidates staged awaiting artwork
([PART_7C_IMPLEMENTATION.md](PART_7C_IMPLEMENTATION.md)). F24-23 is deferred to a 0.25 strength
coaching correctness workstream (FINDINGS_REGISTER). Then 7D, 7E; 7F needs owner approval.

**Status (10 December, later):** I-1 accepted; I-2, I-3 and I-4 complete (see
[CATALOGUE_PROGRESS.md](CATALOGUE_PROGRESS.md) and
[EXERCISE_DEVELOPMENT_STANDARDS.md](../EXERCISE_DEVELOPMENT_STANDARDS.md)). The catalogue has 302
exercises, all with full guides, anatomical targets and artwork, enforced by
`BuiltInGuideCompletenessTest`. 7B.2 is therefore complete. Next: 7C (mobility, using the
`stretched` layer and the neck region; follow the per-exercise eligibility policy approved
in 7B.2 (PART_7B_1_IMPLEMENTATION.md §11), not the role-wide exclusion described in the original 7C section below), then 7D, 7E, 7F.

**Earlier status (10 December):** M-1 to M-5 approved. I-1 is implemented and awaiting owner review;
see [STAGE_I1_IMPLEMENTATION.md](STAGE_I1_IMPLEMENTATION.md) for the component, pilot, tests,
screenshots and the proposed I-2 family batches. 7F additionally needs: iOS compile of the
one-line caller change, measured APK size of the anatomy code, and device TalkBack/VoiceOver
checks of the muscle map.

## Proposed checkpoint structure

The brief's sequence stays, with **one recommended change (D-12)**:

- **7B.1:** data corrections, aliases and conventions. No new art is needed, so it can start
  immediately.
- **7B.2:** new strength entries, which depend on the art batches.

This lets useful, independently checkable fixes land without waiting for illustration production.
7C and 7D are independent of each other once 7B.1 lands.

```
7A (done) → 7B.1 → 7B.2 ─┐
                7C ───────┼→ 7E → 7F
                7D ───────┘
```

Each checkpoint ends with a report, and **stops for owner approval**. There is one draft PR
throughout.

---

## 7B.1: catalogue corrections, aliases and conventions (no new art)

**Scope**
- **Aliases:**
  - the 18 alias rows in the matrix (for example "Reverse Fly", "Seated Rear Delt Fly", "Barbell
    Forward Lunge", "Assisted Pistol Squat", "Banded Crab Walk");
  - removing the duplicate "Air Squat" alias.
- **Corrections (F24-01 to F24-03):**
  - `walking-lunge` guide and art to barbell (needs **one** new image), or keep the art and change
    the equipment (owner choice under D-4);
  - `cossack-squat` equipment to goblet dumbbell or kettlebell;
  - `tibialis-raise` to `REPS_ONLY BODYWEIGHT`. This is a **new measurement for an existing ID**:
    history keeps its stored definition, and old PBs stay under their old key. Owner to confirm,
    or keep it as is and add a bodyweight entry in 7C.
  - `pistol-squat` guide to an unsupported pistol (the art needs replacing in 7B.2);
  - `weighted-plank` and `weighted-wall-sit` gain vest and dumbbell alternatives;
  - `split-squat`, `reverse-lunge` and `lateral-lunge` gain kettlebell alternatives;
  - `supported-single-leg-squat` gains a suspension-trainer alternative.
- **New equipment values:** `ENDLESS_ROPE_MACHINE` (machines group), `SUSPENSION_TRAINER`,
  `INCLINE_CHEST_PRESS_MACHINE`.
- **Catalogue fields:** `CountConvention` and `LoadConvention` populated for all existing entries.
  The display comes in 7D.
- **Legacy duplicates (D-4):** hide `lunge`, `forward-lunge`, `dumbbell-lunge`, `row` and
  `calf-raise` from browse and search; history resolves them.

**Files:** `ExerciseCatalog.kt`, `ExerciseMetadata.kt`, `ExerciseMetadataCatalog.kt`, the guide
files for corrected entries, `ExerciseSearch.kt` (legacy filtering), `SharedExerciseBrowseScreen.kt`
(no visual change), `docs/exercise-artwork/*`.

**Dependencies:** owner decisions D-4 and D-5, and the tibialis choice.

**Acceptance**
- Every alias search returns the intended ID first.
- Hidden duplicates do not appear in browse or search, yet open from history, PBs and programmes
  with their original names.
- No existing ID removed.
- Strict guidance audit still 100%.

**Regression tests**
- Catalogue invariants:
  - unique IDs;
  - no alias equal to another entry's name;
  - every entry has metadata, a guide and art;
  - every convention is set.
- `ExerciseSearch` alias tests.
- Legacy-duplicate resolution test across a session, a PB and a programme slot.
- Backup round trip with a session that uses a hidden ID.
- Existing `ExerciseExclusionTestSuite`, `StrengthRecords` tests and generator tests unchanged.

**Screenshots:** library search results for aliases (light, dark, 200%), and the corrected guides.

**CI:** none for the checkpoint (owner-amended strategy). Focused local tests; push with `[skip ci]`. The alias and rename captures are taken in the 7F canonical run.

**Risks**

| Risk | Mitigation |
|---|---|
| A correction changes what an old entry means | Equipment-only corrections; measurement change only with owner approval |
| Hiding IDs breaks a generator template that references them | Template and generator tests must not reference legacy IDs; add a guard test |

**Excluded:** new exercises, new art (except the walking-lunge correction if chosen), logging
changes.

## 7B.2: strength and functional catalogue expansion

> **Status (7B.2 checkpoint): awaiting artwork.** Safeguard, two art-ready entries and small fixes are in code (`3f44e68e`). The other 51 entries (the incline rope pull is split into seated and standing, and two timed rope entries were added; the upward rope pull and kneeling adductor slide are deferred) and 4 corrections are staged in [7b2-staged-definitions.json](7b2-staged-definitions.json), with specs in [ILLUSTRATION_SPECS_7B2.md](ILLUSTRATION_SPECS_7B2.md). Record: [PART_7B_2_IMPLEMENTATION.md](PART_7B_2_IMPLEMENTATION.md). Integration follows §2.1 of that record, batch by batch, with local tests only.

**Scope:** the 51 new strength and functional IDs in the matrix (about 48 new images, 3 reused).
That covers:
- Zottman curl, cable rear-delt fly;
- slider lateral lunge, clamshell family;
- kettlebell tandem pass;
- kneeling presses;
- single-leg wall sit;
- high and single-leg planks;
- anchored band flutter and hold;
- plate squat to press, kettlebell and barbell thrusters;
- bodyweight Bulgarian split squat, incline machine press;
- six endless rope-pull entries;
- lateral squat walk;
- the lunge set;
- the pistol set.

Plus the corrected `pistol-squat` and `walking-lunge` art.

**Files:**
- a new `StrengthCatalogueAdditions024.kt` following the `FocusedCatalogueAdditions` pattern (one
  entry holds definition, metadata, guide, art and conventions);
- `ExerciseCatalog.kt` (append only);
- `drawable-nodpi/guide_*.webp`, `asset-provenance.json`;
- `docs/exercise-artwork/README.md`, `LICENCES_AND_ATTRIBUTION.md`.

**Dependencies:** 7B.1; D-1 art batches; D-3, D-6, D-7 and D-9; clarifications C-1 to C-4.

**Acceptance**
- Every new ID is findable by name and alias.
- Every new ID appears under the correct equipment, area and role filters.
- Every new ID can be logged in live workouts on both platforms with the correct measurement.
- Every new ID has its guide and an accessible image description.
- All 13 items of the owner's 5 December session can be logged (catalogue part).

**Regression tests**
- The invariants above.
- Per-entry measurement and mode validity.
- A persistence round trip for one set of each measurement profile used.
- `StrengthRecords` for the new durations (single-leg wall sit, planks).
- Generator tests confirm new entries are selected only where their roles and equipment fit, and
  rope-machine entries never appear without that equipment.
- `ExerciseGuidanceAudit`; `verify-guidance-assets.py`.
- Android `SharedExerciseBrowseScreenTest` (rope-machine filter).
- iOS XCUI: library search "Zottman" opens the guide.

**Screenshots:**
- guide pages for every new entry (light);
- a sample at dark and 200%;
- the set table with the longest new name (45 characters) at 200%.

**CI:** none for the checkpoint. Focused local tests, the guidance audit and asset verification; push with `[skip ci]`. Guide captures are taken in 7F.

**Risks**

| Risk | Mitigation |
|---|---|
| Art accuracy | Per-image review against the spec; rejected drafts never ship |
| Size growth | Measured at each batch against the estimate |
| Long names truncating | 200% captures; allow two lines |

**Excluded:** mobility entries (7C), logging changes (7D), generator redesign (#65).

## 7C: mobility, flexibility and activation catalogue

**Scope**
- **Entries:** the 55 new mobility, activation and stretch IDs (about 48 new images, 7 reusing
  routine art). The 5 existing entries gain roles: band pull-apart, scapular push-up and pull-up,
  static squat hold, and tibialis raise.
- **Model additions:** four new roles and the `NECK` area (D-10).
- **Library:** a "Mobility" quick category, plus the existing filters.
- **Exclusions (safety-critical):**
  - mobility, stretch, activation and balance roles are excluded from PBs (`StrengthRecords`);
  - excluded from strength volume and muscle workload (`StrengthVolume`, `DashboardAnalytics`,
    `StrengthProgression`);
  - excluded from strength programme and Gym Now generation, unless #65 later opts them in.
- **Guide copy:**
  - gentle, pain-free range;
  - no bouncing;
  - static stretches are not recommended immediately before power or maximal work;
  - the neck and sleeper stretches carry extra caution.
- **Routine link:** a catalogue-only map from the 14 running-routine movement IDs to catalogue
  IDs, ready for #65. Routines themselves are unchanged.

**Files:** `MobilityCatalogueAdditions024.kt`; `ExerciseMetadata.kt` (roles, area);
`StrengthRecords.kt`, `StrengthVolume.kt`, `DashboardAnalytics.kt` and the generators (exclusion
guards); `SharedExerciseBrowseScreen.kt` (quick category); art and provenance.

**Dependencies:** 7B.1 (conventions); D-1 art; D-8 and D-10; clarifications C-5 to C-8.

**Acceptance**
- 60 mobility identities are findable and loggable (reps per side or duration per side).
- No mobility set changes PBs, volume, muscle workload, progression or generated programmes.
- Warm-ups remain optional everywhere (no new prompts).

**Regression tests**
- Exclusion tests for every consumer listed above.
- Catalogue invariants.
- Routine-map IDs exist.
- Running-routine screens are unchanged.
- Backup round trip with a mobility session.

**Screenshots:** the Mobility category; guides for each body region; a mobility set in a free
workout.

**Risks**

| Risk | Mitigation |
|---|---|
| A consumer that filters by body area rather than role picks up stretches | Search every `ExerciseMetadataCatalog` consumer, with a test for each |
| Medical-sounding copy | Use the general-guidance wording the existing guides use |

**Excluded:** warm-up generation, optional warm-up flows, standalone routine generation (all #65).

## 7D: strength usability and iOS strength-history parity

> **Status (10 December): implemented** — see [PART_7D_IMPLEMENTATION.md](PART_7D_IMPLEMENTATION.md). Deviation: Android keeps its historical form; iOS uses a new shared form reusing the same set and timing rules (reasons in §4 there). P-5 deferred (F24-34).

> **Added by owner decision (9 December):** (1) an explicit Gym Now opt-in equipment option for the endless rope machine (F24-20), never implied by "full gym" or "machines"; (2) equipment-dependent load conventions (F24-19): a mixed-equipment exercise must never label barbell weight as per-dumbbell weight. Investigate the smallest safe per-set representation (with F24-16 and the D-2/D-11 codec change) and preserve historical values, PBs and backup compatibility.

**Scope**
1. **Shared form.** Move `HistoricalStrengthWorkoutForm` to `sharedUi/commonMain` (shared
   date/time, IDs and back handling). Android keeps the same route, appearance and every 0.20
   behaviour.
2. **iOS (P-1, P-2):**
   - a "Log a past workout" action in the Strength tab;
   - edit and delete from the strength record;
   - native date picker, confirmations and keyboard Done via the 0.23 host hooks.
3. **Share the PB screens (P-4, P-5):**
   - `StrengthRecordsScreen` and the historical PB entry move to shared UI;
   - iOS routes for PB records and PB history;
   - iOS history detail parity (P-3).
4. **Labels (L-1, L-2):** set-table and form labels show "per side", "per direction", "per
   dumbbell" or "total pulls" from the catalogue conventions.
5. **Resistance (L-3, L-4, if D-2 is approved):**
   - an optional "Band / setting" field on sets for exercises flagged in the catalogue;
   - codec, backup and fixtures as described in the data model section.
6. **Drop sets (E-2, if D-11 is approved):** a drop-set marker that skips the rest timer before
   the dropped set.

**Files:**
- `HistoricalStrengthWorkoutForm.kt` → `sharedUi/.../strength/SharedHistoricalStrengthForm.kt`;
- `StrengthScreens.kt` and `StrengthRecordsScreen.kt` split into shared plus thin hosts;
- `IosRoute.kt`, `IosScreens.kt`, `IosNavigationCoordinator.kt` (new pushed routes only);
- `StrengthSetTable.kt`;
- `StrengthSession.kt`, `StrengthEvidenceJson.kt`, `GymStoredJson`, the backup archive codec
  (only for D-2).

**Dependencies:** 7B.1 (conventions). D-2 and D-11.

**Acceptance**
- The owner's 5 December session, including the plank finisher, is logged on **Android and iOS**
  as a past workout:
  - edited;
  - restarted (draft survives);
  - deleted;
  - restored from backup;
  - with values, conventions and PBs as expected.
- Every preserved 0.20 behaviour passes its existing tests.

**Regression tests**
- All existing historical-form instrumented tests, run against the shared form on Android.
- New iOS XCUI: log, edit and delete a past workout; PB records visible.
- Codec legacy, round-trip and corrupt fixtures (if D-2).
- Backup v-old import.
- `StrengthRecords` unaffected by the resistance field.

**Screenshots:** the form on both platforms (light, dark, 200% / AX sizes); PB screens on iOS; set
table labels.

**CI:** none by default. Focused local tests (shared domain, storage codec and backup fixtures). The Android form move and iOS parity are verified in 7F. If a change genuinely needs earlier device or simulator verification that cannot be done locally, explain why and **ask the owner first**.

**Risks**

| Risk | Mitigation |
|---|---|
| Moving a 920-line form regresses Android | Move first with no behaviour change and its tests green, then add iOS, then the labels |
| Codec change breaks old backups | Legacy fixtures from 0.23 backups; the change is optional and additive |
| Apple CI flakiness (N23-30) | Apple verification runs only in 7F. The 0.23 exception does **not** carry over. Report any infrastructure failure to the owner. |

**Excluded:** generator changes; set-level side tag (E-3) unless approved; hold timer (E-1) unless
approved.

## 7E: application-wide accessibility remediation

> **Status (10 December): implemented** — see [ACCESSIBILITY_RESULTS.md](ACCESSIBILITY_RESULTS.md). Device and simulator checks move to 7F ([7F_RELEASE_CHECKLIST.md](7F_RELEASE_CHECKLIST.md)).

**Scope**
- **Fix A24-01 to A24-08:** labels from conventions (with 7D), corrected art (7B), roles and state
  wording, chart point semantics, and truncation at 200%.
- **Evidence collection:**
  - **iOS:** run `XCUIApplication.performAccessibilityAudit()` (available with the pinned Xcode
    26.6) on the main screens as an automated check, plus Dynamic Type runs at AX sizes in the
    simulator (A24-R1).
  - **Android:** Compose UI tests at font scale 2.0 for the strength screens, plus Accessibility
    Test Framework checks, if the toolkit version in use supports them (to confirm early in 7E).
  - **Emulator:** a scripted TalkBack and VoiceOver walk-through of the free-workout flow (A24-R2),
    as V-level evidence.
- **Contrast:** a check of neutral Material roles in light and dark.

**Files:** the components named in the audit; test files; `docs/strength-mobility-0.24/ACCESSIBILITY_RESULTS.md`.

**Acceptance**
- No outstanding medium finding.
- Every result is labelled S, C, T, V or P.
- Physical-device TalkBack and VoiceOver acceptance is **listed as owner acceptance**, not claimed.

**Risks**

| Risk | Mitigation |
|---|---|
| Simulator Dynamic Type behaviour reveals a Compose Multiplatform limitation | Report it with evidence. Fix in the theme if possible; no shell redesign. |

**Excluded:** visual redesigns, new navigation.

## 7F: final verification, merge and publication

**Scope**
- Version 0.24.0-test1 / 37; `Info.plist` kept in step; artifact names; `docs/RELEASE_0_24_0.md`
  via the template, with `scripts/test-release-notes.py`.
- **The consolidated verification for all of 0.24**, run on the exact final head:
  - full Android API 28/35/36;
  - optimised (R8) Android;
  - Apple shared;
  - iOS UI tests;
  - the unsigned iPhone device build;
  - canonical screenshots, including every 7B.1–7E capture registered in
    `scripts/verify-dream-screenshots.py`.
- Size measured against the estimate.
- The **authentic production-signed pre-publication upgrade from the published 0.23 APK** (35 → 36
  last time, 36 → 37 now), including data preservation (rows, preferences, integrity, foreign
  keys).
- **Owner-approved** squash merge, with an explicit commit message.
- Post-merge main CI; publication; verification of the published files (hash, signature,
  versionCode, update manifest, update offer); handover.

**Acceptance:** as in the 0.23 release record. Every mandatory gate is green, with no carried-over
exception.

**Excluded:** 0.25 work.

---

## Testing and acceptance strategy (summary)

- **Domain first.** Catalogue invariants, search, PB and volume exclusions, and codec fixtures run
  in seconds on the JVM (`:sharedDomain:jvmTest`, `:sharedStorage` tests). These catch most
  catalogue errors before CI.
- **No checkpoint-wide CI.** See [Testing and CI strategy](#testing-and-ci-strategy-owner-amended-9-december).
- **Visual acceptance.** Real renders for every new guide and changed screen, per
  `UI_DESIGN_STANDARDS.md`.
- **Scenario acceptance.** The owner's 5 December session (all 13 items) is the end-to-end
  scenario for 7B.2 (catalogue) and 7D (logging, both platforms).
- **Evidence labels.** S, C, T, V and P throughout. Physical acceptance stays with the owner.

## Decisions requiring owner approval

| ID | Decision | Recommendation |
|---|---|---|
| D-1 | How illustrations are produced (no image tool in this session) | Owner or approved tool generates from Claude-written specs; Claude reviews, packages and records provenance. Compact panels for single-pose holds. |
| D-2 | Add an optional "Band / setting" text field to sets (codec and backup change) | Yes, as short text (at most 20 characters), never used in PBs |
| D-3 | Endless rope pull measurement | Total hand-over-hand pulls (REPS_ONLY), matching "rope pulldowns 20"; duration remains possible as a separate entry later |
| D-4 | Hide five legacy duplicate IDs (history kept, PBs stay per ID) | Yes |
| D-5 | Rename "Thruster" display to "Dumbbell Thruster" (ID unchanged) | Yes |
| D-6 | Elevated vs deficit pistol: one entry with alias | Yes, one entry (`elevated-pistol-squat`) |
| D-7 | Counterbalance pistol logged as reps only (counterweight in notes) | Yes |
| D-8 | Deep squat hold as an alias of Static Squat Hold rather than a new entry | Yes |
| D-9 | Which kneeling stance was used on 5 December; both entries proposed | Confirm |
| D-10 | Add the `NECK` body area; map feet → lower leg, wrists → forearms | Yes |
| D-11 | Drop-set marker in 0.24 | Optional. Not needed for accurate data. |
| D-12 | Split 7B into 7B.1 (no art) and 7B.2 (new entries) | Yes |
| D-13 | `tibialis-raise`: change the measurement to bodyweight reps, or add a bodyweight entry | Change the measurement (history keeps its stored definition) |

Clarifications needed before the related entries are built:

| ID | Question |
|---|---|
| C-1 | Kneeling adductor slide: which movement? |
| C-2 | Upward low-pulley rope pull: what are the mechanics? |
| C-3 | Incline rope pull: one entry for seated and standing incline? |
| C-4 | Plate squat to press: when does the weight reduction happen? |
| C-5 | Hip circles: pelvic circles or hip CARs? |
| C-6 | Toe raises: tibialis (toes up) or calf (heels up)? |
| C-7 | Kneeling thoracic extension: static hold or reps? |
| C-8 | Wall slides vs wall angels: treat as aliases? |

## Testing and CI strategy (owner-amended, 9 December)

This replaces any earlier per-checkpoint CI instruction in this plan or in the 7B.1 brief. It applies
the permanent owner policy in `AGENTS.md`, "Mandatory CI batching". **Later agents must not
reintroduce checkpoint-wide CI runs.**

**Checkpoints 7B.1, 7B.2, 7C, 7D and 7E**

1. Run focused local tests for the files changed. Normally that means:
   - `:sharedDomain:jvmTest`, filtered to the relevant tests where possible;
   - `:sharedStorage:jvmTest` when storage, codecs or backups change;
   - the `:domain` offline suites only where shared strength logic changes;
   - `scripts/ExerciseGuidanceAudit.java` and `scripts/verify-guidance-assets.py` when catalogue,
     guides or art change;
   - `scripts/format-code.py --check`;
   - `scripts/test-dream-screenshots.py` when capture registrations change;
   - `:sharedUi:compileCommonMainKotlinMetadata` when shared UI changes.
2. Add targeted regression tests where shared behaviour is affected: PBs, volume, history,
   programmes, backups and generators.
3. Do not run the whole application test suite repeatedly.
4. Push checkpoint commits and handover documents to draft PR #66 with `[skip ci]` in the head
   commit message. Do not mark the PR ready, because that starts the full matrix.
5. Do not change CI workflows, and do not weaken or skip tests to get a result.
6. Android instrumentation tests, iOS and device builds cannot run in this container (no Android
   SDK, KVM or Xcode). New instrumentation or screenshot tests written in a checkpoint are first
   compiled and run in 7F. Write them carefully against existing patterns in the same file; the
   7B.1 `getOrNull` compile error shows the risk.
7. If a change genuinely needs earlier CI that cannot be done locally, explain why and **ask the
   owner before running it**.

**Part 7F** runs everything once on the final head:
- full Android API 28/35/36;
- optimised Android;
- Apple shared;
- iOS UI tests;
- the device build;
- canonical screenshots;
- formatting and guidance.

It then runs the mandatory pre-merge and publication gates, including the **authentic
production-signed pre-publication upgrade** with data-preservation checks, the owner-approved
merge, post-merge main CI and verification of the published files.

