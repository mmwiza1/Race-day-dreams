# 0.24 Part 7D — strength usability and iOS strength-history parity

Authorised 10 December as part of the continuous 7C–7E workstream. Commits on
`feature/0.24-strength-mobility` (draft PR #66), all `[skip ci]`:

- `64349d65` — 7D part 1: set details, drop sets, load basis, rope option, row label.
- 7D part 2 (this record's commit) — iOS strength-history parity.

No CI was run (AGENTS.md batching policy). iOS sources could not be compiled here (no Xcode);
every new behaviour lives in `commonMain`, which compiles and is tested through the Android/JVM
targets, and the iOS glue is limited to routes and calls. **iOS compilation is a 7F gate.**

## 1. Optional set details (D-2, D-7, D-11, F24-16, F24-19)

`StrengthSession.SetEntry` gained four optional, trailing, defaulted fields:

| Field | Meaning | Never used for |
|---|---|---|
| `setting` | Band colour, machine setting or counterbalance weight, as typed (1–40 characters) | kilograms, volume, PBs |
| `dropSet` | This set followed the previous one immediately at a lower load (not allowed on warm-ups) | — |
| `countBasis` | How the reps were counted when entered (standard, each side, each direction) | reinterpretation of older sets |
| `loadBasis` | Whether the load was total or per implement (only with load > 0) | reinterpretation of older sets |

- **Stored only when present.** The Kotlin (`SetDetailsJson`) and Java (`GymSetDetailsJson`) codecs
  write the keys only when set, so every older backup, snapshot and fingerprint is byte-identical
  and still accepted by the strict key-set validators. Unknown enum values are rejected.
- **History is never reinterpreted.** Sets entered before 0.24 have no basis and display exactly
  as before. Only new sets are stamped (`SetDetailsPolicy.stamp`) from the catalogue convention or
  the person's each/total choice; editing an older set keeps its original (null) basis.
- **Equipment-dependent load (F24-19).** For an exercise offering both a barbell and a hand-held
  alternative, the set form shows an each/total choice, so barbell weight is never labelled
  per-dumbbell. Calculations still use the stored kilograms unchanged (see F24-32).
- **Counterbalance pistol (D-7).** The counterweight goes in `setting`, never in load or PBs.
- **Drop sets (D-11).** Saving a drop set skips the running rest timer; the marker is persisted,
  restored and shown ("Drop set") in Gym Now, history, the PB source workout and backups.

## 2. Gym Now rope option (F24-20)

"Endless rope machine" is an explicit Gym Now equipment label. Only that label grants
`ENDLESS_ROPE_MACHINE`; "full gym" and "machines" never imply it. The generator still excludes
the new 0.24 entries (issue #65 gate unchanged).

## 3. Chest-supported row label (F24-26)

Verified before changing: the approved image shows dumbbells on an incline bench and the guide
describes dumbbells (or a barbell). The catalogue label changed from "barbell" to "dumbbells",
with dumbbell-plus-bench first and barbell-plus-bench as an alternative. The ID, history and PBs
are untouched. Effect: a dumbbell-only programme may now include it; recorded as F24-33.

## 4. iOS strength-history parity (P-1, P-2, P-4)

| Gap | Before | After |
|---|---|---|
| P-1 Log a past workout | "Log workout" not shown on iOS | Strength tab shows **Log workout** → `IosRoute.StrengthLog()` |
| P-2 Edit/delete | Record read-only | **Edit or delete workout** on the record → same form with confirmed **Delete workout** |
| P-4 PB records | "PBs & progression" not shown on iOS | Strength tab shows it → `IosRoute.StrengthRecords` (shared screen) |
| P-3 History detail | Date and names only | Record shows sets with 0.24 suffixes and details; history list unchanged |
| P-5 Historical PB entry/history | Missing | **Still missing** (deferred; see F24-34) |

Implementation:
- `SharedStrengthRecordsScreen` (sharedUi commonMain) is the former Android
  `StrengthRecordsScreen`, moved without behaviour change; Android keeps a thin wrapper with the
  same signature and passes `Instant.now()`, `friendlyDate` and `decimal`.
- `SharedHistoricalStrengthLog` (new, commonMain) — iOS's past-workout form: date, optional
  duration, exercise search over `ExerciseCatalog.selectable`, per-set entry with the same
  `GymSetOptions` controls as Gym Now, explicit **Save exercise** and **Finish workout**, edit or
  remove of saved exercises and sets, and a confirmed delete.
- Set parsing is shared with Gym Now: `SharedGymNowCoordinator.gymDraftSet` was extracted
  unchanged from `saveSet`, so both read typed values and stamp details identically.
- Timing is shared: `HistoricalStrengthTiming` (sharedDomain) mirrors Android's
  `historicalStrengthTiming` (unrecorded duration when blank, exact unchanged duration, original
  start kept when the day is unchanged, today ends by now, earlier days at local noon).
- **Deviation from the plan:** the plan proposed moving Android's 923-line
  `HistoricalStrengthWorkoutForm` into shared code. It depends on Android-only APIs (BackHandler,
  java.time, UUID, Android date input, saved-state drafts) and its 0.20 behaviours are covered by
  instrumented tests that cannot run here. Moving it would risk unverifiable Android regressions,
  so Android keeps its form and iOS uses the new shared form that reuses the same rules.
- Known iOS-form limitation: its draft lives in memory (not saved-state), so it is lost if iOS
  ends the app mid-entry; Android's draft protection is unchanged (F24-35).

## 5. Tests (local)

| Suite | Result |
|---|---|
| sharedDomain jvmTest | 765 / 0 failures (incl. `HistoricalStrengthTimingTest` 5, `SetDetailsPolicyTest` 7) |
| sharedStorage jvmTest | 706 / 0 (incl. `SetDetailsJsonTest`, snapshot round trip with and without details) |
| sharedUi unit tests | 55 / 0 (incl. `HistoricalStrengthLogTest` 4) |
| app Kotlin/Java + androidTest compile | pass (`GymSetDetailsJsonTest` instrumented, runs in 7F) |
| test-domain, guidance audit | pass; 311/311 exercises, 14/14 routines |
| Artwork provenance | 302 packaged assets verified |
| Format | pass |

**Not run here (7F):** iOS compile and `IosNavigationCoordinatorTest` (route count now 36),
instrumented Android tests, device screenshots.
