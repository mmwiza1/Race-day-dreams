# Part 9F — Analytical correctness, reliability, accessibility and platform parity

Status: **locally validated**. Results that come from desktop renders, emulators and devices are each labelled with their source. No full CI was run.

## 1. Workout duration accounting

Source: `PreparationIntegration026Test.shortSessionsKeepPreparationProportionate`, which prints `PREP_DURATION`. All values are seconds of preparation inside the session's `ProgrammeTime` reservation. Extended is labelled "+N min" because it lengthens the session.

| Session | Focus | Quick | Standard | Extended | Standard share |
|---|---|---|---|---|---|
| 20 min | Full body | 186 | 231 | 636 | 19% |
| 20 min | Lower | 138 | 231 | 666 | 19% |
| 20 min | Upper | 123 | 216 | 606 | 18% |
| 30 min | Full body | 186 | 351 | 651 | 20% |
| 30 min | Lower | 138 | 351 | 651 | 20% |
| 30 min | Upper | 216 | 336 | 621 | 19% |
| 45 min | Full body | 324 | 627 | 822 | 23% |
| 45 min | Lower | 231 | 567 | 807 | 21% |
| 45 min | Upper | 309 | 642 | 792 | 24% |
| 75 min | Full body | 417 | 828 | 1008 | 18% |
| 75 min | Lower | 231 | 567 | 807 | 13% |
| 75 min | Upper | 309 | 642 | 792 | 14% |

**Twenty-minute session**
- Standard is 18–19% (under 4 min). Quick is 10–16% (2–3 min).
- The earlier 35% (7 min) case was fixed in 9E.
- Asserted for sessions of 30 minutes or less: Standard ≤ 30%, Quick ≤ 20%, and the 20-minute Standard is under 7 min.

**Quick versus Standard (F26-24, found in the 9F visual review)**
- Quick could equal Standard on a 45-minute barbell session (9 min each). Quick is now capped at 60% of the reservation (`QUICK_SHARE`).
- The test asserts Quick < Standard for every row.
- The "Short session" note now depends on the session budget, not the Quick cap.

**Running**
- Every category stays within the routine time already shown (`everyRunningCategoryFitsTheExistingRoutineTime`).
- Run Now (easy) stays within its reservation.
- Beginner and returning runners get one level lighter. Their Quick and Standard can therefore be identical (screenshot 13: both 4 min). This is intended and documented as F26-25.

## 2. Analytical correctness

| Rule | Evidence |
|---|---|
| Checklist ticks never create sets, activities or distance | `PreparationProgress` is a settings string only; tests `progressKeepsAdjustments…` and `runNowUsesEasyRunPreparationWithNoMileage` |
| Warm-up sets (`warmUp = true`) are excluded from PBs, working sets, comparable volume and e1RM | `warmUpSetsStayOutOfWorkingAnalytics` runs through the 0.25 shared analytics engine. The 9E **Use** action only pre-fills the form with the flag set |
| Separately recorded race warm-up | Counts as running mileage; never linked to the race and never changes the race distance (`separateRaceWarmUpCountsAsRunningButNeverAsTheRace`) |
| Rest after warm-up sets | Planner step rest; working rest is unchanged (`restFollowsTheSavedWarmUpFlagAndLeavesWorkingRestUnchanged`) |
| Q-Rope and setting-only configurations | Qualitative only, never kilograms (`qRopeGetsAShortQualitativeRehearsalWithoutKilograms`) |
| Recovery | Warm-up sets and preparation add no recovery demand (F26-21, kept). Running preparation reads existing `TrainingExposure` (`recentLegTrainingUsesTheExistingRecoveryExposure`) and never writes it |
| Coaching simulations | 0.25 suites unchanged and passing (`CoachingTestSuite` 29,763 checks) |

## 3. Persistence and backups

- No schema change.
- The preference and progress are ordinary settings rows. `SqliteCoreBackup` exports every settings row and the restore writes each one back.
- New contract tests in `CoreBackupRestoreRepositoryContract`:
  - `preparationPreferenceAndProgressRoundTrip`: QUICK_BY_DEFAULT, strength progress and running progress survive backup → restore;
  - `backupWithoutPreparationKeysRestoresDefaults`: a 0.25-shaped backup restores SHOW_STANDARD with no progress.
- The Android instrumented backup envelope test (`SharedBackupEnvelopeTest`) compiles but was **not run**. It is part of the 9G CI.

## 4. Reliability and performance

**Off the UI thread**
- Strength generation runs on `Dispatchers.Default` through `collectLatest`, and history is cached per workout.
- Running options are computed in `produceState` on `Dispatchers.Default`.
- Storage access runs on the IO dispatcher under a mutex in `PreparationSettingsCoordinator`.

**Desktop JVM benchmark** (`generationIsFastOnTheDesktopJvm`, 400 sessions of history)
- Strength: about 23 ms on the first run, about 2 ms repeated.
- Running: about 0.13 ms.
- These are **not phone measurements**. S24 timing is an owner check (F25-33 checklist).

**Failure handling**
- Malformed progress or preference values fall back to defaults.
- Generation failures show nothing rather than blocking the workout. Start is never gated.

## 5. Platform parity

