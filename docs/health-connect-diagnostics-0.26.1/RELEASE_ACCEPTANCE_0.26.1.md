# Release acceptance plan: 0.26.1-test1 / 40

Status: **published and verified on 16 December 2026.** 0.26.1-test1 / 40 is the Latest
Development Build (merge `b5c3d2de`, run 49683200431). Every item below passed; the evidence is
in [FINAL_VALIDATION_0.26.1.md](FINAL_VALIDATION_0.26.1.md). Owner acceptance (items 13–14) is
outstanding, and USER-BUG-001 stays open until the Galaxy S24 checks pass.

The plan follows the consolidated approach approved for 0.25 and 0.26: one comprehensive cycle on
the final candidate, then targeted retries, merge and publication without a further approval gate.

## Pre-CI (local)

| # | Check | State on branch |
|---|---|---|
| 1 | Version bump to `0.26.1-test1` / 40 in Android and Apple declarations, plus release notes | Done (`c06eefd3`) |
| 2 | Local shared and JVM suites, Android compile, androidTest compile, iOS metadata, lint | Done; see REGRESSION_TEST_RESULTS.md |
| 3 | Focused instrumentation on an emulator (API 28): Health Connect gateway, coordinator and diagnostic export | Done: 36/36, including the 0.26.0 reproduction (fails on old code, passes now) |
| 4 | Schema and backup formats unchanged (schema 20, backup envelope unchanged) | Confirmed by diff |

## Comprehensive validation (CI, once)

5. Android API 28, 35 and 36 instrumentation, the optimised release configuration, and the shared
   and retained suites.
6. Apple shared tests, framework link and iOS UI suite.
7. Targeted retries for infrastructure failures only, each with its cause recorded.

## Pre-publication integrity

8. Authentic signed in-place upgrade from the **published** 0.26.0 APK (39) to the 40 candidate.
   Check that:
   - uid and first-install time are preserved;
   - all rows are preserved, `PRAGMA integrity_check` returns ok, and there are no foreign-key
     violations;
   - the existing Health Connect import token survives and is decoded (checkpoint version 2; the
     new `metricRetry` field is absent and defaults to empty). The CI upgrade seed has no Health
     Connect token, so this is covered by `HealthConnectGatewayTest` (a published older checkpoint
     is decoded and re-scoped without losing rows) and by the `emptySet()` default in
     `HealthConnectRunCheckpoint`. The real token is checked on the owner's device.
9. Backup compatibility: a 0.26.0 backup restores on 40. Diagnostic files are not part of the
   backup.
10. Signing certificate `e7af758a…d929d` is unchanged, and the release is non-debuggable.

## Publish and verify

11. Merge the validated source exactly. Publish as the Latest Development Build.
12. Download the published APK and confirm:
    - the version, version code, package and certificate;
    - the SHA-256 and the published checksum;
    - the versioned file and the latest alias are byte-identical;
    - Apple artifact checksums;
    - the size difference against 29,576,214 bytes.

## Owner acceptance (after publication)

13. [PHYSICAL_DEVICE_ACCEPTANCE.md](PHYSICAL_DEVICE_ACCEPTANCE.md) on the Galaxy S24. USER-BUG-001
    closes only when it passes.
14. The outstanding 0.25 and 0.26 owner checks carry forward unchanged; see
    RELEASE_ACCEPTANCE_0.26.md.

## Release notes (draft)

- Health Connect: imports no longer stop permanently because of one unusual record from another
  app. Missed runs are recovered automatically and without duplicates.
- Health Connect: a failing optional measurement, such as heart rate, no longer blocks a run. It
  is retried on the next check.
- Settings shows the last successful check separately from the last attempt, and explains the
  failure: rate limiting, Health Connect not responding, or saving.
- Diagnostics: the export now includes recent checks, imports, preparation decisions, generation,
  backup, recording and update outcomes and errors. Nothing is uploaded. Health records, routes
  and workout details are excluded. The history can be cleared from Settings.
