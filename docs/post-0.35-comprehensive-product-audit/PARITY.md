# Android and iPhone compared (checkpoint 20I)

> Written for 0.35.0. Since then, the comparison after 0.35.1 is in [PARITY.md](../reliability-parity-0.35.1/PARITY.md).

Made by `scripts/audit/parity_20i.py` from the published app on both platforms: an Android 15 emulator and iPhone 17 and iPhone SE simulators. 48 capabilities compared: 18 same, 17 differs, 5 broken on one, 5 missing on iphone, 3 platform's own way.

**In short:** the shared parts match closely: plans, coaching, live workouts, bests and climbing behave the same. The faults sit in the frames each platform builds for itself.
Most missing iPhone actions already exist as shared pages that only Android opens.

"Same" means the same outcome was seen on both, not that every state was tried. Widgets on a Home Screen, Apple Health and Bluetooth could not be compared.

| Area | What | Result | Android | iPhone | Findings | Advice |
| --- | --- | --- | --- | --- | --- | --- |
| Start | First choice of training | Same | Six choices | Six choices | – | – |
| Start | Race set-up | Differs | Running history, then four steps with a verdict | Empty Plan page, then one long form set to General Fitness | UX-08 | Use the guided steps on both |
| Start | Strength-only start | Differs | Plan tab shows gym programmes | Plan tab still shows running | NAV-06 | One rule for both |
| Start | Climbing start | Same | First session saved | First session saved | – | – |
| Home | Today, week, races, unfinished workout | Same | Works | Works | – | – |
| Home | Check-in and weekly review | Same | Works | Works | UX-02 | – |
| Plan | Week and milestones | Differs | One card for movement routines | 14 links between the week and the details | UI-09 | Use the card |
| Plan | Planned run: move, skip, log by hand, choose a recording | Missing on iPhone | All present | Start only | FUNC-07 | Use the shared page |
| Plan | Finished gym workout opened from Plan | Broken on one | Empty log form | Blank page | NAV-05 | Open the workout |
| Races | Season, race form, conflicts, removal, race day | Same | Works | Works | – | – |
| Races | Start of a race recording | Differs | Names the race | General heading | – | Name the race |
| HYROX | Overview, stations, pacing, race day | Same | Works | Works | – | – |
| HYROX | Practice workout | Broken on one | Refused once, then starts | Never starts | FUNC-04 | Load before opening |
| Running | Record page | Differs | Choices in groups | Flat list, location first | – | Use the groups |
| Running | GPS run: pace, pause, finish, discard, recovery | Same | Works | Works | – | – |
| Running | Start of recording | Differs | Free run records at once | Asks to press Start recording | – | Decide on one |
| Running | Treadmill form | Same | "Actual duration" | "Duration" | – | Same label |
| Running | Correct, delete, link, shoe | Same | Works | Works | UX-12 | – |
| Running | Compare and look back | Differs | Shows the Dream Route here | Names it but shows only the comparison | – | Check the condition for showing it |
| Running | Recording notification | Platform's own way | Silent, with Pause | System location sign | – | – |
| Calendar | List, week, month | Same | Gym first, then runs | Gym first, then runs | NAV-07 | – |
| Calendar | Planned gym day | Broken on one | Opens a log form | Opens the session | NAV-01 | Follow iPhone |
| Calendar | Combined workout and run history | Missing on iPhone | One list with filters | Calendar list only | – | Accept, or share the page |
| Strength | Live workout, rest, pause, recovery | Same | Works | Works | NAV-08 | – |
| Strength | Room on the live page | Differs | Whole page | Five fixed links on top | UI-07 | Remove them while training |
| Strength | Log a past workout | Differs | Extra page first; asks before leaving | Opens at once; keeps unsaved entries | – | Follow iPhone |
| Strength | Exercise picker | Differs | Name and muscle | Name twice | UI-07 | Pass the full text |
| Strength | New programme form, preview, activation | Same | Works, after an extra page | Works, opens at once | COACH-05 UX-11 | – |
| Strength | Older programme form | Differs | Still offered first in several places | Not offered | FUNC-02 ARCH-02 | Remove its entries |
| Strength | Sessions of the active programme | Differs | On the programme page, with blocks and weeks | Only under Gym now, Planned workouts | FUNC-06 | Share the page |
| Strength | Goals, bests, trends, recovery | Same | Works | Works | DATA-02 | – |
| Strength | Earlier best saved with an empty box | Broken on one | Programming message | "Choose an exercise." | UI-06 | Follow iPhone |
| Strength | Library, guide, custom, exclude, routines | Same | Works | Works; two ways back | UI-07 | – |
| Bouldering | Session, projects, plan a day, gym grades | Same | Works | Works | – | – |
| Progress | Overview, running, strength, bouldering | Same | Works | Works | – | – |
| Progress | Body weight | Differs | Row in Progress | From Home or Health | – | Add the row |
| Health | Sleep and other readings | Same | Works with made-up readings | Works with made-up readings | REL-01 | – |
| Settings | Widgets pages | Broken on one | Clear, with preview | Everything drawn on top of everything | FUNC-05 | Put them in a page |
| Settings | Reminders | Missing on iPhone | Runs only | None | – | Decide |
| Settings | Safety advice | Missing on iPhone | Shown | Title only | DOC-01 | Show it |
| Settings | Erase all data | Missing on iPhone | Works; message leaves things out | "Unavailable" | PRIV-01 PRIV-02 | Add it |
| Settings | Recording storage | Differs | A page of its own | A part of Settings | – | – |
| Settings | Backup and restore | Platform's own way | Restored with exact counts | File page opened; restore proven by the release tests only | – | – |
| Whole app | Page name in the top bar | Differs | Always the app's name | The page's name | NAV-02 | Follow iPhone |
| Whole app | Names for screen readers | Differs | Set boxes without a name | Many rows without a name | ACC-05 ACC-06 | Fix each |
| Whole app | Dates | Differs | One style | Three or more styles | UI-10 | One style |
| Whole app | Dark and larger text | Same | Readable | Readable | – | – |
| Whole app | Settings page | Platform's own way | Full page | Sheet closed by a tick | – | – |

## Side by side

### After choosing to train for a race

![After choosing to train for a race: Android left, iPhone right](report-assets/parity-race-start.jpg)

### Settings, Widgets

![Settings, Widgets: Android left, iPhone right](report-assets/parity-widgets.jpg)

### HYROX practice, review this workout

![HYROX practice, review this workout: Android left, iPhone right](report-assets/parity-practice.jpg)

### A finished gym workout opened from Plan

![A finished gym workout opened from Plan: Android left, iPhone right](report-assets/parity-finished-gym.jpg)

### Today's planned run

![Today's planned run: Android left, iPhone right](report-assets/parity-planned-run.jpg)

### Recording a set

![Recording a set: Android left, iPhone right](report-assets/parity-live-set.jpg)
