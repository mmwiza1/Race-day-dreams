# R1 — Beginner runner (first 5K)

Interactive journey on the published 0.26.0-test1 APK, Android API 28 emulator.

**Profile.** New user, no running history, wants a first 5K; two short runs a week; no gym.

**Starting state.** Fresh install state (app data cleared with `pm clear` before the journey).

**Data origin.** Every record in this journey was entered through the application UI on the emulator on a single calendar day (emulator date Tuesday 15 December 2026), except where a step changes a session date through the app's own date control. The profiles are synthetic. This journey is **not** months of real use: multi-week behaviour (progression, missed weeks, long-term trends) is assessed from the plan the app generated and from the first technical audit's simulations (PR #72), and is labelled as such.

## Steps executed

| # | Step | What happened | Screenshots (screens/) |
|---|---|---|---|
| 1 | First launch | 'Make today yours' offers four paths; chose Train for a race | e4-r1-01-first-launch, e4-r1-02-goal |
| 2 | Baseline | Health Connect unavailable on the emulator, so 'Fill gaps or correct this baseline' was used: 4 km/week, 2 runs/week, longest 2 km. A mistyped value produced 'Check the number of runs per week' (good validation) | e4-r1-03 to e4-r1-09 |
| 3 | Leave and return | System Back on the baseline step closed the app; relaunch restarted onboarding and the entries were lost; baseline number fields open a text keyboard (UX26-034) | e4-r1-10-relaunch, e4-r1-11-a |
| 4 | Re-enter baseline | Saved; values show as 'manual', confidence Low | e4-r1-12-filled, e4-r1-13-saved |
| 5 | Programme wizard | 5K preselected; runs per week defaulted to 3 although the baseline said 2; Tue/Thu/Sat; no gym days; review and create | e4-r1-14 to e4-r1-17b |
| 6 | Home | 'Today's run: Easy run 15 min · Light'; '3 runs planned' | e4-r1-18-home |
| 7 | Workout details | Run/walk 5 + 5 + 5 min, 'Before you run' preparation available | e4-r1-19 to e4-r1-21 |
| 8 | Start → GPS permission | Location permission denied; the explanation appears below the fold (UX26-009) | e4-r1-22 to e4-r1-27 |
| 9 | Treadmill fallback | 'Log an indoor treadmill run' is on the Live Coach screen below 'Recording and privacy' (not in Run now). Form states 'Saving will complete the selected planned workout'. Distance keypad numeric; 'Done' on the distance keypad closes the keyboard rather than moving to Duration | e4-r1-28 to e4-r1-32 |
| 10 | Save | Run detail: 1.8 km, 0:15:30, 8:37 /km (correct), 'Source: Manual entry' | e4-r1-33-treadmill-saved |
| 11 | Home / Progress | Home shows 'DONE TODAY · Easy run'; Progress 4 weeks: 1.8 km, 1 run | e4-r1-34-home-after, e4-r1-35-progress |

**Interaction cost.** Onboarding to first programme: about 30 taps plus 3 numeric entries once the baseline is filled. Treadmill run from Home: 7 taps and 2 entries. Tap counts are from the emulator run; emulator automation speed is not human task time.

## Findings encountered

- UX26-034 (onboarding progress lost; text keyboard)
- UX26-009 (permission message below fold)
- UX26-003 (feasibility verdict only after creation)
- UX26-019 (performance wording to a new user)
- PA26-016 (backup discoverability, unchanged)

## What worked well

- Honest run/walk structure for a beginner and an honest readiness message
- Input validation on the baseline
- Treadmill logging completes the planned session and computes pace correctly
- Home and Progress update immediately

## Scores

| Dimension | Weight | Score |
|---|---|---|
| Task completion | 20% | 88 |
| Discoverability | 10% | 66 |
| Ease of use | 15% | 74 |
| Functional correctness | 20% | 86 |
| Coaching suitability | 10% | 80 |
| Analytical usefulness | 10% | 80 |
| Reliability | 10% | 78 |
| Error recovery | 5% | 62 |
| **Weighted total** | | **79** |

Previous (synthetic, PR #72): **80**. Slightly lower than the synthetic score (80): the interactive run surfaced the lost onboarding progress, the 3-runs default contradicting the baseline, and the treadmill option sitting below the fold. Production behaviour did not change between audits.
