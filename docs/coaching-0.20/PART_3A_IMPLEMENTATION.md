# Part 3A implementation checkpoint

Status — partial implementation, unverified. Release authorisation covers completion, final gates,
merge and publication. No additional owner approval is needed to continue.

Recovered remote head fa886a8b. Parts 2 and 3 are preserved. The worktree is /tmp/rdd-020,
on feature/0.20-coaching-correctness. A normal worktree checkout in /workspace failed with
"No space left on device". The root filesystem has approximately 42 MB available, so this
checkout and its build outputs use /tmp. Preserve commits remotely before the environment ends.

## Findings

The historical logger's exercise name receives the remaining width after two unconstrained
text buttons containing the full exercise name. At narrow widths those actions consume the row.
The proposed layout uses a labelled overflow menu and moves it below the name at enlarged text.

The existing switchExercise handler calls draftBlocks before changing exercises and retains
explicitly added sets. It blocks changing exercises with an unsubmitted or edited set.
Silent loss in that handler was not demonstrated. This does not establish navigation or
process-death protection for the whole historical form.

## Work in progress

- Exercise actions are compact Edit/Remove menu items with exercise-specific accessibility labels.
- Save exercise commits entered sets into the existing saveable workout draft and acknowledges it.
- Add another exercise reuses the existing picker.
- Saved draft exercise rows are separate from the current entry.
- Finish workout asks to include a current unsaved exercise, then requires the final finish action.
- One saveable workout ID is reused across final-save retries.
- Session deletion moves under Workout options with explicit confirmation.

These changes need actual compilation, regression tests and visual inspection before being treated
as complete. Existing UI tests still need their final-save labels and explicit draft-save steps
updated while preserving persistence assertions.

## Remaining required work

1. Finish and verify draft dirty-state handling, Save/Discard/Cancel switching, navigation and
   interruption safeguards. Check editing an existing saved row, same-exercise repeated entry,
   removals, validation failures and totals.
2. Confirm Gym Now paused timed-set test root cause using logs and focused reproduction. No
   timeout increase or assertion removal has been made.
3. Verify fa886a8b on Kotlin/Native. Investigate the iOS persistence XCTest timeout and preserve
   result bundles with targeted workflow changes justified by evidence.
4. Capture historical logger long names, light/dark and 200%, and manual baseline confirmation.
5. Run focused storage, backup and UI journeys, then full integrated Android/iOS release gates.
6. Verify version code 33 availability, prepare 0.20.0-test1 metadata and release notes, use one PR,
   squash merge only after green exact-source checks and verify signed publication and upgrade.

## Validation

git diff --check passed. Compilation was started with the cached SDK/JDK and offline Gradle,
using /tmp build outputs. It completed successfully in 3m 29s (44 tasks), recorded in /tmp/rdd-020-compile.log.
Implementation checkpoint is b84b771665128a1b575f5857b4178e9b86fcc8b0.
No focused test, renderer or CI pass is claimed. No app version or workflow was changed.
Physical GPS acceptance from 0.19 remains outstanding.


## Integration continuation · 3 December

