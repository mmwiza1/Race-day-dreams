# Screen scorecards

Each screen was used in the published app. Dimensions: visual design, information hierarchy, navigation, usability and accessibility (from the accessibility tree and large-text/dark/compact checks; **no screen reader was driven**). Overall is the unweighted mean. Rubric: 90–100 Excellent, 80–89 Very good, 70–79 Good, 60–69 Adequate, 40–59 Weak.

| Screen | Purpose | Visual | Hierarchy | Navigation | Usability | Accessibility* | Overall |
|---|---|---|---|---|---|---|---|
| Starting path (onboarding 1) | Choose running, strength or both | 86 | 86 | 85 | 82 | 80 | **84** |
| Onboarding baseline step | Explain the starting level | 80 | 70 | 85 | 74 | 80 | **78** |
| Onboarding review | Confirm choices | 86 | 88 | 86 | 84 | 80 | **85** |
| Home (Today) | Next action | 88 | 88 | 86 | 82 | 82 | **85** |
| Plan | Programme overview and readiness | 84 | 84 | 74 | 76 | 80 | **80** |
| Plan 'Why and your options' | Explain infeasibility | 84 | 90 | 84 | 86 | 80 | **85** |
| Planned run detail | Session, preparation, start | 86 | 86 | 84 | 84 | 80 | **84** |
| Running preparation sheet | Quick/Standard/Extended/Skip | 88 | 86 | 86 | 80 | 80 | **84** |
| Live Coach entry | Ready to record | 84 | 84 | 84 | 84 | 80 | **83** |
| Live run recorder | Record a run | 82 | 82 | 84 | 80 | 78 | **81** |
| Interrupted-run recovery | Recover a killed recording | 84 | 90 | 76 | 84 | 80 | **83** |
| Run detail | Review a run | 80 | 60 | 70 | 62 | 78 | **70** |
| Calendar list | Recorded history | 82 | 78 | 84 | 78 | 80 | **80** |
| Progress overview | Cross-discipline summary | 86 | 86 | 86 | 84 | 78 | **84** |
| Progress running | Running trends | 86 | 84 | 84 | 82 | 80 | **83** |
| Strength dashboard | Strength hub | 86 | 82 | 76 | 78 | 80 | **80** |
| Gym Now hub | Start a workout | 82 | 80 | 80 | 80 | 74 | **79** |
| Gym Now designer | Generate a workout | 84 | 82 | 82 | 82 | 80 | **82** |
| Generated workout preview | Review before starting | 82 | 80 | 80 | 72 | 80 | **79** |
| Live strength workout | Log sets | 84 | 84 | 80 | 84 | 72 | **81** |
| Finish-early dialog | Partial save | 84 | 90 | 86 | 88 | 80 | **86** |
| Workout summary | Result | 84 | 84 | 72 | 80 | 80 | **80** |
| Unfinished workout card | Resume after interruption | 76 | 88 | 84 | 86 | 80 | **83** |
| Mobility routine player | Guided steps | 88 | 86 | 84 | 84 | 80 | **84** |
| Exercise library | Find exercises | 84 | 82 | 70 | 72 | 78 | **77** |
| Exercise guide (How to do it) | Technique | 92 | 88 | 80 | 84 | 80 | **85** |
| Bouldering home | Climbing hub | 84 | 82 | 60 | 80 | 80 | **77** |
| Bouldering live session | Log problems | 86 | 86 | 84 | 86 | 80 | **84** |
| Add problem sheet | Grade and attempts | 86 | 84 | 84 | 84 | 78 | **83** |
| Bouldering review | Save a session | 84 | 86 | 84 | 86 | 80 | **84** |
| Settings | Configuration | 86 | 86 | 84 | 82 | 82 | **84** |
| Backup and restore | Portability | 80 | 80 | 72 | 74 | 80 | **77** |

\* Proxy evidence only (labels, touch targets, reflow); see evidence/visual-accessibility.md.

## Ten strongest screens

