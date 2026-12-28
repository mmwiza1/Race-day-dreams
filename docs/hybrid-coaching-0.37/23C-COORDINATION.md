# 0.37, 23C: one shared view of the week

One athlete, one week. 23C extends the parts that already existed: the strength generator, the season planner and the 0.30 coordination notes. There is
no second generator and no fatigue score.

## What the plan now does by itself

These apply when a programme is made. They follow the priority the athlete chose.

| Rule | Unless |
| --- | --- |
| A gym session with demanding leg work is not placed the day before a hard run or the long run | The athlete chose strength first |
| If the only day for a goal lift is before a hard run, that session becomes upper-body work plus the goal lift | A better day exists |
| Someone who runs and lifts gets a single-leg leg exercise each ordinary week, in place of a second two-leg accessory | Equipment, time or exclusions rule it out |
| After a race, running returns in steps for four weeks. No week passes the busiest week before the race | Only one race in the season |
| Between two close races the week stays at 85% of the busiest | |

## What the app only suggests

Nothing here happens until the athlete taps a choice. "Keep" is always there, and a weekly pattern that is kept is not raised again.

| Note | When | The app can do |
| --- | --- | --- |
| Two weeks without a rest day | Training on 14 days in a row, recorded or planned, with three or more demanding days in the next seven | Rest instead of the easy run, or of the lightest gym session |
| Three or more days in a row hard on the legs | Any mix of running, strength and HYROX | Fewer sets, or an easy run |
| Hard legs and a hard run side by side | Planned, or recorded yesterday, whether or not it was planned | Fewer sets, or an easy run |
| Demanding work close to a race, or just after one | As in 0.30, plus the day after a race longer than 10 km | Fewer sets, or rest |
| Climbing beside pulling exercises | As in 0.30 | Fewer sets |
| Seven demanding days in seven | As in 0.30 | Fewer sets, or rest |

An accepted change rewrites one future session, survives a restart, a rebuilt plan and a backup, and can be undone until that day is over. Accepting one
settles that clash. A chosen rest day keeps the rest note quiet for a week. A missing record is never counted as training, and unknown effort is never
counted as hard.

## Storage

Accepted changes used to need a check-in. They can now follow a note, so the database moves to version 26 (one table copied, every row kept) and backups
to version 19. Backups from versions 1 to 18 still restore.

## Before and after

Same invented athletes, made by the production planners (`SeasonAssurance037Test`).

| Athlete | Gym before a hard run | Days in a row of 3+ hard leg days | Goal lift sets | Single-leg sets | Busiest week, km |
| --- | --- | --- | --- | --- | --- |
| Three halves, balanced, 60 min | 19 → 0 | 37 → 0 | 127 → 147 | 14 → 47 | 43.1 → 41.5 |
| Three halves, balanced, 45 min | 19 → 0 | 37 → 0 | 125 → 124 | 4 → 47 | 43.1 → 41.5 |
| Three halves, running first, 60 min | 19 → 0 | 37 → 0 | 108 → 123 | 3 → 46 | 43.1 → 41.5 |
| Three halves, strength first, 60 min | 19 → 19 | 37 → 37 | 127 → 127 | 8 → 49 | 43.1 → 41.5 |
| Squat and bench goals, half | 15 → 0 | 29 → 0 | 266 → 253 | 36 → 62 | 34.0 → 34.0 |

"Gym before a hard run" counts sessions with demanding leg work. Strength first is unchanged on purpose: the athlete chose it, and the notes point out
each clash.

**Weaker or unchanged results.** The season still has only 9 planned rest days, because seven chosen training days fill the week; the app now says so
and offers one, but does not remove a chosen day. The peak week is 41.5 km instead of 43.1 km, because the old peak came straight after the third race.
At 45 minutes the squat goal gets 124 sets instead of 125.

## Generated weeks

These come straight from the planners, unedited, as `SeasonAssurance037Test` writes them. The app shows a few notes at a time, not all at once.

### An ordinary week: half marathon, squat goal and HYROX

Week 7, from 2027-02-15.

