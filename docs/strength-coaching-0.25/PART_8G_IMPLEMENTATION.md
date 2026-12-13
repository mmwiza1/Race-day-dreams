# 0.25 Part 8G — Coaching hardening, analytics reliability and platform parity

Branch `feature/0.25-strength-coaching`, draft PR #67. 8G started from `6073adcf`. Every commit uses
`[skip ci]`. No CI, merge, version change or release was triggered. There is no database schema change.

Status words used below:
- **Implemented**
- **Locally verified** (JVM/Android unit tests and compilation here)
- **Platform verification outstanding** (CI, emulator or Xcode in 8H)
- **Physical-device outstanding**
- **Owner acceptance outstanding**
- **Deferred with justification**

## Commits

| Commit | Content |
|---|---|
| `8826b93a` | F25-31 one PB rule for history badges; F25-33 snapshot off the main thread, linear snapshot and report buckets |
| `1a9685c2` | F25-28 home dumbbell press; F25-27 upper-back work without pulling equipment; short-session core and single-leg coverage |
| `4575c8c6` | F25-23 one progression evidence rule; runners keep single-leg work before core in short sessions |
| `903130dc` | Gym Now arms focus leads with direct biceps and triceps work |
| `6076762c` | F25-13 schedule-aware missed strength session advice on Today |
| `25686ed7` | §10 lighter week from continuity needs evidence of accumulated demand |
| `93dc322e` | F25-19 settle keyboard and layout before the Gym Now saved-set assertion |
| `d87e40bf` | iOS compile blocker found in 8G: missing `JvmOverloads` import from the 8E.3 integration |
| `4aec9ad9` | F25-20 iOS historical PB entry and history; F25-21 persisted iOS past-workout draft |

## 8G.1 — Coaching and analytics hardening

### F25-31 PB consistency — Implemented, locally verified

- `StrengthAchievements.byWorkout` is now the only source of the "New personal best" badge in Android workout history.
  - It derives from the shared 8C record engine (`StrengthRecords`).
  - Each workout is compared with the history that came before it, never with today's all-time best.
- The legacy timeline no longer awards badges. Manually entered historical PBs still take part as preceding evidence, through the same engine.
- Configuration, load basis, count basis, drop-set stage eligibility, setting-only sets and mobility exclusions are all inherited unchanged from the engine.
- Tests: `Hardening8GTest` (4 tests). They cover:
  - history badges agreeing with Today, Strength and Progress;
  - chronological recalculation after insertion, edit and deletion;
  - separate histories per configuration, with mobility and setting-only sets excluded;
  - drop stages never merging loads.

### F25-33 analytics off the UI thread — Implemented, locally verified; mobile timing outstanding

- `SnapshotCache` in `StrengthInsights.kt` holds one shared deferred snapshot per input revision.
  - Snapshots above 600 sets build on `Dispatchers.Default`; small datasets stay synchronous, so there is no loading flash.
  - A newer revision supersedes and cancels the older build, so an older result can never overwrite a newer one.
  - Deleted workouts cannot reappear, because the key is the input list identity and revision.
  - `AnalyticsLoading()` is shown while a large snapshot builds.
- The snapshot is now built in one linear pass, and report buckets in one pass per period.
- Tests: `SnapshotCacheTest` (3 tests: concurrent requests share one build; a newer input supersedes an older build, which is never cached; a changed day or body weight rebuilds).

Benchmarks (desktop JVM, median; full series in `analytics-benchmark.txt`):

| Dataset | Snapshot before 8G | Snapshot after 8G | All-history report before | After |
|---|---|---|---|---|
| 240 sets | 1.6 ms | 0.1 ms | 2.1 ms | 0.5 ms |
| 12,480 sets | 35.0 ms | 7.1 ms | 35.3 ms | 19.0 ms |
| 41,600 sets | 563 ms | 22.9 ms | 162 ms | 76.9 ms |

