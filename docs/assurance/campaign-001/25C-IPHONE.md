# 25C. iPhone, and how it compares with Android

The app was built once from the released 0.39.0 source (run 52511149099) and used in the iPhone 17 simulator. No signed iPhone app exists, so this is **the released source, not a file an athlete has installed**. The walker is written in Apple's own test language: it taps, types, closes and opens
the app, and reads what the screen offers to VoiceOver. Nothing here is taken over from Android.

## Pages

@@IPAGES@@

| Page | Why not |
| --- | --- |
@@IMISSING@@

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

@@IBACKUP@@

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

Rules, storage and nearly all pages are one shared code, and the walks show it: navigation, Home, plans, races, HYROX, goals, bests, history filters, calendar, live workout, recovery, check-in and settings do the same. **28 points differ or are open**; all are in [parity.csv](data/parity.csv).

| Kind | Points | Which |
| --- | ---: | --- |
| Intentional platform convention | 4 | Settings sheet, Record button, going back, date choice |
| Equivalent, shown differently | 9 | Names and headings, warm-up minutes, colour of the mobility card |
| Missing on one platform | 0 | |
| Confirmed defect | 6 | C1-11, C1-26, C1-31 (Android); C1-34, C1-37 (iPhone); C1-38 (both) |
| External restriction | 5 | Widgets and Lock Screen need a signed build; health source; recording sign; app updates |
| Unverified | 4 | Restoring a file on the iPhone screen, heart and sleep readings on Android, screen readers as heard, full phone on iPhone |

In the 0.35 audit moving and skipping a run was missing on iPhone, and practice workouts never started there. Both work now.

## What a simulator cannot show

Real GPS, battery, sound, vibration, VoiceOver as heard, Apple Health with real data, widgets on a Home Screen, speed. See the [checklist](DEVICE_CHECKLIST.md).
