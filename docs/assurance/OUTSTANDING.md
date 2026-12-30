# Outstanding

**The one list of what is still open.** Other pages keep the history; this one says what is true now. A line leaves only when its last column is met, with a link to the proof in [RECORD.md](RECORD.md).
Last changed: 30 December 2026, after the release checks of 0.41.0-test1 / 59 passed.

**A missing picture is never a passed check.** iPhone pages without a picture, and charts nobody has seen, count as *not verified* in every report and score, even when shared tests pass or Android looks right.

## Faults and unknowns

| ID | What | Weight | Release | Closed when |
| --- | --- | --- | --- | --- |
| **OUT-01** | **The notice of an unfinished climb can stay away.** A test failed once, in the optimised Android copy (run 52676926793): Home did not show the climb within 40 seconds. The cause is **not known**. A possible one: `rememberUnfinishedWork` takes a failed read for "nothing unfinished" and does not read again. The climb stays saved and opens from Bouldering **In 0.41:** a failed read is tried again on both phones, with a test whose reads fail; the climbing test passed too (run 52815955331). Leaves this list when 0.41 is published | Low | 0.41 | A failed read is repeated on both phones, with a test that makes the read fail; and that climbing test passes in every full run of 0.41. One pass proves nothing |
| **OUT-02** | **iPhone run charts were never seen.** The pictures show the headings of Pace, Heart rate and Elevation; the charts are below the edge. Nor is there a picture of the route in pace colours or of the Dream Route card. Shared tests pass **In 0.41:** the three iPhone charts were seen in light and read right (run 52769785122). A recorded route, plain and by pace, and a chart in dark were seen in run 52805290872. The pace chart at the largest text reads right (run 52827311827). **Still not seen: the Dream Route card on iPhone** (off until chosen in Settings; 0.41 did not change it). `k041-route.txt` is ready for it; no session is started for this one picture | Low | The next ordinary iPhone run | Pictures of the three charts, a recorded route by pace and the Dream Route card, in light, dark and largest text; one chart touched and read |
| **OUT-03** | **The treadmill form on iPhone.** That half-typed values come back (C1-38) was tried on Android only. iPhone uses the same shared code **In 0.41:** on iPhone the values came back after closing the form. Closing the app brings them back too, and the form is empty after saving (run 52805290872). Leaves this list when 0.41 is published | Low | 0.41, same run | Type, close the app, open it: the values are there. Save: they are gone |
| **OUT-04** | The recorded GPS run was tried on an earlier 0.40 build (run 52650596077), not on the published file | Low | A real phone | Phone checks C1 and C2 on the published app |
| **OUT-05** | Reading a long plan with VoiceOver (C1-34). The cause is guarded and tested, but not tried on a real iPhone | High if it fails | A real iPhone | Phone check I7, ten times without closing |
| **OUT-06** | A run without distance shows a huge "Distance"; the word "unavailable" beside it is lost. Seen on iPhone; the page is shared. The sentence below it is right. Found on 30 December 2026 in the release pictures **In 0.41:** the words are whole, with a layout test at three text sizes, passed on three Android versions (run 52815955331). Leaves this list when 0.41 is published | Low | 0.41 | The whole sentence is readable at normal and largest text, with a layout test |

## Only a real phone can answer

| ID | What | Closed when |
| --- | --- | --- |
| **REL-01** | Health Connect, Samsung Health and Apple Health with real data | [Checklist](campaign-001/DEVICE_CHECKLIST.md) A2 to A7, I8 |
| **REL-02** | Timers, notifications, widgets, battery, long recordings. From 0.41 also the get-ready, exercise and block timers: sound, vibration and locked screen | Checklist A8 to A13, B, C, D, I3 to I5; the timer checks are added with 0.41 |
| **REL-04** | **GPS recording, normally and while saving power. Required before any public release**, see below | Checklist C1 to C8 on Android; I4, I9 and I10 on iPhone |
| | Restoring a whole history on iPhone | Checklist I6 |

## Planned work

The findings of campaign 001 that remain are listed once, with their release, in the [roadmap](../reliability-0.40/ROADMAP.md#findings-left-after-040). REL-03, tests that fail now and then, is watched at every release.

## Being watched

**The release pictures check, over the next five published versions after 0.40.** Add a line for each version, also when nothing happened. It goes to the next CI efficiency review, together with V-2 and V-3.

| Version | Pull request asked for new pictures | Really needed? | Extra runner minutes, and what caused the request |
| --- | --- | --- | --- |
| 0.41.0-test1 | Yes | Yes: rest timers, timer settings and programme pages changed. 28 of 531 pictures differ visibly | None: taken in the Android 15 job, which had to run (52815955331) |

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

Privacy, signing and shop requirements belong to the release that first goes to a shop; see [opportunities](OPPORTUNITIES.md), O-06.
