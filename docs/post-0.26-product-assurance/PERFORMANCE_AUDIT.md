# Performance and resource usage (checkpoint A3)

All timings below are **desktop JVM** measurements from this container (Linux x86-64, Gradle test JVM). They are **not** emulator, simulator or physical-device measurements. There is no `/dev/kvm`, so no emulator could be run; no Apple simulator and no Galaxy S24 or iPhone were available. Physical-device performance acceptance (F26-20) stays outstanding.

## 1. Fixtures

| Fixture | Strength workouts | Sets | Running records |
|---|---|---|---|
| New user | 0 | 0 | 0 |
| 6 months, 3 per week | 78 | 1,274 | – |
| 2 years, 3 per week | 312 | 5,096 | – |
| 5 years, 4 per week | 1,040 | 17,160 | – |
| Stress: 5 years, 6 per week | 1,560 | 25,480 | – |
| Running dashboard: 1, 3 and 5 years | – | – | 408, 1,140 and 1,872 (with duplicates) |
| Storage: small, medium and large | 30, 150 and 500 strength sessions | – | 30, 250 and 1,000 runs (2,080, 17,440 and 69,800 route points) |

These are deterministic and synthetic. The strength fixtures rotate three realistic sessions (squat, bench, row and curl; deadlift, press, pull-up and lunge; front squat, pulldown, hip thrust and raise) with slowly rising loads.

## 2. Strength analytics, preparation and generation

**Evidence:** `Audit026PerformanceTest` and `evidence/performance.txt`. Each figure is the median and the slowest of 9 runs after 3 warm-up runs, in milliseconds.

| Fixture | Snapshot (initial load) | Report, 4 weeks | Report, all | Dashboard, 1 year | Preparation (Standard) | Programme generation |
|---|---|---|---|---|---|---|
| New user | 0.00 / 0.01 | 0.04 / 0.08 | 0.03 / 0.03 | 1.25 / 1.67 | 1.85 / 3.71 | 16.5 / 29.4 |
| 6 months | 2.46 / 3.05 | 1.34 / 1.86 | 5.36 / 7.85 | 7.65 / 15.1 | 1.02 / 1.43 | 16.1 / 21.2 |
| 2 years | 4.86 / 6.47 | 3.13 / 4.62 | 12.7 / 13.3 | 19.8 / 27.8 | 1.45 / 1.72 | 12.0 / 19.4 |
| 5 years | 7.70 / 24.1 | 2.49 / 3.94 | 23.7 / 39.9 | 19.9 / 35.6 | 1.62 / 6.37 | 14.6 / 19.9 |
| Stress | 8.82 / 19.6 | 2.53 / 2.71 | 29.3 / 36.0 | 19.7 / 32.1 | 0.85 / 1.18 | 14.6 / 19.0 |

**Comparison with earlier evidence**, on the same desktop class with different fixtures:

- 0.25 8G (`docs/strength-coaching-0.25/analytics-benchmark.txt`): 624 workouts and 12,480 sets gave a 18.7 ms snapshot, a 24.2 ms All-history report and a 22.6 ms 1-year dashboard. The 0.26 figures at 312 to 1,560 workouts fall in the same range. **No regression.**
- 0.26 9F preparation: about 23 ms on first call and about 2 ms repeated. This audit measured 0.85–1.85 ms after warm-up, which is consistent.

Scaling is close to linear for the snapshot and the All-history report. The 4-week report and preparation are effectively independent of history size: preparation reads only recent comparable sets.

Main-thread use was confirmed through source inspection only. The analytics snapshot is built off the UI thread (F25-33, resolved in 8G: `produceState` plus `withContext(Dispatchers.Default)`, for example `SharedStrengthAnalyticsScreen.kt:36–38`). Preparation options are computed in a keyed `produceState` (`SharedPreparation.kt:395`). **Not measured on device.**

## 3. Running dashboard

**Evidence:** `evidence/running-dashboard-benchmark.txt` (re-run of `DashboardHistoryPerformanceTest`). Duplicate grouping takes 0.5, 1.5 and 2.4 ms and the 1-year running dashboard takes 0.7, 2.2 and 3.3 ms at 1, 3 and 5 years. The totals equal the reference implementation. No regression from the 0.20 figures.

## 4. Storage

**Evidence:** `evidence/storage-benchmark.txt`. This is the existing `Part4aStorageBenchmarkTest`, re-run with `RDD_PART4A_BENCHMARK=1` against file-backed SQLite. Each figure is the median and p90 of 15 runs.

| Operation (large: 1,000 runs, 500 strength sessions, 69,800 route points) | Median | p90 |
|---|---|---|
| First history page (30 rows) | 0.39 ms | 0.47 ms |
| Coaching activity read | 10.6 ms | 13.9 ms |
| Production import reconcile, 50 new records (`part4b_*`) | ≈3.4 ms | ≈3.8 ms |
| Earlier full read path (`gateway_existing_full_read`, kept only as a reference) | 256 ms | 330 ms |
| Earlier provider-free reconcile (reference) | ≈120 ms (medium) | – |

The production paths are the paged reads and the `part4b` incremental reconcile, and they stay in the low milliseconds. The slow rows are the retained "before" references from 0.20 Part 4, not production code paths. I confirmed this through source inspection: `HealthImportPolicy.commitIncremental` is the only production import path (`HealthConnectGateway.kt:389`, `SharedAppleHealthGateway.kt:124`).

## 5. Not measured

| Item | Reason |
|---|---|
| Cold and warm start-up | No emulator or device. CI instrumentation runs record pass or fail only. |
| Artwork decoding and memory | No device. 377 `guide_*` WebP files load on demand through `painterResource` (`GuidanceArtwork.kt:28`, source). |
| GPS recording CPU and battery | No device. Covered by the 0.19 battery audit and the outstanding physical checklist. |
| Backup creation and restore time on a large database | Not benchmarked in this audit. The functional fuzzing in `ANALYTICS_AND_DATA_INTEGRITY.md` §4 ran 600 restores in a few seconds on the small fixture. |
| iOS | No simulator. |

## 6. APK size

The published APK is 29,576,214 bytes (9G). The 9G breakdown attributes the +471,442 bytes over 0.25 mainly to the seven new illustrations (355,668 bytes) and to DEX growth from the preparation engine. Exercise artwork is the largest single contributor: 19,362,344 bytes of WebP in the APK (65 %), 377 files. Of those, 369 are distinct images, and the 8 shared files are deliberate reuse (catalogue sweep, A2). There are no unused drawables and no development-only assets in `app/src/main` (the A2 catalogue sweep found every file referenced). **No packaging inefficiency found.** Size growth alone is not treated as a defect.

## 7. Findings

No performance regression and no measurable main-thread or scaling defect were found. **No performance findings were raised.** Physical-device timing remains an owner acceptance item (F26-20, recorded in `OUTSTANDING_OWNER_ACCEPTANCE.md`).
