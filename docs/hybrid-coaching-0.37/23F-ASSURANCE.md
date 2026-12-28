# 0.37, 23F: assurance

0.36 against 0.37, with the same test file run on both. Every athlete, date, race and load is invented; the season with three half
marathons in May 2027 resembles a known plan but its dates, priorities and starting volume are assumptions, not bookings.

- Raw tables: [`data/before`](data/before) and [`data/after`](data/after). `SeasonAssurance037Test` writes them; with `SEASON_CHECK=1` it also enforces the limits.
- [Eight whole weeks](EXAMPLE-WEEKS.md) as generated, and [the same weeks in 0.36 and 0.37](WEEKS-BEFORE-AND-AFTER.md).
- A simulation shows what the app prescribes. It does not show how anyone's body responds, and nothing here predicts a race time or a lift.

## The season with three half marathons

32 km a week to begin with, four runs, three gym days, halves on 9, 16 (main) and 30 May, a HYROX race on 26 June, squat goal 100 kg × 10 from 87 kg.

| 26 weeks | Balanced, 60 min | Balanced, 45 min | Running first | Strength first | Interrupted |
|---|---|---|---|---|---|
| Demanding leg gym the day before a hard run | 19 → **0** | 19 → **0** | 19 → **0** | 19 | 19 → **0** |
| Demanding leg sets the day before a hard run | 55 → **0** | 55 → **0** | 39 → **0** | 55 | 55 → **0** |
| All leg sets the day before a hard run | 99 → **0** | 93 → **0** | 81 → **0** | 97 → 99 | 99 → **0** |
| Days in a stretch of three or more demanding leg days | 37 → **0** | 37 → **0** | 37 → **0** | 37 → 34 | 36 → **0** |
| Squat goal sets | 127 → 147 | 125 → 124 | 108 → 123 | 127 | 127 → 147 |
| Single-leg sets | 14 → 47 | 4 → 47 | 3 → 46 | 8 → 49 | 14 → 47 |
| Busiest running week | 43.1 km, week 24 → 41.5 km, week 13 | same | same | same | 46.7 km, week 24 → 45.1 km, week 16 |
| Most running inside one HYROX workout | 1,200 → 1,800 m | same | same | same | same |
| Weeks with stations | 22 | 22 | 22 | 22 | 22 |
| Full rest days | 9 | 9 | 9 | 9 | 9 |
| Notes shown in the season | 88 → 85 | 70 → 67 | 76 → 73 | 82 → **141** | 88 → 82 |
| Different notes among them | 12 → 10 | 6 → 4 | 8 → 6 | 10 → 8 | 12 → 9 |

Week by week: [balanced 60](charts/balanced-60.svg), [balanced 45](charts/balanced-45.svg), [running first](charts/running-first-60.svg),
[strength first](charts/strength-first-60.svg), [interrupted](charts/interrupted-60.svg). Each measure has its own scale; nothing is added into one score.

![Balanced season, week by week](charts/balanced-60.svg)

**Sets a muscle gets in an ordinary week, balanced 60 minutes, direct / also involved:** quadriceps 12/10 → 7/0, glutes 16/9 → 11/0,
hamstrings 0/7 → 4/0, chest 11/0 → 6/0, back of the shoulders 0/13 → 2/11, arms 0 → 2 direct each. One heavy leg day moved away
from the hard run and became an upper-body day, so leg work is lower on ordinary weeks and spread over more muscles.

## Every athlete

Unchanged between versions unless an arrow is shown. Leg work that is demanding is counted apart from all leg work, so a calf raise is not a squat.

