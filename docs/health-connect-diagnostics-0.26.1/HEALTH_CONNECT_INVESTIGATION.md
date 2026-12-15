# 0.26.1 Health Connect investigation (USER-BUG-001)

Status: investigation complete. The fix is implemented on branch
`fix/0.26.1-health-connect-diagnostics`. **It is not yet verified on the owner's Galaxy S24.**

Throughout, results are labelled **Confirmed** (code, SDK or test evidence), **Hypothesis** or
**Unverified**.

## 1. Owner evidence (as reported)

| Item | Value |
|---|---|
| Device | SM-S921B (Galaxy S24), Android 17 / API 37 |
| Installed | 0.26.0-test1 / 39 (upgraded from 0.25.0-test1 / 38 on 15 Dec, about 18:50 UTC) |
| Symptom | Settings shows "Could not check Health Connect. Try again." No Samsung Health or Fitbit runs are imported. |
| Last displayed check | 5 Dec 2026 14:25 |
| Health Connect | AVAILABLE |
| Permissions | READ_EXERCISE, READ_DISTANCE, READ_HEALTH_DATA_HISTORY and READ_HEART_RATE all granted |
| Power | Battery saver on; not exempt from battery optimisation; not background-restricted |
| Diagnostic format | Version 3. It contained no exception and no import history, so the failure could not be read from it. |

## 2. Regression window

`git log --since=2026-11-20` over `app/src/main/java/org/racedaydreams/health`, `sharedHealth` and
`HealthCoordinator.kt` shows exactly one pipeline change after 0.17:

| Commit | Date | Change |
|---|---|---|
| `ce2efe68` | 27 Nov | 0.17.0: reliability and usability. Uses the earlier snapshot-only importer. |
| **`28a75779`** | **4 Dec** | **0.21.0-test1: "Faster Health Connect sync and local snapshots".** This replaced the windowed snapshot read with the Health Connect change feed (`getChangesToken` / `getChanges`), a JSON checkpoint (version 2) stored as the import token, `RunChanges` for incremental processing, and `HealthImportPolicy.commitIncremental`. |

Releases 0.22–0.26 did not change the import pipeline. Their recording, persistence and
performance work touched callers only. This is consistent with the owner's report that updating
from 0.25 to 0.26 did not help.

**Confirmed (timeline):**
1. 0.21 was published on 4 Dec.
2. The first check after installing 0.21 had no reusable checkpoint, so it ran a full snapshot read. Snapshot reads do not go through `RunChanges.metric()`. That check succeeded, which explains the last displayed check of 5 Dec 14:25.
3. Every later check was incremental.

## 3. Pipeline trace (0.26.0 baseline)

Startup, foreground return and manual refresh all use one implementation:
`HealthCoordinator.requestCheck` → `ForegroundHealthGateway.syncRuns` →
`HealthConnectGateway.syncLocked`, serialised by `SYNC_LOCK`. **Confirmed:** there is no competing
import path.

The stages, in order:
1. Availability.
2. Permissions.
3. Checkpoint decode (none, unreadable, re-scope or reusable).
4. Change feed, or snapshot when there is no reusable checkpoint.
5. Deferred session reads.
6. Run metric aggregation (distance and heart rate).
7. `commitIncremental`.
8. Save the cursor.

"Could not check Health Connect. Try again." was shown for **any** non-security exception in
stages 3–8. That exception was caught in `syncLocked`, mapped to `HealthSyncStatus.FAILED`, and
neither logged nor exported. Its stage and type were lost.

### Paths that blocked imports permanently (Confirmed by code reading and regression tests)

A failed check never advances the cursor, which is correct for data integrity. But in each case
below the failure repeats deterministically, so the same change is replayed and fails on every
later check. One bad record therefore blocked **all providers** indefinitely.

| # | Location | Trigger |
|---|---|---|
| 1 | `RunChanges.metric()`: `check(writer.isNotBlank() && end > start)` | **A heart-rate record whose start equals its end.** The SDK permits this: `HeartRateRecord` requires only that start is not after end ("startTime must not be after endTime." in 1.1.0 bytecode). Instant heart-rate samples written by watch and phone providers are therefore valid. |
| 2 | `RunChanges.session()` | A session with a blank writer package. |
| 3 | `RunChanges.session()` | The writer package changed for an existing session ID. |
| 4 | `RunChanges.metric()` | A metric's identity changed between changes. |
| 5 | Deferred-session overflow `check` | More deferred sessions than the limit. |
| 6 | `readChanges` | The feed exceeded MAX_PAGES or MAX_CHANGES, or the token expired or was rejected. All of these threw. |
| 7 | Deferred `readRecord` | Throwing for a session that could no longer be read. |
| 8 | Per-session aggregate failure | Failed the whole import, even though distance and heart rate are optional. |

The change feed is **all-origins**: it includes every heart-rate change, not only those attached
to runs. That is why a record from any app could block runs from Samsung Health and Fitbit alike.

## 4. Android 17 (API 37) compatibility

Sources checked: Health Connect rate-limiting and exception documentation (developer.android.com),
the `HealthConnectException` reference and the connect-client 1.1.0 release notes.

| Area | Finding | Status |
|---|---|---|
| Client compatibility | connect-client 1.1.0 supports the framework module on Android 14+, including 16 and 17. No Android 16/17-specific change to change-feed, exercise or distance reads was found. | Official documentation; no incompatibility found |
| Foreground access | Reads run only while the app is in the foreground (`HealthCoordinator.foregroundChanged`). | Confirmed |
| Background access | A background read raises `SecurityException`, which the app maps to PERMISSION_REQUIRED, not FAILED. The owner sees FAILED, so this is not the owner's failure path. | Confirmed |
| Rate limits | Reads and change-log calls are limited per period and more strictly in the background. `HealthConnectException.ERROR_RATE_LIMIT_EXCEEDED` (API 34). These limits could intermittently produce FAILED, but they reset, so they cannot by themselves explain 10 days of failure without some other repeating cause. | Hypothesis (contributing factor) |
| Target SDK / dependencies | Unchanged: target 35, connect-client 1.1.0. Neither upgrade is needed for the fix. | Confirmed |

No API 37 emulator image is available in this environment. **API 37 behaviour is unverified
locally.**

## 5. Battery saver and lifecycle

- Startup sync is a foreground operation on the main process. Battery saver restricts background
  work, jobs and alarms, none of which the import uses. **Confirmed:** battery saver cannot cause a
  persistent FAILED in the foreground path.
- Doze and app standby do not apply while the app is in the foreground.
- Battery saver is therefore **not implicated**. The fix needs no battery optimisation exemption,
  and none is requested.

## 6. Conclusion

See [ROOT_CAUSE_ANALYSIS.md](ROOT_CAUSE_ANALYSIS.md).

The most probable cause is path 1 (an instant heart-rate record). Paths 2–8 can produce the same
symptom. All eight are now handled without failing the import, and two consecutive incremental
failures force a safe full re-read. **The exact record on the owner's device is unknown.** The
new version 4 diagnostic export records the failing stage, exception type, rejection reasons and
counts, so the next export from the Galaxy S24 can confirm or refute this.
