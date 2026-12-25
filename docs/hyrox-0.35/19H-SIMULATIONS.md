# 0.35 HYROX coaching: simulated preparations

Every athlete, race and date below is invented. Each Monday the plan was updated from what had been recorded, then the week was trained and
recorded. This shows how the rules behave. It says nothing about what training achieves. Rules and sources: [19A](19A-RESEARCH-AND-POLICY.md).

Run again with `./gradlew :sharedDomain:jvmTest --tests '*Hyrox*'`. The text below is written to `sharedDomain/build/hyrox035/preparations.md`.
`HyroxProgrammeTest` also makes a plan for each of 180 combinations: 1 to 5 gym days, 20 to 90 minutes, 3, 6 and 12 weeks, beginner or experienced.

## What is checked for every athlete

- Nothing on or after race day, or on the day before a demanding run. No hard HYROX work in the four days before a half marathon or the week after.
- At least one ordinary strength day a week, and a goal lift every week.
- Every station takes its turn. Amounts grow at most one step above the most done so far.
- Workouts fit the time asked for. A whole simulation is longer, and the app says so.
- Part and whole simulations need four station workouts first. At most one whole simulation, 21 to 28 days before the race.
- The last week is lighter than usual. After missed or very hard weeks the running inside workouts does not jump.

## Faults this found, now fixed

Listed in [IMPLEMENTATION_PLAN.md](IMPLEMENTATION_PLAN.md) under "19H notes".

## The scenario closest to the owner's training

"Three gym days, regular running, two half marathons and a squat goal" uses half marathons on 9 and 23 May 2027 and a HYROX on 26 June 2027 with
priority A. The HYROX and its priority exist only in this test. Trade-offs the engine made:

- **Half marathons first.** From four days before each until a week after, HYROX work is easy practice or absent. Two weeks have no station day.
- **The squat stays.** It is in every week, with fewer sets near races. The goal of 100 kg for 10 is not promised by any date.
- **HYROX work waits.** Specific work resumes in the last four weeks. The whole simulation the athlete asked for is left out, because every possible day
  is too close to the second half marathon. They get a part simulation instead.
- **One day limits everything.** With three gym days and demanding runs on Tuesday and Sunday, Monday cannot hold station work.

## Limits

- Exercises that replace a station keep the same repetitions. The athlete changes them.
- A first-timer reaches about half the race distance in one effort at most stations before race day, by design.
- With one or two gym days, each station comes round every four to five weeks.
- Recorded weights in the simulation follow a simple rule, not a real athlete.

# The preparations

## First race, beginner, 12 weeks

12 weeks · Women · 3 × 45 min · race on 2027-05-22 (A)

- You run regularly but have few recent gym sessions, so an extra day stays strength.
- Running and strength share the week as usual.

| Week | Phase | HYROX work | Strength workouts | Running in workouts |
|---|---|---|---|---|
| 1 | General preparation | **HYROX stations** 27 min, 3 rounds: Ski Ergometer 250 m; Sled Push 10 m; Hand-over-Hand Sled Pull 10 m; Burpee Broad Jump 10 m | 4 sets; 4 sets | 0 m |
| 2 | General preparation | **HYROX stations** 28 min, 3 rounds: Rowing machine 250 m; Farmer’s Carry 40 m; Sandbag Walking Lunge 10 m; Wall Ball 10 | 4 sets; 4 sets | 0 m |
| 3 | Station and strength | **HYROX runs and stations** 20 min, 2 rounds: Run 400 m; Ski Ergometer 250 m; Sled Push 10 m at 61 kg | 4 sets; 4 sets | 800 m |
| 4 | Station and strength | **HYROX runs and stations** 19 min, 2 rounds: Run 400 m; Hand-over-Hand Sled Pull 10 m at 46 kg; Burpee Broad Jump 10 m | 8 sets; 8 sets | 800 m |
| 5 | Station and strength | **HYROX runs and stations** 33 min, 3 rounds: Run 400 m; Rowing machine 500 m; Farmer’s Carry 80 m | 8 sets; 8 sets | 1200 m |
| 6 | Station and strength | **HYROX runs and stations** 30 min, 3 rounds: Run 600 m; Sandbag Walking Lunge 20 m at 6 kg; Wall Ball 15 at 2 kg | 8 sets; 8 sets | 1800 m |
| 7 | Station and strength | **HYROX runs and stations** 35 min, 3 rounds: Run 600 m; Ski Ergometer 500 m; Sled Push 20 m at 67 kg | 8 sets; 8 sets | 1800 m |
| 8 | Race-specific | **HYROX stations** 25 min, 2 rounds: Hand-over-Hand Sled Pull 10 m at 53 kg; Burpee Broad Jump 10 m; Rowing machine 500 m; Farmer’s Carry 80 m<br>**HYROX runs and stations** 28 min, 3 rounds: Run 600 m; Sandbag Walking Lunge 10 m at 7 kg; Wall Ball 10 at 3 kg | 8 sets | 1800 m |
| 9 | Race-specific | **HYROX stations** 32 min, 3 rounds: Ski Ergometer 500 m; Sled Push 20 m at 79 kg; Hand-over-Hand Sled Pull 10 m at 63 kg; Burpee Broad Jump 10 m<br>**HYROX part simulation** 35 min, in race order: Run 800 m; Ski Ergometer 500 m; Run 800 m; Sled Push 20 m at 79 kg; Run 800 m; Hand-over-Hand Sled Pull 20 m at 63 kg; Run 800 m; Burpee Broad Jump 20 m | 8 sets | 3200 m |
| 10 | Race-specific | **HYROX stations** 38 min, 3 rounds: Rowing machine 500 m; Farmer’s Carry 120 m; Sandbag Walking Lunge 20 m at 8 kg; Wall Ball 15 at 3 kg<br>**HYROX runs and stations** 38 min, 3 rounds: Run 800 m; Ski Ergometer 500 m; Sled Push 20 m at 96 kg | 8 sets | 2400 m |
| 11 | Race-specific | **HYROX stations** 39 min, 3 rounds: Hand-over-Hand Sled Pull 20 m at 65 kg; Burpee Broad Jump 20 m; Rowing machine 500 m; Farmer’s Carry 120 m<br>**HYROX runs and stations** 42 min, 4 rounds: Run 800 m; Sandbag Walking Lunge 20 m at 8 kg; Wall Ball 15 at 3 kg | 8 sets | 3200 m |
| 12 | Taper | **Easy station practice** 19 min, 2 rounds: Ski Ergometer 500 m; Sled Push 20 m at 88 kg | 4 sets; 4 sets | 0 m |
| 13 | After the race |  | 8 sets; 8 sets; 8 sets | 0 m |

16 HYROX workouts, 20 strength workouts; stations: SkiErg 7, Sled push 7, Sled pull 6, Burpee broad jump 6, Row 5, Farmer's carry 5, Sandbag lunge 5, Wall balls 5.

## Intermediate, 8 weeks

8 weeks · Women · 3 × 60 min · race on 2027-04-24 (A)

- You run regularly but have few recent gym sessions, so an extra day stays strength.
- 2 strength workouts have at most two sets of each exercise, to keep you fresh for the race and to recover after it.
- Running and strength share the week as usual.

