# A year of training, 0.40 against 0.41

Made on 30 December 2026 by `ClosedLoop041Test` and `RunningYear041Test`, which also run on the published 0.40 source
(`aede37721`). Every athlete is invented. They do the planned work, or miss some of it; what they did becomes the
history; the app's advice is followed; and a new plan is made from the results, every 12 weeks for strength and every
4 weeks for running.

**What this can show:** how the app reacts to results. **What it cannot show:** what a person would gain. The athletes
grow by a simple rule (0.8, 0.5 or 0.25% each time an exercise is trained, less later in the year; 2% a week lost after
two weeks without any training). A percentage below is a check that the plan lets progress through, not a promise.

To repeat it: `CLOSED_LOOP_OUT=<folder> ./gradlew :sharedDomain:jvmTest --tests '*ClosedLoop041*' --tests '*RunningYear041*'`.
0.40 had no place for the wishes "places", "minutes", "chest and arms" and "formats", so there the athlete trains without them.

## Strength, after 52 weeks

"Result" is the middle change in what the athlete could do, for each exercise at the same repetitions. "Level" counts
the times the app said that an exercise had stopped improving and what to try.

| Athlete | Longest workout, min | Sets in the last week | Steps up | Steps down | Level | Result, % | Exercises used | Chest and arms, sets a week |
|---|---|---|---|---|---|---|---|---|
| Beginner, gym | 45 | 42 | 119 | 30 | 0 → 106 | 42.1 | 12 | 6.0 |
| Strength, gym | 60 | 77 | 223 → 246 | 1 | 0 → 163 | 21.4 → 17.4 | 26 → 31 | 13.5 → 14.5 |
| Muscle, experienced | 75 | 101 → 100 | 302 → 269 | 1 | 0 → 303 | 11.3 | 26 → 35 | 18.7 → 17.9 |
| Muscle, chest and arms | 45 | 40 → 42 | 126 → 82 | 4 → 0 | 0 → 75 | 21.4 → 21.7 | 13 → 10 | 7.6 → 15.0 |
| Calisthenics | 45 | 48 | 446 → 431 | 8 → 7 | 0 → 220 | 66.7 → 41.7 | 12 → 13 | 13.0 → 13.8 |
| Weighted calisthenics | 60 | 85 | 593 → 607 | 2 → 0 | 0 → 95 | 41.7 → 25.0 | 16 → 24 | 16.4 → 16.1 |
| Bands at home | 30 | 36 → 37 | 231 → 186 | 27 → 31 | 0 → 249 | 30.0 → 40.0 | 9 → 10 | 7.5 |
| Park: bands and bar | 45 | 55 | 376 → 403 | 11 → 6 | 0 → 275 | 75.0 → 50.0 | 12 → 13 | 15.8 → 16.1 |
| No equipment | 30 | 36 | 231 | 27 | 0 → 239 | 30.0 | 9 | 7.5 |
| Gym, and a park on Saturday | 45 | 39 → 44 | 83 → 203 | 2 | 0 → 175 | 41.7 → 33.3 | 11 → 17 | 5.8 → 7.8 |
| Twenty minutes on Wednesday | 45 | 39 → 32 | 83 → 56 | 2 → 1 | 0 → 106 | 41.7 | 11 → 8 | 5.8 |
| AMRAP and EMOM | 45 → 44 | 42 → 27 | 136 | 2 → 1 | 0 → 24 | 8.3 → 4.3 | 19 → 18 | 5.4 → 3.8 |
| Maintenance | 45 | 26 | 60 → 86 | 1 → 2 | 0 → 173 | 23.3 | 10 → 13 | 3.0 → 2.0 |
| Gym beside running | 45 | 26 | 83 → 85 | 1 | 0 → 115 | 24.2 | 11 → 12 | 2.8 |
| Boulderer | 45 → 43 | 23 → 22 | 78 → 64 | 1 | 0 → 76 | 24.0 → 14.8 | 10 → 9 | 2.8 |
| Misses one in four | 45 | 39 | 74 → 45 | 1 → 0 | 0 → 84 | 30.0 | 11 → 9 | 5.8 |
| Two weeks away | 45 → 44 | 34 → 33 | 97 → 84 | 2 | 0 → 54 | 33.3 → 23.9 | 11 → 10 | 5.7 → 5.6 |
| Tired weeks | 45 → 44 | 34 → 33 | 108 → 92 | 7 | 0 → 61 | 33.3 → 27.3 | 11 → 10 | 5.7 → 5.5 |
| Less time from week 13 | 45 | 17 | 75 → 70 | 3 → 1 | 0 → 113 | 21.9 → 29.2 | 11 → 10 | 2.9 |

