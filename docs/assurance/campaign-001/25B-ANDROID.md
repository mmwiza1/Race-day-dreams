# 25B. Android

The published 0.39.0-test1 file itself, checked by its SHA-256, in emulators. The walker taps, types, saves, closes the app and opens it again; every picture was then looked at. Page scores: [SCREEN_SCORES.md](SCREEN_SCORES.md). All
pictures with page, state, theme, text size and walk: [pictures.csv](data/pictures.csv).

| Android | Why | Walked |
| --- | --- | --- |
| **15** | Main version | Everything below |
| 16 | New edge-to-edge and permission rules | 77 pictures: live workout, pause, stop the app and recover, plates, swap, finish early, draft, blocks, and the six gym sessions. All correct, no part under the system bars |
| 9 | Oldest supported | 60 pictures: the same six sessions, the block builder, a live block, backup and restore. All correct. The recovery walk could not run: the test tool cannot read a page with a running clock there, so **recovery on Android 9 rests on the release's own tests** |

## Pages

**144 of 150 pages, dialogs and other surfaces were opened**, and all 51 features. 2,244 pictures were taken. The other six:

| Page | Why not |
| --- | --- |
| Preview plan change (S013), Rebuild for the season (S042) | They appear only in a situation that did not arise with this data. **Not verified** |
| One health reading's own page (S103) | The invented athlete has no sleep or heart readings on Android, because backups leave them out. **Not verified**; needs a phone with readings |
| Write failed: reload (S122) | Tests only: 200 of 200 refused writes were handled |
| Old main activity (S223) | No athlete can reach it |
| Lock Screen widget (S213) | iPhone only |

Of the 28 newly found questions, 13 were opened and 15 rest on tests.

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

**Walks that stopped.** 506 walks ran, repeats included, and 161 stopped before their last step. Each stop was looked at. They came from the walker: an older button name, a folded section, an invented athlete without
the record it looked for, or a walk that failed because the one before it had not prepared its data. The faults that are real are in FINDINGS. 257 different walks finished at least once; **65 never reached their last step**, and what
only they would have shown is not counted as tested.

## What an emulator cannot show

Real GPS, battery, sound, vibration, TalkBack as heard, Health Connect with real data, speed and smoothness. See the [checklist](DEVICE_CHECKLIST.md).