| Week | Phase | HYROX work | Strength workouts | Running in workouts |
|---|---|---|---|---|
| 1 | Station and strength | **HYROX runs and stations** 30 min, 3 rounds: Run 400 m; Ski Ergometer 250 m; Sled Push 10 m | 12 sets; 12 sets | 1200 m |
| 2 | Station and strength | **HYROX runs and stations** 32 min, 3 rounds: Run 600 m; Hand-over-Hand Sled Pull 10 m; Burpee Broad Jump 10 m | 12 sets; 12 sets | 1800 m |
| 3 | Station and strength | **HYROX runs and stations** 38 min, 3 rounds: Run 800 m; Rowing machine 250 m; Farmer’s Carry 40 m | 18 sets; 18 sets | 2400 m |
| 4 | Station and strength | **HYROX runs and stations** 35 min, 3 rounds: Run 800 m; Sandbag Walking Lunge 10 m; Wall Ball 10 | 18 sets; 18 sets | 2400 m |
| 5 | Race-specific | **HYROX stations** 38 min, 4 rounds: Ski Ergometer 250 m; Sled Push 10 m at 61 kg; Hand-over-Hand Sled Pull 10 m at 49 kg; Burpee Broad Jump 10 m<br>**HYROX race simulation** 96 min, in race order: Run 1000 m; Ski Ergometer 1000 m; Run 1000 m; Sled Push 50 m at 61 kg; Run 1000 m; Hand-over-Hand Sled Pull 50 m at 49 kg; Run 1000 m; Burpee Broad Jump 80 m; Run 1000 m; Rowing machine 1000 m; Run 1000 m; Farmer’s Carry 200 m; Run 1000 m; Sandbag Walking Lunge 100 m at 6 kg; Run 1000 m; Wall Ball 100 at 2 kg | 18 sets | 8000 m |
| 6 | Race-specific | **HYROX stations** 25 min, 2 rounds: Ski Ergometer 250 m; Sled Push 10 m at 73 kg; Hand-over-Hand Sled Pull 10 m at 56 kg; Burpee Broad Jump 10 m<br>**HYROX runs and stations** 38 min, 3 rounds: Run 800 m; Rowing machine 250 m; Farmer’s Carry 40 m | 18 sets | 2400 m |
| 7 | Race-specific | **HYROX stations** 47 min, 4 rounds: Ski Ergometer 500 m; Sled Push 20 m at 76 kg; Sandbag Walking Lunge 20 m at 7 kg; Wall Ball 15 at 2 kg<br>**HYROX runs and stations** 48 min, 4 rounds: Run 800 m; Hand-over-Hand Sled Pull 20 m at 58 kg; Burpee Broad Jump 20 m | 18 sets | 3200 m |
| 8 | Taper | **Easy station practice** 20 min, 2 rounds: Rowing machine 250 m; Farmer’s Carry 40 m | 6 sets; 6 sets | 0 m |
| 9 | After the race |  | 12 sets; 12 sets; 18 sets | 0 m |

11 HYROX workouts, 13 strength workouts; stations: SkiErg 5, Sled push 5, Sled pull 5, Burpee broad jump 5, Row 4, Farmer's carry 4, Sandbag lunge 3, Wall balls 3.

## Experienced, 16 weeks

16 weeks · Men Pro · 4 × 75 min · race on 2027-06-19 (A)

- You run regularly but have few recent gym sessions, so an extra day stays strength.
- A strength workout falls on race day. Skip it, or move it to another day.
- 5 strength workouts have at most two sets of each exercise, to keep you fresh for the race and to recover after it.
- Running and strength share the week as usual.

| Week | Phase | HYROX work | Strength workouts | Running in workouts |
|---|---|---|---|---|
| 1 | General preparation | **HYROX stations** 38 min, 4 rounds: Ski Ergometer 250 m; Sled Push 10 m; Hand-over-Hand Sled Pull 10 m; Burpee Broad Jump 10 m | 12 sets; 10 sets; 12 sets | 0 m |
| 2 | General preparation | **HYROX stations** 38 min, 4 rounds: Rowing machine 250 m; Farmer’s Carry 40 m; Sandbag Walking Lunge 10 m; Wall Ball 10 | 18 sets; 15 sets; 18 sets | 0 m |
| 3 | General preparation | **HYROX stations** 38 min, 4 rounds: Ski Ergometer 250 m; Sled Push 10 m at 161 kg; Hand-over-Hand Sled Pull 10 m at 122 kg; Burpee Broad Jump 10 m | 18 sets; 15 sets; 18 sets | 0 m |
| 4 | General preparation | **HYROX stations** 25 min, 2 rounds: Rowing machine 250 m; Farmer’s Carry 40 m; Sandbag Walking Lunge 10 m at 24 kg; Wall Ball 10 at 7 kg | 18 sets; 15 sets; 18 sets | 0 m |
| 5 | General preparation | **HYROX stations** 49 min, 4 rounds: Ski Ergometer 500 m; Sled Push 20 m at 173 kg; Hand-over-Hand Sled Pull 20 m at 131 kg; Burpee Broad Jump 20 m | 18 sets; 15 sets; 18 sets | 0 m |
| 6 | Station and strength | **HYROX stations** 49 min, 4 rounds: Rowing machine 500 m; Farmer’s Carry 80 m; Sandbag Walking Lunge 20 m at 26 kg; Wall Ball 15 at 8 kg<br>**HYROX runs and stations** 35 min, 3 rounds: Run 400 m; Ski Ergometer 500 m; Sled Push 20 m at 185 kg | 18 sets; 15 sets | 1200 m |
| 7 | Station and strength | **HYROX stations** 51 min, 4 rounds: Hand-over-Hand Sled Pull 20 m at 140 kg; Burpee Broad Jump 20 m; Rowing machine 500 m; Farmer’s Carry 80 m<br>**HYROX runs and stations** 34 min, 3 rounds: Run 600 m; Sandbag Walking Lunge 20 m at 28 kg; Wall Ball 15 at 8 kg | 18 sets; 15 sets | 1800 m |
| 8 | Station and strength | **HYROX stations** 30 min, 2 rounds: Ski Ergometer 500 m; Sled Push 20 m at 191 kg; Hand-over-Hand Sled Pull 20 m at 149 kg; Burpee Broad Jump 20 m<br>**HYROX runs and stations** 35 min, 3 rounds: Run 600 m; Rowing machine 250 m; Farmer’s Carry 40 m | 18 sets; 15 sets | 1800 m |
| 9 | Station and strength | **HYROX stations** 56 min, 4 rounds: Ski Ergometer 750 m; Sled Push 30 m at 202 kg; Sandbag Walking Lunge 20 m at 29 kg; Wall Ball 25 at 8 kg<br>**HYROX runs and stations** 44 min, 3 rounds: Run 800 m; Hand-over-Hand Sled Pull 30 m at 153 kg; Burpee Broad Jump 40 m | 18 sets; 15 sets | 2400 m |
| 10 | Race-specific | **HYROX stations** 62 min, 4 rounds: Ski Ergometer 750 m; Sled Push 30 m at 202 kg; Rowing machine 500 m; Farmer’s Carry 80 m<br>**HYROX runs and stations** 48 min, 4 rounds: Run 800 m; Sandbag Walking Lunge 20 m at 30 kg; Wall Ball 25 at 9 kg | 18 sets; 15 sets | 3200 m |
| 11 | Race-specific | **HYROX stations** 57 min, 4 rounds: Ski Ergometer 750 m; Sled Push 30 m at 202 kg; Hand-over-Hand Sled Pull 30 m at 153 kg; Burpee Broad Jump 20 m<br>**HYROX part simulation** 47 min, in race order: Run 1000 m; Ski Ergometer 750 m; Run 1000 m; Sled Push 30 m at 202 kg; Run 1000 m; Hand-over-Hand Sled Pull 30 m at 153 kg; Run 1000 m; Burpee Broad Jump 40 m | 18 sets; 15 sets | 4000 m |
| 12 | Race-specific | **HYROX stations** 31 min, 2 rounds: Rowing machine 500 m; Farmer’s Carry 80 m; Sandbag Walking Lunge 20 m at 30 kg; Wall Ball 25 at 9 kg<br>**HYROX race simulation** 96 min, in race order: Run 1000 m; Ski Ergometer 1000 m; Run 1000 m; Sled Push 50 m at 202 kg; Run 1000 m; Hand-over-Hand Sled Pull 50 m at 153 kg; Run 1000 m; Burpee Broad Jump 80 m; Run 1000 m; Rowing machine 1000 m; Run 1000 m; Farmer’s Carry 200 m; Run 1000 m; Sandbag Walking Lunge 100 m at 30 kg; Run 1000 m; Wall Ball 100 at 9 kg | 18 sets; 15 sets | 8000 m |
| 13 | Race-specific | **HYROX stations** 37 min, 2 rounds: Ski Ergometer 750 m; Sled Push 30 m at 202 kg; Hand-over-Hand Sled Pull 30 m at 153 kg; Burpee Broad Jump 40 m<br>**HYROX runs and stations** 55 min, 4 rounds: Run 800 m; Rowing machine 500 m; Farmer’s Carry 80 m | 18 sets; 15 sets | 3200 m |
| 14 | Race-specific | **HYROX stations** 56 min, 4 rounds: Ski Ergometer 750 m; Sled Push 30 m at 202 kg; Sandbag Walking Lunge 20 m at 30 kg; Wall Ball 25 at 9 kg<br>**HYROX runs and stations** 55 min, 4 rounds: Run 1000 m; Hand-over-Hand Sled Pull 30 m at 153 kg; Burpee Broad Jump 20 m | 18 sets; 15 sets | 4000 m |
| 15 | Taper | **HYROX runs and stations** 55 min, 4 rounds: Run 800 m; Rowing machine 500 m; Farmer’s Carry 80 m | 12 sets; 10 sets; 12 sets | 3200 m |
| 16 | Taper | **Easy station practice** 23 min, 2 rounds: Ski Ergometer 500 m; Sled Push 20 m at 202 kg | 6 sets; 5 sets; 5 sets _missed or race day_ | 0 m |
| 17 | After the race |  | 12 sets; 10 sets; 18 sets; 15 sets | 0 m |

