# Platform parity: Android and iPhone

Both apps share the rules, the database and most screens. This page lists each feature and the known
differences. Checked against the code for 0.31 (14A, December 2026); it replaces a version from November that
listed several finished iPhone features as missing.

- **Not checked on a device:** iPhone behaviour has run only in the simulator.
- **Keep it current:** a change that adds, removes or moves a screen on either platform updates its row in the
  same pull request.
- **Plan for the gaps:** [0.31 parity matrix](product-maturity-0.31/PLATFORM_PARITY_MATRIX.md).

**Same** means shared or equivalent. **Partial** means fewer options or another way in.

## Running

| Feature | Status | Difference |
| --- | --- | --- |
| Recording, pause, resume, lock screen; interrupted recording saved, with or without GPS | Same | – |
| Run now, custom and favourite workouts | Partial | On iPhone these are on the Record page |
| Planned workouts, Live Coach, race day, treadmill runs | Same | – |
| Preparation before a run | Same | – |
| Run detail: summary, route, splits, heart rate, GPX, shoes, comparison, feedback, corrections | Same | – |
| Planned-step review of a structured run | Same | – |
| Long-run durability card | Same | – |
| Programme adjustment proposals after a run | Same | – |
| Races, programme updates, check-in, weekly review, baseline, assessment | Same | – |
| Running trends, results, personal bests, Dream Routes | Same | – |

## Strength, mobility and climbing

| Feature | Status | Difference |
| --- | --- | --- |
| Live workouts, Gym Now, programmes, templates, library, custom exercises, warm-ups | Same | – |
| Past-workout log | Same | One form since 0.31. iPhone keeps an unfinished one after leaving; Android asks first |
| History, records, personal bests and older bests, analytics, recovery | Same | – |
| Making a programme, its preview, suggested set-up and Gym Now start (0.36) | Same | One shared screen each |
| Older gym blocks: moved to the current programme, original readable (0.36) | Same | – |
| Week notes with changes to accept, undo or keep; season planning; adherence; Calendar opening on this week (0.37) | Same | – |
| Activity history filters by type, exercise, dates and kind of run (0.38) | Same | Android reads history in pages; iPhone filters summaries already loaded |
| Forms, field errors, date choice, unusual-value questions, page names (0.38) | Same | iPhone uses its own date sheet |
| Coaching notes: shown once, "Not now", "Ask me again" (0.38) | Same | – |
| Strength goals: overview, detail, form, history, programme and Gym Now (0.33) | Same | – |
| Workout blocks: builder, templates, circuits, EMOM, AMRAP, live timers, history (0.34) | Same | – |
| Conditioning in Gym Now, programmes and Progress (0.34) | Same | – |
| HYROX: race, programme, runs and stations, practice, pacing, results and race day (0.35) | Same | – |
| HYROX widget pages (0.35) | Same | iPhone widgets are in the experimental file |
| Mobility routines | Same | – |
| Bouldering: sessions, planned climbs, projects, history, analytics | Same | – |

## Health and the app

| Feature | Status | Difference |
| --- | --- | --- |
| Health import | Same | Health Connect on Android, Apple Health on iPhone |
| Health and recovery trends | Same | Since 0.32. Exercise minutes on iPhone only |
| Adding workouts to the health app | Same | Since 0.32; not yet checked on a real iPhone |
| Home, Plan, Calendar, Progress, milestones, body measurements, shoes | Same | – |
| Setup | Same | One goal form since 0.38. After an edit, Android rebuilds the plan and iPhone offers to in Plan |
| Backup and restore, storage settings, reminders | Same | – |
| Diagnostic report and event history | Same | Each lists only what its system can report |
| Home Screen widget | Partial | Not in the published iPhone file, which is unsigned |
| Updating inside the app | Android only | iPhone apps cannot install themselves |
| Going back | Same | System back on Android, swipe back on iPhone |

## Still to be checked on devices

Installing and updating on real phones, outdoor and locked-screen GPS, Health Connect and Apple Health,
heart-rate straps, spoken cues, battery use, and TalkBack and VoiceOver used by a person.
