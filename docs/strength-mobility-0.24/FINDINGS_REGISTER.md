# 0.24 findings register

Every finding from Part 7A, with its evidence level and proposed checkpoint.

Evidence levels:
- **S:** static source inspection.
- **C:** computed from the catalogue or a JVM dump.
- **T:** automated test.
- **V:** emulator or simulator observation.
- **P:** physical device.

No Part 7A finding has P evidence.

Severity:
- **High:** blocks accurate logging or data integrity.
- **Medium:** misleading data or a real usability barrier.
- **Low:** friction or polish.

## Catalogue and metadata (F24)

| ID | Finding | Severity | Evidence | Source | Checkpoint |
|---|---|---|---|---|---|
| F24-01 | `walking-lunge` is a barbell entry, but its art and guide show bodyweight | Medium | S, C | [Baseline](EXERCISE_CATALOGUE_BASELINE.md) | 7B.1 |
| F24-02 | Equipment metadata is too narrow:<br>• `weighted-plank` lists a plate only (no vest), which matters for the owner's 10 kg vest finisher<br>• `cossack-squat` is barbell + weighted, but its guide is unloaded<br>• several lunge and split-squat entries have no kettlebell alternative | Medium | S, C | Baseline | 7B.1 |
| F24-03 | Guide and identity mismatches:<br>• the `pistol-squat` guide describes an assisted pistol<br>• `tibialis-raise` is weighted, but its guide is a bodyweight wall raise | Medium | S, C | Baseline | 7B.1 / 7B.2 (art) |
| F24-04 | Common names are missing as aliases (for example "Reverse Fly" and "Barbell Forward Lunge"). The "Air Squat" alias is duplicated. Search does not match equipment words. | Low | C | Baseline | 7B.1 (aliases), 7D (E-4) |
| F24-05 | Inconsistent one-off category labels ("Trunk" versus "Core") | Low | C | Baseline | 7B.1 |
| F24-06 | `Mode.BODYWEIGHT` is overloaded. It means "no external kg recorded" and is used for band and conditioning-machine entries. | Low (documentation) | S | Baseline | 7B.1 (document) |
| F24-07 | The load convention is not shown. "Per hand" is hard-coded for only two IDs (`StrengthSetTable.kt:72`, `HistoricalStrengthWorkoutForm.kt:382`). Dumbbell pairs show plain "Load", so a log can be wrong by a factor of 2. | **Medium–High** | S | [Usability](STRENGTH_USABILITY_AND_PARITY.md) | 7B.1 (data), 7D (labels) |
| F24-08 | The per-side or per-direction convention is not shown for 52 existing unilateral entries | **Medium–High** | S, C | Usability | 7B.1, 7D |
| F24-09 | Five legacy duplicate IDs:<br>• `lunge`, `forward-lunge` and `barbell-lunge`<br>• `dumbbell-lunge` and `reverse-lunge`<br>• `row` and `barbell-row`<br>• `calf-raise` and `standing-calf-raise` | Low | C | Baseline | 7B.1 (D-4) |
| F24-10 | The catalogue has no mobility, stretch, activation or balance role. A new stretch would be counted in PBs, volume and muscle workload unless excluded. | Medium (for 7C) | S | [Plan](IMPLEMENTATION_PLAN.md) | 7C |
| F24-11 | Neck has no body area (D-10) | Low | S | Plan | 7C |
| F24-12 | The owner's 5 December session: only 3 of 13 items log cleanly, and the plank finisher only partly (no vest alternative). 9 items need new entries. | Medium | C | [Matrix](EXERCISE_REQUIREMENTS_MATRIX.md) | 7B.2, 7D |

## Status after 7B.1 (code head `43905a0f`, tested head `5653c491`)

