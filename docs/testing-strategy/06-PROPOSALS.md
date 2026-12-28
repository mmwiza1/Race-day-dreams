# 6. ChatGPT's proposals A to J

| | Proposal | My view |
| --- | --- | --- |
| A | Run platform-independent tests once | **Already done.** Little left to gain |
| B | One main Android version for routine work | **Agree for development, disagree for releases** |
| C | Do not build the same thing twice | **Partly.** Safe between two pushes; not worth it between Android versions |
| D | Risk-based iPhone checks | **Agree**, but it helps other pull requests, not releases |
| E | Smaller optimised suite | **Disagree** |
| F | Fewer pictures | **Agree, with a different reason and place** |
| G | Targeted walks | **Agree.** Already started in 0.36 |
| H | Conditional backup and migration tests | **Mostly disagree.** They cost almost nothing |
| I | Find old tests earlier | **Agree strongly.** The best proposal |
| J | Keep evidence, retry less | **Agree strongly** |

**What the list misses:** the cost comes from repeating a full try, 2 to 5 times in all but one release. Which jobs are in a try matters less than when they start and whether
their results are kept.

Minutes below are from the replay in [section 11](11-SAVINGS.md): the last five releases, 928 minutes each on average.

## A. Separate platform-independent tests

- **Premise.** Shared Kotlin, coaching, database and backup host tests, lint and scripts already run only in `build (35)`, in about 6 minutes. The proposal describes an older design.
- **What repeats.** The older domain suites also run in `guidance-completeness` (about 2 minutes), and 31 guard tests run twice on each device (2 to 3 minutes).
- **Device database tests should stay on every version.** 428 tests take 1 to 2 minutes, and each Android version brings its own SQLite. Moving them saves nothing and loses cover.
- **Do instead:** remove the two repeats, and put host tests in a first job of their own so that they stop a bad try early. **3% saved** by the repeats.

| Tests | Need |
| --- | --- |
| Shared, coaching, backup format, scripts | No Android. Once |
| Database, migration, backup on the device | Android. Every version |
| Recording, notifications, permissions, widgets, storage | Android, and every version |
| Screens and interaction | Android. Layout differs by version |
| Picture tours | Android. One version is normally enough |
| Critical classes of the optimised build | The R8 build. One version |

## B. One main Android version

- **Agree while developing.** The main version should be **Android 15 (API 35)**: the app targets it, it already carries the host tests, the upgrade rehearsal and the optimised
  suite, and its device suite was the quickest (29 minutes, against 37 on Android 16).
- **Disagree for a release.** In 0.31 a crash showed only on Android 16, and missing widget text only on Android 9. Neither change looked like "Android version" work, so a rule
  based on changed files would have left both versions out.
- **Risk of adopting it for releases:** about 8 points more saving (section 11), paid for with exactly the kind of fault users see.
- **Do instead:** run Android 9 and 16 **after** Android 15 has passed. They run once, on a commit likely to be final.

## C. Share builds

- Each extra Android version compiles the same debug app: about 4 minutes, 8 per try. Passing one build to all three is technically safe: same build type, same machine type, same
  test runner. But the device jobs would then wait for that build, and a new hand-over needs its own proof. Small gain; do it only if it falls out of the staged design.
- The large repeat is **between pushes**. 0.38's last push changed one iPhone test file. All three Android jobs and the iPhone device build ran again: 158 minutes for two Android
  results that were already proved and one iPhone build that could not differ. (Android 9 had not passed, so its run was needed.)
- **Do instead:** use the existing evidence rules on pull requests, one job at a time. **9% saved.** Never share debug with release, Intel with Apple silicon, or signed with unsigned.

## D. Risk-based iPhone checks

- **Confirmed.** On a ready pull request, both Macs start for any change, even a document. Written policy says otherwise. Drafts do have a filter, for on-screen tests.
- **But every release from 0.29 to 0.38 changed shared code or iPhone code**, so a correct filter would have started the Macs for each of them. The measured saving on releases is
  nil. It helps workflow, document, artwork and Android-only pull requests: the build-once change used 130 Mac minutes.
- **iPhone tests are not iPhone packaging.** A release always needs both iPhone files for that version. The files can come from an earlier job of the same pull request.
- **Do:** decide before a Mac is requested. Shared code always means iPhone. Unknown means iPhone.

## E. Optimised suite

- It has found one real fault (0.22: opening a reminder) and shown that R8 had removed code the tests needed. Since then it has failed only for test reasons.
- Of its 1,011 tests, 428 database tests take 42 seconds. Removing its picture tests would save about 5 minutes. **Under 1% in all.**
- It is the only check of the code that users receive.
- **Do instead:** leave the suite whole, once per release, with its result kept. It already runs on one version only.

## F. Pictures

- The canonical job is not the cost: about 2 minutes, and it commits only when the source changed.
- The cost is **inside the device suite**. Picture tests take 59% of the time, and each of three Android versions draws the same tour in light, dark and large text.
- These tests also navigate and check wording, so they are not decoration.
- **Do instead:** keep them all on Android 15. On Android 9 and 16 leave out only `CoachingScreenshotTest` (46 tests, 13 to 16 minutes) unless the theme, the UI toolkit, the
  minimum or target version, or edge-to-edge layout changed. **9% saved.** This is a real, small loss of cover, so it needs your decision.
- Stop printing pictures into the log.

## G. Walks

- They found four faults in 0.35.1 and four in 0.38 that no test looked for. In time per fault they are the best check we have.
- They are already targeted: 153 minutes in 0.36 and 267 in 0.37, against 1,061 in the audit. 0.38 used 462, because it compared two versions of many forms.
- **Do:** each release walks the changed pages and one short smoke journey on both platforms. The complete set belongs to a campaign.
- Compare with the last release's stored pictures instead of walking the old version again.

## H. Backup and migration

- All device database tests, with every old backup format, take 1 to 3 minutes. The signed upgrade takes 1.4. The largest dangers sit here, and faults here were real (0.31.1, 0.33, 0.35).
- **Do instead:** keep all of them routine. Only a new, wider set would be conditional: updating from *every* published version, and restoring between phones. That belongs to a campaign.

## I. Old tests

Causes, from the history:

1. The draft gate runs a chosen list, so nothing sees the other tests until the full matrix.
2. The guard list stops a job before the full suite, so each try shows only part of the damage.
3. Counts and wording are written into tests by hand: number of pages, backup version, dates.
4. Shared tests were not compiled for iPhone.

**Do:**

- Run the **whole Android 15 suite once before the pull request is made ready**, and keep its result.
- Let the full suite carry on when a guard fails. The job still fails, but shows everything.
- Compile the iPhone tests on Linux: under a minute for `sharedDomain`, where all four faults were.
- Search the tests for any wording, class or page a change removed.
- Take page counts and versions from the code, but keep one deliberate check that a person must update. Do not loosen checks.

## J. Evidence and retries

- Walk pictures were sometimes stored at an address this session may not reach. The cause is this session's allowed list, not GitHub.
- The recording stall has been open since 0.23 because its picture and log could not be read. **Put the important lines in the job log** as well as in the file.
- Re-running only failed jobs works for one commit. A new commit loses everything. See C.
- Job lists must be counted once per real job ([section 2](02-RUNNER-USAGE.md)).
- After a pass on retry, the entry stays open in the register until its cause is known.
- Tell "no Mac was free" apart from "a test failed" in the summary.