25 HYROX workouts, 38 strength workouts; stations: SkiErg 13, Sled push 13, Sled pull 11, Burpee broad jump 11, Row 10, Farmer's carry 10, Sandbag lunge 9, Wall balls 9.

## Running first, 12 weeks

12 weeks · Women · 2 × 45 min · race on 2027-05-22 (A)

- You run regularly but have few recent gym sessions, so an extra day stays strength.
- 2 strength workouts have at most two sets of each exercise, to keep you fresh for the race and to recover after it.
- Running and strength share the week as usual.

| Week | Phase | HYROX work | Strength workouts | Running in workouts |
|---|---|---|---|---|
| 1 | General preparation | **HYROX stations** 27 min, 3 rounds: Ski Ergometer 250 m; Sled Push 10 m; Hand-over-Hand Sled Pull 10 m; Burpee Broad Jump 10 m | 12 sets | 0 m |
| 2 | General preparation | **HYROX stations** 28 min, 3 rounds: Rowing machine 250 m; Farmer’s Carry 40 m; Sandbag Walking Lunge 10 m; Wall Ball 10 | 12 sets | 0 m |
| 3 | Station and strength | **HYROX runs and stations** 20 min, 2 rounds: Run 400 m; Ski Ergometer 250 m; Sled Push 10 m at 61 kg | 18 sets | 800 m |
| 4 | Station and strength | **HYROX runs and stations** 19 min, 2 rounds: Run 400 m; Hand-over-Hand Sled Pull 10 m at 46 kg; Burpee Broad Jump 10 m | 18 sets | 800 m |
| 5 | Station and strength | **HYROX runs and stations** 33 min, 3 rounds: Run 400 m; Rowing machine 500 m; Farmer’s Carry 80 m | 18 sets | 1200 m |
| 6 | Station and strength | **HYROX runs and stations** 30 min, 3 rounds: Run 600 m; Sandbag Walking Lunge 20 m at 6 kg; Wall Ball 15 at 2 kg | 18 sets | 1800 m |
| 7 | Station and strength | **HYROX runs and stations** 35 min, 3 rounds: Run 600 m; Ski Ergometer 500 m; Sled Push 20 m at 67 kg | 18 sets | 1800 m |
| 8 | Race-specific | **HYROX runs and stations** 28 min, 3 rounds: Run 600 m; Hand-over-Hand Sled Pull 10 m at 53 kg; Burpee Broad Jump 10 m | 18 sets | 1800 m |
| 9 | Race-specific | **HYROX part simulation** 35 min, in race order: Run 800 m; Ski Ergometer 500 m; Run 800 m; Sled Push 20 m at 79 kg; Run 800 m; Hand-over-Hand Sled Pull 20 m at 63 kg; Run 800 m; Burpee Broad Jump 20 m | 18 sets | 3200 m |
| 10 | Race-specific | **HYROX runs and stations** 42 min, 3 rounds: Run 800 m; Rowing machine 500 m; Farmer’s Carry 120 m | 18 sets | 2400 m |
| 11 | Race-specific | **HYROX runs and stations** 42 min, 4 rounds: Run 800 m; Sandbag Walking Lunge 20 m at 7 kg; Wall Ball 15 at 3 kg | 18 sets | 3200 m |
| 12 | Taper | **Easy station practice** 19 min, 2 rounds: Ski Ergometer 500 m; Sled Push 20 m at 85 kg | 6 sets | 0 m |
| 13 | After the race |  | 12 sets; 12 sets | 0 m |

12 HYROX workouts, 12 strength workouts; stations: SkiErg 5, Sled push 5, Sled pull 4, Burpee broad jump 4, Row 3, Farmer's carry 3, Sandbag lunge 3, Wall balls 3.

## Strength first, 12 weeks

12 weeks · Men · 4 × 60 min · race on 2027-05-22 (A)

- Your gym training is regular but you run little, so more of the station work includes runs. An extra easy run would help most.
- A strength workout falls on race day. Skip it, or move it to another day.
- 2 strength workouts have at most two sets of each exercise, to keep you fresh for the race and to recover after it.

| Week | Phase | HYROX work | Strength workouts | Running in workouts |
|---|---|---|---|---|
| 1 | General preparation | **HYROX runs and stations** 30 min, 3 rounds: Run 400 m; Ski Ergometer 250 m; Sled Push 10 m | 12 sets; 10 sets; 12 sets | 1200 m |
| 2 | General preparation | **HYROX runs and stations** 32 min, 3 rounds: Run 600 m; Hand-over-Hand Sled Pull 10 m; Burpee Broad Jump 10 m | 18 sets; 15 sets; 18 sets | 1800 m |
| 3 | Station and strength | **HYROX stations** 38 min, 4 rounds: Rowing machine 250 m; Farmer’s Carry 40 m; Sandbag Walking Lunge 10 m; Wall Ball 10<br>**HYROX runs and stations** 40 min, 3 rounds: Run 800 m; Ski Ergometer 250 m; Rowing machine 250 m | 18 sets; 15 sets | 2400 m |
| 4 | Station and strength | **HYROX stations** 23 min, 2 rounds: Sled Push 10 m at 136 kg; Hand-over-Hand Sled Pull 10 m at 95 kg; Burpee Broad Jump 10 m; Farmer’s Carry 40 m<br>**HYROX runs and stations** 35 min, 3 rounds: Run 800 m; Sandbag Walking Lunge 10 m at 19 kg; Wall Ball 10 at 5 kg | 18 sets; 15 sets | 2400 m |
| 5 | Station and strength | **HYROX stations** 40 min, 4 rounds: Ski Ergometer 250 m; Sled Push 10 m at 150 kg; Hand-over-Hand Sled Pull 10 m at 101 kg; Rowing machine 250 m<br>**HYROX runs and stations** 45 min, 4 rounds: Run 800 m; Burpee Broad Jump 10 m; Farmer’s Carry 40 m | 18 sets; 15 sets | 3200 m |
| 6 | Station and strength | **HYROX stations** 47 min, 4 rounds: Ski Ergometer 500 m; Sled Push 20 m at 152 kg; Sandbag Walking Lunge 20 m at 19 kg; Wall Ball 15 at 5 kg<br>**HYROX runs and stations** 53 min, 4 rounds: Run 800 m; Hand-over-Hand Sled Pull 20 m at 103 kg; Rowing machine 500 m | 18 sets; 15 sets | 3200 m |
| 7 | Station and strength | **HYROX stations** 51 min, 4 rounds: Ski Ergometer 500 m; Sled Push 20 m at 152 kg; Burpee Broad Jump 20 m; Farmer’s Carry 80 m<br>**HYROX runs and stations** 46 min, 4 rounds: Run 800 m; Sandbag Walking Lunge 20 m at 20 kg; Wall Ball 15 at 6 kg | 18 sets; 15 sets | 3200 m |
| 8 | Race-specific | **HYROX stations** 26 min, 2 rounds: Ski Ergometer 250 m; Sled Push 10 m at 152 kg; Hand-over-Hand Sled Pull 10 m at 103 kg; Rowing machine 250 m<br>**HYROX runs and stations** 45 min, 4 rounds: Run 800 m; Burpee Broad Jump 10 m; Farmer’s Carry 40 m | 18 sets; 15 sets | 3200 m |
| 9 | Race-specific | **HYROX stations** 49 min, 4 rounds: Ski Ergometer 500 m; Sled Push 20 m at 152 kg; Sandbag Walking Lunge 20 m at 20 kg; Wall Ball 25 at 6 kg<br>**HYROX part simulation** 44 min, in race order: Run 1000 m; Ski Ergometer 500 m; Run 1000 m; Sled Push 20 m at 152 kg; Run 1000 m; Hand-over-Hand Sled Pull 20 m at 103 kg; Run 1000 m; Burpee Broad Jump 20 m | 18 sets; 15 sets | 4000 m |
| 10 | Race-specific | **HYROX stations** 51 min, 4 rounds: Rowing machine 500 m; Farmer’s Carry 80 m; Sandbag Walking Lunge 20 m at 20 kg; Wall Ball 25 at 6 kg<br>**HYROX runs and stations** 59 min, 4 rounds: Run 800 m; Ski Ergometer 750 m; Sled Push 30 m at 152 kg | 18 sets; 15 sets | 3200 m |
| 11 | Race-specific | **HYROX stations** 60 min, 4 rounds: Hand-over-Hand Sled Pull 30 m at 103 kg; Burpee Broad Jump 20 m; Rowing machine 750 m; Farmer’s Carry 120 m<br>**HYROX runs and stations** 53 min, 4 rounds: Run 1000 m; Sandbag Walking Lunge 20 m at 20 kg; Wall Ball 25 at 6 kg | 18 sets; 15 sets | 4000 m |
| 12 | Taper | **Easy station practice** 23 min, 2 rounds: Ski Ergometer 500 m; Sled Push 20 m at 152 kg | 6 sets; 5 sets; 5 sets _missed or race day_ | 0 m |
| 13 | After the race |  | 12 sets; 10 sets; 18 sets; 15 sets | 0 m |