| ID | Status |
|---|---|
| F24-01 | **Deferred to 7B.2** with new art. Changing only the metadata would contradict the existing image. |
| F24-02 | **Done:** vest (plank, wall sit) and kettlebell (split squat, reverse and lateral lunge) alternatives. `cossack-squat` is deferred to 7B.2 with art. |
| F24-03 | **Deferred to 7B.2** with art. D-13: the loaded tibialis raise is kept; a bodyweight entry is added in 7C. |
| F24-04 | **Done:** 31 aliases added, duplicate "Air Squat" removed, exact-alias ranking fixed. Equipment words in search stay with 7D (E-4). |
| F24-05 | **Deferred to 7B.2.** A display-only label change, batched with the 7B.2 guide changes to avoid a second CI cycle. |
| F24-06 | **Documented** in [PART_7B_1_IMPLEMENTATION.md](PART_7B_1_IMPLEMENTATION.md) §5. `ExerciseConventions.load()` returns NONE for every non-load profile, whatever the mode. |
| F24-07 / F24-08 | **Data done** (`ExerciseConventions`). Display in 7D, with a per-set marker so old sets stay "as recorded". |
| F24-09 / A24-08 | **Done (D-4):** hidden from new selection; IDs, history, PBs, programmes and drafts preserved. |
| F24-10 | **Policy proposed** for 7C (implementation doc §11). Not implemented. |

## New in 7B.1

| ID | Finding | Severity | Evidence | Checkpoint |
|---|---|---|---|---|
| F24-13 | Stored snapshots were compared by exact equality, name included, in 9 places. Any catalogue rename would silently drop volume, recovery, last-time reuse and programme validation for existing data. | Medium | S, T | **Fixed in 7B.1** (`recognises` / `sameDefinition` plus prior-definition record) |
| F24-14 | Three hidden legacy IDs (`lunge`, `row`, `calf-raise`) estimate e1RM, but their visible twins do not. Users moving to the twin lose e1RM continuity. | Low | S, T | 7D, owner decision: enable e1RM on the twins, or leave as is |
| F24-15 | Gym Now's "machines" equipment group will include `ENDLESS_ROPE_MACHINE` once 7B.2 adds rope entries | Low | S | 7B.2 |
| F24-16 | Historical count and load conventions cannot be determined (they were never shown). No migration is possible. | Medium | S | 7D: per-set or per-session convention marker in the D-2/D-11 codec change |
| F24-17 | Pushing and marking the PR ready within seconds produced one run with the draft payload, so the full matrix did not start. Fixed by re-sending the ready event. | Process | CI runs 48271657012 / 48272143415 | Handover note: wait for the push runs to register before marking ready |
| F24-18 | Kettlebell-only users now receive split squat and reverse/lateral lunge in generated programmes (new alternatives) | Info | T | Intended effect of the kettlebell alternatives |

## Status after 7B.2 (code `3f44e68e`; awaiting artwork)

| ID | 7B.2 status |
|---|---|
| F24-01 | Still open until batch 1 #1 (loaded walking-lunge art). A bodyweight user now has `bodyweight-walking-lunge`, which correctly uses the existing unloaded image. |
| F24-02 (cossack) / F24-03 | Staged with art-dependent corrections; batch 1 spec #3 revised to a barbell cossack (see F24-19). |
| F24-05 | **Done:** Banded Pallof Press category is "Core". |
| F24-15 | **Done:** `ENDLESS_ROPE_MACHINE` is specialist; broad labels ("full gym", "machines", "cables") and the legacy full-gym shortcut never imply it (`SpecialistEquipmentContractTest`). |
| Row 48 | **Done:** lateral band walk placement cue. |

## New in 7B.2

| ID | Finding | Severity | Source | Target |
|---|---|---|---|---|
| F24-19 | `ExerciseConventions.load()` is per exercise: any dumbbell or kettlebell alternative makes the whole ID EACH_IMPLEMENT. Mixed entries such as `split-squat` and `reverse-lunge` (barbell plus the 7B.1 kettlebell alternatives) therefore derive EACH_IMPLEMENT even for barbell sets. Nothing displays or calculates with it yet. | Medium (for 7D) | S | **Scheduled for 7D (owner, 9 Dec):** smallest safe per-set equipment-specific load convention; never label barbell weight as per-dumbbell; preserve history, PBs and backups (with F24-16). No 7B.2 entry mixes barbell and hand-held loads |
| F24-20 | Gym Now has no equipment label for a rope machine, so rope exercises are never offered there (only explicit-checkbox paths can select them). Adding a label changes the stored Settings list. | Low | S | **Scheduled for 7D (owner, 9 Dec):** explicit opt-in rope machine option in Gym Now |
| F24-21 | Batch 1 used two provisional IDs; reconciled to the matrix (`half-kneeling-single-arm-press`, `kettlebell-tandem-around-the-body-pass`) | Info | Docs | Done |
| F24-22 | `FocusedCatalogueAdditions.Entry` supports bodyweight, single-setup, single-role entries only; loaded staged entries need the general catalogue path or an extended `Entry` at integration | Info | S | **Done (I-3):** a generated `CatalogueAdditions024` path carries the 54 entries |