In both versions: no programme was refused, no workout was longer than asked, no exercise needed equipment the athlete
did not have, and no muscle was trained hard on two days in a row.

## The same athletes after 4, 8, 12, 24 and 52 weeks (0.41)

| Athlete | Steps up | Result, % | Exercises used |
|---|---|---|---|
| Beginner, gym | 19 / 28 / 37 / 62 / 119 | 7.9 / 10.7 / 20.0 / 22.3 / 42.1 | 12 / 12 / 12 / 12 / 12 |
| Strength, gym | 40 / 66 / 84 / 137 / 246 | 6.1 / 7.8 / 8.3 / 11.8 / 17.4 | 24 / 31 / 31 / 31 / 31 |
| Muscle, experienced | 38 / 67 / 88 / 146 / 269 | 4.5 / 6.5 / 6.5 / 8.3 / 11.3 | 26 / 35 / 35 / 35 / 35 |
| Muscle, chest and arms | 20 / 24 / 30 / 46 / 82 | 5.3 / 8.7 / 9.0 / 14.6 / 21.7 | 10 / 10 / 10 / 10 / 10 |
| Calisthenics | 41 / 77 / 101 / 207 / 431 | 16.7 / 33.3 / 41.7 / 25.0 / 41.7 | 12 / 13 / 13 / 13 / 13 |
| Weighted calisthenics | 42 / 88 / 139 / 261 / 607 | 25.0 / 25.0 / 16.7 / 16.7 / 25.0 | 16 / 21 / 21 / 24 / 24 |
| Bands at home | 1 / 12 / 25 / 64 / 186 | 10.0 / 10.0 / 20.0 / 20.0 / 40.0 | 10 / 10 / 10 / 10 / 10 |
| Park: bands and bar | 43 / 84 / 116 / 206 / 403 | 16.7 / 25.0 / 41.7 / 58.3 / 50.0 | 12 / 13 / 13 / 13 / 13 |
| No equipment | 1 / 19 / 39 / 91 / 231 | 10.0 / 16.7 / 20.0 / 20.0 / 30.0 | 9 / 9 / 9 / 9 / 9 |
| Gym, and a park on Saturday | 30 / 47 / 63 / 112 / 203 | 8.3 / 9.7 / 16.7 / 25.0 / 33.3 | 16 / 17 / 17 / 17 / 17 |
| Twenty minutes on Wednesday | 17 / 22 / 25 / 38 / 56 | 7.7 / 10.5 / 15.4 / 23.1 / 41.7 | 8 / 8 / 8 / 8 / 8 |
| AMRAP and EMOM | 11 / 22 / 32 / 63 / 136 | 0.0 / 0.0 / 0.0 / 0.0 / 4.3 | 14 / 18 / 18 / 18 / 18 |
| Maintenance | 21 / 31 / 41 / 58 / 86 | 4.2 / 10.0 / 10.5 / 13.7 / 23.3 | 11 / 13 / 13 / 13 / 13 |
| Gym beside running | 22 / 27 / 33 / 48 / 85 | 4.5 / 9.7 / 12.6 / 18.2 / 24.2 | 11 / 12 / 12 / 12 / 12 |
| Boulderer | 13 / 19 / 21 / 36 / 64 | 0.0 / 3.8 / 3.8 / 11.1 / 14.8 | 9 / 9 / 9 / 9 / 9 |
| Misses one in four | 12 / 16 / 22 / 29 / 45 | 7.7 / 10.5 / 12.5 / 12.5 / 30.0 | 9 / 9 / 9 / 9 / 9 |
| Two weeks away | 18 / 23 / 26 / 44 / 84 | 3.7 / 7.7 / 7.7 / 12.9 / 23.9 | 10 / 10 / 10 / 10 / 10 |
| Tired weeks | 18 / 21 / 30 / 50 / 92 | 3.7 / 3.7 / 3.4 / 16.0 / 27.3 | 10 / 10 / 10 / 10 / 10 |
| Less time from week 13 | 17 / 21 / 24 / 44 / 70 | 4.2 / 9.7 / 9.7 / 21.9 / 29.2 | 9 / 9 / 9 / 10 / 10 |

