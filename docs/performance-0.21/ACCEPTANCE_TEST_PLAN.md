# 0.21 performance acceptance plan

Part 4A records a baseline. The gates below apply only after the owner approves implementation. Keep the 0.20 source/artifact, deterministic fixture seed and tool versions for before/after runs. Use local benchmark instrumentation before the normal full release checks.

## Measurement protocol

Use a release-like build and identical datasets and configuration on each device. Warm up three times and take at least 15 screen/storage samples, with a longer provider run where practical. Record counts, median and nearest-rank p90, failed or cancelled attempts, device/OS/build, source permissions, number of change/read pages, cache state and whether data had already reached Health Connect. Publish individual samples or aggregate-only timings. A first-install migration is a separate baseline from process-cold on a current database. Record UI screen names and state milestones, never routes, health values, provider record IDs or tokens.

Time separately:

1. **Writer availability:** from saving the activity in the provider to its visibility in authorized Health Connect data. A late writer starts a separate interval.
2. **Provider processing:** cumulative elapsed time awaiting permissions, token, change, page and aggregate operations. Record optional body/route work independently.
3. **Application processing:** enqueue to provider-request start, mapping/reconciliation, transaction duration, snapshot rebuilding and publication. Preserve elapsed measurement across cancellation when possible.
4. **Presentation:** from sync committed or lifecycle/tap started to the first qualified visible frame. Define usable as meaningful cached data and relevant enabled actions. On Android include frame timing and separately log the time to the first drawn window. On iOS use equivalent native signposts.

