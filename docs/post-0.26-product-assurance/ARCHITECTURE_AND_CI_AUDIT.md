# Architecture, maintainability and CI audit (checkpoint A4)

**Method:** source inspection of the published 0.26 tree (`3ac6a252`), the workflow files, the GitHub Actions run history (via the REST API, read-only) and the 0.24–0.26 release evidence. **No CI was triggered and no CI configuration was changed.**

## 1. Architecture

### 1.1 Module structure and size

| Module | Role | Size (lines) |
|---|---|---|
| `sharedDomain` (KMP, commonMain) | Coaching, analytics, catalogue, preparation, policies | 62,863 |
| `sharedStorage` (KMP) | SQLite schema v20, repositories, backup | 17,486 |
| `sharedHealth` (KMP) | Health import policy | 443 |
| `sharedUi` commonMain | Shared Compose screens | 36,937 |
| `sharedUi` iosMain | iOS host, routes, platform services | 9,427 |
| `app` (Android) | Android host, platform services, **plus Android-only screens and 48 Java files** | 28,746 |
| `domain` | Wrapper only (`api project(':sharedDomain')`) that runs the retained Java test suites; no production source | 0 |

The dependency direction is clean: `app → sharedUi → sharedStorage/sharedHealth → sharedDomain`. No upward dependency was found. Business rules live in `sharedDomain`. The analytics engine has had a single implementation since 0.25 8C, and the preparation engine since 9E (the old `GymWarmup` calculator was retired). The coaching engine has one implementation.

### 1.2 Parallel implementations: the main technical debt (PA26-018)

Two features exist in **two separate implementations**, one used by Android and one by iOS:

| Feature | Android | iOS | Consequence |
|---|---|---|---|
| Strength execution persistence (`strength_executions`, workout versions, actual sessions) | `app/.../data/SqliteGymExecutionRepository.java` (1,313 lines; its own SQL `INSERT`/`UPDATE`) | `sharedStorage/.../SqliteGymExecutions.kt`, with the shared `GymExecutionCommandsContract` run on JDBC and iOS | Two code paths write the same tables. The Android path is tested only indirectly, through instrumentation screen tests (`GymNowScreenTest` and others), not through the shared contract. Schema or rule changes must be made twice. |
| Past-workout (historical) strength log | `app/.../coach/HistoricalStrengthWorkoutForm.kt` (1,069 lines) | `sharedUi/.../SharedHistoricalStrengthLog.kt` (480 lines) | The features have **already drifted**: iOS lacks the drop-set marker and the prefill actions (PA26-019). |

Other Android-only screens (the onboarding `OnboardingView.java`, the run-feedback `AdjustmentCard`, Health Intelligence) explain the remaining parity gaps (PA26-023).

**No confirmed defect** comes from the duplicate persistence today: the backup, upgrade and instrumentation suites pass. The risk is drift. **Recommendation:** converge the Android host onto the shared repositories and the shared log screen, one feature at a time, each behind the existing contracts. This is incremental, not a rewrite.

### 1.3 Other observations

- **Error handling.** Repositories use transactions with rollback (contract tests). UI forms surface errors as text. Background work (recording, reminders, rest alerts) logs rarely and fails visibly (A3 §4).
- **Asynchronous execution.** Heavy analytics and preparation run off the main thread through `produceState`/`withContext(Dispatchers.Default)` (A3).
- **Testability.** Coverage is strong in domain and storage (893 + 712 tests plus 48 retained suites, including 29,763 coaching and 46,316 GPS reliability checks). The weaker areas are Android-only Java persistence and the iOS UI (25 XCTests).
- **Obsolete code.** I found none in the production paths I inspected. The A2 catalogue sweep found every drawable referenced.
- **Handover documentation.** This is extensive (`CONTINUE_CODEX.md`, `ARCHITECTURE.md`, per-release docs). Two defects:
  - `docs/PLATFORM_PARITY.md` is stale (PA26-013).
  - Finding ID F26-17 was reused for two different meanings (PA26-014).

## 2. CI and release infrastructure

### 2.1 Pipeline (from `.github/workflows/`)

| Workflow | Jobs | Notes |
|---|---|---|
| `android.yml` (push to main, PRs) | formatting; guidance-completeness; build matrix API 28/35/36 (instrumentation, plus the optimised release gate and the throwaway-key upgrade on 35); canonical-screenshots; alias bootstrap; `apple` (calls multiplatform); publish-test-release (main only) | `concurrency: cancel-in-progress` per ref |
| `multiplatform.yml` | android-shared; apple-shared (`macos-26`, 150 min, with Kotlin/Native, Xcode, simulator and XCTest); apple-device (`macos-26-intel`) | |
| `signing-identity.yml` | Signing identity verification | |

