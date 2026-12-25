# 0.34.1-test1 / 51: publication evidence

Published 25 December 2026, 12:19 UTC, as **Latest Development Build**. No stable tag was made.

- Merge (release commit): PR #105, `230cc2bac7e8521a275f7ae4e1ca58d0cf517895`
- Build commit of every published app file: `c17c8aa6fac8e4838b71de45461153601ba0e8b1`
- Publishing run: [51783016482](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51783016482), attempt 1
- The two commits differ in 535 files, all in `docs/screenshots`

`main` built no app and ran no Android or iPhone suite. The publishing run took 8 minutes.

## Where each result comes from

| Check | Run in | Result |
| --- | --- | --- |
| Android 9, 15 and 16 | **Reused:** [51773832135](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51773832135), attempt 1 | Passed. 1,044 tests in the main suite on each |
| Optimised release code, Android 15 | **Reused:** same run | Passed, 998 tests |
| iPhone shared code, on-screen tests, device build | **Reused:** [51773832026](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51773832026), attempt 1 | Passed |
| Promotion rehearsal before merging | [51782737659](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51782737659) | Both platforms accepted |
| Exercise guides, formatting, release scripts | Publishing run | Passed |
| Signed update from the published 0.34, 50 to 51 | Publishing run | Passed. All 193 rows, every preference and both diagnostic events kept; database stays at 24 |

No job failed or was repeated. A first, reduced run on the same commit was cancelled when the pull request was marked ready.
Next time, mark the pull request ready before the final push, so that only the full run starts.

## Published files

Each file was downloaded again and matched its checksum and GitHub's digest. The `latest` links hold the same files.

| File | Bytes | Change from 0.34.0 |
| --- | --- | --- |
| Android APK, release key `e7af758a…fd929d`, not debuggable | 37,517,785 | +16,384 |
| iPhone, unsigned | 63,376,847 | +61,733 |
| iPhone with widgets, unsigned, experimental | 64,085,281 | +62,457 |

APK SHA-256: `fcdc88f745040fdb8fec9aa22ebe23a2361c2aa7f99dbb4983e16d97d482053b`

## Still open

- The signed update test does not store a structured workout or a saved structure first. `scripts/upgrade-fixture.json` still lists
  `workout_structures` as new. 0.34.1 does not change how either is stored, and storage and backup tests cover both.
  **Add them to the seeded data before the next release that changes storage.**
- One unexplained Compose crash on an API 28 emulator; it did not recur here. See `ASSURANCE_0_34_1.md`.
- Checks on real phones, listed in `ASSURANCE_0_34_1.md` and `docs/RELEASE_0_34_1.md`.
