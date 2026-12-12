# 0.24 Part 7A: investigation, competitive audit and implementation planning

**Release:** 0.24 (MAJOR). **Checkpoint:** 7A, investigation and documentation only.

| Item | Value |
|---|---|
| Branch and PR | `feature/0.24-strength-mobility` (draft PR #66), from `main` at `524a3357` (the published 0.23.0-test1 / 36) |
| Production code | **Unchanged.** No source, version, CI or asset change. |
| Main and published release | Unchanged |

## Documents

| Document | Contents |
|---|---|
| [EXERCISE_CATALOGUE_BASELINE.md](EXERCISE_CATALOGUE_BASELINE.md) and [CSV](exercise-catalogue-baseline.csv) | Exact catalogue, distributions, platforms, sources of truth, duplicates, metadata errors |
| [EXERCISE_REQUIREMENTS_MATRIX.md](EXERCISE_REQUIREMENTS_MATRIX.md) and [CSV](exercise-requirements-matrix.csv) | All issue #61 candidates (156 rows), classification, proposed names, IDs, metadata, checkpoint; the 5 December scenario |
| [COMPETITIVE_STRENGTH_AUDIT.md](COMPETITIVE_STRENGTH_AUDIT.md) | Hevy, Strong, JEFIT, Fitbod and others, with dated sources |
| [STRENGTH_USABILITY_AND_PARITY.md](STRENGTH_USABILITY_AND_PARITY.md) | Strength flows, defects versus gaps, Android/iOS parity matrix |
| [ACCESSIBILITY_AUDIT.md](ACCESSIBILITY_AUDIT.md) | App-wide accessibility audit by severity and evidence level |
| [IMPLEMENTATION_PLAN.md](IMPLEMENTATION_PLAN.md) | Data model assessment, art strategy, size estimate, plans for 7B.1, 7B.2 and 7C–7F, decisions |
| [FINDINGS_REGISTER.md](FINDINGS_REGISTER.md) | Every finding with evidence and checkpoint |
| [PART_7B_1_IMPLEMENTATION.md](PART_7B_1_IMPLEMENTATION.md) | **7B.1 (added later):** catalogue corrections, aliases, conventions, legacy hiding, evidence, the 7C eligibility policy and illustration batch 1 |
| [PART_7B_2_IMPLEMENTATION.md](PART_7B_2_IMPLEMENTATION.md) | **7B.2 (added later, awaiting artwork):** specialist equipment safeguard, two art-ready entries, staged definitions ([JSON](7b2-staged-definitions.json)) and [illustration specs](ILLUSTRATION_SPECS_7B2.md) |

## Method

- **Catalogue.** The figures were computed by temporarily dumping the real `ExerciseCatalog`,
  `ExerciseMetadataCatalog` and guide catalogue from JVM tests. These tests were removed before
  commit. Keyword search was used only to locate code.
- **Issue #61.** Read in full, with every comment. Issue #65 was read for scope boundaries.
- **Rope-pull reference.** The selectfitness.com reference could not be fetched (the session's
  network policy returned 403). Mechanics were checked against search-indexed summaries of the
  guide and manufacturer pages, and recorded as such.
- **Competitors.** Facts come from search-indexed public pages, dated December 2026. Marketing
  claims are labelled as claims.
- **Evidence levels:** S (source), C (computed), T (test), V (simulator), P (physical).
  - No V or P accessibility evidence was produced in 7A.
  - No emulator can run in this container.

## Headline results

**Catalogue today**
- 246 unique IDs, all displayed, with 172 aliases on 92 entries.
- The same shared catalogue serves Android and iOS, with no platform-specific entries.

**Issue #61 requirements (156 rows)**

| Classification | Rows |
|---|---|
| Already supported | 21 |
| Alias required | 18 |
| Correction | 5 primary, +13 as secondary flags |
| **New** | **106** |
| Clarify | 4 |
| Not recommended | 2 |

- **Projected catalogue:** 352 IDs (353 if the kneeling adductor slide is confirmed), and 347
  displayed if the five legacy duplicates are hidden.
- **Mobility:** 60 identities (55 new and 5 existing), covering every requested region.

**Data model**
- No SQL schema change is needed.
- Catalogue-only additions: four roles, the `NECK` area, equipment values, count and load
  conventions, and a legacy-duplicate map.
- One optional set field (band or setting) needs a codec and backup change, which is an owner
  decision.

**Art and size**
- 96 new images.
- The art needs an owner decision on production (D-1), because this session cannot generate
  images.
- Size estimate: about +3.4 MB (APK about 26.4 MB).

**Strength and parity**
- **Defects:**
  - the load convention is not shown (F24-07);
  - the per-side convention is not shown (F24-08);
  - catalogue metadata errors (F24-01 to F24-03).
- **iOS parity gaps:**
  - historical workout entry (P-1);
  - editing and deleting a saved workout (P-2);
  - history detail (P-3);
  - the PB records screen (P-4);
  - historical PB entry (P-5).

**Accessibility**
- No confirmed High finding.
- **Medium:** A24-01, A24-02, A24-04.
- **Low:** A24-03 and A24-05 to A24-08.
- Two verification risks: iOS Dynamic Type and the screen-reader workflow.

## Next authorised action

None. 7A stops here for owner review. 7B (or 7B.1 if D-12 is accepted) starts only after explicit
approval, with the decisions in the
[implementation plan](IMPLEMENTATION_PLAN.md#decisions-requiring-owner-approval).
