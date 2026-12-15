# Journey S2 — Intermediate gym athlete

Audit checkpoint A5. The step codes are defined in [R1](R1_BEGINNER_RUNNER.md#how-the-steps-were-executed).

**Test:** `Audit026StrengthJourneysTest.s2IntermediateGym`. Output: [`evidence/journeys-strength.txt`](../evidence/journeys-strength.txt).

## Profile and goals

| Item | Value |
|---|---|
| Age | 35 |
| Goal | Strength |
| Experience | Intermediate |
| Sessions | 3 per week (Mon/Wed/Fri), 60 minutes each |
| Equipment | Full gym (barbell, dumbbell, machines, Q-Rope, rower) |
| Length | 16 weeks |
| Starting loads | 60 kg on barbell lower-body lifts, 20 kg on the others |
| Simulated capacity | Grows about 1.5% per week |

**Expected experience:** realistic programming, efficient logging, numeric warm-ups, consistent analytics and useful progression.

## Steps

| # | Step | Method | Result |
|---|---|---|---|
| 1 | Programme generation | Domain + UI-CI (`strength-programme-preview`, `strength-programme-builder`) | Three 6-week blocks. Blocks 2 and 3 note a lighter week 6 "because this block follows 6 / 12 consecutive weeks … not a measurement of fatigue". Honest wording. |
| 2 | Heavy lower, upper and full-body sessions | Domain | Full-body rotations: back squat, bench, cable row, hip thrust, lat pulldown, RDL, overhead press, split squat, plank. Estimated 52–58 min for 60 min. 3 of 48 sessions fell below 75% of the requested time. |
| 3 | Preparation resistance recommendations | Domain | Back squat at 60 kg working gives 25 kg × 5 then 37.5 kg × 3. Bench at a 20 kg working load is qualitative ("-×5", just the bar), which is correct. Cable machine ramps are numeric. Standard preparation is 711–735 s. |
| 4 | Saving warm-up sets; rest timer | Domain (0.26 `PreparationIntegration026Test`) + UI-CI (`gym-warmup`, `gym-rest-timer`) | Warm-up sets are excluded from working-set totals and PBs (A3 fixture). Covered by existing suites, not re-executed here. |
| 5 | Progression over 16 weeks | Domain | 104 increase suggestions, 5 "reduce" suggestions when sets fell short, and 138 holds. Back squat went 60 → 76.5 kg and RDL 60 → 69 kg. Plausible and conservative. |
| 6 | Gym Now (45 min lower body) | Domain | 5 exercises: back squat, hip thrust, single-leg RDL, plank, standing calf raise. Replacing back squat offers 6 options (belt squat, goblet squat, kettlebell goblet squat, …). Good. |
| 7 | Q-Rope (Gym Now, 30 min upper body, Q-Rope plus bodyweight) | Domain | **Only 2 exercises** (push-up, prone Y raise). This is known from A2 (PA26-004 / F26-28). |
| 8 | Rowing machine logging | Domain (0.26 catalogue suites) + A2 sweep | Duration only. Excluded from strength volume. |
| 9 | Equipment configuration change; historical edit | Domain (0.25 suites `F25-29/30`) + Persistence (S3 round-trip) | Configuration histories stay separate. Edits recalculate records (see S3). |
| 10 | New PBs and muscle exposure | Domain | 353 record points. The Today summary reports 7 recent PB exercises. Dashboard and engine agree over 12 weeks: 36 workouts, 560 working sets. Muscle shares are reported, with secondary exposure kept separate. |
| 11 | Mobility shortcut | UI-CI (`mobility`) + Source | Present after strength sessions. |

## Findings

- No new defects. **PA26-002** shows up mildly (3 of 48 sessions under 75%). **PA26-004** confirmed for Q-Rope.
- Weakness: Q-Rope-only sessions are too short to be useful (existing finding).

## Assessment

This is the best-served profile. Programming, numeric warm-ups, progression, Gym Now substitution and analytics all behaved consistently.

**Journey score: 84 / 100.** Confidence: high (domain), medium (UI).
