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