## Running

| Runner | Weeks | First week, km | Most in a week, km | Longest run, km | Last four weeks, km |
|---|---|---|---|---|---|
| New runner, 5 km | 12 | 14.3 | 15.6 | 7.2 | 13.5 14.5 15.6 11.2 |
| No race | 52 | 20.0 | 20.0 | 8.0 | 15.0 15.0 15.0 12.0 → 20.0 20.0 20.0 16.0 |
| Half in week 24 | 24 | 25.2 | 30.5 | 13.7 | 26.9 29.0 21.6 28.3 |
| Half, misses one in four | 24 | 19.2 | 24.9 | 12.9 | 12.5 13.5 8.7 24.9 |
| Half, two weeks away | 24 | 25.2 | 29.4 | 13.2 | 15.9 17.0 12.8 25.3 |
| Half, one day less | 24 | 25.2 | 28.9 | 13.0 | 20.1 21.5 16.2 28.3 |
| Several races in a year | 52 | 35.0 | 48.6 → 48.4 | 17.6 → 17.3 | 28.5 48.6 0.0 0.0 → 27.6 48.4 0.0 0.0 |

The year's most in a week includes the race itself.

**Found and corrected here.** A runner without a race who did every run lost about 5% of their distance with each new
plan, because the plan's own lighter weeks were part of the average it started from: 20 km a week became 12 in a year.
0.40 did the same. The start is now the middle week of the last eight (`ReturningRunner.usualWeek`), so 20 stays 20. A
race plan, a break, or a runner who really runs less is treated as before; no earlier season baseline changed.

## Weeks, before and after

### Muscle, chest and arms, week 12

0.40

- MON, 45 min: Back Squat 3 x 6-10; Bench Press 3 x 8-12; Seated Cable Row 3 x 8-12; Hip Thrust 2 x 8-12; Lat Pulldown 2 x 8-12
- WED, 44 min: Romanian Deadlift 3 x 6-10; Overhead Press 3 x 8-12; Lat Pulldown 3 x 8-12; Bulgarian Split Squat 2 x 8-12; Hammer Curl 2 x 10-15
- SAT, 45 min: Back Squat 3 x 6-10; Bench Press 3 x 8-12; Seated Cable Row 3 x 8-12; Hip Thrust 2 x 8-12; Lat Pulldown 2 x 8-12

0.41

- MON, 45 min: Back Squat 5 x 6-10; Bench Press 4 x 8-12; Seated Cable Row 3 x 8-12; Dumbbell Curl 2 x 10-15
- WED, 45 min: Romanian Deadlift 5 x 6-10; Overhead Press 4 x 8-12; Lat Pulldown 3 x 8-12; Dumbbell Fly 2 x 10-15
- SAT, 45 min: Back Squat 5 x 6-10; Bench Press 4 x 8-12; Seated Cable Row 3 x 8-12; Dumbbell Curl 2 x 10-15

### Twenty minutes on Wednesday, week 12

0.40

- MON, 44 min: Back Squat 3 x 6-10; Bench Press 3 x 6-10; Seated Cable Row 3 x 6-10; Hip Thrust 2 x 6-10; Lat Pulldown 2 x 6-10
- WED, 44 min: Romanian Deadlift 3 x 6-10; Overhead Press 3 x 6-10; Lat Pulldown 3 x 6-10; Bulgarian Split Squat 2 x 6-10; Dead Bug 2 x 8-12
- SAT, 44 min: Back Squat 3 x 6-10; Bench Press 3 x 6-10; Seated Cable Row 3 x 6-10; Hip Thrust 2 x 6-10; Lat Pulldown 2 x 6-10

0.41

- MON, 43 min: Back Squat 5 x 6-10; Bench Press 3 x 6-10; Seated Cable Row 3 x 6-10; Lat Pulldown 2 x 6-10
- WED, 19 min: Trap-Bar Deadlift 2 x 6-10; Lat Pulldown 2 x 6-10; Dumbbell Shoulder Press 2 x 6-10
- SAT, 43 min: Back Squat 5 x 6-10; Bench Press 3 x 6-10; Seated Cable Row 3 x 6-10; Hip Thrust 2 x 6-10

### Gym, and a park on Saturday, week 12

0.40

