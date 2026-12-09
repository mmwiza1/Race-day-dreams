# Strength usability and iOS strength-history parity (0.24 Part 7A)

Reviewed on 9 December 2026 against `main` at `524a3357`.

## Evidence

This review is source-level only. It traced:

- **Screens:**
  - `SharedGymWorkoutScreen.kt`, `SharedGymNowScreen.kt`, `SharedGymWorkoutBuilderScreen.kt`;
  - `StrengthSetTable.kt`, `SharedGymWarmupGuidance.kt`;
  - Android `HistoricalStrengthWorkoutForm.kt`, `StrengthScreens.kt`, `StrengthRecordsScreen.kt`;
  - iOS `IosScreens.kt`, `AppleGymScreen.kt`, `AppleHistoryScreen.kt`, `AppleExerciseLibrary.kt`.
- **Domain and storage:**
  - `StrengthSession`, `StrengthRecords`, `GymSupersets`, `GymWorkoutDefinition`;
  - `StrengthEvidenceJson`.

No app was run in this checkpoint, so no simulator, emulator or device observations are claimed.
Each statement names the code it rests on.

## Preserved 0.20 behaviour (must not regress)

The Android historical form (`HistoricalStrengthWorkoutForm.kt`) has:
- explicit **Save exercise** and **Finish workout** actions;
- "Include the current exercise?" before finishing;
- "Keep changes to …?" when switching exercises with unsaved changes ("Save and switch");
- **Discard draft** confirmation, with drafts persisted in `SqliteStrengthDrafts`;
- **Use previous sets**, with the note "Copied from last time. Keep only the sets you actually did.";
- **Duplicate previous set** and **Use last working set values**;
- readable saved-set summaries under "Saved exercises".

The live workout (`SharedGymWorkoutScreen`) has:
- **Finish and save workout**, plus a confirmation when finishing early;
- **Discard unfinished workout**, with confirmation;
- save-retry and reload recovery;
- a "Last time" panel with **Use last time**;
- warm-up set marking;
- superset rounds;
- an "Equipment busy?" swap.

Every 7D change must keep all of these.

## Capability review

Classes used below:
- **OK**: works as intended.
- **Defect**: something that exists behaves wrongly or misleadingly.
- **Missing**: a capability gap.
- **Enhancement**: optional.

