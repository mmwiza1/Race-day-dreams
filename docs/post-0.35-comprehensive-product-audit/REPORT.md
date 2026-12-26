---
title: "Race Day Dreams: product audit after 0.35"
subtitle: "0.35.0-test1, version code 52. December 2026"
---

# Executive summary

Race Day Dreams 0.35 is a good product with an unusually wide reach. After using both apps it scores **about 76 of 100**; the first part of this audit, mostly on Android, gave 78. The app did not
change: the difference is what the iPhone version showed when it was used for the first time. The strongest parts are keeping data safe, privacy, analytics and explaining its advice.

**No critical problem was found.** No data loss, no security hole and nothing unsafe that needs action today.

### What matters most

1. **Three parts of the iPhone app do not work.** A HYROX practice workout can never be started (FUNC-04). The two widget settings pages draw every line on top of the others (FUNC-05). Choosing a race
   first leads to an empty page and a form set to General Fitness (UX-08).
2. **Gym days open the wrong page.** On Android, Calendar and Plan open an empty form (NAV-01, NAV-05). On iPhone, a finished workout opened from Plan is a blank page.
3. **There are two programme builders, and Android offers the old one first** (FUNC-02, ARCH-02). For the same person they write very different workouts.
4. **Workouts ignore longer times.** A beginner who asks a programme for 45 or 90 minutes gets about 21 either way (COACH-05).
5. **Daily actions are missing on iPhone.** A planned run cannot be moved or skipped (FUNC-07), and the app cannot erase its data (PRIV-01).
6. **It is still unproven on a phone.** Health data, long recordings with a locked screen, battery and screen readers need your hands (REL-01, REL-02).

Long, busy seasons also need better advice: the simulated season had 127 days without a rest day and no word about it (COACH-01).

### What to keep

One coaching engine for both phones; the shared pages behaved the same on both. Plans change only when the athlete accepts. Live workouts, runs and climbs survived the app being closed. Reasons in plain
words. No account, no ads, everything on the device. A five-year history came back whole from a backup.

### What to do next

The owner approved this order. **0.35.1** makes what exists work on both phones: right pages, no unusable parts, the daily actions iPhone lacks. **0.36** leaves one programme builder that keeps to the time
asked for. **0.37** improves long seasons, **0.38** forms and accessibility, **0.39** the code beneath, and **0.40** checks the whole. **No new sport or big feature is recommended before 0.36 is done.**

Meanwhile, the short phone checks in [DEVICE_CHECKLIST.md](DEVICE_CHECKLIST.md) would answer the biggest open questions.

