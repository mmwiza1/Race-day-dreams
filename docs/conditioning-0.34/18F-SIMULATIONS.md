# 0.34 conditioning coaching: simulations (18F)

Rules: [18A-RESEARCH-AND-POLICY.md](18A-RESEARCH-AND-POLICY.md). Code: `ConditioningCoach` (one workout) and `ConditioningProgramme` (one
workout a week of a programme preview). These results show how the rules behave. They say nothing about what training achieves.

Run again with `./gradlew :sharedDomain:jvmTest --tests '*Conditioning034Sim*' --tests '*StrengthBaseline034*'`.

## Every request

24,192 requests: three levels, seven sets of equipment, 20 to 90 minutes, eight objectives, six block types, recommended or three blocks with
a finisher, and two versions. **All gave a workout** since 0.34.1. In 0.34.0, 1,478 were refused;
[ASSURANCE_0_34_1.md](ASSURANCE_0_34_1.md#short-requests) explains why and what changed.

In every workout made: it never ran over the time asked for or the work limit for that level (20, 30 or 40 minutes); no exercise repeated; no two grip-heavy
stations met, including from one round to the next; at most one jumping exercise and one machine a block; no barbell and nothing above the
athlete's level; no maximal effort, nothing above 6 out of 10 for beginners and no race against the clock; an EMOM minute kept time to rest;
strength came first; every station had a reason; and the same request gave the same workout.

| Time asked for | Estimated time, shortest to longest | Mean |
|---|---|---|
| 20 min | 8 to 20 | 18 |
| 30 min | 11 to 30 | 26 |
| 45 min | 20 to 45 | 37 |
| 60 min | 23 to 60 | 46 |
| 75 min | 25 to 74 | 53 |
| 90 min | 25 to 89 | 58 |

Long requests often end early because the work limit is reached first. The app says how much time is left and does not fill it.

## Compared with 0.33

0.33 suggested no conditioning, so there is no earlier conditioning to compare with. What matters is that ordinary strength did not change. The same
test ran on the 0.33 release and on this branch: 4,050 Gym Now strength requests.

- **3,762 are identical**, to the target.
- **288 changed**, all with kettlebells and a bench. They now use the supported row instead of the gorilla row. 0.33 gave
  that intermediate exercise to beginners because nothing else fitted.
- Programmes change only when the athlete uses "Add conditioning" on a preview.

## Progression

- Two finished workouts at or under the planned effort, or three without a recorded effort, change **one** thing: repetitions first, then rest (endurance)
  or a round. The weight is the athlete's choice.
- Two hard or unfinished workouts in a row remove a round; good ones bring it back. Tiredness, unusual readings, and close runs, climbs or races hold everything.
- Intervals on a rower: 4 × 3 min, 5 × 3, 6 × 3, then 5 × 3 min 30 s, 5 × 4, 4 × 4 min 30 s, 4 × 5 and 3 × 5 min 30 s. Work never passes 20 minutes.

## Beginner coverage

Beginner exercises that fit each set of equipment:

| Movement | None | Dumbbells | Dumbbells, chair | One kettlebell | Kettlebell, chair | Bands, anchor |
|---|---|---|---|---|---|---|
| Row | 0 | 0 | **1** | 0 | **1** | 1 |
| Pull-down | 0 | 0 | 0 | 0 | 0 | 0 |
| Squat | 8 | 12 | 13 | 13 | 14 | 9 |
| Hinge or bridge | 2 | 2 | 2 | 3 | 3 | 3 |
| Push | 2 | 3 | 3 | 3 | 3 | 2 |
| Trunk | 20 | 21 | 21 | 20 | 20 | 21 |
| Carry | 0 | 2 | 2 | 0 | 0 | 0 |
| Conditioning | 5 | 5 | 6 | 5 | 6 | 5 |

- **Row:** the existing supported row now also accepts one kettlebell, and a sturdy chair instead of a bench ("stable chair" is a new equipment
  choice). No level was lowered and no exercise was added.
- **Still missing:** a beginner overhead press or pull-down at home, and a true pull with no equipment. The app says so in the
  workout instead of calling a prone swimmer a row.
- **Still held back:** landmine clean and press has no acceptable picture. Pictures 74, 75 and 81 show one sandbag on exercises that
  record two dumbbells, and 124 and 125 show two kettlebells on exercises that record one. Using them would record the wrong weight; new
  exercises for them are outside this release.

## Limits

- Weights are never guessed. Time estimates use the same seconds per repetition for everyone.
- A programme repeats its conditioning until it is regenerated; step-by-step progression reads recorded workouts.
- A programme preview uses planned runs, climbs and races, not today's tiredness.

## Workouts it suggests

### Beginner, bodyweight, 20 min

Full-body circuit, about 16 of 20 min

- **Block 1** · 2 rounds · 1 min 30 s rest: Bodyweight Squat 8–10; Knee Push-Up 8–10; Glute Bridge 8–10; Dead Bug 6–8; Prone Swimmer 8–10
- _There is no true pulling exercise without weights, a band or a bar; prone swimmers work the upper back lightly._

### Beginner, dumbbells only, 30 min

Full-body circuit, about 22 of 30 min

- **Block 1** · 2 rounds · 1 min 30 s rest: Goblet Squat 8–10; Prone Swimmer 8–10; Dead Bug 6–8
- **Block 2** · 2 rounds · 1 min 30 s rest: Glute Bridge 8–10; Dumbbell Floor Press 8–10; Step Jack 20
- _There is no supported row here, so prone swimmers work the upper back lightly. A bench or a sturdy chair adds a row._
- _About 8 minutes are left over. This is enough conditioning for one session; use the time to rest longer, or finish early._

### Beginner, one kettlebell and a chair, 45 min

Full-body circuit, about 42 of 45 min

- **Block 1** · 4 rounds · 1 min 30 s rest: Goblet Squat 8–10; Dumbbell Row 6–8; Dead Bug 6–8
- **Block 2** · 4 rounds · 1 min 30 s rest: Kettlebell Sumo Deadlift 8–10; Kettlebell Floor Press 8–10; Step Jack 20

### Beginner, low impact, 30 min

Low-impact conditioning, about 29 of 30 min

- **Block 1** · 10 min of work at your pace: Step Jack 20; Knee Push-Up 8–10; Dead Bug 6–8
- **Block 2** · 10 min of work at your pace: Bodyweight Squat 8–10; Prone Swimmer 8–10; Plank 20 s
- _Not included today: a hip hinge._
- _There is no true pulling exercise without weights, a band or a bar; prone swimmers work the upper back lightly._

### Beginner, aerobic, rower, 30 min

Aerobic intervals, about 23 of 30 min

- **Intervals** · 8 × 1 min work, 1 min easy: Rowing machine 60 s
- _About 7 minutes are left over. This is enough conditioning for one session; use the time to rest longer, or finish early._

### Intermediate, 60 min, three blocks and a finisher

Full-body circuit, about 54 of 60 min

- **Block 1** · 3 rounds · 1 min 15 s rest: Goblet Squat 8–10; Dumbbell Row 6–8; Dead Bug 6–8
- **Block 2** · 3 rounds · 1 min 15 s rest: Kettlebell Sumo Deadlift 8–10; Dumbbell Floor Press 8–10; Air Bike 60 s
- **Block 3** · 3 rounds · 1 min 15 s rest: Reverse Lunge 6–8; Standing Dumbbell Arnold Press 8–10; Plank 30 s
- **Finisher** · 5 min of work at your pace: Bird Dog 6–8; Rowing machine 60 s
- _About 6 minutes are left over. This is enough conditioning for one session; use the time to rest longer, or finish early._

### Intermediate, 45 min, strength and fitness

Strength and cardio, about 42 of 45 min

- **Strength** · Sets and rest as usual: Goblet Squat 4–6; Dumbbell Bench Press 4–6; Plank 30 s
- **Block 1** · 2 rounds · 1 min 15 s rest: Rowing machine 90 s; Dead Bug 6–8
- **Block 2** · 2 rounds · 1 min 15 s rest: Ski Ergometer 90 s; Dumbbell Floor Press 8–10

### Intermediate, 60 min, strength and fitness

Strength and cardio, about 53 of 60 min

- **Strength** · Sets and rest as usual: Goblet Squat 4–6; Dumbbell Bench Press 4–6; Plank 30 s
- **Block 1** · 2 rounds · 1 min 15 s rest: Rowing machine 90 s; Dead Bug 6–8
- **Block 2** · 2 rounds · 1 min 15 s rest: Step Jack 20; Dumbbell Floor Press 8–10; Bird Dog 6–8
- _About 6 minutes are left over. This is enough conditioning for one session; use the time to rest longer, or finish early._

### Intermediate, endurance, 45 min

Muscular endurance circuit, about 38 of 45 min

- **Block 1** · 3 rounds · 1 min 15 s rest: Goblet Squat 12–15; Dumbbell Floor Press 12–15; Dead Bug 8–10
- **Block 2** · 3 rounds · 1 min 15 s rest: Glute Bridge 12–15; Plank 30 s; Dumbbell Row 8–10
- _About 7 minutes are left over. This is enough conditioning for one session; use the time to rest longer, or finish early._

### Runner, 30 min

Running support circuit, about 27 of 30 min

- **Block 1** · 2 rounds · 1 min rest: Bodyweight Reverse Lunge 6–8; Dead Bug 6–8; Bodyweight Single-Leg Calf Raise 6–8; Push-Up 8–10
- **Block 2** · 3 rounds · 1 min rest: Glute Bridge 8–10; Plank 30 s; Prone Swimmer 8–10

### Climber, climbing tomorrow, 45 min

Upper and lower circuit, about 40 of 45 min

- **Block 1** · 5 rounds · 1 min 15 s rest: Goblet Squat 8–10; Prone Swimmer 8–10
- **Block 2** · 5 rounds · 1 min 15 s rest: Cable Pull-Through 8–10; Dumbbell Floor Press 8–10; Dead Bug 6–8
- _Climbing is close, so rows, carries and pulls are left out._
- _About 5 minutes are left over. This is enough conditioning for one session; use the time to rest longer, or finish early._

### Runner with a hard run tomorrow, 45 min

Full-body circuit, about 40 of 45 min

- **Block 1** · 4 rounds · 1 min 15 s rest: Banded Pause Squat 8–10; Dumbbell Row 6–8; Dead Bug 6–8
- **Block 2** · 4 rounds · 1 min 15 s rest: Banded Glute Bridge 8–10; Dumbbell Floor Press 8–10; Rowing machine 60 s
- _A demanding run is close, so demanding leg exercises are left out._
- _About 5 minutes are left over. This is enough conditioning for one session; use the time to rest longer, or finish early._

### Experienced, five blocks, 45 min

Full-body circuit, about 43 of 45 min

- **Block 1** · 5 min of work at your pace: Goblet Squat 8–10; Dumbbell Row 6–8; Dead Bug 6–8
- **Block 2** · 5 min of work at your pace: Kettlebell Sumo Deadlift 8–10; Dumbbell Floor Press 8–10; Air Bike 60 s
- **Block 3** · 5 min of work at your pace: Reverse Lunge 6–8; Standing Dumbbell Arnold Press 8–10; Plank 30 s
- **Block 4** · 5 min of work at your pace: Cable Pull-Through 8–10; Bird Dog 6–8; Seated Cable Row 8–10
- **Block 5** · 5 min of work at your pace: Sandbag Front Squat 8–10; Tall-Kneeling Overhead Press 8–10; Side Plank 15 s

### Intermediate, 45 min, Five 5-minute blocks and a finisher

Full-body circuit, about 43 of 45 min

- **Block 1** · 5 min of work at your pace: Goblet Squat 8–10; Dumbbell Row 6–8; Dead Bug 6–8
- **Block 2** · 5 min of work at your pace: Kettlebell Sumo Deadlift 8–10; Dumbbell Floor Press 8–10; Air Bike 60 s
- **Block 3** · 5 min of work at your pace: Reverse Lunge 6–8; Standing Dumbbell Arnold Press 8–10; Plank 30 s
- **Block 4** · 5 min of work at your pace: Cable Pull-Through 8–10; Bird Dog 6–8; Seated Cable Row 8–10
- **Block 5** · 5 min of work at your pace: Sandbag Front Squat 8–10; Tall-Kneeling Overhead Press 8–10; Side Plank 15 s
- **Finisher** · 3 min of work at your pace: Heel-Touch Crunch 6–8; Rowing machine 60 s

### Intermediate, 45 min, Three 10-minute blocks and a finisher

Full-body circuit, about 44 of 45 min

- **Block 1** · 10 min of work at your pace: Goblet Squat 8–10; Dumbbell Row 6–8; Dead Bug 6–8
- **Block 2** · 10 min of work at your pace: Kettlebell Sumo Deadlift 8–10; Dumbbell Floor Press 8–10; Air Bike 60 s
- **Block 3** · 10 min of work at your pace: Reverse Lunge 6–8; Standing Dumbbell Arnold Press 8–10; Plank 30 s
- **Finisher** · 3 min of work at your pace: Bird Dog 6–8; Rowing machine 60 s

### Intermediate, 45 min, Two 14-minute blocks and a finisher

Full-body circuit, about 45 of 45 min

- **Block 1** · 14 min of work at your pace: Goblet Squat 8–10; Dumbbell Row 6–8; Dead Bug 6–8
- **Block 2** · 14 min of work at your pace: Kettlebell Sumo Deadlift 8–10; Dumbbell Floor Press 8–10; Air Bike 60 s
- **Finisher** · 3 min of work at your pace: Plank 30 s; Rowing machine 60 s

### Intermediate, 45 min, 14, 7, 7 and 3 minutes and a finisher

Full-body circuit, about 44 of 45 min

- **Block 1** · 14 min of work at your pace: Goblet Squat 8–10; Dumbbell Row 6–8; Dead Bug 6–8
- **Block 2** · 7 min of work at your pace: Kettlebell Sumo Deadlift 8–10; Dumbbell Floor Press 8–10; Air Bike 60 s
- **Block 3** · 7 min of work at your pace: Reverse Lunge 6–8; Standing Dumbbell Arnold Press 8–10; Plank 30 s
- **Block 4** · 3 min of work at your pace: Cable Pull-Through 8–10; Bird Dog 6–8; Seated Cable Row 8–10
- _The finisher is left out so the blocks fit._

### Intermediate, 60 min, Five 5-minute blocks and a finisher

Full-body circuit, about 53 of 60 min

- **Block 1** · 5 min of work at your pace: Goblet Squat 8–10; Dumbbell Row 6–8; Dead Bug 6–8
- **Block 2** · 5 min of work at your pace: Kettlebell Sumo Deadlift 8–10; Dumbbell Floor Press 8–10; Air Bike 60 s
- **Block 3** · 5 min of work at your pace: Reverse Lunge 6–8; Standing Dumbbell Arnold Press 8–10; Plank 30 s
- **Block 4** · 5 min of work at your pace: Cable Pull-Through 8–10; Bird Dog 6–8; Seated Cable Row 8–10
- **Block 5** · 5 min of work at your pace: Sandbag Front Squat 8–10; Tall-Kneeling Overhead Press 8–10; Side Plank 15 s
- **Finisher** · 5 min of work at your pace: Heel-Touch Crunch 6–8; Rowing machine 60 s
- _About 7 minutes are left over. This is enough conditioning for one session; use the time to rest longer, or finish early._

### Intermediate, 60 min, Three 10-minute blocks and a finisher

Full-body circuit, about 54 of 60 min

- **Block 1** · 10 min of work at your pace: Goblet Squat 8–10; Dumbbell Row 6–8; Dead Bug 6–8
- **Block 2** · 10 min of work at your pace: Kettlebell Sumo Deadlift 8–10; Dumbbell Floor Press 8–10; Air Bike 60 s
- **Block 3** · 10 min of work at your pace: Reverse Lunge 6–8; Standing Dumbbell Arnold Press 8–10; Plank 30 s
- **Finisher** · 5 min of work at your pace: Bird Dog 6–8; Rowing machine 60 s
- _About 6 minutes are left over. This is enough conditioning for one session; use the time to rest longer, or finish early._

### Intermediate, 60 min, Two 14-minute blocks and a finisher

Full-body circuit, about 50 of 60 min

- **Block 1** · 14 min of work at your pace: Goblet Squat 8–10; Dumbbell Row 6–8; Dead Bug 6–8
- **Block 2** · 14 min of work at your pace: Kettlebell Sumo Deadlift 8–10; Dumbbell Floor Press 8–10; Air Bike 60 s
- **Finisher** · 5 min of work at your pace: Plank 30 s; Rowing machine 60 s
- _About 10 minutes are left over. This is enough conditioning for one session; use the time to rest longer, or finish early._

### Intermediate, 60 min, 14, 7, 7 and 3 minutes and a finisher

Full-body circuit, about 57 of 60 min

- **Block 1** · 14 min of work at your pace: Goblet Squat 8–10; Dumbbell Row 6–8; Dead Bug 6–8
- **Block 2** · 7 min of work at your pace: Kettlebell Sumo Deadlift 8–10; Dumbbell Floor Press 8–10; Air Bike 60 s
- **Block 3** · 7 min of work at your pace: Reverse Lunge 6–8; Standing Dumbbell Arnold Press 8–10; Plank 30 s
- **Block 4** · 3 min of work at your pace: Cable Pull-Through 8–10; Bird Dog 6–8; Seated Cable Row 8–10
- **Finisher** · 5 min of work at your pace: Side Plank 15 s; Rowing machine 60 s

### Beginner, bodyweight, 45 min, five 5-minute blocks

Full-body circuit, about 33 of 45 min

- **Block 1** · 5 min of work at your pace: Bodyweight Squat 8–10; Prone Swimmer 8–10; Dead Bug 6–8
- **Block 2** · 5 min of work at your pace: Glute Bridge 8–10; Knee Push-Up 8–10; Step Jack 20
- **Block 3** · 5 min of work at your pace: Bodyweight Reverse Lunge 6–8; Push-Up 8–10; Plank 20 s
- **Block 4** · 5 min of work at your pace: Single-Leg Glute Bridge 6–8; Bird Dog 6–8
- _Five 5-minute blocks would be too much for this time or your experience, so there are 4 blocks._
- _There is no true pulling exercise without weights, a band or a bar; prone swimmers work the upper back lightly._
- _About 12 minutes are left over. This is enough conditioning for one session; use the time to rest longer, or finish early._

### Intermediate, dumbbells, 20 min, three blocks and a finisher

Full-body circuit, about 20 of 20 min

- **Block 1** · 3 min of work at your pace: Goblet Squat 8–10; Standing Bilateral Staggered-Stance Dumbbell Row 8–10; Dead Bug 6–8
- **Block 2** · 3 min of work at your pace: Glute Bridge 8–10; Dumbbell Floor Press 8–10; Step Jack 20
- **Block 3** · 3 min of work at your pace: Reverse Lunge 6–8; Standing Dumbbell Arnold Press 8–10; Plank 30 s
- **Finisher** · 3 min of work at your pace: Bird Dog 6–8; Standing Cross-Body Knee Drive 20

### Experienced, EMOM, 30 min

Full-body circuit, about 28 of 30 min

- **Block 1** · 9 × 1 min · one exercise each time: Goblet Squat 8–10; Dumbbell Row 5–6; Dead Bug 5–6
- **Block 2** · 9 × 1 min · one exercise each time: Glute Bridge 8–10; Dumbbell Floor Press 8–10; Step Jack 20

### Experienced, aerobic, 60 min

Aerobic intervals, about 34 of 60 min

- **Intervals** · 4 × 3 min work, 3 min easy: Rowing machine 180 s
- _About 26 minutes are left over. This is enough conditioning for one session; use the time to rest longer, or finish early._

### Experienced, 75 min

Full-body circuit, about 71 of 75 min

- **Strength** · Sets and rest as usual: Back Squat 6–10; Bench Press 6–10; Seated Cable Row 6–10
- **Block 1** · 14 min of work at your pace: Goblet Squat 8–10; Dumbbell Row 6–8; Dead Bug 6–8
- **Block 2** · 14 min of work at your pace: Kettlebell Sumo Deadlift 8–10; Dumbbell Floor Press 8–10; Air Bike 60 s

### Experienced, 90 min, strength and fitness with a finisher

Strength with a finisher, about 75 of 90 min

- **Strength** · Sets and rest as usual: Back Squat 4–6; Bench Press 4–6; Seated Cable Row 4–6; Hip Thrust 4–6; Lat Pulldown 4–6; Plank 30 s
- **Finisher** · 5 min of work at your pace: Dead Bug 6–8; Rowing machine 60 s
- _About 14 minutes are left over. This is enough conditioning for one session; use the time to rest longer, or finish early._

### Very tired, 45 min

Easy movement, about 27 of 45 min

- **Block 1** · 7 min 30 s of work at your pace: Bodyweight Squat 8–10; Dead Bug 6–8; Incline Push-Up 8–10
- **Block 2** · 7 min 30 s of work at your pace: Banded Glute Bridge 8–10; Bird Dog 6–8; Banded Row 8–10
- _You said you are very tired, so this is an easy session._
- _About 18 minutes are left over. This is enough conditioning for one session; use the time to rest longer, or finish early._

### Race in five days, 45 min

Easy movement, about 27 of 45 min

- **Block 1** · 7 min 30 s of work at your pace: Bodyweight Squat 8–10; Dead Bug 6–8; Incline Push-Up 8–10
- **Block 2** · 7 min 30 s of work at your pace: Banded Glute Bridge 8–10; Bird Dog 6–8; Banded Row 8–10
- _Your race is on 29 December, and fresh legs matter more. This is an easy session instead._
- _About 18 minutes are left over. This is enough conditioning for one session; use the time to rest longer, or finish early._
