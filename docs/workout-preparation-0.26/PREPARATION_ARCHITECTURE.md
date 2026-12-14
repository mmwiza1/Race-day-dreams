# Preparation architecture (0.26 Part 9A proposal)

Status: **proposal for owner approval.** Nothing here is implemented.

Guiding rule: *every workout should prepare the user for the activity they are about to do,
without creating unnecessary fatigue, complexity or logging requirements.*

## 1. Design principles

1. **Optional, never blocking.** "Start workout" stays the primary action. Preparation is a
   card or sheet the user can open, shorten or ignore. No preparation screen is ever forced
   before recording or logging.
2. **Deterministic and offline.** The same inputs always give the same preparation. There are
   no LLMs, no network calls and no randomness.
3. **Reuse, don't rebuild.**
   - Strength warm-up sets keep the existing `warmUp` flag.
   - Running warm-up distance stays inside planned segments.
   - Preparation movements reuse catalogue exercises (guides, artwork, muscle maps) and the
     existing `RunningRoutines` IDs.
4. **Analytics-neutral.** Preparation never changes:
   - working sets, PBs, progression or comparable volume;
   - direct or indirect exposure, recovery or completion status;
   - weekly mileage or planned-session links.
5. **Honest wording.** "Prepares you for…", never "prevents injury". There are no readiness
   scores.
6. **Time-truthful.** The workout's displayed duration never silently grows. Any preparation
   beyond the session's existing reservation is shown as an explicit "+N min".

## 2. Shared engine (new, `sharedDomain` package `org.racedaydreams.domain.preparation`)

```
PreparationLevel   = SKIP | QUICK | STANDARD | EXTENDED
PreparationPhase   = RAISE | MOBILISE | ACTIVATE | REHEARSE | RAMP_SETS | STRIDES | COOL_DOWN
PreparationItem    = (phase, source: CatalogueExercise(id) | RoutineMovement(id) | WarmUpSet(exerciseId, ramp),
                      dose: Reps(n, convention) | Seconds(n) | Distance? (never for non-recorded items),
                      estimatedSeconds, optional: Boolean, rationaleKey)
PreparationPlan    = (level, items, estimatedSeconds, reservedSeconds, additionalSeconds,
                      basisNotes: List<String>)   // pure value, not persisted

PreparationEngine.forRun(RunPreparationContext): Map<PreparationLevel, PreparationPlan>
PreparationEngine.forStrength(StrengthPreparationContext): Map<PreparationLevel, PreparationPlan>
```

- **Context inputs (run).**
  - Workout category, segments, planned km/minutes, race distance and date.
  - Runner experience (existing established/non-established classification) and recent
    running history (existing summaries).
  - Recent demanding lower-body strength, from the existing `TrainingRecovery` exposure.
  - A user-declared indoor/treadmill flag at start (see F26-08).
- **Context inputs (strength).**
  - The session's exercises in order (slots), catalogue metadata (roles, equipment,
    configuration, load/count conventions) and session minutes.
  - Experience, which is already derived for strength programmes.
  - Recent working-set evidence per exercise **and configuration**.
  - Whether the session follows a run.
- **Outputs.** Up to four level variants are computed together, so switching levels in the UI is
  instant. The engine is pure Kotlin in `commonMain`, so Android and iOS share it with no
  platform logic.
- **Relationship to existing code.**
  - `GymWarmup.suggest` becomes the `RAMP_SETS` producer, extended per §5. Its public result
    stays source-compatible.
  - `RunningRoutines.warmup()` becomes a fallback/default selector.
  - `ProgrammeTime` remains the single owner of reserved time.

## 3. Time accounting

| Session | Reserved today (`ProgrammeTime`) | QUICK | STANDARD | EXTENDED |
|---|---|---|---|---|
| Strength ≤ 20 min | 180 s + 90 s per loaded primary lift | Fits in reservation (≈ 2–3 min, with ramp sets folded in) | Fits in reservation | Shown as "+N min"; never applied silently |
| Strength 30–75 min | 300 s + 90 s per loaded primary lift | ≈ 3 min | ≈ 5 min (fits) | ≈ 8–10 min, shown as "+N min" |
| Running (any) | WARM_UP segment already inside planned time/km | Movements only (≈ 2–3 min) before pressing Start | ≈ 4–6 min | ≈ 8–10 min (quality/short race only) |

Rules:

- **R1.** A 20-minute strength request stays 20 minutes. QUICK and STANDARD must fit within the
  existing reservation. EXTENDED is offered with its extra minutes stated.
  "Do not silently turn a requested 20-minute workout into a 35-minute workout" is enforced by
  a test (`PreparationTimeContractTest`).
