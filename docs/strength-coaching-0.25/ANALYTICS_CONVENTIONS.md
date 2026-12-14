# Strength analytics conventions (0.25 Parts 8C and 8F.1)

These rules are implemented once, in `sharedDomain`, and every strength screen on Android and iOS
reads through them. Later parts (8F.2 Strength dashboard, 8F.3 Progress, 8F.4 exercise analytics)
must consume `StrengthAnalyticsEngine.snapshot(...)` (or the lower-level `StrengthSetFacts`,
`StrengthRecords` and `StrengthVolume`) rather than re-deriving any figure.

| Concern | Authority |
| --- | --- |
| What a logged set means | `strength/StrengthSetFacts.kt` (`facts(session)`) |
| Personal-best histories and improvements | `strength/StrengthRecords.kt` (`progression`, `improvements`, `headline`, `qualifiers`) |
| Weekly sets, region exposure and load volume | `strength/StrengthVolume.kt` |
| Dashboard, Progress and per-exercise foundation | `strength/StrengthAnalyticsEngine.kt` |
| Muscle direct / indirect / stretched classification | `strength/TrainingClassification.kt` (Part 8B) |
| Older category-labelled records (existing screens) | `StrengthAnalytics.progression`, now an adapter over `StrengthRecords` |

## 1. Working sets (decision 3.1)

A **working set** is a set that is not a warm-up, not a drop-set stage and not one of the mobility
exercises excluded from strength analytics (`ExerciseCatalog.countsTowardsStrengthAnalytics`).

A **drop-set stage** is a set flagged `dropSet` that continues the set before it at a lower load.

- Its repetitions and load count as completed work (repetitions, load volume).
- It is **not** an extra working set. `StrengthVolume.Week.dropStages()` and
  `StrengthAnalyticsEngine.Snapshot.dropStages()` report stages separately.
- It may hold a personal best only when it is **valid**: the previous set is not a warm-up, the
  stage is lighter and above 0 kg, both sets use the same known load basis and the same
  configuration. A valid stage can set a heaviest-load, exact-repetition or repetitions-at-load
  record. It never produces an estimated 1RM, and its repetitions are never combined with the
  set before it.
- An invalid or ambiguous stage (not lighter, first set of the exercise, unknown load meaning) is
  history only: no record.

## 2. Load meaning

Every set is read with one effective load basis:

| Basis | When | External load per repetition |
| --- | --- | --- |
| `NONE` | No load recorded, 0 kg, or a measurement without load | none |
| `TOTAL` | Recorded as the whole load, or a pre-0.24 set where a whole load is the only possible meaning (bar, machine, vest; no hand-held option) | the recorded kilograms |
| `EACH_IMPLEMENT` | Recorded per dumbbell or kettlebell, or a pre-0.24 set of a single-implement exercise | kilograms × implements lifted per repetition |
| `AS_RECORDED` | A pre-0.24 set whose weight could mean one dumbbell or the pair (pairs and mixed-equipment exercises), and every custom exercise | unknown; not added to known volume |

Implements per repetition is two by default and one for exercises whose guide uses one weight
(`StrengthSetFacts.singleImplement`, for example dumbbell row, goblet squat, kettlebell swing,
single-arm carries, the wall-supported alternating curl). A configuration (section 5) overrides it.

Examples: two 27 kg dumbbells for 10 repetitions move 27 × 2 × 10 = 540 kg. A single-arm row with
one 27 kg dumbbell, 10 repetitions each side, moves 27 × 20 = 540 kg. That is 27 kg each time,
never 54 kg at once. The personal best is shown as the 27 kg the user entered.

Machine and band **settings** (`SetEntry.setting`) are labels. They are never kilograms, never
volume and never a kilogram record. An unloaded set of a weighted exercise (for example a lat
pulldown logged only as "Pin 7") produces no record (F25-04). The counterbalance pistol squat
records its counterweight as a setting, so assistance can never read as strength. No catalogue
exercise logs assistance as kilograms.

