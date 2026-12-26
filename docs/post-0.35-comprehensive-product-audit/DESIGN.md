# Design, forms and accessibility (checkpoint 20D)

Screen scores and the scale are in [SCREENS.md](SCREENS.md).

## Dashboards

| Page | Does it say something useful? | Does it lead to action? | Change |
|---|---|---|---|
| Today (Home) | Yes, when there is a plan | Yes: one main button | Offer a plan when there is only a history (UX-01); count down to the main race (UX-06) |
| Running progress | Yes: figure, fair comparison, days, trend, bests | Links to detail | Count planned runs only (DATA-01); mark a part week |
| Strength progress | Yes: sets, time, bests, muscles | Yes | Keep |
| Conditioning progress | Yes: time, rounds, repeated blocks | Partly | Link a repeated block to "do it again" |
| Bouldering | Yes: sessions, sends, hardest | Yes | Keep |
| Health and Recovery | Yes, against the athlete's own past | It never changes a plan by itself, by design | Prove with phone data (REL-01) |
| HYROX | Yes: what helps most now, with a reason | Yes | One label for its three entrances |
| Calendar | Week and Month yes; List opens on the past | Broken for gym days on Android (NAV-01) | Open on Week |
| Races | Yes: clashes and options | Yes | Keep |

The rule "Today is what to do, Progress is how it is going, history is the detail" holds, except that Home is long and repeats some links to Progress.
People who like data are well served: period choice, trends, definitions and drill-down exist. The missing piece is one view across all sports for the season,
such as hours by sport each week.

## Design system

Type, spacing, cards, sport colours, chips, charts, muscle maps and pictures are consistent on pages made since 0.29, in light and dark.
Four things have drifted:

1. Goal set-up on Android is an older design: underlined fields, yellow rows, square checkboxes (ARCH-01).
2. Strength programme pages have two Back controls, plain headings and a teal main button in places (UI-05).
3. The bar always says "Race Day Dreams" (NAV-02).
4. Expand signs are "+" in some places and "▾" in others.

**Standardise:** page header, main button, form field, date field, expandable row. No new visual style is needed.

## Forms

| Form | Good | To change |
|---|---|---|
| Onboarding | Steps, defaults, answers survive closing | Shared fields; HYROX |
| Race | One form for all kinds | Date picker |
| Strength goal | Only fields that fit the goal | Show common goals first |
| Programme | Sensible defaults | One form; equipment filled from history; no "capabilities" |
| Gym now | Remembers choices | One suggestion first |
| Workout builder | Shows time used and left | Fewer buttons per block |
| Past workout | Last time, copy all, asks before losing changes | Do not start with an unchosen exercise |
| Live results | Large targets, values can be corrected | Keep |
| Health choices | Each kind explained and optional | Prove on a phone |
| Widget settings | Preview beside the choices | Keep |
| HYROX goal | Rules shown per division | Reuse known gym days and time |
| Competition result | Unknown stays unknown | Error beside the field |

**One standard for the app:** visible label, unit in the field, number keyboard (already used), "optional" written where true, picker for dates, error on the field and
read with it, Save always available and explaining what is missing, and one question before losing changes.

## Accessibility

**No screen reader was used.** These are measurements and inspections.

| Check | Result |
|---|---|
| Contrast of 42 theme colour pairs, light and dark | All meet the needed ratio (text 4.5, outlines 3). Lowest text pair 5.02. `data/contrast.tsv` |
| Touch size of 938 controls on 100 captured pages | All meet 48 dp except goal set-up rows at 46 dp (ACC-01) and rows cut by the page edge |
| Names | Buttons and tabs have names; calendar days read as full sentences |
| Colour alone | Not relied on: letters, ticks, words and shapes accompany colour |
| Form errors | One of 40 fields marks its error (ACC-02) |
| Progress and results | 48 announced areas in shared code; restore has none (ACC-03) |
| Large text | Home, Plan, Calendar, Progress, Strength and Gym now at 200% in the dark theme: everything reflows and stays usable; two labels are cut (ACC-04). HYROX, conditioning, goals and health pages: earlier pictures, same result |
| Sideways, small screens, keyboard, reduced motion | Not tested here |

A person using TalkBack and VoiceOver on a phone is still needed: reading order, the live workout, timers and charts first.

Guidance used: [Android accessibility](https://developer.android.com/guide/topics/ui/accessibility/apps),
[Apple accessibility](https://developer.apple.com/design/human-interface-guidelines/accessibility) and [WCAG 2.2](https://www.w3.org/TR/WCAG22/).

## Accessibility and design, checked again in 20I

Android 15 emulator, iPhone 17 and iPhone SE simulators, published app. **Still no screen reader:** neither TalkBack nor VoiceOver was run.

| Check | Android | iPhone |
|---|---|---|
| Names for controls | Boxes for weight and repetitions have none while empty (ACC-05) | Apple's own audit reports an element without a description on 104 of 569 audited pictures; many list rows are plain text beside a nameless button (ACC-06). Some of these are pictures and headings that need no name |
| Touch size | As above in 20D | Apple's audit marks 94 of 569 pictures. Many are rows cut by the page edge, so this is a list to look through, not 94 faults |
| Contrast | As above in 20D | No clear failure; 9 close calls on 6 pictures |
| Largest text | Five main tabs and Settings: nothing lost. Bouldering, the last Progress tab, slides off the edge without a hint | The same |
| Dark theme | Main pages readable | The same |
| Small screen | Not tried | iPhone SE: first-start, gym and climbing pages fit. One heading breaks inside a word; the fixed links in Gym now take about 200 points (UI-07, UI-08) |
| Sideways, outside keyboard, reduced motion | Not tested | Not tested |

**Consistency.** The shared pages look the same on both. What stands out: programme pages with a different button colour (UI-05), choices that touch each other when they wrap (UI-08), three or more
date styles on iPhone (UI-10), and hard words such as "prescription", "evidence" and "retained" on pages meant for everyone (UX-10).

**Proposals, not built.** One card for movement routines on the iPhone Plan. No fixed links while a workout is running. One date style. A plain word for each hard one, kept in one list.
