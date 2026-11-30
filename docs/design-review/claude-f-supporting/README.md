# Claude checkpoint F · Supporting screens design review

**Awaiting owner visual approval.** These frames are actual captures of the redesigned
Android app at `a4c61d9614368a08e0ec6df8d635fc7af10f195b` on branch `feature/rdd-ui-v2`. They are not mock-ups. Click any
image to open the original.

- **Before** is the published 0.17.0-test1 gallery (`docs/screenshots`).
- **Target** is the approved `03_workout_builder_light.png` for the builder, programme and
  library rows. Settings has no specific reference: it keeps its amber identity.
- **After** frames come from GymNowScreenTest, StrengthGenerationScreenTest and
  SupportingScreensReviewTest on an API 28 Pixel 4 emulator (1080 × 2280), captured from the
  Compose root. 200% uses a dark theme with the device font scale at 2.0.
  SupportingScreensReviewTest drives the full app, so Settings shows its real amber colour.

## Gym Now · generated workout

The workout title leads, with exercise count and minutes, then compact chips to edit choices or regenerate.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/gym-now.png"><img src="../../screenshots/gym-now.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/03_workout_builder_light.png"><img src="../../design-reference/03_workout_builder_light.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/gym-multi-group-preview.png"><img src="after/light/gym-multi-group-preview.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/gym-multi-group-preview.png"><img src="after/dark/gym-multi-group-preview.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/gym-multi-group-preview.png"><img src="after/large/gym-multi-group-preview.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Gym Now · exercise cards

Each exercise is a card: library thumbnail, bold name, equipment, a sets × reps badge, the target and a Replace chip.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/strength-generated-workout.png"><img src="../../screenshots/strength-generated-workout.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/03_workout_builder_light.png"><img src="../../design-reference/03_workout_builder_light.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/gym-builder-cards.png"><img src="after/light/gym-builder-cards.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/gym-builder-cards.png"><img src="after/dark/gym-builder-cards.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/gym-builder-cards.png"><img src="after/large/gym-builder-cards.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Gym Now · start

A 64 dp Start workout pill after the cards; the reasoning stays available below.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/gym-now.png"><img src="../../screenshots/gym-now.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/03_workout_builder_light.png"><img src="../../design-reference/03_workout_builder_light.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/gym-generated-start.png"><img src="after/light/gym-generated-start.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/gym-generated-start.png"><img src="after/dark/gym-generated-start.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/gym-generated-start.png"><img src="after/large/gym-generated-start.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Gym Now · choices

Muscle-group and time choices before generation; optional advanced preferences stay collapsed.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/gym-now.png"><img src="../../screenshots/gym-now.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/03_workout_builder_light.png"><img src="../../design-reference/03_workout_builder_light.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/gym-builder-choices.png"><img src="after/light/gym-builder-choices.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/gym-builder-choices.png"><img src="after/dark/gym-builder-choices.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/gym-builder-choices.png"><img src="after/large/gym-builder-choices.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Programme preview

The generated programme before activation.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/strength-generated-preview.png"><img src="../../screenshots/strength-generated-preview.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/03_workout_builder_light.png"><img src="../../design-reference/03_workout_builder_light.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/programme-preview.png"><img src="after/light/programme-preview.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/programme-preview.png"><img src="after/dark/programme-preview.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/programme-preview.png"><img src="after/large/programme-preview.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Programme · dated workout

Each exercise as a card: number tile, bold name, prescription badge, instructions and named chip actions (Edit, Progression, Swap, Move, Remove).

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/strength-generated-workout.png"><img src="../../screenshots/strength-generated-workout.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/03_workout_builder_light.png"><img src="../../design-reference/03_workout_builder_light.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/programme-dated-workout.png"><img src="after/light/programme-dated-workout.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/programme-dated-workout.png"><img src="after/dark/programme-dated-workout.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/programme-dated-workout.png"><img src="after/large/programme-dated-workout.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Exercise Library

