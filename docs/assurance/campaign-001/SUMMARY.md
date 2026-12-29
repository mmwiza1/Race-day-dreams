# Summary

**The published 0.39.0 is a sound app: 81 of 100, against 76 for 0.35 on the same scale.** No fault was found that loses saved training, leaks data or endangers an athlete. One finding is high: the iPhone app can close while something reads its screen aloud (C1-34). The weakest part is not a fault: **once a plan reaches its ceiling, it hardly develops for months.**

**This is not complete coverage.** No real phone was used. 3 pages on Android and 7 on iPhone were not verified, and the iPhone app was tried only in a simulator, built from the released source. A full history was not restored there through Apple's file window; a small one was.

## What to know

| | |
| --- | --- |
| **Best** | Saved data. 25 older versions of the storage, 200 refused writes, 24 stops in the middle of a restore and a completely full phone: nothing saved was lost. 33 older versions update to 0.39 |
| **Weakest** | Plans repeat. An experienced runner's long run stops at 16 km; a strength plan shows nearly the same sets in week 12 as in week 3 |
| **Correct first** | C1-31: on Android a past workout you are typing in, or a workout you are building, is lost if you swipe the app away. iPhone keeps it |
| **Largest gap in knowledge** | Phones: GPS, battery, health data, widgets, sound, TalkBack and VoiceOver |

## The findings of high and medium weight

| | Weight | Finding | Where | Planned for |
| --- | --- | --- | --- | --- |
| C1-01 | Medium | Strength plans hardly change over time | Both | 0.41 |
| C1-02 | Medium | The half marathon long run stops at 16 km eleven weeks before the race | Both | 0.41 |
| C1-03 | Medium | Strength first adds no strength work but keeps its cost | Both | 0.41 |
| C1-04 | Medium | Running stops after the last race | Both | 0.40 |
| C1-05 | Medium | A first 5K plan may never reach the time the race takes | Both | 0.41 |
| C1-13 | Medium | Exercise rows are centred one by one instead of lined up | Both | 0.40 |
| C1-15 | Medium | Weighted bodyweight exercises are never planned | Both | 0.41 |
| C1-16 | Medium | Owning bands does not change a strength programme | Both | 0.41 |
| C1-24 | Medium | Five rules can break without a unit test noticing | Tests | 0.40 |
| C1-25 | Medium | Changing a running programme is hidden | Both | 0.40 |
| C1-31 | Medium | On Android, closing the app loses a workout you are typing in or building | Android | 0.40 |
| C1-34 | High | On iPhone the app can close by itself while something reads the screen for the user | iPhone | 0.40 |

There are 0 critical, 1 high, 11 medium and 29 low ones. C1-34 was medium when the report was first given; it was raised after the owner's review. Scores were not changed: the accessibility score already counted it.

## The count

| | |
| --- | --- |
| Features found and assessed | 51 of 51 |
| Pages, dialogs and other surfaces found | 150 and 28 questions the old list had missed; 470 different combinations of page, state, theme, text size and platform were pictured |
| Opened and used, Android | 144 pages, 13 questions |
| Opened and used, iPhone | 137 pages, 13 questions |
| Known from tests or source only | Android 2 pages, 15 questions. iPhone 2 pages, 15 questions |
| Not on that platform | Android 1, iPhone 4 |
| **Not verified** | Android 3, iPhone 7 |
| Journeys, Android | 22 to the end, 4 in part, 2 by tests only, 0 not verified |
| Journeys, iPhone | 20 to the end, 4 in part, 4 by tests only, 0 not verified |
| Journeys that failed or were blocked | None failed because of the app. A journey "in part" was blocked by something a simulator lacks, or rests partly on tests |
| Illustrations looked at | 541 of 541 |
| Coaching | 20 athletes over 4 to 52 weeks, 618 gym sessions, 56 planned programmes, 2,268 single workouts |
| Real storage | 25 migrations, 80 tables through a backup, 9 kinds of refused write (200 in all), 24 stops, 8 linked changes |
| Updates | 33 older versions updated in place to 0.39.0, back to 0.15.1; 0.14.0 and older cannot be updated |
| Findings | 41: 0 critical, 1 high, 11 medium, 29 low. By kind: 25 usability weakness, 11 confirmed defect, 3 architectural debt, 2 evidence gap |
| Findings of the 0.35 audit, checked again | 65: 60 corrected, 1 partly, 2 wait for a phone, 2 planned for later |
| Machines | 1,204 Linux and 571 Mac minutes: [what was reused](RESOURCES.md) |

## How sure is this

High for data, coaching rules, Android pages and the release. Medium for iPhone, accessibility and security. Low for health data and speed, which need phones.

## What remains a risk

- **Phones.** The [checklist](DEVICE_CHECKLIST.md) says what to try and what to write down.
- **iPhone may close while something reads the screen** (C1-34). VoiceOver users would be the ones affected, so it now counts as high. Nobody has confirmed it with VoiceOver.
- **The iPhone's failure to settle after returning to a recording** did not come back in 320 tries, but its cause was never found (REL-03).

## What to do next

A release of corrections first (0.40), then coaching that develops (0.41): [ROADMAP](ROADMAP.md). Another campaign is not needed soon. The next assessment comes after five more published versions, or earlier if storage or coaching changes a lot. 0.41 does that, so a **small campaign for those two parts** is advised after it.
