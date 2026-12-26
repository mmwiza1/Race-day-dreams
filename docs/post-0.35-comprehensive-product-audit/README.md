# Post-0.35 product audit

Audit of the published 0.35.0-test1 / 52. Documents and audit tools only: no app code is changed, nothing is fixed,
merged or published. Start with [BASELINE_AND_HISTORY.md](BASELINE_AND_HISTORY.md).

| Checkpoint | State |
| --- | --- |
| 20A Baseline and inventories | Done: [INVENTORY.md](INVENTORY.md), [SYNTHETIC_ATHLETES.md](SYNTHETIC_ATHLETES.md), [COVERAGE.md](COVERAGE.md) |
| 20B Navigation and journeys | In progress |
| 20C Function, integration, catalogue | Next |
| 20D Screens, forms, accessibility | |
| 20E Coaching | |
| 20F Architecture, data, performance, security, release | |
| 20G Competitors | |
| 20H Report, scorecards, roadmap | |

## Continuing

Branch `audit/post-0.35-product-audit`. The inventory lives in `scripts/audit/inventory.py`, evidence in
`data/evidence.json`; `python3 scripts/audit/coverage.py` rebuilds every table from them. `scripts/audit/drive.py`
operates the emulator. Never edit a generated file by hand.
