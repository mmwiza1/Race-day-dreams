# 0.30 architecture notes

- **Races, one source:** `season_races` (schema 21) is the only source. The older single `race_goal` row
  stays for the profile and older backup formats, but its race is never read directly: both stores
  (`SqliteAthleteProfile`, Android `SqliteUserPreferencesRepository`) return `SqliteSeason.currentGoal`,
  worked out from the season for today. So a passed, completed, missed, cancelled or deleted race cannot
  come back as the goal, even from a stale row. Goal setup edits the race it showed, never another.
  Home, Race Day, strength, widgets and backups read through these.
  *Debt:* the row and the single `raceGoal()` field can go once backups before format 15 are dropped.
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
  Undo is refused if the programme changed since.
- **Changes that outlive a rebuild:** `CheckInCarryOver` runs whenever a plan is saved (rebuild, race
  update, move, skip) in the same transaction, and before each refresh, which repairs work interrupted by
  an older or outside route. `AdjustmentReview` compares the choice with the new session: same session,
  kept; different session, the choice is applied to it and explained; none, or a race, a reminder with no
  undo. Harder sessions a new plan puts inside the easier days are eased, shown and reversible. A choice
  the runner undid is never applied again. The new original is saved as its own version, so undo returns it.
- **Still unwell:** `CheckInGuidance.stillUnwell` stays true until the runner answers again, reports a
  return or records a later run. `WeeklyCoaching.whileUnwell` then removes every return or progression.
- **Kept notes:** setting `coaching.kept.notes` (latest 20 keys). It travels in backups like every setting.
- **Gym days:** `intendedStrengthDay` is the only source for "Strength day · no programme yet" on Home,
  Plan, Calendar and the widget.
- **Projects:** `SqliteSeason` stores projects and links by session and problem id;
  `reconcileClimbing` removes links whose problem is gone. Attempts are always counted from sessions.
- **Tests:** `Hybrid030Test` runs the coordinators over real SQLite on the JVM (`JdbcDatabase`), so
  persistence is covered without an emulator.
