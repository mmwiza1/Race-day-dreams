# 0.28 coaching policy decisions

Material decisions made while implementing 0.28. Each is conservative and reversible.

1. **Estimated, not requested, duration.** Every surface shows the generated session's estimate
   (`WorkoutDuration`). Gym Now also shows the requested length when they differ. Estimates are
   labelled "about"; they are not completion times. Authored programmes keep their stored budget.
2. **No padding.** Sessions are never filled with repeated movements to reach the requested time.
   Below 75 % of the request, the reason is stated: beginner set limit (16 sets), running-first set
   limit, 20-minute rule (two sets per exercise), compact session, exercise pool exhausted, or time.
3. **Experience-aware workload.** Session set limits: beginner 16, intermediate 24, experienced 28,
   running-first 16. Up to 3 sets per exercise for beginners, running-first and short accessories,
   otherwise 4. Exercise limits rise with time (6 / 8 / 10).
4. **Equipment step progression.** The next load is one real equipment step (bar 2.5 kg, dumbbell
   2 kg, kettlebell 4 kg, machine 5 kg, or the user's own increments). If that step is more than 15 %
   of the current load, the advice is to add repetitions or a set first, and no load is suggested.
   After the top of the range plus two repetitions on every set at the intended effort, a trial of
   the next weight at the bottom of the range is offered, with a return rule if the first set is
   harder than intended. A recommended increase always names a load.
5. **Effort wording.** "Effort was recorded" and "effort was missing" are separate reasons;
   missing effort never justifies an increase.
6. **Q-Rope and rower.** Four rep-counted Q-Rope exercises (setting, never kilograms) are
   generated. The standing hammer curl and triceps pressdown are beginner-friendly; the chest press
   and squat, and all hand-over-hand pulls, stay intermediate (loop coordination, return strand near
   the feet, split-stance balance). The rower is never used for strength sets;
   when time remains, an optional easy row is suggested outside the estimate.
7. **Home alternatives.** A substitute may change how it is measured (for example reps with a band
   instead of a loaded row). It is labelled "measured differently" and no load is carried over.
8. **Live corrections.** Saved sets can be corrected or removed during a workout. Removing a set
   also removes its drop stages. Corrections are recorded as events, so the log keeps its history.
9. **Bodyweight catalogue (PA26-004).** Not expanded in 0.28 (large catalogue expansion is out of
   scope). Proposed additions for owner decision: pike push-up, bench or chair dip, doorframe or
   towel row, bodyweight triceps extension, isometric towel curl.
