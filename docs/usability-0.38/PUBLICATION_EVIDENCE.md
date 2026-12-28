# 0.38.0-test1 / 56: publication evidence

Published 28 December 2026, 18:32 UTC, as **Latest Development Build**. No stable tag was made.

- Release commit: PR #118, `00788c617a467af08f55211a22816154d221a54a`
- Build and tested commit of every published app file: `521ddf33faeca8525e7e0a45867cea130eb61538`
- Publishing run: [52357482937](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52357482937), attempt 1
- Only the refreshed pictures in `docs/screenshots` and one document differ between the two commits

`main` built no app and ran no Android or iPhone suite. Merge to published: 8 minutes.

## Where each result comes from

| Check | Run in | Result |
| --- | --- | --- |
| Android 9, 15 and 16 | **Reused:** [52326082174](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52326082174), attempt 1 | Passed. 1,057 tests in the main suite on each |
| Optimised release code, Android 15 | **Reused:** same run | Passed. 1,011 tests |
| iPhone shared code, 37 on-screen tests (7 of them for widgets), device build | **Reused:** [52326082098](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52326082098), attempt 5 | Passed. The on-screen tests ran once; see below |
| iPhone walks on the release files | [52322213802](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52322213802) | Both finished without a failed step. Their pictures could not be downloaded here |
| Promotion rehearsal before merging | [52357223772](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52357223772) | Both platforms accepted |
| Signed update from the published 0.37.0, 55 to 56 | Publishing run | Passed. All 277 rows, every preference and 6 diagnostic events kept |

The main suite has 11 fewer tests than in 0.37: the tests of the removed Java goal form went with it, and new form and large-text tests were added.

## What the signed update carried

The data has 261 rows; the published app adds 16 when it first opens it. New in this release's data: a change accepted from a weekly coaching note, and a
412.5 kg body weight saved before the app asked about unusual values. Both came through unchanged. A declined note is in settings, as before.
The rest is as in 0.37: runs, personal bests, gym, conditioning, bouldering, goals, races, programmes and settings.

It fills 75 of 80 tables. The other five:

| Table | Why it is empty |
| --- | --- |
| `preserved_best_efforts`, `gym_rest_timers`, `strength_programme_current` | Reasons in `scripts/upgrade-fixture.json`. A second, smaller set of data covers the last one |
| `plan_adjustments`, `training_plans` | No current code writes them. They are kept for old databases |

0.38 remembers which coaching notes it has shown. 0.37 has no such record, so this update could not carry one. The next release's data should.

## What went wrong on the way

No fault in the app was found by these runs. No test was removed or loosened to pass, apart from those of the deleted form.

| Where | Cause | Outcome |
| --- | --- | --- |
| Run 1, `9db747b6b` | A list of required tests still named the deleted goal form | List corrected |
| Run 2, `fe103a7c7` | Two new large-text tests measured the wrong thing | Tests corrected |
| Run 3, `a741eaa2b` | Nine older tests expected the previous wording, typed dates or the removed page; one did not wait for a save | Tests brought up to date |
| Run 4, `404eaa295`, iPhone | Tests looked for "5K"; the shared form says "5K (5 km)" | Tests corrected |
| Run 4, Android 9 | A very slow GitHub machine reached the 45-minute limit with nothing failed | Passed in the final run |
| Final run, iPhone | No free Mac, so GitHub cancelled the job before it started, more than once | Queued again until a Mac was free. No test result was repeated |
| Two runs on `34db4c92d`, marked failed | They belong to the automatic picture commit and contain no jobs. The same happens in every release | Nothing to fix |

The known stall in the iPhone recording test did not appear. Its cause is still unknown, so it is not fixed.

## Published files

Each file was downloaded again and matched its checksum. The `latest` files are the same files. All carry 0.38.0 / 56.

| File | Bytes | Change from 0.37 | SHA-256 |
| --- | --- | --- | --- |
| Android APK, release key `e7af758a…fd929d`, not debuggable | 37,833,177 | -16,384 (-0.04%) | `ccae4d67c98ab64446ccd3e6fdb9da49421907140e6b5a17f65e09e234b872b8` |
| iPhone, unsigned | 65,377,699 | +596,988 (+0.92%) | `90a02e05cc8ea02848728669b2ad84bbc7483a936210a29e0cdd7b0707f2f884` |
| iPhone with widgets, unsigned, experimental | 66,100,591 | +601,256 (+0.92%) | `efce4d47651d131991fe3736b2203170d0b099e6384f76f4d9cd4d40b2aa911b` |

Almost all of the iPhone growth is the app's code (586 kB); the corrected pictures add about 11 kB.

## Runner time

| Work | Linux minutes | Mac minutes |
| --- | --- | --- |
| Checks for PR #118, including those stopped or repeated | 640 | 493 |
| Screen walks on both platforms, of 0.37 and 0.38 | 306 | 171 |
| Publishing run on `main` | 9 | 0 |

The checks took more than twice the time of 0.37 (292 and 181), because outdated tests were found by the full run instead of before it. Next time a page is removed or
wording changes, search the Android and iPhone tests for the old words and class names before the first full run.

## Still open

- Real phones: `../post-0.35-comprehensive-product-audit/DEVICE_CHECKLIST.md`, and the list in [24G-ASSURANCE.md](24G-ASSURANCE.md).
- 7 audit findings for later releases (5 in 0.39, 2 for the owner to decide) and 2 that need a phone: `../post-0.35-comprehensive-product-audit/FINDINGS.md`.
- Known gaps between the platforms, and one caption that breaks inside a word at 200% text: [24G-ASSURANCE.md](24G-ASSURANCE.md).
- For the GitHub showcase: [SHOWCASE_COORDINATION.md](SHOWCASE_COORDINATION.md).
