# Journey R3 — Experienced marathon runner

Audit checkpoint A5. The step codes are defined in [R1](R1_BEGINNER_RUNNER.md#how-the-steps-were-executed).

Tests: `Audit026RunningJourneysTest.r3ExperiencedMarathon` and its control, `r3ControlWithoutChanges` (the same runner with no changes). Output: [`evidence/journeys-running.txt`](../evidence/journeys-running.txt).

## Profile and goals

| Item | Value |
|---|---|
| Age | 38 |
| History | 12 weeks at 56 km per week, 5 runs a week, long run 24 km |
| Recent result | Half marathon in 1:38 (chip time) |
| Running days | Tuesday, Wednesday, Thursday, Saturday and Sunday; long run on Sunday |
| Marathon | 9 May 2027 |
| Target | 3:30, tightened to 3:25 in week 10 |
| Availability change | Drops to 4 days (Tuesday, Thursday, Saturday, Sunday) in week 8 |
| Missed session | One quality session in week 6 |

**Expected experience:** an advanced build with endurance, race-specific and taper phases, marathon-pace work, sensible long runs, and coherent handling of changes to availability or target.

## Steps

| # | Step | Method | Result |
|---|---|---|---|
| 1 | Large history as the baseline | Domain (`CoachingFixtures.history`, 60 runs) | The plan starts at 56 km with a 25.2 km long run, matching the history. |
| 2 | Initial marathon plan (control) | Domain | Phases: **Endurance** to 20 March, **Race-specific** 21 March–17 April (4 weeks), **Taper** 18 April–8 May (3 weeks), then race. Peak 72.7 km with long runs of 28–29 km. Race-pace runs in weeks 13–14. |
| 3 | Quality sessions | Domain | One quality session a week: tempo, then race pace in race-specific weeks. **No interval sessions** appear for a five-day experienced runner. This is conservative and a reasonable policy choice, recorded under PA26-012 rather than as a defect. |
| 4 | Missed quality session (week 6) | Domain | Not rescheduled and not made up. The plan continues. Appropriate. |
| 5 | **Availability drops from 5 to 4 days (week 8); plan regenerated** | Domain | The new plan's phases are Endurance from 22 February to **9 April**, then Race-specific for only **10–17 April (8 days)**. |
| 6 | **Target tightened to 3:25 (week 10); plan regenerated** | Domain | Race-specific is now **15–17 April (3 days)**. Across the 18 weeks the runner received **no race-pace sessions at all**. In the control they had two. |
| 7 | Volume after the changes | Domain | Weeks 9–15 peak at 58 km, against 72.7 km in the control. Partly this is the reduced running days, which is legitimate. |
| 8 | Taper and race | Domain | A 3-week taper (46, 38, 13 km plus the race), race recorded, post-race marathon guidance given. |
| 9 | Historical analytics | Domain (A3 running dashboard at 5 years: 3.3 ms) | Correct and fast on desktop. |
| 10 | Backup and restore | Persistence (A3 fuzz, plus running fixtures in the 0.26 backup suites) | Round-trip preserved. |

## Findings

- **PA26-026 (Medium, coaching correctness):** regenerating a marathon plan mid-block, after an availability or target change, places the new endurance phase from the regeneration date and squeezes the race-specific phase into the days left before the fixed taper. Here it went from 4 weeks to 8 days, then 3 days. Race-pace work disappears.
  - Root cause: phases are allocated afresh for the remaining window rather than keeping the original block structure.
  - An experienced runner who updates their target, which is a normal thing to do, loses the most race-relevant training.
- **PA26-012 (Low)** is extended: experienced five-day marathon runners get one quality session a week and no intervals. This is a policy observation, not a defect.

## Assessment

The initial advanced plan is coherent and realistic. Its weak point is adaptation: two routine changes silently removed the race-specific block.

**Journey score: 72 / 100.** Confidence: high for the domain results.
