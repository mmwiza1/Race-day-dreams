# 0.35.0-test1 / 52: publication evidence

Published 25 December 2026, 22:57 UTC, as **Latest Development Build**. No stable tag was made.

- HYROX merge: PR #107, `8d7c1f8d0e54debbdf3093e74843d717021f8170`. Its publishing run stopped before anything was published.
- Release commit: PR #108, `b52f5b55026e915cfa0367488841e88588384ee0`
- Build and tested commit of every published app file: `a080a7e6a37c7a67791c82150be6bacf9d5ffa73`
- Publishing run: [51860018931](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51860018931), attempt 1
- The build and release commits hold identical files

`main` built no app and ran no Android or iPhone suite. Merge of PR #108 to published: 7 minutes.

## Where each result comes from

| Check | Run in | Result |
| --- | --- | --- |
| Android 9 and 16 | **Reused:** [51845454344](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51845454344), attempt 1 | Passed. 1,050 tests in the main suite on each |
| Android 15, and optimised release code | **Reused:** same run, attempt 2 | Passed. 1,050 and 1,004 tests |
| iPhone shared code, 36 on-screen tests, device build | **Reused:** [51845454330](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51845454330), attempt 1 | Passed |
| Promotion rehearsal before merging | [51859831699](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51859831699) | Both platforms accepted |
| Exercise guides, formatting, release scripts | Publishing run | Passed |
| Signed update from the published 0.34.1, 51 to 52 | Publishing run | Passed. All 257 rows, every preference and both diagnostic events kept. Database 24 to 25 adds one column to `season_races`, empty in existing rows |

## What went wrong on the way

| Where | Cause | Outcome |
| --- | --- | --- |
| First full run | Android's backup reader still stopped at format 17, and tests held old numbers | **Real fault**, fixed. See `19H-VALIDATION.md` |
| Second full run | Two test files did not compile for iPhone | Fixed |
| Third full run | One iPhone test: the simulator ignored a drag that closes Apple's Files window | One repeat passed. The test now drags again |
| First publishing run ([51843265916](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51843265916)) | The signed update check could not prepare 0.34.1 data when an existing table gains a column | Stopped before publishing. The check was extended in PR #108 |
| Android 15, attempt 1 on PR #108 | `GpsRunDetailTest.representativeRunIsCaptured`: "multithreaded access to SnapshotStateObserver" | One repeat passed. A known test-thread error (`VERIFICATION.md`). The screen and test are unchanged in 0.35 |

## Published files

Each file was downloaded again and matched its checksum and GitHub's digest. The `latest` links hold the same files. The APK and both iPhone
packages carry 0.35.0 / 52.

| File | Bytes | Change from 0.34.1 |
| --- | --- | --- |
| Android APK, release key `e7af758a…fd929d`, not debuggable | 37,779,929 | +262,144 (+0.70%) |
| iPhone, unsigned | 64,243,715 | +866,868 (+1.37%) |
| iPhone with widgets, unsigned, experimental | 64,958,748 | +873,467 (+1.36%) |

APK SHA-256: `6e81a4c1a480bd0b938ef53e256e6f1098bcc20a644789d756c89ebd77dd7fd0`

## Runner time

| Work | Linux minutes | Mac minutes |
| --- | --- | --- |
| Three full runs for PR #107, two of them stopped by faults | 331 | 312 |
| Full run for PR #108, with the Android 15 repeat | 215 | 123 |
| Both publishing runs on `main` | 15 | 0 |

## Still open

- Checks on real phones: `TEST_BUILD.md`.
- Use a queued test dispatcher in `GpsRunDetailTest`, as was done for other screenshot tests, so that the thread error cannot return.
- Everything under "Still open" in `19H-VALIDATION.md`.
