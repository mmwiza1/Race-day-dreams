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

## Full shared snapshot on Android SQLite

API 28 x86-64 software emulator, debug builds, app-owned copies of the three exported fixtures. This compares the uncached and retained paths in the same Part 4D binary. Both use the corrected bounded count query and the same coaching calculations. After three warm-ups each, the test recorded 15 wall-clock samples per path, timed until the snapshot returned. The uncached series ran first. Every measured state matched the reference outside the timed interval. The test did not mount Compose, measure a frame, or contact a provider.

| Runs / strength records | Uncached median / p90 | Retained median / p90 | Queries per snapshot | Rows per snapshot |
| --- | ---: | ---: | ---: | ---: |
| 30 / 30 | 1,009 / 1,167 ms | 670 / 717 ms | 61 | 767 |
| 250 / 150 | 1,746 / 1,983 ms | 823 / 949 ms | 63 | 1,229 |
| 1,000 / 500 | 4,379 / 4,878 ms | 1,429 / 1,551 ms | 63 | 2,329 |

This comparison measures reuse within a constructed reader. The raw rows and bounded point reads remain necessary to verify the current evidence. Sequential JIT, allocation and CPU contention can affect the timings. The course of a physical dashboard or startup cannot be inferred from these simulator values.

In separate delayed-provider integration checks on API 28, cached state was published at 129 and 110 ms while the injected provider waits took 5,046 and 30,023 ms. Local reads and the tested batch of durable changes completed at 849 and 691 ms. Activity transaction times were 81 and 64 ms, and commit through state publication was 182 and 141 ms. These are single observations. As in Part 4C, the imported run was published independently of the optional body failure.

## Startup, navigation and memory diagnostic

The API 28 software emulator opened the 1,000-run fixture with the exact Part 4C and Part 4D debug APKs. Each mode had one sample, taken after a synthetic database replacement on the disposable device. Warm recreation and return retained each APK's process ID. Activity Manager reported the following window wait results.

| Mode | Part 4C | Part 4D |
| --- | ---: | ---: |
| Process cold | Timed out at 11,860 ms | Timed out at 10,990 ms |
| Warm recreation `TotalTime` | 2,165 ms | 2,120 ms |
| Existing task foreground `TotalTime` | 261 ms | 142 ms |

The cold attempts did not produce first-drawn times. The probe later reached the populated Today screen in both builds, but `uiautomator` missed usable landmarks during launch, sometimes returned no accessibility root and took around eight seconds for successful navigation samples. These measurements cannot establish first usable, first-entry or warm-navigation budgets. The local instrumentation and draft regression suite exercise the relevant navigation and data presentation separately.

After foreground sampling, `dumpsys meminfo` reported a single application PSS of 88,483 KiB on Part 4C and 94,851 KiB on Part 4D, roughly 6.2 MiB higher in this observation. The warm decoder intentionally retains a bounded generation of raw input rows and decoded objects. These measurements do not identify how much of the difference belongs to that cache or distinguish its allocations from heap, JIT or rendering. Use matched steady-state device samples before drawing a memory trend.

## Release acceptance still open

Measure first drawn and first usable Today separately, and collect matched measurements for startup, foreground return, dashboard readiness, navigation and gym save on supported hardware. Exercise the physical Health Connect discovery procedure separately. The complete device matrix, canonical screenshots, real-device p90 and distribution remain for Part 4E. [Acceptance plan](ACCEPTANCE_TEST_PLAN.md)
