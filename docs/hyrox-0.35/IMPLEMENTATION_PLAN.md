# 0.35 HYROX competition coaching: plan and state

Authorised by the owner on 25 December 2026: 19A to 19H, one draft PR, merge and publication of 0.35.0-test1 / 52 when the mandatory checks
pass. No approval stops between checkpoints. `[skip ci]` until 19H. Branch `feature/0.35-hyrox`. A full product audit follows separately; do not start it here.

Baseline: published 0.34.1-test1 / 51, built from `c17c8aa6f`; `main` at `6e6ab1865`. Exact sizes: APK 37,517,785; IPA 63,376,847; widget IPA 64,085,281 bytes.

| Part | Content | State |
| --- | --- | --- |
| 19A | Rules, research, policy, architecture | Done: `19A-RESEARCH-AND-POLICY.md`, `HyroxStandards` |
| 19B | HYROX races in the season, assessment, feasibility | Done: `HyroxRace`, `HyroxAssessment`, `HyroxFeasibility`, race form on both platforms, database 25, backup 18 |
| 19C | Programme: phases, weeks, progress, recovery | Done: `HyroxSessions`, `HyroxProgramme`, "Add/Update HYROX workouts" in the programme preview |
| 19D | Station coaching, substitutes, benchmarks | Done in the domain and set entry: `HyroxStationCoaching`, `HyroxBenchmarks`. Its screen comes with 19G |
| 19E | Runs and stations in one workout | Done: `BlockParts`, live parts, past entry, totals, health export |
| 19F | Simulations, pacing, time plan, taper, recovery | Done in the domain and the programme. Its screens come with 19G |
| 19G | Progress, results, race day, widgets | Done: `HyroxProgress`, `HyroxResults`, the race's HYROX screen, two widget pages |
| 19H | Simulations, checks, signed 51 to 52, merge, publish | Local checks done: `19H-SIMULATIONS.md`, `19H-VALIDATION.md`. Next: full run, merge, publish |

## 19B notes

- A HYROX race is a `SeasonRace` with distance `HYROX` and a `HyroxRace` part. Neither exists without the other, in code and in the database.
- Results live in that part and only on a completed race. A missing split stays missing; totals appear only when every part is known.
- `RaceDistance.HYROX` is 8 km of running, never a pace: `PacePolicy.targetPace` refuses it, and it cannot be recorded as a run.
- Assessment reads recorded sets from the last 120 days. A sled counts as race weight only when the athlete said the sled itself is included.
- Checks: 2,288 shared tests, the schema and other Python checks, and a type check of all iPhone code. The new migration also ran on a
  database made by the 0.34.1 test build: races unchanged, integrity check clean. Not yet done: phone screens and native iPhone tests (19H).

## 19C notes

- There is no second programme builder. `HyroxProgramme.apply` turns some gym days of an ordinary strength preview into station or mixed days.
  At least one ordinary strength day stays, and goal lifts are never removed.
- The same action updates a future revision. Finished days, days the athlete edited and all other days stay as they are. Applying it twice changes nothing.
- `HyroxProgramme.reasons` lists why an update is worthwhile: race date, equipment, missed or very hard workouts, better results. It never changes the plan itself.
- A run inside a workout is `RunSegment`, not a catalogue exercise. It never counts as strength work. Storage accepts only the app's own definition.
- Only what the athlete reports eases the plan. Watch readings do not.
- **Two faults in published 0.34 were found by the new journeys and fixed here:** a programme with conditioning could be previewed but not
  activated, because storage compared its time with a sum that ignores blocks; and "fewer sets" and "lighter week" dropped the blocks of a workout.
- Checks: 2,295 shared tests, Python checks, Android test sources compile, iPhone type check. The journeys
  `aHyroxRaceLeadsToAPlanAWorkoutAndAnUpdate` and `aProgrammeWithConditioningCanBeActivated` use real storage. Phone screens: 19H.

## 19D notes

- `HyroxBenchmarks` reads `StrengthRecords`, the only personal-best engine. A race-standard best needs the exact work, weight, weight meaning and target.
- New in the engine: fastest time for an exact number of wall balls, and fastest burpee broad jump distance. A wall ball set can hold its target height.
- The rower could never set a best, because it entered the catalogue as a warm-up exercise. Machines now all have exact distance and time bests.
- Simulation times and official race splits are listed beside bests and never replace them. A result with less work is its own result.
- No new exercise was needed: all eight stations, the backward sled drag and the substitutes already exist with guides, artwork and muscle maps.

## 19E notes

- A run or station is a `BlockPart` inside the block it belongs to. The result itself stays an ordinary set, so nothing is recorded twice.
  Parts are stored in milliseconds of the workout's active time. The key `segments` is written only when parts exist.
- Blocks of rounds or for time are done part by part when they are HYROX blocks or contain a run. Every other block works as in 0.34.
- The athlete starts and ends each part. The clock stops at the tap, so typing a result counts as time between parts. A part can be
  skipped, taken back, cut short, or corrected later. A block with a part missing is never complete.
