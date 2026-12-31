# Roadmap after 0.40

Reconciled at the end of 0.40 from [campaign 001](../assurance/campaign-001/ROADMAP.md), the owner's
[strength requirements](../assurance/campaign-001/25K-STRENGTH-REQUIREMENTS.md) and the [0.40 brief](BRIEF.md).
It replaces the earlier order in those pages. Nothing after 0.40 starts without the owner's word.

## Recommendation

**One coordinated coaching release, 0.41, then imported gym workouts on their own in 0.42.**

The earlier advice was three coaching releases. That is withdrawn: progression, measurements, equipment,
places, muscles and the length of each day all meet in the same programme settings and the same planner.
Splitting them would change the stored programme and the backup format several times.

Imported gym workouts are the one real exception. They touch health permissions, matching and exports,
not the planner. A mistake there duplicates training or overwrites results, so they deserve their own
upgrade and duplicate tests. They also need a real watch to check.

| Release | Aim | Contents |
| --- | --- | --- |
| **0.41 Advanced coaching** | Plans that develop, for the athlete's own week, places and equipment | Below |
| **0.42 Imported gym workouts, and upkeep** | A workout recorded by a watch can be completed with what was really done | Below; C1-08, C1-09, C1-20, C1-30 |
| **0.43 Exercise Wiki** (done) | Why an exercise helps | Same catalogue, more facts for each exercise; OUT-08, OUT-09 (Android backup button), C1-30 and the artwork of PR #136 |
| **0.44 Dream Route 2.0** (PR #139) | A marathon course over many ordinary runs | O-18 to O-21, OUT-02; [requirements](../dream-route-0.44/RECONCILIATION.md) |
| **Not tied to a release** | Real phones, CI | REL-01, REL-02, [checklist](../assurance/campaign-001/DEVICE_CHECKLIST.md); V-2, V-3, Android walk reuse, Stage 2 |

## 0.41, in order

Each step is a checkpoint in one pull request. The stored form comes first and is proved alone, before
any coaching decision changes. That is what makes one release safe.

| Step | Contents | Finished when |
| --- | --- | --- |
| **1. Stored form** | Places with their equipment; a place, a length and muscle priorities for each day; muscles to spare; optional exercises and "one of these"; targets that combine weight, repetitions, time and distance, such as 15 repetitions in 30 seconds or a 40 m carry with 24 kg | A 0.40 history updates unchanged. A new backup restores. Every old programme gives exactly the plan it gave before |
| **2. Progression** | C1-01, C1-02, C1-03, C1-05: planned change every four to six weeks, the half marathon long run, strength first, a first 5K; training phases with a stated reason; reassessment; timed repetition trials | The 24-week simulations change for a stated reason, and hold when progress is good |
| **3. Bodyweight and bands** | C1-15 weighted and C1-16 bands in plans; assisted pull-ups and dips as their own exercises; belt or vest; band types (long loop, mini-loop, tube) and whether there is something to fix them to. A band's strength is a name, never invented kilograms | A strong athlete with a belt gets weighted work. Buying a band changes the plan. No negative weight anywhere |
| **4. Conditioning** | C1-07; AMRAP, EMOM, circuit, ladder and interval chosen on purpose, also pyramids, "for time", supersets and short finishers; progression inside the chosen format; exchangeable stations; missing exercises from the boards | All six reference boards can be written without compromise. No session repeats for no reason |
| **5. The athlete's week** | Gym, home, park, and own places such as a hotel or travel; place and length for each day; muscles for one workout, for the programme, and different ones on different days; muscles to spare; "I have 25 minutes today" and "only this equipment today", which change that day alone | A week of 20, 35 and 50 minutes with a park Saturday. The aim stays the same in each place, while main lifts, history and bests stay separate for each exercise |
| **6. Screens** | Length in steps of five from 10 minutes, and any custom value; library filters by difficulty and place; aims for mobility, balance and keeping what you have; C1-27, C1-28, C1-33; OUT-01, OUT-02, OUT-03, OUT-06 from the [open list](../assurance/OUTSTANDING.md) | Pictures on both phones; "Coach decides" is still the first choice |
| **7. Validation** | The 28 lengths and 14 athletes as permanent tests; signed update | Release policy |

### Is everything agreed in it?

Compared on 30 December 2026, line by line, with [Checkpoint I](BRIEF.md), the [supplement](../assurance/campaign-001/BRIEF_SUPPLEMENT.md) and [25K](../assurance/campaign-001/25K-STRENGTH-REQUIREMENTS.md). **Yes, after this correction.** The
words marked *added* were in those pages, but not clearly in the table above.

| Agreed | Step |
| --- | --- |
| Running and strength that develop; phases and reassessment; no standstill without a reason | 2. *Phases added* |
| Weight, repetitions, time and distance combined | 1. *Distance added* |
| Weighted and assisted calisthenics | 3 |
| Timed repetition trials | 2 |
| AMRAP, EMOM, circuit, ladder, interval; more variety; progress inside the chosen format | 4 |
| Pyramids, "for time", supersets, finishers, mixed sessions | 4. *Added* |
| Optional exercises, exchangeable stations | 1 and 4 |
| Muscle groups, chosen and preferred, for a workout and a programme | 1 and 5 |
| Different muscles on different days; muscles to spare | 1 and 5. *Added* |
| Equipment kept with each place; gym, home, park | 1 and 5 |
| Hotel and travel; less equipment for one day | 5. *Added* |
| Bands in plans; band types; something to fix them to | 3. *Types and fixing made exact* |
| Different length and place on different days | 1 and 5 |
| 10 to 60 minutes in steps of five, longer, custom | 6 |
| One aim across places; main lifts may differ; history and bests separate for each exercise | 5 |
| Aims for mobility, balance, keeping fitness; filters by difficulty and place | 6. *Added* |

Later on purpose: filters by sport and benefit and the full guide texts (0.43, Exercise Wiki); imported gym workouts (0.42); touching the muscle map to choose, after the list has proved itself.
Not taken over as asked, with reasons in [25K](../assurance/campaign-001/25K-STRENGTH-REQUIREMENTS.md#proposed-design): a row of chips for every five minutes, and repetitions for exercises that have none, such as a plank.

**Not to be split off:** weighted and assisted work from equipment, or equipment from places. They use one model.
**May move to a later release if 0.41 grows too large:** steps 5 and 6, because step 1 already stores what they need.

**Length choice.** All of 10, 15, 20 … 60, longer and custom values can be chosen, by a − / + control in
steps of five beside the present chips. Twelve chips in a row would bury a beginner. Ten and fifteen
minutes are named "short session", because a full warm-up does not fit.

## 0.42, imported gym workouts

What the phones really share, checked on 29 December 2026:

| Fact | Health Connect | Apple Health |
| --- | --- | --- |
| Start, end, kind, source app | Yes | Yes |
| Heart rate during the session, so average, highest and a timeline | Yes, as separate readings that overlap in time | Yes, as separate readings |
| Calories | Yes, as separate records | Yes |
| Exercises, sets, repetitions, weight | There is a place for them: [a segment](https://developer.android.com/reference/kotlin/androidx/health/connect/client/records/ExerciseSegment) can hold an exercise, repetitions, weight and set number. All are optional | No standard type. An app can add its [own notes](https://developer.apple.com/documentation/healthkit/hkworkout) to a workout, which others cannot rely on |

**Samsung Health.** [Samsung's own list](https://developer.samsung.com/health/blog/en/accessing-samsung-health-data-through-health-connect)
of what it shares has the exercise session, calories, distance, heart rate, power, speed and VO2max. It does not
mention sets, repetitions or weights. That is not proof that they are never sent; one real gym workout
from the owner's watch settles it. **Plan for no exercises, and use them only if they arrive.**

Rules for the design:

1. The imported record and the typed results are two linked records. A refresh replaces only the first.
2. Exercises offered by another app are suggestions until the athlete confirms them.
3. One session, one count. Linking an import to a planned or typed workout never adds a second training load.
4. A workout that this app exported is never offered back as an import, and an enriched import is never exported again.
5. Heart rate is shown. It never decides muscle fatigue or recovery from strength work.
6. Missing stays missing: no average heart rate from a few readings.

## Exercise Wiki

Benefits first as structured facts, main and supporting, then the text: technique, mistakes, progressions,
alternatives and use in each sport. Every claim has a source or is marked as coaching custom.
Settings already leads to the catalogue it will extend, so no second library is needed.

## Findings left after 0.40

| Finding | Release |
| --- | --- |
| C1-01, 02, 03, 07, 15, 16, 27, 28, 33 | Done in 0.41, published 30 December 2026 |
| C1-05, a first 5K plan stops short of the time the race takes | Done in 0.42 |
| C1-08 | Done in 0.42 |
| C1-20 | Partly in 0.42 and 0.43; the rest is OUT-09 |
| C1-09 | Moved past 0.42 by the owner, 30 December 2026: a build tool update of its own |
| C1-30 | Done in 0.43 |
| REL-01, REL-02, REL-04 | A real phone. REL-04, GPS also while saving power, is required before any public release |
| REL-03 | Watched at every release |
