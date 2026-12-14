# 0.25 Parts 8F.2, 8F.3 and 8F.4 — Strength dashboard, Progress analytics, exercise analytics

Branch `feature/0.25-strength-coaching`, draft PR #67. Starting head `7c2e3e73` (Codex 8E.3).
Commits: `2d9a49c5` (shared models), `15ef1669` (screens and hosts), and the review and
verification commit that adds this file. All commits use `[skip ci]`. No CI run, merge, version
change or release.

## 1. What changed for the person using the app

| Screen | Question it answers | Before | After |
| --- | --- | --- | --- |
| Strength tab | What did I train, what next, how is it going? | Hero, a 1RM chart, a figure grid, recent workouts and a muscle-group tonnage card. Largely the same content as Progress | Hero (Gym now, Log, Programme); **Next strength session** card; **Your training** with a This week / 4 weeks / 12 weeks selector, four KPIs, **Muscles trained** on the 23-region map, **Training notes**, **Recent PBs**, recent workouts; bouldering card and More detail kept |
| Progress → Strength | How has my training changed over time? | The same 1RM chart and figures as the Strength tab | Six periods (week, 4 weeks, 12 weeks, 6 months, 12 months, all) with **At a glance** KPIs and comparison; **Training over time** (workouts, working sets, volume, time); **Strength progression**; **PB history**; **Volume by exercise**; **Muscle training** with previous-period comparison; **Movement balance**; recent workouts |
| Exercise detail → Progress | How has this exercise developed? | A "PBs" tab listing record panels | The tab is now **Progress**. It holds per-exercise analytics adapted to the exercise (section 4), followed by the original record log. The log keeps its edit and delete actions and now says whether each record came from a workout or was entered manually |

Running, bouldering and the hybrid Overview tab keep their existing calculations. Navigation is
unchanged, apart from the new deep link to an exercise's Progress tab.

## 2. Shared calculation source

Every new figure comes from `StrengthAnalyticsEngine.snapshot` (8C/8F.1). Screen code does not
recalculate anything:

- `presentation/StrengthReport.build(snapshot, today, range)` — Strength dashboard and Progress figures.
- `strength/StrengthAchievements` — every PB count and list: Today, Strength, Progress and the legacy `DashboardAnalytics` counts.
- `presentation/StrengthCoachingNotes` — next session and training notes. These read the existing programme and recovery signals; they are not a second recommendation engine.
- `strength/ExerciseAnalytics.build(snapshot, exerciseId, exercise, variantId, today)` — the exercise Progress tab.

The UI keeps one snapshot for each history. `rememberStrengthSnapshot` caches a single entry,
keyed on the session list instance, the weights list instance and the day. Moving between the
Strength tab, Progress and exercise pages therefore reuses it, and any recorded, edited, deleted
or imported workout replaces it. Every card derives from that snapshot.

## 3. Metric inventory

"Unavailable" means the figure is hidden or shown as "—" with a reason. It is never shown as 0.

### Strength dashboard (8F.2) and Progress → Strength (8F.3)

