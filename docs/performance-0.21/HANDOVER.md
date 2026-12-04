# 0.21 performance handover

## Part 4E — released and verified

- `0.21.0-test1 / 34` was signed and published on the [rolling development channel](https://github.com/mmwiza1/Race-day-dreams/releases/tag/development). [PR #60](https://github.com/mmwiza1/Race-day-dreams/pull/60) exact verified head `f085fd63f197a23c86545df84c7599566259a2c1` was squash-merged as `28a75779f7be9ee67a305a52d5e372171216d79a`. The trees are identical. Android API 28/35/36 and Apple checks passed before and after the merge. [Main verification and publication](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47378463201)
- The [release verification](PART_4E_VERIFICATION.md) records public artifact checksums, signing, the update manifest and the focused visual checks. See [consolidated results](CONSOLIDATED_PERFORMANCE_RESULTS.md) for measurement boundaries and [the owner procedure](ACCEPTANCE_TEST_PLAN.md#021-galaxy-s24-upgrade-and-discovery) for remaining hardware measurements. This publication record is on the retained `feature/0.21-performance` branch to keep the released main revision unchanged.
- Stop after Part 4E. Physical Galaxy S24 discovery and latency, physical iPhone, accessibility and GPS acceptance remain open. No 0.22 changes are authorised.

## Part 4D — local application performance

- Continue on `feature/0.21-performance` and [draft PR #60](https://github.com/mmwiza1/Race-day-dreams/pull/60) from accepted Part 4C `647f5e2c420dd13ac7b631484efa0f40d5e1113e`. Read the [implementation](PART_4D_IMPLEMENTATION.md) and [benchmarks](PART_4D_BENCHMARK_RESULTS.md).
- Implementation checkpoint `ef715a1540ff3d5f45fedf741e0c070f0c73de65`. The snapshot uses bounded exact-row decode reuse and an indexed count query for recent coaching detail. The representative long final-save storage subset fell from 21.144 to 7.673 ms median, while retaining the same writes and recent route-page reads.
- Check the current [draft workflow results](https://github.com/mmwiza1/Race-day-dreams/pull/60/checks). Physical latency and the full release matrix remain open. Part 4E requires owner approval.

## Part 4C — cached startup and foreground discovery

- The owner approved Part 4B at `aa9fdb0af0cd276a3d1597568a26a6c100febd2c`. Use the same branch and [draft PR #60](https://github.com/mmwiza1/Race-day-dreams/pull/60).
- [Implementation](PART_4C_IMPLEMENTATION.md) records the local snapshot and permission/commit separation. [Verification](PART_4C_VERIFICATION.md) records 44 passing API 28 tests, the controlled 5-second and 30-second samples, and four inspected calendar captures. The tested implementation ends at `fcfb7c68a7ba049955aff0653e29e2b0ea5bb5dc`. Verify the draft Android and Apple results for the current PR head in [PR checks](https://github.com/mmwiza1/Race-day-dreams/pull/60/checks).
- The owner accepted this checkpoint and approved Part 4D. Galaxy S24 writer availability and hardware p90 remain separate acceptance measurements.

## Part 4B — incremental Health Connect sync

- Continue on `feature/0.21-performance`. Part 4A was approved at
  `41507408e368645332d399c9e410a863698b76e9`. The current published
  build remains 0.20.0-test1 / 33 at `e1f8a020b4a35f1ab7935ed9cbbc6cfcfd362406`.
- The core implementation is in the Android gateway and existing repository
  transaction. It uses a single provider-only projection, changes-feed paging
  with exact-window aggregations, positive deletion authority and durable repair
  state. The shared projection also serves explicitly selected HealthKit reads.
- Read the [implementation and limitations](PART_4B_IMPLEMENTATION.md),
  [matched benchmarks](PART_4B_BENCHMARK_RESULTS.md) and
  [acceptance plan](ACCEPTANCE_TEST_PLAN.md). The long fixture's unchanged
  refresh reads 201 rows in two queries and writes only the checkpoint.
- Part 4B was approved for continuation into Part 4C.
- The implementation commit is `f25a57d29ab5e058731575ba547bee4768d6fed6`.
  The follow-up records the final local verification. Use the
  [0.21 integration PR](https://github.com/mmwiza1/Race-day-dreams/pulls?q=is%3Apr+head%3Afeature%2F0.21-performance)
  and its checks for the verified GitHub head. Physical Samsung Health writer
  visibility, real provider latency and the approved provisional budgets remain
  acceptance measurements for 4C–4E. Keep physical GPS checks separate.

## Part 4A investigation record

- Repository `mmwiza1/Race-day-dreams`. Continue on `feature/0.21-performance`, based on published `e1f8a020b4a35f1ab7935ed9cbbc6cfcfd362406` (0.20.0-test1 / 33). Target 0.21.0-test1 / 34 is provisional.
- The release baseline, owner issue, prior audits and Health Connect/HealthKit paths were inspected. The investigation found an unconditional recent-window scan and aggregate fanout, two route-hydrating local reads, and onboarding-only automatic provider refresh.
- Read [findings](PART_4A_INVESTIGATION.md), [baseline and fixture commands](PERFORMANCE_BASELINE.md), [synchronisation proposal](SYNC_TECHNICAL_DESIGN.md) and [acceptance plan](ACCEPTANCE_TEST_PLAN.md). Exact upstream revisions and licences are in the proposal.
- The benchmark is opt-in and uses synthesized data and existing production codecs/repositories. Neither Galaxy S24 latency, Samsung Health publication timing nor iOS timing was measured.
- Local verification passed both benchmark suites, 38 focused activity/coaching/HealthKit storage tests, 78 schema tests, the shared migration boundary check and formatter validation of the benchmark. A signed API 28 software-emulator run supplied launch diagnostics, not hardware acceptance.
- The owner approved positive-only deletion, durable conservative repairs, the 4C foreground design and provisional budgets. Keep 0.20 physical GPS acceptance separate.
- Working copies can encounter a full workspace overlay. Check both workspace and temporary storage before creating a worktree or compiling. The checkout and generated SQLite fixtures used temporary storage. GitHub is the durable handover.
