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

## Logging capability (L)

| ID | Capability | Model change | Checkpoint |
|---|---|---|---|
| L-1 | Count convention (per side, per direction, per arm, total pulls) | Catalogue only | 7B.1 data, 7D display |
| L-2 | Load convention (per implement or total) | Catalogue only | 7B.1, 7D |
| L-3 | Band resistance level | Optional set field (D-2), codec and backup | 7D |
| L-4 | Rope machine setting | Same field as L-3 | 7D |
| L-5 | Drop sets / weight reduction | Already loggable as sets. Marker optional (D-11). | 7D (optional) |
| L-6 | Assisted or counterbalance load | Not modelled. Reps only, by design (D-7). | — |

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
| P-1 | Historical strength workout creation | 7D |
| P-2 | Edit and delete of a saved strength workout | 7D |
| P-3 | Full history detail parity | 7D |
| P-4 | PB records screen | 7D |
| P-5 | Historical PB entry and PB history | 7D |

## Accessibility (A24)

Full detail is in [ACCESSIBILITY_AUDIT.md](ACCESSIBILITY_AUDIT.md). No confirmed High finding.

| ID | Summary | Severity | Evidence | Checkpoint |
|---|---|---|---|---|
| A24-01 | Load and side conventions missing from set entry labels | Medium | S | 7D |
| A24-02 | Illustrations or descriptions that do not match the exercise | Medium | S, C | 7B |
| A24-03 | Disclosure row lacks the button role and expanded state | Low | S | 7E |
| A24-04 | Single-line truncation at 200% text | Medium | S | 7E |
| A24-05 | Chart points selectable by tap only | Low | S | 7E |
| A24-06 | Free-text duration entry | Low | S | 7E (optional) |
| A24-07 | Search ignores equipment and body-area words | Low | S | 7D (E-4) |
| A24-08 | Duplicate entries add list noise | Low | C | 7B.1 |
| A24-R1 | **Risk:** iOS Dynamic Type at accessibility sizes has not been verified | Risk | — | 7E (simulator) |
| A24-R2 | **Risk:** no end-to-end screen-reader workflow evidence | Risk | — | 7E (V), owner (P) |

## Carried forward from 0.23

| ID | Item | Status |
|---|---|---|
| N23-19 | iOS memory comparison with 0.22 | Open; not in 0.24 scope |
| N23-30 | Apple CI reliability (simulator stalls and time limits) | Open technical debt. The 0.23 exception **does not** apply to 0.24. |
| — | Physical acceptance on Android and Apple | Owner |
