# Journeys (checkpoint 20B)

Made by `scripts/audit/journeys.py`. Taps are counted from the entry page, without typing. Pictures are listed in the screenshot index.

## The brief's journeys and where they are covered

| Area | Journey | Record |
|---|---|---|
| Onboarding | New athlete setup; training interests; availability; initial goal; first recommendation | J01 J02 J03 |
| Onboarding | Configuring equipment | J07 J10 |
| Onboarding | Returning to incomplete onboarding | J01 |
| Running | Planned, unplanned and GPS runs | J05 |
| Running | Treadmill and historical entry | J06 |
| Running | Importing a run | J24 |
| Running | Correcting or deleting a run | J05 |
| Running | One or several race goals; reviewing and adapting the plan; post-race recovery | J12 |
| Running | Reviewing progress | J16 |
| Running | Completing a race | J05 J14 |
| Strength | Goal: create, pause, resume | J11 |
| Strength | Programme: create, activate, start a planned session | J10 |
| Strength | Gym now; sets, one-sided and drop sets; changing an exercise | J07 |
| Strength | Correcting results; bests; progression | J09 |
| Strength | Returning after a break | J25 |
| Conditioning | Timed session, reusable structure, template, rounds, partial rounds, early finish, correction, repeat, review | J08 |
| Conditioning | Automatic session | J07 |
| Bouldering | First session, attempts, sends, gym colours, history | J03 |
| Bouldering | Projects | J18 |
| HYROX | Goal, category, assessment, programme changes, station and mixed sessions, simulation, pacing, race day | J13 |
| HYROX | Result, correction, recovery | J14 |
| Health and recovery | Connect, partial permission, import, trends, export, correct and delete an export | J24 |
| Health and recovery | Recovery guidance, fatigue questions, accept and undo | J15 |
| Data and settings | Backup, restore, invalid backup | J21 |
| Data and settings | Update | J23 |
| Data and settings | Widgets | J22 |
| Data and settings | Diagnostics, permissions | J27 J24 |
| Data and settings | Recover an interrupted workout | J20 |
| Data and settings | Large text | J26 |
| Data and settings | Years of data | J28 |

Gaps: no journey was completed on a phone, no real health provider was available, and one-sided and drop sets were checked by tests only.

## Records

### J01 New runner sets up and gets a plan

**Interactively verified.** Walked in the published app.

- Aim: Get a first plan. Needs: Fresh install. Entry: First start.
- Path today: S001 → S002 → S005 → S009 → S006 → S007 → S008 → S010
- Decisions: Goal, race date, approach, running and gym days. Data changed: Goal, routine, plan. Taps: About 14 with defaults and a race date.
- Success: A plan and today's run on Home. Failure and recovery: An unrealistic race is explained and can still be saved; answers survive closing the app.
- Avoidable effort: The baseline page offers nothing to a new runner. Findings: FUNC-01, ARCH-01, UX-07, ACC-01.

### J02 New strength athlete starts without running questions

**Verified using applicable prior evidence.** 0.29 pictures and instrumented tests; the choice page was seen here.

- Aim: Start with strength only. Needs: Fresh install. Entry: First start, "Focus on strength".
- Path today: S001 → S110 → S111 or S141
- Decisions: Programme, one-off or logging only. Data changed: Focus setting. Taps: 1.
- Success: Strength tab without running questions. Failure and recovery: None special.
- Avoidable effort: None. Findings: FUNC-02.

### J03 New climber records a first session

**Verified using applicable prior evidence.** Instrumented and contract tests; 8 climbing contract tests rerun.

- Aim: Record a first climb. Needs: Fresh install. Entry: First start, Home, calendar, widget.
- Path today: S001 → S170 → S171 → S172 → S173
- Decisions: Scale, grade, attempts, outcome. Data changed: Climbing session. Taps: 3 a climb.
- Success: Saved session in history and Progress. Failure and recovery: Unfinished session is offered again on Home.
- Avoidable effort: None. Findings: none.

### J04 Hybrid athlete restores a history and builds a plan

**Interactively verified.** Walked in the published app.

- Aim: Bring in a history and plan a season. Needs: A backup of 26 weeks. Entry: Settings, then Plan.
- Path today: S196 → S197 → S010 → S040 → S041 → S020
- Decisions: Races and importance. Data changed: Everything replaced. Taps: Not counted.
- Success: 104 runs, 78 workouts and 13 climbs restored; plan of 27 weeks. Failure and recovery: A damaged file is refused and nothing changes (iPhone test).
- Avoidable effort: Home does not offer to make a plan afterwards. Findings: UX-01, UX-02, DATA-01.

