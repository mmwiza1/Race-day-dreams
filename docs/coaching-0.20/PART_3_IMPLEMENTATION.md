# Part 3 · Coaching intelligence and programme quality

**Where it stands:**
- **Branch:** `feature/0.20-coaching-correctness`, continuing from Part 2 (`bf96ed31`).
- **Target:** 0.20.0-test1 / 33, after Part 3A.
- **Not done:** the version is unchanged, nothing is merged or published, and no full CI was run.
- **Next:** stop for owner review before Part 3A.

**Companion documents:**
- [COACHING_POLICY.md](COACHING_POLICY.md): research, conventions and heuristics, by area.
- [ADAPTIVE_SIMULATION_RESULTS.md](ADAPTIVE_SIMULATION_RESULTS.md): three six-month adaptive athletes.
- [HANDOVER.md](HANDOVER.md).

**Reading the numbers:** all examples are synthetic athletes run through the production code. They
are software outcomes, not predictions or injury claims.

## 1. Inputs reviewed

- **Part 2:**
  - [PART_2_IMPLEMENTATION.md](PART_2_IMPLEMENTATION.md) and its handover;
  - the policy questions in section 8, which the owner has since decided.
- **December 2026 app review (section 4):**
  - long runs at 41–45% of four- and five-day weeks;
  - a 15-week plateau for the experienced runner;
  - no lighter weeks in time-based beginner plans;
  - no end-to-end simulation of missed or adapted sessions.
- **The owner's November 2026 running-engine audit:**
  - its research comparison;
  - the two-run gate;
  - the 30-day single-run guide;
  - the taper references;
  - its validation cases.
- **Earlier audit item R-01:** contradictory readiness wording, fixed in 0.17 (`a8d17a5a`). It was
  re-checked here and is covered by a new simulation invariant.
- **GitHub issue #53:** read only to scope Part 3A. No gym-logging changes were made.

**Correction to Part 2:**
- **The record was wrong.** Section 5 of the Part 2 record said NHS Couch to 5K was "unchanged".
- **There is no NHS programme in the app.** The beginner progression is original, and
  `LICENCES_AND_ATTRIBUTION.md` keeps NHS Couch to 5K as future work pending licence checks.
- **Part 3 is consistent with that.** It keeps the original run/walk progression and adds nothing
  from NHS.

## 2. Research

[COACHING_POLICY.md](COACHING_POLICY.md) lists the sources and labels each policy as research,
convention or product heuristic. The main research findings:

**Load and long runs:**
- single-run spikes beyond the 30-day longest are associated with injury, while week-to-week change
  is not (Frandsen 2025);
- a graded 10% rule did not reduce novice injuries (Buist 2008);
- longer long runs and more volume were associated with faster half and full marathons without
  more injury (Fokkema 2020).

**Breaks, intensity and tapering:**
- detraining is measurable within 2–4 weeks (Mujika and Padilla 2000; 2024 review);
- most training should be easy, with smaller amounts of harder work (Seiler; Oliveira 2024);
- a taper of about two weeks with 41–60% less volume works best in pooled analyses (Bosquet 2007;
  Wang 2023).

**Strength:**
- strength work helps running economy (Blagrove 2018);
- concurrent training interferes mainly with explosive strength.

**Not established by the research:**
- no single percentage is an injury threshold;
- no ideal long-run share is established;
- there is no direct trial of two against three or more runs a week.

## 3. Owner-approved decisions and how they were applied

| Decision | Implementation |
|---|---|
| Keep the 60/50/35% restart fractions and improve them with recent demonstrated tolerance | `ReturningRunner`: representative weeks; credit or reduction from two or more representative weeks; one week capped (+15 points, never lower); a two-week hold without representative evidence; historical ability from pre-break representative weeks |
| A short comeback run must not justify a demanding first week or long run | The restart is held for two weeks; the long run is held at the restart (no 10% step) |
| Shorter interruptions with reduced tolerance | Breaks from 10 days. Two representative weeks below the fraction set the start (+10%) |
| Unavailable history is not inactivity | Unchanged. Unknown weeks are excluded, and the notes ask for corrections |
| Credit genuine recent training, not one large week or run | Averages of representative weeks (up to three), never the best week. Rebuild, resume and credit all average |
| Complete calendar window vs representative week | Separate test in `ReturningRunner.representative` and in the block reassessment |
| No catch-up | Unchanged rule; a simulation invariant now checks it every week |
| Weekly review can hold, rebuild or reduce from reliable evidence | Holds and reductions only on fresh strain, with a 60% floor and a gradual rebuild after them; one bridge per break; new resume, hold-near-recent and repeat-level choices |
| Preserve the preferred long-run day | Unchanged. The scheduler keeps it and explains a week without a session (Part 2). No silent weekly move |
| Manual baselines: keep the 21-day threshold and allow confirmation | "Still accurate: confirm my details" re-saves the same entry, which renews its date. Plan notes distinguish confirmed manual, older manual and recorded evidence |
| Two-day programmes: controlled quality when justified | Controlled sessions every other week (established, 8 consistent weeks, at least 20 km a week). Beginners, returning weeks, Zone 2 and general fitness stay easy |
| Keep NHS Couch to 5K and Zone 2 | Zone 2 and general fitness stay easy-only (tested). There is no NHS programme in the app (see section 1) |

