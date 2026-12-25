# Conditioning assurance after 0.34 (0.34.1)

Question: is conditioning a reliable base for HYROX work? **Yes, with the changes below and the phone checks still open.** This was a focused review,
not an audit of the whole app.

## Findings

| # | Finding | Class | Result |
|---|---|---|---|
| 1 | A timed or AMRAP block stopped early could be saved as "Completed", so it could count as a best | Confirmed defect | Fixed: saved as partly done |
| 2 | Part of a round could not be entered when a timed block ended | Confirmed defect | Fixed |
| 3 | A round removed after hard workouts never came back | Confirmed defect | Fixed: returns one at a time |
| 4 | 1,478 of 24,192 requests were refused although all could be met | Confirmed defect | Fixed: none refused |
| 5 | Runners who ran often never progressed in the gym | Confirmed defect | Fixed: exercises that spare the legs progress |
| 6 | Self-paced timed blocks could be built by hand but not suggested by Gym Now | Coaching improvement | Added, four patterns |
| 7 | The same workout came back every time | Coaching improvement | Three versions take turns |
| 8 | Prone swimmers were chosen although a row was possible | Coaching improvement | Fixed |
| 9 | One hour of "Strength and fitness" had a thin strength part | Coaching improvement | About 30 min instead of 20 |
| 10 | Nothing said when to add weight, or that the goal lift was missing today | Coaching improvement | Notes added |
| 11 | One long workout could use goblet squats with a dumbbell and again with a kettlebell | Coaching improvement | Uses another squat |
| 12 | A round done as planned took two taps and a form | Usability | One tap, and the values are shown first |
| 13 | "Active time" was the time of the whole workout | Usability | Now "Workout time", with an explanation |
| 14 | Preparation panel stood out during training | Usability | One plain line once training starts |
| 15 | Ready-made structures filled the builder | Usability | Closed until opened |
| 16 | The bar showing planned time had no labels | Usability | Names and times below it |
| 17 | Large text squeezed the title beside the clock; the clock could wrap | Usability | Title and clock are stacked; the clock stays on one line |
| 18 | Suggested blocks showed "1 × 8–10, sets × reps" although the exercise returns every round | Usability | "8–10 reps, each round" |
| 19 | Double counting, invented results, lost part rounds, unfair bests, strength totals raised by conditioning | No issue found | Tests added |
| 20 | Sound, vibration, screen readers, battery and gym use on a real phone | Physical-device check | Open, see `TEST_BUILD.md` |

## Real storage

**The 0.33 defect.** An active strength goal asked storage for 100 recent workouts. Storage allowed 20 and refused. The tests used a stand-in without
that limit, so they passed. 0.34 fixed it: both sides share `RECENT_LIMIT`.

`CriticalJourneysTest` now runs these journeys on every build with the shipped schema, repositories and limits. Only the clock and ids are replaced:

| Journey | Checked |
|---|---|
| Active goal and programme | 120 past workouts; the draft is stored and includes the goal lift |
| Active goal and Gym Now | 120 past workouts; strength, conditioning and every timed pattern |
| Timed workout | Suggest, start, record, count only, part round, pause, stop early, finish |
| Reopen and correct | Rounds changed in the history form; the plan and other blocks stay the same |
| Template and best | Saved, reused and repeated; a better result is recognised and a shortened one is not |
| Backup and restore | Into a new installation; workouts, blocks and goals are equal |

**Would it catch the old defect?** The mismatch was put back for one run. Three of the four tests failed with the error athletes saw. It was then removed.

`Conditioning034ScreenTest` covers the same path on the real Android screens. The rule is now permanent: see `AGENTS.md`, "Real-storage journeys".

## Timed sessions

Choose them in Gym Now under "Blocks and finisher". Rules: section 6 of [the policy](18A-RESEARCH-AND-POLICY.md). Examples with a full gym:

#### Intermediate, 45 min, Five 5-minute blocks and a finisher

Full-body circuit, about 43 of 45 min

- **Block 1** · 5 min of work at your pace: Goblet Squat 8–10; Dumbbell Row 6–8; Dead Bug 6–8
- **Block 2** · 5 min of work at your pace: Kettlebell Sumo Deadlift 8–10; Dumbbell Floor Press 8–10; Air Bike 60 s
- **Block 3** · 5 min of work at your pace: Reverse Lunge 6–8; Standing Dumbbell Arnold Press 8–10; Plank 30 s
- **Block 4** · 5 min of work at your pace: Cable Pull-Through 8–10; Bird Dog 6–8; Seated Cable Row 8–10
- **Block 5** · 5 min of work at your pace: Sandbag Front Squat 8–10; Tall-Kneeling Overhead Press 8–10; Side Plank 15 s
- **Finisher** · 3 min of work at your pace: Heel-Touch Crunch 6–8; Rowing machine 60 s

