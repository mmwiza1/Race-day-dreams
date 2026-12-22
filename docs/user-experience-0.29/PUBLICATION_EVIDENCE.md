# 0.29.0-test1 / 44 — publication evidence

Published 22 December 2026 as the Latest Development Build (`development` pre-release). Not a stable release.

## Merge

- PR [#84](https://github.com/mmwiza1/Race-day-dreams/pull/84) squash-merged as `54ca736b94b7d1fff555eacf25bbe01895750897`.
- Title: "0.29.0-test1 — User experience and accessibility (#84)". The title and body were supplied
  explicitly and contain no CI-skip marker.
- `main` push run [50999568459](https://github.com/mmwiza1/Race-day-dreams/actions/runs/50999568459) started on the merge.

## Release CI

Final PR runs: 50987241203 and 50987241289.

| Check | PR head `491d3c2df` | `main` `54ca736b9` |
|---|---|---|
| Android API 28 / 35 / 36 (996 tests each; 1 skipped by design) | passed, 0 failures | passed |
| The four locally inconclusive tests and the related unexecuted one | passed on all three | passed (within the suites) |
| Optimised release build and focused classes | passed | passed |
| Formatting and guidance completeness | passed | passed |
| Apple device compilation, WidgetKit extension check | passed | passed |
| Apple shared tests and 28 simulator UI tests | passed | passed on attempt 3 |
| Canonical screenshots (530) | passed (bot commit `323ae9447`, images only) | not applicable |
| Signed in-place upgrade 43 → 44 | rehearsed with throwaway keys | passed with the release key |

The findings of the two earlier PR runs are in `IMPLEMENTATION_REPORT.md`.

### Retries on `main` (infrastructure only)

- **Apple tests, attempts 1 and 2:** cancelled because GitHub had no free macOS machine. Attempt 3 passed.
- **Publish, first try:** Maven Central refused build-tool downloads with HTTP 429, before signing, the
  upgrade check or any release change. The rerun passed in full.

## Signed in-place upgrade (published 0.28.0-test1 / 43 → candidate 44)

```
SIGNED_UPGRADE both APKs are org.racedaydreams, signed by e7af758a8ff6732ee5fd2e19ab34a85bad1d283ec8b277d83813d7c66afd929d; versionCode 43 -> 44
SIGNED_UPGRADE baseline 43 launched, showed its window and did not crash
UPGRADE_SNAPSHOT 1 databases, 70 tables, 65 rows, 2 preference files, 6 diagnostic events; integrity ok and 0 foreign-key violations
SIGNED_UPGRADE updated in place: uid 10148 and first install 2026-12-22 10:08:45 kept
UPGRADE_COMPARE identical: all 65 existing rows, every preference and 6 diagnostic events kept
SIGNED_UPGRADE candidate 44 launched, showed its window and did not crash
UPGRADE_COMPARE preserved: all 65 existing rows, every preference and 6 diagnostic events kept
SIGNED_UPGRADE PASSED 43 -> 44
```

No schema change; no migration ran. The seeded data fills 29 of the 69 app tables: profile, goal,
preferences, setup draft, activities and annotations, plans, coach evidence, Gym sessions with their sets and
events, a custom exercise, climbing sessions, shoes and settings.

**Not demonstrated by this upgrade** (no seeded rows): raw GPS recordings, Health Connect observations,
personal best and assessment records, structured strength programmes and drafts, rest timers, milestones,
body measurements and an unfinished climbing draft. Their table definitions are unchanged and their
storage suites pass.

**Backups:** `PublishedBackupCompatibilityTest` restores an app backup and a complete backup from 0.28 and
round-trips both; an altered one is refused and replaces nothing. `BackupRestoreFeedbackTest` covers the
result dialog. Both passed on API 28, 35 and 36.

## Published artifacts (verified by download)

| Artifact | Bytes | SHA-256 |
|---|---|---|
| `Race-Day-Dreams-0.29.0-test1.apk` | 29,778,039 | `28469741522f5f9177f4aa1ce4cd2df25b903a80af76eb51b6dd689552e8d466` |
| `Race-Day-Dreams-0.29.0-test1-unsigned.ipa` | 52,667,507 | `99b3d5f3df2f2d9a46ae181b35fb86561c2d7f54702d2c430ae8a80f9c1ae6eb` |
| `Race-Day-Dreams-0.29.0-test1-iphoneos-unsigned.zip` | 52,660,523 | `e90cce9388f2ebd1914b5af4d37c511c159925541789a18e43ec40a47e1440b0` |
| `Race-Day-Dreams-0.29.0-test1-ios-simulator.zip` | 83,175,664 | `946217c0f09120bf78a913ec88cf5cd6556ba40ecbaa6c0e9ae2222eac0eaf81` |

- **Checksums:** every file matches its `.sha256` file and `build-info.txt`.
- **APK:** `org.racedaydreams`, versionCode 44, versionName 0.29.0-test1, signed with the pinned
  certificate `e7af758a…929d`.
- **Apple files:** archives intact; `org.racedaydreams.ios`, 0.29.0, build 44, iOS 16 or later. Unsigned.
- **`Race-Day-Dreams-latest-update.json`:** names the 0.29 APK with the same size and SHA-256,
  versionCode 44, commit `54ca736b9`, minSdk 28 and the pinned certificate.
- **Rolling aliases:** the `latest-*` APK, IPA, both zips and build info are byte-identical to the 0.29 files.

## Size against 0.28.0-test1

| Artifact | 0.28 | 0.29 | Change |
|---|---|---|---|
| APK | 29,728,887 | 29,778,039 | +49,152 (+0.17%) |
| Unsigned IPA | 52,517,383 | 52,667,507 | +150,124 (+0.29%) |
| iPhoneOS zip | 52,510,399 | 52,660,523 | +150,124 (+0.29%) |
| iOS simulator zip | 82,852,300 | 83,175,664 | +323,364 (+0.39%) |

## Still outstanding (not resolved by publication)

- Physical-device acceptance, including TalkBack, VoiceOver and enlarged text: `ACCEPTANCE_CHECKLISTS.md`.
- USER-BUG-001, Android 17, physical GPS permission, Android widget acceptance, iOS widget distribution,
  physical accessibility and performance, iOS recording recovery and Apple CI reliability debt.
- PA26-003 and PA26-004 stay **Mitigated**. The exercise and conditioning backlog is unchanged.
