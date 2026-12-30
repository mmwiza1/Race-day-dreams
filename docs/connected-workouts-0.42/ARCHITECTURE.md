# 0.42: what is there, and what will be built

## What 0.41 does

| Part | Now |
| --- | --- |
| Android import | `HealthConnectGateway`: runs only. Every other kind is counted and left out. Its change marker, repairs and retries carry the lessons of USER-BUG-001 |
| iPhone import | `HealthKitRunningReader`: runs only, no heart rate, never deletes |
| Health readings | `HealthSignalImport`: one shared import with a marker for each measure. Not in backups |
| Finished gym workouts | `StrengthSession` in `strength_sessions`. All statistics, bests, goals and recovery read it. It needs at least one exercise, and each set exactly one main result |
| Past workouts | One shared form with a kept draft (`HistoricalLogDraft`), blocks included |
| Link to a planned workout | `GymWorkoutAssociation`: suggested within three days when an exercise matches; the athlete decides |
| Writing to the health app | By choice. Own records carry `rdd:` and are skipped when importing |

**Missing:** a place for a workout whose exercises are unknown, and a way to remember an exercise without inventing a result.

## Decisions

1. **An imported record is not a strength workout.** `ImportedWorkout` holds what the source said. What the athlete says about it is stored apart. A refresh writes only the first part.
2. **Details become an ordinary `StrengthSession`**, entered in the present form and linked to the import. So bests, volume, goals and charts need no second engine.
3. **Remembered, not measured.** A `StrengthSession` can also list exercises with only what is known (weight, number of sets, a note). They are never sets, so they cannot make a best, volume or progress. Native past workouts get this too.
4. **The run import stays as it is.** Gym workouts have their own shared import and marker, built like `HealthSignalImport`. A fault in one cannot stop the other.
5. **Kinds.** Strength, weightlifting, calisthenics, intervals, boot camp, gym machines; on iPhone also functional, core, cross and mixed training. "Other workout" is unknown until the athlete says. Everything else is left out: no walk or tennis match becomes a gym workout.
6. **The same workout twice.** An overlap of more than half of the shorter one with a run, climb, gym workout or import is shown as a question. Until it is answered the import is not counted. "Same" links them, "separate" counts both. Nothing is merged silently.
7. **Deleted at the source:** without entries the import goes; with entries everything typed stays, and the page says that the source removed its copy.
8. **Recovery and progress.** An import without details counts as a workout of its length, with its muscles unknown. No goal moves on it. Heart rate and calories change nothing.
9. **Never written back.** A workout linked to an import is not exported.
10. **Choice.** Off until the athlete turns it on. One more optional Android permission: total calories, the only kind Samsung lists.
11. **Storage 28, backup 21.** Backups hold the workout's identity, kind, times, links and everything typed. They do **not** hold heart rate or calories; those come back with the next import. Same rule as for other health readings since 0.32.

## How it is built

- An import without details is read by counts, calendar and effort as a workout with no sets. Its details are saved under **the import's own identifier**, so a planned link, history and backup need nothing extra.
- A source that writes the same recording again (new phone, edited workout) is recognised by app and start time. Details stay with it.
- When the source corrects the times, saved details follow, unless the athlete changed the times by hand.
- "Other workout" does not count until the athlete says what it was or adds details.
- Two apps with the same workout: the one with details counts, the other asks.
- An import the athlete takes out leaves a mark, so it does not come back.

## Order

B coaching corrections · C model, storage, backup · D Android · E iPhone · F details form · G measurements and cards · H links, counting, duplicates · I screens and Settings · J release rules · K checks and publication.