#### Intermediate, 45 min, Three 10-minute blocks and a finisher

Full-body circuit, about 44 of 45 min

- **Block 1** · 10 min of work at your pace: Goblet Squat 8–10; Dumbbell Row 6–8; Dead Bug 6–8
- **Block 2** · 10 min of work at your pace: Kettlebell Sumo Deadlift 8–10; Dumbbell Floor Press 8–10; Air Bike 60 s
- **Block 3** · 10 min of work at your pace: Reverse Lunge 6–8; Standing Dumbbell Arnold Press 8–10; Plank 30 s
- **Finisher** · 3 min of work at your pace: Bird Dog 6–8; Rowing machine 60 s

#### Intermediate, 45 min, Two 14-minute blocks and a finisher

Full-body circuit, about 45 of 45 min

- **Block 1** · 14 min of work at your pace: Goblet Squat 8–10; Dumbbell Row 6–8; Dead Bug 6–8
- **Block 2** · 14 min of work at your pace: Kettlebell Sumo Deadlift 8–10; Dumbbell Floor Press 8–10; Air Bike 60 s
- **Finisher** · 3 min of work at your pace: Plank 30 s; Rowing machine 60 s

#### Intermediate, 45 min, 14, 7, 7 and 3 minutes and a finisher

Full-body circuit, about 44 of 45 min

- **Block 1** · 14 min of work at your pace: Goblet Squat 8–10; Dumbbell Row 6–8; Dead Bug 6–8
- **Block 2** · 7 min of work at your pace: Kettlebell Sumo Deadlift 8–10; Dumbbell Floor Press 8–10; Air Bike 60 s
- **Block 3** · 7 min of work at your pace: Reverse Lunge 6–8; Standing Dumbbell Arnold Press 8–10; Plank 30 s
- **Block 4** · 3 min of work at your pace: Cable Pull-Through 8–10; Bird Dog 6–8; Seated Cable Row 8–10
- _The finisher is left out so the blocks fit._

#### Intermediate, 60 min, Five 5-minute blocks and a finisher

Full-body circuit, about 53 of 60 min

- **Block 1** · 5 min of work at your pace: Goblet Squat 8–10; Dumbbell Row 6–8; Dead Bug 6–8
- **Block 2** · 5 min of work at your pace: Kettlebell Sumo Deadlift 8–10; Dumbbell Floor Press 8–10; Air Bike 60 s
- **Block 3** · 5 min of work at your pace: Reverse Lunge 6–8; Standing Dumbbell Arnold Press 8–10; Plank 30 s
- **Block 4** · 5 min of work at your pace: Cable Pull-Through 8–10; Bird Dog 6–8; Seated Cable Row 8–10
- **Block 5** · 5 min of work at your pace: Sandbag Front Squat 8–10; Tall-Kneeling Overhead Press 8–10; Side Plank 15 s
- **Finisher** · 5 min of work at your pace: Heel-Touch Crunch 6–8; Rowing machine 60 s
- _About 7 minutes are left over. This is enough conditioning for one session; use the time to rest longer, or finish early._

#### Intermediate, 60 min, Three 10-minute blocks and a finisher

Full-body circuit, about 54 of 60 min

- **Block 1** · 10 min of work at your pace: Goblet Squat 8–10; Dumbbell Row 6–8; Dead Bug 6–8
- **Block 2** · 10 min of work at your pace: Kettlebell Sumo Deadlift 8–10; Dumbbell Floor Press 8–10; Air Bike 60 s
- **Block 3** · 10 min of work at your pace: Reverse Lunge 6–8; Standing Dumbbell Arnold Press 8–10; Plank 30 s
- **Finisher** · 5 min of work at your pace: Bird Dog 6–8; Rowing machine 60 s
- _About 6 minutes are left over. This is enough conditioning for one session; use the time to rest longer, or finish early._

#### Intermediate, 60 min, Two 14-minute blocks and a finisher

Full-body circuit, about 50 of 60 min

- **Block 1** · 14 min of work at your pace: Goblet Squat 8–10; Dumbbell Row 6–8; Dead Bug 6–8
- **Block 2** · 14 min of work at your pace: Kettlebell Sumo Deadlift 8–10; Dumbbell Floor Press 8–10; Air Bike 60 s
- **Finisher** · 5 min of work at your pace: Plank 30 s; Rowing machine 60 s
- _About 10 minutes are left over. This is enough conditioning for one session; use the time to rest longer, or finish early._

#### Intermediate, 60 min, 14, 7, 7 and 3 minutes and a finisher

Full-body circuit, about 57 of 60 min

