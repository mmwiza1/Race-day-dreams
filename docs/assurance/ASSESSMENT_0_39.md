# Assessment after five versions: 0.39.0-test1

29 December 2026. Required by [WHEN_TO_RECOMMEND.md](WHEN_TO_RECOMMEND.md). **Nothing has been started. The owner decides.**

## Recommendation

**Yes: begin a full campaign, on the published 0.39.0-test1 / 57, before any new feature.** Keep that version fixed while it runs. Corrections go into 0.40.

- Five versions changed 42 of 51 features. Each was checked by itself; nobody has walked them together since 0.35.0.
- Four early signs are met: the planner, storage and compiler were replaced; coaching changed for several sports; most pages changed since their last walk; and two full runs in a row found real faults.
- 0.39 adds no features, so it is a still point to measure from.

## What is missing

From [INVENTORY.md](INVENTORY.md), checked against the app for 0.39: **51 features, 150 pages, 28 journeys.** 0.39 added and removed no page an athlete can reach.

| Gap | Size |
| --- | --- |
| Pages never walked on at least one platform | 31 |
| Pages changed since their last walk | 102 |
| Journeys not finished on both platforms | 14 |
| Results from a real phone since 0.26.1 | None in the documents |
| TalkBack and VoiceOver heard by a person | Never |

## Concerns carried forward

| Concern | What is known | What the campaign should do |
| --- | --- | --- |
| Rest days | Someone who chooses seven training days still gets seven: 9 full rest days in 26 example weeks, unless they accept the offer | Judge whether one note is enough |
| Strength first | 19 heavy leg days before a hard run remain in the example season, by the athlete's choice and pointed out | Judge the wording and the choice |
| HYROX after a race | Running inside sessions starts again at 800 m after the last half marathon | Compare with a gentler restart. Research gives no best answer |
| Hybrid coaching as a whole | Simulated seasons only | Three half marathons and a HYROX, with a strength goal, on screen on both platforms |
| ACC-03 and UX-12 | Covered by tests. The finished restore was seen on Android in 0.39, the message during it was not | See and hear both |
| UX-09 and UX-10 | About 200 messages rewritten; not every page was opened | Read every page once |
| Final iPhone pictures of 0.38 | Walks finished; the pictures could not be downloaded | Take them again on 0.39 |
| Corrected exercise pictures | Corrected and checked by the same agent | A second person or agent looks |
| Navigation | iPhone calls every workout page "Gym now"; a written "Back" remains under the arrow; the Android swap page has no title bar | Decide once for both |
| Small wording | "1 exercises", "1 recorded sets", "10 repetitions" and "10 reps", lower-case date choices | Correct together in 0.40 |
| Failures that come and go | REL-03 is partly resolved | Repeat the `return` walk; keep counting |
| Real phones | GPS, battery, locked screen, health data, sounds, widgets | The owner's phone |

## Proposed campaign

All modules M1 to M17 of [PLAN.md](PLAN.md), in checkpoints that each end with saved evidence:

| | Checkpoint | Modules |
| --- | --- | --- |
| A | Data first: builds, old backups, updates that skip versions. The manual workflow is built here | M1, M5, M6 |
| B | Linked features, real storage | M4 |
| C | Every page and journey, Android then iPhone | M2, M3 |
| D | Coaching: seasons, and generated workouts compared with the [reference library](REFERENCE_WORKOUTS.md) | M9 |
| E | Everything else, and faults put in on purpose | M7, M8, M10 to M16 |
| F | The owner's phone, at any time from A onwards | M17 |
| G | Report, updated inventory, proposed 0.40. Then stop | |

In D, compare structure, variety, balance, order, length, equipment, logging, progression, recovery and fit with other sports. Also check whether the catalogue has the three-point row with the hand on a
chest-height box, or only something near it. Do not add a duplicate.

| Need | Estimate |
| --- | --- |
| Machine time | About 700 Linux and 640 Mac minutes, projected from the last audit. It costs no money while the repository is public |
| Longest wait | Mostly Macs. 0.39 waited for one four times. Modules run separately, so a wait does not stop the others |
| Total elapsed time | Not promised. Reading pictures and coaching takes longer than the machines. Checkpoint A will give a measured rate |
| Phone | Galaxy S24 and Watch 7: the 11 short checks at home, then one gym session and one run |

**Evidence for each item:** version, commit, run, date, result, and whether it was walked, tested, reused or only read. Pictures are read, not only kept. "Not possible here" is written down, never counted as a pass.

## If it waits

- 0.40 would rest on 102 changed pages and on coaching that was only simulated. Faults between features would be found later, by the athlete.
- The missing phone checks do not get smaller by waiting.
- **Meanwhile, always:** full suites, signed update and signing checks for every release; walks of changed pages; a targeted check when storage or coaching changes.
- **At the least,** do checkpoints A and F first: they protect data and need the least machine time.

## The owner's choices

1. Commission the full campaign (recommended).
2. Commission only A, D and F.
3. Defer, with a version or date to look again.
4. Continue the roadmap.
