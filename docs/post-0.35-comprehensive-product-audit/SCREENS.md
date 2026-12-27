# Screens reviewed and scored (checkpoint 20D)

> Written for 0.35.0. Since then, the screens changed in 0.35.1 are shown in [SCREEN_EVIDENCE.md](../reliability-parity-0.35.1/SCREEN_EVIDENCE.md).

**Android only, kept as first scored.** Checkpoint 20I scored both platforms: [SCREEN_SCORES_20I.md](SCREEN_SCORES_20I.md).

66 of 145 surfaces have a total. The others are **unassessed**, not passed or failed: most are dialogs or states that were not opened again.
Scores are one reviewer's judgement on Android pages, from this audit's pictures or, where marked, earlier pictures of pages that have not changed.

**Scale, fixed before scoring.** 90–100: no weakness found and proven in several states. 80–89: works well, small issues. 70–79: works, with friction most athletes would notice.
60–69: works, but confuses or hides something important. 40–59: often fails what the athlete came to do. 0–39: broken.

**Weights:** functional correctness 25%, usability 20%, information hierarchy 15%, accessibility 15%, data 10%, visual consistency 10%, responsiveness 5%. Responsiveness is unassessed everywhere, because a software emulator is no guide to a phone;
totals are the weighted mean of what was assessed. Accessibility rests on names, touch sizes, contrast and large text. **No screen reader was used.**

## Highest

| Screen | Score | Why |
|---|---|---|
| S040 Races (season) | 86 | Spots races too close together and offers choices |
| S145 Activate programme | 86 | Says exactly what changes and what is kept |
| S162 Exercise: Overview | 86 | Consistent pictures, steps, muscles and progress |
| S163 Exercise: How to | 86 | Consistent pictures, steps, muscles and progress |
| S001 Starting choice | 85 | Five plain choices; says all can change later |
| S011 How am I doing (check-in) | 85 | One question, reversible choices, says when to see a doctor |
| S031 Calendar: week | 85 | Dense, readable, each day has a full spoken description |
| S032 Calendar: month | 85 | Dense, readable, each day has a full spoken description |
| S047 HYROX: Stations | 85 | Compares only like with like; never invents a value |
| S115 Live timed block | 85 | Time running out never counts as work done |

## Lowest

| Screen | Score | Why | Findings |
|---|---|---|---|
| S033 Calendar: day details | 66 | A planned gym day opens a blank past-workout form on Android | NAV-01 |
| S141 Programme wizard | 67 | The form you reach first builds a six-week block that ignores HYROX and the season; the better one is five taps in and opens with "0 capabilities" | FUNC-02 ARCH-02 COACH-05 UX-05 |
| S140 Strength programme | 71 | Two similar buttons lead to two different tools; block names in lower case; odd button colour | FUNC-02 ARCH-02 UI-05 |
| S142 Programme preview | 72 | A missing goal lift is hidden; 14-minute workouts for a 45-minute request are not explained | UX-05 COACH-05 |
| S030 Calendar: list | 73 | Opens on the past and is titled as runs | NAV-03 ACC-04 |
| S012 Weekly coaching review | 73 | "0 of 0 planned runs" and "still learning" for 26 weeks of steady training | UX-02 |
| S002 Baseline: running you already do | 75 | Words such as baseline, confidence and history window come before a new runner has any runs | ARCH-01 |
| S007 Goal setup 3: week | 76 | Two grids of checkboxes; accepts 4 days for 3 runs without comment | ARCH-01 |
| S101 Height and healthy-range settings | 77 | Mixes protein advice with measurements |  |
| S006 Goal setup 2: approach | 77 | Training strategy means little to a beginner | ARCH-01 ACC-01 |

**Needs redesign:** the programme pages (S140, S141, S142) and goal set-up (S005 to S008), because of two builders and an older look, not taste.
**Needs a fix, not a redesign:** calendar day (S033), Plan (S020), Strength tab (S110). **Leave alone:** the highest group above.

## All scored screens

F function, U usability, H hierarchy, A accessibility, D data, V visual.

