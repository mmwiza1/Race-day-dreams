# Part 8H — release validation evidence (0.25.0-test1 / 38)

This file holds the CI, upgrade, packaging and publication evidence for the 0.25 release. It is the companion to `RELEASE_ACCEPTANCE_0.25.md`, which holds the findings disposition and the owner checklists.

## 1. Release candidate

| Item | Value |
|---|---|
| Release preparation commit | `42495b2d`: versionCode 38, versionName `0.25.0-test1`, iOS 0.25.0 (38), release notes, early iOS metadata gate |
| Validated application source | `ac491c48` |
| Canonical screenshot bot commit | `34c6b71c`. It changes only `docs/screenshots/` (535 files), so the application source is identical to `ac491c48` |
| Draft PR | #67, `feature/0.25-strength-coaching` |

## 2. Pre-CI local checks (on `42495b2d`)

All of these passed:

- formatting check;
- release-notes and Android gate script tests;
- schema tests and the shared-schema check;
- third-party notice comparison;
- screenshot-source and iOS-UI-scope tests;
- `ExerciseGuidanceAudit`: no missing IDs, 14/14 routines;
- shared and domain Gradle tests;
- `:sharedUi:compileIosMainKotlinMetadata` (confirms the F25-35 fix is still effective);
- `:app:assembleDebug`;
- `:app:assembleDebugAndroidTest`.

**Catalogue and artwork:**
- 375 exercises.
- 263 eligible for automatic generation (27 before 8D). 77 distinct exercises were actually selected across the coaching simulations (`generation-eligibility.txt`).
- 68 new guide WebPs totalling 3,086,176 bytes.
- 370 packaged guide WebPs (17,533,950 bytes).
- `guide_bird_dog.webp` is byte-identical to main.

**Early iOS gate (owner request §5):** the existing inexpensive `android-shared` job in `multiplatform.yml` (draft PRs and manual dispatch) now also runs `:sharedUi:compileIosMainKotlinMetadata`. This catches F25-35-style common-code errors without a Mac. It adds no new job. `ExerciseConfigurationPickerTest` was added to the focused classes of the same job.

## 3. CI cycles on the ready PR

### Cycle 1: `42495b2d`, run 49173148442

Failed on API 28/35/36 at the first instrumented step. The cause was `ExerciseLibraryDesignTest` still expecting the "Section: PBs" tab, which was renamed to "Progress" in 8F. That expectation was stale, not an app defect. Fixed in `52f10090`.

### Cycle 2: `52f10090`, runs 49174629835 (Android) and 49174629825 (shared/Apple)

The Android full suite had the same nine deterministic failures on API 28, 35 and 36. Each was a stale expectation from an approved 0.25 behaviour change, fixed in `ac491c48`. No assertion was weakened; each now asserts the approved behaviour.

| Test | Approved behaviour it now asserts |
|---|---|
| `CoachCompletionStateTest` | F25-05: a first performance is a starting record, so it counts 0 recent PBs |
| `CoachingScreenshotTest` (single qualifying week) | Workouts KPI equals the stored strength sessions (fixture session + test session = 2) |
| `FeatureNavigationTest` | Exercise route is `exercise/{id}?section={section}` (8F deep link) |
| `GymNowScreenTest` (advanced preferences) | RIR on rep-counted slots, RPE on timed slots (8D) |
| `SharedBoulderingScreenTest` | Bouldering-only history shows the Strength dashboard empty state, not lifting KPIs (8F.2) |
| `SharedDashboardScreenTest` | Next-session card says "No strength programme" when none exists (8F.2) |
| `SharedExerciseDetailTest` | PB rows are labelled "From a workout"; the manual label only appears for manual records (8G) |
| `SharedTrainingRecoveryCoordinatorTest` | A hybrid conflict requires meaningful lower-body exposure (8B, `PLANNED_LOWER_CONFLICT` 2.0). The fixture now uses an intermediate barbell programme (3.5–5.25 weighted lower sets) instead of a beginner bodyweight one (1.5) |
| `GymExecutionBackupTest` | A non-catalogue exercise's PB category is `Load (as recorded)` (8C load basis). All restore and integrity assertions were unchanged and passed |

The Apple run on `52f10090` passed everything up to the iOS UI step (shared tests, framework link, shared UI tests, simulator build, launch and database startup, UI-test build). It was then cancelled by the push of `ac491c48`.

### Cycle 3 (final): `ac491c48`, runs 49179203767 (Android) and 49179203742 (shared/Apple)

