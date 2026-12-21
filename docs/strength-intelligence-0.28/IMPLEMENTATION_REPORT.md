# 0.28 implementation and validation report

Draft PR [#82](https://github.com/mmwiza1/Race-day-dreams/pull/82), branch
`feature/0.28-strength-intelligence`, from main `4fb862f92` (0.27.0-test1 / 42). No version change,
release CI, merge or publication. Per-finding detail: [REMEDIATION_REGISTER.md](REMEDIATION_REGISTER.md).
Policies: [POLICY_DECISIONS.md](POLICY_DECISIONS.md). Screenshots: [screenshots/](screenshots/README.md).
Checklists: [ACCEPTANCE_CHECKLISTS.md](ACCEPTANCE_CHECKLISTS.md).

## Outcome

| Status | Findings |
| --- | --- |
| Resolved | PA26-001, PA26-002 (generation), PA26-027, PA26-028, UX26-011, UX26-014, UX26-015, UX26-021, UX26-024, UX26-032, UX26-033, F26-27, F26-28 |
| Resolved / mitigated | PA26-003 (Q-Rope is intermediate-only; beginners are told why) |
| Mitigated | PA26-004 (catalogue lacks bodyweight arms and pulling exercises; additions proposed, not built) |
| Deferred / blocked | None |

## Duration simulation (0.27 → 0.28)

`StrengthIntelligence028SimulationTest`: 725 (0.27) and 730 (0.28) Gym Now requests and 4,410 programme sessions across
7 equipment sets × 5 durations × experience levels. Full matrix in [simulation/](simulation/).

| | Median share of requested | Below 75 % | Unexplained below 75 % | 85–110 % | Over 110 % |
| --- | --- | --- | --- | --- | --- |
| Gym Now | 0.63 → 0.81 | 73 % → 35 % | 530 → 0 | 12 % → 39 % | 0 → 0 |
| Programmes | 0.86 → 0.94 | 33 % → 18 % | 216 → 0 | 53 % → 71 % | 0 → 0 |
| Gym Now, full gym | 0.67 → 0.83 | 66 % → 24 % | 69 → 0 | 11 % → 45 % | |
| Gym Now, 60 min | 0.50 → 0.87 | 78 % → 42 % | 113 → 0 | 11 % → 51 % | |
| Gym Now, bodyweight | 0.43 → 0.59 | 81 % → 63 % | 81 → 0 | 3 % → 11 % | |
| Programme, Q-Rope + bodyweight | 0.61 → 0.85 | 60 % → 26 % | 28 → 0 | 29 % → 53 % | |

Remaining short sessions are deliberate: beginner 16-set limit, running-first limit, 20-minute rule,
or a small bodyweight pool. Every one states its reason. No session exceeds 110 %.

## Progression examples (`Progression028Test`)

| Situation (top of rep range, moderate effort) | 0.27 (2.5 % rule, 0.5 kg rounding) | 0.28 (tested) |
| --- | --- | --- |
| Dumbbell 2, 5, 8 or 9.5 kg | No usable increase | Hold: build repetitions first (a 2 kg step is over 15 %) |
| Dumbbell 20 kg | 20.5 kg | 22 kg |
| Barbell 20 / 60 kg | 20.5 / 61.5 kg | 22.5 / 62.5 kg |
| Machine 40 kg | 41 kg | 45 kg |
| Effort recorded, not met | "effort missing" wording | "Effort was recorded. Keep X kg until…" |
| Bodyweight or timed | load advice | harder variation, reps, seconds or metres |

## Test results (local, 20–21 December 2026)

| Suite | Result |
| --- | --- |
| `:sharedDomain:jvmTest` | 944 tests, all passed (includes all 028 tests and the simulation) |
| `:sharedStorage:allTests` (JVM) | 721 passed |
| `:sharedUi:test` | 150 passed |
| Java domain (`scripts/test-domain.sh`) | 48 suites, all "checks passed" |
| `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin`, `:sharedUi:compileDebugKotlinAndroid` | Pass |
| Emulator: `SharedGymNowCoordinatorTest` (6, incl. 2 new), `MoveDate028Test` (2) | 8/8 passed |
| Emulator: `StrengthIntelligence028ScreenshotTest` | 4/4 passed, 12 images |
| Emulator: `GymExecutionBackupTest` | 13/13 passed (includes the new corrected-workout backup round trip, 21 Dec) |
| Emulator: `GymNowScreenTest` | 15/16 passed; 1 inconclusive (below) |
| Emulator: `ExerciseConfigurationPickerTest` | 2/2 passed |

**Inconclusive locally:** `GymNowScreenTest#manualRowingAndCariocaSaveOnlyTheEnteredMeasurements`
crashed the emulator's system process three times on 0.28 (Android watchdog on the window manager,
and a `SurfaceControl.finalize` timeout). Built from the published 0.27 baseline (`4fb862f92`), the
same test crashed the same emulator in the same way, so this is a software-emulation limit, not a
0.28 regression. Release CI (hardware-accelerated) must pass it.

