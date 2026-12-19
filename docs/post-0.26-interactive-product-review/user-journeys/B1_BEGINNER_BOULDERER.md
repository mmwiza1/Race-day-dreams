# B1 — Beginner boulderer (first session)

Interactive journey on the published 0.26.0-test1 APK, Android API 28 emulator.

**Profile.** First-time climber, one session a week, unfamiliar with grades.

**Starting state.** Fresh profile from R1/S1.

**Data origin.** Every record in this journey was entered through the application UI on the emulator on a single calendar day (emulator date Tuesday 15 December 2026), except where a step changes a session date through the app's own date control. The profiles are synthetic. This journey is **not** months of real use: multi-week behaviour (progression, missed weeks, long-term trends) is assessed from the plan the app generated and from the first technical audit's simulations (PR #72), and is labelled as such.

## Steps executed

| # | Step | What happened | Screenshots (screens/) |
|---|---|---|---|
| 1 | Find bouldering | No entry on Home, Plan or the Strength header; found under Strength → More detail → Train → Bouldering after about five screen heights (PA26-009) | e4-b1-05 to e4-b1-11 |
| 2 | Empty state | 'Log grades, attempts and sends'; no explanation of grades or 'send' for a beginner | e4-b1-12-bouldering-empty |
| 3 | Live session | Clear counters and 'Add problem' | e4-b1-13-live |
| 4 | Add problem | Ungraded default, V-scale and Fontainebleau; Attempts stepper; Flash/Sent/Not sent; Flash disabled above 1 attempt with 'A flash is a send on the first attempt' | e4-b1-14, e4-b1-16-v0-notsent |
| 5 | Problems | VB 1 attempt Sent → Flashes 0 (UX26-025); V0 3 attempts Not sent | e4-b1-15-after-vb |
| 6 | Finish and review | Editable date/time, location, notes; 'Save session' | e4-b1-17, e4-b1-18 |
| 7 | Saved | Attempts 4, Sends 1, Flashes 0; 'Correct session' | e4-b1-19-saved |

**Interaction cost.** From Strength to first saved problem: 6 scrolls/taps to find, then 4 taps per problem. Tap counts are from the emulator run; emulator automation speed is not human task time.

## Findings encountered

- PA26-009 (discoverability)
- UX26-025 (flash default)
- PA26-008 (Calendar omits bouldering)
- Feature gap: no colour-circuit grades

## What worked well

- Fast, clear live logging
- Ungraded default suits beginners
- In-context flash definition
- Correct session and delete available

## Scores

| Dimension | Weight | Score |
|---|---|---|
| Task completion | 20% | 86 |
| Discoverability | 10% | 46 |
| Ease of use | 15% | 80 |
| Functional correctness | 20% | 80 |
| Coaching suitability | 10% | N/A — no climbing coaching exists to assess |
| Analytical usefulness | 10% | 70 |
| Reliability | 10% | 82 |
| Error recovery | 5% | 76 |
| **Weighted total** | | **76** |

Previous (synthetic, PR #72): **70**. Similar to 70: logging is easy, but discovery is the dominant weakness for a first-time climber.