21 HYROX workouts, 26 strength workouts; stations: SkiErg 10, Sled push 10, Sled pull 7, Burpee broad jump 7, Row 7, Farmer's carry 7, Sandbag lunge 7, Wall balls 7.

## Functional fitness, 10 weeks

10 weeks · Women Pro · 4 × 60 min · race on 2027-05-08 (A)

- Running and strength share the week as usual.
- A strength workout falls on race day. Skip it, or move it to another day.
- 2 strength workouts have at most two sets of each exercise, to keep you fresh for the race and to recover after it.

| Week | Phase | HYROX work | Strength workouts | Running in workouts |
|---|---|---|---|---|
| 1 | General preparation | **HYROX stations** 38 min, 4 rounds: Ski Ergometer 250 m; Sled Push 10 m; Hand-over-Hand Sled Pull 10 m; Burpee Broad Jump 10 m | 12 sets; 10 sets; 12 sets | 0 m |
| 2 | General preparation | **HYROX stations** 38 min, 4 rounds: Rowing machine 250 m; Farmer’s Carry 40 m; Sandbag Walking Lunge 10 m; Wall Ball 10 | 12 sets; 10 sets; 12 sets | 0 m |
| 3 | Station and strength | **HYROX stations** 38 min, 4 rounds: Ski Ergometer 250 m; Sled Push 10 m at 114 kg; Hand-over-Hand Sled Pull 10 m at 77 kg; Burpee Broad Jump 10 m<br>**HYROX runs and stations** 31 min, 3 rounds: Run 400 m; Rowing machine 250 m; Farmer’s Carry 40 m | 18 sets; 15 sets | 1200 m |
| 4 | Station and strength | **HYROX stations** 24 min, 2 rounds: Ski Ergometer 250 m; Sled Push 10 m at 123 kg; Sandbag Walking Lunge 10 m at 15 kg; Wall Ball 10 at 4 kg<br>**HYROX runs and stations** 28 min, 3 rounds: Run 400 m; Hand-over-Hand Sled Pull 10 m at 83 kg; Burpee Broad Jump 10 m | 18 sets; 15 sets | 1200 m |
| 5 | Station and strength | **HYROX stations** 55 min, 4 rounds: Ski Ergometer 500 m; Sled Push 20 m at 127 kg; Rowing machine 500 m; Farmer’s Carry 80 m<br>**HYROX runs and stations** 34 min, 3 rounds: Run 600 m; Sandbag Walking Lunge 20 m at 16 kg; Wall Ball 15 at 5 kg | 18 sets; 15 sets | 1800 m |
| 6 | Race-specific | **HYROX stations** 49 min, 4 rounds: Ski Ergometer 500 m; Sled Push 20 m at 132 kg; Hand-over-Hand Sled Pull 20 m at 86 kg; Burpee Broad Jump 20 m<br>**HYROX race simulation** 96 min, in race order: Run 1000 m; Ski Ergometer 1000 m; Run 1000 m; Sled Push 50 m at 132 kg; Run 1000 m; Hand-over-Hand Sled Pull 50 m at 86 kg; Run 1000 m; Burpee Broad Jump 80 m; Run 1000 m; Rowing machine 1000 m; Run 1000 m; Farmer’s Carry 200 m; Run 1000 m; Sandbag Walking Lunge 100 m at 17 kg; Run 1000 m; Wall Ball 100 at 5 kg | 18 sets; 15 sets | 8000 m |
| 7 | Race-specific | **HYROX stations** 30 min, 2 rounds: Ski Ergometer 500 m; Sled Push 20 m at 136 kg; Hand-over-Hand Sled Pull 20 m at 92 kg; Burpee Broad Jump 20 m<br>**HYROX runs and stations** 40 min, 3 rounds: Run 600 m; Rowing machine 500 m; Farmer’s Carry 80 m | 18 sets; 15 sets | 1800 m |
| 8 | Race-specific | **HYROX stations** 29 min, 2 rounds: Ski Ergometer 500 m; Sled Push 20 m at 141 kg; Sandbag Walking Lunge 20 m at 18 kg; Wall Ball 15 at 5 kg<br>**HYROX runs and stations** 35 min, 3 rounds: Run 600 m; Hand-over-Hand Sled Pull 20 m at 95 kg; Burpee Broad Jump 20 m | 18 sets; 15 sets | 1800 m |
| 9 | Race-specific | **HYROX stations** 55 min, 3 rounds: Ski Ergometer 750 m; Sled Push 30 m at 145 kg; Rowing machine 750 m; Farmer’s Carry 120 m<br>**HYROX runs and stations** 42 min, 3 rounds: Run 800 m; Sandbag Walking Lunge 40 m at 19 kg; Wall Ball 25 at 5 kg | 18 sets; 15 sets | 2400 m |
| 10 | Taper | **Easy station practice** 23 min, 2 rounds: Ski Ergometer 500 m; Hand-over-Hand Sled Pull 20 m at 98 kg | 6 sets; 5 sets; 5 sets _missed or race day_ | 0 m |
| 11 | After the race |  | 12 sets; 10 sets; 18 sets; 15 sets | 0 m |

17 HYROX workouts, 22 strength workouts; stations: SkiErg 10, Sled push 9, Sled pull 8, Burpee broad jump 7, Row 6, Farmer's carry 6, Sandbag lunge 6, Wall balls 6.

## Home equipment only, 12 weeks

12 weeks · Women · 3 × 45 min · race on 2027-05-22 (A)

- You run regularly but have few recent gym sessions, so an extra day stays strength.
- 2 strength workouts have at most two sets of each exercise, to keep you fresh for the race and to recover after it.
- Running and strength share the week as usual.

