# 0.35.0-test1 / 52: checks before release

All tests use invented data. Results of the full Android and iPhone runs, the signed update and exact file sizes are in
`PUBLICATION_EVIDENCE.md` once published.

## Journeys with real storage

`CriticalJourneysTest` has ten journeys. The 0.34.1 ones are unchanged. The HYROX ones cover:

| Journey | What it proves |
| --- | --- |
| `aHyroxRaceLeadsToAPlanAWorkoutAndAnUpdate` | Race and category, programme preview, activation, a mixed workout, history, widgets, an update from the result, backup and restore |
| `aSimulationIsReviewedAndARaceResultIsKept` | A simulation is reviewed, done and kept apart from races. A result is typed, corrected, compared and restored |
| `runsAndStationsAreRecordedOneAtATime` | Parts, a restart in the middle of a run, corrections during and after the workout, one health export |
| `aMixedWorkoutIsEnteredAfterwards` | A class typed in later. A missing time stays unknown |
| `stationBestsFollowTheRaceAndItsCorrections` | Only the same work is compared, a corrected mistake gives the earlier best back, and a changed date, category and target leave recorded work alone |

On an Android 9 emulator, the race form, programme preview, live run and station, simulation review, result form, race day and widgets were
opened with the app's real screens, in light and dark and at 200% text for the main ones. Pictures: [screenshots](screenshots).

The first full run (`5862c0c57`) failed the same 11 tests on Android 9, 15 and 16. After the fixes all 11 pass on a local Android 9
emulator, with 196 other storage, backup and screen tests. GitHub had no Mac free for that run's iPhone tests, so they did not start.

The second run (`0dc6c67aa`) stopped its iPhone tests at compiling: two new test files used `ZoneOffset.UTC`, which only exists on Android.
App code was not affected. All shared tests now type-check for iPhone.

The third run (`388b735b1`) passed Android 9, 15 and 16 and both iPhone builds. One of 36 iPhone tests failed once: the simulator ignored
the drag that closes Apple's Files window. The one permitted repeat passed all 36. The test now drags again if the window is still open.

## The first publishing run was stopped

PR #107 was merged as `8d7c1f8d0`. The signed update check then stopped the release before anything was published. 0.35 adds a `hyrox`
column to the existing `season_races` table, and the check could only prepare 0.34.1 data when a release adds whole tables. The database
change itself was correct. The check now also handles columns added at the end of a table: it leaves out rows that use them before the
update, and requires them to be empty in every existing row after it. Any other change to a shared table is still refused.

The full check then passed on a local Android 9 emulator with the published 0.34.1 APK and a 0.35 release build, both signed with a
throwaway key: 257 rows, every preference and 4 diagnostic events kept.

## Tests shown to catch the fault

Each of these failed on the faulty code and passes now:

- A SkiErg or rower distance typed time-first was not a best at that distance. The past-workout form opens time-first, so this was the usual case.
- During a run, the advice treated the run in progress as the previous one. "Your legs may feel heavy after the sled" was never shown live.
- "Choose your category" stayed on the form after a category was chosen.
- A result just saved was briefly shown with old figures.
- **Android's own backup reader still stopped at format 17.** It would have refused an iPhone 0.35 backup and written HYROX data under the old
  number. The first full run caught it (11 Android 16 tests; the shared tests use other code). Android now takes the number from the shared
  code, and `Conditioning034ScreenTest` backs up and restores a HYROX race and workout with the app's real backup screen code.
- Coaching faults found by following athletes week by week: see "19H notes" in [IMPLEMENTATION_PLAN.md](IMPLEMENTATION_PLAN.md).

## Speed and storage

Middle of nine runs on a **development computer**, with 1,644 stored workouts. A phone is slower. Nothing here says anything about battery use.

| Work | Time |
| --- | --- |
| Add or update the HYROX workouts of a programme | 19 ms |
| Assess all stations | 8 ms |
| HYROX overview | 26 ms |
| Bests of all eight stations | 20 ms |
| Restore a small backup | 20 ms |

A backup holding one workout of runs and stations and no programme is 24,955 bytes. An empty one is 1,927 bytes.
`Hyrox035SimulationTest.largeHistoriesStayQuick` repeats the first four and fails if one becomes much slower.

## Still open

- **Needs a real phone:** the checklist in `TEST_BUILD.md`, USER-BUG-001 (Health Connect on a Samsung phone), Android 17, Apple Health, block
  timers and notifications, battery use and screen readers.
- One unexplained Compose crash on an Android 9 emulator (0.34.1). It has not come back.
- The iPhone recording test sometimes stalls on the build machine.
- The update test stores rows in 74 of 79 tables; the reasons for the rest are in `scripts/upgrade-fixture.json`.
- Some exercise pictures are deferred, beginners have few pulling exercises, strength progression is cautious, and two programme builders exist.
- Exercises that replace a station keep the same repetitions until the athlete changes them.
