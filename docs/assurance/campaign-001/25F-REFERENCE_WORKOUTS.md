# 25F. The six gym sessions

**In short:** all six sessions can be built, done, recorded, corrected, repeated and backed up, with exact block lengths. What cannot be written down truthfully is **choice**: an optional exercise, "one or the other", a
warm-up set before a test, or two weights for one exercise. The app's own workout maker writes sensible sessions, but plainer ones: no ladders, no choices, and the main lift rarely leads.

The words of the boards are in [REFERENCE_WORKOUTS.md](../REFERENCE_WORKOUTS.md). They are plans. Nobody's completed sets, weights or rounds are recorded there. The results typed in the tests are invented.

**Photographs.** The sessions were tested from the owner's written description. The nine photographs arrived after the report and are now in the [library](../REFERENCE_WORKOUTS.md#dates-and-pictures). Two names differ on the boards: the glute bridge of 23 December has no raised foot, and the hip thrust of 11 December says *front* foot. Neither changes a block, a length or a result here.

## How it was tested

`ReferenceWorkouts001Test` builds each session with the app's own code on real saved storage. It starts it, records every block, stops one block early, closes and reopens, corrects a set, repeats the session, then backs up and restores.
[Every line of every board](data/reference-lines.tsv) and [the results](data/reference-facts.tsv) are kept.

| Session | Block time | On the board | Personal bests found | Same after restore |
| --- | ---: | ---: | ---: | --- |
| 5 December | 30 min | 28 + 2 | 29 | Yes |
| 11 December | 28.5 min | 5 × 5.5 + 1 | 30 | Yes |
| 21 December | 32 min | 3 × 9 + 3, finisher read as 2 × 30 s of two exercises | 32 | Yes |
| 23 December | 31 min | 31 | 26 | Yes |
| 28 December | 31.5 min | 31.5 | 30 | Yes |
| 29 December | 30 min | 30 | 29 | Yes |

These are block times. Rest between blocks, preparation and cooldown are not on the boards and were not added.

## The sixteen questions

**Yes** native. **Partly** works with a compromise. **No** missing.

| | 5 Dec | 11 Dec | 21 Dec | 23 Dec | 28 Dec | 29 Dec | What is in the way |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 1. Written accurately | Partly | Partly | Partly | **Yes** | Partly | Partly | The lines below |
| 2. Right exercises exist | Partly | Yes | Partly | Yes | Partly | Partly | Three variants missing, one movement unknown |
| 3. Blocks kept | Yes | Yes | Yes | Yes | Yes | Yes | |
| 4. Ranges and ladders | Yes | Yes | Yes | Yes | Yes | Yes | |
| 5. Optional exercise | **No** | – | – | – | – | **No** | Only a whole block can be optional |
| 6. Interchangeable stations | – | – | – | – | – | **No** | One is chosen beforehand, or swapped during the workout |
| 7. Alternative finishers | **No** | **No** | – | – | – | – | Same |
| 8. Each side | Yes | Partly | Partly | Yes | Yes | Yes | "Dead bug 16–20" and "20" become each side. "16 alternating" must be entered as 8 each side |
| 9. Distance, time, weight and repetitions together | Partly | Partly | Yes | Yes | Yes | Yes | Each exercise takes one target. Different exercises in a block may differ |
| 10. Warm-up then retest | – | **No** | – | – | – | – | Kept as a 3, 8 ladder. "Heaviest weight for 8" can only be a note |
| 11. Done with the timers | Yes | Yes | Yes | Yes | Yes | Yes | |
| 12. Unfinished work kept | Yes | Yes | Yes | Yes | Yes | Yes | |
| 13. Save, reopen, correct, repeat | Yes | Yes | Yes | Yes | Yes | Yes | |
| 14. Personal bests and totals | Yes | Yes | Yes | Yes | Yes | Yes | |
| 15. Counts for recovery and coaching | Yes | Yes | Yes | Yes | Yes | Yes | |
| 16. Backup and restore | Yes | Yes | Yes | Yes | Yes | Yes | |

Also missing: an amount without a unit ("6–8" on the air bike, "20" on the rope). That is correct behaviour. The app should not guess a unit, and neither did this test: those lines have no target.

