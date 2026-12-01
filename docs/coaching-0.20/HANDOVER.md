# 0.20 coaching correctness · Handover

## State

- **Branch:** `feature/0.20-coaching-correctness`, from main `b3c13c32` (published 0.19.0-test1 / 32).
- **Part 2 (running programme correctness):** done and accepted for continuation. See
  [PART_2_IMPLEMENTATION.md](PART_2_IMPLEMENTATION.md).
- **Part 3 (coaching intelligence and programme quality):** done. Stop for owner review before
  Part 3A. See:
  - [PART_3_IMPLEMENTATION.md](PART_3_IMPLEMENTATION.md);
  - [COACHING_POLICY.md](COACHING_POLICY.md);
  - [ADAPTIVE_SIMULATION_RESULTS.md](ADAPTIVE_SIMULATION_RESULTS.md).
- **Part 3A (next, after approval):** gym logging and layout corrections from GitHub issue #53
  (owner follow-up of 1 December), plus the Android `GymNowScreenTest` paused-recovery timeout.
  Recommended scope: section 11 of the Part 3 record.
- **Release:** none yet. After Part 3A:
  1. run the existing release verification;
  2. bump to 0.20.0-test1 with version code 33 (32 is used);
  3. squash-merge into main;
  4. publish through the normal signed development release.

  No separate test distribution.

## Part 3 summary

- **Research-based policy:** each rule is labelled research, convention or heuristic. No rule is
  presented as an injury guarantee.
- **Returning runners:**
  - the owner-approved 60/50/35% restarts are refined by representative complete weeks;
  - credit or reduction needs two or more weeks, and one week counts only a little;
  - historical ability comes from representative weeks before the break;
  - a restart is held for two weeks when only a short comeback run exists.
- **Programme shape:**
  - long-run shares by running days (38% on four days, 33% on five, more for the marathon);
  - a useful long run per race;
  - long runs grow from the 30-day longest run;
  - busiest weeks come in the race-specific phases rather than one long plateau;
  - session doses progress, with progression runs early;
  - marathon taper 80%, 65% and 45%.
- **Two-day plans:** a controlled session every other week for established, consistent runners.
- **Beginners:** lighter fourth weeks and realistic run/walk guidance in time-based plans.
- **Hybrid athletes:** only logged hard lower-body weekdays shape placement; logged upper-body days
  carry no cost.
- **Adaptation:** three six-month simulations through the real weekly review found ten defects in
  existing adaptation code, all fixed:
  - compounding holds and reductions, and a rebuild cap that lasted forever;
  - repeated bridges, and false "progress";
  - long-run and weekly jumps;
  - repeated proposals.

  New choices: resume, hold near recent running, and repeat a shorter run/walk level. Post-race
  guidance is added.
- **Readiness and wording:**
  - limited session time lowers the rating, with its reason;
  - starting-volume notes say whether the figure is confirmed manual, older manual or recorded;
  - "Still accurate: confirm my details" is added for manual baselines.
- **Correction:** NHS Couch to 5K is not in the app. The Part 2 record said it was; it is now
  corrected.

## Part 3 commits

- `b2ae2a74`: coaching policy, adaptation fixes and the six-month simulations.
- The documentation commit that adds the Part 3 records and the focused policy tests.

## Part 3 verification

- **Local results:**
  - `:sharedDomain:jvmTest`: 695 passed, 0 failed (including `CoachingIntelligenceTest` with 19
    tests and `AdaptiveAthleteSimulationTest` with 3 simulations);
  - `:domain:test`: all suites passed, with plan snapshots regenerated and reviewed;
  - `:sharedUi:testDebugUnitTest` and `:app:compileDebugKotlin` passed;
  - format check clean.
- **CI:** one focused "Shared Android and iOS checks" run on the final head, to compile and run the
  new tests on Kotlin/Native. Its result is recorded below.
- **Not verified:** the new confirm button is not rendered (no renderer here). Render it at the
  Part 3A or release screenshot gate.

