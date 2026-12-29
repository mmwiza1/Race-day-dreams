# Comprehensive Product Assurance Campaign 001

The whole published app, 0.39.0-test1 / 57, assessed as one product. Commissioned by the owner on 29 December 2026: [the brief, word for word](BRIEF.md). Rules:
[TESTING_AND_ASSURANCE.md](../../TESTING_AND_ASSURANCE.md); modules: [PLAN.md](../PLAN.md).

**Nothing in the app is changed, corrected, merged or published by this campaign.** Findings wait for the owner.

## Checkpoints

The brief calls them 25A to 25J. Release 0.39 also used 25A to 25H; here they always mean the campaign.

| | Checkpoint | State | Evidence |
| --- | --- | --- | --- |
| 25A | Baseline, inventory, plan | In progress | [BASELINE.md](BASELINE.md) |
| 25B | Android | Done | [25B](25B-ANDROID.md) |
| 25C | iPhone and parity | In progress: waiting for Macs |  |
| 25D | Journeys and links | Android done | [25D](25D-JOURNEYS.md) |
| 25E | Coaching | Done | [25E](25E-COACHING.md) |
| 25F | Workout reference library | iPhone rounds left | [25F](25F-REFERENCE_WORKOUTS.md) |
| 25G | Data | Done | [25G](25G-DATA.md) |
| 25H | Architecture, reliability, security, performance | Done | [25H](25H-TECHNICAL.md) |
| 25I | Product, accessibility, artwork, competitors | Done | [25I](25I-PRODUCT.md), [competitors](COMPETITORS.md) |
| 25K | The owner's strength requirements ([brief](BRIEF_SUPPLEMENT.md)) | Done | [25K](25K-STRENGTH-REQUIREMENTS.md) |
| 25J | Report, scores, roadmap | Not started | |

## To resume

1. Branch `audit/campaign-001`, one draft pull request. Push with `[skip ci]`.
2. The first line above that is not finished is next. Walk results are kept by GitHub for 90 days; the run numbers are in [BASELINE.md](BASELINE.md).
3. The baseline is fixed. Do not walk a newer build.
