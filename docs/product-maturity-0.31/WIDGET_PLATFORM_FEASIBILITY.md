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

**Owner decision (14C.2):** publish two IPAs from the same commit. The **standard** one has the app only. The
**widget-enabled** one adds the extension and is **experimental**.

| Step | What is known | Proof |
| --- | --- | --- |
| Building and embedding the extension | Ours to do; built on every full CI run | CI |
| Signing on a free account | Apple allows installing on your own iPhone: 10 App IDs and 3 apps per device, and signatures end after 7 days | [Apple](https://developer.apple.com/support/compare-memberships/) |
| App Groups on a free account | **Not confirmed by Apple.** Its [capability table](https://developer.apple.com/help/account/reference/supported-capabilities-ios) could not be read here (the ticks are pictures). Developers report it working | [Apple forum](https://developer.apple.com/forums/thread/834802) |
| Re-signing with AltStore | Its source registers a renamed group for the user's team and writes the new name to `ALTAppGroups` in the app and the extension. `WidgetContract.group` reads it | [Source](https://github.com/altstoreio/AltStore/blob/develop/AltStore/Operations/ResignAppOperation.swift) |
| The widget appearing, updating and using named setups | **Never tested on an iPhone** | Owner |

- The app and the widget use two of the ten App IDs. The standard IPA uses one.
- If the group is missing, the app works normally and the widget says "Open Race Day Dreams to refresh".
- No paid membership is needed to use the app, and nothing here works around Apple's signing.

## Dynamic widget: what each phone allows

| | Android 9+ | iPhone iOS 17+ | iPhone iOS 16 |
| --- | --- | --- | --- |
| Previous and next | Yes | Yes, as buttons | No |
| Rotation | Yes, approximate | Yes, planned ahead | Yes, planned ahead |
| Smart | Yes | Yes | Yes, standard setup only |
| Hold or keep a page | Yes | Yes | No |
| App lists placed widgets | Yes | Read only and reported unreliable | Same |
| App changes one placed widget | Yes | No: the person uses Edit Widget | No |
| App offers to add a widget | Yes, if the launcher agrees | No | No |
| System stacks | Depends on the launcher | Yes; can hint which matters now | Yes |

Links: [AppWidgetManager](https://developer.android.com/reference/android/appwidget/AppWidgetManager),
[Apple interactivity](https://developer.apple.com/documentation/widgetkit/adding-interactivity-to-widgets-and-live-activities),
[WidgetCenter](https://developer.apple.com/documentation/widgetkit/widgetcenter) and
[reports of stale entries](https://developer.apple.com/forums/thread/657559),
[Smart Stacks](https://developer.apple.com/documentation/widgetkit/widget-suggestions-in-smart-stacks).

- **Swiping** is possible on Android with `StackView`, but it changes the approved full-tile layout. **Launcher
  auto-advance** exists, but which launchers honour it is undocumented. Use neither.
- **Smart Stacks:** give today's unfinished training a higher score and finished days zero. It is a hint only.

## Refresh and battery

| | Preferred | Guaranteed |
| --- | --- | --- |
| Training, race, easing, climb, choice or restore changes | At once, from the app | When the app saves it. On iPhone the redraw is a request |
| Arrow tapped | At once | Yes on iPhone; on Android as fast as the app process starts |
| Midnight, time zone | At the change | Android: when the phone is next awake. iPhone: planned entry |
| Rotation | About the chosen time | No. Doze delays it, and that is fine: nobody is looking |

- **Android rotation:** one shared inexact alarm that does not wake the phone, set only while a rotating widget is
  placed. Missed turns are skipped, not caught up. Android's inexact window is
  [at least 10 minutes](https://developer.android.com/develop/background-work/services/alarms).
- **Android hold:** the same alarm ends the 2 hours. Fixed and Smart widgets otherwise need only the midnight one.
- **iPhone rotation:** all of today's turns are in one timeline, so it uses no refresh budget between changes. At 30
  minutes that is up to 48 entries; memory use must be measured.
- No exact alarm, polling, service, network, database read or analytics while drawing. A turn reads the snapshot and
  draws one page. Nothing here has been measured on a phone.

Installation limits above apply unchanged: the dynamic widget is not in the public IPA either.
