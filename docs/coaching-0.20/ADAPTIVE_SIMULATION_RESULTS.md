# Six-month adaptive athlete simulations (Part 3)

**What these are:**
- Software simulations of how Race Day Dreams plans and adapts over about six months, run on the
  production code.
- They are **not** predictions of physiological adaptation, performance or injury risk.
- The athletes are synthetic.

**How they run:**
- **Source:** `sharedDomain/src/commonTest/kotlin/org/racedaydreams/domain/coaching/AdaptiveAthleteSimulationTest.kt`,
  using the harness `AdaptiveSimulation.kt` in the same folder.
- **They are permanent regression tests,** in the shared suite on Android and iOS.
- **Same path as the app:** each simulated week goes through the code the app uses:
  1. **Plans:** generated and rebuilt as `RunningPlanCoordinator.generatePlan` does:
     - the baseline comes from recorded runs (`BaselineEngine`), with manual details overlaid;
     - the 30-day longest run is included;
     - completed prescriptions are retained;
     - a new plan version is stored.
  2. **Every day:** the athlete's scripted outcome for each planned workout becomes a recorded
     activity, linked to the workout. It can be:
     - done (with a share of the distance or time, and an RPE);
     - skipped;
     - a partial GPS recording;
     - plus a duplicate watch import.

     `AdaptiveCoaching.review` then proposes any session change, and the athlete decides.
  3. **Every Monday:** `WeeklyCoaching.review` runs, including the block reassessment, return
     bridge, performance review and post-race guidance. The athlete's choice is applied with
     `WeeklyCoaching.apply`.
- **Default choice:** unless a test says otherwise, the athlete accepts the most protective option
  offered (return bridge, hold, repeat level, hold near recent running, rebuild, resume, pace
  review). They never take "progress" unprompted.

**Checks on every run (failures are recorded as findings):**
- demanding runs in every plan version are two or more days apart;
- explanations match the prescription (no easy run claims a session);
- a plan rated Not supported never claims to prepare a finish;
- after a week with less than half the plan run, the next week stays within about 10% of the
  last week actually run (no catch-up or escalation);
- planned weeks never rise more than 15% (+1 km), or 20% (+5 minutes) for time-based weeks,
  above the larger of the two previous planned weeks.

All three athletes end with **no findings**.

## Summary

| | A: beginner | B: hybrid | C: marathon |
|---|---|---|---|
| Profile | 100 kg, no structured exercise, first 5K | 87 kg, sub-2:00 half, 3 gym sessions a week, back after 3 weeks away | 70 kg, established 65 km a week, 1:32 half |
| Running days | Tue, Thu, Sat (long Sat) | Mon (long) + Thu; Sat added in week 7 | Tue, Wed, Thu, Sat, Sun (long Sun) |
| Weeks simulated | 26 (race week 24) | 26 (race week 24) | 27 (race moved to week 25) |
| Plan type | Time-based run/walk throughout | Distance | Distance |
| Planned / run | 1,024 min planned; 125 km run | 475 km / 484 km (includes a 10K race and the half) | 1,367 km / 1,310 km (includes the marathon) |
| Busiest planned week | 73 min | 30.4 km | 78.4 km (generated plan: 84.6 km) |
| Longest planned long run | 27 min | 15.2 km | 28.8 km (generated plan: 32 km) |
| Structured sessions planned / done | 0 / 0 | 13 / 12 (one on two days, in week 6) | 12 / 11 |
| Lighter weeks | Week 4 (generated), an easy week (week 5), the return bridge (weeks 11–13), then weeks 18 and 22 | Every 4th week | Every 4th week, plus the reduced block |
| Adaptations | A hold on minutes, then an easy week as strain continued; one return bridge; a rebuild from recorded running | Easier sessions and one hold (gym fatigue), a rebuild after adding a day, resume, a rebuild for pace guides, a pace review | 3 reductions (fatigue), a resume towards the plan, a race-date change |
| Taper and race | Shorter final week; 5K run/walk | Two-week taper; race | Three-week taper (32, 25.5, 20.4 km); race |

## Athlete A: beginner, first 5K

**Scenario:**
- Weeks 1–4: the longer session is cut to 75% at RPE 6, and Thursday of week 2 is missed.
- Week 7: an incomplete GPS recording.
- Weeks 9–10: ill. The illness is reported when they return.
- Weeks 11–12: shorter runs.
- Week 15: the runner rebuilds the plan from their recorded running.

