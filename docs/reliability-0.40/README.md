# 0.40: corrections, reliability and user experience

**The one place for the state of 0.40.** The owner's words: [BRIEF.md](BRIEF.md). Baseline: published 0.39.0-test1, build 57. Target: 0.40.0-test1, build 58. One pull request, one session, checkpoints in order.
All 41 findings of [campaign 001](../assurance/campaign-001/FINDINGS.md) were reviewed again. The 27 below belong to this release.

## Findings in 0.40

| Finding | What | Severity | Checkpoint | Proof needed | State |
| --- | --- | --- | --- | --- | --- |
| C1-04 | Running stops after the last race | Medium | E | Season simulation after the last race; a walk of the card | Corrected; season test and walk |
| C1-06 | Block patterns stop near 50 minutes | Low | E | Length matrix | Corrected; test |
| C1-10 | Outside build steps are named by a movable label | Low | B and C | A check that refuses labels | Done: walk workflow in #125, the other three in the first commit of 0.40 |
| C1-11 | Android does not say beside the button that a backup is readable | Low | E | A test of the page text | Corrected; test |
| C1-12 | A new boulder problem starts as Flash | Low | E | A test of the empty form | Corrected; test |
| C1-13 | Exercise rows are centred one by one instead of lined up | Medium | E | A layout test: equal left edges at both text sizes | Corrected; layout test, both text sizes |
| C1-14 | The search misses everyday names | Low | E | The phrases as a test | Corrected; phrase test |
| C1-17 | A pull-up bar counts as a low bar | Low | E | The park matrix as a test | Corrected; park test |
| C1-18 | Asking for 70 minutes gives less than 65 | Low | E | Length never falls as time rises | Corrected; length matrix |
| C1-19 | No permanent test for a full phone | Low | D | Itself | Corrected; every build |
| C1-21 | Pace unavailable is broken inside a word | Low | E | Layout test with the longest value | Corrected; layout test |
| C1-22 | Wrong plurals and a repeated sentence | Low | E | The three texts | Corrected; test |
| C1-23 | Charts are empty on Monday | Low | E | A test on a Monday | Corrected; Monday test |
| C1-24 | Five rules can break without a unit test noticing | Medium | D | The same five faults | Corrected; every build |
| C1-25 | Changing a running programme is hidden | Medium | E | A walk of the steps | Corrected; walk |
| C1-26 | Log a past workout has to be pressed twice | Low | E | A walk | Corrected; walk |
| C1-29 | Some sentences are not plain | Low | E | The plain-words test refuses the old sentences | Corrected; test |
| C1-31 | On Android, closing the app loses a workout you are typing in or building | Medium | D | Save an exercise, remove the app from the recent apps, open it, expect the draft | Corrected; walk: a logged and a built workout both came back after the app was swiped away |
| C1-32 | A round that is refused does not say why where you can see it | Low | E | Refuse a round with three exercises at the largest text | Corrected; test |
| C1-34 | On iPhone the app can close by itself while something reads the screen for the user | High | D | Walk c001-crash, at least 20 repeats, before and after | Cause found and guarded; a unit test repeats the cause. Walks: 1 crash in 12 before (published 0.39), 0 in 24 after (runs 52639173968, 52663571342)  |
| C1-35 | On a full phone the Android app closes instead of saying why | Low | D | Open with a refused first write | Corrected; walk on a phone with no space left |
| C1-36 | Home says nothing is planned above days marked as planned | Low | E | One test of the sentence and the key | Corrected; test |
| C1-37 | The day number under Coming up is cut in half with the largest text | Low | E | A picture test of the row at the largest text | Corrected; largest text |
| C1-38 | A treadmill form that is half filled in is lost on the way back | Low | D | Type, go back, open again, expect the value | Corrected; walk |
| C1-39 | Times are typed on the letter keyboard | Low | E | Touch the field, expect digits | Corrected; walk |
| C1-40 | On iPhone a generated workout shows numbers instead of exercise pictures | Low | E | A picture of the page on both platforms | Corrected; [iPhone picture](images/iphone-generated-workout.webp), run 52706814885 |
| C1-41 | The first page does not say how to bring back a backup | Low | E | A walk: erase, restore from the first page | Corrected; walk: restored from the first page |

## Before and after

All six pages on both phones, with what is missing: [BEFORE_AND_AFTER.md](BEFORE_AND_AFTER.md).

![Choosing an exercise, 0.39 and 0.40](images/exercise-choice-before-after.webp)
![A run, 0.39 and 0.40; two different invented runs](images/run-before-after.webp)

## Added by the owner

