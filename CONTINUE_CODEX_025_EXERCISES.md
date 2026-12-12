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

Draft PR [#68](https://github.com/mmwiza1/Race-day-dreams/pull/68) contains the investigation,
all candidate manifests and a first visual review of all 49 mobility guides, nine Q-Rope guides
and two gym guides. That review passed 34 mobility, four Q-Rope and two gym candidates. The
[artwork review](docs/exercise-preparation-0.25/ARTWORK_REVIEW.md) contains full and card-size
comparisons. The JSON register records the rejected frames and exact defects. Continue the
targeted corrections and assess them before changing a candidate's status. Four gym entries
retain configuration or sequence decisions. Do not use the related studies as accepted guides.

Run `python3 docs/exercise-preparation-0.25/validate_preparation.py` before pushing the next
`[skip ci]` checkpoint. Compare against the original sources and preserve production paths.
