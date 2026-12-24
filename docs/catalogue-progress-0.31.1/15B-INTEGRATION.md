# 0.31.1 checkpoint 15B: catalogue integration and coaching

## What changed

| Item | Result |
| --- | --- |
| Built-in exercises | 382 → **516** (134 new, appended; no identity renamed or removed) |
| New pictures packaged | 164 (6,228,906 bytes): 133 for new exercises, 30 technique variations, 1 logging configuration |
| Reused picture | `dynamic-plank-leg-raise` uses the matching single-leg plank picture |
| Approved for automatic coaching | 21 |
| Available for manual use only | 113, each with a recorded reason (`GenerationReview0311`) |
| Conditioning drills outside strength figures | 23 (`CatalogueAdditions0311.conditioningOnly`) |
| Extra search names on existing exercises | 22 names on 18 exercises |

Every new exercise has an overview, equipment, starting position, at least three steps, two or more
cues and mistakes, breathing, muscles, difficulty, counting and weight rules, alternatives and a
picture. The 85 functional guides were rewritten in full; the supplied text was too brief.

## Decisions

- **Technique variations are guidance, not logging choices.** Thirty other set-ups of an exercise
  (for example a step-back burpee) appear under "Other ways to do it" on Android and iPhone. A set
  is still recorded exactly as before, so history and personal bests are not split.
- **Kettlebell clean and jerk** is the one addition where a set records the equipment (one or two
  bells), because the weight means something different.
- **Medicine-ball slam** can now record the ball's weight. It is optional. Repetitions logged
  before, and new sets without a weight, share one history. Weighted sets have their own.
- **No novelty bias.** Selection still uses the curated lists first, then catalogue order, so
  additions fill gaps only.
- **Beginners** never receive the pike push-up as a fallback (`neverABeginnerFallback`).
- **Preparation:** the step jack and jumping jack can be swapped in for the march and high knees,
  and an exercise bike is offered when there is no rower or air bike.

## Deferred

| Item | Why |
| --- | --- |
| Landmine clean and press | Picture rejected in 15A |
| Double-kettlebell clean and swing pictures (124, 125) | These exercises record one bell; showing two would halve the recorded load |
| Sandbag reverse lunge, lateral lunge and step-up pictures (74, 75, 81) | These exercises record each dumbbell; one sandbag would be counted twice |
| Long cycle, alternating snatch circuits, repeated-jump sets | Need multi-metric or circuit logging (0.34) |

## Before and after coaching simulation

`Catalogue0311SimulationTest` generates 1,080 sessions: four athlete profiles, six equipment
choices, 2 to 4 days a week and 20 to 75 minutes. The recorded output is in
`simulation-before.tsv` and `simulation-after.tsv`.

| Measure | Before | After |
| --- | --- | --- |
| Sessions including a row or pull-up | 390 | **528** |
| Kettlebells only: sessions including a pull | 0 of 180 | **138 of 180** |
| Sessions filling under 75% of the time asked for | 267 | **226** |
| Sessions over 110% of the time asked for | 0 | 0 |
| Average movement patterns a session | 4.94 | **5.09** |
| Median share of the time filled | 0.92 | 0.93 |
| Full-gym and dumbbell-only sessions changed | | **0 of 360** |

346 sessions changed, nearly all for kettlebells, bands or bodyweight. The separate 0.25 coaching
baseline, which also covers returners, limited recovery, running-first and progression, changed in
one scenario only: bodyweight training gained an overhead press.

**A cost to know about.** With one kettlebell, more beginner slots use a movement above beginner
level (64, was 29), because the one-arm row is rated intermediate and nothing easier pulls. The app
already tells the person when this happens. Some 20 and 30 minute sessions fill 5 to 8 points less
of the time, because one-sided work replaces a shorter two-sided exercise.

There is no separate bouldering goal in the generator. Climbers use the same settings, so their
sessions are covered by the general and running-first profiles.

## Validation

- Shared domain: 1,020 tests passed. Storage, shared UI and health: 939 passed.
- iPhone sources type-checked off device; the native suite runs in 15F.
- Android test sources compiled; device tests run in 15F.
- Artwork provenance: 541 assets verified.
