---
title: "Race Day Dreams: product assurance campaign 001"
subtitle: "Published version 0.39.0-test1, build 57. December 2026"
---

# Summary

**The published 0.39.0 is a sound app: 81 of 100, against 76 for 0.35 on the same scale.** No fault was found that loses saved training, leaks data or endangers an athlete. One finding is high: the iPhone app can close while something reads its screen aloud (C1-34). The weakest part is not a fault: **once a plan reaches its ceiling, it hardly develops for months.**

**This is not complete coverage.** No real phone was used. 3 pages on Android and 7 on iPhone were not verified, and the iPhone app was tried only in a simulator, built from the released source. A full history was not restored there through Apple's file window; a small one was.

### What to know

| | |
|--------------------------|------------------------------------------------|
| **Best** | Saved data. 25 older versions of the storage, 200 refused writes, 24 stops in the middle of a restore and a completely full phone: nothing saved was lost. 33 older versions update to 0.39 |
| **Weakest** | Plans repeat. An experienced runner's long run stops at 16 km; a strength plan shows nearly the same sets in week 12 as in week 3 |
| **Correct first** | C1-31: on Android a past workout you are typing in, or a workout you are building, is lost if you swipe the app away. iPhone keeps it |
| **Largest gap in knowledge** | Phones: GPS, battery, health data, widgets, sound, TalkBack and VoiceOver |

### The findings of high and medium weight

| | Weight | Finding | Where | Planned for |
|------------|-------------|------------------------------------------------|---------------|---------------|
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

### The count

| | |
|-------------------------------------------|------------------------------------------------|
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

### How sure is this

High for data, coaching rules, Android pages and the release. Medium for iPhone, accessibility and security. Low for health data and speed, which need phones.

### What remains a risk

- **Phones.** The [checklist](DEVICE_CHECKLIST.md) says what to try and what to write down.
- **iPhone may close while something reads the screen** (C1-34). VoiceOver users would be the ones affected, so it now counts as high. Nobody has confirmed it with VoiceOver.
- **The iPhone's failure to settle after returning to a recording** did not come back in 320 tries, but its cause was never found (REL-03).

### What to do next

A release of corrections first (0.40), then coaching that develops (0.41): [ROADMAP](ROADMAP.md). Another campaign is not needed soon. The next assessment comes after five more published versions, or earlier if storage or coaching changes a lot. 0.41 does that, so a **small campaign for those two parts** is advised after it.

# Scores

**81 of 100. The 0.35 audit gave 76**, with the same areas and the same weights. Both figures are one reviewer's judgement, to about three points either way. The rise is real but modest: most of it is faults corrected, not new quality.

The score says how good the app is. **Confidence says how well that is known.** A part nobody could try on a phone does not get a higher score for that, only a lower confidence.

| Area | Weight | 0.35 | **0.39** | Sure | Why it changed | Held back by |
|-------------------------|-------------:|----------:|----------:|-------------|------------------------------------|------------------------------------|
| Running | 8 | 76 | **79** | High | iPhone can move and skip runs; one goal form; unusual values are questioned | The long run stops growing (C1-02); nothing planned after the last race (C1-04); 24-minute sessions for a first 5K (C1-05) |
| Strength | 8 | 72 | **78** | High | One programme maker; lengths kept or explained; six real gym sessions work | The plan hardly changes for months (C1-01); weighted bodyweight and bands never planned (C1-15, C1-16) |
| Conditioning | 4 | 78 | **80** | High | Exact block lengths; a workout never contains equipment the athlete lacks | Same sessions in turn (C1-07); 70 minutes gives less than 65 (C1-18) |
| Bouldering | 3 | 76 | **76** | High | Nothing changed the judgement | A good log, still no training plan |
| HYROX | 5 | 70 | **80** | High | Practice starts; HYROX can be a first goal; running before it no longer starts again | At most 3.2 km of running inside one session |
| Health intelligence | 4 | 68 | **68** | Low | Not proven on a phone, so the score cannot rise | REL-01 |
| Hybrid coaching | 7 | 74 | **79** | High | Seasons with several races hold together; one note at a time; rest days explained | "Strength first" adds clashes, not strength (C1-03) |
| Analytics | 5 | 82 | **83** | High | One change moves exactly the right answers, also after reopening and restoring | Empty charts on Monday (C1-23) |
| User experience | 7 | 73 | **79** | High | Shared forms, plain errors, Settings in order | Changing a programme is hidden (C1-25); two presses to log (C1-26); crooked list (C1-13) |
| Navigation | 5 | 61 | **77** | High | Calendar and Plan open the right page; every page has a name | C1-25; the library is not in Settings |
| Accessibility | 5 | 68 | **77** | Medium | Names, errors and large text corrected and walked | No screen reader heard by anyone |
| Visual consistency | 3 | 75 | **79** | High | One design in both themes | C1-13, C1-21, C1-22 |
| Data integrity | 8 | 90 | **93** | High | 25 older schemas, 200 refused writes, 24 kills, a full disk: nothing lost | No backup above 32 MB (C1-20) |
| Architecture | 4 | 73 | **80** | High | Rules and storage exist once | Very large screen functions (C1-08) |
| Performance | 3 | 82 | **82** | Low | No slowdown with five years, on an emulator | No phone timings |
| Security | 4 | 86 | **87** | Medium | No known notice in the app's libraries | A movable step inside the publishing job (C1-10) |
| Privacy | 4 | 85 | **89** | High | iPhone can erase everything; no server | Backup is readable text; Android says so only under Privacy (C1-11) |
| Android maturity | 5 | 76 | **82** | High | Published file walked on three Android versions without a crash | Phone checks open |
| iOS maturity | 3 | 55 | **72** | Medium | The serious faults of 0.35 are corrected | Unsigned, simulator only |
| Release engineering | 5 | 85 | **88** | High | Eleven of eleven planted faults stopped; files promoted, not rebuilt | Five rules can break unseen by unit tests (C1-24); no protection of main |

### The nineteen areas the brief names

| Area | Score | Taken from |
|------------------------------------------------|------------------------:|------------------------------------------------|
| Overall | **81** | All areas, weighted |
| Running · strength · conditioning · bouldering · HYROX | 79 · 78 · 80 · 76 · 80 | Table above |
| Hybrid coaching · health integration · analytics | 79 · 68 · 83 | Table above |
| Usability · accessibility · visual design | 78 · 77 · 79 | Usability is user experience and navigation together |
| Data integrity · security · architecture · performance | 93 · 87 · 80 · 82 | Table above |
| Reliability | 82 | Data integrity with both platforms' maturity; no weight of its own, as in 0.35 |
| Platform parity | 72 | The weaker platform |
| Testing and release maturity | 88 | Table above |

### Pages and features

| | Android | iPhone |
|------------------------|---------------:|-------------:|
| Pages scored | 138 | 120 |
| Mean, all scored pages | 83 | 81 |

Each page: [SCREEN_SCORES.md](SCREEN_SCORES.md). A feature's score is that of its area above; its pages show where it is weak.

# Android

The published 0.39.0-test1 file itself, checked by its SHA-256, in emulators. The walker taps, types, saves, closes the app and opens it again; every picture was then looked at. Page scores: [SCREEN_SCORES.md](SCREEN_SCORES.md). All
pictures with page, state, theme, text size and walk: [pictures.csv](data/pictures.csv).

| Android | Why | Walked |
|---------------|---------------------------------------|------------------------------------------------|
| **15** | Main version | Everything below |
| 16 | New edge-to-edge and permission rules | 77 pictures: live workout, pause, stop the app and recover, plates, swap, finish early, draft, blocks, and the six gym sessions. All correct, no part under the system bars |
| 9 | Oldest supported | 60 pictures: the same six sessions, the block builder, a live block, backup and restore. All correct. The recovery walk could not run: the test tool cannot read a page with a running clock there, so **recovery on Android 9 rests on the release's own tests** |

### Pages

**144 of 150 pages, dialogs and other surfaces were opened**, and all 51 features. 2,244 pictures were taken. The other six:

| Page | Why not |
|------------------------------------------------|------------------------------------------------|
| Preview plan change (S013), Rebuild for the season (S042) | They appear only in a situation that did not arise with this data. **Not verified** |
| One health reading's own page (S103) | The invented athlete has no sleep or heart readings on Android, because backups leave them out. **Not verified**; needs a phone with readings |
| Write failed: reload (S122) | Tests only: 200 of 200 refused writes were handled |
| Old main activity (S223) | No athlete can reach it |
| Lock Screen widget (S213) | iPhone only |

Of the 28 newly found questions, 13 were opened and 15 rest on tests.

### What was operated, not only opened

| Area | Done, and the result looked at | Wrong or extreme input |
|-----------------------|------------------------------------------------|------------------------------------------------|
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

### Appearance

| | Looked at | Result |
|----------------------|------------------------------------------------|------------------------------------------------|
| Dark | Main pages, goal form, live workout, races, settings | Readable; colours keep their meaning |
| Largest text (200 %) | Home, calendar, Gym Now, live workout, goal and race forms, exercise, guide, settings | Everything can be reached. Long labels take two lines |
| Narrow screen | Home, calendar, races, settings, first start | Nothing cut off |
| Sideways and tablet | **Not walked.** Read in the source: pages have no maximum width (C1-08) | Gap |

### Faults found

Saved training was never lost. Two faults come close: an unfinished past workout can be lost (C1-31), and on a full phone the app closes at once (C1-35). Display and use: C1-12, C1-13, C1-21 to C1-23, C1-25 to C1-29 in [FINDINGS.md](FINDINGS.md).

**Walks that stopped.** 506 walks ran, repeats included, and 161 stopped before their last step. Each stop was looked at. They came from the walker: an older button name, a folded section, an invented athlete without
the record it looked for, or a walk that failed because the one before it had not prepared its data. The faults that are real are in FINDINGS. 257 different walks finished at least once; **65 never reached their last step**, and what
only they would have shown is not counted as tested.

### What an emulator cannot show

Real GPS, battery, sound, vibration, TalkBack as heard, Health Connect with real data, speed and smoothness. See the [checklist](DEVICE_CHECKLIST.md).

# iPhone and parity

The app was built once from the released 0.39.0 source (run 52511149099) and used in the iPhone 17 simulator. No signed iPhone app exists, so this is **the released source, not a file an athlete has installed**. The walker is written in Apple's own test language: it taps, types, closes and opens
the app, and reads what the screen offers to VoiceOver. Nothing here is taken over from Android.

### Pages

<!-- IPAGES -->
**137 of 150 pages, dialogs and other surfaces were opened**, and 51 of 51 features. 1,404 pictures were taken and looked at; 55 are dark and 114 use the largest text. Of the 28 newly found questions, 13 were opened. The other pages:
<!-- /IPAGES -->

| Page | Why not |
|----------------------------------------|------------------------------------------------|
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

### What was operated, not only opened

| Area | Done, and the result looked at | Wrong or extreme input |
|-----------------------|------------------------------------------------|------------------------------------------------|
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

### The two open questions from 0.39

| Question | Answer |
|------------------------------------------------|------------------------------------------------|
| The sixth iPhone journey, never finished in 0.39 because no Mac was free | **Finished.** Live workout, stopped and recovered, plates, discard, blocks and draft: all correct (run 52543816168) |
| Now and then the iPhone did not settle after Return to recording | **Not seen in 320 returns**, the slowest 2.2 seconds, in light and dark. That is not proof: the cause was never found, so REL-03 stays *partly resolved* |

Looking for it led to something else: **the app closed by itself once in six repeats** while the test tool was reading the screen (C1-34). VoiceOver reads the screen in a similar way. The crash is inside the screen library, not in the app's own code.

### Appearance

| | Looked at | Result |
|-------------------|------------------------------------------------|------------------------------------------------|
| Dark | Home, Plan, Calendar, Progress, Strength, settings | Readable |
| Largest text | The same, with goal and race forms, exercise, programme, Gym Now | Everything can be reached. **The date square on Home is cut in half** (C1-37) |
| Narrow screen | Main pages | Nothing cut off |
| Keyboard | Every form | Times open the letter keyboard (C1-39) |
| Sideways and iPad | **Not walked** | Gap (C1-08) |

