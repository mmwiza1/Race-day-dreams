# Checks only a phone can do

Nothing here was done in the audit. Make a complete backup first (Settings, Data and storage). If something goes wrong, export diagnostics straight away and note the time.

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

## During normal training

| # | Do | Expect |
|---|---|---|
| 12 | Record an easy run of 20 to 30 minutes with the Watch 7 recording too | Distance within about 2 to 3% |
| 13 | Record a run over 90 minutes with the screen locked | No gaps; note the battery at start and end |
| 14 | Take a call, play music and use another app during a run | Recording carries on |
| 15 | Do a mixed run and station workout | One part at a time; times right after locking the phone |
| 16 | Do a timed block and let the time run out | It asks what you did; it does not add work |
| 17 | Work on a strength goal for three or four weeks | Suggestions feel right; steps up only after complete sets |

## Over weeks

Battery use on training days; reminders arriving each evening; imports still correct after a phone restart and after a Health Connect update; the plan after a missed week.

## iPhone

The published iPhone files are unsigned. Installing them needs a signing identity: a free Apple ID can sign for seven days, but Apple Health and shared widget data may not be
available that way. A paid developer membership is **not** assumed.

Without a paid membership: install, onboarding, plan, one gym workout, a 30-minute locked-screen run, backup and restore, largest text, VoiceOver.
With one: Apple Health permission and import, Lock Screen and Home Screen widgets, updating from an earlier signed build.
