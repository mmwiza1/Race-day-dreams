# 25D. Whole journeys and linked features

Two kinds of evidence: **walks** of the published app, where a script taps like a person and takes pictures, and **storage tests**, which use the app's real database, rules and calculations and then close and open the file again.

## One change, every answer

A 26-week history of running, gym and climbing. One thing is changed; eight answers of the app are compared before, after, and after closing and opening ([results](data/linked-answers.tsv)).

| Change | Expected | What changed | After reopening | Undone |
| --- | --- | --- | --- | --- |
| Nothing | Nothing | Nothing | Same | |
| Gym workout deleted | History, volume, next weight, recovery | Exactly those | Same | Back to the start |
| Gym workout made 40 kg heavier | Bests, volume, next weight | Exactly those | Same | Back to the start |
| Newest run deleted | History, running level | Exactly those | Same | |
| Run holding a best deleted | Also the best | Also the best: the next one takes its place | Same | |
| Run corrected to half the distance | Running level | Running level | Same | |
| **Backup restored into an empty app** | Everything the same | **No answer differs** | Same | |

The other links the brief names:

| Link | Evidence | Result |
| --- | --- | --- |
| Deleted import does not come back | Existing test; a deliberate fault was caught ([25H](25H-TECHNICAL.md)) | Works |
| A changed goal changes the programme, not history | `CriticalJourneysTest`, 25E seasons | Works |
| A moved session appears in Calendar, Today, Plan, widgets | Walks `run-move`, `home-skipped`, `plan-skipped`; widget tests | Works |
| A finished race leads to recovery | 25E seasons | Works; **nothing is planned after the last race** (C1-04) |
| Coaching change accepted, then undone | Walks of the weekly note and check-in; season tests | Works |

## The 18 journeys

iPhone results are added when its walks finish; "tests" there means the shared code, which both platforms run.

| | Journey | Expected | Android | iPhone |
| ---: | --- | --- | --- | --- |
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
| 16 | Back up and restore | Everything returns | Walked in every part; table above; signed updates ([25G](25G-DATA.md)) | Backup page, file picker, erase question walked; **restoring a file by tests only** |
| 17 | Interrupted | Offered again, nothing lost | Walked run and gym after a kill; 40 kills during writes ([25G](25G-DATA.md)) | Walked run and gym after a restart: both offered again |
| 18 | Offline | Everything works | The walks need no server; only the update check uses the internet ([25H](25H-TECHNICAL.md)) | No page of the walks needs the internet; the iPhone app does not check for updates at all |
