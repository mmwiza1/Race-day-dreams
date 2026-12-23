# Widgets as built (14C.2)

The approved Stride, Clear and Agenda designs, unchanged. This replaces the proposals in `WIDGET_IMPLEMENTATION_PLAN.md`.

## Widgets

| Widget | Shows | Android sizes | iPhone sizes |
| --- | --- | --- | --- |
| Training (dynamic) | Several pages: smart, in turn, or one | Any | Small, medium, large |
| Today | Today's sessions, what is done, what comes next | Any | Small, medium, large |
| Race countdown | Days to the main goal, next race or one chosen race | Any | Small, medium, large |
| This week | Running distance or strength sessions against the plan | Any | Small, medium, large |
| Week plan | Every session, Monday to Sunday | Wide | Medium, large |
| Bouldering | Last climb, next climb, open projects | Any | Small, medium, large |

Widgets placed before 0.31 stay where they are and show Today: `SmallTrainingWidget`, `MediumTrainingWidget` and the
iPhone kind `RaceDayDreamsTraining` keep their names.

## How it fits together

1. `WidgetSnapshot.build` (shared) turns `CoachUiState` into eight days of ready-worded pages. It calculates nothing
   new: every figure comes from the same source as Home, Calendar and analytics (`WIDGET_DATA_CONTRACT.md`).
   Planned weekly distance has one new domain function, `PlannedRunningWeek`.
2. `WidgetRules` chooses the page. Order in Smart: race day; the next unfinished session; a race that is close; the
   week's progress; the first page. A page chosen by arrow stays two hours or until midnight.
3. Android draws `RemoteViews` (`app/.../widgets`). iPhone draws SwiftUI (`iosApp/TrainingWidget`).

**A race is "close"** 14 days before the main goal or an A race, 7 before a B race and 2 before a C race
(`WidgetRules.MAIN_RACE_DAYS` and its neighbours). This is a product choice, not a scientific finding.

**Two copies of the rules.** The iPhone extension cannot load the shared Kotlin framework, so `WidgetRules.swift` repeats
the rules. `iosApp/UITests/widget-snapshot-v2.json` holds a snapshot and 116 cases with the page, order, reason and
spoken text. `WidgetSharedCasesTest` (Kotlin) fails if the shared rules change without it; `TrainingWidgetTests` (Swift)
fails if Swift disagrees. After an intended change, run the Kotlin test with `UPDATE_WIDGET_CASES=1` and review the file.

## Refresh and battery

Widgets are redrawn when training data changes. Android sets one inexact alarm that never wakes the phone, for the
earliest of midnight, the next turn or the end of a held page. iPhone prepares its changes in advance. There is no
polling, network use, exact alarm or background service. A sleeping phone may turn a page late.

## Safety

Widgets only open screens or change their own page. They cannot start, finish, change or delete training.
Notes, body weight, health readings and locations are never in the snapshot.

## Accessibility

- Text that does not fit loses its secondary lines first, then shrinks. The spoken description is always complete.
- **Words grow with the phone's text setting** where they fit, up to 28 dp (0.31.1). Large numbers stop near 1.1 to 1.35
  times. At 200% nothing is cut off, but a widget cannot scroll, so this is not full 200% scaling everywhere.
- Arrows are 48 dp (48 points on iPhone) and say which page they lead from. Status always has a word or shape as well
  as colour.

## Checked, and not checked

| Check | Result |
| --- | --- |
| Shared rules, setups, snapshot, contrast, backup and restore | Pass |
| Every Android page, three styles, light and dark, normal and 200% text, off-device | Nothing cut off; the normal-text sheets match; the large-text sheets were renewed in 0.31.1 |
| Android emulator tests (`TrainingWidgetIntegrationTest`) | Pass on Android 9, 15 and 16. The first run found that Android 9 to 11 refuse a text setting the widgets used; fixed |
| Swift rules, dates, colours and wording, compiled with Swift 6.0 on Linux | 116 of 116 cases agree |
| SwiftUI and WidgetKit code | Built by Xcode for iPhone and the simulator; both iPhone files packaged and checked. Never run on an iPhone |
| iPhone Kotlin | Compiled for the simulator with Kotlin/Native on Linux; not linked |
| A real phone's home screen, launcher fonts, TalkBack, VoiceOver, midnight and battery behaviour | **Not done; needs the owner** |
