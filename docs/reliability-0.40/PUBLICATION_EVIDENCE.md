# 0.40.0-test1 / 58: publication evidence

Published 30 December 2026, 07:48 UTC, as **Latest Development Build**. No stable tag was made.

- Release: PR #126, `120f87d0f`, completed by PR #127 (pictures only), `99c0648a851f9964f1bf6176c44a8d690cf321bd`
- Android files built and tested from `5174e5955`; iPhone files from `77da56f48`. Only Android tests, scripts and documents changed between the two
- Publishing run: [52705355906](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52705355906), attempt 1

`main` built no app and repeated no Android or iPhone suite.

## Where each result comes from

| Check | Run in | Result |
| --- | --- | --- |
| Android 9, 15 and 16 | **Reused:** [52692373108](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52692373108), attempt 1 | Passed. 1,038 tests in the main suite on Android 15 |
| Optimised release code, Android 15 | **Reused:** same run | Passed. 1,023 tests |
| iPhone shared code, on-screen tests, device build | **Reused:** [52657439161](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52657439161) | Passed. That run as a whole failed, on Android tests |
| Promotion rehearsal | [52702334187](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52702334187) | Both platforms accepted |
| Walk on the Android release file | [52702330507](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52702330507) | No failed step, pictures read. The GPS run walk was done on an earlier build (52650596077), not on this file |
| Walk, iPhone 17 | [52672681862](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52672681862), and 52706814885 for C1-40 | Pictures read. Pace, heart rate and elevation were seen as headings, not as charts |
| Repeats for the iPhone crash, C1-34 | 52639173968, 52663571342 | 0 in 24. Before the correction: 1 in 12 |
| Signed update from the published 0.39.0, 57 to 58 | Publishing run | Passed. All 279 rows, every preference and 6 diagnostic events kept |

The database version stays at 26, so nothing had to be converted. Backup: files made by earlier versions were restored in the walks on both phones, and the backup tests passed in the suites above.

## Published files

Each file was downloaded again and matched its checksum. All carry 0.40.0 / 58. No simulator app was published.

| File | Bytes | Change from 0.39 | SHA-256 |
| --- | --- | --- | --- |
| Android APK, release key `e7af758a…fd929d` | 37,738,966 | +98,304 (+0.26%) | `a3c5c598d039415e647c74fff00a837ee4c51b76b9ed9f15fc3d79fc00162982` |
| iPhone, unsigned | 64,911,985 | +347,365 (+0.54%) | `91f2de1d94981e4595ac96a1ac1c48b1b19d3361b4a8c2d1eafdeaf9b6461bfc` |
| iPhone with widgets, unsigned, experimental | 65,631,639 | +349,496 (+0.54%) | `aaae8a938b547fdbb6ea30a61d6481fd4615492fdf82c2f2483596448646f0d2` |

## What went wrong on the way

| Where | Kind | Outcome |
| --- | --- | --- |
| Picture tour, two runs | Outdated or fragile test steps | Corrected, no check removed. The draft checks leave this tour out, so it was found late |
| `adb root`, once | Machine | The upgrade scripts try again |
| Unfinished climb on Home, once in the optimised tests | **Cause not known** | Passed in the next two optimised runs. See [README](README.md#release-runs) |
| First publication, run 52704158739 | Process | Stopped before anything was signed or published. `docs/screenshots` still held the 0.39 pictures: the job that adds them does nothing, and says nothing, when the branch has moved on. A notes commit had moved it. PR #127 added the pictures of the verified run, which passed the same check |

**For the next release:** after the full run, push nothing until the picture commit has arrived, or compare `scripts/screenshot-source.py` with `docs/screenshots/source.sha256` before merging.
Better: let the gate refuse when they differ. That changes a workflow, so it waits for the owner.

## CI efficiency

```text
CI efficiency, 0.40.0-test1
- Machine time, checks: 632 Linux + 193 Mac = 825 min. Walks: 169 + 130 min. PR #127, both publishing runs and the last iPhone walk are not in these figures
- Money: nothing (public repository)
- Runs that used a device or a Mac: 4. Failed jobs: 14 (266 min), 5 of them the gate refusing. Cancelled while running: 2 (34 min)
- Results reused: both iPhone jobs, in two later full runs, PR #127 and main; every Android result in PR #127 and main
- Checks left out: none
- Compared with 0.39 (491 + 287 min): 29% more Linux, 33% less Mac, 6% more together. More Linux because the Android 15 job ran four times
```

**Reuse of the iPhone test app in walks (V-1).** Measured in run 52706814885: the app was found, checked and used in a 28-second Linux job, and no Mac built it. Building takes 24.6 Mac minutes, the middle of ten earlier builds.
The three walks before it named their run themselves, so they are not counted as savings. Estimated, not measured: about 25 Mac minutes for each later walk that finds a fitting app.

## Product assurance

```text
Product assurance
- Last comprehensive assurance: campaign 001 on 0.39.0, December 2026
- Published versions since: 1 of 5
- Important changes since: unfinished work kept on Android, run cards, exercise choice, what comes after the last race
- Gaps: 27 of 178 pages never walked on one platform, 10 changed since their walk, 9 of 28 journeys unfinished on one, no phone results
- Risk signs: one test failure without a known cause
- Recommended now? No
- When: after five versions; a small one for coaching and storage after 0.42
```
