# Checkpoint 20I: completion matrix

Made by `scripts/audit/completion.py`. Every row is in [data/completion-20i.csv](data/completion-20i.csv). The result of 20A to 20H is kept unchanged in [data/coverage-original-20h.json](data/coverage-original-20h.json).

## Screens and surfaces

| | Android | iPhone |
| --- | ---: | ---: |
| In scope | 144 | 141 |
| Before 20I: interactively verified | 39 | 0 |
| Before 20I: source inspected only | 74 | 115 |
| Before 20I: verified using applicable prior evidence | 31 | 26 |
| 20I: already used by hand before 20I | 5 | 0 |
| 20I: automated native ui interaction with visual evidence | 85 | 65 |
| 20I: outstanding | 54 | 76 |

## Journeys

| | Android | iPhone |
| --- | ---: | ---: |
| In scope | 28 | 28 |
| Before 20I: automatically verified against production architecture | 6 | 0 |
| Before 20I: blocked by environment or device limitations | 1 | 0 |
| Before 20I: interactively verified | 6 | 0 |
| Before 20I: partially verified | 5 | 0 |
| Before 20I: source inspected only | 0 | 22 |
| Before 20I: verified using applicable prior evidence | 10 | 6 |
| 20I: already used by hand before 20I | 6 | 0 |
| 20I: outstanding | 22 | 28 |

## App states

| | Android | iPhone |
| --- | ---: | ---: |
| In scope | 19 | 19 |
| 20I: outstanding | 19 | 19 |

## Not finished, Android (95)

| ID | What | 20I | Why |
| --- | --- | --- | --- |
| S013 | Preview plan change | Outstanding | Not started |
| S022 | Rebuild remaining programme | Outstanding | Not started |
| S024 | Choose recorded run | Outstanding | Not started |
| S042 | Rebuild for the season | Outstanding | Not started |
| S043 | Remove race | Outstanding | Not started |
| S051 | HYROX: Result | Outstanding | Not started |
| S061 | Run Now: step editor | Outstanding | Not started |
| S063 | Location permission notice | Outstanding | Not started |
| S064 | Record a run: live | Outstanding | Not started |
| S065 | Finish this run | Outstanding | Not started |
| S066 | Discard this run | Outstanding | Not started |
| S067 | Interrupted recording | Outstanding | Not started |
| S068 | Treadmill or manual run | Outstanding | Not started |
| S069 | How did it feel | Outstanding | Not started |
| S070 | Race run | Outstanding | Not started |
| S081 | Correct distance or time | Outstanding | Not started |
| S082 | Delete this run | Outstanding | Not started |
| S086 | Workout and run history | Outstanding | Not started |
| S094 | Shoes | Outstanding | Not started |
| S115 | Live timed block | Outstanding | Not started |
| S116 | End block and round editing | Outstanding | Not started |
| S117 | Runs and stations, one part at a time | Outstanding | Not started |
| S119 | Finish early | Outstanding | Not started |
| S120 | Discard unfinished workout | Outstanding | Not started |
| S121 | Workout summary | Outstanding | Not started |
| S122 | Write failed: reload | Outstanding | Not started |
| S123 | Plate calculator | Outstanding | Not started |
| S125 | Build a workout: blocks | Outstanding | Not started |
| S127 | Saved templates | Outstanding | Not started |
| S131 | Past workout: conditioning block | Outstanding | Not started |
| S132 | Past workout: guard dialogs | Outstanding | Not started |
| S133 | Strength workout detail | Outstanding | Not started |
| S134 | Strength workout list | Outstanding | Not started |
| S143 | Swap, progression and history of an exercise | Outstanding | Not started |
| S146 | Planned strength session | Outstanding | Not started |
| S147 | Move or skip a session | Outstanding | Not started |
| S148 | Keep as extra workout | Outstanding | Not started |
| S155 | Strength goal form | Outstanding | Not started |
| S156 | Delete goal | Outstanding | Not started |
| S165 | Exclude an exercise | Outstanding | Not started |
| S166 | Routines | Outstanding | Not started |
| S167 | Routine | Outstanding | Not started |
| S174 | Bouldering detail | Outstanding | Not started |
| S175 | Bouldering history | Outstanding | Not started |
| S199 | Storage and recording detail | Outstanding | Not started |
| S203 | Widget set-up with preview | Outstanding | Not started |
| S204 | Widget set-up from the launcher | Outstanding | Not started |
| S210 | Widget: Stride | Outstanding | Not started |
| S211 | Widget: Clear | Outstanding | Not started |
| S212 | Widget: Agenda | Outstanding | Not started |
| S220 | Health permission rationale | Outstanding | Not started |
| S221 | Recording notification | Outstanding | Not started |
| S222 | Rest and reminder notifications | Outstanding | Not started |
| S223 | Old main activity | Outstanding | Not started |
| J02 | New strength athlete starts without running questions | Outstanding | Not started |
| J03 | New climber records a first session | Outstanding | Not started |
| J05 | Record a GPS run and review it | Outstanding | Not started |
| J06 | Log a treadmill run | Outstanding | Not started |
| J07 | Gym Now: design, start, finish, see it in Progress | Outstanding | Not started |
| J08 | Build a timed workout, do it, reuse it | Outstanding | Not started |
| J09 | Log a past workout, edit it, delete it | Outstanding | Not started |
| J11 | Set a strength goal and see it change the programme | Outstanding | Not started |
| J13 | HYROX preparation from set-up to pacing | Outstanding | Not started |
| J14 | HYROX result | Outstanding | Not started |
| J15 | Check in when tired and accept a change | Outstanding | Not started |
| J17 | Find an exercise and learn it | Outstanding | Not started |
| J18 | Bouldering session with a project | Outstanding | Not started |
| J19 | Move and skip sessions | Outstanding | Not started |
| J20 | Interrupted workout is recovered | Outstanding | Not started |
| J22 | Widget is set up and matches the app | Outstanding | Not started |
| J23 | Update from the previous version | Outstanding | Not started |
| J24 | Health data connected, denied and revoked | Outstanding | Not started |
| J25 | Returning after a break | Outstanding | Not started |
| J26 | Large text and small screen | Outstanding | Not started |
| J27 | Diagnostics exported and reviewed | Outstanding | Not started |
| J28 | Season of several years stays usable | Outstanding | Not started |
| T01 | Empty | Outstanding | Not started |
| T02 | Sparse history | Outstanding | Not started |
| T03 | Populated | Outstanding | Not started |
| T04 | Extensive history | Outstanding | Not started |
| T05 | Loading | Outstanding | Not started |
| T06 | Error | Outstanding | Not started |
| T07 | Invalid input | Outstanding | Not started |
| T08 | Missing permission | Outstanding | Not started |
| T09 | Active workout | Outstanding | Not started |
| T10 | Interrupted workout | Outstanding | Not started |
| T11 | Partial workout | Outstanding | Not started |
| T12 | Completed workout | Outstanding | Not started |
| T13 | Several goals | Outstanding | Not started |
| T14 | Archived goals | Outstanding | Not started |
| T15 | Fatigue adjustment | Outstanding | Not started |
| T16 | Light | Outstanding | Not started |
| T17 | Dark | Outstanding | Not started |
| T18 | Large text | Outstanding | Not started |
| T19 | Small screen | Outstanding | Not started |