| Screen | F | U | H | A | D | V | Total | States seen |
|---|---|---|---|---|---|---|---|---|
| S001 Starting choice | 86 | 84 | 88 | 84 | 84 | 86 | **85** | First start |
| S002 Baseline: running you already do | 82 | 70 | 66 | 78 | 74 | 78 | **75** | No history |
| S005 Goal setup 1: goal | 86 | 78 | 80 | 72 | 80 | 62 | **78** | New, race chosen |
| S006 Goal setup 2: approach | 84 | 78 | 80 | 72 | 76 | 62 | **77** | New |
| S007 Goal setup 3: week | 84 | 74 | 76 | 76 | 78 | 62 | **76** | New, more options open |
| S008 Goal setup 4: review and verdict | 88 | 80 | 84 | 78 | 88 | 62 | **81** | Not feasible |
| S009 Date picker | 86 | 84 | 86 | 84 | – | 74 | **84** | New |
| S010 Home (Today) | 84 | 82 | 86 | 82 | 78 | 88 | **83** | No plan, plan, restored history, large text |
| S011 How am I doing (check-in) | 86 | 86 | 86 | 82 | – | 86 | **85** | Answers, suggestions |
| S012 Weekly coaching review | 72 | 70 | 72 | 80 | 62 | 84 | **73** | History, no plan |
| S020 Plan (this week) | 72 | 76 | 82 | 80 | 78 | 88 | **78** | None, not feasible, active plan with gym |
| S023 Planned workout | 84 | 76 | 78 | 80 | 78 | 86 | **80** | Easy run |
| S030 Calendar: list | 76 | 66 | 64 | 80 | 74 | 84 | **73** | Empty, history |
| S031 Calendar: week | 86 | 82 | 86 | 84 | 84 | 86 | **85** | History and plan |
| S032 Calendar: month | 86 | 82 | 86 | 84 | 84 | 86 | **85** | History and plan |
| S033 Calendar: day details | 48 | 58 | 80 | 80 | 66 | 84 | **66** | Planned gym day |
| S040 Races (season) | 90 | 84 | 82 | 82 | 90 | 86 | **86** | Four races with conflicts |
| S041 Add or edit a race | 84 | 76 | 82 | 76 | 84 | 82 | **81** | New race, HYROX, priority |
| S045 HYROX set-up | 86 | 80 | 84 | 80 | 88 | 86 | **84** | New |
| S046 HYROX: Overview | 86 | 82 | 84 | 82 | 84 | 88 | **84** | Little data, large text |
| S047 HYROX: Stations | 88 | 82 | 84 | 82 | 88 | 88 | **85** | Assessed, unassessed |
| S048 HYROX: Pacing | 86 | 78 | 80 | 80 | 86 | 86 | **82** | Target, thin data |
| S049 HYROX: Practice | 84 | 74 | 76 | 78 | 84 | 84 | **80** | Part of the race |
| S050 HYROX: Race day | 86 | 82 | 84 | 82 | 86 | 88 | **84** | Dark |
| S051 HYROX: Result | 86 | 80 | 82 | 76 | 88 | 86 | **83** | Form, saved |
| S060 Run Now | 86 | 82 | 82 | 82 | 80 | 88 | **83** | Ready |
| S062 Record a run: ready | 84 | 82 | 84 | 82 | 82 | 86 | **83** | Location off |
| S063 Location permission notice | 84 | 82 | 84 | 82 | 82 | 86 | **83** | Location off |
| S080 Run detail | 84 | 74 | 74 | 80 | 88 | 84 | **80** | GPS run, large and dark |
| S090 Progress | 80 | 80 | 82 | 82 | 76 | 88 | **81** | Empty, 26 weeks |
| S091 Personal bests (running) | 84 | 78 | 78 | 80 | 86 | 84 | **81** | History |
| S092 Training trends | 86 | 82 | 84 | 82 | 88 | 86 | **84** | History |
| S093 Recorded milestones | 84 | 78 | 78 | 82 | 76 | 84 | **81** | History |
| S100 Weight | 86 | 82 | 82 | 80 | 84 | 82 | **83** | Four readings |
| S101 Height and healthy-range settings | 80 | 72 | 74 | 80 | 72 | 82 | **77** | Off |
| S102 Health | 82 | 80 | 84 | 82 | 86 | 88 | **83** | Empty, no provider, populated, large, dark |
| S103 Health measure detail | 82 | 80 | 84 | 82 | 86 | 88 | **83** | Empty, no provider, populated, large, dark |
| S110 Strength | 76 | 78 | 84 | 82 | 82 | 88 | **81** | Empty, history, active programme |
| S111 Gym Now: design a workout | 84 | 72 | 72 | 80 | 80 | 86 | **79** | Choices |
| S112 Gym Now: preview | 86 | 80 | 82 | 80 | 86 | 88 | **83** | Conditioning, large, dark |
| S114 Live strength workout | 86 | 82 | 82 | 78 | 86 | 86 | **83** | Blocks, sets |
| S115 Live timed block | 88 | 82 | 84 | 80 | 88 | 86 | **85** | Circuit, EMOM, AMRAP, time up, large, dark |
| S116 End block and round editing | 88 | 82 | 84 | 80 | 88 | 86 | **85** | Circuit, EMOM, AMRAP, time up, large, dark |
| S117 Runs and stations, one part at a time | 86 | 84 | 86 | 82 | 84 | 88 | **85** | Run, station, large, dark |
| S121 Workout summary | 86 | 82 | 82 | 80 | 88 | 86 | **84** | Finished early |
| S124 Build a workout | 84 | 74 | 78 | 78 | 86 | 86 | **80** | Empty, filled, over time, large |
| S125 Build a workout: blocks | 84 | 74 | 78 | 78 | 86 | 86 | **80** | Empty, filled, over time, large |
| S127 Saved templates | 84 | 80 | 80 | 80 | 84 | 72 | **81** | One saved |
| S130 Log a past workout | 78 | 72 | 78 | 76 | 82 | 86 | **78** | Prefilled |
| S140 Strength programme | 72 | 62 | 64 | 80 | 78 | 72 | **71** | None, active |
| S141 Programme wizard | 56 | 60 | 72 | 78 | 72 | 78 | **67** | Older and current form |
| S142 Programme preview | 72 | 66 | 64 | 78 | 80 | 78 | **72** | New preview |
| S145 Activate programme | 88 | 86 | 88 | 82 | – | 86 | **86** | Confirm |
| S153 Strength goals | 86 | 82 | 84 | 82 | 84 | 84 | **84** | Empty, several, large, dark |
| S154 Strength goal detail | 88 | 82 | 84 | 82 | 90 | 88 | **85** | Experienced, race season, large |
| S155 Strength goal form | 84 | 76 | 80 | 76 | 84 | 84 | **80** | New, edit, large |
| S160 Exercise library | 86 | 82 | 84 | 82 | 84 | 88 | **84** | Starting points |
| S162 Exercise: Overview | 88 | 84 | 86 | 82 | 86 | 90 | **86** | Mobility guide |
| S163 Exercise: How to | 88 | 84 | 86 | 82 | 86 | 90 | **86** | Mobility guide |
| S170 Bouldering home | 84 | 82 | 86 | 82 | – | 88 | **84** | Empty |
| S172 Add or edit problem | 86 | 86 | 86 | 82 | 84 | 88 | **85** | New problem |
| S177 Climbing project | 84 | 82 | 84 | 80 | 82 | 88 | **83** | Sent, new |
| S178 Project editor | 84 | 82 | 84 | 80 | 82 | 88 | **83** | Sent, new |
| S190 Settings | 86 | 82 | 84 | 82 | – | 84 | **84** | All sections |
| S196 Settings: backup and restore | 88 | 80 | 76 | 80 | 86 | 84 | **83** | Populated |
| S197 Restore confirmation and result | 88 | 82 | 86 | 78 | 90 | 84 | **85** | Confirm, working, done |

