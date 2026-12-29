# 25B. Android

The published 0.39.0-test1 file itself, checked by its SHA-256, in emulators. The walker taps, types, saves, closes the app and opens it again; every picture was then looked at. Page scores: [SCREEN_SCORES.md](SCREEN_SCORES.md). All
pictures with page, state, theme, text size and walk: [pictures.csv](data/pictures.csv).

| Android | Why | Walked |
| --- | --- | --- |
| **15** | Main version | Everything below |
| 16 | New edge-to-edge and permission rules | 77 pictures: live workout, pause, stop the app and recover, plates, swap, finish early, draft, blocks, and the six gym sessions. All correct, no part under the system bars |
| 9 | Oldest supported | 60 pictures: the same six sessions, the block builder, a live block, backup and restore. All correct. The recovery walk could not run: the test tool cannot read a page with a running clock there, so **recovery on Android 9 rests on the release's own tests** |

## Pages

@@PAGES@@

## What was operated, not only opened

| Area | Done, and the result looked at | Wrong or extreme input |
| --- | --- | --- |
| First start | Each goal, days, review, leaving and coming back | Race without a date |
| Running | Record on a simulated route, pause, finish; close the app while recording; treadmill; correct; delete | Distance 0; race form with wrong values |
| Plan and calendar | Move, skip, rest instead, undo, rebuild question | Move to the same day |
| Strength | Generate at each length; swap; live workout; finish early; past workout; own programme | Empty set ticked; unusable values in the log, the block, the typed best and the custom exercise |
| Conditioning | Rounds, timed blocks, 14-7-7 | Block without a value |
| Bouldering | Session, problem, project, gym grades, discard | Grade scale without a name |
| HYROX | Set-up, five pages, practice with run and station | |
| Races | Add, edit, remove, races close together | |
| Data | Backup, restore, diagnostics, delete everything | Damaged backup; weight of 900 kg; phone full ([25G](25G-DATA.md)) |
| Settings | Every group, theme, text, reminders, widgets | |

## Appearance

| | Looked at | Result |
| --- | --- | --- |
| Dark | Main pages, goal form, live workout, races, settings | Readable; colours keep their meaning |
| Largest text (200 %) | Home, calendar, Gym Now, live workout, goal and race forms, exercise, guide, settings | Everything can be reached. Long labels take two lines |
| Narrow screen | Home, calendar, races, settings, first start | Nothing cut off |
| Sideways and tablet | **Not walked.** Read in the source: pages have no maximum width (C1-08) | Gap |

## Faults found

Saved training was never lost. Two faults come close: an unfinished past workout can be lost (C1-31), and on a full phone the app closes at once (C1-35). Display and use: C1-12, C1-13, C1-21 to C1-23, C1-25 to C1-29 in [FINDINGS.md](FINDINGS.md).

**Walks that stopped.** @@STOPS@@

## What an emulator cannot show

Real GPS, battery, sound, vibration, TalkBack as heard, Health Connect with real data, speed and smoothness. See the [checklist](DEVICE_CHECKLIST.md).