| Week | Phase | HYROX work | Strength workouts | Running in workouts |
|---|---|---|---|---|
| 1 | General preparation | **HYROX stations** 28 min, 3 rounds: Goblet Squat 12; Dumbbell Row 8; Mountain Climber 12; Suitcase Carry 40 m | 12 sets; 12 sets | 0 m |
| 2 | General preparation | **HYROX stations** 30 min, 3 rounds: Goblet Squat 12; Dumbbell Row 8; Suitcase Carry 40 m; Reverse Lunge 8 | 12 sets; 12 sets | 0 m |
| 3 | Station and strength | **HYROX runs and stations** 19 min, 2 rounds: Run 400 m; Goblet Squat 12; Mountain Climber 12 | 18 sets; 18 sets | 800 m |
| 4 | Station and strength | **HYROX runs and stations** 21 min, 2 rounds: Run 400 m; Dumbbell Row 8; Suitcase Carry 40 m | 18 sets; 18 sets | 800 m |
| 5 | Station and strength | **HYROX runs and stations** 26 min, 3 rounds: Run 400 m; Goblet Squat 12; Reverse Lunge 8 | 18 sets; 18 sets | 1200 m |
| 6 | Station and strength | **HYROX runs and stations** 28 min, 3 rounds: Run 600 m; Dumbbell Row 8; Mountain Climber 12 | 18 sets; 18 sets | 1800 m |
| 7 | Station and strength | **HYROX runs and stations** 31 min, 3 rounds: Run 600 m; Goblet Squat 12; Suitcase Carry 40 m | 18 sets; 18 sets | 1800 m |
| 8 | Race-specific | **HYROX stations** 23 min, 2 rounds: Goblet Squat 12; Dumbbell Row 8; Suitcase Carry 40 m; Reverse Lunge 8<br>**HYROX runs and stations** 28 min, 3 rounds: Run 600 m; Mountain Climber 12; Goblet Squat 12 | 18 sets | 1800 m |
| 9 | Race-specific | **HYROX stations** 30 min, 3 rounds: Goblet Squat 12; Dumbbell Row 8; Suitcase Carry 40 m; Reverse Lunge 8<br>**HYROX part simulation** 26 min, in race order: Run 800 m; Goblet Squat 12; Run 800 m; Dumbbell Row 8; Run 800 m; Mountain Climber 12 | 18 sets | 2400 m |
| 10 | Race-specific | **HYROX stations** 30 min, 3 rounds: Goblet Squat 12; Dumbbell Row 8; Suitcase Carry 40 m; Reverse Lunge 8<br>**HYROX runs and stations** 31 min, 3 rounds: Run 800 m; Mountain Climber 12; Goblet Squat 12 | 18 sets | 2400 m |
| 11 | Race-specific | **HYROX stations** 30 min, 3 rounds: Goblet Squat 12; Dumbbell Row 8; Suitcase Carry 40 m; Reverse Lunge 8<br>**HYROX runs and stations** 39 min, 4 rounds: Run 800 m; Mountain Climber 12; Goblet Squat 12 | 18 sets | 3200 m |
| 12 | Taper | **Easy station practice** 16 min, 2 rounds: Dumbbell Row 8; Suitcase Carry 40 m | 6 sets; 6 sets | 0 m |
| 13 | After the race |  | 12 sets; 12 sets; 18 sets | 0 m |

16 HYROX workouts, 20 strength workouts; stations: SkiErg 0, Sled push 0, Sled pull 0, Burpee broad jump 0, Row 0, Farmer's carry 0, Sandbag lunge 0, Wall balls 0.

## Short preparation, 4 weeks

4 weeks · Women · 3 × 60 min · race on 2027-03-27 (A)

- You run regularly but have few recent gym sessions, so an extra day stays strength.
- 2 strength workouts have at most two sets of each exercise, to keep you fresh for the race and to recover after it.
- Running and strength share the week as usual.

| Week | Phase | HYROX work | Strength workouts | Running in workouts |
|---|---|---|---|---|
| 1 | Race-specific | **HYROX stations** 31 min, 3 rounds: Ski Ergometer 250 m; Sled Push 10 m; Hand-over-Hand Sled Pull 10 m; Burpee Broad Jump 10 m<br>**HYROX runs and stations** 24 min, 2 rounds: Run 400 m; Rowing machine 250 m; Farmer’s Carry 40 m | 12 sets | 800 m |
| 2 | Race-specific | **HYROX stations** 31 min, 3 rounds: Ski Ergometer 250 m; Sled Push 10 m at 61 kg; Sandbag Walking Lunge 10 m; Wall Ball 10<br>**HYROX runs and stations** 28 min, 3 rounds: Run 400 m; Hand-over-Hand Sled Pull 10 m at 46 kg; Sandbag Walking Lunge 10 m | 18 sets | 1200 m |
| 3 | Race-specific | **HYROX stations** 34 min, 3 rounds: Ski Ergometer 250 m; Burpee Broad Jump 10 m; Rowing machine 250 m; Farmer’s Carry 40 m<br>**HYROX runs and stations** 32 min, 3 rounds: Run 600 m; Sled Push 10 m at 64 kg; Wall Ball 10 at 2 kg | 18 sets | 1800 m |
| 4 | Taper | **Easy station practice** 19 min, 2 rounds: Ski Ergometer 250 m; Hand-over-Hand Sled Pull 10 m at 49 kg | 6 sets; 6 sets | 0 m |
| 5 | After the race |  | 12 sets; 12 sets; 18 sets | 0 m |

7 HYROX workouts, 5 strength workouts; stations: SkiErg 4, Sled push 3, Sled pull 3, Burpee broad jump 2, Row 2, Farmer's carry 2, Sandbag lunge 2, Wall balls 2.

## Long preparation, 24 weeks

24 weeks · Women · 3 × 60 min · race on 2027-08-14 (A)

- You run regularly but have few recent gym sessions, so an extra day stays strength.
- 2 strength workouts have at most two sets of each exercise, to keep you fresh for the race and to recover after it.
- Running and strength share the week as usual.

