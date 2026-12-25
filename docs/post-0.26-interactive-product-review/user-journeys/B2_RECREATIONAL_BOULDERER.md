# B2 — Recreational boulderer (past sessions with strength)

Interactive journey on the published 0.26.0-test1 APK, Android API 28 emulator.

**Profile.** Climbs two or three times a week, plus two strength sessions.

**Starting state.** Hybrid profile (strength programme present).

**Data origin.** Every record in this journey was entered through the application UI on the emulator on a single calendar day (emulator date Tuesday 15 December 2026), except where a step changes a session date through the app's own date control. The profiles are synthetic. This journey is **not** months of real use: multi-week behaviour (progression, missed weeks, long-term trends) is assessed from the plan the app generated and from the first technical audit's simulations (PR #72), and is labelled as such.

## Steps executed

| # | Step | What happened | Screenshots (screens/) |
|---|---|---|---|
| 1 | Bouldering home | Recent sessions and 'Your climbing' periods | e4-b2-01-bouldering-home |
| 2 | Log a past session | Defaults to today, 1 h 0 min; V5 (6 attempts, Not sent) and V4 (2 attempts, Sent) | e4-b3-01 to e4-b3-04 |
| 3 | Date | '‹ Earlier day' ×3 to 12 December; saved | e4-b3-05 to e4-b3-07 |
| 4 | Stats | 2 sessions, 1 h 5 min, 5 problems, 17 attempts, 3 sends, highest send V4, grade distribution correct | e4-b3-09-climbing-stats |
| 5 | Cross-discipline | Calendar does not show bouldering; strength recovery guidance does not reference climbing (PA26-008) | e2 evidence; e4-r3-17-strength-after |

**Interaction cost.** Past session with two problems: about 16 taps. Tap counts are from the emulator run; emulator automation speed is not human task time.

## Findings encountered

- PA26-008 (not in Calendar or recovery)
- Persistent 'Bouldering session saved.' banner when the session is reopened (minor)

## What worked well

- Correct aggregation and grade distribution
- Date control without a calendar picker is quick for recent days

## Scores

| Dimension | Weight | Score |
|---|---|---|
| Task completion | 20% | 84 |
| Discoverability | 10% | 56 |
| Ease of use | 15% | 76 |
| Functional correctness | 20% | 84 |
| Coaching suitability | 10% | 50 |
| Analytical usefulness | 10% | 72 |
| Reliability | 10% | 82 |
| Error recovery | 5% | 80 |
| **Weighted total** | | **75** |

Previous (synthetic, PR #72): **68**. Slightly above 68: logging and statistics work correctly; integration with the rest of the app remains the gap.