| Wk | Phase | Planned km (min) | Done km (min) | Long planned / done | Sessions planned / done | Notes |
|---:|---|---:|---:|---:|---:|---|
| 1 | Foundation | (45 min) | 5.5 | 15 min | 0 / 0 |  |
| 2 | Foundation | (45 min) | 3.5 | 15 min | 0 / 0 | session proposal kept (2027-01-23) |
| 3 | Foundation | (52 min) | 6.3 | 18 min | 0 / 0 | session proposal kept (2027-01-30); review: offered hold/reduce, chose hold |
| 4 | Foundation | (45 min) | 5.5 | 15 min | 0 / 0 | session proposal kept (2027-01-30); session proposal kept (2027-02-06); review: offered hold/reduce/easy-week, chose easy-week |
| 5 | Foundation | (22 min) | 2.9 | – | 0 / 0 |  |
| 6 | Foundation | (25 min) | 3.3 | 9 min | 0 / 0 |  |
| 7 | Foundation | (28 min) | 2.5 +1 time-only | 10 min | 0 / 0 |  |
| 8 | Foundation | (29 min) | 3.9 | 11 min | 0 / 0 |  |
| 9 | Endurance | (32 min) | (0 min) | 12 min | 0 / 0 |  |
| 10 | Endurance | (38 min) | (0 min) | 14 min | 0 / 0 | review: offered return, chose return |
| 11 | Endurance | (26 min) | 2.4 | – | 0 / 0 |  |
| 12 | Endurance | (29 min) | 2.7 | – | 0 / 0 |  |
| 13 | Endurance | (32 min) | 4.3 | – | 0 / 0 |  |
| 14 | Endurance | (35 min) | 4.7 | 13 min | 0 / 0 |  |
| 15 | Foundation | (45 min) | 6.0 | 15 min | 0 / 0 |  |
| 16 | Foundation | (45 min) | 6.0 | 15 min | 0 / 0 |  |
| 17 | Foundation | (52 min) | 6.9 | 18 min | 0 / 0 |  |
| 18 | Endurance | (45 min) | 6.0 | 15 min | 0 / 0 |  |
| 19 | Endurance | (59 min) | 7.9 | 21 min | 0 / 0 |  |
| 20 | Endurance | (59 min) | 7.9 | 21 min | 0 / 0 |  |
| 21 | Race-specific | (66 min) | 8.8 | 24 min | 0 / 0 |  |
| 22 | Race-specific | (51 min) | 6.8 | 19 min | 0 / 0 |  |
| 23 | Race-specific | (73 min) | 9.7 | 27 min | 0 / 0 |  |
| 24 | Taper | (46 min) | 11.1 | – | 0 / 0 | race; post-race guidance |
| 25 | – | (0 min) | (0 min) | – | 0 / 0 | post-race guidance |
| 26 | – | (0 min) | (0 min) | – | 0 / 0 | post-race guidance |

**Outcomes:**
- **Plan type:** time-based run/walk throughout. There is never fabricated distance or a
  structured session. With about 6–10 km a week of recorded running, the runner never becomes
  established, which needs 10 km a week, so no interval or threshold session is introduced.
- **Lighter weeks:** every fourth week (new); previously none in 25 weeks.
- **Hold (owner amendment):** hold now limits the coming minutes to what was recorded. It was
  chosen in week 3.
- **Easy week (owner amendment):** the shortened long sessions at RPE 6 continued, so week 4's
  review offered an easy week, which was chosen. The plan then rebuilt gradually, from 22 to 38
  minutes, before the illness.
- **Return bridge:** applied once after the illness, then a gradual rebuild. Before Part 3, the
  bridge was offered and stacked three weeks in a row.
- **Rebuild:** the week-15 rebuild starts from the runner's usual recent run length rather than
  week one's 15 minutes. After the illness and bridge, that length was about 15 minutes, so the
  restart is still conservative.
- **Incomplete GPS:** the partial recording shows time only and is not counted as distance.
- **Post-race:** guidance appears in the two reviews after the race; the plan is not changed.
- **Software observations:**
  - **Race-day long session:** the final long session before the 5K is 27 minutes. A 5K at about
    7:30/km takes 35–40 minutes. The readiness card rates this Limited because the plan is
    time-based.

## Athlete B: hybrid half marathon

**Scenario:**
- **Gym:** hard legs on Tuesdays, upper body on Wednesdays, moderate full body on Fridays, logged
  for four weeks before the start and every week.
- **Running history:** eight weeks at 30 km on three runs, then about three weeks away and one
  4 km comeback run. An earlier 10K in 53:00.
