# Journey B3 — Experienced performance climber

Audit checkpoint A5. The step codes are defined in [R1](R1_BEGINNER_RUNNER.md#how-the-steps-were-executed).

- **Test:** `Audit026JourneyPersistenceTest.b3PerformanceClimber`
- **Output:** [`evidence/journeys-persistence.txt`](../evidence/journeys-persistence.txt)

## Profile and goals

- Age 37.
- About 3.5 sessions a week (Monday, Wednesday, Friday and Saturday, skipping roughly every ninth day). 150 minutes each.
- Three years of history plus a 16-week journey: **612 sessions and 7,355 problems.**
- Grades rise from V2–V6 to V6–V8.
- **Project:** "Black Roof" (V9). Tried in 10 sessions with 6 attempts each, then sent on the first try of the 11th session.
- Complementary training and occasional running, covered by the S2 and R journeys.

**Expected experience:** project tracking, trustworthy long-term analytics, fast large histories, corrections and deletion, and lossless backup.

## Steps

| # | Step | Method | Result |
|---|---|---|---|
| 1 | Large history | Persistence | 612 sessions saved. A full read took 47 ms on desktop. |
| 2 | Analytics at this size | Domain | `ClimbingAnalytics.summary` over 612 sessions took **5.1 ms** (median of 9, desktop). The 12-week and 1-year summaries are correct. Hardest send was V8 at 12 weeks and V9 at 1 year. |
| 3 | **Project** | Domain + Source | Stored as **11 unrelated problem entries** named "Black Roof". The final send is counted as a **flash**, because "flash" means first attempt *of this session* (`Climbing.kt:136`). The distribution reports V9 as "attempted 11, sent 1". There is no project identity, no cumulative attempt count and no "project sent" milestone (**PA26-010**, confirmed). |
| 4 | Repeated unsuccessful attempts | Domain | The 60 failed attempts are counted. They are not attributed to one project. |
| 5 | Grade progression over 1 year | Domain | Weekly hardest send held at V7 for a year, then V8 and V9. Correct. |
| 6 | Delete the newest session | Persistence | 612 → 611 sessions. |
| 7 | Historical correction | Persistence (B1 and B2 paths) | Works. |
| 8 | Backup and restore | Persistence | 762 KB backup restored in 340 ms. Sessions equal; integrity ok, 0 FK violations. |
| 9 | Cross-discipline recovery | Source | None (**PA26-008**). |
| 10 | Large-history UI responsiveness | Not executable | No device. The domain and store timings above are desktop figures only. |

## Assessment

The data layer and analytics hold up at this scale and are fast.

For an experienced climber the feature is basic:
- no project tracking (a project send is miscounted as a flash);
- no session-quality or load metrics;
- no link to recovery.

These are product limitations. Race Day Dreams does not need to match a specialist climbing app, but the flash miscount is a correctness issue in what *is* shown.

**Journey score: 62 / 100.** Confidence: high.