| Day | Training | Details |
| --- | --- | --- |
| Monday | Full body 2 (upper emphasis), 59 min | Overhead Press 4 × 6–10; Lat Pulldown 4 × 6–10; Seated Cable Row 2 × 6–10; Bench Press 3 × 6–10; Rear-Delt Fly 2 × 8–12; Hammer Curl 2 × 8–12; Rope Pressdown 2 × 8–12; Dead Bug 2 × 8–12 |
| Tuesday | tempo threshold run, 7.6 km | warm up 1.1 km; run 1.6 km; recovery 2 min; run 1.6 km; recovery 2 min; run 1.6 km; cool down 1.0 km; Threshold: 3 × 1.6 km with 2 min easy jog. Raises the pace you can hold comfortably for longer. Your recent running supports one structured session a week; every other run stays easy. |
| Wednesday | Full body 1, 60 min | Back Squat 4 × 8–10; Bench Press 3 × 6–10; Seated Cable Row 3 × 6–10; Single-Leg RDL 2 × 6–10; Lat Pulldown 2 × 6–10; Overhead Press 2 × 6–10; 45-Degree Back Extension 2 × 8–12 |
| Thursday | easy run, 7.6 km | Build aerobic endurance while keeping effort controlled to leave room for recovery. |
| Friday | Strength and stations, 52 min | Back Squat 3 × 5–7; Ski Ergometer 3 × 500 m; Rowing machine 3 × 500 m; Farmer’s Carry 3 × 80 m |
| Saturday | easy run, 7.6 km | Build aerobic endurance while keeping effort controlled to leave room for recovery. |
| Sunday | long run, 16.0 km | Develop endurance for Half Marathon. Long runs build gradually from your recent longest run (14.0 km): at most about 10% beyond the longest of the last 30 days, and about 38% of the week for 4 running days. |

**Two weeks without a rest day.** You have training every day, and 5 of the next 7 days are demanding. A day off gives your body time to adapt. Easy days help too, but they are not rest.
Offered: Rest instead (Easy run, 2027-02-18); Rest instead (Full body 2 (upper emphasis), 2027-02-15); Do two sessions on one day and leave the other free; Choose fewer training days in your programme; Keep it as planned.

### The same athlete, strength first

Week 1, from 2027-01-04.

| Day | Training | Details |
| --- | --- | --- |
| Monday | Full body 1, 60 min | Back Squat 2 × 8–10; Bench Press 3 × 5–8; Seated Cable Row 2 × 5–8; Single-Leg RDL 2 × 5–8; Lat Pulldown 2 × 5–8; Overhead Press 2 × 5–8; 45-Degree Back Extension 2 × 8–12; Plank 3 × 30 s |
| Tuesday | tempo threshold run, 5.9 km | warm up 1.3 km; run 1.6 km; recovery 2 min; run 1.6 km; cool down 1.0 km; Threshold: 2 × 1.6 km with 2 min easy jog. Raises the pace you can hold comfortably for longer. Your recent running supports one structured session a week; every other run stays easy. |
| Wednesday | HYROX stations, 31 min | Ski Ergometer 3 × 250 m; Sled Push 3 × 10 m; Hand-over-Hand Sled Pull 3 × 10 m; Burpee Broad Jump 3 × 10 m |
| Thursday | easy run, 5.9 km | Build aerobic endurance while keeping effort controlled to leave room for recovery. |
| Friday | Full body 3, 59 min | Back Squat 3 × 5–7; Bench Press 3 × 5–8; Seated Cable Row 3 × 5–8; Hip Thrust 2 × 5–8; Lat Pulldown 2 × 5–8; Overhead Press 2 × 5–8; Side Plank 2 × 30 s |
| Saturday | easy run, 5.9 km | Build aerobic endurance while keeping effort controlled to leave room for recovery. |
| Sunday | long run, 14.4 km | Develop endurance for Half Marathon. Long runs build gradually from your recent longest run (14.0 km): at most about 10% beyond the longest of the last 30 days, and about 38% of the week for 4 running days. |

**3 days in a row are hard on your legs.** Full body 1, Tempo run, HYROX stations. Each is fine alone. An easier day between them helps you do the important ones well.
Offered: Do fewer sets (HYROX stations, 2027-01-06); Swap for an easy run (Tempo run, 2027-01-05); Move one of them to a day after an easy day; Keep it as planned.

