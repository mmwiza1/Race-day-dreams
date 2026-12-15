# Part 9G — release validation evidence (0.26.0-test1 / 39)

This is the companion to `RELEASE_ACCEPTANCE_0.26.md`, which holds the plan, the findings disposition and the owner checklists. It follows the 0.25 process (`docs/strength-coaching-0.25/PART_8H_VALIDATION.md`).

## 1. Release candidate

| Item | Value |
|---|---|
| Branch / PR | `feature/0.26-workout-preparation`, PR #69 (ready for review from this point) |
| Codex catalogue integration | `ad6e0c60` (implementation), `20a32da4` and `082ccabf` (docs and Android verification) |
| Release preparation commit | `660559f8`: versionCode 39, versionName `0.26.0-test1`, iOS 0.26.0 (39), `docs/RELEASE_0_26_0.md`, workflow artifact names, `WorkoutDuration026Test` |
| Validated application source | `16c4ed25` (cycle 3, all checks green). Its non-test, non-docs source is byte-identical to `660559f8`. Only the canonical screenshot bot commit `c6a4d88a` (`docs/screenshots` only) follows it |

The PR was marked ready while its head was the `[skip ci]` commit `082ccabf`, so no run started. The release preparation push then started exactly one full validation cycle.

## 2. Pre-CI local checks (on `660559f8`)

All passed (`PREFLIGHT_OK`). Each item below is a separate command, in this order:

- `format-code.py --check`
- `test-domain.sh`
- `test-schema.py`
- `shared-schema.py --check`
- `test-release-notes.py`
- `test-development-assets.py`
- `test-showcase.py`
- `test-android-gate.py`
- `test-upgrade-snapshot.py`
- third-party notice `cmp`
- `verify-guidance-assets.py`
- `test-screenshot-source.py`
- `test-ios-ui-scope.py`
- Gradle `:sharedDomain:jvmTest`, `:sharedHealth:jvmTest`, `:sharedStorage:jvmTest`, `:sharedUi:test`, `:sharedUi:compileIosMainKotlinMetadata`, `:domain:domainTest` and `:domain:prepareOfflineTests`
- `ExerciseGuidanceAudit --report`
- `:app:assembleDebug`, `:app:assembleRelease` and `:app:assembleDebugAndroidTest`

The `UPGRADE_COMPARE … FAILED` lines in the log are the comparison script's own negative self-tests. They must detect injected changes, and the script ends OK.

### Test counts (JUnit XML, executed = passed; 0 failed, 0 skipped)

| Suite | Unique tests | Executions |
|---|---|---|
| sharedDomain JVM | 893 | 893 |
| sharedStorage JVM | 712 | 712 |
| sharedHealth JVM | 26 | 26 |
| sharedUi unit tests | **64** | 128 (64 debug + 64 release) |
| Retained Java suites (`:domain:domainTest`) | n/a (custom runner) | All passed, including CoachingTestSuite **29,763** checks |

**Count reconciliation.**

- **Shared domain.** Codex reported 892. The extra test is the new `WorkoutDuration026Test`.
- **Shared storage.** 710 → 712, from Codex's two backup fixtures.
- **Shared UI.** My 9F figure of "129" added both build variants together (64 + 64). It also included one stale XML left behind by the temporary desktop screenshot target, which was removed in 9F. Codex's "64 per build variant" is the same 64 unique tests.
- No shared UI test was lost: the 0.25 suite had 64 unique tests and still has 64. The 0.26 UI scenarios are Android instrumentation tests.

### Catalogue

- `ExerciseGuidanceAudit`: 382/382 canonical visual guides and 14/14 routine guides, with nothing missing.
- `ExerciseMetadataTestSuite`: 382 canonical metadata entries.
- The 375 IDs in `catalogue-coaching-audit.csv` at published main `76c8db99` are all still present at the candidate. Exactly seven were added: `a-march`, `a-skip`, `b-skip`, `butt-kicks`, `carioca`, `ankling` and `rowing-machine`. The CSV is checked against the live catalogue by `CoachingBaseline025Test`.
- `high-knees` is unchanged and there is no duplicate. Straight-leg bounds stay deferred, and the treadmill guidance is unchanged.

| Artwork | Size | Bytes |
|---|---|---|
| `guide_a_march.webp` | 1200 × 800 | 39,566 |
| `guide_a_skip.webp` | 1200 × 800 | 51,838 |
| `guide_b_skip.webp` | 1200 × 800 | 50,238 |
| `guide_butt_kicks.webp` | 1200 × 800 | 36,976 |
| `guide_carioca.webp` | 1200 × 800 | 51,672 |
| `guide_ankling.webp` | 1200 × 800 | 52,048 |
| `guide_rowing_machine.webp` | 1200 × 800 | 73,330 |
| **Total** | | **355,668** |

