# 0.33 implementation plan

Authorised by the owner on 24 December 2026: 17A to 17G, one draft PR, merge and publication of 0.33.0-test1 / 49 when the
mandatory checks pass. No approval stops between checkpoints. `[skip ci]` until 17G.

| Checkpoint | Work | State |
|---|---|---|
| 17A | Research, audit, architecture | Done: `17A-RESEARCH-AND-ARCHITECTURE.md` |
| 17B | Goal model, storage (schema 23, backup 16), feasibility | Done |
| 17C | Specialist policies in both existing builders, beginner correction | Next |
| 17D | Progression, plateau, achievement, running, bouldering, Gym Now | |
| 17E | Goal screens inside Strength and Progress, both platforms | |
| 17F | Before and after simulations, regressions, consolidated validation | |
| 17G | Signed 48 to 49, merge, publish | |

Not in scope: circuits, supersets, rep ladders, multi-metric logging (0.34) and HYROX coaching (0.35).

## 17B: goals, storage and feasibility

- `StrengthGoal`, `StrengthGoals`: eleven goal types, one main goal and up to four active, edit, pause, resume, complete, archive,
  replace and delete. Every change keeps what the goal was before.
- `StrengthGoalEvidence`: the only place that decides whether a set compares with a target. Warm-ups, drop-set stages, sets with a
  band or machine setting, unknown weight meanings, other exercises and other configurations never count. Weeks for a consistency
  goal are added up, never required in a row.
- `StrengthGoalFeasibility`: needs a change, starting point needed, starting point recorded, room to progress, ambitious, hard to
  judge. Time is compared with the least number of workouts the app's own progression rule needs. No percentage or probability.
- Schema 23 adds `strength_goals`; backup 16 adds the `strengthGoals` section. Older backups restore with no goals.
- Update test: 0.32 has no goal table, so the signed 48 to 49 update can only prove that none is invented and that one can be saved.
  The seeded goals are carried from the next release onwards.
