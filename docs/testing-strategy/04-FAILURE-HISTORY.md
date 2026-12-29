# 4. What failed, and what each test found

Sources: job logs of every failed check from 0.29 to 0.38, the publication evidence files and the test reliability register.

## Real faults in the app

| Release | Fault | Kind | Found by | Could something cheaper have found it? |
| --- | --- | --- | --- | --- |
| 0.22 | Opening a reminder or update could crash before navigation was ready | Timing | **Optimised build**, Android 9 and 15 | No. The faster build made it visible |
| 0.31 | App crashed when a save finished after the database closed | Data, timing | **Android 16 only** | Not known. 9 and 15 passed it |
| 0.31 | Centred text missing in widget pages | Platform | **Android 9 only** | No |
| 0.31 | Weight field had no spoken name | iPhone, accessibility | **iPhone on-screen tests** | A rule for field names, perhaps |
| 0.31.1 | **A generated gym programme could be saved but not opened again, and backups then failed.** Already in published 0.31, for 19% of the settings tried | Data, shared logic | Full suite, all three versions alike | Yes: a read-back test on the host, which now exists |
| 0.31.1 | A session explanation used an internal phrase | Coaching wording | Old domain suite, in 2 minutes | It was cheap already |
| 0.33 | Goals that had not changed were counted as changed | Shared logic, storage | Full suite, all three versions alike | Yes: one Android version |
| 0.33 | A new installation had no table for goals; an old backup lost them | Data | Emulator work before CI | Was found early |
| 0.33 → 0.34 | **An active strength goal stopped new programmes and Gym Now** | Shared logic with real storage | **Escaped. Published in 0.33**, found while building 0.34 | Yes: a journey with real storage. Those tests were then made permanent |
| 0.35 | Android's backup reader stopped at format 17 | Backup | Full suite, all three versions alike | Yes: one Android version |
| 0.35.1 | Four display and navigation faults: a day panel over the page it opened, a raw date, a cut-off time | Screens, parity | **Interactive walks** | No test looked there |
| 0.38 | Four faults seen in pictures | Screens | **Interactive walks** | Same |

Longer ago, the walks of the audit (20I) produced most of its iPhone findings, and simulations found coaching faults that no test had asked about (0.36 and 0.37).

### What this says

1. **Android 9 and 16 each found one real fault that no other version showed**, both in one release (0.31), out of the 13 releases studied. That is rare, but a crash and missing text
   are what users notice. Dropping them from releases is not justified. Running them last is.
2. **The worst escapes were not missing Android versions.** One was a pair of features that no test combined. The other was a programme that no test read back at every length.
   More of the same runs would not have found them. The full device suite then did find the second, so its breadth has value.
3. **Walks are the best finder of visible faults.** They cost much, but they are not repetition.
4. The iPhone on-screen tests found a real fault in 0.31, and they protect recording.

## Release tooling

| Release | Problem | Found |
| --- | --- | --- |
| 0.30 | Release notes had no "Fixes" heading | Publishing run, after the merge |
| 0.35 | The upgrade check could not prepare data for a table with a new column | Publishing run, after the merge |
| 0.37 | The same tool did not know a column may be empty | Rehearsal, **before** the merge |
| 0.29 | Guidance coverage check stopped publishing | Publishing run |

The signed upgrade check has stopped releases because of its own tool, not because data was lost. It protects against the most serious outcome, so it stays.
The rehearsal shows the way: find it before the merge.

## Tests that were out of date

The app was right and the test described the old app.

| Release | What was out of date | When it was found | Cheapest place |
| --- | --- | --- | --- |
| 0.29 | Three screen tests | Full suite, 3 versions | Android 15 alone |
| 0.30 | Four screen tests | Full suite, 3 versions | Android 15 alone |
| 0.31 | Navigation list; two iPhone tests | Full suite | Android 15 alone; an iPhone run |
| 0.32 | Page count, a renamed row, focused list | After 10 to 23 min | Android 15; iPhone shared tests |
| 0.34 | Backup version number | Full suite, 3 versions | Android 15 alone |
| 0.35.1 | A Sunday date, renamed screens, page count | Three separate tries | Android 15 alone, complete |
| 0.36 | Wording; list of pictures | Full suite, 3 versions | Android 15 alone |
| 0.37 | Page count on iPhone | After 22 min on a Mac | One constant for the page count |
| 0.38 | Two large-text tests; nine others; five iPhone tests | Three separate tries | Android 15 alone; an iPhone run |

