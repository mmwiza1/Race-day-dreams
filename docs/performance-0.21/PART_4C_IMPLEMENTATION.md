# 0.21 Part 4C — Cached history and foreground discovery

Part 4B was approved at `aa9fdb0af0cd276a3d1597568a26a6c100febd2c`. Continue on `feature/0.21-performance` and [draft PR #60](https://github.com/mmwiza1/Race-day-dreams/pull/60).

## Lifecycle and request handling

Android publishes the local coaching snapshot before asking Health Connect for availability, grants or records. Provider facts are overlaid separately. The process lifecycle starts discovery on opening and genuine foreground return. Existing grants are sufficient, and the explicit permission result and manual check are still supported. A 15-second monotonic debounce follows a successful check of the same scope. Manual refresh can bypass it. Compatible in-flight requests coalesce. A changed grant can cause one follow-up, which takes precedence over optional body work. Foreground operations already in flight can finish safely when the app leaves the foreground. View-model cancellation cancels pending reads.

## Commit and coherent publication

Provider reads run outside the shared command lock. The staged writer revalidates the grant after waiting for a competing local command, then verifies the cursor and, for potential activity mutations, the retained provider evidence. The commit merges the latest local annotations and duplicate choices. A local restore or reset invalidates staged data even if both cursors are absent. The snapshot is read from committed storage within the shared command boundary. Cursor-only updates skip the coaching snapshot and keep the Part 4B zero-window, zero-aggregate, zero-route and zero-activity-write contract. The last successful activity-check time is recorded as optional metadata alongside the existing cursor.

Runs become visible before optional body work. An optional body failure has its own status. Initial and repair reads request recent observations first. The full authorised batch still commits together, with the cached history usable throughout. The original source ownership and reconciliation limits remain in force. Coaching can surface its existing proposals for review. The athlete still chooses whether to apply them.

## Presentation and platform scope

The existing activity list and Health Connect setup card show checking, recovery, last successful check, new-run count and failure information. The list retains its cached page during a replacement read. Apple retains its explicit, visible-only HealthKit flow. The Android process observer uses the existing AndroidX Lifecycle version. Published version 0.20.0-test1 / 33 and pooled SQLite schema 20 remain current. The final performance matrix belongs to Part 4E.

[Verification](PART_4C_VERIFICATION.md) · [Device procedure](ACCEPTANCE_TEST_PLAN.md)
