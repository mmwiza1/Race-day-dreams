# 0.22 hardening handover

- **0.22.0-test1 / 35 is published (Part 5E).** Read the [5E release record](PART_5E_RELEASE.md).
  - **Main:** `ebd2226383d1086b8bb7d4b526ca162c90ec3592`. PR #62 was merged as `5f00d6ab`, then PR #63, a test-only fix, merged as `ebd22263`.
  - **Release run:** [47721663844](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47721663844), attempt 3.
  - **APK:** signed, 22,912,796 bytes, SHA-256 `c1f229158652d5ad7eddf405cf3f3c07ce0eb4337b6b29656038e7b32e61ba89`, certificate pin unchanged. This is 54.53% smaller than 0.21.
  - **Signed upgrade:** published 0.21 → published 0.22 preserved all data on the API 28 emulator.
  - **Open:** physical-device acceptance (owner tasks in the record).
  - **Next:** 0.23 (iOS reminder-tap routing) is not started and needs owner approval. Issue #61 is planned for 0.24.
- Everything below is the history of Parts 5A–5D.

- Repository `mmwiza1/Race-day-dreams`. Integration branch `feature/0.22-hardening`, based on verified main `28a75779f7be9ee67a305a52d5e372171216d79a`. Published build is 0.21.0-test1 / 34. Proposed 0.22.0-test1 / 35 stays provisional until 5E. The Part 5A checkpoint was `6b4ec8526a0f9d864d0cf820671ad8b694177f7f`.
- Part 5B is on [draft PR #62](https://github.com/mmwiza1/Race-day-dreams/pull/62). Read the [implementation record](PART_5B_IMPLEMENTATION.md) for reproduction and exact verification. H22-01, H22-03 and H22-04 are implemented. The Apple SQLite cancellation probe is test-only and does not by itself establish an active-recorder defect.
- Part 5B is complete for owner review. The [focused Android and Apple gates](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47630186580) passed on `17858263d2d307d6a7219652ffd887847d72f39d`. The [formatting retry](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47630186480/job/146023336667) passed on the same head. The follow-up handover commit changes only documentation and review images.
- Start with the [investigation](PART_5A_INVESTIGATION.md), [historical matrix](AUDIT_RECONCILIATION_MATRIX.md), [register](FINDINGS_REGISTER.md), [artifact and dependency baseline](APK_SIZE_AND_DEPENDENCY_BASELINE.md), [remediation plan](REMEDIATION_PLAN.md) and [acceptance plan](ACCEPTANCE_TEST_PLAN.md). See the [0.21 final handover](https://github.com/mmwiza1/Race-day-dreams/blob/0d081a1ebf3d422282e75d0c760f344ca4fd9ff2/docs/performance-0.21/HANDOVER.md) for previous release verification and accepted provider limitations.
- Version metadata, database schema, packaging, workflows and the rolling release remain unchanged. Continue approved development on the same branch and draft PR.
- Part 5C is complete for owner review. Read the [5C record](PART_5C_IMPLEMENTATION.md). H22-02 reminder routing and the update-notification crash are corrected and tested at the real notification boundary (API 28 locally, API 35 in [CI](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47649776028) on `b0a1b624437f8c6211cb2a2a8fc475ebd31ee0b1`). H22-06 was not reproduced through a supported iOS lifecycle; there is no Apple production change. H22-05 stays partially verified. The only workflow edit lists the two new test classes in the draft gate.
- Part 5D is complete for owner review. Read the [5D record](PART_5D_IMPLEMENTATION.md) and [APK optimisation results](APK_OPTIMISATION_RESULTS.md).
  - **R8 and resource shrinking are retained:** the release APK is 22,865,325 bytes, against 50,359,252 for the matched unoptimised build (−54.60%).
  - **Guava** resolves to 33.7.2-android.
  - **Preview tooling** is debug-only.
  - **Optimised-build verification:** the focused instrumented classes passed at API 28, 35 and 36 on `7d75725c`, through the manual `optimised_android` dispatch.
  - **Upgrade:** a test-signed in-place upgrade from the 0.21 source kept an identical data fingerprint.
  - **Navigation-graph race:** the optimised runs exposed one in the 5C notification routing, now corrected.
  - **Open:** the authentic signed upgrade and the optional release-gate optimised job (needs owner approval) remain for 5E.
- After the owner approves 5D, fetch the branch and main, then start 5E (final verification and publication). Preserve the recorded-date, treadmill and reminder/update routing contracts, 0.19 recording, 0.20 coaching/Strength and 0.21 provider/cache contracts. Keep H22-07 and H22-09 deferred. Stop for owner review after 5D.
- Physical S24, iPhone, accessibility, GPS and battery checks remain open. No new health permissions, provider polling, GPS architecture, database replacement or unrelated design work. Do not bump version, merge or publish in this checkpoint.
