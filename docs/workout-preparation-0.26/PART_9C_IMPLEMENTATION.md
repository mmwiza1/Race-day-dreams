# Part 9C — Running preparation (implementation evidence)

Status: **implemented and locally verified** (domain). Execution and UI are Part 9E.

## Source

`sharedDomain/.../preparation/RunningPreparation.kt`:
- `RunningPreparationContext` — the minimal optional execution context.
  - Fields: category, segments, distance, duration, race distance, runner status (BEGINNER / RETURNING / ESTABLISHED), recent demanding lower-body strength, indoor, hills, taper.
  - `of(PlannedWorkout)` fills what the planned workout knows.
  - The planned workout model was not changed.
- `RunningPreparation` — the policy, built on the existing `RunningRoutines`. The routine time is the time already shown to runners.

## Policy

| Session | Routine (unchanged) | Quick | Standard | Extended | Strides |
|---|---|---|---|---|---|
| Recovery / easy / zone 2 / steady | `warm-easy` 3 min | Jog only, ≤ 2 min | Jog + ankle rocks | + leg swings, ankle circles, walking lunges | No (Extended easy only, established runners) |
| Long run | `warm-long` 5 min | Jog only | Jog, ankle rocks, calf raises | + mobility | Never |
| Progression, tempo/threshold, intervals, race pace, time trial, hills (`hills = true`) | `warm-quality` 8 min | Jog + 1 movement | Jog 5 min, ankle, swings, strides | + marching, circles, lunges | Yes, 3 × 15 s (2 in taper weeks) |
| 5K / 10K race (< 20 km) | `warm-race-short` 10 min | Jog + 1 movement | Jog 8 min + swings, march, strides | + mobility | Yes |
| Half marathon (20–40 km) | `warm-race-half` 6 min | Jog + 1 movement | Jog 5 min, ankle, march | + mobility, no strides | No |
| Marathon (≥ 40 km) | `warm-race-marathon` 3 min | Walk + 1 movement | Walk + ankle | Not offered | No |
| Taper week | As category | As category | As category | Not offered | 2 at most |

**Modifiers:**
- **Beginner or returning runner:** one level lighter, no strides, a plain-language note. A returning runner's Standard equals an established runner's Quick (R2).
- **Indoor or treadmill:**
  - travelling drills (walking lunges) are replaced by stationary swings;
  - strides become "treadmill pick-ups";
  - the raise is called a treadmill walk or jog.
- **Demanding lower-body strength in the last 48 h:** adds ankle mobility (plus swings above Quick), with a qualitative note to start gently. No plyometrics are added and no readiness number is shown.
- **Hills:** there is still no hill category (F26-07). Callers set `hills = true` to get quality preparation.

## Mileage and segment accounting (D-3, F26-05, F26-09)

- **No distance on items.** Preparation items carry no distance. Only recorded activities count as mileage.
- **No duplicate jog.** When the workout has a WARM_UP segment, no jog item is generated (U9). The plan says that segment is the easy running. Strides are marked `END_OF_WARM_UP_SEGMENT`.
- **Race items stay separate.** Every race item is `BEFORE_RACE_SEPARATE`. A warm-up jog the runner records is its own activity:
  - it counts once in weekly distance;
  - it is never linked to the race (links are explicit only);
  - it never completes the race;
  - it never changes the race result, interval or duplicate analysis.
- **Skip is non-destructive.** SKIP leaves segments untouched and says so.
- **No artificial activity** is ever created.

## Tests

In `PreparationEngine026Test`:

| Test | Covers |
|---|---|
| `everyRunningCategoryFitsTheExistingRoutineTime` | Every category × runner status. Checks: routine ID unchanged; Quick ≤ Standard ≤ reservation; R2; R3 (Quick ≤ 2 min for easy and recovery); no strides for cautious runners; A11 (no new routine IDs) |
| `warmUpSegmentReplacesTheJogAndHostsTheStrides` | U9, R5, R12, skip leaves segments |
| `raceDistancesShapePreparation` | R8, R9 (no half-marathon strides even on Extended), R10 (marathon has no Extended, no jog) |
| `indoorAndRecentLegTrainingAdjustThePlan` | R7, R11, hills |
| `separateRaceWarmUpCountsAsRunningButNeverAsTheRace` | D-3. A 2 km unlinked warm-up and a linked 21.1 km race: two sessions, 23.1 km weekly, only the race linked, race distance unchanged |

The existing routine, segment, dedupe and weekly-aggregation tests pass unchanged
(full `sharedDomain` JVM suite).

## Representative outputs

See `representative-outputs.md`.

## Limitations

- Runner status, indoor, hills and recent strength are inputs. Deriving them from history and the
  calendar is 9E wiring, using the existing coaching signals; no new inference was written.
- Movement guidance still comes from the hard-coded `RunningRoutines.MOVEMENTS`. Items carry a
  `catalogueId` where a catalogue equivalent exists (F26-12), so 9E can show the catalogue guide
  and artwork.
