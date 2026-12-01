# Claude checkpoints A and B · Strength design review

**Awaiting owner visual approval.** These frames are actual captures of the redesigned
Android app at `1fe42c45df50120c68aecc17f38f483a3f39f1ea` on branch `feature/rdd-ui-v2`.
They are not mock-ups. Click any image to open the original.

- **Before** is the published 0.17.0-test1 gallery (`docs/screenshots`). The gallery
  has no frame for every state, so some rows use the closest published Strength screen.
- **Target** is one of the owner-approved design references. Both Strength references
  are dark concepts; light uses the same layout with the app's light palette.
- **After** frames come from the instrumented tests on an API 28 Pixel 4 emulator
  (1080 × 2280), captured from the Compose root. 200% uses a dark theme with
  doubled font scale.
- **Fixture data:** a previous session holds Bench Press 60 × 8, 60 × 8, 62.5 × 6;
  Barbell Row 50 × 10, 50 × 10, 50 × 9; and Overhead Press 40 × 8, 40 × 7. The new
  workout records Bench Press 62.5 × 8, 62.5 × 7, 65 × 6; Barbell Row 52.5 × 10, 52.5 × 9;
  and Overhead Press 40 × 8.

## Gym Now · mid-exercise

Bench Press after two saved sets, with the third set being typed. Last time and each set's previous performance sit beside the entry row; the tick stays outlined until both values are entered.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/gym-workout.png"><img src="../../screenshots/gym-workout.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/06_strength_dark_violet.png"><img src="../../design-reference/06_strength_dark_violet.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/rich-workspace.png"><img src="after/light/rich-workspace.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/rich-workspace.png"><img src="after/dark/rich-workspace.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/rich-workspace.png"><img src="after/large/rich-workspace.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Gym Now · third exercise

The exercise strip selects between Bench Press, Barbell Row and Overhead Press. Repeat prefills the last set; rest and effort stay optional and compact.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/gym-workout-dark.png"><img src="../../screenshots/gym-workout-dark.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/02_strength_dark_lime.png"><img src="../../design-reference/02_strength_dark_lime.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/rich-third-exercise.png"><img src="after/light/rich-third-exercise.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/rich-third-exercise.png"><img src="after/dark/rich-third-exercise.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/rich-third-exercise.png"><img src="after/large/rich-third-exercise.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Programme session · planned target

A planned session shows its one-line target on the exercise card and records effort beside the saved set. Nothing is prefilled as an actual.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/gym-workout.png"><img src="../../screenshots/gym-workout.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/06_strength_dark_violet.png"><img src="../../design-reference/06_strength_dark_violet.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/gym-planned-set.png"><img src="after/light/gym-planned-set.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/gym-planned-set.png"><img src="after/dark/gym-planned-set.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/gym-planned-set.png"><img src="after/large/gym-planned-set.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Workout saved · summary

Exercises, working sets and active time lead; each exercise shows its best set and a saved table.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/gym-workout-saved.png"><img src="../../screenshots/gym-workout-saved.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/06_strength_dark_violet.png"><img src="../../design-reference/06_strength_dark_violet.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/rich-completion.png"><img src="after/light/rich-completion.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/rich-completion.png"><img src="after/dark/rich-completion.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/rich-completion.png"><img src="after/large/rich-completion.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Workout saved · all exercises

The same summary scrolled to the per-exercise tables and the Done action.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/gym-workout-saved.png"><img src="../../screenshots/gym-workout-saved.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/06_strength_dark_violet.png"><img src="../../design-reference/06_strength_dark_violet.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/rich-completion-sets.png"><img src="after/light/rich-completion-sets.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/rich-completion-sets.png"><img src="after/dark/rich-completion-sets.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/rich-completion-sets.png"><img src="after/large/rich-completion-sets.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Log a past workout · first view

Compact date pill, exercise card with Change exercise and Use previous sets, then the set table.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/strength-log-previous.png"><img src="../../screenshots/strength-log-previous.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/02_strength_dark_lime.png"><img src="../../design-reference/02_strength_dark_lime.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/historical-entry.png"><img src="after/light/historical-entry.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/historical-entry.png"><img src="after/dark/historical-entry.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/historical-entry.png"><img src="after/large/historical-entry.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Log a past workout · copied draft

Previous sets copied as unsaved drafts that the person keeps, edits or removes.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/strength-log-previous.png"><img src="../../screenshots/strength-log-previous.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/02_strength_dark_lime.png"><img src="../../design-reference/02_strength_dark_lime.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/historical-draft.png"><img src="after/light/historical-draft.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/historical-draft.png"><img src="after/dark/historical-draft.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/historical-draft.png"><img src="after/large/historical-draft.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Log a past workout · validation

Pressing the tick before entering values explains what is missing instead of saving.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/strength-log-previous.png"><img src="../../screenshots/strength-log-previous.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/02_strength_dark_lime.png"><img src="../../design-reference/02_strength_dark_lime.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/strength-entry-error.png"><img src="after/light/strength-entry-error.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/strength-entry-error.png"><img src="after/dark/strength-entry-error.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/strength-entry-error.png"><img src="after/large/strength-entry-error.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Log a past workout · before saving

The rest of the workout, optional session details and the save action.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/strength-log-previous.png"><img src="../../screenshots/strength-log-previous.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/03_workout_builder_light.png"><img src="../../design-reference/03_workout_builder_light.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/historical-save.png"><img src="after/light/historical-save.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/historical-save.png"><img src="after/dark/historical-save.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/historical-save.png"><img src="after/large/historical-save.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Log a past workout · saved

Confirmation after saving a past workout.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/gym-workout-saved.png"><img src="../../screenshots/gym-workout-saved.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/06_strength_dark_violet.png"><img src="../../design-reference/06_strength_dark_violet.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/historical-completion.png"><img src="after/light/historical-completion.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/historical-completion.png"><img src="after/dark/historical-completion.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/historical-completion.png"><img src="after/large/historical-completion.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Starting a future session early

Starting tomorrow's programme session today asks first; the confirm action is the filled primary button.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/gym-now.png"><img src="../../screenshots/gym-now.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/03_workout_builder_light.png"><img src="../../design-reference/03_workout_builder_light.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/gym-start-early.png"><img src="after/light/gym-start-early.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/gym-start-early.png"><img src="after/dark/gym-start-early.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/gym-start-early.png"><img src="after/large/gym-start-early.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>
## What to look at

- One table per exercise: previous performance, saved sets and the set being entered,
  with the entry row highlighted and its tick filling only when the set is complete.
- Hierarchy: workout title and clock, then the exercise card, then the table, with
  optional effort, warm-up, rest and details collapsed beneath.
- 200% text: rows become labelled stacks and card actions wrap; nothing is clipped.
- Known polish item: at 200% a long exercise name in the saved summary wraps beside
  its best set.
- Dark theme uses the Strength violet on neutral dark surfaces, like the reference.

## Verification scope

- Passed: debug app and instrumentation builds, scoped formatting, the
  Strength prescription JVM tests, and on the API 28 emulator the multi-exercise
  Gym Now, historical logging, planned-session and early-start tests in light,
  dark and 200%.
- The software emulator's system process crashed several times. Affected runs were
  repeated after a cold restart; no app failure was involved.
- Not yet verified: full CI on this branch, native iOS, physical devices, and
  manual TalkBack/VoiceOver.
