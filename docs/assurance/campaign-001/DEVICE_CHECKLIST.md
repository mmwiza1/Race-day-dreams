# Checks only a phone can do

For the newest published version, now 0.43.0-test1 / 61. What each line closes: [outstanding](../OUTSTANDING.md). **Before you start:** make a complete backup (Settings, Data and storage) and keep it outside the app. If something goes wrong, export diagnostics straight away and note the time.
**Checks marked ⚠ delete or replace data.** Do them with throwaway data where you can: a second phone, or a phone where the app holds nothing you want to keep. If you must use your own, first make the complete backup, copy it off the phone, and look at the number of workouts and runs in it.
Do not post pictures or diagnostics with your own health data in this public repository.

**Tell me for each line:** worked, did not work, or not tried; phone and system version; and what the last column asks for. Order: most valuable first.

## The owner's Android phone and watch

### A. At home, about half an hour

| # | Do | Expect | Keep |
| ---: | --- | --- | --- |
| A1 | Install the newest version over the version you have | Same workouts, runs, plan and settings | Version before and after, the number of workouts before and after |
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

### B. In the gym

| # | Do | Expect | Keep |
| ---: | --- | --- | --- |
| B1 | A whole workout from Gym Now; lock the phone between sets | Nothing lost, timers on time | |
| B2 | Close the app halfway, open it again | It offers the workout with your sets | |
| B3 | A timed block; let the time run out | It asks what you did and adds nothing itself | |
| B4 | HYROX, Practice, Review this workout | The first press works (repaired since 0.35) | |
| B5 | Log one old workout from a photograph | Every line fits. **Compare the crooked list with your picture (C1-13)** | What you could not write down, and the minutes it took |

### C. Outdoors

| # | Do | Expect | Keep |
| ---: | --- | --- | --- |
| C1 | An easy run of 20 to 30 minutes, the watch recording too | Distance within 2 % | Both distances |
| C2 | More than 90 minutes with the screen locked | No gaps in the route | Battery at start and end; picture of the route |
| C3 | Music, a call and another app during a run | Recording carries on | |
| C4 | Pause for five minutes, then go on | The pause adds no distance | |
| C5 | A mixed run and station workout | One part at a time; times right after unlocking | |
| C6 | **Power saving on from the start:** 30 minutes, screen locked, the watch recording too | A warning before the start. Distance within 2 %, at most 3 %, or the run says that parts are missing. Never invented distance | Both distances; battery at start and end; diagnostics |
| C7 | **Power saving switched on halfway,** screen locked | The same | The same, and the time you switched it on |
| C8 | Battery use of the app left at "Optimised", power saving off, 30 minutes | As a normal run | Both distances |