## New in Stages I-2 to I-4 (10 December)

| ID | Finding | Severity | Size | Status |
|---|---|---|---|---|
| F24-01 / F24-02 / F24-03 | Walking-lunge, pistol, Cossack and tibialis corrections | — | — | **Done (I-3):** corrected art, guides and phases integrated; earlier unloaded walking-lunge art kept as `guide_bodyweight_walking_lunge.webp` |
| F24-23 | Legacy coaching `BodyArea` groups are incomplete against the anatomical maps for 202 of 302 exercises (e.g. deadlift coaching primary is glutes + quads; the map shows glutes, hamstrings and lower back primary). Coaching, volume, recovery and substitution use the coaching groups. | Medium | M | Recorded in `legacy-classification-differences.csv`. **Owner decision needed** before any coaching group change (it changes volume, recovery and generated programmes) |
| F24-24 | The 54 new exercises are excluded from Gym Now and the programme generator (`excludedFromAutomaticGeneration`); they remain selectable, searchable, loggable and substitutable | Info | — | Deliberate until issue #65 sets suitability |
| F24-25 | Searching "Thruster" now lists Barbell, Dumbbell and Kettlebell thrusters together (equal rank, alphabetical). The 7B.1 contract that the alias found the old entry first was updated rather than changing shared search ranking | Low | — | Accepted behaviour; revisit only if the owner prefers exact-alias priority |
| F24-26 | `chest-supported-row` is catalogued with equipment "barbell" while its guide describes dumbbells on an incline bench (pre-existing). The I-2 guide covers both | Low | S | Proposed metadata fix in 7D (equipment label only; no history impact) |
| F24-27 | Timed seated and timed standing rope pulls reuse the counted rope-pull images (same movement, different measurement) | Info | — | Intended |
| F24-28 | iOS compile, device TalkBack/VoiceOver of the muscle map and guides, and measured APK size are not verifiable in this container | — | — | 7F |

## New in 7C (10 December)

| ID | Finding | Severity | Size | Status |
|---|---|---|---|---|
| F24-23 (scope) | Not changed in 0.24 (owner, 10 December). Priority candidate for a separate **0.25 strength coaching correctness** workstream: classify which of the differences are genuine coaching defects (deadlift and squat first); primary vs supporting involvement; recovery; volume attribution (no activation percentages or weighting formulas); substitution; Gym Now and generation; running/strength interaction; historical analytics; regression tests with before/after coaching simulations | Medium | M | Deferred to 0.25 |
| F24-29 | Regression from I-3: the running-routine "lunge" illustration resolved through `walking-lunge`, which now shows the barbell image | Medium | S | **Fixed (7C):** routine lunge uses `bodyweight-walking-lunge`; test pins it |
| F24-30 | 49 approved mobility candidates need new artwork; only 9 entries with accurate existing images ship | High (scope) | L | Staged in `7c-staged-mobility.json` with artwork specs; owner decision on artwork production |
| F24-31 | Existing activation entries keep their pre-0.24 roles, because adding purpose roles changes substitution scoring | Info | — | Intended; #65 may opt them in |

## New in 7D (10 December)

| ID | Finding | Severity | Size | Status |
|---|---|---|---|---|
| F24-16 / F24-19 | Count and load conventions | — | — | **Done (7D):** optional per-set `countBasis`/`loadBasis`, stamped on new sets only; older sets unchanged; each/total choice for mixed-equipment exercises |
| F24-20 | Gym Now rope machine | — | — | **Done (7D):** explicit "Endless rope machine" label |
| F24-26 | Chest-supported row label | — | — | **Done (7D):** "dumbbells" (verified against art and guide) |
| F24-32 | PBs for mixed-equipment exercises still compare raw stored kilograms, so a total-barbell set and a per-dumbbell set of one exercise share one PB history | Medium | M | Deferred to the 0.25 coaching correctness workstream (with F24-23); display is now unambiguous |
| F24-33 | The row label change means dumbbell-only programmes may now include `chest-supported-row` (barbell-only may lose it as first choice) | Low | — | Intended consequence of a correct label; listed for 7F release notes |
| F24-34 | iOS still lacks historical (self-reported) PB entry and the full PB history screen (P-5); iOS "Full PB history" opens strength history | Medium | M | Deferred; not in 7D scope as built |
| F24-35 | The iOS past-workout form keeps its draft in memory only | Low | S | Deferred; Android draft protection unchanged |
| F24-36 | iOS sources changed in 7D cannot be compiled here | — | — | 7F gate: iOS compile and `IosNavigationCoordinatorTest` |

