# Widget designs for approval (14C.1)

**These are design previews, not screenshots of finished widgets.** They are drawn off-device by Android's own views
from `RemoteViews`, the format launchers accept, using invented data (`tools/widget-preview`). The iPhone-sized ones
are the same Android drawing at iPhone dimensions; nothing has been drawn by an iPhone.

## What is wrong today

- A card inside a frame, with a brand footer: much of the space is border and branding.
- Large empty areas on medium, yet long exercise names wrap over three or four lines on small.
- "Rest day" can sit above a card for another day's run, and nothing shows what is already done.
- Bouldering has no colour or card of its own. Races, progress and the week are missing.
- No choices, no taller size, and the picker shows only the app icon.

Kept: the headline-exercise rules, no invented weights, safe re-checked links, per-day content, the small shared
snapshot, and a full spoken description.

## Three directions

| | 1 Clear | 2 Stride (recommended) | 3 Agenda |
| --- | --- | --- | --- |
| Idea | Quiet surface, one message | The tile is the sport's colour; the number is the picture | A dated page listing the whole day |
| Best at | Blending in, lists | Recognition at a glance, days with several sports | Seeing done and remaining |
| Weak at | Looks like many other apps | Bold; less colour on tinted iPhone screens | Smaller figures; date repeats the phone's clock |

Compare: [small](widget-previews/compare-small.png), [medium](widget-previews/compare-medium.png).

| Sheets | Clear | Stride | Agenda |
| --- | --- | --- | --- |
| Small, light | [open](widget-previews/1-clear-light-small.png) | [open](widget-previews/2-stride-light-small.png) | [open](widget-previews/3-agenda-light-small.png) |
| Small, dark | [open](widget-previews/1-clear-dark-small.png) | [open](widget-previews/2-stride-dark-small.png) | [open](widget-previews/3-agenda-dark-small.png) |
| Medium and large, light | [open](widget-previews/1-clear-light-medium.png) | [open](widget-previews/2-stride-light-medium.png) | [open](widget-previews/3-agenda-light-medium.png) |
| Medium and large, dark | [open](widget-previews/1-clear-dark-medium.png) | [open](widget-previews/2-stride-dark-medium.png) | [open](widget-previews/3-agenda-dark-medium.png) |
| 200% text | [open](widget-previews/1-clear-large-text.png) | [open](widget-previews/2-stride-large-text.png) | [open](widget-previews/3-agenda-large-text.png) |
| Smallest Android cells, iPhone sizes | [open](widget-previews/1-clear-other-sizes.png) | [open](widget-previews/2-stride-other-sizes.png) | [open](widget-previews/3-agenda-other-sizes.png) |

## Recommendation: Stride

It is the only one recognisable from across a table, and a run, strength and climb day becomes three clear blocks.
A finished session goes pale (grey in dark mode), gains a tick and says Done. The week plan stays on a plain surface
because seven days in several colours need one.

## Rules every design follows

- **Colours.** Accents come from the app: running `#006A60`, strength violet `#594695`, bouldering plum `#783B72`,
  progress green `#356534`. Rest and "nothing scheduled" keep the current widget's indigo `#484578`; amber stays
  for settings. The deeper Stride backgrounds are new shades of these, not new hues. Weekly progress uses its
  sport's colour. Colours chosen in the app do not change widgets today; that is a decision below.
- **State is never colour alone.** Tick and "Done"; "Eased"; an outlined mark for planned; a moon for rest.
- **Nothing is cut.** When space is short: drop detail, then "also today", then the heading, then step the type down
  to 11 dp at least. A heading naming a day other than today is never dropped. The spoken text always has everything.
- **Large text** grows by up to about 35%, because a widget cannot scroll. At 200% this is less than asked for.
- No scolding: missed sessions and "km left" are never shown.

## Checked

1,212 previews: 3 designs, 17 scenes, up to 8 sizes, light and dark, 100% and 200% text. No shortened, clipped or
broken text, icon or bar. Lowest text contrast 4.57:1. Not checked: real launchers, other fonts, TalkBack, VoiceOver,
tinted iPhone screens.

## Portfolio

| Widget | Replaces brief items | Sizes | Choice |
| --- | --- | --- | --- |
| **Today** | A, B, C | Small, medium | All sports, running, strength or bouldering |
| **Race countdown** | D | Small, medium | Next race, main goal or one race |
| **This week** | E, F | Small, medium | Running or strength |
| **Week plan** | G | Medium, large | None |
| **Bouldering** | H | Small, medium | None. Build last; optional |

Several can be placed at once, each with its own choice. Existing widgets stay in place and become Today.

## Decisions for the owner

1. **Design:** Stride (recommended), Clear or Agenda.
2. **Widgets:** the first four now, Bouldering last if time allows (recommended), or all five as equals.
3. **Colours:** fixed sport colours (recommended: contrast is proven) or follow the colours chosen in the app.
4. **iPhone:** build the same widgets but leave them out of the public IPA (recommended), or Android only in 0.31.
