# Continue: post-0.26 product assurance audit

Read this first to resume the audit without the original conversation.

## Fixed parameters

- **Scope:** investigation and reporting only. No production code changes, no fixes, no 0.27, no merge, no version change, no release, no comprehensive CI, no parallel agents. Push checkpoints with `[skip ci]`.
- **Baseline:** published 0.26.0-test1 / 39, production source `3ac6a252`, main `17f1f880` at the start.
- **Branch:** `audit/post-0.26-product-assurance`. One draft PR (see the PR list for the branch).
- **Documents:** `docs/post-0.26-product-assurance/` (the required file list is in AUDIT_SCOPE_AND_METHODOLOGY.md and in the owner prompt). Journeys live in `user-journeys/`.
- **Audit tests:** only in `audit` test packages (for example `sharedDomain/src/jvmTest/kotlin/org/racedaydreams/audit/`). They are never packaged.

## Checkpoints

| Checkpoint | Content | State |
|---|---|---|
| A1 | Baseline, previous findings, feature inventory | **Done** |
| A2 | Running, strength, bouldering, hybrid, catalogue | Next |
| A3 | Analytics, persistence, integrations, performance, security | Pending |
| A4 | UI/UX, accessibility, parity, architecture, CI | Pending |
| A5 | Nine journeys | Pending |
| A6 | Findings register (md + csv), scorecards, remediation plan, owner acceptance, executive summary; finalise inventory outcomes | Pending |

## A1 evidence

The baseline suites ran on the published source (local Gradle, exit 0):

| Suite | Tests | Failures |
|---|---|---|
| sharedDomain jvmTest | 893 | 0 |
| sharedStorage | 712 | 0 |
| sharedHealth | 26 | 0 |
| sharedUi testDebugUnitTest | 64 | 0 |

All 48 retained Java suites passed, for example Coaching 29,763 checks and GpsReliability 46,316.

Other A1 results:
- **Inventory:** 89 features (FEATURE_INVENTORY.md). Outcomes are *planned* until A6.
- **Previous findings disposition:** PREVIOUS_FINDINGS_DISPOSITION.md. No regressions. F24-14 and H22-07 are still present. F24-35 and F24-34 are resolved, so `docs/PLATFORM_PARITY.md` is stale.

## Candidate findings to write up (with evidence) in A2 or later

- Only one race goal is supported (`race_goal` table and `UserProfile.raceGoal`). Feature gap, relevant to R2.
- Bouldering has no effect on recovery, run coaching, strength generation, Calendar or Home. It is reachable only through Strength links, and its Progress tab appears only once a session exists. Feature gap and discoverability.
- Climbing has no problem or project identity across sessions. Feature gap, relevant to B3.
- "Flash" means first attempt *of this session*, not first ever. Terminology.
- H22-07: iOS cannot save a time-only interrupted recording. Parity.
- F24-14: e1RM is not continuous on the visible twins.
- `docs/PLATFORM_PARITY.md` is stale, and the F26-17 ID is reused. Documentation.

## Environment limits

- No KVM, so no emulator.
- No Xcode or simulator.
- No physical devices.
- No provider access.

UI evidence is the CI screenshots and instrumentation on `16c4ed25` and `3ac6a252`.

## Next actions

Start A2. Write audit tests under `sharedDomain/src/jvmTest/kotlin/org/racedaydreams/audit/`:
- running plans and adaptation, using `AdaptiveSimulation` from `commonTest` coaching;
- strength durations at 20/30/45/60/75 minutes across equipment sets;
- climbing analytics;
- a hybrid recovery probe;
- a 382-entry catalogue sweep.

Then write RUNNING_AUDIT, STRENGTH_AUDIT, BOULDERING_AUDIT, HYBRID_TRAINING_AUDIT and FUNCTIONAL_AUDIT.
