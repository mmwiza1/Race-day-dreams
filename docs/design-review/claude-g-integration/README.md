# Claude checkpoint G · Phase 8 integration review

**Awaiting the owner's final review.** Actual captures of the Android app on `feature/rdd-ui-v2`, not mock-ups.
See the [Phase 8 verification matrix](../../UI_REDESIGN_V2_PHASE8.md) and the handoff's "Claude checkpoint G" section.

- **After** frames: focused tests on an API 28 emulator (1080 × 2280). 200% uses a dark theme and the device font scale at 2.0.
- **Sweep** (`sweep/`): actual renders from the app's own screenshot tests at the CI display size (540 × 1200, density 210), used to find inconsistencies. Files ending `-fixed` show the corrected screen.
- **Found** (`found/`): renders taken before a G fix, kept as evidence of what was corrected: teal Strength cards in the programme builder, the older custom-builder cards and the Calendar list header.
- Final renders of every screen (including race day, shoes, data sources, run recording and treadmill) come from the CI canonical gallery on the integration pull request.

## Generated workout · top of the list

Start chip at the top; Edit choices and Regenerate stay compact.

<table>
<tr><th>Light</th><th>Dark</th><th>200% text</th></tr>
<tr>
<td><a href="after/light/gym-multi-group-preview.png"><img src="after/light/gym-multi-group-preview.png" width="160" alt="Generated workout · top of the list, light"></a></td>
<td><a href="after/dark/gym-multi-group-preview.png"><img src="after/dark/gym-multi-group-preview.png" width="160" alt="Generated workout · top of the list, dark"></a></td>
<td><a href="after/large/gym-multi-group-preview.png"><img src="after/large/gym-multi-group-preview.png" width="160" alt="Generated workout · top of the list, large"></a></td>
</tr>
</table>

## Generated workout · exercise cards

Badge (read as the full instruction), one line of rest and effort, Training details, Replace.

<table>
<tr><th>Light</th><th>Dark</th><th>200% text</th></tr>
<tr>
<td><a href="after/light/gym-builder-cards.png"><img src="after/light/gym-builder-cards.png" width="160" alt="Generated workout · exercise cards, light"></a></td>
<td><a href="after/dark/gym-builder-cards.png"><img src="after/dark/gym-builder-cards.png" width="160" alt="Generated workout · exercise cards, dark"></a></td>
<td><a href="after/large/gym-builder-cards.png"><img src="after/large/gym-builder-cards.png" width="160" alt="Generated workout · exercise cards, large"></a></td>
</tr>
</table>

## Generated workout · start

The full Start action after the cards.

<table>
<tr><th>Light</th><th>Dark</th><th>200% text</th></tr>
<tr>
<td><a href="after/light/gym-generated-start.png"><img src="after/light/gym-generated-start.png" width="160" alt="Generated workout · start, light"></a></td>
<td><a href="after/dark/gym-generated-start.png"><img src="after/dark/gym-generated-start.png" width="160" alt="Generated workout · start, dark"></a></td>
<td><a href="after/large/gym-generated-start.png"><img src="after/large/gym-generated-start.png" width="160" alt="Generated workout · start, large"></a></td>
</tr>
</table>

## Programme preview

The preview straight after generation.

<table>
<tr><th>Light</th><th>Dark</th><th>200% text</th></tr>
<tr>
<td><a href="after/light/programme-preview.png"><img src="after/light/programme-preview.png" width="160" alt="Programme preview, light"></a></td>
<td><a href="after/dark/programme-preview.png"><img src="after/dark/programme-preview.png" width="160" alt="Programme preview, dark"></a></td>
<td><a href="after/large/programme-preview.png"><img src="after/large/programme-preview.png" width="160" alt="Programme preview, large"></a></td>
</tr>
</table>

## Programme · dated workout

Badge, short facts, Training details; Edit, Progression and Swap chips, then the compact move and remove cluster.

