# Widget feasibility (14C.1)

## By widget

| | Today | Race countdown | This week | Week plan | Bouldering |
| --- | --- | --- | --- | --- | --- |
| Data available | Yes | Yes | Planned distance needs one function | Yes | Projects must join `CoachUiState` |
| Shared change | Third item, done state | Race list | Week figures | Day marks | Climb summary |
| Android change | New drawing | New widget | New widget | New widget, vertical resize | New widget |
| Apple change | New drawing | New widget | New widget | New widget, large | New widget |
| Choice | Sport | Race | Running or strength | None | None |
| Taps | Each session block; elsewhere Home | Race | Running progress or strength analytics | Each listed session; elsewhere Calendar | Projects; elsewhere Bouldering |
| Refresh | Data, midnight | Data, midnight | Data, Monday | Data, midnight | Data |
| Complexity | Medium | Small | Medium | Large | Medium |

## Android

- **Stay with `RemoteViews`.** Every preview uses only views it accepts, so the designs are buildable. Glance would add
  a dependency and its own background worker for no visible gain.
- Android 12+: supply a layout per size. Android 9–11: draw for the size the launcher reports, as now.
- The previews find the right fitting step by laying the widget out. Production does the same once per size when it
  redraws, in the app process. Measure this on the slow emulator before accepting it.
- Keep the class names `SmallTrainingWidget` and `MediumTrainingWidget`: renaming removes placed widgets.
- Picker: real preview layouts on Android 12+, images before that.
- **Battery:** no polling, no exact alarm, no wake-up; one inexact midnight refresh, as today. Phones that restrict
  background work can delay it, so a widget may be late until the app opens. Never describe widgets as live.

## Links

Links carry only an id and are checked against current data before opening. No tap starts, finishes or deletes
anything.

| Tap | Android route | iPhone |
| --- | --- | --- |
| Planned run | `workout/{id}` | Reminder route, as now |
| Strength session | `gym/session/{id}` | Calendar at that session, as now |
| Race | `races` | `Races` |
| Weekly running | `progress` | `Progress` |
| Weekly strength | `strength/analytics` | `StrengthAnalytics` |
| Week plan | `calendar`; opening at a date needs an argument | `Calendar` |
| Climbing, project | `bouldering`, `bouldering/project/{id}` | `Bouldering`, `ClimbingProject` |

Day columns in the week strip are about 43 dp wide, under the 48 dp target. They are not separate taps; the whole
strip opens the Calendar.

## iPhone

- The app supports iOS 16, but choices need iOS 17. Use fixed defaults on 16 and choices on 17+.
- Small widgets allow one tap target; medium and large allow several.
- `ViewThatFits` gives the same drop-then-shrink fitting. Give tinted and clear screens their own treatment: sport
  icon and words must carry the meaning.
- No Swift was written or compiled here. All of this first builds in 14E.

### Which installs can have the widget

| Install | App | Widget |
| --- | --- | --- |
| Published unsigned IPA | Works after the user signs it | **Left out**, as now |
| Free Apple account, built in Xcode | Works; 7-day signature | **Possible, unproven.** Sources say App Groups work with a free team, but the fixed group name must become unique to that team |
| Free account through a re-signing tool | Works | **Do not promise.** The tool must also sign the extension and rewrite the group name in both parts; it uses another App ID from a limited weekly allowance |
| Paid, correctly provisioned | Works | Supported design; still needs a real iPhone test |

Sources: [Apple forum on App Groups with a free team](https://developer.apple.com/forums/thread/834802),
[AltStore on App ID limits](https://faq.altstore.io/altstore-classic/app-ids),
[Expo on free accounts](https://expo.dev/blog/apple-developer-program-explained-free-vs-paid). Apple's own capability
table could not be read here, so confirm it before relying on this.

**Recommendation:** the public IPA stays widget-free, so nobody needs a paid account. `RDD_WIDGETS_ENABLED=YES` stays
the opt-in for people who build it themselves; add a setting for their own group name. A second public "widget" IPA
is not worth making: it would fail for most people who re-sign it.