| Week | Phase | HYROX work | Strength workouts | Running in workouts |
|---|---|---|---|---|
| 1 | General preparation | **HYROX stations** 31 min, 3 rounds: Ski Ergometer 250 m; Sled Push 10 m; Hand-over-Hand Sled Pull 10 m; Burpee Broad Jump 10 m | 12 sets; 12 sets | 0 m |
| 2 | General preparation | **HYROX stations** 32 min, 3 rounds: Rowing machine 250 m; Farmer’s Carry 40 m; Sandbag Walking Lunge 10 m; Wall Ball 10 | 12 sets; 12 sets | 0 m |
| 3 | General preparation | **HYROX stations** 31 min, 3 rounds: Ski Ergometer 250 m; Sled Push 10 m at 61 kg; Hand-over-Hand Sled Pull 10 m at 46 kg; Burpee Broad Jump 10 m | 18 sets; 18 sets | 0 m |
| 4 | General preparation | **HYROX stations** 25 min, 2 rounds: Rowing machine 250 m; Farmer’s Carry 40 m; Sandbag Walking Lunge 10 m at 6 kg; Wall Ball 10 at 2 kg | 18 sets; 18 sets | 0 m |
| 5 | General preparation | **HYROX stations** 39 min, 3 rounds: Ski Ergometer 500 m; Sled Push 20 m at 67 kg; Hand-over-Hand Sled Pull 20 m at 51 kg; Burpee Broad Jump 20 m | 18 sets; 18 sets | 0 m |
| 6 | General preparation | **HYROX stations** 40 min, 3 rounds: Rowing machine 500 m; Farmer’s Carry 80 m; Sandbag Walking Lunge 20 m at 6 kg; Wall Ball 15 at 2 kg | 18 sets; 18 sets | 0 m |
| 7 | General preparation | **HYROX stations** 39 min, 3 rounds: Ski Ergometer 500 m; Sled Push 20 m at 73 kg; Hand-over-Hand Sled Pull 20 m at 56 kg; Burpee Broad Jump 20 m | 18 sets; 18 sets | 0 m |
| 8 | General preparation | **HYROX stations** 25 min, 2 rounds: Rowing machine 250 m; Farmer’s Carry 40 m; Sandbag Walking Lunge 10 m at 7 kg; Wall Ball 10 at 3 kg | 18 sets; 18 sets | 0 m |
| 9 | General preparation | **HYROX stations** 39 min, 3 rounds: Ski Ergometer 500 m; Sled Push 20 m at 79 kg; Hand-over-Hand Sled Pull 20 m at 60 kg; Burpee Broad Jump 20 m | 18 sets; 18 sets | 0 m |
| 10 | General preparation | **HYROX stations** 40 min, 3 rounds: Rowing machine 500 m; Farmer’s Carry 80 m; Sandbag Walking Lunge 20 m at 8 kg; Wall Ball 15 at 3 kg | 18 sets; 18 sets | 0 m |
| 11 | General preparation | **HYROX stations** 39 min, 3 rounds: Ski Ergometer 500 m; Sled Push 20 m at 85 kg; Hand-over-Hand Sled Pull 20 m at 65 kg; Burpee Broad Jump 20 m | 18 sets; 18 sets | 0 m |
| 12 | General preparation | **HYROX stations** 30 min, 2 rounds: Rowing machine 500 m; Farmer’s Carry 80 m; Sandbag Walking Lunge 20 m at 8 kg; Wall Ball 15 at 3 kg | 18 sets; 18 sets | 0 m |
| 13 | Station and strength | **HYROX runs and stations** 27 min, 2 rounds: Run 400 m; Ski Ergometer 500 m; Sled Push 20 m at 91 kg | 18 sets; 18 sets | 800 m |
| 14 | Station and strength | **HYROX runs and stations** 32 min, 3 rounds: Run 400 m; Hand-over-Hand Sled Pull 20 m at 70 kg; Burpee Broad Jump 20 m | 18 sets; 18 sets | 1200 m |
| 15 | Station and strength | **HYROX runs and stations** 40 min, 3 rounds: Run 600 m; Rowing machine 500 m; Farmer’s Carry 80 m | 18 sets; 18 sets | 1800 m |
| 16 | Station and strength | **HYROX runs and stations** 34 min, 3 rounds: Run 600 m; Sandbag Walking Lunge 20 m at 9 kg; Wall Ball 15 at 3 kg | 18 sets; 18 sets | 1800 m |
| 17 | Station and strength | **HYROX runs and stations** 39 min, 3 rounds: Run 600 m; Ski Ergometer 500 m; Sled Push 20 m at 97 kg | 18 sets; 18 sets | 1800 m |
| 18 | Station and strength | **HYROX runs and stations** 35 min, 3 rounds: Run 600 m; Hand-over-Hand Sled Pull 20 m at 77 kg; Burpee Broad Jump 20 m | 18 sets; 18 sets | 1800 m |
| 19 | Race-specific | **HYROX stations** 43 min, 3 rounds: Rowing machine 500 m; Farmer’s Carry 120 m; Sandbag Walking Lunge 20 m at 10 kg; Wall Ball 25 at 4 kg<br>**HYROX part simulation** 42 min, in race order: Run 800 m; Ski Ergometer 750 m; Run 800 m; Sled Push 30 m at 102 kg; Run 800 m; Hand-over-Hand Sled Pull 30 m at 78 kg; Run 800 m; Burpee Broad Jump 40 m | 18 sets | 3200 m |
| 20 | Race-specific | **HYROX stations** 30 min, 2 rounds: Rowing machine 500 m; Farmer’s Carry 80 m; Sandbag Walking Lunge 20 m at 10 kg; Wall Ball 15 at 4 kg<br>**HYROX runs and stations** 39 min, 3 rounds: Run 600 m; Ski Ergometer 500 m; Sled Push 20 m at 102 kg | 18 sets | 1800 m |
| 21 | Race-specific | **HYROX stations** 43 min, 3 rounds: Hand-over-Hand Sled Pull 20 m at 78 kg; Burpee Broad Jump 20 m; Rowing machine 500 m; Farmer’s Carry 120 m<br>**HYROX part simulation** 42 min, in race order: Run 800 m; Rowing machine 750 m; Run 800 m; Farmer’s Carry 120 m; Run 800 m; Sandbag Walking Lunge 40 m at 10 kg; Run 800 m; Wall Ball 25 at 4 kg | 18 sets | 3200 m |
| 22 | Race-specific | **HYROX stations** 39 min, 3 rounds: Ski Ergometer 500 m; Sled Push 20 m at 102 kg; Hand-over-Hand Sled Pull 20 m at 78 kg; Burpee Broad Jump 20 m<br>**HYROX runs and stations** 46 min, 3 rounds: Run 800 m; Rowing machine 500 m; Farmer’s Carry 120 m | 18 sets | 2400 m |
| 23 | Race-specific | **HYROX stations** 40 min, 3 rounds: Ski Ergometer 500 m; Sled Push 20 m at 102 kg; Sandbag Walking Lunge 20 m at 10 kg; Wall Ball 25 at 4 kg<br>**HYROX runs and stations** 48 min, 4 rounds: Run 800 m; Hand-over-Hand Sled Pull 20 m at 78 kg; Burpee Broad Jump 20 m | 18 sets | 3200 m |
| 24 | Taper | **Easy station practice** 24 min, 2 rounds: Rowing machine 500 m; Farmer’s Carry 80 m | 6 sets; 6 sets | 0 m |
| 25 | After the race |  | 12 sets; 12 sets; 18 sets | 0 m |

29 HYROX workouts, 43 strength workouts; stations: SkiErg 12, Sled push 12, Sled pull 12, Burpee broad jump 12, Row 13, Farmer's carry 13, Sandbag lunge 11, Wall balls 11.

## Short sessions, 20 minutes

12 weeks · Doubles Women · 3 × 20 min · race on 2027-05-22 (B)

- You run regularly but have few recent gym sessions, so an extra day stays strength.
- 2 strength workouts have at most two sets of each exercise, to keep you fresh for the race and to recover after it.
- Running and strength share the week as usual.

| Week | Phase | HYROX work | Strength workouts | Running in workouts |
|---|---|---|---|---|
| 1 | General preparation | **HYROX stations** 14 min, 3 rounds: Ski Ergometer 250 m; Sled Push 10 m | 7 sets; 7 sets | 0 m |
| 2 | General preparation | **HYROX stations** 13 min, 3 rounds: Hand-over-Hand Sled Pull 10 m; Burpee Broad Jump 10 m | 7 sets; 7 sets | 0 m |
| 3 | Station and strength | **HYROX runs and stations** 13 min, 2 rounds: Run 400 m; Rowing machine 250 m | 7 sets; 7 sets | 800 m |
| 4 | Station and strength | **HYROX runs and stations** 12 min, 2 rounds: Run 400 m; Farmer’s Carry 40 m | 7 sets; 7 sets | 800 m |
| 5 | Station and strength | **HYROX runs and stations** 17 min, 3 rounds: Run 400 m; Sandbag Walking Lunge 10 m | 7 sets; 7 sets | 1200 m |
| 6 | Station and strength | **HYROX runs and stations** 17 min, 3 rounds: Run 400 m; Wall Ball 10 | 7 sets; 7 sets | 1200 m |
| 7 | Station and strength | **HYROX runs and stations** 16 min, 2 rounds: Run 400 m; Ski Ergometer 500 m | 7 sets; 7 sets | 800 m |
| 8 | Station and strength | **HYROX runs and stations** 12 min, 2 rounds: Run 400 m; Sled Push 10 m | 7 sets; 7 sets | 800 m |
| 9 | Race-specific | **HYROX stations** 13 min, 3 rounds: Hand-over-Hand Sled Pull 10 m; Burpee Broad Jump 10 m<br>**HYROX runs and stations** 19 min, 3 rounds: Run 400 m; Rowing machine 250 m | 7 sets | 1200 m |
| 10 | Race-specific | **HYROX stations** 14 min, 3 rounds: Farmer’s Carry 40 m; Sandbag Walking Lunge 20 m at 7 kg<br>**HYROX runs and stations** 17 min, 3 rounds: Run 400 m; Wall Ball 15 at 3 kg | 7 sets | 1200 m |
| 11 | Race-specific | **HYROX stations** 18 min, 3 rounds: Ski Ergometer 500 m; Sled Push 10 m at 82 kg<br>**HYROX runs and stations** 16 min, 3 rounds: Run 400 m; Hand-over-Hand Sled Pull 10 m at 65 kg | 7 sets | 1200 m |
| 12 | Race-specific | **Easy station practice** 11 min, 2 rounds: Rowing machine 250 m; Farmer’s Carry 40 m<br>**Easy station practice** 13 min, 2 rounds: Ski Ergometer 500 m; Wall Ball 10 at 3 kg | 4 sets | 0 m |
| 13 | After the race |  | 5 sets; 5 sets; 7 sets | 0 m |

16 HYROX workouts, 20 strength workouts; stations: SkiErg 4, Sled push 3, Sled pull 3, Burpee broad jump 2, Row 3, Farmer's carry 3, Sandbag lunge 2, Wall balls 3.

## Squat goal, 12 weeks

12 weeks · Men · 3 × 60 min · race on 2027-05-22 (A)

- You run regularly but have few recent gym sessions, so an extra day stays strength.
- 2 strength workouts have at most two sets of each exercise, to keep you fresh for the race and to recover after it.
- Running and strength share the week as usual.