Desktop numbers do not establish phone performance. The 8H acceptance includes a Galaxy S24 check with a large history.

### F25-13 missed sessions — Implemented, locally verified

`MissedStrengthSessions.review` produces at most one card on Today/Strength. It is advice only: it never moves, compresses, doubles or deletes a planned session.

- **Missed:** a planned session earlier in this coaching week with no completion and no strength workout logged that day.
- **Break of 21+ days:** no make-up is offered ("Welcome back…"). The programme rebuild path from 8D handles returns.
- **Race week:** no make-up is offered.
- **Otherwise:** the most recent missed session is suggested for the first day from today to Sunday that meets all of these:
  - it is an available day;
  - it has no planned or logged session;
  - for a lower-body session, no demanding run that day or the next, and no adjacent planned lower session.
  - If no day qualifies: "Skip it and continue with the plan."
- **Several missed sessions:** only one is offered; the others are explicitly skipped, not doubled up.
- Tests: `Missed8GTest` (6 tests).

### F25-23 progression advisor consolidation — Implemented, locally verified

- `StrengthProgressionAdvisor.evidence(exercise, set)` is the one definition of progression evidence.
  - It excludes warm-ups, drop stages, setting-labelled sets and exercises that don't count towards strength analytics.
  - It keeps only the latest configuration.
- `StrengthTargetProgression` uses the same rule.
- Missing effort is never read as low effort.
  - **Recorded effort:** two sessions at the top of the range with effort at or below the cap.
  - **No effort recorded:** three sessions, and the message says "Effort was not recorded…".
- A single workout never triggers an increase.
- Tests: `Progression8GTest` (5 tests).

### F25-27 bodyweight pulling — Implemented, limitation accepted

When no pulling exercise is eligible, an `upperBack` slot adds prone Y raises or band pull-aparts. The note says plainly that these are not equivalent to rows or pull-ups, and names the equipment that would allow them. Baseline P6b: bodyweight sessions went from 24–30 to 30–36 estimated minutes of 45.

### F25-28 home dumbbell press — Implemented, locally verified

0.24 catalogue additions are now metadata-routed in `GymProgrammeGenerator.available()`. A flat-bench home profile now gets `tall-kneeling-overhead-press` (adjustable bench not required) instead of `bench-dip`.

### §9 short-session coverage — Implemented, locally verified

Sessions of 30 minutes or less use a full-body short template:

| Position | Non-runners | Runners |
|---|---|---|
| 1 | power | power |
| 2 | squat or single-leg main | squat or single-leg main |
| 3 | push | push |
| 4 | pull | pull |
| 5 | core | single-leg |
| 6 | single-leg | core |
| 7 | second pull | second pull |
| 8 | second push | second push |

- A pull is never dropped: an unfilled main pull slot promotes the other plane.
- Alternate 30-minute sessions and single-leg days use 2 sets.
- 20-minute sessions prefer bilateral, non-barbell variations.

Baseline (30 min, full gym): CORE and UNILATERAL coverage go from NO to yes.

Limitation: 20-minute full-gym sessions fit 3 mains (about 1,134 s of 1,200) and no core.

### §10 six-week progression and lighter weeks — Implemented, locally verified

- The continuity lighter week (week 6) now needs both:
  - 6+ continuous weeks of training;
  - and evidence of accumulated demand: either 6+ recorded working sets averaging RPE ≥ 7.5, or a demanding block (4+ days, or a non-beginner strength/power goal).
- Comfortable continuity gets no forced lighter week.
- In-block structure stays a stable repeated week, per owner decision F25-26/3.4.
- Examples (baseline P11a and the `Generation025Test.lighterWeeksAreAdaptiveNotUnconditional` cases):
  - **9 continuous weeks, strength goal:** weeks 1–5 are 15–18 sets at max RPE 8; week 6 is 10–12 sets at max RPE 7, noted "…and the block itself is demanding".
  - **Comfortable history (general goal, 3 days, no high effort):** all six weeks unchanged.
  - **Recorded RPE 8 history:** week 6 is lighter, noted "…at a recorded effort averaging RPE 8".

