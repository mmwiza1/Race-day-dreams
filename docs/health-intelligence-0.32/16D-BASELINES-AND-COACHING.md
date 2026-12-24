# 0.32 checkpoint 16D — personal baselines and recovery coaching

The app recommends, the athlete decides, the plan adapts. There is no readiness score.

## Baseline policy

| Rule | Value |
|---|---|
| Recent period | Middle value of the last 7 days, at least 4 recorded |
| Usual | Middle value of the 28 days before, at least 14 recorded |
| Usual range | Twice the typical day-to-day difference, and at least 8% (sleep 10%, HRV 15%, activity 25%) |
| Lasting | Outside the range on at least 3 of the 5 newest recorded days, the newest at most 2 days old |
| Source | The one with most days in five weeks. A new source starts its own baseline |
| Too little data | Unknown. Never treated as poor recovery |
| Good readings | Ignored. They never make training harder |

The margins and day counts are this app's own cautious choices, tuned in the simulation below. They are not medical thresholds.

## What can lead to a question

- Two of: short sleep, higher resting heart rate, lower HRV.
- Higher resting heart rate with much more running than usual, or several hard sessions.
- Lower HRV with several hard sessions.
- Short sleep with several hard sessions and recent heavy lower-body work.

Home then asks "How are you feeling?" and shows the readings behind it, why, and how uncertain they are. "Keep as planned"
settles it for 3 days. Checking in uses the existing check-in, whose lighter options can be declined or undone. **The answer
decides, not the readings**, and nothing changes until the athlete chooses. Irregular sleep times are mentioned as
information only. No condition, illness or overtraining is ever named.

## Before and after simulation

15 invented athletes, 200 random four-week histories each. "Days" is the average number of days with a question.
Before is 0.31.1's rule; after is 0.32's.

| Athlete | Before, days | After, days | Asked at least once |
|---|---|---|---|
| No health data | 0.0 | 0.0 | 0 of 200 |
| Ten days of data | 0.0 | 0.0 | 0 of 200 |
| Ordinary variation | 0.0 | 0.0 | 0 of 200 |
| One bad night a week | 0.0 | 0.0 | 0 of 200 |
| Short sleep only | 0.0 | 0.0 | 1 of 200 |
| Short sleep, higher resting heart rate | 0.0 | 6.8 | 200 of 200 |
| Higher resting heart rate, much more running | 0.0 | 3.0 | 200 of 200 |
| Lower variability, hard weeks | 11.1 | 9.1 | 200 of 200 |
| Signals disagree | 0.0 | 0.0 | 1 of 200 |
| Heavy strength, good readings | 0.0 | 0.0 | 0 of 200 |
| Taper, short nights before the race | 0.0 | 5.9 | 200 of 200 |
| Back after two weeks off | 0.0 | 0.0 | 0 of 200 |
| New watch reads higher | 0.0 | 0.0 | 0 of 200 |
| Unreliable watch | 0.0 | 0.0 | 0 of 200 |
| Same signals, says they feel good | 0.0 | 2.8 | 200 of 200 |

The two single chance questions came in 1 of 200 histories; the test allows at most 1%. These are invented athletes: the table
shows that the rule behaves as described, not that it improves anyone's training. The evidence for HRV-guided training is
small, which is why readings only prompt a question.

Repeat it with `RecoverySignalsSimulationTest` in `sharedDomain`.
