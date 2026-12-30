# Importing gym workouts

Off until the athlete turns it on. Opening the app checks at most once an hour. Nothing runs in the background. Runs are still imported on their own; a fault in one import never stops the other.

## Which workouts

| Shown as | Health Connect | Apple Health |
| --- | --- | --- |
| Strength | Strength training | Traditional strength training |
| Weightlifting | Weightlifting | – |
| Calisthenics | Calisthenics | – |
| Functional | – | Functional strength training |
| Core | – | Core training |
| Intervals | High-intensity interval training | High-intensity interval training |
| Boot camp | Boot camp | – |
| Cross training, mixed | – | Cross training, mixed cardio |
| Machine | Rowing machine, elliptical, stair machine, stationary bike | Elliptical, stair climbing, indoor rowing, indoor cycling |
| Other: waits until the athlete says what it was | Other workout, exercise class | Other |

Everything else (running, walking, yoga, swimming, climbing, sports) is left out. Neither system has a kind for circuit training; the athlete can choose it.

## Measurements

- Only what the **same app** wrote **during** the workout. A calorie total for the whole day is never used.
- Health Connect's own totals are not used: they fill gaps with an estimate.
- Apple has no total calories; the app adds the active and the resting part when both are there.
- Apple hides a refused permission, so "nothing found" never wipes an earlier value and a missing workout is never taken for a deleted one.
- Health Connect can name parts of a workout (squat, 12 repetitions). Apple cannot.

## When something goes wrong

| Case | What happens |
| --- | --- |
| Heart rate or calories refused | Workout imported without them |
| Reading fails halfway, or the app leaves the screen (Health Connect then refuses all reading) | What was read is saved. The marker stays, so the same period is read again on the next opening, after 2 minutes at the earliest |
| Marker expired or rejected | The whole period is read again; nothing appears twice |
| Permission taken away | Copies stay; the app says that access is off |
| Heart rate arrives after the workout | Workouts of the last three days are read again at each import |
| Record under 1 minute, over 12 hours or in the future | Left out alone and counted in the diagnostic report |

The refusals seen earlier with daily totals have the same cause: Health Connect allows reading only while the app is on screen. A background permission is not needed for this.

## The owner's Samsung scenario

| Step | Proven by | Still open |
| --- | --- | --- |
| Record on Galaxy Watch 7, sync to the phone | – | Real watch and phone |
| Samsung Health writes the workout to Health Connect | Samsung's documentation: exercise sessions are shared | Which kind, and whether heart rate and calories come with it: real phone |
| Import with length and measurements | Tests with invented records through the real Health Connect library classes | Real phone |
| Add exercises, sets, weights | Checkpoint F | – |
| See it in history and analysis | Checkpoints G and I | – |

**No import from a real Samsung watch has been verified.**