## 4. Implementation changes

All in shared `commonMain`, so Android and iOS behave the same.

### Generation (`OriginalTrainingPlanGenerator`)

**Returning runners and the current level:**
- the Part 2 re-entry is refined (above);
- the restart is held for two weeks when no representative week exists;
- without a break, recent representative weeks below 75% of the 12-week average start the plan
  from them (+10%); weeks at or above 110% are credited and raise the target floor.

**Long runs:**
- share of the week by running days, with +7 points for the marathon;
- a minimum useful distance per race;
- phase caps of 80%, 90% and 100%;
- a duration ceiling when an easy pace is known;
- a growth limit by running days, with existing long runs held within the earlier 70%;
- the 30-day longest run from the new `PlanRequest.recentLongestKm` (computed by
  `RunningPlanCoordinator`);
- each limit is explained in the notes.

**Volume and sessions:**
- **Peak timing:** foundation and endurance-development weeks are limited to 85% and 93% of the
  busiest week, so the peak comes in the race-specific and peak phases.
- **Two-day plans:** readiness and alternate-week sessions, with their own explanations.
- **Progression runs:** in the eight weeks before the session window, every other week, never in
  cutback weeks or a distant foundation.
- **Dose progression:** session doses grow with each template's use (`QualityWorkouts.build`
  `occurrence`).
- **Marathon taper:** 80%, 65% and 45%.

**Beginners:**
- time-based plans have lighter fourth weeks;
- run/walk guidance grows gently;
- rebuilt run/walk plans start from the runner's typical recent run length.

**Gym and notes:**
- **Gym days:** `GymPattern` projects logged hard lower-body weekdays and treats logged light gym
  days as having no placement cost (`ConstraintScheduler`, `lightGymDays`). Sessions after
  projected leg days are shorter threshold sessions and say why.
- **Starting-volume note:** says whether the figure is confirmed manual, older manual or recorded,
  and names weeks with incomplete recordings.
- **Race day:** a post-race recovery note.

### Adaptation (`WeeklyCoaching`, `BlockReassessment`, `AdaptiveCoaching`)

**Hold, reduce and the gradual rebuild:**
- offered only with a strain signal in the reviewed week;
- reductions floor at 60% of the reviewed week's original prescription;
- after a hold, reduction or bridge, the following weeks rebuild by about 10% a week from the
  adjusted level (never above the plan), and step down through the taper.

**Return bridge:** one per interruption; none when nothing remains; each bridge week rises at most
about 10%.

**Block reassessment:**
- only representative weeks (two or more runs) count towards averages;
- "progress" needs every week of the window planned and exceeded;
- **new choices:**
  - `resume`, back towards the original plan;
  - `hold-progression`, holding near recent running while runs are being missed;
  - `repeat-level`, for run/walk plans;
- weeks before the plan started are no longer reported as missing.

**Reviews and proposals:**
- **Post-race observation:** for three weeks after the race.
- **Pace guides:** an effort-guided plan with improved results is told how to get pace guides.
- **Session proposals:** one per workout and plan version, so the runner is not prompted again after
  deciding.

### Readiness (`PlanFeasibility`)

- When three or more weeks were cut to the runner's session time, the rating drops to Limited.
- That reason is given, with a "more time or a later race" alternative.
- The R-01 rule (only Supported preparation may say "prepares you to finish") is unchanged. It is
  now also checked on every simulated plan version.

### Interface

- `SharedManualBaselineScreen` gets a "Still accurate: confirm my details" button and one sentence
  explaining the 21-day window. Both platforms use this shared screen.
