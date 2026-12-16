# Diagnostic performance and footprint

Each figure is labelled **Measured** (with where it was measured) or **Estimate**.

## Recording cost

| Item | Value | Basis |
|---|---|---|
| `Diagnostics.record()` on the calling thread, sink enqueue excluded | 3.65 µs per call | Measured: JVM host, `DiagnosticsOverheadMeasurementTest` (50,000 calls after warm-up) |
| `DiagnosticJournal.add()` with retention enforcement (background thread) | 7.35 µs per event at 500 retained events | Measured: JVM host (20,000 adds) |
| Sanitising one exception message | 46 µs | Measured: JVM host. This runs only when an error is recorded. |
| Main-thread work per event on Android | Event construction plus one `executor.execute`. There is no I/O, JSON or locking on the caller. | By design (`AndroidDiagnostics.record`) |
| Disk writes | At most one AtomicFile rewrite per 2 s of activity, immediately on ERROR, on a background-priority thread | By design |
| Events per typical app session | About 5–20: process start, dashboard load, Health Connect request and import, preparation, generation | Estimate |

Phone CPUs are slower than the JVM host. Even a 10× slowdown keeps the caller cost under 40 µs
per event, which is negligible next to the operations being described (milliseconds to seconds).
**On-device timings were not measured.**

## Startup

`AndroidDiagnostics.install` runs in `Application.onCreate`. It creates a lazily started
single-thread executor, installs the sink and records one event. Loading the history file happens
on the background thread. **Estimate:** under 1 ms of main-thread work. Not measured on a device.

The version 4 export also reads `getHistoricalProcessStartReasons` on API 35+, but only when the
user opens the review screen, and off the main thread.

## Storage

| Item | Value |
|---|---|
| Event history cap | 512 KiB, 500 events, 14 days |
| Full journal of 500 representative events | about 186 KB estimated serialised size (measured with the journal estimator) |
| Health Connect sync state | One preferences entry, typically 1–3 KB |
| Representative export (synthetic examples) | 5–9 KB; see `examples/` |
| Worst-case export | About 100 KB: at most 225 subsystem events plus 30 error-history events of about 370 bytes each (estimate) |

## APK size

| Build | Size |
|---|---|
| 0.26.0 baseline (`17f1f880`), local unsigned R8 release | 29,517,535 bytes |
| 0.26.1 branch, local unsigned R8 release | 29,566,687 bytes |
| **Difference** | **+49,152 bytes (+0.17 %)** |

Both were measured with the same toolchain on the same host. The published signed APK
(29,576,214 bytes for 0.26.0) includes the signing block, so only the local pair is comparable.

## Health Connect import cost

| Change | Effect |
|---|---|
| Normal incremental checks | Unchanged |
| Forced full re-read (after two failures) | One additional windowed session read, the same as the existing snapshot repair |
| `metricRetry` | Re-aggregates metrics only for runs whose optional metrics failed (at most 2,000 IDs) |
| `MAX_SESSIONS` | Raised from 10,000 to 50,000, so a long history cannot overflow a snapshot. This affects memory only when that many sessions exist. |
