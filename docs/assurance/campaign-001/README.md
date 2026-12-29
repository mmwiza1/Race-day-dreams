# Comprehensive Product Assurance Campaign 001

The whole published app, 0.39.0-test1 / 57, assessed as one product. Commissioned by the owner on 29 December 2026: [the brief, word for word](BRIEF.md). Rules:
[TESTING_AND_ASSURANCE.md](../../TESTING_AND_ASSURANCE.md); modules: [PLAN.md](../PLAN.md).

**Nothing in the app is changed, corrected, merged or published by this campaign.** The owner accepted the findings on 29 December 2026 as the basis for the next cycle, with the evidence limits named here.

**Start with the [summary](SUMMARY.md)**, or the whole [report as PDF](REPORT.pdf), [Word](REPORT.docx) or [text](REPORT.md).

## Checkpoints

The brief calls them 25A to 25J. Release 0.39 also used 25A to 25H; here they always mean the campaign. 25K is the owner's later [strength brief](BRIEF_SUPPLEMENT.md).

| | Checkpoint | State | Evidence |
| --- | --- | --- | --- |
| 25A | Baseline, inventory, plan | Done | [Baseline](BASELINE.md), [inventory](25A-INVENTORY.md) |
| 25B | Android | Done | [25B](25B-ANDROID.md) |
| 25C | iPhone and parity | Done, with the gaps named there | [25C](25C-IPHONE.md) |
| 25D | Journeys and links | Done | [25D](25D-JOURNEYS.md) |
| 25E | Coaching | Done | [25E](25E-COACHING.md) |
| 25F | Six real workouts | Done | [25F](25F-REFERENCE_WORKOUTS.md) |
| 25G | Data | Done | [25G](25G-DATA.md) |
| 25H | Architecture, reliability, security, performance | Done | [25H](25H-TECHNICAL.md) |
| 25I | Product, accessibility, artwork, competitors | Done | [25I](25I-PRODUCT.md), [competitors](COMPETITORS.md) |
| 25J | Report, scores, roadmap | Done | [Scores](SCORECARD.md), [roadmap](ROADMAP.md) |
| 25K | The owner's strength requirements | Done | [25K](25K-STRENGTH-REQUIREMENTS.md) |

## Where each deliverable is

| | |
| --- | --- |
| 1 to 4: summary and reports | [SUMMARY](SUMMARY.md), [PDF](REPORT.pdf), [Word](REPORT.docx), [text](REPORT.md) |
| 5: findings for machines | [findings.json](data/findings.json), [findings.csv](data/findings.csv); to read: [FINDINGS](FINDINGS.md) |
| 6: spreadsheet of features, pages and journeys | [CAMPAIGN_WORKBOOK.xlsx](CAMPAIGN_WORKBOOK.xlsx) |
| 7: parity | [parity.csv](data/parity.csv), [25C](25C-IPHONE.md) |
| 8: scores | [SCORECARD](SCORECARD.md), [SCREEN_SCORES](SCREEN_SCORES.md) |
| 9 and 10: pictures | [All, with run and state](data/pictures.csv); [the chosen ones](data/screenshots.csv) in [screenshots](screenshots/) |
| 11: research | [25E](25E-COACHING.md#research), [25K](25K-STRENGTH-REQUIREMENTS.md) |
| 12 and 13: programmes and seasons | [programmes](programmes/), [seasons.tsv](data/seasons.tsv), [season-weeks.tsv](data/season-weeks.tsv) |
| 14 and 15: the six workouts, and the comparison | [Word for word](../REFERENCE_WORKOUTS.md), [25F](25F-REFERENCE_WORKOUTS.md) |
| 16: data and updates | [25G](25G-DATA.md) |
| 17 and 18: technical; do the tests work? | [25H](25H-TECHNICAL.md) |
| 19: phone checklist | [DEVICE_CHECKLIST](DEVICE_CHECKLIST.md) |
| 20: roadmap | [ROADMAP](ROADMAP.md) |
| 21: permanent inventory | [INVENTORY](../INVENTORY.md), [coverage.csv](../coverage.csv) |
| 22: machines and reused evidence | [RESOURCES](RESOURCES.md) |
| 23: handover | Below, and [CONTINUE_CODEX.md](../../../CONTINUE_CODEX.md) |

## To resume

1. The campaign is closed. Pull request #124 was merged by squash; its branch holds raw walk files and must never be merged another way.
2. Every finding has a release, a decision and a condition for closing it: [FINDINGS](FINDINGS.md). Next work: [ROADMAP](ROADMAP.md).
3. Still open: the [phone checklist](DEVICE_CHECKLIST.md), with the full restore on iPhone (I6) and VoiceOver (I7).
4. To build the lists again from downloaded walks, run in this order: `campaign_001.py`, `coverage_001.py`, `scores_001.py`, `findings_001.py`, `final_001.py`, `permanent_001.py`, `report_001.py`, all in `scripts/audit/`. GitHub keeps the walks for 90 days.