- **R2.** Running pre-run movements are time *before* the recording starts and are shown as such:
  "About 4 min before you start". They never change planned km or minutes.
- **R3.** The engine never schedules a jog inside a routine when the workout already has a
  WARM_UP segment. The routine says "Your first segment is the easy warm-up jog" instead
  (fixes F26-05).

## 4. Running preparation policy

| Session | QUICK | STANDARD (default) | EXTENDED | Notes |
|---|---|---|---|---|
| Recovery / easy / zone 2 / steady | Skip suggested; 2–3 movements | `warm-easy` movements (ankle, leg swings) ≈ 3 min | + march, walking knee hug | Beginners: start with a brisk walk (existing 5-min walk segment) |
| Long run | Ankle + calf | `warm-long` ≈ 5 min | + hip mobility | Conserve energy; no strides |
| Progression | As easy | `warm-easy` + 2 strides optional | As quality | — |
| Threshold / tempo / intervals / race pace / time trial | Swings + march | `warm-quality` minus jog (jog is segment 1) + 4 strides after the warm-up segment | + drills (high knees, walking lunge), 6 strides | Strides are suggested *inside* the recorded WARM_UP segment's tail, so their distance is recorded once |
| Hills (no category today) | — | Treated as quality when a future category exists | — | F26-07, deferred |
| 5K / 10K race | Swings + 2 strides | `warm-race-short` ≈ 10 min | + longer jog, 6 strides | Race-day guidance: warm-up jog is real running (F26-09) |
| Half marathon | Ankle + march | `warm-race-half` ≈ 6 min | + 2–4 strides | Conserve energy |
| Marathon | Walk + ankle | `warm-race-marathon` ≈ 3 min | Not offered | Brief by design |
| Taper weeks | Same as the session type, never EXTENDED by default | | | |

Modifiers:

- **Beginner or returning runner.** One level lighter. No strides unless they were already
  prescribed. Walking is the raise.
- **Demanding lower-body strength within 24–48 h.** This uses existing recovery exposure, not
  new coefficients. Add gentle hip and ankle mobility; never add plyometrics. The note is
  phrased qualitatively.
- **Treadmill/indoor (user-declared).** Movements suited to a small space. Strides become short
  pickups on the belt, or are omitted with a note.
- **Available time.** If the user says they are short of time, QUICK is preselected.

**Mileage accounting.**
- Pre-run movements are never recorded as activities.
- Jog and stride distance only exists inside recorded segments, so it is counted exactly once
  and stays linked to the planned session through the existing `plannedWorkoutId`.
- Strides are never classed as quality work. Run scoring already counts only RUN segments.
- GPS, Health Connect and Apple Health import paths are untouched.

## 5. Strength preparation policy

Structure (RAMP):

1. **Raise**
   - 1–3 min: easy cardio if equipment allows (air bike, rower, treadmill walk);
   - otherwise bodyweight movement (high knees, bodyweight squats).
   - QUICK may omit this when ramp sets follow.
2. **Mobilise**
   - 2–4 dynamic-mobility catalogue items matched to the session's regions (§7).
3. **Activate**
   - 0–2 low-dose activation items, e.g. band pull-apart before pressing, glute bridge or
     lateral band walk before squats and hinges.
   - Low dose means 1 set, well short of effort.
4. **Rehearse / ramp**
   - Progressive warm-up sets for the first heavy movement of each pattern only, not every
     exercise.
   - Later lifts of an already-warmed pattern get "1 lighter set" at most. This extends the
     existing related-pattern rule.

Redundancy rules:

- One mobility block per session, not per exercise.
- Pattern-level ramps only.
- Accessories get no ramps.
- Short sessions (≤ 20 min) use a 2-item general block and a single ramp.

### Warm-up set (ramp) rules by equipment

| Equipment / convention | Basis | Ramp | Rounding / display |
|---|---|---|---|
| Barbell, Smith (TOTAL) | Today's target load if set, else the most recent comparable working load for the **same configuration** (≥ 1 session); RPE no longer required, but RPE > 8 or failed sets lower confidence | 40–50 % × 5–6, 60–70 % × 3–4, (≥ 80 % × 1–2 only when working load ≥ ~60 kg and level ≥ STANDARD) | Floor to the plate step; never below the empty bar (20 kg default, editable). Show "total" |
| Dumbbell / kettlebell pair (EACH_IMPLEMENT) | As above, per implement | 1–2 lighter sets | Round to the dumbbell step (2 kg / 2.5 kg / 5 lb; preference) and label "per dumbbell" |
| Single implement (TOTAL, unilateral) | As above | 1–2 lighter sets, per-side convention preserved | "per side" reps from count convention |
| Machine with kg stack | Working kg | As barbell | Stack step (preference, default 5 kg) |
| Machine/band/Q-Rope **setting** (non-kg labels) | No numeric basis | Qualitative: "one or two sets at a lighter setting, 8–10 easy reps" | **No percentages, no kg** |
| Bodyweight / weighted bodyweight | — | Easier variation or partial range, or bodyweight only before a weighted set | Qualitative |
| Assisted (e.g. assisted pull-up) | — | One set with more assistance | Qualitative |
| Timed / isometric | — | One short sub-maximal hold (≈ ⅓ of the target duration) | Qualitative |
| Power / plyometric | — | Lower-amplitude rehearsal reps | Qualitative |
| Unknown historical configuration | No evidence | Qualitative fallback | Never infer the configuration |

