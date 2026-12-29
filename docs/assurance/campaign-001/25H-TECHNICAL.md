# 25H. Architecture, reliability, security, performance and test strength

Published version 0.39.0-test1 / 57. Findings carry the numbers used in the [register](FINDINGS.md).

## Architecture: resolved, or only moved?

| Earlier finding | Verdict now | Why |
| --- | --- | --- |
| ARCH-01 Android's own goal form | **Resolved** | One shared form. No Java screen is left |
| ARCH-02 Two programme generators | **Resolved** | One generator and one programme type. The old block is converted once and only its reader remains |
| ARCH-03 Storage rules twice | **Resolved for the rules.** One part remains by design | Every save, restore and retention rule exists once. The table definitions still exist twice: in `ProfileDatabase.java` for Android and in `SchemaStatements.kt` for shared code. The second is generated from the first and a test compares them, so they cannot drift unnoticed |
| ARCH-04 Gym Now did too much | **Coordinator resolved, screens not** | The coordinator went from 2,868 lines to 560, in parts that cannot write at the same time. The screen beside it has a function of about 990 lines |
| ARCH-05 Unused code | **Resolved** | `check-unused.py` finds none in 1,072 files. It compares names, so an unused function that shares its name with a used one can escape |

| Size | Production lines | Test lines |
| --- | ---: | ---: |
| Rules (`sharedDomain`) | 88,382 | 44,770 |
| Storage (`sharedStorage`) | 20,464 | 29,463 |
| Screens (`sharedUi`), both platforms | 60,367 | 11,835 |
| iPhone only | 11,272 | |
| Android only | 18,329 | 47,810 |

**What is good.** The layers hold: no rule imports storage or a screen, no storage class imports a screen, and no shared file imports Android or iOS code. Rules can be tested without a device. There are
two TODO notes in the whole application.

**What is not (C1-08).** The remaining size is in screens. `SharedGymWorkoutScreen`, `StrengthInsights` (1,790 lines) and `SharedDashboards` (1,424) hold functions of several hundred lines, and 216 of about 7,600
functions are longer than 150 lines, many of them catalogue data. Screens also have the fewest test lines for their size. Every usability change of the next releases lands there, so split each one when it is
next changed. A separate rewrite is not worth its risk.

37 screen files use storage types directly. That is a shortcut, not a fault: it makes a storage change touch screens.

## Reliability: REL-03

| Failure | Kind | State after this campaign |
| --- | --- | --- |
| iPhone stops settling after Return to recording | Application, mechanism suspected | See "Machine evidence" below |
| Unfinished strength set, Android 15 | Test, cause suspected | Not seen again. **Still not proved fixed** |
| Test page crash in 0.34.1 | Unknown | Not seen again. **Still open** |
| Emulator's own launcher "isn't responding" | Machine | Found by this campaign. It covered our app and made walks fail. The walker now notes and closes it |

**Machine evidence.** On the iPhone 17 simulator the published app was sent away from a recording and brought back 320 times: eight walks of 40, four in light and four in dark (run 52543816168). It settled every
time; the slowest return took 2.2 seconds. The fault did not appear.

A run that is not repeated proves nothing, and neither does one that is. REL-03 stays **partly resolved**.

## Security and privacy

| Area | Result | Evidence |
| --- | --- | --- |
| Libraries in the app | 124, no known notice | OSV, 29 December 2026. OSV knows some of these packages poorly, so "none" is weak evidence |
| Build tools | 151, **11 with notices** (guava, protobuf-java, netty, commons-compress, jose4j, bouncycastle, jdom2) | They come with the Android and Gradle tools, run only on build machines and are not in the app. **C1-09**, low |
| Kotlin build-tool notice CVE-2026-135284 | Still open, build machine only, corrected in Kotlin 2.5.0 | Move to 2.5.x when Compose supports it |
| Network | Two purposes: the optional update check and an update you choose. Both go to GitHub. Two links open HYROX pages in the browser | Addresses in the source; unencrypted traffic is off by default |
| Android backup by the system | Off (`allowBackup=false`) | Manifest |
| Permissions | 33 on Android, each tied to a feature, asked for when used. Health permissions are optional one by one | Manifest. **All 16 health permissions are for optional imports**; none blocks the app |
| Battery exception request | Asked only from the recording page | The one permission a shop review would question |
| Backup file | Holds everything in readable text and is **not encrypted**. The iPhone says so beside the export buttons; Android says it only under Privacy (**C1-11**, low) | Known choice. A password option belongs in the opportunities list |
| Diagnostics | Cleaned of names, places and values by shared code with its own tests | Reused from 0.39: same code |
| Release signing | The key exists only in the publishing job on `main`; pull requests never receive it | Workflow file |
| Origin of the files | Every published file names its commit and is checked before publishing | Run 52527016406 |
| Workflows | Read-only by default; no job runs a stranger's pull request with secrets | Workflow files |

