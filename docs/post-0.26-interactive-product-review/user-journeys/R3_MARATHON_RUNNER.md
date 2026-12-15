# R3 — Marathon runner (goal change)

Interactive journey on the published 0.26.0-test1 APK, Android API 28 emulator.

**Profile.** Runner on the hybrid profile who changes goal from a half marathon to a marathon.

**Starting state.** Hybrid profile from R2.

**Data origin.** Every record in this journey was entered through the application UI on the emulator on a single calendar day (emulator date Tuesday 15 December 2026), except where a step changes a session date through the app's own date control. The profiles are synthetic. This journey is **not** months of real use: multi-week behaviour (progression, missed weeks, long-term trends) is assessed from the plan the app generated and from the first technical audit's simulations (PR #72), and is labelled as such.

## Steps executed

| # | Step | What happened | Screenshots (screens/) |
|---|---|---|---|
| 1 | Plan | Long run card '15 min · Warm-up 5 min · Cool-down 6 min'; the detail shows warm-up 5 + run/walk 5 + cool-down 5 (6 vs 5 min mismatch) | e4-r3-01 to e4-r3-06 |
| 2 | Phases | Programme details include 'Peak 1–3 April' (a three-day peak) | e4-r3-07-programme-details, e4-r3-08-details-open |
| 3 | Edit goal | Plan → Programme details → 'Edit goal and routine' (also 'Rebuild remaining programme…') | e4-r3-09-edit-goal-entry, e4-r3-10-edit-goal |
| 4 | Name mismatch | Choosing Marathon while the race is named 'Spring Half' triggers a clear warning, repeated on review | e4-r3-11-name-mismatch |
| 5 | Review and create | No feasibility verdict before 'Create my programme' (UX26-003) | e4-r3-12 to e4-r3-14 |
| 6 | After creation | Plan: 'Your plan can't prepare you to run a Marathon by race day … run/walk of up to 36 minutes' | e4-r3-15-after-create, e4-r3-16-marathon-plan |
| 7 | Strength preserved | Strength programme untouched (next Full body 1 on 23 December) | e4-r3-17-strength-after |

**Interaction cost.** Goal change: 4 wizard steps, about 12 taps. Tap counts are from the emulator run; emulator automation speed is not human task time.

## Findings encountered

- UX26-003 (verdict after creation)
- PA26-026 (race-specific phase loss, source evidence)
- PA26-007 (single race goal)
- Long run 15 min labelled 'Long run' and 6/5 min cool-down mismatch recorded under UX26-016's area as an observation

## What worked well

- Goal-name mismatch warning
- Honest infeasibility message
- Goal change preserves the strength programme

## Scores

| Dimension | Weight | Score |
|---|---|---|
| Task completion | 20% | 80 |
| Discoverability | 10% | 70 |
| Ease of use | 15% | 70 |
| Functional correctness | 20% | 72 |
| Coaching suitability | 10% | 64 |
| Analytical usefulness | 10% | 74 |
| Reliability | 10% | 80 |
| Error recovery | 5% | 70 |
| **Weighted total** | | **73** |

Previous (synthetic, PR #72): **72**. Essentially unchanged from 72. Interaction confirmed the honest verdict but also that it appears only after the plan is rebuilt.
