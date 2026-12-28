# 24G: usability and accessibility assurance

Every result below is from invented data on an Android 15 emulator, an iPhone 17 simulator or a desktop test.
**No real phone was used, and nobody listened with TalkBack or VoiceOver.**

## The 15 findings

All 15 are implemented. "Seen" means photographed in the running app; "tested" names the check that keeps it fixed.

| Finding | Cause | Correction | Platforms | Tested by | Seen |
| --- | --- | --- | --- | --- | --- |
| ACC-01 Goal rows under 48 dp | An old Java form drew its own rows | Form removed; shared rows are at least 48 dp | Android | `FormStandardTest` | Yes |
| ACC-02 Errors not on the field | Each screen kept one message for the whole page | One shared field and form: the wrong field is marked, brought into view and read with its message | Both | `CoachFormTest`, `Usability038ScreenTest`, `RaceSeason030Test`, `CriticalJourneysTest` | Yes |
| ACC-03 Restore bar without words | A bare progress bar | "Restoring your backup. Keep the app open.", announced; other long waits too | Android | `Usability038ScreenTest` | Test only |
| ACC-04 Labels cut at large text | Fixed-width selectors | They stack or wrap. Text scaling is not limited | Both | `Usability038ScreenTest` | Yes |
| ARCH-01 Two goal forms | Android never moved to the shared form | One form. 1,421 lines of Java removed; unfinished forms carry on | Both | `CoachFormTest`, `UpgradePathTest` | Yes |
| UI-01 Marks like a real brand's logo | Drawn into six pictures | Painted out | Both | Pictures inspected | Yes |
| UI-02 Brackets round the feet | Left from drawing | Removed | Both | Pictures inspected | Yes |
| UI-03 Movement missing | Only one position drawn | High Knees, Pop Squat and Landmine Press show the whole movement | Both | Pictures against the written steps | Yes |
| UI-04 Dates entered three ways | Each form had its own | One date field with a calendar; no typed dates | Both | `FormStandardTest`, `Usability038ScreenTest` | Yes |
| UI-08 Chips touch, words break | No spacing between wrapped rows | Spacing in every wrapped row, radio row and tick row | Both | `FormStandardTest` | Yes |
| NAV-02 Every page called "Race Day Dreams" | One fixed title | Each page has its own name | Android | `PageTitleTest` | Yes |
| UX-09 Messages with nothing to act on | Shown without checking | Each has a condition | Both | Rules in [24D](24D-NAVIGATION.md) | In part |
| UX-10 Internal words | Developer wording reached screens | About 200 messages rewritten | Both | `PlainWordsTest` | In part |
| UX-12 Runs linked to unrelated days | Every session was offered | Within two days first; others behind a button | Both | `WorkoutHistoryFilterTest` | Test only |
| DATA-03 Any body weight accepted | Only "above zero" was checked | Unusual values are asked about, impossible ones refused, deleting asks first | Android and iPhone | `CoachFormTest`, `UpgradePathTest` | Yes |

Also authorised and done: iPhone history filters, fewer repeated coaching notes ([24F](24F-COACHING-NOTES.md)), app-wide
form rules (`docs/UI_DESIGN_STANDARDS.md`), and the Settings check.

## What looking at the running app found

The first 0.38 pictures showed faults that the automated checks had missed. Each was fixed and given a test.

| Seen | Fixed |
| --- | --- |
| A race without a date said so only beside Save, a screen away | The page moves to the date, which gets a red outline and the message |
| An empty set in a workout said why at the top of the page | The reason is beside the set and goes when it is corrected |
| Tick boxes touched their words in six places | Spaced; a rule now covers tick boxes as well as radio buttons |
| The same page was "Exercise" on Android and "Exercise progress" on iPhone; "Gym Now" and "Gym now" | One name each |

## Before and after

Real app screens: 0.37.0 as published on the left, 0.38 on the right.

| Change | What is better |
| --- | --- |
| [Numbers checked](images/body-weight.webp) | 0.37 saved 900 kg. 0.38 asks first and saves nothing until the answer. |
| [An error on its field](images/race-date.webp) | 0.37 only said it beside Save. 0.38 goes to the date and marks it. |
| [Logging a set](images/empty-set.webp) | 0.37 gave no visible reason near the set. 0.38 says what is missing. |
| [Goal set-up, iPhone](images/goal-form.webp) | Chips no longer touch. |
| [Programme creation](images/programme-choices.webp) | The page has its name, and the tick box has space before its words. |
| [Activity history, iPhone](images/history-filters.webp) | The iPhone now has kind, exercise, date and run type filters. |
| [Navigation](images/page-names.webp) | The page says where you are. |
| [Coaching notes](images/coaching-note.webp) | After "Not now", one quiet line instead of the full card again. |
| [Exercise guide at 200% text](images/exercise-guide-large-text.webp) | Every tab is in view. |
| [Progress at 200% text](images/progress-large-text.webp) | "Strength" is whole and Bouldering is no longer off the edge. |
| [Charts, dark](images/charts-dark.webp) | Unchanged on purpose: names, colours and values were already right. |
| [Settings](images/settings.webp) | Unchanged on purpose: the nine categories are intact. |
| [Exercise pictures 1](images/artwork-before-after-1.webp), [2](images/artwork-before-after-2.webp) | Logo-like marks and brackets gone, whole movements shown |

