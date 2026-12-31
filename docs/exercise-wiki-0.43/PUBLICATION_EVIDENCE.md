# 0.43.0-test1 / 61: publication evidence

Published 31 December 2026, 16:39 UTC, as **Latest Development Build**. No stable tag was made.

- Release: PR #137, `dbe45482e53ede2a5630ba07303ac32bb21ac2a7`
- Android and iPhone files built and tested from `9635bdf0b`. Only pictures and documents changed after it
- Publishing run: [53000309466](https://github.com/mmwiza1/Race-day-dreams/actions/runs/53000309466), attempt 1, about six and a half minutes. It built no app and repeated no Android or iPhone suite

## Where each result comes from

| Check | Run | Result |
| --- | --- | --- |
| Shared tests, Android 9, 15 and 16, iPhone | [52973529455](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52973529455) | Passed: [counts](ASSURANCE.md#the-release-run). One Android 9 test failed once and passed when repeated; cause not proven |
| Gate with every requirement | [52999808444](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52999808444) | Accepted, every test result reused |
| Signed update from the published 0.42.0, 60 to 61 | Publishing run | Passed. All 284 rows, every preference and 6 diagnostic events kept; database 28 unchanged |
| Rehearsal of the publication | None | **Not done. A deviation from the process**, see below |
| Backup | Storage tests in 52973529455 | Older formats read; format 21 unchanged. [The Android button](BACKUP.md) |
| Real pictures | 52957923361 and 52973529455 | [Opened and read](PICTURES.md), with what they do not show |

**Nothing was tried on a real phone or watch.**

## Deviations from the process

| What | Effect | What changes |
| --- | --- | --- |
| **The rehearsal before the merge was not done**, although `AGENTS.md` asks for it. It is not done afterwards either: that the publication succeeded does not replace it | None seen. A fault in reusing the files would have shown only on `main` | It is a line of every release's [requirement list](../TESTING_AND_ASSURANCE.md#the-gate), with its run number, before the merge |
| **The candidate was pushed three seconds before the pull request was marked ready** | 146 machine minutes for a check of a draft that the full run repeated | [A short list and a fixed order](../DEVELOPMENT_WORKFLOW.md#before-a-pull-request-is-marked-ready) |

## Published files

Downloaded again from the public links; each matched its checksum. All carry 0.43.0 / 61. No simulator app was published; the one still on the page is older.

| File | Bytes | Change from 0.42 | SHA-256 |
| --- | --- | --- | --- |
| Android APK, release key `e7af758a…fd929d` | 38,775,653 | +676,239 (+1.77%) | `6f60c6c090992c3b0283f7beb89ffcf01d0a3a2ccc71ec78e91d8365c2a2072a` |
| iPhone, unsigned | 66,743,359 | +602,950 (+0.91%) | `cd3eb3e3c759433788f60cad7c9d60cad8bd3cf4a410ccb095d7a3c673383bc2` |
| iPhone with widgets, unsigned, experimental | 67,475,232 | +606,423 (+0.91%) | `765a608ac2132654b89d97bef35fffcb6213ac4414a032c780a1fb1793f2c738` |

## Requirements

```text
Requirements, 0.43.0-test1
- Asked for: 51. Done: 51
- Deferred: none
- Process steps missed: the rehearsal
- Open by the brief's own words: memory growth and the 128 MB limit of backups (OUT-09); every check with a real phone or watch
```

## CI efficiency

```text
CI efficiency, 0.43.0-test1
- Machine time, checks: 368 Linux + 335 Mac = 703 min. Walks: none. Publishing: 9 min. Together 712
- Waiting: about 5 hours from the first full run to publication
- Full runs: 2, and one check of the draft that was not needed
- Failed jobs: 96 Mac and 26 Linux min in the draft check, 39 in the first run, 35 in the second. Repeated: Android 9 (36 min), and the iPhone tests, which had not got a machine
- Results reused: every test and both platforms' release files, by the closing check and by main
- Checks left out: none
- Release pictures: asked for once, needed, 0 min extra
- Failures by cause: app faults 1, faulty new tests 1, outdated tests 1, unsteady older tests 2 (one cause not proven), no Mac free 1
- App faults found, and by which check: no way to the history with only watch workouts, by an iPhone screen test; wrong breathing advice in 23 articles and the order of search results, by reading the real pictures
- Compared with 0.42 (524 min): 36% more
```

## Product assurance

```text
Product assurance
- Last comprehensive assurance: campaign 001 on 0.39.0, December 2026
- Published versions since: 4 of 5
- Important changes since: how plans develop; places, bands, timers, search; gym workouts from a watch; the Exercise Wiki; database 28, backup 21
- Gaps: no phone or watch results; no outside coach has read the articles
- Risk signs: one Android 9 disk error in a test, not explained
- Recommended now? No full campaign. First the watch check (checklist D2)
- Why: nothing that decides about training changed in 0.43
- When: the full assessment after the next published version
- If it waits: a fault in how Samsung writes gym workouts stays unseen. What was typed is not at risk
- Meanwhile: the usual release checks
```
