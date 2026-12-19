# Running audit (checkpoint A2)

Baseline: 0.26.0-test1 / 39 (`3ac6a252`).

Evidence:
- `Audit026RunningPlanMatrixTest`: 96 plans from the production `OriginalTrainingPlanGenerator`, 4 distances × 4 baselines × 3 or 5 days × 8, 12 or 18 weeks. Output `evidence/running-plan-matrix.tsv`.
- `Audit026RunningPlanDetailTest`: week by week, output `evidence/running-plan-detail.txt`.
- The retained suites, run at baseline:
  - Coaching: 29,763 checks
  - RunEngine: 1,059
  - GpsReliability: 46,316
  - SixMonthAthlete: 4,226
  - WeeklyCoaching: 96
  - TrainingRecovery: 321
  - GeographicDreamRoute: 137
  - DreamBasemap: 42
- The 0.26 instrumentation: Run Now, recording, preparation and race flows, executed in CI on this source (UI-CI).

The journeys R1–R3 (A5) execute adaptation over 12–20 simulated weeks.

## 1. Plan generation: what works (Domain, confirmed)

| Property | Result |
|---|---|
| No history (any distance) | Time-based run/walk plans: 15 → 25–30 min over 12 weeks, with lighter weeks every 4th week. The feasibility assessment states plainly that distances can't be planned without history (`PlanFeasibility.kt:124`) |
| Progression | Week-to-week rises after normal weeks are ≤ ~10 %. Rises of 31–34 % appear only when returning from a planned lighter week to the previous level (for example 20.1 → 26.9 km after 25.2 km). This is standard and **not** a finding |
| Lighter weeks | Every 4th week in all plans |
| Taper | 1–2 weeks for 5K/10K and 2–3 weeks for half and marathon. The race week keeps short easy runs |
| Marathon for an intermediate 22 km/week runner (18 weeks) | Peak long run 20.6 km and peak week ~40 km. **The plan says so**: "Your longest run in this plan is 20.6 km. Plans for a Marathon usually build to about 26–32 km" (`PlanFeasibility.kt:138`). Limited preparation is disclosed, not hidden |
| Experienced marathon (55 km, 5 days, 18 weeks) | Peak 71.6 km, long runs 24.8 → 28.6 km repeated six times, threshold then race-pace blocks, 3-week taper. Coherent and conventional |
| Race day | Present in every plan |

## 2. Coaching concerns (Domain, confirmed outputs; interpretation is policy)

- **PA26-011: long-run concentration when an experienced runner chooses few days.** A 55 km/week runner (longest 24 km) who picks 3 days for a 10K gets:
  - a 23.1 km long run nearly every week;
  - weekly totals of 33–43 km;
  - a long run making up 54–70 % of the week (`running-plan-detail.txt`, "10K exp55 3d 12w").

  The generator keeps the historical long run while cutting total volume by about 40 %. Common guidance keeps the long run to a minority share of weekly volume, and a 10K plan rarely needs repeated 23 km runs. Classification: **coaching-policy concern, Low**, confidence Medium. It is not unsafe by construction, because the athlete has run 24 km recently.
- **PA26-012: inconsistent quality-session allocation by frequency.** For the same intermediate runner (22 km/week, half marathon in 8 weeks):
  - 5 days produces **no quality session at all**: 4 × 3 km easy runs plus a long run;
  - 3 days produces a tempo run **every** week.

  Spreading low volume over 5 days makes each run too short for a quality session. The outcome is the opposite of what a user expects from choosing more training days. **Coaching-policy concern, Low.**
- Beginner time-based plans label the third weekly run "Long run" even when it equals the other runs (15 min). This is cosmetic. It is recorded in the UX audit, not as a separate finding.

## 3. Multiple races (feature gap)

Only one race goal exists:
- `UserProfile(raceGoal, …)` holds a single `RaceGoal`;
- the schema has one `race_goal` table.

A user with three half marathons in a month (journey R2) can plan only the first. Later races can be logged as activities but are not planned, tapered or recovered for. **PA26-007, feature gap, Medium priority.** This is not a defect.

## 4. Recording, GPS and recovery after interruption

- **Domain reliability.** GpsReliabilityTestSuite (46,316 checks) covers synthetic delayed batches, gaps, poor accuracy, stationary drift, time and distance consistency, and partial and time-only quality. It passes on this source. This covers **synthetic logic only. Physical GPS reliability is not established by this audit** and remains owner acceptance.
- **Background and process death.** Android uses a foreground service, wake lock, battery-optimisation exemption guidance and staged recovery (0.19–0.22 work). These are verified by source and earlier CI instrumentation only. Real background behaviour on a Galaxy S24 is owner acceptance.
- **H22-07 (still present, iOS only).** After an interrupted recording with fewer than 2 location fixes, iOS offers only **Discard**: `AppleRecordingScreen.kt` gates "Save retained run" on `recovery.pointCount >= 2`. Android offers "Save as time-only run" (`RecordingScreen.kt`, `allowTimeOnly`). The elapsed time of an indoor or no-signal start is lost on iOS. **PA26-005, platform parity gap, Medium.**

## 5. Preparation, race warm-up and mileage

The 9G evidence was reconfirmed by the retained suites:
- the separate race warm-up counts once as running;
- the race result is unchanged;
- no duplicate jog is added;
- B-skip is manual-only;
- treadmill excludes travelling drills.

No new finding.

## 6. Not executable here

- Live GPS on a device, the lock screen and the foreground notification on a phone.
- Health Connect provider behaviour.
- Battery-optimisation dialogs.

These are listed in OUTSTANDING_OWNER_ACCEPTANCE.md.
