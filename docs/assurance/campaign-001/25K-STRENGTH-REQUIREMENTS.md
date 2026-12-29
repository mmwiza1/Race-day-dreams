# 25K. The owner's strength requirements

The [supplementary brief](BRIEF_SUPPLEMENT.md) of 29 December 2026, checked against the published 0.39.0. **Nothing was changed.**

**In short:** more exists than is visible. Mixed measurements, AMRAP, EMOM, muscle choice, a full exercise library and custom lengths are already in the app. The real gaps are in **what the coach chooses**, not in what the
athlete can record: someone with a dip belt gets plain push-ups for 24 weeks, and someone with bands gets a strength programme without a single band exercise. A programme also knows only one length and one set of equipment.

No new engine is needed. Everything below extends the existing one.

## Every requirement

| # | Requirement | State | What is true today |
| --- | --- | --- | --- |
| 2.1 | Exercise list lines up | **Confirmed defect** (C1-13) | [Below](#the-crooked-exercise-list) |
| 2.2 | Logging a past workout is easy | Partially supported | [On the screens](#on-the-screens) |
| 3 | Repetitions, weight and time together | **Already supported** | 431 of 516 exercises can also hold a time. 15 swings, 24 kg and 30 seconds is one set |
| 3 | Repetitions in a timed exercise | Partially supported | Only 16 timed or distance exercises can also count repetitions |
| 3 | Target and result kept apart; a timer never completes anything | **Already supported** | Work ends as "Done", "Not all done" or "Skipped", chosen by the athlete |
| 3 | One target with two measurements, such as "15 in 30 seconds" | New | A target holds one. The result can hold both |
| 3 | Bands and machine settings | Supported but difficult to discover | A free text label, never kilograms |
| 4 | Weighted pull-up, chin-up, dip, press-up, plank | Partially supported | Exercises exist, with their own history and bests. Weighted pull-ups, chin-ups and dips ask for a **belt**; a **vest** owner is never offered them |
| 4 | Assisted pull-ups and dips | **New** | None exist. Searching "assisted pull up" finds nothing |
| 4 | Body weight never mixed into totals | **Already supported** | Body weight is never added to weight lifted; bodyweight and weighted bests never compete |
| 4 | Missing weight is not zero | Partially supported | No weight is stored as "no external load", so "forgot to type it" and "none" look the same. The set shows no kilograms, and earns no weight best |
| 4 | Coach prescribes weighted bodyweight work | **Confirmed defect** (C1-15) | [Below](#equipment-the-coach-forgets) |
| 5 | Dumbbell Squat and Press | **Supported but difficult to discover** (C1-14) | It is the Dumbbell Thruster. The search finds nothing |
| 6 | Exercise Library | **Supported but difficult to discover** | Complete, under Strength, then Exercises. Not in Settings |
| 6 | Guides | Partially supported | Setup, steps, cues, mistakes, breathing, safety, muscles and alternatives: yes. Benefits, sport use, progressions: no |
| 6 | Filters | Partially supported | Muscle, equipment, movement and role: yes. Difficulty, place, sport and benefit: no |
| 7 | Every five minutes from 10 | Partially supported | [Below](#length) |
| 7 | Different time on different days | **New** | A programme has one length |
| 7 | Shorten one planned session | Partially supported | "Do fewer sets" takes one set from each exercise. No target time, and no longer version |
| 8 | Saved places (gym, home, park) | **New** | The last choice is remembered. There are no named places |
| 8 | Equipment list | Partially supported | A programme knows 80 kinds, with vest, belt, parallel bars and skipping rope. **Gym Now offers 23** and leaves those four out |
| 8 | Band types, levels, anchor | Partially supported | The anchor: yes. Loop, mini-loop and tube are all "band" |
| 9 | Muscles for one workout | Partially supported | Six groups, any combination, under "More choices". No single biceps, glutes or calves |
| 9 | Muscles for a programme | **New** | Only general goals |
| 9 | Muscles to avoid | New | Single exercises can be excluded, not a muscle |
| 9 | Choose on the muscle map | New | The map is a picture. It cannot be touched |
| 10 | Supersets, circuits, AMRAP, EMOM, intervals, for time, ladders, finishers | **Already supported** to build, do and record | The coach writes circuits, timed blocks, AMRAP, EMOM and intervals. It writes no ladder and no "for time" |
| 10 | Self-paced or as many as possible | Partially supported | A timed block is self-paced; AMRAP asks for "moderate to challenging". The difference is not explained at the choice |
| 10 | Optional exercise, "one of these" | **New** | Only a whole block can be optional ([25F](25F-REFERENCE_WORKOUTS.md)) |
| 11 | Objectives | Partially supported | Strength, muscle, general, power, running; conditioning adds endurance, aerobic, low impact, climbing. No mobility, balance or "maintain" |
| 12 | The six boards | Partially supported | [25F](25F-REFERENCE_WORKOUTS.md): all six dates are accounted for |
| 13 | Programmes for all these people | Partially supported | [Below](#fourteen-programmes) |

## The crooked exercise list

**Cause.** Each row in the shared exercise list holds a name and a line of detail, but the block of text is not told to fill the row, so the button centres it (`ExercisePicker.kt:86`). Every row is centred by its own width, so no
two start at the same place. The same list during a workout, and the one in the workout builder, have the missing setting and line up.

**Where it shows.** Logging a past workout and choosing the exercise of a strength goal, on **both** platforms, since both use this one component. One setting in one place corrects them all.

The owner's screenshots did not reach this session. The pictures below are from the walks.

**Android 15, published app.** Walks `k-*` and `o-*`, a 26-week history.

| Step | What the pictures show |
| --- | --- |
| Open the form | Two presses of "Log a past workout" (C1-26) |
| Choose exercise, light and dark | **The list is crooked, as reported** (C1-13): Back Squat, Dumbbell Row and Push-Up each start at a different place |
| Largest text | Crooked too. Names are complete; about three fit |
| Keyboard open | It does not cover the search box. On an ordinary phone four results stay visible at normal text and two at the largest. **On a small phone (720 × 1280) only one does.** "Cancel" is behind it; the phone's own back works |
| "squat and press" | **0 matching exercises**, and no hint (C1-14) |
| "Weighted Pull-Up" | Found, with its equipment |
| Settings | No row for the exercise library, as reported |

| Weighted Pull-Up, added weight and reps | Typed with the number keyboard; shown as "10 total" × 6 |
| Add a set, save the exercise | Listed under "Saved exercises", marked "saved to workout draft" |
| Remove a set | In "Set 1 options" |
| Choose the date | Works; days to come are greyed out |
| Finish workout | Offered once an exercise is saved |
| **App closed before finishing** | **Android: lost** if you swipe the app away, although the page says "saved to workout draft" (C1-31). Kept if Android closes the app by itself. Until this is corrected, press Finish workout first; a finished workout can be edited |

**iPhone 17, published version.** The list is crooked in light, dark and at large text. One press opens the form, so C1-26 is Android only. The search box must be tapped before the keyboard appears; on Android it is ready at once. The goal form, Gym now and Settings showed no fault; Settings has no row for the library here either.

## Equipment the coach forgets

**2,268 workouts and 56 programmes** were made with seven sets of equipment, three levels and 28 lengths: [lengths](data/future-lengths.tsv), [muscles](data/future-muscles.tsv), [programmes](data/future-programmes.tsv).

| Finding | Evidence | Effect |
| --- | --- | --- |
| **C1-15, medium.** Weighted bodyweight exercises are never planned | An experienced athlete with bars, belt, vest and plates: 96 sessions in 24 weeks, **none** weighted. Bodyweight squats for 8 to 12 from the first week to the last ([programme](programmes/supplement/04-experienced-weighted-calisthenics.md)) | Too easy to make a strong person stronger |
| **C1-16, medium.** Bands do almost nothing in a strength programme | Athletes 02 and 03 own bands. **No** band exercise in any week. A one-off workout uses the banded row, but only with an anchor. Conditioning does use bands | Buying a band changes nothing |
| **C1-17, low.** A pull-up bar counts as a low bar | 233 park workouts contain an inverted row. Right for a gym rack, wrong for a fixed bar overhead | An exercise that cannot be done |
| Otherwise clean | No other workout or programme asks for equipment the athlete does not have | Good |

Bands deserve better: eight trials found similar strength gains from bands and from ordinary weights ([PMC6383082](https://pmc.ncbi.nlm.nih.gov/articles/PMC6383082)). The trials are few and mostly short.

## Length

Time planned, as a share of time asked for, over all levels and equipment:

| Asked | Strength | Conditioning, coach's choice | AMRAP | EMOM |
| ---: | --- | --- | --- | --- |
| 10 | Refused | Refused | Refused | Refused |
| 15 | Refused | 93–100% | 100% | 100% |
| 20 | 100–110% | 80–100% | 75–95% | 100% |
| 30 | 93–100% | 73–100% | 97–100% | 90–93% |
| 45 | 82–100% | 87–98% | 69–89% | 64–93% |
| 60 | 73–100% | 83–97% | 58–95% | 55–90% |
| 70 | 63–96% | **63–74%** | **51–64%** | **49–76%** |
| 75 | 59–96% | 89–100% | 88–100% | 85–97% |
| 90 | 49–96% | 91–99% | 78–99% | 78–94% |
| 120 | 37–75% | 79–97% | 64–93% | 64–92% |

- The engine already takes **any** whole number of minutes. Gym Now shows only 20, 30, 45, 60, 75 and 90. The programme form has a free field, from 20 to 120.
- **C1-18, low.** Conditioning gets **shorter** when you ask for more: 65 minutes gives 58, 70 minutes gives 52. The number of blocks changes at that point.
- 20-minute strength comes out at 21 or 22 minutes in 19 of 21 cases.
- Strength does not pad long sessions, and says why. That is right.
- **Ten minutes** is possible as one short block without the usual warm-up time. It should be called what it is: a short session, not a full one.

## Fourteen programmes

At 4, 8, 12 and 24 weeks. Each has a [12-week example](programmes/supplement/).

| Athlete | Suits the equipment | Verdict |
| --- | --- | --- |
| 1. Beginner, outdoors, nothing | Yes | Safe and clear. Says that no real pull is possible |
| 2. Beginner, home, bands | Yes | **The same plan as with nothing** (C1-16) |
| 3. Outdoors, bands and bar | Yes | Good balance; bands unused |
| 4. Weighted calisthenics | Yes | **Too easy** (C1-15) |
| 5. Strength, gym | Yes | Good |
| 6. Chosen muscles | Yes | Balanced plan; muscles cannot be chosen |
| 7. Short AMRAP and EMOM | Yes | One conditioning day a week, always a circuit. The style cannot be chosen |
| 8. Different time each day | Yes | Must use the shortest day for all |
| 9. Gym and park in turn | Yes | Must use the poorer equipment for all |
| 10. Strength and running | Yes | Good, and light enough for running |
| 11. Boulderer | Yes | Pulling included; no grip plan |
| 12. HYROX, strength and conditioning | Yes | Good variety: 41 exercises |
| 13. Back after ten weeks off | Yes | **Good:** two lighter weeks, and it says so |
| 14. Less time and equipment | Yes | Sensible; only five exercises |

- Every plan of 4 to 24 weeks changes only **one to four times**. C1-01 is therefore not special to one athlete: it is how the planner works.
- No plan puts hard work for the same muscle on neighbouring days.
- Beginners without weights never get direct work for biceps, triceps, hamstrings or calves. The app does not say so.

Some variation helps, and constant change may hinder ([review of eight studies](https://pubmed.ncbi.nlm.nih.gov/35438660/)). So the answer is a planned change every four to six weeks, not a new workout each time.

## What the research supports

| Question | Evidence | Meaning for the app |
| --- | --- | --- |
| Are short sessions worth it? | Weekly volume matters more than frequency; at least four sets a week for each muscle ([PMC8449772](https://pmc.ncbi.nlm.nih.gov/articles/PMC8449772)). One short session a week helps beginners for about 12 weeks ([Sports Medicine 2024](https://link.springer.com/article/10.1007/s40279-024-02009-0)) | Offer 10 and 15 minutes. Say what a short session is good for |
| Does EMOM differ from AMRAP? | Yes. With the same work, EMOM gave a lower heart rate and less fatigue than AMRAP ([25 people](https://peerj.com/articles/19265), [12 people](https://frontiersin.org/journals/physiology/articles/10.3389/fphys.2024.1358191/full)) | Prefer EMOM for skill, beginners and tired days. Small studies: a preference, not a rule |
| Supersets? | About half the time for similar volume ([PMC8449772](https://pmc.ncbi.nlm.nih.gov/articles/PMC8449772)) | The first tool when time is short |

Search results and abstracts were read, not every full paper. Block lengths, ladders and "one hard day, one easy day" are coaching custom, not proven rules.

## Proposed design

| Area | Proposal | What it touches |
| --- | --- | --- |
| **Places** | "Gym", "Home", "Park": a name and its equipment. Chosen by one chip in Gym Now, and per day in a programme | One new table. No old data changes |
| **Time for each day** | The same day rows hold a place and minutes. One length stays the default | Programme settings. Old programmes keep their one length |
| **Muscles in a programme** | "Coach decides" first; then up to three priorities, and muscles to spare. Extra sets come from the same weekly budget | The existing weekly set budget. No second planner |
| **Finer muscles** | The 23 regions of the muscle map, as a list first. Touching the map comes later, never as the only way | The guides already hold them |
| **Change today's session** | "I have 25 minutes": the same maker shortens it, main lift first. Only that day changes | The existing "change this session" |
| **Assistance** | Its **own exercise** ("Band-Assisted Pull-Up", "Machine-Assisted Pull-Up"), with the setting as text | Catalogue only. **Not** a negative weight: that would corrupt every total and best |
| **Vest or belt** | Both as choices of the same weighted exercise | Catalogue data |
| **Exercise Library in Settings** | One more row beside Training words, opening the **same** page | One link |
| **Benefits** | A short list of adaptations for each exercise, main and supporting, then the Wiki text | Catalogue data with review (O-02, then O-01) |

**Where I disagree with the brief**

1. **Not a row of chips for every five minutes.** Twelve or more chips make the first screen harder for a beginner. Better: the present chips, 10 and 15 added, and a − / + control in steps of five.
2. **Not repetitions for every timed exercise.** A plank has none. Allow it exercise by exercise, where counting makes sense.
3. **Not "difficulty" and "place" as new facts to maintain.** Difficulty already exists as suitability, and a place is only its equipment. Both can be filters without new data.
4. **Benefits before the Wiki.** Text written first would have to be rewritten.

**What must stay true:** one catalogue, one planner, one storage. Recorded sets keep the meaning they were saved with. Unknown stays unknown. Widgets and the calendar show the length of that day. Nothing needs the internet, and exports to Health Connect and Apple Health do not change.

## Order and size

| Step | Contents | Why here | Size | Done when |
| --- | --- | --- | --- | --- |
| **0.40, corrections** | C1-13 list alignment; C1-14 search names; C1-17 low bar; C1-18 length step; library link in Settings; 10 and 15 minutes and the five-minute control in Gym Now; vest, belt, parallel bars and skipping rope in Gym Now | Small, clear, no change to stored data | S each | Pictures on both platforms. The length table never falls as time rises. The owner's phrase finds the thruster |
| **0.41, coaching** | C1-15 weighted bodyweight, C1-16 bands, together with C1-01 (planned change) | One change of the planner's choices, tested once | M | Athletes 2, 3 and 4 above get suitable plans. Everyone else's plan changes only where intended |
| **0.42, places and days** | Places; time and place for each day; shorten today | The owner's most useful new feature. Needs a new table and a backup change | L | A 20, 35 and 50 minute week, park on Saturday. Old programmes, backups and updates unchanged |
| **0.43, muscles and choice** | Muscles for a programme and to spare; optional exercise; "one of these"; assisted variants; missing exercises | Builds on 0.42's day settings | L | All six boards written without a compromise |
| **0.44, Wiki** | Benefits, then text | Research and writing, not risk | L | Every claim has a source or is marked as custom |

**Not all of it belongs in 0.40.** 0.40 should stay a release of corrections. This table fits into the [roadmap for the whole app](ROADMAP.md).

**Risks.** Plans change for people in the middle of a programme: keep the current programme until they ask for a new one. More choices can bury a beginner: "Coach decides" stays the default everywhere. Places need a backup version: an older app will refuse a newer backup, as today.

**Tests needed:** the 28-length matrix and the 14 athletes as permanent tests; migration and backup tests for the new table; the full signed update; pictures at normal and largest text on both platforms.

## Questions for the owner

Answered on 29 December 2026:

1. **Photographs:** received, now in the [library](../REFERENCE_WORKOUTS.md#dates-and-pictures). The screenshots of the exercise list still have not arrived; the same fault is visible in the campaign's own pictures (C1-13).
2. **Spartan Rotation:** a dumbbell lifted across the body, alternating sides, with weight transfer, hip hinge and controlled turn. The technique still has to be checked.
3. **Bird dog row:** on a bench. **Band flutter:** still unknown, and not guessed.
4. **Two places:** keep the aim of the programme, choose exercises that suit each place. The main lifts need not be the same. Records and progress stay separate for each exercise.
