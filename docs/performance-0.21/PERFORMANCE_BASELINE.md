# Performance baseline — 0.20.0-test1

Source `e1f8a020b4a35f1ab7935ed9cbbc6cfcfd362406`. The Galaxy S24's reported 20–40 s remains a user observation. The tests below used only synthetic records, and no owner health data or route was accessed.

## Workloads and method

| Fixture | Training span | Activity rows | Strength sessions | Imported rows across history | Imported rows inside 84 days | Normalized route points |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Small | 91 days | 30 | 30 | 6 | 6 | 2,080 |
| Regular | 548 days | 250 | 150 | 50 | 8 | 17,440 |
| Long-term | 1,826 days | 1,000 | 500 | 200 | 10 | 69,800 |

Rows include synthetic native, manual and imported runs, mirrored sessions, an explicit duplicate choice, partial GPS evidence, HR samples, annotations, a default shoe, a plan and an optional adjustment. Strength fixtures cover multiple modalities. Synthetic route points are sampled every 15 s with 80 or 120 points per native run, so raw detail is deliberately lighter than a five-year history with one-second observations. The first-run comparison fixture is a limited-window import into an already populated native/mixed history.

Reproduce with the repository JDK/Gradle setup. By default the fixture deletes its temporary databases. Pass the optional output variable with a **new** directory to save the fixture SQLite files for manual emulator use.

```bash
RDD_PART4A_BENCHMARK=1 \
  ./gradlew :sharedStorage:jvmTest --tests '*Part4aStorageBenchmarkTest'
./gradlew :sharedDomain:jvmTest --tests '*DashboardHistoryPerformanceTest'
```

JDK 17, Linux x86-64 managed compute on an AMD EPYC 9V74 host. The JVM test uses the repository's Xerial SQLite JDBC fixture and a real temporary file. Three warm-up calls and 15 timed samples per operation, median and nearest-rank p90. Pages and JIT may be warm. Timings have no automated threshold. Queries and returned rows are counted at the test `SqlDatabase` interface. Write calls exclude transaction-control statements. Query timings include JDBC row materialization and exclude repository JSON decoding. The Android Java SQLite adapter has an analogous shape, with different driver, annotation and hydration costs. These measurements are for the shared storage baseline, not timed Android adapter internals or whole-screen latency. [Benchmark fixture](../../sharedStorage/src/jvmTest/kotlin/org/racedaydreams/storage/Part4aStorageBenchmarkTest.kt)

## Measured storage baseline

Each cell is **median / p90 in ms**, with 15 samples. Import rows measure staged local work only. They perform the gateway's existing all-activity read and policy's second read, reconcile and commit using real codecs and SQLite. Provider responses, actual token I/O, body measurements, full post-refresh projection and UI frames are outside these timings. The strength save-plus-read measurement includes activity, strength, and plan storage reads but excludes render and PB presentation.

| Operation | Small | Regular | Long-term |
| --- | ---: | ---: | ---: |
| Read 30 history summaries | 1.988 / 2.478 | 0.438 / 0.529 | 0.247 / 0.305 |
| Activity portion of coaching snapshot | 22.620 / 32.677 | 5.138 / 8.414 | 11.820 / 14.496 |
| One all-activity read with routes | 18.099 / 28.872 | 71.546 / 79.151 | 289.029 / 319.338 |
| Read plan pointer and versions | 0.947 / 1.278 | 0.360 / 0.402 | 0.181 / 0.321 |
| Read all historical strength workouts | 2.889 / 3.414 | 5.121 / 5.508 | 8.560 / 10.286 |
| Read history and find previous exercise | 2.923 / 3.044 | 4.438 / 4.579 | 8.302 / 9.983 |
| Insert workout | 0.207 / 0.383 | 0.201 / 0.251 | 0.107 / 0.237 |
| Edit workout | 0.235 / 0.334 | 0.151 / 0.232 | 0.093 / 0.306 |
| Insert and read snapshot storage subset | 9.158 / 10.996 | 12.071 / 13.537 | 19.886 / 23.117 |
| Initial import, local staging and commit | 27.071 / 78.792 | 128.193 / 147.678 | 567.091 / 594.352 |
| Unchanged refresh, local work | 18.361 / 30.346 | 133.481 / 158.575 | 567.041 / 642.600 |
| 1 new run, local work | 18.877 / 22.818 | 126.770 / 130.769 | 612.328 / 674.649 |
| 10 new runs, local work | 18.251 / 19.523 | 127.534 / 142.558 | 563.205 / 626.571 |
| 50 new runs, local work | 19.760 / 28.768 | 136.709 / 144.331 | 555.214 / 577.370 |

| Long-term operation | Query calls | Write calls | Rows returned | Query median ms |
| --- | ---: | ---: | ---: | ---: |
| Read 30 history summaries | 1 | 0 | 30 | 0.077 |
| Activity portion of coaching snapshot | 27 | 0 | 1819 | 3.714 |
| One all-activity read with routes | 1201 | 0 | 71400 | 87.028 |
| Read all historical strength workouts | 1 | 0 | 500 | 0.938 |
| Insert workout | 3 | 2 | 1 | 0.018 |
| Insert and read snapshot storage subset | 32 | 2 | 2322 | 4.988 |
| Initial import, local staging and commit | 2422 | 31 | 142790 | 171.592 |
| Unchanged refresh, local work | 2422 | 31 | 142820 | 169.999 |
| 1 new run, local work | 2424 | 34 | 142821 | 188.260 |
| 10 new runs, local work | 2442 | 61 | 142830 | 172.538 |
| 50 new runs, local work | 2522 | 181 | 142870 | 166.945 |

