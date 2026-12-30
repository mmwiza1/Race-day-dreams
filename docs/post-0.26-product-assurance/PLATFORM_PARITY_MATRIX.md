# Android and iOS parity matrix (checkpoint A4)

**Method.** I re-derived this matrix from the source of the published 0.26 baseline (`3ac6a252`):

- the Android navigation graph (`composable("…")` routes in `app/src/main`);
- the iOS route model (`IosRoute.kt`) and the route-to-screen mapping (`IosScreens.kt`);
- the shared screens in `sharedUi/src/commonMain`.

The earlier `docs/PLATFORM_PARITY.md` was used only as a checklist, because it is stale (PA26-013). **Shared Kotlin compilation is not treated as proof of iOS behaviour.** No iOS simulator or iPhone was available. iOS UI tests last ran in CI at 9G (`16c4ed25`), and their scope is in `RELEASE_ACCEPTANCE_0.26.md`.

**Status key:**

| Status | Meaning |
|---|---|
| Both | Same shared screen or equivalent behaviour on both platforms |
| Shared + diff | Shared implementation with platform differences |
| Android only | No iOS equivalent |
| Intentional | A platform constraint or product decision |
| Incomplete | iOS has a reduced version |
| Unverified | Present in source, never executed on iOS hardware |

## Running

| Feature | Android | iOS | Status | Evidence and notes |
|---|---|---|---|---|
| GPS run recording, pause and resume, lock screen | `record-run`, `RunRecordingService` | `Recording` route, `AppleRecordingScreen`, native accessory (6D) | Shared + diff, Unverified (iOS) | Both use the shared `RunMetricsEngine`. Outdoor iOS GPS has never been run on a device. |
| Recovery of an interrupted recording | Time-only and GPS | GPS only: needs `recovery.pointCount >= 2` | **Incomplete** | H22-07 is still present (PA26-005). |
| Run Now (targets, custom, favourites, repeat) | `run-now`, `spontaneous-run` | Record page quick targets | Shared + diff | Different entry point. |
| Planned and structured workout execution, Live Coach | `execute/{version}/{workout}` | Recording with `plannedId` | Both | |
| Race day and race run | `race`, `race-run/…` | `Race` route plus Recording | Both | |
| Running preparation (Quick, Standard, Extended, Skip) | Shared `SharedPreparation` | Shared | Both | 9E and 9G. iOS UI tests covered preparation screens at 9G. |
| Treadmill (indoor) run entry | Treadmill entry from Run Now and Calendar (`TreadmillEntryTest`) | Treadmill option on the Recording page (`AppleRecordingScreen`) | Both, Unverified (iOS) | `manual` on Android is the manual *baseline*, not a run. |
| Run detail: summary, route, splits, HR, GPX export, shoes, comparison, feedback | `activity/{id}` | `Activity` route | Both | |
| Programme adjustment proposals after a planned run | `AdjustmentCard` (`RunFeedbackScreen.kt`) | None | **Android only** | No shared card exists (PA26-023). |
| Long-run durability card | `SharedRunDurabilityCard` used in `ActivityScreens.kt` | Not wired into the iOS run detail | **Android only** | The shared card exists, so this is a wiring gap only (PA26-023). |
| Running PBs and results | Progress / PB pages | `Results` route | Both | |
| Running trends | Progress | `RunningTrends` route | Both | |
| Weekly review, baseline, manual baseline, assessment | `weekly`, `baseline`, `manual`, `assessment` | `Weekly`, `Baseline`, `ManualBaseline`, `Assessment` | Both | |
| Dream Routes | 11 files | `AppleSavedDreamRoute`, `AppleDreamSettings`, `AppleDreamBasemap` | Both | |
| Shoes | `shoes` | `Shoes` | Both | |

## Strength, mobility and bouldering