- **Weeks 4–6:** watch imports duplicate the long runs.
- **Week 7:** a flexible Saturday is added (three days), and the plan is rebuilt.
- **Weeks 11–12:** gym fatigue. Easy runs are at RPE 7 and 85% of distance; easier sessions are
  accepted.
- **Week 15:** a 10K in 49:00 (official).
- **Week 17:** a Thursday is missed.
- **Week 18:** the runner rebuilds for pace guides.

| Wk | Phase | Planned km (min) | Done km (min) | Long planned / done | Sessions planned / done | Notes |
|---:|---|---:|---:|---:|---:|---|
| 1 | Foundation | 13.0 | 13.0 | 7.8 / 7.8 | 0 / 0 |  |
| 2 | Foundation | 13.0 | 13.0 | 7.8 / 7.8 | 0 / 0 |  |
| 3 | Foundation | 13.8 | 13.8 | 8.3 / 8.3 | 0 / 0 |  |
| 4 | Foundation | 11.1 | 11.1 | 6.6 / 6.6 | 0 / 0 | lighter week |
| 5 | Foundation | 14.8 | 14.8 | 8.9 / 8.9 | 0 / 0 |  |
| 6 | Endurance | 15.9 | 15.9 | 9.5 / 9.5 | 1 / 1 |  |
| 7 | Endurance | 17.5 | 17.5 | 9.5 / 9.5 | 0 / 0 |  |
| 8 | Endurance | 18.7 | 18.7 | 9.5 / 9.5 | 1 / 1 |  |
| 9 | Endurance | 20.1 | 20.1 | 10.1 / 10.1 | 1 / 1 |  |
| 10 | Endurance | 16.1 | 16.1 | 8.1 / 8.1 | 0 / 0 | lighter week |
| 11 | Endurance | 21.6 | 19.2 | 10.8 / 9.2 | 1 / 1 | easier session accepted (2027-03-22); easier session accepted (2027-03-25) |
| 12 | Endurance | 23.1 | 19.6 | – | 0 / 0 | easier session accepted (2027-03-29); easier session accepted (2027-04-01); review: offered hold/reduce, chose hold |
| 13 | Endurance | 19.6 | 19.6 | – | 0 / 0 | lighter week; session proposal kept (2027-04-05) |
| 14 | Endurance | 19.6 | 19.6 | 9.8 / 9.8 | 1 / 1 |  |
| 15 | Endurance | 21.3 | 21.3 | 10.7 / 10.7 | 0 / 0 |  |
| 16 | Endurance | 23.7 | 23.7 | 11.9 / 11.9 | 1 / 1 | review: offered resume, chose resume; performance improvement noted; review: rebuild for pace guides |
| 17 | Endurance | 25.9 | 19.5 | 13.1 / 13.1 | 1 / 0 |  |
| 18 | Endurance | 24.9 | 24.9 | 13.1 / 13.1 | 1 / 1 | review: offered paces, chose paces; performance improvement noted |
| 19 | Endurance | 26.5 | 26.5 | 13.3 / 13.3 | 1 / 1 |  |
| 20 | Endurance | 28.4 | 28.4 | 14.2 / 14.2 | 1 / 1 |  |
| 21 | Endurance | 22.8 | 22.8 | 11.4 / 11.4 | 1 / 1 | lighter week |
| 22 | Endurance | 30.4 | 30.4 | 15.2 / 15.2 | 1 / 1 |  |
| 23 | Taper | 22.8 | 22.8 | 10.6 / 10.6 | 1 / 1 | lighter week |
| 24 | Taper | 10.2 | 31.3 | – | 0 / 0 | lighter week; race; post-race guidance |
| 25 | – | (0 min) | (0 min) | – | 0 / 0 | post-race guidance |
| 26 | – | (0 min) | (0 min) | – | 0 / 0 | post-race guidance |

**Outcomes:**
- **Restart:** about 60% of the earlier 20 km (30 km scaled to two days), held for two weeks
  because the only comeback evidence was one short run. The first three weeks stay easy.
- **Two days:** a controlled session in week 6 (every other week once returning weeks end).
  Never on the Monday long-run day.
- **Short threshold format (owner amendment):** 2–3 × 1 km on 4–5.5 km days, with at least 1 km
  warm-up and 0.8 km cool-down. Sessions now appear on most three-day weeks from week 8 (13
  planned, 12 done).
  - **Before the amendment:** 3 sessions in 24 weeks, because the easy days were too short for
    1.6 km repetitions.
