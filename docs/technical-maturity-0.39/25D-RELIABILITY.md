# 25D. Failures that come and go: REL-03

"Confirmed" means we made it happen, or the log names it. "Suspected" means it fits the evidence and nothing more. A later pass is never used as proof.

| Failure | Cause | Change in 0.39 | What now protects us | Still uncertain |
| --- | --- | --- | --- | --- |
| iPhone: the app stops settling after **Return to recording** | **Reproduced.** Mechanism **suspected** | The return control is hidden only once the recorder is fully open | The existing iPhone tests, and the `return` walk, which counts | Which part of iOS waits. See below |
| Android 15: `GpsRunDetailTest`, "multithreaded access to SnapshotStateObserver" | **Confirmed** for one test. The others had the same set-up | Every test of this page uses the test's own clock and thread. **The first version of this change made two tests hang**; see below | The set-up itself, and a scroll helper that gives up with a message | A test fault. No sign of it in the app |
| Android 15, optimised: the unfinished strength set, "the message must be announced" | **Suspected:** the test typed and tapped at once, while the keyboard moved the page | The test closes the keyboard first, and prints the page if it fails | Same check, not weakened. The next failure explains itself | Seen once and **never reproduced**. Not proved fixed |
| Android 9: `capturesMaterialDevice…` | **Confirmed from the log:** the emulator vanished ("device 'emulator-5554' not found") | None needed | | It was wrongly listed as an app crash |
| A Compose crash on a Gym Now test page, on our own computer, in 0.34.1 | **Unknown** | None | | **Open.** Seen once, in a test page and never in the app |

## The iPhone recording

**Evidence.** In every saved failure log, the first "App animations complete notification not received" comes right after a tap on Return to recording. Each later wait then costs 60 seconds, until the test's five minutes are used up.

**Measured.** A walk minimises and returns to a recording, up to 40 times in each of 8 recordings, light and dark, on an iPhone 17 simulator.
A return that takes more than 30 seconds counts as stuck and ends that recording.

| Version | Returns | Stuck | Run |
| --- | ---: | ---: | --- |
| Published 0.38.0 | 262 | **3** (returns 19, 37 and 6) | 52476637138 |
| 0.39 | 320 | **0** | 52476649627 |

A normal return takes 1 to 4 seconds. One in 0.39 took 12.8 seconds, on the first recording, and then settled.

**What it means for a person.** The app keeps working: the later steps of the failed tests were still carried out, slowly. The recording is not affected. "Stuck" is what Apple's test tool reports, and nobody has reported it from a phone.

**Suspected mechanism.** The control lives in the system's bar above the tabs. It was removed while it was still answering the tap, as the full-screen recorder covered it. The older banner control never failed.

**What the numbers can prove.** At the 0.38 rate, a version with the same fault would pass 320 returns without one failure about 1 time in 40.
The 0.38 rate is itself measured from only three failures. Allowing for that, chance alone would give a result this clear about 1 time in 11.
The seven earlier release failures at the same tap support the same rate. This is good evidence that the fault is gone, **not certainty**.

**If it returns,** run the `return` walk on the version concerned (`scripts/audit/walks/return.txt`). It gives a count in about 35 minutes, instead of waiting for a release check to fail.

## The correction that broke two tests

In the first full run (52480442610), `figuresComeFirst…` and `largeDarkText…` stood still for ten minutes each, on Android 9, 15 and 16.

**Confirmed, a test fault made in 0.39.** Compose's `performScrollTo` asks for a scroll again and again until the page has moved. With the new clock a scroll waits its turn, so the call never returned. It happened on our own computer too.
**Corrected:** the tests scroll once, let the page move, and look again, at most five times. The checks themselves are unchanged. No other test combines that clock with that call.

The lost 20 minutes also pushed Android 9 and 15 over their 45-minute limit, so most of their tests did not run.

## A real fault found by the same run: large backups needed too much memory

`testBoundedRetainedStrengthHistory…` ran out of memory on Android 16, with a limit of 192 MB. The two hanging tests may have used some of it. They were **not** the cause: measured alone, exporting a 15.6 MB backup needed **more than 224 MB**.

**Cause, confirmed.** Since checkpoint 25B, Android uses the storage code it shares with iPhone. That code held several whole copies of the backup at once. An athlete with many years of long workout notes could have been unable to make a backup. No published Android version has this fault.

**Corrected.** The text is written and checked in small pieces, and each stage is let go before the next.

| 450 workouts, 15.6 MB | Before | After |
| --- | --- | --- |
| Export | Failed at 224 MB | Works at 96 MB |
| Restore | Failed at 128 MB, worked at 160 MB | Works at 96 MB |

On the Android 16 emulator, a 15.8 MB backup was then exported and restored within the 192 MB limit (119 MB in use after the export, 52501147169). The two run page tests took 2 seconds each.

The file is byte for byte the same, and every check is still made. `LargeBackupMemoryTest` now does both with 128 MB, on every host test run. It fails with the old code.

## Status of REL-03

**Substantially resolved, not closed in full.** Two causes are confirmed and one is corrected with measured evidence. The strength set test has a likely cause only, and the 0.34.1 crash has none.