**Two weeks without a rest day.** You have training every day, and 5 of the next 7 days are demanding. A day off gives your body time to adapt. Easy days help too, but they are not rest.
Offered: Rest instead (Easy run, 2027-01-07); Do two sessions on one day and leave the other free; Choose fewer training days in your programme; Keep it as planned.

### Between two half marathons, one week apart

Week 19, from 2027-05-10.

| Day | Training | Details |
| --- | --- | --- |
| Monday | Full body 1 (upper emphasis), 27 min | Bench Press 1 × 6–10; Seated Cable Row 1 × 6–10; Lat Pulldown 1 × 6–10; Overhead Press 1 × 6–10; Lateral Raise 1 × 8–12; Dumbbell Curl 1 × 8–12; Triceps Pressdown 1 × 8–12; Plank 1 × 30 s |
| Tuesday | Rest |  |
| Wednesday | Full body 2, 31 min | Romanian Deadlift 1 × 6–10; Overhead Press 1 × 6–10; Lat Pulldown 1 × 6–10; Bulgarian Split Squat 1 × 6–10; Seated Cable Row 1 × 6–10; Bench Press 1 × 6–10; Leg Press 1 × 6–10 |
| Thursday | easy run, 5.2 km | Build aerobic endurance while keeping effort controlled to leave room for recovery. |
| Friday | Full body 3 (upper emphasis), 26 min | Bench Press 1 × 6–10; Seated Cable Row 1 × 6–10; Lat Pulldown 1 × 6–10; Overhead Press 1 × 6–10; Cable Curl 1 × 8–12; Dumbbell Overhead Extension 1 × 8–12; Side Plank 1 × 30 s |
| Saturday | Rest |  |
| Sunday | Race: Main half | Main race |

**Full body 1 (upper emphasis) is the day after First half.** A full day off is a good default after a long race. Tiredness can last longer than soreness.
Offered: Rest instead (Full body 1 (upper emphasis), 2027-05-10); Go for an easy walk instead; Keep it as planned.

**Full body 2 is 4 days before your race.** Heavy leg work can leave your legs sore on race day. Upper-body and light work is fine.
Offered: Rest instead (Full body 2, 2027-05-12); Do the upper-body part only; Use lighter weights; Keep it as planned.

**Full body 3 (upper emphasis) is 2 days before your race.** You will race better if you arrive fresh. Easy movement is fine.
Offered: Rest instead (Full body 3 (upper emphasis), 2027-05-14); Do the upper-body part only; Use lighter weights; Keep it as planned.

### Climbing and strength

Week 1, from 2027-01-04.

| Day | Training | Details |
| --- | --- | --- |
| Monday | Full body 1, 60 min | Back Squat 3 × 4–6; Bench Press 2 × 5–8; Seated Cable Row 2 × 5–8; Hip Thrust 2 × 5–8; Lat Pulldown 2 × 5–8; Plank 2 × 30 s; Overhead Press 2 × 5–8; Single-Leg RDL 2 × 5–8 |
| Tuesday | Climbing |  |
| Wednesday | long run, 7.0 km | Develop endurance for General Fitness / Zone 2. Long runs build gradually from your recent longest run (7.0 km): at most about 10% beyond the longest of the last 30 days, and about 60% of the week for 2 running days. |
| Thursday | Rest |  |
| Friday | Full body 2, 58 min | Romanian Deadlift 2 × 4–6; Overhead Press 2 × 5–8; Lat Pulldown 2 × 5–8; Bulgarian Split Squat 2 × 5–8; Seated Cable Row 2 × 5–8; Dead Bug 2 × 8–12; Bench Press 2 × 5–8; Leg Press 2 × 5–8 |
| Saturday | zone 2 run, 5.0 km | Build aerobic endurance while keeping effort controlled to leave room for recovery. |
| Sunday | Climbing |  |

**Climbing next to a day of pulling exercises.** Both tire your grip, forearms and back. Skin and fingers need easier days too.
Offered: Do fewer sets (Full body 1, 2027-01-04); Leave out or lighten the pulling exercises; Leave a day between them; Keep it as planned.

**Climbing next to a day of pulling exercises.** Both tire your grip, forearms and back. Skin and fingers need easier days too.
Offered: Do fewer sets (Full body 1, 2027-01-11); Leave out or lighten the pulling exercises; Leave a day between them; Keep it as planned.