| Season | demanding leg sets, 3 days before a race | all leg sets, 3 days before a race | hard runs, 3 days before a race | all leg sets, 3 days after a race | hard or long runs, 7 days after a race | demanding days in a row, longest | days with no hard leg work or hard run |
|---|---|---|---|---|---|---|---|
| Three halves, balanced, 60 min | 0 → **1** | 2 → **3** | 0 | 11 | 0 | 4 → **2** | 73 → **91** |
| Three halves, balanced, 45 min | 0 → **1** | 2 → **1** | 0 | 8 | 0 | 4 → **2** | 78 → **98** |
| Three halves, running first, 60 min | 0 → **1** | 2 → **3** | 0 | 9 | 0 | 4 → **2** | 77 → **95** |
| Three halves, strength first, 60 min | 0 | 2 → **0** | 0 | 8 | 0 | 4 | 78 → **81** |
| Three halves, interrupted, 60 min | 0 → **1** | 0 → **1** | 0 | 11 | 0 | 4 → **2** | 74 → **93** |
| Beginner runner, 10K | 0 | 0 | 0 | 0 | 0 | 1 | 72 |
| Experienced runner, marathon | 0 | 0 | 0 | 0 | 0 | 2 | 78 |
| Strength only | 0 | 0 | 0 | 0 | 0 | 1 | 60 |
| Running-first hybrid, half | 0 | 0 | 0 | 0 | 0 | 2 | 67 |
| Strength-first hybrid, 10K | 0 | 3 | 0 | 0 | 0 | 2 | 38 |
| HYROX first | 0 | 0 | 0 | 0 | 0 | 2 | 51 |
| Climbing and strength | 0 | 0 | 0 | 0 | 0 | 1 | 32 |
| Returning after a break, 10K | 0 | 0 | 0 | 0 | 0 | 2 | 34 |
| Limited time, half | 0 | 0 | 0 | 0 | 0 | 1 | 62 |
| Dumbbells only, 10K | 0 | 0 | 0 | 0 | 0 | 2 | 41 |
| Marathon with two earlier races | 0 | 0 | 0 | 4 | 1 | 2 | 105 |
| Squat and bench goals, half | 0 | 0 | 0 | 0 | 0 | 4 → **2** | 36 → **52** |
| Hybrid, four weeks to 10K | 0 | 0 | 0 | 0 | 0 | 2 | 15 |

| Athlete | Weeks | What changed |
|---|---|---|
| Beginner runner, limited time, running-first hybrid, HYROX first, dumbbells only | 12 to 16 | Nothing. They had none of the problems |
| Strength only | 12 | Nothing |
| Experienced runner, marathon | 24 | One repeated note: no rest day (3 → 67 days shown) |
| Strength-first hybrid, 10K | 12 | The same note (3 → 33) |
| Climbing and strength | 8 | Grip and pulling notes 36 → 51 days, because the note stays until answered |
| Returning after a break | 8 | The one note it showed no longer appears (3 days) |
| Marathon with two earlier races | 24 | The week after a race rises by 41% instead of 129%; the first long run after it is 16.4 km instead of 23.0 |
| Squat and bench goals, half | 16 | Hard leg gym before hard runs 15 → 0; goal sets 266 → 253; single-leg 36 → 62 |
| Hybrid, four weeks to a 10K | 4 | The one note it showed no longer appears (3 days) |

Running plans of 4, 8, 12, 16 and 24 weeks for three distances, beside seasons of up to 26 weeks: [`running-horizons.tsv`](data/after/running-horizons.tsv). A 24-week marathon plan now grows from
45.2 to 55.1 km at its busiest and to a 24.8 km long run. Every other horizon is unchanged. The largest rise between two weeks is 33 to 35% in both versions: the return after a planned lighter week, not new ground.

None of these athletes has health data, so the seasons are also the case without a watch. Recorded tiredness, a hard unplanned gym day, a very
tiring run, 30-minute gym days and a week of illness are in `InterruptedSeason037Test`; watch readings that should only prompt a question are in `RecoverySignalsSimulationTest`.

## Quality, measure by measure

| Measure | Result |
|---|---|
| Demanding leg work before hard or long runs | None unless strength comes first. Long runs had none in either version |
| Demanding days in a row | 4 → 2, except strength first (4) |
| Recovery opportunities | Days with no hard leg work and no hard run: 73 → 91 in 26 weeks |
| Full rest and active recovery days | 9 and 53, unchanged. The athlete chose seven training days; the app offers rest rather than taking a day |
| Conflicts left standing | Strength first keeps 19, each pointed out. Others: none before hard runs |
| Repeated warnings | Fewer different notes. The same note does repeat daily until answered; "Keep as planned" ends it |
| Race protection | No hard run within 3 days before a race. At most 1 demanding leg set in those days |
| Peak timing | The busiest week is now before the main race, not two weeks before HYROX |
| After a race | No hard run for 7 days, with one exception below. Gym sessions stay but fall to one set an exercise |
| Running inside HYROX workouts | Starts in week 7 instead of 15 |
| Override kept through restart, rebuild and backup | Yes (journeys below) |
| Adherence | Correct in every case listed in [23E](23E-ADHERENCE-AND-EXPLANATIONS.md) |
| Programmes that failed to generate | 0 of 18 seasons and 0 of 15 running plans |

