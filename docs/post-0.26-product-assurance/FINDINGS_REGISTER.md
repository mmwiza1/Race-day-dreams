# Findings register (post-0.26 product assurance audit)

Baseline 0.26.0-test1 / 39 (`3ac6a252`). 30 findings, ordered by severity then priority. Machine-readable copy: [FINDINGS_REGISTER.csv](FINDINGS_REGISTER.csv). Evidence paths are relative to this directory.

**Severity** follows the audit definitions (Critical / High / Medium / Low). **Priority**: P1 = include in the next maintenance release; P2 = soon, low cost or important parity; P3 = later or optional.

| ID | Title | Class | Severity | Priority | Platform | Confidence |
|---|---|---|---|---|---|---|
| [PA26-025](#pa26-025) | Plan regenerated after a race prescribes a tempo the next day and a ~20 km long run inside the recovery window | Coaching correctness defect | High | P1 | Shared (A+I) | High |
| [PA26-001](#pa26-001) | Gym Now preview shows the requested length, not the estimated length | Confirmed defect | Medium | P1 | Shared | High |
| [PA26-002](#pa26-002) | Generated sessions fall well short of the requested length; programme note blames equipment | Coaching correctness / communication | Medium | P1 | Shared | High |
| [PA26-026](#pa26-026) | Mid-block regeneration collapses the marathon race-specific phase and removes race-pace sessions | Coaching correctness defect | Medium | P1 | Shared | High |
| [PA26-027](#pa26-027) | Progression advisor never suggests an increase at loads ≤ 9.5 kg; increments not equipment-aware | Coaching correctness defect | Medium | P1 | Shared | High |
| [PA26-003](#pa26-003) | Q-Rope and rower equipment chips have no effect in Gym Now | UI/UX friction | Medium | P2 | Shared | Medium |
| [PA26-005](#pa26-005) | iOS cannot recover a time-only interrupted recording (H22-07) | Platform parity gap | Medium | P2 | iOS | Medium |
| [PA26-007](#pa26-007) | Only one race goal at a time | Feature gap | Medium | P2 | Shared | High |
| [PA26-009](#pa26-009) | Bouldering is hard to discover | UI/UX friction | Medium | P2 | A+I | High |
| [PA26-019](#pa26-019) | iOS past-workout log cannot mark drop sets and lacks prefill/change actions | Platform parity gap | Medium | P2 | iOS | High |
| [PA26-028](#pa26-028) | Gym Now replacement list is empty for home equipment | UI/UX friction | Medium | P2 | Shared | High |
| [PA26-008](#pa26-008) | Bouldering not integrated with recovery, Calendar or Home | Feature gap | Medium | P3 | Shared | High |
| [PA26-018](#pa26-018) | Parallel Android-only implementations of gym execution persistence and past-workout logging | Technical debt | Medium | P3 | Android | High |
| [PA26-023](#pa26-023) | Android-only features: adjustment proposals, durability card, Health Intelligence, writing runs to health store | Platform parity gap | Medium | P3 | iOS | High |
| [PA26-016](#pa26-016) | Android complete backup lives on 'Record a run', not Settings (iOS: Settings) | UI/UX friction / parity | Low | P2 | Android | High |
| [PA26-024](#pa26-024) | Planned-run preparation panel test coverage depends on the calendar date | Test coverage gap | Low | P2 | Shared | Medium |
| [PA26-029](#pa26-029) | Weekly review headline 'Something may need adjusting' above 'No adjustment required' | UI/UX friction | Low | P2 | Shared | High |
| [PA26-004](#pa26-004) | Very small bodyweight upper-body and arms exercise pool | Coaching limitation | Low | P3 | Shared | High |
| [PA26-006](#pa26-006) | e1RM not continuous between hidden legacy and visible twin exercises (F24-14) | Confirmed defect | Low | P3 | Shared | High |
| [PA26-010](#pa26-010) | No climbing project identity; a project send counts as a flash | Feature gap / terminology | Low | P3 | Shared | High |
| [PA26-011](#pa26-011) | Experienced 3-day 10K plans put 54–70 % of weekly volume in the long run | Coaching policy | Low | P3 | Shared | Medium |
| [PA26-012](#pa26-012) | Quality-session policy inconsistent across frequencies (5-day intermediate half: none; experienced marathon: one, no intervals) | Coaching policy | Low | P3 | Shared | Medium |
| [PA26-013](#pa26-013) | docs/PLATFORM_PARITY.md is stale | Documentation issue | Low | P3 | – | High |
| [PA26-014](#pa26-014) | Finding ID F26-17 reused for two meanings | Documentation issue | Low | P3 | – | High |
| [PA26-015](#pa26-015) | Backups have no integrity checksum; a renamed optional key is silently dropped | Data-integrity defect | Low | P3 | Shared | High |
| [PA26-017](#pa26-017) | Implausible imported summaries may count in weekly distance (H22-09) | Unverified concern | Low | P3 | Shared | Low |
| [PA26-020](#pa26-020) | Two similar prefill actions on the Android past-workout log | UI/UX friction | Low | P3 | Android | High |
| [PA26-021](#pa26-021) | Release version hard-coded 8 times in android.yml | Technical debt | Low | P3 | – | High |
| [PA26-022](#pa26-022) | CI downloads hit HTTP 429; zero-job red runs on bot commits | Release infrastructure | Low | P3 | – | High |
| [PA26-030](#pa26-030) | Breaks shorter than 14 days get no return option; the next week keeps progressing | Coaching policy | Low | P3 | Shared | High |

## PA26-025

**Plan regenerated after a race prescribes a tempo the next day and a ~20 km long run inside the recovery window**

| Field | Detail |
|---|---|
| Affected functionality | Running coaching: goal change / plan regeneration |
| Platform | Shared (A+I) |
| Classification | Coaching correctness defect |
| Severity | High |
| Priority | P1 |
| Expected | After a half marathon the next plan respects the app's own advice: easy running for about a week, no hard sessions for about ten days. |
| Actual | Setting the next half (two weeks later) the day after racing produced TEMPO_THRESHOLD_RUN the following day and a 20.3–20.6 km long run 6 days after the race and 8 days before the next one, in weeks labelled Taper. |
| Reproduction | Runner with a half on 25 Apr; on 26 Apr set a new half on 9 May and regenerate. Inspect the first week of the new plan. |
| Source | OriginalTrainingPlanGenerator.kt (plan start ignores a completed race; postRace text at ~945–957) |
| Evidence | evidence/journeys-running.txt (R2 GOAL CHANGES); user-journeys/R2_HYBRID_RUNNER.md |
| Root cause | The generator builds the new plan from recent running volume and does not treat a race completed in the last ~10–21 days as a recovery constraint. |
| Recommended remediation | When a race was completed within the post-race window, start the new plan with the documented recovery (easy-only days, no quality, reduced long run) before normal phases; keep or shorten taper for a close next race. |
| Complexity | Medium |
| Suggested regression test | Regeneration the day after a 5K/10K/half/marathon: no quality session and long run capped within the window; R2 three-race scenario. |
| Dependencies | PA26-007 (multi-race goals) would make this more natural |
| Confidence | High |

## PA26-001

**Gym Now preview shows the requested length, not the estimated length**

| Field | Detail |
|---|---|
| Affected functionality | Gym Now |
| Platform | Shared |
| Classification | Confirmed defect |
| Severity | Medium |
| Priority | P1 |
| Expected | The preview states the estimated session time. |
| Actual | The requested minutes are displayed while the generated session is often much shorter. |
| Reproduction | Generate a 75-minute Gym Now with limited equipment and compare preview text with ProgrammeTime estimate. |
| Source | SharedGymNowScreen.kt:852 |
| Evidence | STRENGTH_AUDIT.md; evidence/gymnow-durations.tsv |
| Root cause | The label uses the request value. |
| Recommended remediation | Display ProgrammeTime.sessionSeconds for the generated definition. |
| Complexity | Small |
| Suggested regression test | Preview text equals the estimate for short and full sessions. |
| Dependencies | PA26-002 |
| Confidence | High |

## PA26-002

**Generated sessions fall well short of the requested length; programme note blames equipment**

| Field | Detail |
|---|---|
| Affected functionality | Gym Now and programme generation |
| Platform | Shared |
| Classification | Coaching correctness / communication |
| Severity | Medium |
| Priority | P1 |
| Expected | A 60–75 minute request yields a session close to that length, or an accurate explanation. |
| Actual | Gym Now: 229 of 365 generated sessions < 75 % of request. Programmes: 604 of 1,500. S3 full gym: 52 of 80 sessions < 75 %, with the note 'few suitable exercises fit the selected equipment'. |
| Reproduction | Run Audit026StrengthDurationTest or S3 journey. |
| Source | GymProgrammeGenerator.kt:106–110 (MAX_EXERCISES = 8, MAX_SESSION_SETS = 21); tradeoff note text |
| Evidence | evidence/gymnow-durations.tsv, programme-durations.tsv, journeys-strength.txt (S3) |
| Root cause | Exercise and set caps bind before time; the shortfall note attributes the gap to equipment. |
| Recommended remediation | Either raise caps by duration/experience or state the real cause ('capped at 8 exercises / 21 sets to manage fatigue') and show the estimate (PA26-001). |
| Complexity | Medium |
| Suggested regression test | Duration matrix: share ≥ 0.75 or an accurate note for every case. |
| Dependencies | PA26-001; F26-28 |
| Confidence | High |

## PA26-026

**Mid-block regeneration collapses the marathon race-specific phase and removes race-pace sessions**

| Field | Detail |
|---|---|
| Affected functionality | Running coaching: plan regeneration |
| Platform | Shared |
| Classification | Coaching correctness defect |
| Severity | Medium |
| Priority | P1 |
| Expected | Changing availability or target in week 8–10 of an 18-week marathon plan keeps a race-specific block before the taper. |
| Actual | Race-specific shrank from 4 weeks (control) to 8 days, then 3 days; no RACE_PACE_RUN in the whole journey (control had two). |
| Reproduction | R3 profile; in week 8 change 5→4 running days and regenerate; in week 10 change target 3:30→3:25 and regenerate; print plan phases. |
| Source | OriginalTrainingPlanGenerator.kt phase allocation (phaseAt / phases built for the remaining window) |
| Evidence | evidence/journeys-running.txt (R3 CHANGES vs R3 control PHASES) |
| Root cause | Phases are recomputed for the remaining window with endurance first, so with a fixed taper the race-specific phase receives only the leftover days. |
| Recommended remediation | Allocate phases backwards from the race (taper, then race-specific minimum) when regenerating, or preserve the current phase boundaries. |
| Complexity | Medium |
| Suggested regression test | Regenerate at weeks 4/8/12 of 12–18 week plans: race-specific weeks ≥ policy minimum when time allows. |
| Dependencies | – |
| Confidence | High |

## PA26-027

**Progression advisor never suggests an increase at loads ≤ 9.5 kg; increments not equipment-aware**

| Field | Detail |
|---|---|
| Affected functionality | Strength progression |
| Platform | Shared |
| Classification | Coaching correctness defect |
| Severity | Medium |
| Priority | P1 |
| Expected | A lifter who hits the top of the rep range at the intended effort on two sessions is offered a small, achievable increase. |
| Actual | S1 (8 kg dumbbells): 0 increases in 12 weeks; HOLD with reason 'missing effort is not assumed to be easy' although effort was recorded. Above 10 kg the suggested step is 0.5 kg, finer than most dumbbells. |
| Reproduction | Two sessions of goblet squat 3×12 at 8 kg, RPE 7; call StrengthProgressionAdvisor.review. |
| Source | StrengthProgressionAdvisor.kt:147 (canIncrease) and :204 (roundedIncrease = floor(load×1.025×2+0.5)/2) |
| Evidence | evidence/journeys-strength.txt (S1 advice and load first→last) |
| Root cause | 2.5 % rounded to 0.5 kg rounds back to the same load below 10 kg; the fallback HOLD reason is the 'effort missing' text. |
| Recommended remediation | Use equipment-aware minimum increments (e.g. next available dumbbell step or +1/+2.5 kg), or suggest a rep/set progression when a load step is unavailable; give an accurate reason. |
| Complexity | Small–Medium |
| Suggested regression test | Advisor at 2, 5, 8, 9.5, 10, 20 kg with top-of-range evidence; reason text matches the case. |
| Dependencies | LoadIncrements setting (exists for preparation) |
| Confidence | High |

## PA26-003

**Q-Rope and rower equipment chips have no effect in Gym Now**

| Field | Detail |
|---|---|
| Affected functionality | Gym Now equipment |
| Platform | Shared |
| Classification | UI/UX friction |
| Severity | Medium |
| Priority | P2 |
| Expected | Selecting Q-Rope or rower changes the generated session or explains why not. |
| Actual | Selections are ignored by the generation review without explanation. |
| Reproduction | Gym Now with full gym ± Q-Rope chip; compare output. |
| Source | GenerationReview.kt:118–125 |
| Evidence | STRENGTH_AUDIT.md; evidence/gymnow-content.tsv |
| Root cause | Chips map to capabilities not used by the focus selection. |
| Recommended remediation | Use them in selection or hide/explain them. |
| Complexity | Small |
| Suggested regression test | Q-Rope-only and rower-inclusive requests produce different, valid sessions. |
| Dependencies | – |
| Confidence | Medium |

## PA26-005

**iOS cannot recover a time-only interrupted recording (H22-07)**

| Field | Detail |
|---|---|
| Affected functionality | Run recording recovery |
| Platform | iOS |
| Classification | Platform parity gap |
| Severity | Medium |
| Priority | P2 |
| Expected | As on Android, an interrupted run with time but fewer than two GPS points can be recovered. |
| Actual | iOS recovery requires pointCount ≥ 2. |
| Reproduction | Source inspection; device test outstanding. |
| Source | AppleRecordingScreen (pointCount >= 2) |
| Evidence | RUNNING_AUDIT.md; PLATFORM_PARITY_MATRIX.md |
| Root cause | Different recovery precondition. |
| Recommended remediation | Align with Android's time-only recovery. |
| Complexity | Small |
| Suggested regression test | Shared recovery contract for 0/1/2 points. |
| Dependencies | iPhone test |
| Confidence | Medium |

## PA26-007

**Only one race goal at a time**

| Field | Detail |
|---|---|
| Affected functionality | Running goals |
| Platform | Shared |
| Classification | Feature gap |
| Severity | Medium |
| Priority | P2 |
| Expected | Several races can be planned (A/B races). |
| Actual | UserProfile holds a single RaceGoal; race series must be entered one at a time. |
| Reproduction | R2 journey. |
| Source | UserProfile.kt:5–15 |
| Evidence | R2_HYBRID_RUNNER.md |
| Root cause | Data model. |
| Recommended remediation | Secondary races as plan constraints (minimum: tune-up races). |
| Complexity | Large |
| Suggested regression test | Multi-race scheduling scenarios. |
| Dependencies | PA26-025 |
| Confidence | High |

## PA26-009

**Bouldering is hard to discover**

| Field | Detail |
|---|---|
| Affected functionality | Navigation / onboarding |
| Platform | A+I |
| Classification | UI/UX friction |
| Severity | Medium |
| Priority | P2 |
| Expected | A climber can find bouldering from first launch. |
| Actual | No starting path; it sits inside Strength. |
| Reproduction | Starting path screen. |
| Source | SharedStartingPath; Strength home |
| Evidence | starting-path-*.png; B1 journey |
| Root cause | Design. |
| Recommended remediation | Mention bouldering in the starting path and Strength entry. |
| Complexity | Small |
| Suggested regression test | UI test for discoverability entry. |
| Dependencies | – |
| Confidence | High |

## PA26-019

**iOS past-workout log cannot mark drop sets and lacks prefill/change actions**

| Field | Detail |
|---|---|
| Affected functionality | Historical strength logging |
| Platform | iOS |
| Classification | Platform parity gap |
| Severity | Medium |
| Priority | P2 |
| Expected | Same capabilities as Android. |
| Actual | Drop sets only preserved; no 'Use previous sets', 'Use last working set values', 'Change exercise', 'Session details'. |
| Reproduction | Source. |
| Source | SharedHistoricalStrengthLog.kt:220 |
| Evidence | PLATFORM_PARITY_MATRIX.md |
| Root cause | Shared log is a reduced port. |
| Recommended remediation | Add the actions to the shared log (which also helps PA26-018). |
| Complexity | Medium |
| Suggested regression test | Shared UI tests. |
| Dependencies | PA26-018 |
| Confidence | High |

## PA26-028

**Gym Now replacement list is empty for home equipment**

| Field | Detail |
|---|---|
| Affected functionality | Gym Now: replace exercise |
| Platform | Shared |
| Classification | UI/UX friction |
| Severity | Medium |
| Priority | P2 |
| Expected | A home user can replace a generated exercise with a suitable alternative (e.g. bodyweight squat for goblet squat), as the programme 'equipment busy' path allows. |
| Actual | 0 alternatives for goblet squat, dumbbell floor press and banded row with dumbbells + bands; message 'No compatible alternative fits…'. |
| Reproduction | Gym Now, 20 min, equipment dumbbells + resistance bands + band anchor, beginner; tap replace on any exercise. |
| Source | GymNowWorkouts.kt:477–480 (filters measurement == original); ExerciseSubstitutionEngine.rank allows and flags measurement change |
| Evidence | evidence/journeys-strength.txt (S1 replacement diagnostics); screenshot gym-equipment-alternatives.png (programme path offers Knee Push-Up) |
| Root cause | Gym Now discards candidates whose measurement differs; with home equipment the only candidates are bodyweight. |
| Recommended remediation | Show measurement-changing alternatives with the existing 'measurement changes' label, as the programme path does. |
| Complexity | Small |
| Suggested regression test | Home-equipment Gym Now: each slot offers ≥1 alternative where the catalogue has one. |
| Dependencies | – |
| Confidence | High |

## PA26-008

**Bouldering not integrated with recovery, Calendar or Home**

| Field | Detail |
|---|---|
| Affected functionality | Bouldering / hybrid |
| Platform | Shared |
| Classification | Feature gap |
| Severity | Medium |
| Priority | P3 |
| Expected | Climbing sessions appear in Calendar/Home and inform upper-body recovery guidance. |
| Actual | Climbing is isolated in its own screens; strength recovery ignores it. |
| Reproduction | B2 journey. |
| Source | SqliteClimbing used only by bouldering screens and backup |
| Evidence | BOULDERING_AUDIT.md; B2_RECREATIONAL_BOULDERER.md |
| Root cause | Not implemented. |
| Recommended remediation | Show sessions in Calendar/Home first; recovery integration later. |
| Complexity | Medium |
| Suggested regression test | Calendar shows climbing; recovery includes it. |
| Dependencies | – |
| Confidence | High |

## PA26-018

**Parallel Android-only implementations of gym execution persistence and past-workout logging**

| Field | Detail |
|---|---|
| Affected functionality | Architecture |
| Platform | Android |
| Classification | Technical debt |
| Severity | Medium |
| Priority | P3 |
| Expected | One shared implementation. |
| Actual | SqliteGymExecutionRepository.java (1,313 lines) vs shared SqliteGymExecutions.kt; HistoricalStrengthWorkoutForm.kt (1,069) vs SharedHistoricalStrengthLog.kt (480). |
| Reproduction | Source. |
| Source | app/.../data/SqliteGymExecutionRepository.java; HistoricalStrengthWorkoutForm.kt |
| Evidence | ARCHITECTURE_AND_CI_AUDIT.md |
| Root cause | Incremental migration. |
| Recommended remediation | Migrate Android to shared paths behind existing contracts. |
| Complexity | Large |
| Suggested regression test | Shared contract suites on Android. |
| Dependencies | PA26-019 |
| Confidence | High |

## PA26-023

**Android-only features: adjustment proposals, durability card, Health Intelligence, writing runs to health store**

| Field | Detail |
|---|---|
| Affected functionality | Parity |
| Platform | iOS |
| Classification | Platform parity gap |
| Severity | Medium |
| Priority | P3 |
| Expected | Equivalent iOS behaviour or documented exclusion. |
| Actual | Missing on iOS. |
| Reproduction | Source. |
| Source | PLATFORM_PARITY_MATRIX.md rows |
| Evidence | PLATFORM_PARITY_MATRIX.md |
| Root cause | Not ported. |
| Recommended remediation | Port shared cards first (durability card already shared). |
| Complexity | Medium–Large |
| Suggested regression test | XC/shared UI. |
| Dependencies | – |
| Confidence | High |

## PA26-016

**Android complete backup lives on 'Record a run', not Settings (iOS: Settings)**

| Field | Detail |
|---|---|
| Affected functionality | Backup UX |
| Platform | Android |
| Classification | UI/UX friction / parity |
| Severity | Low |
| Priority | P2 |
| Expected | Backup in Settings on both platforms. |
| Actual | Android Settings does not pass completeExport. |
| Reproduction | Android Settings. |
| Source | RecordingScreen.kt:111; SettingsScreen.kt:181; AppleSettingsScreen.kt:203–207 |
| Evidence | UI_UX_AND_ACCESSIBILITY_AUDIT.md |
| Root cause | Historical placement. |
| Recommended remediation | Wire complete export into Android Settings. |
| Complexity | Small |
| Suggested regression test | AT Settings backup. |
| Dependencies | – |
| Confidence | High |

## PA26-024

**Planned-run preparation panel test coverage depends on the calendar date**

| Field | Detail |
|---|---|
| Affected functionality | Tests |
| Platform | Shared |
| Classification | Test coverage gap |
| Severity | Low |
| Priority | P2 |
| Expected | Deterministic coverage. |
| Actual | PLANNED_RUN_PREPARATION panel/link assertions depend on today. |
| Reproduction | Source. |
| Source | preparation UI tests |
| Evidence | ARCHITECTURE_AND_CI_AUDIT.md |
| Root cause | Uses current date. |
| Recommended remediation | Inject clock. |
| Complexity | Small |
| Suggested regression test | Fixed-clock test. |
| Dependencies | – |
| Confidence | Medium |

## PA26-029

**Weekly review headline 'Something may need adjusting' above 'No adjustment required'**

| Field | Detail |
|---|---|
| Affected functionality | Weekly review |
| Platform | Shared |
| Classification | UI/UX friction |
| Severity | Low |
| Priority | P2 |
| Expected | Headline and recommendation agree. |
| Actual | Attention items flip the headline while the recommendation is no change. |
| Reproduction | weekly-review.png |
| Source | SharedWeeklyReviewContent.kt:59, :100 |
| Evidence | screenshot weekly-review.png |
| Root cause | Headline combines change and attention. |
| Recommended remediation | Use 'Worth a look' wording when no change is recommended. |
| Complexity | Small |
| Suggested regression test | Presentation contract. |
| Dependencies | – |
| Confidence | High |

## PA26-004

**Very small bodyweight upper-body and arms exercise pool**

| Field | Detail |
|---|---|
| Affected functionality | Gym Now / programmes |
| Platform | Shared |
| Classification | Coaching limitation |
| Severity | Low |
| Priority | P3 |
| Expected | Bodyweight or Q-Rope upper/arms sessions contain enough exercises to fill a short session. |
| Actual | 30-minute Q-Rope + bodyweight upper session: 2 exercises (push-up, prone Y raise). |
| Reproduction | Gym Now 30 min upper, equipment q-rope + bodyweight. |
| Source | Catalogue eligibility |
| Evidence | journeys-strength.txt (S2); F25-27 |
| Root cause | Few eligible catalogue entries. |
| Recommended remediation | Catalogue expansion (outside a maintenance release). |
| Complexity | Medium |
| Suggested regression test | Pool size per focus/equipment. |
| Dependencies | F25-27, F26-28 |
| Confidence | High |

## PA26-006

**e1RM not continuous between hidden legacy and visible twin exercises (F24-14)**

| Field | Detail |
|---|---|
| Affected functionality | Strength analytics |
| Platform | Shared |
| Classification | Confirmed defect |
| Severity | Low |
| Priority | P3 |
| Expected | Equivalent lunge/row/calf-raise variants continue one e1RM trend. |
| Actual | Trends split between twins. |
| Reproduction | Log both twins; view exercise analytics. |
| Source | ExerciseCatalog legacy twins |
| Evidence | STRENGTH_AUDIT.md |
| Root cause | Different exercise IDs. |
| Recommended remediation | Alias mapping for analytics continuity. |
| Complexity | Small |
| Suggested regression test | Combined trend across twins. |
| Dependencies | – |
| Confidence | High |

## PA26-010

**No climbing project identity; a project send counts as a flash**

| Field | Detail |
|---|---|
| Affected functionality | Bouldering analytics |
| Platform | Shared |
| Classification | Feature gap / terminology |
| Severity | Low |
| Priority | P3 |
| Expected | A project tried over several sessions is one project; its eventual send is not a flash. |
| Actual | 11 unrelated entries; final send counted as flash; V9 shown as attempted 11. |
| Reproduction | B3 journey. |
| Source | Climbing.kt:135–137 (FLASH = first attempt of this session) |
| Evidence | journeys-persistence.txt (B3) |
| Root cause | Per-session model. |
| Recommended remediation | At minimum, a 'previously tried' flag or name-based grouping that excludes repeat problems from flashes. |
| Complexity | Medium |
| Suggested regression test | Project across sessions. |
| Dependencies | – |
| Confidence | High |

## PA26-011

**Experienced 3-day 10K plans put 54–70 % of weekly volume in the long run**

| Field | Detail |
|---|---|
| Affected functionality | Running coaching |
| Platform | Shared |
| Classification | Coaching policy |
| Severity | Low |
| Priority | P3 |
| Expected | Long run typically ≤ ~40–50 % of week at low frequency. |
| Actual | 54–70 %. |
| Reproduction | Audit026RunningPlanMatrixTest. |
| Source | OriginalTrainingPlanGenerator long-run sizing |
| Evidence | evidence/running-plan-matrix.tsv |
| Root cause | Long-run floor with few days. |
| Recommended remediation | Cap long-run share by frequency. |
| Complexity | Small |
| Suggested regression test | Matrix share bound. |
| Dependencies | – |
| Confidence | Medium |

## PA26-012

**Quality-session policy inconsistent across frequencies (5-day intermediate half: none; experienced marathon: one, no intervals)**

| Field | Detail |
|---|---|
| Affected functionality | Running coaching |
| Platform | Shared |
| Classification | Coaching policy |
| Severity | Low |
| Priority | P3 |
| Expected | More running days do not reduce quality opportunities. |
| Actual | See title. |
| Reproduction | Plan matrix; R3. |
| Source | Generator quality selection |
| Evidence | running-plan-matrix.tsv; journeys-running.txt |
| Root cause | Policy rules. |
| Recommended remediation | Review rule set. |
| Complexity | Small |
| Suggested regression test | Matrix. |
| Dependencies | – |
| Confidence | Medium |

## PA26-013

**docs/PLATFORM_PARITY.md is stale**

| Field | Detail |
|---|---|
| Affected functionality | Documentation |
| Platform | – |
| Classification | Documentation issue |
| Severity | Low |
| Priority | P3 |
| Expected | Parity doc reflects 0.26. |
| Actual | Lists iOS gaps since closed (PB screens, back stack). |
| Reproduction | Read doc. |
| Source | docs/PLATFORM_PARITY.md |
| Evidence | PLATFORM_PARITY_MATRIX.md |
| Root cause | Not updated. |
| Recommended remediation | Replace with the audit matrix. |
| Complexity | Small |
| Suggested regression test | – |
| Dependencies | – |
| Confidence | High |

## PA26-014

**Finding ID F26-17 reused for two meanings**

| Field | Detail |
|---|---|
| Affected functionality | Documentation |
| Platform | – |
| Classification | Documentation issue |
| Severity | Low |
| Priority | P3 |
| Expected | Unique IDs. |
| Actual | Two meanings. |
| Reproduction | 0.26 findings register. |
| Source | docs/workout-preparation-0.26/FINDINGS_REGISTER.md |
| Evidence | PREVIOUS_FINDINGS_DISPOSITION.md |
| Root cause | Editing. |
| Recommended remediation | Renumber. |
| Complexity | Small |
| Suggested regression test | – |
| Dependencies | – |
| Confidence | High |

## PA26-015

**Backups have no integrity checksum; a renamed optional key is silently dropped**

| Field | Detail |
|---|---|
| Affected functionality | Backup |
| Platform | Shared |
| Classification | Data-integrity defect |
| Severity | Low |
| Priority | P3 |
| Expected | Corrupted or altered backups are detected. |
| Actual | 600-case fuzz: no data change on any refusal, but 18 renamed optional keys were accepted with that field dropped. |
| Reproduction | Audit026BackupFuzzTest. |
| Source | UserBackupDataJson / restore |
| Evidence | evidence/backup-fuzz.txt |
| Root cause | Lenient optional parsing, no checksum. |
| Recommended remediation | Add a content hash in the envelope; warn on unknown keys. |
| Complexity | Small |
| Suggested regression test | Fuzz with checksum. |
| Dependencies | – |
| Confidence | High |

## PA26-017

**Implausible imported summaries may count in weekly distance (H22-09)**

| Field | Detail |
|---|---|
| Affected functionality | Health imports |
| Platform | Shared |
| Classification | Unverified concern |
| Severity | Low |
| Priority | P3 |
| Expected | Implausible imports are excluded from totals. |
| Actual | Only ComparableRuns.plausible checks pace; weekly totals do not. |
| Reproduction | Not reproduced end-to-end. |
| Source | RecordingQuality.kt:186–192 |
| Evidence | RUNNING_AUDIT.md |
| Root cause | Unconfirmed. |
| Recommended remediation | Confirm with a fixture; apply plausibility to totals. |
| Complexity | Small |
| Suggested regression test | Implausible import fixture. |
| Dependencies | – |
| Confidence | Low |

## PA26-020

**Two similar prefill actions on the Android past-workout log**

| Field | Detail |
|---|---|
| Affected functionality | Historical logging |
| Platform | Android |
| Classification | UI/UX friction |
| Severity | Low |
| Priority | P3 |
| Expected | One clear action. |
| Actual | Two near-identical buttons. |
| Reproduction | Android log. |
| Source | HistoricalStrengthWorkoutForm.kt:393, :580 |
| Evidence | UI_UX_AND_ACCESSIBILITY_AUDIT.md |
| Root cause | Evolution. |
| Recommended remediation | Merge or relabel. |
| Complexity | Small |
| Suggested regression test | UI. |
| Dependencies | PA26-018 |
| Confidence | High |

## PA26-021

**Release version hard-coded 8 times in android.yml**

| Field | Detail |
|---|---|
| Affected functionality | CI |
| Platform | – |
| Classification | Technical debt |
| Severity | Low |
| Priority | P3 |
| Expected | Single source of version. |
| Actual | 8 literals. |
| Reproduction | Workflow. |
| Source | .github/workflows/android.yml |
| Evidence | ARCHITECTURE_AND_CI_AUDIT.md |
| Root cause | Manual updates. |
| Recommended remediation | Read version from Gradle. |
| Complexity | Small |
| Suggested regression test | Workflow dry run. |
| Dependencies | – |
| Confidence | High |

## PA26-022

**CI downloads hit HTTP 429; zero-job red runs on bot commits**

| Field | Detail |
|---|---|
| Affected functionality | CI |
| Platform | – |
| Classification | Release infrastructure |
| Severity | Low |
| Priority | P3 |
| Expected | Reliable CI. |
| Actual | Formatter jar and Maven Central 429s; runs 49445197647/49445197585 red with zero jobs. |
| Reproduction | Run history. |
| Source | .github/workflows |
| Evidence | ARCHITECTURE_AND_CI_AUDIT.md |
| Root cause | No caching of tool jars; bot commit trigger. |
| Recommended remediation | Cache, retry with backoff, skip bot commits. |
| Complexity | Small |
| Suggested regression test | – |
| Dependencies | – |
| Confidence | High |

## PA26-030

**Breaks shorter than 14 days get no return option; the next week keeps progressing**

| Field | Detail |
|---|---|
| Affected functionality | Running coaching |
| Platform | Shared |
| Classification | Coaching policy |
| Severity | Low |
| Priority | P3 |
| Expected | After a missed week, the next week repeats rather than exceeds the last completed load (or an option is offered). |
| Actual | R1: week 7 planned 66 min after a missed week following 59 min. |
| Reproduction | R1 journey. |
| Source | WeeklyCoaching.kt:526–540 (gap ≥ 14) |
| Evidence | journeys-running.txt (R1) |
| Root cause | Policy threshold. |
| Recommended remediation | Offer 'repeat last week' for 7–13 day gaps. |
| Complexity | Small |
| Suggested regression test | Gap 7/10/14 scenarios. |
| Dependencies | – |
| Confidence | High |
