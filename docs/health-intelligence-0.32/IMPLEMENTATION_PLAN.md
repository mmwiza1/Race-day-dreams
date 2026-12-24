# 0.32 implementation plan

Authorised by the owner on 23 December 2026: 16A to 16F, one draft PR, merge and publication of 0.32.0-test1 / 48 when the
mandatory checks pass. No approval stops between checkpoints. `[skip ci]` until 16F.

| Checkpoint | Work | State |
|---|---|---|
| 16A | Capability audit | Done: `16A-CAPABILITY-AUDIT.md` |
| 16B | Shared readings, schema 22, one import engine, Health Connect and HealthKit sources | Done: `16B-16C-IMPORTS-AND-DASHBOARD.md` |
| 16C | Health and recovery inside Progress | Done: same document |
| 16D | Baselines, patterns, choices the runner can undo, simulation | Done: `16D-BASELINES-AND-COACHING.md` |
| 16E | Write-back with corrections and deletions, diagnostics | Done: `16E-ADDING-WORKOUTS.md` |
| 16F | Validation, signed 47 → 48, merge, publish | Done: `PUBLICATION_EVIDENCE.md` |

## Design

- **One reading model** in `sharedDomain`; the platform sources only translate records. All arithmetic is shared.
- **Schema 22** leaves `health_observations` as it was and adds details per reading, the import state per category and a list of what was
  written to Health Connect or Apple Health.
- **Each category imports alone.** Readings and their cursor are saved together, so an interruption repeats work but never
  loses or doubles it.
- **Backups leave imported readings out**, as before. They can be imported again. The format stays 15.
- **Not in scope:** Samsung SDK, background imports, 0.33, 0.34, 0.35.
