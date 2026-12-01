# Claude checkpoint E · Progress and analytics design review

**Approved by the owner, with refinements 1–7; this folder now shows the refined screens.** These frames are actual captures of the redesigned
Android app at `5d2bf8e945962b5929516132c3e609e882418204` on branch `feature/rdd-ui-v2`. They are not mock-ups. Click any
image to open the original.

- **Before** is the published 0.17.0-test1 gallery (`docs/screenshots`).
- **Target:** there is no approved Progress-specific reference. Rows use the closest
  discipline reference for colour and hierarchy: Running 01, Strength 06, Bouldering 05.
- **After** frames come from `ProgressReviewTest` on an API 28 Pixel 4 emulator (1080 × 2280),
  captured from the Compose root. 200% uses a dark theme with the device font scale at 2.0.
- **Longitudinal fixture (relative to the capture date):**
  - **Running:** about seven months, three to four runs a week, pace improving about one
    second per kilometre a week, a two-week illness gap and an easy two-week return.
  - **Strength:** six months, twice weekly (bench, squat, deadlift, overhead press), with
    steady progression, a setback after the illness and a recovery.
  - **Bouldering:** twenty weekly sessions, the hardest send rising from V4 to V6 alongside
    failed attempts.
  - A new person with no records.

## Overview · hybrid athlete

Compact header and tabs. Running, strength and climbing this week side by side, then a Running, Strength and Bouldering section each (refinement 5).

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/progress.png"><img src="../../screenshots/progress.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/01_running_dark_navy_lime.png"><img src="../../design-reference/01_running_dark_navy_lime.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/progress-overview.png"><img src="after/light/progress-overview.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/progress-overview.png"><img src="after/dark/progress-overview.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/progress-overview.png"><img src="after/large/progress-overview.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Running · 12 weeks

The period's distance leads with its change against the previous 12 weeks and both date ranges, then the weekly chart.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/progress.png"><img src="../../screenshots/progress.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/01_running_dark_navy_lime.png"><img src="../../design-reference/01_running_dark_navy_lime.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/progress-running.png"><img src="after/light/progress-running.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/progress-running.png"><img src="after/dark/progress-running.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/progress-running.png"><img src="after/large/progress-running.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Running · figures

Average pace (lower is better), longest run, consistency (weeks with a run) and plan completion, each compared with the previous period where history allows.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/progress-dashboard-trends.png"><img src="../../screenshots/progress-dashboard-trends.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/01_running_dark_navy_lime.png"><img src="../../design-reference/01_running_dark_navy_lime.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/progress-running-figures.png"><img src="after/light/progress-running-figures.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/progress-running-figures.png"><img src="after/dark/progress-running-figures.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/progress-running-figures.png"><img src="after/large/progress-running-figures.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Running · 6 months

Six months including the two-week illness gap and the easy return.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/running-trends-distance.png"><img src="../../screenshots/running-trends-distance.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/01_running_dark_navy_lime.png"><img src="../../design-reference/01_running_dark_navy_lime.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/progress-running-6-months.png"><img src="after/light/progress-running-6-months.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/progress-running-6-months.png"><img src="after/dark/progress-running-6-months.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/progress-running-6-months.png"><img src="after/large/progress-running-6-months.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Strength · exercise progression

Recorded heaviest sets and estimated 1RM by week for one exercise; the setback and recovery are visible. No tonnage.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/progress-strength-focus.png"><img src="../../screenshots/progress-strength-focus.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/06_strength_dark_violet.png"><img src="../../design-reference/06_strength_dark_violet.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/progress-strength.png"><img src="after/light/progress-strength.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/progress-strength.png"><img src="after/dark/progress-strength.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/progress-strength.png"><img src="after/large/progress-strength.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Strength · figures

Workouts, working sets with change, recorded-best improvements and programme completion.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/strength-analytics.png"><img src="../../screenshots/strength-analytics.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/06_strength_dark_violet.png"><img src="../../design-reference/06_strength_dark_violet.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/progress-strength-figures.png"><img src="after/light/progress-strength-figures.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/progress-strength-figures.png"><img src="after/dark/progress-strength-figures.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/progress-strength-figures.png"><img src="after/large/progress-strength-figures.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Bouldering · sends

