# Journey R2 — Intermediate hybrid runner (three half marathons in about a month)

Audit checkpoint A5. The step codes (UI-CI, Domain, Persistence, Source, Simulated, Not executable) are defined in [R1](R1_BEGINNER_RUNNER.md#how-the-steps-were-executed).

Test: `Audit026RunningJourneysTest.r2HybridThreeHalfMarathons`. Output: [`evidence/journeys-running.txt`](../evidence/journeys-running.txt).

## Profile and goals

| Item | Value |
|---|---|
| Age | 35 |
| Recent 10K | 56:00 (manual result) |
| Running history | 8 weeks at about 22 km per week, 3 runs a week, long run about 9 km |
| Running days | Monday, Thursday and Saturday; long run on Saturday |
| Strength days | Tuesday (heavy legs), Wednesday (upper body), Friday (full body) |
| Races | Half marathons on 25 April, 9 May and 23 May 2027 |
| Target | Under 2:00 for the first half marathon |

**Expected experience:**
- A plan that builds durable endurance alongside three gym sessions.
- Recovery-aware guidance after heavy leg days.
- A sensible taper.
- Racing three halves two weeks apart without the plan treating each race as a brand-new build.

## Steps

| # | Step | Method | Result |
|---|---|---|---|
| 1 | Existing history and 10K result as the baseline | Domain | The plan started at 22.1 km with a 9.9 km long run, matching the history. |
| 2 | Programme with three gym days | Domain + UI-CI (`onboarding-week`, `home-hybrid`, `gym-running-support`) | Phases: Endurance in weeks 1–10, Race-specific in weeks 11–14, Taper in weeks 15–16. Quality sessions: tempo in weeks 1–10 and 12; race pace in weeks 11 and 13–15. Volume rises from 22 to 34 km, with lighter weeks 4, 8 and 12. The long run peaks at 16 km. Sensible for this runner. |
| 3 | Heavy lower-body sessions the day before quality runs | Domain (harness `gym(hardLegs)`) + Source (`WeeklyCoaching` strength-interference channel) | No recovery-check failures. UI-CI `weekly-review` shows "Strength interference: worth reviewing". |
| 4 | Duplicate imports of the long run (weeks 2–3) | Domain (`duplicateImport=true`) | Counted once. The harness duplicate check passed. |
| 5 | Treadmill and Health Connect imports | Source + existing suites | Not executed as a journey. Health Connect needs a device. The A3 integration review covers reconciliation. |
| 6 | Missed Thursday (week 9) | Domain | 23.7 of 31.6 km done. No change offered, which is reasonable. |
| 7 | One-week interruption (week 11) | Domain | Week 11 had 0 km against 33.8 planned. The return bridge was not offered (gap under 14 days). Week 12 was already planned lighter, and week 13 resumed at 34 km. See PA26-030. |
| 8 | Taper and race 1 (25 April) | Domain + UI-CI (`race-day`) | Taper in weeks 15–16, race recorded, post-race guidance given. |
| 9 | **Set race 2 the day after race 1 and regenerate** | Domain | The new plan's first week has a **TEMPO_THRESHOLD_RUN on Monday 26 April, the day after the half**, then a **20.3 km long run on 1 May**: 6 days after race 1 and 8 days before race 2. That week totals 29.1 km, while the race weeks are labelled "Taper". |
| 10 | Race 2 (9 May), then set race 3 and regenerate | Domain | Same pattern: **a tempo on 10 May (the day after the half)** and a **20.6 km long run on 15 May**, 8 days before race 3. |
| 11 | Race 3 (23 May) and after | Domain | Post-race message only; nothing is planned afterwards. |
| 12 | Only one race goal at a time | Source (`UserProfile.raceGoal`, single `RaceGoal`) | The runner cannot enter the three races up front, so the plan cannot reason about the series (PA26-007). |

## Data validation

- Weekly totals include each race exactly once.
- The race-result distance stays 21.1 km while recorded weekly distance includes the extra running (the harness and `PreparationEngine026Test` 23.1 km case).
- Harness invariants: `FINDINGS [none]`.

## Findings

- **PA26-025 (High, coaching correctness):** after a race, a regenerated plan schedules a threshold session the next day and a near-half-marathon long run inside the recovery window. This contradicts the app's own post-race guidance for a half marathon, *"keep to easy running for about a week, and avoid hard sessions for about ten days"* (`OriginalTrainingPlanGenerator.kt` `postRace`).
  - The generator assumes "your new plan starts from your recent running" and ignores a race completed yesterday.
  - Any runner who races and then immediately sets the next race is exposed, which is exactly the multi-race pattern.
- **PA26-007 (Medium, feature gap) confirmed:** only one race goal at a time. Multi-race seasons have to be entered race by race, which triggers PA26-025.
- **PA26-030 (Low):** a 7-day interruption gets no return option.
- **PA26-029 (Low, UX):** the weekly review headline says "Something may need adjusting" while the recommendation reads "No adjustment required" (UI-CI `weekly-review.png`; `SharedWeeklyReviewContent.kt:59` and `:100`).

## Assessment

Up to the first race, the hybrid build is good: sensible volume, phase structure, gym days alongside runs and correct duplicate handling. The multi-race season is the weak point. A single goal plus a regenerated plan that ignores the race just run produces prescriptions this runner should not follow.

**Journey score: 62 / 100.** Confidence: high for the domain results, medium for the UI.
