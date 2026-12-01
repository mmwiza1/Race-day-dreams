# Part 2 · Running programme correctness

**Branch:** `feature/0.20-coaching-correctness`, from main `b3c13c32597c9cebb6a99f97462c13d9fd1c3d0e`
(published 0.19.0-test1 / 32).

**Commits:**
- [`47aee1e6`](https://github.com/mmwiza1/Race-day-dreams/commit/47aee1e6): scheduling and returning-runner fixes;
- [`2245bb54`](https://github.com/mmwiza1/Race-day-dreams/commit/2245bb54): readiness after short breaks, wording and regression tests;
- the documentation commit that adds this file.

**Status:**
- Not merged, the version is unchanged and nothing is published.
- Stop for owner review before Part 3.
- All examples are synthetic athletes run through the production generator. They are software
  outcomes, not predictions or injury claims.

## 1. Confirmed root causes

| Defect | Source | Mechanism |
|---|---|---|
| **Monday quality loss** | December 2026 audit (4.3) | `ConstraintScheduler.select` chose each week's quality day without knowing the previous week. Monday was at least two days from that week's Sunday long run, so it was eligible, and being first it won ties. `OriginalTrainingPlanGenerator` then cancelled it for following the *previous* Sunday's long run by one day, and never tried another day. This repeated every week, giving 0 sessions in 26 weeks against 19 without Monday. |
| **Returning-runner volume** | Engineering audit (60 km/week) | `BaselineEngine` averages only weeks *with* recorded runs; weeks without records are deliberately not zero. After a break, that average still described the runner's earlier running. The generator started from it, and its `returning` flag only suppressed quality for three weeks. A break with no comeback run yet was not detected at all. |
| **Readiness reset by a short break** | Found in Part 2 testing | `consistentWeeks` counts consecutive weeks back from the latest run. One empty calendar week (for example a 9-day break) reset it to 1, so readiness fell to "none" and the *whole* plan lost its structured sessions. |
| **Misleading wording** | Found in Part 2 testing | Long-run text said "from your recent longest run (12 km)" when 12 km was a restart below a 20 km longest. "Starting … weekly evidence" labelled the restart as evidence. Easy runs did not say why a due session was missing. |

## 2. Implementation decisions

1. **Scheduler knows the previous demanding day.**
   - `ConstraintScheduler.select` takes `previousDemanding`; a quality day must be two or more days
     after it, so another eligible day is chosen.
   - Long-run placement is unchanged: the generator still moves a long run that follows too
     closely, and explains the move.
   - The scheduler adds a cost only when a long run could not be moved, so a week keeps its long
     run rather than trading it for a session.
   - The generator's cancellation check remains as a safeguard.
   - Deterministic: the same inputs give the same plan, which is tested.
2. **Explaining a missing session.** When a week wanted a session but no day fitted, every easy run
   in that week says so.
3. **Returning runners (`ReturningRunner`).** An interruption is 14 or more days without a recorded
   run: a gap ending within six weeks, or no run since 14 or more days before the start.
   - **Restart:** the plan restarts at a fraction of the earlier (availability-adjusted) weekly
     volume and longest run, then rebuilds with the generator's existing bounded growth (about 7% a
     week, 0.5–3 km, with every fourth week lighter).
   - **Target:** the earlier level stays the volume target, because the volume cap is computed from
     it. Historical ability is kept as the goal, not used as the starting point.
   - **Recent running credit:** complete weeks run since the break raise the restart, up to the
     earlier level. A single comeback run never does: it is not a complete week.
   - **Manual baselines:** a manually stated weekly volume reviewed within 21 days is the runner's
     own current number and is not reduced.
   - **Missing records:** these are not treated as confirmed inactivity. The note asks the runner to
     update their recent running if they ran without recording it.
   - **Strength training:** it is not counted as running conditioning.
4. **Restart fractions (product heuristics):**

   | Break | Fraction | Rationale |
   |---|---:|---|
   | Under 14 days | none | Existing returning threshold. Short breaks need no volume change. |
   | 14–27 days | 60% | Middle of the commonly advised 50–75% restart after a 2–4 week break. |
   | 28–55 days | 50% | Lower end of that range, because fitness loss grows after about 4 weeks. |
   | 56 days or more | 35% | Longer breaks. Reported VO2max losses of about 6% at 4 weeks and 19% at 9 weeks support a clearly lower start. |

   Sources:
   [RunnersConnect: coming back after a long break](https://runnersconnect.net/return-to-running/);
   [TrainRight: returning after time off](https://trainright.com/?p=26097);
   [Runner's Blueprint: miles after a long break](https://runnersblueprint.com/?p=18795).
   Daniels' published table could not be confirmed and is not cited. These fractions are documented
   heuristics for owner review (section 8), not research-derived constants.
5. **Readiness after a break.**
   - **Built consistency kept:** readiness uses the consecutive weeks built *before* the latest
     break (if it ended within six weeks), so an interruption does not erase readiness for the
     whole plan.
   - **Returning weeks still easy:** after 14 or more days, the first three weeks stay easy, with no
     strides in week one. This was already the rule.
6. **0.19 recording quality.** This needed no generator change, and it is now tested:
   - Partial and time-only runs are runs, so they are never inactivity and never create a break.
   - Their distance is absent, so a week containing one has unknown distance and does not lower
     the average.
   - Reconciled duplicates count once (`PhysicalRunSessions`).
   - Legacy and imported runs are unchanged.

## 3. Before and after

Same synthetic inputs, generated by baseline `b3c13c32` and by this branch.

**Quality sessions in 26 weeks (December audit athletes, Sunday long run):**

| Running days | Before | After |
|---|---:|---:|
| Tue Thu Sat Sun (10K, half, marathon) | 19 | 19 |
| Mon Wed Fri Sun | **0** | 19 |
| Mon Thu Sun | **0** | 19 |
| Mon Tue Thu Sun, Mon Wed Sun | **0** | 19 |
| Mon–Thu, Sat, Sun (experienced; intermediate) | **0**; **0** | 19; 14–18 |

The intermediate runner on six days averages about 5–6 km a run. Some of those days are too short
for a session and keep strides instead, as the existing session-fit rule intends.

**Returning runner (half marathon, Mon/Tue/Thu/Sat/Sun, earlier 8 weeks at 60 km, longest 20 km):**

| Break before the plan | Before: first full week / long | After: first full week / long | Sessions, before → after |
|---|---|---|---|
| None (consistent) | 63.0 / 21.0 | 63.0 / 21.0 | 0 → 20 |
| 9 days | 63.0 / 21.0 | 63.0 / 21.0 | 0 → 19 |
| 15 days | 63.0 / 21.0 | 38.4 / 13.2 | 0 → 19 |
| **20 days + one 3 km run (audit)** | **63.0 / 21.0** | **38.4 / 13.2** | 0 → 19 |
| 29 days | 63.0 / 21.0 | 32.2 / 11.0 | 0 → 18 |
| 57 days | 63.0 / 21.0 | 22.5 / 7.7 | 0 → 0 |

The "before" session counts are 0 for every row only because of the Monday defect.

At 57 days, runs stay too short for a session (about 4–6 km) for the first ten weeks.

**Audit case progression after the fix (km/week / long run):**
- Weeks 1–4: 38.4/13.2, 41.3/14.5, 32.8/11.6 (cutback), 44.0/16.0.
- Weeks 5–8: 47.1/17.5, 50.2/19.0, 40.0/15.2 (cutback), 53.2/20.0.
- The plan then builds back towards about 78 km.

**Returning hybrid athlete:**
- **Profile:** sub-2:00 half, earlier 32 km/week over 3 runs (longest 14 km), 20 days off, one 4 km
  run, gym on Tuesday, Wednesday and Friday, Monday long run.

| Days | Before: wk1 / long, peak, sessions | After: wk1 / long, peak, sessions |
|---|---|---|
| Mon, Thu | 20.8 / 14.0, 28.0, 0 | 12.5 / 8.4, 28.0, 0 (two days: easy with strides) |
| Mon, Thu, Sat | 28.8 / 14.4, 37.6, **0** | 17.3 / 8.7, 37.6, **14** (from week 4, never on Monday) |

Historical ability is kept: the peak is unchanged.

## 4. Coaching explanations (examples from generated plans)

- **Restart:** "You averaged about 60.0 km a week before 20 days without a recorded run. The plan
  restarts at about 36.0 km and builds back gradually; that earlier level stays the target, not the
  starting point. If you kept running without recording it, update your recent running and rebuild
  your plan."
- **Fewer days:** "…(about 20.8 km for your 2 running days)."
- **Recent running credited:** "It starts higher than after a full break because you have already
  run about 45.0 km in a week since." This appears only when recent weeks raised the restart.
- **Long run:** "Long runs restart at about 8.4 km after your break (your longest before it was
  14.0 km) and build back gradually…"
- **No session that week:** "No structured session this week: no running day leaves at least two
  days' recovery from the long run and the previous demanding run, so every run stays easy."
- **Wording kept:** "Your recent running supports one structured session a week" now appears only
  on an actual session (tested).

## 5. Consistency review (affected paths)

- **Weekly totals:** they match the week's budget or carry the existing shortfall note. Unchanged
  logic, covered by existing tests.
- **Volume target:** "Busiest week" text and the volume cap both use the earlier level. The restart
  is stated separately.
- **Long runs:** they follow the reduced recent longest under the existing 10%-per-30-days guide.
  The general-fitness maintenance hold rebuilds to the earlier longest after a break.
- **Taper:** the length decision (marathon 21 days at 45 km or more) uses the earlier level, so a
  break does not shorten an established runner's taper.
- **Session eligibility:** effective frequency (audit R-02), readiness (now across breaks),
  returning weeks, taper and the 20-week window are all unchanged except the break fix.
- **Readiness card (`PlanFeasibility`):** it reads the generated plan's volumes, so it reflects the
  lower restart automatically. Not otherwise changed.
- **Programmes kept:** Zone 2 and general fitness are unchanged and tested to stay easy-only.
  - **Correction (Part 3):** an earlier version of this line also listed NHS Couch to 5K. The app has
    no NHS programme. Its beginner run/walk progression is original; see
    `LICENCES_AND_ATTRIBUTION.md`.

## 6. Tests and results

- **New: `CrossWeekSchedulingTest` (6 tests).**
  - The original defect, for 3 distances × 4 Monday patterns × 2 athletes (19 each).
  - **The matrix:** over 500 plans across:
    - every 3–5 day pattern and every long-run weekday;
    - 5K, 10K, half and marathon;
    - Balanced and Performance;
    - Monday and Wednesday starts.

    For each plan it asserts:
    - demanding runs at least two days apart, including across weeks;
    - identical regeneration;
    - sessions present whenever a day two or more days from the preferred long day exists;
    - an explanation whenever a plan has none.
  - Blocked days that leave no place, with the explanation.
  - Zone 2, general fitness and two-day programmes stay easy-only.
  - Gym days.
  - The scheduler's own previous-day rule.
- **New: `ReturningRunnerTest` (11 tests).**
  - The audit scenario and breaks of 0, 9, 15, 21, 29 and 57 days, with fraction boundaries.
  - No comeback run (16 days), and stale history beyond the existing 21-day recency (run/walk).
  - A single comeback run against a complete recent week.
  - Fewer days, and a recently reviewed manual baseline.
  - Partial and time-only recordings that fill a break, and reconciled duplicates.
  - Unknown history.
  - The returning hybrid athlete (two and three days).
- **Results:**
  - `:sharedDomain:jvmTest`: 674 passed, 0 failed. Existing tests are unchanged, including the
    plan-safety and generation contracts.
  - `:domain:test`: all suites passed (`CoachingTestSuite` 29,560 checks, `WeeklyCoachingTestSuite`
    96, `TrainingRecoveryTestSuite` 321).
  - `:sharedUi:testDebugUnitTest` passed, `:app:compileDebugKotlin` passed, and the format check
    passed.
- **Platforms:** Android and iOS both generate plans through
  `SharedCoachApplicationServices` → `RunningPlanCoordinator` → `OriginalTrainingPlanGenerator`
  (shared `commonMain`). No platform code changed.
- **iOS and CI:** the one manual "Shared Android and iOS checks" run (46721775190), with one re-run
  of its failed jobs, compiled and passed the new tests on Kotlin/Native (`:sharedDomain:iosX64Test`)
  and the Android shared tests in both attempts. It still ended as failed because of two UI checks
  that do not involve coaching: the same Android gym-screen test timed out in both attempts, and
  the iOS workout-persistence UI step hit its 16-minute limit in both. Details are in the handover.

## 7. Known limitations

- **Restart levels:** they are product heuristics within published coaching ranges, not
  individually validated. Their real-world tolerance is unverified.
- **Interruptions are only detected from recorded runs.** Missing synchronisation looks the same as
  a break. The plan says so and offers the manual correction.
- **Unlogged cross-training:** it is not credited.
- **Greedy scheduling, week by week:**
  - With running days and a preferred long-run day that leave no day two or more away from it (for
    example Mon, Sat and Sun with Sunday long runs), the plan keeps the long run and explains that
    there is no session, rather than moving the long run every week.
  - A plan-level choice between these is a policy question (section 8).
- **Two-day programmes:** they still get strides rather than sessions, which is the existing
  readiness rule.
- **After an 8-week break:** sessions wait until runs are long enough to hold one, often beyond the
  first ten weeks.

## 8. Outstanding coaching-policy decisions (owner)

1. **Restart fractions:** confirm 60%, 50% and 35%, or set others.
2. **Long-run preference:** when the preferred long-run day blocks every session (section 7),
   should the long run move to make room for one?
3. **Manual baselines:** should a manually stated weekly volume older than 21 days, combined with a
   recorded break, be reduced? It currently is.
4. **Two-day plans:** whether they should ever get structured sessions (audit R-02 territory).

## 9. Recommended Part 3 scope

- Long-run share and distribution policy, including the half-marathon share noted in the
  December audit.
- Plateau variation in long build phases.
- Beginner recovery weeks for time-based plans.
- Broader session variety.
- Plan-level (rather than week-by-week) placement when preferences conflict.
- Clearer readiness-card limits (audit R-06).
- A six-month adaptive athlete simulation, once the policy decisions above are settled.