Hard rules:

- No e1RM as the sole basis.
- No percentages on non-kg settings.
- No increments the user cannot load.
- Every suggestion is editable and optional.
- With no reliable evidence, show qualitative guidance only (this keeps today's safe fallback).

## 6. Logging and analytics

| Item | Logged as | Counts towards |
|---|---|---|
| Ramp sets | Existing `SetEntry(warmUp = true)` | Session record only; excluded everywhere it is excluded today |
| General / mobility / activation items | **Not logged as sets.** One optional "Preparation done (Quick/Standard/Extended)" marker | Nothing in strength analytics |
| Running pre-run movements | Existing `coach_support` routine completion using **existing routine IDs** | Nothing in mileage |
| Running warm-up jog / strides | Recorded segments (as today) | Distance once, linked to the planned workout |

- **Completion.** A session with only warm-up sets stays "not completed". This already holds via
  `GymWorkoutAssociation`; a regression test will be added.
- **Separate preparation workload.** Not proposed. There is no evidence-based coefficient, and
  displaying one would imply precision the data cannot support. The optional marker allows a
  simple "preparation done on N of M sessions" count later (deferred).
- **Rest timer.** After a set marked warm-up, suggest a short transition (e.g. 30–60 s) rather
  than the working-set rest (F26-10).

## 7. Catalogue reuse

See [CATALOGUE_SUITABILITY_INVENTORY.md](CATALOGUE_SUITABILITY_INVENTORY.md).

The proposal is a small **derived** suitability table in code (`PreparationSuitability`). It
maps catalogue IDs to:
- a preparation use: RAISE, DYNAMIC_MOBILITY, ACTIVATION, REHEARSAL or POST_SESSION_STRETCH;
- a coarse region: hip, knee/thigh, ankle/foot, trunk, shoulder/upper back, wrist, neck.

Details:

- The table is derived from existing roles plus a short curated allow-list.
- It is not a new muscle system. Region selection reuses the existing anatomical targets of
  the session's exercises.
- A catalogue test asserts every listed ID exists, is not a hidden legacy duplicate, and has a
  complete guide and artwork.
- `RunningRoutines` movements gain an optional `catalogueId` link where an equivalent exists,
  so the routine sheet can open the full guide and illustration:
  - ankle → `ankle-circles`
  - swing → `forward-leg-swing`
  - march / high knees → `high-knees`
  - lunge → `bodyweight-walking-lunge`
  - bridge → `glute-bridge`
  - hip → `standing-hip-cars`
  - calf-stretch → `bent-knee-calf-stretch`
  - quad → `walking-quad-stretch`

  Routine IDs and movement IDs are unchanged.

## 8. Execution flow and wireframes (low fidelity)

**Planned run / Run Now**
```
┌ Tempo run · 8 km ─────────────────────┐
│ [ Start run ]                         │  ← primary, unchanged
│ Prepare (optional) · ~4 min  ▸        │  ← collapsed row
│   Quick · Standard · Extended · Skip  │
└───────────────────────────────────────┘
 Sheet: list of movements with dose, guide link, "Done", "Start run"
 Note: "Your first segment is the easy warm-up jog."
```

**Planned strength / Gym Now**
```
┌ Lower body · 45 min ──────────────────┐
│ [ Start workout ]                     │
│ Warm-up (optional) · ~5 min, included ▸│
│   Quick · Standard · Extended (+4 min)│
└───────────────────────────────────────┘
 In-session: first exercise shows "Warm-up sets: 40 kg × 6, 60 kg × 3 (total) · Add · Skip"
 Mobility checklist: tick items; nothing becomes a working set.
```

- **Skip.** Dismissing preparation once records nothing. A setting "Preparation suggestions:
  Show / Quick by default / Hide" (one preference) lets users switch it off permanently.
- **Modify.** Remove an item, change level, or edit ramp loads (the edits stay as warm-up sets).
- **Interrupt / resume.** Ramp sets live in the existing gym draft. The mobility checklist state
  is kept in memory for the open session and in the gym draft for strength. Running routine
  ticks are kept until recording starts, then discarded.
- **Cool-down.**
  - Running: keep the existing optional cool-down routines, offered after demanding sessions.
  - Strength: defer a dedicated cool-down feature. The evidence is weak (S8) and the value low.
  - At most, show existing static-stretch items as an optional post-session list.

## 9. Persistence and backward compatibility

- **No schema change is required.** Ramp sets use `warmUp`. Running completion uses existing
  routine IDs. Plans are regenerated deterministically and not stored.
- **New stored state proposed** (to be confirmed in 9B, using the existing settings/support
  storage with no new tables):
  - (a) the preparation preference;
  - (b) an optional per-session "preparation level done" marker. Strength: a field in the
    session's existing JSON notes/metadata, or a `coach_support` row. Running: an existing
    routine completion row.

  Whichever is chosen must:
  - round-trip through backup;
  - be ignored by 0.25 restore without error;
  - be tested by a 0.25-backup → 0.26 restore test and a 0.26-backup → 0.25 validation check.
- **No new routine IDs.** New IDs would make 0.26 backups fail 0.25 restore validation
  (F26-11). Variants are expressed as parameters of existing routines.
- **Upgrade from 0.25.** No migration is needed. Existing sessions, drafts and warm-up sets keep
  their meaning.

## 10. Platform parity

- The engine and preparation sheet live in `sharedDomain` / `sharedUi`, so Android and iOS
  render the same composables.
- Host wiring is needed in:
  - Android `GymPreparationCards`, `RunNowScreen` and planned-workout hosts;
  - iOS `AppleGymScreen`, `AppleRunningPlan` and `AppleSupportingRoutine`.
- Linux evidence: `:sharedUi:compileIosMainKotlinMetadata` and the shared JVM tests. Full Apple
  compile and simulator tests happen only in 9G CI. Apple compatibility is not claimed before
  then.

## 11. Performance and APK footprint

- The engine is O(exercises × catalogue suitability lookups). The suitability table is about 70
  entries. Expected computation is well under 1 ms per session.
- The engine runs off the UI thread alongside existing session preparation, following the 8G
  pattern.
- **APK impact:** no new assets are planned.
  - About 2–4 k lines of Kotlin; the estimate is under 150 KB DEX after R8.
  - Against the 0.25 APK of 29,104,772 B that is under 0.5 %. This is an estimate, measured
    in 9G.
- No LLMs, cloud services or new dependencies.

## 12. As implemented in 9B–9D (differences from this proposal)

- **No `PreparationEngine` dispatch class.** `RunningPreparation` and `StrengthPreparation` each
  expose `options(context)` and `plan(context, level)` over the shared models.
- **Strength reservation.** The reservation is `ProgrammeTime.warmUpSeconds(minutes)` plus 90 s per
  loaded non-accessory exercise, matching the generator exactly. When trimming to fit, the heaviest
  warm-up step goes last, so a ramp never starts heavy.
- **Related patterns.** A different pattern in an already-warmed body region gets one brief
  rehearsal step (S3/S4), not a full ramp.
- **Progress storage (D-4).** Progress lives in the existing settings table as a versioned string,
  one record per discipline. There is no schema change.
- **D-7.** Both the legacy `GymWarmup` and the new `WarmUpSetPlanner` no longer require effort
  ratings. Until 9E retires the legacy numeric path, both exist (F26-19).
- **Lookback.** Comparable history looks back 42 days. The legacy suggestion keeps 28 days.

Details: `PART_9B_IMPLEMENTATION.md`, `PART_9C_IMPLEMENTATION.md`, `PART_9D_IMPLEMENTATION.md`.


## 13. As integrated (Part 9E)

**Single engine (F26-19)**
- `WarmUpSetPlanner` → `StrengthPreparation` / `RunningPreparation` → `PreparationOptions`.
- The legacy `GymWarmup` was deleted.

**UI**
- One shared `PreparationSection` (`sharedUi/.../SharedPreparation.kt`) hosted by:
  - Gym Now and live workouts;
  - planned runs;
  - race day;
  - Run Now (Android);
  - Settings, through `SharedPreparationSettings`.

**State**
- Strength: `SharedGymNowCoordinator.preparation`.
- Running and the global setting: `PreparationSettingsCoordinator`, owned by `SharedCoachApplicationServices`.
- Persistence is limited to the settings rows from §8, cleaned up against live keys.

**Signals**
- `RunningPreparationSignals` derives context from recorded data only.

**Threading**
- Generation runs on `Dispatchers.Default`.
- Storage runs on the IO dispatcher under a mutex.

**Strength budget**
- Quick is at most `QUICK_SHARE` (60%) of the reservation (F26-24).
