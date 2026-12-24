# 0.33 17F: simulations and validation

Invented athletes, run by the app's own engine. They show how the rules behave. They do not show what real people would achieve.

## Weeks of training

`StrengthGoal033SimulationTest`: 12 goal choices, 3 experience levels, 2 priorities, 5 equipment sets, 1 to 4 days, 20 to 60 minutes
(5,760 weeks). The published 0.32 engine was run over the same 480 weeks without a goal.

| Goal | Weeks | Not generated | Goal exercise a week, without goal | with goal | Movements | Sets | Share of time | Over time | Unsuitable |
|---|---|---|---|---|---|---|---|---|---|
| none | 480 | 0 | - | - | 7.2 | 30.8 | 90% | 0 | 192 |
| squat 100x10 | 480 | 0 | 0.58 | 1.75 (planned in 96) | 7.0 | 30.5 | 91% | 0 | 248 |
| deadlift 140x1 | 480 | 0 | 0.00 | 1.75 (planned in 96) | 6.7 | 27.9 | 93% | 0 | 240 |
| goblet 32x12 | 480 | 0 | 1.04 | 1.75 (planned in 384) | 7.0 | 30.1 | 91% | 0 | 186 |
| pull-up 10 | 480 | 0 | 1.00 | 1.88 (planned in 192) | 7.1 | 30.7 | 90% | 0 | 248 |
| push-up 30 | 480 | 0 | 0.85 | 1.87 (planned in 480) | 7.0 | 31.1 | 88% | 0 | 184 |
| plank 180s | 480 | 0 | 0.80 | 1.81 (planned in 480) | 7.1 | 30.6 | 89% | 0 | 184 |
| muscle chest triceps | 480 | 0 | - | - | 6.9 | 30.5 | 92% | 0 | 192 |
| muscle hamstrings calves | 480 | 0 | - | - | 7.3 | 29.9 | 93% | 0 | 192 |
| running | 480 | 0 | - | - | 7.3 | 30.3 | 91% | 0 | 192 |
| climbing | 480 | 0 | - | - | 7.1 | 30.7 | 90% | 0 | 192 |
| maintenance | 480 | 0 | - | - | 7.3 | 26.9 | 84% | 0 | 192 |

- "Planned in" counts the weeks whose equipment and time allow the exercise; elsewhere the app says it cannot be planned.
- "Unsuitable" counts exercises above the athlete's level. For squat, deadlift and pull-up goals the rise is the athlete's own choice.
- Without a goal, 86 of 480 weeks differ from 0.32, all for beginners with dumbbells, kettlebells or mixed home equipment.
  Exercises above a beginner's level fell from 358 to 192. The rest are in kits with no easier choice for that movement.
- No session passed the time asked for, in either version. Time used stayed at 90%.

## Twenty-six weeks

`StrengthGoal033JourneyTest`: 3 goals and 13 situations, following every suggestion, under three sets of rules. Full results are in
`journeys.tsv`; the middle set is the new programme read by the old progression rules.

| Squat 87 kg x 10, target 100 kg x 10 | 0.32: steps up, of which while recovering, racing or returning | 0.33 | Target reached, 0.32 / 0.33 (day) |
|---|---|---|---|
| steady training | 22, 0 | 22, 0 | 135 / 175 |
| three half marathons in May | 21, 5 | 16, 0 | 175 / - |
| taper for one race | 22, 2 | 18, 0 | 135 / - |
| every third workout missed | 14, 0 | 14, 0 | - / - |
| five weeks away | 17, 1 | 16, 0 | 177 / - |
| effort never recorded | 12, 0 | 15, 0 | 79 / 168 |
| no further gains | 20, 0 | 18, 0 | - / - |
| losing strength | 19, 0 | 16, 0 | - / - |
| heavy legs for ten weeks | 22, 8 | 12, 0 | 154 / - |
| unwell for a week | 21, 0 | 21, 0 | 140 / 168 |
| health readings differ | 22, 0 | 22, 0 | 135 / 175 |
| leg press instead from week 12 | 10, 0 | 9, 0 | - / - |
| goal paused after week 10 | 22, 0 | 22, 0 | 135 / 175 |

- 0.33 never suggested a step up during a race period, recovery or a return, in any journey. 0.32 did, up to eight times.
- 0.33 is not faster at reaching the exact target here. It practises the target count once a week and a heavier, shorter set on the
  other day, so weights rise further on the heavy day and the target count comes later. We make no claim that it is quicker.
- Leg press sets far above the target weight never completed a squat goal. Every completion matched a real recorded set.
- Someone whose strength does not change still moves up and down one step; that is the existing 0.28 rule, not a goal rule.
- When effort is not recorded, light goblet squat goals led to many sets close to the limit (27 of 52 workouts). 0.32 shows the
  same pattern for squat and bench press (35 and 44). Recording effort prevents it; the app says so.

## Corrections made because of these runs

1. A main goal's two days have different counts. The old rule compared each with the other and kept advising a lighter weight.
   Progression now sets the other day aside for goal exercises, unless that workout was too hard.
2. Without recorded effort, fewer repetitions at the same weight could be either day or a miss, so the app keeps the weight.
3. The two ranges no longer overlap (for 8 repetitions: 6 to 8 and 4 to 5). Targets under 8 use one range on both days.
4. If a session already contains the goal exercise, it follows the building range, not a third one.
5. A paused or finished goal keeps this reading for the length of its programme.

## Required regressions

| Requirement | Where |
|---|---|
| No active goal keeps existing behaviour | `StrengthGoalPolicy033Test`, `StrengthGoal033JourneyTest`, and the 0.32 comparison above |
| A recorded set completes a goal; an estimate, other equipment or drop-set stages do not | `StrengthGoal033Test`, `StrengthGoalCoaching033Test`, journeys |
| Missing effort and missed sessions add no uncontrolled work | `StrengthGoalCoaching033Test`, journeys |
| Races, check-ins and health readings only hold or caution | `StrengthGoalCoaching033Test`, journeys |
| Changes keep history; goals survive restart and backup | `StrengthGoal033Test`, storage tests, `StrengthGoals033Test` |
| Gym Now and manual logging still work | existing suites and `StrengthGoalCoaching033Test` |
