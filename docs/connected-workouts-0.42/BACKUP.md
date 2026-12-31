# Large backups (C1-20): what was built, and what was not

Checked again on 31 December 2026, after publication, because the owner asked whether the limit had only been raised. **Mostly fixed, not completely.**

**Update, 0.43:** the Android button is corrected and [measured again](../exercise-wiki-0.43/BACKUP.md).

## What changed

| | 0.41 | 0.42 |
| --- | --- | --- |
| Making | The whole document built in memory | From 12 MB of gym history: workouts and live recordings are read from the database one by one and written in blocks to a private file |
| Checking before it is handed over | Several whole copies in memory | The private file is read back from disk and validated |
| Reading a backup | Whole file in memory | From 12 MB: from disk, one workout at a time |
| Limit | 32 MB | 128 MB for the file; 32 MB for everything that is not a gym workout; 16 MB for one workout |

The file format did not change: a test compares both ways letter by letter. Raw GPS recordings were already streamed into their own part of the complete backup.

## Memory

Smallest tested memory limit that works, on a computer with invented workouts. Not measured on a phone, and a computer's times say nothing about a phone's.

| Workouts | File | 0.41 | 0.42 storage code | 0.42 Android "app backup" button |
| ---: | ---: | ---: | ---: | ---: |
| 900 | 31 MB | 192 MB | 64 MB | **128 MB** |
| 1,800 | 63 MB | Refused | 96 MB | **256 MB** |
| 3,600 | 125 MB | Refused | 192 MB | **384 MB** |
| 7,200 | about 250 MB | Refused | Refused clearly | Refused clearly |

Sources: [0.41](../assurance/campaign-001/data/backup-growth.tsv), [0.42 storage code](backup-growth.tsv), [the Android button](backup-app-export-android.tsv).

## What remains (OUT-09)

1. **The Android app backup button undoes the saving.** `AndroidSettingsPlatform.exportBackup` collects the finished file in memory before it saves it. The growth test called the storage code directly and did not see this. If memory runs out the app would
   close; saved training is not touched. Not affected: the **complete backup** on Android, every backup on iPhone, and restoring. The correction is small: use a private file, as the complete backup already does.
2. **Memory still grows with the history,** because the checked contents are held until they are in the database. A true fix checks and restores workout by workout.
3. **A ceiling remains:** 128 MB, about 3,600 workouts as detailed as those in the test, each with a note of 9,500 letters. Ordinary workouts are far smaller.
4. Never tried on a real phone.

**Decided by the owner on 31 December 2026:** 1 is corrected in 0.43 and tested through the button's own path. 2 and 3 stay open and are looked at again with every storage change and in every campaign.

## Interrupted

| When | What happens | Shown by |
| --- | --- | --- |
| While the backup is made | Nothing has been written to the chosen file. The private file has no name on disk, so the system removes it. Android's copy for a complete backup or a restore is an ordinary file in the app's private cache and can stay there until Android clears it | Code; `failedPrivateStagingCannotChangeSourceDataOrPreventLaterValidExport` |
| While it is copied to the chosen place | An incomplete file can stay there. It is refused when restored | Cut at 40 places, and 15 kinds of damage: `aDamagedLongBackupIsRefusedWhereverTheDamageIs` |
| While a backup is checked | Nothing has been changed yet | Code: checked completely first |
| While data is replaced | One database transaction: all of it or nothing | `finalRawWriteFailureRollsBackAlreadyReplacedParentAndNewDatasetIdentity`; 24 kills in campaign 001, with small histories |

Not tried: ending the app during a backup above 32 MB.
