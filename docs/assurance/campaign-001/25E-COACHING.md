# 25E. Coaching

**In short:** the plans are careful, consistent and honest about their limits. Nothing unsafe was found. The main weakness is **sameness**: once a plan reaches its ceiling, both running and gym
stop developing for months.

Every athlete, date, race and training history here is invented. The app's real planners made the plans on a computer. That shows how the rules behave, **not** that anyone would improve.

## What was run

- **20 athletes**, 4 to 52 weeks: [totals](data/seasons.tsv), [week by week](data/season-weeks.tsv), [sets for each muscle](data/season-muscles.tsv) and [every day of every plan](programmes/).
- **618 single gym sessions** from both workout makers: 3 sets of equipment, 3 levels, 20 to 90 minutes, and six weeks of repeats: [list](data/generated-sessions.tsv).
- Tests: `Campaign001SeasonTest`, `Campaign001SessionsTest`. They give the same result each time.

## The owner's scenario

Assumed: half marathons on 2, 16 (the main one) and 30 May 2027, a goal of 1:59:59, four runs, gym on Monday, Wednesday and Friday, 30 km a week at the start, squat 87 kg × 10 now and 100 kg × 10 later.
Only the two squat figures, the three gym days, the time available and "three halves in May" come from the owner.

| Version | Peak week | Longest run | Rest days in 26 weeks | Most days in a row | Gym minutes | Hard leg day just before a hard run |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Running first, 60 min | 40 km | 16 km | 24 | 120 | 45 | 0 |
| Balanced, 60 min | 40 km | 16 km | 24 | 120 | 53 | 0 |
| Balanced, 45 min | 40 km | 16 km | 24 | 120 | 40 | 0 |
| Strength first, 60 min | 40 km | 16 km | 24 | 120 | 53 | **16** |
| Balanced, **three** runs | 39 km | 17.6 km | **43** | **6** | 53 | 0 |
| Balanced, plus HYROX on 3 July | 40 km | 16 km | 5 | 120 | 47 | 0 |

An ordinary week, balanced, 60 minutes (week 1):

| Day | Plan |
| --- | --- |
| Monday | Full body, upper-body emphasis, 60 min, 22 sets |
| Tuesday | Threshold run, 5.6 km |
| Wednesday | Full body, 59 min, 19 sets, back squat 3 × 8–10 |
| Thursday | Easy run, 5.6 km |
| Friday | Full body, 59 min, 17 sets, back squat 3 × 5–7 |
| Saturday | Easy run, 5.6 km |
| Sunday | Long run, 13.2 km |

Race weeks, the weeks between the three races and the weeks after them are in [the full plan](programmes/scenario-balanced-60.md).

**What works**

- Gym work falls to about 21 light sets a week from the first race to the week after the last. Demanding leg work stops two days before each race.
- Between the races every run is easy. The app does not try to build fitness in two weeks.
- Four runs and three gym days fill the week, so there is no rest day. The app **says so each week** and does not forbid it. With three runs the same athlete never goes more than six days without rest.
- 0.38's change works: one note at a time, and the important ones (race close, day after a race) are still shown.

**What does not**

