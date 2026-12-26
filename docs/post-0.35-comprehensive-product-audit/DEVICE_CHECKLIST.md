# Checks only a phone can do

Nothing here could be done in the audit, also not in 20I: emulators and simulators have no real GPS, battery, health data or screen reader. Make a complete backup first (Settings, Data and storage). If something goes wrong, export diagnostics straight away and note the time.

## Galaxy S24 and Watch 7: short checks, at home

| # | Do | Expect |
|---|---|---|
| 1 | Install 0.35.0-test1 over the version you have | Same workouts, runs, plan and settings; no sign-in or reset |
| 2 | Settings, Health: allow runs only, then import (USER-BUG-001) | Your recent runs, once each. If none appear, export diagnostics |
| 3 | Import again | No duplicates |
| 4 | Take the permission away in Health Connect, open the app, allow it again | Clear message, no crash, old data still there |
| 5 | Check that Samsung Health shares sleep, heart rate and weight with Health Connect, then open Progress, Health | Figures match Samsung Health |
| 6 | Finish a short gym workout and look in Health Connect | One workout; correcting or deleting it in the app changes it there |
| 7 | Start a rest timer, lock the screen | Sound and vibration on time |
| 8 | Add each kind of widget; change its style; finish a workout | Widget follows the app |
| 9 | Set the phone's text to the largest size; open the five tabs and a workout | Everything can be read and reached |
| 10 | Turn on TalkBack; start, log one set and finish a workout; read a chart | Sensible order, every button named, timer end announced |
| 11 | Export a complete backup, then look at Choose backup to restore, and cancel | File saved; nothing changed |

## A gym session

| # | Do | Expect |
|---|---|---|
| 12 | Start a workout from Gym now, log every set, lock the phone between sets | Nothing lost; rest timer on time |
| 13 | Close the app halfway, then open it | Home offers the workout with your sets |
| 14 | Do a timed block and let the time run out | It asks what you did; it does not add work |
| 15 | From HYROX, open Practice and press "Review this workout" | Android: a second press may be needed (FUNC-04) |
| 16 | Finish, then open the workout from Strength | All sets there, bests right |

## An outdoor run

| # | Do | Expect |
|---|---|---|
| 17 | Record an easy run of 20 to 30 minutes with the Watch 7 recording too | Distance within about 2 to 3% |
| 18 | Record a run over 90 minutes with the screen locked | No gaps; note the battery at start and end |
| 19 | Take a call, play music and use another app during a run | Recording carries on |
| 20 | Do a mixed run and station workout | One part at a time; times right after locking the phone |

## Over weeks

| # | Watch | Expect |
|---|---|---|
| 21 | Battery on training days; evening reminders | Little extra use; one reminder each evening |
| 22 | Imports after a phone restart and after a Health Connect update | Still correct, no duplicates |
| 23 | A strength goal for three or four weeks | Steps up only after complete sets |
| 24 | The plan after a missed week | An easier return, offered and not forced |

## iPhone

The published iPhone files are unsigned. Installing them needs a signing identity: a free Apple ID can sign for seven days, but Apple Health and shared widget data may not be
available that way. A paid developer membership is **not** assumed.

Without a paid membership: install, onboarding, plan, one gym workout, a 30-minute locked-screen run, backup and restore, largest text, VoiceOver.
With one: Apple Health permission and import, Lock Screen and Home Screen widgets, updating from an earlier signed build.

Look first at the pages the simulator showed to be broken, so you do not lose time on them: Settings, Widgets (FUNC-05), HYROX practice (FUNC-04) and race set-up on first start (UX-08).