## 3. Count meaning

The set's recorded count basis is used. Exercises counted once per movement are `STANDARD`. A
pre-0.24 set of a per-side or per-direction exercise has an **unknown** count. Its repetitions stay
visible, but it adds no completed-repetition or external-load figure and its repetition records
are a separate "count as recorded" history.

Completed repetitions = recorded repetitions, × 2 for `EACH_SIDE` and `EACH_DIRECTION`. Records
keep the number the user entered; the count basis is part of the history key.

## 4. Personal-best histories

A history is identified by `StrengthRecords.Key`: exercise, mode, measurement, record kind,
repetitions/load where relevant, plus:

- `loadBasis`: `EACH_IMPLEMENT` or `AS_RECORDED` only. Whole and no-load histories keep a null
  basis, so every existing barbell, machine and bodyweight history keeps its identity.
- `countBasis`: `EACH_SIDE` or `EACH_DIRECTION`, for repetition-valued records only.
- `countUnknown`: a repetition record from a pre-0.24 per-side set.
- `configuration`: the equipment configuration (section 5).

Different keys are never compared. A barbell split squat (whole load) and a dumbbell split squat
(each weight) therefore keep separate histories (F24-32). A first entry in a history is a
**starting record**, not a new personal best. `StrengthRecords.improvements` returns only points
that beat an earlier point in the same history.

**Headline records** (`StrengthRecords.headline`) are heaviest load, bodyweight repetitions,
duration and distance. Estimates and repetition-specific records are detail. Today, the dashboard
and every summary count new PBs as headline improvements in the window (F25-05). Mobility
exercises excluded from analytics never produce records.

Estimated 1RM is calculated only for exercises that allow it, 2–10 repetitions, a known load
basis (or a custom exercise), and not for drop stages or warm-ups.

Each screen shows the history qualifiers from `StrengthRecords.qualifiers(key)`, such as "(each
weight)", "(as recorded)", "(each side)" or a configuration label.

## 5. Equipment configurations

An exercise that can be loaded in materially different ways declares configurations in
`ExerciseConfigurations` (id, label, load convention, implements per repetition). Each set stores
the configuration id in the optional `configuration` JSON key, written only when present (no
schema change; older sets and fingerprints are unchanged). Each configuration has its own history.
No 0.24 exercise declares configurations. Part 8E.3 adds the first, the five Stationary Overhead
March configurations (see `PART_8E_HANDOVER_CONTRACT.md`).

## 6. Muscle exposure (decision 3.5)

- Each working set counts **in full** once for every directly trained region
  (`TrainingStimulus.direct()`): three squat sets are three direct sets for glutes and three for
  quadriceps.
- Indirect involvement is counted separately (`indirectRegionSets`). A region already counted
  directly is not also counted indirectly.
- Region counts overlap. They are **never** summed to give total sets; `workingSets()` is the
  total.
- Load is never assigned to regions. There is no per-muscle kilogram volume.
- Stretched regions of mobility work are not training exposure, and excluded mobility exercises do
  not count at all.
- The legacy `primarySetShares` (one set shared between primary areas) remains for the existing
  analytics screen until Part 8F.2 replaces it.

## 7. Volume

- `comparableExternalLoadKg`, the engine's `comparableVolumeKg` and the dashboard's
  `loadVolumeKg`: known-basis sets only, warm-ups excluded, drop stages included.
- `asRecordedLoadRepetitions` / `asRecordedVolumeKg`: pre-0.24 unknown-basis sets, reported
  separately and never added to the known figure.
- `loadRepetitions` (weekly, per exercise) keeps its 0.24 meaning: recorded weight × repetitions
  as entered, a descriptive figure for the existing screen.
- Bodyweight, holds, carries, settings and bands are never converted into kilograms.

## 8. Unavailable is not zero

