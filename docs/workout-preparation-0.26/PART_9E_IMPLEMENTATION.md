# Part 9E — Workout execution and UI integration

Status: **implemented and locally validated**. It has not been run on an emulator or a physical device. No full CI was run.

Branch `feature/0.26-workout-preparation`, draft PR #69.

| Commit | Scope |
|---|---|
| `302ce21f` | Strength preparation in live gym workouts; `GymWarmup` retired; shared preparation UI |
| `6c717177` | Running preparation: planned runs, race day, Run Now, treadmill; global setting; progress cleanup |
| `53c24200` | Optional 5-minute mobility shortcut after a finished strength workout (D-6) |
| `603c0519` | 9F fixes found in the visual review (Quick share, notes, header padding), warm-up rest helper, tests, screenshots |

## 1. One authoritative engine (F26-19)

- `strength/GymWarmup.kt` and `GymWarmupContractTest` were deleted. All numeric and qualitative warm-up sets now come from `WarmUpSetPlanner`, through `StrengthPreparation`.
- The 0.25 warm-up card (`SharedGymWarmupGuidance.kt`) now renders the planner's `WarmUpSets`:
  - the equipment label (total, per dumbbell, per side, setting or qualitative);
  - each step's rest;
  - a **Use** action that fills the set form as a warm-up set (`warmUp = true`).
- The card still never saves a set by itself, and it is hidden once a working set exists for that slot.
- The Java `GymToolsTestSuite` was moved to the planner. `LoadIncrements.getUNKNOWN()` was used for Java access.
- `ARCHITECTURE.md` and this directory now describe the single engine.

## 2. Shared UI (`sharedUi/.../coach/SharedPreparation.kt`)

`PreparationSection`, used by every surface on both platforms.

**Collapsed (the default)**
- A single row reads "Optional preparation · <mode> · <time> · <progress>".
- The main Start or Log action stays the primary action and is never blocked.

**Expanded**
- Level chips: Quick, Standard, Extended (labelled "+N min" when it lengthens the session) and Skip.
- A one-line purpose.
- Item rows. Each row has:
  - a checkbox (done);
  - − and + to adjust the dose;
  - **Guide**, which opens the catalogue guide;
  - **Swap**, which cycles through the item's alternatives.
- Warm-up set blocks per exercise.
- The notes are shown once: assumed increments, "Use fills…", the safety note and the analytics note.
- **Skip preparation** at the end.

**Accessibility**
- Rows are at least 48 dp. Chips and checkboxes carry `Role` semantics.
- Content descriptions name the item, its dose and its state.
- Text is not truncated at 200% (screenshot 04) or at 360 dp (screenshot 18).

**Hidden preference (D-2 HIDE)**
- The section collapses to a single row, "Preparation suggestions are hidden · Show for this workout".
- A skipped section offers "Show preparation again".
- Structured warm-up segments and manual warm-up set logging are untouched.

## 3. Strength integration

**Coordinator (`SharedGymNowCoordinator`)**
- `preparation: StrengthPreparationView?` holds the plan options, the resolved level and the persisted progress.
- Generation runs on `Dispatchers.Default` through `collectLatest` on a distinct key (workout id, slots, equipment, session minutes). F26-20 is resolved.
- History is read once per open workout and cached, not re-read on every change.

**Gym Now preview**
- Shows one line: "Optional preparation: Standard, about 4 min, within the time this workout sets aside. You can change or skip it once you start."
- It is omitted when the preference is HIDE or the plan is empty.

**Live workout (Android `GymWorkoutScreen`, iOS `AppleGymScreen`)**
- The section sits above the first exercise.
- Each exercise's warm-up card uses the same plan, so the checklist and the card never disagree.

**Rest timer (F26-10)**
- After a saved warm-up set, the suggested rest is the planner's step rest (`WarmUpRest.afterLastSet`).
- After a working set the existing working rest is used, unchanged.
- The rest timer is advisory only, as before.

**Q-Rope and setting-only configurations**
- A short qualitative rehearsal ("easy pulls, build to working effort"), with no kilograms (screenshot 11).