### Android and iPhone side by side

Rules, storage and nearly all pages are one shared code, and the walks show it: navigation, Home, plans, races, HYROX, goals, bests, history filters, calendar, live workout, recovery, check-in and settings do the same. **31 points differ or are open**; all are in [parity.csv](data/parity.csv).

Above Android, below iPhone, with the same invented athlete: Home, Calendar, Progress, Strength, a 45-minute workout.

![Five pages on Android above and on iPhone below](screenshots/both-phones.jpg)

| Kind | Points | Which |
|---------------------------------|-------------:|------------------------------------------------|
| Intentional platform convention | 4 | Settings sheet, Record button, going back, date choice |
| Equivalent, shown differently | 10 | When the running baseline is asked, names and headings, warm-up minutes, colour of the mobility card |
| Missing on one platform | 0 | |
| Confirmed defect | 8 | C1-11, C1-26, C1-31 (Android); C1-34, C1-37, C1-40 (iPhone); C1-38, C1-41 (both) |
| External restriction | 5 | Widgets and Lock Screen need a signed build; health source; recording sign; app updates |
| Unverified | 4 | A full history restored through Apple's file window, heart and sleep readings on Android, screen readers as heard, full phone on iPhone |

In the 0.35 audit moving and skipping a run was missing on iPhone, and practice workouts never started there. Both work now.

### What a simulator cannot show

Real GPS, battery, sound, vibration, VoiceOver as heard, Apple Health with real data, widgets on a Home Screen, speed. See the [checklist](DEVICE_CHECKLIST.md).

# Journeys and links

Two kinds of evidence: **walks** of the published app, where a script taps like a person and takes pictures, and **storage tests**, which use the app's real database, rules and calculations and then close and open the file again.

### One change, every answer

A 26-week history of running, gym and climbing. One thing is changed; eight answers of the app are compared before, after, and after closing and opening ([results](data/linked-answers.tsv)).

| Change | Expected | What changed | After reopening | Undone |
|------------------------------------|----------------------------------------|---------------------------------------------|------------------|-------------------|
| Nothing | Nothing | Nothing | Same | |
| Gym workout deleted | History, volume, next weight, recovery | Exactly those | Same | Back to the start |
| Gym workout made 40 kg heavier | Bests, volume, next weight | Exactly those | Same | Back to the start |
| Newest run deleted | History, running level | Exactly those | Same | |
| Run holding a best deleted | Also the best | Also the best: the next one takes its place | Same | |
| Run corrected to half the distance | Running level | Running level | Same | |
| **Backup restored into an empty app** | Everything the same | **No answer differs** | Same | |

The other links the brief names:

| Link | Evidence | Result |
|------------------------------------------------|------------------------------------------------|------------------------------------------------|
| Deleted import does not come back | Existing test; a deliberate fault was caught ([25H](25H-TECHNICAL.md)) | Works |
| A changed goal changes the programme, not history | `CriticalJourneysTest`, 25E seasons | Works |
| A moved session appears in Calendar, Today, Plan, widgets | Walks `run-move`, `home-skipped`, `plan-skipped`; widget tests | Works |
| A finished race leads to recovery | 25E seasons | Works; **nothing is planned after the last race** (C1-04) |
| Coaching change accepted, then undone | Walks of the weekly note and check-in; season tests | Works |

### The 18 journeys

"Tests" means the shared code, which both platforms run.

| | Journey | Expected | Android | iPhone |
|--------:|-------------------------------|------------------------------------------------|------------------------------------------------|------------------------------------------------|
| 1 | New athlete to first workout | Plan made, first run saved | Walked to the plan; a run recorded in another walk | Walked: goal, approach, week, review, plan; kept after a restart. No baseline question first |
| 2 | Beginner, first race | Safe growth to race day | Walked set-up; 26 weeks simulated. **Sessions stay at 24 minutes or less** (C1-05) | Walked set-up; same coaching code as Android |
| 3 | Several races | Close races explained, plan follows the main one | Walked: warning, options, dates | Walked: warning, dates, priority, countdown to the main race |
| 4 | Strength programme and a goal | Programme leads to the goal | Walked: programme, preview, start, goal. **Plan barely changes** (C1-01) | Walked: programme, preview, start, goal paused and archived. Same limit (C1-01) |
| 5 | Runs and gym together | No hard legs before hard runs | Walked Home, Plan, Calendar; simulated. Strength-first plans break this 16 times (C1-03) | Walked Home, Plan, Calendar with both plans; rest day suggested |
| 6 | Boulderer | Session, attempts, project | Walked: session, problem, project, gym grades, discard | Walked: session, problem, review, saved; project and gym grades |
| 7 | HYROX | Stations, pacing, practice, race | Walked all five pages, a practice with run and station | Walked all five pages, a practice reviewed and started |
| 8 | Little equipment | Nothing impossible | 420 workouts and 14 programmes: nothing impossible except a fixed bar as a low bar (C1-17). **Bands ignored** (C1-16) | Same code |
| 9 | Back after a long break | Two lighter weeks, explained | Simulated: correct | Same code |
| 10 | Tired or ill | Easier choice, never forced | Walked all three check-in pages, swap and undo | Walked: very tired, rest taken, shown on Home, undo offered |
| 11 | Goals or days change | Rebuilt, history kept | Walked race edit and rebuild question; storage tests | Walked race edit and programme questions; storage tests |
| 12 | Move, skip, part of a session | Only that session changes | Walked move, same-day refusal, skip, finish early | Walked move, same-day refusal, skip, finish early |
| 13 | Log past workouts | Six real sessions, as written | Six sessions read back; form walked. **Crooked list, a needless extra button** (C1-13, C1-26) | Six sessions read back; form and its draft walked, kept after closing. Crooked list (C1-13) |
| 14 | Correct and delete | Everything follows | Table above; walked correct, invalid value, delete, keep | Walked: a run corrected, a wrong value refused, a workout edited, one deleted (78 to 77, still 77 after a restart) |
| 15 | Import health data | Once only, never doubled | Import rules by tests; permission page walked. **Real data needs a phone** | Needs a signed app |
| 16 | Back up and restore | Everything returns | Walked in every part; table above; signed updates ([25G](25G-DATA.md)) | Backup saved and app erased; small file restored by the release tests; **full history not verified** |
| 17 | Interrupted | Offered again, nothing lost | Walked run and gym after a kill; 40 kills during writes ([25G](25G-DATA.md)) | Walked run and gym after a restart: both offered again |
| 18 | Offline | Everything works | The walks need no server; only the update check uses the internet ([25H](25H-TECHNICAL.md)) | No page of the walks needs the internet; the iPhone app does not check for updates at all |

# Coaching over months

**In short:** the plans are careful, consistent and honest about their limits. Nothing unsafe was found. The main weakness is **sameness**: once a plan reaches its ceiling, both running and gym
stop developing for months.

Every athlete, date, race and training history here is invented. The app's real planners made the plans on a computer. That shows how the rules behave, **not** that anyone would improve.

### What was run

- **20 athletes**, 4 to 52 weeks: [totals](data/seasons.tsv), [week by week](data/season-weeks.tsv), [sets for each muscle](data/season-muscles.tsv) and [every day of every plan](programmes/).
- **618 single gym sessions** from both workout makers: 3 sets of equipment, 3 levels, 20 to 90 minutes, and six weeks of repeats: [list](data/generated-sessions.tsv).
- Tests: `Campaign001SeasonTest`, `Campaign001SessionsTest`. They give the same result each time.

### The owner's scenario

Assumed: half marathons on 2, 16 (the main one) and 30 May 2027, a goal of 1:59:59, four runs, gym on Monday, Wednesday and Friday, 30 km a week at the start, squat 87 kg × 10 now and 100 kg × 10 later.
Only the two squat figures, the three gym days, the time available and "three halves in May" come from the owner.

| Version | Peak week | Longest run | Rest days in 26 weeks | Most days in a row | Gym minutes | Hard leg day just before a hard run |
|--------------------------------|-----------:|---------------:|-----------------------:|--------------------:|---------------:|------------------------------------:|
| Running first, 60 min | 40 km | 16 km | 24 | 120 | 45 | 0 |
| Balanced, 60 min | 40 km | 16 km | 24 | 120 | 53 | 0 |
| Balanced, 45 min | 40 km | 16 km | 24 | 120 | 40 | 0 |
| Strength first, 60 min | 40 km | 16 km | 24 | 120 | 53 | **16** |
| Balanced, **three** runs | 39 km | 17.6 km | **43** | **6** | 53 | 0 |
| Balanced, plus HYROX on 3 July | 40 km | 16 km | 5 | 120 | 47 | 0 |

An ordinary week, balanced, 60 minutes (week 1):

| Day | Plan |
|------------------|------------------------------------------------|
| Monday | Full body, upper-body emphasis, 60 min, 22 sets |
| Tuesday | Threshold run, 5.6 km |
| Wednesday | Full body, 59 min, 19 sets, back squat 3 × 8–10 |
| Thursday | Easy run, 5.6 km |
| Friday | Full body, 59 min, 17 sets, back squat 3 × 5–7 |
| Saturday | Easy run, 5.6 km |
| Sunday | Long run, 13.2 km |

Race weeks, the weeks between the three races and the weeks after them are in [the full plan](programmes/scenario-balanced-60.md).

**What works**

- Gym work falls to about 21 light sets a week from the first race to the week after the last. Demanding leg work stops two days before each race.
- Between the races every run is easy. The app does not try to build fitness in two weeks.
- Four runs and three gym days fill the week, so there is no rest day. The app **says so each week** and does not forbid it. With three runs the same athlete never goes more than six days without rest.
- 0.38's change works: one note at a time, and the important ones (race close, day after a race) are still shown.

**What does not**

