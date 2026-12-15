# Part 9B — Shared preparation engine (implementation evidence)

Status: **implemented and locally verified**. Production UI integration is Part 9E.

## Source

All new code is in `sharedDomain/src/commonMain/kotlin/org/racedaydreams/domain/preparation/`.
It is common Kotlin, so Android and iOS share one implementation.

| File | Contents |
|---|---|
| `Preparation.kt` | Models (see below) |
| `PreparationSuitability.kt` | Derived catalogue suitability table. 78 entries: 2 raise, 6 rehearsal, 16 activation, 28 dynamic mobility, 26 post-session stretch. Curated lists hold only what the role metadata cannot express: travelling, advanced and floor-based. Hidden legacy duplicates are skipped. `candidates(use, areas, experience, equipment)` ranks by body-area overlap, then catalogue order. |
| `PreparationPreferences.kt` | Preference, per-workout choice and lightweight progress (see below) |

**Models in `Preparation.kt`:**
- **Levels:** `PreparationLevel` — SKIP, QUICK, STANDARD, EXTENDED.
- **Plan structure:**
  - `PreparationPhase` — RAISE, MOBILISE, ACTIVATE, REHEARSE, WARM_UP_SETS, STRIDES.
  - `PreparationItem`, `PreparationPlan`, `PreparationOptions`.
- **Item details:**
  - `PreparationDose` — repetitions, seconds, minutes, efforts, guidance.
  - `EvidenceBasis` — supported, convention, product default.
  - `SegmentAssociation` — before recording, end of warm-up segment, separate pre-race activity.
- **Warm-up sets:**
  - `WarmUpSets`, `WarmUpStep`, `RestGuidance`, `LoadLabel`, `WarmUpBasis`.
  - The model rejects kilograms on qualitative steps and any step heavier than the working load.

**Preference and progress in `PreparationPreferences.kt`:**
- `PreparationPreference`: SHOW_STANDARD (the default), QUICK_BY_DEFAULT, HIDE.
- `PreparationPreferences.resolve`: a per-workout override always wins and makes preparation visible.
  - HIDE resolves to SKIP and not visible.
  - A level that is not offered falls back to the nearest lighter offered level.
  - Preparation is always presented collapsed (D-1).
- `PreparationProgress` (D-4) records the chosen level, ticked items, replacements and skip.
  - `status()` gives NOT_STARTED, PARTIALLY_COMPLETED, COMPLETED or SKIPPED.
  - Warm-up-set items count as done only from recorded warm-up sets, never from a tick.
- `PreparationProgressCodec` / `PreparationProgressStore` store progress as a versioned string.
  - Storage is the existing settings table: key `preparation.progress.<discipline>`, at most one record per discipline.
  - Progress keyed to a different workout is ignored.
  - Unknown versions, malformed text and unknown levels are ignored.

Discipline policies sit on the same models: `RunningPreparation` (9C) and `StrengthPreparation`
plus `WarmUpSetPlanner` (9D). No separate facade class was added; each policy exposes
`options(context)` and `plan(context, level)` with identical semantics. That avoids a dispatch
layer with no behaviour of its own.

## Time accounting (owner requirement)

| Discipline | Reservation | Quick / Standard | Extended |
|---|---|---|---|
| Strength | `ProgrammeTime.warmUpSeconds(minutes)` plus 90 s per loaded non-accessory exercise. This is the same reservation generated sessions already include in their length. | Always within the reservation. Order of trimming: activation, rehearsal, extra mobility, raise, brief rehearsal sets, then the heaviest warm-up step. Working exercises are never removed. | May exceed it; the excess is in `additionalSeconds` and shown, never applied silently |
| Running | Minutes of the existing routine chosen by `RunningRoutines.warmup` | Within the routine time; the jog shortens before anything else (minimum 2 min) | As above |

SKIP never removes a structured running WARM_UP segment, and never prevents manual warm-up sets.
Saved programme prescriptions are never read for writing; plans are derived on demand.

## Persistence and compatibility

- No database schema change.
- No new routine IDs, so 0.25 backup validation (`RunningRoutines.get`) still accepts 0.26 data.
- The preference and progress keys live in the settings table. Backups copy every settings key
  verbatim, and 0.25 restores unknown keys without reading them.
- The preference default is stored as an absent key, so a 0.25 restore and a fresh install read
  the same value.
- Plans are never persisted. They are regenerated deterministically, so progress keyed by item ID
  reattaches without duplicates.

## Tests

In `sharedDomain/src/jvmTest/.../preparation026/PreparationEngine026Test.kt`:

| Test | Covers |
|---|---|
| `suitabilityInventoryUsesOnlyLiveCatalogueEntries` | U7; counts; no post-session stretch offered before a session |
| `preferencesResolveWithOverridesAndUnknownValues` | D-1, D-2; settings round trip; unknown value; default stored as absence |
| `progressRoundTripsAndIgnoresUnknownOrMalformedValues` | D-4 codec and store; unicode and escaping; corrupt values; workout mismatch |
| `statusDistinguishesNotStartedPartialCompletedAndSkipped` | D-4 statuses; ticks never complete warm-up sets |
| `generationIsDeterministicAndSkipIsAlwaysOffered` | Determinism; SKIP always present and empty |

## Known limitations

- Progress is one record per discipline. Starting another workout replaces the record; it is not
  merged.
- The suitability table is derived at first use and cached for the process; the cost is measured
  in 9D.