| Week | Phase | HYROX work | Strength workouts | Running in workouts |
|---|---|---|---|---|
| 1 | General preparation | **HYROX stations** 38 min, 4 rounds: Ski Ergometer 250 m; Sled Push 10 m; Hand-over-Hand Sled Pull 10 m; Burpee Broad Jump 10 m | 12 sets; 12 sets | 0 m |
| 2 | General preparation | **HYROX stations** 38 min, 4 rounds: Rowing machine 250 m; Farmer’s Carry 40 m; Sandbag Walking Lunge 10 m; Wall Ball 10 | 12 sets; 12 sets | 0 m |
| 3 | Station and strength | **HYROX runs and stations** 30 min, 3 rounds: Run 400 m; Ski Ergometer 250 m; Sled Push 10 m at 91 kg | 18 sets; 18 sets | 1200 m |
| 4 | Station and strength | **HYROX runs and stations** 28 min, 3 rounds: Run 400 m; Hand-over-Hand Sled Pull 10 m at 61 kg; Burpee Broad Jump 10 m | 18 sets; 18 sets | 1200 m |
| 5 | Station and strength | **HYROX runs and stations** 40 min, 3 rounds: Run 600 m; Rowing machine 500 m; Farmer’s Carry 80 m | 18 sets; 18 sets | 1800 m |
| 6 | Station and strength | **HYROX runs and stations** 38 min, 3 rounds: Run 800 m; Sandbag Walking Lunge 20 m at 12 kg; Wall Ball 15 at 3 kg | 18 sets; 18 sets | 2400 m |
| 7 | Station and strength | **HYROX runs and stations** 53 min, 4 rounds: Run 800 m; Ski Ergometer 500 m; Sled Push 20 m at 100 kg | 18 sets; 18 sets | 3200 m |
| 8 | Race-specific | **HYROX runs and stations** 44 min, 4 rounds: Run 800 m; Hand-over-Hand Sled Pull 10 m at 71 kg; Burpee Broad Jump 10 m | 18 sets; 18 sets | 3200 m |
| 9 | Race-specific | **HYROX part simulation** 44 min, in race order: Run 1000 m; Ski Ergometer 500 m; Run 1000 m; Sled Push 20 m at 118 kg; Run 1000 m; Hand-over-Hand Sled Pull 20 m at 83 kg; Run 1000 m; Burpee Broad Jump 20 m | 18 sets; 18 sets | 4000 m |
| 10 | Race-specific | **HYROX runs and stations** 50 min, 3 rounds: Run 800 m; Rowing machine 750 m; Farmer’s Carry 120 m | 18 sets; 18 sets | 2400 m |
| 11 | Race-specific | **HYROX runs and stations** 46 min, 4 rounds: Run 800 m; Sandbag Walking Lunge 20 m at 15 kg; Wall Ball 15 at 4 kg | 18 sets; 18 sets | 3200 m |
| 12 | Taper | **Easy station practice** 23 min, 2 rounds: Ski Ergometer 500 m; Sled Push 20 m at 127 kg | 6 sets; 6 sets | 0 m |
| 13 | After the race |  | 12 sets; 12 sets; 18 sets | 0 m |

12 HYROX workouts, 24 strength workouts; stations: SkiErg 5, Sled push 5, Sled pull 4, Burpee broad jump 4, Row 3, Farmer's carry 3, Sandbag lunge 3, Wall balls 3.

## Weeks 4 to 6 missed

12 weeks · Women · 3 × 60 min · race on 2027-05-22 (A)

- You run regularly but have few recent gym sessions, so an extra day stays strength.
- 2 strength workouts have at most two sets of each exercise, to keep you fresh for the race and to recover after it.
- Running and strength share the week as usual.

| Week | Phase | HYROX work | Strength workouts | Running in workouts |
|---|---|---|---|---|
| 1 | General preparation | **HYROX stations** 38 min, 4 rounds: Ski Ergometer 250 m; Sled Push 10 m; Hand-over-Hand Sled Pull 10 m; Burpee Broad Jump 10 m | 12 sets; 12 sets | 0 m |
| 2 | General preparation | **HYROX stations** 38 min, 4 rounds: Rowing machine 250 m; Farmer’s Carry 40 m; Sandbag Walking Lunge 10 m; Wall Ball 10 | 12 sets; 12 sets | 0 m |
| 3 | Station and strength | **HYROX runs and stations** 30 min, 3 rounds: Run 400 m; Ski Ergometer 250 m; Sled Push 10 m at 61 kg | 18 sets; 18 sets | 1200 m |
| 4 | Station and strength | **HYROX runs and stations** 28 min, 3 rounds: Run 400 m; Hand-over-Hand Sled Pull 10 m at 46 kg; Burpee Broad Jump 10 m | 18 sets; 18 sets _missed or race day_ | 1200 m |
| 5 | Station and strength | **HYROX runs and stations** 35 min, 3 rounds: Run 600 m; Hand-over-Hand Sled Pull 20 m at 46 kg; Burpee Broad Jump 20 m | 18 sets; 18 sets _missed or race day_ | 1800 m |
| 6 | Station and strength | **HYROX runs and stations** 32 min, 3 rounds: Run 600 m; Hand-over-Hand Sled Pull 10 m; Burpee Broad Jump 10 m | 18 sets; 18 sets _missed or race day_ | 1800 m |
| 7 | Station and strength | **HYROX runs and stations** 32 min, 3 rounds: Run 600 m; Hand-over-Hand Sled Pull 10 m; Burpee Broad Jump 10 m | 18 sets; 18 sets | 1800 m |
| 8 | Race-specific | **HYROX stations** 25 min, 2 rounds: Rowing machine 250 m; Farmer’s Carry 40 m; Sandbag Walking Lunge 10 m at 6 kg; Wall Ball 10 at 2 kg<br>**HYROX runs and stations** 34 min, 3 rounds: Run 600 m; Ski Ergometer 250 m; Sled Push 10 m at 67 kg | 18 sets | 1800 m |
| 9 | Race-specific | **HYROX stations** 39 min, 4 rounds: Hand-over-Hand Sled Pull 10 m at 60 kg; Burpee Broad Jump 10 m; Rowing machine 250 m; Farmer’s Carry 40 m<br>**HYROX part simulation** 43 min, in race order: Run 1000 m; Ski Ergometer 500 m; Run 1000 m; Sled Push 20 m at 82 kg; Run 1000 m; Hand-over-Hand Sled Pull 10 m at 60 kg; Run 1000 m; Burpee Broad Jump 10 m | 18 sets | 4000 m |
| 10 | Race-specific | **HYROX stations** 38 min, 4 rounds: Rowing machine 250 m; Farmer’s Carry 40 m; Sandbag Walking Lunge 10 m at 8 kg; Wall Ball 10 at 3 kg<br>**HYROX runs and stations** 42 min, 3 rounds: Run 800 m; Ski Ergometer 500 m; Sled Push 20 m at 85 kg | 18 sets | 2400 m |
| 11 | Race-specific | **HYROX stations** 51 min, 4 rounds: Hand-over-Hand Sled Pull 20 m at 65 kg; Burpee Broad Jump 20 m; Rowing machine 500 m; Farmer’s Carry 80 m<br>**HYROX runs and stations** 46 min, 4 rounds: Run 800 m; Sandbag Walking Lunge 20 m at 8 kg; Wall Ball 15 at 3 kg | 18 sets | 3200 m |
| 12 | Taper | **Easy station practice** 23 min, 2 rounds: Ski Ergometer 500 m; Sled Push 20 m at 88 kg | 6 sets; 6 sets | 0 m |
| 13 | After the race |  | 12 sets; 12 sets; 18 sets | 0 m |

16 HYROX workouts, 20 strength workouts; stations: SkiErg 6, Sled push 6, Sled pull 8, Burpee broad jump 8, Row 5, Farmer's carry 5, Sandbag lunge 4, Wall balls 4.

## Very hard weeks 5 and 6, tired in week 7

12 weeks · Women · 3 × 60 min · race on 2027-05-22 (A)

- You run regularly but have few recent gym sessions, so an extra day stays strength.
- 2 strength workouts have at most two sets of each exercise, to keep you fresh for the race and to recover after it.
- Running and strength share the week as usual.
- Your last two station workouts were very hard or unfinished, so the next ones are smaller.

