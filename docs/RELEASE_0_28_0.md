# Race Day Dreams 0.28.0-test1

Strength intelligence and workout execution: more realistic workouts, better use of your equipment, sensible progression at every weight, and easier logging.

## What's new

- **Correct or remove a saved set during a workout.** Tap a saved set to fix its weight or repetitions, or remove it. Removing a set also removes its drop stages.
- **See what comes next.** A "Next" button moves to the next exercise with sets left, and the exercise guide picture is shown while you train.

## Improvements

- Workouts show how long they are likely to take, not just the time you asked for. Gym Now shows both when they differ.
- Generated workouts fill the time you choose much more closely, and when a workout is shorter the reason is stated (for example a beginner set limit or limited equipment).
- Q-Rope workouts now include Q-Rope exercises. Beginners get the standing hammer curl and triceps pressdown. A rowing machine can add an optional easy row at the end, which is not included in the time estimate.
- At home, a loaded exercise can be swapped for a band or bodyweight option, clearly marked when it is measured differently.
- Weight suggestions use real equipment steps (for example 2 kg dumbbells, 2.5 kg on a bar). With light weights, build repetitions first; once you go two repetitions past the range, the next weight is suggested as a trial at the bottom of the range.
- Arms-only sessions now have preparation exercises.
- Equipment names read the same in Gym Now and the programme setup, and Bodyweight stays selected when nothing else is.

## Fixes

- Typing a weight such as 62,5 now works. Values that cannot be saved say why.
- Single-weight exercises such as the goblet squat no longer say "each".
- Finishing a generated workout returns to Gym Now instead of a workout you could start again.
- On Android, programme previews scroll into view, and moving a session no longer offers the date it is already on.

## Known limitations

- The bodyweight exercise library has few arm and pulling exercises, so bodyweight-only sessions can still be shorter than requested. The reason is shown.
- A workout corrected in this version cannot be opened by earlier versions, and a backup that contains one cannot be restored into them.
- Time estimates are approximate.
- Physical device acceptance for USER-BUG-001, the widgets and the earlier release checklists remains open.
