# 0.36.0-test1 / 54: publication evidence

Published 27 December 2026, 23:07 UTC, as **Latest Development Build**. No stable tag was made.

- Release commit: PR #113, `9c591a84239e60c3f5d48321846bc2f999ee5db5`
- Build and tested commit of every published app file: `6262e8af7da2d0d92548edd988e25629158f1288`
- Publishing run: [52184802531](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52184802531), attempt 1
- Only the refreshed pictures in `docs/screenshots` differ between the two commits

`main` built no app and ran no Android or iPhone suite. Merge to published: 8 minutes.

## Where each result comes from

| Check | Run in | Result |
| --- | --- | --- |
| Android 9, 15 and 16 | **Reused:** [52174387578](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52174387578), attempt 1 | Passed. 1,063 tests in the main suite on each |
| Optimised release code, Android 15 | **Reused:** same run | Passed. 1,017 tests |
| iPhone shared code, 35 on-screen tests and the widget tests, device build | **Reused:** [52174387592](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52174387592), attempt 1 | Passed |
| Walks on both platforms | [52117461824](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52117461824), commit `ad9d06c53` | One iPhone fault, fixed after the walk and covered by the iPhone suite. See `22F-ASSURANCE.md` |
| Promotion rehearsal before merging | [52184671405](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52184671405) | Both platforms accepted |
| Signed update from the published 0.35.1, 53 to 54 | Publishing run | Passed. All 258 rows, every preference and 6 diagnostic events kept, the HYROX race included. The older six-week block became the current programme with the same 12 sessions |

The update data fills 74 of 79 tables. The other five:

| Table | Why it is empty |
| --- | --- |
| `preserved_best_efforts`, `gym_rest_timers`, `strength_programme_current` | Reasons in `scripts/upgrade-fixture.json`. A second, smaller set of data covers the last one |
| `plan_adjustments`, `training_plans` | No current code writes them. They are kept for old databases |

## What went wrong on the way

Four full runs were needed. No fault in the app itself was found in them.

| Run | Cause | Outcome |
| --- | --- | --- |
| 1, `62aa4b2a7` | A screenshot test looked for wording that 0.36 had changed | Test corrected |
| 1, Android 15 | The run details test let background work continue on a second thread, which the app never does | Test set-up corrected in run 3; its checks are unchanged |
| 1, iPhone | The known stall when returning to a recording. Cause still unknown | Passed in runs 2 and 4 |
| 2, `3794d5a42` | The picture check still asked for two screens that 0.36 removed | List corrected |
| 2, Android 9 | GitHub's emulator disappeared | Passed in runs 3 and 4 |
| 3, `e7715d585`, optimised build | A test tapped while the keyboard was opening. Likely cause, not reproduced | The test closes the keyboard first, as the others do |
| 3 | GitHub stalled while downloading the code, and lost contact with one Mac | Passed in run 4 |

Details: `../product-maturity-0.31/TEST_RELIABILITY_REGISTER.md`.

## Published files

The APK and both iPhone packages were downloaded again and matched their checksums. The `latest` APK is the same file. All carry 0.36.0 / 54.

| File | Bytes | Change from 0.35.1 | SHA-256 |
| --- | --- | --- | --- |
| Android APK, release key `e7af758a…fd929d`, not debuggable | 37,816,793 | 0 | `3128b371b7ba70eda1d8d69587e88b07e082b0a382d89eccc3bea1d155df00f6` |
| iPhone, unsigned | 64,689,234 | +108,037 (+0.17%) | `2137947d10348ef60067faf9afd67dd76699779316e1a8b12e34a1dbe89460fe` |
| iPhone with widgets, unsigned, experimental | 65,406,924 | +108,028 (+0.17%) | `6021e5ecc6cba6430095e54a65ce38cd6cb3eb9ec099e13d0170f24a6ed57681` |

The APK is the same size as 0.35.1, but its contents differ: the app code is 1,268 bytes smaller, too little to change the size of the aligned file.

## Runner time

| Work | Linux minutes | Mac minutes |
| --- | --- | --- |
| Checks for PR #113, including those stopped or repeated | 589 | 538 |
| Screen walks on both platforms | 136 | 170 |
| Publishing run on `main` | 9 | 0 |

## Still open

- Real phones: `../post-0.35-comprehensive-product-audit/DEVICE_CHECKLIST.md`.
- 29 audit findings for later releases and 2 that need a phone: `../post-0.35-comprehensive-product-audit/FINDINGS.md`.
- The exercise replacement page still says "after activation" where other pages say "start". Wording only, for 0.38.
- The iPhone recording stall in tests has no known cause.
- For the GitHub showcase: [SHOWCASE_COORDINATION.md](SHOWCASE_COORDINATION.md).
