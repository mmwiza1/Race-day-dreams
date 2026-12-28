# 0.37.0-test1 / 55: publication evidence

Published 28 December 2026, 08:09 UTC, as **Latest Development Build**. No stable tag was made.

- Release commit: PR #116, `4e59b47233b478d84fd4a0f5c784bad24499814f`
- Build and tested commit of every published app file: `00fbe6920423fd9f9691c08f57413ba7f424cabd`
- Publishing run: [52252735985](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52252735985), attempt 1
- Only the refreshed pictures in `docs/screenshots` differ between the two commits

`main` built no app and ran no Android or iPhone suite. Merge to published: 8 minutes.

## Where each result comes from

| Check | Run in | Result |
| --- | --- | --- |
| Android 9, 15 and 16 | **Reused:** [52239823781](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52239823781), attempt 1 | Passed. 1,068 tests in the main suite on each |
| Optimised release code, Android 15 | **Reused:** same run | Passed. 1,022 tests |
| iPhone shared code, 37 on-screen tests (7 of them for widgets), device build | **Reused:** [52239823780](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52239823780), attempt 1 | Passed |
| Shared code on the desktop, with the season limits enforced | This container, `8fea8733d` | 1,238, 783 and 218 tests passed |
| Walks on both platforms | [52223848369](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52223848369), commit `10b95828a` | 13 Android and 12 iPhone walks finished. See `23F-ASSURANCE.md` |
| Promotion rehearsal before merging | [52252535595](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52252535595) | Both platforms accepted |
| Signed update from the published 0.36.0, 54 to 55 | Publishing run | Passed. All 275 rows, every preference and 6 diagnostic events kept |

The update data has 258 rows; the published app adds 17 when it first opens it. It holds runs, gym, conditioning and structured workouts, bouldering, strength
goals, several races with a HYROX race, a converted older programme and a current one, and an accepted change with one that was undone. A declined note is in
settings. It fills 74 of 79 tables. The other five:

| Table | Why it is empty |
| --- | --- |
| `preserved_best_efforts`, `gym_rest_timers`, `strength_programme_current` | Reasons in `scripts/upgrade-fixture.json`. A second, smaller set of data covers the last one |
| `plan_adjustments`, `training_plans` | No current code writes them. They are kept for old databases |

A change accepted from a weekly note is new in 0.37, so 0.36 cannot hold one and this update could not carry one. Restart, rebuild and backup of such a change are covered
by `Hybrid030Test`. The update data for the next release should include one.

## What went wrong on the way

| Where | Cause | Outcome |
| --- | --- | --- |
| Update rehearsal before merging | The tool that prepares the old app's data did not know a column that may now be empty. Publication would have stopped there | Tool extended for that one change, with tests. Rehearse this before the full checks when a table changes |
| Full run 1, `d96797fbb` | Replaced by the tool fix. Nothing had failed | Stopped after 18 minutes |
| Full run 2, `2fd361a70`, iPhone | A test that counts the app's pages did not include the new activity history page | Count corrected; its other checks are unchanged |
| Full run 3, `00fbe6920` | | Everything passed at the first attempt |
| Walks | Three earlier iPhone attempts ended without a result: no free Mac, a failed upload and lost contact with a Mac. All on GitHub's side | Passed in the fourth |

The known stall in the iPhone recording test did not appear. Its cause is still unknown, so it is not fixed.

## Published files

Each file was downloaded again and matched its checksum. The `latest` files are the same files. All carry 0.37.0 / 55.

| File | Bytes | Change from 0.36 | SHA-256 |
| --- | --- | --- | --- |
| Android APK, release key `e7af758a…fd929d`, not debuggable | 37,849,561 | +32,768 (+0.09%) | `25f85ee1bd2906f2e78c429a2a91d768311196d45bc244390644b7c77dc0eb0a` |
| iPhone, unsigned | 64,780,711 | +91,477 (+0.14%) | `1f7660c9727c39704f9c537ab686f9b05b5124adeef47fed262f15df1a497dc3` |
| iPhone with widgets, unsigned, experimental | 65,499,335 | +92,411 (+0.14%) | `bb665c32e3072f3df446ef90b413967252d31935dd9d2e626d8e0065da4e0bca` |

## Runner time

| Work | Linux minutes | Mac minutes |
| --- | --- | --- |
| Checks for PR #116, including those stopped or repeated | 292 | 181 |
| Screen walks on both platforms, four runs | 125 | 157 |
| Publishing run on `main` | 9 | 0 |

The checks took about half the Linux time and a third of the Mac time of 0.36 (589 and 538).

## Still open

- Real phones: `../post-0.35-comprehensive-product-audit/DEVICE_CHECKLIST.md`.
- 22 audit findings for later releases (15 in 0.38, 5 in 0.39, 2 for the owner to decide) and 2 that need a phone: `../post-0.35-comprehensive-product-audit/FINDINGS.md`.
- Weaker results and trade-offs: `23F-ASSURANCE.md`.
- For the GitHub showcase: [SHOWCASE_COORDINATION.md](SHOWCASE_COORDINATION.md).
