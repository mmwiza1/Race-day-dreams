# Root cause analysis: USER-BUG-001

## Summary

| | |
|---|---|
| Classification | Persistent import failure caused by an intolerant incremental change processor |
| Introduced | `28a75779`, 0.21.0-test1 (4 Dec 2026) |
| Affected versions | 0.21.0-test1 through 0.26.0-test1 (all builds with the change-feed importer) |
| Most probable trigger | A valid instantaneous `HeartRateRecord` (start == end) in the all-origins change feed |
| Confidence | **Strongly supported, not confirmed on device.** See "Evidence" and "What would refute it". |
| Fix | 0.26.1 (branch `fix/0.26.1-health-connect-diagnostics`, commit `1de47ef0`) |

## Mechanism (Confirmed)

1. Since 0.21, every check after the first reads Health Connect's change feed from a saved cursor.
2. `RunChanges.metric()` asserted `end > start` for every distance and heart-rate change from
   **any** app.
3. Health Connect accepts heart-rate records with `start == end`. The SDK validates only that start
   is not after end, and does not range-check samples. Watches and phones write such records.
4. One such record threw `IllegalStateException`. The import aborted with status FAILED and
   message "Could not check Health Connect. Try again.".
5. For integrity, a failed import does not advance the cursor. The next check reads the same page
   and throws again. The block is permanent, and it applies to every provider because they share
   one feed.
6. The first 0.21 check used a full snapshot read, which does not process metrics this way. It
   succeeded, which is consistent with "last check 5 Dec 14:25".

## Evidence

- **Code:** the `check(...)` call in the 0.26.0 `RunChanges.metric()` (removed in `1de47ef0`).
- **SDK:** connect-client 1.1.0 bytecode. `HeartRateRecord` contains "startTime must not be after
  endTime." (inclusive), while `DistanceRecord` contains "startTime must be before endTime."
  (strict). So instant heart-rate records are valid; instant distance records are not.
- **Regression test:** `HealthConnectGatewayTest.testInstantaneousHeartRateRecordNoLongerBlocksLaterRuns`
  injects an instant heart-rate record before a new run and passes with the fix: the run imports
  and the cursor advances.
- **Reproduced against the unmodified 0.26.0 code (final validation, 15 Dec 2026):** a temporary
  git worktree at `17f1f880` (published 0.26.0 source, main untouched) received only the same
  test scenario, adapted to the 0.26.0 test helpers
  ([patch](evidence/old-code-reproduction-test.patch)). On the API 28 emulator it **failed**:
  `expected:<SUCCESS> but was:<FAILED>` ([result](evidence/old-code-0.26.0-result.xml)). The
  same scenario **passes** on the corrected branch, together with the other 35 focused tests
  ([result](evidence/branch-focused-instrumentation-result.xml)). The worktree was then removed.
- **Timeline:** one pipeline change in the window, and the last success one day after it shipped.
- **Owner symptoms:** all permissions granted, foreground, every provider affected, an update did
  not help. Each of these is predicted by the mechanism.

## Alternatives considered

| Alternative | Assessment |
|---|---|
| Missing permissions | Excluded: all granted, and a security failure shows a different message. |
| Battery saver | Excluded for the foreground path; see the investigation, section 5. |
| Rate limiting | Possible as an intermittent contributor, but quotas reset. It is now classified and shown as such ("Health Connect is limiting requests"). |
| Feed overflow, expiry or rejected token | Would also block permanently in 0.21–0.26. Now falls back to a full re-read. |
| Blank or changed writer, deferred read failure, metric aggregation failure | Would also block permanently. Now skipped and counted, or retried. |
| Android 17 behaviour change | No documented change found; unverified on API 37. |

## What would refute it

Suppose the owner's 0.26.1 export shows FAILED with `lastFailureStage` outside the change-feed,
deferred and metric stages (for example `commit`). Or suppose it shows repeated RATE_LIMITED
failures with `instantHeartRate` absent. In either case the root cause differs, and the exported
stage, exception type and counts identify where.

## Fix (implemented)

- `RunChanges` no longer throws on unexpected records. It accepts instant heart rate, and it skips
  and counts invalid intervals, writer-less records, changed writers and changed identities.
- A feed overflow, expiry or rejection triggers a duplicate-safe full session re-read instead of a
  failure.
- Two consecutive failures in incremental stages force the next check to use a snapshot read.
  Commit failures are excluded, because the cursor is already preserved.
- Unreadable deferred sessions are dropped. A failure in an optional metric keeps the run, and the
  run's metrics are retried on the next check (checkpoint `metricRetry`, at most 2,000 IDs).
- Failures are classified (RATE_LIMITED, PROVIDER_UNAVAILABLE, PROVIDER_ERROR, STORAGE,
  UNEXPECTED). They are persisted with the stage and a sanitised exception, shown in Settings, and
  exported.

Recovery on the owner's device needs no reinstall, no data clearing and no deletion. The first
check on 0.26.1 resumes from the saved cursor. If that still fails twice, the third check
re-reads all sessions, and duplicates are prevented by record ID through `commitIncremental`.
