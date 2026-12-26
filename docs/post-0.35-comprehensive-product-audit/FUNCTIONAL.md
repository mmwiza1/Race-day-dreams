# Function, integration, catalogue and pictures (checkpoint 20C)

## What was run for this audit

| Check | Result |
|---|---|
| Published app on an Android 9 emulator with synthetic history | Main tabs, onboarding, restore, races, programme creation and activation, calendar, Gym now choices, settings |
| Critical journeys on real storage | 10 of 10 pass |
| Backup, erase and restore for 4 weeks, 1, 3 and 5 years | Every athlete row came back in all four |
| Correct and delete a workout, then read bests | Bests follow the change |
| Bests, analytics, timing, HYROX and climbing tests | 145 of 145 pass |
| Season simulation and existing coaching simulations | All pass; coaching findings came from reading their output |
| Whole catalogue | 516 definitions, 511 selectable |
| Exercise pictures | Every unique production picture viewed; notes in `data/illustration-review.csv` |

Reused, not rerun: 1,050 tests on Android 9, 15 and 16, 36 iPhone simulator tests, and the signed update from 0.34.1. All belong to the published source.

## Joins between features

| Join | Verdict |
|---|---|
| Running and strength | Works in the current generator: hard run days, races and recovery are respected. The older generator, which the Strength tab opens on Android, knows only running days (FUNC-02). |
| Running and HYROX; several races | Works. Three half marathons and a HYROX stay in one plan. Rest days, long preparations and the last weeks need work (COACH-01 to 03). |
| Strength goals with HYROX or conditioning | Works. At least one strength day stays, and goal lifts are kept. |
| Strength goals and equipment | Works, but a goal lift the equipment rules out is mentioned only in a closed section (UX-05). |
| Climbing and grip work | Works in checks. Climbing load counts towards the forearms. |
| Programme and Calendar or Plan | **Fails on Android** for programmes from the current generator (NAV-01, NAV-05). |
| Check-in and later plan changes | Accepted changes survive a new programme (0.30 evidence). |
| Editing and bests, analytics | Works on real storage. |
| Editing and health export | Tested with stand-in providers only (REL-01). |
| Restore and left-out imports | The exclusion list is part of the backup and returned intact. |
| Templates and old workouts | Changing a template does not change past workouts. |

## Time

Ending time never creates work: a block whose time is up asks what was done. The summary keeps workout, block, rest, paused and unknown time apart. A cut-off
workout or run is kept as a draft and offered on Home. Clock changes are covered by tests. Restarting the phone, long locked-screen runs and calls need a phone (REL-02).

**GPS in mixed workouts (INT-01).** Worth doing only after the phone checks. The recorder can be reused for distance if the workout stays in charge of parts and
timing. Two recovery systems and battery use are the risks. A first version would cover one outdoor run part at a time, optional, with typed distance as the fallback.

## Personal bests

Confirmed by tests: a first result is a benchmark, not an improvement; unfinished efforts earn no completion best; different equipment, bands, assistance and
one-sided work are not compared; warm-ups are left out; missing values are not zero; deleting or correcting recalculates; station distance does not count as running
distance; only identical timed blocks are compared. Seen in the app: running bests explain how they are found; two strength bests appeared on the right days.

Not checked again: heart-rate based figures and real GPS noise.

## Catalogue

- No duplicate identities. Names, equipment, movement, muscles, instructions and load rules are present for every selectable exercise.
- 22 exercises have no substitute, and beginners without equipment have few pulls (COACH-06).
- Seven groups of exercises share one picture. Acceptable where the movement is the same.
- Names differ in places: "Ski Ergometer" in the catalogue and "SkiErg" on HYROX pages; a run in a workout says "Body weight".
- No expansion is recommended beyond those gaps.

## Pictures

All unique production pictures were viewed. Findings: shoe marks that look like a real brand (UI-01), stray brackets on one (UI-02) and three that leave out part of
the movement (UI-03). This was a visual and movement review, **not** a professional certification of technique.

## Known issues, reassessed

| Issue | Now |
|---|---|
| USER-BUG-001, Health Connect on the S24 | Open. Needs the phone. |
| Android 17 | Untested. No system image was available here. |
| Apple Health | Untested with real data. Needs a signed build. |
| iPhone recording test, Android 15 run test, one Compose crash | Open, cause unknown (REL-03) |
| Missing pictures | Three incomplete ones remain |
| Beginner pulls | Open (COACH-06) |
| Careful strength progression | Intended, and matches the research; it feels slow. See COACHING.md. |
| Two programme builders | Worse than recorded: the older one is the one most people will open (FUNC-02, ARCH-02) |
| GPS in mixed workouts | Open by choice |
| Tables outside the backup fixture | Reasons still valid |

## Tests worth adding

1. Open a planned and a recorded gym day from Calendar and Plan, with each kind of programme, on both platforms. This would have caught NAV-01 and NAV-05.
2. Planned minutes against asked minutes for each level and equipment set.
3. A season check for rest days and for the highest week near a race.
4. "Create programme" from each entry opens the same page.

The permanent rule to use real storage in critical journeys has worked: none of the failures above came from stand-in storage. They came from routes that no test
followed with a current programme.
