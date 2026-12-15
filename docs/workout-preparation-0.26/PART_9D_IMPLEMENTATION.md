# Part 9D — Strength preparation and progressive warm-up sets (implementation evidence)

Status: **implemented and locally verified** (domain). The Gym Now, planned-workout and timer UI
belongs to Part 9E.

## Source

**`preparation/WarmUpSetPlanner.kt`** — numeric or qualitative warm-up sets for one exercise.

**`preparation/StrengthPreparation.kt`** — the session policy:
- RAMP order: raise, mobilise, activate or rehearse, then warm-up sets.
- Classifies the session focus: LOWER, UPPER, FULL, LIGHT (arms, core, accessories) or MOBILITY.
- Fits the plan to the time reservation.

**`strength/GymWarmup.kt`** — the existing suggestion used by the 0.25 screens.
- D-7: the effort-rating requirement is removed. Everything else is unchanged.
- The existing contract and Java tests were updated for this owner-approved change, not weakened.
  The stale, future, warm-up-only and after-working-set rules all still apply.

## Session policy

| Component | Rule |
|---|---|
| Raise | Air bike when available, otherwise controlled marching (or high knees on Extended for non-beginners). Length depends on level and focus: 0–3 minutes. Omitted for mobility sessions, and for Quick 20-minute sessions with warm-up sets. |
| Mobilise | Dynamic mobility for the body areas the session trains, from the suitability table. Full-body sessions alternate lower and upper areas. Count: 1–4 by level; fewer for light sessions. |
| Activate | 0 (Quick), 1 (Standard) or 2 (Extended). None for light or mobility sessions. |
| Rehearse | Bodyweight pattern rehearsal (for example, bodyweight squat). Only for lower-body sessions without numeric warm-up sets, above Quick. |
| Warm-up sets | Main loaded (non-accessory) exercises only. See the pattern rules below. |
| Equipment | Only items available with the user's equipment. Unknown equipment means equipment-free items only. |
| Experience | Advanced or technical preparation items (high knees, Cossack squat, hip airplane, inchworm) are never chosen for beginners. |
| Already trained today | No ramps for an exercise with recorded working sets. A pattern already worked today gets only a brief rehearsal (A5). |

**Pattern rules for warm-up sets:**

| Situation | Warm-up sets |
|---|---|
| First exercise of a movement pattern | Full ramp |
| Different pattern, same body region already ramped (squat then RDL; bench then pulldown) | Brief: one rehearsal step |
| Same pattern, same equipment class, similar load | None, with a note to begin with control |
| Same pattern with different equipment, a technical exercise, or more than 15% heavier | Brief (not on Quick) |

## Numeric warm-up sets (D-7)

**Basis, in priority order:**
1. The slot's planned `referenceLoadKg`. This is a user-accepted, evidence-based working load. It is not used for configured exercises or exercises with a load-basis choice.
2. The most recent session in the last 42 days with ≥ 2 comparable working sets: same exercise and configuration, a known TOTAL or EACH_IMPLEMENT basis, kg > 0, 1–20 reps. The lightest of those sets is used. No effort rating is needed.
3. Otherwise qualitative guidance with no kilograms.

**Never used as a basis:**
- e1RM;
- ambiguous historical load conventions;
- warm-up sets;
- an unknown Overhead March configuration.

**Ramp shapes**, as % of working load × reps. "Low" is 6 reps for beginners and 5 otherwise; "mid" is 4 and 3.

| Level | Barbell / total load | Hand-held (per implement) |
|---|---|---|
| Quick | 55×low (heavy: 50×low, 75×2) | 60×mid |
| Standard | 45×low, 65×mid (+80×2 when heavy) | 50×(low+2), 75×mid |
| Extended | 40×8, 55×low, 70×mid (+85×1 when heavy) | 40×8, 60×5, 80×2 |
| Brief rehearsal | 60×3, or 70×3 when heavy | same |

**What counts as heavy:**
- Hand-held: 24 kg or more per implement.
- Total load: 80 kg or more, or a target of 5 reps or fewer.

**Equipment conventions:**
- **Labels:**
  - barbell, machine stack and plate-loaded: TOTAL;
  - dumbbell pairs: PER_DUMBBELL; kettlebell pairs: PER_KETTLEBELL;
  - single implements: SINGLE_DUMBBELL or SINGLE_KETTLEBELL.
- **Rounding** always goes down, using the user's increments when known. Otherwise these defaults are assumed and flagged (`incrementsAssumed`):

  | Equipment | kg step | lb step |
  |---|---|---|
  | Barbell | 2.5 | 5 |
  | Dumbbell | 2 | 5 |
  | Kettlebell | 4 | — |
  | Machine | 5 | 10 |

