# Outstanding

**The one list of what is still open.** Other pages keep the history; this one says what is true now. A line leaves only when its last column is met, with a link to the proof in [RECORD.md](RECORD.md).
Last changed: 30 December 2026, after 0.40.0-test1 / 58.

## Faults and unknowns

| ID | What | Weight | Release | Closed when |
| --- | --- | --- | --- | --- |
| **OUT-01** | **The notice of an unfinished climb can stay away.** A test failed once, in the optimised Android copy (run 52676926793): Home did not show the climb within 40 seconds. The cause is **not known**. A possible one: `rememberUnfinishedWork` takes a failed read for "nothing unfinished" and does not read again. The climb stays saved and opens from Bouldering | Low | 0.41 | A failed read is repeated on both phones, with a test that makes the read fail; and that climbing test passes in every full run of 0.41. One pass proves nothing |
| **OUT-02** | **iPhone run charts were never seen.** The pictures show the headings of Pace, Heart rate and Elevation; the charts are below the edge. Nor is there a picture of the route in pace colours or of the Dream Route card. Shared tests pass | Medium | 0.41, in its ordinary iPhone run | Pictures of the three charts, a recorded route by pace and the Dream Route card, in light, dark and largest text; one chart touched and read |
| **OUT-03** | **The treadmill form on iPhone.** That half-typed values come back (C1-38) was tried on Android only. iPhone uses the same shared code | Low | 0.41, same run | Type, close the app, open it: the values are there. Save: they are gone |
| **OUT-04** | The recorded GPS run was tried on an earlier 0.40 build (run 52650596077), not on the published file | Low | A real phone | Phone checks C1 and C2 on the published app |
| **OUT-05** | Reading a long plan with VoiceOver (C1-34). The cause is guarded and tested, but not tried on a real iPhone | High if it fails | A real iPhone | Phone check I7, ten times without closing |
| **OUT-06** | A run without distance shows a huge "Distance"; the word "unavailable" beside it is lost. Seen on iPhone; the page is shared. The sentence below it is right. Found on 30 December 2026 in the release pictures | Low | 0.41 | The whole sentence is readable at normal and largest text, with a layout test |

## Only a real phone can answer

| ID | What | Closed when |
| --- | --- | --- |
| **REL-01** | Health Connect, Samsung Health and Apple Health with real data | [Checklist](campaign-001/DEVICE_CHECKLIST.md) A2 to A7, I8 |
| **REL-02** | Timers, notifications, widgets, battery, long recordings | Checklist A8 to A13, B, C, D, I3 to I5 |
| **REL-04** | **GPS recording, normally and while saving power. Required before any public release**, see below | Checklist C1 to C8 on Android; I4, I9 and I10 on iPhone |
| | Restoring a whole history on iPhone | Checklist I6 |

## Planned work

The findings of campaign 001 that remain are listed once, with their release, in the [roadmap](../reliability-0.40/ROADMAP.md#findings-left-after-040). REL-03, tests that fail now and then, is watched at every release.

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

It passes when, in **every** row:

1. Distance is within 3 % of a watch or a measured course.
2. The recording is never stopped or lost, and time goes on.
3. If the phone itself holds back the location, the app **says so**, before the start or on the finished run. Missing parts are shown as missing. They are never filled with invented distance, pace or route.
4. The battery used is written down. No limit is set until there are real numbers.

Android warns before the start when Battery Saver is on, and diagnostics record both settings. That is a help, not proof. If row 2 cannot meet point 1 on a phone because of its system, the owner decides, with the numbers, whether the warning is enough.

Privacy, signing and shop requirements belong to the release that first goes to a shop; see [opportunities](OPPORTUNITIES.md), O-06.
