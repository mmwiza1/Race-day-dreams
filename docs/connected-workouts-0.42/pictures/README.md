# Previews of the watch workout pages, made from code

Drawn on 31 December 2026 from the published 0.42.0 code (`305a5ff0f`), with invented workouts. **No emulator, Mac, app build for release or CI run was used**, only this repository's own computer tests: under two minutes.

They are the pages' real code, theme and words, drawn by Android's own graphics code on a computer (Robolectric, Android 15). They are previews, **not screenshots of the app**: the title bar and system bars are missing, and dates are shorter in the app.
iPhone uses the same shared page code, but its letters, title bar and safe areas are its own. **No real screenshot exists yet, on either platform** (OUT-08).

| Picture | Shows |
| --- | --- |
| [1](1-workout-page.webp) | A measured workout: light, dark, largest text |
| [2](2-analysis-light.webp), [3](3-analysis-dark.webp) | Heart rate, timed parts, sets, muscles |
| [4](4-no-readings-and-answers.webp) | A workout without readings, and the optional answers |
| [5](5-questions.webp) | The two questions: same workout, and unknown type |
| [6](6-settings-and-home-card.webp) | Settings, and the card on Home |
| [7](7-small-phone.webp) | 320 dp wide, also with the largest text |
| [8](8-tablet.webp) | Tablet |

**Looked at:** nothing cut off or overlapping, chosen answers are clear, light and dark are both readable. The saw-tooth heart rate is the invented data. Small points for a later release: "Total calories" stands close to the button below it, and on a phone five
values leave an empty place in the grid.

**How:** the test `ImportedWorkout042ScreenTest`, run as a computer test with `GraphicsMode.NATIVE` and drawing the window into a picture. `tools/widget-preview` does the same for the widgets.
