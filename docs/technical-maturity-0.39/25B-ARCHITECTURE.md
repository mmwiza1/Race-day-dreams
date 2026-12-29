# 0.39 checkpoint 25B: one implementation, smaller parts, no unused code

## Before and after

| Measure | 0.38 | 0.39 |
| --- | --- | --- |
| Android-only storage and backup code | 12,531 lines | 2,151 lines |
| Java files in the Android app | 44 (11,124 lines) | 5 (1,164 lines) |
| Implementations of each storage, restore and retention rule | 2 | 1 |
| Largest Gym Now class (its file) | 2,868 lines, 158 functions, 110 public | 560 lines, 38 functions, 37 public |
| Largest file among its parts | | 487 lines |
| Declarations nothing in the app uses | 97 by name search, 88 after review | 46, each with a written reason |
| Check that stops unused code returning | none | `scripts/check-unused.py`, in CI |

The total for Gym Now is about the same (3,122 lines in ten files). The gain is that each part can be read and changed alone, not fewer lines.

## ARCH-03: one storage implementation

Android now calls the shared classes that iPhone already used. Android keeps what only it can do: opening the database, its migrations, the background-thread check and file access. No table, saved
format or backup version changed: schema 26, backup format 19.

The 0.38 Android code is kept in the Android tests only (`app/src/androidTest/storage038`, 11,108 lines). It writes data and backups as 0.38 did, and the shared code must read them, and the other way
round. It is never in the app. It can be deleted once upgrades from 0.38 no longer matter.

What an athlete could notice:

| Change | Where |
| --- | --- |
| A recording is refused if its workout steps cannot be followed. Android did this; iPhone did not | iPhone |
| A saved goal with an unknown value is reported and left unchanged | iPhone |
| Saving waits its turn during a backup or restore, with the message "Another data operation is running" | Android |
| Backup files are smaller, because they no longer have indentation. The contents are the same | Android |

Deliberately still different: Dream Routes starts on for Android and off for iPhone, as before.

`UnfinishedWorkContract` tests these rules on both platforms. Tests removed: a merge option in restore, an old way of recording an assessment and one check of indentation. The code they tested is gone.

## ARCH-04: Gym Now

| Part | Job |
| --- | --- |
| `SharedGymNowCoordinator` | Entry point: start, log, rest, finish |
| `GymNowCore` | The one state, the open workout and the one-command-at-a-time rule |
| `GymNowBlocks` | Timed blocks, rounds, runs and stations |
| `GymNowSuggestions` | Today's suggested workout |
| `GymNowBuilder` | Building, favourites, saved structures |
| `GymNowSubstitutions` | A different exercise for today |
| `GymNowPreparation` | Warm-up, rest suggestion, new bests |
| `GymNowDrafts` | What was typed but not saved |

The functions were moved by a script, not rewritten. Only `GymNowCore` can run a command, so two parts can never write at once. Screens and tests now name the part they use; no test's expectation changed.

## ARCH-05: unused code

`MainActivity` had already gone before 0.39. Removed now: the `strength/history` route, 42 unused declarations (566 lines) and three Android wrappers that only tests used. The list itself (S134) is still
in the Strength tab. `scripts/unused-allowed.txt` gives the reason for each remaining name. The check compares names, so an unused function that shares a name with a used one can escape it.

## Checked here

| Check | Result |
| --- | --- |
| Shared rules, `domain` and shared screens | Pass. Two architecture tests still named deleted files; their lists are now shorter |
| Shared storage (788 tests) | Pass after correcting the data of two new or changed tests |
| Android storage and backups on this computer (460) | 445 pass. The other 15 are the same 15 that fail on unchanged 0.38 without a phone |
| iPhone code, all modules and tests | Compiles |
| Android app and phone tests | Compile |

Still to prove in the release run: Android 9, 15 and 16, the iPhone suite, and the signed update from 0.38.