- **Never assumed:** a 20 kg bar. With a known bar weight, steps below the bar become the bar. With an unknown bar and a light target, the step is "empty bar" with no number.
- **Never produced:** a step at or above the working load, a step of zero or less, or a duplicate step.
- **Qualitative only, never kilograms:**
  - Machine-setting, band, Q-Rope and endless-rope exercises.
  - Bodyweight, assisted, timed and power exercises.
  - Exercises with an unknown configuration.
  - Working loads under 6 kg hand-held or 15 kg total.

## Rest guidance

| Step | Suggested rest |
|---|---|
| Light step (< 70%) | 30–45 s |
| Step ≥ 70% | 45–75 s |
| Last step before working sets | 60–90 s |
| Last step when heavy | 90–150 s |

- Rest is capped by the slot's working rest.
- In time-tight sessions (≤ 20 minutes), non-final steps use their minimum.
- `RestGuidance.suggestedSeconds` is the value for the existing rest timer in 9E. No new timer was built.

## Logging and analytics (unchanged by design)

- Warm-up sets are logged with the existing `SetEntry.warmUp` flag.
- They are excluded from all of the following, using existing code paths:
  - working sets (`StrengthSetFacts.working`);
  - PBs and volume (`StrengthAnalyticsEngine` filters);
  - exposure and recovery (`TrainingExposure`, which ignores warm-up sets);
  - progression;
  - programme completion (`GymAssociationContractTest`: warm-up-only sessions produce no association).
- Mobility, raise and activation items are checklist ticks, never sets.

## Recovery investigation (proposal for 9F, no change made)

Warm-up sets currently add no recovery demand. With the ramps generated here, the heaviest step is
≤ 85% × 1, and there are at most 4 low-rep steps per pattern. The research reviewed in 9A does not
support a numeric coefficient for warm-up fatigue.

**Recommendation for 9F:** keep warm-up sets excluded from recovery, and add no coefficient. If a
user logs a "warm-up" at or above working load, 9F may show a qualitative hint to log it as a
working set. That is a validation message, not an analytics change.

## Performance (desktop JVM only — not a mobile measurement)

Measured by `PreparationEngine026Test.generationIsFastOnTheDesktopJvm`:
- Fixture: 400-session history, full catalogue and equipment.
- Generates all four strength levels for a 4-exercise session.

| Measurement | Result |
|---|---|
| Initial (includes building the suitability table and catalogue lookups) | 5–25 ms |
| Repeated strength generation | ≈ 1.8–2.3 ms |
| Running generation | ≈ 0.1–0.15 ms |

- History is read once per exercise, scanning only the 42-day window. No full-history query or
  extra cache was added.
- 9E should generate preparation off the UI thread, alongside the existing analytics snapshot work.
- Mobile timing is a 9F/9G validation item.

APK footprint: code only, with no assets or dependencies. The size impact is expected to be small;
it will be measured in 9G against the 29,104,772-byte baseline.

## Tests

In `PreparationEngine026Test`:

| Test | Scenario |
|---|---|
| `barbellRampsComeFromPlannedLoadAndNeverReachTheWorkingLoad` | S2, U5, increments, known and unknown bar |
| `recentWorkingSetsWithoutEffortSupportRampsButNeverWarmUps` | D-7, S10 (per-dumbbell label), ambiguous history, warm-up-only history |
| `settingsBodyweightTimedAndUnknownConfigurationsStayQualitative` | S11, S12, S13, U3 |
| `laterExercisesOfAPreparedPatternGetBriefOrNoRamps` | S14 |
| `relatedPatternsInAWarmRegionGetABriefRehearsal` | S3, S4 |
| `armsSessionsGetOnlyAShortGeneralBlock` | S5 |
| `noRampsAreSuggestedAgainAfterWorkingSets` | A5 |
| `preparationNeverLengthensShortSessionsOrDropsWorkingExercises` | U2, S7–S9. 20/30/45/75-minute Gym Now × 3 focuses: Quick and Standard ≤ reservation, slots unchanged |
| `fittingToTimeKeepsTheLightFirstStep` | Trimming never starts a ramp heavy |
| `equipmentAndExperienceAreRespected` | S11 (no equipment, no advanced items for beginners), home dumbbells |
| `warmUpSetsStayOutOfWorkingAnalytics` | U8, A3, A8 |
| `generationIsFastOnTheDesktopJvm` | Performance |
| `GymWarmupContractTest.missingEffortRatingNoLongerBlocksNumericExamples` | D-7 on the existing suggestion |

`RepresentativeOutputs026` regenerates `representative-outputs.md` when run with
`RDD_WRITE_PREP_OUTPUTS=1`.