## Weaker results and trade-offs

- **Strength first is no calmer.** It keeps 19 demanding leg sessions before hard runs and stretches of four demanding days, and now shows notes on 141 days
  instead of 82. That is the choice to put strength first, but it is the least comfortable plan here.
- **No full rest day in weeks 1 to 17** for anyone who picks seven training days, unless they accept the offer. The app does not remove a chosen day.
- **The "two weeks without a rest day" note stands every morning until answered**: 67 of 166 days for the experienced marathon runner.
- **Balanced leg volume is lower in ordinary weeks**, as above. The squat goal itself gets more sets, not fewer, at 60 minutes. At 45 minutes it gets one fewer.
- **Squat and bench together lose 13 goal sets** in 16 weeks (5%) for the 15 clashes removed.
- **Two or three days after a race there is still a light gym day** with one set of each leg exercise. The app says so and offers rest.
- **One demanding squat set** can fall three days before a race where there was none.
- **Exactly 7 days after an earlier 21 km race the marathon runner has a long run.** It is shorter than before, but it is a long run.
- **Running inside HYROX workouts restarts at 800 m** after the last half marathon. Five weeks is too short to build it again.

## Journeys on real storage

On a real SQLite file, closed and reopened between steps. "Season" is `CarryOver030Test.aSeasonKeepsItsHistoryThroughEveryChange`.

| Journey | Test |
|---|---|
| Create and activate a programme with several goals | `CriticalJourneysTest.aHyroxRaceLeadsToAPlanAWorkoutAndAnUpdate`, `CarryOver030Test.hyroxAsTheFirstGoalContinuesToOneRaceAndOneProgramme` |
| Add a race; change its priority | Season |
| Add a strength goal | `CriticalJourneysTest.anActiveGoalWithALongHistoryStillGetsAProgramme` |
| Unplanned workout; moved; skipped | Season; `movingAndSkippingReportTheirResultToThePage` |
| Partly completed session | `CriticalJourneysTest.aPracticeSurvivesARestartAndIsKeptWhenOnlyPartlyDone` |
| Accept, decline or undo a suggestion | `Hybrid030Test.acceptedRunChangesAreSavedReversibleAndNeverTouchOtherSessions`, `aKeptNoteStaysAwayButOthersStillShow`, `aNoteOffersAChangeThatIsStoredCarriedThroughABackupAndUndone` |
| Illness and return | Season |
| Race completed, recovery after it | Season |
| Rebuild, restart | Season; `workInterruptedAfterAPlanWasSavedIsPutRightOnTheNextLaunch` |
| Replace a programme | `CriticalJourneysTest.aProgrammeIsMadeUsedCorrectedProgressedReplacedAndRestored` |
| Backup and restore | Season; `aBackupBringsBackTheChoiceAndItsUndo` |
| Backup made on the other platform | The backup contracts in `sharedStorage`, which run against the same files on Android and iPhone |

The season test compares everything before and after: one stored choice stays one, a finished race stays finished, three recorded runs stay three, and adherence of
past weeks does not move. It found one fault, fixed in 23E: accepted rest was counted twice after a rebuild.

## Speed

Five years of runs, 26 plan versions, three races. Desktop Java in this container, median of 101 runs after 150 warm-up runs (`Timings037Test`). It says nothing about a phone or its battery.

| Work, milliseconds | 0.36 | 0.37 |
|---|---|---|
| Plan the season | 0.98 | 1.02 |
| Home notes and recovery advice | 0.12 | 0.15 |
| Home week | 1.93 | 2.01 |
| Weekly review with adherence | 2.49 | 5.00 |
| Widget snapshot | 4.08 | 3.99 |

The weekly review costs 2.5 ms more because it looks up the plan of each day. The widget figures that varied from 27 to 44 ms in 0.36 were single runs of cold code;
measured properly, the widget snapshot did not change. Nothing runs in the background that did not before.

