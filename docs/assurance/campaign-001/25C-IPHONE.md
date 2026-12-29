# 25C. iPhone, and how it compares with Android

The app was built once from the released 0.39.0 source (run 52511149099) and used in the iPhone 17 simulator. No signed iPhone app exists, so this is **the released source, not a file an athlete has installed**. The walker is written in Apple's own test language: it taps, types, closes and opens
the app, and reads what the screen offers to VoiceOver. Nothing here is taken over from Android.

## Pages

<!-- IPAGES -->
**137 of 150 pages, dialogs and other surfaces were opened**, and 51 of 51 features. 1,404 pictures were taken and looked at; 55 are dark and 114 use the largest text. Of the 28 newly found questions, 13 were opened. The other pages:
<!-- /IPAGES -->

| Page | Why not |
| --- | --- |
| Preview plan change (S013) | **Not verified.** Appears only when the week's review suggests a change; none arose with this data |
| Rebuild for the season (S042) | **Not verified.** Appears only when a change of season needs a new plan |
| Run Now: step editor (S061) | Not on iPhone. |
| End block and round editing (S116) | **Not verified.** Shared page, seen on Android; the iPhone block was started but not finished |
| Write failed: reload (S122) | Tests only. Same shared code; failed writes in tests |
| Restore confirmation and result (S197) | Tests only. Question, result and refusal passed on screen in the release tests (run 52511149099) with a small file; not reached by the walks |
| Widget set-up from the launcher (S204) | **Not verified.** Needs a signed build |
| Widget: Stride (S210) | **Not verified.** Needs a signed build; drawn by the release's widget tests |
| Lock Screen widget (S213) | **Not verified.** Needs a signed build |
| Health permission rationale (S220) | Not on iPhone. |
| Recording notification (S221) | Not on iPhone. |
| Rest and reminder notifications (S222) | **Not verified.** Needs waiting with the screen off; phone check 7 |
| Old main activity (S223) | Not on iPhone. |

## What was operated, not only opened

| Area | Done, and the result looked at | Wrong or extreme input |
| --- | --- | --- |
| Running | Record on a simulated route, pause, go to the Home Screen and back, finish; restart while recording; correct; delete | Distance 0; refused location |
| Plan and calendar | Move, skip, rest instead, undo, planned gym workout | Move to the same day |
| Strength | Generate at each length; swap; live workout; rest; finish early; past workout; edit; delete; own programme | Empty set ticked; text in place of a number |
| Conditioning | Blocks built, started; draft kept | Block without exercises |
| HYROX | Set-up, five pages, practice started | Practice while another draft is open: refused, draft kept |
| Races | Add, edit, remove, races close together, priority | |
| Health | Sleep, resting heart rate, weight, daily movement, with invented readings | |
| Data | Diagnostics, erase question, storage page | Weight of 900 kg |
| Settings | Every group, colours, reminders, words | |

The same request gives the same workout on both: 20, 45 and 90 minutes gave 3, 5 and 10 exercises and an estimated 19, 44 and 84 minutes on each.

**Backup.** A complete backup was saved to the phone's own files, and *Delete everything* emptied the app: 102 runs, 78 workouts and 13 climbing sessions became 0 (run 52605745481).
The release tests, on the same source, restored a small file and refused a damaged one, both on screen (run 52511149099).
**Not verified: a full history brought back through Apple's file window.** Three walks tried. The first two stopped because of the script; in the third, Apple's window did not save the file and the app said "Backup export cancelled". The storage tests restore full histories with the same code. A person can close the gap in five minutes: check I6 of the [checklist](DEVICE_CHECKLIST.md).

## The two open questions from 0.39

| Question | Answer |
| --- | --- |
| The sixth iPhone journey, never finished in 0.39 because no Mac was free | **Finished.** Live workout, stopped and recovered, plates, discard, blocks and draft: all correct (run 52543816168) |
| Now and then the iPhone did not settle after Return to recording | **Not seen in 320 returns**, the slowest 2.2 seconds, in light and dark. That is not proof: the cause was never found, so REL-03 stays *partly resolved* |

Looking for it led to something else: **the app closed by itself once in six repeats** while the test tool was reading the screen (C1-34). VoiceOver reads the screen in a similar way. The crash is inside the screen library, not in the app's own code.

## Appearance

| | Looked at | Result |
| --- | --- | --- |
| Dark | Home, Plan, Calendar, Progress, Strength, settings | Readable |
| Largest text | The same, with goal and race forms, exercise, programme, Gym Now | Everything can be reached. **The date square on Home is cut in half** (C1-37) |
| Narrow screen | Main pages | Nothing cut off |
| Keyboard | Every form | Times open the letter keyboard (C1-39) |
| Sideways and iPad | **Not walked** | Gap (C1-08) |

## Android and iPhone side by side

Rules, storage and nearly all pages are one shared code, and the walks show it: navigation, Home, plans, races, HYROX, goals, bests, history filters, calendar, live workout, recovery, check-in and settings do the same. **31 points differ or are open**; all are in [parity.csv](data/parity.csv).

Above Android, below iPhone, with the same invented athlete: Home, Calendar, Progress, Strength, a 45-minute workout.

![Five pages on Android above and on iPhone below](screenshots/both-phones.jpg)

| Kind | Points | Which |
| --- | ---: | --- |
| Intentional platform convention | 4 | Settings sheet, Record button, going back, date choice |
| Equivalent, shown differently | 10 | When the running baseline is asked, names and headings, warm-up minutes, colour of the mobility card |
| Missing on one platform | 0 | |
| Confirmed defect | 8 | C1-11, C1-26, C1-31 (Android); C1-34, C1-37, C1-40 (iPhone); C1-38, C1-41 (both) |
| External restriction | 5 | Widgets and Lock Screen need a signed build; health source; recording sign; app updates |
| Unverified | 4 | A full history restored through Apple's file window, heart and sleep readings on Android, screen readers as heard, full phone on iPhone |

In the 0.35 audit moving and skipping a run was missing on iPhone, and practice workouts never started there. Both work now.

## What a simulator cannot show

Real GPS, battery, sound, vibration, VoiceOver as heard, Apple Health with real data, widgets on a Home Screen, speed. See the [checklist](DEVICE_CHECKLIST.md).
