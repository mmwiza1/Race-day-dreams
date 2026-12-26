# Coaching assessment (checkpoint 20E)

Simulated athletes show how the rules behave. They do not show that real people would improve.

## Is the research honest?

Yes, mostly. The policy documents for 0.33, 0.34 and 0.35 label each rule as evidence, adapted evidence, convention, own judgement or not enough evidence.
Sources sit in those documents ([strength](../strength-goals-0.33/17A-RESEARCH-AND-ARCHITECTURE.md), [conditioning](../conditioning-0.34/18A-RESEARCH-AND-POLICY.md), [HYROX](../hyrox-0.35/19A-RESEARCH-AND-POLICY.md)); 140 different links were collected. In this audit:

- The current HYROX rulebooks (Singles, Doubles, Relay, Adaptive) are still at the linked addresses.
- Three MDPI papers opened and match what is claimed. 23 PubMed Central links answered with a robot check in 20E. In 20I all but one were read in full text elsewhere: see the end.
- New searches found nothing that contradicts the policies. A July 2026 review of 11 HYROX studies, not peer reviewed, again names running as the strongest factor
  ([Preprints](https://www.preprints.org/manuscript/202607.1912/v1)); a 2025 study of 11 athletes agrees ([Brandt et al.](https://pmc.ncbi.nlm.nih.gov/articles/PMC11994925/)).
  Neither supports a specific HYROX taper, and the app does not claim one.
- [A study of 5,205 runners](https://pmc.ncbi.nlm.nih.gov/articles/PMC12421110) links injury to a single run over 10% longer than any in the past 30 days. The app limits
  long runs, but no rule compares a run with the longest in 30 days. Worth adding.

## Simulations

| Set | What it covers | Result in this audit |
|---|---|---|
| `AuditSeason035Test` (new) | Three halves in May 2027, HYROX in June, squat goal, three gym days, four runs, sick week, missed sessions; running plans of 4 to 24 weeks | Findings COACH-01 to COACH-04 |
| `StrengthGoal033*` | 480 programme weeks per goal; 13 athletes over 26 weeks: missed work, five weeks away, plateau, loss, illness | 13 tests passed |
| `Conditioning034SimulationTest` | Sessions of different lengths and equipment, repeated over weeks | 10 passed |
| `Hyrox035SimulationTest` | First-timers to experienced, short preparation, limited equipment, other races | 4 passed |
| `SeasonReview030`, `HybridSeason030`, `RunningPolicyMatrix030`, `RecoverySignals`, `StrengthIntelligence028`, `Catalogue0311` | Seasons, running policies by level, health readings that conflict or go missing | 17 passed |

All were run again on 26 December 2026.

## A season with three half marathons and a HYROX

Synthetic assumptions: halves on 9 May (B), 16 May (A) and 30 May (B), HYROX on 26 June (B), plan from 4 January 2027.

**Handled well.** All three halves stay in the plan. Conflicts between close races are explained in plain words with choices. No gym work falls on race days. Gym sets fall from
36 to 18 around races. Hard running stays at one or two sessions a week. The gym plan eases for recovery after the HYROX.

**Needs work.** No day without training for 127 days, without a warning. The highest running week comes less than two weeks before the HYROX. Runs inside workouts stop at 1.2 km.

**Squat 87 to 100 kg for 10.** With steady training the invented athlete gets there on day 175. With three half marathons it is not reached within 26 weeks, because the app holds
16 of the load steps around races. That protection is reasonable. The athlete should see the likely effect on the goal date when the races are added.

## Is strength progression too cautious?

Partly by design. A step needs two sessions at the top of the range at the planned effort, then the smallest real weight step. In steady training that gives 22 steps in 26 weeks.
Without recorded effort it gives 15. A successful lifter is therefore not held back for long; a lifter who does not record effort is. The app should say that recording effort brings faster steps.

## Does a workout fill the time asked for?

No, for 45 minutes and more (COACH-05). Mean planned minutes over a 12-week programme, three days a week ([all values](data/programme-duration.tsv)):

| Equipment, level | Asked 20 | Asked 45 | Asked 60 | Asked 90 |
|---|---|---|---|---|
| Bodyweight, beginner | 20 | 22 | 22 | 22 |
| Full gym, beginner | 19 | 21 | 21 | 21 |
| Full gym, intermediate | 27 | 49 | 49 | 49 |
| Full gym, experienced | 27 | 52 | 55 | 55 |

A short beginner workout can be right. Asking for a time and then not using it, without a word, is not. It is the other side of an earlier finding (PA26-002), when workouts ran over.

## By discipline

- **Running.** The strongest coaching here: levels, taper, several races, return after a break. Weakest at long preparations (COACH-03).
- **Conditioning.** Good variety and honest duration estimates. Equipment changes inside circuits still depend on the athlete's gym.
- **Bouldering.** Good tracking of attempts, sends and projects, and advice when climbing sits beside pulling work. It does **not** coach climbing: no climbing sessions are prescribed.
- **HYROX.** Singles is well covered. Doubles covers rules and the athlete's own preparation only, and the app says so. Relay and adaptive divisions are not supported.
- **Health.** Personal baselines, minimum coverage, and no mixing of heart-rate variability methods. Readings never change a plan by themselves. No medical claims found.

## Coaching maturity

Anchors: 90 excellent and proven in use; 80 very good; 70 good with clear gaps; 60 adequate; 40 weak. Nothing scores 90 or more, because no real athlete has completed a full cycle.
Scores are judgements to the nearest five.

| | Running | Strength | Conditioning | Bouldering | HYROX | Hybrid | Health |
|---|---|---|---|---|---|---|---|
| Research foundation | 80 | 85 | 75 | 60 | 75 | 70 | 80 |
| Personal fit | 80 | 70 | 75 | 45 | 75 | 75 | 75 |
| Programme structure | 75 | 70 | 75 | 30 | 75 | 70 | – |
| Progression | 65 | 75 | 70 | 35 | 65 | 65 | – |
| Adaptation | 75 | 75 | 65 | 45 | 70 | 70 | 70 |
| Recovery | 75 | 80 | 70 | 60 | 75 | 60 | 75 |
| Explained in plain words | 85 | 85 | 75 | 70 | 80 | 80 | 85 |
| Equipment choices | – | 80 | 80 | – | 75 | – | – |
| Works over months (simulated) | 65 | 75 | 70 | 35 | 65 | 60 | – |
| **Mean, to the nearest five** | **75** | **75** | **75** | **50** | **75** | **70** | **75** |

Highest-value improvements: see full rest days across sports, limit running after the last race, let long plans keep building, show the effect of races on a strength goal.

## Checked again in 20I

All athletes, dates and priorities here are invented. The production rules were run; no phone was involved.

### 127 days in a row

Four runs and three gym days fill all seven days, so the athlete's own choices leave no free day. What the 127 days hold ([every day](data/season-hybrid-days.tsv)):

| Kind of day | Days |
| --- | ---: |
| Long, threshold or race-pace run | 35 |
| Strength workout | 37 |
| HYROX gym workout | 18 |
| Easy run | 36 |
| Race | 1 |
| Rest | 0 |

- No day has two sessions, and most weeks have two easy runs, so this is not 127 hard days. After the races, rest days appear.
- The concern is the pattern. In a normal week, Sunday to Wednesday is a long run, squats, a threshold run and HYROX stations: four demanding days in a row, all using the legs.
- Workouts are cut to about 25 minutes around the half marathons. The last full squat workout is five days before the invented HYROX.
- **Conclusion:** a notice is justified, but it should say "four demanding leg days in a row" and "no day off" as facts with a choice to change. It should not call the plan unsafe. COACH-01 stays Medium.

### Workout length

Mean planned minutes with a full gym ([every length, level, goal and equipment](data/duration-every-length.tsv)):

| Asked for | 20 | 30 | 45 | 60 | 75 | 90 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Programme, beginner | 19 | 21 | 21 | 21 | 21 | 21 |
| Gym Now, beginner | 21 | 30 | 44 | 44 | 44 | not offered |
| Programme, intermediate | 27 | 35 | 49 | 49 | 49 | 49 |
| Gym Now, intermediate | 21 | 29 | 44 | 60 | 67 | not offered |
| Programme, experienced | 27 | 36 | 52 | 55 | 55 | 55 |
| Gym Now, experienced | 21 | 29 | 44 | 60 | 75 | not offered |

- **Legitimate limit:** Gym Now stops at 16 sets for a beginner or a running-first athlete, 24 for intermediate and 28 for experienced.
- **Programme maker limit, not a safeguard:** a beginner's programme workout has about 7 sets at any length from 30 minutes up, while Gym Now gives the same beginner 16. A squat goal barely changes the length.
- **Too long at 20 minutes:** intermediate and experienced programme workouts with a full gym take about 27.
- **Missing choice:** an ordinary Gym Now workout has no 90-minute or custom length.
- **Conclusion:** COACH-05 stays High, with stronger evidence.

**Seen in the app too.** With body weight only, 75 minutes asked gave about 33 on both platforms; with a full gym, 45. The page says "(75 requested)" but not why. Practice for HYROX asked for 60 and planned
23 minutes 58 seconds.

### The two programme builders

The same made-up beginner, body weight, 45 minutes, three days, in the published Android app:

| | Older builder | Current builder |
| --- | --- | --- |
| Exercises in a workout | 6 to 7 | 4 |
| Sets of each | 2 to 3 | 1 in the first weeks |
| Time shown | None | About 14 minutes, later 25 |
| Reads the running plan, strength goals, favourites, exclusions | Yes | Yes |
| Reads the HYROX race | No | Yes |
| Offered on iPhone | No | Yes |

One is too full to know its length and the other too short for what was asked. Joining them (ARCH-02) and fixing the length (COACH-05) belong in the same release. Neither fills in the form from recorded training (UX-11).

### Research

27 of the 28 linked PubMed Central papers were opened and read in full text, through an open copy of the same articles. Nothing in them contradicts the app's policies. One could not be found there:
PMC9362893, on climbing recovery, which supports only a note that is already labelled as weak evidence.