Use platform startup metrics to distinguish time to initial display from time to
full display. Readiness must correspond to the app milestone, not the launch
animation or an empty shell. [Android launch timing](https://developer.android.com/topic/performance/vitals/launch-time) · [Macrobenchmark metrics](https://developer.android.com/topic/performance/benchmarking/macrobenchmark-metrics)

Use first-page content as the history landmark. Use a recognizable enabled action for Today, Running, Plan, Calendar, Progress, Strength, Gym Now and Settings. Include list paging and retained-route details separately. Time historical editor open, previous-set evidence, Save exercise, adding another, Finish workout and editing. Save reports both storage commit and updated history/PB evidence. Keep offline cold and warm startup separate from manual sync, location-permission results, update checks and background/foreground-only transitions.

## Approved provisional targets

| Metric | Conditions | Target / interpretation |
| --- | --- | --- |
| Incremental Health Connect refresh | Galaxy S24, data already visible to Health Connect, valid token and stable permissions, regular history, 0/1/10 new sessions in normal foreground access | p90 <5 s end to end. Report OS/provider contribution and app-controlled p90 separately. Treat <1 s app-controlled as a working budget, to confirm with physical measurements. |
| Large incremental and recovery | 50 new activities, throttled provider, history rescope, expired token or cold import | Report results by scenario. Cache usability and complete/correct recovery are required. Use progress and recent-first visibility. Set a wall-clock target after the S24 baseline. |
| Cached activity history | Ready app with regular and long history, Health Connect unavailable or deliberately delayed | p90 <1 s to visible real first-page records. Existing records remain accessible during sync. |
| Navigation | Warm, populated ordinary screen, no active transition or recording launch, all named screens | p90 <500 ms to usable destination. Report a per-screen distribution and separate initial open from revisit. |
| Warm startup / return | Process already retained, current schema, cached regular history, offline with provider unavailable and then delayed | p90 <1 s to usable cached screen. Cold startup is reported separately and must not regress against a matched baseline. |
| Gym save | Regular and long history with available disk, representative multi-exercise workout, no provider change | p90 <1 s from Finish workout to persisted confirmation. Report history/PB update latency separately. Save exercise remains draft-only. |
| Foreground discovery | Existing grant, one changed run already available in the provider, no manual refresh | Imported on qualifying app open/return without blocking navigation or repeating calls for each screen. Use a provider counter to prove request coalescing and absence of background polling. |

These are prospective budgets. The JVM storage times suggest the local path is optimizable and the page query is already cheap. Those data cannot establish the S24 end-to-end targets. Never exclude a time-consuming provider response from the end-to-end result. State types, fixture sizes and elapsed-time definitions must stay fixed when claiming an improvement.

## Deterministic test matrix

| Scenario | Required evidence |
| --- | --- |
| Initial 29/84-day authorized reads | Drain multiple pages and bind the new changes token before reading. Replay a racing insertion/edit from the captured token. Compare resulting source records with the baseline import. Keep old records outside proven coverage. |
| Changed and unchanged feed | Empty stable feed avoids window/route reads and row rewrites. Check exact counts for 1, 10 and 50 new runs. Replay returned pages and checkpoints twice and confirm identical final visible evidence. Verify calls when metrics are missing, results are paginated or permission is sparse. |
| Session/metric updates and deletions | Move a session and a metric across window boundaries. Test multiple overlaps and a foreign writer. Unknown metric deletes must safely repair or retain explicit pending work. External session deletions affect only their confirmed source. Test deleted canonical import, later reappearance, and unresolved/explicit choices. |
| Session ownership | Include native measured, partial and time-only runs, treadmill, files, manual records, the 1.5 km vs 5.1 km comparison, same-source duplicates and count-both. Assert no changes to notes, RPE, shoes, plans, recorded vs estimated bests, baseline timestamps or archived detail outside the intended evidence change. |
| Permissions / error recovery | Denied, partial grant, revoke on page N and before commit, restore permissions, token expiry, cancellation, transaction failure and restart. Keep last successful authorized state and do not advance on failed or superseded work. |
| Concurrency / UI | Resume while manual sync is running, rapid navigation, return twice, end recording or finish a gym workout during a slow fetch. Exactly one active fetch per scope. No stale snapshot can overwrite a newer commit. Local cached first page and saves remain usable. A body-read failure after a successful run import must still publish the committed run. |
| Upgrade and restore | 0.20 fixture upgrade, current backup round trip, older supported backup restore, repeated import after restore with stale/missing cursor. If schema changes become necessary, require additive migration and failure rollback probes. |
| iOS | Existing explicit HealthKit selections and visible-only semantics remain intact. Validate shared summary-only reads and snapshot invariants on iOS and verify with device/simulator profiles before making latency claims. |

## Part 4B deterministic boundary

Run `HealthConnectGatewayTest` with the local provider double and the shared SQLite
activity and backup contracts. Include initial pagination, empty and replayed
feeds, one/ten/fifty new workout events, old/new metric intervals, writer isolation,
unknown deletion, repair after history restoration and transaction/cancellation
recovery. Keep the user's observed 20–40 s separate from all simulated results.
See the [implementation record](PART_4B_IMPLEMENTATION.md) and [benchmark evidence](PART_4B_BENCHMARK_RESULTS.md).

## Physical verification

Use the Galaxy S24 / Android 17 with a test profile and synthetic or consenting test activities. Record Samsung Health and Health Connect versions, exercise/distance/HR/history grants, battery setting, foreground transitions, and evidence timestamps without exporting activity contents. Check newly saved, edited and deleted runs from Samsung Health, and a second writer if available. Repeat with no provider data, a delayed writer and partial grants. Compare the time from Health Connect visibility with the time from activity save. At least one Pixel or equivalent Android 14+ run and one legacy supported API exercise the compatibility layer. Physical iPhone performance and GPS reliability are separate checks.

## Owner foreground-discovery procedure for the eventual 0.21 build

1. Open Activity calendar → List with the existing grant and note the visible cached history.
2. Record and save a normal run in Samsung Health. Note when it becomes visible through Health Connect where observable. Record only synthetic or summary-level timings.
3. Open Race Day Dreams. Open a cached run while the check is active and verify the external run appears on its own once available.
4. Repeat with Race Day Dreams already open. Switch out to record and save, then return after Health Connect has received the activity. Verify source attribution and a single counted run if native evidence overlaps.
5. Repeat a foreground return with no new evidence. Verify the last check time and absence of a false import announcement. Use manual Check for new runs to exercise explicit refresh.
6. Keep writer publication, provider wait, local commit and visible updates separate. Record app, OS and provider versions. Physical GPS acceptance remains a separate procedure.

## Part 4D local verification

Compare with Part 4C using the same Part 4A fixture sizes. Collect one warm and one process-cold series with equivalent device configuration and independent first-window and first-usable milestones. Keep the synthetic storage and full snapshot probes separate from real rendered frames. Check cross-feature refreshes after edits, deletions, restored backups and date rollover, including identical history and date-sensitive coaching and strength outputs. Confirm unchanged provider checks still skip publication. The eventual release should repeat measured navigation, workout save and dashboard readiness with stable populations and use the provisional one-second dashboard budget. See the [matched local results](PART_4D_BENCHMARK_RESULTS.md).

## 0.21 Galaxy S24 upgrade and discovery

The signed 0.21 development build is published. The software verification and its limitations are recorded separately. [Download](https://github.com/mmwiza1/Race-day-dreams/releases/tag/development) · [Release verification](PART_4E_VERIFICATION.md)

1. Install the normal signed development update over 0.20. Keep the existing installation and note the app, Android, Samsung Health and Health Connect versions.
2. Open the app and check that running history, strength history and settings remain available. Record when a populated history and usable actions first appear.
3. Save a run in Samsung Health and note when Health Connect exposes it, where observable. Open or return to Race Day Dreams without manually refreshing. Note the first successful check and when the run appears. Verify the source and that overlapping observations count once where appropriate.
4. Return again with no new activity. Check the last activity-check time and absence of an import announcement. Navigate Today, Running, Progress, Strength and Calendar, and finish a representative gym workout.
5. Report screen landmarks, durations, provider availability and timestamps without attaching private health records. Separate writer publication delay, provider waiting and local presentation when observable. Keep physical GPS acceptance separate. Repeat on iPhone where appropriate for existing Apple import and review physical accessibility separately.
