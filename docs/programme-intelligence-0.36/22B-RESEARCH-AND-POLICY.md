# 0.36 checkpoint 22B: research and programme policy

This decides how long sessions are, what goes into them and what stops them growing. It was written
before any of it was built. Results against section 9 are reported in 22F.

Every rule carries a class, so nobody mistakes a choice for a finding:

- **D** direct research on the point.
- **R** related research: near the point, or in other people.
- **C** coaching convention.
- **P** product decision.
- **E** cautious engineering assumption.

## 1. In short

- No study gives a best session length. Length is the athlete's choice. The app's job is to use it
  well, and to say plainly when less is better.
- Weekly work per muscle matters more than how it is divided. A few hard sets already work. Extra sets
  help less and less.
- The length asked for is a **limit**. Plans aim for 85–100% of it by the app's own estimate, and never
  plan past it.
- Longer sessions gain missing movements first, then sets up to a level limit, then smaller exercises
  and mobility. Rest is never stretched to fill time.
- When a session is much shorter than asked, the reason names the actual limit that stopped it.

## 2. Sources

"Read" says how much was read for this work. An abstract is not a full review.

### New for 0.36

| Topic | Source | Read | What it found | Limits | Class |
| --- | --- | --- | --- | --- | --- |
| Training with little time | [Iversen 2021](https://pmc.ncbi.nlm.nih.gov/articles/PMC8449772), narrative review | The relevant sections | At least one leg press, one pull and one push. At least 4 weekly sets per muscle at 6–15 repetitions. Volume counts more than frequency. Rest 1–2 min untrained, 2 min or more trained. Exercise-specific warm-up preferred | Mostly untrained or recreational people. Narrative, not pooled | D for minimums, R for the rest |
| Supersets | [Zhang 2025](https://www.ncbi.nlm.nih.gov/pmc/articles/PMC12011898/), 19 studies, 313 people | Parts | About 37% less time with similar volume and gains. Opposing movements pair best; similar ones lose volume | Mostly young trained men. [A 2024 trial](https://pubmed.ncbi.nlm.nih.gov/39072654/) found slightly less maximal strength in some lifts | D |
| Sets in one session | [Remmert, preprint](https://sportrxiv.org/index.php/server/preprint/view/537) | Extracts | Clear diminishing returns: about 2 direct sets a session for strength, about 11 counted sets for size | Not peer reviewed | R |
| Smallest useful dose | [Androulakis-Korakakis 2019](https://pubmed.ncbi.nlm.nih.gov/31797219/) | Abstract | One hard set, 1–3 times a week, still raises strength in trained people, though less than more sets | Few studies, men | D |
| Smallest useful dose | [Fyfe overview 2024](https://pubmed.ncbi.nlm.nih.gov/38509414/); [minimalist review 2024](https://www.ncbi.nlm.nih.gov/pmc/articles/PMC10933173/) | Abstract; extracts | Beginners gain on fewer than 3 sets an exercise for the first 12 weeks | Mixed designs | R |
| Current guideline | [ACSM 2026 update](https://acsm.org/resistance-training-guidelines-update-2026/) | ACSM's summary only | All major muscle groups at least twice a week. About 10 weekly sets a muscle for size, 2–3 sets at about 80% for strength, 30–70% for power | Full paper not read | D, from a summary |
| Repetition speed | [Schoenfeld 2015](https://pubmed.ncbi.nlm.nih.gov/25601394/) | Abstract | Similar growth from 0.5 to 8 seconds a repetition | Growth only | D |
| Order | [Nunes 2021](https://pubmed.ncbi.nlm.nih.gov/32077380/) | Abstract | Strength rises most in what is done first; size does not depend on order | | D |
| Cooldown | [Van Hooren 2018](https://www.ncbi.nlm.nih.gov/pmc/articles/PMC5999142/) | Abstract and conclusions | An active cooldown does little for later performance or soreness | Narrative | D |
| Breaks | [Review 2021](https://www.mdpi.com/2813-0413/1/1/1); [review 2025](https://link.springer.com/article/10.1186/s40798-025-00935-5) | Extracts | Strength largely holds for about 3 weeks | The later review calls the evidence weak | R |

### Reused, already checked

| Topic | Where |
| --- | --- |
| Loads, sets, frequency, rest, lighter weeks, breaks, keeping strength, strength with running | [Strength goals 17A](../strength-goals-0.33/17A-RESEARCH-AND-ARCHITECTURE.md) |
| Circuits, intervals, work limits, easy sessions | [Conditioning 18A](../conditioning-0.34/18A-RESEARCH-AND-POLICY.md) |
| Runs with stations, race practice, taper | [HYROX 19A](../hyrox-0.35/19A-RESEARCH-AND-POLICY.md) |
| Warm-ups | [Preparation research](../workout-preparation-0.26/PREPARATION_RESEARCH.md) |

### Not found

- **NSCA:** no position statement with set numbers that could be opened. Its textbook was not read, so
  nothing here is credited to it.
- **Sticking with training and session length:** no systematic review. Lack of time is a common reason
  people give for not training, which supports useful short sessions but not a particular number.
- **Pulling with no equipment:** no evidence that prone raises or towel rows replace a loaded pull.
  Inverted rows do work the back, and need a secure bar.

## 3. Principles these support

| Principle | Class |
| --- | --- |
| A useful session has a leg movement, a push and a pull | D |
| Count weekly sets per muscle first; spread them over two days when there are two | D |
| Beginners start with few sets. More exercises done well come before more sets | R |
| Main lifts first, and the goal exercise before everything else | D |
| Strength needs heavier sets and longer rest; size tolerates a wide range | D |
| Power stays fast and fresh, so it has few sets whatever time there is | R, C |
| Strength supports running; it does not compete with it. Hard leg work keeps away from hard runs | R, C |
| Opposing movements may be paired to save time, never two that tire the same muscles | D |
| Easing off comes from evidence (races, breaks, effort), not from the calendar alone | R, P |

## 4. Session length

### Three different numbers

| Name | Meaning | Shown as |
| --- | --- | --- |
| Requested | The time the athlete has | "60 minutes" |
| Estimated | What the plan is likely to take | "about 54 min" |
| Recorded | What the workout took | The clock |

An estimate is never shown as a promise, and a plan never repeats the request as if it were the estimate.

### The rules

1. **Choices:** 20, 30, 45, 60, 75 and 90 minutes, or any length the builder already allows, in
   programme creation, Gym Now, conditioning and HYROX. Today Gym Now stops at 75 for strength, for no
   training reason. `P`
2. **Limit:** the estimate never passes the requested length. The brief allows 15% over unless a hard
   limit is set. Treating every request as a hard limit is simpler, and nobody is surprised by an
   overrun. `P`
3. **Target:** 85–100% of the request where a suitable session exists. `P`
4. **Under 85%:** the session gives a specific reason (below).
5. **Longer is not better.** A session stops at its level limit even when time is left. `D` for
   diminishing returns, `P` for the numbers.

### What extra time buys, in order

1. The three basic movements, at the smallest useful dose.
2. The goal exercise, when there is one.
3. The missing patterns: the other leg movement, the other pull and push, trunk.
4. Sets, up to the exercise and session limits. Main lifts first.
5. Smaller exercises that balance the session: single-leg, calves, hips, upper back, arms.
6. Mobility for the joints trained that day, up to 10 minutes from 60 minutes on.
7. An easy cooldown of up to 5 minutes, always optional.

Rest follows the goal and level, never the clock. Easy conditioning is offered as an addition for
general fitness, and never added by itself: not for strength or power goals, nor near a hard run or race.

### When time is short

Work leaves in the opposite order. Then sets drop towards the minimum of two for main lifts, or one in
a race or rebuilding week. Exercises that need little setting up come first at 20 minutes. Pairs of
opposing movements remain something the athlete adds. The generator does not add them, because it would
change how the workout is run and there is no need to yet. `P`

### Reasons a session is shorter

Only the limit that actually stopped the session may be named:

| Limit | What it says |
| --- | --- |
| Session sets | The sets that are enough at this level |
| Weekly sets for a muscle | Which muscle group already has enough this week |
| Equipment or exclusions | Which movement has no suitable exercise, and what would add it |
| Running first | Strength is kept modest to protect running |
| Race, rebuilding or lighter week | Which of them, and that it returns to normal |
| Power | Speed fades, so extra sets are left out |
| Next exercise doesn't fit | How many minutes are left |

A session within its target says nothing. A test must fail if a reason appears without its limit, or a
session under 85% has none.

## 5. How much training

These are product limits (`P`), set inside the research above. They aren't recommendations for any one
person.

| Limit | Beginner | Intermediate | Experienced | Running first |
| --- | --- | --- | --- | --- |
| Working sets, up to 45 min | 16 | 20 | 22 | 14 |
| 60 min | 20 | 24 | 26 | 16 |
| 75 min and over | 20 | 28 | 32 | 18 |
| Sets for one exercise | 3 | 4 | 5 for the main lift, else 4 | 3 |
| Direct sets for one muscle in a session | 6 | 8 | 10 | 6 |
| Direct sets for one muscle in a week | 12 | 16 | 20 | 10 |

- **Weekly floor:** aim for at least 4 direct sets for each major muscle group when two or more
  sessions allow it. When equipment or time prevents it, the plan says which group is short. `D`
- **Exercises:** up to 6 in 30 minutes, 8 in 45, 10 beyond. `P`
- **First weeks:** beginners do two sets an exercise, not one as today, at low effort. One set leaves
  most of the chosen time empty. `R`, `P`
- **Changes between weeks:** sets rise by at most one an exercise from phase to phase. `C`
- **Races, breaks, lighter weeks:** the older generator's tested rules stay as they are, now for every
  programme. Session length is not topped up in these weeks.
- **Rest:** main lifts 2–3 minutes for strength, about 2 for others, 90 seconds for beginners; smaller
  exercises 60–90 seconds. `D` for the range.
- **More frequent training:** the weekly limits apply across all sessions, so a fourth or fifth day
  makes each session smaller.

## 6. Conditioning and HYROX

Both keep their own work rules and gain the same length rules.

| | Rule | Class |
| --- | --- | --- |
| Conditioning work | At most 20, 30 or 40 minutes by level, as now | 18A |
| Conditioning, time left | Strength before it from 75 minutes, then mobility and cooldown. An easy day stays short | P |
| HYROX rounds | May grow towards the same work limits, one step at a time from the last completed level, never past the phase's limit | 19A |
| HYROX, time left | Easy running before or after, only inside that week's running; then mobility | R, P |
| First race | Fewer rounds and stations. A 60-minute request may stay near 40 minutes, and says why | P |
| Taper, easing, race week | Never extended | 19A |

## 7. Estimating time

One model, `ProgrammeTime` through `WorkoutDuration`, plans and displays. The second estimate no longer
plans anything. It stays only if older saved programmes need it to be read.

| Part | Assumption | Class |
| --- | --- | --- |
| Repetition | 3 seconds, or the prescribed tempo | R (0.5–8 s all work) |
| Getting ready for a set | 15 seconds | E |
| One side at a time | Both sides counted | E |
| Holds, timed blocks | Exactly the time prescribed; a block on a clock is that clock | – |
| Preparation | The plan chosen, else 3 minutes at 20, 5 up to 60, 8 beyond | R, P |
| Lighter sets before a loaded main lift | 90 seconds | E |
| Rest | As prescribed, not after the last set | – |
| Next exercise | 60 seconds, 120 for a barbell | E |
| Stations | The race-floor speeds from 19A | R |
| Optional work | Counted, and marked optional | P |

Preparation replaces the warm-up time and lighter sets; it is never added to them. Busy gyms, talking
and queues are not modelled.

### Learning from recorded workouts

Recorded time can show that someone usually takes longer. It is used only this way:

- **Counts:** a finished workout from a plan, not marked partial, with every planned set done, no pause
  over two minutes in total, no later edit, and a length between half and twice its estimate.
- **Enough:** at least five in 90 days. The middle value is used.
- **Effect:** slower only, up to 25%. The plan then holds a little less, and says so. Being faster never
  adds training. `P`
- No model is trained, and nothing leaves the phone.

If the stored record can't prove every condition for a workout, that workout is not counted.

## 8. Pulling, goals and choice

- **Pulling (COACH-06):** a beginner gets a real pull when the equipment has one: cables, machines,
  dumbbells, kettlebells, bands with a secure anchor, or a secure low bar for inverted rows. Without
  any, prone raises may train the upper back, the plan says they are not a row, and names what would
  add one. No doors, tables or towels. `D`, `P`
- **Goal exercise (UX-05):** in the plan whenever equipment and exclusions allow. If not, the preview
  says so at the top with the way to change it.
- **Variety:** main lifts stay for the whole phase so progress can be seen. Smaller exercises may
  change between phases. `C`
- **Equal inputs:** the same athlete, equipment, length and history give the same session in a
  programme, Gym Now and on either phone.

## 9. What must be true to pass

| Measure | Pass |
| --- | --- |
| Estimated over requested | None |
| Under 85% without a specific reason | None |
| Reason that doesn't match its limit | None |
| Request refused though a suitable session exists | None |
| Within 85–100%: intermediate or experienced, full gym, 30–60 min, ordinary weeks | At least 90% |
| Within 85–100%: beginner, full gym, 30–60 min, ordinary weeks | At least 80% |
| Everything else | Reported with worst cases, no target |
| Any limit in section 5 passed | None |
| Goal exercise missing without a visible reason | None |
| Hard leg work the day before a hard run, more often than 0.35.1 | None |
| Same inputs, different result | None |

The two percentages are product targets, not research. If one is missed, the cause is reported. The
limits in section 5 are not raised to reach it.

## 10. Limits

- Set limits by level are judgement inside broad ranges. Most studies are short, and women, older
  adults and trained athletes are under-represented.
- Direct sets ignore part of the work other exercises give a muscle, so real weekly work is higher.
- The time model has not been compared with recordings of real people training.
- The app can't see technique, sleep debt or a crowded gym. The athlete can always change the plan.
