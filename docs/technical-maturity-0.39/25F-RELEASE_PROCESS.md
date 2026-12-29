# 25F. Release process, and Stage 2 observation

Stage 2 is **watched, not switched on**. The full checks ran as before.

## Five tables the update test did not fill

The test installs the published version, fills it with invented data, updates it and compares every row.

| Table | Result | Why |
| --- | --- | --- |
| `gym_rest_timers` | **Now filled** | A paused rest timer with a minute left belongs to the unfinished workout |
| `preserved_best_efforts` | Not filled, on purpose | Only restoring a backup writes it. The backup tests cover that |
| `strength_programme_current` | Filled by the second, smaller data set | One athlete cannot have both kinds of current programme |
| `plan_adjustments`, `training_plans` | Not filled, on purpose | Old tables. No current code creates a row; only an old backup can. The backup tests fill them |

The test now also carries a coaching note the athlete chose to keep. In all, the main data set fills 76 of 80 tables.

**Intended changes on update** are listed in `scripts/upgrade-fixture.json`, apart from the comparison. Any other difference fails the test.

## Outside faults while checking 0.39

| What happened | Cost | Tests run |
| --- | --- | --- |
| The iPhone return walk was cancelled twice, because no Mac was free for 15 minutes | Waiting only | None |
| `host-tests` stood still while fetching the project from GitHub, until its 30-minute limit | 30 Linux minutes, and the device jobs started 30 minutes late | None |

**Proposed for the next infrastructure change:** a five-minute limit on the fetch step of each job. It removes no check. Not done now, because a change to the workflow during a release needs its own validation.

## Stage 2: what it would have done in the three full runs

Minutes are machine time, from `scripts/ci-report.py --observe`. "Now" is what really ran.

| | [Run 1](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52480442610) | [Run 2](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52501147169) | [Run 3](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52511149099) |
| --- | --- | --- | --- |
| Commit | `ebfb6bb3d` | `d2db52533` | `05baa9acd` |
| Result | All three Android jobs failed | Android 15 failed. iPhone tests stopped by hand once their result could not count | All passed |
| Checks run now | 6, and host tests 0 minutes | 7 | 7 |
| Checks Stage 2 would run | 3 | 3 | 7 |
| Checks it would hold back | 4 | 4 | 0 |
| Results reused | 0 | 0 | 0 |
| Minutes used now, Linux / Mac | 155 / 115 | 112 / 70 | 149 / 103 |
| Minutes saved | 209 | 125 | 0 |
| Longest wait, now / Stage 2 | 85 / 52 | 45 / 39 | 78 / 147 |
| Wrong "not affected" decisions | 0 | 0 | 0 |
| Faults seen later than now | **1** | 0 | 0 |

- **The later fault is real.** In run 1 the large backup ran out of memory **on Android 16 only**. Stage 2 would have held Android 16 back because Android 15 had failed for another reason. The fault would have appeared one full run later, not been lost: a release always needs all seven checks.
- **The rules for what a change affects were hardly tried.** All three runs carried a new app version, so every check was needed. The saving came only from starting Android 15 first.
- **Upkeep:** one correction to the tool, none to the workflows. The table must be read by a person: a check stopped by hand is not a pass.

### Against the forecast in PR #120

| | Forecast for a release like 0.38 | 0.39 |
| --- | --- | --- |
| Saving in full checks | About 40% | 334 of 704 minutes, **47%** |
| Where from | Failed runs and unaffected checks | Failed runs only |
| Wait in a passing run | Longer | **69 minutes longer** |

The saving is close to the forecast, but it rests on two failed runs. In a release whose first full run passes, Stage 2 would save nothing and add about an hour.

### Side by side, or Android 15 first?

**Recommendation: leave Stage 2 off for now.** Side by side found a real data fault a run earlier and finishes a good run an hour sooner. Android 15 first pays only when a run fails. Look again after a release with small changes, where the rules for unaffected checks get a real trial. The owner decides.

## Rehearsal of the release

[Run 52525902920](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52525902920) made the real decision and published nothing. **Both platforms accepted:** the files built and tested on `05baa9acd` would be published without a new build. The 533 files changed since are the refreshed pictures and their two record files.

| Part | Result |
| --- | --- |
| Gate | Passed after all seven checks. It refused runs 1 and 2 |
| Practice update with throwaway keys, Android 15 | Passed |
| Optimised copy of the app, Android 15 | Passed, 1,012 tests |
| Public simulator app | No longer published. The internal build is still made and used by the walks |

The update from the published 0.38 with the real key runs in `main`, before anything is published.
