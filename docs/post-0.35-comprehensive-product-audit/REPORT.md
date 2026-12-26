---
title: "Race Day Dreams: product audit after 0.35"
subtitle: "0.35.0-test1, version code 52. December 2026"
---

# Executive summary

Race Day Dreams 0.35 is a good product with an unusually wide reach. It scores **about 78 of 100**. Its strongest parts are keeping data safe, privacy, analytics and
explaining its advice. Its weakest is finding your way through strength training, where the pieces were built at different times.

**No critical problem was found.** No data loss, no security hole and nothing unsafe that needs action today.

### What matters most

1. **Calendar and Plan open the wrong page for gym days on Android.** A planned workout, and a finished one, both open an empty form for logging a past workout (NAV-01, NAV-05).
2. **There are two programme builders, and "Create programme" on the Android Strength tab opens the old one.** It writes six weeks and ignores HYROX and your other races.
   The better one is five taps away (FUNC-02, ARCH-02).
3. **Workouts ignore longer times.** Ask for 45 or 90 minutes as a beginner and you get about 21 either way. Experienced athletes get at most 55 (COACH-05).
4. **Long, busy seasons need better advice.** In the simulated season with three half marathons and a HYROX, all four races were handled, but there were 127 days without a
   rest day and no warning, and the biggest running week came less than two weeks before the last race (COACH-01, COACH-02).
5. **It is still unproven on a phone.** Health Connect on the Galaxy S24, long recordings with a locked screen, battery and screen readers need your hands (REL-01, REL-02).

### What to keep

One coaching engine for both phones. Plans change only when the athlete accepts. Reasons in plain words. No account, no ads, everything on the device. Four synthetic histories,
up to five years, came back whole from a backup.

### What to do next

Start with a small release that makes every link open the right page. Then merge the two programme builders and fix workout length in one larger release. Season coaching, shared
forms and code clean-up follow. **No new sport or big feature is recommended until those are done.** Simpler will help athletes more than larger.

Meanwhile, the eleven short phone checks in [DEVICE_CHECKLIST.md](DEVICE_CHECKLIST.md) would answer the biggest open questions.