## Unassessed

S003 Baseline: fill gaps; S004 Baseline: optional assessment; S013 Preview plan change; S014 Easier alternative after recovery; S021 Whole running plan; S022 Rebuild remaining programme; S024 Choose recorded run; S042 Rebuild for the season; S043 Remove race; S044 Race day (running); S061 Run Now: step editor; S064 Record a run: live; S065 Finish this run; S066 Discard this run; S067 Interrupted recording; S068 Treadmill or manual run; S069 How did it feel; S070 Race run; S081 Correct distance or time; S082 Delete this run; S083 Assign a shoe; S084 Compare runs; S085 Link run to plan; S086 Workout and run history; S094 Shoes; S113 Replace an exercise; S118 Add an exercise; S119 Finish early; S120 Discard unfinished workout; S122 Write failed: reload; S123 Plate calculator; S126 Build a workout: exercise target; S128 Choose exercise; S131 Past workout: conditioning block; S132 Past workout: guard dialogs; S133 Strength workout detail; S134 Strength workout list; S143 Swap, progression and history of an exercise; S144 Build my own programme; S146 Planned strength session; S147 Move or skip a session; S148 Keep as extra workout; S150 Strength progress; S151 Strength personal bests; S152 Earlier personal bests (typed in); S156 Delete goal; S157 Recovery and muscle work; S161 Custom exercise; S164 Exercise: Progress; S165 Exclude an exercise; S166 Routines; S167 Routine; S171 Bouldering session; S173 Bouldering review; S174 Bouldering detail; S175 Bouldering history; S176 Climbing projects; S179 Plan a climbing day; S180 Gym colour grades; S191 Settings: training; S192 Settings: health connection; S193 Settings: reminders; S194 Settings: appearance and updates; S195 Settings: training words; S198 Diagnostics review and export; S199 Storage and recording detail; S200 Delete local data; S201 Privacy, safety and licences; S202 Widget settings list; S203 Widget set-up with preview; S204 Widget set-up from the launcher; S210 Widget: Stride; S211 Widget: Clear; S212 Widget: Agenda; S213 Lock Screen widget; S220 Health permission rationale; S221 Recording notification; S222 Rest and reminder notifications; S223 Old main activity.
