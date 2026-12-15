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

## 5. Merge

| Item | Value |
|---|---|
| Merge | PR #67 squash-merged into main as `76c8db99d3e07ad0bbc8aa6fcd7ed60e925192e7`, locked to head `bd2515e903d9893901396b25892772f622f07b06` |
| Tree check | Main tree `4aa62870…` equals the PR head tree. Compared with validated `ac491c48`, only `docs/` differs (screenshots and evidence) |
| Branch protection | main has no protection rules or rulesets, so no checks were bypassed |
| PR #68 | Open and in draft, unchanged |

## 6. Publication run (main): 49199505938

| Job | Result |
|---|---|
| formatting, guidance-completeness | success |
| build (28) | success: 25 + 925 tests, 0 failed |
| build (35) | success: 25 + 925 tests, 0 failed; throwaway-key upgrade 9000 → 9001 passed; optimised gate 880 tests, 0 failed |
| build (36) | success: 25 + 925 tests, 0 failed |
| apple / apple-shared | success on the first attempt: Kotlin/Native, framework link, shared UI tests, launch and database startup, XCTest 5 + 1 + 18 + 1 = 25 tests, 0 failures |
| apple / apple-device | success |
| publish-test-release | success |
| canonical-screenshots, bootstrap alias, apple / android-shared | skipped by design (PR-only, missing-alias-only and draft-only jobs) |

F25-19 added four more passes (API 28, 35, 35 optimised, 36). The running total is **11/11**.

The publish job also reran its gates:
- guidance suites: 375 exercises and 375 guides; 375/375 canonical guides; 14/14 routines;
- 530 canonical screenshots verified;
- release APK `debuggable=false`.

## 7. Authentic signed upgrade (pre-publication gate, publish job)

The baseline was the published `Race-Day-Dreams-0.24.0-test1.apk`, whose SHA-256 `8880bf298530edc509ee78c10036206cf93d8d82855483bc76d8d8302c5d8815` matches its published checksum. The candidate was the release-signed `build/distribution/app.apk`. The upgrade seed is the `upgrade-seed-api-35` artifact from the same run: the established fixture of running, strength, PB, programme and preference rows.

```
SIGNED_UPGRADE both APKs are org.racedaydreams, signed by e7af758a8ff6732ee5fd2e19ab34a85bad1d283ec8b277d83813d7c66afd929d; versionCode 37 -> 38
SIGNED_UPGRADE baseline 37 launched, showed its window and did not crash
UPGRADE_SNAPSHOT 1 databases, 70 tables, 45 rows, 1 preference files; integrity ok and 0 foreign-key violations
SIGNED_UPGRADE updated in place: uid 10148 and first install 2026-12-14 03:51:51 kept
UPGRADE_SNAPSHOT 1 databases, 70 tables, 45 rows, 1 preference files; integrity ok and 0 foreign-key violations
SIGNED_UPGRADE candidate 38 launched, showed its window and did not crash
UPGRADE_SNAPSHOT 1 databases, 70 tables, 45 rows, 1 preference files; integrity ok and 0 foreign-key violations
SIGNED_UPGRADE PASSED 37 -> 38
```

There was no uninstall and no data clear. Every row present before the upgrade is identical after it, with no destructive migration. The schema is unchanged in 0.25 (SQLite `user_version` 20).

**Backup and restore:**
- `GymExecutionBackupTest` (restore, integrity, equipment-specific sets and PB lookups) and the storage backup suites passed in every Android suite.
- A backup created by the published 0.24 build and restored into 0.25 is covered only by that automated fixture compatibility. An on-device 0.24-backup → 0.25-restore round trip remains in the owner S24 checklist.
- Restoring into an older version is not claimed.

## 8. Published artifacts, independently verified

The files were downloaded from `releases/download/development/` and checked locally:

| Check | Result |
|---|---|
| `Race-Day-Dreams-0.25.0-test1.apk` | 29,104,772 bytes, SHA-256 `024575d2313c1869b6173ec4b0a7bec97c644308d64e92ca29a4241dfe0b9382`; matches its `.sha256` file and the update manifest |
| `Race-Day-Dreams-latest-test.apk` | byte-identical to the versioned APK (`cmp`) |
| aapt2 badging | package `org.racedaydreams`, versionCode `38`, versionName `0.25.0-test1`, targetSdk 35, not debuggable |
| apksigner | Verifies (v3), 1 signer, certificate SHA-256 `e7af758a8ff6732ee5fd2e19ab34a85bad1d283ec8b277d83813d7c66afd929d`, which equals `config/android-signing-certificate.sha256` and the 0.24 signer |
| Published APK equals upgrade-tested APK | the workflow copies `build/distribution/app.apk`, the exact file passed to `verify-signed-upgrade.sh`, as the versioned asset |
| `latest-update.json` | versionCode 38, apkSha256 and certificate as above, commit `76c8db99` |
| iOS assets | simulator zip `20274a27…`, iPhone zip `8d212eed…`, unsigned ipa `c5952755…`. Versioned and latest checksums match; the ipa hash was recomputed from the download |
| Release | `development`, "Latest Development Build", pre-release, not draft. No stable or "latest" release exists |

## 9. APK size (compressed sizes inside the archive)

| | 0.24.0-test1 (37) | 0.25.0-test1 (38) | Change |
|---|---|---|---|
| Total APK | 25,770,844 B (25.77 MB) | 29,104,772 B (29.10 MB) | +3,333,928 B (+12.94%) |
| WebP artwork | 15,920,500 | 19,006,676 | +3,086,176 (exactly the 68 new 8E illustrations) |
| DEX | 6,849,320 | 7,084,320 | +235,000 |
| Native libraries | 37,392 | 37,392 | 0 |
| Other resources and metadata | 2,861,497 | 2,872,959 | +11,462 |

There is no unexpected duplication. Development reference libraries, contact sheets and review packages are not packaged; the WebP growth equals the integrated illustrations byte for byte.
