# Screen scores by platform (checkpoint 20I)

Made by `scripts/audit/scores_20i.py`. Same scale and weights as [SCREENS.md](SCREENS.md). One reviewer's judgement, from pictures of the published app on an Android emulator and an iPhone simulator.
Responsiveness is not scored, and no screen reader was used. **A gap means not assessed, not good or bad.**

| | Android | iPhone |
| --- | ---: | ---: |
| Screens with a score | 131 | 104 |
| Mean of those | 81.4 | 78.8 |
| Mean of the 101 scored on both | 81.6 | 78.6 |

20A to 20H gave 66 screens a total, on Android only. 6 of those Android totals changed; the old total is shown beside the new one and the reason is in the last column.

## Largest differences between the platforms

| Screen | Android | iPhone | Why |
| --- | ---: | ---: | --- |
| S202 Widget settings list | 85 | 20 | iPhone draws everything on top of everything (FUNC-05) |
| S203 Widget set-up with preview | 85 | 20 | Same cause (FUNC-05) |
| S005 Goal setup 1: goal | 78 | 65 | iPhone: one long form set to General Fitness, no steps, no verdict (UX-08) |
| S049 HYROX: Practice | 75 | 62 | Android: first press is refused. iPhone: the workout never becomes usable (FUNC-04) |
| S020 Plan (this week) | 78 | 68 | iPhone: 14 links in the middle, finished gym workout opens blank (UI-09, NAV-05); both ignore the gym programme (NAV-06) |
| S146 Planned strength session | 69 | 79 | Android: from the calendar it opens an empty log form, not the session (NAV-05) |
| S201 Privacy, safety and licences | 82 | 72 | iPhone page named 'safety' has no safety advice (DOC-01) |
| S023 Planned workout | 80 | 71 | iPhone: cannot move, skip or log by hand (FUNC-07) |
| S060 Run Now | 83 | 75 | iPhone: a flat list, location first; Android groups the choices |
| S128 Choose exercise | 83 | 76 | iPhone repeats each name (UI-07) |
| S140 Strength programme | 71 | 64 | iPhone: the sessions are only listed under Gym now (FUNC-06) |
| S152 Earlier personal bests (typed in) | 71 | 78 | Android shows a programming message when the box is empty (UI-06) |
| S070 Race run | 80 | 75 | iPhone does not name the race |
| S111 Gym Now: design a workout | 79 | 74 | iPhone: five fixed links use the top (UI-07) |

## All screens

F function, U usability, H hierarchy, A accessibility, D data, V visual.

