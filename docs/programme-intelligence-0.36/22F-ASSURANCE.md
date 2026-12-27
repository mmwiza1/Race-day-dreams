# 22F: programme assurance

0.35.1 against 0.36, with the same test files run on both. Every athlete is invented. Raw tables are in [`data/`](data).

## The comparison

`Assurance036Test`: 12 athletes, 20 to 90 minutes at 12 weeks, plus 45 and 60 minutes at 4, 8, 16 and 24 weeks. That is 180 programmes and 6,768 sessions.

| Measure, across programmes | 0.35.1 | 0.36 |
|---|---|---|
| Sessions within 85–100% of the time asked for, median programme | 50.5% | 100% |
| Sessions longer than asked for | 1,795 | **0** |
| Clearly short with no reason given | 3,371 | **0** |
| Clearly short, reason given | 0 | 513 |
| Refused requests | 0 | 0 |
| Wrong equipment or level | 0 | 0 |
| Hard leg work the day before a hard run | 280 | **0** |
| Weekly working sets: lowest / median / highest | 12.5 / 47 / 82 | 12 / 42.5 / 127.5 |
| Sets a week for the least-trained muscle: lowest / median / highest | 0 / 2.8 / 5.8 | 0 / 3 / 12.8 |
| Weekly horizontal and vertical pulls, median | 2 and 1 | 2 and 2 |
| Different exercises in a programme, median | 9 | 13 |
| Exercises for an active squat goal, times a week | 2 | 2 |
| Same workout as a week earlier, median | 90% | 90% |

Repeating most of a session from week to week is intended: an athlete can only progress on an exercise that comes back.

### Share of sessions within 85–100% of the time asked for (0.35.1 → 0.36, 12 weeks)

| Athlete | 20 | 30 | 45 | 60 | 75 | 90 |
|---|---|---|---|---|---|---|
| Beginner, full gym | 75 → 100 | 0 → 87 | 0 → 100 | 0 → 100 | 0 → 0 | 0 → 0 |
| Beginner, dumbbells | 75 → 100 | 25 → 100 | 0 → 100 | 0 → 100 | 0 → 0 | 0 → 0 |
| Returning beginner | 75 → 100 | 0 → 91 | 0 → 100 | 0 → 100 | 0 → 0 | 0 → 0 |
| Intermediate | 100 → 100 | 100 → 100 | 94 → 100 | 55 → 100 | 0 → 100 | 0 → 100 |
| Experienced, muscle | 100 → 100 | 93 → 100 | 91 → 100 | 18 → 100 | 0 → 91 | 0 → 36 |
| Strength only | 100 → 100 | 100 → 100 | 83 → 95 | 41 → 100 | 0 → 95 | 0 → 45 |
| Running first | 100 → 100 | 100 → 100 | 50 → 100 | 0 → 50 | 0 → 0 | 0 → 0 |
| Hybrid | 100 → 100 | 100 → 100 | 94 → 100 | 55 → 100 | 0 → 100 | 0 → 66 |
| HYROX support | 100 → 100 | 100 → 100 | 100 → 100 | 83 → 100 | 0 → 100 | 0 → 94 |
| Climbing support | 100 → 100 | 91 → 100 | 83 → 100 | 75 → 100 | 0 → 100 | 0 → 100 |
| Body weight only | 100 → 100 | 83 → 100 | 83 → 88 | 0 → 94 | 0 → 0 | 0 → 0 |
| Squat goal | 100 → 100 | 100 → 100 | 100 → 100 | 83 → 100 | 0 → 100 | 0 → 100 |

### Weaker results and limits

- **Beginners, runners and bodyweight-only athletes who ask for 75 or 90 minutes get about 60.** Their set limits stop there, and each session says so. The
  limits come from the research in 22B and were not raised to reach a number.
- **Fewer one-sided exercises:** 669 → 484 in total. Many earlier ones were one-arm rows. At 20 minutes most plans now have none.
- **Six of the six movement patterns become five** for hybrid and HYROX support at 30 minutes, and for climbing support and the squat goal at 20.
- Short sessions often hold **fewer sets** than before. The old ones ran over the time asked for.

### Found by this comparison and fixed

- Runners' 30-minute plans had lost single-leg work. The hip hinge is now done one leg at a time.
- Bodyweight plans said nothing suitable was left to add, while calves were untrained.
- A beginner with dumbbells and 20 minutes got **no pulling at all**, because a one-arm row did not fit after the press. Push and pull now take turns.

Each is now a permanent check in `Assurance036Test`.

## A hybrid season like the owner's

`AuditSeason035Test`, on both versions. **Assumed:** half marathons on 9, 16 and 30 May 2027, a HYROX race on 26 June, running most days, three gym days, a full
gym, an intermediate athlete, squat 87 kg × 10 aiming for 100 kg × 10.

