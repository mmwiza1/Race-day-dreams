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

## Stage 2 table, comparison with PR #120, and rehearsal

Added when the full run has finished.
