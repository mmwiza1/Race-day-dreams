# 0.42.0-test1 / 60: publication evidence

Published 31 December 2026, 03:40 UTC, as **Latest Development Build**. No stable tag was made.

- Release: PR #133, `305a5ff0f81be4629db7539b61aaafac9e002c23`
- Android and iPhone files built and tested from `8546f7952`. Only pictures and documents changed after it
- Publishing run: [52894941020](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52894941020), attempt 1, about five minutes. It built no app and repeated no Android or iPhone suite

## Where each result comes from

| Check | Run | Result |
| --- | --- | --- |
| Shared and storage tests on the computer | [52878446020](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52878446020) | 2,517 passed, and the older suites |
| Android 9 and 16 | Same run | Passed: 1,011 in each main suite (1 left out by its own condition), 31 in the first group |
| Android 15 | Same run | Passed: 1,043 (1 left out), 31 in the first group, and 1,028 (1 left out) on the optimised release code |
| iPhone | Same run | Passed: 1,964 shared, 247 screen tests, 23 through the app |
| iPhone release files | Same run | Built and checked |
| Rehearsal | [52894727556](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52894727556) | Both platforms accepted |
| Signed update from the published 0.41.0, 59 to 60 | Publishing run | Passed. All 282 rows, every preference and 6 diagnostic events kept; database 27 to 28, two new empty tables |
| Backup | Storage tests in 52878446020 | Formats 1 to 21 read; restored journeys passed |
| Release pictures | 52878446020 | The check asked for new ones. 29 of 531 differ by more than 1%; the 18 with the largest difference were opened and nothing is broken |
| **New watch workout pages** | 52878446020 | Text, names and button sizes pass. **Not seen by a person** ([OUT-08](../assurance/OUTSTANDING.md)) |

**Nothing was tried on a real phone or watch.**

## Published files

Downloaded again from the public links; each matched its checksum. All carry 0.42.0 / 60. No simulator app was published.

| File | Bytes | Change from 0.41 | SHA-256 |
| --- | --- | --- | --- |
| Android APK, release key `e7af758a…fd929d` | 38,099,414 | +147,456 (+0.39%) | `3216c36f7ddca1432e261b9af1e17a174fb10229119703f962d1d910d5b7c091` |
| iPhone, unsigned | 66,140,409 | +551,406 (+0.84%) | `f8b7df6cb2b65b6ee5567b00eea2b140a8ecdd91a427136b85de799cee84561c` |
| iPhone with widgets, unsigned, experimental | 66,868,809 | +555,416 (+0.84%) | `7261933fb3085c998df28f37ef540718e1b035939419d4095b0868bb26b4b754` |

## What went wrong on the way

| Where | Cause | Outcome |
| --- | --- | --- |
| First full run, 4 of 1,011 Android tests | One fault of this release, an unclear reason for a damaged backup; three from a wrong measure in a new test | Corrected, [details](ASSURANCE.md#first-full-run-31-december-2026) |
| Pictures of the new pages | Saved in a folder that the test run does not collect | OUT-08; [drawn on a computer afterwards](pictures/README.md) |
| C1-20 was called done | The growth test measured the storage code, not the Android button | Found on 31 December after the owner asked: [BACKUP.md](BACKUP.md), OUT-09 |

**For the next release:** a new screen test must save its pictures where the others go (`/data/local/tmp/racedaydreams-screenshots`). A changed limit needs a look at which check now speaks first.

## Requirements

```text
Requirements, 0.42.0-test1
- Asked for: 56. Done: 54
- Deferred: C1-09 and C1-30, by the owner on 30 December 2026
- Not known before publication, found afterwards: none so far
```

## CI efficiency

```text
CI efficiency, 0.42.0-test1
- Machine time, checks: 282 Linux + 236 Mac = 518 min. Walks: none. Publishing: about 5 min. The rehearsal is not in these figures
- Waiting: about 4 hours from the first full run to publication
- Walks: none; 0 min for pictures only
- Money: nothing (public repository)
- Full runs: 2. Failed jobs: 96 min in the first. Repeated jobs: 0. Never given a machine: 9, stopped before they started
- Results reused: both platforms' release files and every test in main. The second full run reused nothing, because the app itself had changed
- Checks left out: none
- Release pictures: asked for once, needed, 0 min extra
- Failures by cause: app faults 1, faulty new tests 3, outdated tests 0, machines 0
- App faults found, and by which check: the damaged backup's reason, by an Android screen test
- Compared with 0.41 (498 min of checks and 373 of walks): checks 4% more, everything together 41% less
```

## Product assurance

```text
Product assurance
- Last comprehensive assurance: campaign 001 on 0.39.0, December 2026
- Published versions since: 3 of 5
- Important changes since: how plans develop; places, bands, timers, search; gym workouts from a watch; database 28, backup 21
- Gaps: no phone or watch results; the new pages not seen
- Risk signs: a new backup format, and a feature that joins several others
- Recommended now? No full campaign. First ten minutes with a real watch (checklist D2)
- Why: the changed areas were tested end to end; emulators cannot answer what is open
- When: a small check of coaching and storage after two or three weeks of real use; the full assessment after two more versions
- If it waits: a fault in how Samsung writes gym workouts stays unseen. What was typed is not at risk
- Meanwhile: the usual release checks
```
