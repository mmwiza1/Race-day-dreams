# 0.21 Part 4E release verification

Release integration for `0.21.0-test1 / 34` on [PR #60](https://github.com/mmwiza1/Race-day-dreams/pull/60). The accepted implementation is `670a841689e0e3c60aea61b2e951220336381180`. The live rolling update manifest and `main` agreed on 0.20.0-test1 / 33 at `e1f8a020b4a35f1ab7935ed9cbbc6cfcfd362406`. No 0.21 assets were present at integration start.

## Release checks

Use the [PR checks](https://github.com/mmwiza1/Race-day-dreams/pull/60/checks) for the exact tested head. Verify the canonical API 35 screenshot commit against its source fingerprint and run the complete release gate before merging. The standard API 35 upgrade test seeds representative data and verifies it after a same-key in-place upgrade, including rejection of a different signing key and downgrade. That fixture uses throwaway keys. The exact signed 0.20-to-0.21 install is verified separately once the release APK exists.

## Invariants and limitations

The final release checks cover stable-token zero scans, aggregates, route hydration and activity writes, and the 1/10/50 exact-window aggregation cases. Focused API 28 benchmark instrumentation on the accepted code covered delayed-provider local saves, coherent publication after body failure, all three full snapshot fixtures, bounded cache reuse and date rollover. Existing migration, backup, recording quality, duplicate evidence, coaching simulations and historical Strength tests remain in the release gate. [Consolidated measurements](CONSOLIDATED_PERFORMANCE_RESULTS.md)

The release retains the documented deletion limits. A withdrawal missed without a valid cursor can leave provider evidence until positive confirmation arrives. A duplicate decision can be unrecoverable when every observation holding it has disappeared. The accepted emulator memory observation was about 6.2 MiB higher, with inconclusive cold startup and usable navigation. Physical latency, accessibility, iPhone and GPS acceptance remain open. [Owner acceptance procedure](ACCEPTANCE_TEST_PLAN.md)
