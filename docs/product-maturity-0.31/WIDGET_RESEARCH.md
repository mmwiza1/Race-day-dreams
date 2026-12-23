# Widget research (14C.1, 23 December 2026)

Based on published pages and store listings found by search, not on using each app. "No evidence" means none was
found, not that the widget does not exist.

## Other apps

| App | What its widgets show | Source |
| --- | --- | --- |
| Hevy | Weekly streak, routine of the day, quick access, calendar, chosen totals for the last 7 days | [Help](https://help.hevyapp.com/hc/en-us/articles/36956630666647-Hevy-App-Widgets-Explained-Setup-Features-and-How-to-Use-Them) |
| Strava (iPhone) | Weekly distance for a chosen sport; weekly goal progress for subscribers | [Help](https://support.strava.com/pt-BR/articles/15402018-widget-do-ios) |
| Fitbod (iPhone) | Workouts this week against a goal; next workout | [Help](https://help.fitbod.me/hc/en-us/articles/360058341233-iOS-Widget) |
| Strong (iPhone) | Calendar; workouts per week | [Listing](https://apps.apple.com/us/app/id464254577) |
| StrongLifts | Next workout with exercises, sets, reps and weights | [Help](https://support.stronglifts.com/article/186-widget) |
| TrainingPeaks (iPhone) | Fitness, fatigue and form with today's training; large adds tomorrow. Separate tap areas | [Help](https://help.trainingpeaks.com/hc/en-us/articles/32841877166477-TrainingPeaks-iOS-Widget) |
| Nike Run Club (iPhone, 2020 report) | Run level, last run, quick start | [9to5Mac](https://9to5mac.com/2020/12/09/nike-run-club-app-updated-with-home-screen-widgets-for-ios-14) |
| Samsung Health | Steps | [Samsung](https://www.samsung.com/us/support/answer/ANS10001370) |
| Garmin Connect, Runna | No evidence of an official phone widget | — |
| Apple Fitness | No official description of its iPhone widget found. Activity rings may only be used for their [documented purpose](https://developer.apple.com/design/human-interface-guidelines/workouts) | — |

**Lessons**

1. The common useful pair is *what is next* and *how the week is going*. No documented widget here combines running,
   strength and climbing on one day: that is our opening.
2. Several small, single-purpose widgets are the norm, each with at most one choice.
3. Avoid streaks and goal pressure: they conflict with this app's rest and recovery advice.

## Android guidance

- The best tier fills its grid cells edge to edge, has 48 dp targets and resizes across common sizes:
  [quality](https://developer.android.com/docs/quality-guidelines/widget-quality),
  [sizes](https://developer.android.com/design/ui/mobile/guides/widgets/sizing),
  [responsive layouts](https://developer.android.com/develop/ui/views/appwidgets/layouts).
- A choice can be changed later from Android 9, and skipped at first from Android 12:
  [configuration](https://developer.android.com/develop/ui/compose/glance/configuration).
- Android 15 can show generated previews in the picker; older versions need an image:
  [previews](https://developer.android.com/develop/ui/views/appwidgets/previews).
- Timed updates run at most every 30 minutes; updating while the app is awake is preferred:
  [updates](https://developer.android.com/develop/ui/compose/glance/glance-app-widget),
  [advanced widgets](https://developer.android.com/develop/ui/views/appwidgets/advanced).

## Apple guidance

- Small widgets carry one piece of information; 16 pt margins; text 11 pt or larger; never colour alone:
  [widgets](https://developer.apple.com/design/human-interface-guidelines/widgets).
- A frequently viewed widget gets roughly 40–70 refreshes a day:
  [keeping up to date](https://developer.apple.com/documentation/widgetkit/keeping-a-widget-up-to-date).
- Tinted and clear Home Screens remove the background and recolour the content, so a design must still work
  without its colours: [widgets](https://developer.apple.com/design/human-interface-guidelines/widgets),
  [WWDC25](https://developer.apple.com/videos/play/wwdc2025/278/).
- Choices through App Intents need iOS 17: [configurable widgets](https://developer.apple.com/documentation/widgetkit/making-a-configurable-widget).
  The app supports iOS 16.

## Added for the dynamic widget

- Android lets an app list, update and offer its own widgets, and tells it when one is removed:
  [AppWidgetManager](https://developer.android.com/reference/android/appwidget/AppWidgetManager),
  [AppWidgetProvider](https://developer.android.com/reference/android/appwidget/AppWidgetProvider).
- Android cards can be flicked with [collections](https://developer.android.com/develop/ui/views/appwidgets/collections);
  a launcher may advance them itself ([Advanceable](https://developer.android.com/reference/android/widget/Advanceable.html)).
- Inexact alarms can be late, and Doze defers them:
  [alarms](https://developer.android.com/develop/background-work/services/alarms),
  [Doze](https://developer.android.com/training/monitoring-device-state/doze-standby).
- iPhone widgets accept only buttons and toggles, from iOS 17, and a tap always reloads the widget:
  [interactivity](https://developer.apple.com/documentation/widgetkit/adding-interactivity-to-widgets-and-live-activities).
- iPhone stacks use a relative score with a duration; zero means not relevant:
  [Smart Stacks](https://developer.apple.com/documentation/widgetkit/widget-suggestions-in-smart-stacks).