<table>
<tr><th>Light</th><th>Dark</th><th>200% text</th></tr>
<tr>
<td><a href="after/light/programme-dated-workout.png"><img src="after/light/programme-dated-workout.png" width="160" alt="Programme · dated workout, light"></a></td>
<td><a href="after/dark/programme-dated-workout.png"><img src="after/dark/programme-dated-workout.png" width="160" alt="Programme · dated workout, dark"></a></td>
<td><a href="after/large/programme-dated-workout.png"><img src="after/large/programme-dated-workout.png" width="160" alt="Programme · dated workout, large"></a></td>
</tr>
</table>

## Equipment selector

Grouped headings with selected counts; every option kept.

<table>
<tr><th>Light</th><th>Dark</th><th>200% text</th></tr>
<tr>
<td><a href="after/light/programme-equipment.png"><img src="after/light/programme-equipment.png" width="160" alt="Equipment selector, light"></a></td>
<td><a href="after/dark/programme-equipment.png"><img src="after/dark/programme-equipment.png" width="160" alt="Equipment selector, dark"></a></td>
<td><a href="after/large/programme-equipment.png"><img src="after/large/programme-equipment.png" width="160" alt="Equipment selector, large"></a></td>
</tr>
</table>

## Equipment selector · machines

The longest group, still scannable.

<table>
<tr><th>Light</th><th>Dark</th><th>200% text</th></tr>
<tr>
<td><a href="after/light/programme-equipment-machines.png"><img src="after/light/programme-equipment-machines.png" width="160" alt="Equipment selector · machines, light"></a></td>
<td><a href="after/dark/programme-equipment-machines.png"><img src="after/dark/programme-equipment-machines.png" width="160" alt="Equipment selector · machines, dark"></a></td>
<td><a href="after/large/programme-equipment-machines.png"><img src="after/large/programme-equipment-machines.png" width="160" alt="Equipment selector · machines, large"></a></td>
</tr>
</table>

## Large workout · current set

Four exercises × four sets: the fifth set being entered, saved sets marked saved.

<table>
<tr><th>Light</th><th>Dark</th><th>200% text</th></tr>
<tr>
<td><a href="after/light/large-workout-current-set.png"><img src="after/light/large-workout-current-set.png" width="160" alt="Large workout · current set, light"></a></td>
<td><a href="after/dark/large-workout-current-set.png"><img src="after/dark/large-workout-current-set.png" width="160" alt="Large workout · current set, dark"></a></td>
<td><a href="after/large/large-workout-current-set.png"><img src="after/large/large-workout-current-set.png" width="160" alt="Large workout · current set, large"></a></td>
</tr>
</table>

## Large workout · finish

Finish and save workout reachable, named, at least 48 dp.

<table>
<tr><th>Light</th><th>Dark</th><th>200% text</th></tr>
<tr>
<td><a href="after/light/large-workout-finish.png"><img src="after/light/large-workout-finish.png" width="160" alt="Large workout · finish, light"></a></td>
<td><a href="after/dark/large-workout-finish.png"><img src="after/dark/large-workout-finish.png" width="160" alt="Large workout · finish, dark"></a></td>
<td><a href="after/large/large-workout-finish.png"><img src="after/large/large-workout-finish.png" width="160" alt="Large workout · finish, large"></a></td>
</tr>
</table>

## Long bouldering session

30 problems, 80-character names and location, V-scale and Fontainebleau, 5 h 47 min.

<table>
<tr><th>Light</th><th>Dark</th><th>200% text</th></tr>
<tr>
<td><a href="after/light/climbing-large-session.png"><img src="after/light/climbing-large-session.png" width="160" alt="Long bouldering session, light"></a></td>
<td><a href="after/dark/climbing-large-session.png"><img src="after/dark/climbing-large-session.png" width="160" alt="Long bouldering session, dark"></a></td>
<td><a href="after/large/climbing-large-session.png"><img src="after/large/climbing-large-session.png" width="160" alt="Long bouldering session, large"></a></td>
</tr>
</table>