No development reference library, contact sheet, review image or exercise-candidate file is in the release APK.

### Preparation movement associations (F26-12)

| Movement | Catalogue ID | Guide | Illustration | Notes |
|---|---|---|---|---|
| march | `a-march` | yes | yes | Linked in the catalogue integration; the choreography matches |
| ankle | `half-kneeling-ankle-rock` | yes | yes | |
| circles | `ankle-circles` | yes | yes | |
| swing | `forward-leg-swing` | yes | yes | |
| lunge | `bodyweight-walking-lunge` | yes | yes | |
| bridge | `glute-bridge` | yes | yes | |
| hip | `half-kneeling-hip-flexor-stretch` | yes | yes | |
| glute | `seated-figure-four-stretch` | yes | yes | |
| calf-stretch | `straight-knee-calf-stretch` | yes | yes | |
| quad | `standing-quad-stretch` | yes | yes | |
| jog | — | routine guide | routine art | Generic aerobic instruction; keeps the recorder and treadmill semantics |
| walk | — | routine guide | routine art | Generic aerobic instruction |
| stride | — | routine guide | routine art | A short acceleration. A-skip, B-skip and ankling are different movements |
| calf | — | routine guide | routine art | A supported bilateral calf raise. The catalogue's weighted and single-leg variants differ |

10 of 14 movements are linked. The four unlinked ones are intentional, and all 14 have routine guidance and illustrations (14/14). F26-12 is closed as **resolved where an exact equivalent exists**.

## 3. Complete estimated workout duration (`WorkoutDuration026Test`)

**Method.** The test uses the same `ProgrammeTime` model the generator used to choose the exercises:

- **Total** = preparation at the chosen level + working-set time + rest between sets + exercise transitions.
- Working-set time is about 3 s per repetition plus 15 s of set-up, or the hold time for timed work.
- Transitions are 60 s, or 120 s when a barbell has to be loaded.
- Preparation replaces the general warm-up and ramp-up time the generator already reserved. The test also asserts that the two reservations agree.
- This is an estimate, not elapsed user time.

The intermediate, strength-goal results are below, in seconds.

<!-- table filled from the WORKOUT_DURATION output -->