- **Not rendered:** no renderer is available in this environment, so this is a verification limit
  (see section 9).

## 5. Before and after (production generator, same synthetic inputs)

| Athlete | Before (`bf96ed31`) | After (Part 3) |
|---|---|---|
| Audit returning runner (60 km, 20 days off, one 3 km run) | First full week 38.4 km, long 13.2 km | 36.0 km, long 12.0 km, held for two weeks, then rebuilds to 78 km |
| 60 km runner, 10-day break, then two 20 km weeks | Restarts at 48 km, long 20 km | 22.1 km, long 8.1 km; rebuilds to 64 km by week 23 |
| Experienced marathon (60 km, 5 days) | 78 km from week 9 to week 23 (15 weeks); long run 32 km from week 6 | 60–66 km in foundation (long 25.6), 72 km in endurance (long 28.8), 75–78 km once race-specific (long 30–31). Progression runs early; threshold 2 → 3 repetitions; taper 62 / 50 / 21 km |
| Intermediate half (30 km, 4 days) | 39.9 km with an 18 km long run (45%) for 18 weeks | 34 km, then 37 km, then 40 km by phase; long 16 km (40%) |
| Two-day 10K (24 km, consistent) | No sessions; long 14 of 28 km | A session every other week; long 12.6 km |
| Beginner 10K (no evidence) | No lighter week in 26 weeks | Every fourth week about 80% |
| Hybrid half (30 km, 3 days, gym) | Long 19 km (49%) | Long 16–17.6 km (45%) |
| Experienced 5K (45 km, 5 days, 16 km long) | Long 16 km | Unchanged: the runner's own long run is kept |
| Audit Monday/Sunday patterns (Part 2) | 19 sessions | Experienced 19; intermediate 17–19 (a cutback week can be too short for a session) |

The `:domain` whole-plan snapshots were regenerated, and each diff was reviewed against these
policies.

## 6. Six-month adaptive simulations

See [ADAPTIVE_SIMULATION_RESULTS.md](ADAPTIVE_SIMULATION_RESULTS.md).

**Coverage:**
- **Athletes:** A (beginner), B (hybrid) and C (marathon) are fed through the real weekly review and
  decisions.
- **Scenarios:**
  - missed sessions and weeks;
  - illness and travel;
  - partial GPS;
  - watch duplicates;
  - schedule and race-date changes;
  - gym fatigue;
  - an improved 10K;
  - the taper and post-race weeks.

**What the first run found:** ten adaptation defects, all in existing code, including:
- compounding holds and reductions (78 → 15 km before a marathon);
- a rebuild that capped the plan forever;
- repeated return bridges;
- "progress" offered after one week;
- an 88% long-run jump after a schedule change.

**Final result:** all ten are fixed, and the final runs have no findings.

## 7. Tests and results

**New tests:**
- **`CoachingIntelligenceTest` (23 tests), one or more per policy, including the four owner
  amendments in section 8:**
  - returning: the hold, reduced tolerance, single-week cap and recent credit;
  - the 30-day longest run;
  - two-day eligibility;
  - long-run shares, peak timing, dose progression and progression-run timing;
  - the marathon taper;
  - beginner lighter weeks and run/walk guidance;
  - the gym pattern;
  - adaptation: fresh-strain hold, gradual rebuild, one bridge, no early progress, one proposal per
    workout, post-race guidance;
  - the readiness time limit;
  - the provenance wording.
- **`AdaptiveAthleteSimulationTest` (3 six-month simulations):** an invariant check runs every
  week, plus assertions per athlete.

**Updated contracts (each change is deliberate and explained in the test):**
- **Two-day plans:** now get alternate-week sessions (`QualityWorkoutEngineTest`, `CrossWeekSchedulingTest`,
  `ReturningRunnerTest`).
- **Long-run shares:** `TrainingPlanSafetyTest`, `CrossWeekSchedulingTest`.
- **Progression runs:**
  - they are not structured sessions in the fixtures;
  - `WeeklyCoachingTestSuite`: no progression run beyond 28 weeks out, and no race-specific
    intensity beyond 20 weeks.
- **Hold and bridge replacements** (`WeeklyCoachingTestSuite`): they may lower later weeks for the
  gradual rebuild, never raise them, and bridge weeks stay easy.

**Local results:**
- `:sharedDomain:jvmTest`: 699 passed, 0 failed.
- `:domain:test`: all suites passed, including `CoachingTestSuite` (29,763 checks), `WeeklyCoachingTestSuite` (96),
  `SixMonthAthleteTestSuite` (4,226) and `TrainingRecoveryTestSuite` (321).
