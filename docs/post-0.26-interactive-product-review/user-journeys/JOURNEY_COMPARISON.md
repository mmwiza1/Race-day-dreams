# Journey comparison

Weights: Task completion 20%, Discoverability 10%, Ease of use 15%, Functional correctness 20%, Coaching suitability 10%, Analytical usefulness 10%, Reliability 10%, Error recovery 5%. Where a dimension is N/A its weight is spread proportionally across the others.

Score changes reflect a different audit method (interactive UI versus synthetic domain simulation), **not** a change in production behaviour: the same 0.26.0-test1 build was assessed both times.

| Journey | Previous (synthetic) | Interactive | Change |
|---|---|---|---|
| [R1 — Beginner runner (first 5K)](R1_BEGINNER_RUNNER.md) | 80 | 79 | -1 |
| [R2 — Hybrid runner (running + strength)](R2_HYBRID_RUNNER.md) | 62 | 65 | +3 |
| [R3 — Marathon runner (goal change)](R3_MARATHON_RUNNER.md) | 72 | 73 | +1 |
| [S1 — Home beginner (dumbbells)](S1_HOME_BEGINNER.md) | 66 | 74 | +8 |
| [S2 — Intermediate gym user (programme workout)](S2_INTERMEDIATE_GYM.md) | 84 | 76 | -8 |
| [S3 — Advanced lifter (history correction and analytics)](S3_ADVANCED_LIFTER.md) | 78 | 78 | +0 |
| [B1 — Beginner boulderer (first session)](B1_BEGINNER_BOULDERER.md) | 70 | 76 | +6 |
| [B2 — Recreational boulderer (past sessions with strength)](B2_RECREATIONAL_BOULDERER.md) | 68 | 75 | +7 |
| [B3 — Experienced performance climber (projects, corrections)](B3_ADVANCED_BOULDERER.md) | 62 | 71 | +9 |
| **Mean** | **71.3** | **74.1** | **+2.8** |

## Cross-journey themes

- **Error recovery is the weakest dimension** in running (UX26-030, UX26-002) and live strength logging (UX26-032); bouldering, which has Correct and Delete, scores best on it.
- **Strength preparation never rendered** in any of the five strength workouts started (UX26-001).
- **Discoverability** limits bouldering (PA26-009) and secondary running entry points (treadmill log, permission message).
- **Correctness of recorded data and analytics was good** in every journey: pace, volume, e1RM, grade statistics and edits all propagated correctly.
