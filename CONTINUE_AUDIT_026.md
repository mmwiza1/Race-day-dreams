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
| A2 | Running, strength, bouldering, hybrid, catalogue | **Done** (`5e93ee18`) |
| A3 | Analytics, persistence, integrations, performance, security | **Done** (this commit) |
| A4 | UI/UX, accessibility, parity, architecture, CI | **Done** |
| A5 | Nine journeys | Next |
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

## A2 and A3 evidence

- **A2:** STRENGTH_AUDIT, RUNNING_AUDIT, BOULDERING_AUDIT, HYBRID_TRAINING_AUDIT, with `evidence/*.tsv` from the `Audit026*` tests in `sharedDomain/src/jvmTest/kotlin/org/racedaydreams/audit/`.
- **A3:** ANALYTICS_AND_DATA_INTEGRITY, PERFORMANCE_AUDIT, SECURITY_AND_PRIVACY_AUDIT. New tests:
  - `Audit026AnalyticsFixtureTest`: hand-calculated values agree across Today, Strength and Progress.
  - `Audit026PerformanceTest`: desktop timings at five fixture sizes.
  - `sharedStorage/.../storage/audit/Audit026BackupFuzzTest`: 600 corrupted restores, none changed data.
  - Re-runs of `DashboardHistoryPerformanceTest` and `Part4aStorageBenchmarkTest` (`RDD_PART4A_BENCHMARK=1`).
  - Output is in `evidence/`.
- **A3 result:** no performance regression, no confirmed vulnerability, no High data-integrity defect.

## Draft findings so far (final records are written in A6)

| ID | Title | Class | Severity |
|---|---|---|---|
| PA26-001 | Gym Now preview shows the requested length, not the estimate | Confirmed defect | Medium |
| PA26-002 | Generated sessions fall short of the requested length because of the set and exercise caps; no Gym Now note; the programme note blames equipment | Coaching correctness / communication | Medium |
| PA26-003 | Q-Rope and rower chips have no effect in Gym Now and no explanation | UI/UX friction | Medium |
| PA26-004 | The bodyweight upper-body and arms pool is very small | Coaching limitation | Low (overlaps F25-27) |
| PA26-005 | H22-07: iOS cannot recover a time-only interrupted recording | Platform parity gap | Medium |
| PA26-006 | F24-14: e1RM is not continuous between hidden and visible twins | Confirmed defect | Low |
| PA26-007 | Only one race goal is supported | Feature gap | Medium |
| PA26-008 | Bouldering is not integrated with recovery, Calendar or Home | Feature gap | Medium |
| PA26-009 | Bouldering discoverability | UI/UX friction | Medium |
| PA26-010 | No climbing project identity; "flash" is per session | Feature gap / terminology | Low |
| PA26-011 | A 3-day 10K plan for an experienced runner concentrates 54–70 % of the week in the long run | Coaching policy | Low |
| PA26-012 | A 5-day intermediate half marathon has no quality sessions while the 3-day plan has tempo | Coaching correctness | Low |
| PA26-013 | `docs/PLATFORM_PARITY.md` is stale | Documentation | Low |
| PA26-014 | The F26-17 ID was reused for two meanings | Documentation | Low |
| PA26-015 | Backup has no integrity check; a renamed optional key is silently dropped | Data integrity | Low |
| PA26-016 | Android complete backup sits on "Record a run", not Settings; iOS has it in Settings | UI/UX / parity | Low |
| PA26-017 | Implausible imported summaries still count in weekly distance (H22-09) | Unverified concern | Low |
| PA26-018 | Android-only parallel implementations (Java gym execution persistence; past-workout log form) | Technical debt | Medium |
| PA26-019 | iOS past-workout log cannot mark drop sets and lacks the prefill actions | Platform parity gap | Medium |
| PA26-020 | Two similar prefill actions on the Android past-workout log | UI/UX friction | Low |
| PA26-021 | Release version hard-coded in CI artifact names | Technical debt | Low |
| PA26-022 | CI dependency downloads hit HTTP 429; zero-job red PR runs | Release infrastructure | Low |
| PA26-023 | Android-only: run adjustment proposals, durability card, Health Intelligence, writing runs to the health store | Platform parity gap | Medium |
| PA26-024 | Planned-run preparation panel test coverage depends on the calendar date | Test coverage gap | Low |

## A4 evidence

- UI_UX_AND_ACCESSIBILITY_AUDIT: 25 of 533 CI screenshots inspected as contact sheets, plus source accessibility checks.
- PLATFORM_PARITY_MATRIX: 47 rows re-derived from the Android routes, `IosRoute.kt` and `IosScreens.kt`.
- ARCHITECTURE_AND_CI_AUDIT: module sizes, parallel implementations, workflows, run history.

## Next actions

A5: the nine journeys (R1–R3, S1–S3, B1–B3) plus cross-journey failure scenarios. Use production domain and persistence paths with deterministic dates:

- `AdaptiveSimulation` (commonTest `org.racedaydreams.domain.coaching`) for running;
- `GymProgrammeGenerator`, `GymNowWorkouts`, `StrengthPreparation`, `StrengthAnalyticsEngine` and the storage repositories for strength;
- `ClimbingAnalytics`, the climbing storage and the backup round trip for bouldering.

Classify every step (UI-CI / Domain / Persistence / Source / Simulated / Not executable). Then A6.
