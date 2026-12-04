# 0.21 Part 4C — Verification

## Recovery checkpoint

The disposable workspace was cleared between development sessions before the Part 4C commit. The recovered code is based on the recorded implementation. Verification is being repeated on the recovered source. The earlier API 28 run recorded 42 passing cases before its extended historical Strength UI test timed out under software-emulator memory pressure. Both synthetic provider waits and the light and 200% dark history renders had completed. Original local logs and captures disappeared with the temporary workspace.

| Earlier controlled provider wait | Cache published by | Batch of local reads and saves | Provider elapsed | Activity transaction | Commit through publication |
| ---: | ---: | ---: | ---: | ---: | ---: |
| 5 s | 457 ms | 2,441 ms | 5,057 ms | 373 ms | 597 ms |
| 30 s | 637 ms | 1,709 ms | 30,082 ms | 61 ms | 134 ms |

These were single observations from a disposable API 28 software emulator using synthetic records, the real command runner and SQLite, and an injected provider delay. “Cache published by” includes fake provider setup already entered after the local snapshot. Commit through publication includes SQL, local scheduling and snapshot delivery. First-frame, per-action p90, real provider waits and S24 timing remain open. The opt-in instrumentation argument `healthDelayBenchmark=true` reproduces the two waits. Ordinary regression runs use explicit test barriers.

## Coverage

Foreground opening and return, coalescing and manual bypass, permission changes during staged writes, one necessary follow-up, unchanged checkpoint-only updates, provider failure, cancellation/restart, local history replacement, edits to notes/shoes/duplicates, a strength workout save and time-only native finalisation. The test publishes a newly committed run before an injected optional body failure. The original Strength editor regressions cover the local exercise-draft interaction separately.