**Best on a measured course,** such as a track; the watch is a second comparison. Repeat them, and note every run. C1, C2 and C6 to C8 are [required before any public release](../OUTSTANDING.md#before-any-public-release).

### D. Over weeks

| # | Watch | Expect |
| ---: | --- | --- |
| D1 | Battery on training days; evening reminders | Little extra use; one reminder each evening |
| D2 | Imports after a restart and after a Health Connect update | Correct, no doubles |
| D3 | A strength goal for three or four weeks | Steps up only after complete sets |
| D4 | The plan after a missed week | An easier return, offered and not forced |

### D2. Gym workouts from the watch

New in 0.42, about ten minutes at home after a normal gym session. Samsung Health must be allowed to write to Health Connect (Samsung Health, Settings, Health Connect).

| # | Do | Expect | Keep |
| ---: | --- | --- | --- |
| G1 | Record a gym session on the Galaxy Watch, for example "Weight machines" or "Circuit training" | The watch saves it | The name of the kind you chose |
| G2 | Open Samsung Health on the phone and wait until the session is there | Same length | |
| G3 | In the app: Settings, Health and recovery, Gym workouts, turn on, allow | The session appears once. If not, wait five minutes and import again | Picture; **diagnostics if it does not appear** |
| G4 | Open it. Look at length, heart rate and calories | Same as in Samsung Health. What is missing is left out, never 0 | What is missing |
| G5 | Add the exercises with sets, repetitions and weight. Close the app halfway once | The form carries on where you were | |
| G6 | Link it to the planned workout, if there is one | Linked. The planned exercises are not marked as done | |
| G7 | Import again | Still one workout, with your sets | |
| G8 | Look at the exercise in Progress | Sets and a new best where there is one | |
| G9 | Close the app completely, open it again; the next day once more | Everything is still there | |
| G10 | Finish a workout inside the app while the watch records too | A question whether both are the same, not two workouts | Picture of the question |

## Timers of 0.41, on Android and on iPhone

| # | Do | Expect | Keep |
| --- | --- | --- | --- |
| T1 | Get ready 10 seconds, then a 40-second exercise, screen on, sound and vibration chosen | One signal at "Go" and one at the end | Any missing or double signal |
| T2 | Rest of 2 minutes with alerts on, phone locked | An alert at the end | Seconds late |
| T3 | Stopwatch, lock the phone for a minute, return, stop | The minute is counted | Difference from a watch |
| T4 | A call or music during T2 | Music goes on; the time stays right | What stopped, if anything did |
| T5 | A block with 40 seconds of work and 20 of rest, sound, vibration and the last three seconds chosen, screen on | A signal at every change, one alert at the end of the block | A change without a signal |
| T6 | The same block with the phone locked | iPhone: an alert at each change (up to 30). Android: one alert at the end of the block | Seconds late |
| T7 | Set-up time between two blocks, screen locked | It waits for you and starts nothing by itself | |

## Friends with an iPhone

The published iPhone files are **unsigned**. An iPhone opens them only after someone signs them. A free Apple Account can sign for seven days; Apple Health and widgets that read the app's data may not work that way. A
paid developer membership is not assumed. If signing does not work, note where it stopped: that is useful too.

| # | Do | Expect | Keep |
| ---: | --- | --- | --- |
| I1 | Install and open | First page, no crash | iPhone model, iOS version |
| I2 | First set-up with a race | A plan | The word or page that was unclear |
| I3 | One gym workout with the phone locked between sets | Nothing lost; timers sound on time | Late by how many seconds |
| I4 | A 30-minute run, screen locked, with music | No gaps | Distance against a watch or a known route; battery at start and end |
| I5 | During a run, go to another app and back, ten times | The page stays alive (REL-03) | Which time it stopped, if it did |
| I6 ⚠ | With invented data: make a backup, delete the app, install, restore the **whole history** through the Files window | Everything returns. **This closes the one journey the campaign could not finish on iPhone** | Runs, workouts and climbs before and after |
| I7 | Largest text; then VoiceOver through one workout | Readable; every button has a name. **Then let VoiceOver read a whole generated running plan while scrolling, ten times: the app must stay open (C1-34)** | Page and button that fail; how many of the ten times it closed |
| I8 | With a paid membership only: Apple Health, Home and Lock Screen widgets, an update over an older signed copy | Import once, no doubles; widget follows; data kept | |
| I9 | **Low Power Mode on from the start:** 30 minutes, screen locked | Distance within 2 %, at most 3 %, or the run says that parts are missing | Distance against a watch or known route; battery at start and end |
| I10 | **Low Power Mode switched on halfway;** and one run of more than 90 minutes in normal mode | As I9, and no gaps. Normal mode: within 2 % | The same |

## What does not need a phone

These were done in emulators and simulators and need not be repeated by hand: every page in light, dark, large text and on a small screen; wrong input; backup and restore (on iPhone only a small file was restored on screen); signed updates on Android; time zones; interrupted
saving; low storage. Their results are in [25B](25B-ANDROID.md), [25C](25C-IPHONE.md) and [25G](25G-DATA.md).