| Finding | What happens | Why it matters |
|---------------|------------------------------------------------|------------------------------------------------|
| **C1-01** | The gym plan is the same in weeks 3 to 16: same exercises, sets and repetition ranges | Fourteen weeks without a planned change. Only the weight can rise |
| **C1-02** | The long run reaches 16 km in week 5 and stays there until the race, eleven weeks later | Longer long runs go with faster half marathons in one study of runners ([PMC7496388](https://pmc.ncbi.nlm.nih.gov/articles/PMC7496388)); that is a link, not proof |
| **C1-03** | "Strength first" gives the **same** weekly squat sets (7) and hard leg sets (10) as "balanced", but puts a hard leg day before a hard run 16 times | The athlete pays for the choice and gains nothing measurable |
| **C1-04** | After the last race the running plan ends. From week 22 the week has **no running** until the athlete makes a new plan | A runner stops running because of a missing screen, not a decision |

The app does not promise 100 kg × 10, or a time under two hours, and neither does this report.

### The questions left over from 0.35 and 0.37

| Question | Answer now |
|------------------------------------------------|------------------------------------------------|
| Does HYROX running start again from the beginning after the last half marathon? | **No longer.** After the race weeks: 24, 31, 39 and 34 km, then the HYROX week |
| Long stretches without rest | Still possible when the athlete chooses seven training days. The app says it plainly. Accepted as the athlete's choice |
| Strength first clashes with hard runs | **Still there** (C1-03) |
| Too many repeated notes | **Better.** The same note still returns in up to 20 weeks, once a week |

### Other athletes

| Athlete | Judgement |
|--------------------------------------------|------------------------------------------------|
| Complete beginner, first 5K, 8 weeks | Gentle: two sessions a week, 15 minutes growing to 24. **C1-05:** many first-timers need 35 to 45 minutes for 5 km, so the race would be far longer than any session before it |
| 5K, 10K and half marathon | Sensible easy and hard balance, easier weeks and taper. The long run also stops growing for the last 8 to 12 weeks |
| Marathon, first time, 24 weeks | Longest run 24.8 km. Careful for someone who starts at 25 km a week. The app should say what that means for the last 17 km |
| Marathon, experienced, 52 weeks | 86 km a week, longest run 32 km. Nothing over 24 km in the first half of the year, because a half marathon comes first |
| Muscle, experienced, 90 minutes, five days | 72 minutes on average, 26 sets, at most 32. Balanced, but the sessions with 28 or more sets are long. It is the athlete who asked for 90 minutes |
| Muscle, beginner, body weight, 30 minutes | 28 minutes, 11 sets, 9 exercises in all: suitable, with little variety |
| Strength, 26 weeks | Main lift three times a week, 12 exercises in all, same plan throughout (C1-01) |
| Climber with two gym days | The app warns when climbing sits next to pulling work, but does not move anything. It still plans **no climbing training** |
| HYROX Singles and Doubles | Good station cover. When no day is free for a part simulation, it says so and explains what to do. At most 3.2 km of running inside one session, against 8 km in the race |
| Ill for a week | The week is reduced and rebuilt over three weeks. The taper is unchanged |

### Single sessions

| Asked for | 20 | 30 | 45 | 60 | 75 | 90 |
|------------------------------------|------------:|------------:|------------:|------------:|------------:|------------:|
| Gym Now, intermediate | 21 | 30 | 44 | 60 | 72 | 84 |
| Conditioning, coach's choice, intermediate | 20 | 23 | 40 | 58 | 69 | 88 |
| Conditioning, a chosen block pattern, intermediate | 15–19 | 22–30 | 40–44 | 43–50 | 45–52 | 45–52 |

Minutes planned, full gym. 201 of 618 sessions stay below 85% of the time asked for. **Every one of them says why.** So the old finding about unexplained short sessions stays closed.

- **C1-06.** Asking for 75 or 90 minutes with a block pattern gives about 50. The reason is shown only after the athlete has chosen.
- **C1-07.** Six weeks of coach-made conditioning is three sessions in turn. In circuits the repetitions rise on the third visit to a session.
  In **timed blocks the exercises, repetitions and minutes stay the same**. The app only advises "a slightly heavier weight" from the third visit, and sets no number of rounds to beat.

### Research

Labels: **F** read in full in this or an earlier campaign, **A** abstract or official summary only, **G** professional guidance, **C** convention, **J** our own judgement.

| Topic | Source | Label | What it means for the app |
|----------------------------------------|----------------------------------------------|------------|------------------------------------------------|
| Strength and muscle, healthy adults | [ACSM 2026 update](https://acsm.org/resistance-training-guidelines-update-2026/), based on 137 reviews | G, A | About 80% of the maximum and 2 to 3 sets for strength, about 10 weekly sets for each muscle for size. The app's plans agree. It adds that complex planning over time did not reliably matter |
| Easier gym weeks | [Coleman 2024](https://pmc.ncbi.nlm.nih.gov/articles/PMC10809978/) | A | A full week off lowered strength gains slightly. **There is no good evidence that a planned easy week is needed**, so C1-01 is about variety and progress, not safety |
| More sets | [Pelland, preprint](https://sportrxiv.org/index.php/server/preprint/view/460) | A | More weekly sets help strength less and less |
| Changing exercises | [Review, 2022](https://pubmed.ncbi.nlm.nih.gov/35438660/), [Baz-Valle 2019](https://pubmed.ncbi.nlm.nih.gov/31881066/) | A | Similar strength and size. Motivation was better with variety in one small study. Too frequent change may hinder |
| Strength with running | [Schumann 2022](https://link.springer.com/article/10.1007/s40279-021-01587-7), [Huiberts 2024](https://link.springer.com/article/10.1007/s40279-023-01943-9) | A | Little loss of strength. Greater when both are done in the same session. The app keeps them on separate days |
| Longest run | [Frandsen 2025](https://pmc.ncbi.nlm.nih.gov/articles/PMC12421110) | F | More injuries after a run over 10% longer than any in 30 days. The app keeps to it |
| Finger training | [Review of 11 studies](https://pmc.ncbi.nlm.nih.gov/articles/PMC9806751) | A | Stronger fingers, less certain climbing. Supports not prescribing it yet |
| HYROX rules 2026/27 | Official rulebooks, checked 26 December 2026 | F | No change needed. [Later articles](https://hybridfitnessmedia.com/2026/06/24/hyrox-competition-standards-2026-27-season/) report that an unfinished station disqualifies; **check this wording before the next HYROX change** |
| A set number of rest days for everyone | None found | J | So this campaign does not ask for one |

The sources for each rule remain in the policy papers for [0.33](../../strength-goals-0.33/17A-RESEARCH-AND-ARCHITECTURE.md), [0.34](../../conditioning-0.34/18A-RESEARCH-AND-POLICY.md),
[0.35](../../hyrox-0.35/19A-RESEARCH-AND-POLICY.md), [0.36](../../programme-intelligence-0.36/22B-RESEARCH-AND-POLICY.md) and [0.37](../../hybrid-coaching-0.37/23B-RESEARCH-AND-POLICY.md). Nothing found now contradicts them.

### Limits

No real athlete, no phone and no injury data. Mobility and stability were judged from the routines and the trunk work in each plan; no study was run on them. Health readings were not simulated again: the 0.39 tests cover the same code.

# Six real workouts

**In short:** all six sessions can be built, done, recorded, corrected, repeated and backed up, with exact block lengths. What cannot be written down truthfully is **choice**: an optional exercise, "one or the other", a
warm-up set before a test, or two weights for one exercise. The app's own workout maker writes sensible sessions, but plainer ones: no ladders, no choices, and the main lift rarely leads.

The words of the boards are in [REFERENCE_WORKOUTS.md](../REFERENCE_WORKOUTS.md). They are plans. Nobody's completed sets, weights or rounds are recorded there. The results typed in the tests are invented.

**Photographs.** The sessions were tested from the owner's written description. The nine photographs arrived after the report and are now in the [library](../REFERENCE_WORKOUTS.md#dates-and-pictures). Two names differ on the boards: the glute bridge of 23 December has no raised foot, and the hip thrust of 11 December says *front* foot. Neither changes a block, a length or a result here.

### How it was tested

`ReferenceWorkouts001Test` builds each session with the app's own code on real saved storage. It starts it, records every block, stops one block early, closes and reopens, corrects a set, repeats the session, then backs up and restores.
[Every line of every board](data/reference-lines.tsv) and [the results](data/reference-facts.tsv) are kept.

| Session | Block time | On the board | Personal bests found | Same after restore |
|-----------------|------------:|------------------------------------------------:|----------------------:|--------------------|
| 5 December | 30 min | 28 + 2 | 29 | Yes |
| 11 December | 28.5 min | 5 × 5.5 + 1 | 30 | Yes |
| 21 December | 32 min | 3 × 9 + 3, finisher read as 2 × 30 s of two exercises | 32 | Yes |
| 23 December | 31 min | 31 | 26 | Yes |
| 28 December | 31.5 min | 31.5 | 30 | Yes |
| 29 December | 30 min | 30 | 29 | Yes |

These are block times. Rest between blocks, preparation and cooldown are not on the boards and were not added.

### The sixteen questions

**Yes** native. **Partly** works with a compromise. **No** missing.

| | 5 Dec | 11 Dec | 21 Dec | 23 Dec | 28 Dec | 29 Dec | What is in the way |
|------------------------------------|-------------|-------------|-------------|--------|-------------|-------------|------------------------------------|
| 1. Written accurately | Partly | Partly | Partly | **Yes** | Partly | Partly | The lines below |
| 2. Right exercises exist | Partly | Yes | Partly | Yes | Partly | Partly | Three variants missing, one movement unknown |
| 3. Blocks kept | Yes | Yes | Yes | Yes | Yes | Yes | |
| 4. Ranges and ladders | Yes | Yes | Yes | Yes | Yes | Yes | |
| 5. Optional exercise | **No** | – | – | – | – | **No** | Only a whole block can be optional |
| 6. Interchangeable stations | – | – | – | – | – | **No** | One is chosen beforehand, or swapped during the workout |
| 7. Alternative finishers | **No** | **No** | – | – | – | – | Same |
| 8. Each side | Yes | Partly | Partly | Yes | Yes | Yes | "Dead bug 16–20" and "20" become each side. "16 alternating" must be entered as 8 each side |
| 9. Distance, time, weight and repetitions together | Partly | Partly | Yes | Yes | Yes | Yes | Each exercise takes one target. Different exercises in a block may differ |
| 10. Warm-up then retest | – | **No** | – | – | – | – | Kept as a 3, 8 ladder. "Heaviest weight for 8" can only be a note |
| 11. Done with the timers | Yes | Yes | Yes | Yes | Yes | Yes | |
| 12. Unfinished work kept | Yes | Yes | Yes | Yes | Yes | Yes | |
| 13. Save, reopen, correct, repeat | Yes | Yes | Yes | Yes | Yes | Yes | |
| 14. Personal bests and totals | Yes | Yes | Yes | Yes | Yes | Yes | |
| 15. Counts for recovery and coaching | Yes | Yes | Yes | Yes | Yes | Yes | |
| 16. Backup and restore | Yes | Yes | Yes | Yes | Yes | Yes | |

Also missing: an amount without a unit ("6–8" on the air bike, "20" on the rope). That is correct behaviour. The app should not guess a unit, and neither did this test: those lines have no target.

No genuine defect was found in this storage test. Results on real screens are in [the next section](#on-the-screens).

### On the screens

The six sessions, with the invented results, were put into the published app from a backup, then used by hand on Android 15, and looked at again on 9 and 16.

| | Android | iPhone |
|------------------------------------------------|------------------------------------------------|------------------------------------------------|
| All six listed as favourites, every block and exercise readable | Yes, also at the largest text in the dark | Yes. At the largest text in the dark, the three looked at also read well |
| Edit: block lengths, kinds and targets as on the board | Yes | Yes, on the one session opened (R5) |
| Start; clock, targets and next block | Yes | Yes |
| Record a round | Works. **A refused round hides its reason** (C1-32) | The same: a weight left empty is refused, and the reason is at the top of the window (C1-32) |
| App closed in the middle | "Unfinished workout" on Today; the time away is not counted | Offered again under Gym now, marked Recovered; the time away is not counted |
| Read an old session | Complete, but sets first and blocks last (C1-33) | The same (C1-33) |
| Progress | Volume, bests and muscles include them | The page opens; "This week" is empty, as these sessions are older. Longer periods were not opened with these six |

### Exercises checked against the catalogue

| On the board | Catalogue | Result |
|------------------------------------------------|------------------------------------------------|-------------------------------------------|
| Banded kettlebell goblet squat | Kettlebell Goblet Squat; Banded Pause Squat | **Missing**: no band at the knees |
| Three-point row, hand on a chest-height box | Dumbbell Row uses a bench; Chest-Supported Row lies on it | **Missing** |
| Barbell split squat, both feet down | Dumbbell Split Squat; Bulgarian Split Squat | **Missing** |
| Foot-elevated single-leg hip thrust | Double-Elevated Single-Leg Hip Thrust | Present, if the shoulders are also raised |
| Kettlebell tightrope rotation | Kettlebell Tandem-Stance Around-the-Body Pass | Present, found by its other name |
| Adductor sliders | Slider Lateral Lunge | Present, found by its other name |
| Weighted dead bug, weight above the chest | Plate-Weighted Dead Bug | Present |
| Standing Arnold press; kneeling overhead press | Both | Present |
| Q-rope pulldown | Seated Rope Pull; Timed Standing Rope Pull | Present |
| Bird dog row | Bench Bird Dog Row | Present. The owner confirmed the bench |
| Resistance band flutter | Anchored Band Flutter Kick | Not known. Not assumed to be the same |

Three are confirmed missing, and Spartan Rotation waits for a description: [backlog](../MISSING_EXERCISES.md). That is below seven, so nothing is due.

### What the app writes by itself

Compared at 30 minutes, full gym, intermediate athlete, general fitness:

> **The app, 5-minute blocks:** goblet squat, dumbbell row, dead bug · kettlebell sumo deadlift, dumbbell floor press, air bike 60 s · reverse lunge, Arnold press, plank 30 s
>
> **The board, 21 December:** bird dog row, sumo deadlift, dead bug · pause squat, Arnold press, curl · one-arm bench press, reverse lunge, SkiErg 100 m · core · finisher

| | The boards | The app | |
|----------------------------|------------------------------------------------|------------------------------------------------|--------------|
| Choice and pairing | Heavy, light and core or cardio together | The same idea | Level |
| Main strength exercise | A barbell lift leads three of six sessions, with a ladder | Dumbbells and kettlebells lead. A barbell leads only when "strength and fitness" is chosen | **Board better** |
| Block length | 5.5, 7, 9 or 14 minutes | 5, 7, 10 or 14 | Level |
| Use of the time | 28 to 32 minutes of work | "Coach's choice" plans 23 of 30 minutes. A block pattern fills 27 to 30 | **Mixed** |
| Balance of movements | Good over a week, not in each session | Squat, hinge, push, pull and trunk in every session | **App better** |
| Strength with conditioning | Slams, swings and rope between lifts | One machine, 60 seconds | Level |
| Variety | New every time | Three sessions in turn | **Board better** |
| Core and stability | Every session | Every session | Level |
| Choice for the athlete | Often | None, except to skip a finisher | **Board better** |
| Progress | Ladders and retests | Repetitions rise, or advice to use more weight. No ladder and no retest | Mixed |
| Recovery | Unknown | Lighter after hard days, and says so | **App better** |
| In a busy gym | Two or three stations a block | The same; an exercise can be swapped | Level |

**By length** (minutes planned): [every session](data/generated-sessions.tsv)

| | 20 | 30 | 45 | 60 | 75 | 90 |
|-----------------------|--------------------|------------------|----------|----------|------------------------------------|----------------|
| Strength | 3 exercises | 3 and a plank | 4 or 5 | Full | A little short | A little short |
| Conditioning | Two short circuits | Leaves 7 minutes | Good | Good | Good from "coach's choice"; block patterns stop near 50 | The same |

**Over six weeks**, twice a week: three sessions in turn, four visits to each. In circuits repetitions rise from 8–10 to 10–12 on the third visit. In timed blocks the plan stays the same, with advice to use more weight.

The boards are useful examples of format, not proof of better training.

### Worth considering later

1. **"Optional" and "one of these" for an exercise inside a block.** It answers four of the six sessions and is the most useful single change.
2. A ladder on the first strength exercise when the workout maker writes a longer block.
3. A test set: "warm up, then your heaviest weight for 8".
4. A number of rounds to beat, shown from the last visit.

# The owner's strength requirements

The [supplementary brief](BRIEF_SUPPLEMENT.md) of 29 December 2026, checked against the published 0.39.0. **Nothing was changed.**

**In short:** more exists than is visible. Mixed measurements, AMRAP, EMOM, muscle choice, a full exercise library and custom lengths are already in the app. The real gaps are in **what the coach chooses**, not in what the
athlete can record: someone with a dip belt gets plain push-ups for 24 weeks, and someone with bands gets a strength programme without a single band exercise. A programme also knows only one length and one set of equipment.

No new engine is needed. Everything below extends the existing one.

### Every requirement

| # | Requirement | State | What is true today |
|--------|------------------------------------------------|---------------------------------------------|------------------------------------------------|
| 2.1 | Exercise list lines up | **Confirmed defect** (C1-13) | [Below](#the-crooked-exercise-list) |
| 2.2 | Logging a past workout is easy | Partially supported | [On the screens](#on-the-screens) |
| 3 | Repetitions, weight and time together | **Already supported** | 431 of 516 exercises can also hold a time. 15 swings, 24 kg and 30 seconds is one set |
| 3 | Repetitions in a timed exercise | Partially supported | Only 16 timed or distance exercises can also count repetitions |
| 3 | Target and result kept apart; a timer never completes anything | **Already supported** | Work ends as "Done", "Not all done" or "Skipped", chosen by the athlete |
| 3 | One target with two measurements, such as "15 in 30 seconds" | New | A target holds one. The result can hold both |
| 3 | Bands and machine settings | Supported but difficult to discover | A free text label, never kilograms |
| 4 | Weighted pull-up, chin-up, dip, press-up, plank | Partially supported | Exercises exist, with their own history and bests. Weighted pull-ups, chin-ups and dips ask for a **belt**; a **vest** owner is never offered them |
| 4 | Assisted pull-ups and dips | **New** | None exist. Searching "assisted pull up" finds nothing |
| 4 | Body weight never mixed into totals | **Already supported** | Body weight is never added to weight lifted; bodyweight and weighted bests never compete |
| 4 | Missing weight is not zero | Partially supported | No weight is stored as "no external load", so "forgot to type it" and "none" look the same. The set shows no kilograms, and earns no weight best |
| 4 | Coach prescribes weighted bodyweight work | **Confirmed defect** (C1-15) | [Below](#equipment-the-coach-forgets) |
| 5 | Dumbbell Squat and Press | **Supported but difficult to discover** (C1-14) | It is the Dumbbell Thruster. The search finds nothing |
| 6 | Exercise Library | **Supported but difficult to discover** | Complete, under Strength, then Exercises. Not in Settings |
| 6 | Guides | Partially supported | Setup, steps, cues, mistakes, breathing, safety, muscles and alternatives: yes. Benefits, sport use, progressions: no |
| 6 | Filters | Partially supported | Muscle, equipment, movement and role: yes. Difficulty, place, sport and benefit: no |
| 7 | Every five minutes from 10 | Partially supported | [Below](#length) |
| 7 | Different time on different days | **New** | A programme has one length |
| 7 | Shorten one planned session | Partially supported | "Do fewer sets" takes one set from each exercise. No target time, and no longer version |
| 8 | Saved places (gym, home, park) | **New** | The last choice is remembered. There are no named places |
| 8 | Equipment list | Partially supported | A programme knows 80 kinds, with vest, belt, parallel bars and skipping rope. **Gym Now offers 23** and leaves those four out |
| 8 | Band types, levels, anchor | Partially supported | The anchor: yes. Loop, mini-loop and tube are all "band" |
| 9 | Muscles for one workout | Partially supported | Six groups, any combination, under "More choices". No single biceps, glutes or calves |
| 9 | Muscles for a programme | **New** | Only general goals |
| 9 | Muscles to avoid | New | Single exercises can be excluded, not a muscle |
| 9 | Choose on the muscle map | New | The map is a picture. It cannot be touched |
| 10 | Supersets, circuits, AMRAP, EMOM, intervals, for time, ladders, finishers | **Already supported** to build, do and record | The coach writes circuits, timed blocks, AMRAP, EMOM and intervals. It writes no ladder and no "for time" |
| 10 | Self-paced or as many as possible | Partially supported | A timed block is self-paced; AMRAP asks for "moderate to challenging". The difference is not explained at the choice |
| 10 | Optional exercise, "one of these" | **New** | Only a whole block can be optional ([25F](25F-REFERENCE_WORKOUTS.md)) |
| 11 | Objectives | Partially supported | Strength, muscle, general, power, running; conditioning adds endurance, aerobic, low impact, climbing. No mobility, balance or "maintain" |
| 12 | The six boards | Partially supported | [25F](25F-REFERENCE_WORKOUTS.md): all six dates are accounted for |
| 13 | Programmes for all these people | Partially supported | [Below](#fourteen-programmes) |

### The crooked exercise list

**Cause.** Each row in the shared exercise list holds a name and a line of detail, but the block of text is not told to fill the row, so the button centres it (`ExercisePicker.kt:86`). Every row is centred by its own width, so no
two start at the same place. The same list during a workout, and the one in the workout builder, have the missing setting and line up.

**Where it shows.** Logging a past workout and choosing the exercise of a strength goal, on **both** platforms, since both use this one component. One setting in one place corrects them all.

The owner's screenshots did not reach this session. The pictures below are from the walks.

**Android 15, published app.** Walks `k-*` and `o-*`, a 26-week history.

| Step | What the pictures show |
|---------------------------------|------------------------------------------------|
| Open the form | Two presses of "Log a past workout" (C1-26) |
| Choose exercise, light and dark | **The list is crooked, as reported** (C1-13): Back Squat, Dumbbell Row and Push-Up each start at a different place |
| Largest text | Crooked too. Names are complete; about three fit |
| Keyboard open | It does not cover the search box. On an ordinary phone four results stay visible at normal text and two at the largest. **On a small phone (720 × 1280) only one does.** "Cancel" is behind it; the phone's own back works |
| "squat and press" | **0 matching exercises**, and no hint (C1-14) |
| "Weighted Pull-Up" | Found, with its equipment |
| Settings | No row for the exercise library, as reported |

| Weighted Pull-Up, added weight and reps | Typed with the number keyboard; shown as "10 total" × 6 |
|-----------------------------------------|------------------------------------------------|
| Remove a set | In "Set 1 options" |
| Choose the date | Works; days to come are greyed out |
| Finish workout | Offered once an exercise is saved |
| **App closed before finishing** | **Android: lost** if you swipe the app away, although the page says "saved to workout draft" (C1-31). Kept if Android closes the app by itself. Until this is corrected, press Finish workout first; a finished workout can be edited |

**iPhone 17, published version.** The list is crooked in light, dark and at large text. One press opens the form, so C1-26 is Android only. The search box must be tapped before the keyboard appears; on Android it is ready at once. The goal form, Gym now and Settings showed no fault; Settings has no row for the library here either.

### Equipment the coach forgets

**2,268 workouts and 56 programmes** were made with seven sets of equipment, three levels and 28 lengths: [lengths](data/future-lengths.tsv), [muscles](data/future-muscles.tsv), [programmes](data/future-programmes.tsv).

| Finding | Evidence | Effect |
|------------------------------------------------|------------------------------------------------|-------------------------------------------|
| **C1-15, medium.** Weighted bodyweight exercises are never planned | An experienced athlete with bars, belt, vest and plates: 96 sessions in 24 weeks, **none** weighted. Bodyweight squats for 8 to 12 from the first week to the last ([programme](programmes/supplement/04-experienced-weighted-calisthenics.md)) | Too easy to make a strong person stronger |
| **C1-16, medium.** Bands do almost nothing in a strength programme | Athletes 02 and 03 own bands. **No** band exercise in any week. A one-off workout uses the banded row, but only with an anchor. Conditioning does use bands | Buying a band changes nothing |
| **C1-17, low.** A pull-up bar counts as a low bar | 233 park workouts contain an inverted row. Right for a gym rack, wrong for a fixed bar overhead | An exercise that cannot be done |
| Otherwise clean | No other workout or programme asks for equipment the athlete does not have | Good |

Bands deserve better: eight trials found similar strength gains from bands and from ordinary weights ([PMC6383082](https://pmc.ncbi.nlm.nih.gov/articles/PMC6383082)). The trials are few and mostly short.

### Length

Time planned, as a share of time asked for, over all levels and equipment:

| Asked | Strength | Conditioning, coach's choice | AMRAP | EMOM |
|------------:|-----------------|------------------------------|---------------|---------------|
| 10 | Refused | Refused | Refused | Refused |
| 15 | Refused | 93–100% | 100% | 100% |
| 20 | 100–110% | 80–100% | 75–95% | 100% |
| 30 | 93–100% | 73–100% | 97–100% | 90–93% |
| 45 | 82–100% | 87–98% | 69–89% | 64–93% |
| 60 | 73–100% | 83–97% | 58–95% | 55–90% |
| 70 | 63–96% | **63–74%** | **51–64%** | **49–76%** |
| 75 | 59–96% | 89–100% | 88–100% | 85–97% |
| 90 | 49–96% | 91–99% | 78–99% | 78–94% |
| 120 | 37–75% | 79–97% | 64–93% | 64–92% |

- The engine already takes **any** whole number of minutes. Gym Now shows only 20, 30, 45, 60, 75 and 90. The programme form has a free field, from 20 to 120.
- **C1-18, low.** Conditioning gets **shorter** when you ask for more: 65 minutes gives 58, 70 minutes gives 52. The number of blocks changes at that point.
- 20-minute strength comes out at 21 or 22 minutes in 19 of 21 cases.
- Strength does not pad long sessions, and says why. That is right.
- **Ten minutes** is possible as one short block without the usual warm-up time. It should be called what it is: a short session, not a full one.

### Fourteen programmes

At 4, 8, 12 and 24 weeks. Each has a [12-week example](programmes/supplement/).

| Athlete | Suits the equipment | Verdict |
|--------------------------------------|---------------------|------------------------------------------------|
| 1. Beginner, outdoors, nothing | Yes | Safe and clear. Says that no real pull is possible |
| 2. Beginner, home, bands | Yes | **The same plan as with nothing** (C1-16) |
| 3. Outdoors, bands and bar | Yes | Good balance; bands unused |
| 4. Weighted calisthenics | Yes | **Too easy** (C1-15) |
| 5. Strength, gym | Yes | Good |
| 6. Chosen muscles | Yes | Balanced plan; muscles cannot be chosen |
| 7. Short AMRAP and EMOM | Yes | One conditioning day a week, always a circuit. The style cannot be chosen |
| 8. Different time each day | Yes | Must use the shortest day for all |
| 9. Gym and park in turn | Yes | Must use the poorer equipment for all |
| 10. Strength and running | Yes | Good, and light enough for running |
| 11. Boulderer | Yes | Pulling included; no grip plan |
| 12. HYROX, strength and conditioning | Yes | Good variety: 41 exercises |
| 13. Back after ten weeks off | Yes | **Good:** two lighter weeks, and it says so |
| 14. Less time and equipment | Yes | Sensible; only five exercises |

- Every plan of 4 to 24 weeks changes only **one to four times**. C1-01 is therefore not special to one athlete: it is how the planner works.
- No plan puts hard work for the same muscle on neighbouring days.
- Beginners without weights never get direct work for biceps, triceps, hamstrings or calves. The app does not say so.

Some variation helps, and constant change may hinder ([review of eight studies](https://pubmed.ncbi.nlm.nih.gov/35438660/)). So the answer is a planned change every four to six weeks, not a new workout each time.

### What the research supports

| Question | Evidence | Meaning for the app |
|------------------------------|------------------------------------------------|------------------------------------------------|
| Are short sessions worth it? | Weekly volume matters more than frequency; at least four sets a week for each muscle ([PMC8449772](https://pmc.ncbi.nlm.nih.gov/articles/PMC8449772)). One short session a week helps beginners for about 12 weeks ([Sports Medicine 2024](https://link.springer.com/article/10.1007/s40279-024-02009-0)) | Offer 10 and 15 minutes. Say what a short session is good for |
| Does EMOM differ from AMRAP? | Yes. With the same work, EMOM gave a lower heart rate and less fatigue than AMRAP ([25 people](https://peerj.com/articles/19265), [12 people](https://frontiersin.org/journals/physiology/articles/10.3389/fphys.2024.1358191/full)) | Prefer EMOM for skill, beginners and tired days. Small studies: a preference, not a rule |
| Supersets? | About half the time for similar volume ([PMC8449772](https://pmc.ncbi.nlm.nih.gov/articles/PMC8449772)) | The first tool when time is short |

Search results and abstracts were read, not every full paper. Block lengths, ladders and "one hard day, one easy day" are coaching custom, not proven rules.

### Proposed design

| Area | Proposal | What it touches |
|------------------------------|------------------------------------------------|------------------------------------------------|
| **Places** | "Gym", "Home", "Park": a name and its equipment. Chosen by one chip in Gym Now, and per day in a programme | One new table. No old data changes |
| **Time for each day** | The same day rows hold a place and minutes. One length stays the default | Programme settings. Old programmes keep their one length |
| **Muscles in a programme** | "Coach decides" first; then up to three priorities, and muscles to spare. Extra sets come from the same weekly budget | The existing weekly set budget. No second planner |
| **Finer muscles** | The 23 regions of the muscle map, as a list first. Touching the map comes later, never as the only way | The guides already hold them |
| **Change today's session** | "I have 25 minutes": the same maker shortens it, main lift first. Only that day changes | The existing "change this session" |
| **Assistance** | Its **own exercise** ("Band-Assisted Pull-Up", "Machine-Assisted Pull-Up"), with the setting as text | Catalogue only. **Not** a negative weight: that would corrupt every total and best |
| **Vest or belt** | Both as choices of the same weighted exercise | Catalogue data |
| **Exercise Library in Settings** | One more row beside Training words, opening the **same** page | One link |
| **Benefits** | A short list of adaptations for each exercise, main and supporting, then the Wiki text | Catalogue data with review (O-02, then O-01) |

**Where I disagree with the brief**

1. **Not a row of chips for every five minutes.** Twelve or more chips make the first screen harder for a beginner. Better: the present chips, 10 and 15 added, and a − / + control in steps of five.
2. **Not repetitions for every timed exercise.** A plank has none. Allow it exercise by exercise, where counting makes sense.
3. **Not "difficulty" and "place" as new facts to maintain.** Difficulty already exists as suitability, and a place is only its equipment. Both can be filters without new data.
4. **Benefits before the Wiki.** Text written first would have to be rewritten.

**What must stay true:** one catalogue, one planner, one storage. Recorded sets keep the meaning they were saved with. Unknown stays unknown. Widgets and the calendar show the length of that day. Nothing needs the internet, and exports to Health Connect and Apple Health do not change.

### Order and size

| Step | Contents | Why here | Size | Done when |
|--------------------------|------------------------------------------------|------------------------------------------------|----------|------------------------------------------------|
| **0.40, corrections** | C1-13 list alignment; C1-14 search names; C1-17 low bar; C1-18 length step; library link in Settings; 10 and 15 minutes and the five-minute control in Gym Now; vest, belt, parallel bars and skipping rope in Gym Now | Small, clear, no change to stored data | S each | Pictures on both platforms. The length table never falls as time rises. The owner's phrase finds the thruster |
| **0.41, coaching** | C1-15 weighted bodyweight, C1-16 bands, together with C1-01 (planned change) | One change of the planner's choices, tested once | M | Athletes 2, 3 and 4 above get suitable plans. Everyone else's plan changes only where intended |
| **0.42, places and days** | Places; time and place for each day; shorten today | The owner's most useful new feature. Needs a new table and a backup change | L | A 20, 35 and 50 minute week, park on Saturday. Old programmes, backups and updates unchanged |
| **0.43, muscles and choice** | Muscles for a programme and to spare; optional exercise; "one of these"; assisted variants; missing exercises | Builds on 0.42's day settings | L | All six boards written without a compromise |
| **0.44, Wiki** | Benefits, then text | Research and writing, not risk | L | Every claim has a source or is marked as custom |

**Not all of it belongs in 0.40.** 0.40 should stay a release of corrections. This table fits into the [roadmap for the whole app](ROADMAP.md).

**Risks.** Plans change for people in the middle of a programme: keep the current programme until they ask for a new one. More choices can bury a beginner: "Coach decides" stays the default everywhere. Places need a backup version: an older app will refuse a newer backup, as today.

**Tests needed:** the 28-length matrix and the 14 athletes as permanent tests; migration and backup tests for the new table; the full signed update; pictures at normal and largest text on both platforms.

### Questions for the owner

Answered on 29 December 2026:

1. **Photographs:** received, now in the [library](../REFERENCE_WORKOUTS.md#dates-and-pictures). The screenshots of the exercise list still have not arrived; the same fault is visible in the campaign's own pictures (C1-13).
2. **Spartan Rotation:** a dumbbell lifted across the body, alternating sides, with weight transfer, hip hinge and controlled turn. The technique still has to be checked.
3. **Bird dog row:** on a bench. **Band flutter:** still unknown, and not guessed.
4. **Two places:** keep the aim of the programme, choose exercises that suit each place. The main lifts need not be the same. Records and progress stay separate for each exercise.

# Data and updates

Production storage code throughout, on real SQLite files. "Desktop" results prove behaviour and compare sizes. They say nothing about the speed of a phone.

### Saving, failing and trying again

New tests of this campaign, audit only ([failed-writes.tsv](data/failed-writes.tsv)). After each failure the whole database was compared with what it was before, with SQLite's own integrity and link checks.

| What went wrong | Tried | Data whole afterwards | Trying again works |
|------------------------------------------------|-----------------------------------------:|------------------------------------------------|--------------------|
| Restore, one write refused | 200 places spread over its 1,040 writes | 200 of 200 | Yes |
| Restore, SQLite itself says the disk is full | 1 | Yes | Yes |
| Starting a workout, adding an exercise, saving three sets, finishing: every write refused in turn | 16 | 16 of 16 | Yes, every time |
| The app killed during a restore | 24 moments | 24 of 24: 17 kept the old data, 7 had all the new | Yes |

Nothing was ever half saved. **Until now no test covered a full phone.** These should become permanent (finding C1-19).

### The same on a phone

On an Android 15 test phone with the published app:

| What was done | Result |
|------------------------------------------------|------------------------------------------------|
| Phone filled during a gym workout, then a set recorded | The set was saved and still there after the app was opened again. The database check found no fault |
| App opened on a full phone | **It closes at once, without a word** (C1-35). Google's own Clock failed on the same phone; Settings opened. After making room everything was there |
| App killed while a backup was being restored | All 1,038 activities of the backup were there; no fault |
| Time zone changed to Auckland, then Honolulu, then back | Today, the week and the days to the race followed the phone's date |

The tests left 0 to 100 MB according to Android, but it keeps the last part for itself, so all of them were full for an app. How much room the app needs to open is not known.

### Every required area

| Area | Evidence | Kind |
|------------------------------------------------|------------------------------------------------|------------------------------------|
| Shared storage correct | 788 storage tests, passed on the released commit | Reused, same code |
| Interrupted and failed writes, termination, restart | The table above; recovery journeys in [25D](25D-JOURNEYS.md) | New |
| Unfinished workout survives | Six sessions restarted in the middle and continued ([25F](25F-REFERENCE_WORKOUTS.md)) | New |
| Deleting and correcting | Same six sessions corrected and compared; a deleted import stays deleted | New and reused |
| Duplicates | 30 named tests; a planted fault that brings a deleted run back is caught | Reused, checked by a planted fault |
| Migration run twice, or from any older schema | All 25 older schemas, filled with up to 1,318 rows, opened by today's shared code: every row kept, the same structure as a new installation, links whole, a second opening changes nothing ([migrations.tsv](data/migrations.tsv)) | New |
| Damaged or incomplete files | 22 named tests refuse them before touching the database | Reused |
| Low memory | Growth table below | New |
| Dates, time zones, clock changes | Existing tests in 13 files; the app opened in Auckland and Honolulu | Reused and new |
| Units and rounding | Pound round-trip tests; a planted wrong pound is caught by six tests | Reused, checked by a planted fault |
| Backups between Android and iPhone | One shared implementation reads and writes both since 0.39. The shared tests run on both platforms. On the iPhone screen a small file was restored; **a full history through Apple's file window was not** ([25C](25C-IPHONE.md)) | Reused |

### Growing backups, and the 15.6 MB question

Extreme data on purpose: each workout has a note of 9,500 letters. Normal training makes about 0.8 MB a year. A hybrid athlete's five years are 3.8 MB.

| Workouts | Backup | Memory for export | Memory for restore | Time, export and restore, desktop |
|-----------------:|---------------:|-------------------:|--------------------:|-----------------------------------|
| 225 | 7.8 MB | 64 MB | 64 MB | 3.5 s and 2.5 s |
| 450 | 15.7 MB | 96 MB | 96 MB | 4.0 s and 3.2 s |
| 900 | 31.3 MB | 192 MB | 192 MB | 8.2 s and 6.4 s |
| 1,800 | Refused | – | – | – |

- The 0.39 correction holds: what failed at 224 MB now works at 96 MB.
- **Finding C1-20, low.** Above 32 MB the app refuses to make a backup and says so. The data stays safe on the phone, but there is no way to copy it out. Normal use would take about 40 years to get there.
- Memory still grows with the file: roughly six times its size. The 32 MB limit is what keeps that safe.

### The four tables the 0.39 upgrade data leaves empty

| Table | Can it hold data? | Where it is tested |
|-----------------------------------------------|------------------------------------------------|------------------------|
| `preserved_best_efforts` | Yes, but only a restore writes it: bests whose run is no longer there | Restore tests |
| `strength_programme_current` | Yes. The upgrade data has a programme in another state; a second set of data fills this one | Storage tests |
| `plan_adjustments`, `training_plans` | Only from old versions. Nothing writes them today | Restore of old backups |

None hides a risk. Fill `strength_programme_current` in the next upgrade data; the others cannot be filled by using the app.

### Updating from every published version

Each old version was installed from its published file, filled with invented data, and updated in place to the published 0.39.0. Then every row was compared. This was done on an Android 15 test phone, not on a real one.

| From | Versions | Result | Kind of evidence |
|------------------------------------------|-----------------:|------------------------------------------------|-------------------------------------|
| 0.26.1 to 0.29.0, and 0.38.0 | 6 | The complete release check passed | Actual signed update |
| 0.15.1 to 0.26.0 | 16 | Every row kept, but for one that is converted on purpose (below) | Actual signed update, row by row |
| 0.30.0 to 0.37.0 | 11 | The same, and one settings row that grew. The strict release check reports that row as a difference | Actual signed update, row by row |
| 0.15.1, step by step through 21 versions | 1 chain | Every row of the first version still there | Actual signed updates |
| Older data formats | 25 | 25 of 25 converted | Historical migration, not an update |
| Old backup files | – | See the restore tests above | Backup restoration, not an update |
| 0.14.0 and older | – | Cannot be updated in place: they were signed with another key | Unavailable |

**The two rows.** [Version by version](data/updates.tsv).

- `gym_current` says which old gym plan is in use. Version 0.36 turned that plan into a programme, so the row is emptied after the change. Updates from 0.36.0 and later do not touch it.
- `coaching.seen.notes` lists the notes the athlete has already seen. Opening 0.39 near a race adds one. The earlier ones stay.

**No training data was lost in any update.** The release check should allow that list to grow; otherwise it raises a false alarm.

The data was invented and small, about 250 rows. Large histories were tested by restoring a backup, not by updating.

# Architecture, reliability, security, performance

Published version 0.39.0-test1 / 57. Findings carry the numbers used in the [register](FINDINGS.md).

### Architecture: resolved, or only moved?

| Earlier finding | Verdict now | Why |
|----------------------------------|------------------------------------------------|------------------------------------------------|
| ARCH-01 Android's own goal form | **Resolved** | One shared form. No Java screen is left |
| ARCH-02 Two programme generators | **Resolved** | One generator and one programme type. The old block is converted once and only its reader remains |
| ARCH-03 Storage rules twice | **Resolved for the rules.** One part remains by design | Every save, restore and retention rule exists once. The table definitions still exist twice: in `ProfileDatabase.java` for Android and in `SchemaStatements.kt` for shared code. The second is generated from the first and a test compares them, so they cannot drift unnoticed |
| ARCH-04 Gym Now did too much | **Coordinator resolved, screens not** | The coordinator went from 2,868 lines to 560, in parts that cannot write at the same time. The screen beside it has a function of about 990 lines |
| ARCH-05 Unused code | **Resolved** | `check-unused.py` finds none in 1,072 files. It compares names, so an unused function that shares its name with a used one can escape |

| Size | Production lines | Test lines |
|------------------------------------|--------------------:|-------------:|
| Rules (`sharedDomain`) | 88,382 | 44,770 |
| Storage (`sharedStorage`) | 20,464 | 29,463 |
| Screens (`sharedUi`), both platforms | 60,367 | 11,835 |
| iPhone only | 11,272 | |
| Android only | 18,329 | 47,810 |

**What is good.** The layers hold: no rule imports storage or a screen, no storage class imports a screen, and no shared file imports Android or iOS code. Rules can be tested without a device. There are
two TODO notes in the whole application.

**What is not (C1-08).** The remaining size is in screens. `SharedGymWorkoutScreen`, `StrengthInsights` (1,790 lines) and `SharedDashboards` (1,424) hold functions of several hundred lines, and 216 of about 7,600
functions are longer than 150 lines, many of them catalogue data. Screens also have the fewest test lines for their size. Every usability change of the next releases lands there, so split each one when it is
next changed. A separate rewrite is not worth its risk.

37 screen files use storage types directly. That is a shortcut, not a fault: it makes a storage change touch screens.

### Reliability: REL-03

| Failure | Kind | State after this campaign |
|------------------------------------------------|----------------------------------|------------------------------------------------|
| iPhone stops settling after Return to recording | Application, mechanism suspected | See "Machine evidence" below |
| Unfinished strength set, Android 15 | Test, cause suspected | Not seen again. **Still not proved fixed** |
| Test page crash in 0.34.1 | Unknown | Not seen again. **Still open** |
| Emulator's own launcher "isn't responding" | Machine | Found by this campaign. It covered our app and made walks fail. The walker now notes and closes it |

**Machine evidence.** On the iPhone 17 simulator the published app was sent away from a recording and brought back 320 times: eight walks of 40, four in light and four in dark (run 52543816168). It settled every
time; the slowest return took 2.2 seconds. The fault did not appear.

A run that is not repeated proves nothing, and neither does one that is. REL-03 stays **partly resolved**.

### Security and privacy

| Area | Result | Evidence |
|------------------------------------------|------------------------------------------------|------------------------------------------------|
| Libraries in the app | 124, no known notice | OSV, 29 December 2026. OSV knows some of these packages poorly, so "none" is weak evidence |
| Build tools | 151, **11 with notices** (guava, protobuf-java, netty, commons-compress, jose4j, bouncycastle, jdom2) | They come with the Android and Gradle tools, run only on build machines and are not in the app. **C1-09**, low |
| Kotlin build-tool notice CVE-2026-135284 | Still open, build machine only, corrected in Kotlin 2.5.0 | Move to 2.5.x when Compose supports it |
| Network | Two purposes: the optional update check and an update you choose. Both go to GitHub. Two links open HYROX pages in the browser | Addresses in the source; unencrypted traffic is off by default |
| Android backup by the system | Off (`allowBackup=false`) | Manifest |
| Permissions | 33 on Android, each tied to a feature, asked for when used. Health permissions are optional one by one | Manifest. **All 16 health permissions are for optional imports**; none blocks the app |
| Battery exception request | Asked only from the recording page | The one permission a shop review would question |
| Backup file | Holds everything in readable text and is **not encrypted**. The iPhone says so beside the export buttons; Android says it only under Privacy (**C1-11**, low) | Known choice. A password option belongs in the opportunities list |
| Diagnostics | Cleaned of names, places and values by shared code with its own tests | Reused from 0.39: same code |
| Release signing | The key exists only in the publishing job on `main`; pull requests never receive it | Workflow file |
| Origin of the files | Every published file names its commit and is checked before publishing | Run 52527016406 |
| Workflows | Read-only by default; no job runs a stranger's pull request with secrets | Workflow files |

**C1-10, low: outside build steps are named by a movable label.** All of the workflows' outside steps use labels such as `@v2`, which their owner can point at new code. One of them,
`reactivecircus/android-emulator-runner`, runs in the publishing job after signing, where the finished file and a token that can change releases are present. Naming the exact commit closes this. It is a CI
change, so it is only recommended here.

**Repository protection.** `main` has no protection: nothing on GitHub's side stops a direct push or a merge with failed checks. The release gate protects publication, not the branch. Secret scanning and
push protection are on. This is the owner's decision and was not changed.

### CI Stage 1

One release cannot show a trend. These are job minutes from GitHub's own start and finish times, without waiting time:

| Release branch | Checks, Linux | Checks, Mac | Walks, Linux | Walks, Mac |
|------------------------------|---------------:|---------------:|--------------:|-------------:|
| 0.37 | 292 | 181 | 125 | 142 |
| 0.38 | 470 | 326 | 291 | 171 |
| 0.39, the first with Stage 1 | 461 | 287 | 112 | 157 |

- **Working:** pull requests with documents only start no tests. Jobs that passed were reused with their origin named, instead of being repeated after another job failed.
- **Not visible yet:** a lower total. 0.39 changed storage, which touches everything, so nearly everything had to run. A release that changes one screen is the fair test.
- **Largest remaining waste:** runs that stop halfway. 0.38 had six cancelled and four failed check runs, 0.39 two and three. Failing sooner on the computer saves more than any rule about machines.
- **Unreliable:** the emulator (vanishing, its launcher hanging) and Mac machines that never start.
- **Advice:** keep Stage 2 off and keep the review after five releases. Nothing here justifies an earlier one.

### Do the tests catch real faults?

Sixteen faults were put into a throwaway copy, one at a time, and the unit tests run each time ([list](data/deliberate-faults.tsv)). The copy has been removed; nothing reached a branch.

| Result | Count | Which |
|----------------------|------------:|------------------------------------------------|
| Caught | 9 | Eligible bests, pounds, poor GPS, GPS while paused, recovery days, deleted runs, open workouts (2), goals in a restore |
| Missed, but harmless | 2 | A second open workout and broken links: the database refuses both on its own |
| **Missed: a real gap** | **5** | Drop sets in the estimated maximum; odd distances as a best; effort 8 as "demanding"; the one-hour limit for irregular bedtimes; a forgotten database step |

**Finding C1-24, medium, test gap.** The five behave correctly today, but a later change could break them and every unit test would stay green. The first already has a test, with numbers that cannot fail: the drop set in it is too light to
become a best. Five small tests close it. The tests that run on an Android device were read, not run against these faults.

The eleven faults put into the release checks were all caught.

### Performance

The published app on the Android 15 emulator. **These are not phone speeds.** They show whether more data makes the app slower.

| | Empty | 26 weeks | About 5 years |
|----------------------------|------------:|------------:|---------------:|
| Database | Small | 2.7 MB | 5.0 MB |
| Cold start, middle of five | 755 ms | 827 ms | 814 ms |
| Today ready, last measured | | 860 ms | 771 ms |
| Memory | | 61 MB | 60 MB |

- **No slowdown with years of data.** The differences are ordinary variation.
- Smoothness could not be judged: an emulator without graphics hardware draws every frame late, with or without data.
- Battery was not measured. It needs a phone.

# Product, words, artwork, accessibility

Based on more than 1,200 new pictures of the published 0.39.0, reviewed one part at a time. Competitors: [COMPETITORS.md](COMPETITORS.md). Ideas for later: [OPPORTUNITIES.md](../OPPORTUNITIES.md).

**In short:** the design holds together and nothing calls for a redesign. The weak points are **finding things** and **the number of steps to log a past workout**, not appearance.

### What works well, and should be kept

- **Today answers one question first.** One large card, one main button, then the week.
- **Colours mean something.** Blue running, purple strength, pink climbing, green progress, amber settings, on every page and in both themes.
- **Questions before anything is lost** name what goes and what stays. "Delete all app data" and "Finish early" are the best examples.
- **Honest numbers.** Estimates are called estimates; "not enough data yet" appears instead of a guess.
- **Errors sit beside the field**, in plain words, and what was typed stays.
- **Largest text:** everything can still be reached. On a small screen words wrap one to a line, which is long but complete.

### What costs the athlete time

| Finding | Severity | Evidence |
|------------------------------------------------|-----------------|------------------------------------------------|
| **C1-25. Changing a programme that has started is hidden.** "My strength programme" offers only "Build my own programme". "Change future workouts" is two pages behind it | Medium | [Source](../../../sharedUi/src/commonMain/kotlin/org/racedaydreams/coach/strength/SharedAuthoredProgrammeScreens.kt); three walks looked for it on the programme page and failed |
| **C1-26. The same button twice.** "Log a past workout" opens a page whose only content is another "Log a past workout". Android only: the iPhone opens the form at once | Low | Walks `log-1`, `k-choose` |
| **C1-23. Empty charts early in the week.** Progress opens on "This week". On Monday and Tuesday that is a large blank frame and "Highest 0.0 km", above 26 weeks of data | Low | `progress-running-2`, `progress-strength-3` |
| **C1-08. Tablets.** Pages stretch across the whole width | Low | [25H](25H-TECHNICAL.md) |
| **C1-27. The workout preview is long.** About one and a half exercises fit on a screen; seven exercises need five screens | Low | `length-*` |
| **C1-28. The page for building your own programme** repeats up to nine text links for each block and workout | Low | `own-workout-1` |

### Words

| Finding | Where |
|------------------------------------------------|------------------------------------------------|
| **C1-22.** "1 exercises", "1 recorded sets", "Its 0 problems will not be saved" | Workout builder, unfinished workout, bouldering |
| **C1-29.** "No neighbouring conflict was found in the available evidence. This is not medical readiness advice." Better: "Nothing else hard is planned next to this day." | Moving a run |
| **C1-29.** "The available records do not establish a reason to reduce your programme" | Recovery |
| **C1-22.** "Skipped by choice · Skipped by choice" | Calendar, a skipped day |
| **C1-29.** "Measurement changes: review a fresh target; previous targets and loads do not transfer." Better: "Counted differently, so start with a new target." | Replacing an exercise |
| **C1-29.** "Hide workout form" leads to a question about discarding | Logging a past workout |

Elsewhere the wording is plain. These read like the older pages they come from.

### Display faults

- **C1-21, low.** On a paused run, the Route view breaks "Pace unavailable" inside the word ("unavailabl / e") at normal text size.
- **C1-13, medium.** The crooked exercise list ([25K](25K-STRENGTH-REQUIREMENTS.md)).

### Illustrations and guides

All **541** illustration files were viewed again ([list](data/illustration-review.csv)).

| Result | Count |
|------------------------------------------------|------------:|
| No fault seen | 533 |
| Minor: small, or one position of the movement is hard to see | 7 |
| **Fault** | **1** |

**C1-30, low.** *Overhead Dumbbell Lunge*: the guide says one dumbbell, the picture shows two. The pictures corrected in 0.38 are right. This is one reviewer looking at pictures, not a trainer watching people.

All 516 exercises have a guide with setup, steps, breathing and muscles, checked by the catalogue checker. The text of each guide was reviewed when it was added and has not changed; it was not read again in full.

### Accessibility

| Checked | How | Result |
|---------------------------------------|------------------------------------------------|------------------------------------|
| Largest text, normal and small screen | New walks | Complete, no page blocked |
| Dark theme | New walks | Consistent |
| Contrast and button size | 0.38 and 0.39 tests on both platforms, unchanged screens | Reused: passed |
| Labels for screen readers | Text behind every picture | Buttons, charts and tabs are named |
| **TalkBack and VoiceOver by ear** | Needs a phone | **Not verified** |
| External keyboard, switch control | Needs a phone | **Not verified** |

### Compared with others

No other app was used. From their own pages: watches, videos and a climbing plan are what others have and Race Day Dreams does not. Working without an account or internet, free, with running, strength, HYROX and climbing in one plan, is what almost nobody else offers.
The right answer is not to copy. It is to finish what is already here: planned change (C1-01), places and days ([25K](25K-STRENGTH-REQUIREMENTS.md)), then the Wiki.

# Findings

Each finding with steps, cause, advice and test: [FINDINGS.md](FINDINGS.md).

| | Finding | Kind | Severity | Where | Release |
|------------|------------------------------------|-------------------------|-----------------|---------------|-----------------|
| C1-34 | On iPhone the app can close by itself while something reads the screen for the user | Confirmed defect | High | iPhone | 0.40 |
| C1-01 | Strength plans hardly change over time | Usability weakness | Medium | Both | 0.41 |
| C1-02 | The half marathon long run stops at 16 km eleven weeks before the race | Usability weakness | Medium | Both | 0.41 |
| C1-03 | Strength first adds no strength work but keeps its cost | Usability weakness | Medium | Both | 0.41 |
| C1-04 | Running stops after the last race | Usability weakness | Medium | Both | 0.40 |
| C1-05 | A first 5K plan may never reach the time the race takes | Usability weakness | Medium | Both | 0.41 |
| C1-13 | Exercise rows are centred one by one instead of lined up | Confirmed defect | Medium | Both | 0.40 |
| C1-15 | Weighted bodyweight exercises are never planned | Confirmed defect | Medium | Both | 0.41 |
| C1-16 | Owning bands does not change a strength programme | Confirmed defect | Medium | Both | 0.41 |
| C1-24 | Five rules can break without a unit test noticing | Evidence gap | Medium | Tests | 0.40 |
| C1-25 | Changing a running programme is hidden | Usability weakness | Medium | Both | 0.40 |
| C1-31 | On Android, closing the app loses a workout you are typing in or building | Confirmed defect | Medium | Android | 0.40 |
| C1-06 | Block patterns stop near 50 minutes | Usability weakness | Low | Both | 0.40 |
| C1-07 | Coach-made conditioning repeats three sessions | Usability weakness | Low | Both | 0.41 |
| C1-08 | Pages stretch across a tablet, and some screen files are very large | Architectural debt | Low | Both | 0.42 |
| C1-09 | Known notices in build tools | Architectural debt | Low | Build only | 0.42 |
| C1-10 | Outside build steps are named by a movable label | Architectural debt | Low | Build only | CI, before 0.40 |
| C1-11 | Android does not say beside the button that a backup is readable | Usability weakness | Low | Android | 0.40 |
| C1-12 | A new boulder problem starts as Flash | Usability weakness | Low | Both | 0.40 |
| C1-14 | The search misses everyday names | Usability weakness | Low | Both | 0.40 |
| C1-17 | A pull-up bar counts as a low bar | Confirmed defect | Low | Both | 0.40 |
| C1-18 | Asking for 70 minutes gives less than 65 | Confirmed defect | Low | Both | 0.40 |
| C1-19 | No permanent test for a full phone | Evidence gap | Low | Tests | 0.40 |
| C1-20 | No backup is possible above 32 MB | Usability weakness | Low | Both | 0.42 |
| C1-21 | Pace unavailable is broken inside a word | Confirmed defect | Low | Android seen | 0.40 |
| C1-22 | Wrong plurals and a repeated sentence | Confirmed defect | Low | Both | 0.40 |
| C1-23 | Charts are empty on Monday | Usability weakness | Low | Both | 0.40 |
| C1-26 | Log a past workout has to be pressed twice | Usability weakness | Low | Android | 0.40 |
| C1-27 | The workout preview is long | Usability weakness | Low | Both | 0.41 |
| C1-28 | Building your own programme shows many text links | Usability weakness | Low | Both | 0.41 |
| C1-29 | Some sentences are not plain | Usability weakness | Low | Both | 0.40 |
| C1-30 | Overhead Dumbbell Lunge shows two dumbbells | Confirmed defect | Low | Both | 0.42 |
| C1-32 | A round that is refused does not say why where you can see it | Usability weakness | Low | Both | 0.40 |
| C1-33 | A workout made of blocks is hard to read back | Usability weakness | Low | Android seen | 0.41 |
| C1-35 | On a full phone the Android app closes instead of saying why | Usability weakness | Low | Android seen | 0.40 |
| C1-36 | Home says nothing is planned above days marked as planned | Usability weakness | Low | Both | 0.40 |
| C1-37 | The day number under Coming up is cut in half with the largest text | Confirmed defect | Low | iPhone seen | 0.40 |
| C1-38 | A treadmill form that is half filled in is lost on the way back | Usability weakness | Low | Both | 0.40 |
| C1-39 | Times are typed on the letter keyboard | Usability weakness | Low | Both | 0.40 |
| C1-40 | On iPhone a generated workout shows numbers instead of exercise pictures | Usability weakness | Low | iPhone | 0.40 |
| C1-41 | The first page does not say how to bring back a backup | Usability weakness | Low | Both | 0.40 |

# Competitors

**No other app was opened or used.** This comes from official pages, help centres, shop listings and reviews found on 29 December 2026, and from the [December 2026 comparison](../../post-0.35-comprehensive-product-audit/COMPETITORS.md)
of three days earlier. A feature on a page says nothing about how good it is. "?" means not confirmed.

|  | Race Day Dreams 0.39 | Runna | Strava | Garmin Connect | Nike Run Club | Samsung Health | Hevy |
|-----------------------------------|----------------------|--------------------|------------------------|------------------------|---------------|-------------------------------|--------------|
| Running plan that adapts | Yes | Paid | ? | Yes | Fixed plans | With a Galaxy Watch8 or later | – |
| Several races in one season | Yes | ? | ? | Yes | No | ? | – |
| Strength plan written for you | Yes | Paid, with running | ? | Yes | No | Not found | Paid |
| Supersets and circuits | Yes | ? | ? | ? | – | ? | Yes |
| Timed blocks with ladders | Yes | ? | No | ? | – | ? | Not found |
| HYROX plan | Yes | Yes | ? | Through partners | No | No | No |
| Climbing log | Yes | – | Activity only | Activity only | – | ? | – |
| Climbing training plan | **No** | – | – | – | – | – | – |
| Watch app | **No** | Yes | Yes | Yes | Yes | Yes | Yes |
| Exercise video | **No** | Yes | – | Partly | – | ? | Yes |
| Works without account or internet | **Yes** | No | No | No | No | No | No |
| Price | Free | Paid | Free, or $79.99 a year | Free, more in Connect+ | Free | Free | Free, or Pro |

|  | Strong | Fitbod | StrengthLog | Crimpd | KAYA | Vertical-Life | TrainingPeaks |
|-----------------------------------|---------------------------|------------------|----------------------|------------------|------------------------|-------------------------|-------------------------|
| Running plan that adapts | – | – | – | – | – | – | Bought plans |
| Several races in one season | – | – | – | – | – | – | Yes, by hand |
| Strength plan written for you | No | Paid | Yes, partly paid | – | – | – | Bought plans |
| Supersets and circuits | Yes, free or paid unclear | Yes | Yes | – | – | – | Yes |
| Timed blocks with ladders | Not found | Intervals | Not found | – | – | – | ? |
| HYROX plan | No | No | No | No | No | No | Bought plans |
| Climbing log | – | – | – | Training log | Yes | Yes | – |
| Climbing training plan | – | – | – | Yes | Paid | ? | Bought plans |
| Watch app | Yes | Yes | ? | ? | ? | ? | Yes |
| Exercise video | Yes | Yes | ? | Yes | – | – | Yes |
| Works without account or internet | ? | No | ? | ? | ? | ? | No |
| Price | Free, or $29.99 a year | Paid | Free, or Premium | Free, or Crimpd+ | Free, or $59.99 a year | Free, or Pro | Free, or $134.99 a year |

Prices are from listings and differ by country and date.

### What changed around us

- **Strava** is replacing its written summaries with a chat assistant, for subscribers, from January 2027 ([T3](https://www.t3.com/active/strava-athlete-intelligence-replacement-conversational-ai-1226), [the5krunner](https://the5krunner.com/2026/12/17/ask-strava-ai-chat/)).
- **Runna** added personal bests, achievements, a simpler home page and a strength specialist in November ([press release](https://www.runna.com/en-gb/press/runna-announces-five-new-product-updates-and-two-new-coaches)).
- **Samsung Health** went to 12 running levels, only with a Galaxy Watch8 or later ([Android Authority](https://androidauthority.com/samsung-health-update-sleep-running-coach-strava-3722966)).
- **Garmin** adds optional strength sessions to its adaptive plans and more to its paid tier ([the5krunner](https://the5krunner.com/2026/03/24/garmin-connect-plus-strength-apps/)).

### What it means

| | |
|-----------------|------------------------------------------------|
| **Ahead** | Running, gym, HYROX and climbing in one plan that explains itself, with no account, payment or internet |
| **Level** | Gym logging, supersets, personal bests, race plans |
| **Behind** | No watch app, no exercise video, not in an app shop, no climbing training, an iPhone file most people cannot install |
| **Unproven** | Recording and battery on real phones. The others have years of use behind them |

Two things others do that would help here **without** much more scope: show progress *inside* a plan ("week 9: this is what changes now"), and an obvious next plan when a race is over. Both answer findings C1-01 and C1-04.

A chat assistant is not recommended. It needs a server and an account, and would end the app's clearest advantage.

### Other sources

[Strava prices](https://strava.com/pricing), [Garmin Connect+](https://www8.garmin.com/manuals/webhelp/GUID-607F08F6-33FC-40BF-9727-84E54043D82D/EN-US/GUID-476303CC-9A30-4D97-B3E2-978EAE76647B.html),
[Nike plans](https://about.nike.com/en/newsroom/releases/nike-run-club-app-new-features), [Hevy supersets](https://help.hevyapp.com/hc/en-us/articles/35650286563095), [Hevy circuits](https://help.hevyapp.com/hc/en-us/articles/36954623739415),
[Strong](https://apps.apple.com/app/id464254577), [Strong and StrengthLog compared](https://www.jefit.com/blog/best-workout-apps-for-strength-training-in-2026-top-12-apps-for-muscle-growth) (written by a competitor),
[Fitbod formats](https://help.fitbod.me/hc/en-us/sections/31812780318743-Exercise-Workout-Customization), [Crimpd](https://play.google.com/store/apps/details?id=com.crimpd.ui),
[KAYA](https://apps.apple.com/us/app/kaya-the-climbers-app/id1481413749), [TrainingPeaks prices](https://trainingpeaks.com/pricing/for-athletes/). Nothing current was found about Vertical-Life itself, so its column rests on general knowledge and is weak.

# Roadmap

Accepted by the owner on 29 December 2026 as the basis for the next cycle. Findings: [FINDINGS.md](FINDINGS.md). The owner's strength requirements: [25K](25K-STRENGTH-REQUIREMENTS.md). 0.41 and later start only when
the owner says so; their final shape is presented at the end of 0.40.

### Releases

| Release | Aim | Findings | Also asked by the owner |
|------------------------------------|------------------------------------------------|------------------------------------------------|------------------------------------------------|
| **CI piece, before 0.40** | Build once, then reuse; safer release steps | C1-10 | Reuse of the iPhone test app; `main` protected by the release gate |
| **0.40 Corrections, reliability, use** | Everyday faults gone | **C1-34** and **C1-31** first, then C1-04, 06, 11 to 14, 17 to 19, 21 to 26, 29, 32, 35 to 41 | Exercise library in Settings; Activity Analysis for runs, with a virtual Dream Route; a hard limit on workout length |
| **0.41 Advanced coaching** | Plans that develop, for the athlete's own week | C1-01, 02, 03, 05, 07, 15, 16; with them C1-27, 28, 33, because the same pages change | One coordinated update: phases, measurements, places and equipment, a time for each day, muscles, assisted and weighted bodyweight, ladders and choices, imported gym workouts |
| **0.42 Upkeep** | Things that depend on nobody's plan | C1-08, 09, 20, 30 | |
| **Later: Exercise Wiki** | Why an exercise helps | | One catalogue, more facts about each exercise |

**0.41 in one release or more?** The owner prefers one, with inner checkpoints. The earlier advice here was three releases, so that a change of decisions and a change of stored data never arrive together. That risk is real but can also be met by
checkpoints with their own update tests. The recommendation follows at the end of 0.40.

### The same work by kind

| Kind | Items |
|-----------------------------|------------------------------------------------|
| **Critical** | None found |
| **High** | C1-34 (iPhone closes while something reads the screen) |
| **Data and reliability** | C1-31 (lost drafts), C1-35 (full phone), C1-19 and C1-24 (tests), C1-10 (release step), C1-20 (large backups); REL-03 (keep watching) |
| **Coaching** | C1-01 to C1-07, C1-15 to C1-18 |
| **Usability and accessibility** | C1-11 to C1-14, C1-21 to C1-23, C1-25 to C1-29, C1-32, C1-33, C1-36 to C1-41 |
| **Technical debt and artwork** | C1-08, C1-09, C1-30 |
| **Needs a phone** | REL-01, REL-02, and the restore of a full history on iPhone: [checklist](DEVICE_CHECKLIST.md). They do not wait for a release and are the largest gap in what is known |
| **Future functions** | 25K, [OPPORTUNITIES.md](../OPPORTUNITIES.md), INT-01 |

### Decisions of the owner, 29 December 2026

1. 0.40 is a release of corrections, reliability and use, with the additions in the table.
2. Outside build steps are pinned to exact versions, before 0.40.
3. `main` is protected by the release gate, without a second reviewer.
4. The changes to the walk workflow stay.
5. A programme in two places keeps its aim; the main lifts may differ.

# Checks on a phone

For 0.39.0-test1 / 57. **Before you start:** make a complete backup (Settings, Data and storage) and keep it outside the app. If something goes wrong, export diagnostics straight away and note the time.
**Checks marked ⚠ delete or replace data.** Do them with throwaway data where you can: a second phone, or a phone where the app holds nothing you want to keep. If you must use your own, first make the complete backup, copy it off the phone, and look at the number of workouts and runs in it.
Do not post pictures or diagnostics with your own health data in this public repository.

**Tell me for each line:** worked, did not work, or not tried; phone and system version; and what the last column asks for. Order: most valuable first.

### The owner's Android phone and watch

#### A. At home, about half an hour

| # | Do | Expect | Keep |
|--------:|------------------------------------------------|------------------------------------------------|------------------------------------------------|
| A1 | Install 0.39.0-test1 over the version you have | Same workouts, runs, plan and settings | Version before and after, the number of workouts before and after |
| A2 | Settings, Health: allow runs only, then import | Recent runs once each | A picture of the result; diagnostics if none appear |
| A3 | Import again | No doubles | The two numbers |
| A4 ⚠ | Delete one imported run, then import again | It stays away | |
| A5 | Take the permission away in Health Connect, open the app, allow it again | A clear message; old data still there | Picture of the message |
| A6 | Progress, Health. **Then press Sleep and Resting heart rate**: no test could open these pages on Android | Sleep, heart rate and weight match Samsung Health; each page shows its own chart and list | One day from both apps |
| A7 | Finish a short gym workout, look in Health Connect | One workout. Correcting or deleting it follows | |
| A8 | Start a rest timer, lock the phone | Sound and vibration on time, once | Late by how many seconds |
| A9 | Add each kind of widget, change its style, finish a workout | It follows within a few minutes | Picture of the Home Screen |
| A10 | Largest text in the phone's settings; the five tabs and a workout | Everything can be read and reached | Picture of anything cut off |
| A11 | TalkBack: start a workout, log a set, finish, read a chart | Sensible order, every button has a name, the end of a timer is spoken | The page and button that fail |
| A12 | A Bluetooth keyboard: fill in a set, move with Tab, press Enter | The next box each time; nothing hidden behind the keyboard | |
| A13 | Open the app after a day without it; scroll History and the calendar | Opens in about two seconds, scrolls without stops | A short screen video if not |

#### B. In the gym

| # | Do | Expect | Keep |
|--------:|------------------------------------------------|------------------------------------------------|------------------------------------------------|
| B1 | A whole workout from Gym Now; lock the phone between sets | Nothing lost, timers on time | |
| B2 | Close the app halfway, open it again | It offers the workout with your sets | |
| B3 | A timed block; let the time run out | It asks what you did and adds nothing itself | |
| B4 | HYROX, Practice, Review this workout | The first press works (repaired since 0.35) | |
| B5 | Log one old workout from a photograph | Every line fits. **Compare the crooked list with your picture (C1-13)** | What you could not write down, and the minutes it took |

#### C. Outdoors

| # | Do | Expect | Keep |
|--------:|------------------------------------------------|------------------------------------------------|------------------------------------------------|
| C1 | An easy run of 20 to 30 minutes, the watch recording too | Distance within 2 to 3 % | Both distances |
| C2 | More than 90 minutes with the screen locked | No gaps in the route | Battery at start and end; picture of the route |
| C3 | Music, a call and another app during a run | Recording carries on | |
| C4 | Pause for five minutes, then go on | The pause adds no distance | |
| C5 | A mixed run and station workout | One part at a time; times right after unlocking | |

#### D. Over weeks

| # | Watch | Expect |
|--------:|------------------------------------------------|---------------------------------------------|
| D1 | Battery on training days; evening reminders | Little extra use; one reminder each evening |
| D2 | Imports after a restart and after a Health Connect update | Correct, no doubles |
| D3 | A strength goal for three or four weeks | Steps up only after complete sets |
| D4 | The plan after a missed week | An easier return, offered and not forced |

### Friends with an iPhone

The published iPhone files are **unsigned**. An iPhone opens them only after someone signs them. A free Apple Account can sign for seven days; Apple Health and widgets that read the app's data may not work that way. A
paid developer membership is not assumed. If signing does not work, note where it stopped: that is useful too.

| # | Do | Expect | Keep |
|--------:|------------------------------------------------|------------------------------------------------|------------------------------------------------|
| I1 | Install and open | First page, no crash | iPhone model, iOS version |
| I2 | First set-up with a race | A plan | The word or page that was unclear |
| I3 | One gym workout with the phone locked between sets | Nothing lost; timers sound on time | Late by how many seconds |
| I4 | A 30-minute run, screen locked, with music | No gaps | Distance against a watch or a known route; battery at start and end |
| I5 | During a run, go to another app and back, ten times | The page stays alive (REL-03) | Which time it stopped, if it did |
| I6 ⚠ | With invented data: make a backup, delete the app, install, restore the **whole history** through the Files window | Everything returns. **This closes the one journey the campaign could not finish on iPhone** | Runs, workouts and climbs before and after |
| I7 | Largest text; then VoiceOver through one workout | Readable; every button has a name. **Then let VoiceOver read a whole generated running plan while scrolling, ten times: the app must stay open (C1-34)** | Page and button that fail; how many of the ten times it closed |
| I8 | With a paid membership only: Apple Health, Home and Lock Screen widgets, an update over an older signed copy | Import once, no doubles; widget follows; data kept | |

### What does not need a phone

These were done in emulators and simulators and need not be repeated by hand: every page in light, dark, large text and on a small screen; wrong input; backup and restore (on iPhone only a small file was restored on screen); signed updates on Android; time zones; interrupted
saving; low storage. Their results are in [25B](25B-ANDROID.md), [25C](25C-IPHONE.md) and [25G](25G-DATA.md).

# Machines and reused evidence

### Used

| | Linux | Mac |
|---------------------------------|------------:|--------:|
| Jobs that ran | 72 | 20 |
| Minutes | 1,204 | 571 |
| of these, in jobs that finished | 948 | 510 |

27 further requests **never got a machine** (GitHub had no Mac free). They cost no minutes, count as no evidence, and were asked for again. Every job, once: [runs.csv](data/runs.csv). Pushes used `[skip ci]`; no release check ran for this campaign.

For comparison, the checks of the last three releases: 0.37 292 Linux and 181 Mac minutes, 0.38 470 and 326, 0.39 461 and 287.

**Waste.** One long iPhone job was lost after 49 minutes when GitHub lost its machine. Several walks were repeated because the script, not the app, was wrong: an older button name, or a keyboard over a button. Shorter jobs, used at the end, limit both.

### Used again instead of run again

| Evidence | From | Why it still counts |
|------------------------------------------------|-----------------------|------------------------------------------------|
| All automated suites, Android 9, 15 and 16, both iPhone jobs | Run 52511149099 | Same commit as the published version |
| The published Android file | Release 0.39.0-test1 | The very file; checksum compared before each walk |
| The iPhone simulator app | Run 52511149099 | Built from the same commit. No walk built the app again |
| Signed update 56 to 57 | Run 52527016406 | Same files |
| Android walk `r39` | Run 52524451265 | Same file |

An iPhone walk of an earlier commit (52491834087) was **not** counted.

### Kept, and not kept

The report, the lists and a small choice of pictures are in the repository. All 3,676 pictures are listed in [pictures.csv](data/pictures.csv) with their run; GitHub keeps the files for 90 days. The chosen ones: [screenshots.csv](data/screenshots.csv).
