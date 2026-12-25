# Previous versus current audit

| | Technical audit (PR #72) | Interactive review (this PR) |
|---|---|---|
| Build | 0.26.0-test1 / 39 source (merge `3ac6a252`) | Published 0.26.0-test1 / 39 APK (same source), installed on an emulator |
| Method | Source inspection, new domain and storage tests, synthetic journey simulations, prior CI evidence | Hand-driven UI on an Android API 28 emulator (TCG, no KVM), synthetic GPS injection, accessibility-tree inspection, desk research on competitors |
| Features | 89 inventoried; 44 tested by new audit tests, 26 by prior CI, 17 source only, 2 unverified | 100 inventoried (11 added through navigation); 65 executed interactively (3 with synthetic GPS), 13 partially verified, 12 prior evidence only, 10 unverified |
| Findings | 30 PA26: 1 High, 13 Medium, 16 Low | 34 new UX26: 1 High, 7 Medium, 26 Low; PA26 identifiers preserved |
| iOS | CI evidence | Not executed (no simulator); carried forward |

**The production build did not change between the audits.** Score differences come from what each method can see, so they are not improvements or regressions.

## What interaction found that the technical audit could not

- **UX26-001 (High):** strength preparation, the 0.26 headline feature, never renders in a live workout (5 of 5 workouts). The domain engine passes its tests; the screen never receives a plan.
- **UX26-030 / UX26-002:** a live run cannot be discarded, and a saved run cannot be deleted or corrected. An accidental Free run became permanent 0.0 km training data.
- **UX26-032:** saved sets cannot be corrected during a live workout.
- Discoverability and layout problems: entry points below the fold, Done returning to a finished workout, and onboarding progress lost on exit.

## What the technical audit found that interaction cannot easily reproduce

Multi-week coaching behaviour depends on the calendar moving forward, which the emulator's date did not:

- PA26-025: post-race recovery on regeneration.
- PA26-026: marathon phases.
- PA26-027: light-dumbbell progression.
- PA26-029: weekly review wording.

These remain valid from PR #72 evidence and are marked "not reproduced interactively", **not** "resolved".

## Previous finding reproduction

| Status | Findings |
|---|---|
| Reproduced | PA26-001, 003, 007 (UI inspection), 008, 009, 016, 028 (2 of 2 attempts) |
| Partially reproduced | PA26-002 |
| Not reproduced interactively (needs elapsed time) | PA26-025, 026, 027, 029 |
| Blocked | F26-27, F26-28 (preparation never renders, UX26-001) |
| Not applicable (no iOS simulator) | PA26-005, 019, 023 |

The full list is in [FINDINGS_REGISTER.md](FINDINGS_REGISTER.md).

## Journey scores

| Journey | Previous | Interactive | Main reason for the difference |
|---|---|---|---|
| R1 | 80 | 79 | Onboarding loss on exit; treadmill entry hidden |
| R2 | 62 | 65 | Same weaknesses confirmed; error recovery lowest |
| R3 | 72 | 73 | Honest verdict confirmed, but it appears late |
| S1 | 66 | 74 | Coherent equipment-correct session observed |
| S2 | 84 | 76 | No preparation; no live correction |
| S3 | 78 | 78 | Edits propagate correctly |
| B1 | 70 | 76 | Logging is easy; discovery is the weakness |
| B2 | 68 | 75 | Correct statistics and past logging |
| B3 | 62 | 71 | Correct and Delete work; no projects |

See [user-journeys/JOURNEY_COMPARISON.md](user-journeys/JOURNEY_COMPARISON.md).

## Product scores

The 18 areas scored in both audits: previous weighted **75.3**, interactive **73.5**. With the two new areas (visual design, competitive value), the weighted aggregate is **73.8**. See [PRODUCT_QUALITY_SCORECARD.md](PRODUCT_QUALITY_SCORECARD.md).
