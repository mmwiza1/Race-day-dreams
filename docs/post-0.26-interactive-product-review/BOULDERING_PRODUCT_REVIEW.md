# Bouldering — interactive product review

Published 0.26.0-test1 APK, Android API 28 emulator.

## What was executed

| Area | Status | Evidence |
|---|---|---|
| Discovering bouldering (onboarding, Home, Strength) | Executed | e1-hyb-01, e1-hyb-14, e1-hyb-17, e2-boulder-01 |
| Live session: timer, Add problem, grade grid V/Font, attempts, Flash/Sent/Not sent | Executed | e2-boulder-02…04 |
| Process kill mid-session → resume | Executed | e2-boulder-05/06 |
| Finish and review: date, climbing time, location, problem list, save | Executed | e2-boulder-07/08 |
| Strength dashboard bouldering card ("1 session · 2 sends · hardest V3 · 4 weeks") | Executed | e2-str-28 |
| Progress → Bouldering tab | Executed | e2-prog-01 |
| Calendar | Executed: **session absent** (PA26-008) | e2-cal-01/02 |
| Editing / deleting a saved session, project tracking, multi-week grade progression | See journeys B1–B3 | user-journeys/ |

## What works well

- **Fast logging at the wall.** Adding a problem takes 3 taps (Add, grade, Save), plus one tap per extra attempt. The V-scale/Font toggle and a VB–V17 grid cover gym and outdoor use. Totals (attempts, sends, flashes) were correct: 9 / 2 / 0 for V2 ×1 sent, V3 ×3 sent and V4 ×5 not sent.
- **Draft safety.** A forced process kill kept all 3 problems. The Bouldering screen offered "Unsaved session · Resume session".
- **Integration into Strength and Progress.** The dashboard card and the Progress tab show sessions, sends and hardest grade over a period.

## What does not work well

- **Discoverability (PA26-009, reproduced).** The starting path has no climbing option. Home has no climbing entry. Bouldering sits 3 scrolls and 1 tap deep in Strength → More detail.
- **Calendar and recovery integration (PA26-008, reproduced and narrowed).** Sessions are missing from Calendar and from Home's "next 7 days". Progress does include them.
- **Resurfacing after interruption** is limited to the Bouldering screen (UX26-005).
- **Semantics:** a one-attempt climb defaults to "Sent" rather than "Flash" (UX26-025).
- **Feature gaps for experienced climbers** (not defects): no named projects or problem identity across sessions (PA26-010), no route/wall or angle, no board-specific grades, no attempt timeline per project, no hangboard protocols. Crimpd, KAYA and Vertical-Life cover these (see COMPETITIVE_MARKET_REVIEW.md).

## Assessment

Logging is simple, correct and robust, and it is valuable for beginners and recreational climbers who want a basic record alongside running and gym work. For experienced, project-focused climbers it is a basic tracker, not a climbing training tool. The integration gaps (Calendar, Home, onboarding) make it feel like a side feature even though the data model already supports more.
