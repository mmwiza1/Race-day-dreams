# Strength analytics inventory (Part 8A)

Source: main `1f493bc9`. All strength analytics are computed in `sharedDomain` and drawn by `sharedUi` composables, which Android and iOS both host. Platform differences are noted where a screen exists on only one platform.

Abbreviations:
- **DA** = `DashboardAnalytics.strength`
- **SV** = `StrengthVolume`
- **SR** = `StrengthRecords`
- **SA** = `StrengthAnalytics` (legacy)
- **SP** = `StrengthProgression.timeline`

"Historical coverage" means whether workouts recorded before 0.25 contribute. All existing metrics are recomputed from stored sets, so they do.

## 1. Existing metrics

| Metric | Location | Platform | Calculation | Data source | Historical coverage | Accuracy | Limitations | Recommendation |
|---|---|---|---|---|---|---|---|---|
| Workouts in period | Strength dashboard, Progress strength section | Both | Count of sessions started in the period window | `StrengthSession` | Yes | Correct | Mobility-only sessions count as workouts | Retain. Exclude mobility-only sessions from "strength workouts" (8F.1) |
| Working sets (and previous period) | Dashboard, Progress | Both | Non-warm-up sets of analytics-eligible exercises; the previous window equals the period length shifted back | SV | Yes | Correct as defined | Drop sets count as sets (F25-06) | Retain. Apply the drop-set policy |
| Record improvements | Dashboard | Both | SR progression points in the window that aren't the first for their key, excluding estimates and rep-specific kinds | SR | Yes | Affected by F25-02 and F25-03 | Mixed load basis; setting-only 0 kg records | Correct (8C) |
| Recent PB exercises | Strength Today card | Both | Exercises with a new legacy record recently | SA (legacy) | Yes | Inconsistent with Records (F25-04) | Counts mobility; different categories | Replace with SR (8C) |
| Estimated 1RM trend (weekly best) | Progress strength | Both | Epley on WEIGHTED working sets of 2–10 reps for exercises flagged `estimateOneRepMax`; best per week | `StrengthRecordPolicy` | Yes | Formula correct and bounded | Mixed load basis; no confidence shown beyond qualifying sets | Retain; split by basis (8C) |
| Heaviest set (period, per week) | Progress strength | Both | Max kilograms of WEIGHTED LOAD_REPS working sets of the trend exercise | Sets | Yes | Basis-mixed | Not split by basis | Correct (8C) |
| Load volume by week, previous volume, by exercise | Progress strength, dashboard | Both | Σ kg × reps for WEIGHTED LOAD_REPS working sets | SV / DA | Yes | Not comparable across exercises (F25-05) | Per-implement and per-side ignored; bodyweight excluded | Keep "as entered" per exercise; add comparable external load where the basis is known (8C, 8F) |
| Muscle group spread (primary shares, secondary exposure) | Progress strength, dashboard | Both | One working set split equally between legacy primary `BodyArea`s; secondary counted separately | SV / DA | Yes | Depends on F25-17 classifications | Deadlift misses hamstrings; groups are coarse | Retain the method; switch the display to anatomical regions with the stimulus tiers from 8B; working-set exposure, not volume |
| Recent workouts (names, sets, top set, volume) | Dashboard | Both | Per session | Sessions | Yes | Correct | Volume basis issue | Retain |
| Weekly exercise table (workouts, sets, reps, seconds, metres, load × reps) | Strength analytics screen | Both | SV weekly rows | SV | Yes | Correct as entered | Same as volume | Retain; becomes the per-exercise analytics entry (8F.4) |
| PB records list (heaviest, exact reps, reps at load, bodyweight reps, duration, distance, e1RM) | PB Records screen | Both (iOS has no historical PB entry: F25-20) | SR best per key | SR | Yes | F25-02, F25-03 | No grouping by basis | Correct and extend (8C, 8F.4) |
| PB timeline with self-reported historical PBs | Exercise detail; Android Strength screen | Both (historical entry only on Android) | SP over SA records plus `HistoricalStrengthRecord` | SA + historical | Yes | F25-04 | Legacy engine | Migrate to SR (8C) |
| Session context (region, effort label, lower-body involvement) | Android Strength history rows, Home recovery context | Android history rows (`StrengthScreens.kt`, `RecoveryContextSection.kt`); shared Home uses `hardLowerBodyDates` | `SA.context`: lower-body working sets plus RPE ≥ 8 (set) or ≥ 7 (session) | Sets | Yes | Correct as defined | Without logged effort, never "Hard" (F25-07) | Retain; add the exposure signal (8B) |
| Session load (minutes × session RPE) | Running training-load evidence | Both | Duration × session RPE when both exist | Session | Yes | Correct | Missing without RPE | Retain |
| Recovery review | Training recovery screen | Both | `TrainingRecovery.review` (effort evidence, runs RPE ≥ 8 in 48 h, health trends) | Sessions, runs, health | Yes (14 days) | Correct as defined | F25-07 | Extend (8B) |
| Run/gym conflicts | Recovery screen, programme review | Both | `TrainingRecovery.conflicts` over the next 21 days | Programme + plan | n/a | F25-08 inconsistency | — | Unify (8B) |
| Planned vs completed this week | Strength Today | Both | Programme sessions vs associated actuals | Programme, associations | Yes | Correct | — | Retain |

## 2. Derivable without new logging

- **From sets, conventions and catalogue metadata:**
  - working sets per anatomical region (primary/secondary tiers);
  - training frequency per region (days with ≥1 primary working set);
  - push/pull and upper/lower balance (from roles);
  - unilateral share and left/right parity (count only; sides aren't logged separately);
  - exercise frequency;
  - rep progression at a fixed load;
  - duration progression for holds;
  - distance or load for carries;
  - workout duration trend (where `hasRecordedDuration`);
  - consistency (weeks with ≥ N sessions).
- **Comparable external load:** only where `loadBasis` is TOTAL, or EACH_IMPLEMENT with a known implement count (8C). Pre-0.24 sets have null basis and stay "as entered".
- **Bodyweight-relative strength:** only where a body-mass measurement exists within ±14 days of the set (`AppleBodyMeasurements` / body module). Show "not available" otherwise.
- **Setting progression:** ordered display of the setting labels the user wrote, never numeric unless the label parses as a plain number and the user opts in.

## 3. Needs data the app doesn't reliably have

- **Rest periods:** Gym Now has a rest timer, but actual rest isn't stored per set.
- **RPE and RIR trends:** optional, sparsely logged. Show only with coverage, never imputed.
- **Per-side reps:** EACH_SIDE stores one number by convention, so left/right asymmetry isn't available.

## 4. Platform parity

The dashboards, Records, analytics table and exercise detail are shared composables on both platforms.

Gaps:
- iOS historical PB entry and full history (F25-20);
- the iOS history draft (F25-21);
- Android-only legacy session-context rows on the Strength screen and Home recovery context, which should move to shared code in 8F.2 rather than be duplicated in Swift.