| Requirement | Checkpoint | Accepted when |
| --- | --- | --- |
| Unfinished forms survive on both phones | D | Typed, app removed from recent apps, opened: still there. Saved or discarded: gone. Never training, a personal best or coaching input before saving. A failed write keeps the draft and makes no second workout. Tested on the real database |
| Exercise choice: lined up, no double headings, tight spacing, visible above the keyboard, correct counts | E | Before and after pictures, light, dark, largest text, small phone |
| Everyday names, different movements kept apart | E | The search phrases as a test |
| A pull-up bar is not a low bar | E | No inverted row in the park matrix without a low bar |
| Requested time is a hard upper limit | E | Every generator, every length: estimate never above the request. No padding. A shorter session says why |
| After the last race: recovery, maintenance, general fitness or a new goal | E | A choice, never a new programme by itself |
| Exercise library in Settings, near Training words | F | Same catalogue, pictures, guides and muscle maps; search and filters |
| Activity Analysis for runs | G | [Design](ACTIVITY_ANALYSIS.md) first, then the running page on both phones |
| Future roadmap reconciled | I | One roadmap, nothing lost |

## Not in 0.40, on purpose

Coaching limits are solved together, not patched one by one.

- **0.41:** C1-01 strength plans hardly change over time; C1-02 the half marathon long run stops at 16 km eleven weeks before the race; C1-03 strength first adds no strength work but keeps its cost; C1-05 a first 5K plan may never reach the time the race takes; C1-07 coach-made conditioning repeats three sessions; C1-15 weighted bodyweight exercises are never planned; C1-16 owning bands does not change a strength programme; C1-27 the workout preview is long; C1-28 building your own programme shows many text links; C1-33 a workout made of blocks is hard to read back.
- **0.42:** C1-08 pages stretch across a tablet, and some screen files are very large; C1-09 known notices in build tools; C1-20 no backup is possible above 32 MB; C1-30 overhead Dumbbell Lunge shows two dumbbells.
- **CI backlog:** V-2, V-3, the Android version of V-1, Stage 2.

## Tests

By [the policy](../TESTING_AND_ASSURANCE.md): local host tests while working, pictures from the desktop renderer first, one targeted walk for each phone when behaviour needs it, then one full release run on the final commit. The first commit fixes every outside step of the release
workflows to one commit, so that run cannot reuse older evidence.

### Release runs

| Run | Commit | Result |
| --- | --- | --- |
| 52654470934 | `c2845ba84` | Ran as a draft. One domain test expected an older sentence; corrected |
| 52657439161 | `77da56f48` | Android 9 and 16: one outdated picture test. Android 15: seven. Three scrolled the sideways run cards instead of the page; four did not expect 0.40 to reopen an unfinished programme preview. Test steps corrected, no check removed. **Both iPhone jobs passed** and are reused, because only Android tests and documents changed after them |
| 52670116087 | `4026d5f4e` | Android 9 and 16 passed. Android 15: one of 1,038 failed. The city-route tour tapped the Dream Route chip while it was scrolled off the screen; the tour now brings it into view and checks it is chosen |
| 52692373108 | `5174e5955` | **Passed**, every Android job and the gate; iPhone results reused |
| 52676926793 | `97aa532aa` | Android 9 and 16 passed. Android 15, try 1: all 1,038 tests passed, then `adb root` lost its connection, as in 0.26.1 and 0.28; the upgrade scripts now try again. Try 2: all tests and the update check passed; in the optimised copy one of 1,023 failed (`climbersStartFromTheFirstScreen…`: Home did not show the unfinished climb within 40 s). **Cause not known.** It passed in both plain runs. The test now reports what was on the screen. A second optimised run, 52692364106, passed all 1,023 |

**Open, now [OUT-01](../assurance/OUTSTANDING.md):** `rememberUnfinishedWork` treats a failed read as "nothing unfinished" and reads again only when Home's data changes. One failed read would hide the notice; the climb itself stays saved and opens from Bouldering. It is a possible cause of the failure above, **not a proven one**. The code dates from 0.29. For 0.41: read again after a failure, on both phones, with a test that makes the first read fail.

iPhone walk 52672681862: a half-built workout came back after the app was closed, with its notice; exercise chooser, library in Settings, and run cards in light and dark looked right.

For the next release: run the picture tour (`CoachingScreenshotTest`) before marking a pull request ready. The draft checks leave it out.

## Handover

| Checkpoint | State | Notes for whoever continues |
| --- | --- | --- |
| A | Done | #124 merged as `1242c7cf0` |
| B | Done | Came to `main` with #126. #125 was closed without merging on 30 December 2026. `main` still waits for the owner: [two minutes](../assurance/GITHUB_SETTINGS.md) |
| C | Done | This page |
| D to G | Built and walked on Android | One pull request, #126. Android walks: runs 52643702461, 52647315612, 52650596077. iPhone shared tests with the crash guard: run 52641848515. iPhone pictures come from the release build, so no Mac builds the app twice |
| H, I | Done | `workout-references`; [ROADMAP.md](ROADMAP.md) |
| J | Done | Published 30 December 2026: [evidence](PUBLICATION_EVIDENCE.md) |