`StrengthAnalyticsEngine.Metric` is unavailable (null value, with a reason) when the information
was not recorded, for example no known-basis weighted sets, no workouts, or no body weight within
30 days for relative strength. A genuine zero, such as no unilateral sets among recorded working
sets, is a zero.

Not calculated, because the information is not recorded: rest periods, left/right strength
differences and effort trends from sets without effort. RPE and RIR are optional fields and are
summarised only where present (Part 8F.3).

## 9. History, edits, deletions and backups

Nothing is cached between calls. Every figure is recomputed from the workouts passed in, so edits,
deletions, imports and restores take effect immediately (`Analytics025Test`). Manual historical
PBs (`HistoricalStrengthRecord`) remain in `StrengthProgression.timeline` alongside recorded
records. The new `configuration` key round-trips through every strength codec, including the
Android `GymSetDetailsJson`, and does not change fingerprints of sets without it.

## 10. Performance

Benchmark: `AnalyticsPerformance025Test` (624 workouts, 12,480 sets, median of repeated runs on the
development container). Results are in `analytics-benchmark.txt`.

| Calculation | Before 8C | After 8C |
| --- | --- | --- |
| Record progression | 17.8 ms | 12.9 ms |
| Legacy category progression | 6.1 ms | 8.9 ms |
| Weekly volume, 52 weeks | 2.4 ms | 5.8 ms |
| Dashboard strength, 1 year | 17.3 ms | 17.6 ms |

The first post-8C measurement (72 ms dashboard) exposed linear catalogue lookups per set. They are
now precomputed maps (`ExerciseCatalog.definition`, the mobility exclusion set and the unrecorded
load/count tables). Weekly volume does more work than before (region exposure, two load figures)
but stays under 6 ms for a year of heavy training. Times are from one container, so compare
relative changes, not absolute device times.

## 11. Screens (Part 8F)

- Every strength figure on the Strength tab, Progress → Strength and an exercise's Progress tab comes from one `StrengthAnalyticsEngine.Snapshot` through `StrengthReport`, `StrengthAchievements`, `StrengthCoachingNotes` and `ExerciseAnalytics`. A new screen must extend these, with tests, instead of calculating in UI code.
- Ranges follow the recorded calendar date: this week (ISO week), 4 and 12 weeks, 6 and 12 months, all history. Bars are grouped by day, week, month or quarter. A comparison appears only when an equivalent earlier period exists.
- Muscle rows show direct working sets and the workouts that contained them. Supporting involvement is listed separately. Region counts never add up to a total.
- Movement balance compares working sets. Its caption says that no single ratio is right.
- Exercise variants are configuration ids, or the "each", "whole" and "as recorded" load histories. Unknown configurations stay a separate "not recorded" history.
- Mobility pages show sessions, sets and longest holds. They have no records, trend or volume.
- Performance and the per-metric inventory: [PART_8F_IMPLEMENTATION.md](PART_8F_IMPLEMENTATION.md).

## 12. Preparation and warm-up sets (0.26 Parts 9B–9D)

- **Warm-up sets are not working sets.** Suggested warm-up sets are logged with the existing
  `warmUp` flag. They stay outside:
  - working sets;
  - PBs;
  - volume;
  - exposure and recovery;
  - progression;
  - programme completion.

  This holds whatever load is entered.
- **Preparation items are not sets.** Raise, mobility, activation and rehearsal items are checklist
  ticks (`PreparationProgress`). Ticking them never completes a workout or awards adherence.
- **Warm-up loads are never kilograms by default.** A warm-up load shows kilograms only when the
  planned working load or comparable recent working sets support it. Labels follow §2:
  - TOTAL for barbells and machines;
  - per-implement for pairs;
  - single-implement for single implements.

  Machine, band and Q-Rope settings are never converted to kilograms.
- **Running preparation has no distance.** A separately recorded pre-race jog is real mileage: it is
  counted once and never linked to the race.