1. **Finish-early dialog** (86) — Safe, clear options.
2. **Onboarding review** (85) — Plain-language summary.
3. **Home (Today)** (85) — One clear next action, countdown, shortcuts.
4. **Plan 'Why and your options'** (85) — Five concrete options.
5. **Exercise guide (How to do it)** (85) — Consistent art, phases, muscle map, steps.
6. **Starting path (onboarding 1)** (84) — Four clear cards; privacy statement.
7. **Planned run detail** (84) — Collapsed preparation, clear Start.
8. **Running preparation sheet** (84) — Linked guides, transparent accounting.
9. **Progress overview** (84) — All three disciplines; period chips.
10. **Mobility routine player** (84) — Illustration, step count, tip.

## Ten weakest screens

1. **Run detail** (70) — About 20 screens; elapsed pace headline; no delete.
2. **Backup and restore** (77) — No lasting confirmation after restore.
3. **Bouldering home** (77) — Three scrolls and a tap deep.
4. **Exercise library** (77) — Hard to reach; keyboard covers results; no typo tolerance.
5. **Onboarding baseline step** (78) — 'Performance-focused' heading for a new runner.
6. **Generated workout preview** (79) — Duration equals request; Q-Rope ignored.
7. **Gym Now hub** (79) — 'Start planned workout' with no programme; small Quick workout target.
8. **Workout summary** (80) — Done returns to preview; set count differs from history.
9. **Strength dashboard** (80) — Library and bouldering buried in More detail; button text breaks at compact width.
10. **Calendar list** (80) — No climbing; 'Recorded runs' header above strength.

## Unnecessary complexity

- **Run detail**: about 20 screens of methodology text for a short run; most users need summary, splits, route and notes first.
- **Strength dashboard → More detail**: exercise library, bouldering, PBs and history sit in one secondary list.
- **Running preparation for beginners**: four mode chips with identical content.

## Particularly effective design

- Exercise guides (consistent illustration system, phases, muscle map with stretch colour).
- Finish-early dialog and unfinished-workout card (data safety made obvious).
- Plan readiness verdict with concrete options.
- Bouldering live session (big counters, three-tap logging).

Strong screens should not be redesigned. Recommended changes are limited to the cited findings.

## Per-screen notes

