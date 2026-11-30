# UI redesign V2 · Phase 8 verification matrix (checkpoint G)

Every follow-up recorded for Phase 8 in checkpoints A–F, plus the owner's checkpoint G list.
Nothing recorded earlier is dropped: each row says how it was verified, its status and where
the evidence is.

Status values:
- **Verified**: checked with the evidence named.
- **Fixed**: a defect was found and corrected; the evidence shows the corrected state.
- **Deferred**: knowingly out of scope for this release, with the reason.
- **Unverified**: this environment cannot test it; the reason is stated.

Evidence locations: `docs/design-review/claude-g-integration/` (G captures and renders),
the earlier checkpoint review folders, CI runs on the integration pull request, and the named
tests.

| # | Item | From | How verified | Status | Evidence |
|---|---|---|---|---|---|
| 1 | Current-set and finish-workout accessibility in larger workouts (several exercises, 4+ sets) | A/B | New `GymNowScreenTest#largeWorkoutKeepsCurrentSetAndFinishReachable`: four exercises × four sets, fifth set being entered; current entry displayed, each saved set marked saved, Finish reachable, clickable, ≥ 48 dp | Verified (light, dark, 200%) | `large-workout-current-set`, `large-workout-finish` |
| 2 | Historical draft vs permanently saved set states unmistakably distinct | A/B | Draft sets used a tonal version of the saved tick (colour only) | Fixed: draft sets show an outlined note mark, saved sets a solid tick; state description unchanged | `StrengthSetTable.StateTick` |
| 3 | "Authored session" is fixture data, not athlete-facing developer terminology | A/B | Searched app and shared sources | Verified: appears only as a workout title in androidTest fixtures | — |
| 4 | Exercise card and optional rest-timer density | A/B | Large-workout captures; builder, programme and custom-builder cards | Fixed (cards); rest timer verified as one compact optional panel | `large-workout-finish`, `gym-builder-cards`, `programme-dated-workout` |
| 5 | Genuine new-PB notifications in the Gym Now summary | A/B | Owner decision | Deferred | Deferred enhancement; no records are invented |
| 6 | Full GymNowScreenTest class | C | Local run on the API 28 emulator, then CI API 28/35/36 | PENDING | PENDING |
| 7 | Checkbox-row interaction and accessibility on every `CheckRow` screen | C | Audited every checkbox and radio row | Fixed: shoe, race-result, assessment (checkbox and distance radios), manual-baseline, custom-exercise and logger warm-up rows are now one toggleable/selectable target; `CustomStrengthExerciseScreenTest` (4), `CoachOnboardingTest` (8), `Release05UiTest` (4) pass | code |
| 8 | Paused running metric contrast, light and dark | C | `CoachingScreenshotTest#capturesRefinedLiveStatistics…PausedStates` | Verified: dimmed figures remain legible; Resume filled, Finish & save outlined | `live-refined-paused`, `-dark` |
| 9 | Long-duration clocks, marathon distances, imperial units, compact devices | C | `capturesNarrowLongElapsedAtDoubleText…` (10:28:14, 42.20 km at 200% on a narrow window); imperial pace in `ProgressReviewTest` | Verified | `live-refined-narrow-*-large-font`, `progress-running-imperial` |
| 10 | Treadmill entry and recovery guidance consistent with redesigned running | C | Recovery renders (light, dark, 200%); treadmill from the main screenshot test | PENDING | `training-recovery*` |
| 11 | Physical-device GPS, background recording and native iOS | C | Not possible in this environment; iOS via CI simulator | Unverified (physical devices); iOS PENDING CI | — |
| 12 | Today density; meaningful rest-day actions stay prominent and accessible | C | Today renders | Verified: rest day keeps Run now / Gym now tiles and the next run; actions are full-size targets | `home`, `today-scrolled` |
| 13 | Larger climbing sessions: many problems, long names, both grade systems, long durations | D | New `SharedBoulderingScreenTest#largeSessionWithLongNamesAndBothGradeSystemsStaysReadable`: 30 problems, 80-character names, V-scale and Fontainebleau, 5 h 47 min, 80-character location; grades kept as entered | Verified (light, dark, 200%) | `climbing-large-*` |
| 14 | Strength dashboard Bouldering card in dark and at 200% | D | Test now honours the dark and 200% review modes | Verified | `strength-bouldering-card-dark`, `-large` |
| 15 | Progress comparisons: partial periods, zero baselines, incomplete imports, insufficient history | E | `ProgressComparisonTest`; `DashboardAnalyticsContractTest` (missing measurements, history needed, empty history); E captures | Verified | E review folder |
| 16 | Running and Bouldering chart labels, legends and units | E | Trend renders (pace /km, heart rate bpm, No runs / Not recorded legend, "Higher is faster"); Bouldering grade charts with legend | Verified | `running-trends-pace`, `running-heart-rate`, E bouldering frames |
| 17 | Builder and programme card density (badge duplication, rest/effort, details, actions, Start) | F/G | Badge + one-line rest/effort facts, full guidance behind Training details, badge read as the full instruction, compact move/remove cluster, top Start chip; custom builder cards matched | Fixed | `gym-builder-cards`, `programme-dated-workout`, `gym-multi-group-preview` |
| 18 | Equipment selector density | G | Grouped headings with selected counts; options unchanged | Fixed | `programme-equipment`, `-machines` |
| 19 | Visual sweep: Calendar, training plans, history and details, Recovery, race day, Dream Routes, Diagnostics, treadmill, forms and dialogs | F/G | PENDING | PENDING | PENDING |
| 20 | Instrumentation `ArrayIndexOutOfBoundsException` and recurring emulator failures | F/G | PENDING | PENDING | PENDING |