## Long bouldering session · end

The last problems, with outcomes and grades as entered.

<table>
<tr><th>Light</th><th>Dark</th><th>200% text</th></tr>
<tr>
<td><a href="after/light/climbing-large-session-end.png"><img src="after/light/climbing-large-session-end.png" width="160" alt="Long bouldering session · end, light"></a></td>
<td><a href="after/dark/climbing-large-session-end.png"><img src="after/dark/climbing-large-session-end.png" width="160" alt="Long bouldering session · end, dark"></a></td>
<td><a href="after/large/climbing-large-session-end.png"><img src="after/large/climbing-large-session-end.png" width="160" alt="Long bouldering session · end, large"></a></td>
</tr>
</table>

## Long bouldering session · history

The history row with a long location.

<table>
<tr><th>Light</th><th>Dark</th><th>200% text</th></tr>
<tr>
<td><a href="after/light/climbing-large-history.png"><img src="after/light/climbing-large-history.png" width="160" alt="Long bouldering session · history, light"></a></td>
<td><a href="after/dark/climbing-large-history.png"><img src="after/dark/climbing-large-history.png" width="160" alt="Long bouldering session · history, dark"></a></td>
<td><a href="after/large/climbing-large-history.png"><img src="after/large/climbing-large-history.png" width="160" alt="Long bouldering session · history, large"></a></td>
</tr>
</table>

## Strength dashboard · Bouldering card

Now captured in dark and at 200% as well (Phase 8 item 14).

<table>
<tr><th>Light</th><th>Dark</th><th>200% text</th></tr>
<tr>
<td><a href="after/light/strength-bouldering-card.png"><img src="after/light/strength-bouldering-card.png" width="160" alt="Strength dashboard · Bouldering card, light"></a></td>
<td><a href="after/dark/strength-bouldering-card.png"><img src="after/dark/strength-bouldering-card.png" width="160" alt="Strength dashboard · Bouldering card, dark"></a></td>
<td><a href="after/large/strength-bouldering-card.png"><img src="after/large/strength-bouldering-card.png" width="160" alt="Strength dashboard · Bouldering card, large"></a></td>
</tr>
</table>

## Sweep renders


