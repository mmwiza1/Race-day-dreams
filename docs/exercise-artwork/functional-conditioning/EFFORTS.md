# One effort, multiple observations

Extend the existing [SkiErg design](https://github.com/mmwiza1/Race-day-dreams/blob/db5fefb8af02f5ec62e7d5c1283b052093ae42f9/docs/exercise-artwork/core-expansion/ENHANCEMENTS.md). One effort owns its actuals, protocol, targets, source, timestamps, configuration and optional rest after the effort. Store elapsed ms including pauses, distance in m, mass in kg, target height in m, integral counts, monitor kcal and average W. Preserve raw display units, precision and provenance. Validate finite positive work, nonnegative rest/interruption counts. Unknown differs from explicit zero. Retain partial efforts without awarding completion. Never backfill a target as an actual.

The register profile is the nearest current field set. The contract column describes optional future extensions. Existing definitions and history win over proposed defaults. For free practice require one actual work measure (time, distance or reps as applicable). A loaded benchmark also needs verified load and basis. For fixed distance/reps require actual completion and elapsed time for speed. Fixed time requires measured elapsed and output. Never force all fields. Rest, interruptions, notes and recorded side are optional everywhere. Unlisted measures are unsupported. All eligible efforts may support consistency once per completed session.

| Key | Minimal structured entry | Optional context and derived values | Candidate goals and records after verification |
|---|---|---|---|
| D | Load and distance | Elapsed, surface, turns, handles, lane, assistance, lunge reps. Derive speed with time. | Load × distance as a paired target, timed distance, continuous distance with confirmed zero stops |
| X | Distance | Elapsed, laps or reps, turn spacing, direction, band setting or climbing height and assistance. Derive speed with time. | Distance, timed distance, distance within time. No extrapolation from changing lanes. |
| R | Completed reps | Elapsed, height, clearance, rope type and setting where relevant | Reps, timed reps or fixed-time output. Consecutive only with verified continuity. |
| L | Load and reps | Elapsed, implement count, hand, start height, assistance, range | Rep target at load. Restrict maximum measured load to comparable conventional lifts. Exclude timed ballistic lifts from max-load ranking. |
| H | Load and hold or march duration | Side, march steps, handle | Duration at fixed load, no travel distance inferred |
| J | Valid measured jump distance | Side, surface, takeoff and landing protocol | Longest valid single attempt. Keep repeated hops separate. |
| M | Time or machine distance where available | Monitor distance, duration, kcal, watts, level, incline, stroke rate, steps and model as available | Timed distance or fixed-time output only within comparable devices. Otherwise duration. |
| T | Duration | Reps or waves if directly counted, amplitude, rope length, resistance | Duration and fixed-time counts under matched standards |
| W | Valid reps | Mass, elapsed, target height, misses, interruptions | Timed reps with matched ball and target, fixed-time valid reps |

## Station overrides

| Station | Verified performance comparison | Optional observations |
|---|---|---|
| ski-erg | 100, 500 or 1,000 m and time | reported kcal, mean W, drag/damper and strokes. Separate seated and single-arm. |
| rowing-machine | 500, 1,000 or 2,000 m and time | same monitor fields, footplate and machine |
| sled-push, sled-pull, sled-rope-pull | exact distance including 50 m, elapsed, load convention, sled and surface, technique, turns | rope length, handle height, lane splits |
| burpee-broad-jump | 80 m, elapsed and standard | completed reps |
| farmers-carry | 200 m or other fixed distance, elapsed and each hand's load | stops, grip, implement and turn count |
| sandbag-walking-lunge | 100 m, elapsed and total bag load | reps and stops |
| wall-ball | 100 valid throws, elapsed, ball mass and target height | misses and stops |

For both ergs derive seconds per 500 m as elapsed ms × 0.5 / metres only when positive and from the same effort. Example 240000 ms over 1000 m gives 120 s/500 m. Keep device pace distinct. No guessed wattage or calorie conversion. Machine calories describe monitor output, never additional personal energy expenditure. Use one session/source identity for linked run, machine and circuit imports. Sum either disjoint children or parent totals, never both. Treadmill running linked to a run counts once. Exclude machine and sled metres from running mileage.

Paired independent implements record per hand and count, unequal pairs explicitly. Single bag, bar including plates, yoke or trap bar use total moved mass. Sled plates-only and total including empty sled differ. Do not infer tare or friction. For anchored bars record added plates, lever and grip, never claim hand force. Bands and suspension use setup and assistance, never inferred kg. Jump-rope mass is context. Hurdle/box height describes equipment, never inferred vertical jump. Loaded, assisted or rebound configurations cannot inherit unassisted PBs.

Use existing ExerciseConventions.Count and set basis. Each-side means measured work per working side without multiplying history. Alternating new movements count one completed landing, step, press or knee drive per event unless the guide defines a cycle. Per-direction shuttle lengths remain separate from repetitions. Store individual contributions only when observed. For alternating existing lifts retain their original count basis. The long cycle counts a clean plus jerk as one. No implied side symmetry from totals.

## Analytics and goals

Extend StrengthSetFacts normalisation, StrengthRecords.Key and StrengthAnalyticsEngine in sharedDomain. Preserve legacy lookup, configuration, mode, load/count basis and unknown flags. Add protocol, version, task target, device, load, surface, assistance, range, side and equipment differences where material. A missing comparison key suppresses ranking, not history. Exclude warm-ups, invalid or partial results and team aggregates. Minimise elapsed at fixed output or maximise output at fixed duration. Tie on source precision. Longest comparable open effort needs the same modality and pause policy. An uninterrupted carry or jump-rope streak requires explicit zero breaks or an observed segment. Never splice across rest. Record a standing jump only from a valid line-to-nearest-heel trial under a fixed landing rule.

StrengthRecordPolicy remains authoritative. No new estimated 1RM, kg-distance tonnage, calorie-based training volume or conditioning set credit. Keep legitimate logged strength work on its current path. A directly recorded deadlift single at 180 kg or squat 100 kg × 10 can support maximum load and load-at-reps goals respectively. Require actual successful lifts with matching depth and equipment. Strict pull-ups use verified reps, 50 consecutive push-ups need continuity, a three-minute plank requires a continuous timed hold. Conditioning consistency uses distinct completed sessions within a chosen period. These are compatibility proposals only.

Regression fixtures for later implementation should include incomplete 999 m against 1000, unknown versus zero stops, mixed team versus single, changed wall height, per-hand versus total mass, a hand-switched lift, a linked run imported twice, changed sled turf, a blank monitor and a legacy duration-only row.

## Compatibility gates for configurations

ExerciseConventions currently derives EACH_SIDE from the UNILATERAL role and EACH_IMPLEMENT from the presence of dumbbells or kettlebells among alternatives unless an explicit override applies. Do not simply union equipment into a parent. Keep the original profile and identity for all past sets. New configurations need verified round trips for the selected count basis, implement count and external load basis before use. If the current model cannot distinguish two records, keep the option manual and unranked outside production until supported.

| Candidates | Required separation |
|---|---|
| 11–13, 16 | Paired bells per implement, suitcase per working hand, loaded trap bar total. Do not derive plate mass from a bar label. |
| 25–27, 56, 99, 145 | Bag or ball total replaces any inherited per-dumbbell default. Walking lunge distance spans the whole lane. Reverse, lateral, step-up and drag use each side. |
| 39, 47, 49, 116, 118 | Series and landing strategy remain configuration-specific. Never rank linked jumps as single attempts or rebounds against a step-down. |
| 64–65, 67, 70–71, 73 | Two implements moving together give one bilateral count. Alternating snatches preserve each-side history. Long cycle uses one clean per jerk and records interruptions. |
| 77–78, 80–81 | Seat, working limb and drive source partition machine history. Manufacturer-approved restraints and clearance take precedence over schematics. |
| 123, 126–128 | Hang height, catch depth, anchor, sleeve position and added load matter. Do not infer effective load or Olympic max from a partial or angled bar. |
| 134, 137–140 | Record rope/handle mass, assistance angle or band setting as context. Never treat these as body mass or added free-weight kg. |

Any row marked history only overrides the generic PB table. Advanced technique and fall-risk exercises prioritise competent completion. No speed leaderboard for ascents or reactive jumps. The goal profile describes what can be observed, independently of PB eligibility.
