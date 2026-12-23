# Widget data contract

Built in 14C.2. Differences: pages are stored ready-worded, and an unreadable old snapshot shows the refresh message until
the app next opens or updates it.

One shared Kotlin builder turns `CoachUiState` into a small snapshot. Android and iPhone only draw it. No widget
calculates training figures, reads the database or uses the network.

## Where each value comes from

| Content | Authority | Note |
| --- | --- | --- |
| Today and next sessions, completed, partial, skipped, rest | `sharedCalendarDays` (as the Calendar) and the current `TrainingWidget.build` | Must agree; test both on the same state |
| Run title, target and pace | Existing `TrainingWidget` wording | Unchanged |
| Headline exercise, sets, reps or time, workout length | Existing `TrainingWidget` strength rules | No weights |
| Eased session | `CoachUiState.adjustments`, not reversed, status not `dormant` | Session values already come from the changed plan |
| Next race | `RaceSeason.next(today)` | Cancelled, completed and past races are excluded by `ahead` |
| Main goal | `RaceSeason.primary(today)` | |
| One chosen race | `RaceSeason.races` by id, only while `isAhead` | Afterwards: "Choose another race", never a silent swap |
| Distance and runs this week | `RecordedWeekAggregation.weekly(…, weeks = 1)` | Counts races and corrections, one per physical run, leaves out implausible distances |
| **Planned distance this week** | **No shared authority exists** | Add one domain function, below |
| Strength sessions planned and done, recent PBs | `StrengthTodaySummary` | |
| Working sets | `StrengthVolume.weekly` → `workingSets()` | Already leaves out warm-ups and drop-set stages |
| Last climb, sends, flashes | `CoachUiState.climbingSessions` | |
| Planned climb | `CoachUiState.plannedClimbs` | |
| Projects and attempts | `ClimbingProjectHistory.summary` | Projects are held by the bouldering screens, not `CoachUiState`; they must be added to it |

**Planned distance rule.** Add up the current plan's runs from Monday to Sunday, leaving out skipped ones. If any run
has no distance (time-based), show "2 of 4 runs" instead of a distance target. During an accepted easing the target
is the eased plan. Never show what is "left", and stop the bar at full. Unplanned runs count as distance, not as a
completed planned run.

## Snapshot version 2

| Part | Fields |
| --- | --- |
| Header | version 2, zone, built-on date |
| Days (8, from today) | date, status, up to 3 items: sport, id, title, figure, detail, state, spoken text |
| Races (up to 10 ahead) | id, name, date, distance, priority |
| Week (this and next Monday) | running and strength: done, planned, unit, sessions, sets; 7 day marks |
| Climbing | last date, sends, detail, next date, up to 2 projects |

- Days to a race are worked out when drawn, from the date, so midnight needs no app data.
- After Sunday, an unopened app shows the new week's plan with nothing done, which is true until a run is recorded.
- Past the eighth day it says "Open Race Day Dreams to refresh".
- Size limit 48 KiB (now 24), checked by a test at the largest realistic state. Unknown or damaged data shows the
  same refresh message.
- Version 1 is still read until the first version 2 is written, so an update never blanks a placed widget.
- Never included: notes, body weight, health readings, locations or venues. Project and race names are.

## When it is rebuilt

`sameEvidence` compares inputs before rebuilding. It must also compare `season`, `climbingSessions`, projects and the
distance unit.

| Event | Already triggers | To add |
| --- | --- | --- |
| Workout finished, deleted or corrected; plan rebuilt; easing accepted or undone; planned climb | Yes | |
| Race added, changed or cancelled; recorded climb; project; units | | Yes |
| Backup restored | Through the state reload | Test it |
| Midnight, date or time-zone change, restart, app update, resize | Yes (Android) | |

## Choices

| What | Where | In backups | Removed |
| --- | --- | --- | --- |
| Standard setup (mode, pages and order, interval, style, colours, light or dark, detail, arrows, race choice) | One versioned value in the existing settings table | Yes, like discipline colours | Restore standard settings |
| iPhone named setups | Same table, copied into the App Group for the widget | Yes | By the person |
| Android per-widget differences | Small preferences file, by widget id | **No** | `onDeleted`; ids no longer placed are also cleared at start |
| Page held by hand, its time, and "keep showing" | Same file; App Group on iPhone | **No** | Midnight, or after 2 hours |
| iPhone choice of setup | The widget's own configuration, kept by iOS | No | By iOS |

- No database, schema or backup-format change. An older app ignores the unknown setting.
- A backup holding a chosen race that no longer exists falls back to asking; it never picks another race.
- Unknown pages or styles from a newer version are ignored; an empty result uses the standard setup.
- Restart and update keep everything. Removing and re-adding a widget starts from the standard setup.
- A widget id means nothing on another phone, so none is ever exported. If Android itself reassigns ids
  (`onRestored`), move the differences to the new ids.

Page rules and their reasons are shared Kotlin, computed from the snapshot when drawn. The snapshot therefore needs no
extra field for the dynamic widget beyond version 2 above.