Walk runs: 0.37 [52276622470](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52276622470) and
[52284231063](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52284231063); 0.38
[52280000014](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52280000014) (iPhone, before the last fixes),
[52293015087](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52293015087) (Android) and
[52322213802](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52322213802) (iPhone, the release files). Every step of that last walk
passed, but its pictures could not be downloaded here, so the iPhone pictures above come from the earlier one. Settings is a walk picture; the nine categories are checked by `Parity0351Test`.

## Forms

| Tried | Result | Where |
| --- | --- | --- |
| Valid, empty, not a number | Saved; refused with the reason on the field; typed text stays | Desktop and screen tests, walk |
| Limits: 30, 300 and 1,000 kg, zero, negative | Accepted, asked about or refused as designed | `CoachFormTest` |
| Implausible: 900 kg | Asked about. "Change it" keeps the text; nothing is saved until confirmed | Walk and test |
| Decimal comma and point | Both read; nothing unreadable becomes zero | `CoachFormTest` |
| Units | Stored in kilograms and metres whichever unit is typed | Existing unit tests |
| Cancel a date | Nothing changes | `Usability038ScreenTest` |
| Restart with an unfinished form | Goal, gym and race drafts carry on | Existing restart tests, `UpgradePathTest` |
| Saved, closed, reopened, backed up, restored | Same values, note answers included | Real app database: `Hybrid030Test`, storage tests, `UpgradePathTest` |
| Pasting, and Next on the keyboard | Pasted text takes the same checks as typed text. Next moves on and never saves | Source only |
| A failed save | The form stays open with the reason | `CoachFormTest` |

## Accessibility

| Area | Result |
| --- | --- |
| Names | Waits, pictures that open a guide, and values in the set table are named |
| Touch size | The goal form's small rows are gone; tick rows in programme choices and swaps now reach 48 dp |
| Contrast | No failures: measured by the existing theme tests in light and dark |
| Large text | Checked at 200% and on a 320 dp wide screen. Words wrap; all main buttons are reachable |
| Order | A refused form moves to the wrong field. Reading order was not otherwise changed |
| Charts and muscle maps | Already had written descriptions, point-by-point values and summaries |

**Still needs a real phone:** TalkBack and VoiceOver by ear, an external keyboard, and the phone's own largest text setting.

## Usability, same seven dimensions as the audit

One reviewer's judgement of the screens that changed. **This is not a new score for the app**; that is planned for 0.40.
Responsiveness is not scored, because no phone was used.

| Screen | Function | Usability | Hierarchy | Accessibility | Data | Visual |
| --- | --- | --- | --- | --- | --- | --- |
| Goal set-up, iPhone | Better: steps and a verdict | Better | Better | Same | Same | Same |
| Goal set-up, Android | Same | Same | Same | Better: row size, errors | Same | Better |
| Add a race | Same | Better: error at the date | Same | Better | Same | Better: spacing |
| Body weight | Better: unusual values asked about | Better | Same | Better | Better | Same |
| Activity history, iPhone | Better: filters | Better | Same | Same | Better | Same |
| Home | Same | Better: a note is full once | Better | Same | Same | Same |
| Progress and Calendar, large text | Same | Better | Same | Better: nothing cut | Same | Better |
| Exercise guide | Same | Same | Same | Better | Better: whole movement shown | Better |
| Settings | Same | Same | Same | Same | Same | Same |

## Platforms

- **Same on both:** forms, errors, dates, unusual-value questions, page names, history filters and coaching notes.
- **Different on purpose:** iPhone's own date sheet and title bar. Android reads history in pages.
- **Known gaps:** after an edited goal, Android rebuilds the plan and iPhone offers it in Plan. Pages inside Gym now all share that title on iPhone,
  and still have a written "Back" under the arrow on both.
- **Large text, both:** at 200% the picture caption "Floor-supported staggered stance" (Smith Split Squat) breaks inside a word. 0.37 did the
  same. It was found in the last picture review and is left for 0.39.
- Older gaps are in `docs/PLATFORM_PARITY.md`.

So this is not full parity.

## Speed

Desktop Java, five years of invented training, median and 95th percentile in milliseconds (`Timings038Test`).
**These say nothing about how fast a phone feels.**

| Work | Median | 95th |
| --- | ---: | ---: |
| Deciding which notes to show, with 40 remembered | 0.14 | 0.27 |
| Remembering what was shown | 0.17 | 0.28 |
| Filtering history by month | 0.19 | 0.23 |
| Filtering history by run type | 0.22 | 0.26 |

Charts, guides and screen loading were not changed, so they were not measured again.

## What was not done

- Bouldering, HYROX practice and backup were opened or covered by tests, not reassessed in full.
- Data deletion was opened and cancelled; the deletion itself is covered by existing tests.
- The walks are at normal and 200% text, in light and dark, on one phone size per platform plus a 320 dp Android screen.