| Job | Job ID | Result |
|---|---|---|
| build (28) | 151287793804 | success. Persistence/draft step 25 tests; full suite 925 tests: 0 failed, 1 skipped |
| build (35) | 151287793747 | success. 25 tests; full suite 925 (0 failed, 1 skipped); throwaway-key signed upgrade `SIGNED_UPGRADE PASSED 9000 -> 9001`; optimised release gate 880 tests (0 failed, 1 skipped) |
| build (36) | 151287793383 | success. 25 tests; 925 tests (0 failed, 1 skipped) |
| formatting | 151287793719 | success |
| guidance-completeness | 151287793727 | success |
| canonical-screenshots | 151310183849 | success (bot commit `34c6b71c`, screenshots only) |
| apple-device | 151288198471 | success (universal unsigned simulator build and device build) |
| apple-shared attempt 1 | 151288198783 | **failure**, see below |
| apple-shared attempt 2 | 151324523300 | **success.** Kotlin/Native shared tests, framework link, shared UI tests, simulator build, launch and database startup, and XCTest: 5 + 1 + 18 + 1 = 25 tests, 0 failures |
| apple (android.yml), publish-test-release, bootstrap alias | — | skipped by design on a PR (they run on main) |

**Skipped test:** each Android suite has exactly one skip, `CoachSnapshotReaderTest.measureSnapshotOnExportedSyntheticFixture`. It is an optional diagnostic benchmark that runs only when a fixture directory argument is supplied (`assumeTrue`). It is reported as skipped, not passed.

**`UPGRADE_COMPARE … FAILED` log lines** in the API 35/36 logs come from the comparison script's own negative self-tests, which must detect injected changes. They are expected and end in OK.

**apple-shared attempt 1 failure analysis:**

1. The step "Launch the iOS app and verify local database startup" failed. The simulator took 3 min 45 s to boot and about 2 min to launch the app. The app reached first-run SQLite schema 20, but the startup screenshot checker reported "First-run coaching screen is not visible" for all 15 frames. No crash report or app exit was recorded.
2. iOS UI tests: 23 of 24 passed. `NativeShellTests.testRecordingMinimisesAndReturnsToTheSameRunDark` failed at line 522: the "Return to recording" banner did not reappear within 15 s during the fifth minimise cycle. The same test passed when the job re-ran it in isolation.
3. Classification: simulator performance or infrastructure, not an application defect. The iOS, shared and application source is identical to `52f10090`, where the same launch step passed; the only changes in `ac491c48` are Android instrumented tests. The recording test is 0.23 code that 0.25 does not touch.
4. Action: only the failed job was rerun (`rerun-failed-jobs`). Attempt 2 passed in full. The owner's acceptance plan asked for a fully green Apple run with no 0.23-style exception, and attempt 2 satisfies that without an exception.

### F25-19 (`GymNowScreenTest.openWorkoutSavesOnlyEnteredActualsAndPauseRequiresExplicitResume`)

| Run / commit | Configuration | Result |
|---|---|---|
| 49174629835 / `52f10090` | API 28, API 35, API 36 (Google APIs x86_64 emulators, GitHub Ubuntu runners) | 3 passes |
| 49179203767 / `ac491c48` | API 28, API 35, API 35 optimised release gate, API 36 | 4 passes (6–8 s each) |

The test has passed 7 times out of 7 since the 8G synchronisation fix (`93dc322e`: close the soft keyboard and wait for idle before scrolling). The original failure was a single occurrence, so 7 passes support the suspected keyboard and relayout cause but do not prove it. The register's 20-repetition criterion is not yet met, so F25-19 is recorded as **implemented, validation outstanding** (test-only defect, no user-facing impact). The post-merge main run adds four more executions.

## 4. CI efficiency

- **Pre-merge:** one comprehensive validation cycle on the final source (cycle 3). Cycles 1–2 were needed because they exposed stale test expectations, and the corrected source was fully revalidated.
- **Retries:** only the failed Apple job was rerun. Nothing passing was repeated.
- **Unavoidable duplication:** `publish-test-release` signs with repository secrets and must take its APK, upgrade seed and iOS artifacts from the same main-push run. The workflow has no safe promotion path from a PR run, and building one would be the unreliable promotion mechanism the owner excluded. So the main-push matrix runs once more on the merged tree, which matches the validated tree.
- **Documentation-only commits** use `[skip ci]`.
