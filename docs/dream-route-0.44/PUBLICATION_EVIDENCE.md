# 0.44.0-test1 / 62: publication evidence

Published 1 January 2027, 01:41 UTC, as **Latest Development Build**. No stable tag was made.

- Release: PR #139, `3fd343aca4223b931d7159f954cf28ef56ebf730`
- Android files built and tested from `b9cc66b02`, iPhone files built from `ff12c77aa`. After each, only tests of that phone, documents and pictures changed: the gate compares the sources
- Publishing run: [53070257500](https://github.com/mmwiza1/Race-day-dreams/actions/runs/53070257500), attempt 1, about five minutes. It built no app and repeated no Android or iPhone suite

## Where each result comes from

| Check | Run | Result |
| --- | --- | --- |
| Shared tests on the computer, Android 9, 15 and 16 | [53042610974](https://github.com/mmwiza1/Race-day-dreams/actions/runs/53042610974) | Passed: [counts](ASSURANCE.md#the-release-run) |
| iPhone | [53057075680](https://github.com/mmwiza1/Race-day-dreams/actions/runs/53057075680) | Passed |
| **Rehearsal of the publication, before the merge** | [53069351866](https://github.com/mmwiza1/Race-day-dreams/actions/runs/53069351866) | **Passed in 39 seconds**: both phones' files could be reused; nothing was published |
| Gate with every requirement | [53069544583](https://github.com/mmwiza1/Race-day-dreams/actions/runs/53069544583), attempt 2 | Accepted, every test result reused. In attempt 1 the formatter could not be downloaded (HTTP 429, too many requests); nothing in the code was wrong |
| Signed update from the published 0.43.0, 61 to 62 | Publishing run | Passed. All 284 rows, every preference and 6 diagnostic events kept; one new, empty table for journeys |
| Backup | Storage tests in 53042610974 and 53057075680 | Format 22. Older formats are read |
| Real pictures | 53042610974 and 53057075680 | [Opened and read](PICTURES.md), with what they do not show |

**Nothing was tried on a real phone.**

## Published files

Downloaded again from the public links; each matched its checksum. All carry 0.44.0 / 62. No simulator app was published.

| File | Bytes | Change from 0.43 | SHA-256 |
| --- | --- | --- | --- |
| Android APK, release key `e7af758a…fd929d` | 38,890,341 | +114,688 (+0.30%) | `7644e78a08b549c4e9439ba2888af1202d47aff8365ced07d2d935b98b43e1fe` |
| iPhone, unsigned | 67,073,012 | +329,653 (+0.49%) | `1c9c797caf7b71ea5939197855069bb9678e49f8b7381f6b8079935f7fc5cbd3` |
| iPhone with widgets, unsigned, experimental | 67,806,292 | +331,060 (+0.49%) | `7670e7278a49feedfe0c7890b8678be507d6825fe6b6d038ebebaa0456ebc3a6` |

## Requirements

```text
Requirements, 0.44.0-test1
- Asked for: 45. Done: 45
- Partly, unverified or deferred: none of the 45. Still open in the register: the rest of OUT-02, OUT-10 to OUT-12, every check with a real phone
- Process steps missed: none
- Not known before publication, found afterwards: none
```

## CI efficiency

```text
CI efficiency, 0.44.0-test1
- Machine time, checks: 377 Linux + 266 Mac = 643 min. Walks: none. Publishing: 8 min. Together 651
- Waiting: about 5 hours from the first full run to publication
- Money: nothing (public repository)
- Full runs: 2, then one for the iPhone alone, and one check of the draft by choice
- Repeated: the formatting check and the gate, once, because a download was refused
- Results reused: Android for the last iPhone run; every test and both phones' files by the closing check and by main
- Checks left out: none
- Release pictures: asked for once, needed, 0 min extra
- Failures by cause: app faults 0, new or outdated tests 3 runs, no Mac free 1, a refused download 1
- App faults found by these checks: none
- Compared with 0.43 (712 min): 9% less. With 0.42 (524 min): 24% more
```

About half could have been saved: [how](EFFICIENCY.md).

## Product assurance

```text
Product assurance
- Last comprehensive assurance: campaign 001 on 0.39.0, December 2026
- Published versions since: 5 of 5. The assessment is due: docs/assurance/ASSESSMENT_0_44.md
- Important changes since: how plans develop; places, bands, timers, search; gym workouts from a watch; the Exercise Wiki; journeys; database 29, backup 22
- Gaps: no phone or watch results; no outside coach has read the articles; the page list does not yet name the changes of 0.41, 0.42 and 0.44
- Recommended now? Yes, campaign 002 on the published 0.44.0
- Decision: deferred by the owner, 1 January 2027, until the GPS corrections are delivered and verified on real phones
- Meanwhile: the usual release checks, and the watch check in the gym
```