- `:sharedUi:testDebugUnitTest` and `:app:compileDebugKotlin` passed.
- `scripts/format-code.py --check` is clean.

**Kotlin/Native (CI run 46763135942 on `035b1965`):**
- **Failure:** `apple-shared` failed at "Compile and test the real shared code for this simulator
  architecture". `:sharedDomain:compileTestKotlinIosX64` reported "Unresolved reference
  'minusWeeks'" in the two new test files.
- **Cause:** a genuine defect in the Part 3 test code, not the earlier iOS UI timeout. The shared
  `LocalDate` (`expect class`) has `plusWeeks` and `minusDays` but no `minusWeeks`, so it compiled
  on the JVM (where `LocalDate` is `java.time.LocalDate`) but not on Kotlin/Native. Production code
  was not affected.
- **Fix:** every use in the tests is replaced with `minusDays(7L * n)`.
- **Similar risks checked:** a search for other JVM-only calls in the Part 3 diff (`minusWeeks`,
  `toSortedMap`, `String.format`, `LocalDate.isBefore/isAfter`) found none. The one `isBefore` is on
  the shared `Instant`, which has it.
- **`android-shared` in the same run:** shared JVM and domain suites passed, and 845 of 846
  instrumented tests passed. The only failure is the `GymNowScreenTest` paused-recovery timeout
  (section 10), now seen in three of three runs.
- **Not yet confirmed on CI:** the fixed head has not been compiled on Kotlin/Native. That needs
  one focused "Shared Android and iOS checks" run, deliberately not started here (no unnecessary
  CI). It should be the first CI step of Part 3A, or run on request.

## 8. Owner policy decisions after review (amendments applied in Part 3)

The owner answered the five questions raised in the first version of this record. Each answer is
implemented and covered by a focused test in `CoachingIntelligenceTest`, unless noted.

| # | Owner decision | Implementation | Test |
|---|---|---|---|
| 1 | Shorter controlled threshold sessions on suitable 4–5 km days, if warm-up, recovery and cool-down fit | `QualityWorkouts.build`: on 4–5.5 km days, threshold is 2–3 × 1 km with a 90 s jog, at least 1 km warm-up and 0.8 km cool-down. Below about 4.1 km the day stays easy | `fourToFiveKilometreDaysGetAShortControlledThresholdSession`; athlete B now gets 13 sessions instead of 3 |
| 2 | Readiness warnings after repeated reductions close to an event | `WeeklyCoaching`: when strain continues after an earlier hold, reduction or easy week, within eight weeks of race day, the review warns that training has been reduced more than once and that missed training is not made up. It adds the readiness effect of the reduction when the rating would drop | `AdaptiveAthleteSimulationTest` (athlete C) |
| 3 | Keep the 70% existing long-run exception only with recent reliable evidence of tolerance, never for returning runners on historical mileage | `OriginalTrainingPlanGenerator`: the long run is held up to 70% only with a counted run at least that long in the last 30 days, or a manual baseline confirmed within 21 days, and never after an interruption; otherwise the growth limit applies | `theSeventyPercentLongRunExceptionNeedsRecentReliableEvidence` |
| 4 | Hold must work on time-based run/walk programmes | Hold limits the coming weeks' minutes to the time recorded in the reviewed week (reduce: 80% of it), followed by the gradual rebuild | `holdShortensRunWalkMinutesToWhatWasRecorded` |
| 5 | Heuristics provisionally approved, but the 60% floor must not prevent further reductions, rest or rebuilding under continued strain | The floor applies to a one-off reduction only. If strain continues after an earlier hold, reduction or easy week (within three weeks): reduce is 80% of what was recorded (no floor), "Take an easy week" is offered (about half, all easy, then the gradual rebuild), and the recommendation suggests an easy week or rest, and advice from a qualified health professional for pain or illness. Rebuild and resume remain available once strain is no longer reported | `aOneOffReductionStopsAtSixtyPercentButContinuedStrainCanGoFurtherOrRest`; simulations A and C |

**Plan snapshots after the amendments:** the reviewed `:domain` whole-plan snapshots change in two
ways:
- 4–5.5 km days that previously held only strides now carry the short threshold session;
- a short-horizon plan without recent long-run evidence keeps its long run within the growth limit.

## 9. Known limitations