Bold exercise names for faster scanning; search, filters and thumbnails unchanged.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/exercise-browse.png"><img src="../../screenshots/exercise-browse.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/03_workout_builder_light.png"><img src="../../design-reference/03_workout_builder_light.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/exercise-library.png"><img src="after/light/exercise-library.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/exercise-library.png"><img src="after/dark/exercise-library.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/exercise-library.png"><img src="after/large/exercise-library.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Settings

Amber identity kept: a settings disc in the title and a glyph for each group, with one line explaining the grouping.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/settings.png"><img src="../../screenshots/settings.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/03_workout_builder_light.png"><img src="../../design-reference/03_workout_builder_light.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/settings.png"><img src="after/light/settings.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/settings.png"><img src="after/dark/settings.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/settings.png"><img src="after/large/settings.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>

## Settings · training open

An open group: its preferences unchanged, the group glyph identifying it.

<table>
<tr><th>Before</th><th>Target</th><th>After · light</th><th>After · dark</th><th>After · 200% text</th></tr>
<tr>
<td><a href="../../screenshots/settings-training-open.png"><img src="../../screenshots/settings-training-open.png" width="160" alt="Published 0.17.0-test1 screenshot"></a></td>
<td><a href="../../design-reference/03_workout_builder_light.png"><img src="../../design-reference/03_workout_builder_light.png" width="160" alt="Approved design reference"></a></td>
<td><a href="after/light/settings-training.png"><img src="after/light/settings-training.png" width="160" alt="Redesigned app, light"></a></td>
<td><a href="after/dark/settings-training.png"><img src="after/dark/settings-training.png" width="160" alt="Redesigned app, dark"></a></td>
<td><a href="after/large/settings-training.png"><img src="after/large/settings-training.png" width="160" alt="Redesigned app, large"></a></td>
</tr>
</table>
## What to look at

- **Builder craftsmanship.** Exercise cards match the Strength logger: thumbnail or number
  tile, bold name, a "3 × 8–10" prescription badge, the target, then named chip actions.
  Each chip announces the exercise it acts on ("Find alternative to Arnold Press").
- **Programme dated workout.** The same card, with Edit, Progression, Swap, Move and Remove
  as chips instead of a column of text buttons. The frame shows the dated workout of a saved
  future revision (opened from "Review future programme changes"), which is where those
  actions apply. Activation and draft rules are unchanged.
- **Exercise Library.** Bold names; the search, filters and thumbnails were already at the
  benchmark and are unchanged.
- **Settings.** Amber title disc, one sentence on how settings are grouped, and a glyph per
  group. Groups and their contents are unchanged.
- **Not changed in F:** Calendar, activity history and details, Recovery, the race-day
  experience, Dream Routes, Diagnostics and the remaining dialogs already use the shared
  A–E components. They have no fresh captures here and are listed for the Phase 8 sweep.
- **Known density point:** the card's first target line ("Complete 2 sets of 6–10
  repetitions") repeats the badge. It comes from the shared plain-language target used
  across Strength, so it stays for now and joins the Phase 8 card-density item.

## Verification scope

- **Passed on the API 28 emulator:**
  - review captures in light, dark and 200%: GymNowScreenTest (generated workout and advanced preferences), StrengthGenerationScreenTest#reviewProgrammePreviewAndDatedWorkout and SupportingScreensReviewTest;
  - regressions: StrengthGenerationScreenTest (20 tests), SettingsRefinementTest (3) and ExerciseLibraryDesignTest (3).
- One dark GymNowScreenTest run reported an `ArrayIndexOutOfBoundsException` in the instrumentation output after writing its frames; the same test passed on re-run.

- **Builds:** the debug app and instrumentation builds, scoped formatting, and the iOS Kotlin
  compile for the iOS simulator target.
- **Not yet verified:** full CI on this branch, the full GymNowScreenTest class (it exceeds
  the local time limit and is recorded for Phase 8), running natively on iOS, physical
  devices, and manual TalkBack/VoiceOver.