Documentation-only commits use `[skip ci]`. This worked throughout 0.24–0.26 and in this audit.

### 2.2 0.24–0.26 run history

The run list shows about 40 workflow runs from 9 to 15 December 2026. Most PR runs failed or were cancelled before each release's final green cycle. The 9G record attributes the 0.26 failures to:

- 4 + 1 **stale or date-dependent test expectations** (Part 9E retired UI that the tests still drove);
- 1 **HTTP 429** downloading the formatter jar (build 35, cycle 2);
- 1 **Maven Central HTTP 429** in publish-test-release (one targeted retry).

The 0.23 release needed an owner-approved Apple simulator exception, and 0.24 had several manual Apple dispatches.

| Observation | Evidence | Assessment |
|---|---|---|
| Three full cycles per release (0.25: 3; 0.26: 3) | `PART_8H_VALIDATION.md`, `PART_9G_VALIDATION.md` §4 | Cycles 1 and 2 caught stale instrumentation expectations. Without an emulator locally, UI test changes can only be proven in CI. This is a process cost, not a defect. |
| Runtime dependency downloads fail with HTTP 429 | 9G cycle 2 (formatter jar), 9G publish (`error_prone_annotations` from Maven Central) | **PA26-022 (Low).** A cached formatter jar and a dependency cache or mirror for the publish job would remove the dominant environmental failure. |
| Release version hard-coded in workflow artifact names (`Race-Day-Dreams-0.26.0-test1-*`, 8 places in `android.yml`) | `android.yml:130–159, 348` | **PA26-021 (Low).** Every release edits CI; deriving the name from `versionName` would remove this. |
| Red PR checks with zero jobs after the screenshot bot commit | Runs 49445197647 and 49445197585 on `c6a4d88a`: `failure`, 0 jobs, ended when the PR merged | Part of PA26-022 (CI noise). It does not affect assurance, but it leaves a misleading red status on the merged PR. |
| Date-dependent instrumentation coverage | `capturesCurrentBuildScreensAndVerifiesCoachingNavigation` asserts the preparation panel *or* the warm-up link depending on whether the seeded run is upcoming on the day CI runs (9G §4) | **PA26-024 (Low, test coverage gap).** The panel state is exercised only on some calendar days. Pinning the test clock would make coverage deterministic. |
| Apple simulator reliability | 0.23 exception, 0.24 manual dispatches; the 0.25 and 0.26 final cycles passed first time | Improved. Keep monitoring. No new finding. |
| Test-count reporting | 9G §2 reconciled 64 sharedUi tests "per variant" versus 129 summed | Resolved at 9G. The documentation now reports unique counts. |
| Artifact reuse | Publication must rebuild on the merged tree to sign, take the upgrade seed and produce the iOS artifacts (9G §4) | Accepted, necessary duplication. |
| Signing and upgrade validation | Throwaway-key upgrade in every build (35) run, plus a real signed upgrade from the published 0.25 APK at 9G | Strong. Keep. |

### 2.3 Opportunities to reduce CI cost without weakening assurance

All of these are recommendations only, with no change made:

1. Cache the formatter jar and the Gradle and Maven dependencies used by the publish job (PA26-022).
2. Pin the clock in date-sensitive instrumentation tests (PA26-024).
3. Derive artifact names from the Gradle version (PA26-021).
4. Before each release cycle, run a cheap targeted instrumentation job for the tests touched by the change. This would catch stale expectations before the full 28/35/36 matrix plus Apple.

## 3. Findings from this area

| ID | Title | Class | Severity |
|---|---|---|---|
| PA26-018 | Android-only parallel implementations of strength persistence and the past-workout log | Technical debt | Medium |
| PA26-019 | The iOS past-workout log cannot mark drop sets and lacks the prefill actions | Platform parity gap | Medium |
| PA26-021 | Release version hard-coded in CI artifact names | Technical debt | Low |
| PA26-022 | CI dependency downloads hit HTTP 429; zero-job red PR runs after the bot commit | Release infrastructure (technical debt) | Low |
| PA26-023 | Remaining Android-only features: run adjustment proposals, durability card, Health Intelligence, writing runs to the health store | Platform parity gap | Medium |
| PA26-024 | Planned-run preparation panel coverage depends on the calendar date | Test coverage gap | Low |