### J05 Record a GPS run and review it

**Verified using applicable prior evidence.** Android run 51845454344 and iPhone run 51845454330; no phone.

- Aim: Record an outdoor run. Needs: Location allowed. Entry: Home, planned run, Run now, widget.
- Path today: S023 or S060 → S062 → S064 → S065 → S069 → S080
- Decisions: Target, coaching, pause, finish or discard. Data changed: Run, samples, plan link. Taps: 3 to start a planned run.
- Success: Run with route, splits and feeling. Failure and recovery: Permission off gives an indoor choice; a cut-off recording is offered again.
- Avoidable effort: None. Findings: REL-02, REL-03.

### J06 Log a treadmill run

**Verified using applicable prior evidence.** TreadmillEntryTest; entry page seen here.

- Aim: Enter an indoor run. Needs: None. Entry: Run now, planned run, history.
- Path today: S060 → S068 → S080
- Decisions: Time, distance, feeling. Data changed: Run. Taps: 2 to the form.
- Success: Run without a route; planned run done. Failure and recovery: Impossible values refused.
- Avoidable effort: None. Findings: ACC-02.

### J07 Gym Now: design, start, finish, see it in Progress

**Partially verified.** Choices walked; start to finish proven on real storage by CriticalJourneysTest.

- Aim: Train now without a plan. Needs: None. Entry: Home, Strength, widget.
- Path today: S110 → S111 → S112 → S114 → S121
- Decisions: Kind, time, equipment, swaps. Data changed: Workout and sets. Taps: 3 to a suggestion.
- Success: Workout saved, bests recognised. Failure and recovery: Unfinished workout kept until finished or discarded.
- Avoidable effort: Six ways to begin. Findings: UX-04, COACH-06.

### J08 Build a timed workout, do it, reuse it

**Automatically verified against production architecture.** CriticalJourneysTest and 10 conditioning tests rerun.

- Aim: Build a timed workout and reuse it. Needs: None. Entry: Gym now, Build a workout.
- Path today: S124 → S125 → S126 → S115 → S121 → S127
- Decisions: Blocks, times, targets. Data changed: Template, workout, block results. Taps: Not counted.
- Success: Saved template; a better result is recognised. Failure and recovery: Over-long plans are flagged; time running out never adds work.
- Avoidable effort: Many small buttons in a block. Findings: UI-05.

### J09 Log a past workout, edit it, delete it

**Partially verified.** Form opened here; correction and deletion proven by the storage audit test.

- Aim: Record, correct and delete a past workout. Needs: None. Entry: Strength, calendar, Home.
- Path today: S130 → S131 → S133
- Decisions: Date, exercises, sets, blocks. Data changed: Workout, bests. Taps: 2 to the form.
- Success: History and bests follow the change. Failure and recovery: Leaving with changes asks first.
- Avoidable effort: Form starts with an exercise not chosen. Findings: NAV-01, NAV-05, UX-03.

### J10 Create a strength programme and activate it

**Interactively verified.** Made and activated in the published app; the session itself was not started here.

- Aim: Follow a strength programme. Needs: None. Entry: Strength, Plan, Home, calendar.
- Path today: S110 → S140 → S141 → S142 → S145 → S146 → S114
- Decisions: Goal, days, time, equipment, HYROX, conditioning. Data changed: Programme, sessions. Taps: 5 to the current form; 1 to the older one.
- Success: Dated workouts to start. Failure and recovery: Nothing starts until accepted.
- Avoidable effort: Two builders; programme page between the tab and the session. Findings: FUNC-02, ARCH-02, NAV-01, NAV-04, COACH-05, UX-05.

### J11 Set a strength goal and see it change the programme

**Automatically verified against production architecture.** 13 goal tests and two critical journeys rerun.

- Aim: Work towards a lift. Needs: Some recorded sets. Entry: Strength, Your goals.
- Path today: S153 → S155 → S154 → S142
- Decisions: Type, target, date, pause. Data changed: Goal, programme choices. Taps: 2 to the form.
- Success: State, next step and effect on training. Failure and recovery: Unlikely dates are explained.
- Avoidable effort: Missing equipment removes the lift quietly. Findings: UX-05.

### J12 Enter three half marathons and a HYROX

**Interactively verified.** Walked, and simulated for the whole season.

- Aim: Plan three half marathons and a HYROX. Needs: 26 weeks of history. Entry: Plan, Your races.
- Path today: S040 → S041 → S042 → S020
- Decisions: Date, importance, goal. Data changed: Races, plan. Taps: 4 a race, plus typing.
- Success: One plan with recovery between races. Failure and recovery: Races too close are explained with options.
- Avoidable effort: Different date fields. Findings: COACH-01, COACH-02, COACH-03, UX-06, UI-04.

