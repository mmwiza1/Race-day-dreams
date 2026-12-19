# R2 — Hybrid runner (running + strength)

Interactive journey on the published 0.26.0-test1 APK, Android API 28 emulator.

**Profile.** Intermediate runner with a half-marathon goal and two gym days.

**Starting state.** Hybrid profile built through onboarding and programme creation in E2 (same emulator).

**Data origin.** Every record in this journey was entered through the application UI on the emulator on a single calendar day (emulator date Tuesday 15 December 2026), except where a step changes a session date through the app's own date control. The profiles are synthetic. This journey is **not** months of real use: multi-week behaviour (progression, missed weeks, long-term trends) is assessed from the plan the app generated and from the first technical audit's simulations (PR #72), and is labelled as such.

## Steps executed

| # | Step | What happened | Screenshots (screens/) |
|---|---|---|---|
| 1 | Home | 'Log and adjust' card with Run now and 'Not feeling 100%?' | e4-r2-01-home-log |
| 2 | Run now | Choices are Free run / planned options; no treadmill or manual option here | e4-r2-02-runnow |
| 3 | Accidental Free run | One tap starts GPS recording | e4-r2-03-freerun |
| 4 | Finish | Dialog offers only 'Save recorded run' or 'Keep recording'; no discard (UX26-030) | e4-r2-04-finish-dialog, e4-r2-05-controls |
| 5 | Saved 0.0 km run | Permanent 0.0 km, 2:39 run; Progress 'Running this week: 2 runs'; Home 'Last run 0.0 km'; cannot be deleted (UX26-002) | e4-r2-06 to e4-r2-08 |
| 6 | Not feeling 100%? | Opens last week's coaching review ('Week of 7 December', 0.0 km, 0 of 0) with only Keep original plan / Report a training break (UX26-031) | e4-r2-09-not-feeling, e4-r2-10-review-bottom |

**Interaction cost.** Accidental run to permanent record: 3 taps. No path back. Tap counts are from the emulator run; emulator automation speed is not human task time.

## Findings encountered

- UX26-030 (no discard)
- UX26-002 (no delete or correction)
- UX26-031 (fatigue entry misrouted)
- UX26-004 (onboarding gym-day placeholders)
- PA26-008 (bouldering absent from Calendar)

## What worked well

- Running and strength programmes coexist without overwriting each other
- Hybrid load guidance appears on Home

## Scores

| Dimension | Weight | Score |
|---|---|---|
| Task completion | 20% | 72 |
| Discoverability | 10% | 64 |
| Ease of use | 15% | 66 |
| Functional correctness | 20% | 62 |
| Coaching suitability | 10% | 62 |
| Analytical usefulness | 10% | 66 |
| Reliability | 10% | 72 |
| Error recovery | 5% | 36 |
| **Weighted total** | | **65** |

Previous (synthetic, PR #72): **62**. Close to the previous synthetic score (62). Interaction confirmed that error recovery is the weakest dimension for hybrid users: an accidental recording becomes permanent training data.