- **Block 1** · 14 min of work at your pace: Goblet Squat 8–10; Dumbbell Row 6–8; Dead Bug 6–8
- **Block 2** · 7 min of work at your pace: Kettlebell Sumo Deadlift 8–10; Dumbbell Floor Press 8–10; Air Bike 60 s
- **Block 3** · 7 min of work at your pace: Reverse Lunge 6–8; Standing Dumbbell Arnold Press 8–10; Plank 30 s
- **Block 4** · 3 min of work at your pace: Cable Pull-Through 8–10; Bird Dog 6–8; Seated Cable Row 8–10
- **Finisher** · 5 min of work at your pace: Side Plank 15 s; Rowing machine 60 s

A 45-minute session fits 14, 7, 7 and 3 minutes only without a finisher. The app says so.

## Twelve weeks

Every workout: [TWELVE_WEEKS_0_34_1.md](TWELVE_WEEKS_0_34_1.md). 33 workouts each.

| Athlete | Same workout twice in a row | Stations that return next time | Conditioning exercises used | Work a session |
|---|---|---|---|---|
| General fitness | 10 → 0 | 56% → 17% | 9 → 19 | 9–17 min |
| Muscular endurance | 10 → 0 | 88% → 18% | 9 → 17 | 10–21 min |
| Running first | 0 → 0 | 64% → 26% | 14 → 19 | 11–20 min |
| Active bench press goal | 10 → 0 | 93% → 27% | 5 → 12 | 9–11 min |
| Beginner, dumbbells only | 10 → 0 | 88% → 27% | 9 → 16 | 10–18 min |

- **Balance:** each full workout has a squat or lunge, a hinge, a push and, where equipment allows, a pull. Two grip-heavy stations never meet.
- **Goal:** the bench press is in 33 of 33 workouts, as strength sets.
- **Progress:** repetitions rise first. After week 8 is cut short, each version loses one round and gets it back after a good workout.
- **Running:** legs are spared near demanding runs, while upper body and trunk still progress.
- **Finishers** appear only when asked for.

**Still average coaching, and accepted for now:**

- Each version returns about once a week, so repetitions rise slowly.
- With a bench goal, all three weekly workouts include bench press. The goal rules set the load; they do not vary the exercise.
- Beginners with only dumbbells have few pulling exercises.
- After an hour of timed blocks, 3 to 10 minutes can be left over. The app does not fill them.

## Short requests

| Refused in 0.34.0 | Requests | Possible? | Now |
|---|---|---|---|
| Three blocks and a finisher in 20 min | 1,440 | Yes. Two-minute changes and the finisher were the only obstacle | One-minute changes, then no finisher, then fewer blocks, with a note |
| Easy movement as a circuit, three blocks in 20 min | 38 | Yes. Only two whole rounds did not fit | The block is timed |

Preparation, cooldown, work limits and rest inside blocks were not reduced to accept these. Example: 20 minutes with dumbbells gives three 3-minute blocks and
a 3-minute finisher.

## Time and results

| Time | Meaning |
|---|---|
| Workout time | From start to finish without pauses |
| Block time planned | The length asked for |
| Block time done | Time on the clock from starting to ending the block, with the rest inside it |
| Measured effort | Only sets recorded with a time, and answered intervals |
| Rest | Known only for answered intervals |
| Paused | Not counted anywhere |
| Unknown | The rest of a block. The app does not call it work |

**13:45 and 13:40.** Not double counting. The extra 5 seconds passed before and between blocks. The label "Active time" was wrong and has changed. The
summary now explains where the time went.

- A round that is only counted saves no repetitions or weights.
- "Round done" saves the values shown on the screen, and only when every weight is known.
- Conditioning sets are left out of strength totals, records and starting weights.
- Bests compare the same block with the same exercises, targets and weights. A block stopped early is never a best.
- For a finished workout, recovery uses recorded sets, counted rounds and the effort given. An estimate of a timed block is used only for a
  workout still planned, never for one that is done.

## Open technical question

During the first emulator run (Android 9, busy computer) the app process crashed once while a Gym Now test screen was closing, inside the Compose
library. The error that came first was not captured. The same build then passed 4 full runs, and the final build passed 4 more with
error capture on, two of them under load. No cause was found, so this is **not fixed, only not seen again**. As a precaution the preparation panel no longer leaves
its layout early. If it returns, look for the first exception, not the one from closing the screen.

## Screenshots

New or changed in `screenshots/`: 01 structures closed until opened, 02 and 05 labelled time, 11 one-tap round, 14 and 53 large text, 15 and 16 summary,
32 to 34 per-round targets, 50 and 51 timed blocks in Gym Now, 52 and 54 a live timed block.

## Ready for HYROX?

**Yes for the structure:** one workout store, one clock, blocks with whole and part rounds, machine distances and times, loads per set, repeatable
benchmarks, and coaching that protects runs.

**HYROX still needs its own work:** runs and stations in one timed event, race order and standards, sled loads by category, and research on pacing.
None of it was started.