| Session | Minutes | Quick | Standard | Extended | Working sets | Rest | Transitions | **Total, Standard** | Total, Quick | Extended adds |
|---|---|---|---|---|---|---|---|---|---|---|
| Heavy lower | 20 | 138 | 231 | 666 | 210 | 390 | 180 | **1011** (16.9 min) | 918 | 306 |
| Upper | 20 | 123 | 216 | 606 | 210 | 390 | 180 | **996** (16.6) | 903 | 246 |
| Arms | 20 | 0 | 60 | 180 | 270 | 270 | 240 | **840** (14.0) | 780 | 0 |
| Bodyweight | 20 | 45 | 150 | 360 | 360 | 360 | 240 | **1110** (18.5) | 1005 | 180 |
| Home dumbbells | 20 | 186 | 231 | 636 | 210 | 390 | 180 | **1011** (16.9) | 966 | 276 |
| Light conditioning (bodyweight + rower) | 20 | 45 | 150 | 360 | 360 | 240 | 240 | **990** (16.5) | 885 | 180 |
| Q-Rope | 20 | 45 | 150 | 360 | 180 | 180 | 120 | **630** (10.5) | 525 | 180 |
| Heavy lower | 30 | 138 | 351 | 651 | 180 | 600 | 180 | **1311** (21.9) | 1098 | 171 |
| Upper | 30 | 216 | 336 | 621 | 180 | 600 | 180 | **1296** (21.6) | 1176 | 141 |
| Arms | 30 | 0 | 60 | 180 | 405 | 540 | 240 | **1245** (20.8) | 1185 | 0 |
| Bodyweight | 30 | 45 | 150 | 360 | 540 | 720 | 240 | **1650** (27.5) | 1545 | 60 |
| Home dumbbells | 30 | 186 | 351 | 636 | 315 | 780 | 180 | **1626** (27.1) | 1461 | 156 |
| Light conditioning | 30 | 45 | 150 | 360 | 540 | 480 | 240 | **1410** (23.5) | 1305 | 60 |
| Q-Rope | 30 | 45 | 150 | 360 | 270 | 360 | 120 | **900** (15.0) | 795 | 60 |
| Heavy lower | 45 | 231 | 567 | 807 | 495 | 1080 | 300 | **2442** (40.7) | 2106 | 237 |
| Upper | 45 | 309 | 642 | 792 | 360 | 1200 | 360 | **2562** (42.7) | 2229 | 132 |
| Arms | 45 | 0 | 60 | 180 | 540 | 720 | 300 | **1620** (27.0) | 1560 | 0 |
| Bodyweight | 45 | 45 | 150 | 360 | 810 | 900 | 300 | **2160** (36.0) | 2055 | 60 |
| Home dumbbells | 45 | 357 | 645 | 870 | 450 | 1200 | 240 | **2535** (42.3) | 2247 | 210 |
| Light conditioning | 45 | 45 | 150 | 360 | 810 | 600 | 300 | **1860** (31.0) | 1755 | 60 |
| Q-Rope | 45 | 45 | 150 | 360 | 270 | 360 | 120 | **900** (15.0) | 795 | 60 |
| Heavy lower | 75 | 231 | 567 | 807 | 765 | 1440 | 420 | **3192** (53.2) | 2856 | 237 |
| Upper | 75 | 309 | 642 | 792 | 765 | 1740 | 540 | **3687** (61.5) | 3354 | 132 |
| Arms | 75 | 0 | 60 | 180 | 540 | 720 | 300 | **1620** (27.0) | 1560 | 0 |
| Bodyweight | 75 | 45 | 150 | 360 | 810 | 900 | 300 | **2160** (36.0) | 2055 | 60 |
| Home dumbbells | 75 | 450 | 834 | 1119 | 855 | 1980 | 420 | **4089** (68.2) | 3705 | 279 |
| Light conditioning | 75 | 45 | 150 | 360 | 810 | 600 | 300 | **1860** (31.0) | 1755 | 60 |
| Q-Rope | 75 | 45 | 150 | 360 | 270 | 360 | 120 | **900** (15.0) | 795 | 60 |

**Result: no material duration-accounting defect.**

- **Quick and Standard stay within the requested length.** Every Quick and Standard total is at or under the requested length. Preparation never drops a working exercise and never lengthens the session.
- **Extended is the only level that adds time.** The chip shows how much it adds ("+N min").
- **20-minute Standard preparation** is 216–231 s for the loaded sessions, matching the 9F report.

**Observations, documented and not release blockers:**

- **F26-27 (Low).** Arms-only sessions have no arm mobility items in the suitability inventory, so Quick is empty. The chip reads "Quick · 0 min" and the section says "Nothing extra is suggested for this workout." Standard is a 1-minute general raise. This is accepted as honest behaviour; it is a cosmetic improvement candidate.
- **F26-28 (Low, pre-existing 0.25 generator behaviour).** With very limited equipment (Q-Rope only, bodyweight, arms-only, light conditioning), long sessions are shorter than requested: for example, 75-minute Q-Rope totals 15 minutes. This comes from the 0.25 generator's limited exercise pool and is listed in the 0.25 known limitations. Preparation does not cause it, and 9G does not change it.

## 4. CI cycles

### Cycle 1 — `660559f8` (Android run 49417371182, Apple run 49417371178)

| Job | Result |
|---|---|
| formatting, guidance-completeness | success |
| build (28) / (35) / (36) | **failure**: the same 4 instrumentation tests on each API; 922 of 927 others passed, with the 1 conventional skip (`CoachSnapshotReaderTest.measureSnapshotOnExportedSyntheticFixture`) |
| apple-device | success |
| apple-shared (Kotlin/Native, Xcode, simulator XCTest and iOS workout UI) | success |
| canonical-screenshots, publish-test-release, alias bootstrap | skipped (depend on the builds; publication runs only on main) |

The four failures were **stale expectations**, not product defects. Each test still drove UI that Part 9E deliberately retired:

| Test | Retired target | Approved 9E behaviour now asserted |
|---|---|---|
| `CoachingScreenshotTest.capturesCurrentBuildScreensAndVerifiesCoachingNavigation` | "Warm-up · N min" link on an upcoming planned run | The optional preparation panel opens and closes on the planned run. The unchanged warm-up routine is reached through the routine library, and the `warm-up` and `exercise-ankle-rocks` captures are kept. |
| `CoachingScreenshotTest.capturesOptionalGymPreparationAndSupersetFromProductionScreens` | "Why this preparation?" / "Hide preparation evidence" / "Skip preparation guidance" in the gym warm-up card | The open card always states that warm-up sets are not working sets, PBs, volume or progression evidence. The `gym-warmup-evidence` capture aligns on that note, and the card collapses. |
| `GymNowScreenTest.optionalRestAndPreparationPreserveActualsAcrossNavigation` and `…AtDoubleTextInDarkMode` | "Why this preparation?" toggle | The same exclusion note is asserted displayed. Every later assertion (own warm-up set, saved as warm-up, rest timer, navigation) is unchanged. |

No assertion was dropped, and every capture name required by `scripts/verify-dream-screenshots.py` is still produced. Fix commit: `4a2b016b`, test sources only. It was pushed with `[skip ci]` so the in-flight Apple jobs on the identical production source could finish. The production (non-test) source in cycle 2 is byte-identical to `660559f8`.

### Cycle 2 — `01e24ef0` (Android run 49429673927, Apple run 49429673866)

| Job | Result |
|---|---|
| formatting, guidance-completeness, apple-device | success |
| build (35) | **failure — environmental.** The formatter jar download returned HTTP 429 three times in the Dream Route geometry step. No tests ran. |
| build (28) / (36) | **failure:** 1 test each (`capturesCurrentBuildScreensAndVerifiesCoachingNavigation`, line 729). The three gym-preparation tests fixed in `4a2b016b` passed. |
| apple-shared | superseded by cycle 3 (production source unchanged) |

The one remaining failure was again a test assumption, not a product defect. Part 9E shows the preparation panel only on an **upcoming** planned run; a past or recorded run keeps the original warm-up link (`SharedPlannedWorkoutScreen`, `upcoming`). The test opens the first workout of the week. Cycle 1 ran on Monday 14 December (UTC), when that workout was today's, so it showed the panel. Cycle 2 ran after midnight on Tuesday, when it was past, so it correctly showed the link, and the cycle-1 fix had required the panel. The test now accepts and verifies both approved states:
- with the panel, no link is shown, and the panel expands and collapses;
- with the link, no panel is shown.

It logs `PLANNED_RUN_PREPARATION panel|link` so each cycle records which state it saw. Production source is still unchanged.

### Cycle 3 (final) — `16c4ed25` (Android run 49437178916, Apple run 49437178826)

| Job | Result |
|---|---|
| formatting, guidance-completeness | success |
| build (28) | success: 25 + 928 tests, 0 failed, 1 conventional skip |
| build (35) | success: 25 + 928 tests, 0 failed, 1 skip. Throwaway-key upgrade 9000 → 9001 updated in place with identical data, and the in-app verifier accepted 9002 and rejected key B. Optimised release gate: 883 tests, 0 failed |
| build (36) | success: 25 + 928 tests, 0 failed, 1 skip |
| canonical-screenshots | success: bot commit `c6a4d88a` (535 `docs/screenshots` files, no source) |
| apple-device | success |
| apple-shared | success on the first attempt: Kotlin/Native, framework link, Xcode build, simulator startup and database startup. XCTest suites 5 + 1 + 18 + 1 = 25 tests, 0 failures; the 18 are the iOS workout UI tests |
| apple, android-shared, publish-test-release, alias bootstrap | skipped by design (push-only, draft-only and main-only jobs) |

All three emulators logged `PLANNED_RUN_PREPARATION link`, because the 14 December run was past on 15 December. The panel state was exercised on Monday in cycle 1, and the canonical `planned-workout.png` shows the link state. Both states are also covered by the shared `upcoming` rule.

### F25-19 (`GymNowScreenTest.openWorkoutSavesOnlyEnteredActualsAndPauseRequiresExplicitResume`)

| Run / commit | Passes |
|---|---|
| 0.25 (PART_8H §3, §6) | 11 |
| 49417371182 / `660559f8` | 3 (API 28, 35, 36) |
| 49429673927 / `01e24ef0` | 2 (API 28, 36; API 35 did not reach tests) |
| 49437178916 / `16c4ed25` | 4 (API 28, 35, 35 optimised, 36) |

That is **20 passes out of 20** since the 8G synchronisation fix, which meets the register's 20-repetition criterion. F25-19 is closed as a resolved test-only synchronisation defect. The main publication run adds further executions.

### CI efficiency

