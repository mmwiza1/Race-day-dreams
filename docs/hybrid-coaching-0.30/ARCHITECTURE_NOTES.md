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
