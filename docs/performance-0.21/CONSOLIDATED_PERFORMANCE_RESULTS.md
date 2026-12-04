# 0.21 consolidated performance results

The published reference is 0.20.0-test1 / 33 at `e1f8a020b4a35f1ab7935ed9cbbc6cfcfd362406`. The accepted implementation ends at `670a841689e0e3c60aea61b2e951220336381180`. The release candidate carries the same implementation with release metadata and handover documentation. Each comparison below has its own measurement boundary.

## Provider calls and local reconciliation

The long synthetic fixture contains 1,000 runs and 500 strength workouts, including ten initially eligible imports. The original provider calls are reconstructed from source. The incremental implementation counts actual calls against the SDK test double. The operation counts below assume one exercise page where needed, one changes page on incremental checks and distance or heart-rate access. Counted provider operations include the two permission checks inside the gateway contract. The foreground coordinator can make additional capability and permission checks outside that boundary.

| Workload | Exercise queries 0.20 → 4B | Exact-window aggregates 0.20 → 4B | Total gateway calls 0.20 → 4B | Local SQL reads | Local SQL rows | Local SQL writes | Local median / p90 ms |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Initial | 1 → 1 | 10 → 10 | 14 → 14 | 2,422 → 22 | 142,790 → 201 | 31 → 31 | 827.148 / 1012.709 → 2.733 / 3.061 |
| Unchanged | 1 → 0 | 10 → 0 | 14 → 3 | 2,422 → 2 | 142,820 → 201 | 31 → 1 | 699.028 / 802.415 → 1.140 / 1.319 |
| One new | 1 → 0 | 11 → 1 | 15 → 4 | 2,424 → 4 | 142,821 → 202 | 34 → 4 | 703.945 / 844.570 → 1.394 / 1.642 |
| Ten new | 1 → 0 | 20 → 10 | 24 → 13 | 2,442 → 22 | 142,830 → 211 | 61 → 31 | 799.072 / 1002.883 → 2.679 / 2.916 |
| Fifty new | 1 → 0 | 60 → 50 | 64 → 53 | 2,522 → 102 | 142,870 → 251 | 181 → 151 | 802.014 / 957.476 → 4.906 / 7.867 |

This is the matched JVM staging and reconciliation probe, with three warm-ups and 15 samples. Each long-history workload went from 1,200 route queries to zero. The unchanged write is a checkpoint write and there are zero activity writes. Part 4C adds a pre-commit cursor check and revalidates the provider-only projection for potential activity mutations. The table excludes that orchestration, IPC, publication and later snapshot reads. Exact same-writer aggregation and session boundaries are still required for eligible new or changed observations. Initial, expiry and conservative metric repair workloads can require additional authorized work. The three dataset sizes and standalone 0.20 baseline are reported separately. [Matched 4B results](PART_4B_BENCHMARK_RESULTS.md) · [0.20 baseline](PERFORMANCE_BASELINE.md)

## Cached state and delayed provider

The Part 4C API 28 injected 5- and 30-second waits published cached state after 166 and 134 ms, respectively. Local reads, edits and saves completed after 911 and 690 ms, while provider waits were still pending. Import transaction times were 84 and 61 ms. Part 4D repeated these independent samples with cached publication at 129 and 110 ms, local work at 849 and 691 ms, and activity transactions at 81 and 64 ms. Both checkpoints publish successfully committed runs before an optional body-read failure. Timings are single emulator observations of state delivery and app work. They do not measure rendered frames, actual provider latency or Samsung Health publication delay. [4C verification](PART_4C_VERIFICATION.md) · [4D verification](PART_4D_BENCHMARK_RESULTS.md)

The 4E candidate reran the same delayed-fake-provider scenarios. Cached state was published at 98 and 93 ms, local actions were durable at 717 and 507 ms, and the provider completed at 5,014 and 30,015 ms. Activity transaction time was 72 and 56 ms. Transaction plus publication took 164 and 115 ms. Each column represents one observation on the API 28 software emulator. [Release verification](PART_4E_VERIFICATION.md)

## Local processing and memory

On the long fixture, the original 0.20 standalone benchmark timed the strength insert and storage reread at 19.886 / 23.117 ms median / p90. The immediate 4C comparison was 21.144 / 23.918 ms and the 4D path took 7.673 / 11.406 ms, including an additional current-plan pointer read. SQL reads fell from 32 to 22, with 2,322 to 2,318 rows and the same two writes and seven bounded route-page reads. On the API 28 software emulator, the full snapshot within the 4D build took 4.379 / 4.878 seconds uncached and 1.429 / 1.551 seconds retained. All three fixture sizes produced equivalent states. This comparison isolates reuse and includes Android SQLite and coaching, while excluding view rendering and provider IPC.

One emulator process-memory comparison measured 88,483 and 94,851 KiB PSS, approximately 6.2 MiB higher with the bounded retained inputs. It does not establish a memory trend. The same setup timed out on both cold Activity Manager probes. Warm recreation window totals were 2,165 and 2,120 ms, and foreground return totals were 261 and 142 ms, once per build. Accessibility sampling was too slow to establish when a usable screen appeared. These observations cannot establish the physical latency budgets or a combined app speed multiplier. [Matched 4D results and limits](PART_4D_BENCHMARK_RESULTS.md)

The signed upgrade added a separate steady-state spot check on the same offline API 28 software emulator with 250 runs and 150 strength workouts. After one launch per version, three PSS samples on the same populated Today screen at roughly 60, 90 and 120 seconds were 47,236 / 46,329 / 46,321 KiB for 0.20 and 47,636 / 46,858 / 46,850 KiB for 0.21. The latter two readings stabilised about 529 KiB higher. This short idle check showed no sustained growth in either process. It covers a different workload from the 4D measurement and gives no conclusion about active-session memory, long-term retention or device startup. [Signed upgrade verification](PART_4E_VERIFICATION.md)