### §11 Gym Now arms focus — Implemented, locally verified

Direct biceps and triceps exercises are interleaved first (favourites first, then loadable before band-only), followed by compound arm work, then the rest. Baseline G6 went from chin-up / close-grip bench / bench dip to barbell curl / dumbbell overhead extension / cable curl.

Limitation: kettlebell-only and bodyweight-only arms sessions are thin. There is no kettlebell curl, and no beginner bodyweight triceps option; a bodyweight beginner arms request is refused with "No exercise fits…".

### F25-34 tab row — Assessed; accepted without change

The scrollable tab row centring is standard Material behaviour. Fixed tabs would truncate labels at 200% text.

### Simulations (before → after)

The baselines were regenerated only for the intended changes. Each diff was reviewed before regeneration; previous expectations were never edited to pass.

| Scenario | Before 8G | After 8G | Expected | Finding |
|---|---|---|---|---|
| P dumbbell home, Wed | bench-dip, bodyweight-squat filler | tall-kneeling overhead press | Press available at home | F25-28 resolved |
| P bodyweight | no upper-back work; "Trunk work fills" note | prone Y raise every session; honest note | Honest alternative | F25-27 accepted |
| 30 min full gym | UNILATERAL=NO, CORE=NO | both yes, 2-set compact days | Coverage within time | §9 resolved |
| G1 30 min beginner | hip-thrust before plank | plank before hip-thrust | Non-runner core before single-leg | §9 order |
| G4 bodyweight Gym Now | single-leg glute bridge | prone Y raise | Upper-back replacement | F25-27 |
| G6 arms | chin-up, CGBP, bench dip | barbell curl, DB overhead extension, cable curl | Direct arm work first | §11 resolved |
| P11a strength profile | lighter week on continuity alone | lighter week because the block is demanding | Adaptive | §10 resolved |
| Eligibility report | 69 distinct selected | 77 distinct selected | Wider safe use | — |

## 8G.2 — iOS parity and reliability

### F25-19 Gym Now visibility assertion — Test synchronisation implemented; execution outstanding

- **Cause analysis:** the failing assertion ran while the soft keyboard was closing, and `strength-set-saved-1` could be laid out below the visible area.
- **Change:** `Espresso.closeSoftKeyboard()`, then `waitForIdle()`, then one chain of `performScrollTo().assertIsDisplayed().assert(contentDescription…)`. The duplicate assertion was removed. The test compiles.
- **Not resolved until:** 8H runs the test on API 28/35/36, ideally repeated, and it passes.

### F25-20 iOS historical PB entry and full PB history — Implemented; iosMain type-checks; Xcode outstanding

- New screen `SharedHistoricalPbScreen` (sharedUi common) and new iOS route `IosRoute.StrengthHistoricalPbs` ("Historical PBs").
  - "PBs & progression → full PB history" now opens it instead of workout history.
  - It lists every self-reported entry with edit and confirmed delete, plus a link to workout history.
- The form follows Android's rules:
  - measurement profile;
  - unit conversion to kilograms;
  - EXACT / APPROXIMATE / UNKNOWN date precision;
  - no future dates;
  - configuration exercises must be logged as a past workout.
- Saving and deleting go through the existing `StrengthCoordinator.saveHistorical` / `deleteHistorical`. No storage change.
- Tests: `HistoricalPbFormTest` (4 tests). The iOS route count test was updated (37 → 38 routes).

### F25-21 iOS past-workout draft persistence — Implemented; iosMain type-checks; device check outstanding

- `HistoricalLogDraft` keeps the unsaved form in the existing retained input store that Gym Now uses for typed sets (NSUserDefaults on iOS).
  - There is one draft per target: a new workout, or each edited workout.
  - It holds date, duration, notes, saved exercise groups and the exercise in progress.