### J13 HYROX preparation from set-up to pacing

**Automatically verified against production architecture.** Five critical journeys and 43 HYROX tests rerun.

- Aim: Prepare for HYROX. Needs: A HYROX race. Entry: Races, Strength, Progress.
- Path today: S045 → S046 → S047 → S049 → S142 → S117 → S048 → S050
- Decisions: Division, experience, practice, accept workouts. Data changed: Programme, station bests. Taps: Not counted.
- Success: Station work in the programme and a pacing plan. Failure and recovery: Changes can be refused.
- Avoidable effort: Three entries with different names. Findings: FUNC-01, COACH-04, INT-01.

### J14 HYROX result

**Automatically verified against production architecture.** CriticalJourneysTest rerun.

- Aim: Keep and correct a HYROX result. Needs: Race day passed. Entry: Race page.
- Path today: S051 → S047
- Decisions: Finished or not, splits. Data changed: Result, station bests. Taps: 2 plus typing.
- Success: Splits compared; unknown parts stay unknown. Failure and recovery: Contradictory times refused.
- Avoidable effort: None. Findings: ACC-02.

### J15 Check in when tired and accept a change

**Verified using applicable prior evidence.** HybridCoaching030Test in run 51845454344.

- Aim: Say I am tired and ease off. Needs: A planned session. Entry: Home.
- Path today: S010 → S011 → S014
- Decisions: How I feel, which change. Data changed: Adjustment. Taps: 4.
- Success: Accepted change shown on Home, can be undone. Failure and recovery: Unwell and pain advise rest and care.
- Avoidable effort: None. Findings: none.

### J16 Weekly review

**Interactively verified.** Walked in the published app.

- Aim: Look back on a week. Needs: History. Entry: Home, Progress.
- Path today: S012 → S013
- Decisions: Accept or keep the plan. Data changed: None unless accepted. Taps: 2.
- Success: Evidence, then advice. Failure and recovery: None.
- Avoidable effort: Shows nothing useful without a plan. Findings: UX-02, DATA-01.

### J17 Find an exercise and learn it

**Partially verified.** Library opened; all pictures reviewed; catalogue checked.

- Aim: Learn an exercise. Needs: None. Entry: Strength, Exercises; any workout.
- Path today: S160 → S162 → S163 → S164
- Decisions: Search, filter, exclude. Data changed: Favourite or exclusion. Taps: 3.
- Success: Picture, steps, muscles, progress. Failure and recovery: No result offers a custom exercise.
- Avoidable effort: None. Findings: UI-01, UI-02, UI-03, COACH-06.

### J18 Bouldering session with a project

**Verified using applicable prior evidence.** Contract tests rerun; screens from 0.30.

- Aim: Climb a project over several days. Needs: None. Entry: Home, bouldering.
- Path today: S170 → S176 → S178 → S171 → S172 → S177
- Decisions: Project, attempts, sent. Data changed: Session, project. Taps: 3 a climb.
- Success: Attempts add up over sessions. Failure and recovery: Unsaved session kept.
- Avoidable effort: None. Findings: none.

### J19 Move and skip sessions

**Partially verified.** Calendar walked; moving is covered by instrumented tests.

- Aim: Move or skip a session. Needs: A plan or programme. Entry: Calendar, session, planned run.
- Path today: S032 → S033 → S147
- Decisions: New day, skip. Data changed: Session date or state. Taps: 4.
- Success: Calendar, Home and widget agree. Failure and recovery: Clashes are warned about.
- Avoidable effort: On Android the calendar opens the wrong page. Findings: NAV-01, NAV-03.

### J20 Interrupted workout is recovered

**Verified using applicable prior evidence.** Instrumented tests; no phone.

- Aim: Carry on after an interruption. Needs: A workout or run cut short. Entry: Home.
- Path today: S010 → S067 or S114
- Decisions: Resume, save or discard. Data changed: Draft. Taps: 1.
- Success: Nothing lost. Failure and recovery: Same.
- Avoidable effort: None. Findings: REL-02.

### J21 Back up, erase, restore

**Interactively verified.** Restore walked; four histories went through real storage and back.

- Aim: Keep my data safe. Needs: Any data. Entry: Settings, Data and storage.
- Path today: S196 → S197
- Decisions: Kind of backup, file. Data changed: Everything. Taps: 4 and the system file page.
- Success: Counts of what came back. Failure and recovery: Checked before anything is replaced.
- Avoidable effort: Long text first. Findings: ACC-03, ARCH-03.