- **Pre-merge:** one comprehensive cycle on the final source (cycle 3). Cycles 1 and 2 each exposed stale or date-dependent test expectations, and the corrected source was fully revalidated. The production source never changed after `660559f8`.
- **Retries:** none were needed. The build (35) HTTP 429 in cycle 2 was superseded by cycle 3 rather than rerun separately.
- **Avoided duplication:** the `[skip ci]` push of `4a2b016b` let cycle 1's Apple jobs finish on identical production source instead of cancelling them.
- **Unavoidable duplication:** as in 0.25 (PART_8H §4), `publish-test-release` must sign and take its APK, upgrade seed and iOS artifacts from the same main-push run, so the matrix runs once more on the merged tree.
- **Documentation-only commits** use `[skip ci]`.

## 5. Backup compatibility

**Automated, passed locally and repeated in every Android CI suite**

- `CoreBackupRestoreRepositoryContract`:
  - preference and progress round trip;
  - a 0.25-shaped backup restores with defaults.
- `GymBackupRestoreRepositoryContract` and `ProgrammingBackupRestoreRepositoryContract`:
  - rowing and carioca evidence round trip, including the explicit `rower` flag;
  - unknown structured equipment is rejected explicitly, never silently dropped.
- Android `SharedBackupEnvelopeTest`, `BackupManagerTest` and `GymExecutionBackupTest`.

**Not executed**

- A backup file **produced by the published 0.25 APK** and restored into 0.26. This environment has no KVM, and producing a real export would need UI automation of the system document picker.
- Coverage instead:
  - the 0.25-shaped fixtures above;
  - the signed in-place upgrade from the actual published 0.25 APK with the established seed data (§6).
- The on-device check stays in the owner S24 checklist.

**Unsupported, documented**

- Restoring a 0.26 backup that contains `ROWER` into 0.25. The 0.25 strict decoders reject it rather than silently dropping records (`CATALOGUE_INTEGRATION_IMPLEMENTATION.md`).
- The release notes state this. No backward compatibility is claimed.

## 6. Signed upgrade, merge, publication and artifacts

### Merge

| Item | Value |
|---|---|
| PR #69 head at merge | `cdaf3a03d3719bc46fe79f3c2847ae74872616a0` (squash merge locked to this SHA) |
| Merge commit on main | `3ac6a25286a08aebdab2428a1f8072cdcadf71a7` ("Race Day Dreams 0.26.0-test1: intelligent workout preparation (#69)") |
| Previous main | `76c8db99` |
| Tree check | Main tree `ef56a030` equals the PR head tree. Compared with the validated source `16c4ed25`, only `docs/` differs: the bot screenshot commit `c6a4d88a` and the `[skip ci]` documentation commit `cdaf3a03` |

### Publication run on main (run 49448212942)

The main push repeats the full matrix before publishing, which the established workflow requires. Published artifacts must come from one main-branch run, so the PR run's binaries cannot be reused (same reasoning as 0.25, `PART_8H_VALIDATION.md`).

| Job | Result |
|---|---|
| formatting, guidance-completeness | success |
| build (28), build (35, including the optimised gate and the throwaway-key upgrade rehearsal), build (36) | success |
| apple / apple-device, apple / apple-shared | success |
| android-shared, canonical-screenshots, bootstrap-verified-download-alias | skipped (normal on a main push) |
| publish-test-release, attempt 1 (job 152247090959) | **failure, environmental.** Its first step, the instruction-coverage gate, could not download `error_prone_annotations:2.3.1`: Maven Central returned HTTP 429 Too Many Requests 21 times. Signing, the upgrade check and publication were all skipped, and no release asset changed |
| publish-test-release, attempt 2 (job 152249181371, rerun of the failed job only) | success, 03:52–03:56 UTC |

There was one targeted retry and no repeat of any passing job.

### Authentic signed in-place upgrade 38 → 39 (publish job, before publication)

The baseline came from the live update manifest: the published `Race-Day-Dreams-0.25.0-test1.apk`, SHA-256 `024575d2313c1869b6173ec4b0a7bec97c644308d64e92ca29a4241dfe0b9382`, which matches the 0.25 published checksum. The verifier checked it against the certificate pin before use.

```
SIGNED_UPGRADE both APKs are org.racedaydreams, signed by e7af758a…d929d; versionCode 38 -> 39
SIGNED_UPGRADE baseline 38 launched, showed its window and did not crash
UPGRADE_SNAPSHOT 1 databases, 70 tables, 45 rows, 1 preference files; integrity ok and 0 foreign-key violations
SIGNED_UPGRADE updated in place: uid 10148 and first install 2026-12-15 03:55:52 kept
UPGRADE_COMPARE identical: all 45 existing rows and every preference kept
SIGNED_UPGRADE candidate 39 launched, showed its window and did not crash
UPGRADE_SNAPSHOT 1 databases, 70 tables, 45 rows, 1 preference files; integrity ok and 0 foreign-key violations
UPGRADE_COMPARE preserved: all 45 existing rows and every preference kept
SIGNED_UPGRADE PASSED 38 -> 39
```

