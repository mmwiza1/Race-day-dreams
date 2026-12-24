# 15F: validation record

| Candidate | Result |
| --- | --- |
| `830bf263b`, run 51441905176 and 51441905116 | **Failed.** Android 9 passed in full and Android 16 passed its device tests. Two causes, both fixed in `eef132157` |

| `cf435ef4f`, run 51450432393 and 51450432508 | **Failed** on Android 9: a saved gym programme could not be read back. Fixed as below |
| `3279ea289`, runs 51467688216 and 51467688120 | **Passed in full.** Android 9 and 16: 1,021 tests each, 1 skipped by design. Android 15: the full suite, upgrade check and 975 tests on the optimised release. iPhone: Native tests, 36 on-screen tests, and both iPhone files |

After that run only documents, the refreshed screenshots and the release-page text (`release-notes.py`) changed.

**A fault already in published versions**

"Create a gym programme" saves a sentence describing each session at any length, but Android and iPhone refused to read more
than 256 characters back. The programme then could not open, and backups failed. Trying 4,320 combinations of settings,
**816 (19%) were affected in 0.31**; the new wording raised that to 1,416, which is why the Android 9 tests noticed.

- The saved data is correct. Only reading was wrong, so an affected programme opens again after the update.
- Both readers now accept long sentences, like the rest of the app's stored text.
- `GeneratedGymProgrammeReadBackTest` reads back every programme it generates, in shared code used by both platforms.
  `PrimaryFocusRepositoryTest` saves, opens, backs up and restores a long one on a device.

**iPhone packaging** did not run on either candidate: two jobs asked for the same scarce kind of Mac and GitHub gave up on
the second after 15 minutes. This came from the 15D runner change, which is undone.

**Two more test failures on `cf435ef4f`**

- `GymNowScreenTest.largeWorkoutKeepsCurrentSetAndFinishReachable`, Android 15 only: a saved set was not in view just after
  scrolling. The keyboard was still open and PB marks arrive a moment after saving; both move the list. Which one did it is not
  proved. The test now closes the keyboard and waits for the marks, then makes the same checks.
- `NativeShellTests.testRecordingMinimisesAndReturnsToTheSameRunLight` passed its five-minute limit after the simulator missed
  four "animations complete" signals, 60 seconds each. The same stall is recorded for 0.23 and 0.28. 0.31.1 does not change
  recording. Its root cause is unknown, so the test and its limit are unchanged. The other 35 iPhone interface tests passed.

**Causes on the first candidate**

1. A strength session's explanation printed the guide's own phrase for 35 kinds of exercise, such as "posterior trunk
   endurance". The sentence now uses the exercise's role. The older domain suite that caught it checks this for every session.
2. A new shared test used a date function that iPhone does not have. Only the test changed.

Both could have been found before CI. `CONTINUE_CODEX.md` now lists the three local checks to run before pushing shared changes.

**Local checks on `eef132157`:** all 48 older domain suites, all shared Gradle suites, iPhone compile of every shared module and
its tests, formatting.