- **Gym pattern:** Tuesdays are recognised as hard lower-body days. Logged Wednesday upper-body and
  Friday moderate days carry no placement cost.
- **Duplicates:** watch imports count once; recorded distance never doubles.
- **Gym fatigue:** easier sessions accepted, one hold while strain was reported, then a gradual
  rebuild and "resume". Before Part 3, holds were offered every week for a month and compounded
  down to about 9 km.
- **Week-7 rebuild:**
  - **Long run:** it starts from the longest run of the last 30 days (9.5 km), not the 13 km run
    from before the break (which gave +88% before the fix).
  - **Weekly volume:** recent weeks are credited, not the older 12-week average.
- **10K result:** recognised as an improvement over the earlier 53:00.
  - **Pace guides:** sessions were effort-guided, so the review explains how to get pace guides
    (new).
  - **After the rebuild:** sessions carry paces from the 49:00 result, never from the 1:59
    target, and a later pace review is offered.
- **Software observations:**
  - **Still a modest build.** The plan peaks at 30.4 km a week with a 15.2 km long run, because
    of bounded growth from a three-week break and the gym-fatigue hold. For a sub-2:00 half the
    readiness card rates this Limited (a longest run below 15–16 km), and says so.

## Athlete C: experienced marathon

**Scenario:**
- **History:** 12 weeks at 65 km on five runs, longest 26 km, a 1:32 half entered manually.
- **Week 8:** a travel week with no runs.
- **Week 12:** the long run is an incomplete GPS recording. The race moves one week later and the
  plan is rebuilt.
- **Weeks 16–17:** accumulated fatigue (RPE 9 sessions, 6.5 easy, 90% of distance); easier
  sessions accepted.
- **Week 19:** a shortened long run.
- **Weekly choices:** the athlete chooses "reduce" whenever offered.

| Wk | Phase | Planned km (min) | Done km (min) | Long planned / done | Sessions planned / done | Notes |
|---:|---|---:|---:|---:|---:|---|
| 1 | Foundation | 65.2 | 65.2 | 26.0 / 26.0 | 0 / 0 |  |
| 2 | Foundation | 68.0 | 68.0 | 26.0 / 26.0 | 0 / 0 |  |
| 3 | Foundation | 71.2 | 71.2 | 26.0 / 26.0 | 0 / 0 |  |
| 4 | Foundation | 56.8 | 56.8 | 20.8 / 20.8 | 0 / 0 | lighter week |
| 5 | Foundation | 72.0 | 72.0 | 26.0 / 26.0 | 1 / 1 |  |
| 6 | Endurance | 74.7 | 74.7 | 27.5 / 27.5 | 1 / 1 |  |
| 7 | Endurance | 78.0 | 78.0 | 28.8 / 28.8 | 1 / 1 |  |
| 8 | Endurance | 62.2 | 0.0 | 23.0 / 0.0 | 1 / 0 | lighter week |
| 9 | Endurance | 78.4 | 78.4 | 28.8 / 28.8 | 1 / 1 |  |
| 10 | Endurance | 78.4 | 78.4 | 28.8 / 28.8 | 1 / 1 |  |
| 11 | Endurance | 78.4 | 78.4 | 28.8 / 28.8 | 1 / 1 |  |
| 12 | Endurance | 63.0 | 40.0 +1 time-only | 23.0 / 0.0 | 1 / 1 | lighter week |
| 13 | Endurance | 72.0 | 72.0 | 28.8 / 28.8 | 1 / 1 |  |
| 14 | Endurance | 75.2 | 75.2 | 28.8 / 28.8 | 1 / 1 |  |
| 15 | Endurance | 78.0 | 78.0 | 28.8 / 28.8 | 1 / 1 |  |
| 16 | Endurance | 62.6 | 56.3 | 23.0 / 0.0 | 1 / 1 | lighter week; easier session accepted (2027-04-25); easier session accepted (2027-04-27); review: offered hold/reduce, chose reduce |
| 17 | Endurance | 45.2 | 40.7 | 16.0 / 0.0 | 0 / 0 | lighter week; easier session accepted (2027-05-02); review: offered hold/reduce/easy-week, chose reduce; readiness warning after repeated reductions |
| 18 | Endurance | 32.4 | 32.4 | 11.2 / 11.2 | 0 / 0 | lighter week; session proposal kept (2027-05-09) |
| 19 | Endurance | 32.7 | 29.5 | 10.7 / 7.5 | 0 / 0 | session proposal kept (2027-05-16); review: offered hold/reduce/easy-week, chose reduce; readiness warning after repeated reductions |
| 20 | Endurance | 23.5 | 23.5 | 7.9 / 7.9 | 0 / 0 | lighter week |
| 21 | Race-specific | 23.5 | 23.5 | 7.9 / 7.9 | 0 / 0 | review: offered resume, chose resume |
| 22 | Race-specific | 25.6 | 25.6 | 8.8 / 8.8 | 0 / 0 |  |
| 23 | Taper | 20.6 | 20.6 | 6.2 / 6.2 | 0 / 0 | lighter week |
| 24 | Taper | 16.5 | 16.5 | – | 0 / 0 | lighter week |
| 25 | Taper | 13.2 | 55.4 | – | 0 / 0 | lighter week; race; post-race guidance |
| 26 | – | (0 min) | (0 min) | – | 0 / 0 | post-race guidance |
| 27 | – | (0 min) | (0 min) | – | 0 / 0 | post-race guidance |