| Feature | Android | iOS | Status | Evidence and notes |
|---|---|---|---|---|
| Strength home, Gym Now, dated sessions, live workout | `gym`, `gym-now`, `gym-workout`, `gym/session/{id}` | `StrengthHome`, `Gym(date)` | Both | Shared screens (`SharedGymNowScreen`, `SharedGymWorkoutScreen`). Drop sets during a live workout are on both. |
| Strength preparation and warm-up sets | Shared | Shared | Both | 9E. |
| Programme builder, templates, review | `gym-programme-*` | `Programmes` | Both | |
| Exercise library, guides, artwork, muscle maps | `exercises` | `Exercises` (`AppleExerciseLibrary`) | Both | 382 entries on both (shared catalogue). |
| Custom exercises | `strength-custom-exercise` | Library | Both | |
| **Historical (past) workout logging** | `strength/log` uses **Android-only** `HistoricalStrengthWorkoutForm.kt` (1,069 lines) | `StrengthLog` uses `SharedHistoricalStrengthLog` (480 lines) | **Incomplete** | iOS cannot **mark a new drop set**: no toggle, and existing flags are only preserved on edit (`SharedHistoricalStrengthLog.kt:220`). iOS also lacks "Use previous sets", "Use last working set values", the "Change exercise" chip and "Session details" (PA26-019). |
| Strength history and record detail | `strength/history`, `strength/source/{id}` | `StrengthHistory`, `StrengthRecord` | Both | F24-35 resolved. |
| Strength PBs, PB history, manual PB entry | `strength/pbs`, `strength/pbs/history` | `StrengthRecords`, `StrengthHistoricalPbs` | Both | F24-34 resolved. The old parity page still says "Android only" (PA26-013). |
| Strength analytics, exercise progress | `strength/analytics` | `StrengthAnalytics`, `ExerciseProgress` | Both | Shared. |
| Recovery and balance | `strength/recovery` | `TrainingRecovery`, `RecoveryPreview` | Both | |
| Mobility routines and post-strength shortcut | `routines` | `Routines`, `Routine` | Both | |
| Bouldering: live, past, review, detail, history, analytics | `bouldering/*` | `Bouldering*` routes | Both | Shared `SharedBouldering`. |

## Health, data and application

| Feature | Android | iOS | Status | Evidence and notes |
|---|---|---|---|---|
| Health data import | Health Connect (`HealthConnectGateway`) | HealthKit (`SharedAppleHealthGateway`) | Intentional, Unverified (iOS) | Both use `HealthImportPolicy.commitIncremental`. Real HealthKit import has never been run. |
| Writing recorded runs to health store | `RecordedRunWriter` (Health Connect) | Not found in iOS source | **Android only** | Not documented in the old parity page. Recorded in PA26-023. |
| Health Intelligence (HRV, sleep, steps trends) | `health-intelligence` | None | **Android only** | Needs a HealthKit gateway (PA26-023). |
| Onboarding | Native Android `OnboardingView.java` (`welcome`, `goals`) | Shared starting path | Shared + diff | Different flows, already disclosed. |
| Home, Plan, Calendar, Progress, Achievements, Body | Yes | Yes | Both | Shared screens. |
| App backup and restore | Settings | Settings | Both | |
| **Complete backup and restore** (with routes) | On the **Record a run** screen (`RecordingFiles`) | In **Settings** (`completeExport`) | **Shared + diff** | Android users are unlikely to find it in Settings (PA26-016). |
| Storage and recording detail management | `settings/storage` | Detail-retention settings only | Shared + diff | |
| Diagnostics export | `DiagnosticExport` | Present (10 files reference diagnostics) | Both | |
| Evening reminders | `ReminderReceiver` | `IosReminderDelivery` | Both, Unverified (iOS locked delivery) | |
| In-app updates | GitHub updater with certificate pin | None | **Intentional** | iOS distribution has no side-loading updater. |
| Back navigation | System back, predictive back | Native `UINavigationController` stack (6B, `IosNavigationCoordinator`) | Both | The old parity page still says "no back stack" (PA26-013). |
| Rest-timer alerts | `GymRestAlarmReceiver` | iOS notifications | Both, Unverified (iOS) | |

## Summary

| Status | Count (of 47 rows) |
|---|---|
| Both | 30 |
| Shared + diff | 7 |
| Incomplete | 2 (interrupted-recording recovery; past-workout logging) |
| Android only | 5 (adjustment proposals, durability card, Health Intelligence, writing runs to the health store, plus the in-app updater listed as Intentional) |
| Intentional | 2 (health provider, updater) |

Several rows are both Shared + diff and Unverified on iOS hardware.

The most user-relevant gaps for an iPhone user:

1. Past-workout logging is less capable: no new drop sets and no "previous sets" shortcuts (PA26-019).
2. Programme adjustment proposals after runs are missing (PA26-023).
3. Recovery of a time-only interrupted recording is missing (PA26-005).

None makes iOS unusable. **Root cause for 1:** two separate implementations of the same feature (PA26-018).
