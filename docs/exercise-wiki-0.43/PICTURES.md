# The real app, looked at

Screenshots of the running app, never previews from code. Each was opened and read.

**iPhone:** the 19 pictures below, from the simulator in run 52957923361 (31 December 2026). **Android:** 27 new pictures of Android 15 in [docs/screenshots](../screenshots/), added by the release run 52973529455. 24 of them, and 12 of the 18 older pages that changed by more than 1%, were opened and read. Nothing was broken.

| Page | iPhone | Android |
| --- | --- | --- |
| Wiki home | [light](pictures/ios-wiki-home-light.jpg), [dark](pictures/ios-wiki-home-dark.jpg) | `wiki-home`, `-dark`, `-large` |
| Search by name | | `wiki-search-name` |
| A wish: "Improve my balance" | [light](pictures/ios-wiki-capability-light.jpg), [dark](pictures/ios-wiki-capability-dark.jpg) | `wiki-capability-balance` |
| Article and benefits | [light](pictures/ios-wiki-article-light.jpg), [dark](pictures/ios-wiki-article-dark.jpg) | `wiki-article-top`, `-benefits`, `-dark`, `-large`, `-new-exercise` |
| Muscle map | [light](pictures/ios-wiki-muscles-light.jpg), [dark](pictures/ios-wiki-muscles-dark.jpg) | In parts, see below |
| Technique | [light](pictures/ios-wiki-technique-light.jpg), [dark](pictures/ios-wiki-technique-dark.jpg) | `wiki-article-technique` |
| Mistakes | [light](pictures/ios-wiki-mistakes-light.jpg), [dark](pictures/ios-wiki-mistakes-dark.jpg) | `wiki-article-mistakes`, `-mistakes-dark` |
| Easier, harder, similar | [light](pictures/ios-wiki-related-light.jpg), [dark](pictures/ios-wiki-related-dark.jpg) | `wiki-article-related`, `-related-large` |
| The linked exercise | [light](pictures/ios-wiki-linked-light.jpg), [dark](pictures/ios-wiki-linked-dark.jpg) | |
| Equipment filter | | `wiki-equipment-filter`, `-filter-results` |
| <a id="watch-workouts-out-08"></a>Watch workout | [history](pictures/ios-imported-history.jpg), [page](pictures/ios-imported-workout.jpg), [lower](pictures/ios-imported-workout-lower.jpg) | `imported-measured-*`, `imported-bare-open-*`, `imported-settings-*` |

## Found by looking, and corrected

- With only watch workouts, the Strength page had no way to them. It now links to the history.
- Bird Dog said "breathe out as you curl". 23 core exercises shared that sentence; it now fits all of them.
- "Strengthen my hips" put Reverse Crunch above Glute Bridge. The asked body part now comes first.

## Not seen

- **The whole muscle map in one Android article picture.** `wiki-article-muscles` stops above it. Its parts were seen: the upper half in `exercise-rdl-howto` and, in the dark, `exercise-lateral-step-down-howto-dark`; the legs and the colour key in `wiki-article-technique`; a whole figure from the same code in `strength-muscle-workload`. A full run for one picture was not worth it.
- The Wiki on a tablet.
- Typing exercises into a watch workout. It uses the ordinary workout form, and its journey is tested.
- The Wiki on iPhone with large text, its equipment filter and a search by name. Android shows the same shared pages.
- The watch workout page on iPhone in dark and with large text.
- `com.example.watch` in the pictures is the invented test app. Known apps show their names.