- Time is split into running, stations, between parts, marked rest and unexplained. Pauses are outside all of them. When a run has no time,
  the running time is unknown, not shorter.
- Runs are measured by distance or time. The athlete says how the distance is known: treadmill, track, watch, estimate or not stated.
  **There is no GPS inside a mixed workout and no automatic detection of parts.** The run recorder stays the only one. A run recorded or
  imported at the same time counts once, as that run.
- Running inside workouts is shown beside the week's runs and adds to the usual week that HYROX assessment reads. It does not change plan
  adherence, race predictions or running bests.
- Health export writes one record for the whole workout: "other workout" in Health Connect, which has no closer type, and cross training in
  Apple Health. It has no distance, heart rate or calories. It is left out when a recorded run covers most of the same time.
- Advice after a station speaks of effort. The only pace shown is the athlete's last run in that block.
- **Also fixed:** when a past workout was typed in, the time of one set stayed in the entry for the next one (published since 0.34).
- Checks: 2,307 shared tests, Python checks, Android test sources compile, iPhone type check. The journeys `runsAndStationsAreRecordedOneAtATime`
  and `aMixedWorkoutIsEnteredAfterwards` use real storage, a restart in the middle and a backup. Locked phones and device restarts: not tested on a device.

## 19F notes

- `HyroxSimulations` builds five kinds: station practice, short, part, whole but reduced, whole at race amounts. What a finished one really was is
  read from its recorded sets. Any missing run, distance, weight, station or order makes it modified, and no simulation is ever a race result.
- `fits` names cautions and suggests one kind. The whole race is never suggested. The programme adds one only when the athlete asked for it, for
  an A race, 21 to 28 days before it, after at least four station workouts, and never when they are tired or struggling.
- `HyroxTimePlan` divides a target. It adds up to the target exactly. Sources, in order: a comparable race with full splits, own results at six or
  more stations, the 11-person study. Doubles get no split until they have a doubles race with splits.
- An estimate needs six stations at race work **and three timed runs of 800 m or more right after a station**, or a comparable race within four
  months. This is stricter than the policy written in 19A: no evidence gives a slowdown for a fresh run, so none is assumed. The 5% and 15%
  margins are product judgement and are shown as such.
- `HyroxPacing.difference` compares runs after a station with the first run of the same workout: at least three runs in two workouts.
- Taper: A race 14 or 7 days, B 4, C 2. Ordinary strength workouts keep exercises and weights with at most two sets each, also in the easy days
  after the race. Nothing is doubled when the plan is updated again.
- Recovery uses the one post-race table. A HYROX counts there as a long race: harder than expected makes it longer, easy never makes it shorter.

## 19G notes

- A HYROX race has one screen, opened from its race card, Home's countdown, and a HYROX card on Strength and Progress. Its pages are Overview,
  Stations, Pacing, Practice, Race day and Result. There is no new bottom tab. People without a HYROX race see none of it, also in widget settings.
- There is no readiness score. The overview lists facts, what is unknown, and at most three priorities with the reason they exist.
- A trend compares only the same work, weight and weight meaning. Substitutes never appear as station results.
- Practice opens the ordinary workout builder (`SharedGymNowCoordinator.review`). It refuses when a workout is open or the builder holds unsaved
  work. Nothing starts or is saved until the athlete does so.
- A result is typed by the athlete. "4" is refused as unclear, empty parts stay unknown, and there is no online lookup. A correction replaces the
  result; the category and rules version stay. Comparison with an earlier race needs the same format and the same work at all eight stations.
- The plan beside a result is made from what was known before that race.
- The race-day checklist for HYROX has no phone item, and the screen says the app is for before and after the race.
- Widget pages: `HYROX` (next session with its phase) and `HYROX_WEEK` (sessions done, phase, next day). Both come from the same snapshot, without
  extra updates. The countdown already covered HYROX races.
- New tests: the journey `aSimulationIsReviewedAndARaceResultIsKept`, widget checks in the plan journey, shared Kotlin and Swift widget cases, and
  `Hyrox035ScreenTest` for the real screens in light, dark and large text.

## 19H notes

- `Hyrox035SimulationTest` follows 14 invented athletes week by week. Each week is recorded and the plan is updated from it. It found faults that
  tests of a single plan cannot show. All are fixed, and the test now guards them:
  - An update started the station turns again, so a weekly update repeated the first four stations. Turns now continue from recorded workouts.
  - Amounts never grew when the plan was updated every week. Now: one step after two weeks at an amount.
  - One long effort, such as a simulation, moved later work up by more than a step. Now one step at most, and at most twice the largest recent work.
  - A station that waited its turn for over four weeks counted as a training break. While station work goes on, six weeks is allowed.
  - Home equipment often gave a workout with one exercise. Stations that nothing can stand in for no longer take a turn.
  - A part simulation could come in the first week. It now needs four station workouts first, like a full one.
- Substitute exercises keep their repetitions; only real stations have a ladder. The athlete can change them.
