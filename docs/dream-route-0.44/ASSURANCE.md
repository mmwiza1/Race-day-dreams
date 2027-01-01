# 0.44: what was checked

All runs in these tests are invented. **A** = `DreamJourney044Test`, taps in the real Android app with real saved data.
**i** = `NativeShellTests`, taps in the real iPhone app. **S** = `DreamJourneyRepositoryContract`, the shared storage code on each phone's own database. **M** = `DreamJourneysTest` and `DreamCoursesTest`, rules and arithmetic.

## The brief's situations

| Situation | Checked by |
| --- | --- |
| A course in one activity | S: one run of 43 km finishes London, 805 m stay with the run |
| A course over several runs | A and i: five runs of 9 km from the start to the finish; S |
| Treadmill, outdoor, hand-entered and imported runs together | S: four sources on one journey. Treadmill runs are saved the same way as hand-entered ones |
| The same run imported again, or from two sources | S: counted once; a choice made on one record holds for the other |
| A distance is corrected | A: corrected on the run's own page, 18 km become 20 km; S |
| A run is deleted | A: deleted on its own page, the journey follows; S |
| Left out and added again | A, S, M |
| Paused and resumed | A, S, M |
| More distance than the course needs | A: 2.805 km stay with the last run; S: they can be given to another journey, once |
| The same course again; several journeys | S, M |
| Backup and restore | A: with the code behind the backup buttons, after everything was deleted; S: an older backup has no journeys and still restores |
| Update from 0.43 | The signed update check before publication; `scripts/test-schema.py` for every older database |
| No distance, or an impossible one | S, M: refused or left out with the reason |
| A newer course line later | A journey stores its route version. London already has two; earlier single runs keep the old line |
| Streets used twice | The covered part is drawn last, so it never looks uncovered. Seen in the pictures |

## Arithmetic

M also plays 300 random histories of adding, moving, editing and deleting: no metre is created, lost or used twice, and no
journey passes 42.195 km. Percentages and the shown distance are rounded for the eye only; the stored and calculated
values are exact. 100% is shown only at the finish.

## What must not change

Only the journey code, its table, its backup section and the Dream Route card read journeys. No code for records, weekly
distance, pace, load, plans or widgets does. S and A compare every run before and after a journey: identical.

## Speed

Only runs since the oldest period or added run of a journey are read. Nothing runs in the background and nothing uses the
network. City maps are read once and kept.

## Accessibility

- **The map in words.** Its description names the course, start, finish, what is covered, where the athlete is and that it is not where they ran. Progress, the distance left and the next landmark also stand below it as text (A reads the description).
- **Not by colour alone.** Covered is a thick solid line, the rest is thin and dashed. S and F, numbers and a ring mark the places.
- **Large text.** Tested at double size on Android and at the largest size on iPhone. Buttons wrap instead of being cut off.
- **Touch.** Buttons and rows are at least 48 points high. "Leave out" and "Add" say the date of their run.
- **Not tried:** TalkBack and VoiceOver on a real phone, and a tablet. They stay with the [phone checks](../assurance/campaign-001/DEVICE_CHECKLIST.md).

## The check of the draft

Run 53025980557, 31 December 2026, failed. The app was right in every case; the tests were not:

- The new Android journey tests looked for the page title as text. It is a description. They also expected a tab where a run with a single card shows the card itself.
- Three older tests still had the old numbers: a city map of its own for every course (London 2026 uses the existing London map), backup version 21, and 52 iPhone pages.
- Android was stopped after 20 minutes with 1,035 tests planned, and the iPhone screen tests did not start.

The corrected journey tests were then run on this computer, with the real app, its real storage and its real pages: all three passed. The local pictures are for finding faults only and are not evidence of a phone.

## The release run

Android and computer: [run 53042610974](https://github.com/mmwiza1/Race-day-dreams/actions/runs/53042610974). iPhone: [run 53057075680](https://github.com/mmwiza1/Race-day-dreams/actions/runs/53057075680). 31 December 2026 and 1 January 2027. Between them only iPhone screen tests, documents and pictures changed.

| Check | Passed | In 0.43 |
| --- | --- | --- |
| Shared, storage and screen tests on the computer | 2,574 | 2,546 |
| Android 9 and 16, each | 1,018 (1 left out by its own condition), and 31 in the first group | 1,016 and 31 |
| Android 15 | 1,050 (1 left out), 31 in the first group, 1,035 (1 left out) on the optimised release code | 1,048, 31, 1,033 |
| iPhone | 2,008 shared, 257 shared screen tests and 44 through the app | 1,983 and 257 |

The test left out measures speed on a file that is not in the repository. It was left out before as well.

**Regression.** All earlier tests of recording, runs, plans, coaching, strength, climbing, HYROX, imports, health, backups, widgets, records and the Wiki still run. Expected values changed only where 0.44 changed the fact: backup version 22, two more pages, and city maps shared by two editions of a course. The Android 9 disk error of 0.43 (OUT-13) did not come back in the two full Android 9 runs; that does not explain it.

**The athlete's own path.** The three Android journey tests and the three iPhone ones open the real app, tap the real rows and use real storage. The run is corrected and deleted on its own page. The backup is written and restored by the code behind the buttons; the file picker of the phone itself is not part of it.
