# Journey R1 — Complete beginner runner (first 5K)

Audit checkpoint A5. Baseline: published 0.26.0-test1 / 39 (`3ac6a252`). All data is synthetic.

## How the steps were executed

| Code | Meaning |
|---|---|
| **UI-CI** | Production UI rendered by the CI screenshot suite at source `16c4ed25` and inspected here. This environment has no emulator, so the audit could not tap through the UI interactively. |
| **Domain** | Production domain code executed by an audit test with deterministic dates |
| **Persistence** | Production SQLite stores and backup/restore on isolated in-memory databases |
| **Source** | Verified by reading production source only |
| **Simulated** | The athlete's behaviour (what they log) is scripted; the app's response is production code |
| **Not executable** | Needs a device, GPS, Health Connect or a person |

Test: `sharedDomain/src/jvmTest/kotlin/org/racedaydreams/audit/Audit026RunningJourneysTest.kt` (`r1BeginnerFirst5K`). It drives the production plan generator, weekly review, session adaptation and readiness through the existing `AdaptiveSimulation` harness. Output: [`evidence/journeys-running.txt`](../evidence/journeys-running.txt).

## Profile and goals

Age 29. No running history. Available Tuesday, Thursday and Saturday, with the long run on Saturday. Goal: finish a first 5K 12 weeks after starting (race on Sunday 28 March 2027). Easy pace about 7:30/km. Limited familiarity with running terms.

**Expected experience:** conservative, time-based running with no early quality sessions; a plan that tolerates missed runs; clear preparation advice; a race day; and sensible guidance after the race, with no claims of readiness or safety.

## Steps

| # | Step | Method | Result |
|---|---|---|---|
| 1 | First launch: choose a starting path | UI-CI (`starting-path-light/dark/large-font`) | Four clear paths: "Train for a race", "Record my runs", "Focus on strength", "Running + strength". Plain language, with a note that choices can be changed later. |
| 2 | Onboarding: week, days, gym days | UI-CI (`onboarding-week*`, `onboarding-review-*`) | Four steps with "Continue". Running and gym days can share a day. Understandable without jargon. |
| 3 | Initial programme | Domain | One plan version. Weeks 1–4 are a **Foundation** phase of three 15-minute runs (45 min a week). The long run is the same 15 minutes. **No quality sessions in all 12 weeks.** The highest week is 80 minutes (week 11), and the taper week is 50 minutes. Conservative and appropriate. |
| 4 | First easy session with preparation | Domain (0.26 suites `PreparationEngine026Test`, `PreparationIntegration026Test`) + UI-CI (`warm-up`, planned workout) | Preparation is optional and collapsed. Beginners get stationary or low-complexity drills and never B-skips. Strides are not prescribed to beginners. |
| 5 | Workouts completed (manual or recorded) | Domain (simulated runner logs each session at RPE 4) | Every planned workout is linked. Weekly totals and the planned-versus-done comparison are correct. |
| 6 | Missed workout (week 2, Thursday) | Domain | The week records 4.0 of 6.0 planned. No review option is offered for a single miss, and the plan is unchanged. The missed run is not made up. Reasonable. |
| 7 | One-week break (week 6: all three runs missed), declared as an interruption | Domain | **No review option is offered.** The return bridge needs a gap of 14 days or more (`WeeklyCoaching.kt:526–540`), and this gap was about 9 days. Week 7's plan *progresses* to 66 minutes, against 59 minutes for the last completed week. Two session proposals in weeks 7–8 were offered and kept. See PA26-030 (Low, coaching-policy disagreement). |
| 8 | Weeks 6–7 at 80% of the planned distance | Domain | Recorded as shortened sessions. No strain trigger, because effort was low. |
| 9 | Progress dashboard | UI-CI (`progress-dashboard*`, `training-trends`) + Domain (A3 running dashboard benchmark) | Weekly minutes and distance are shown, and the empty state is clear. |
| 10 | Race (week 12) | Domain + UI-CI (`race-day`) | The race is recorded, the result is kept, and the race-day screen gives a goal, target average and pacing plan. Its "Not enough comparable evidence yet / Insufficient evidence" wording is honest for a beginner. |
| 11 | After the race | Domain | The weekly review says: "Your race was yesterday. After the race: keep to easy running for a few days … Set your next goal when you feel recovered." **The plan ends on race day:** weeks 13–14 have nothing planned, and the review repeats the race message. Nothing invites setting a next goal from that screen (Source: `OriginalTrainingPlanGenerator.postRace`). |
| 12 | Background GPS recording, lock screen, permission prompts | Not executable | No device. Covered by the A2 GPS source review and the retained `GpsReliability` suite (46,316 checks passed). Physical GPS is still owner acceptance. |

## Data validation

- The coaching harness's own invariants all passed: `FINDINGS [none]`. These include the week-to-week volume cap, no duplicate counting and race-week consistency.
- The race is counted once and planned minutes never exceed the cap.

## Friction and findings

- **PA26-030 (Low, coaching policy):** a 7–13 day break gets no return option, and the next week continues to progress. A conservative alternative would be to repeat the last completed week.
- **Feature gap (part of PA26-007):** after the race there is no follow-on plan and no direct "set your next goal" action, so the plan simply stops.
- No unsupported readiness claims were found. The race screen says completion is not guaranteed.

## Assessment

Clear, conservative and encouraging. The beginner plan is appropriately gentle (time-based, no quality work). The weakest points are a short break that is treated as if it never happened, and the abrupt end after the race.

**Journey score: 80 / 100.** Confidence: medium. The UI evidence comes from CI renders rather than interactive use.
