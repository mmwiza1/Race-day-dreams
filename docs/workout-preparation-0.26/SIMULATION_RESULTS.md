# Preparation simulation results (Parts 9B–9D)

**Harness:**
- `sharedDomain/src/jvmTest/.../preparation026/PreparationEngine026Test.kt` (assertions).
- `RepresentativeOutputs026.kt`, which writes deterministic plans to `representative-outputs.md`.
- The 9A plan named a single `PreparationSimulation026Test`. The scenarios were implemented as
  focused tests in one class instead.

**Status key:**
- **Pass** — asserted by an automated test in this checkpoint.
- **Domain pass / 9E–9F** — the domain behaviour is asserted; the execution or UI part is still to be validated.
- **9E/9F** — depends on integration not yet built. It is *not* marked passed.

## Universal invariants

| ID | Status | Evidence |
|---|---|---|
| U1 | Pass | Plans never touch `PlannedWorkout` or segments; `warmUpSegmentReplacesTheJogAndHostsTheStrides` asserts segments are unchanged |
| U2 | Pass | `preparationNeverLengthensShortSessionsOrDropsWorkingExercises` (20/30/45/75 min) |
| U3 | Pass | `settingsBodyweightTimedAndUnknownConfigurationsStayQualitative` (Q-Rope) |
| U4 | Pass | Planned load, then comparable history; never e1RM (`recentWorkingSets…`) |
| U5 | Pass | `barbellRamps…`: ascending, below working load, on step increments, bar respected |
| U6 | Pass | Post-session stretches are excluded from pre-session candidates (`suitabilityInventory…`) |
| U7 | Pass | `suitabilityInventoryUsesOnlyLiveCatalogueEntries` |
| U8 | Pass | `warmUpSetsStayOutOfWorkingAnalytics`, plus the existing analytics filters |
| U9 | Pass | `warmUpSegmentReplacesTheJogAndHostsTheStrides` |

## Running

| # | Status | Result |
|---|---|---|
| R1 | Pass | Beginner easy run: jog plus ankle rocks; no strides |
| R2 | Pass | A returning runner's Standard equals an established runner's Quick |
| R3 | Pass | Recovery run: Quick is the jog only (≤ 2 min); no strides at any level |
| R4 | Pass | Long run: `warm-long`, no strides at any level |
| R5 | Pass | Threshold with a warm-up segment: no jog; strides at the end of the segment |
| R6 | Pass | Intervals: Extended adds drills; the run itself is untouched |
| R7 | Pass | Treadmill: no walking lunges; strides become treadmill pick-ups |
| R8 | Pass | 5K race: separate pre-race items, strides included |
| R9 | Pass | Half marathon: no strides, even on Extended |
| R10 | Pass | Marathon: Extended not offered; walk instead of jog |
| R11 | Pass | Recent lower-body strength: ankle mobility and a qualitative note |
| R12 | Domain pass / 9E | Same rule as R5 for any segment list; Run Now wiring is 9E |
| D-3 | Pass | `separateRaceWarmUpCountsAsRunningButNeverAsTheRace` |

## Strength

| # | Status | Result |
|---|---|---|
| S1 | Pass | No history and no planned load: qualitative steps, no kg |
| S2 | Pass | Numeric ramps from planned or comparable load |
| S3 | Pass | Squat full ramp; RDL a single brief step. Lunges are qualitative and brief |
| S4 | Pass | Bench full ramp; pulldown brief |
| S5 | Pass | Arms session ≤ 3 min, no numeric ramps |
| S6 | Pass with deviation | The 20-minute full-body session is ≤ its reservation (≈ 7–8 min). The 9A target of "≤ 5 min" was not adopted: the reservation already exists in the session length. Quick is shorter |
| S7–S9 | Pass | Within reservation; Extended reports `additionalSeconds` |
| S10 | Pass | Per-dumbbell label with a dumbbell step |
| S11 | Pass | Bodyweight: no kg, no equipment items, no advanced items for beginners |
| S12 | Pass | Q-Rope: "lighter Q-Rope setting" guidance |
| S13 | Pass | Overhead March with no known configuration: qualitative |
| S14 | Pass | Back squat full; front and goblet squats brief or none |

## Reliability and analytics

| # | Status | Result |
|---|---|---|
| A1 | Pass | SKIP has no items |
| A2 | Domain pass / 9E | Progress replacements and undo exist; the UI is 9E |
| A3 | Pass | Warm-up flag excluded whatever the kg |
| A4 | 9E/9F | Draft restore of the preparation checklist |
| A5 | Pass | `noRampsAreSuggestedAgainAfterWorkingSets` and the existing `GymWarmup` rule |
| A6 | 9E | Historical editing shows no preparation |
| A7 | Pass (existing) | `GymAssociationContractTest`: warm-up-only sessions have no association |
| A8 | Pass | Analytics read working sets only |
| A9 | Pass (unchanged code) | Import and dedupe untouched; the existing suite passes |
| A10 | Domain pass / 9F | Settings keys are optional; full backup round trip in 9F |
| A11 | Pass | No new routine IDs (asserted for every category and level) |
| A12 | Domain pass / 9E | `RestGuidance` per step; timer wiring is 9E |

## Added in Part 9F (`PreparationIntegration026Test`)

| Check | Result |
|---|---|
| Duration table for 20, 30, 45 and 75 min × full, upper and lower | Pass. Standard ≤ 24%; at 20 min, 18–19%; Quick < Standard everywhere (PART_9F §1) |
| Progress lifecycle, cleanup and stale progress | Pass |
| Live running keys and Run Now | Pass |
| Q-Rope qualitative rehearsal | Pass |
| Rest after warm-up versus working sets | Pass |
| Runner status and recent leg training signals | Pass |
| Backup round trip and 0.25 backup defaults (`sharedStorage`) | Pass |

Regenerated `representative-outputs.md` after the Quick cap.

## Targeted catalogue integration

A-skip and Ankling replace one 45-second Extended slot in the eligible outdoor quality and easy-run contexts. They leave Quick/Standard reservations, structured warm-up segments, race plans and counted run mileage unchanged. The strength raise keeps its existing duration with a confirmed rower. The new catalogue tests exercise these policies, plus B-skip suppression, travel restrictions and time-only rowing history. Existing preparation simulations continue to cover the full duration and recovery variants.

The regenerated 382-entry coaching inventory differs from the 375-entry inventory by exactly seven rows. Every prior row is identical. The eligibility report changes only its catalogue total; its eligible pool and selected exercises are unchanged. The coaching simulation reference output is byte-identical.
