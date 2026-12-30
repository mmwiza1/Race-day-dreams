# Journey S3 — Advanced, data-focused lifter

Audit checkpoint A5. The step codes are defined in [R1](R1_BEGINNER_RUNNER.md#how-the-steps-were-executed).

**Tests:**
- `Audit026StrengthJourneysTest.s3AdvancedLifter` (domain)
- `sharedStorage/.../audit/Audit026JourneyPersistenceTest.s3StrengthHistoryRoundTrip` (persistence)

**Outputs:** [`evidence/journeys-strength.txt`](../evidence/journeys-strength.txt) and [`evidence/journeys-persistence.txt`](../evidence/journeys-persistence.txt).

## Profile and goals

| Item | Value |
|---|---|
| Age | 40 |
| Programme | Strength goal, experienced, 5 sessions a week (Mon, Tue, Wed, Fri, Sat) of 75 min, full gym |
| Synthetic history | 4 years, 1,040 sessions |
| Journey length | 16 weeks |
| Wants | Trustworthy analytics, efficient logging of complex sessions, long-term trends |

## Steps

| # | Step | Method | Result |
|---|---|---|---|
| 1 | Large-history loading | Domain + Persistence | 1,120 sessions written through the production `SqliteGymExecutions.saveActual` in 266 ms; full read in 72 ms (desktop). The whole 16-week domain simulation with history took 284 ms. |
| 2 | Programme generation | Domain | Upper/Lower/Push/Pull/full-body blocks. The lighter week explains "follows 208 consecutive weeks … averaging RPE 8". |
| 3 | **Session length** | Domain | **52 of 80 sessions estimated below 75% of the requested 75 min.** Push 3 is about 50 min and Pull 4 about 49 min. The programme note blames equipment: "because few suitable exercises fit the selected equipment … add equipment". This user has a **full gym**, so the explanation is wrong. Confirms **PA26-002**. |
| 4 | Warm-up ramps from history | Domain | Bench at 85.5 kg working: 37.5×5, 55×3, 67.5×2. Correct basis ("recent comparable sets"). |
| 5 | Progression | Domain | 136 increase suggestions and 9 "reduce" suggestions. Bench 100 → 111 kg over 16 weeks. |
| 6 | Drop sets, warm-ups and unilateral sets | Persistence (drop stages every 7th session, warm-up first set) + A3 fixture | Drop and warm-up sets are excluded from working sets and PBs. Unilateral per-side volume matches the hand calculation (A3). |
| 7 | Machine settings, assisted, timed and distance exercises | Domain (0.25 suites, A3) | Not re-run as a journey. Existing suites cover the settings label rule (never kilograms). |
| 8 | Historical edit (+100 kg on one old session) | Persistence + Domain | Record points dropped from 532 to 319: one implausible PB suppresses later "new best" points, as designed. |
| 9 | Delete that session | Persistence + Domain | Record points return to 532. Workouts 1,120 → 1,119. PBs recalculate correctly. |
| 10 | Draft restoration | Domain (existing `StrengthDrafts` contracts) | Not re-executed here. |
| 11 | Backup and restore | Persistence | 3.31 MB backup. Restore took 658 ms. Sessions equal, records and working sets equal, `integrity_check` ok, 0 FK violations. |
| 12 | Long-term analytics | Domain + A3 performance | 12-week dashboard and engine agree (60 workouts / 1,054 working sets). Stress-fixture timings are in A3 (snapshot median 8.8 ms). |

## Findings

- **PA26-002 (Medium)** confirmed with the strongest evidence so far: 65% of sessions are short, and the note misattributes the cause to equipment.
- **PA26-006 (Low):** e1RM duplicates between variants. Already known.

## Assessment

The analytics are trustworthy:
- recalculation after edits and deletes is correct;
- the backup round-trip is lossless;
- large histories are fast on desktop.

Two things hold the profile back:
- sessions are much shorter than requested, with a misleading explanation;
- the S3 run did not re-exercise every complex logging mode as a journey (existing suites cover them).

**Journey score: 78 / 100.** Confidence: high.
