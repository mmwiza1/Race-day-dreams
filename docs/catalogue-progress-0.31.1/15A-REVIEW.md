# 0.31.1 checkpoint 15A: independent catalogue and artwork review

Reviewed read-only: PR #87 at `70b0785de` and PR #91 at `f3fd492b9`. Neither branch was changed.

## Inventory

| Claim | Checked result |
|---|---|
| 170 illustrations, 6,563,530 bytes | Confirmed; every file is distinct (44 core, 7 variant, 119 functional) |
| 135 new identities | Confirmed: 49 from PR #87, 86 from PR #91; none reuses a production ID |
| 517 definitions projected | Confirmed by arithmetic: production has 382 today |

One new exercise, the dynamic plank leg raise, reuses the published single-leg plank picture, so
134 of the new identities bring their own.

## How the pictures were scored

Every picture was viewed at about 1,000 px wide and again at 328×219, the size of a card on a phone.
Codex's scores were not used. A picture with no defect found starts at 95 (anatomy 24, rendering 19,
consistency 19, mechanics 19, identity 9, composition 5) and loses a point or more for each defect
written in its row. The scores therefore record defects; equal scores do not claim that two pictures
are equally good. Passing needs 90 overall and 80% in every criterion.

The register for all 170 is [artwork-review.tsv](artwork-review.tsv).

| Result | Pictures |
|---|---:|
| Accepted as supplied | 161 |
| Accepted after correction | 8 |
| Rejected | 1 |

## Corrections

[Before and after](artwork-corrections.jpg). The corrections edit the supplied pictures; no image
service was used.

| # | Picture | Defect | Correction |
|---:|---|---|---|
| 91, 95 | Hurdle hops, lateral hurdle hops | Hurdle lay along the direction of travel | Redrawn across it |
| 93, 97 | Lateral hops, burpee over line | Line lay along the direction of travel | Redrawn across it |
| 135 | Seated SkiErg | Three hands | Surplus hand removed; both hands hold a handle |
| 149 | Battle rope power slams | Near rope stopped at the floor | Rope continued along the floor |
| 163 | Suspension sprinter start | Strap crossed the hair and dissolved | Strap passes behind the head to the handle |
| 167 | Landmine thruster | Bar doubled in length between phases | One bar length, each phase with its own pivot |

## Special attention

- **Rotational movements** (112, 117, 132, 168): accepted. The feet, hips and shoulders turn together.
- **Fan bike** (137, 138): accepted. Feet are supported in both.
- **Hang power clean** (170): accepted. Bar on the shoulders, elbows forward, shallow catch.
- **Landmine** (167–169): rotational press accepted, thruster corrected, clean and press rejected.
- **Rope climbing** (160, 161): accepted. Foot clamp and legless pull are both clear.
- **Latest gym additions**: gorilla row, weighted foot-elevated bridge, V-up, side V-up, single-arm
  bench press, standing Arnold press and jumping jacks are accepted. The medicine-ball slam already
  exists; it needs an optional ball weight, which is a 15B change.

## Deferred

- **Landmine clean and press** (`landmine-clean-press`): no acceptable picture. The bar changes length
  in every phase and one pivot is missing. The catalogue therefore grows by 134, to 516.
- **Double-kettlebell clean and swing pictures**: two bells logged under today's one-bell exercises
  would record half the load and mix the two in one record. They need their own identities.

## Decisions for 15B

- Another way to set up an *existing* exercise ships as a picture and instructions on the technique
  screen. It does not become a logging choice: that would relabel sets already recorded without one.
- Codex's functional guides are single paragraphs. They are rewritten to the catalogue's structured
  standard, not copied.
- Codex's source art, sheets and reviews stay on their branches and are not merged or packaged.