### J22 Widget is set up and matches the app

**Verified using applicable prior evidence.** Widget tests; not placed in this audit.

- Aim: See my plan on the home screen. Needs: A launcher. Entry: Launcher, Settings.
- Path today: S204 → S203 → S210 to S212
- Decisions: Style, content. Data changed: Widget settings. Taps: Not counted.
- Success: Widget agrees with the app. Failure and recovery: Placeholder when empty.
- Avoidable effort: None. Findings: REL-02.

### J23 Update from the previous version

**Verified using applicable prior evidence.** Signed update in run 51860018931.

- Aim: Update without losing anything. Needs: Version 51. Entry: Phone's installer.
- Path today: System → S010
- Decisions: None. Data changed: Storage upgrade. Taps: Not counted.
- Success: 257 rows and all settings kept. Failure and recovery: Not applicable.
- Avoidable effort: None. Findings: none.

### J24 Health data connected, denied and revoked

**Blocked by environment or device limitations.** Stand-in providers only; not available on the emulator.

- Aim: Use health data. Needs: Health Connect or Apple Health. Entry: Settings, Progress.
- Path today: S192 → S220 → S102 → S103
- Decisions: Which kinds, deny, remove. Data changed: Readings. Taps: Not counted.
- Success: Own trends only. Failure and recovery: Works without any.
- Avoidable effort: None. Findings: REL-01.

### J25 Returning after a break

**Automatically verified against production architecture.** Policy simulations rerun; page seen, not completed.

- Aim: Come back after a break. Needs: Weeks without training. Entry: Home, weekly review.
- Path today: S010 → S012 → S020
- Decisions: Report a break, rebuild. Data changed: Plan. Taps: Not counted.
- Success: Lower restart. Failure and recovery: None.
- Avoidable effort: None. Findings: none.

### J26 Large text and small screen

**Partially verified.** Main tabs at 200% and dark here where captured; other pages from earlier releases; no screen reader.

- Aim: Use the app with large text. Needs: Largest text size. Entry: All.
- Path today: Five tabs and key pages
- Decisions: None. Data changed: None. Taps: Not applicable.
- Success: Pages reflow without lost actions. Failure and recovery: Not applicable.
- Avoidable effort: Longer scrolling. Findings: ACC-01, ACC-02.

### J27 Diagnostics exported and reviewed

**Verified using applicable prior evidence.** 0.31 tests.

- Aim: Send diagnostics. Needs: None. Entry: Settings.
- Path today: S196 → S198
- Decisions: Review, share. Data changed: None. Taps: 4.
- Success: A file without personal routes. Failure and recovery: Nothing leaves without sharing it.
- Avoidable effort: None. Findings: none.

### J28 Season of several years stays usable

**Automatically verified against production architecture.** Generated history through real storage; not a phone.

- Aim: Use the app for years. Needs: Five years of data. Entry: All.
- Path today: Storage reads
- Decisions: None. Data changed: None. Taps: Not applicable.
- Success: Reads of 16 to 34 ms, backup 1.3 s on this computer. Failure and recovery: Not applicable.
- Avoidable effort: None. Findings: none.

## Proposed future journeys

These are **proposals**, not the app today. They remove detours, never a confirmation that protects data or choice.

**Strength programme (J10, J11).** Now and proposed:

```mermaid
flowchart LR
  subgraph Now
    A[Strength tab] -->|Create programme| B[Older six-week form]
    A --> C[Gym programme] --> D[Build or review programmes] --> E[Templates and generated] --> F[Generate from my preferences] --> G[Preview]
  end
  subgraph Proposed
    A2[Strength tab] -->|Create programme| F2[One form, filled from history and goals] --> G2[Preview with problems first] --> H2[Activate]
    A2 -->|Build my own| I2[Own programme]
  end
```

**Opening a session from Calendar or Plan (J10, J19).**

```mermaid
flowchart LR
  subgraph Now
    A[Planned gym day] --> B[Empty past-workout form]
    C[Recorded gym day] --> B
  end
  subgraph Proposed
    A2[Planned gym day] --> S[That session, with Start]
    C2[Recorded gym day] --> D[That workout's detail]
  end
```

**After restoring a history or adding a race (J04, J12).** Proposed: Home shows "You have a race and a history. Make a plan?" with one button, until the athlete dismisses it.

**First start for HYROX (J01, J13).** Proposed: "Train for a race" lists HYROX beside 5K to marathon, and leads to the existing HYROX set-up page.
