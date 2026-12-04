# 0.21 Part 4D — Performance measurements

The immediate baseline is approved Part 4C `647f5e2c420dd13ac7b631484efa0f40d5e1113e`. The published release comparison remains [0.20.0-test1 / 33](PERFORMANCE_BASELINE.md). The Part 4A fixtures supply the same 30/30, 250/150 and 1,000/500 run/strength session counts, routes, duplicate evidence, plan, annotations and historical outcomes. All records are synthetic.

## Matched storage and save diagnostic

Linux x86-64, repository JDK 17, Xerial SQLite, three warm-ups and 15 timed samples per operation. Values are median / nearest-rank p90 in milliseconds. These runs measure the storage subset after a final workout save, including JSON decoding. They exclude UI, provider IPC and other snapshot calculations. Both runs use the same schema and fixtures. The 4C benchmark reads plan history, while the 4D variant additionally reads and verifies the current plan pointer. Counts include that extra read. The fixture restores pre-save conditions outside the measurement.

| Run / strength records | 4C save and storage subset | 4D save and storage subset | Read calls | Rows returned |
| --- | ---: | ---: | ---: | ---: |
| 30 / 30 | 6.313 / 10.773 | 3.537 / 7.417 | 28 → 20 | 759 → 756 |
| 250 / 150 | 8.999 / 12.929 | 4.133 / 4.722 | 32 → 22 | 1,222 → 1,218 |
| 1,000 / 500 | 21.144 / 23.918 | 7.673 / 11.406 | 32 → 22 | 2,322 → 2,318 |

The 1,000-run median fell 64% in this workload. Writes stayed at two and bounded route page reads stayed at seven. The larger gain comes from reusing decoded rows and avoiding repeated count queries. The change does not eliminate the broad summary rows crossing SQLite. On the regular and long fixtures the grouped query replaces 12 separate counts with one. The query plan confirms SQLite selects the recent sessions before looking up points using their session index. A conventional join initially chose the other order and regressed long-history timings despite fewer calls. That query was discarded.

| 4D storage-only probe | 30 / 30 | 250 / 150 | 1,000 / 500 |
| --- | ---: | ---: | ---: |
| Fresh decoder, with warm database and JIT | 4.867 / 8.355 | 7.929 / 15.591 | 20.117 / 23.474 |
| Retained decoded rows | 3.190 / 13.394 | 3.823 / 4.052 | 7.692 / 12.239 |
| Strength Today calculation only, without memo | 0.306 / 0.411 | 0.925 / 1.122 | 1.230 / 2.726 |

The small fixture showed a noisy retained p90. The storage query count and rows are identical between a fresh decoder and a retained decoder. Tests count exact row-decode reuse independently of timings. The bounded 30-row cached history query measured 0.281 / 0.424 ms on the immediate long baseline and was left in place. The existing dashboard projection benchmark measured about 2.9 ms median for its largest fixture and did not justify a rewrite. These timings do not establish cold start, time to usable content, per-frame timing or physical performance budgets.

```sh
RDD_PART4A_BENCHMARK=1 RDD_PART4D_BENCHMARK=1 \
  ./gradlew :sharedStorage:jvmTest --tests '*Part4aStorageBenchmarkTest'
```

Omit `RDD_PART4D_BENCHMARK` on the approved Part 4C checkout for the original reference. The optional `RDD_PART4A_FIXTURES` variable exports the same three SQLite fixtures to a new directory. For the Android snapshot comparison, copy the files into a test app-owned directory on a disposable debuggable install and pass `snapshotFixtureDirectory` to `CoachSnapshotReaderTest#measureSnapshotOnExportedSyntheticFixture`. The Android test measures the shared snapshot returned on real Android SQLite. Its reference and retained paths both use the new bounded count query. Equality of the complete snapshot is checked outside each timed sample.

## Release acceptance still open

Measure first drawn and first usable Today separately, and collect matched measurements for startup, foreground return, dashboard readiness, navigation and gym save on supported hardware. Exercise the physical Health Connect discovery procedure separately. The complete device matrix, canonical screenshots, real-device p90 and distribution remain for Part 4E. [Acceptance plan](ACCEPTANCE_TEST_PLAN.md)
