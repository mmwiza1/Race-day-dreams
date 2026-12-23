# 0.30.0-test1 / 45 — publication evidence

Published 23 December 2026 (01:34 UTC) as the Latest Development Build (`development` pre-release). Not a
stable release.

## Merge

- PR [#86](https://github.com/mmwiza1/Race-day-dreams/pull/86) squash-merged as
  `25adabc31d08da7a970db63364e89bda241b70eb`: "0.30.0-test1 — Hybrid coaching and bouldering (#86)".
- PR [#88](https://github.com/mmwiza1/Race-day-dreams/pull/88) squash-merged as
  `07faa84690be882d176245a09efa91dcdd110329`: the release notes' missing section and a test. No application
  code. **This is the published commit.**
- Both titles and bodies were supplied explicitly and contain no CI-skip marker.

## Release CI

Final PR runs: [51131273855](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51131273855) and
[51131273877](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51131273877). Publication run:
[51191177861](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51191177861).

| Check | PR head `c7a97b1f8` | `main` `07faa8469` (published) |
|---|---|---|
| Android API 28 / 35 / 36 (about 1,004 tests each; 1 skipped by design) | passed, 0 failures | passed |
| Optimised release build and focused classes (959 tests) | passed, 0 failures | passed |
| Formatting and guidance completeness | passed | passed |
| Apple device compilation and linking | passed | passed |
| Apple shared tests and 28 simulator UI tests | passed | passed on attempt 2 |
| Canonical screenshots | passed (bot commit `b09aa7fbc`, images only) | not applicable |
| Signed in-place upgrade 44 → 45 | not run (needs the release key) | passed |

The findings of the earlier PR runs are in `IMPLEMENTATION_REPORT.md`.

### Failures and retries on `main`

First run, [51148399142](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51148399142) on `25adabc31`:

- **Apple tests, attempts 1 and 2:** cancelled before starting; GitHub had no free macOS runner. Attempt 3 passed.
- **API 35 optimised build, attempt 1:** the test process crashed after 344 of 959 tests in
  `SqliteUserPreferencesRepositoryTest.testClearRemovesProfileAndDraft` ("Can't upgrade read-only database
  from version 0 to 21"). A background read left by the preceding test was still open while the next
  test's `setUp` deleted the database file directly. The app clears its data under the shared database's
  lock, so it cannot meet this. Attempt 2 passed on the same commit. See the debt below.
- **Publish:** the signed upgrade passed, then publishing stopped before any upload because the release
  notes had no "Fixes" section. PR #88 adds it, and `test-release-notes.py` now renders the current
  release's own notes, so this fails in the first minutes of CI.

Published run, 51191177861 on `07faa8469`:

- **Apple tests, attempt 1:** cancelled before starting, no free macOS runner. Attempt 2 passed.
- **Publish, first try:** downloading Gradle from `services.gradle.org` timed out, before signing, the
  upgrade check or any release change. The rerun passed in full.

No test was removed, skipped or given a longer timeout. Nothing was uploaded by any failed attempt.

## Signed in-place upgrade (published 0.29.0-test1 / 44 → candidate 45)

```
SIGNED_UPGRADE both APKs are org.racedaydreams, signed by e7af758a8ff6732ee5fd2e19ab34a85bad1d283ec8b277d83813d7c66afd929d; versionCode 44 -> 45
UPGRADE_SCHEMA racedaydreams.db: seed 21 -> published 20
SIGNED_UPGRADE baseline 44 launched, showed its window and did not crash
UPGRADE_SNAPSHOT 1 databases, 70 tables, 68 rows, 2 preference files, 2 diagnostic events; integrity ok and 0 foreign-key violations
SIGNED_UPGRADE updated in place: uid 10148 and first install 2026-12-23 01:33:42 kept
UPGRADE_COMPARE identical: all 68 existing rows, every preference and 2 diagnostic events kept
SIGNED_UPGRADE candidate 45 launched, showed its window and did not crash
UPGRADE_SNAPSHOT 1 databases, 75 tables, 69 rows, 2 preference files, 2 diagnostic events; integrity ok and 0 foreign-key violations
UPGRADE_COMPARE preserved: all 68 existing rows, every preference and 2 diagnostic events kept; added: climbing_projects 0, planned_climbs 0, season_races 1, wellbeing_adjustments 0, wellbeing_check_ins 0
SIGNED_UPGRADE PASSED 44 -> 45
```

(Lines shortened.) The schema moved from 20 to 21: five new tables, and the saved race copied into the season.

**Not demonstrated by this upgrade** (no seeded rows): raw GPS recordings, Health Connect observations,
personal best and assessment records, structured strength programmes and drafts, rest timers, milestones,
body measurements, widget preferences and an unfinished climbing draft. The migration does not alter their
tables and their storage suites pass.

**Backups:** 0.29 writes format 14, the same as 0.28. `PublishedBackupCompatibilityTest` restores a format 14
app backup and complete backup written by the 0.28 source; no file written by 0.29 itself was kept as a
fixture. Format 15 round-trips, and an altered or newer file is refused and replaces nothing. Passed on
API 28, 35 and 36.

## Published artifacts (verified by download)

| Artifact | Bytes | SHA-256 |
|---|---|---|
| `Race-Day-Dreams-0.30.0-test1.apk` | 29,974,647 | `5fcaf77f67f7ea7b94e8f124da4b9cbe11b6156d41f6a72a42b5aa7b9cbc4bb0` |
| `Race-Day-Dreams-0.30.0-test1-unsigned.ipa` | 53,380,371 | `473bb45ffd950dccd99881aa1956d31c5f583c7157defccca0f257fe362cde35` |
| `Race-Day-Dreams-0.30.0-test1-iphoneos-unsigned.zip` | 53,373,387 | `d1e6adcff298e9ace9eb6a74967d17a599f9d61ba00efcf4d6cfcff4ffad8fa6` |
| `Race-Day-Dreams-0.30.0-test1-ios-simulator.zip` | 84,647,122 | `53206f8af681e9f453eb24785fa38e05993d0129e031bca20c12ac6a761b9bc4` |

- **Checksums:** every file matches its `.sha256` file and `build-info.txt`.
- **APK:** `org.racedaydreams`, versionCode 45, versionName 0.30.0-test1, not debuggable, signed with the
  pinned certificate `e7af758a…929d`.
- **Apple files:** archives intact; `org.racedaydreams.ios`, 0.30.0, build 45. Unsigned.
- **`Race-Day-Dreams-latest-update.json`:** names the 0.30 APK with the same size and SHA-256,
  versionCode 45, commit `07faa8469`, minSdk 28 and the pinned certificate.
- **Rolling aliases:** the `latest-*` APK, IPA, both zips and build info are byte-identical to the 0.30 files.
  The `development` tag points at `07faa8469`.

## Size against 0.29.0-test1

| Artifact | 0.29 | 0.30 | Change |
|---|---|---|---|
| APK | 29,778,039 | 29,974,647 | +196,608 (+0.66%) |
| Unsigned IPA | 52,667,507 | 53,380,371 | +712,864 (+1.35%) |
| iPhoneOS zip | 52,660,523 | 53,373,387 | +712,864 (+1.35%) |
| iOS simulator zip | 83,175,664 | 84,647,122 | +1,471,458 (+1.77%) |

## Technical debt recorded

- **Test isolation:** 23 Android test files delete the database file directly instead of through the shared
  database's lock, so a late background read can crash the next test (above).
- **Apple CI reliability:** on `main`, three of five attempts were cancelled before starting for lack of
  a macOS runner. None was a test failure.

## Still outstanding (not resolved by publication)

- Physical-device acceptance, including TalkBack, VoiceOver and enlarged text: `ACCEPTANCE_CHECKLISTS.md`.
- USER-BUG-001, Android 17, physical GPS permission, Android widget acceptance, iOS widget distribution,
  physical accessibility and performance, iOS recording recovery and Apple CI reliability debt.
- PA26-003 and PA26-004 stay **Mitigated**. The exercise and conditioning backlog is unchanged.
