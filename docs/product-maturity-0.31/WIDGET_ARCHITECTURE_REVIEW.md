# 0.31 widget architecture review

For the 14C redesign. Nothing was redesigned in 14A.

| | Android | iPhone |
| --- | --- | --- |
| Sizes | 2×2 (110×110 dp) and 4×2 (250×110 dp); only width can be changed | Small and medium. No large, Lock Screen or StandBy version |
| Drawing | `RemoteViews` | SwiftUI |
| Data | One shared snapshot, `TrainingWidget.build`: three days, at most two cards a day, 24 KiB | The same file, in an App Group |
| Refresh | When the app's data changes; on install, resize, restart, update, date or time-zone change; one inexact alarm at midnight | When the app writes new data; entries for the next midnights. iOS decides the moment |
| Background work | One worker; never opens the database | None of its own |
| If data is missing or old | "Training unavailable", then rebuilt | "Training unavailable" until the app opens |
| Tapping | Checked again when opened, so an old link cannot open the wrong thing | `racedaydreams://training-widget`, handled once data is loaded |
| Large text | Logo and decoration are hidden first | Dynamic Type |
| Screen readers | One description per card | One label per card |
| Settings | None | None |

## What it can show today

| Content | State |
| --- | --- |
| Run and strength on one day | Yes, two cards |
| Bouldering | Not drawn. A planned climb only stops the day saying "Rest day" |
| Race season | The run's title uses the right race. No race name or countdown |
| Eased or rested session | Follows the changed programme |
| Progress | None |

## Limits for the design

- The two-card limit and the version number are checked when the file is read. New content needs a new
  snapshot version, and both apps must accept the old one until the first refresh.
- `TrainingWidget.sameEvidence` compares only the data shown now. **If a countdown or race name is added, races must be
  added to that comparison**, or the widget will go stale. The same applies to climbs and progress.
- A taller Android widget needs vertical resizing.
- A user's choice of content does not exist yet. Android needs a configuration screen; iPhone needs
  App Intents.
- Android and iPhone are drawn separately. Share the content rules, not the drawing.

## iPhone signing

The widget needs an App Group and a second signed bundle. The published IPA is unsigned and contains
neither, so people who re-sign it get the app without the widget. **The app does not need a paid Apple
membership**, and 14C must keep it so. Whether a free Apple ID can sign this App Group has not been tested.

## Proposed 14C process

1. **Research:** current Android and iOS widget guidance, and how leading training apps use each size.
   Choose one question per widget, for example "What do I do next?".
2. **Content:** the owner picks from: next activity; strength with its main exercise; the hybrid day;
   race countdown; weekly running; weekly strength; training calendar; content chosen by the user.
3. **Alternatives:** at least three real designs per size, drawn by the actual widget code with sample
   data. Light, dark, largest text, empty, rest, and two-activity days.
4. **Owner approval of the pictures.** No production change before it.
5. **Build**, with the snapshot, refresh and link tests extended; then device checks once.
