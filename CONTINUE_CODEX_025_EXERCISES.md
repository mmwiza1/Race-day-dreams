# 0.25 exercise preparation handover

Parts 8E.1–8E.2 are isolated on `feature/0.25-exercise-preparation`, based on published main
`1f493bc916e2082534b1dcf4470ef1b350785737` (0.24.0-test1 / 37). The draft PR holds development
assets for review and later selective integration in Part 8E.3. Claude's Parts 8A–8D have a
separate branch. Owner approval and those foundations are required before production integration.

Start with [the preparation index](docs/exercise-preparation-0.25/README.md). The authoritative
mobility scope is [F24-30 and the 49 staged entries](docs/strength-mobility-0.24/7c-staged-mobility.json).
Check the current manifest and review register for per-item state. Preserve the established
[artwork workflow](docs/exercise-artwork/reference-library/WORKFLOW.md), including the Bulgarian
split squat reference and the 90/100 weighted review gate.

Draft PR [#68](https://github.com/mmwiza1/Race-day-dreams/pull/68) holds all 64 candidate
profiles and anatomical proposals. Author review passed 59 illustrations: 49 of 49 mobility,
eight of nine Q-Rope and two gym. Scores were 91–94/100 and every criterion cleared its
individual threshold. [Full-size and card-size review](docs/exercise-preparation-0.25/ARTWORK_REVIEW.md)
and the per-image records document each selection, revision and rejection. The 59 optimised
assets total 2,720,142 bytes before packaging. The preparation branch changes no runtime asset.

Four gym candidates need owner confirmation before their guide and artwork can be finalised.
Confirm the medicine ball's placement, the staggered row's loading side and number of dumbbells,
the overhead march implement, and the plyometric combination's order and leg switch.
[Configuration studies and decisions](docs/exercise-preparation-0.25/GYM_CONFIGURATION_REVIEW.md)

The Q-Rope alternating overhead triceps extension needs a reliable three-quarter sequence with
verified rope clearance and elbow path. Its guide draft and rejected thumbnail are evidence only.
The public channel and included exercise booklet were inaccessible. The research report records
the 33 investigated patterns and exactly which clips support the verified techniques.
[Q-Rope research](docs/exercise-preparation-0.25/Q_ROPE_RESEARCH.md)

The next checkpoint is owner visual review. Once the owner approves the relevant exercise
guides and Claude's foundations are ready, use the
[selective transfer plan](docs/exercise-preparation-0.25/INTEGRATION_PLAN.md) for Part 8E.3.
Keep this PR in draft and transfer approved files individually into the primary 0.25 branch.

Run `python3 docs/exercise-preparation-0.25/validate_preparation.py` from the checkout before
any later `[skip ci]` preparation checkpoint. Compare against the original sources and preserve
production paths.
