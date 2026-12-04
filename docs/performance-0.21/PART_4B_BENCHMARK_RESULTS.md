# 0.21 Part 4B — Matched synchronisation benchmark

The fixture replays the Part 4A reference storage path and the Part 4B staged commit over the same SQLite data and production codecs. It uses 30/30, 250/150 and 1,000/500 run/strength histories and synthetic routes. Each operation has three warm-ups and 15 timed samples. Timing values report median and nearest-rank p90. Fixture preparation, Health Connect IPC, optional body reads, global coaching snapshots and rendering are outside the timer. The baseline fixture excludes its checkpoint lookup and the new fixture includes one. Both cases ran on the same Linux x86-64/JDK 17 host with the Android software emulator resident. Host timing is diagnostic and operation counts are deterministic.

    RDD_PART4A_BENCHMARK=1 ./gradlew :sharedStorage:jvmTest --tests '*Part4aStorageBenchmarkTest'

## Local storage and reconciliation

| Runs in fixture | Sync workload | Median ms before → after | p90 ms before → after | SQL reads before → after | Rows before → after | Route queries before → after | Writes before → after |
| ---: | --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 30 | Initial | 57.463 → 0.720 | 126.420 → 2.849 | 86 → 14 | 4,250 → 7 | 36 → 0 | 19 → 19 |
| 30 | 0 new | 34.056 → 0.310 | 66.462 → 0.344 | 86 → 2 | 4,268 → 7 | 36 → 0 | 19 → 1 |
| 30 | 1 new | 20.158 → 0.306 | 48.938 → 0.487 | 88 → 4 | 4,269 → 8 | 36 → 0 | 22 → 4 |
| 30 | 10 new | 19.619 → 0.790 | 54.301 → 1.017 | 106 → 22 | 4,278 → 17 | 36 → 0 | 49 → 31 |
| 30 | 50 new | 23.058 → 2.587 | 45.171 → 5.255 | 186 → 102 | 4,318 → 57 | 36 → 0 | 169 → 151 |
| 250 | Initial | 177.631 → 0.816 | 242.231 → 1.343 | 618 → 18 | 35,672 → 51 | 300 → 0 | 25 → 25 |
| 250 | 0 new | 178.918 → 0.427 | 210.649 → 0.692 | 618 → 2 | 35,696 → 51 | 300 → 0 | 25 → 1 |
| 250 | 1 new | 161.498 → 0.495 | 212.127 → 0.774 | 620 → 4 | 35,697 → 52 | 300 → 0 | 28 → 4 |
| 250 | 10 new | 200.451 → 1.373 | 235.475 → 1.571 | 638 → 22 | 35,706 → 61 | 300 → 0 | 55 → 31 |
| 250 | 50 new | 214.281 → 3.664 | 273.744 → 4.770 | 718 → 102 | 35,746 → 101 | 300 → 0 | 175 → 151 |
| 1,000 | Initial | 827.148 → 2.733 | 1012.709 → 3.061 | 2,422 → 22 | 142,790 → 201 | 1,200 → 0 | 31 → 31 |
| 1,000 | 0 new | 699.028 → 1.140 | 802.415 → 1.319 | 2,422 → 2 | 142,820 → 201 | 1,200 → 0 | 31 → 1 |
| 1,000 | 1 new | 703.945 → 1.394 | 844.570 → 1.642 | 2,424 → 4 | 142,821 → 202 | 1,200 → 0 | 34 → 4 |
| 1,000 | 10 new | 799.072 → 2.679 | 1002.883 → 2.916 | 2,442 → 22 | 142,830 → 211 | 1,200 → 0 | 61 → 31 |
| 1,000 | 50 new | 802.014 → 4.906 | 957.476 → 7.867 | 2,522 → 102 | 142,870 → 251 | 1,200 → 0 | 181 → 151 |

Each unchanged refresh makes two SQL reads for the cursor and one provider-only projection. The only write updates the cursor. The long-history case avoids materialising 139,600 route points. There are zero route reads in every Part 4B case, including the initial repair. The published Part 4A measurements remain in the [baseline](PERFORMANCE_BASELINE.md).

## Provider operation counts

The reference counts follow the [Part 4A source trace](PERFORMANCE_BASELINE.md#health-connect-traffic-reconstructed-from-source). The new SDK-double tests instrument the real gateway and assert exact per-session requests. The table assumes one exercise page when required, one changes page on incremental workloads and permission for metrics. The small, regular and long histories have 6, 8 and 10 initial imports in scope. Initial import still acquires one cursor and requests one aggregate per eligible run. The total includes the two permission reads.

| Workload | Exercise-window calls before → after | Aggregate calls before → after | Total provider calls before → after |
| --- | ---: | ---: | ---: |
| Initial import | 1 → 1 | 6 / 8 / 10 → 6 / 8 / 10 | 10 / 12 / 14 → 10 / 12 / 14 |
| Unchanged refresh | 1 → 0 | 6 / 8 / 10 → 0 | 10 / 12 / 14 → 3 |
| +1 independent run | 1 → 0 | 7 / 9 / 11 → 1 | 11 / 13 / 15 → 4 |
| +10 independent runs | 1 → 0 | 16 / 18 / 20 → 10 | 20 / 22 / 24 → 13 |
| +50 independent runs | 1 → 0 | 56 / 58 / 60 → 50 | 60 / 62 / 64 → 53 |

The independent-run cases contain workout upserts. A simultaneous metric upsert without a known prior interval can add same-writer repair requests. Additional pages, expired tokens and inaccessible older evidence are covered as separate workloads. Neither provider publication delay nor live IPC performance was timed. No Galaxy S24, iOS or end-to-end latency target is verified by these results.

[Fixture](../../sharedStorage/src/jvmTest/kotlin/org/racedaydreams/storage/Part4aStorageBenchmarkTest.kt) · [Gateway tests](../../app/src/androidTest/java/org/racedaydreams/health/HealthConnectGatewayTest.kt)
