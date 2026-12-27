# 0.35.1-test1 / 53: publication evidence

Published 27 December 2026, 02:34 UTC, as **Latest Development Build**. No stable tag was made.

- Release commit: PR #111, `f078096b89a6efbde15d1943d2517793048adbbc`
- Build and tested commit of every published app file: `684f2404d147d557c321c694d183115f50aa2653`
- Publishing run: [52044230122](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52044230122), attempt 1
- Only documents, screenshots and walk scripts differ between the two commits

`main` built no app and ran no Android or iPhone suite. Merge to published: 8 minutes.

## Where each result comes from

| Check | Run in | Result |
| --- | --- | --- |
| Android 9, 15 and 16 | **Reused:** [52032044080](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52032044080), attempt 1 | Passed. 1,065 tests in the main suite on each |
| Optimised release code, Android 15 | **Reused:** same run | Passed. 1,019 tests |
| iPhone shared code, 35 on-screen and widget tests, device build | **Reused:** [52032044087](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52032044087), attempt 1 | Passed |
| Closing walks on those builds | [52039661207](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52039661207), [52039659316](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52039659316), [52042687643](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52042687643), [52042689802](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52042689802) | No app fault. Android's treadmill form was filled but not saved, a script mistake; `TreadmillEntryTest` saves it |
| Promotion rehearsal before merging | [52042713291](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52042713291) | Both platforms accepted |
| Signed update from the published 0.35.0, 52 to 53 | Publishing run | Passed. All 257 rows, every preference and both diagnostic events kept. The database stays at version 25 |
| The same update with a HYROX race | Development session, after publication, Android 9 emulator, the two published APKs | Passed. All 258 rows, including the race's HYROX details, every preference and every earlier diagnostic event kept |

The publishing run's update data holds a structured workout with stations, a saved structure, strength goals and season races, but none of
those races has HYROX details, so the check was repeated with one added. `scripts/upgrade-fixture.json` should gain one before 0.36.

## What went wrong on the way

| Where | Cause | Outcome |
| --- | --- | --- |
| Walks | Four display and navigation faults | **Real faults**, fixed. See "21D" in `REMEDIATION.md` |
| Run on `17102fdee`, all Android versions that finished | `HybridCoaching030Test` planned a climb for tomorrow and looked in this week, so it failed on a Sunday | Test corrected. No app change |
| Same run, iPhone shared tests | GitHub had no Mac free within 15 minutes | Ran in the next full run |
| Final run, saving screenshots | A push reached the branch just before the job's own push | One repeat passed. The checked screenshots were committed by hand |

## Published files

The APK and both iPhone packages were downloaded again and matched their checksums. The `latest` APK is the same file. All carry 0.35.1 / 53.

| File | Bytes | Change from 0.35.0 | SHA-256 |
| --- | --- | --- | --- |
| Android APK, release key `e7af758a…fd929d`, not debuggable | 37,816,793 | +36,864 (+0.10%) | `7dc8dd5c21725367f27d8987136b00308a5491f84aeca96fe38ab2144117549a` |
| iPhone, unsigned | 64,581,197 | +337,482 (+0.53%) | `a64de77cbdc7d6116c15f47880125c7ef93241c220efa0bbbbd1b63fd4d3c7ac` |
| iPhone with widgets, unsigned, experimental | 65,298,896 | +340,148 (+0.52%) | `ddbe7bfebd0dc69a1cc3e4a04555f4daa1f03f699e62d8761cc024e893df75be` |

## Runner time

| Work | Linux minutes | Mac minutes |
| --- | --- | --- |
| Full runs for PR #111, including those stopped or repeated | 651 | 618 |
| Screen walks on both platforms | 654 | 482 |
| Publishing run on `main` | 8 | 0 |

## Still open

- Real phones: `../post-0.35-comprehensive-product-audit/DEVICE_CHECKLIST.md`.
- 37 audit findings for later releases and 2 that need a phone: `../post-0.35-comprehensive-product-audit/FINDINGS.md`.