## Not finished, iPhone (123)

| ID | What | 20I | Why |
| --- | --- | --- | --- |
| S003 | Baseline: fill gaps | Outstanding | Not started |
| S004 | Baseline: optional assessment | Outstanding | Not started |
| S006 | Goal setup 2: approach | Outstanding | Not started |
| S007 | Goal setup 3: week | Outstanding | Not started |
| S008 | Goal setup 4: review and verdict | Outstanding | Not started |
| S009 | Date picker | Outstanding | Not started |
| S013 | Preview plan change | Outstanding | Not started |
| S022 | Rebuild remaining programme | Outstanding | Not started |
| S023 | Planned workout | Outstanding | Not started |
| S024 | Choose recorded run | Outstanding | Not started |
| S033 | Calendar: day details | Outstanding | Not started |
| S040 | Races (season) | Outstanding | Not started |
| S042 | Rebuild for the season | Outstanding | Not started |
| S043 | Remove race | Outstanding | Not started |
| S048 | HYROX: Pacing | Outstanding | Not started |
| S049 | HYROX: Practice | Outstanding | Not started |
| S050 | HYROX: Race day | Outstanding | Not started |
| S051 | HYROX: Result | Outstanding | Not started |
| S063 | Location permission notice | Outstanding | Not started |
| S066 | Discard this run | Outstanding | Not started |
| S068 | Treadmill or manual run | Outstanding | Not started |
| S070 | Race run | Outstanding | Not started |
| S081 | Correct distance or time | Outstanding | Not started |
| S082 | Delete this run | Outstanding | Not started |
| S083 | Assign a shoe | Outstanding | Not started |
| S085 | Link run to plan | Outstanding | Not started |
| S086 | Workout and run history | Outstanding | Not started |
| S093 | Recorded milestones | Outstanding | Not started |
| S100 | Weight | Outstanding | Not started |
| S101 | Height and healthy-range settings | Outstanding | Not started |
| S102 | Health | Outstanding | Not started |
| S103 | Health measure detail | Outstanding | Not started |
| S112 | Gym Now: preview | Outstanding | Not started |
| S113 | Replace an exercise | Outstanding | Not started |
| S115 | Live timed block | Outstanding | Not started |
| S116 | End block and round editing | Outstanding | Not started |
| S117 | Runs and stations, one part at a time | Outstanding | Not started |
| S119 | Finish early | Outstanding | Not started |
| S120 | Discard unfinished workout | Outstanding | Not started |
| S121 | Workout summary | Outstanding | Not started |
| S122 | Write failed: reload | Outstanding | Not started |
| S123 | Plate calculator | Outstanding | Not started |
| S125 | Build a workout: blocks | Outstanding | Not started |
| S127 | Saved templates | Outstanding | Not started |
| S131 | Past workout: conditioning block | Outstanding | Not started |
| S132 | Past workout: guard dialogs | Outstanding | Not started |
| S133 | Strength workout detail | Outstanding | Not started |
| S134 | Strength workout list | Outstanding | Not started |
| S143 | Swap, progression and history of an exercise | Outstanding | Not started |
| S146 | Planned strength session | Outstanding | Not started |
| S147 | Move or skip a session | Outstanding | Not started |
| S148 | Keep as extra workout | Outstanding | Not started |
| S150 | Strength progress | Outstanding | Not started |
| S154 | Strength goal detail | Outstanding | Not started |
| S155 | Strength goal form | Outstanding | Not started |
| S156 | Delete goal | Outstanding | Not started |
| S164 | Exercise: Progress | Outstanding | Not started |
| S165 | Exclude an exercise | Outstanding | Not started |
| S167 | Routine | Outstanding | Not started |
| S171 | Bouldering session | Outstanding | Not started |
| S172 | Add or edit problem | Outstanding | Not started |
| S173 | Bouldering review | Outstanding | Not started |
| S174 | Bouldering detail | Outstanding | Not started |
| S175 | Bouldering history | Outstanding | Not started |
| S179 | Plan a climbing day | Outstanding | Not started |
| S191 | Settings: training | Outstanding | Not started |
| S193 | Settings: reminders | Outstanding | Not started |
| S197 | Restore confirmation and result | Outstanding | Not started |
| S199 | Storage and recording detail | Outstanding | Not started |
| S200 | Delete local data | Outstanding | Not started |
| S204 | Widget set-up from the launcher | Outstanding | Not started |
| S210 | Widget: Stride | Outstanding | Not started |
| S211 | Widget: Clear | Outstanding | Not started |
| S212 | Widget: Agenda | Outstanding | Not started |
| S213 | Lock Screen widget | Outstanding | Not started |
| S222 | Rest and reminder notifications | Outstanding | Not started |
| J01 | New runner sets up and gets a plan | Outstanding | Not started |
| J02 | New strength athlete starts without running questions | Outstanding | Not started |
| J03 | New climber records a first session | Outstanding | Not started |
| J04 | Hybrid athlete restores a history and builds a plan | Outstanding | Not started |
| J05 | Record a GPS run and review it | Outstanding | Not started |
| J06 | Log a treadmill run | Outstanding | Not started |
| J07 | Gym Now: design, start, finish, see it in Progress | Outstanding | Not started |
| J08 | Build a timed workout, do it, reuse it | Outstanding | Not started |
| J09 | Log a past workout, edit it, delete it | Outstanding | Not started |
| J10 | Create a strength programme and activate it | Outstanding | Not started |
| J11 | Set a strength goal and see it change the programme | Outstanding | Not started |
| J12 | Enter three half marathons and a HYROX | Outstanding | Not started |
| J13 | HYROX preparation from set-up to pacing | Outstanding | Not started |
| J14 | HYROX result | Outstanding | Not started |
| J15 | Check in when tired and accept a change | Outstanding | Not started |
| J16 | Weekly review | Outstanding | Not started |
| J17 | Find an exercise and learn it | Outstanding | Not started |
| J18 | Bouldering session with a project | Outstanding | Not started |
| J19 | Move and skip sessions | Outstanding | Not started |
| J20 | Interrupted workout is recovered | Outstanding | Not started |
| J21 | Back up, erase, restore | Outstanding | Not started |
| J22 | Widget is set up and matches the app | Outstanding | Not started |
| J23 | Update from the previous version | Outstanding | Not started |
| J24 | Health data connected, denied and revoked | Outstanding | Not started |
| J25 | Returning after a break | Outstanding | Not started |
| J26 | Large text and small screen | Outstanding | Not started |
| J27 | Diagnostics exported and reviewed | Outstanding | Not started |
| J28 | Season of several years stays usable | Outstanding | Not started |
| T01 | Empty | Outstanding | Not started |
| T02 | Sparse history | Outstanding | Not started |
| T03 | Populated | Outstanding | Not started |
| T04 | Extensive history | Outstanding | Not started |
| T05 | Loading | Outstanding | Not started |
| T06 | Error | Outstanding | Not started |
| T07 | Invalid input | Outstanding | Not started |
| T08 | Missing permission | Outstanding | Not started |
| T09 | Active workout | Outstanding | Not started |
| T10 | Interrupted workout | Outstanding | Not started |
| T11 | Partial workout | Outstanding | Not started |
| T12 | Completed workout | Outstanding | Not started |
| T13 | Several goals | Outstanding | Not started |
| T14 | Archived goals | Outstanding | Not started |
| T15 | Fatigue adjustment | Outstanding | Not started |
| T16 | Light | Outstanding | Not started |
| T17 | Dark | Outstanding | Not started |
| T18 | Large text | Outstanding | Not started |
| T19 | Small screen | Outstanding | Not started |
