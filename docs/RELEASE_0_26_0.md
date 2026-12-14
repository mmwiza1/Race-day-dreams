# Race Day Dreams 0.26.0-test1

This development build adds optional, workout-specific preparation for runs and strength sessions. It suggests what to do before you start, fits that into the time you have, and stays out of your way if you would rather begin straight away.

## What's new

- **Preparation before every run and strength workout.**
  - It sits in a collapsed, optional section; starting the workout is always the main button.
  - Choose Quick, Standard or Extended, or skip it.
  - Each item can be ticked, adjusted, swapped or opened in its guide.
- **Running preparation follows the session.**
  - Easy, recovery and long runs, threshold and interval sessions, and 5K to marathon race days each get suitable preparation.
  - Beginners and people returning after a break get a lighter version.
  - Training plans that already include a warm-up segment are not given an extra jog.
  - An indoor or treadmill switch removes drills that need space to travel.
- **Strength preparation follows your exercises.**
  - You get a short general warm-up, then lighter warm-up sets for your first demanding lifts.
  - The warm-up loads come from today's planned load or your recent sets. You do not need to have recorded effort.
- **Warm-up loads match your equipment.** Barbell total, per dumbbell or kettlebell, per side, or a machine setting. When the rounding assumes typical plate or dumbbell steps, it says so. Q-Rope and machine settings are never turned into kilograms.
- **Use fills in a warm-up set for you.** A set is only recorded when you save it. After a saved warm-up set, the rest timer suggests the warm-up rest. Rest between working sets is unchanged.
- **A setting for preparation.** Settings › Preparation suggestions: show Standard, use Quick by default, or hide suggestions. Hiding them keeps planned warm-up segments and manual warm-up sets.
- **Your preparation progress is kept** if you leave the workout and come back. A different workout always starts fresh.
- **Mobility after strength training.** After you finish a strength workout you can open an optional 5-minute mobility routine.
- **Seven new exercises,** each with a written guide, muscle map and illustration:
  - A-march;
  - A-skip;
  - B-skip;
  - butt kicks;
  - carioca;
  - ankling;
  - rowing machine.
- **Rowing machine is its own equipment choice,** separate from the seated cable row. Rowing is logged as time only.

## Improvements

- **Short workouts keep short preparation.**
  - Standard preparation in a 20-minute Gym Now session takes under 4 minutes.
  - Quick is always shorter than Standard.
  - Quick and Standard use the time the workout already sets aside, so the session does not get longer and no exercise is dropped.
  - Extended says how much time it adds.
- **Carioca distance is recorded per direction,** for example "8 m per direction".
- **B-skip is never suggested automatically.** It is a technical drill, so it is only available from the exercise library and manual logging.

## Fixes

- The previous warm-up suggestion and the new preparation no longer give different advice. There is now one warm-up engine.

## Known limitations

- Preparation is general exercise guidance, not a medical assessment or an injury-prevention claim. Warm-up sets and preparation do not add to the recovery estimate.
- Beginner and returning runners can see identical Quick and Standard plans. This is because their preparation is already reduced.
- Arm-only sessions offer no Quick preparation ("Nothing extra is suggested").
- With very limited equipment, such as Q-Rope only or bodyweight only, long Gym Now sessions can still be shorter than the requested time.
- A backup made with 0.26 that includes a rowing machine choice cannot be restored into 0.25.
- iPhone builds are unsigned engineering builds.
- Physical Galaxy S24 and iPhone checks are still outstanding, including TalkBack, VoiceOver, Dynamic Type and performance with a long history.
- The new exercise illustrations and preparation screens are awaiting the owner's final visual review.

## Data, privacy and licensing

- Your existing workouts, personal bests, programmes, drafts and settings are kept when you update.
- The database format is unchanged. Preparation choices are stored as ordinary settings and included in backups.
- Ticking preparation items never creates a workout, a set, a run or distance.
- Warm-up sets stay out of personal bests, working sets and volume.
- A separately recorded race warm-up counts as running but is never treated as the race.
- There are no new permissions, accounts or network services.
