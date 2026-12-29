# Comprehensive Product Assurance Campaign 001

The whole published app, 0.39.0-test1 / 57, assessed as one product. Commissioned by the owner on 29 December 2026: [the brief, word for word](BRIEF.md). Rules:
[TESTING_AND_ASSURANCE.md](../../TESTING_AND_ASSURANCE.md); modules: [PLAN.md](../PLAN.md).

**Nothing in the app is changed, corrected, merged or published by this campaign.** Findings wait for the owner.

## Checkpoints

The brief calls them 25A to 25J. Release 0.39 also used 25A to 25H; here they always mean the campaign.

| | Checkpoint | State | Evidence |
| --- | --- | --- | --- |
| 25A | Baseline, inventory, plan | In progress | [BASELINE.md](BASELINE.md) |
| 25B | Android | Started | |
| 25C | iPhone and parity | Not started | |
| 25D | Journeys and links | Not started | |
| 25E | Coaching | Not started | |
| 25F | Workout reference library | Not started | |
| 25G | Data | Not started | |
| 25H | Architecture, reliability, security, performance | Not started | |
| 25I | Product, accessibility, artwork, competitors | Not started | |
| 25J | Report, scores, roadmap | Not started | |

## To resume

1. Branch `audit/campaign-001`, one draft pull request. Push with `[skip ci]`.
2. The first line above that is not finished is next. Walk results are kept by GitHub for 90 days; the run numbers are in [BASELINE.md](BASELINE.md).
3. The baseline is fixed. Do not walk a newer build.
