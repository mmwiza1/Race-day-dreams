# 0.31 performance baseline

**Environment: development container, 4 cores, JVM.** Not an emulator and not a phone. Medians. Use the
figures only to compare versions on the same machine; a phone is several times slower.

**Data:** 3,000 runs, 1,000 strength workouts (16,000 sets), 800 climbing sessions (9,600 problems), a
120-day running programme, one race. All synthetic. No raw GPS points, so real backups can be larger.

**Repeat:** `./gradlew :sharedUi:testDebugUnitTest --tests '*Timings031Test'`; results in
`sharedUi/build/product-maturity031/timings.txt`.

| Operation | 0.30 code | 14A code |
| --- | --- | --- |
| **Calendar month (42 days)** | **61.5 ms** | **16.7 ms** |
| Home week | 8.1 ms | 2.7 ms * |
| Home hybrid notes | 3.8 ms | 9.2 ms * |
| Widget snapshot | 0.6 ms | 0.5 ms |
| Strength analytics snapshot | 6.5 ms | 12.2 ms * |
| Exercise library search | 1.8 ms | 1.6 ms |
| Climbing project history | 0.8 ms | 0.1 ms * |
| First read of history at start | 86 ms | 84 ms |
| Later refresh | 73 ms | 69 ms |
| Backup created | 1,148 ms | 1,110 ms |
| Backup restored | 574 ms | 518 ms |

\* This code did not change. The difference is noise from the JVM warming up and an emulator running on the
same machine, and it shows how much to trust small numbers here. The calendar gain is larger than that noise.

Programme planning, measured in 0.30 with `HybridSeason030Test.timings` and unchanged since: a three-race
season with strength and climbing for 16 weeks, 22 ms.

## 0.31 before release

Same machine, data and test, on the release candidate.

| Operation | 0.30 | 0.31 |
| --- | --- | --- |
| Calendar month | 61.5 ms | 14.3 ms |
| Home week | 8.1 ms | 7.6 ms |
| **Widget snapshot** | **0.6 ms** | **23.2 ms** |
| Strength analytics snapshot | 6.5 ms | 6.3 ms |
| Exercise library search | 1.8 ms | 1.3 ms |
| First read of history | 86 ms | 87 ms |
| Later refresh | 73 ms | 74 ms |
| Backup created | 1,148 ms | 1,075 ms |
| Backup restored | 574 ms | 503 ms |

The widget snapshot now holds eight days of six kinds of page, not one line of text. It is built away from the screen's
thread, only when training data changes.

## What changed

The calendar grouped every recorded run, to recognise copies from other apps, once for each of its 42 days
and while drawing. It now does so once (`CalendarData.RecordedRuns`). The Plan screen's week uses it too, and
no longer repeats it on every redraw. Both recompute whenever the app's data changes, so nothing can go
stale. `PhysicalRunSessionsTest` checks a week with a copied, a moved, a linked and an unplanned run.

## Looked at and left alone

- **Backup:** about a second for ten years of training, off the main thread, and rare.
- **Start and refresh:** off the main thread; decoded rows are already reused.
- **Analytics:** built off the main thread and cached until a workout changes.

## Not measured

Cold start, scrolling, memory, battery and GPS recording. They need a phone: the software-only emulator here
is far too slow to say anything useful.