| Week | Phase | HYROX work | Strength workouts | Running in workouts |
|---|---|---|---|---|
| 1 | General preparation | **HYROX stations** 38 min, 4 rounds: Ski Ergometer 250 m; Sled Push 10 m; Hand-over-Hand Sled Pull 10 m; Burpee Broad Jump 10 m | 12 sets; 12 sets | 0 m |
| 2 | General preparation | **HYROX stations** 38 min, 4 rounds: Rowing machine 250 m; Farmer’s Carry 40 m; Sandbag Walking Lunge 10 m; Wall Ball 10 | 12 sets; 12 sets | 0 m |
| 3 | Station and strength | **HYROX runs and stations** 30 min, 3 rounds: Run 400 m; Ski Ergometer 250 m; Sled Push 10 m at 61 kg | 18 sets; 18 sets | 1200 m |
| 4 | Station and strength | **HYROX runs and stations** 28 min, 3 rounds: Run 400 m; Hand-over-Hand Sled Pull 10 m at 46 kg; Burpee Broad Jump 10 m | 18 sets; 18 sets | 1200 m |
| 5 | Station and strength | **HYROX runs and stations** 40 min, 3 rounds: Run 600 m; Rowing machine 500 m; Farmer’s Carry 80 m | 18 sets; 18 sets | 1800 m |
| 6 | Station and strength | **HYROX runs and stations** 24 min, 2 rounds: Run 400 m; Sandbag Walking Lunge 20 m at 6 kg; Wall Ball 15 at 2 kg | 18 sets; 18 sets | 800 m |
| 7 | Station and strength | **HYROX runs and stations** 24 min, 2 rounds: Run 400 m; Ski Ergometer 250 m; Sled Push 10 m at 67 kg | 18 sets; 18 sets | 800 m |
| 8 | Race-specific | **HYROX stations** 29 min, 2 rounds: Hand-over-Hand Sled Pull 10 m at 53 kg; Burpee Broad Jump 10 m; Rowing machine 500 m; Farmer’s Carry 80 m<br>**HYROX runs and stations** 23 min, 2 rounds: Run 400 m; Sandbag Walking Lunge 10 m at 7 kg; Wall Ball 10 at 3 kg | 18 sets | 800 m |
| 9 | Race-specific | **HYROX stations** 38 min, 4 rounds: Ski Ergometer 250 m; Sled Push 10 m at 79 kg; Hand-over-Hand Sled Pull 10 m at 63 kg; Burpee Broad Jump 10 m<br>**HYROX race simulation** 96 min, in race order: Run 1000 m; Ski Ergometer 1000 m; Run 1000 m; Sled Push 50 m at 79 kg; Run 1000 m; Hand-over-Hand Sled Pull 50 m at 63 kg; Run 1000 m; Burpee Broad Jump 80 m; Run 1000 m; Rowing machine 1000 m; Run 1000 m; Farmer’s Carry 200 m; Run 1000 m; Sandbag Walking Lunge 100 m at 8 kg; Run 1000 m; Wall Ball 100 at 3 kg | 18 sets | 8000 m |
| 10 | Race-specific | **HYROX stations** 25 min, 2 rounds: Ski Ergometer 250 m; Sled Push 10 m at 85 kg; Hand-over-Hand Sled Pull 10 m at 65 kg; Burpee Broad Jump 10 m<br>**HYROX runs and stations** 28 min, 2 rounds: Run 400 m; Rowing machine 500 m; Farmer’s Carry 80 m | 18 sets | 800 m |
| 11 | Race-specific | **HYROX stations** 49 min, 4 rounds: Ski Ergometer 500 m; Sled Push 20 m at 88 kg; Sandbag Walking Lunge 20 m at 8 kg; Wall Ball 25 at 3 kg<br>**HYROX runs and stations** 32 min, 3 rounds: Run 400 m; Hand-over-Hand Sled Pull 20 m at 67 kg; Burpee Broad Jump 20 m | 18 sets | 1200 m |
| 12 | Taper | **Easy station practice** 24 min, 2 rounds: Rowing machine 500 m; Farmer’s Carry 80 m | 6 sets; 6 sets | 0 m |
| 13 | After the race |  | 12 sets; 12 sets; 18 sets | 0 m |

16 HYROX workouts, 20 strength workouts; stations: SkiErg 7, Sled push 7, Sled pull 7, Burpee broad jump 7, Row 6, Farmer's carry 6, Sandbag lunge 5, Wall balls 5.

## Three gym days, regular running, two half marathons and a squat goal

17 weeks · Men · 3 × 60 min · race on 2027-06-26 (A)

- You run regularly but have few recent gym sessions, so an extra day stays strength.
- 2 weeks have no station day, because of goal lifts or hard runs close by. Another gym day would make room.
- 4 strength workouts have at most two sets of each exercise, to keep you fresh for the race and to recover after it.
- Running and strength share the week as usual.

| Week | Phase | HYROX work | Strength workouts | Running in workouts |
|---|---|---|---|---|
| 1 | General preparation | **HYROX stations** 38 min, 4 rounds: Ski Ergometer 250 m; Sled Push 10 m; Hand-over-Hand Sled Pull 10 m; Burpee Broad Jump 10 m | 12 sets; 12 sets | 0 m |
| 2 | General preparation | **HYROX stations** 38 min, 4 rounds: Rowing machine 250 m; Farmer’s Carry 40 m; Sandbag Walking Lunge 10 m; Wall Ball 10 | 12 sets; 12 sets | 0 m |
| 3 | General preparation | **HYROX stations** 38 min, 4 rounds: Ski Ergometer 250 m; Sled Push 10 m at 91 kg; Hand-over-Hand Sled Pull 10 m at 61 kg; Burpee Broad Jump 10 m | 18 sets; 18 sets | 0 m |
| 4 | General preparation | **HYROX stations** 25 min, 2 rounds: Rowing machine 250 m; Farmer’s Carry 40 m; Sandbag Walking Lunge 10 m at 12 kg; Wall Ball 10 at 3 kg | 18 sets; 18 sets | 0 m |
| 5 | Station and strength | **HYROX runs and stations** 35 min, 3 rounds: Run 400 m; Ski Ergometer 500 m; Sled Push 20 m at 100 kg | 18 sets; 18 sets | 1200 m |
| 6 | Station and strength | **HYROX runs and stations** 35 min, 3 rounds: Run 600 m; Hand-over-Hand Sled Pull 20 m at 67 kg; Burpee Broad Jump 20 m | 18 sets; 18 sets | 1800 m |
| 7 | Station and strength | **HYROX runs and stations** 44 min, 3 rounds: Run 800 m; Rowing machine 500 m; Farmer’s Carry 80 m | 18 sets; 18 sets | 2400 m |
| 8 | Station and strength | **HYROX runs and stations** 35 min, 3 rounds: Run 800 m; Sandbag Walking Lunge 10 m at 13 kg; Wall Ball 10 at 4 kg | 18 sets; 18 sets | 2400 m |
| 9 | Station and strength | **HYROX runs and stations** 59 min, 4 rounds: Run 800 m; Ski Ergometer 750 m; Sled Push 30 m at 109 kg | 18 sets; 18 sets | 3200 m |
| 10 | Station and strength | **Easy station practice** 20 min, 2 rounds: Hand-over-Hand Sled Pull 20 m at 77 kg; Burpee Broad Jump 20 m | 18 sets; 6 sets | 0 m |
| 11 | Race-specific |  | 6 sets; 6 sets; 6 sets | 0 m |
| 12 | Race-specific | **Easy station practice** 24 min, 2 rounds: Rowing machine 500 m; Farmer’s Carry 80 m | 18 sets; 6 sets | 0 m |
| 13 | Race-specific |  | 6 sets; 6 sets; 6 sets | 0 m |
| 14 | Race-specific | **HYROX runs and stations** 30 min, 3 rounds: Run 400 m; Sandbag Walking Lunge 20 m at 16 kg; Wall Ball 15 at 4 kg | 18 sets; 18 sets | 1200 m |
| 15 | Race-specific | **HYROX part simulation** 49 min, in race order: Run 1000 m; Ski Ergometer 1000 m; Run 1000 m; Sled Push 50 m at 127 kg; Run 1000 m; Hand-over-Hand Sled Pull 30 m at 89 kg; Run 1000 m; Burpee Broad Jump 40 m | 18 sets; 18 sets | 4000 m |
| 16 | Taper | **HYROX runs and stations** 31 min, 3 rounds: Run 400 m; Rowing machine 250 m; Farmer’s Carry 40 m | 12 sets; 12 sets | 1200 m |
| 17 | Taper | **Easy station practice** 23 min, 2 rounds: Ski Ergometer 500 m; Wall Ball 15 at 5 kg | 6 sets; 6 sets | 0 m |
| 18 | After the race |  | 12 sets; 12 sets; 18 sets | 0 m |

15 HYROX workouts, 36 strength workouts; stations: SkiErg 6, Sled push 5, Sled pull 5, Burpee broad jump 5, Row 5, Farmer's carry 5, Sandbag lunge 4, Wall balls 5.