- MON, 44 min: Back Squat 3 x 6-10; Bench Press 3 x 6-10; Seated Cable Row 3 x 6-10; Hip Thrust 2 x 6-10; Lat Pulldown 2 x 6-10
- WED, 44 min: Romanian Deadlift 3 x 6-10; Overhead Press 3 x 6-10; Lat Pulldown 3 x 6-10; Bulgarian Split Squat 2 x 6-10; Dead Bug 2 x 8-12
- SAT, 44 min: Back Squat 3 x 6-10; Bench Press 3 x 6-10; Seated Cable Row 3 x 6-10; Hip Thrust 2 x 6-10; Lat Pulldown 2 x 6-10

0.41

- MON, 43 min: Back Squat 5 x 6-10; Bench Press 3 x 6-10; Seated Cable Row 3 x 6-10; Lat Pulldown 2 x 6-10
- WED, 43 min: Romanian Deadlift 5 x 6-10; Overhead Press 3 x 6-10; Lat Pulldown 3 x 6-10; Seated Cable Row 2 x 6-10
- SAT, 44 min: Bodyweight Squat 3 x 8-12; Push-Up 3 x 8-12; Pull-Up 4 x 6-10; Single-Leg Glute Bridge 2 x 8-12; Side Plank 2 x 30 s; Pike Push-Up 2 x 6-10; Bodyweight Single-Leg Calf Raise 2 x 8-12

### AMRAP and EMOM, week 12

0.40

- MON, 44 min: Goblet Squat 4 x 6-10; Push-Up 2 x 8-12; Single-Arm Kettlebell Gorilla Row 3 x 6-10; Single-Leg Glute Bridge 2 x 8-12; Plank 2 x 30 s; Tall-Kneeling Overhead Press 2 x 6-10
- WED, 45 min: Glute Bridge 3 x 8-12; Tall-Kneeling Overhead Press 3 x 6-10; Single-Arm Kettlebell Gorilla Row 3 x 6-10; Reverse Lunge 2 x 6-10; Dead Bug 2 x 8-12; Push-Up 2 x 8-12
- SAT, 41 min: Bodyweight Squat 4 x 8-10; Single-Arm Kettlebell Gorilla Row 4 x 6-8; Bird Dog 4 x 6-8; Glute Bridge 5 x 8-10; Push-Up 5 x 8-10; Jumping Jack 5 x 20-20

0.41

- MON, 44 min: Goblet Squat 5 x 6-10; Push-Up 3 x 8-12; Single-Arm Kettlebell Gorilla Row 3 x 6-10; Plank 2 x 30 s; Tall-Kneeling Overhead Press 2 x 6-10
- WED, 40 min: Goblet Squat 1 x 8-10; Prone Swimmer 1 x 8-10; Dead Bug 1 x 6-8; Kettlebell Sumo Deadlift 1 x 8-10; Kettlebell Floor Press 1 x 8-10; Step Jack 1 x 20-20
- SAT, 42 min: Kettlebell Goblet Squat 1 x 10-12; Single-Arm Kettlebell Gorilla Row 1 x 5-6; Plank 1 x 40 s; Kettlebell Swing 1 x 10-12; Tall-Kneeling Overhead Press 1 x 10-12; Standing Cross-Body Knee Drive 1 x 20-20

### Weighted calisthenics, week 26

0.40

- MON, 52 min: Push-Up 4 x 8-12; Pull-Up 4 x 5-8; Dip 4 x 5-8; Scapular Push-Up 4 x 8-12; Plank 4 x 30 s
- TUE, 59 min: Bodyweight Squat 3 x 8-12; Single-Leg Glute Bridge 3 x 8-12; Plank 4 x 30 s; Bodyweight Single-Leg Calf Raise 4 x 8-12; Clamshell 2 x 8-12; Bodyweight Reverse Lunge 2 x 8-12; Reverse Nordic Curl 4 x 8-12
- THU, 60 min: Dip 5 x 4-6; Pull-Up 4 x 5-8; Push-Up 4 x 8-12; Scapular Pull-Up 4 x 8-12; Dead Bug 4 x 8-12
- SAT, 60 min: Glute Bridge 4 x 8-12; Bodyweight Reverse Lunge 3 x 8-12; Sissy Squat 3 x 8-12; Dead Bug 3 x 8-12; Bodyweight Single-Leg Calf Raise 3 x 8-12; Side-Lying Hip Abduction 3 x 8-12; Reverse Nordic Curl 3 x 8-12

