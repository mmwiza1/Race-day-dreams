# Coaching simulation baseline (Part 8A)

## How it is produced

`sharedDomain/src/jvmTest/kotlin/org/racedaydreams/domain/coaching025/CoachingBaseline025Test.kt` runs the production engines on deterministic synthetic inputs. It writes two golden files in this folder:
- `coaching-simulation-baseline.txt`: the full inputs and outputs;
- `catalogue-coaching-audit.csv`: one row per catalogue exercise, with its generation, analytics, convention and lower-body classification facts.

Rules:
- The test fails if engine output changes, so Parts 8B–8D can't change coaching behaviour without regenerating the file. Each part regenerates it with `REGENERATE_COACHING_BASELINE=1 ./gradlew :sharedDomain:jvmTest --tests '*CoachingBaseline025Test*' --offline` and explains the diff in its own documentation.
- It is test-only. No production code was changed to make it pass.
- The programme start date is fixed (Monday 4 January 2027); there is no wall clock.

## Profiles and scenarios covered

| ID | Profile or scenario | Engine(s) |
|---|---|---|
| P1 | Beginner, 2×/week, full gym, 45 min | Programme generator |
| P2 | Intermediate, three full-body sessions, hypertrophy | Generator |
| P3 | Strength-focused, four sessions, 75 min | Generator |
| P4 | Hybrid: intervals Tue, tempo Thu, long run Sun + three gym sessions (S1, S4) | Generator scheduling and trade-offs |
| P5 | Half-marathon runner, running first, race on day 42 (S3, S8) | Generator |
| P6 / P6b | Home gym (dumbbells, bench, bands) / bodyweight only (S7) | Generator |
| P7 | Returning after a 10-week break with 12 old heavy sessions (S6) | Generator with and without history |
| P8 / P8b | 30-minute sessions / 20-minute request | Generator, settings validation |
| P9 | Gym-only, five sessions, no running | Generator |
| G1–G6 | Gym Now: full body beginner, upper, lower with dumbbells, bodyweight, focused legs + back, focused arms with rope machine | `GymNowWorkouts` |
| S2a/S2b | High-volume squat + deadlift yesterday, with or without recorded effort | `TrainingRecovery.review`, `hardLowerBodyDates` |
| S5/S5b | Three hard sessions in seven days, with or without effort | `TrainingRecovery.review` |
| S9 | Repeated selection: distinct exercises across six weeks | Generator (every profile) |
| S10 | Incomplete history: pre-0.24 sets with null load basis, setting-only sets, a mobility stretch | `StrengthRecords`, `StrengthVolume`, legacy `StrengthAnalytics` |

## Results against expected behaviour

| Case | Observed | Expected (coaching judgement) | Verdict |
|---|---|---|---|
| P1 beginner | Back squat / RDL, hip thrust, bench, cable row, plank; 2×6–10; 25 of 45 min; no vertical pull or push; no suitability note | Beginner-friendly variants, or a note; both pull planes over the week | Deficient (F25-09, F25-10) |
| P2 / P3 / P9 | Same 5–6 exercises every session; no vertical pull ever; 75-min sessions planned at 32–42 min; 60-min hypertrophy split at 23–30 min, with a two-exercise Push day | Role coverage incl. vertical pull; time budget used; accessory work for hypertrophy | Deficient (F25-09, F25-11) |
| P4 hybrid | Mon/Wed/Fri full body each next to a demanding run; 29 trade-off notes in six weeks; content never adapted | Lower emphasis kept away from the day before quality runs, or reduced; one concise note | Deficient (F25-14) |
| P5 race | Unchanged lower work four days before the race; no race-related trade-off from the generator | Reduced lower volume in race week, with a note | Deficient (F25-15) |
| P5 easy run | Lower work the day before an easy run is not flagged | Not flagged (easy run) | Correct |
| P6 home gym | Goblet squat, hip thrust, DB bench, DB row, plank; no hinge although dumbbells allow RDLs | Dumbbell RDL included | Deficient (F25-09) |
| P6b bodyweight | No pull; honest trade-off note | Note correct; inverted row or bands suggestion would help | Acceptable (honest) |
| P7 return | Programme identical with or without 12 old heavy sessions; full sets from day 1 | Reduced first week after a gap of 3 weeks or more | Deficient (F25-13) |
| P8 30 min | Three exercises, no pull, no core | Compact full body with a pull (e.g. superset) | Deficient (F25-09) |
| P8b 20 min | Rejected | Owner decision | Open (F25-12) |
| G1 beginner | Back squat and bench flagged as above the selected experience, but still chosen | Choose suitable variants first | Deficient (F25-10) |
| G5 legs + back | Barbell row, back squat, block pull, belt squat (alphabetical bias, no vertical pull) | Balanced pattern coverage | Deficient (F25-16) |
| G6 rope machine | Rejected: "Unsupported equipment selection." | A workout | **Defect (F25-01)** |
| S2a / S5 logged effort | "Consider a lighter approach today" / "optional lighter week" | As observed | Correct |
| S2b / S5b no effort | "No programme change is suggested"; no planner warning | An exposure observation without fatigue claims | Deficient (F25-07) |
| Demanding run definition | Progression run: generator yes, recovery no | One definition | Defect (F25-08) |
| S10 mixed basis | 60 kg barbell beats "27 kg each" for split squat PB; volume 696 mixes bases | Separate histories; comparable volume only when known | **Defect (F25-02, F25-05)** |
| S10 setting set | "10 reps at 0 kg" record for a machine-setting set | No load record | **Defect (F25-03)** |
| S10 drop set | Drop set creates rep-at-load records | Policy decision (recommended: no records) | Open (F25-06) |
| S10 mobility | Legacy engine records a stretch; Records doesn't | One engine; no stretch records | **Defect (F25-04)** |

## Limits of this baseline

- It doesn't render screens, so the UI wording of the outputs is covered by the existing UI tests.
- Running-plan interactions are represented by `PlannedWorkout` inputs, not by generating a running plan.
- The recovery cases use only strength evidence; the health-trend inputs are empty.

## After Parts 8B–8D

`coaching-simulation-before-8b.txt` keeps the 8A output unchanged. `coaching-simulation-baseline.txt`
is now the post-8D output and adds week-by-week lines for P5 and P7, and three new profiles: P10
(two half marathons two weeks apart) and P11a/b (adaptive lighter week with and without logged
history). The 8A expectations above were not edited. The scenario-by-scenario before/after
comparison, with what is resolved and what is partial, is in `PART_8B_8D_IMPLEMENTATION.md` §4.
