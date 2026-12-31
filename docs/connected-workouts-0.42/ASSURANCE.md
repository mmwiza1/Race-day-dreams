# 0.42: what was checked, and how far it can be trusted

**Every imported workout here is invented.** No Samsung, Garmin or Apple watch, and no real health app, has been used. The words mean:

| Word | What it proves |
| --- | --- |
| Documentation | What a maker says. Not that it happens |
| Invented record | Our code handles a record of this shape |
| Emulator, simulator | The app works on that system |
| Real phone | It works for people. **Still open for all of 0.42** |

## Twenty situations

"Both" means shared code whose tests run on the computer and on Apple's system. Tests named with a letter: **C** `ImportedWorkoutsContract` (real SQLite, both), **M** `GymWorkoutImportTest` (both), **A** `HealthConnectGymSourceTest` (Android),
**I** `HealthKitGymSourceTest` (iPhone), **G** `GymImport042Test`, **J** `CriticalJourneysTest`, whole journeys through the app's own storage.

| # | Situation | Tests | Where |
| ---: | --- | --- | --- |
| 1 | Strength with heart rate | A `aWatchWorkoutArrives…`, C, J | Android source, both |
| 2 | Circuit with length and energy, no heart rate | J `…WeightedBandAndEveryMinuteWork` | Both |
| 3 | Parts named by the source | A `partsNamedByTheSource…`; Apple has no such parts | Android |
| 4 | No exercises | C `anImportCountsOnceWithoutInventingAnything` | Both |
| 5, 6 | Partly and fully completed | C, J: remembered exercise beside measured sets | Both |
| 7, 8, 9 | Extra weight, band, EMOM | J `…WeightedBandAndEveryMinuteWork` | Both |
| 10 | Linked to a planned workout | J `aWatchWorkoutBecomes…`, C | Both |
| 11 | Imported again | C, M `importingTwiceAddsNothing` | Both |
| 12 | Changed at the source after details were added | C, J | Both |
| 13 | Deleted at the source after details were added | C, J, M | Both |
| 14 | Import cut short | M (full disk, stopped, failure), G | Both |
| 15 | Permission changes meanwhile | M, A | Both |
| 16 | Unusual or missing measurements | A `unusualRecords…`, C (zero heart rate) | Both |
| 17 | The app's own workout comes back | A, C `nothingImportedIsOffered…` | Both |
| 18, 19 | Two different workouts that overlap; one workout twice | C, G | Both |
| 20 | Restored from a backup | C, J | Both |

J and G run on the computer. They use the shared code of both phones, but not Apple's own database; C and M do.

## The owner's gym session

`aWatchWorkoutBecomesTheWorkoutThatWasReallyDone` takes the board of 29 December 2026 ([R6](../assurance/REFERENCE_WORKOUTS.md)). **The board is real, every result is invented.** A watch workout of 30 minutes arrives. Bench press ladder, slams, rows, Romanian
deadlifts, shoulder press and a finisher are added in three blocks; one exercise is only remembered; the banded squat was not done and does not appear. Halfway the app is closed and carries on. The workout is
linked to the plan, saved twice by accident, changed and deleted by the watch app, and restored on a new phone. One workout remains throughout, with its records and weekly sets.

## Coaching compared with 0.41

Figures: [coaching](COACHING.md). First 5 km, missed runs and strength first were measured before and after.

| Case | Result |
| --- | --- |
| Beginner 5 km; now and then a missed run; repeated misses | Corrected, corrected, unchanged on purpose |
| Running without a race, easier weeks, running first, balanced | Unchanged; the 0.41 tests still pass |
| Level results in strength | Said once in four weeks, not after a planned easier workout |
| Three half marathons and the squat goal | `OwnerSeason041Test` still passes. **The race days in May 2027 are assumed, not confirmed** |
| Imported without details | Counts as training of its length, muscles unknown; moves no goal |
| Imported with details | Same records, volume and goals as any workout |
| Heart rate raised from 128 to 190 in the same workout | No change in records or weekly sets (journey above). No coaching rule reads it |

## What a backup holds

| Kind of information | In a backup | Can be read again |
| --- | --- | --- |
| Exercises, sets, notes, remembered exercises, plan link, answers | **Yes** | No |
| What the source said: app, kind, times, title | Yes | Yes |
| Heart rate, calories, distance, timed parts | **No**, same rule as sleep and weight since 0.32 | Yes, from the health app |
| The import's marker | No | Not needed: everything is read again |

The rule was not widened, so no new approval was needed. The diagnostic report has counts, states and causes: no source app, no times, no readings (`theReportHoldsCountsOnly`). It stays on the phone until the athlete shares it.

Backups may now be 128 MB instead of 32. In the growth test 3,600 detailed workouts made 125 MB and restored; beyond that the app refuses clearly. **The test did not go through the Android button, which needs twice the memory:** [what was built, and what remains](BACKUP.md).

## First full run, 31 December 2026

[Run 52861779436](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52861779436): the iPhone tests and release files, shared tests and code check passed. Four of 1,011 tests failed, the same four on Android 9, 15 and 16.

| Failure | Cause | Correction |
| --- | --- | --- |
| A damaged complete backup did not say why it was refused | **Real fault of this release.** Reading in pieces met the wrong length before the checksum and called it a size limit. Nothing was replaced | Sizes are compared with the backup's own list before anything is copied. New storage test on Android and iPhone: longer, shorter and altered files |
| Three import pages had "cut off" text | The new test's measure counts every short text beside free space as too wide | The test now looks for lost lines, lost letters, shortened ends and lines wider than their place |

## Focused review, and advice

| Area | Finding |
| --- | --- |
| Life of an imported workout, duplicates, origin, typed details | Covered above on real storage, including interrupted writes |
| Backup and update | New format 21 reads 1 to 20. The signed update from 0.41 runs before publication |
| Programme and recovery | Links never mark planned exercises as done |
| Android and iPhone | One shared import, form and page. **Known differences:** Apple hides a refused permission and names no parts; Android needs one more optional permission, total calories |
| Not covered | **The new pages were not seen on a device** (OUT-08; [drawn afterwards](pictures/README.md)); real watches; a real Health Connect with thousands of records; how Samsung writes a later correction |

**Advice: no comprehensive campaign now.** Three versions of five have been published since the last one with this release. The signs for an earlier one are partly there (a new backup format, a feature that joins several others), but the affected
areas were tested end to end here, and a campaign on emulators cannot answer what is open.

**Instead:** first the owner's ten minutes with the watch, below. If the import is right, a small check of coaching and storage after two or three weeks of real use, as the owner already has in mind. If it is wrong, its diagnostic report first.
**If it waits:** a fault in how Samsung writes gym workouts stays unseen; the risk to saved data is low, because an import never overwrites what was typed.

## The owner's check with a Galaxy Watch

The list with columns for the answers is in the [phone checklist](../assurance/campaign-001/DEVICE_CHECKLIST.md#d2-gym-workouts-from-the-watch).