<a href="sweep/activity-detail.png"><img src="sweep/activity-detail.png" width="120" alt="activity-detail"></a>
<a href="sweep/body-weight.png"><img src="sweep/body-weight.png" width="120" alt="body-weight"></a>
<a href="sweep/bouldering-home-dark.png"><img src="sweep/bouldering-home-dark.png" width="120" alt="bouldering-home-dark"></a>
<a href="sweep/bouldering-session.png"><img src="sweep/bouldering-session.png" width="120" alt="bouldering-session"></a>
<a href="sweep/calendar-month.png"><img src="sweep/calendar-month.png" width="120" alt="calendar-month"></a>
<a href="sweep/calendar-week.png"><img src="sweep/calendar-week.png" width="120" alt="calendar-week"></a>
<a href="sweep/dream-route-dark.png"><img src="sweep/dream-route-dark.png" width="120" alt="dream-route-dark"></a>
<a href="sweep/dream-route-large-font.png"><img src="sweep/dream-route-large-font.png" width="120" alt="dream-route-large-font"></a>
<a href="sweep/dream-route-tokyo.png"><img src="sweep/dream-route-tokyo.png" width="120" alt="dream-route-tokyo"></a>
<a href="sweep/dream-route.png"><img src="sweep/dream-route.png" width="120" alt="dream-route"></a>
<a href="sweep/gym-equipment-alternatives-fixed.png"><img src="sweep/gym-equipment-alternatives-fixed.png" width="120" alt="gym-equipment-alternatives-fixed"></a>
<a href="sweep/gym-now.png"><img src="sweep/gym-now.png" width="120" alt="gym-now"></a>
<a href="sweep/gym-workout-builder-fixed.png"><img src="sweep/gym-workout-builder-fixed.png" width="120" alt="gym-workout-builder-fixed"></a>
<a href="sweep/gym-workout-builder.png"><img src="sweep/gym-workout-builder.png" width="120" alt="gym-workout-builder"></a>
<a href="sweep/gym-workout-fixed.png"><img src="sweep/gym-workout-fixed.png" width="120" alt="gym-workout-fixed"></a>
<a href="sweep/history.png"><img src="sweep/history.png" width="120" alt="history"></a>
<a href="sweep/home.png"><img src="sweep/home.png" width="120" alt="home"></a>
<a href="sweep/live-refined-narrow-large-font.png"><img src="sweep/live-refined-narrow-large-font.png" width="120" alt="live-refined-narrow-large-font"></a>
<a href="sweep/live-refined-narrow-metrics-large-font.png"><img src="sweep/live-refined-narrow-metrics-large-font.png" width="120" alt="live-refined-narrow-metrics-large-font"></a>
<a href="sweep/live-refined-paused-dark.png"><img src="sweep/live-refined-paused-dark.png" width="120" alt="live-refined-paused-dark"></a>
<a href="sweep/live-refined-paused.png"><img src="sweep/live-refined-paused.png" width="120" alt="live-refined-paused"></a>
<a href="sweep/planned-workout.png"><img src="sweep/planned-workout.png" width="120" alt="planned-workout"></a>
<a href="sweep/post-run-route.png"><img src="sweep/post-run-route.png" width="120" alt="post-run-route"></a>
<a href="sweep/run-comparison.png"><img src="sweep/run-comparison.png" width="120" alt="run-comparison"></a>
<a href="sweep/running-heart-rate.png"><img src="sweep/running-heart-rate.png" width="120" alt="running-heart-rate"></a>
<a href="sweep/running-records-refined.png"><img src="sweep/running-records-refined.png" width="120" alt="running-records-refined"></a>
<a href="sweep/running-trends-pace.png"><img src="sweep/running-trends-pace.png" width="120" alt="running-trends-pace"></a>
<a href="sweep/strength-custom-exercise.png"><img src="sweep/strength-custom-exercise.png" width="120" alt="strength-custom-exercise"></a>
<a href="sweep/strength-dashboard-analytics.png"><img src="sweep/strength-dashboard-analytics.png" width="120" alt="strength-dashboard-analytics"></a>
<a href="sweep/strength-pbs.png"><img src="sweep/strength-pbs.png" width="120" alt="strength-pbs"></a>
<a href="sweep/strength-programme-builder.png"><img src="sweep/strength-programme-builder.png" width="120" alt="strength-programme-builder"></a>
<a href="sweep/strength-programme-preview-dark.png"><img src="sweep/strength-programme-preview-dark.png" width="120" alt="strength-programme-preview-dark"></a>
<a href="sweep/strength.png"><img src="sweep/strength.png" width="120" alt="strength"></a>
<a href="sweep/today-scrolled.png"><img src="sweep/today-scrolled.png" width="120" alt="today-scrolled"></a>
<a href="sweep/training-plan.png"><img src="sweep/training-plan.png" width="120" alt="training-plan"></a>
<a href="sweep/training-recovery-dark.png"><img src="sweep/training-recovery-dark.png" width="120" alt="training-recovery-dark"></a>
<a href="sweep/training-recovery-large-font.png"><img src="sweep/training-recovery-large-font.png" width="120" alt="training-recovery-large-font"></a>
<a href="sweep/training-recovery.png"><img src="sweep/training-recovery.png" width="120" alt="training-recovery"></a>
<a href="sweep/warm-up.png"><img src="sweep/warm-up.png" width="120" alt="warm-up"></a>
<a href="sweep/weekly-review.png"><img src="sweep/weekly-review.png" width="120" alt="weekly-review"></a>

## Found and fixed in G

