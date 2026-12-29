# 0.39 checkpoint 25A: baseline and investigation

Baseline: 0.38.0-test1 / build 56, `main` at `f37e0360e`. Target: 0.39.0-test1 / build 57. The testing rules are in
[TESTING_AND_ASSURANCE.md](../TESTING_AND_ASSURANCE.md). Synthetic data only.

## From finding to proof

| Finding | Severity | What is there now | Change | Proof |
| --- | --- | --- | --- | --- |
| **ARCH-03** Some storage rules exist twice | Medium, Android | iPhone and Android share a full set of storage classes in `sharedStorage`. Android still writes, checks and restores the same rows with a second set in Java and Android-only Kotlin: programmes, drafts, older programmes, activities, results, body measurements, detail retention, the app backup and the recording archive | Android's classes keep their names and thread checks, and pass each call to the shared class. Backups go through `LocalBackupOperations`, as on iPhone. Second copies are deleted | The existing storage, backup, round-trip and published-upgrade tests, unchanged in what they check. Backups written by 0.38 and by 0.39 restore in each other |
| **ARCH-04** The Gym Now coordinator does too much | Medium, both | One class of 2,650 lines and 158 functions | Separate parts for suggestions, the live workout, blocks and parts, the builder, and preparation. The screens' entry point stays | `SharedGymNowCoordinatorTest` and every Gym Now screen test, unchanged |
| **ARCH-05** Unused entry points remain | Low, Android | Old `MainActivity`, the `strength/history` route, unused screens and functions | Removed, with a check that fails when an unused one returns | New check; navigation tests |
| **SEC-01** Known notice in kotlinx.serialization | Low, both | 1.7.3. Affected: all versions before 1.12.0 | Kotlin 2.4.21 and serialization 1.13.0, with R8 9.1.57 | Every host test, optimised build, iPhone type check and native build, nested-JSON tests |
| **REL-03** Tests that fail now and then | Medium, both | Three tests, plus the unfinished set test on Android 15 | Each looked at alone, below | Cause where proved. Where not, better evidence at the next failure |

## Baseline measurements

| | 0.38 |
| --- | --- |
| Java in the Android app | 44 files, 11,124 lines |
| Gym Now coordinator | one class, 2,868 lines in its file |
| Declarations that nothing in the app uses | 97 by name search, before review |
| Optimised APK, unsigned, built here | see 25C |

## Local proof for storage

No emulator runs in this workspace. The Android database and backup tests were therefore also run on this computer with Robolectric's real SQLite, outside the repository. On the unchanged
0.38 source: 460 tests, 445 pass. The 15 others fail because of the simulated Android, not the app: 9 are old-style tests that need a phone, the rest depend on an installed test runner, exact
number spelling, notifications or file provider. This is a quick check during the work. It does **not** replace Android 9, 15 and 16.

## ARCH-03: migration and data

- **No table changes.** Schema 26 and backup format 19 stay. The migrations in `ProfileDatabase` stay in Java: they exist once and `test-schema.py` guards them.
- Restoring a complete backup: Android merged recordings first and then the app data. The shared code does the app first and then recordings. Both run in one transaction, so a failure undoes both.
- Health data is not part of a backup on either platform and must be left alone by a restore.

## SEC-01: the notice, checked independently

| | |
| --- | --- |
| Identifier | CVE-2026-135271, CWE-674, CVSS 3.7 (low) |
| Library | `org.jetbrains.kotlinx:kotlinx-serialization-json`, all versions before 1.12.0 |
| Effect | Very deeply nested JSON uses up the stack while it is read: the app stops |
| Condition | The attacker controls JSON that the app reads |
| Applies here? | **Partly.** Backups are limited to 32 levels before reading. Widget settings, stored rows and update details are limited to 64. Some other readers rely on data that the app wrote itself. A crash is the worst result; no data can be read |
| Fixed | 1.12.0. 1.13.0 undoes a change of error types in 1.12.0 and refuses nesting deeper than 400 |

Sources: [CVE record](https://app.opencve.io/cve/CVE-2026-135271), [fix](https://github.com/JetBrains/kotlin/pull/10639),
[changelog](https://raw.githubusercontent.com/Kotlin/kotlinx.serialization/master/CHANGELOG.md). OSV has no entry for it, so an OSV scan alone would miss it.

**Trial, outside the repository.** 1.13.0 is built with Kotlin 2.4, which 2.1.21 cannot read. Kotlin 2.4.21 compiled the whole app and passed every host test with **no source change**. The optimised
build warned that its shrinker cannot read Kotlin 2.4. Android's [compatibility table](https://developer.android.com/build/kotlin-support) asks for R8 9.1.29 or later. With 9.1.57 the warnings are gone.
Android Gradle Plugin 8.9.2, Gradle 8.11.1 and Compose 1.8.2 stay.

## REL-03: what is known

| Test | Evidence | Cause |
| --- | --- | --- |
| `GpsRunDetailTest.representativeRunIsCaptured`, Android 15 | 0.35: "multithreaded access to SnapshotStateObserver". Its sister test gave the same message in 0.36 | **Confirmed for the sister test, same setup here:** the page loads on background threads, and Compose's default test dispatcher continues in them. The app returns to the main thread |
| `HistoricalStrengthForm031Test.anIncompleteSetIsExplainedAloudAndNothingIsSaved`, Android 15 optimised | Once, "the message must be announced" | **Suspected:** the test types and taps at once, while the keyboard moves the page. The same pattern was corrected in another test in 0.36 |
| iPhone `testRecordingMinimisesAndReturnsToTheSameRun` | 0.23, 0.24, 0.28, 0.31.1, 0.33, 0.36, Stage 1 | The simulator waits 60 seconds for "animations complete" and does not always get it. Why: to be examined in 25D |
| `capturesMaterialDeviceAndBrandColours…`, Android 9 | Once, 0.36 | Unknown at this point. **Later explained:** the emulator vanished, see [25D](25D-RELIABILITY.md) |

## Testing policy

No contradiction was found between AGENTS.md, the workflow guide and the testing policy. `main` has **no branch protection** on 29 December 2026: the gate is enforced by the workflow, not by GitHub.
Stage 2 stays observation only.