The APK tested in this step is the one that was published: the publish step uploads `build/distribution/app.apk` without rebuilding it. The table count did not change (70 → 70), consistent with schema version 20 being unchanged.

### Independent verification of the downloaded published artifacts

Every asset was downloaded through the GitHub release-asset API, away from the workflow, and checked locally.

| Check | Result |
|---|---|
| Release | `development`, "Latest Development Build", prerelease, not marked latest. It is the only release; the only tag is `development` → `3ac6a252`. No stable release or tag was created |
| APK | `Race-Day-Dreams-0.26.0-test1.apk`, 29,576,214 bytes |
| APK SHA-256 | `49c4213d47b1dbb0a3316e8061f388ee54c0c2914911cdb6b6ec17957938077b`; matches `.sha256`, `latest-update.json` and build-info |
| Latest alias | `Race-Day-Dreams-latest-test.apk` is byte-identical (`cmp`), and so is its checksum |
| Identity (`aapt2 dump badging`) | `org.racedaydreams`, versionCode 39, versionName `0.26.0-test1`; no `debuggable` attribute in the manifest |
| Signing (`apksigner verify`) | Verified with the v3 scheme, 1 signer, CN=Race Day Dreams. Certificate SHA-256 `e7af758a8ff6732ee5fd2e19ab34a85bad1d283ec8b277d83813d7c66afd929d`, equal to `config/android-signing-certificate.sha256` |
| Update manifest | `latest-update.json`: versionCode 39, apkBytes 29,576,214, minSdk 28, commit `3ac6a252`, certificate pinned |
| iOS simulator zip | SHA-256 `e7573875797109111ed5955c1733432de1f5eb9fd372a19f849542e5bb0215eb`; versioned file equals latest |
| iPhone arm64 zip (unsigned) | SHA-256 `fb2c1e0c98cf0ac73db5006cf4641ce773ad7a9025ac5e0f349e9b20cbbc1225`; versioned file equals latest |
| iPhone .ipa (unsigned) | SHA-256 `6514838734b89ca317f82b8f9f5e7b664511b13a54f7f308a2271ba3d9f63616`; versioned file equals latest. Its Info.plist reads `org.racedaydreams.ios`, 0.26.0 (39) |
| Build info | Versioned and latest copies are identical. All binaries come from commit `3ac6a252`, run 49448212942 |

### APK size

| | 0.25.0-test1 / 38 | 0.26.0-test1 / 39 | Change |
|---|---|---|---|
| APK file | 29,104,772 | 29,576,214 | **+471,442 (+1.62 %)** |
| WebP artwork (compressed in zip) | 19,006,676 | 19,362,344 | +355,668, exactly the seven new illustrations |
| DEX | 7,084,320 | 7,198,824 | +114,504 (preparation engine and UI) |
| Native libraries | 37,392 | 37,392 | 0 |
| Other resources and metadata | 2,872,959 | 2,875,206 | +2,247 |

The earlier estimate was about 29.6 MB, and the actual size is 29.58 MB. There is no unexplained growth. Development-only material is not in the APK: the reference library, contact sheets, research, review screenshots and desktop renderers all live under `docs/` or outside the app module.

### Downloads

- Versioned APK: https://github.com/mmwiza1/Race-day-dreams/releases/download/development/Race-Day-Dreams-0.26.0-test1.apk
- Latest APK: https://github.com/mmwiza1/Race-day-dreams/releases/download/development/Race-Day-Dreams-latest-test.apk
- Release page: https://github.com/mmwiza1/Race-day-dreams/releases/tag/development

### Final status

**PUBLISHED AND VERIFIED — PHYSICAL-DEVICE OR OWNER ACCEPTANCE OUTSTANDING.** Every mandatory automated, signing, upgrade and integrity condition passed. These remain outstanding and are not claimed as done:
- the Galaxy S24 and iPhone checklists, including TalkBack and VoiceOver;
- restoring a backup actually produced by 0.25 on a device;
- owner visual approval of the seven illustrations and the preparation screens.

They are listed in `RELEASE_ACCEPTANCE_0.26.md`.