| Finding | What happens | Why it matters |
| --- | --- | --- |
| **C1-01** | The gym plan is the same in weeks 3 to 16: same exercises, sets and repetition ranges | Fourteen weeks without a planned change. Only the weight can rise |
| **C1-02** | The long run reaches 16 km in week 5 and stays there until the race, eleven weeks later | Longer long runs go with faster half marathons in one study of runners ([PMC7496388](https://pmc.ncbi.nlm.nih.gov/articles/PMC7496388)); that is a link, not proof |
| **C1-03** | "Strength first" gives the **same** weekly squat sets (7) and hard leg sets (10) as "balanced", but puts a hard leg day before a hard run 16 times | The athlete pays for the choice and gains nothing measurable |
| **C1-04** | After the last race the running plan ends. From week 22 the week has **no running** until the athlete makes a new plan | A runner stops running because of a missing screen, not a decision |

The app does not promise 100 kg × 10, or a time under two hours, and neither does this report.

## The questions left over from 0.35 and 0.37

| Question | Answer now |
| --- | --- |
| Does HYROX running start again from the beginning after the last half marathon? | **No longer.** After the race weeks: 24, 31, 39 and 34 km, then the HYROX week |
| Long stretches without rest | Still possible when the athlete chooses seven training days. The app says it plainly. Accepted as the athlete's choice |
| Strength first clashes with hard runs | **Still there** (C1-03) |
| Too many repeated notes | **Better.** The same note still returns in up to 20 weeks, once a week |

## Other athletes

| Athlete | Judgement |
| --- | --- |
| Complete beginner, first 5K, 8 weeks | Gentle: two sessions a week, 15 minutes growing to 24. **C1-05:** many first-timers need 35 to 45 minutes for 5 km, so the race would be far longer than any session before it |
| 5K, 10K and half marathon | Sensible easy and hard balance, easier weeks and taper. The long run also stops growing for the last 8 to 12 weeks |
| Marathon, first time, 24 weeks | Longest run 24.8 km. Careful for someone who starts at 25 km a week. The app should say what that means for the last 17 km |
| Marathon, experienced, 52 weeks | 86 km a week, longest run 32 km. Nothing over 24 km in the first half of the year, because a half marathon comes first |
| Muscle, experienced, 90 minutes, five days | 72 minutes on average, 26 sets, at most 32. Balanced, but the sessions with 28 or more sets are long. It is the athlete who asked for 90 minutes |
| Muscle, beginner, body weight, 30 minutes | 28 minutes, 11 sets, 9 exercises in all: suitable, with little variety |
| Strength, 26 weeks | Main lift three times a week, 12 exercises in all, same plan throughout (C1-01) |
| Climber with two gym days | The app warns when climbing sits next to pulling work, but does not move anything. It still plans **no climbing training** |
| HYROX Singles and Doubles | Good station cover. When no day is free for a part simulation, it says so and explains what to do. At most 3.2 km of running inside one session, against 8 km in the race |
| Ill for a week | The week is reduced and rebuilt over three weeks. The taper is unchanged |

## Single sessions

| Asked for | 20 | 30 | 45 | 60 | 75 | 90 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Gym Now, intermediate | 21 | 30 | 44 | 60 | 72 | 84 |
| Conditioning, coach's choice, intermediate | 20 | 23 | 40 | 58 | 69 | 88 |
| Conditioning, a chosen block pattern, intermediate | 15–19 | 22–30 | 40–44 | 43–50 | 45–52 | 45–52 |

Minutes planned, full gym. 201 of 618 sessions stay below 85% of the time asked for. **Every one of them says why.** So the old finding about unexplained short sessions stays closed.

- **C1-06.** Asking for 75 or 90 minutes with a block pattern gives about 50. The reason is shown only after the athlete has chosen.
- **C1-07.** Six weeks of coach-made conditioning is three sessions in turn. In circuits the repetitions rise on the third visit to a session.
  In **timed blocks the exercises, repetitions and minutes stay the same**. The app only advises "a slightly heavier weight" from the third visit, and sets no number of rounds to beat.

## Research

Labels: **F** read in full in this or an earlier campaign, **A** abstract or official summary only, **G** professional guidance, **C** convention, **J** our own judgement.

| Topic | Source | Label | What it means for the app |
| --- | --- | --- | --- |
| Strength and muscle, healthy adults | [ACSM 2026 update](https://acsm.org/resistance-training-guidelines-update-2026/), based on 137 reviews | G, A | About 80% of the maximum and 2 to 3 sets for strength, about 10 weekly sets for each muscle for size. The app's plans agree. It adds that complex planning over time did not reliably matter |
| Easier gym weeks | [Coleman 2024](https://pmc.ncbi.nlm.nih.gov/articles/PMC10809978/) | A | A full week off lowered strength gains slightly. **There is no good evidence that a planned easy week is needed**, so C1-01 is about variety and progress, not safety |
| More sets | [Pelland, preprint](https://sportrxiv.org/index.php/server/preprint/view/460) | A | More weekly sets help strength less and less |
| Changing exercises | [Review, 2022](https://pubmed.ncbi.nlm.nih.gov/35438660/), [Baz-Valle 2019](https://pubmed.ncbi.nlm.nih.gov/31881066/) | A | Similar strength and size. Motivation was better with variety in one small study. Too frequent change may hinder |
| Strength with running | [Schumann 2022](https://link.springer.com/article/10.1007/s40279-021-01587-7), [Huiberts 2024](https://link.springer.com/article/10.1007/s40279-023-01943-9) | A | Little loss of strength. Greater when both are done in the same session. The app keeps them on separate days |
| Longest run | [Frandsen 2025](https://pmc.ncbi.nlm.nih.gov/articles/PMC12421110) | F | More injuries after a run over 10% longer than any in 30 days. The app keeps to it |
| Finger training | [Review of 11 studies](https://pmc.ncbi.nlm.nih.gov/articles/PMC9806751) | A | Stronger fingers, less certain climbing. Supports not prescribing it yet |
| HYROX rules 2026/27 | Official rulebooks, checked 26 December 2026 | F | No change needed. [Later articles](https://hybridfitnessmedia.com/2026/06/24/hyrox-competition-standards-2026-27-season/) report that an unfinished station disqualifies; **check this wording before the next HYROX change** |
| A set number of rest days for everyone | None found | J | So this campaign does not ask for one |

The sources for each rule remain in the policy papers for [0.33](../../strength-goals-0.33/17A-RESEARCH-AND-ARCHITECTURE.md), [0.34](../../conditioning-0.34/18A-RESEARCH-AND-POLICY.md),
[0.35](../../hyrox-0.35/19A-RESEARCH-AND-POLICY.md), [0.36](../../programme-intelligence-0.36/22B-RESEARCH-AND-POLICY.md) and [0.37](../../hybrid-coaching-0.37/23B-RESEARCH-AND-POLICY.md). Nothing found now contradicts them.

## Limits

No real athlete, no phone and no injury data. Mobility and stability were judged from the routines and the trunk work in each plan; no study was run on them. Health readings were not simulated again: the 0.39 tests cover the same code.
