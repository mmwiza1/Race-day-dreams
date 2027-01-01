# Outstanding

**The one list of what is still open.** Other pages keep the history; this one says what is true now. A line leaves only when its last column is met, with a link to the proof in [RECORD.md](RECORD.md).
Last changed: 1 January 2027, for 0.44.0-test1 / 62.

**A missing picture is never a passed check.** iPhone pages without a picture, and charts nobody has seen, count as *not verified* in every report and score, even when shared tests pass or Android looks right.

## Faults and unknowns

| ID | What | Weight | Release | Closed when |
| --- | --- | --- | --- | --- |
| **OUT-02** | **iPhone run charts were never seen.** The pictures show the headings of Pace, Heart rate and Elevation; the charts are below the edge. Nor is there a picture of the route in pace colours or of the Dream Route card. Shared tests pass **In 0.41:** the three iPhone charts were seen in light and read right (run 52769785122). A recorded route, plain and by pace, and a chart in dark were seen in run 52805290872. The pace chart at the largest text reads right (run 52827311827). **In 0.44:** the Dream Route card was seen in light and reads right (run 53057075680, [picture](../dream-route-0.44/PICTURES.md)). **Still not seen:** that card in dark and with the largest text | Low | The next ordinary iPhone run | Pictures of the three charts, a recorded route by pace and the Dream Route card, in light, dark and largest text; one chart touched and read |
| **OUT-04** | The recorded GPS run was tried on an earlier 0.40 build (run 52650596077), not on the published file | Low | A real phone | Phone checks C1 and C2 on the published app |
| **OUT-09** | **Large backups are only partly solved (rest of C1-20).** Memory still grows with the history, and 128 MB is the limit. Saved training is not at risk. The Android button was corrected in 0.43: it copies the finished file in blocks. [Details](../exercise-wiki-0.43/BACKUP.md) | Low | Looked at again with every change to storage or backup and in every campaign, not only when a real history comes near the limit | Memory no longer grows with the history and the 128 MB ceiling is gone, or the owner accepts it. One large backup is made and restored on a real phone |
| **OUT-10** | **The whole muscle map in an Android article was never in one picture.** Its parts were seen. [Details](../exercise-wiki-0.43/PICTURES.md#not-seen) | Low | The next ordinary Android 15 run or campaign 002 | One picture of the article shows the complete map and its colour key |
| **OUT-11** | **The Wiki on iPhone with large text was never seen**, nor its equipment filter and a search by name. **In 0.44:** the Wiki home at the largest size was seen and reads right ([picture](../dream-route-0.44/PICTURES.md)); an article, the filter and the results were not | Low | The next ordinary iPhone run or campaign 002 | Wiki home, an article and the results read at the largest text size, nothing cut off |
| **OUT-12** | **The Wiki on a tablet was never seen** | Low | The next ordinary run with a wide screen or campaign 002 | Wiki home and an article read on a wide screen, on Android and iPad |
| **OUT-13** | **An Android 9 test failed once with a disk error** (`CoachCompletionStateTest`, run 52973529455) and passed when repeated. Probably a late reader after the data was deleted, **not proven. Not resolved.** [What is known](../exercise-wiki-0.43/ASSURANCE.md#the-release-run). Belongs to REL-03 | Unknown | Watched in every Android 9 run | The cause is shown and corrected, with a test that failed before. Passing again is not enough |
| **OUT-14** | **The map of a virtual journey can stay empty for a moment** the first time a course is opened, more than 1.5 seconds on the slow Android 16 test phone (run 53042610974). Everything else on the page is there. Not measured on a real phone | Low | With the next change to the journey pages | The time is measured on a real phone. If anybody notices it, the page says that the map is loading or the map is ready sooner |
| **OUT-05** | Reading a long plan with VoiceOver (C1-34). The cause is guarded and tested, but not tried on a real iPhone | High if it fails | A real iPhone | Phone check I7, ten times without closing |

## Only a real phone can answer

| ID | What | Closed when |
| --- | --- | --- |
| **REL-01** | Health Connect, Samsung Health and Apple Health with real data | [Checklist](campaign-001/DEVICE_CHECKLIST.md) A2 to A7, I8 |
| **G1 to G10** | Gym workouts from a real watch (0.42). Tested only with invented records. The owner will try them with a Galaxy Watch during normal gym use (31 December 2026) | [Checklist](campaign-001/DEVICE_CHECKLIST.md#d2-gym-workouts-from-the-watch) D2 |
| **REL-02** | Timers, notifications, widgets, battery, long recordings. From 0.41 also the get-ready, exercise and block timers: sound, vibration and locked screen | Checklist A8 to A13, B, C, D, I3 to I5; the timer checks are added with 0.41 |
| **REL-04** | **GPS recording, [issue #54](https://github.com/mmwiza1/Race-day-dreams/issues/54), normally and while saving power. Required before any public release**, see below | Checklist C1 to C8 on Android; I4, I9 and I10 on iPhone |
| **REL-05** | TalkBack and VoiceOver in the Exercise Wiki: articles, muscle map, search and filters. Only labels and order were tested by computer | Read from start to end with each, on a real phone |
| | Restoring a whole history on iPhone | Checklist I6 |

## Planned work

The findings of campaign 001 that remain are listed once, with their release, in the [roadmap](../reliability-0.40/ROADMAP.md#findings-left-after-040). REL-03, tests that fail now and then, is watched at every release. In 0.43: one Android 9 test, a disk error right after its data was deleted, [cause not proven](../exercise-wiki-0.43/ASSURANCE.md#the-release-run).

**Moved past 0.42 by the owner on 30 December 2026:** C1-09, known security notices in tools that only run on build machines, waits for a build tool update of its own. Confirmed again on 31 December 2026.

**The words of the Exercise Wiki** have not been reviewed by a qualified coach. That is a [part of campaign 002](CAMPAIGN_002.md).

OUT-10 to OUT-13 start no run of their own (owner, 31 December 2026).

## Being watched

**The release pictures check, over the next five published versions after 0.40.** Add a line for each version, also when nothing happened. It goes to the next CI efficiency review, together with V-2 and V-3.

| Version | Pull request asked for new pictures | Really needed? | Extra runner minutes, and what caused the request |
| --- | --- | --- | --- |
| 0.41.0-test1 | Yes | Yes: rest timers, timer settings and programme pages changed. 28 of 531 pictures differ visibly | None: taken in the Android 15 job, which had to run (52815955331) |
| 0.42.0-test1 | Yes | Yes: workout form, history and wide screens changed. 29 of 531 pictures differ by more than 1% | None: taken in the Android 15 job, which had to run (52878446020) |
| 0.43.0-test1 | Yes | Yes: the Exercise Wiki and the exercise pages changed. 27 new pictures, and 18 of the 531 older ones differ by more than 1% | None: taken in the Android 15 job, which had to run (52973529455) |
| 0.44.0-test1 | Yes | Yes: the journey pages are new and the Dream Route card changed. 16 new pictures, and 8 of the 558 older ones differ by more than 1% | None: taken in the Android 15 job, which had to run (53042610974) |

"Not needed" means that the change could not alter any page in the set. Count only minutes that would not have been spent otherwise: the Android 15 job usually runs anyway.

## Waiting for the owner

- Protecting `main`: [two minutes](GITHUB_SETTINGS.md).
- The phone checks above.

## Before any public release

A public release is the first version in an app shop, or the first offered to people outside the owner's own testers. Development builds may be published without these. **None may be waived because an emulator passed.**

**REL-04, GPS recording.** On the exact file to be released, on at least one real Samsung phone and one real iPhone:

| Situation | Android | iPhone |
| --- | --- | --- |
| Normal | A 30-minute run and one of more than 90 minutes, screen locked | The same |
| Saving power | A 30-minute run with Battery Saver ("Power saving" on Samsung) on from the start, and one where it is switched on halfway. Screen locked | The same with Low Power Mode |
| App restricted | A 30-minute run with the app's battery use left at "Optimised" | Does not exist |

**Distance, decided by the owner on 30 December 2026:**

| Situation | Target | Most that may be accepted |
| --- | --- | --- |
| Normal | Within 2 % | 2 % |
| Saving power | Within 2 % | 3 %, provisional until there are real numbers |

The app-restricted run saves no power for the phone as a whole, so it is judged as normal.

**Compared with what.** First choice: a course whose length is reliably measured, such as a running track (note the lane) or a certified race course. A watch that records by itself is a second comparison only: it has errors of its own.

**Distance alone is never enough.** Every run must also show all of this:

1. **Continuity:** no unexplained gap in the route, and time goes on.
2. **Locked screen:** it records reliably for the whole run.
3. **Honesty:** missing GPS is shown as missing, and never filled with invented distance, pace or route. If the phone holds back the location, the app says so.
4. **Nothing lost:** the finished run is saved and still there after the app and the phone are restarted.
5. The battery used is written down. No limit is set until there are real numbers.

**Repeated, approved by the owner on 30 December 2026.** On each platform:

| Runs | Situation |
| --- | --- |
| Three | Normal |
| Three | Saving power |
| One | Power saving switched on or off during the run |
| One | At least 90 minutes. It may also count as one of the normal or power-saving runs |

They are made in different places: open sky, and streets or trees. **Every run is reported by itself, not as an average.** This gate is required before a public release and does not hold back development builds.

**The gate is not met today.** No real phone has been measured. Only the owner declares it met, with the table of runs.

Android warns before the start when Battery Saver is on, and diagnostics record both settings. That is a help, not proof.

**Needs an owner decision:** the [GPS investigation](../gps-investigation-0.45/REPORT.md#17-acceptance-on-real-phones) found that Android can stop GPS completely while the screen is off and power is being saved. The 3 % limit is then probably out of reach for any app. The gate above is unchanged until the owner decides.

Privacy, signing and shop requirements belong to the release that first goes to a shop; see [opportunities](OPPORTUNITIES.md), O-06.