| Area | Current behaviour (source) | Class | Note |
|---|---|---|---|
| Gym Now | Shared on both platforms (`SharedGymNowScreen`); equipment-aware composition (`GymComposition`) | OK | Generation redesign is out of scope (#65). |
| Planned strength sessions | Programme slots run through `GymExecution`; both platforms | OK | |
| Free strength sessions | "Add exercises as you go. Nothing is logged until you enter a set." | OK | |
| Historical workout logging | Android: full form. iOS: **none** (`saveStrength` is not called from `iosMain`) | Missing (parity) | P-1 |
| Exercise selection | Search by name or alias (`ExerciseSearch`); browse filters for area, role and equipment | OK | Equipment words in the search box do not match (F24-04). |
| Exercise switching | Android form "Change exercise" clears entries when the measurement differs. Live: swap or substitution sheet. | OK | |
| Previous-set reuse | Live "Use last time"; form "Use previous sets", "Duplicate previous set", "Use last working set values" | OK | |
| Editing and removing exercises | Form: Edit / Remove per exercise, Remove set N. Live: set rows editable (`onEdit`, Role.Button). | OK | |
| Saving individual exercises | Form "Save exercise" | OK | |
| Finishing workouts | Both flows have explicit finish and confirmation | OK | |
| Editing or deleting a saved workout | Android "Edit strength workout" and `deleteStrength`. iOS: **neither** | Missing (parity) | P-2 |
| Timed movements | `DURATION` / `LOAD_DURATION` entry as seconds or m:ss | OK | **No hold timer** inside a set; the user types the time (Enhancement E-1). |
| Weighted holds | `weighted-plank`, `weighted-side-plank`, `weighted-wall-sit`, `standing-pallof-hold` | Defect (minor) | The weighted plank lists a plate only, not a vest (F24-02). Logging still accepts any kg. |
| Unilateral exercises | Reps entered with no per-side indication; 52 entries carry the Unilateral role | **Defect** | The convention is not shown, so "8" for a Bulgarian split squat is ambiguous between per leg and total. Future PB comparisons rely on users being consistent (F24-08). |
| Load convention for pairs | "Per hand" appears only for `farmers-carry` and `suitcase-carry` (hard-coded ID check in two places) | **Defect** | Dumbbell presses, curls and lunges show plain "Load", so per-dumbbell vs total is ambiguous (F24-07). |
| Resistance bands | Six band exercises are `REPS_ONLY` with no resistance field | Missing | L-3 |
| Machine resistance setting | No field | Missing | L-4, needed for the rope machine |
| Supersets and circuits | Groups of two or more exercises with rounds and "Continue to next movement · round N" | OK | |
| Drop sets / weight reductions | Logged as consecutive sets at lower load. No marker; the rest timer behaves as normal. | Enhancement | E-2 / D-11 |
| Equipment-aware filtering | Library equipment-group filter; Gym Now equipment profile | OK | New equipment (endless rope machine, suspension trainer, weighted-vest alternatives) must join the filters. |
| PB calculation | `StrengthRecords`: keys by exercise ID, mode, measurement, kind, reps and load; skips warm-ups | OK, with one limit | Duration PBs for future **stretches** would be meaningless. Mobility roles must be excluded from PBs (7C requirement R-PB). |
| Workout summaries | Live summary shows active time and sets; history lists sessions | OK on Android. Partial on iOS. | P-3 |
| PB records screen | Android `strength/pbs` and `strength/pbs/history` | Missing on iOS | P-4 |
| Historical PB entry | Android-only form in `StrengthScreens.kt` | Missing on iOS | P-5 |
| Draft preservation | Shared draft storage; Android form uses it | OK on Android; iOS live workout recovery OK | |

### Confirmed defects (not just missing features)

1. **F24-07 Load convention.** `StrengthSetTable.kt:72` and `HistoricalStrengthWorkoutForm.kt:382`
   label "per hand" only for two hard-coded IDs. Every other dumbbell or kettlebell pair shows
   "Load", which invites inconsistent per-dumbbell vs total entries.
2. **F24-08 Per-side convention not shown.** Unilateral reps and durations carry no "per side"
   label anywhere in entry or display.
3. **F24-01 to F24-03 Catalogue metadata errors.** These affect selection and filtering:
   - lunge duplicates;
   - walking lunge listed as barbell-only;
   - cossack squat marked as loaded;
   - weighted tibialis raise;
   - pistol guide describes an assisted pistol;
   - weighted plank has no vest option.

## Owner's 5 December session as an acceptance scenario

The movement-by-movement table is in
[EXERCISE_REQUIREMENTS_MATRIX.md](EXERCISE_REQUIREMENTS_MATRIX.md#owners-5-december-session-can-each-item-be-logged-after-024).

| Stage | What can be logged |
|---|---|
| Today | 3 of 13 items cleanly, plus the plank block in part. The other 9 movements have no catalogue entry. |
| After 7B | All 13 can be logged. |
| After 7D | The per-side, per-direction, per-dumbbell and band or setting details are explicit rather than implied. |

### The plank finisher, set by set

The finisher is one minute with a 10 kg vest, a brief rest, then one minute without the vest.

| Option | Sets | Effect |
|---|---|---|
| A (recommended) | `weighted-plank`: 10 kg × 60 s, then `plank`: 60 s | Two exercises in one session. Each keeps its own PB line. |
| B | `weighted-plank`: 10 kg × 60 s, then 0 kg × 60 s | Allowed today. The 0 kg set creates a duration PB keyed to 0 kg under the weighted entry, which is less clear. |

The brief rest is not a logged value and needs none. A superset is not required. If the owner
wants it shown as one block, grouping the two as a superset of one round works today.

## iOS strength-history parity

| Capability | Android | iOS | Gap | Shared logic already available |
|---|---|---|---|---|
| Historical workout creation (past date, duration, notes) | `HistoricalStrengthWorkoutForm` (app module, 920 lines) | None | **P-1** | `StrengthCoordinator.saveStrength` (sharedUi), `SqliteStrengthDrafts` |
| Historical workout editing and deletion | Edit via the same form; delete in `StrengthScreens` | None | **P-2** | `saveStrength`, `deleteStrength` |
| Exercise and set logging (live) | Shared | Shared | None | — |
| Workout summaries and history | `strength/history`, `strength/source/{id}` | `AppleHistoryScreen(strengthOnly)` lists sessions and exercise names; `AppleStrengthRecord` shows recorded sets | **P-3**: partial | Shared state |
| Personal-best records screen | `StrengthRecordsScreen` (Android) | None | **P-4** | `StrengthRecords` (domain) |
| Historical PB entry and PB history | `StrengthScreen` sections | None | **P-5** | `saveHistorical` / `deleteHistorical` (shared coordinator) |
| Previous-set reuse | Live and form | Live only | Follows P-1 | — |
| Programme management | Shared screens | Shared (`AppleStrengthProgrammes`) | None | — |
| Exercise filtering and library | Shared | Shared | None | — |
| Draft preservation | Form drafts and live recovery | Live recovery | Follows P-1 | Shared draft storage |
| Strength analytics | Shared | Shared | None | — |

**Recommended approach (7D):**
- **Move the form to shared UI.** Move `HistoricalStrengthWorkoutForm` into `sharedUi/commonMain`
  as `SharedHistoricalStrengthForm`. Android keeps its current route and look; iOS gets a native
  route pushed in the Strength tab's navigation stack. `PLATFORM_PARITY.md` already recommends the
  same move for the PB screens.
- **Reuse what the 0.23 shell already provides.** Use its host hooks:
  - native date picker (`LocalHostDateInput`);
  - native destructive confirmations (`LocalHostConfirmations`);
  - keyboard Done (`LocalHostKeyboardEditing`).
  The iOS shell and navigation are not redesigned, and no business logic is duplicated.
- **Prerequisite.** Before the move, Android-only APIs in the form (`java.time`, `UUID`,
  `BackHandler`, `rememberSaveable` with Android types) must be replaced with the shared
  equivalents the other shared screens already use.
- **Order.** The per-side and per-dumbbell labels (L-1, L-2) are implemented once, in the shared
  form and set table. That is why they follow the move.

## Optional enhancements (not required for accurate logging)

- **E-1:** hold timer for timed sets.
- **E-2:** drop-set and failure markers (D-11).
- **E-3:** set-level side tag (left/right) for asymmetrical training. This needs the same codec
  change as L-3, so it should be designed with it but implemented only if the owner wants it.
- **E-4:** equipment words in text search (for example "kettlebell" matching via equipment
  metadata).
