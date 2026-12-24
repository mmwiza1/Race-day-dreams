# 0.33 implementation plan

Authorised by the owner on 24 December 2026: 17A to 17G, one draft PR, merge and publication of 0.33.0-test1 / 49 when the
mandatory checks pass. No approval stops between checkpoints. `[skip ci]` until 17G.

| Checkpoint | Work | State |
|---|---|---|
| 17A | Research, audit, architecture | Done: `17A-RESEARCH-AND-ARCHITECTURE.md` |
| 17B | Goal model, storage (schema 23, backup 16), feasibility | Done |
| 17C | Specialist policies in both existing builders, beginner correction | Done |
| 17D | Progression, plateau, achievement, running, bouldering, Gym Now | Done |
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

## 17C: programmes that follow a goal

- `StrengthGoalPolicy` is one object used by the six-week builder, the dated builder and Gym Now. Without an active goal the
  output is identical (`noGoalAndAnEmptyPolicyGiveTheSameProgramme`).
- The main goal's exercise is practised twice a week when two sessions can hold it, first in the session; other goals once. It
  replaces the exercise that trained the same movement, so sessions do not grow.
- Doses by goal: maximum strength 3 to 5 repetitions with a second day of 5 to 8, never a single; weight for repetitions uses its
  own count plus a shorter, heavier day; bodyweight, endurance and holds stay at about half to eight tenths of the recent best.
  Effort never passes the builder's own limit, and no weight is invented.
- Muscle goals add direct work after the main lifts and say plainly when none fits. Climbing support keeps one pull a session and
  drops grip and biceps extras. Maintenance is two sets at the usual effort.
- `StrengthGoalConflicts` explains competing goals, races, running first and climbing. It changes nothing.
- Beginner correction: a suitable horizontal press replaces an unsuitable overhead press, and an optional extra above the
  athlete's level is left out. The recorded eligibility list was regenerated for this reason only.
- Comparison: `StrengthGoal033SimulationTest`, 5,760 weeks. No session passed the chosen time. Chest and triceps goals miss a
  muscle in 108 of 480 weeks, hamstrings and calves in 322; most are kits or levels with no suitable direct hamstring exercise.

## 17D: coaching that adapts

- `StrengthGoalCoaching.read` gives one stage, a reason and choices. Order: reached, paused, recovery (the athlete's check-in),
  race, starting point, coming back, ease back, level, moving forward, building.
- Level means four further comparable workouts over at least three weeks without any set better on weight and count together. A bad
  workout, a break of 21 days or a race period is never called level. The choices never include more sets or sessions.
- Race hold, legs only: 14, 7 or 3 days before an A, B or C race, then the app's existing recovery window after it.
- `holdReason` turns a suggested step up into a hold only for an active goal's exercise. Without a goal nothing changes.
- Reaching a target is reported from the recorded set. The athlete marks it complete; the app never edits a goal or date.
- Gym Now leaves a target out when it was trained in two days, is planned today or tomorrow, or a hard run, race, climb or check-in
  comes first, and says why. It only reads the programme.
- Health readings can add one line of caution. They never add work or change a stage. Climbing effort is not recorded, so any climb
  within a day counts the same.
