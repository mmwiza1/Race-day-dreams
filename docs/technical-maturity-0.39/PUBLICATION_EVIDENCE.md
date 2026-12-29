# 0.39.0-test1 / 57: publication evidence

Published 29 December 2026, 13:12 UTC, as **Latest Development Build**. No stable tag was made.

- Release commit: PR #122, `25f148265a529caf94c7c471e0955661183b59b7`
- Build and tested commit of every published app file: `05baa9acd04ddafb8005af028ab4b447b855ec33`
- Publishing run: [52527016406](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52527016406), attempt 1
- 536 files differ between the two commits: pictures and documents only

`main` built no app and repeated no Android or iPhone suite. Merge to published: 6 minutes.

## Where each result comes from

| Check | Run in | Result |
| --- | --- | --- |
| Android 9, 15 and 16 | **Reused:** [52511149099](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52511149099), attempt 1 | Passed. 1,027 tests in the main suite on Android 15 |
| Optimised release code, Android 15 | **Reused:** same run | Passed. 1,012 tests |
| iPhone shared code, 37 on-screen tests (7 of them for widgets), device build | **Reused:** same run | Passed |
| Walk on the release file, Android 15 | [52524451265](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52524451265) | 6 of 6 journeys, pictures read |
| Walk, iPhone 17 | [52491834087](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52491834087), before the last two corrections | 5 of 6 journeys; the sixth stopped at a fault in the script |
| Promotion rehearsal | [52525902920](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52525902920) | Both platforms accepted |
| Signed update from the published 0.38.0, 56 to 57 | Publishing run | Passed. All 279 rows, every preference and 6 diagnostic events kept |

Nothing was skipped. The iPhone walk was not repeated for the last two corrections: large backups, which the iPhone tests cover, and rules for the Android test build.

## What the signed update carried

New in this release's data: a paused rest timer and a coaching note the athlete chose to keep. The main data fills 76 of 80 tables; the reason for each of the other four is in
[25F](25F-RELEASE_PROCESS.md). The database version stays at 26, so nothing had to be converted.

| | |
| --- | --- |
| Intended changes | None to existing rows. Opening 0.39 adds one diagnostic event |
| Unexpected changes | None |

## What went wrong on the way

| Where | Kind | Cause | Outcome |
| --- | --- | --- | --- |
| Run 1, `ebfb6bb3d`, Android 9, 15, 16 | Test fault, made in 0.39 | Two run page tests waited for ever | Tests corrected; the checks are the same |
| Run 1, Android 16 | **App fault, made in 0.39** | A very large backup needed too much memory | Corrected before publication. 0.38 did not have it |
| Run 2, `d2db52533`, Android 15 | Test build fault, made in 0.39 | The new shrinker separated two Kotlin classes in the optimised **test** app | Rules corrected. The release file was read in full: it does not have the fault |
| `host-tests`, first try | Machine | Fetching the project stood still for 30 minutes | Passed on the next try |
| iPhone walks | Machine | No Mac was free, twice | Queued again |

No test was removed or loosened to pass. Details: [25D](25D-RELIABILITY.md), [25C](25C-SECURITY.md).

## Published files

Each file was downloaded again and matched its checksum. The `latest` files are the same files. All carry 0.39.0 / 57.

| File | Bytes | Change from 0.38 | SHA-256 |
| --- | --- | --- | --- |
| Android APK, release key `e7af758a…fd929d`, not debuggable | 37,640,662 | -192,515 (-0.51%) | `069220442fd30a5594015e9b159d697bcb1e40c871a694a99a5afaa6e669162d` |
| iPhone, unsigned | 64,564,620 | -813,079 (-1.24%) | `7aebe5d75fbb0ca7319cc6a605434849e821cc99757d2b3bb99bb794188ccab3` |
| iPhone with widgets, unsigned, experimental | 65,282,143 | -818,448 (-1.24%) | `4238c80b53b9f30641e56ebaf72f182c4b544500cbe557ed50c6a9a8a7d07455` |

**No simulator app was published for 0.39.** The old link `Race-Day-Dreams-latest-ios-simulator.zip` still gives 0.38.0. The internal simulator build is still made for our own tests.

## CI efficiency

```text
CI efficiency, 0.39.0-test1
- Machine time, checks: 491 + 287 = 778 min, and 7 Linux min to publish. Walks: 112 + 157 min
- Waiting: 4 h 53 min from the first full run to published, of which publishing 6 min
- Money: nothing (public repository)
- Full runs: 3. Failed jobs: 7 (186 min), 3 of them the gate refusing. Repeated jobs: 2. Cancelled while running: 3 (85 min). Never given a machine: 4
- Results reused: every Android and iPhone result and file, from 52511149099, in main
- Checks left out: none
- Failures by cause: app faults 1, faults in tests or the test build 2, machines 3
- App faults found: large backup, by the Android 16 suite
- Stage 2 observation: 334 of 704 min saved, 69 min longer when everything passes, one app fault seen a full run later
- Compared with 511 Linux and 417 Mac min, the average of the last five releases before this policy: 4% and 31% less
```

First commit to published: 6 h 16 min.

## Product assurance

```text
Product assurance
- Last comprehensive assurance: 0.35.0, December 2026
- Published versions since: 5 of 5
- Important changes since: one programme planner, season coaching, shared forms, one storage code, a new compiler
- Gaps built up: 31 of 150 pages never walked on one platform, 102 changed since their walk, 14 of 28 journeys unfinished on one, no phone results
- Risk signs: architecture and dependencies; coaching for several sports; pages without evidence; real faults in two full runs in a row
- Recommended now? Yes, in full, on the published 0.39.0-test1
- Why: see docs/assurance/ASSESSMENT_0_39.md
- When: before any new feature
- If it waits: 0.40 would build on pages and coaching nobody has walked together
- Meanwhile: every release keeps its full suites, signed update and walks of changed pages
```

## Still open

- REL-03, in part: the exact iPhone mechanism, the 0.34.1 test crash, and the strength set test, whose cause is only likely.
- A notice about Kotlin's own build tool (CVE-2026-135284), until Kotlin 2.5. It concerns the build machine, not the app.
- Real phones: `../post-0.35-comprehensive-product-audit/DEVICE_CHECKLIST.md`.
- `main` is not protected on GitHub. The steps are in [GITHUB_SETTINGS.md](../assurance/GITHUB_SETTINGS.md); only the owner can take them.
- For the GitHub showcase: [SHOWCASE_COORDINATION.md](SHOWCASE_COORDINATION.md).
