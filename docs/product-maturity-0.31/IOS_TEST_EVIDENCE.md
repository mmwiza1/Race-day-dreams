# iPhone simulator evidence for 0.31.0-test1 / 46

**Result:** the suite passed in full before the merge and still applies. It was not repeated on `main`.

| | |
| --- | --- |
| Tested commit | `c2dc39eadc9d9c375dd1abe51d94e3215c7d880c` |
| Run | [51349805557, apple-shared](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51349805557/job/158642233755), 23 December 2026 |
| Version actually built | GitHub's test merge `1e1e82f49`: the same file tree as the tested commit (`106ac0b24`) |
| Merged commit | `4e55bf27d62b44cee7691182c89210f2399c5b43` (PR #90) |

## What passed

- **On screen:** all 36 tests in the project: 23 app, 6 workout-saving and 7 widget. None failed or was left out.
- **Shared code:** the simulator suites of all four modules, with 1,792 test functions and none marked ignored. The job
  log has no per-module totals, so this is the number in the source.
- **Startup:** the app launched and opened its database.

## What changed after the test

`git diff c2dc39ead 4e55bf27d` lists 542 files: 535 under `docs/screenshots`, 6 documents in this folder and
`CONTINUE_CODEX.md`. The iPhone build and tests read none of them. `iosApp`, the four shared modules, `app`, `scripts`,
`gradle`, `.github` and the root build files have identical Git tree or file hashes.

The change that added evidence reuse came next. It touches documents, two scripts and the rule for when the simulator job
starts. The job's machine, Xcode version and steps are unchanged.

## Coverage of 0.31 on iPhone

| Area | Tests |
| --- | --- |
| Widget pages, styles, text sizes, colours, dates, spoken text, links | `TrainingWidgetTests` |
| Settings, training words, tabs, back swipe, dates, keyboard | `NativeShellTests` |
| Backup, restore, unfinished goal answers, reminders, recording | `NativeShellTests` |
| Past workouts, Gym Now, Apple Health choice, live coach | `RunningWorkoutPersistenceTests` |
| Plate calculator, grades, diagnostics, coaching and storage rules | Shared module tests |

**Not covered by any simulator run:** widgets placed on a real Home Screen, signing, background delivery and real GPS or
Apple Health data. They stay in `PHYSICAL_DEVICE_ACCEPTANCE.md`.

## Why it was not repeated

GitHub had no free Mac: attempts 1 and 2 of run 51365104480 were cancelled before any step ran, and attempt 3 was still
waiting when the owner approved reusing the evidence.