**iOS:** Kotlin/Native and Swift do not compile on Linux (`compileIosMainKotlinMetadata` is
SKIPPED). Changed iOS files, unverified until release CI: `AppleGymScreen.kt` (guide thumbnail),
`AppleExerciseLibrary.kt` (single-implement wording argument). All shared code they call compiles
for Android.

## Compatibility

- **Database:** no schema change. Live corrections are two new `GymExecution` event types in the
  existing execution JSON.

**Downgrade (precise).** 0.28 adds execution events `SET_EDITED` and `SET_REMOVED`. 0.27 and
earlier parse event types with `Enum.valueOf` (Android `GymJsonSupport.choice`, shared
`GymStoredJson.choice`) and throw on an unknown value, so they cannot read any workout that was
corrected live in 0.28. Android itself refuses an in-place install of a lower version code (43 → 42);
the only ways back are uninstalling (which deletes app data) or restoring a 0.28 backup into 0.27, and
such a backup is refused as a whole when it contains a corrected workout (existing data is left as it
was). Older versions are therefore **not compatible** with corrected workouts. Workouts never corrected
contain no new events and keep the 0.27 format.

- **Backups:** format and SHA-256 integrity unchanged; all 12 backup round-trip and older-envelope
  tests pass.
- **Programmes, exercise ids, working weights, PBs, equipment preferences:** unchanged formats.
  Stored authored-programme minutes are untouched.
- **Widgets:** read the same session and estimate fields; no contract change.
- **Diagnostics:** no new fields that contain training values; unchanged privacy.

## Owner review changes (final validation)

- **Low-load progression.** The 15 % safeguard no longer dead-ends. Once the qualifying sessions
  (two with recorded effort, three without) reach the top of the range *plus two repetitions* on
  every set at the intended effort, the advisor offers a trial of the next available weight at the
  bottom of the range, with a return-to-previous-load rule. It is still one equipment step, never
  more, and hard sets (RPE above the range) never trigger it. `LowLoadProgression028Test` simulates a
  goblet squat from 8 kg: HOLD at 12 reps, trial of 10 kg at 8 reps after 14-rep sessions, then
  progress continues at 10 kg; the same without effort (three sessions) and two negative cases.
- **Q-Rope eligibility.** All eight Q-Rope exercises were tagged intermediate, by equipment type.
  Comparable band and cable curls, rows and pressdowns are beginner-friendly. The hammer curl and
  triceps pressdown (standing, single-joint, low mount, low setting) are now beginner-friendly. The
  hand-over-hand pulls, rows, split-stance press and loaded squat stay intermediate: they add
  continuous-loop coordination, return-strand management near the feet and balance demands.
- **Duration consistency.** Authored programme workouts now show `WorkoutDuration` (the same estimator
  as Gym Now) on Home, Today, programme previews, history, Gym Now's programme list, the next-session
  note and the widget. The stored `expectedMinutes` remains the persisted planning budget (validated
  on load) and is no longer displayed as time. Calendar shows no strength duration.
  `DurationConsistency028Test`.
- **Correction integrity.** Added: repeated corrections, removal after correction (volume and
  personal bests use only surviving corrected sets), interruption and recovery (a removed id stays
  retired), shared snapshot JSON round trip, and an Android backup/restore test of a corrected
  workout. Live correction is refused once finished; completed workouts use the existing history
  edit path, covered by `testExplicitActualEditRoundTripsWithoutRewritingOriginalExecution`.

### Release CI findings (21 December 2026)

- **UX26-032 persistence defect (fixed).** Release CI showed that live corrections were refused by both storage layers: they still required saved sets to be append-only, and the app saves after every command. The earlier local backup test saved once after all corrections, so it missed this. The fix is narrow and shared: `GymExecution.setsContinue` accepts a changed or removed set only when the same save appends that set's `SET_EDITED` / `SET_REMOVED` event; surviving sets keep their order; events stay strictly append-only. That execution's set rows are rewritten inside the same transaction. No schema change. New storage contract tests (JVM, Android, iOS) cover repeated, warm-up and removal corrections persisted per command and the rejection of an unexplained rewrite. The backup round trip now saves after every command.
- **Stale 0.27 expectations (tests updated, behaviour intended).** PA26-027 moves barbell loads by the real 2.5 kg step: 80 → 82.5 kg, not 82; 40 → 42.5 kg, not 41. The authored progression capture also aligns the taller safeguards block and the footer separately at 200% text. No assertion was removed.
- **UX26-014 test defect (fixed).** The new finish test finished a generated workout without any recorded set. The long-standing domain rule refuses that, so the test now records one set first.

## Performance and size

- Generation: the simulation's 5,135 sessions take about 4.9 s on the JVM (≈1 ms each).
- APK size: only debug builds here (70.8 MB, not comparable). Release size to be measured by CI.
  Added code is small Kotlin; no assets were added.

## Limitations

- PA26-004 remains a catalogue limitation (see POLICY_DECISIONS.md §9).
- iOS changes unverified locally; device checks for Gym Now header, Next chip and thumbnail.
- Imported data, superset logging and plate calculator are unchanged (out of scope).
- Emulator is software-emulated (~10× slower than CI); its timings are not performance evidence.