The two full activity reads alone materialize 139,600 route-point rows in the
long fixture. That work is unrelated to provider identity reconciliation and
can be eliminated with a summary/identity-only input. The calibrated impact
on Android still needs device measurement.

The activity-page plan uses `activities_history_order` and indexed annotation/response joins, and returned 30 rows at every size. With SQLite 3.53.1 on the long fixture, the page after row 500 still shows an ordered index scan for the cursor's OR predicate. The activity-ID session lookup and the session side of the point count both scan `recording_sessions`. The point count then uses the point primary-key index, and the ordered strength scan uses a temporary B-tree. Query plans do not establish that new indexes are needed. Eliminating all-history route reads on refresh addresses more measured work than tuning the page query.

Existing `DashboardHistoryPerformanceTest` passed its correctness comparison. The current one-year dashboard projection measured median **1.5, 3.5 and 2.9 ms** on 408, 1,140 and 1,872 list entries respectively, after two warm-ups and five samples. It uses its own duplicates fixture and times only Kotlin calculations. No p90 or frame judgement follows from that suite.

## Health Connect traffic reconstructed from source

Let **P** be exercise read pages, **C** be change pages, **H** eligible sessions mapped (unique ID, permitted aggregates, including eligible older repairs) and **T** token acquisitions. Gateway calls on the successful path are **2 permission reads + P + C + H + T**, excluding availability, UI permission reads and optional body sync. On an ordinary initial import, **C=0, T=1**. On a valid unchanged refresh, **C≥1, P≥1 and H is still the number of eligible recent runs**. With neither distance nor HR access the aggregate term is zero. Expiry can add a failed/expired change page, token acquisition and the full authorized repair. Exercise pages can include unrelated sessions. An edited metric may increase **H** even when there is no exercise upsert. The formula is a code trace, not instrumented provider latency or an API 37 measurement.

| Example gateway workload | Initial call count | Unchanged call count | +1 / +10 / +50 independent recent runs |
| --- | ---: | ---: | ---: |
| Small, 6 eligible recent runs, one exercise page | 10 | 10 | 11 / 20 / 60 |
| Regular, 8 eligible recent runs, one exercise page | 12 | 12 | 13 / 22 / 62 |
| Long-term, 10 eligible recent runs, one exercise page | 14 | 14 | 15 / 24 / 64 |
| Recovery stress illustration, 1,000 eligible runs on two 500-record pages | 1,005 | 1,005 if the same window is read and the feed fits one page | Depends on exercise and changes page counts |

The final row illustrates a larger authorized workload. It does not imply that ordinary refresh reads five years of exercise sessions. If each serial aggregate took 50 ms, 10 would contribute 0.5 s and 400 would contribute 20 s before other work. These are sensitivity examples, not observed provider latencies. Actual Samsung Health publication delay, changes-page count, per-call IPC cost and end-to-end cached frame timing remain separate measurements.

## Android window-launch diagnostic

The exact published non-debuggable 0.20 APK (version code 33) ran with the above
synthetic SQLite copies on a disposable Android 9 / API 28 x86_64 software emulator.
No KVM acceleration or usable Health Connect provider was available for this probe.
Network was disabled. After one unmeasured launch per fixture, three samples per
mode used the Activity Manager's `am start -W` reported `TotalTime`. Cold means
force-stopped process on the installed database. Warm recreation used
`am start -W -f 0x10008000` with matching app PIDs before and after. Foreground
return used Home followed by `am start -W` and brought the existing task forward.
All starts used the published app's `org.racedaydreams/.coach.CoachActivity`.

| Fixture | Cold median [min–max] | Warm recreation median [min–max] | Existing task foreground median [min–max] |
| --- | ---: | ---: | ---: |
| Small | 5,610 [5,385–5,944] ms | 9,411 [2,903–9,551] ms | 6,819 [58–7,074] ms |
| Regular | 5,416 [5,092–6,356] ms | 1,600 [1,354–1,620] ms | 1,426 [1,017–1,474] ms |
| Long-term | 5,689 [4,594–6,668] ms | 2,151 [1,793–2,187] ms | 1,219 [1,180–1,536] ms |

These are Activity Manager wait times, not time to a usable view. Accessibility
inspection caught the initial loading view on the regular and long fixtures
even after the launch returned. A later read showed the fully populated Today
screen. Intermittent Android UI-automation readiness and host emulation make
these diagnostic timings unsuitable as a hardware target or an indication of
size-related startup scaling. With three samples per mode the report gives a
range and no upper percentile. Device first-usable milestones, UI navigation
latency against the 500 ms budget, end-to-end strength saves and provider
latency remain unverified.

A long-fixture navigation smoke reached Today, Run now, Plan, Calendar list,
populated Progress, Gym Now and Settings. The first accessibility sample of
Strength was empty. A later sample on that screen exposed the Gym Now control.
After resetting app `gfxinfo` before each tap, Run now, Plan, Calendar, Progress
and Strength produced four or five frames per sample, all flagged janky.
Reported median frame times ranged from 1,000 to 4,950 ms on the software
emulator. These short renderer samples establish that this setup cannot
discriminate a 500 ms navigation target. They are separate from time to a
specific usable screen. No live recording or health permission request was
initiated.

For reproduction, export fixtures using `RDD_PART4A_FIXTURES`, install the
matching published APK on a disposable test emulator, and use the app's SQLite
database name `racedaydreams.db` with its sandbox ownership and SELinux context.
Load each fixture with the process stopped. Never replace a user's real database
with a test fixture. Verify a real rendered landmark separately after the
Activity Manager command returns. For physical comparison, measure local
readiness and first useful frames directly using the [acceptance plan](ACCEPTANCE_TEST_PLAN.md).