| Metric | Where | Source | Data needed | Unit | Missing data | Limitations |
| --- | --- | --- | --- | --- | --- | --- |
| Workouts | Strength, Progress KPIs | `Report.workouts`, `previousWorkouts` | Strength sessions in the period | count; per-week rate | 0 only when the period genuinely has none. New users get an empty state instead | Comparison chip hidden when no equivalent earlier period exists (no history before it, or "All") |
| Working sets | KPIs, trend, workouts | `Report.workingSets`, `dropStages` | Non-warm-up sets (conventions §1) | sets; drop stages listed separately | as above | Mobility, stretches and warm-ups are excluded |
| Volume | KPIs, trend, volume by exercise | `Report.volumeKg`, `asRecordedVolumeKg`, `ExerciseSummary.loadVolumeKg` | Sets with a known load and load convention | kg (user's mass unit) | "—" with the reason; as-recorded loads are named separately | Excludes bodyweight, settings, bands, mobility, unknown pre-0.24 conventions. Labelled "known loads × repetitions", never "training stimulus" |
| New PBs | KPIs, Recent PBs, PB history | `StrengthAchievements.between` | Earlier comparable performance in the same history | count, record values | "No new personal bests" | Equals the Today count; first performance is a starting record, not a PB |
| Trend over time | Progress (and the Strength tab via the KPI ranges) | `Report.buckets` | Same as each measure | per day / week / month / quarter by range | Hollow stub for weeks without recorded duration; no line interpolation | Zero-based bars; exact value on selection; accessible summary |
| Typical workout time | Trend caption | `Report` duration buckets | Recorded durations | h/min | Workouts without a time are counted and named ("5 of 35 without a recorded time") | Never averaged as 0 |
| Muscles trained (direct) | Strength map, Progress map | `Report.regions` (`RegionExposure.directSets`, `workouts`) | Catalogue stimulus classification (8B) | sets per region, workouts per region | Regions with no direct sets are listed as such | Counts overlap by design (conventions §6); caption says they do not add up to the total and are not measured activation |
| Supporting involvement | Maps (lighter fill), text | `RegionExposure.indirectSets` | as above | listed, not summed into direct | — | Shown as "Supporting only", never as training sets |
| Previous-period region change | Progress map rows | `RegionExposure.previousDirectSets` | Equivalent earlier period | sets | Hidden without a comparable period | — |
| Strength progression | Progress | `Report.improved` (`ImprovedExercise`) | PB events in the period | new PBs per exercise | "No new personal bests in this period." | No universal strength score; each row opens that exercise |
| Volume by exercise | Progress | `Report.exercises` | Known loads | kg plus working sets and workouts | Exercises without known loads are listed by name below | Never mixes settings or bands into kg |
| Movement balance | Progress | `Report.pushPull`, `upperLower`, `unilateral`, `roles` | Catalogue movement roles | working sets (unit stated) | Hidden with no classified sets | Caption: no single right ratio; depends on goal |
| Next strength session | Strength | `StrengthCoachingNotes.nextSession` | Authored programme or legacy programme | date, focus, estimated minutes, exercises | Gym now/programme options when no programme | Duration estimate is the 8D estimator |
| Training notes | Strength | `StrengthCoachingNotes.notes` | Recorded sessions, planned runs | text | "Record a few workouts to see notes about what you have trained." | Always labelled "not measurements of fatigue or recovery"; no percentages or countdowns |
| Recent workouts | Strength, Progress | `Report.recent` | Sessions | date, working sets, time, volume, new PBs | Time and volume omitted when unknown | Opens the original workout |

### Exercise Progress tab (8F.4)

The profile comes from `ExerciseAnalytics.Profile`: weighted, bodyweight, assisted, setting
(machine/band/rope), duration, distance or mobility. Variants come from the 8E.3 configuration
ids, together with "not recorded", "each", "whole" and "as recorded". Unknown configurations are
never merged into a known one.

| Metric | Profiles | Source field | Unit | Missing data / limitation |
| --- | --- | --- | --- | --- |
| Best set / Most repetitions / Longest hold / Furthest | per profile | `Model.best` | kg × reps, reps, time, m | Only from logged performances in the selected variant |
| Estimated max | weighted, eligible exercises and rep ranges only | `Model.bestEstimate` | kg, marked "Estimate, not a lift" | Hidden when ineligible (e.g. dumbbell bench per conventions §4) |
| Workouts, last 12 weeks, last done | all | `workouts`, `workoutsLast12Weeks`, `lastDate` | count, date | — |
| Volume | weighted with known loads | `volumeKg` | kg | Hidden for settings, bodyweight, mobility, unknown conventions |
| Relative strength | weighted, with body weight recorded near the date | `relative` | × body weight | Hidden without a recent body-mass entry |
| Settings used | setting profile | `settingLabels` | labels as typed | Never converted to kg; "compare only on the same machine" |
| Trend | all but mobility | `sessions` | top set, estimate, reps, time or distance per workout | No trend for mobility; selection opens the workout |
| Best load at each repetition count | weighted | `repRecords` | kg | Only counts actually performed |
| PB history | all but mobility | `improvements` | record and previous value | Drop-stage rules per conventions §1/§4 |
| Recent workouts | all | `sessions` | sets, best set or longest hold | Mobility rows count sets, not working sets |
| Record log | all | `StrengthProgression.timeline` (unchanged) | as before | Folded behind "Show record log (N entries)" when longer than three |

## 4. Data integrity validation

`Analytics8FTest` (15 tests) checks the engine-level rules on synthetic histories:

- empty and single-workout histories;
- several weeks and multiple years;
- gym-only and hybrid users;
- unknown pre-0.24 load conventions;
- several Overhead March configurations;
- machine settings;
- bodyweight exercises;
- mobility-only training;
- manual PBs;
- missing effort and missing durations;
- range boundaries;
- edits and deletions (the snapshot is rebuilt from the edited list);
- PB-count consistency between Today, the report and `DashboardAnalytics`.

The rendered review in section 6 uses the same kinds of fixture.

Coaching behaviour is unchanged. The full shared-domain suite, including the 8A–8D simulation
baseline comparison, passes with `coaching-simulation-baseline.txt` untouched. The only
domain-text change is that the repeated-muscles note now lists regions in natural English
("Lats and glutes").

## 5. Performance

Measured with `AnalyticsPerformance025Test` on 624 workouts and 12,480 sets, on the development
JVM (see `analytics-benchmark.txt`):

- Snapshot, the first-load cost: 23.2 ms.
- Strength dashboard report and notes: 4.8 ms.
- Progress range switch: 1.8 ms (week), 3.1 ms, 5.4 ms, 8.7 ms, 9.1 ms, and 19.5 ms (all history).
- One exercise page: 2.4 ms.

The pre-8F dashboard calculation took 17–21 ms on the same fixture.

The snapshot is built during composition, as the previous dashboard calculation was. One shared
cache entry stops each screen from rebuilding it. Moving it off the main thread would add a
loading frame; that is recorded as F25-33 and depends on device profiling in 8H. No phone
measurements were taken here.

## 6. Visual review

The screenshot package is in [8f-screenshots/](8f-screenshots/). It was rendered from the real
shared composables on a temporary desktop Compose target at 412 dp, 2× density. That target is
not committed. The harnesses are kept as `Shots8F.kt.txt` and `ShotsBefore.kt.txt`. The fixtures
are clearly synthetic: 26 weeks of A/B/C sessions, with "today" set to 17 March 2027.

The package covers:

- **Strength:**
  - established user (light, dark, 200 % text, 360 dp);
  - gym-only, hybrid and empty states;
  - week range.
- **Progress → Strength:**
  - 12 weeks (light and dark), 12 months, all history with the volume trend;
  - 200 % text;
  - empty state.
- **Exercise Progress tab:**
  - barbell bench (light, dark, 200 %);
  - dumbbell bench, including the "as recorded" pre-0.24 history;
  - unilateral split squat;
  - pull-up;
  - machine settings (lat pulldown);
  - Q-Rope;
  - Overhead March with one dumbbell and with two kettlebells;
  - plank (duration);
  - pigeon stretch (mobility);
  - sparse history.
- **Before and after:** `compare-strength`, `compare-progress` and `compare-exercise-bench`, with the before side rendered from `7c2e3e73`.

Issues found by inspecting the renders and fixed before commit:

1. Record values ("20 kg for 10 repetitions") squeezed exercise names into one-word lines. Value columns are now limited to a share of the row, and tiles and rows use the compact "20 kg × 10".
2. On an exercise page, PB history repeated the exercise name on every row. It now leads with the record type.
3. The full record log (39 entries for bench) doubled the page length. It is now folded when longer than three entries.
4. Mobility rows said "0 working sets". They now say "2 sets" and give the longest hold.
5. At 200 % text the hero title broke "Strength" mid-word. It steps down one type size above 1.5× font scale; this applies to every hero.
6. The next-session card repeated the hero's Gym now and Log workout buttons. It now offers only the programme action. The duplicate would also have broken existing instrumented tests that expect one "Log workout" node.
7. Training-note wording now reads "Lats and glutes".

Accepted as is: the exercise tab row scrolls to keep Progress visible, so "Overview" is partly
off screen at 412 dp. This is standard scrollable-tab behaviour, and the four-tab set has not
changed.

## 7. Platform status

- **Android:**
  - production, the unit suites and the instrumented sources compile;
  - instrumented tests were updated for the new screens (`SharedDashboardScreenTest`, `ProgressReviewTest`, `SharedExerciseDetailTest`, `ExerciseLibraryDesignTest`, `CoachingScreenshotTest` with unchanged capture names);
  - they were not run, because no emulator is available here. They run in 8H full CI.
- **iOS:** the shared composables are used unchanged. The iOS routes are:
  - `IosRoute.ExerciseProgress`;
  - the exercise library's `initialSection`;
  - `openExercise` on both dashboards and on the record screen.

  They are written but **not compiled**, because this environment has no Xcode. Compilation and the coordinator test (37 routes) run in 8H Apple CI (F25-32). Parity is not claimed until then.
- **Accessibility:**
  - every chart has a text summary and a live-region readout;
  - 48 dp previous/next controls;
  - selection uses ✓ and selected semantics;
  - the muscle maps have a text legend and listed regions;
  - comparison chips carry ▲/▼/■ symbols, not colour alone.

  TalkBack and VoiceOver on devices remain F25-22.

## 8. Findings

- **F25-24** (no per-exercise or anatomical analytics) is resolved in the draft. The engine and all three interfaces are implemented and validated locally. Device and CI validation stay with 8H.
- New findings F25-31 to F25-34 are recorded in the [findings register](FINDINGS_REGISTER.md).
- These findings are untouched by 8F: F25-13, F25-19, F25-20–22, F25-23, F25-27, F25-28; short-session core and unilateral coverage; six-week repetition; the Gym Now arms focus; and owner approval of the 68 illustrations.
