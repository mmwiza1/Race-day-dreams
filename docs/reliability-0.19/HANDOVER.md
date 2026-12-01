# 0.19 running reliability handover

**Checkpoint:** Part 1A complete for independent source/design review. Implementation awaits owner approval.

- Repository [mmwiza1/Race-day-dreams](https://github.com/mmwiza1/Race-day-dreams). Dedicated integration branch `feature/0.19-running-reliability`, cut from `59c71874d92765ad922c49c3c8121490e22606d8`. The baseline rolling build is 0.18.0-test1 / 31 from that exact commit. [Verified main workflow](https://github.com/mmwiza1/Race-day-dreams/actions/runs/46594662099)
- The [research](PART_1A_GPS_RESEARCH.md) gives the Android and Apple source trace, exact upstream revisions, licence links and platform policy interpretation. The [technical design](PART_1A_TECHNICAL_DESIGN.md) gives the architecture, metric eligibility and implementation sequence. The [acceptance plan](GPS_ACCEPTANCE_TEST_PLAN.md) gives deterministic fixtures, hardware control and tolerances.

## Evidence to keep separate

1. **Confirmed source behaviour and historically replayed bug.** Receipt checks and a receipt-time loss barrier discard valid late contiguous observations. Issue #54's prior engine replay matched the approximate November 25 shortfall under a synthetic batch schedule. It does not explain where that incident's fixes were lost. Recreate only the original replay and new gap fixture when implementing.
2. **Strong incident evidence.** On 30 November, 32 callbacks and a 2,285-second gap with zero batching/late deliveries or reported staging failures describe starvation at the recorder boundary. Seven rejected jumps do not explain absent callbacks. No exact incident replay trace is available here. Battery Saver and exemption data were taken at export. System policy, Samsung controls, provider state and process/looper behaviour during the gap remain unresolved.
3. **Confirmed data-integrity gap.** Finishing on two points can persist significantly incomplete distance as normal activity evidence. Existing route/PB and workout gap safeguards do not provide a universal durable eligibility policy.
4. **Verified version comparison.** Named core paths and manifest match 0.17, while screen and diagnostic presentation and version metadata differ. No physical run or app test executed in 1A.

| Upstream | Reviewed revision | Reuse decision |
| --- | --- | --- |
| OpenTracks · Codeberg | `fa46ac6f3fc530e2155d0b8192a4ae8e70d81a3e` | Apache-2.0 code may be reviewable with notices. App-wide coupling makes direct adoption unsuitable. |
| FitoTrack · Codeberg | `b60eb9d56ca5c4570130f1b86891659b4a75f504` | GPLv3-or-later file notices. Patterns only. |
| OsmAnd · GitHub | `5bfbc7375d90f224c4f87099ba6bb23ad0286208` | Repository GPLv3 with exceptions. Patterns only. |
| GPSLogger · GitHub | `cac8114a1f2e23063daea39d847f7187190cfc85` | GPLv2. Patterns only. |

## Review decisions and next safe action

- Review A (native provider hardening) as the initial architecture. FLP with fallback adds a provider and dependency while leaving the known data-integrity bug and OEM uncertainty. Defer to a controlled trial if hardware evidence supports it. Full adoption of upstream recorders has licensing, portability and testing costs and conflicts with existing KMP and storage semantics.
- Approve the Part 1B boundary, the minimum quality eligibility guard before tester exposure, and provisional thresholds for physical calibration. Resolve any changes to acceptable metadata scope, time-only participant milestones and handling of manual versus reliable imported evidence before 1C. Extra permission requests, automatic restarts or GMS integration need a separately evidenced decision.
- Physical work is outstanding across locked S24 API 37 A–D, another Android family and native non-GMS where feasible, iPhone background and Low Power Mode, 2–4 hour energy, denied/changed permissions, ordinary termination and interrupted-prefix recovery. Owner-supplied redacted event timelines, if available, can narrow the incident cause before hardware reruns.
- **After explicit Part 1B approval:** fetch the existing integration branch and main. Check status, current source and whether requirements or baseline changed. Begin with shared replay tests for the Issue #54 batch failure and hard-boundary safety, then a fake platform provider and recording-time diagnostics at start/transition. Preserve native API 28 and existing service, make callback clocks and provider generations explicit, and prove transaction/recovery safety before exposing changed official totals. Keep early implementation behind an internal-only replay boundary if the quality gate is unfinished. Add targeted platform checks after source tests pass. Commit coherent checkpoints on this same branch. Resume with `Read CONTINUE_CODEX.md and continue from the current repo state`.
- Work in a single session under [AGENTS.md](../../AGENTS.md) and the [development workflow](../DEVELOPMENT_WORKFLOW.md). The Part 1A commit changes documentation only. Main, version, release assets and workflows remain as at the verified baseline.

## Independent review (Part 1A-R)

- [Independent review by Claude](PART_1A_INDEPENDENT_REVIEW_CLAUDE.md), 1 December 2026, of checkpoint
  `e48bcb43176c345786ab54cf9e7597feb1b20ddd`. Codex's Part 1A documents above are unchanged and remain
  the original record.
- **Decision: HOLD FOR EXPERIMENTAL EVIDENCE** on the Android provider architecture and the
  silence-triggered rebind. The upstream research was verified at the pinned revisions, with two
  amendments:
  - GPSLogger uses the direct battery-exemption request;
  - none of the reviewed recorders replays late batches.
- **Next recommended checkpoint (owner approval required):**
  - **E0:** obtain the full 30 November diagnostic JSON and the S24's Battery Saver location mode.
  - **E1:** run a short Battery Saver on/off locked-pocket matrix with the published 0.18 build.
  - **1B-0:** a small test-channel diagnostics build with a hidden native or platform-fused provider
    switch (no new dependency).
- **May proceed in parallel once approved (provider-independent):**
  - a pace plausibility guard;
  - wake-lock renewal before expiry;
  - ordering-based late admission with live-only freshness;
  - a minimal durable quality state with its eligibility gate.
- **Do not begin Part 1B provider policy until E1 and the E2 provider comparison are reviewed.**

## Part 1B implementation (Claude, 1 December 2026)

- The owner authorised Part 1B directly; the E0, E1 and E2 standalone experiments were superseded.
  Full record: [PART_1B_IMPLEMENTATION.md](PART_1B_IMPLEMENTATION.md).
- **Commits on this branch:** `3f3bab6c` (engine), `360d6106` (Android recording, readiness,
  diagnostics, safeguards), then the documentation commit.
- **Engine:**
  - observation-time evidence, with ordered late admission and no age limit;
  - late fixes never drive live state or auto-pause;
  - gaps are dated where evidence ended; the 15 s no-bridging rule is kept.
- **Android:**
  - GPS by default; a hidden platform fused provider for comparison (API 31+, no library);
  - a per-registration fence and provider events;
  - wake lock renewed before expiry;
  - an optional one-time battery-exemption request (a decline is remembered) and a Battery Saver
    warning;
  - device-state events, a bounded heartbeat and process-exit reasons.
- **Minimum safeguards:** partial runs (derived from samples) show no average pace, explain why, and
  are excluded from whole-run scoring and comparisons.
- **Correction to Part 1A-R:** the old exports have no checkpoint heartbeat; corrected in the review.
- **Not verified:**
  - physical GPS: run the S24 plan in section 9 first;
  - instrumented Android tests;
  - the iOS compile (macOS CI only).
- **Stop:** wait for owner review and explicit approval before Part 1C. Do not merge, bump the
  version or publish.

## Part 1C implementation (Claude, 1 December 2026)

- **Record:** [PART_1C_IMPLEMENTATION.md](PART_1C_IMPLEMENTATION.md).
- **Commits:** `9736e2f6` (implementation), `4ca50bf2` (instrumentation, iOS contract, wording),
  then the documentation commit.
- **Delivered:**
  - durable recording quality (Measured / Partial / Time only, plus Legacy) assessed once at finish
    on Android and in the shared (iOS) finalisation;
  - partial and time-only runs have no counted distance, so every distance consumer, and older app
    versions, treat it as unknown;
  - live coaching uses live distance only (no historical cues, no cursor jump);
  - a bounded finish flush and boundary;
  - a named pause-boundary rejection;
  - failed-registration cleanup and a notification during sustained loss;
  - explicit time-only saving;
  - incomplete runs never win duplicate selection by source priority.
- **Verified:**
  - shared JVM: 656 + 692 + 44 tests, plus the domain suites;
  - Android API 28 emulator: the targeted recording, storage, backup and live-run classes.
- **Pre-existing:** `RecordingAvailabilityTest` fails identically on the Part 1A baseline in this
  emulator (first-run page shown).
- **iOS and the focused Android gate:** verified in CI.
  - The first run (46674568745) exposed two test-only issues, fixed in `4c31465e`.
  - The re-run, [run 46678548517](https://github.com/mmwiza1/Race-day-dreams/actions/runs/46678548517),
    passed: Android shared and the emulator gate (including `RecordingAvailabilityTest`), and Apple
    shared Native tests, framework, simulator build and UI suite.
- **Test build:** no safe branch-signed delivery exists. The proposal (an owner-approved manual
  signing job producing a private artifact, version code 32) is in section 12 of the record. It
  needs owner approval.
- **Next:** the owner's normal S24 run (staged plan, section 11).
- **Stop.** Do not merge, bump the version or publish. Part 1D and Part 2 need explicit approval.

## Release 0.19.0-test1 (1 December 2026)

The owner withdrew Part 1D's separate signed-candidate plan; no signing workflow, environment or
distribution mechanism was added. Parts 1B and 1C were released through the existing pipeline.

- **Pull request:** [PR #58](https://github.com/mmwiza1/Race-day-dreams/pull/58).
  - Tested head `e3528094`. Ready-PR CI all green:
    - Android API 28, 35 and 36;
    - canonical screenshots;
    - formatting and guidance;
    - iOS shared tests with the UI suite, and the iOS device build.
  - CI's canonical screenshot commit `ecaaa4e8` changes only `docs/screenshots`.
  - Squash-merged as **`b3c13c32597c9cebb6a99f97462c13d9fd1c3d0e`**.
- **Main run:** [46705420221](https://github.com/mmwiza1/Race-day-dreams/actions/runs/46705420221)
  passed: the full Android matrix, Apple shared and device, and `publish-test-release`.
- **Published:** [development release](https://github.com/mmwiza1/Race-day-dreams/releases/tag/development):
  - APK: <https://github.com/mmwiza1/Race-day-dreams/releases/download/development/Race-Day-Dreams-0.19.0-test1.apk>;
  - SHA-256 `8e7726ba77f113aeda5e66525bcc94ae4bef2ccb67f92af4bcf245af00913e5a`. This matches the
    `.sha256` asset, the `latest-test` alias and the update manifest.
- **Verified (downloaded and checked here):**
  - **Signing:** `apksigner` reports one signer, `CN=Race Day Dreams`, certificate SHA-256
    `e7af758a…afd929d`, equal to `config/android-signing-certificate.sha256`.
  - **Identity:** `aapt` reports `org.racedaydreams` 0.19.0-test1 / 32, not debuggable.
  - **Update manifest:** versionCode 32, commit `b3c13c32`.
  - **Build info:** names the same commit and run.
- **Upgrade compatibility.** Checked on the local API 28 emulator with the existing
  `UpgradePathTest` seed and verify phases, and builds of main `59c71874` (0.18.0-test1 / 31) and
  the release source (0.19.0-test1 / 32) signed with the same throwaway key:
  - the seeded data (profile, plan, workout response, shoe, strength, running support,
    preferences) had an identical whole-database fingerprint after `adb install -r`;
  - Android refused the downgrade (`INSTALL_FAILED_VERSION_DOWNGRADE`).

  The release signing identity is unchanged, so the phone updates in place the same way.
- **Version codes:** 32 is now used; the next published build needs 33 or higher.
- **Outstanding:**
  - **Physical GPS acceptance:** the owner will check during normal running on the Galaxy S24
    (phone locked, Samsung Health alongside, Battery Saver off, exemption allowed, native GPS), then
    export diagnostics. This is stated in the release notes.
  - **Restore into 0.18:** restoring a 0.19 backup into 0.18 may let 0.18 derive rolling efforts
    from partial-run samples. Kept for the final release review.
- **Stop:** do not start Part 2 without explicit approval.
