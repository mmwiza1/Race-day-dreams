# S2 — Intermediate gym user (programme workout)

Interactive journey on the published 0.26.0-test1 APK, Android API 28 emulator.

**Profile.** Intermediate lifter with a gym programme (barbell, rack, bench).

**Starting state.** Hybrid profile with a strength programme created in E2.

**Data origin.** Every record in this journey was entered through the application UI on the emulator on a single calendar day (emulator date Tuesday 15 December 2026), except where a step changes a session date through the app's own date control. The profiles are synthetic. This journey is **not** months of real use: multi-week behaviour (progression, missed weeks, long-term trends) is assessed from the plan the app generated and from the first technical audit's simulations (PR #72), and is labelled as such.

## Steps executed

| # | Step | What happened | Screenshots (screens/) |
|---|---|---|---|
| 1 | Planned workout | Gym Now → Start planned workout → Full body 2 (started early, with a confirmation dialog) | e4-s2-01 to e4-s2-05 |
| 2 | Live workout | No Preparation section (UX26-001) | e4-s2-06, e4-s2-07 |
| 3 | Set 1 | 5 inputs: kg field, digits, reps, digit, check | e4-s2-08, e4-s2-09 |
| 4 | Sets 2–3 | 2 taps each with the 'Repeat · 60 × 5' chip | e4-s2-10 to e4-s2-13 |
| 5 | After target | No auto-advance; a 4th empty row appears (UX26-015); rest timer is manual | e4-s2-13-set3-done |
| 6 | Correct a set | Tapping a saved set does nothing (UX26-032) | e4-s2-14-edit-set |
| 7 | Finish | 'Finish this workout early?' then 'Workout saved': 1 exercise, 3 sets, 0:07:01, 'Best 60 kg total × 5 reps' | e4-s2-15 to e4-s2-17 |

**Interaction cost.** Three sets of one exercise: 9 taps/entries. A five-exercise session at this rate is about 45 inputs plus exercise changes. Tap counts are from the emulator run; emulator automation speed is not human task time.

## Findings encountered

- UX26-001
- UX26-032 (no live correction)
- UX26-015 (no auto-advance)
- UX26-012 (set count mismatch)

## What worked well

- Repeat chip makes repeated sets fast
- Clear early-finish and summary
- 'You can edit this workout later from your history'

## Scores

| Dimension | Weight | Score |
|---|---|---|
| Task completion | 20% | 86 |
| Discoverability | 10% | 76 |
| Ease of use | 15% | 74 |
| Functional correctness | 20% | 72 |
| Coaching suitability | 10% | 66 |
| Analytical usefulness | 10% | 82 |
| Reliability | 10% | 82 |
| Error recovery | 5% | 60 |
| **Weighted total** | | **76** |

Previous (synthetic, PR #72): **84**. Lower than 84: the synthetic journey could not see that saved sets are uncorrectable mid-workout or that preparation never renders.
