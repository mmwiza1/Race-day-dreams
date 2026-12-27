# 22C: one programme architecture and the move from older blocks

Resolves the architecture part of **ARCH-02**. Policy: [22B](22B-RESEARCH-AND-POLICY.md). Before: [22A](22A-INVESTIGATION.md).

## What there is now

| Part | One place |
|---|---|
| Programme type, storage, revisions, backup | `StrengthProgramme`, `SqliteStrengthProgramming` |
| Generator | `StrengthProgrammeGenerator`, with `ProgrammeGeneration`, `ProgrammeSlots` and `StrengthGoalPolicy` |
| What a session holds for its length | `SessionComposer` and `SessionLength` (also used by Gym Now, goals, adaptation and conditioning) |
| Time estimate | `StrengthWorkoutBudget` / `ProgrammeTime` |
| Changing one session | `StrengthProgrammeEditor` through `StrengthCoordinator.changeSession` and `SharedSessionChanges`, on both platforms |
| Gym work next to runs | `RunConflicts` |

Today, Plan, Calendar, Week, widgets, Gym Now, Progress and exercise browsing read the one type. No screen asks which kind of programme it is showing.

## Taken from the older generator

The older generator did some things better. They are now part of the one generator:

- an upper-body session on the day before a demanding run, and a note when leg work follows one;
- no demanding leg work from two days before a race until the day after;
- balanced weekly sets for each muscle, and a second pull and leg pattern in short full-body weeks;
- easier and shorter sessions for running support;
- moving, shortening and skipping one session, which only older blocks offered.

**One difference from the 22B policy:** in race week the current generator's lighter sets are kept *and* the older generator's removal of leg work beside the
race is added. The two rules protect different days, and either alone was weaker.

## Older blocks

An active six-week block becomes the current programme when the app opens or a backup is restored. `SqliteStrengthProgramming.convertOlder` does it in one
transaction:

- sessions, dates, titles, exercises, sets, repetitions, effort, rest and loads are copied. Nothing is generated;
- the programme's identity is `converted:` plus the old one, so doing it again does nothing;
- no clock is read, so the same data gives the same result on both platforms;
- workouts linked to the older block still count;
- the original versions and decisions stay in their tables and in backups, and can be read under **Earlier programmes**;
- if anything cannot be carried exactly, nothing changes. The block stays readable there, and conversion is tried again next time.

| Case | Evidence |
|---|---|
| Active block, edited block, several revisions | `OlderBlockConversionContract`: active block continues; edits, skipped weeks and unusual sessions kept |
| Finished sessions and linked workouts | Same: finished sessions stay finished and protected. Device: `GymAssociationScreenTest`, `GymAssociationRepositoryTest` |
| Stopped block, or every session skipped | Same: closed or left alone |
| Timed, carried, custom and missing exercises | Same: missing exercise leaves the block as it was |
| Restart, repeat, failure part-way | Same: repeated and restarted; an injected failure changes nothing and can be tried again |
| Older backups | `ApplicationBackupRestoreRepositoryContract`; device: `StrengthReleaseStoreTest`, `PrimaryFocusRepositoryTest`, `GymExecutionBackupTest` |
| Workout in progress from an older block | Device: `GymNowScreenTest`, `GymExecutionRepositoryTest` |
| Both kinds of history, and goals | Tables are separate; goals name no programme. The signed-update data gains both in 22G |

## Proof that nothing creates an older block

- `OneProgrammeArchitecture036Test` reads all released source. Only code that decodes saved data builds the older type, only a backup restore writes it, and one
  class generates strength programmes.
- `SqliteLegacyGymProgrammes` and Android's `GymProgrammeStore` lost their save, stop and decide functions. Tests write older rows with their own helper.

## Removed

- `GymProgrammeGenerator`, `GymPlanEditor`, `GymProgrammeOperations` (Android) and `SharedGymProgrammeOperations`.
- The older settings form, preview, exercise swap, load-step review and stop screens, on both platforms.
- Duplicate branches in Today, Plan, Calendar, Week, widgets and Gym Now, and the duplicate Android authored-programme screens.
- `GymProgrammeOperationsTest`, which only tested deleted functions. Its still-relevant rules (one session changes, finished sessions are protected, moves
  are checked) are tested on `changeSession` in `SharedStrengthCoordinatorTest`.
- Three simulation tests that compared the two generators or printed the older one's output: `StrengthIntelligence028SimulationTest`,
  `StrengthGoal033SimulationTest`, `Catalogue0311SimulationTest`. The comparison with 0.35.1 is repeated in 22F.
- One sentence per session, "This session includes … work". The exercise list says the same.

Since 0.35.1, released shared and Android code is about 1,060 lines shorter, including everything added in 22C.

## Kept on purpose

| Kept | Why |
|---|---|
| `GymProgramme` and its payload reader | Reads history, older backups and links. Its `Goal`, `Priority` and `Experience` are used everywhere |
| `SqliteLegacyGymProgrammes`, `GymProgrammeStore` (read and restore) | Earlier programmes, backups |
| Older branch in workout association, source checks and starting loads | Workouts recorded against an older block must still open |

Debt: Android keeps its own Java copy of the store and backup code beside the shared one. That is for 0.39.

## Checks

- Shared rules: 1,198 tests, plus the architecture test. Java rule suites: all pass. Shared screens: 207 tests. Shared storage: all pass.
- Seven Java suites were moved to the one generator. They found five faults in it, all fixed there rather than in the tests: power weeks did not reduce sets;
  running support trained legs every day from four days a week; no hinge with one session a week; no pull in 20-minute power sessions; a note named one day of two.
- iPhone: all shared code and tests compile for the simulator. They run in the final CI.
- Coaching output changed on purpose, and is recorded in `docs/strength-coaching-0.25/coaching-simulation-baseline.txt` and `generation-eligibility.txt`.
