# Claude checkpoint C · Running and Today design review

**Approved on 29 November with two refinements, now applied.** Pause/Resume is the filled
primary control and Finish & save an outlined secondary that keeps its confirmation. In the
route view, distance, elapsed time and pace sit above the route. The live-run frames below
were recaptured after these refinements. These frames are actual captures of the redesigned
Android app at `554522016c7050c231a75581d28eb08224db845e` on branch `feature/rdd-ui-v2`. They are not mock-ups. Click any
image to open the original.

- **Before** is the published 0.17.0-test1 gallery (`docs/screenshots`), using the
  closest published frame where an exact match does not exist.
- **Target** is one of the owner-approved references; both running references are
  dark concepts with a map. The app records an offline route outline only, so no street
  map is drawn.
- **After** frames come from instrumented tests on an API 28 Pixel 4 emulator
  (1080 × 2280), captured from the Compose root. 200% uses a dark theme with doubled
  font scale.
- **Fixture data:**
  - A free run of 4.10 km at 0:17:42 with heart rate 152 bpm.
  - An 800 m repetition session paused in repetition 2 at 3.25 km.
  - A 3.3 km irregular park loop for the route.
  - A 5 km planned easy run and a saved 5 km treadmill run.
  - A 10.24 km run in 0:52:41 with heart rate 148/171 bpm.

## Live run · free run

Recording a free run: distance leads at a fixed size, elapsed time and current pace follow, active time, average pace and heart rate share one strip, and Pause and Finish & save are pinned within reach.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/live-refined-statistics.png"><img src="../../screenshots/live-refined-statistics.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/01_running_dark_navy_lime.png"><img src="../../design-reference/01_running_dark_navy_lime.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/live-free-run.png"><img src="after/light/live-free-run.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/live-free-run.png"><img src="after/dark/live-free-run.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/live-free-run.png"><img src="after/large/live-free-run.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Live run · interval in progress

Repetition 2 of an 800 m session: the step card shows step 4 of 7, 250 m remaining, the target pace and what follows.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/live-coach.png"><img src="../../screenshots/live-coach.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/04_running_dark_green_purple.png"><img src="../../design-reference/04_running_dark_green_purple.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/live-interval.png"><img src="after/light/live-interval.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/live-interval.png"><img src="after/dark/live-interval.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/live-interval.png"><img src="after/large/live-interval.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Live run · target pace and figures

Scrolled to the existing pace-range gauge, the supporting figures and the details and GPS sections.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/live-refined-statistics-dark.png"><img src="../../screenshots/live-refined-statistics-dark.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/04_running_dark_green_purple.png"><img src="../../design-reference/04_running_dark_green_purple.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/live-interval-details.png"><img src="after/light/live-interval-details.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/live-interval-details.png"><img src="after/dark/live-interval-details.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/live-interval-details.png"><img src="after/large/live-interval-details.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Live run · paused

Paused is unmistakable: PAUSED pill, banner, dimmed distance and pace, Resume as the primary action. Elapsed time stays bright because it keeps counting.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/live-refined-paused.png"><img src="../../screenshots/live-refined-paused.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/01_running_dark_navy_lime.png"><img src="../../design-reference/01_running_dark_navy_lime.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/live-paused.png"><img src="after/light/live-paused.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/live-paused.png"><img src="after/dark/live-paused.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/live-paused.png"><img src="after/large/live-paused.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Live run · route

The offline route outline of a 3.3 km park loop, with distance, elapsed time and pace beneath it.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/live-refined-route.png"><img src="../../screenshots/live-refined-route.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/04_running_dark_green_purple.png"><img src="../../design-reference/04_running_dark_green_purple.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/live-route.png"><img src="after/light/live-route.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/live-route.png"><img src="after/dark/live-route.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/live-route.png"><img src="after/large/live-route.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Live run · finish approval

Finishing still asks first; saving is the filled action and Keep recording dismisses.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/live-refined-statistics.png"><img src="../../screenshots/live-refined-statistics.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/01_running_dark_navy_lime.png"><img src="../../design-reference/01_running_dark_navy_lime.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/live-finish-confirm.png"><img src="after/light/live-finish-confirm.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/live-finish-confirm.png"><img src="after/dark/live-finish-confirm.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/live-finish-confirm.png"><img src="after/large/live-finish-confirm.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Record a run

