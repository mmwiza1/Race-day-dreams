# Dynamic widget and Settings → Widgets (14C.1 supplement)

A proposal, not built. The dynamic widget is a frame around the approved layouts. Those layouts, their colours and the
baseline sheets at commit `6a426887e` are unchanged: all 20 still draw identically with the extended preview tool.

## See it

| Shows | Sheets |
| --- | --- |
| One widget on different pages, small, medium and large | Stride [light](widget-previews/dynamic/dynamic-2-stride-light.png), [dark](widget-previews/dynamic/dynamic-2-stride-dark.png); Clear [light](widget-previews/dynamic/dynamic-1-clear-light.png), [dark](widget-previews/dynamic/dynamic-1-clear-dark.png); Agenda [light](widget-previews/dynamic/dynamic-3-agenda-light.png), [dark](widget-previews/dynamic/dynamic-3-agenda-dark.png) |
| Modes | [fixed](widget-previews/dynamic/mode-fixed.png), [rotating](widget-previews/dynamic/mode-rotating.png), [smart](widget-previews/dynamic/mode-smart.png) |
| Style, detail and arrows | [styles](widget-previews/dynamic/styles.png), [options](widget-previews/dynamic/options.png) |
| Large text and other sizes | [200% text](widget-previews/dynamic/dynamic-large-text.png), [smallest cells and iPhone sizes](widget-previews/dynamic/dynamic-other-sizes.png) |
| Settings → Widgets | [main path](widget-previews/dynamic/settings-overview.png), [modes, an invalid choice, race](widget-previews/dynamic/settings-modes.png), [dark, large text, iPhone](widget-previews/dynamic/settings-variants.png) |

Widget pictures are Android's own views drawn off-device. Settings pictures are HTML concepts. Neither is a screenshot
of the app.

## Modes

| | Fixed | Rotating | Smart (standard) |
| --- | --- | --- | --- |
| Pages | Exactly one | Two or more, in the person's order | Two or more; order breaks ties |
| Changes | Never | About every 30 minutes, 1 hour or 2 hours | Only when training or the date changes |
| Arrows | None | Optional | Optional |
| Good for | A race countdown | People who like to browse | Most people |

- **15 minutes is not offered.** It costs more redraws than people look at a Home Screen, and neither phone promises it.
- **"Only when training changes"** is what Smart does, so it is not a second rotation setting.
- The dedicated widgets (Today, Race countdown, This week, Week plan, Bouldering) stay, and are the same frame in
  Fixed mode. All five are in the first release.

## Pages

Today (one or several sports, partly done, eased, rest day and what comes next), next run, next strength session, next
climb, running this week, strength this week, race countdown, bouldering progress and projects, week plan.

A page with nothing true to show is skipped: no race ahead, no planned climb, a sport not in use. The week plan needs
medium or large. If every page is skipped, the widget says "Nothing scheduled" and opens the app.

## Smart rules

The first rule whose page is both chosen and available wins. The rules only choose between facts the app already has;
they calculate no training advice.

| # | When | Shows | Reason given in Settings |
| --- | --- | --- | --- |
| 1 | Race day | Race | It is race day |
| 2 | Sessions left today | Today if several or partly done, otherwise that session (eased version if accepted) | This is next today / You have more to do today |
| 3 | A race is near: main goal 14 days, B race 7, C race 2 | Race | Your race is close |
| 4 | Everything done | This week for the sport finished last | Today's training is done |
| 5 | Rest day | Rest and what comes next | Today is a rest day |
| 6 | Otherwise | First available page in the list | First in your list |

Same facts, same page, every time. `Policy.kt` in the preview project is a working prototype with tests for these
rules, rotation and holding. The 14, 7 and 2 day limits are my choices, not research findings.

## Arrows and holding a page

- Small: one "next" arrow in the corner. Medium and large: previous and next in a side strip. They stay in the same
  place on every page, and each has at least 48 × 48 dp to touch.
- A page chosen by hand stays for 2 hours, or until midnight, or until it has nothing to show. Then the mode resumes.
- "Keep showing one page" pauses changes until it is switched off.
- Tapping the page opens that session, race or screen. Nothing on a widget starts, finishes or edits training.
- The strip takes 48 dp of width, so some pages show one line less than the dedicated widget. When another session
  no longer fits, its heading says "Run +1". Arrows can be hidden to get the full approved layout back.

## Settings → Widgets

**Path:** Settings → Widgets → standard setup, or one placed widget → preview, mode, pages, style, look, race.

- The preview stays at the top and changes at once. Nothing reaches the Home Screen until Save.
- It uses the person's own data, plus "Rest day" and "Race week" examples labelled as examples.
- Pages are ticked and moved with up and down buttons, which work with a screen reader; no dragging is needed.
- Save is off while a choice cannot work, with the reason beside it: rotating or smart with fewer than two pages, or a
  chosen race that is finished or cancelled.
- Race: next race, main goal, or one race. When one chosen race passes, the page asks for another and never swaps.
- "By sport" colours are standard. "My app colours" should appear only once every app colour passes the 4.5:1
  contrast check on every design; that has not been tested.

### Two levels

| | Standard setup | One widget |
| --- | --- | --- |
| Android | In the app; used by new widgets | The app lists each placed widget, shows its size and edits it directly. Long-pressing the widget opens the same screen |
| iPhone | In the app | The app holds named setups. The person picks one with Edit Widget (iOS 17). The app cannot reliably list or change placed widgets, so it does not claim to |

A widget stores only what differs from the standard setup, so changing the standard reaches every widget that has not
been changed. "Use the standard setup" clears one widget; "Restore standard settings" resets the standard after a
confirmation and leaves changed widgets alone.

### One preview, not two

Android: the Settings screen shows the same `RemoteViews` the launcher gets. iPhone: the app and the widget share the
same SwiftUI views. Both read the shared snapshot and the shared page rules. A separate drawing of the widget is not
allowed.

## Three selectable styles: worth it

Yes, with Stride as standard. All three read the same data, page rules, fitting steps and frame, so a style is drawing
code only. In the prototype that is about 135 lines for Clear, 145 for Stride and 75 for Agenda.

The lasting cost is checking: each layout change needs three sets of pictures. The preview tool already draws and
checks all three. iPhone needs each style drawn again in Swift, so build Stride there first and add Clear and Agenda
once the first Apple build works.

## Accessibility

- Arrows say "Next page, 2 of 6"; the marks are not separate stops. The page is one spoken sentence, as before.
- The page mark uses size and fill, not colour alone. Rotation has no animation.
- Rotating content can be hard to follow: Fixed and "Keep showing one page" are the answer, and Smart never moves on a
  timer.
- Checked: 1,404 dynamic pictures at up to 200% text, nothing cut off. Not checked: TalkBack,
  VoiceOver, real launchers.
