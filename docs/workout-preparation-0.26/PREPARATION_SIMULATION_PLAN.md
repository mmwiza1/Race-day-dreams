# Preparation simulation plan (0.26 Part 9A)

The 9B/9C/9D implementation adds a JVM test harness
(`sharedDomain/src/jvmTest/.../preparation026/PreparationSimulation026Test.kt`). It follows the
8A/8D coaching baseline style: fixed fixture builders, a fixed clock and deterministic output
written to `docs/workout-preparation-0.26/simulation-results.md` for review.

**Rules for every scenario:**
- every level (SKIP/QUICK/STANDARD/EXTENDED) is generated;
- the output is deterministic — two runs must match byte for byte;
- no preparation item may affect analytics.

**Universal invariants (asserted for every scenario):**

| ID | Invariant |
|---|---|
| U1 | Preparation never changes planned km, planned minutes or segment structure |
| U2 | QUICK and STANDARD strength preparation fits within the `ProgrammeTime` reservation. EXTENDED declares `additionalSeconds > 0` whenever it exceeds the reservation |
| U3 | No preparation item uses kg on a setting-based (machine setting, band, Q-Rope) exercise |
| U4 | Numeric ramps only come from working-load evidence for the same exercise and configuration, or from today's target. They are never derived from e1RM alone |
| U5 | Ramp loads are loadable (bar ≥ empty bar, plate/dumbbell step) and lighter than the working load |
| U6 | No static stretch ≥ 60 s appears before a session. Static stretches appear only in COOL_DOWN or as optional short holds |
| U7 | All referenced catalogue IDs exist and are not hidden legacy duplicates |
| U8 | Working sets, PBs, volume, exposure, recovery and completion are identical with and without preparation |
| U9 | No jog item appears in a routine when the workout already has a WARM_UP segment |

## Running scenarios

| # | Scenario | Expected behaviour | Acceptance |
|---|---|---|---|
| R1 | Beginner, 20-min easy run | Walk-based raise (existing 5-min walk segment); QUICK = 2 movements; no strides | Strides absent; total pre-run time ≤ 3 min |
| R2 | Returning runner (break ≥ 4 weeks) | One level lighter than an established runner | STANDARD equals an established runner's QUICK content |
| R3 | Established, recovery run | Skip suggested; QUICK ≤ 2 min | No drills or strides |
| R4 | Established, long run 24 km | `warm-long` content ≈ 5 min; no strides | No strides at any level |
| R5 | Threshold session | `warm-quality` minus jog; strides suggested after segment 1 | U9; stride guidance references the WARM_UP segment |
| R6 | Interval session (INTERVALS_5K) | As R5, EXTENDED adds drills | Run scoring unchanged |
| R7 | Treadmill (user-declared) | Small-space movements; strides become belt pickups or are omitted | No walking-lunge-style travelling drills |
| R8 | 5K race | `warm-race-short`, ≈ 10 min STANDARD | Race note explains that a recorded warm-up jog counts as real distance |
| R9 | Half marathon | `warm-race-half` ≈ 6 min | No EXTENDED strides by default |
| R10 | Marathon | `warm-race-marathon` ≈ 3 min; EXTENDED not offered | Level list excludes EXTENDED |
| R11 | Hybrid: heavy lower-body strength yesterday + threshold today | Adds gentle hip/ankle mobility; no plyometrics | Qualitative note only; no numeric readiness |
| R12 | Run Now with a custom segment list containing WARM_UP | Same as planned behaviour | U9 |

## Strength scenarios

| # | Scenario | Expected behaviour | Acceptance |
|---|---|---|---|
| S1 | Beginner, no history | General + mobility; ramps qualitative ("1–2 lighter sets") | No numeric kg |
| S2 | Established full-gym user | Numeric barbell ramps from same-configuration evidence | U4, U5; per-pattern ramps only |
| S3 | Heavy lower-body (squat, RDL, split squat) | One hip/ankle mobility block; ramps for squat; RDL gets ≤ 1 lighter set (related hinge/squat rule) | No duplicate mobility blocks |
| S4 | Upper-body (bench, row, press) | Shoulder/thoracic block + band pull-apart; ramps for bench only | — |
| S5 | Gym Now arms focus | Short general block; no barbell ramps | ≤ 3 min total |
| S6 | Full-body session | One combined block covering hips and shoulders | ≤ 5 min STANDARD |
| S7 | 20-minute workout | QUICK/STANDARD within 180 s + ramp reservation | U2; displayed duration stays 20 min |
| S8 | 30-minute workout | STANDARD within reservation | U2 |
| S9 | 75-minute workout | EXTENDED offered | Additional minutes shown, never applied silently |
| S10 | Home dumbbells | Ramps per dumbbell, dumbbell step, labelled "per dumbbell" | Label present; step respected |
| S11 | Bodyweight only | Easier-variation guidance | No kg anywhere |
| S12 | Q-Rope user | Qualitative "lighter setting" guidance | U3 |
| S13 | Unknown historical configuration | Qualitative fallback | Configuration never inferred |
| S14 | Several lifts sharing a pattern (back squat → front squat → leg press) | Ramps for the first only | Later lifts get "1 lighter set" at most |

## Reliability and analytics scenarios

| # | Scenario | Expected | Acceptance |
|---|---|---|---|
| A1 | User skips all preparation | Workout identical to 0.25 | Snapshot equality with the 0.25 engine output |
| A2 | User removes individual items | Remaining plan valid; time recomputed | — |
| A3 | User edits a warm-up ramp load | Saved as `warmUp = true` with the edited kg | Excluded from PBs and volume |
| A4 | Preparation interrupted (app killed) | Ramp sets restored from the gym draft; checklist restored | Existing draft tests plus new checklist field |
| A5 | Workout resumed | Preparation not re-suggested after working sets exist | Existing `GymWarmup` rule kept |
| A6 | Historical workout edited | No preparation suggestions in historical editing; warm-up toggle unchanged | — |
| A7 | Only warm-up sets completed | Session not "completed"; no PB; no exposure | `GymWorkoutAssociation` test |
| A8 | Warm-up and working sets recorded | Analytics equal to working sets only | U8 |
| A9 | Imported running activity (Health Connect / Apple) | No preparation interaction; dedupe unchanged | Existing import tests pass |
| A10 | Upgrade from 0.25 with existing warm-up sets, routine completions and drafts | All preserved; 0.25 backup restores on 0.26 | Backup round-trip test |
| A11 | 0.26 backup validated by 0.25 rules | No unknown routine IDs; new optional fields ignored | Cross-version validation test |
| A12 | Rest after a warm-up set | Short transition suggestion, not working rest | F26-10 test |