| Screen | Android first | Android now | F U H A D V | iPhone | F U H A D V | Reason or note |
| --- | ---: | ---: | --- | ---: | --- | --- |
| S001 Starting choice | 85 | 85 | 86 84 88 84 84 86 | 82 | 78 82 88 80 84 86 | iPhone: the race choice leads to an empty Plan page (UX-08) |
| S002 Baseline: running you already do | 75 | 75 | 82 70 66 78 74 78 | 71 | 72 66 66 76 74 78 | iPhone has one baseline page and nothing leads a new user to it |
| S003 Baseline: fill gaps | – | 78 | 82 74 76 78 80 78 | – | – – – – – – | Five rows and a Continue; plain |
| S004 Baseline: optional assessment | – | 77 | 82 72 74 74 84 76 | – | – – – – – – | Start time typed as HH:MM |
| S005 Goal setup 1: goal | 78 | 78 | 86 78 80 72 80 62 | 65 | 62 58 62 76 70 72 | iPhone: one long form set to General Fitness, no steps, no verdict (UX-08) |
| S006 Goal setup 2: approach | 77 | 77 | 84 78 80 72 76 62 | – | – – – – – – | iPhone has no such step |
| S007 Goal setup 3: week | 76 | 76 | 84 74 76 76 78 62 | – | – – – – – – | iPhone has no such step |
| S008 Goal setup 4: review and verdict | 81 | 81 | 88 80 84 78 88 62 | – | – – – – – – | iPhone has no such step |
| S009 Date picker | 84 | 84 | 86 84 86 84 – 74 | – | – – – – – – | iPhone was seen with Apple's own date picker only in other forms |
| S010 Home (Today) | 83 | 83 | 84 82 86 82 78 88 | 81 | 82 80 84 78 78 88 | Both: five screens long. iPhone: some rows are nameless buttons (ACC-06) |
| S011 How am I doing (check-in) | 85 | 85 | 86 86 86 82 – 86 | 84 | 86 84 82 80 86 84 | Wrapped choices touch (UI-08) |
| S012 Weekly coaching review | 73 | 73 | 72 70 72 80 62 84 | 73 | 72 70 72 80 60 84 | Says 'still learning' after years of runs (UX-02) |
| S013 Preview plan change | – | – | – – – – – – | – | – – – – – – |  |
| S014 Easier alternative after recovery | – | 83 | 84 82 84 80 84 86 | 83 | 84 82 84 80 84 86 | Says clearly that nothing changes until accepted |
| S020 Plan (this week) | 78 | 78 | 72 76 82 80 78 88 | 68 | 64 62 58 78 74 84 | iPhone: 14 links in the middle, finished gym workout opens blank (UI-09, NAV-05); both ignore the gym programme (NAV-06) |
| S021 Whole running plan | – | 82 | 84 78 80 80 84 86 | 81 | 84 78 78 80 84 86 | Milestones clear; many 'Why?' rows |
| S022 Rebuild remaining programme | – | – | – – – – – – | – | – – – – – – |  |
| S023 Planned workout | 80 | 80 | 84 76 78 80 78 86 | 71 | 60 66 78 80 72 82 | iPhone: cannot move, skip or log by hand (FUNC-07) |
| S024 Choose recorded run | – | 81 | 82 80 82 80 84 82 | – | – – – – – – | iPhone has no such page; its picture is the planned workout |
| S030 Calendar: list | 73 | 73 | 76 66 64 80 74 84 | 71 | 74 62 62 80 70 84 | All gym workouts first, then runs; iPhone shows a third date style (NAV-07, UI-10) |
| S031 Calendar: week | 85 | 85 | 86 82 86 84 84 86 | 83 | 82 80 86 82 84 86 | Recorded gym rows do not open (NAV-07) |
| S032 Calendar: month | 85 | 85 | 86 82 86 84 84 86 | 84 | 86 82 86 82 82 86 | Key leaves out climbing |
| S033 Calendar: day details | 66 | 66 | 48 58 80 80 66 84 | – | – – – – – – |  |
| S040 Races (season) | 86 | 86 | 90 84 82 82 90 86 | 85 | 88 84 82 80 90 86 | Conflicts explained well on both |
| S041 Add or edit a race | 81 | 81 | 84 76 82 76 84 82 | 80 | 84 76 80 76 84 82 | Same form; choices touch |
| S042 Rebuild for the season | – | – | – – – – – – | – | – – – – – – |  |
| S043 Remove race | – | 86 | 88 86 86 82 88 86 | 86 | 88 86 86 82 88 86 | Says what stays and offers cancelling instead |
| S044 Race day (running) | – | 81 | 82 78 80 80 82 84 | 81 | 82 78 80 80 82 84 | Useful checklist; no pace estimate from training runs alone |
| S045 HYROX set-up | 84 | 84 | 86 80 84 80 88 86 | 83 | 86 80 84 78 88 86 |  |
| S046 HYROX: Overview | 84 | 84 | 86 82 84 82 84 88 | 84 | 86 82 84 80 84 88 |  |
| S047 HYROX: Stations | 85 | 85 | 88 82 84 82 88 88 | 85 | 88 82 84 80 88 88 |  |
| S048 HYROX: Pacing | 82 | 82 | 86 78 80 80 86 86 | 82 | 86 78 80 78 86 86 |  |
| S049 HYROX: Practice | 80 | 75 | 70 68 76 78 84 84 | 62 | 42 48 74 76 80 80 | Android: first press is refused. iPhone: the workout never becomes usable (FUNC-04) |
| S050 HYROX: Race day | 84 | 84 | 86 82 84 82 86 88 | 84 | 86 82 84 80 86 88 |  |
| S051 HYROX: Result | 83 | 83 | 86 80 82 76 88 86 | – | – – – – – – | Not opened in 20I: it needs a race in the past |
| S060 Run Now | 83 | 83 | 86 82 82 82 80 88 | 75 | 80 70 66 78 80 78 | iPhone: a flat list, location first; Android groups the choices |
| S061 Run Now: step editor | – | 76 | 80 70 72 76 84 72 | 76 | 80 70 72 76 84 72 | Many text buttons for each step |
| S062 Record a run: ready | 83 | 83 | 84 82 84 82 82 86 | 81 | 84 80 80 80 82 82 |  |
| S063 Location permission notice | 83 | 83 | 84 82 84 82 82 86 | – | – – – – – – | The simulator did not show the refused state |
| S064 Record a run: live | – | 86 | 88 86 88 82 86 86 | 84 | 86 84 86 80 84 86 | Clear large figures; 'Pace unavailable' breaks inside a word when paused |
| S065 Finish this run | – | 85 | 88 84 86 82 88 84 | 84 | 88 82 84 80 88 84 | Discard looks like Keep recording |
| S066 Discard this run | – | – | – – – – – – | 84 | 86 84 84 80 86 84 | Under 100 m explained |
| S067 Interrupted recording | – | 87 | 88 86 88 82 90 86 | 86 | 88 86 88 80 90 86 | Unfinished run found again after the app was killed |
| S068 Treadmill or manual run | – | 83 | 86 82 82 78 86 82 | 83 | 84 82 82 78 86 84 | Android and iPhone name the boxes differently |
| S069 How did it feel | – | 82 | 84 80 80 80 86 84 | 80 | 82 76 76 80 86 82 | iPhone shows the long detail at once |
| S070 Race run | – | 80 | 82 78 78 80 82 82 | 75 | 76 72 72 78 78 78 | iPhone does not name the race |
| S080 Run detail | 80 | 80 | 84 74 74 80 88 84 | 78 | 80 72 72 78 84 84 | Long; offers a route for a typed run; score rows without a score (UX-09) |
| S081 Correct distance or time | – | 86 | 90 84 86 80 92 84 | 86 | 90 84 86 80 92 84 | 0 is refused with a reason; the original is kept |
| S082 Delete this run | – | 86 | 88 86 86 82 90 84 | 86 | 88 86 86 80 90 86 |  |
| S083 Assign a shoe | – | 83 | 86 82 82 80 86 82 | 82 | 86 80 80 78 86 82 | Only found low on the run page |
| S084 Compare runs | – | 80 | 82 76 78 80 84 84 | 78 | 78 74 76 78 84 84 | iPhone shows less than its subtitle says |
| S085 Link run to plan | – | 74 | 78 66 70 78 74 80 | 74 | 78 66 70 78 74 80 | Offers sessions days away from the run (UX-12) |
| S086 Workout and run history | – | 82 | 84 80 82 80 84 84 | – | – – – – – – | Android only; no climbing |
| S090 Progress | 81 | 81 | 80 80 82 82 76 88 | 79 | 80 78 82 74 76 88 | iPhone: nameless rows; Bouldering tab off the edge with larger text |
| S091 Personal bests (running) | 81 | 81 | 84 78 78 80 86 84 | 80 | 84 76 76 78 86 84 |  |
| S092 Training trends | 84 | 84 | 86 82 84 82 88 86 | 84 | 86 82 84 80 86 86 | Decimals differ between platforms |
| S093 Recorded milestones | 81 | 81 | 84 78 78 82 76 84 | – | – – – – – – |  |
| S094 Shoes | – | 80 | 84 74 78 80 86 82 | 80 | 84 76 78 78 86 82 | Hard to find: under Training on Android, Health on iPhone |
| S100 Weight | 83 | 79 | 80 78 80 78 80 80 | 79 | 80 76 78 76 82 82 | Android accepted-value and one-press delete concerns; iPhone has two ways to the page |
| S101 Height and healthy-range settings | 77 | 77 | 80 72 74 80 72 82 | 76 | 78 72 72 78 76 82 |  |
| S102 Health | 83 | 83 | 82 80 84 82 86 88 | 83 | 84 80 84 78 88 88 | 27 days of readings shown clearly |
| S103 Health measure detail | 83 | 83 | 82 80 84 82 86 88 | – | – – – – – – |  |
| S110 Strength | 81 | 81 | 76 78 84 82 82 88 | 77 | 74 74 82 72 82 88 | iPhone: 'More detail' rows are read as plain text (ACC-06); no word of an unfinished workout (NAV-08) |
| S111 Gym Now: design a workout | 79 | 79 | 84 72 72 80 80 86 | 74 | 82 66 62 76 80 80 | iPhone: five fixed links use the top (UI-07) |
| S112 Gym Now: preview | 83 | 83 | 86 80 82 80 86 88 | 79 | 84 74 74 78 86 82 | Length falls short on both (COACH-05) |
| S113 Replace an exercise | – | 86 | 88 84 86 82 88 88 | – | – – – – – – | Alternatives with reasons |
| S114 Live strength workout | 83 | 80 | 84 80 82 66 86 86 | 78 | 84 72 70 78 86 82 | Android: boxes without names (ACC-05). iPhone: about 510 of 874 points left for the workout (UI-07) |
| S115 Live timed block | 85 | 85 | 88 82 84 80 88 86 | 81 | 86 76 76 78 88 82 |  |
| S116 End block and round editing | 85 | 85 | 88 82 84 80 88 86 | – | – – – – – – |  |
| S117 Runs and stations, one part at a time | 85 | 85 | 86 84 86 82 84 88 | – | – – – – – – | The iPhone page could not be reached from the practice list (FUNC-04) |
| S118 Add an exercise | – | 82 | 84 80 82 80 84 84 | 77 | 82 72 74 78 80 78 | iPhone repeats each name and leaves out the muscle (UI-07) |
| S119 Finish early | – | 85 | 86 86 84 82 90 86 | – | – – – – – – | Says that only what was done is saved |
| S120 Discard unfinished workout | – | – | – – – – – – | – | – – – – – – |  |
| S121 Workout summary | 84 | 84 | 86 82 82 80 88 86 | 81 | 86 76 76 78 88 82 |  |
| S122 Write failed: reload | – | – | – – – – – – | – | – – – – – – |  |
| S123 Plate calculator | – | 85 | 88 84 84 80 90 86 | 85 | 88 84 84 80 90 86 | Target filled in; bar weight asked first |
| S124 Build a workout | 80 | 80 | 84 74 78 78 86 86 | 76 | 82 68 68 76 86 80 |  |
| S125 Build a workout: blocks | 80 | 80 | 84 74 78 78 86 86 | 76 | 82 68 68 76 86 80 |  |
| S126 Build a workout: exercise target | – | 81 | 84 78 80 78 86 84 | 78 | 84 72 74 76 86 80 |  |
| S127 Saved templates | 81 | 81 | 84 80 80 80 84 72 | 78 | 84 74 74 78 84 72 |  |
| S128 Choose exercise | – | 83 | 86 82 82 80 86 84 | 76 | 80 70 72 76 80 76 | iPhone repeats each name (UI-07) |
| S130 Log a past workout | 78 | 76 | 78 70 78 66 84 86 | 81 | 82 76 80 78 86 86 | Android: an extra page first and boxes without names. iPhone opens at once and restores unsaved work |
| S131 Past workout: conditioning block | – | 81 | 82 78 78 78 86 84 | – | – – – – – – | Asks to save the exercise first |
| S132 Past workout: guard dialogs | – | 86 | 88 86 86 82 90 86 | – | – – – – – – | iPhone keeps the draft and does not ask |
| S133 Strength workout detail | – | 81 | 86 76 74 80 90 82 | – | – – – – – – | Every set with its effort; delete is behind 'Workout options' at the far end |
| S134 Strength workout list | – | 82 | 82 80 82 80 84 84 | – | – – – – – – |  |
| S140 Strength programme | 71 | 71 | 72 62 64 80 78 72 | 64 | 56 58 62 78 72 72 | iPhone: the sessions are only listed under Gym now (FUNC-06) |
| S141 Programme wizard | 67 | 67 | 56 60 72 78 72 78 | 72 | 74 66 72 76 70 78 | iPhone goes straight to the current form; both ignore history (UX-11) |
| S142 Programme preview | 72 | 72 | 72 66 64 78 80 78 | 70 | 70 66 64 76 72 78 | Shorter than asked with no reason (COACH-05) |
| S143 Swap, progression and history of an exercise | – | 81 | 84 78 80 80 84 84 | 81 | 84 78 80 78 84 84 |  |
| S144 Build my own programme | – | 74 | 80 66 68 76 82 70 | 71 | 78 62 66 74 80 68 | Four text buttons for each block and workout |
| S145 Activate programme | 86 | 86 | 88 86 88 82 – 86 | 85 | 88 84 86 80 86 86 |  |
| S146 Planned strength session | – | 69 | 60 60 74 80 70 82 | 79 | 82 74 76 78 84 78 | Android: from the calendar it opens an empty log form, not the session (NAV-05) |
| S147 Move or skip a session | – | 81 | 86 78 76 78 86 80 | – | – – – – – – | No message after skipping; iPhone has no way in for runs (FUNC-07) |
| S148 Keep as extra workout | – | 81 | 84 76 78 78 88 82 | 76 | 82 68 66 76 88 80 | Explains itself, in heavy wording; the iPhone text is much longer |
| S150 Strength progress | – | 83 | 84 82 84 82 80 88 | 82 | 84 82 84 76 80 88 |  |
| S151 Strength personal bests | – | 84 | 86 82 84 82 88 86 | 84 | 86 82 84 78 88 86 |  |
| S152 Earlier personal bests (typed in) | – | 71 | 68 70 70 76 80 70 | 78 | 82 74 76 76 84 78 | Android shows a programming message when the box is empty (UI-06) |
| S153 Strength goals | 84 | 84 | 86 82 84 82 84 84 | 83 | 86 82 84 78 82 84 |  |
| S154 Strength goal detail | 85 | 84 | 88 82 84 82 80 88 | 84 | 88 82 84 80 80 88 | Data lowered: 'Effort: not recorded' although it was (DATA-02) |
| S155 Strength goal form | 80 | 80 | 84 76 80 76 84 84 | – | – – – – – – |  |
| S156 Delete goal | – | 88 | 90 88 88 82 90 86 | 87 | 90 88 88 80 90 86 |  |
| S157 Recovery and muscle work | – | 79 | 80 76 78 80 78 84 | 79 | 80 76 78 78 78 84 | 'Keep my current programme' without a programme (UX-09) |
| S160 Exercise library | 84 | 84 | 86 82 84 82 84 88 | 84 | 86 82 84 78 84 88 |  |
| S161 Custom exercise | – | 82 | 86 80 82 78 86 80 | 82 | 86 80 82 76 86 82 |  |
| S162 Exercise: Overview | 86 | 86 | 88 84 86 82 86 90 | 83 | 86 78 82 78 86 88 | iPhone: two ways back, last tab cut off (UI-07) |
| S163 Exercise: How to | 86 | 86 | 88 84 86 82 86 90 | 85 | 88 82 84 80 86 90 |  |
| S164 Exercise: Progress | – | 84 | 84 82 84 82 86 86 | 81 | 84 78 80 78 86 84 |  |
| S165 Exclude an exercise | – | 86 | 90 86 86 82 88 84 | 86 | 90 86 86 80 88 86 |  |
| S166 Routines | – | 84 | 86 82 84 82 84 86 | 84 | 86 82 84 80 84 86 |  |
| S167 Routine | – | – | – – – – – – | 85 | 86 84 86 80 84 88 |  |
| S170 Bouldering home | 84 | 84 | 84 82 86 82 – 88 | 84 | 84 82 86 80 84 88 |  |
| S171 Bouldering session | – | 84 | 86 84 84 80 86 86 | 82 | 86 82 80 78 86 80 | Heading breaks inside a word on the small iPhone |
| S172 Add or edit problem | 85 | 82 | 82 80 86 82 78 88 | 82 | 82 80 86 80 78 88 | Lowered: Save at once records a flash (UX-09) |
| S173 Bouldering review | – | 86 | 88 86 86 82 88 88 | 86 | 88 86 86 80 88 88 |  |
| S174 Bouldering detail | – | – | – – – – – – | 84 | 86 82 84 80 88 86 |  |
| S175 Bouldering history | – | 83 | 84 82 84 80 86 86 | 83 | 84 82 84 78 86 86 |  |
| S176 Climbing projects | – | 83 | 84 82 84 80 84 86 | 83 | 84 82 84 78 84 86 |  |
| S177 Climbing project | 83 | 83 | 84 82 84 80 82 88 | 83 | 84 82 84 78 82 88 |  |
| S178 Project editor | 83 | 83 | 84 82 84 80 82 88 | 83 | 84 82 84 78 82 88 |  |
| S179 Plan a climbing day | – | 78 | 80 70 78 78 82 82 | 77 | 80 70 78 76 82 82 | Only one day earlier or later at a time |
| S180 Gym colour grades | – | 81 | 84 80 80 78 84 80 | 81 | 84 80 80 76 84 80 |  |
| S190 Settings | 84 | 84 | 86 82 84 82 – 84 | 81 | 84 80 84 72 84 84 | iPhone: Widgets and Training words have nameless buttons (ACC-06) |
| S191 Settings: training | – | 80 | 84 76 78 80 82 80 | 79 | 84 76 76 78 82 80 |  |
| S192 Settings: health connection | – | 80 | 82 76 78 80 82 80 | 79 | 82 76 78 78 82 82 |  |
| S193 Settings: reminders | – | 75 | 78 68 74 76 80 76 | – | – – – – – – | Runs only; time typed. iPhone has no reminders |
| S194 Settings: appearance and updates | – | 85 | 88 84 84 82 88 84 | 85 | 88 84 84 80 88 84 |  |
| S195 Settings: training words | – | 85 | 88 84 84 82 88 84 | 85 | 88 84 84 80 88 84 |  |
| S196 Settings: backup and restore | 83 | 83 | 88 80 76 80 86 84 | 81 | 86 78 74 78 86 84 |  |
| S197 Restore confirmation and result | 85 | 85 | 88 82 86 78 90 84 | – | – – – – – – | Counts match what was in the file, also for five years. iPhone: only the file page was reached |
| S198 Diagnostics review and export | – | 83 | 86 80 80 80 90 80 | 82 | 86 80 80 78 90 80 |  |
| S199 Storage and recording detail | – | 77 | 82 70 72 78 86 78 | – | – – – – – – | Hard words |
| S200 Delete local data | – | 76 | 78 72 76 80 72 78 | – | – – – – – – | Message leaves things out, nothing said afterwards (PRIV-02). iPhone has none (PRIV-01) |
| S201 Privacy, safety and licences | – | 82 | 86 80 80 80 86 80 | 72 | 62 74 76 80 70 80 | iPhone page named 'safety' has no safety advice (DOC-01) |
| S202 Widget settings list | – | 85 | 88 84 86 80 88 86 | 20 | 20 14 10 20 60 10 | iPhone draws everything on top of everything (FUNC-05) |
| S203 Widget set-up with preview | – | 85 | 88 82 84 78 88 88 | 20 | 20 14 10 20 60 10 | Same cause (FUNC-05) |
| S204 Widget set-up from the launcher | – | 83 | 84 82 84 80 84 84 | – | – – – – – – |  |
| S210 Widget: Stride | – | – | 84 – 84 80 86 88 | – | – – – – – – | Placed on a launcher and seen with real data |
| S211 Widget: Clear | – | – | 82 – 84 80 84 88 | – | – – – – – – |  |
| S212 Widget: Agenda | – | – | 82 – 84 80 84 88 | – | – – – – – – |  |
| S213 Lock Screen widget | – | – | – – – – – – | – | – – – – – – |  |
| S220 Health permission rationale | – | 78 | 82 74 74 80 86 72 | – | – – – – – – | Older look |
| S221 Recording notification | – | 86 | 88 86 86 82 88 86 | – | – – – – – – |  |
| S222 Rest and reminder notifications | – | – | – – – – – – | – | – – – – – – |  |
| S223 Old main activity | – | – | – – – – – – | – | – – – – – – |  |