- **The heuristics are not validated on individuals.** No physiological outcome is modelled.
- **Representative weeks need about 60% of the usual runs.** A runner who changed frequency
  deliberately may see fewer weeks credited at first.
- **Gym projection uses logs only.** It needs two hard lower-body sessions on the same weekday in
  four weeks. A planned gym programme's future sessions are not yet read.
- **Effort-based paces until a rebuild.** Sessions get paces only from results inside the 84-day
  window when the plan is built; improved results suggest a rebuild rather than changing sessions
  in place.
- **The confirm button has not been rendered.** Actual renders, including large text and dark
  mode, are needed at the release screenshot gate (Part 3A or release).
- **CI failures carried from Part 2 are not fixed here** (section 10).
- **Hybrid athletes returning from a break still build modestly.** Athlete B peaks at 30 km with a
  15 km long run for a sub-2:00 half. The readiness card rates this Limited and says why.

## 10. CI limitations carried from Part 2

The failure evidence is preserved in run 46721775190 (both attempts) and in
[HANDOVER.md](HANDOVER.md).

**Android `GymNowScreenTest#explicitPausedRecoveryRetainsTimedActualsAndUnsubmittedFormAtLargeTextInDarkMode`:**
- **Failure:** "Gym condition not met in 20 s" in both attempts.
- **Status:** not assumed environmental. To be investigated in the Part 3A gym logging checkpoint,
  as the owner directed.

**iOS "Exercise workout persistence through the iOS app" (investigated from logs only, no
re-runs):**
- **Attempt 2:**
  - 4 of 5 tests passed;
  - `testFavouriteSurvivesRelaunchWithoutLocationPermission` failed with "The fresh app did not
    reach the first-run choice";
  - the 812 s suite then ended inside the 16-minute step limit while the result bundle was being
    written.
- **Attempt 1:** the same test **passed** (344 s), and the step ran out of time during the fourth
  test.
- **The failing launch follows a test-state operation.** `freshApp(resettingLocation: true)` calls
  `resetAuthorizationStatus`, which terminates the app. The relaunch then shows:
  - XCTest "Setting up automation session" for 48 s;
  - "Wait for app to idle" for about 60 s;
  - **"Unable to monitor animations / Unable to monitor event loop"**;
  - accessibility snapshots taking 29 s and 51 s each.

  The 30-second wait for "Make today yours" expired while a snapshot was still being taken.
- **App startup is verified elsewhere:**
  - the separate "Launch the iOS app and verify local database startup" step passed in both
    attempts;
  - the other four fresh launches in the same run reached the first-run screen.
- **Time budget:**
  - setup takes about 2 minutes, and each test spends 40–60 s in XCTest automation setup;
  - five tests take 13.5–15 minutes on the hosted simulator;
  - the result bundle is not finalised when the step is killed (the export step reports "Info.plist
    does not exist").
- **Assessment:**
  - **Most likely:** a test-infrastructure limitation (the hosted simulator's XCTest automation
    after a permission reset), together with a step time budget the suite now nearly fills.
  - **Unlikely:** an app startup defect, given the evidence above.
  - **Not conclusive:** the result bundle, including the failure screenshot and hierarchy, was lost.
- **Recommended before the release verification (no change made in Part 3):**
  - run `xcodebuild` under its own shorter timeout, so the result bundle is finalised and exported
    on failure;
  - record per-test durations;
  - consider splitting the suite into two invocations, each with its own budget;
  - change the time limit only with this evidence in hand.

## 11. Recommended Part 3A starting scope (GitHub issue #53, owner follow-up of 1 December)

1. **Exercise rows in the historical strength workout editor:** names get enough width, with
   compact accessible edit and remove actions, and no wrapping one letter per line.
   - **Check:** narrow screens, large text, and dark and light mode.
2. **Explicit "Save exercise" and "Add another exercise":** a compact list of saved draft
   exercises, and "Finish workout" as the only final save.
3. **No silent loss of sets:**
   - when switching exercise or leaving the editor;
   - repeated saves are idempotent;
   - session deletion becomes a confirmed secondary action.
   - **Investigate first:** check the handler before claiming a persistence defect.
4. **Then the equivalent planned and Gym Now flows,** where they share the same controls.
5. **The Android `GymNowScreenTest` paused-recovery timeout**, as part of this checkpoint.
6. **The confirm-details render evidence from Part 3,** captured at the same screenshot gate.

**Out of scope:** Health Connect performance, native iOS floating navigation, the wider Strength
redesign and GPS architecture.
