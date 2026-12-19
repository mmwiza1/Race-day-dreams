# S3 — Advanced lifter (history correction and analytics)

Interactive journey on the published 0.26.0-test1 APK, Android API 28 emulator.

**Profile.** Experienced lifter correcting a logged set and checking exercise analytics.

**Starting state.** Hybrid profile with the S2 workout.

**Data origin.** Every record in this journey was entered through the application UI on the emulator on a single calendar day (emulator date Tuesday 15 December 2026), except where a step changes a session date through the app's own date control. The profiles are synthetic. This journey is **not** months of real use: multi-week behaviour (progression, missed weeks, long-term trends) is assessed from the plan the app generated and from the first technical audit's simulations (PR #72), and is labelled as such.

## Steps executed

| # | Step | What happened | Screenshots (screens/) |
|---|---|---|---|
| 1 | Recent workouts | Strength → Recent workouts → session detail → 'Edit strength workout' | e4-s3-01 to e4-s3-06 |
| 2 | Set menu | ⋮ offers only 'Remove set N'; tapping a value makes it editable | e4-s3-07, e4-s3-08 |
| 3 | Edit | Set 2: 60 → 62.5; 'Save exercise' then 'Finish workout' (two-level save) | e4-s3-09 to e4-s3-13 |
| 4 | Propagation | Exercise analytics: best set 62.5 × 5, e1RM ~72.9 kg 'Estimate, not a lift', volume 912 kg; record log 6 entries | e4-s3-14 to e4-s3-17 |
| 5 | Dashboard | 4-week tiles: Workouts 3, Working sets 9 'Plus 1 drop stage', Volume 2,010 kg, New PBs 0 | e4-s3-02-strength-4wk |
| 6 | Inconsistency | Strength card reads 'Full body 2 · 21 December · Upper body' | e4-s3-18-where |

**Interaction cost.** Correct one historical set: 8 taps and 1 entry. Tap counts are from the emulator run; emulator automation speed is not human task time.

## Findings encountered

- UX26-032 (correction only after finishing)
- UX26-012
- Manual PB entry not exercised (partially verified)

## What worked well

- Edits propagate to e1RM, volume, record log and dashboard
- Honest e1RM labelling
- Drop stages counted separately

## Scores

| Dimension | Weight | Score |
|---|---|---|
| Task completion | 20% | 82 |
| Discoverability | 10% | 70 |
| Ease of use | 15% | 68 |
| Functional correctness | 20% | 86 |
| Coaching suitability | 10% | 66 |
| Analytical usefulness | 10% | 86 |
| Reliability | 10% | 82 |
| Error recovery | 5% | 78 |
| **Weighted total** | | **78** |

Previous (synthetic, PR #72): **78**. Close to 78; interaction confirmed analytics correctness after edits.
