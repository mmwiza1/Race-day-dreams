# 0.20 coaching correctness · Handover

## State

- **Branch:** `feature/0.20-coaching-correctness`, from main `b3c13c32` (published 0.19.0-test1 / 32).
- **Part 2 (running programme correctness):** done. See [PART_2_IMPLEMENTATION.md](PART_2_IMPLEMENTATION.md).
- **Part 3 (programme quality and coaching intelligence):** follows on this same branch after the
  owner approves Part 2.
- **Release:** none yet. After both parts are approved: run the existing release CI, bump to
  0.20.0-test1 with version code 33 (32 is used), squash-merge into main and publish through the
  normal signed development release.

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

## Commits

- `47aee1e6`: scheduler and generator fixes (scheduling, returning-runner restart).
- `2245bb54`: readiness across short breaks, wording and regression tests.
- `9fe80980`: documentation (this file and the implementation record).
- `a0319244`: `CONTINUE_CODEX.md` update.
- The commit that records the CI result.

## Verification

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

- Owner review of Part 2, including the policy decisions in section 8 of the implementation record.
- Do not start Part 3, bump the version, merge or publish without approval.