![Scores by area. One reviewer's judgement, to about five points either way.](report-assets/scores.png)

# Scope, method and baseline

The audit covers the published 0.35.0-test1 and the source it was built from: features, journeys, screens, coaching, data, architecture, performance, security,
accessibility and competitors. No app code was changed and nothing was fixed. All data was invented.

20A to 20H used the published Android app by hand on an Android 9 emulator with 26 weeks of synthetic training. Checkpoint 20I then sent an automatic walker through the published Android app
(Android 15 emulator) and, for the first time, the published iPhone app (iPhone 17 and iPhone SE simulators, iOS 26.5). It pressed, typed, saved and restarted; every picture was looked at. Tests used the
app's own database code. Coaching was simulated over whole seasons. **No phone, watch or screen reader was used.**

Built and tested commit `a080a7e6a`, release commit `b52f5b550`. Details: [BASELINE_AND_HISTORY.md](BASELINE_AND_HISTORY.md).

# How much was checked

| What | Count | Android | iPhone |
|----------------------|--------|------------------------------------------------------------|-----------------------------------------|
| Features | 51 | 6 by hand, 16 partly, 14 by earlier evidence, 15 source only | 22 by earlier evidence, 29 source only |
| Screens and surfaces | 145 | 39 by hand, 31 by earlier evidence, 74 source only | 26 by earlier evidence, 115 source only |
| Journeys | 28 | 6 by hand, 6 by tests on real storage, 5 partly, 10 by earlier evidence, 1 blocked | 6 by earlier evidence, 22 source only |

The table is the result of 20A to 20H, kept as it was. Surfaces include dialogs, widgets and system pages.

**After checkpoint 20I:**

| | Android screens | iPhone screens | Android journeys | iPhone journeys |
|-------------------------------------|-----------------|----------------|------------------|-----------------|
| Used in the real app, with pictures | 131 | 104 | 21 | 17 |
| Partly | 0 | 1 | 4 | 7 |
| Earlier tests only | 4 | 2 | 3 | 3 |
| Source only | 9 | 34 | 0 | 0 |
| Not possible here | 0 | 0 | 0 | 1 |
| **In scope** | **144** | **141** | **28** | **28** |

Used is not the same as finished: 21 journeys were finished on Android and 14 on iPhone. Three more were tried on iPhone and could not be finished because of the app: HYROX practice, moving a run and
widget settings. Automatic use with pictures is not the same as a person using a phone. Every screen that was not opened is listed with its reason in [COMPLETION_20I.md](COMPLETION_20I.md).

# Key findings

65 findings: 0 critical, 9 high, 27 medium, 28 low, 1 for information. Of these, 13 are confirmed defects.
The rest are coaching, usability, accessibility and structural issues, missing features and phone checks. No closed finding was confirmed as broken again.
24 are new in 20I; every changed severity or text is in `data/findings-changes-20i.csv`.

| Finding | What happens | What to do |
|------------------------------------------------------------|------------------------------------------------------------|------------------------------------------------------------|
| **ARCH-02** Two programme generators and two programme types are both live | Defects return in one path after being fixed in the other; every new feature costs twice or misses one path | Convert old programmes into the current type once, keep the originals for history, and delete the old generator and its screens. |
| **COACH-05** Programmes largely ignore longer session lengths | The first programme looks broken to a beginner who asked for 45 minutes, and an experienced athlete is under-served | Fill towards the asked time within safe weekly sets for the level (more exercises, warm-up, longer rest, optional conditioning), and say plainly when the app chooses to stay shorter. |
| **FUNC-02** On Android, "Create programme" on the Strength tab opens the old six-week generator | An athlete with a HYROX or several races can end up with a programme that ignores them, depending on which button they pressed | Send every "create" button to the current generator. Keep old programmes readable, then retire the old generator. |
| **FUNC-04** On iPhone, a HYROX practice workout can never be started from Practice | The main training feature of 0.35 ends in a dead page on iPhone. | Refresh when the builder opens on both platforms; add a test that starts from Practice with a new coordinator. |
| **FUNC-05** On iPhone, the widget settings are drawn on top of each other and cannot be used | Widget choice, a feature of 0.31, does not work on iPhone. | Wrap both pages in the shared scrolling page; add a layout test that presses each row. |
| **NAV-01** Opening a planned gym workout from Calendar gives an empty past-workout form | An athlete cannot start their plan from the calendar, and may log the wrong workout on the wrong day | Use one shared route for planned strength on both platforms, look in both programmes, and add a test for each. Fall back to the form only for a past day with no plan. |
| **REL-01** Health connections have not been proven on phones | The most personal data path is unproven | Do checks 2 to 6 of the device checklist and keep a diagnostics file. |
| **REL-02** Recording, timers, notifications, widgets and battery have not been proven on phones | A lost long run is the worst failure this app could have | Do checks 7, 8 and 12 to 16 of the device checklist. |
| **UX-08** On iPhone, choosing "Train for a race" leads to an empty Plan page and a form set to general fitness | A new runner's first minute on iPhone does not match their answer. | Use the shared goal steps on iPhone and carry the first choice into them. |

![Left: Monday's planned gym day in Calendar. Middle: what opens on Android. Right: the session list that should have been used.](report-assets/fig-calendar.jpg)

All findings with steps, evidence and source lines: [FINDINGS.md](FINDINGS.md).

# Product maturity

Weighted total **76 of 100**. Weights were fixed before scoring.

| Area | Score | 0.26 | Confidence | Held back by |
|---------------------|--------|-------|-------------|------------------------------------------------------------|
| Running | 76 | 70 | High | iPhone cannot move or skip a planned run (FUNC-07); long plans plateau (COACH-02, COACH-03) |
| Strength | 72 | 69 | High | Two builders; workouts far shorter than asked (FUNC-02, COACH-05); forms ignore history (UX-11) |
| Conditioning | 78 | – | High | Two places to log during a circuit |
| Bouldering | 76 | 70 | High | Tracks well, coaches little |
| HYROX | 70 | – | High | Practice workout never starts on iPhone, and is refused once on Android (FUNC-04); not a first goal (FUNC-01) |
| Health intelligence | 68 | – | Low | Never proven on a phone (REL-01) |
| Hybrid coaching | 74 | 62 | High | No word about rest days (COACH-01) |
| Analytics | 82 | 84 | High | Effort shown as missing when it was recorded (DATA-02) |
| User experience | 73 | 70 | High | iPhone race start (UX-08); Programme pages (UX-03); hard words (UX-10) |
| Navigation | 61 | – | High | Wrong or blank pages from Calendar and Plan (NAV-01, NAV-05); Plan ignores gym programmes (NAV-06) |
| Accessibility | 68 | 66 | Medium | Boxes and rows without names (ACC-05, ACC-06); form errors (ACC-02); no screen reader used |
| Visual consistency | 75 | 78 | High | iPhone widget pages unreadable (FUNC-05); older goal set-up (ARCH-01) |
| Data integrity | 90 | 84 | High | Nothing serious found |
| Architecture | 73 | 70 | High | Duplicate builders and storage rules (ARCH-02, ARCH-03); iPhone has its own copies of pages |
| Performance | 82 | 80 | Low | No phone timings |
| Security | 86 | 80 | Medium | One low-rated library notice (SEC-01) |
| Privacy | 85 | 80 | High | iPhone cannot erase its data from inside the app (PRIV-01) |
| Android maturity | 76 | 78 | High | Links to wrong pages; phone checks open |
| iOS maturity | 55 | 64 | High | Three serious faults (FUNC-04, FUNC-05, UX-08) and missing pages; unsigned; never on a phone |
| Release engineering | 85 | 78 | High | Three unstable tests (REL-03); one test hides FUNC-04 |

Notes on comparing with 0.26 are in [SCORECARD.md](SCORECARD.md).

# Features and function

| Join | Verdict |
|-------------------------------------------|------------------------------------------------------------|
| Running and strength | Works in the current generator: hard run days, races and recovery are respected. The older generator, which the Strength tab opens on Android, knows only running days (FUNC-02). |
| Running and HYROX; several races | Works. Three half marathons and a HYROX stay in one plan. Rest days, long preparations and the last weeks need work (COACH-01 to 03). |
| Strength goals with HYROX or conditioning | Works. At least one strength day stays, and goal lifts are kept. |
| Strength goals and equipment | Works, but a goal lift the equipment rules out is mentioned only in a closed section (UX-05). |
| Climbing and grip work | Works in checks. Climbing load counts towards the forearms. |
| Programme and Calendar or Plan | **Fails on Android** for programmes from the current generator (NAV-01, NAV-05). |
| Check-in and later plan changes | Accepted changes survive a new programme (0.30 evidence). |
| Editing and bests, analytics | Works on real storage. |
| Editing and health export | Tested with stand-in providers only (REL-01). |
| Restore and left-out imports | The exclusion list is part of the backup and returned intact. |
| Templates and old workouts | Changing a template does not change past workouts. |

Bests, corrections, deletions and timed work behaved correctly in 145 tests and ten real-storage journeys. The catalogue has 516 exercises, 511 of them selectable, and every
production picture was viewed. More in [FUNCTIONAL.md](FUNCTIONAL.md).

# Navigation and journeys

![The app's main map](report-assets/map-overall.png)

28 journeys were mapped. The ways to start training are not too many: each suits where the athlete already is, and they lead to one recorder, one live workout and one climbing
session. The trouble is naming, and links that open something else.

**Today and proposed: making a programme.** The lower part of each diagram is a proposal, not the app.

![Making a programme, now and proposed](report-assets/journey-programme.png)

**Today and proposed: opening a gym day.**

![Opening a gym day, now and proposed](report-assets/journey-session.png)

More: [JOURNEYS.md](JOURNEYS.md), [NAVIGATION.md](NAVIGATION.md), [ENTRY_POINTS.md](ENTRY_POINTS.md).

# Android and iPhone compared

48 capabilities were compared; 18 gave the same result. Faults and gaps:

| What | Android | iPhone | Finding |
|----------------------------------------------------------|----------------------------------|---------------------------------------|-----------------|
| Planned run: move, skip, log by hand, choose a recording | All present | Start only | FUNC-07 |
| Finished gym workout opened from Plan | Empty log form | Blank page | NAV-05 |
| Practice workout | Refused once, then starts | Never starts | FUNC-04 |
| Planned gym day | Opens a log form | Opens the session | NAV-01 |
| Combined workout and run history | One list with filters | Calendar list only | – |
| Earlier best saved with an empty box | Programming message | "Choose an exercise." | UI-06 |
| Widgets pages | Clear, with preview | Everything drawn on top of everything | FUNC-05 |
| Reminders | Runs only | None | – |
| Safety advice | Shown | Title only | DOC-01 |
| Erase all data | Works; message leaves things out | "Unavailable" | PRIV-01 PRIV-02 |

![HYROX practice: Android ready to start, iPhone waiting for ever](report-assets/parity-practice.jpg)

![Widget settings on Android and iPhone](report-assets/parity-widgets.jpg)

All rows: [PARITY.md](PARITY.md).

# Screens

Scored by platform in 20I: 131 Android pages with a mean of 81, and 104 iPhone pages with a mean of 79. The iPhone widget pages are the lowest, at 20.

The highest and lowest pages of the first review, on Android:

| Highest | Score | Lowest | Score |
|---------------------------|--------|----------------------------------|--------|
| Races (season) | 86 | Calendar: day details | 66 |
| Activate programme | 86 | Programme wizard | 67 |
| Exercise: Overview | 86 | Strength programme | 71 |
| Exercise: How to | 86 | Programme preview | 72 |
| Starting choice | 85 | Calendar: list | 73 |
| How am I doing (check-in) | 85 | Weekly coaching review | 73 |
| Calendar: week | 85 | Baseline: running you already do | 75 |

![Pages worth keeping as they are: Today, Races, month calendar](report-assets/fig-good.jpg)

![The older programme form, the current one, and its preview with a 14-minute workout for a 45-minute request](report-assets/fig-builders.jpg)

All scores: [SCREENS.md](SCREENS.md) and, by platform, [SCREEN_SCORES_20I.md](SCREEN_SCORES_20I.md). Dashboards, design and forms: [DESIGN.md](DESIGN.md).

# Coaching

## A season with three half marathons and a HYROX

Synthetic assumptions: halves on 9 May (B), 16 May (A) and 30 May (B), HYROX on 26 June (B), plan from 4 January 2027.

**Handled well.** All three halves stay in the plan. Conflicts between close races are explained in plain words with choices. No gym work falls on race days. Gym sets fall from
36 to 18 around races. Hard running stays at one or two sessions a week. The gym plan eases for recovery after the HYROX.

**Needs work.** No day without training for 127 days, without a warning. The highest running week comes less than two weeks before the HYROX. Runs inside workouts stop at 1.2 km.

**Squat 87 to 100 kg for 10.** With steady training the invented athlete gets there on day 175. With three half marathons it is not reached within 26 weeks, because the app holds
16 of the load steps around races. That protection is reasonable. The athlete should see the likely effect on the goal date when the races are added.

## Workout length

No, for 45 minutes and more (COACH-05). Mean planned minutes over a 12-week programme, three days a week ([all values](data/programme-duration.tsv)):

| Equipment, level | Asked 20 | Asked 45 | Asked 60 | Asked 90 |
|------------------------|----------|----------|----------|----------|
| Bodyweight, beginner | 20 | 22 | 22 | 22 |
| Full gym, beginner | 19 | 21 | 21 | 21 |
| Full gym, intermediate | 27 | 49 | 49 | 49 |
| Full gym, experienced | 27 | 52 | 55 | 55 |

A short beginner workout can be right. Asking for a time and then not using it, without a word, is not. It is the other side of an earlier finding (PA26-002), when workouts ran over.

The same made-up beginner, body weight, 45 minutes, three days, in the published Android app:

| | Older builder | Current builder |
|------------------------------------------------------------|---------------|----------------------------|
| Exercises in a workout | 6 to 7 | 4 |
| Sets of each | 2 to 3 | 1 in the first weeks |
| Time shown | None | About 14 minutes, later 25 |
| Reads the running plan, strength goals, favourites, exclusions | Yes | Yes |
| Reads the HYROX race | No | Yes |
| Offered on iPhone | No | Yes |

One is too full to know its length and the other too short for what was asked. Joining them (ARCH-02) and fixing the length (COACH-05) belong in the same release. Neither fills in the form from recorded training (UX-11).

## Maturity by discipline

Anchors: 90 excellent and proven in use; 80 very good; 70 good with clear gaps; 60 adequate; 40 weak. Nothing scores 90 or more, because no real athlete has completed a full cycle.
Scores are judgements to the nearest five.

| | Running | Strength | Conditioning | Bouldering | HYROX | Hybrid | Health |
|-------------------------------|----------|-----------|---------------|-------------|--------|---------|---------|
| Research foundation | 80 | 85 | 75 | 60 | 75 | 70 | 80 |
| Personal fit | 80 | 70 | 75 | 45 | 75 | 75 | 75 |
| Programme structure | 75 | 70 | 75 | 30 | 75 | 70 | – |
| Progression | 65 | 75 | 70 | 35 | 65 | 65 | – |
| Adaptation | 75 | 75 | 65 | 45 | 70 | 70 | 70 |
| Recovery | 75 | 80 | 70 | 60 | 75 | 60 | 75 |
| Explained in plain words | 85 | 85 | 75 | 70 | 80 | 80 | 85 |
| Equipment choices | – | 80 | 80 | – | 75 | – | – |
| Works over months (simulated) | 65 | 75 | 70 | 35 | 65 | 60 | – |
| **Mean, to the nearest five** | **75** | **75** | **75** | **50** | **75** | **70** | **75** |

Simulated athletes show how the rules behave, not that people would improve. Research and sources: [COACHING.md](COACHING.md).

# Architecture

![Parts of the app](report-assets/map-architecture.png)

## Two programme builders

| | Older generator | Current generator |
|-------------------------------------|-------------------------------------|-------------------------------------------------|
| File | `GymProgrammeGenerator.kt`, 965 lines | `StrengthProgrammeGenerator.kt`, 763 lines |
| Length | Six weeks | Chosen by the athlete |
| Strength goals | Yes | Yes |
| Other races and recovery after them | No | Yes |
| HYROX stations and running | No | Yes, applied to the preview |
| Weekly conditioning | No | Yes, applied to the preview |
| Reached on Android | Strength tab, Create programme | Home, Calendar, or "Build or review programmes" |
| Reached on iPhone | Not reached for new programmes | Always |

Recommendation: one generator, one programme type and one editor. Order: (1) send all buttons to the current one, (2) convert an active old programme on
request, with a preview, (3) keep old versions readable in history, (4) delete the old generator. Steps 1 and 2 bring most of the benefit.
A blueprint workout builder and a programme builder are different tasks; both should stay.

# Data, performance, security and privacy

## Data integrity

- New check: a complete backup of the synthetic athlete was restored into another database for 4 weeks, 1, 3 and 5 years. Every athlete row returned.
  Differences were expected: best efforts move to a "preserved" table, and four settings tables gain their default row
  ([`data/backup-round-trip.tsv`](data/backup-round-trip.tsv)). Correcting or deleting a run also removes its preserved bests (source).
- The synthetic athlete fills 15 tables in this check. The signed update test fills 74 of 79; the five others are listed with reasons in
  `scripts/upgrade-fixture.json`. The reasons hold: two are no longer written, one lives for minutes, one needs an old backup, one is covered by a second seed.
- Ten end-to-end journeys against the real schema were run again for this audit: 10 of 10 passed.

## Performance

Database reads on the audit computer, not a phone. Medians in milliseconds ([all values with 90th percentiles](data/storage-times.tsv)).

| History | Run summaries | Runs for coaching | All gym history | Complete backup | Restore | Backup size |
|----------|---------------|-------------------|-----------------|-----------------|----------|-------------|
| 4 weeks | 11 | 5 | 1 | 101 | 89 | 0.2 MB |
| 1 year | 34 | 40 | 3 | 703 | 211 | 2.0 MB |
| 3 years | 31 | 29 | 10 | 848 | 397 | 2.8 MB |
| 5 years | 34 | 34 | 16 | 1,264 | 525 | 3.7 MB |

Reads stay almost flat from one to five years. A phone will be several times slower, but nothing here grows alarmingly. The seed stores detailed samples for part of the runs only, so
an athlete with a second-by-second trace for every run will have a much larger file. Frame rate, start time and battery need a real phone.

## Security and privacy

- 124 libraries in the Android release were checked against the OSV database on 26 December 2026: no known vulnerability
  ([list](data/dependency-vulnerabilities.csv)). The serialization advisory recorded for 0.31 is not in that result; its mitigation should stay until the library is raised.
- The app talks to GitHub for updates only. Cleartext traffic and Android's cloud backup are off. No analytics, advertising or account code.
- Exported components: the launcher page, the widget set-up page and the health permission explanation, which Android requires. Widget links are checked before use.
- Backups are readable files, by design, so they can be moved. The athlete should be told that they contain health data.
- `ui/MainActivity` is still declared, though not exported and never opened.

# Accessibility

**No screen reader was used.** These are measurements and inspections.

| Check | Result |
|---------------------------------------------------|------------------------------------------------------------|
| Contrast of 42 theme colour pairs, light and dark | All meet the needed ratio (text 4.5, outlines 3). Lowest text pair 5.02. `data/contrast.tsv` |
| Touch size of 938 controls on 100 captured pages | All meet 48 dp except goal set-up rows at 46 dp (ACC-01) and rows cut by the page edge |
| Names | Buttons and tabs have names; calendar days read as full sentences |
| Colour alone | Not relied on: letters, ticks, words and shapes accompany colour |
| Form errors | One of 40 fields marks its error (ACC-02) |
| Progress and results | 48 announced areas in shared code; restore has none (ACC-03) |
| Large text | Home, Plan, Calendar, Progress, Strength and Gym now at 200% in the dark theme: everything reflows and stays usable; two labels are cut (ACC-04). HYROX, conditioning, goals and health pages: earlier pictures, same result |
| Sideways, small screens, keyboard, reduced motion | Not tested here |

A person using TalkBack and VoiceOver on a phone is still needed: reading order, the live workout, timers and charts first.

Android 15 emulator, iPhone 17 and iPhone SE simulators, published app. **Still no screen reader:** neither TalkBack nor VoiceOver was run.

| Check | Android | iPhone |
|--------------------------------------------|------------------------------------------------------------|------------------------------------------------------------|
| Names for controls | Boxes for weight and repetitions have none while empty (ACC-05) | Apple's own audit reports an element without a description on 104 of 569 audited pictures; many list rows are plain text beside a nameless button (ACC-06). Some of these are pictures and headings that need no name |
| Touch size | As above in 20D | Apple's audit marks 94 of 569 pictures. Many are rows cut by the page edge, so this is a list to look through, not 94 faults |
| Contrast | As above in 20D | No clear failure; 9 close calls on 6 pictures |
| Largest text | Five main tabs and Settings: nothing lost. Bouldering, the last Progress tab, slides off the edge without a hint | The same |
| Dark theme | Main pages readable | The same |
| Small screen | Not tried | iPhone SE: first-start, gym and climbing pages fit. One heading breaks inside a word; the fixed links in Gym now take about 200 points (UI-07, UI-08) |
| Sideways, outside keyboard, reduced motion | Not tested | Not tested |

**Consistency.** The shared pages look the same on both. What stands out: programme pages with a different button colour (UI-05), choices that touch each other when they wrap (UI-08), three or more
date styles on iPhone (UI-10), and hard words such as "prescription", "evidence" and "retained" on pages meant for everyone (UX-10).

![Largest text with the dark theme](report-assets/fig-large.jpg)

# Competitors

- **Distinctive.** One free, account-free, on-device app that plans running, gym and HYROX together and logs climbing, with reasons shown.
  Several paid hybrid apps combine running and strength, so the combination alone is not unique. No app reviewed was confirmed to offer all of this offline and without an account; that is not proof that none exists.
- **Matches expectations.** Gym logging, rest timer, supersets, plate calculator, personal bests, race plans, exercise guides.
- **Below expectations.** No watch app, no exercise video, not in an app store, and an unsigned iPhone build that most people cannot install.
- **Hard to find.** Bouldering, HYROX before a race exists, the programme builder, timed blocks.
- **Unproven.** Recording, timers and battery on real phones. Competitors have years of field use; this app has very little.
- **Could improve without more scope.** One set of words for starting and logging, a visible next step for new athletes, fewer long pages.

Free, open and ad-free matters most to athletes who would otherwise pay for two or three apps. It does not make up for a lost recording, so
reliability on real devices is worth more than any missing feature in this table.

No competitor was used by hand. Table, prices and sources: [COMPETITORS.md](COMPETITORS.md).

# Recommendations and releases

The owner approved this order on 26 December 2026. Each release waits for its own start. Sizes: S small, M medium, L large.

| Release | Aim | Findings | Size | Risk |
|------------------------------------------------------------|------------------------------------------------------------|------------------------------------------------------------|-------|------------------------------------------------------------|
| **0.35.1** Functional reliability and platform parity | Every link opens what it names, nothing the app offers is unusable, and iPhone has the daily actions Android has. | FUNC-04, FUNC-05, UX-08, NAV-01, NAV-05, NAV-04, NAV-06, FUNC-02, FUNC-01, DOC-01, ACC-05, DATA-02, UI-06, UX-01, UX-06, UX-07, FUNC-07, FUNC-06, PRIV-01, PRIV-02, NAV-07, NAV-08, ACC-06, UI-07, UI-09, UI-10 | L | Medium: routes and page frames; erasing data must be complete and must ask first |
| **0.36** Unified programme intelligence | One way to make a programme, with workouts of the length asked for. | ARCH-02, COACH-05, UX-05, UX-03, UX-04, UI-05, COACH-06, UX-11 | L | High: existing older programmes must keep working |
| **0.37** Hybrid coaching and recovery | Better long seasons. | COACH-01, COACH-02, COACH-03, COACH-04, DATA-01, UX-02, NAV-03 | M | Medium: changes training advice |
| **0.38** Application-wide usability and accessibility | Same fields everywhere, with errors a screen reader can find. | ACC-02, ARCH-01, ACC-01, ACC-04, UI-04, NAV-02, ACC-03, UI-01, UI-02, UI-03, UI-08, UX-09, UX-10, UX-12, DATA-03 | M | Medium: onboarding changes |
| **0.39** Technical consolidation | Less duplicated code. | ARCH-03, ARCH-04, ARCH-05, SEC-01, REL-03 | L | Medium: storage code |
| **0.40** Consolidated product acceptance and regression review | Show that the remediation holds together. | – | M | Low: review, not features |
| **Later** Owner decisions | Choose what is worth adding. | INT-01, FUNC-03 | L | Not assessed |

Checks and finish lines for each: [ROADMAP.md](ROADMAP.md). Every finding in order: [BACKLOG.md](BACKLOG.md).

# Limits of this audit

- No phone, watch or real health data. Speed, battery, GPS and screen readers are unknown.
- An emulator and simulators only. The iPhone file is unsigned, so Apple Health and widgets on a Home Screen could not be tried.
- 13 Android and 37 iPhone surfaces were not opened or not finished; each has a written reason.
- Scores are one reviewer's judgement.
- One linked paper of 28 could not be read again.
- Competitor facts come from their pages, stores and reviews.

# Conclusion

The base is sound: data is safe, the coaching is explained and honest, and one engine serves both phones. What stands between this app and a very good one is not another
feature. It is an iPhone app where everything works, links that open the right page, one clear way to make a strength programme, workouts of the length asked for, and proof on a real phone.