**C1-10, low: outside build steps are named by a movable label.** All of the workflows' outside steps use labels such as `@v2`, which their owner can point at new code. One of them,
`reactivecircus/android-emulator-runner`, runs in the publishing job after signing, where the finished file and a token that can change releases are present. Naming the exact commit closes this. It is a CI
change, so it is only recommended here.

**Repository protection.** `main` has no protection: nothing on GitHub's side stops a direct push or a merge with failed checks. The release gate protects publication, not the branch. Secret scanning and
push protection are on. This is the owner's decision and was not changed.

## CI Stage 1

One release cannot show a trend. These are job minutes from GitHub's own start and finish times, without waiting time:

| Release branch | Checks, Linux | Checks, Mac | Walks, Linux | Walks, Mac |
| --- | ---: | ---: | ---: | ---: |
| 0.37 | 292 | 181 | 125 | 142 |
| 0.38 | 470 | 326 | 291 | 171 |
| 0.39, the first with Stage 1 | 461 | 287 | 112 | 157 |

- **Working:** pull requests with documents only start no tests. Jobs that passed were reused with their origin named, instead of being repeated after another job failed.
- **Not visible yet:** a lower total. 0.39 changed storage, which touches everything, so nearly everything had to run. A release that changes one screen is the fair test.
- **Largest remaining waste:** runs that stop halfway. 0.38 had six cancelled and four failed check runs, 0.39 two and three. Failing sooner on the computer saves more than any rule about machines.
- **Unreliable:** the emulator (vanishing, its launcher hanging) and Mac machines that never start.
- **Advice:** keep Stage 2 off and keep the review after five releases. Nothing here justifies an earlier one.

## Do the tests catch real faults?

Sixteen faults were put into a throwaway copy, one at a time, and the unit tests run each time ([list](data/deliberate-faults.tsv)). The copy has been removed; nothing reached a branch.

| Result | Count | Which |
| --- | ---: | --- |
| Caught | 9 | Eligible bests, pounds, poor GPS, GPS while paused, recovery days, deleted runs, open workouts (2), goals in a restore |
| Missed, but harmless | 2 | A second open workout and broken links: the database refuses both on its own |
| **Missed: a real gap** | **5** | Drop sets in the estimated maximum; odd distances as a best; effort 8 as "demanding"; the one-hour limit for irregular bedtimes; a forgotten database step |

**Finding C1-24, medium, test gap.** The five behave correctly today, but a later change could break them and every unit test would stay green. The first already has a test, with numbers that cannot fail: the drop set in it is too light to
become a best. Five small tests close it. The tests that run on an Android device were read, not run against these faults.

The eleven faults put into the release checks were all caught.

## Performance

The published app on the Android 15 emulator. **These are not phone speeds.** They show whether more data makes the app slower.

| | Empty | 26 weeks | About 5 years |
| --- | ---: | ---: | ---: |
| Database | Small | 2.7 MB | 5.0 MB |
| Cold start, middle of five | 755 ms | 827 ms | 814 ms |
| Today ready, last measured | | 860 ms | 771 ms |
| Memory | | 61 MB | 60 MB |

- **No slowdown with years of data.** The differences are ordinary variation.
- Smoothness could not be judged: an emulator without graphics hardware draws every frame late, with or without data.
- Battery was not measured. It needs a phone.