**Session length**
- The session length comes from Gym Now (20 / 30 / 45 / 75 min).
- Saved programme workouts without a session length keep the full `ProgrammeTime` reservation.

## 4. Running integration

**Signals (`RunningPreparationSignals`, shared)**
- Runner status comes from recorded runs only:
  - none → BEGINNER (cautious);
  - a run within 28 days → ESTABLISHED;
  - otherwise RETURNING.
- Recent demanding lower-body training uses the existing `TrainingExposure` within 48 h.
- `lastRunIndoor` gives the treadmill default.
- Nothing new is asked of the runner.

**Where it appears (both platforms)**

| Surface | Android | iOS |
|---|---|---|
| Planned run (upcoming and not yet recorded) | `SharedPlannedWorkoutScreen` | `AppleCalendar`, under "Start with Live Coach" |
| Race day (current goal race, not yet recorded) | `SharedRaceDay`; replaces the old "Race warm-up" link | `SharedRaceDay` via the iOS race route |
| Run Now (unplanned run) | `RunNowScreen`, keyed per day; easy-run context | — (iOS has no separate Run Now screen; the planned-run panel applies) |

**Treadmill**
- An "Indoor or treadmill run" switch (`Role.Switch`, 48 dp). It defaults to the last run's environment.
- When on, travelling drills are removed and no outdoor jog is suggested.

**Segments and mileage**
- When a planned workout already has a WARM_UP segment, no extra jog is added and strides sit at its end (F26-05).
- Checklist completion never creates a run, distance or split.
- A separately recorded race warm-up stays ordinary running mileage and is never linked to the race (D-3; test `separateRaceWarmUpCountsAsRunningButNeverAsTheRace`).

**Today**
- No separate line was added. Preparation lives on the planned-workout page, one tap from Today, so Today stays uncluttered.

**Historical editing**
- Shows no preparation. That path is `HistoricalLog`.

## 5. Global setting (D-2)

`SharedPreparationSettings` appears in Settings on Android (`SettingsScreen`) and iOS (`AppleSettingsScreen`).

- Three radio rows: "Show suggestions (Standard)", "Quick preparation by default" and "Hide suggestions". Each is a 48 dp `Role.RadioButton`, tagged `preparation-preference-<NAME>`.
- The choice is saved immediately.
- The HIDE row adds: "Planned warm-up segments and warm-up sets stay available."
- The override for a single workout is the level chip. It is stored with that workout's progress and never changes the global value.

## 6. Progress lifecycle (D-4)

**Storage**
- `PreparationProgressStore` keeps one record per discipline (`preparation.progress.strength`, `preparation.progress.running`) in the settings table, codec v1.

**Restoring a draft**
- Re-opening the same workout restores the level, ticks, skips, adjustments and session minutes.
- A different workout key starts fresh. Stale progress is never applied (test `cleanupKeepsOnlyResumableWorkoutsAndNeverAppliesStaleProgress`).

**Cleanup**
- Strength progress is cleared when the workout is finished or discarded.
- Running progress is cleared by `PreparationSettingsCoordinator.cleanup(liveKeys)`, which runs whenever the plan or activity state changes. Live keys are upcoming, unlinked planned workouts plus today's Run Now key.
- At most one record per discipline exists, so storage is bounded.

**Errors**
- Malformed or unknown values decode to "not started" and never throw.

## 7. Optional mobility shortcut (D-6)

- When a strength workout is finished, the completion card offers an outlined, secondary "Optional: 5-minute mobility routine" button (testTag `gym-mobility`).
- It opens the existing `mobility-five` routine on Android and iOS.
- It is not prescribed, not logged and not counted.

## 8. Not changed

- The database schema stays at version 20, with no migration and no new routine IDs.
- The catalogue stays at 375 exercises; PR #70 is not integrated. High Knees, the routine march and the treadmill guidance are unchanged.
- Workout logging, PB, volume and recovery calculations are unchanged (see Part 9F).