**Outcomes:**
- **Generated plan:**
  - **Volume:** 65 → 78 km by week 7, held at 78 km through the endurance weeks (9–15), and
    81–85 km only in the race-specific weeks (17–21).
  - **Long runs:** 26 → 28.8 km in endurance development → 32 km once race-specific.
  - **Sessions:** progression runs before the session window; threshold doses growing from 2 to
    3 repetitions; marathon-pace blocks.
  - **Before Part 3:** one 78 km plateau from week 9 to week 23, with the long run at 32 km from
    week 6.
- **Travel week:** the plan resumes at the level last run (78 km), with no catch-up.
- **Incomplete GPS:** the long run has time but no counted distance. That week is unknown, not
  lighter.
- **Race-date change:** the plan was rebuilt with completed workouts kept.
- **Fatigue:**
  - **Reductions:** offered only while strain was reported in the reviewed week. Before Part 3,
    they were offered for four weeks after the strain had passed and compounded to 15 km.
  - **A one-off reduction:** goes no lower than about 60% of the original week.
  - **When strain continued after a reduction (owner amendment):**
    - a further reduction (80% of what was recorded) and "Take an easy week" were offered;
    - the athlete reduced twice more (78 → 45 → 32 → 23.5 km);
    - each time, the review warned that training had been reduced more than once with seven and then
      five weeks to race day, and suggested a completion goal or a later race.
  - **After them:** a gradual rebuild, then "resume" towards the plan.
  - **Taper:** it steps down from the recent level (32, 25.5, then 20.4 km in race week). Before
    the fix, the plan climbed into the taper.
- **Software observations:**
  - **The marathon was run off a reduced block.** It followed the athlete's own repeated
    reductions, and the review warned about readiness each time (owner amendment).
  - **Under athlete control:** the plan never overrides the athlete's choices.

## Defects the simulations found (before the Part 3 fixes)

The first run of the same simulations, on the Part 3 generator before the adaptation fixes, found
the following. All are fixed and covered by tests.

| Finding | Effect in the simulation | Fix |
|---|---|---|
| Hold or reduce offered every week for four weeks after strain, compounding | C: 78 → 15 km before a marathon. B: held at about 9 km | Offered only while strain is reported in the reviewed week. A one-off reduction stops at about 60% of the original week; continued strain allows further reduction or an easy week, with a readiness warning near the race |
| A rebuild caps the rest of the plan forever | B: 12 km a week for the last 15 weeks before a half | New "resume" choice. Rebuild averages only representative weeks |
| Return bridge offered and applied three weeks running | A: 60 → 39 → 29 minutes | One bridge per interruption. None after the plan has ended |
| "Progress" offered after one plan week | C, weeks 2–3 | Every week of the window must be planned and exceeded |
| One short comeback run drives a rebuild | B, week 1: 13 → 8.5 km | Weeks holding one run are not representative |
| Long run from an 84-day longest after a schedule change | B: 5.8 → 10.7 km (+88%) | Long runs grow from the 30-day longest run |
| Jump back to the calendar level after a hold, bridge or reduction | B +36%, C +30%, A +50% (minutes) | Gradual rebuild (about 10% a week); the taper steps down |
| A race week credited as normal training when resuming | B: +42% | Resume uses the lower of the planned and the average run |
| Repeated session proposals for the same workout | C: five prompts for one workout | One proposal per workout and plan version |
| Time-based rebuild restarts at week one | A: 33 min → 15 min long session | Starts from the usual recent run length |

The "before" run used the same harness with the Part 3 generator before the adaptation fixes; the
harness did not exist earlier. The tables above are from the Part 3 head.
