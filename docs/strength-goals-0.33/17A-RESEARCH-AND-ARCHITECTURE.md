# 0.33 checkpoint 17A: research, audit and architecture

Baseline: `main` at `8433cc65c`, published app 0.32.0-test1 / 48. No app code changed in this checkpoint.

## How the research was read

Sources were found by web search on 24 December 2026. **Only abstracts, publisher summaries and search extracts were read, not
full papers.** The rules below therefore use directions and broad ranges, never a paper's exact effect size. "Evidence" means
published research; "convention" means common coaching practice; "our choice" means a product decision with no direct proof.

| Topic | Source | What it supports | Limits | What the app does |
| --- | --- | --- | --- | --- |
| Overall prescription | [ACSM position stand, 2026](https://acsm.org/resistance-training-guidelines-update-2026/), 137 reviews | Regular training matters most. Failure, equipment type and complex periodisation did not consistently matter for the average adult | Read through ACSM's own summary | No forced failure, simple phases, any equipment |
| Load, sets, frequency | [Currier et al., 2023](https://pmc.ncbi.nlm.nih.gov/articles/PMC10579494/), network meta-analysis | Every prescription beat none. Heavier loads ranked best for strength; several sets ranked best for size | Healthy adults, mostly short studies | Heavier, lower-rep work for maximum strength only |
| Repetition ranges | [Schoenfeld et al., 2021](https://www.mdpi.com/2075-4663/9/2/32), review | Muscle grows across a wide range of loads; one-rep strength favours heavy loads | Narrative review | Hypertrophy is never shown as one "correct" range |
| Specificity | [Swinton et al., 2024](https://pmc.ncbi.nlm.nih.gov/articles/PMC11239729/), meta-analysis | Gains are largest on the kind of test trained | Few exercises studied | The target exercise stays in the programme |
| Weekly frequency | [Grgic et al., 2018](https://pubmed.ncbi.nlm.nih.gov/29470825/); [Ralston et al., 2018](https://pmc.ncbi.nlm.nih.gov/articles/PMC6081873/) | Frequency has little effect once volume is equal | Mixed populations | Two exposures a week when there is room, one when there is not |
| Weekly volume | [Pelland et al., 2024 preprint](https://sportrxiv.org/index.php/server/preprint/view/460) | More sets help with diminishing returns | Preprint; published version not confirmed | Session limits stay. Volume is never added automatically |
| Effort | [Robinson et al., 2024](https://pubmed.ncbi.nlm.nih.gov/38393985/), meta-regression | Strength is similar across a wide range of reps in reserve; size favours sets nearer failure | Reps in reserve were estimated | Strength work leaves reps in reserve; hypertrophy may go slightly closer |
| Autoregulation | [Hickmott et al., 2022](https://pmc.ncbi.nlm.nih.gov/articles/PMC8762534/), meta-analysis | Adjusting load by effort works about as well as fixed loads | Trained adults | Recorded effort guides progression, and is optional |
| Load or rep progression | [Plotkin et al., 2022](https://peerj.com/articles/14142), trial, 43 people, 8 weeks | Both work | Small, short, trained to failure | Repetitions first, then the next real weight |
| Rest | [Singer et al., 2024](https://pmc.ncbi.nlm.nih.gov/articles/PMC11349676/), meta-analysis | Over 60 seconds slightly better for size; little more beyond 90 | Nine studies | 90 seconds for size; longer for heavy work (convention) |
| Reduced load weeks | [Bell et al., 2023](https://pmc.ncbi.nlm.nih.gov/articles/PMC10511399/), coach consensus; [Coleman et al., 2024](https://peerj.com/articles/16777), trial, 39 people | Coaches agree lighter periods are useful; one trial found a full week off slightly reduced strength gains | Consensus is not proof | Lighter weeks need a reason, and are lighter rather than empty |
| Breaks | [Halonen et al., 2024](https://pubmed.ncbi.nlm.nih.gov/39364857/), trial | After 10 weeks off, earlier strength returned in about 5 weeks | Untrained adults | Old results are kept as history, not used as today's load |
| Maintenance | [Spiering et al., 2021](https://pubmed.ncbi.nlm.nih.gov/33629972/), review | Strength can be held for weeks on about one session a week if load is kept | Says athlete data is insufficient | Key running periods reduce sets before load |
| Running and strength together | [Schumann et al., 2022](https://pubmed.ncbi.nlm.nih.gov/34757594/), meta-analysis | Combining them did not reduce strength or size; explosive strength may suffer in the same session | [Lundberg et al., 2022](https://link.springer.com/article/10.1007/s40279-022-01688-x) found a small effect on fibre size | Both goals are allowed. The conflict managed is tiredness and time |
| Strength for runners | [Llanos-Lagos et al., 2024](https://pmc.ncbi.nlm.nih.gov/articles/PMC11052887/) and [performance review](https://pmc.ncbi.nlm.nih.gov/articles/PMC11258194/) | Heavier strength work can improve running economy and performance | Certainty very low to moderate | Running support keeps some heavier leg work; no time gain is promised |
| Strength for climbers | [Stien et al., 2022](https://pmc.ncbi.nlm.nih.gov/articles/PMC9806751/); [Saeterbakken et al., 2024](https://pmc.ncbi.nlm.nih.gov/articles/PMC10798940/) | Climbing-specific strength work can help, mostly lower and intermediate climbers | Few small studies; finger training alone unclear | Pulling, trunk and shoulder balance. No finger-loading programme |
| Holds | [Oranchuk et al., 2019](https://pubmed.ncbi.nlm.nih.gov/30580468/), review | Holds build strength near the position trained | Few studies, no agreed prescription | Train the target hold; add seconds in small steps (our choice) |
| Bodyweight | [Kotarsky et al., 2018](https://pubmed.ncbi.nlm.nih.gov/29466268/), trial, 23 people, 4 weeks | Harder push-up versions improved pressing strength | Very small and short | Repetitions, then a harder version. Pull-ups: convention only |
| Endurance | [ACSM position stand, 2009](https://pubmed.ncbi.nlm.nih.gov/19204579/) | Lighter loads, more than 15 reps, shorter rest | Older | Higher repetitions, 60 seconds of rest |
| Estimated one-rep max | [Reynolds et al., 2006](https://www.unm.edu/~rrobergs/478RMStrengthPrediction.pdf); [Mayhew et al., 2008](https://pubmed.ncbi.nlm.nih.gov/18714230/) | Estimates are better from 10 reps or fewer | Varies by exercise | The existing 2 to 10 rep estimate stays, and never completes a goal |

No NSCA position statement was found that sets these numbers. The NSCA material found
([load setting](https://www.nsca.com/education/articles/nsca-coach/using-intensity-based-on-sets-and-repetitions-over-50-years-of-experience-a-brief-overview-of-load-setting-and-programming-strategy/))
agrees that heavier loads mean fewer repetitions. The NSCA textbook was not available and is not cited as if it were.

## What the app has today

| Part | State | Decision |
| --- | --- | --- |
| Comparable sets, `StrengthSetFacts` | One authority for warm-ups, drop sets, per-dumbbell weight, sides and configuration | Goals read sets only through it |
| Personal bests, `StrengthRecords` | One engine; estimates labelled | Goals reuse it |
| Progression, `StrengthProgressionAdvisor` and `StrengthTargetProgression` | One evidence rule, real equipment steps; no plateau, interruption or goal awareness | Extend it |
| Programme generation | **Two builders are in use**: `StrengthProgrammeGenerator` (dated programmes, both platforms) and `GymProgrammeGenerator` (six-week block on Android, and Gym Now) | One goal policy used by both. Not merged now: saved programmes depend on each |
| Style of training, `GymProgramme.Goal` | Five styles. No target, date, priority or history | Kept as the style a goal selects, so saved programmes stay readable |
| Race season, hybrid advice, check-ins, health signals | Each gives advice the athlete can refuse | Goals read them and add no new score |
| Goal storage | None for strength | New tables, schema 23, backup format 16 |

### Rules that disagree today

The two builders use different repetition ranges, rest and set counts for the same style (for example strength main lifts: 4 to 6
reps in both, but 180 against 150 seconds of rest). With a goal, both take the prescription from the same policy. Without one,
both keep today's behaviour.

## Why beginners got harder exercises

All 170 cases in the 0.31.1 simulation are beginners without a full gym. Three movements explain every one:

| Cause | Cases | Finding | Change in 17C |
| --- | ---: | --- | --- |
| Overhead press | 86 | Every beginner-rated one needs an adjustable bench, a machine or a landmine | Use a suitable horizontal press instead |
| Row without a bench | 70 | **No beginner-rated row exists** for dumbbells or one kettlebell alone | Keep the row and the note. Removing it would leave no pulling |
| Single-leg hinge as an extra | 14 | An optional extra should not be above the athlete's level | Leave it out |

No rating is changed, and nothing is relabelled as easier than it is.

## Why sessions were shorter than asked

226 of 1,080 sessions filled under 75% of the time. 201 of them are beginner or running-first sessions, nearly all 60 or 75 minutes,
stopping at the deliberate 16-set limit or at three sets an exercise. The rest have few exercises to choose from (bands or
bodyweight). The limits protect the athlete and stay. The app already explains the shorter session, and it will not be padded.

## Architecture

```
StrengthGoal (type, target, priority, status, history)
   ├─ StrengthGoalEvidence     comparable sets, from StrengthSetFacts and StrengthRecords
   ├─ StrengthGoalFeasibility  what the history supports, in words
   ├─ StrengthGoalPolicy       exercises, sets, reps, effort, rest ── both existing builders and Gym Now
   ├─ StrengthGoalCoaching     progression, plateau, races, climbing, recovery
   └─ StrengthGoalReport       figures for the screens
```

1. **One goal model** for every type, in shared code. Android and iPhone hold no goal arithmetic.
2. **A target is one combined set**: 100 kg for 10 needs one real set of at least 100 kg and at least 10 repetitions.
3. **Only the same exercise, weight meaning, side counting and configuration compare.** The catalogue has **no** assisted
   pull-up or dip (none of its 516 exercises is one), so assistance can only appear as a band or machine setting written on a
   set, or as a custom exercise. A bodyweight goal therefore ignores any set with a setting, and custom exercises stay separate.
4. **Achievement comes only from a recorded working set** performed after the goal was created. Something already done is shown
   when the goal is set, not celebrated later.
5. **No probability, percentage or predicted date.** Feasibility is one of six named states with its reasons.
6. **With no active goal the builders behave as before,** apart from the beginner correction above.
7. **The athlete decides.** Goals, dates, priorities and programmes change only when the athlete accepts.
8. **Backups** hold goals, their history and links to workouts by identity. No imported health reading is copied into a goal.
9. **Room for 0.34 and 0.35:** a target names its measurement, so another kind can be added. Nothing for circuits or HYROX is built.

## Risks

- Two builders remain. Sharing the policy stops goals drifting apart, but merging the builders is debt for a later release.
- Most limits (sets, seconds added, weeks without progress) are our choices. They are named as such in code and in the app.