## Outstanding CI failures (carried from Part 2, not assumed environmental)

- **Android `GymNowScreenTest` paused-recovery timeout:** to be investigated in Part 3A.
- **iOS workout-persistence UI step:** investigated from the logs of both attempts (section 10 of
  the Part 3 record).
  - **Most likely:** XCTest automation stalling after the location-permission reset on the hosted
    simulator, together with a suite that nearly fills its 16-minute step.
  - **Not an app startup defect:** startup is verified separately, and four other fresh launches
  succeeded.
  - **Not conclusive:** the result bundle was lost when the step was killed.
  - **Recommended before release verification:** finalise the result bundle within the step,
    record per-test durations, consider splitting the suite. Change the time limit only with that
    evidence.

## Part 2 summary

- **Scheduling:** quality days are scheduled across week boundaries. The Monday / Sunday-long-run
  defect gave 0 sessions in 26 weeks; it now gives 19. Weeks without a possible session say why.
- **Returning runners:**
  - they restart at 60%, 50% or 35% of earlier volume after breaks of 2–4, 4–8 or 8+ weeks, then
    rebuild with the existing bounded growth;
  - recent complete weeks raise the restart, but a single comeback run does not;
  - a recently reviewed manual baseline is respected;
  - in the audit case the first full week drops from 63 km / 21 km long to 38 km / 13 km.
- **Short breaks:** a break of even 9 days no longer removes every structured session from the
  whole plan.
- **0.19 recording quality:** partial and time-only runs count as running, never as inactivity, and
  their missing distance is never zero. Reconciled duplicates count once. This is tested; no
  generator change was needed.

## Part 2 commits

- `47aee1e6`: scheduler and generator fixes (scheduling, returning-runner restart).
- `2245bb54`: readiness across short breaks, wording and regression tests.
- `9fe80980`: documentation (this file and the implementation record).
- `a0319244`: `CONTINUE_CODEX.md` update.
- The commit that records the CI result.

## Part 2 verification

- **Shared and domain tests:**
  - `:sharedDomain:jvmTest`: 674 passed;
  - `:domain:test`: all suites passed;
  - `:sharedUi:testDebugUnitTest` passed;
  - `:app:compileDebugKotlin` passed;
  - format check passed.
- **CI:** one manual run of "Shared Android and iOS checks" (run 46721775190, on `9fe80980`),
  with one re-run of its failed jobs. Neither failure involves coaching code, and the run was not
  re-run again.
  - **Shared code on both platforms passed in both attempts.** Android shared tests and the iOS
    Kotlin/Native shared tests (`:sharedDomain:iosX64Test`, which include the new Part 2 tests)
    passed. So did the iOS shared UI tests, the simulator build, and (in attempt 2) the iOS
    launch and local-database startup check.
  - **Android instrumented UI, both attempts:** 845 of 846 passed. The same gym-screen test failed
    each time: `GymNowScreenTest#explicitPausedRecoveryRetainsTimedActualsAndUnsubmittedFormAtLargeTextInDarkMode`,
    "Gym condition not met in 20 s" (the set form stayed unsubmitted on the emulator). Part 2 does
    not touch gym or UI code. Recorded as an emulator timing failure; this test should be looked at
    separately.
  - **iOS app UI step "Exercise workout persistence through the iOS app":** it hit its 16-minute
    step limit in both attempts. Attempt 1: three tests passed before the limit. Attempt 2: four of
    five passed; `testFavouriteSurvivesRelaunchWithoutLocationPermission` failed with "The fresh
    app did not reach the first-run choice" after 208 s; the suite took 812 s, and the step then ran
    out of time while it was exporting results. Each test takes 65–242 s on the hosted simulator.
    None of these tests exercises plan generation. Recorded as a hosted-simulator speed limit. The
    step's time limit, or the speed of the simulator, should be looked at separately, before the
    release CI for 0.20.

## Next

- **Owner review of Part 3,** including the questions in section 8 of the Part 3 record.
- **No further work without approval:** do not start Part 3A, bump the version, merge or publish.