## Logging capability (L)

| ID | Capability | Model change | Checkpoint |
|---|---|---|---|
| L-1 | Count convention (per side, per direction, per arm, total pulls) | Catalogue only | 7B.1 data, 7D display |
| L-2 | Load convention (per implement or total) | Catalogue only | 7B.1, 7D |
| L-3 | Band resistance level | Optional set field (D-2), codec and backup | 7D |
| L-4 | Rope machine setting | Same field as L-3 | 7D |
| L-5 | Drop sets / weight reduction | Already loggable as sets. Marker optional (D-11). | 7D (optional) |
| L-6 | Assisted or counterbalance load | D-7 (amended): counterweight goes in the optional D-2 setting field, never read as kg or as a PB. Reps only until then. | 7D |

## Usability enhancements (E)

| ID | Enhancement | Recommendation |
|---|---|---|
| E-1 | Hold timer inside a timed set | Optional; owner choice |
| E-2 | Drop-set and failure markers | Optional (D-11) |
| E-3 | Set-level left/right tag | Defer. Needs a codec change. |
| E-4 | Equipment and body-area words in text search | 7D (small, shared) |

## Android/iOS parity (P)

| ID | Gap (iOS lacks) | Checkpoint |
|---|---|---|
| P-1 | Historical strength workout creation | **Done 7D** (shared form) |
| P-2 | Edit and delete of a saved strength workout | **Done 7D** |
| P-3 | Full history detail parity | Partial 7D (record shows set details) |
| P-4 | PB records screen | **Done 7D** (shared screen) |
| P-5 | Historical PB entry and PB history | Deferred (F24-34) |

## Accessibility (A24)

Full detail is in [ACCESSIBILITY_AUDIT.md](ACCESSIBILITY_AUDIT.md). No confirmed High finding.

| ID | Summary | Severity | Evidence | Checkpoint |
|---|---|---|---|---|
| A24-01 | Load and side conventions missing from set entry labels | Medium | S | **Fixed 7E** (S, T) |
| A24-02 | Illustrations or descriptions that do not match the exercise | Medium | S, C | 7B |
| A24-03 | Disclosure row lacks the button role and expanded state | Low | S | **Fixed 7E** (S) |
| A24-04 | Single-line truncation at 200% text | Medium | S | **Fixed 7E** for set cells (S); 200% captures in 7F |
| A24-05 | Chart points selectable by tap only | Low | S | **Fixed 7E** (point actions) (S) |
| A24-06 | Free-text duration entry | Low | S | Not changed (optional) |
| A24-07 | Search ignores equipment and body-area words | Low | S | **Fixed 7E** (T) |
| A24-08 | Duplicate entries add list noise | Low | C | 7B.1 |
| A24-R1 | **Risk:** iOS Dynamic Type at accessibility sizes has not been verified | Risk | — | Outstanding: 7F simulator (no simulator here) |
| A24-09 | Muscle-map stretch and secondary colours differ by only 1.06–1.07:1 in luminance | Medium | C | **Fixed 7E:** striped stretch regions and swatch |
| A24-R2 | **Risk:** no end-to-end screen-reader workflow evidence | Risk | — | Outstanding: 7F (V), owner (P) |

## Carried forward from 0.23

| ID | Item | Status |
|---|---|---|
| N23-19 | iOS memory comparison with 0.22 | Open; not in 0.24 scope |
| N23-30 | Apple CI reliability (simulator stalls and time limits) | Open technical debt. The 0.23 exception **does not** apply to 0.24. |
| — | Physical acceptance on Android and Apple | Owner |
