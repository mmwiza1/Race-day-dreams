# 25G. Data integrity, resilience and lifecycle

Production storage code throughout, on real SQLite files. "Desktop" results prove behaviour and compare sizes. They say nothing about the speed of a phone.

## Saving, failing and trying again

New tests of this campaign, audit only ([failed-writes.tsv](data/failed-writes.tsv)). After each failure the whole database was compared with what it was before, with SQLite's own integrity and link checks.

| What went wrong | Tried | Data whole afterwards | Trying again works |
| --- | ---: | --- | --- |
| Restore, one write refused | 200 places spread over its 1,040 writes | 200 of 200 | Yes |
| Restore, SQLite itself says the disk is full | 1 | Yes | Yes |
| Starting a workout, adding an exercise, saving three sets, finishing: every write refused in turn | 16 | 16 of 16 | Yes, every time |
| The app killed during a restore | 24 moments | 24 of 24: 17 kept the old data, 7 had all the new | Yes |

Nothing was ever half saved. **Until now no test covered a full phone.** These should become permanent (finding C1-19).

## The same on a phone

On an Android 15 test phone with the published app:

| What was done | Result |
| --- | --- |
| Phone filled during a gym workout, then a set recorded | The set was saved and still there after the app was opened again. The database check found no fault |
| App opened on a full phone | **It closes at once, without a word** (C1-35). Google's own Clock failed on the same phone; Settings opened. After making room everything was there |
| App killed while a backup was being restored | All 1,038 activities of the backup were there; no fault |
| Time zone changed to Auckland, then Honolulu, then back | Today, the week and the days to the race followed the phone's date |

The tests left 0 to 100 MB according to Android, but it keeps the last part for itself, so all of them were full for an app. How much room the app needs to open is not known.

## Every required area

| Area | Evidence | Kind |
| --- | --- | --- |
| Shared storage correct | 788 storage tests, passed on the released commit | Reused, same code |
| Interrupted and failed writes, termination, restart | The table above; recovery journeys in [25D](25D-JOURNEYS.md) | New |
| Unfinished workout survives | Six sessions restarted in the middle and continued ([25F](25F-REFERENCE_WORKOUTS.md)) | New |
| Deleting and correcting | Same six sessions corrected and compared; a deleted import stays deleted | New and reused |
| Duplicates | 30 named tests; a planted fault that brings a deleted run back is caught | Reused, checked by a planted fault |
| Migration run twice, or from any older schema | All 25 older schemas, filled with up to 1,318 rows, opened by today's shared code: every row kept, the same structure as a new installation, links whole, a second opening changes nothing ([migrations.tsv](data/migrations.tsv)) | New |
| Damaged or incomplete files | 22 named tests refuse them before touching the database | Reused |
| Low memory | Growth table below | New |
| Dates, time zones, clock changes | Existing tests in 13 files; the app opened in Auckland and Honolulu | Reused and new |
| Units and rounding | Pound round-trip tests; a planted wrong pound is caught by six tests | Reused, checked by a planted fault |
| Backups between Android and iPhone | One shared implementation reads and writes both since 0.39. The shared tests run on both platforms. On the iPhone screen a small file was restored; **a full history through Apple's file window was not** ([25C](25C-IPHONE.md)) | Reused |

## Growing backups, and the 15.6 MB question

Extreme data on purpose: each workout has a note of 9,500 letters. Normal training makes about 0.8 MB a year. A hybrid athlete's five years are 3.8 MB.

| Workouts | Backup | Memory for export | Memory for restore | Time, export and restore, desktop |
| ---: | ---: | ---: | ---: | --- |
| 225 | 7.8 MB | 64 MB | 64 MB | 3.5 s and 2.5 s |
| 450 | 15.7 MB | 96 MB | 96 MB | 4.0 s and 3.2 s |
| 900 | 31.3 MB | 192 MB | 192 MB | 8.2 s and 6.4 s |
| 1,800 | Refused | – | – | – |

- The 0.39 correction holds: what failed at 224 MB now works at 96 MB.
- **Finding C1-20, low.** Above 32 MB the app refuses to make a backup and says so. The data stays safe on the phone, but there is no way to copy it out. Normal use would take about 40 years to get there.
- Memory still grows with the file: roughly six times its size. The 32 MB limit is what keeps that safe.

## The four tables the 0.39 upgrade data leaves empty

| Table | Can it hold data? | Where it is tested |
| --- | --- | --- |
| `preserved_best_efforts` | Yes, but only a restore writes it: bests whose run is no longer there | Restore tests |
| `strength_programme_current` | Yes. The upgrade data has a programme in another state; a second set of data fills this one | Storage tests |
| `plan_adjustments`, `training_plans` | Only from old versions. Nothing writes them today | Restore of old backups |

None hides a risk. Fill `strength_programme_current` in the next upgrade data; the others cannot be filled by using the app.

## Updating from every published version

Each old version was installed from its published file, filled with invented data, and updated in place to the published 0.39.0. Then every row was compared. This was done on an Android 15 test phone, not on a real one.

| From | Versions | Result | Kind of evidence |
| --- | ---: | --- | --- |
| 0.26.1 to 0.29.0, and 0.38.0 | 6 | The complete release check passed | Actual signed update |
| 0.15.1 to 0.26.0 | 16 | Every row kept, but for one that is converted on purpose (below) | Actual signed update, row by row |
| 0.30.0 to 0.37.0 | 11 | The same, and one settings row that grew. The strict release check reports that row as a difference | Actual signed update, row by row |
| 0.15.1, step by step through 21 versions | 1 chain | Every row of the first version still there | Actual signed updates |
| Older data formats | 25 | 25 of 25 converted | Historical migration, not an update |
| Old backup files | – | See the restore tests above | Backup restoration, not an update |
| 0.14.0 and older | – | Cannot be updated in place: they were signed with another key | Unavailable |

**The two rows.** [Version by version](data/updates.tsv).

- `gym_current` says which old gym plan is in use. Version 0.36 turned that plan into a programme, so the row is emptied after the change. Updates from 0.36.0 and later do not touch it.
- `coaching.seen.notes` lists the notes the athlete has already seen. Opening 0.39 near a race adds one. The earlier ones stay.

**No training data was lost in any update.** The release check should allow that list to grow; otherwise it raises a false alarm.

The data was invented and small, about 250 rows. Large histories were tested by restoring a backup, not by updating.