**Opening a run's map.** On the slow emulator here, the debug build took 28 to 33 s in 0.37 and 13 to 15 s in 0.36, though the page's code is the same. Android's cache for
compiled code was filling up: with a larger cache, 0.37 took 8.7 to 10.0 s and 0.36 took 10.6 s. This points to the debug build on that emulator, not to a slower page.
It has not been measured on a phone.

## Walks on both platforms

The debug app built from `10b95828a`, with invented records, on an Android 15 emulator (API 35) and an iPhone 17 simulator:
[run 52223848369](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52223848369). All 13 Android and all 12 iPhone walks finished (the small-screen walk
is Android only). A walk stops when the text it expects does not appear. The pictures were then looked at, because a walk can finish on a wrong screen.
No real phone was used.

| Walk | What was seen |
|---|---|
| s-make | A gym programme made from the form, previewed and saved; Strength then shows it |
| s-home | Today's gym session, the rest offer, the next seven days, and what was recorded in a week without a running plan |
| s-calendar | This week first with today marked NOW; next week; history through its own button |
| s-checkin | Very tired → choices → Rest instead → Home says "Resting instead" → Calendar says "Skipped by choice" → undo is offered |
| s-note | "Keep it every week" removes the note, also after the app is closed and opened |
| s-races, s-race-priority | Races 7 and 14 days apart are explained, with options; priorities A, B and C say what each does |
| s-progress | "0.0 km of 32.5 km planned this week" on Monday: last week's runs are not counted |
| s-strength, s-empty | The next session; an empty app offers a start and claims nothing |
| s-dark-large, s-small | Dark with the largest text; a small screen. Nothing cut off in the pictures looked at |

| Android | iPhone |
|---|---|
| ![Home offers a rest day](images/android-home-rest-offer.webp) | ![Races that are too close are explained](images/iphone-races-too-close.webp) |
| ![Home after choosing rest](images/android-home-resting-instead.webp) | ![The note stays away after a restart](images/iphone-note-kept-after-restart.webp) |
| ![Calendar opens on this week](images/android-calendar-this-week.webp) | ![Calendar, dark with large text](images/iphone-calendar-dark-large-text.webp) |

**Faults the walks and screen tests found, all fixed in 0.37:**

- Home still offered "Start strength workout" for a session the athlete had just chosen to rest from.
- The NOW mark in Calendar broke across lines with large text.
- Changing between List, Week and Month re-read all stored data before the page changed. It now changes at once.

**Not walked:** the longer marathon plan's wording and moving a session (tests cover both).

## The seven findings

Descriptions are from [FINDINGS.md](../post-0.35-comprehensive-product-audit/FINDINGS.md). All affect both platforms, because the cause is in shared code. Research is in [23B](23B-RESEARCH-AND-POLICY.md).

### COACH-01: resolved

| | |
|---|---|
| Finding | A hybrid athlete can be scheduled every day for months without being told there is no rest day |
| Root cause | The advice looked for seven *demanding* days in seven; one easy run hid the pattern |
| Correction | After 14 days without a day off, with demanding days ahead, one note offers a rest day, two sessions on one day, or fewer training days. Accept, undo or keep |
| Platforms | Android and iPhone |
| Research | Fewer than two rest days a week went with more overuse injury in one study of athletes. No study sets a number for everyone, so it is offered, not imposed |
| Regression tests | `RestAndRecoveryAdvice037Test` |
| Simulation | No note → notes on 58 days of the example season |
| Interactive evidence | s-note, s-calendar |
| Real storage | `Hybrid030Test.oneRestDayAcceptedFromTheWeeklyNoteIsEnoughForThatWeek` |
| Remaining limits | Still no full rest day in weeks 1 to 17 unless accepted; the note repeats until answered |
| Status | Resolved in 0.37.0 |

### COACH-02: resolved

