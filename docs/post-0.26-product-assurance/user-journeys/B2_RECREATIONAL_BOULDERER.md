# Journey B2 — Recreational boulderer with complementary strength

Audit checkpoint A5. The step codes are defined in [R1](R1_BEGINNER_RUNNER.md#how-the-steps-were-executed).

- **Test:** `Audit026JourneyPersistenceTest.b2RecreationalWithStrength`
- **Output:** [`evidence/journeys-persistence.txt`](../evidence/journeys-persistence.txt)

## Profile and goals

- Age 32, intermediate climber.
- **Climbing:** 2–3 sessions a week of 100 minutes each, for 12 weeks. Grades climb from V2 to V6. Week 8 is missed.
- **Strength:** two sessions a week, pull-ups on Wednesday and overhead press on Friday.

**Expected experience:**
- Grade progression is visible.
- Climbing and strength sit together sensibly.
- Upper-body recovery is considered.
- Corrections are easy.

## Steps

| # | Step | Method | Result |
|---|---|---|---|
| 1 | Repeated session logging (28 sessions, 280 problems) | Persistence | All 28 sessions saved. |
| 2 | Grade progression | Domain | The weekly hardest send rises V2 → V3 → V4 → V5 → V6. The missed week shows as "-/0". The distribution covers V2–V6, with V6 attempted 15 times and sent twice. Correct. |
| 3 | Attempts and sends | Domain | 728 attempts, 207 sends, 84 flashes. These match the generated data. |
| 4 | Complementary strength (pull-up and overhead press) | Persistence + Domain | 22 strength workouts, 66 working sets and 5 record points, saved through production `saveActual`. Bodyweight pull-ups are saved without a load convention. |
| 5 | Upper-body recovery interaction | Source | **None.** Strength recovery and readiness do not see climbing sessions. A V6 session followed by heavy pulling the next day gets no caution (**PA26-008**). |
| 6 | Missed week | Domain | Shown as a gap. No coaching consequence, because climbing has no plan. |
| 7 | Historical correction (a "not sent" changed to "sent") | Persistence | Updated in place. The analytics include it. |
| 8 | Combined history | Source + UI-CI (`history`, `calendar-*`) | The History screen and the strength/climbing analytics are separate. **Calendar and Home do not show climbing.** |
| 9 | Backup and restore | Persistence | The 50 KB backup restored equal climbing sessions **and** equal strength sessions (22); integrity ok, 0 FK violations. |

## Assessment

Logging, grade progression and backups are solid. There is no cross-discipline intelligence:
- Climbing load is invisible to strength recovery and to the training calendar.
- The app records both activities but does not relate them.

That is a feature gap, not a defect. The app makes no claim about climbing recovery.

**Journey score: 68 / 100.** Confidence: high for persistence and domain.
