# Journey B1 — First-time boulderer

Audit checkpoint A5. The step codes are defined in [R1](R1_BEGINNER_RUNNER.md#how-the-steps-were-executed).

- **Test:** `sharedStorage/.../audit/Audit026JourneyPersistenceTest.b1FirstTimeBoulderer`. It uses the production `SqliteClimbing`, `ClimbingAnalytics`, application backup and application restore, all on in-memory databases.
- **Output:** [`evidence/journeys-persistence.txt`](../evidence/journeys-persistence.txt).

## Profile and goals

- Age 26. No climbing experience.
- One session a week for 8 weeks, 75 minutes each.
- Grades VB to V2, plus some problems left ungraded.
- Unfamiliar with grades and terms such as "flash" and "send".

**Expected experience:**
- Find bouldering easily.
- Log a session without help.
- Understand what was recorded.
- See progress over time.
- Correct mistakes.
- Not lose an interrupted session.

## Steps

| # | Step | Method | Result |
|---|---|---|---|
| 1 | Discover bouldering | UI-CI (`starting-path`, `strength-home`, `bouldering-empty`) + Source | There is no bouldering starting path. Bouldering sits inside Strength, so a first-time climber has to know to look there (**PA26-009**). Home and Calendar do not show climbing (**PA26-008**). |
| 2 | First session: add problems | UI-CI (`bouldering-session`) + Persistence | The live session screen shows "Climbing for", Attempts / Sends / Flashes, and "Add problem" and "Finish and review". Six problems are saved per session: 2 flashes, 2 sends after 3 attempts, and 2 not sent, one of them ungraded. |
| 3 | Grade terms | UI-CI + Source (`ClimbOutcome` labels "Flash", "Sent", "Not sent") | "Flash" is shown as a total and explained on the analytics screen as "Sent on the first attempt", but there is no first-use explanation of grades. The labels are short and plain. |
| 4 | Interrupted session (week 4) | Persistence | The draft survives a new store instance (an app restart): 3 problems, duration null. Finishing saves the session and clears the draft in one transaction. |
| 5 | Repeated Save tap | Persistence | `saveNew` with an identical session does nothing (no duplicate). |
| 6 | Correct a wrong grade (week 3) | Persistence | `update` replaces the session in place. |
| 7 | Invalid inputs | Domain | All four are refused with clear messages: 0 attempts, a "flash" after 2 attempts, a session under 1 minute, and the unknown grade V20. |
| 8 | Progress (4 and 12 weeks) | Domain + UI-CI (`bouldering-home-analytics`) | 12 weeks: 8 sessions, 600 min, 48 problems, 128 attempts, 32 sends, 16 flashes, highest V2, 8 ungraded. The weekly hardest send runs V0 → V1 → V2. The grade distribution is correct. |
| 9 | Recovery guidance | Source | None. Climbing does not feed readiness or recovery (**PA26-008**). |
| 10 | Backup and restore | Persistence | The 7 KB backup restores to equal sessions with the V-scale preference kept; integrity ok, 0 FK violations. |
| 11 | Restore while a climbing draft is unsaved | Persistence | Refused with "Save or discard the unsaved bouldering session before replacing app data." The draft is kept and no sessions are written. |

## Assessment

Once found, logging is simple and robust: drafts survive, repeated saves are harmless, edits work, the analytics are correct and backups are lossless. The empty-state cosmetic "Climbing time · None" was noted in A2.

The weak points are discoverability and integration with the rest of the app:
- A first-time climber who chose "Train for a race" or "Record my runs" gets no pointer to bouldering.
- Climbing is not part of their day on Home or Calendar.

**Journey score: 70 / 100.** Confidence: high for persistence and domain, medium for UI.