One dominant start card replaces the plain button and checkbox list.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/record-run.png"><img src="../../screenshots/record-run.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/01_running_dark_navy_lime.png"><img src="../../design-reference/01_running_dark_navy_lime.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/run-start.png"><img src="after/light/run-start.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/run-start.png"><img src="after/dark/run-start.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/run-start.png"><img src="after/large/run-start.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Record a run · audio and haptics

Options are grouped and left aligned; each row is one touch target.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/record-run.png"><img src="../../screenshots/record-run.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/03_workout_builder_light.png"><img src="../../design-reference/03_workout_builder_light.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/run-start-settings.png"><img src="after/light/run-start-settings.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/run-start-settings.png"><img src="after/dark/run-start-settings.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/run-start-settings.png"><img src="after/large/run-start-settings.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Today · planned run

Today's run with stronger figures and the 64 dp start action shared with the live screen.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/home.png"><img src="../../screenshots/home.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/01_running_dark_navy_lime.png"><img src="../../design-reference/01_running_dark_navy_lime.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/piece4-today.png"><img src="after/light/piece4-today.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/piece4-today.png"><img src="after/dark/piece4-today.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/piece4-today.png"><img src="after/large/piece4-today.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Planned workout

The planned workout screen with the same start action.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/run-now.png"><img src="../../screenshots/run-now.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/03_workout_builder_light.png"><img src="../../design-reference/03_workout_builder_light.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/piece4-planned-workout.png"><img src="after/light/piece4-planned-workout.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/piece4-planned-workout.png"><img src="after/dark/piece4-planned-workout.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/piece4-planned-workout.png"><img src="after/large/piece4-planned-workout.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Run detail · saved treadmill run

A run saved in the full app: the summary reuses the live hero distance and split figures.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/run-summary-refined.png"><img src="../../screenshots/run-summary-refined.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/01_running_dark_navy_lime.png"><img src="../../design-reference/01_running_dark_navy_lime.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/piece4-run-summary.png"><img src="after/light/piece4-run-summary.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/piece4-run-summary.png"><img src="after/dark/piece4-run-summary.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/piece4-run-summary.png"><img src="after/large/piece4-run-summary.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Run summary · 10 km with heart rate

A 10.24 km run in 52:41 with recorded heart rate.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/run-summary-refined.png"><img src="../../screenshots/run-summary-refined.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/01_running_dark_navy_lime.png"><img src="../../design-reference/01_running_dark_navy_lime.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/run-summary.png"><img src="after/light/run-summary.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/run-summary.png"><img src="after/dark/run-summary.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/run-summary.png"><img src="after/large/run-summary.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Run summary · heart rate

Average and maximum recorded heart rate in one divided strip.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/run-summary-refined-dark.png"><img src="../../screenshots/run-summary-refined-dark.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/01_running_dark_navy_lime.png"><img src="../../design-reference/01_running_dark_navy_lime.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/run-summary-heart-rate.png"><img src="after/light/run-summary-heart-rate.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/run-summary-heart-rate.png"><img src="after/dark/run-summary-heart-rate.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/run-summary-heart-rate.png"><img src="after/large/run-summary-heart-rate.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>
## What to look at

- One hierarchy before, during and after a run: distance largest, then elapsed time and
  pace, then supporting figures in one divided strip.
- Recording and paused are distinct at a glance. Resume becomes the primary control
  when paused. Elapsed time stays bright because it keeps counting.
- Controls are large pills pinned to the bottom, with icons as well as words.
- 200% text: the distance stays the largest figure, the state pill moves to its own
  line, figures and controls stack. Nothing is clipped.

## Verification scope

- **Passed** on the API 28 emulator in light, dark and 200%:
  - the live-run review flow (free run, interval, paused, route, finish);
  - the 10 km summary;
  - Today, the planned workout and the saved treadmill run in the full app;
  - Record a run in the full app.
- **Also passed:**
  - the existing live-panel tests: SharedActiveRunPanel (3), ActiveRunPanel (2) and
    LiveRunningRefinement (3);
  - RunSummaryPresentation (4) and RecordedWorkoutPresentation (2);
  - the debug app and instrumentation builds, and scoped formatting.
- **Interrupted runs:** the software emulator's system server locked up twice. Those
  runs were repeated after a cold restart; no app failure was involved.
- **Not completed:** the full GymNowScreenTest class did not finish within its time limit.
- **Not yet verified:**
  - full CI on this branch;
  - native iOS, including its live-run UI tests (the "Step 1 of 3" label they look for
    is now its own text);
  - physical devices and real GPS;
  - manual TalkBack/VoiceOver.
