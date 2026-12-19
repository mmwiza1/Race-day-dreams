# B3 — Experienced performance climber (projects, corrections)

Interactive journey on the published 0.26.0-test1 APK, Android API 28 emulator.

**Profile.** Climbs three or four times a week; project-focused; corrects and deletes sessions.

**Starting state.** Hybrid profile with B2 sessions.

**Data origin.** Every record in this journey was entered through the application UI on the emulator on a single calendar day (emulator date Tuesday 15 December 2026), except where a step changes a session date through the app's own date control. The profiles are synthetic. This journey is **not** months of real use: multi-week behaviour (progression, missed weeks, long-term trends) is assessed from the plan the app generated and from the first technical audit's simulations (PR #72), and is labelled as such.

## Steps executed

| # | Step | What happened | Screenshots (screens/) |
|---|---|---|---|
| 1 | Project | V5 logged as Not sent with 6 attempts; there is no project concept linking attempts across sessions | e4-b3-03-v5-project |
| 2 | Correct | 'Correct session' edits problems and details | e4-b3-08-correct |
| 3 | Delete | Confirmation 'removes the session and its problems from this device'; stats update; 'Session deleted.'; no undo | e4-b3-10, e4-b3-11 |

**Interaction cost.** Delete a session: 3 taps. Tap counts are from the emulator run; emulator automation speed is not human task time.

## Findings encountered

- Feature gap: cross-session project tracking
- PA26-008
- No undo after delete (acceptable with confirmation)

## What worked well

- Correction and deletion are both available (unlike runs)
- Grade statistics stay correct after deletion

## Scores

| Dimension | Weight | Score |
|---|---|---|
| Task completion | 20% | 66 |
| Discoverability | 10% | 56 |
| Ease of use | 15% | 72 |
| Functional correctness | 20% | 84 |
| Coaching suitability | 10% | N/A — no climbing coaching exists to assess |
| Analytical usefulness | 10% | 56 |
| Reliability | 10% | 82 |
| Error recovery | 5% | 74 |
| **Weighted total** | | **71** |

Previous (synthetic, PR #72): **62**. Above 62 because correction and delete work well; the specialist gap (projects, board training) remains.