No genuine defect was found in this storage test. Results on real screens are in [the next section](#on-the-screens).

## On the screens

The six sessions, with the invented results, were put into the published app from a backup, then used by hand on Android 15, and looked at again on 9 and 16.

| | Android | iPhone |
| --- | --- | --- |
| All six listed as favourites, every block and exercise readable | Yes, also at the largest text in the dark | Yes. At the largest text in the dark, the three looked at also read well |
| Edit: block lengths, kinds and targets as on the board | Yes | Yes, on the one session opened (R5) |
| Start; clock, targets and next block | Yes | Yes |
| Record a round | Works. **A refused round hides its reason** (C1-32) | The same: a weight left empty is refused, and the reason is at the top of the window (C1-32) |
| App closed in the middle | "Unfinished workout" on Today; the time away is not counted | Offered again under Gym now, marked Recovered; the time away is not counted |
| Read an old session | Complete, but sets first and blocks last (C1-33) | The same (C1-33) |
| Progress | Volume, bests and muscles include them | The page opens; "This week" is empty, as these sessions are older. Longer periods were not opened with these six |

## Exercises checked against the catalogue

| On the board | Catalogue | Result |
| --- | --- | --- |
| Banded kettlebell goblet squat | Kettlebell Goblet Squat; Banded Pause Squat | **Missing**: no band at the knees |
| Three-point row, hand on a chest-height box | Dumbbell Row uses a bench; Chest-Supported Row lies on it | **Missing** |
| Barbell split squat, both feet down | Dumbbell Split Squat; Bulgarian Split Squat | **Missing** |
| Foot-elevated single-leg hip thrust | Double-Elevated Single-Leg Hip Thrust | Present, if the shoulders are also raised |
| Kettlebell tightrope rotation | Kettlebell Tandem-Stance Around-the-Body Pass | Present, found by its other name |
| Adductor sliders | Slider Lateral Lunge | Present, found by its other name |
| Weighted dead bug, weight above the chest | Plate-Weighted Dead Bug | Present |
| Standing Arnold press; kneeling overhead press | Both | Present |
| Q-rope pulldown | Seated Rope Pull; Timed Standing Rope Pull | Present |
| Bird dog row | Bench Bird Dog Row | Present. The owner confirmed the bench |
| Resistance band flutter | Anchored Band Flutter Kick | Not known. Not assumed to be the same |

Three are confirmed missing, and Spartan Rotation waits for a description: [backlog](../MISSING_EXERCISES.md). That is below seven, so nothing is due.

## What the app writes by itself

Compared at 30 minutes, full gym, intermediate athlete, general fitness:

> **The app, 5-minute blocks:** goblet squat, dumbbell row, dead bug · kettlebell sumo deadlift, dumbbell floor press, air bike 60 s · reverse lunge, Arnold press, plank 30 s
>
> **The board, 21 December:** bird dog row, sumo deadlift, dead bug · pause squat, Arnold press, curl · one-arm bench press, reverse lunge, SkiErg 100 m · core · finisher

| | The boards | The app | |
| --- | --- | --- | --- |
| Choice and pairing | Heavy, light and core or cardio together | The same idea | Level |
| Main strength exercise | A barbell lift leads three of six sessions, with a ladder | Dumbbells and kettlebells lead. A barbell leads only when "strength and fitness" is chosen | **Board better** |
| Block length | 5.5, 7, 9 or 14 minutes | 5, 7, 10 or 14 | Level |
| Use of the time | 28 to 32 minutes of work | "Coach's choice" plans 23 of 30 minutes. A block pattern fills 27 to 30 | **Mixed** |
| Balance of movements | Good over a week, not in each session | Squat, hinge, push, pull and trunk in every session | **App better** |
| Strength with conditioning | Slams, swings and rope between lifts | One machine, 60 seconds | Level |
| Variety | New every time | Three sessions in turn | **Board better** |
| Core and stability | Every session | Every session | Level |
| Choice for the athlete | Often | None, except to skip a finisher | **Board better** |
| Progress | Ladders and retests | Repetitions rise, or advice to use more weight. No ladder and no retest | Mixed |
| Recovery | Unknown | Lighter after hard days, and says so | **App better** |
| In a busy gym | Two or three stations a block | The same; an exercise can be swapped | Level |

**By length** (minutes planned): [every session](data/generated-sessions.tsv)

| | 20 | 30 | 45 | 60 | 75 | 90 |
| --- | --- | --- | --- | --- | --- | --- |
| Strength | 3 exercises | 3 and a plank | 4 or 5 | Full | A little short | A little short |
| Conditioning | Two short circuits | Leaves 7 minutes | Good | Good | Good from "coach's choice"; block patterns stop near 50 | The same |

**Over six weeks**, twice a week: three sessions in turn, four visits to each. In circuits repetitions rise from 8–10 to 10–12 on the third visit. In timed blocks the plan stays the same, with advice to use more weight.

The boards are useful examples of format, not proof of better training.

## Worth considering later

1. **"Optional" and "one of these" for an exercise inside a block.** It answers four of the six sessions and is the most useful single change.
2. A ladder on the first strength exercise when the workout maker writes a longer block.
3. A test set: "warm up, then your heaviest weight for 8".
4. A number of rounds to beat, shown from the last visit.
