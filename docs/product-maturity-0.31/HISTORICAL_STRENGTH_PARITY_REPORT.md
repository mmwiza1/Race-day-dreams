# Past-workout logging: one form (0.31, 14B)

Closes PA26-018 (form half) and PA26-019.

**Before:** Android had `HistoricalStrengthWorkoutForm.kt` (1,069 lines); iPhone had a smaller
`SharedHistoricalStrengthLog.kt` (480 lines) that lacked several jobs.

**Now:** both use one form.

| Part | File |
| --- | --- |
| Rules, with no screen code | `sharedUi/.../strength/HistoricalStrengthForm.kt` |
| Screen | `sharedUi/.../strength/SharedHistoricalStrengthForm.kt` |
| Exercise picker | `sharedUi/.../coach/ExercisePicker.kt` |
| Native parts | Android: date picker, Back. iPhone: date picker, delete confirmation |

## New on iPhone

Marking a drop set; copying all sets from last time; filling in the last working weight and reps; duplicating a
set; changing or adding an exercise with a warning before anything is lost; editing any set in place;
repetitions in reserve; session RPE; weight unit; yards; minutes and seconds for timed exercises. Editing a
workout logged for a planned day now keeps that link.

## Kept

| Rule | Note |
| --- | --- |
| Dates | `HistoricalStrengthTiming`, already shared. Android's own copy is gone |
| Set details | `SetDetailsPolicy`: drop sets, sides, per-weight or total, band setting, equipment |
| Set identity | Editing keeps each set's identity; copies get new ones |
| Personal bests, working sets, volume | Still calculated only from the saved workout. The form calculates none |
| Saving | Only **Finish workout** saves. Leaving Android's form asks first |
| Drafts | iPhone keeps the whole form, now including the set being typed, and offers to discard it. Drafts written by 0.30 still open. Android keeps it in saved screen state, in the same format |

## Small changes on Android

- A session RPE or duration that is not a number now says what is wrong, instead of showing a system message.
- The exercise picker's title and layout come from shared code. Wording is the same.