| | 0.35.1, 60 min | 0.36, 60 min | 0.35.1, 45 min | 0.36, 45 min |
|---|---|---|---|---|
| Gym sessions: median and longest minutes | 40 and 53 | 59 and 60 | 39 and **53** | 43 and 45 |
| Squat sets a week, median | 6 | 6 | 6 | 6 |
| Lower-body sets on the day before a demanding run, all season | 165 | 99 | 165 | 93 |
| Gym on a race day | none | none | none | none |

The squat goal stays in every ordinary week, and race weeks still get lighter. **This does not predict that 100 kg × 10 will be reached.**

**Left for 0.37:** ordinary weeks have no full rest day; the halves are 7 and 14 days apart, which the app says is too close to recover and build; three weeks
have no HYROX station day.

## Saving, restarting, moving and restoring

| Journey | Evidence |
|---|---|
| Create, preview, edit, activate, start, restart, recover, finish early, correct, progress, replace, back up, restore | `CriticalJourneysTest`: one journey through the real database |
| Older block becomes the current programme, once | `OlderBlockConversionContract` on both platforms; a block written by 0.35.1 itself in the walks |
| Older, current and cross-platform backups | `ApplicationBackupRestoreRepositoryContract`, `GymExecutionBackupTest`, `StrengthReleaseStoreTest` |
| Personal bests, goals and linked workouts stay right | The same journey, before and after replacement and restore |

Changing a programme is refused while one of its workouts is open. Afterwards the finished workout keeps the version it started from.

## One architecture

| Check | Result |
|---|---|
| One generator | `StrengthProgrammeGenerator`, called from one place, `SharedStrengthGenerationCoordinator` |
| Nothing creates an older block | `OneProgrammeArchitecture036Test` reads all released source |
| One time estimate | `ProgrammeTime`, used through `WorkoutDuration` and `StrengthWorkoutBudget` |
| One rule for what fills a session | `SessionLength`, for programmes, Gym Now and the strength part of conditioning |
| Same form gives the same plan on both platforms | One shared screen and coordinator |

**Still there on purpose:** `GymProgramme` as the shape of old data, its readers and `OlderProgrammes`. They read history and old backups and may only go when those no longer
need reading. **Remaining duplication:** Gym Now builds a single session with its own exercise choice (`GymNowWorkouts`), then uses the same length and time
rules. HYROX changes a finished programme rather than generating its own.

## Speed

Desktop Java, median of 20 (slowest twentieth in brackets), with an emulator running beside it. **Not a phone.**

| Work | 0.35.1 | 0.36 |
|---|---|---|
| Create, save and preview, 1,000 earlier workouts | 25.8 ms | 33.8 ms (59.5) |
| Open a saved preview | 7.8 ms | 8.1 ms (11.5) |
| Edit a workout | 21.4 ms | 22.9 ms (29.8) |
| Load the programme screen | 0.5 ms | 3.8 ms (4.6) |
| Prepare a change to later workouts | 37.1 ms | 37.5 ms (47.1) |
| Generator alone, 24 weeks | 16.7 ms | 12.5 ms |
| Gym Now workout | 9.7 ms | 1.3 ms |
| Move an older block, 12 sessions | – | 14.9 ms (34.4) |
| Back up and restore, large history (single runs) | 1,367 and 676 ms | 1,264 and 633 ms |

- Creating is slower because it now reads recent workouts and suggests a set-up. An early version read the whole history and took 85 ms; it now reads the last 100.
- The programme screen now also reads the summary and earlier versions.
- Calendar and Home times overlap between versions. The widget snapshot was 18–34 ms before and 27–44 ms after, in three noisy single runs. It may be slightly slower.

## Walked in the real app

Android 15 emulator, with 26 weeks of synthetic history restored from a backup that 0.35.1 wrote itself (GitHub run 52109875513, commit `355e8c928`).

![An older six-week block after the update](images/walk-older-block.webp)
![Creating, previewing and starting a programme](images/walk-create.webp)
![Gym Now: start page, choices, a 90-minute workout and a live one](images/walk-gym-now.webp)

| Walked | Result |
|---|---|
| Restore the 0.35.1 backup with a running six-week block | The block is the current programme; dates and sessions are the same; Home and Strength show the next one |
| Create a programme from Strength, from Home and beside a race | All open the same page; suggested level, equipment and length are explained |
| Preview, swap, start, then Home, Strength and Gym Now | Sessions of about 60, 58 and 60 minutes for 60 asked; all three pages follow the new programme |
| Generate 30 and 90 minutes | 28 and 84 minutes |
| Start, leave and find the workout again | Offered as unfinished |
| Dark mode with the largest text | Everything can be read and reached |

**Found and fixed:** after starting, block names lost their capital letter and the same explanation had another label.
**Not seen in this walk:** the Plan and Calendar pages after starting. Three scripts tried to open a tab from a page that has none and stopped there.
Device tests cover those pages.