| Capability | Android | iOS (shared Compose) |
|---|---|---|
| Strength section, warm-up cards and rest | Yes | Yes (`AppleGymScreen`) |
| Planned-run panel | Yes | Yes (`AppleCalendar`) |
| Race-day panel | Yes | Yes |
| Run Now | Yes | Not applicable (no iOS Run Now screen) |
| Settings preference | Yes | Yes |
| Mobility shortcut | Yes | Yes (`IosRoute.Routine`) |

**Validation coverage**
- `:sharedUi:compileIosMainKotlinMetadata` passed on Linux.
- A full Xcode build, iOS tests and simulator screenshots need macOS and are scheduled for 9G CI. They are **not claimed here**.

## 6. Accessibility

**Checked by code review and desktop render**
- 48 dp targets.
- Role semantics on chips, checkboxes, switches and radios.
- Content descriptions that include dose and state.
- No truncation at 200% text or at 360 dp.
- Dark theme contrast uses the existing tokens.

**Outstanding (physical device):** TalkBack and VoiceOver reading order, focus after expanding, and the switch announcement. Added to the F25-22 checklist.

## 7. Screenshots (desktop JVM renders, not emulator captures)

Location: `9e-screenshots/`. Each image is 412 dp wide at 2× density and rendered with the real shared composables via a temporary desktop target. The harness source is `Shots9E.kt.txt`; the desktop target was removed again and is not in the build.

| # | File | Shows |
|---|---|---|
| 01 | strength-collapsed-light | Default collapsed row; Start stays primary |
| 02 | strength-standard-expanded-light | Standard: Cossack squat, ramps for squat, RDL and bench |
| 03 | strength-standard-expanded-dark | Dark theme |
| 04 | strength-standard-200pct-text | 200% font scale |
| 05 | strength-quick | Quick 5 min vs Standard 9 min |
| 06 | strength-extended | Extended (+8 min) |
| 07 | strength-skipped | Skipped state |
| 08 | strength-hidden-preference | HIDE preference row |
| 09 | exercise-warmup-card-barbell | Per-exercise warm-up card with Use and rest |
| 10 | strength-home-dumbbells-per-dumbbell | Per-dumbbell labels |
| 11 | strength-q-rope-rehearsal | Qualitative Q-Rope rehearsal, no kg |
| 12 | strength-20-minute-gym-now | 20-minute proportionate preparation |
| 13 | running-easy-beginner | Cautious beginner easy run |
| 14 | running-intervals-warm-up-segment | Strides within the existing warm-up segment |
| 15 | running-half-marathon-race | Race-day preparation, separate warm-up |
| 16 | running-treadmill-switch | Indoor switch removes travelling drills |
| 17 | settings-preparation-suggestions | Global setting |
| 18 | strength-standard-360dp | Narrow phone |

**Visual review corrections applied** (all in `603c0519`)
- Quick no longer equals Standard (F26-24).
- The "Short session" note no longer appears on a 45-minute Quick plan.
- The rounding and "Use" notes are no longer repeated per exercise.
- The header button text no longer touches the edge.

**Still to capture in 9G:** Android emulator captures of the live Gym Now screen and planned run, and iOS simulator captures.

## 8. Regression tests

| Suite | Result |
|---|---|
| `:sharedDomain:jvmTest` | 888 tests, 0 failures; preparation026: 22 + 11 + 1 |
| `:sharedStorage:jvmTest` | 710 tests, 0 failures (2 new backup contracts) |
| `:sharedUi:test` | 129 tests, 0 failures |
| `:domain:test` (Java suites) | All passed (CoachingTestSuite 29,763 checks; GymTools moved to the planner) |
| `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin` | Passed |
| `:sharedUi:compileIosMainKotlinMetadata` | Passed |
| `scripts/format-code.py` | Applied, clean |
| Android instrumentation, Xcode build and tests, devices | **Not run** (9G and the owner) |

## 9. Review of the Codex catalogue contract (PR #70, read-only at `cdbffaeb`)

PR #70 was read and not modified.

**Compatible with the current branch as is**
- The seven kebab-case IDs do not collide with existing IDs.
- `DURATION` and `DISTANCE` measurement profiles already exist.
- The analytics exclusions match the 9D contract.
- `PreparationSuitability` already models travelling, advanced and floor flags.
- Running preparation already removes travelling items when indoor.

**Needed at integration**
1. **B-skip experience gate.** `RunningPreparationContext.runner` defaults to ESTABLISHED, and 9E now derives ESTABLISHED from any run in the last 28 days. Codex is right that this is not evidence of drill experience. Keep B-skip out of automatic preparation, guide-only, until a positive experience source exists. Add a test that an established runner never receives B-skip automatically.
2. **`Equipment.ROWER` does not exist.**
   - Add it as a new value, separate from `ROW_MACHINE`, which is the seated cable row.
   - Add the user-facing "Rowing machine" option on both platforms.
   - Require explicit selection; generic "machines" must not imply it (same principle as F25-01 for the rope).
   - Older saved equipment sets decode without it.
3. **Carioca "m per direction".** `Count.EACH_DIRECTION` exists but is only labelled for repetitions (`PreparationText`, `ExerciseAnalytics`). Distance labels must be added for live, historical and detail views.
4. **Routine march.** Link it to A-march only if the choreography is verified to match. Otherwise leave it.
5. **Count.** Expect 382 built-ins. The 9D suitability test (`suitabilityInventoryUsesOnlyLiveCatalogueEntries`) needs the new IDs added to the inventory.
6. **Artwork.** Owner visual approval of the seven WebPs (355,668 bytes) is still outstanding.

No incompatibility blocks integration.
