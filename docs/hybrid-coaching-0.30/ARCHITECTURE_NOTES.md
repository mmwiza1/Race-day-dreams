# 0.30 architecture notes

- **Races:** table `season_races` (schema 21). `race_goal` stays and mirrors the race the programme
  builds towards next, so older readers keep working. `SqliteSeason` is the only writer of both.
- **Migration 20 → 21:** adds five tables and copies a dated saved race as `first-race`, priority A,
  upcoming. Nothing is altered or deleted; a failure leaves schema 20 untouched. No project is invented.
- **Backup 15:** a strict `season` section. Backups 1–14 restore with their one race. Newer formats,
  unknown fields and a missing section are refused before any change.
- **Planning:** `RaceSeasonPlanner.build` makes one programme; `update` says whether race changes need
  nothing, a small adjustment or a rebuild. A single race gives exactly the 0.29 programme.
- **Goal of a workout:** use `PlanVersion.goalFor(workout, races)` or `goalAt(date, races)`, never
  `goalSnapshot().raceGoal()`, when a programme may contain several races.
- **Diagnostics:** counts and enums only (`racesAhead`, `raceConflicts`, `race_season_update`).
- **Coordination:** `HybridCoordination` turns sessions of every sport into one list with demand
  categories and returns explained notes. It is pure and changes nothing. `TrainingSessions.kt` builds
  the list from `CoachUiState`. Add a sport there, not in each screen.
- **Check-in:** `CheckInGuidance` decides what may be offered; `CheckInCoordinator` is the only writer.
  A run change is a new plan version, a strength change a forward programme revision, a climb a state
  change. `AcceptedAdjustment.restoresFrom` names the version that holds the original, so undo needs no copy.
  Undo is refused if the programme changed since. Rebuilding a plan replaces accepted changes.
- **Kept notes:** setting `coaching.kept.notes` (latest 20 keys). It travels in backups like every setting.
- **Gym days:** `intendedStrengthDay` is the only source for "Strength day · no programme yet" on Home,
  Plan, Calendar and the widget.
- **Projects:** `SqliteSeason` stores projects and links by session and problem id;
  `reconcileClimbing` removes links whose problem is gone. Attempts are always counted from sessions.
- **Tests:** `Hybrid030Test` runs the coordinators over real SQLite on the JVM (`JdbcDatabase`), so
  persistence is covered without an emulator.
