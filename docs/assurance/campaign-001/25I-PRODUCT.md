# 25I. The app as a product

Based on more than 1,200 new pictures of the published 0.39.0, reviewed one part at a time. Competitors: [COMPETITORS.md](COMPETITORS.md). Ideas for later: [OPPORTUNITIES.md](../OPPORTUNITIES.md).

**In short:** the design holds together and nothing calls for a redesign. The weak points are **finding things** and **the number of steps to log a past workout**, not appearance.

## What works well, and should be kept

- **Today answers one question first.** One large card, one main button, then the week.
- **Colours mean something.** Blue running, purple strength, pink climbing, green progress, amber settings, on every page and in both themes.
- **Questions before anything is lost** name what goes and what stays. "Delete all app data" and "Finish early" are the best examples.
- **Honest numbers.** Estimates are called estimates; "not enough data yet" appears instead of a guess.
- **Errors sit beside the field**, in plain words, and what was typed stays.
- **Largest text:** everything can still be reached. On a small screen words wrap one to a line, which is long but complete.

## What costs the athlete time

| Finding | Severity | Evidence |
| --- | --- | --- |
| **C1-25. Changing a programme that has started is hidden.** "My strength programme" offers only "Build my own programme". "Change future workouts" is two pages behind it | Medium | [Source](../../../sharedUi/src/commonMain/kotlin/org/racedaydreams/coach/strength/SharedAuthoredProgrammeScreens.kt); three walks looked for it on the programme page and failed |
| **C1-26. The same button twice.** "Log a past workout" opens a page whose only content is another "Log a past workout". Android only: the iPhone opens the form at once | Low | Walks `log-1`, `k-choose` |
| **C1-23. Empty charts early in the week.** Progress opens on "This week". On Monday and Tuesday that is a large blank frame and "Highest 0.0 km", above 26 weeks of data | Low | `progress-running-2`, `progress-strength-3` |
| **C1-08. Tablets.** Pages stretch across the whole width | Low | [25H](25H-TECHNICAL.md) |
| **C1-27. The workout preview is long.** About one and a half exercises fit on a screen; seven exercises need five screens | Low | `length-*` |
| **C1-28. The page for building your own programme** repeats up to nine text links for each block and workout | Low | `own-workout-1` |

## Words

| Finding | Where |
| --- | --- |
| **C1-22.** "1 exercises", "1 recorded sets", "Its 0 problems will not be saved" | Workout builder, unfinished workout, bouldering |
| **C1-29.** "No neighbouring conflict was found in the available evidence. This is not medical readiness advice." Better: "Nothing else hard is planned next to this day." | Moving a run |
| **C1-29.** "The available records do not establish a reason to reduce your programme" | Recovery |
| **C1-22.** "Skipped by choice · Skipped by choice" | Calendar, a skipped day |
| **C1-29.** "Measurement changes: review a fresh target; previous targets and loads do not transfer." Better: "Counted differently, so start with a new target." | Replacing an exercise |
| **C1-29.** "Hide workout form" leads to a question about discarding | Logging a past workout |

Elsewhere the wording is plain. These read like the older pages they come from.

## Display faults

- **C1-21, low.** On a paused run, the Route view breaks "Pace unavailable" inside the word ("unavailabl / e") at normal text size.
- **C1-13, medium.** The crooked exercise list ([25K](25K-STRENGTH-REQUIREMENTS.md)).

## Illustrations and guides

All **541** illustration files were viewed again ([list](data/illustration-review.csv)).

| Result | Count |
| --- | ---: |
| No fault seen | 533 |
| Minor: small, or one position of the movement is hard to see | 7 |
| **Fault** | **1** |

**C1-30, low.** *Overhead Dumbbell Lunge*: the guide says one dumbbell, the picture shows two. The pictures corrected in 0.38 are right. This is one reviewer looking at pictures, not a trainer watching people.

All 516 exercises have a guide with setup, steps, breathing and muscles, checked by the catalogue checker. The text of each guide was reviewed when it was added and has not changed; it was not read again in full.

## Accessibility

| Checked | How | Result |
| --- | --- | --- |
| Largest text, normal and small screen | New walks | Complete, no page blocked |
| Dark theme | New walks | Consistent |
| Contrast and button size | 0.38 and 0.39 tests on both platforms, unchanged screens | Reused: passed |
| Labels for screen readers | Text behind every picture | Buttons, charts and tabs are named |
| **TalkBack and VoiceOver by ear** | Needs a phone | **Not verified** |
| External keyboard, switch control | Needs a phone | **Not verified** |

## Compared with others

No other app was used. From their own pages: watches, videos and a climbing plan are what others have and Race Day Dreams does not. Working without an account or internet, free, with running, strength, HYROX and climbing in one plan, is what almost nobody else offers.
The right answer is not to copy. It is to finish what is already here: planned change (C1-01), places and days ([25K](25K-STRENGTH-REQUIREMENTS.md)), then the Wiki.