| | |
|---|---|
| Finding | Running jumps to its highest week of the season less than two weeks before the last race |
| Root cause | A later block got its own ceiling and was not told what the season had reached or what the recovery weeks held. Demanding gym days were protected as a whole when the athlete had a leg goal |
| Correction | A block after a race never passes the earlier busiest week for four weeks and rises from what recovery really held. Before a hard run only the goal lift stays, and the plan moves it to another day when it can |
| Platforms | Android and iPhone |
| Research | Demanding leg work can slow hard running for 24 to 48 hours; the taper studies support an early peak. The four weeks are our judgement |
| Regression tests | `HybridSeason030Test`, `RaceSeason030Test`, `SeasonAssurance037Test` |
| Simulation | Peak week 24 → 13; 19 → 0 clashes; 37 → 0 days |
| Interactive evidence | s-races, s-race-priority |
| Real storage | `CarryOver030Test` season |
| Remaining limits | Strength first keeps its 19 clashes by choice |
| Status | Resolved in 0.37.0 |

### COACH-03: resolved

| | |
|---|---|
| Finding | Long preparations stop building about half-way |
| Root cause | One ceiling for the whole plan, taken from the first week |
| Correction | From 20 weeks the ceiling can rise once after steady training, inside the same limits. When it does not, the plan says why |
| Platforms | Android and iPhone |
| Research | The longest run stays within 10% of the last 30 days (5,205 runners). The second step is our judgement |
| Regression tests | `RunningPlanGenerationContractTest` |
| Simulation | 24-week marathon 45.2 → 55.1 km; long run 20.3 → 24.8 km |
| Interactive evidence | Not walked: the wording is checked by tests |
| Real storage | `CarryOver030Test` season (rebuild) |
| Remaining limits | 10K and half marathon plans hold on purpose |
| Status | Resolved in 0.37.0 |

### COACH-04: resolved

| | |
|---|---|
| Finding | HYROX preparation reaches only 1.2 km of running inside a workout |
| Root cause | Running workouts waited for a late phase, and a part simulation that did not fit was dropped without a word |
| Correction | Running starts earlier and grows in steps, rounds before length. A missing part simulation and weeks without stations are explained |
| Platforms | Android and iPhone |
| Research | Running took 51 of 86.5 minutes in a race study of 11 people. No study tests how much to do inside workouts |
| Regression tests | `HybridSeason030Test`, `SeasonAssurance037Test` |
| Simulation | 1,200 → 1,800 m; first in week 7 instead of 15 |
| Interactive evidence | s-strength |
| Real storage | `CriticalJourneysTest.aHyroxRaceLeadsToAPlanAWorkoutAndAnUpdate` |
| Remaining limits | Restarts at 800 m after the last half marathon |
| Status | Resolved in 0.37.0 |

### DATA-01: resolved

| | |
|---|---|
| Finding | The planned-distance percentage counts runs from before the plan existed |
| Root cause | The whole week's runs were compared with whichever plan was current |
| Correction | Each day counts against the plan in force on that day (`PlanSchedule`) |
| Platforms | Android and iPhone |
| Research | Not needed |
| Regression tests | `Adherence037Test` |
| Simulation | Not a planning matter |
| Interactive evidence | s-progress |
| Real storage | `CarryOver030Test` season: past weeks never change |
| Remaining limits | A run before the plan counts only if the athlete links it |
| Status | Resolved in 0.37.0 |

### UX-02: resolved

| | |
|---|---|
| Finding | Home and the weekly review say "Still learning your training" however much is recorded, unless there is a running plan |
| Root cause | "No plan that week" was read as "nothing known" |
| Correction | A week without planned runs says so and shows what was recorded |
| Platforms | Android and iPhone |
| Research | Not needed |
| Regression tests | `Adherence037Test`, `SharedWeeklyReviewContentTest`, `WeeklyUxTest` |
| Simulation | Not a planning matter |
| Interactive evidence | s-home, s-empty |
| Real storage | `CarryOver030Test` season |
| Remaining limits | None known |
| Status | Resolved in 0.37.0 |

### NAV-03: resolved

| | |
|---|---|
| Finding | Calendar opens on past training, not the coming days |
| Root cause | The first view was the run history |
| Correction | Opens on this week, today first, with a button to next week. History is behind "View activity history" |
| Platforms | Android and iPhone |
| Research | Not needed |
| Regression tests | `SharedCalendarScreenTest`, `HybridCoaching037ScreenTest` |
| Simulation | Not a planning matter |
| Interactive evidence | s-calendar, s-dark-large, s-small |
| Real storage | Kept view: `WeeklyUxTest.calendarViewsPersistAndProvideVisibleLegend` |
| Remaining limits | A view chosen earlier is kept |
| Status | Resolved in 0.37.0 |
