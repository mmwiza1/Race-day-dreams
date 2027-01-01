# The real app, looked at

Screenshots of the running app, never previews from code. All runs in them are invented. Each was opened and read.

**iPhone:** the 20 pictures below, from the simulator in run 53057075680. **Android:** 16 new pictures of Android 15 in [docs/screenshots](../screenshots/), from run 53042610974; the same 16 were also taken on Android 9 and 16.

| Page | iPhone | Android |
| --- | --- | --- |
| Choose a course; also what an athlete without a journey sees | [light](pictures/ios-journey-routes-light.jpg), [dark](pictures/ios-journey-routes-dark.jpg), [large](pictures/ios-journey-routes-large.jpg) | `journey-routes` |
| One course with its landmarks | [light](pictures/ios-journey-course-light.jpg), [dark](pictures/ios-journey-course-dark.jpg), [large](pictures/ios-journey-course-large.jpg) | `journey-course`, `journey-landmarks`, `-landmarks-large` |
| Just started | [light](pictures/ios-journey-active-light.jpg), [dark](pictures/ios-journey-active-dark.jpg), [large](pictures/ios-journey-active-large.jpg) | `journey-active` |
| Partly done | [light](pictures/ios-journey-partial-light.jpg), [dark](pictures/ios-journey-partial-dark.jpg) | `journey-partial`, `-paused`, `-dark`, `-large`, `journey-home-dark`, `-home-large` |
| Add earlier runs | [light](pictures/ios-journey-add-runs-light.jpg), [dark](pictures/ios-journey-add-runs-dark.jpg) | `journey-add-runs` |
| Completed | [light](pictures/ios-journey-completed-light.jpg), [dark](pictures/ios-journey-completed-dark.jpg) | `journey-completed`, `-completed-map` |
| History | [light](pictures/ios-journey-history-light.jpg), [dark](pictures/ios-journey-history-dark.jpg) | `journey-history` |
| On a run's own page | Not pictured; the same shared card | `journey-activity-card` |
| Dream Route card of one run | [map](pictures/ios-dream-route-card.jpg), [figures](pictures/ios-dream-route-card-lower.jpg) | `dream-route`, `-dark`, `-large-font` |
| Exercise Wiki, largest text | [home](pictures/ios-wiki-home-large.jpg) | `wiki-home-large` |

**Older Android pages:** of 558 pictures, eight differ by more than 1% from 0.43. Four are the Dream Route card, which now says "2026 course". Four are a page scrolled to another place or the short line that shows loading.

## Seen, and left for later

The first time a course is opened, its map can stay empty for a moment while the city map is read. Names, distances and landmarks are there meanwhile. On the slow Android 16 test phone it took more than a second and a half; nobody has measured it on a real phone. In the register as OUT-14.

## Not seen

- The journey card on a run's own page on iPhone. Android shows the same shared card, and the iPhone's storage and rules are tested.
- The Dream Route card on iPhone in dark and with large text.
- A journey on a tablet, and while a run is being recorded.
- Courses other than London on a journey page. Their lines and maps are tested, and the cards of other cities were seen.