- On reopen the entries are restored, with a "Discard unsaved entries" action. The draft is cleared on save or delete.
- An unreadable draft is dropped, never a crash. Drafts are input only, never workout evidence.
- Android's existing form and its saved-state draft are unchanged.
- Tests: `HistoricalLogDraftTest` (2 tests). The new codec `StrengthEvidenceJson.encode/decodeExerciseSets` reuses the existing set encoding.

### §17 configuration picker parity — Verified by source; device check outstanding

These iOS surfaces render the same shared `ExerciseConfigurationPicker`:
- Gym Now (`SharedGymWorkoutScreen` via `AppleGymScreen`);
- the past-workout log (`SetEquipmentChoice` in `SharedHistoricalStrengthLog`);
- the exercise library technique (`ConfigurableExerciseTechnique` in `AppleExerciseLibrary`).

Configuration-specific analytics come from the shared engine. No code change was needed.

### F25-32 iOS compilation — Partly verified locally; Xcode outstanding

- `:sharedUi:compileIosMainKotlinMetadata` now succeeds on Linux. It type-checks every iosMain source against common code, including the 8F and 8G routes.
- Running it found a **genuine iOS build blocker** introduced by the 8E.3 integration: `@JvmOverloads` was used in common `SetDetailsPolicy` without an import. JVM and Android resolve it; Kotlin/Native does not. It is fixed in `d87e40bf`.
- Still required in 8H (macOS):
  - native framework link;
  - Apple shared tests;
  - iOS UI tests;
  - device build.

### §19 accessibility

- **New controls:**
  - touch targets are at least 48 dp (`CoachSpace.Touch`), plus the 56 dp primary button;
  - all actions are text buttons with visible labels;
  - errors are in text, using the error colour plus the message;
  - the restored-draft notice is a polite live region;
  - delete uses a confirmation dialog.
- **Missed-session card:** a `SemanticCard` with title and message as text, so status is not shown by colour alone.
- **Not done here:** TalkBack, VoiceOver and Dynamic Type were not exercised; there is no device. See the checklist in [RELEASE_ACCEPTANCE_0.25.md](RELEASE_ACCEPTANCE_0.25.md).

### §20 data compatibility

- **No schema or stored-format change.** Historical PBs and workouts use the existing repositories and codecs. The draft lives in the retained input store, not the database or backups.
- **Missed-session advice and lighter-week rules** read data only. Saved programmes are never rewritten. Existing programmes keep their stored sessions; the new generation rules apply only to newly generated or rebuilt programmes.
- **Historical records are not reinterpreted.** Unknown configurations and pre-0.24 ambiguous load bases keep their 8C handling.

## Local validation (final run at `4aec9ad9`)

| Check | Result |
|---|---|
| `:sharedDomain:jvmTest` | 858 tests, 0 failures |
| `:sharedStorage:jvmTest` | 708 tests, 0 failures |
| `:sharedUi:testDebugUnitTest` | 64 tests, 0 failures |
| `:domain:test` (retained Java suites) | BUILD SUCCESSFUL |
| `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin` | pass |
| `:sharedUi:compileIosMainKotlinMetadata` | pass (after `d87e40bf`) |
| `scripts/format-code.py --check` | 96 files checked, clean |
| Coaching simulation and eligibility baselines | regenerated only for the intended changes above |

Not run here:
- Android instrumented tests (no emulator);
- iOS native build and tests (no Xcode);
- physical-device accessibility.

## Accepted non-blocking limitations

- **20-minute full-gym sessions:** 3 mains, no core.
- **Gym Now arms:** thin options with kettlebell-only or bodyweight-only equipment.
- **Bodyweight-only programmes:** upper-back substitutes, not true pulls (stated in the note).
- **Six-week blocks:** a stable repeated week (owner decision).
- **Suspension trainer:** no label for it in the equipment list (unchanged from 0.24).
- **F25-34:** scrollable tab row (accepted).