A new Progress tab for climbers: sends, problems and attempts, sessions, highest send, flashes, send rate and the grade distribution.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/bouldering-home-analytics.png"><img src="../../screenshots/bouldering-home-analytics.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/05_bouldering_dark_violet.png"><img src="../../design-reference/05_bouldering_dark_violet.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/progress-bouldering.png"><img src="after/light/progress-bouldering.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/progress-bouldering.png"><img src="after/dark/progress-bouldering.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/progress-bouldering.png"><img src="after/large/progress-bouldering.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Bouldering · hardest send by week

The hardest send by week, rising from V4 to V6, below the grade distribution (refinement 6).

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/bouldering-home-analytics.png"><img src="../../screenshots/bouldering-home-analytics.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/05_bouldering_dark_violet.png"><img src="../../design-reference/05_bouldering_dark_violet.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/progress-bouldering-progression.png"><img src="after/light/progress-bouldering-progression.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/progress-bouldering-progression.png"><img src="after/dark/progress-bouldering-progression.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/progress-bouldering-progression.png"><img src="after/large/progress-bouldering-progression.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Running · imperial units

A person who chose miles: average pace and its change read /mi, distances in miles (refinement 3).

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/progress-dashboard-trends.png"><img src="../../screenshots/progress-dashboard-trends.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/01_running_dark_navy_lime.png"><img src="../../design-reference/01_running_dark_navy_lime.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/progress-running-imperial.png"><img src="after/light/progress-running-imperial.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/progress-running-imperial.png"><img src="after/dark/progress-running-imperial.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/progress-running-imperial.png"><img src="after/large/progress-running-imperial.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## A new person

Instead of an empty chart: what to do, and what will appear once there is history.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/progress-dashboard-empty.png"><img src="../../screenshots/progress-dashboard-empty.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/03_workout_builder_light.png"><img src="../../design-reference/03_workout_builder_light.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/progress-empty.png"><img src="after/light/progress-empty.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/progress-empty.png"><img src="after/dark/progress-empty.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/progress-empty.png"><img src="after/large/progress-empty.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>
## Owner refinements (after approval)

1. **Compact header.** A one-line Progress header, tabs reading "Strength" (announced as
   "Strength training") and a single period row, so the first figure appears sooner.
2. **Change, not judgement.** Comparisons are neutral grey pills: more mileage, sets or sessions
   is not automatically better. Genuine personal records keep their recognition.
3. **Units.** Average pace and its change follow the person's metric or imperial choice
   (see the imperial row; `runningPaceAndItsComparisonUseThePersonsUnits` asserts "/mi").
4. **Thin history.** A zero or missing previous period shows no percentage. Insufficient
   history says "no earlier … to compare", and the current week is marked as in progress.
   Covered by `ProgressComparisonTest` (zero previous, rounding, level, neutral verdicts).
5. **Hybrid Overview.** Running, strength and climbing this week, then a section for each;
   the Bouldering section appears for people with climbing history.
6. **Evidence.** The earlier dark `progress-bouldering.png` and `progress-bouldering-charts.png`
   were identical: at 100% text the distribution already fits the first frame, so the second
   capture never scrolled. That capture is removed; the hardest-send-by-week chart now has
   its own frame (`progress-bouldering-progression`).
7. **Preserved.** Calculations, records, periods, drill-down and discipline colours are
   unchanged. No aggregate tonnage.

## What to look at

- Every tab answers three questions first: how much, how that compares with the previous
  equivalent period, and which dates are compared.
- Comparisons use an arrow and words in a neutral pill. Where no earlier period exists, the screen says so.
- **Running:** weekly trend with drill-down to the week's runs, then pace, longest run
  (opens the run), consistency and plan completion.
- **Strength:** chart-first exercise progression, recorded heaviest set and estimated 1RM,
  then working sets and recorded-best improvements. No tonnage.
- **Bouldering:** sends, highest send, flashes, send rate, grade distribution (tried and
  sent) and the hardest send by week.
- All figures come from the existing `DashboardAnalytics` and `ClimbingAnalytics`; the
  redesign presents and compares them and does not define new metrics.

## Verification scope

- **Passed on the API 28 emulator:** ProgressReviewTest in light, dark and 200% (3 tests
  each), ProgressComparisonTest (common tests), SharedDashboardScreenTest (14 tests) and TrainingTrendsScreenTest (8 tests).
- **Builds:** the debug app and instrumentation builds, scoped formatting, and the iOS Kotlin
  compile for the iOS simulator target.
- **Not yet verified:** full CI on this branch, running natively on iOS, physical devices,
  and manual TalkBack/VoiceOver.
