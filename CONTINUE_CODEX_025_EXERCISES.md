# 0.25 exercise preparation handover

Parts 8E.1–8E.2 are isolated on `feature/0.25-exercise-preparation` in draft
[PR #68](https://github.com/mmwiza1/Race-day-dreams/pull/68), based on published main
`1f493bc916e2082534b1dcf4470ef1b350785737` (0.24.0-test1 / 37). Claude's Parts 8A–8D
use a separate branch. Owner approval and those foundations are required for any production
integration. The [preparation index](docs/exercise-preparation-0.25/README.md) links all assets.

The original 59 illustrations were preserved. The gym expansion considered 12 variations
and prepared five catalogue proposals: chest-held Medicine Ball Dead Bug, standing single-arm
and bilateral staggered dumbbell rows, Overhead March, and Jump Squat to Alternating Jump Lunge.
Overhead March has five equipment configurations and corresponding guide sections and
illustrations. The [gym manifest](docs/exercise-preparation-0.25/gym-candidates.json) records
proposed IDs, mappings, guide and art references, eligibility limits, equipment quantities and
logging basis. The gym expansion added nine illustrations. The complete 8E.2 package contains
68 author-reviewed optimised assets totalling 3,086,176 bytes before packaging. Visual owner
approval is pending. [Full-size and 328 × 219 review](docs/exercise-preparation-0.25/ARTWORK_REVIEW.md)

Two medicine-ball variants remain evidence-blocked. The opposing hand-to-knee press needs a
demonstration with a medicine ball showing stable contact and which limbs move. The moving-arm
version needs a verified grip and any transfer shown continuously. One lunge after each squat
jump remains a programming option with existing entries. The verified combination candidate
instead uses one parallel landing and two opposite-lead split landings.
[Gym variation evidence](docs/exercise-preparation-0.25/GYM_CONFIGURATION_REVIEW.md)

The Q-Rope alternating overhead triceps extension is still blocked after rechecking the
manufacturer comparison, seven additional embedded media URLs and both storefront searches.
A continuous side and three-quarter view or verified manufacturer instructions must resolve
the mount, rope clearance, elbow path and hand transfers. Keep the existing eight reviewed
Q-Rope assets, along with the 49 deferred mobility illustrations, as tracked.
[Q-Rope research](docs/exercise-preparation-0.25/Q_ROPE_RESEARCH.md)

Next checkpoint is owner visual approval. After that and confirmation of Parts 8A–8D, consult
the [selective transfer plan](docs/exercise-preparation-0.25/INTEGRATION_PLAN.md). Preserve
the existing exercise IDs, and explicitly validate the Overhead March equipment and history
contract before selection. Keep PR #68 in draft and transfer accepted definitions individually.

Run `python3 docs/exercise-preparation-0.25/validate_preparation.py` from the checkout before
any later preparation checkpoint. Push preparation work with `[skip ci]`.