0.41

- MON, 52 min: Push-Up 4 x 8-12; Pull-Up 4 x 5-8; Dip 4 x 5-8; Scapular Push-Up 4 x 8-12; Plank 4 x 30 s
- TUE, 59 min: Bodyweight Squat 3 x 8-12; Single-Leg Glute Bridge 3 x 8-12; Plank 4 x 30 s; Bodyweight Single-Leg Calf Raise 4 x 8-12; Clamshell 2 x 8-12; Bodyweight Reverse Lunge 2 x 8-12; Reverse Nordic Curl 4 x 8-12
- THU, 57 min: Dip 5 x 6-8; Pull-Up 4 x 5-8; Push-Up 4 x 8-12; Scapular Pull-Up 4 x 8-12; Dead Bug 3 x 8-12
- SAT, 60 min: Glute Bridge 4 x 8-12; Bodyweight Reverse Lunge 3 x 8-12; Sissy Squat 3 x 8-12; Dead Bug 3 x 8-12; Bodyweight Single-Leg Calf Raise 3 x 8-12; Side-Lying Hip Abduction 3 x 8-12; Reverse Nordic Curl 3 x 8-12

### Beginner, gym, week 12

0.40

- MON, 40 min: Goblet Squat 2 x 8-12; Dumbbell Bench Press 3 x 8-12; Seated Cable Row 2 x 8-12; Hip Thrust 2 x 8-12; Lat Pulldown 2 x 8-12; Plank 3 x 30 s
- WED, 44 min: Cable Pull-Through 2 x 8-12; Dumbbell Shoulder Press 3 x 8-12; Lat Pulldown 2 x 8-12; Reverse Lunge 2 x 8-12; Seated Cable Row 2 x 8-12; Dead Bug 3 x 8-12
- SAT, 42 min: Goblet Squat 2 x 8-12; Dumbbell Bench Press 3 x 8-12; Seated Cable Row 2 x 8-12; Hip Thrust 2 x 8-12; Lat Pulldown 2 x 8-12; Side Plank 3 x 30 s

0.41

- MON, 40 min: Goblet Squat 2 x 8-12; Dumbbell Bench Press 3 x 8-12; Seated Cable Row 2 x 8-12; Hip Thrust 2 x 8-12; Lat Pulldown 2 x 8-12; Plank 3 x 30 s
- WED, 44 min: Cable Pull-Through 2 x 8-12; Dumbbell Shoulder Press 3 x 8-12; Lat Pulldown 2 x 8-12; Reverse Lunge 2 x 8-12; Seated Cable Row 2 x 8-12; Dead Bug 3 x 8-12
- SAT, 42 min: Goblet Squat 2 x 8-12; Dumbbell Bench Press 3 x 8-12; Seated Cable Row 2 x 8-12; Hip Thrust 2 x 8-12; Lat Pulldown 2 x 8-12; Side Plank 3 x 30 s

## What is better

- The day, place, time and muscles an athlete asks for are what they get: 15 direct sets a week for chest and arms
  instead of 7.6; a Wednesday that fits 20 minutes; a Saturday that needs only a bar and bands.
- When an exercise stops improving, the app says so and names what to try. 0.40 only repeated "hold".
- Two weeks away, tired weeks and fewer days lead to lower targets or a smaller plan, and progress then goes on.
- Longer programmes keep their main lifts and change some smaller ones between blocks.

## What is still weak

1. **One run in four missed.** Each new plan starts from what was done, so it shrinks and is missed again: 25 km a week
   became about 15 in 24 weeks. It errs on the safe side and is the same in 0.40, but a coach would keep the other runs
   the same size. Proposed for a later release; it needs its own research and safeguards.
2. **Many "level" remarks.** An athlete who trains three times a week for a year reads about two a week. Each is
   true, but together they are a lot.
3. **Few exercises with bands or without equipment.** 9 or 10 in a whole year. The catalogue and the short workouts
   leave little to rotate.
4. **Timed workouts repeat.** The conditioning athlete meets 9 different sessions in 104, because the same exercises
   stay for about four weeks and then come round again.
5. **Heavier plans give no larger result here.** That is the rule of the model, which rewards each session equally. It says
   nothing about real training.
6. HYROX and bouldering seasons are compared week by week in `Campaign001SeasonTest` and `OwnerSeason041Test`, but their
   results are not fed back over a year here.