![Scores by area. One reviewer's judgement, to about five points either way.](report-assets/scores.png)

# Scope, method and baseline

The audit covers the published 0.35.0-test1 and the source it was built from: features, journeys, screens, coaching, data, architecture, performance, security,
accessibility and competitors. No app code was changed and nothing was fixed. All data was invented.

The published Android app was used by hand on an Android 9 emulator with 26 weeks of synthetic training. Tests used the app's own database code. Coaching was
simulated over whole seasons. The iPhone side rests on source reading and the 36 simulator tests of the release. **No phone, watch or screen reader was used.**

Built and tested commit `a080a7e6a`, release commit `b52f5b550`. Details: [BASELINE_AND_HISTORY.md](BASELINE_AND_HISTORY.md).

# How much was checked

| What | Count | Android | iPhone |
|----------------------|--------|------------------------------------------------------------|-----------------------------------------|
| Features | 51 | 6 by hand, 16 partly, 14 by earlier evidence, 15 source only | 22 by earlier evidence, 29 source only |
| Screens and surfaces | 145 | 39 by hand, 31 by earlier evidence, 74 source only | 26 by earlier evidence, 115 source only |
| Journeys | 28 | 6 by hand, 6 by tests on real storage, 5 partly, 10 by earlier evidence, 1 blocked | 6 by earlier evidence, 22 source only |

Surfaces include dialogs, widgets and system pages; a few exist on one platform only. About half were read in source only, so this is **not** full hands-on coverage. 66 have a score.

# Key findings

41 findings: 0 critical, 6 high, 17 medium, 17 low, 1 for information. Of these, 6 are confirmed defects.
The rest are coaching, usability, accessibility and structural issues, missing features and phone checks. No closed finding was confirmed as broken again.

| Finding | What happens | What to do |
|------------------------------------------------------------|------------------------------------------------------------|------------------------------------------------------------|
| **ARCH-02** Two programme generators and two programme types are both live | Defects return in one path after being fixed in the other; every new feature costs twice or misses one path | Convert old programmes into the current type once, keep the originals for history, and delete the old generator and its screens. |
| **COACH-05** Programmes largely ignore longer session lengths | The first programme looks broken to a beginner who asked for 45 minutes, and an experienced athlete is under-served | Fill towards the asked time within safe weekly sets for the level (more exercises, warm-up, longer rest, optional conditioning), and say plainly when the app chooses to stay shorter. |
| **FUNC-02** On Android, "Create programme" on the Strength tab opens the old six-week generator | An athlete with a HYROX or several races can end up with a programme that ignores them, depending on which button they pressed | Send every "create" button to the current generator. Keep old programmes readable, then retire the old generator. |
| **NAV-01** Opening a planned gym workout from Calendar gives an empty past-workout form | An athlete cannot start their plan from the calendar, and may log the wrong workout on the wrong day | Use one shared route for planned strength on both platforms, look in both programmes, and add a test for each. Fall back to the form only for a past day with no plan. |
| **REL-01** Health connections have not been proven on phones | The most personal data path is unproven | Do checks 2 to 6 of the device checklist and keep a diagnostics file. |
| **REL-02** Recording, timers, notifications, widgets and battery have not been proven on phones | A lost long run is the worst failure this app could have | Do checks 7, 8 and 12 to 16 of the device checklist. |

![Left: Monday's planned gym day in Calendar. Middle: what opens on Android. Right: the session list that should have been used.](report-assets/fig-calendar.jpg)

All findings with steps, evidence and source lines: [FINDINGS.md](FINDINGS.md).

# Product maturity

Weighted total **78 of 100**. Weights were fixed before scoring.

| Area | Score | 0.26 | Confidence | Held back by |
|---------------------|--------|-------|-------------|------------------------------------------------------------|
| Running | 78 | 70 | High | Long preparations plateau; last weeks of a long season (COACH-02, COACH-03) |
| Strength | 74 | 69 | High | Two builders; workouts far shorter than asked (FUNC-02, COACH-05) |
| Conditioning | 78 | – | Medium | Not repeated by hand here |
| Bouldering | 74 | 70 | Medium | Tracks well, coaches little |
| HYROX | 78 | – | Medium | Not a first goal; short runs in workouts (FUNC-01, COACH-04) |
| Health intelligence | 68 | – | Low | Never proven on a phone (REL-01) |
| Hybrid coaching | 74 | 62 | High | No word about rest days (COACH-01) |
| Analytics | 84 | 84 | High | Pre-plan runs counted (DATA-01) |
| User experience | 76 | 70 | Medium | Programme pages; names (UX-03) |
| Navigation | 66 | – | High | Wrong pages from Calendar, Plan and Strength (NAV-01, NAV-04, NAV-05) |
| Accessibility | 74 | 66 | Medium | Form errors; no screen reader used (ACC-02) |
| Visual consistency | 80 | 78 | High | Older goal set-up; strength headers (ARCH-01, UI-05) |
| Data integrity | 90 | 84 | High | Nothing serious found |
| Architecture | 74 | 70 | High | Duplicate builders and storage rules (ARCH-02, ARCH-03) |
| Performance | 82 | 80 | Low | No phone timings |
| Security | 86 | 80 | Medium | One low-rated library notice (SEC-01) |
| Privacy | 90 | 80 | High | Nothing serious found |
| Android maturity | 74 | 78 | Medium | Routes that differ from iPhone; phone checks open |
| iOS maturity | 62 | 64 | Low | Unsigned; never on a phone |
| Release engineering | 86 | 78 | High | Three unstable tests (REL-03) |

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

# Screens

Mean of 66 scored pages: 81.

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

All scores: [SCREENS.md](SCREENS.md). Dashboards, design and forms: [DESIGN.md](DESIGN.md).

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

# Recommendations and proposed releases

Proposals only. Nothing has been started and the version numbers are suggestions. Sizes: S small, M medium, L large.

| Release | Aim | Findings | Size | Risk |
|----------------------------|------------------------------------------------------------|------------------------------------------------------------|-------|---------------------------------------------------|
| **0.35.1** Open the right page | Every link to a gym session or workout opens that session or workout. | NAV-01, NAV-05, NAV-04, FUNC-02, UX-06, UX-07, UX-01, FUNC-01 | S | Low: routes and wording |
| **0.36** One programme builder | One way to make a programme, with workouts of the length asked for. | ARCH-02, COACH-05, UX-05, UX-03, UX-04, UI-05, COACH-06 | L | High: existing older programmes must keep working |
| **0.37** Season coaching | Better long seasons. | COACH-01, COACH-02, COACH-03, COACH-04, DATA-01, UX-02, NAV-03 | M | Medium: changes training advice |
| **0.38** One set of forms | Same fields everywhere, with errors a screen reader can find. | ACC-02, ARCH-01, ACC-01, ACC-04, UI-04, NAV-02, ACC-03, UI-01, UI-02, UI-03 | M | Medium: onboarding changes |
| **0.39** Tidy foundations | Less duplicated code. | ARCH-03, ARCH-04, ARCH-05, SEC-01, REL-03 | L | Medium: storage code |
| **Later** Owner decisions | Choose what is worth adding. | INT-01, FUNC-03 | L | Not assessed |

Checks and finish lines for each: [ROADMAP.md](ROADMAP.md). Every finding in order: [BACKLOG.md](BACKLOG.md).

# Limits of this audit

- No phone, watch or real health data. Speed, battery, GPS and screen readers are unknown.
- Android 9 emulator only for hands-on work. Android 15 and 16, and iPhone, rest on release tests.
- About half of the surfaces were read, not opened.
- Scores are one reviewer's judgement.
- 23 linked papers could not be opened again.
- Competitor facts come from their pages, stores and reviews.

# Conclusion

The base is sound: data is safe, the coaching is explained and honest, and one engine serves both phones. What stands between this app and a very good one is not another
feature. It is one clear way to make a strength programme, links that open the right page, workouts of the length asked for, and proof on a real phone.