[Draft PR #59](https://github.com/mmwiza1/Race-day-dreams/pull/59) represents Part 2,
Part 3 and Part 3A on the existing branch. Commit `0d32a0e4` adds explicit
switch choices, saved-state counts, a discard confirmation, version 0.20.0-test1 / 33,
release notes and focused verification changes. Commit `9e16bc67` preserves the
hidden draft and its planned date, shows the last working set in the saved exercise
rows, marks duplicated sets as unsaved, and adds check coverage for cancelling
discard and confirming an unchanged baseline.

- The original Android log shows that the first timed set remained in the form
  with zero saved actuals, no error, and an active workout. The targeted test now
  checks that Save is visible and enabled and invokes its accessibility action
  before asserting persistence. The original physical tap failure's cause
  remains uncertain.
- [Draft CI](https://github.com/mmwiza1/Race-day-dreams/actions/runs/46771343788)
  compiled and tested the shared code on Kotlin/Native at `0d32a0e4`. All five
  iOS persistence tests passed in approximately 560 seconds, and the result
  bundle uploaded. The workflow retained its test coverage and the longer step
  allows result export. Android's first attempt stopped before tests on a
  Maven Central HTTP 429 for Kotlin standard-library metadata. A job-only
  retry passed dependency resolution and the shared regression step.
- Local release-note and Android gate script checks passed. All 78 schema
  tests passed and the 20 shared migration boundaries match Android.
- Final application and instrumentation builds, focused runs and visual
  review are underway in `/tmp/rdd-020`. The worktree and temporary output
  can disappear between environments. Check their existence and free space
  before recreating them. Keep the repository's release gates in place.

The local 0.20 candidate assembled both Android APKs. On API 28, the manual baseline
confirmation submitted the existing values in light mode and dark mode at 200%.
The inspected captures show the full confirmation label and its outline in both modes.
[Light capture](review/manual-baseline-confirmation-light.png) ·
[Dark capture at 200%](review/manual-baseline-confirmation-large.png)

The API 35 draft retry failed on two interaction steps. The exercise query and
its result shared the same text, so the historical test now selects the clickable
result. The timed Gym Now Save assertion failed on visibility after text input.
The test now closes the keyboard before the Save and Pause steps. The preceding
test revision passed the timed recovery checks locally on API 28. Verify the
updated revision before relying on this correction, especially on API 35.

The API 28 light-mode historical journey passed. It saved Rope Pressdown to the
draft without creating a history record, rejected a repeated Save exercise action,
kept the draft through Back and Hide workout form, and included a separate timed
Ski Ergometer entry at finish. The final history record retained both sets and
their measurement types. The inspected [saved exercise rows](review/historical-multi-exercise-light.png)
show readable exercise names and distinct performance summaries. The same journey
passed in dark mode at 200% text on a 320 dp-wide API 28 viewport. The
[large-text capture](review/historical-multi-exercise-large.png) shows the exercise
actions reflow below each summary while both names stay readable. One normal-size
dark run aborted with a local software emulator ART trap. The large-text test
completed on the same build. The full pinned formatting check and the latest
Android instrumentation APK build also passed.

The updated timed Gym Now pause/recovery test passed in the same focused API 28
run as the 200% history test (2 tests). It retained both timed actuals and the
unsubmitted fields across pause, fresh model attachment and recovery. The API 35
regression and final Apple gates are still required on the candidate.

## Full release gate · first ready run

On `a07adbdb`, the [API 35 full gate](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47058095876/job/144086450776)
passed the timed Gym Now recovery and the multi-exercise historical tests. The
canonical capture journey failed on API 28, 35 and 36 after entering an unsaved
distance and pressing Back. The new draft guard remained on the logger, so the
next Strength destination was absent. The capture test now explicitly exercises
the discard confirmation before continuing. The API 35 custom-exercise
large-text test failed to display the next validation message after name entry.
It now closes the keyboard and verifies the Save button is displayed and enabled
before submitting again. Both assertions and both production flows are retained.

The separate normal dark-mode API 28 batch passed all three history interaction
tests, including recorded set ordering, PB evidence and editing while retaining
the original start time and duration. All 46 focused strength-draft, planned-gym
association and backup/restore tests passed on the JVM. In the
[Apple gate](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47058096016),
Kotlin/Native shared tests and the unsigned iPhone and universal simulator build
job passed on `a07adbdb`. The full Apple gate passed, including all five XCTest
persistence tests (565.624 seconds, zero failures). The Android instrumentation
APK rebuilt, pinned formatting and screenshot-source checks passed, and the
updated custom-exercise validation passed on local API 28.
The local canonical journey got past week selection once the viewport matched CI.
The software emulator stopped producing screenshots after the timed strength form;
no local pass is claimed for the complete capture journey. Use the accelerated
CI results to verify the discard correction and canonical screenshot set.

## Exact-head checks and iOS suite isolation

The Android API 28/35/36 suite passed on `32a7dbf1`. The formatting-only retry
resolved a Maven Central HTTP 429. GitHub committed 524 verified canonical
screenshots as `82ba1161`, with source commit `32a7dbf1`. The capture commit
contains only the screenshots and source metadata. The recorded fingerprint
matches the tree and the affected canonical strength screens were visually
reviewed. The [exact-head Android gate](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47072815554)
passed every job after a single API 35 retry for the official result date-picker
test. Its upgrade fixture preserved data across the in-place update and rejected
a downgrade and a differently signed APK.

The [exact-head Apple gate](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47072815457)
passed Native tests, the unsigned iPhone build and the universal simulator build.
The first simulator run was cancelled during startup. In the job-only retry,
the favourite workout and location-permission test passed after 324 seconds;
XCTest then reported process termination and launch failures in two other
tests. Both tests subsequently passed after XCTest relaunched, but the overall
command failed. The job ended at its outer timeout. The logs establish automation
failures; they do not establish why the simulator failed to terminate or launch.

The revised Apple workflow runs the long permission-and-relaunch case last in
its own XCTest invocation. A skip filter on the first invocation and the matching
only filter on the second retain the complete suite. Both invocations contribute
to the exit status and retain individual logs and result bundles. The isolated
case's seven-minute allowance covers the observed 324 seconds. The step budget
accounts for starting XCTest twice and the job budget leaves time to upload
evidence after a slow compile or boot. No test source or application source changed.
Bash syntax and mocked success/failure propagation passed locally. Confirm the
real unfiltered combined coverage and exact-head gates on GitHub before merge.

## Published release · 3 December 2026

- [PR #59](https://github.com/mmwiza1/Race-day-dreams/pull/59) passed
  [Android](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47094309414) and
  [Apple](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47094309434) release
  gates on `e51fbebef657e55e1aa3a20df36e8112d0978b15`. The squash merge
  `e1f8a020b4a35f1ab7935ed9cbbc6cfcfd362406` has the same source tree.
- The [post-merge release gate](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47104780158)
  passed 891 instrumentation tests per API 28/35/36, schema and upgrade checks,
  all five iOS UI tests and unsigned iPhone and universal iOS simulator builds.
  The production coaching generator and weekly coaching suites passed 29,763
  and 96 checks respectively. The earlier six-month simulation results are in
  [ADAPTIVE_SIMULATION_RESULTS.md](ADAPTIVE_SIMULATION_RESULTS.md).
- The [rolling development release](https://github.com/mmwiza1/Race-day-dreams/releases/tag/development)
  contains the non-debuggable `org.racedaydreams` APK for 0.20.0-test1 / 33.
  Downloaded versioned and latest assets matched their checksums and each other.
  The downloaded APK verifies with the pinned signing certificate
  `e7af758a8ff6732ee5fd2e19ab34a85bad1d283ec8b277d83813d7c66afd929d`.
  The APK SHA-256 is
  `16bb386d225383d8424b35db0e7fb0cc6a62658ce88ce268c7902aed29140d04`.
  The update manifest and build info match the release source, APK bytes and
  version code. Downloaded iOS archives match their aliases and published
  checksums and contain bundle version 0.20.0 / 33.
- The API 35 upgrade fixture preserved representative historical data and
  rejected both a downgrade and a differently signed update. It uses throwaway
  keys. On an isolated API 28 emulator, the downloaded signed 0.19 APK installed
  and the downloaded signed 0.20 APK updated it in place. Android reported the
  expected version codes 32 and 33 and preserved the first installation time.
- [Compact historical gym rows](review/historical-multi-exercise-large.png) and
  [baseline confirmation](review/manual-baseline-confirmation-large.png) were
  visually reviewed at 200% text. All 524 required canonical captures passed
  source and file validation. Physical Galaxy S24 GPS acceptance and physical
  iPhone verification remain outstanding.