- **Starting path (onboarding 1)** — works well: Four clear cards; privacy statement. Does not: No climbing path. Improve: Add a climbing option (PA26-009). Screens: e1-hyb-01.
- **Onboarding baseline step** — works well: Labels heuristics honestly. Does not: 'Performance-focused' heading for a new runner. Improve: Reword the heading (UX26-019). Screens: e1-hyb-02.
- **Onboarding review** — works well: Plain-language summary. Does not: No feasibility warning before Create. Improve: Show the readiness verdict here (UX26-003). Screens: e1-hyb-09.
- **Home (Today)** — works well: One clear next action, countdown, shortcuts. Does not: Gym days missing from 7-day strip; interrupted sessions hidden. Improve: UX26-004/005. Screens: e1-hyb-10..14, e3-dark-home.
- **Plan** — works well: Honest verdict card with options. Does not: Week-by-week arrows only; placeholders for gym days. Improve: Week picker; real strength content (UX26-004). Screens: e2-plan-01..05.
- **Plan 'Why and your options'** — works well: Five concrete options. Does not: Only reachable from Plan. Improve: Link from Home. Screens: e2-plan-02.
- **Planned run detail** — works well: Collapsed preparation, clear Start. Does not: —. Improve: Keep as is. Screens: e2-run-01.
- **Running preparation sheet** — works well: Linked guides, transparent accounting. Does not: Identical modes look meaningless for beginners. Improve: One option with reason (UX26-016). Screens: e2-run-02/03.
- **Live Coach entry** — works well: Battery and permission explained. Does not: —. Improve: —. Screens: e2-run-06/07.
- **Live run recorder** — works well: Large metrics, clear pause state. Does not: Stale permission message; '282 sec remaining'. Improve: UX26-008/010. Screens: e2-run-11..16.
- **Interrupted-run recovery** — works well: Exact counts and a clear choice. Does not: Only visible after opening Live Coach. Improve: Surface on Home (UX26-005). Screens: e2-run-18..21.
- **Run detail** — works well: Accurate route with gaps; Dream Route. Does not: About 20 screens; elapsed pace headline; no delete. Improve: Progressive disclosure; delete/edit (UX26-002/006/007). Screens: e2-run-22..31.
- **Calendar list** — works well: Runs and strength together. Does not: No climbing; 'Recorded runs' header above strength. Improve: Include bouldering (PA26-008). Screens: e2-cal-01/02.
- **Progress overview** — works well: All three disciplines; period chips. Does not: Mid-word breaks in tiles. Improve: UX26-028. Screens: e2-prog-01, e3-compact-progress.
- **Progress running** — works well: Honest comparisons. Does not: Thin with little history. Improve: —. Screens: e2-prog-02.
- **Strength dashboard** — works well: Gym now prominent; history; next session. Does not: Library and bouldering buried in More detail; button text breaks at compact width. Improve: Top-level Exercises and Bouldering entries (UX26-026, PA26-009). Screens: e1-hyb-15, e3-compact-strength.
- **Gym Now hub** — works well: Four clear starts; unfinished workout card. Does not: 'Start planned workout' with no programme; small Quick workout target. Improve: UX26-029. Screens: e2-gym-01.
- **Gym Now designer** — works well: Transparent choices; 20 equipment chips. Does not: Chip casing and state. Improve: UX26-024. Screens: e2-gym-02/03.
- **Generated workout preview** — works well: Clear exercises and alternatives. Does not: Duration equals request; Q-Rope ignored. Improve: PA26-001/003. Screens: e2-gym-05/06/19.
- **Live strength workout** — works well: 5 actions first set, 2 per repeat, drop-set chip. Does not: No preparation; silent invalid input; generic icon. Improve: UX26-001/011/015. Screens: e2-gym-08..14, e2-str-09..20.
- **Finish-early dialog** — works well: Safe, clear options. Does not: —. Improve: Keep. Screens: e2-gym-15.
- **Workout summary** — works well: Clear totals and bests; mobility shortcut. Does not: Done returns to preview; set count differs from history. Improve: UX26-012/014. Screens: e2-gym-16, e2-str-25/26.
- **Unfinished workout card** — works well: One-tap continue or discard. Does not: Error colour for reassurance. Improve: UX26-023. Screens: e2-str-17/23.
- **Mobility routine player** — works well: Illustration, step count, tip. Does not: 'Runner mobility' title after gym. Improve: UX26-023. Screens: e2-str-27.
- **Exercise library** — works well: Aliases, chips, starting points. Does not: Hard to reach; keyboard covers results; no typo tolerance. Improve: UX26-018/026. Screens: e2-lib-01, guides/*.
- **Exercise guide (How to do it)** — works well: Consistent art, phases, muscle map, steps. Does not: Art not on Overview; 'Strength exercise' label for drills. Improve: UX26-017. Screens: guides/g01–g52.
- **Bouldering home** — works well: Summary and distribution. Does not: Three scrolls and a tap deep. Improve: PA26-009. Screens: e2-boulder-01.
- **Bouldering live session** — works well: Big counters, Add problem. Does not: —. Improve: —. Screens: e2-boulder-02.
- **Add problem sheet** — works well: Grade grid and toggles. Does not: Default Sent at 1 attempt. Improve: UX26-025. Screens: e2-boulder-03.
- **Bouldering review** — works well: Clear confirmation. Does not: —. Improve: —. Screens: e2-boulder-07/08.
- **Settings** — works well: Grouped, explained. Does not: Complete backup elsewhere. Improve: PA26-016. Screens: e3-settings-04.
- **Backup and restore** — works well: Clear replace warning. Does not: No lasting confirmation after restore. Improve: UX26-022. Screens: e3-settings-05..10.
