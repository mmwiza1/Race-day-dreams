# Roadmap from 0.40

Accepted by the owner on 29 December 2026 as the basis for the next cycle. Findings: [FINDINGS.md](FINDINGS.md). The owner's strength requirements: [25K](25K-STRENGTH-REQUIREMENTS.md). 0.41 and later start only when
the owner says so; their final shape is presented at the end of 0.40.

## Releases

| Release | Aim | Findings | Also asked by the owner |
| --- | --- | --- | --- |
| **CI piece, before 0.40** | Build once, then reuse; safer release steps | C1-10 | Reuse of the iPhone test app; `main` protected by the release gate |
| **0.40 Corrections, reliability, use** | Everyday faults gone | **C1-34** and **C1-31** first, then C1-04, 06, 11 to 14, 17 to 19, 21 to 26, 29, 32, 35 to 41 | Exercise library in Settings; Activity Analysis for runs, with a virtual Dream Route; a hard limit on workout length |
| **0.41 Advanced coaching** | Plans that develop, for the athlete's own week | C1-01, 02, 03, 05, 07, 15, 16; with them C1-27, 28, 33, because the same pages change | One coordinated update: phases, measurements, places and equipment, a time for each day, muscles, assisted and weighted bodyweight, ladders and choices, imported gym workouts |
| **0.42 Upkeep** | Things that depend on nobody's plan | C1-08, 09, 20, 30 | |
| **Later: Exercise Wiki** | Why an exercise helps | | One catalogue, more facts about each exercise |

**0.41 in one release or more?** The owner prefers one, with inner checkpoints. The earlier advice here was three releases, so that a change of decisions and a change of stored data never arrive together. That risk is real but can also be met by
checkpoints with their own update tests. The recommendation follows at the end of 0.40.

## The same work by kind

| Kind | Items |
| --- | --- |
| **Critical** | None found |
| **High** | C1-34 (iPhone closes while something reads the screen) |
| **Data and reliability** | C1-31 (lost drafts), C1-35 (full phone), C1-19 and C1-24 (tests), C1-10 (release step), C1-20 (large backups); REL-03 (keep watching) |
| **Coaching** | C1-01 to C1-07, C1-15 to C1-18 |
| **Usability and accessibility** | C1-11 to C1-14, C1-21 to C1-23, C1-25 to C1-29, C1-32, C1-33, C1-36 to C1-41 |
| **Technical debt and artwork** | C1-08, C1-09, C1-30 |
| **Needs a phone** | REL-01, REL-02, and the restore of a full history on iPhone: [checklist](DEVICE_CHECKLIST.md). They do not wait for a release and are the largest gap in what is known |
| **Future functions** | 25K, [OPPORTUNITIES.md](../OPPORTUNITIES.md), INT-01 |

## Decisions of the owner, 29 December 2026

1. 0.40 is a release of corrections, reliability and use, with the additions in the table.
2. Outside build steps are pinned to exact versions, before 0.40.
3. `main` is protected by the release gate, without a second reviewer.
4. The changes to the walk workflow stay.
5. A programme in two places keeps its aim; the main lifts may differ.