**Nine of the 13 releases had at least one.** I compared each fix with the commit before it: in these cases only tests or wording changed. The draft gate runs a chosen list of classes and stops at 20 minutes, so it cannot show the rest. The first
complete run is therefore the full matrix. Finding tests one try at a time made it worse: the guard list stops the job before the full suite, so 0.35.1 and 0.38 each paid for
a second discovery.

## Tests that do not compile for iPhone

0.30, 0.31, 0.31.1 and 0.35: a shared test used something that exists only on the JVM. Each cost one try. **All four were in `sharedDomain`.** I checked that this module's
iPhone tests can be compiled on Linux: it took **59 seconds** here with the public Kotlin/Native package. *Since Stage 1, `scripts/check-ios-kotlin.sh` checks all four shared modules.*

## Unreliable tests

| Test | Seen | State |
| --- | --- | --- |
| iPhone `testRecordingMinimisesAndReturnsToTheSameRun` (dark or light) | 0.23, 0.28, 0.31.1, 0.33, 0.36 | **Open, cause unknown.** It covers returning to a running recording. A user could be affected, so it must not be waived |
| Android 15, optimised only: `HistoricalStrengthForm031Test.anIncompleteSetIsExplainedAloudAndNothingIsSaved` | Stage 1 validation, once | **Open, correct in 0.39.** The same source passed three times in that run and in both optimised runs of 0.38. Possible cause, not proved: the keyboard opens while the test presses "Add set". In 0.39 the test closes the keyboard first and prints the page if it fails. Not reproduced |
| iPhone `NativeShellTests.testRecordingMinimisesAndReturnsToTheSameRunLight` | 0.24, 0.28 (dark version), Stage 1 validation | **Open.** The simulator does not report that animations ended and loses a minute each time, until the five-minute limit. **Measured in 0.39:** published 0.38 stuck 3 times in 262 returns; 0.39, with the return button corrected, 0 in 320. Good evidence, not certainty |
| Android 15 `GpsRunDetailTest`, two tests | 0.35, 0.36 | Test set-up fault. One corrected in 0.36; in 0.39 every test of this page uses the corrected set-up. Its first version made two tests hang on all three Android versions; corrected before release |
| Optimised test app stops on opening, Android 15 | 0.39, before release | **Test rules, corrected.** The new shrinker separated two Kotlin classes that must share a package. The release file was read in full and does not have the fault |
| `GymExecutionBackupTest`, large history, Android 16: out of memory | 0.39, before release | **App fault, corrected.** The shared backup code needed more than 224 MB for a 15.6 MB backup. `LargeBackupMemoryTest` now guards it |
| `capturesMaterialDevice…`, Android 9 | 0.36, once | **Corrected here in 0.39: it was not a Compose crash.** The log ends with "device 'emulator-5554' not found": the emulator itself went away. An outside cause |
| Compose crash while a Gym Now test page closed, Android 9 | 0.34.1, once, on a slow local emulator | **Open, not known.** Not seen again |
| `SqliteUserPreferencesRepositoryTest` crash, optimised | 0.30 | Corrected in 0.31 |
| Keyboard over a button, optimised | 0.36 | Corrected |

A later pass does not explain a failure. Each stays open in the register until its cause is known.

## Outside causes

| Cause | Releases |
| --- | --- |
| No free Mac | 0.30, 0.32, 0.33, 0.35.1, 0.37, 0.38 |
| Contact with a Mac lost | 0.34, 0.36, 0.37 (also 0.35.1) |
| Download or upload stopped | 0.30, 0.31.1, 0.32, 0.36 |
| Emulator vanished or was too slow for the 45-minute limit | 0.36, 0.38 (both Android 9) |
| Two commits of pictures at once | 0.35.1 |

These are the case for keeping each passed job's result.

## Limits

- "Only Android 9" means the others passed in the same run. It does not prove they can never show the fault.
- Failures before 22 December come from documents, not logs. Faults fixed locally before a push are under-counted.
