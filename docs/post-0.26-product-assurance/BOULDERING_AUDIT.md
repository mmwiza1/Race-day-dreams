# Bouldering audit (checkpoint A2)

Bouldering gets the same depth of audit as running and strength. Capabilities were identified from source before evaluation:
- `sharedDomain/.../climbing/Climbing.kt` and `ClimbingAnalytics.kt`;
- `sharedStorage/.../SqliteClimbing.kt`, `ClimbingArchiveJson.kt` and the backup sections;
- `sharedUi/.../SharedBoulderingHome`, `Session`, `Review`, `Detail` and `History`;
- Android `BoulderingNavigation.kt`;
- the iOS routes `Bouldering`, `BoulderingSession`, `BoulderingReview`, `BoulderingDetail` and `BoulderingHistory`.

Journeys B1–B3 (A5) execute the domain and persistence paths over 8–16 simulated weeks.

## 1. Existing capability inventory

| Capability | Present | Detail |
|---|---|---|
| Entry point | Yes | Strength dashboard link `StrengthLink.BOULDERING` (`SharedDashboards.kt` ~58). No Home, Calendar or tab entry |
| Live session | Yes | `ClimbingDraft` with timer (live when duration is null); survives restart through the draft store |
| Logging a past session | Yes | Draft "Logged for" a past date, then the review step corrects date, time, location and notes |
| Problems | Yes | Up to 300 per session; grade or ungraded; attempts 1–999; outcome Flash, Sent or Not sent; optional name (≤ 80 characters) |
| Grade systems | Yes | V-scale and Fontainebleau. Approximate conversion exists, but analytics deliberately do not convert (other-system problems are counted separately) |
| Edit and correct a saved session | Yes | Detail screen: add, edit and remove problems; "Cancel corrections"; discard with confirmation |
| Delete | Yes | With confirmation |
| History | Yes | `BoulderingHistory` |
| Analytics | Yes | Over 4 weeks, 12 weeks, 6 months or 1 year: sessions, climbing time, problems, attempts, sends, flashes, hardest send per system, grade distribution (tried and sent), weekly hardest-send progression chart, 3 most recent sessions |
| Progress tab | Conditional | The Progress "Bouldering" tab appears only once at least one session exists (`SharedDashboards.kt` ~271) |
| Backup and restore | Yes | `climbing` backup section (envelope v14+), restored through `replaceFromBackup` |
| Android and iOS | Both | Shared UI; the same five routes on each platform |
| Personal records | Partial | "Hardest send" per system within the period; no all-time record list |
| Recovery, coaching, calendar or Home integration | **No** | Zero references to climbing in `domain/recovery`, `domain/coaching`, `domain/preparation`, `domain/presentation` (Today, Calendar) or strength generation (Source, grep) |
| Projects across sessions | **No** | A problem exists only inside one session; there is no persistent problem or project identity |
| Session effort or intensity | No | No RPE or perceived effort per session |
| Climbing type (board, gym, outdoor) | No | A free-text location only |

## 2. Assessment by user level

- **Beginner (B1).** Logging is straightforward: add a problem, pick a grade or "Ungraded", tap + for attempts. The outcome labels are plain. Two things may confuse a newcomer:
  - "Flash" means "sent on the first attempt **of this session**" (`Climbing.kt:136`). In climbing usage a flash means the first ever attempt with no prior beta. **PA26-010 (terminology, Low).**
  - Discovering bouldering requires opening Strength first. **PA26-009 (discoverability, Medium).**
- **Intermediate (B2).** The distribution, progression and recent views give meaningful feedback. However, a weekly climbing workload of 2–3 sessions plus strength work is invisible to recovery guidance and to Calendar or Today. Strength generation can schedule heavy pulling the day after a hard climbing session without any note. **PA26-008 (cross-discipline feature gap, Medium).**
- **Experienced (B3).** There is no way to track a named project across sessions: attempts accumulate per session only, with no send date for a project. Projects are the central climbing workflow for performance climbers. **PA26-010 (feature gap, Low–Medium).** This is a gap, not a defect. Race Day Dreams is not expected to reproduce a specialist climbing logbook.

## 3. Defects

No functional defect was found in the existing bouldering features by source review and the retained tests. Journeys B1–B3 execute them. Validation is consistent:
- a flash requires exactly 1 attempt;
- problem IDs are unique;
- limits are explained in plain messages.

## 4. Coverage

| Area | Coverage |
|---|---|
| Domain and persistence | Retained shared tests plus journeys B1–B3 (A5) |
| UI | The canonical CI screenshots of the bouldering pages (reviewed in A4) |
| Physical device | Not executed |
