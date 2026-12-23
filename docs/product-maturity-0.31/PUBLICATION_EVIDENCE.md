# 0.31.0-test1 / 46: publication evidence

Published 23 December 2026, 18:05 UTC, as the
[Latest Development Build](https://github.com/mmwiza1/Race-day-dreams/releases/tag/development) (pre-release). Not a stable release.

## Merge

| PR | Commit on `main` | Contents |
| --- | --- | --- |
| [#90](https://github.com/mmwiza1/Race-day-dreams/pull/90) | `4e55bf27d62b44cee7691182c89210f2399c5b43` | All of 0.31 |
| [#93](https://github.com/mmwiza1/Race-day-dreams/pull/93) | `1608f3f6ba00ee434f920886d4c7cd6cf7fc29ea`, **the published commit** | Reuse of a passed iPhone suite. No app code |

Both titles and bodies were written explicitly, with no CI-skip marker. Checkpoints: 14A `8b76a4f07`, 14B `6cb1233de`,
14C.1 `cb00e9c92` (designs `6a426887e`), 14D `2ce8c036d`, tested candidate `c2dc39ead`.

## Checks

| Check | Candidate `c2dc39ead` | Published `1608f3f6b`, [run 51389030750](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51389030750) |
| --- | --- | --- |
| Android 9, 15 and 16: 1,039 tests on each, 1 skipped by design | Passed | Passed |
| Optimised release build, 969 tests on Android 15 | Passed | Passed |
| Version, release notes, formatting, exercise guides | Passed | Passed |
| iPhone builds, standard and widget files | Passed | Passed |
| iPhone simulator: 36 on-screen tests, shared suites, startup | Passed | **Not repeated.** Reused from `c2dc39ead`: IOS_TEST_EVIDENCE.md |
| Signed update 45 → 46 | Needs the release key | Passed |

**Earlier `main` run, 51365104480 on `4e55bf27d`:** everything passed except the iPhone simulator job. GitHub had no free
Mac: two attempts were cancelled before a step ran, and the third was cancelled by the owner's decision. Nothing was
published from it.

## Signed in-place upgrade, published 0.30.0-test1 / 45 → 46

```
SIGNED_UPGRADE both APKs are org.racedaydreams, signed by e7af758a…929d; versionCode 45 -> 46
SIGNED_UPGRADE empty baseline 45 launched, showed its window and did not crash
UPGRADE_SCHEMA racedaydreams.db: seed 21, published 21; unchanged
SIGNED_UPGRADE baseline 45 launched, showed its window and did not crash
UPGRADE_SNAPSHOT 1 databases, 75 tables, 156 rows, 2 preference files, 2 diagnostic events; integrity ok and 0 foreign-key violations
SIGNED_UPGRADE updated in place: uid 10148 and first install 2026-12-23 18:04:43 kept
UPGRADE_COMPARE identical: all 156 existing rows, every preference and 2 diagnostic events kept
SIGNED_UPGRADE candidate 46 launched, showed its window and did not crash
UPGRADE_COMPARE preserved: all 156 existing rows, every preference and 2 diagnostic events kept
SIGNED_UPGRADE PASSED 45 -> 46
```

The 0.30 check had 68 rows. **21 tables had no test data**, each with its reason in `scripts/upgrade-fixture.json`. Some
cannot sensibly be seeded. The rest were planned for 14E and were **not done**: programme drafts, a current structured
programme, matched workouts, milestones, health readings, run feedback and a few others. The database version did not
change in 0.31, so the update does not alter these tables; their storage tests pass.

**Backups:** format 15, unchanged. Files from earlier formats restore, and damaged or newer files are refused
(`PublishedBackupCompatibilityTest`, `BackupManagerTest`, on all three Android versions).

## Files, checked after download

| File | Bytes | Change from 0.30 | SHA-256 |
| --- | --- | --- | --- |
| `…-0.31.0-test1.apk` | 30,455,111 | +480,464 (+1.60%) | `0d36b4eeb1716f9c85986bbd307f09606908e82a1d35541b4967b9769d244833` |
| `…-unsigned.ipa` | 54,755,871 | +1,375,500 (+2.58%) | `55f23720630eaf8ae2e32ff4bbe1fd45a66288a76fbb77a6dc78a971b74647b1` |
| `…-widgets-experimental-unsigned.ipa` | 55,431,799 | New; 675,928 more than standard | `6bd2760208bcae8dab941d004ca5f432d746ce54ee735f9996ebe45f418d84a5` |
| `…-iphoneos-unsigned.zip` | 54,748,887 | +1,375,500 (+2.58%) | `6b5e88ac6b5cb7c38da293308473554f2bafde4571cc2df23475725302c4d19a` |
| `…-ios-simulator.zip` | 87,488,584 | +2,841,462 (+3.36%) | `a973912c83b40f598d920d2f107e8dec48e03af410eb8c1d812f7514279adcc0` |

- **Checksums:** all ten binary downloads match their `.sha256` files. Each `latest-*` file is identical to its 0.31 file.
- **Android:** `org.racedaydreams`, 0.31.0-test1, code 46, Android 9 or later, not debuggable, pinned certificate `e7af758a…929d`.
- **iPhone:** archives intact; `org.racedaydreams.ios`, 0.31.0, build 46. The standard file has no extension and no
  signature. The widget file has exactly one, `org.racedaydreams.ios.TrainingWidget`, with an ad-hoc signature.
- **Update file and build information:** both name commit `1608f3f6b` and the hashes above. The `development` tag points there.
- **No previews, research or test data** in any file. The growth is new code: widgets, the plate calculator, training
  words, gym grades and the iPhone features. No library was added.

**One wrong sentence on the release page.** Under "Build information" it says the iPhone tests passed "in the same run".
They passed on `c2dc39ead`, before the merge. The script that writes the page is fixed for later releases. The live page
is not: development sessions may not edit releases, so the owner has to. Replace the last bullet with:

> iOS: the unsigned iPhone builds were made and checked in this run. The simulator tests passed on commit c2dc39ead,
> before the merge; no iOS source or test changed afterwards. iOS builds are unsigned and untested on physical iPhones.

## Still open

Everything in PHYSICAL_DEVICE_ACCEPTANCE.md, including USER-BUG-001 and Android 17. Publication proves none of it.
