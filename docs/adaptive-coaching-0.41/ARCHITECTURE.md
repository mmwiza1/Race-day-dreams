# Architecture and plan for 0.41

**One planner, one stored programme, one workout form, one clock.** Everything below extends what exists.

## What holds each thing

| The brief asks for one home for | Home | Change |
| --- | --- | --- |
| Objectives | `StrengthGoals`, `SeasonRaces`, `StrengthProgramme.Settings.goal` | More aims |
| Phases | `StrengthProgramme.Block` | Shorter blocks, each with a reason |
| Planned sessions, prescriptions | `StrengthProgramme.Workout` → `GymWorkoutDefinition` | Optional fields on slot and target |
| Places and equipment | **New** `TrainingPlaces` | One table |
| The athlete's week | `StrengthProgramme.Settings` | **New** optional choice for each day |
| Blocks | `WorkoutStructure` | Set limit, optional exercise, one of these |
| Progression | `StrengthTargetProgression`, `ConditioningCoach.progressed` | New inputs, same place |
| Done | `StrengthSession` | Optional assistance and band |
| Accepted changes | Programme revisions and `WellbeingAdjustment` | None |

## Stored form (B)

1. **New fields are written only when used**, as 0.34 did for blocks (`WorkoutStructureJson.fieldsWith`). A
   0.40 programme keeps exactly its bytes, so its fingerprint, history and backup stay the same.
2. **Schema 27 only adds**: a table of places. It rewrites no row. Running it again does nothing, because `user_version` guards it and the whole step is one transaction.
3. **A programme keeps a copy** of the equipment, place name and length of each day. Editing a place later
   offers to rebuild; it never changes an active plan or the past by itself.
4. Old programmes have no choice for each day, and mean what they always meant: one length, one set of equipment.
5. A new backup has the places. An old backup restores without them. An older app refuses a newer backup, as today.
6. Nothing in history is given a new meaning. An old set called "red band" in free text stays free text.

## Measurements (C)

- A target keeps one main measure and may add **a time to do it in** ("most repetitions in 30 seconds",
  "40 repetitions, as quickly as is sensible") and **a distance with a weight**. The result is typed by the athlete, never taken from the target or a clock.
- **Assistance is a field of the set**: a named band, or the machine's kilograms. It is never a negative weight.
  The campaign suggested separate exercises for it. The brief now asks for assistance on the pull-up itself, and new exercises wait for seven
  confirmed, so a field is the better form.
- **Comparable means equal in kind.** Bodyweight, added weight and assisted sets of one exercise are three
  histories. Two bands compare only if name and set-up are the same. Bests follow this one rule everywhere.
- Less machine assistance is progress. Changing to another band is a *change*, called progress only when the athlete ranks their own bands.

## Places and bands (D)

- Kinds: gym, home, park, hotel, travel, own. Each has a name and a list of equipment.
- A bar overhead is `PULL_UP_BAR`; a row under a bar needs `SECURE_LOW_BAR`. These stay apart.
- Bands: long loop, short loop, tube with handles, and whether there is something to fix them to.
- The fixed lists of exercises get weighted and band choices **by what the athlete has**: a belt raises weighted
  pull-ups once the unweighted ones are easy; bands come first where there are no weights.
- "Only this equipment today" changes that workout alone.

## Muscles and aims (E)

A day may have favourite muscles and muscles to spare. Main muscles count fully, supporting ones are
shown apart and never as equal. No choice means "coach decides". A clash is explained in one sentence.

## Length (F)

From 10 minutes, in fives, and any own value to 180. Under 20 minutes the composer uses a short form: a few
minutes of preparation inside the first exercise, two to four exercises, no accessories. The estimate never exceeds the choice. "I have 25 minutes today" builds that day again
around the same first lift and leaves the plan alone.

## Structured workouts (G)

- `Slot` gains *at most n sets*, *optional* and *one of these*. That holds the owner's 30 December block, where one exercise stops after three sets while others go on.
- The format is chosen or recommended by purpose. A programme keeps a conditioning workout for a **block of about four weeks**, so
  the existing step-by-step progress can work, and then changes it for a stated reason.

## Months of training (H, I)

- **Running:** 16 km stops being a ceiling. The long run may grow to a range set by the race, the runner's
  own weeks and the time it takes. The 30-day limit, lighter weeks and the time limit stay. A beginner and
  someone returning get no higher ceiling. Weeks grow only if there is a purpose. After the last race the plan keeps fitness.
- **Strength:** development is split into blocks of four to six weeks. Main lifts stay. Within a block, sets
  or repetitions step up and an easier week follows when due. Supporting exercises may change between blocks.
  Weight is suggested only from what was done. Strength first gets more sets for its main lifts within the same safe weekly limits and the same time.

## Together (J)

The existing recovery and demand rules decide. Equal notes are said once for a period, not for each day.
Every change is offered, explained and can be undone.

## Timers

**The two present clocks stay; nothing third is added.**

| Need | Built on | Checkpoint |
| --- | --- | --- |
| Preparation countdown, exercise countdown | `GymRestTimer`, which gets a *purpose*: rest, get ready, exercise. One runs at a time | B stores, C uses |
| Stopwatch | The workout's active time and a start mark | C |
| Rest between sets and exercises | The planned rest, the athlete's own value, and a switch *start by itself* or *I start it*. Off by default, as now | C |
| Work, rest and set-up time in blocks; next exercise by itself | `BlockClock` | G |
| Pause, skip, reset, extend | Present commands | C, G |
| Sound, vibration, big visible change; last three seconds | `BlockCues`, one set of choices for all timers | K |
| Locked phone | Present rest alarm on Android and planned notification on iPhone, also for exercise and blocks. **One alarm, the next change only**, on Android; a limited list on iPhone. No service in the background | G, K |

Rules: a timer never writes a set, a repetition or a result. An exercise timer may *offer* its time in the
form; the athlete saves it. Typing a set always works while a timer runs. After an interruption the time
is honest or says "interrupted". A run being recorded keeps its own voice.

## Order and proof

| | Finished when |
| --- | --- |
| B | A real 0.40 database and backup open unchanged, byte for byte, twice; every old programme gives the plan it gave before |
| C | The same set gives the same comparison live, typed later, in a plan, in charts and after restore; a timer never makes a set |
| D | A belt changes the plan; a band changes the plan; a bar is not a row station; two places in one week |
| E | Favourite and spared muscles show in the count of sets, or a sentence says why not |
| F | 10 to 60 minutes for every kind of athlete: never over, never padded, no empty short workout |
| G | R1 to R6 can be written; no conditioning workout repeats without a reason or changes before it could progress |
| H, I | 4, 8, 12, 24 and 52 weeks compared with the [baseline](BASELINE.md), with done, missed and hard sessions fed back |
| J | Owner's scenario: strength first gives more than balanced, with fewer clashes than 0.40 |
| K | Pictures on both phones, largest text; OUT-01, 02, 03, 06 and C1-27, 28, 33 |
| L | Update from the published 0.40.0; [release policy](../TESTING_AND_ASSURANCE.md) |

**Tests.** Shared tests on this machine for each checkpoint; emulators and Macs once near the end, in the
ordinary release run. Existing campaign tests become the comparison, so no second harness is made.

**Risks.** A programme that suddenly changes: active plans are never rebuilt unasked. A screen with too many
choices: "coach decides" first, the rest folded away. Storage: B is proved alone before any planning changes.

## As built in B

- `TrainingWeek.kt`: `TrainingPlace`, `TrainingDay`, `TrainingWeek`. `StrengthProgramme.Settings.week()` is null unless the athlete chose something, so a programme from 0.40 keeps its exact stored form.
- A day holds its own copy of the place's name and equipment. Changing or removing a place never changes a programme.
- `GymWorkoutDefinition.SlotRule` (most sets, optional, one of a choice); `Target.mostInSeconds` and `withinSeconds`; `SetMeasures.assistance`.
- `GymRestTimer.Purpose` and three new preferences. The new columns are empty in older rows, and empty means what 0.40 did.
- New JSON fields are written only when used. A phone on 0.40 cannot open a version 20 backup and says so, as with every earlier format step.
- Checks: every schema from 1 to 26 upgraded with its rows kept and opened twice; a failed step leaves 26 untouched; backups 1 to 20 read; ten planning result files equal to 0.40 byte for byte. The Android device tests are compiled only; they run in the release checks.
- Not used by coaching yet: C to G switch each part on.

## As built in C

- **Help** (`SetMeasures.assistance`) is offered on ten bodyweight exercises and on a person's own bodyweight exercises. Never beside added weight: weighted pull-ups, dips, push-ups and so on stay their own exercises, so bodyweight, loaded and assisted are three histories.
- `StrengthRecords.Key.assistance` separates records by the band's name (upper or lower case does not matter) or the machine's kilograms. An unnamed band has no record. A helped set is never evidence for progression or a goal of the exercise without help. Exercise analytics shows each kind of help as its own view.
- **Most in a time** (`Target.mostInSeconds`): the time is held and the result is typed. Records use the existing "most repetitions in" kind. **Finish within** (`withinSeconds`) is a cap, not a reason to rush: the text says to stop at the time. "Fastest" records exist for whole tens from 20 on strength exercises with body weight only, never for loaded lifts, jumps or ropes.
- **Rules of an exercise in a block** work live: `WorkoutBlocks.due` leaves out an exercise at its set limit, counts a choice as one, and never waits for an optional exercise. `GymExecution` uses the same rules for unfinished work.
- **Timers**: still one `GymRestTimer` per workout. Get ready leads into a countdown or stopwatch by itself, counted from the moment getting ready ended. Rest starts by itself only if chosen, never inside a block with its own clock. A measured time goes into the form only when tapped; nothing is saved by a timer.
- Limits of the phones: get ready moves on by itself while the workout is on the screen. If the phone is locked in those seconds, the time is still right on return, but the end of the exercise is not announced until then. Android may deliver alerts late to save battery.
- Checks: `FlexibleMeasurements041Test`, the journey `helpAndTimedEffortsAreRecordedWithTheTimers` (real storage, backup and restore), all shared suites. Device sound, vibration and locked screen: checklist T1 to T4.

## As built in D

- **Places** live in `SqliteTrainingPlaces`; one shared editor (`TrainingPlaces.kt`) is used by Settings, the programme form and Gym now. What a kind of place often has is only a start: the athlete confirms each item. A programme keeps its own copy per day, so changing or removing a place never rewrites a programme.
- **Per day**: `Settings.on(day)` gives the settings of one weekday. The generator, editors, substitutions and conditioning all read equipment through it. A goal exercise goes to a day whose place can train it, and a missing goal is judged over all days together.
- **Somewhere else today**: `TodayWorkout` proposes the closest possible exercise for each one that cannot be done, or leaves it out. Starting it saves the workout exactly as planned and then changes what is done today (`changeForToday`), before the first set. The stored prescription must still equal the programme: that check stays. Timed workouts that would lose an exercise are refused with a reason.
- **Bars**: overhead bar, low bar and parallel bars are separate. An overhead bar never counts for inverted rows.
- **Bands**: long loop, short loop, band with handles, or any kind. Each exercise names the kinds that suit it. Bands never get kilograms; progress compares sets with the same band name. From 20 repetitions the advice is a stronger band.
- **Added weight**: the coach offers the weighted form of a pull-up, chin-up, dip or push-up only after enough unhelped repetitions (10, 10, 12, 20) in at least two sets of two workouts within 56 days, and only with a vest or a belt with something to hang on it. The numbers are our choice, not a finding.
- **Different from 0.40**: only with bands chosen (banded pause squat before the bodyweight squat, and similar), and a vest is now a possible setup for the weighted bodyweight exercises. Comparison files without bands are identical.
- Checks: `TrainingPlaces041Test`, the journey `aProgrammeTrainsInTwoPlacesAndOneWorkoutSomewhereElse` (real storage, restart, finish, place removed).

## As built in E

- **Muscles** (`MuscleWishes.kt`): favourites and spared muscles are sets of main muscles in `TrainingWeek`. "Upper body", "Push" and so on are ready sets, not another stored thing. `Settings.on(day)` gives what counts on a day. A ready choice picks the kind of session; muscles chosen by hand also add direct work, through the arranger strength goals already use.
- **Spared** is one check in `ProgrammeSlots.eligible`, repeated for kept goals, substitutions elsewhere, Gym now and conditioning. It is about main muscles only and the text says it is no rest for an injury. A ready choice for a day never cancels what is spared every day; a leg day with no leg muscle left goes back to the coach.
- **Said, not hidden**: a spared goal exercise, a favourite that got no direct work, more legs with running first. A day the athlete chose keeps its muscles beside a hard run.
- **Aims** (`TrainingAims.kt`): endurance, mobility, balance, maintaining, supporting climbing, supporting HYROX. Same generator, own slots where the usual ones do not suit. Mobility drills are chosen for the mobility aim only. The names are stored; old ones are unchanged and new ones come last.
- **Shorter on purpose**: the newer aims do less, most of all for beginners, so more of their workouts end below the time asked for and say so. F looks at this again.
- **Screens**: one section in the programme form, "Muscles to spare today" in Gym now, and main and helping muscles apart in both previews. Not yet looked at as pictures (K).
- **Different from D**: nothing unless one of these is chosen. The eligibility report of 0.25 was regenerated because it covers every aim.
- Checks: `MuscleWishes041Test`, `Composition036Test`, the journey `aProgrammeKeepsTheMusclesChosenForItsDays`.

## As built in F

- **Lengths**: 10 to 60 in fives, 75, 90, or any own value from 10 to 180 (`MinutesChoice.kt`, one control for programmes, days, Gym now and the block builder). HYROX keeps its own 20 to 120. A day can have its own length; `Settings.on(day)` carries it into generation, editing and estimates.
- **Ten and fifteen minutes are built as such**: at most three or four exercises, rests of 30 to 90 seconds, no barbell to load, and legs with upper body. In ten minutes only one exercise needs lighter sets first, so the general warm-up is one minute; from 15 minutes it stays three. Jumps take the place of a leg exercise. These numbers are our choice.
- **Never over, never padded**: the check covers 16 lengths, 11 aims, 3 levels, with and without equipment. Clearly shorter workouts say why.
- **One time everywhere**: a very small workout showed two different times (9 and 11 minutes in 0.40, for example). It now has the warm-up of a short workout wherever it is shown. Workouts saved with the older estimate are still recognised; otherwise such a programme would have been refused on loading.
- **Less time today**: `TodayWorkout.within` keeps the planned order, repetitions, effort and first exercise; it cuts sets and long rests, then small exercises. It is previewed, started and finished like "another place", in the same dialog, and the programme stays as it is. Timed blocks are not squeezed: the app says how many blocks fit.
- **Different from E**: only lengths that were refused before, and the shown time of very small workouts.
- Checks: `SessionTimes041Test`, the journey `aShortDayAndAWorkoutInLessTime`.

## As built in G

- **One list of ways to train** (`WorkoutFormat`): strength sets, with a ladder, a pyramid or a finisher; circuit, timed blocks, AMRAP, EMOM taking turns, EMOM with the same work each minute, intervals, for time. The programme form offers it for the week and for each day; Gym now has the same block types.
- `ConditioningProgramme.formats` works on a finished programme, so there is still one generator. A day's own choice counts. A general wish leaves the strength days the goal needs (two, or one for general fitness). Race weeks, easier weeks, done workouts and the only practice of a goal lift stay as they are; the overview says how many and why.
- **Four weeks of the same exercises.** A conditioning day used to change with each phase, or never. Now weeks 1 and 2 are equal, weeks 3 and 4 ask one step more, then the exercises change. Four weeks is our choice. The step is planned, not earned, and the workout says to keep the earlier numbers if it was hard.
- **One thing at a time**: repetitions first, then rounds, or five seconds from rest to work in intervals, or two repetitions in an EMOM. A ladder keeps its steps and only the athlete's weight rises. Timed blocks and AMRAP show the rounds recorded last time.
- **For time** only when asked, with a time to stop at about a quarter above the estimate. Someone new, or very tired, gets the same rounds without a clock.
- **Ladder or pyramid on a strength day**: the first big lift that is not a goal lift. Small exercises give up sets, and at most two exercises are left out, by name, to stay inside the time.
- **Limits and choices under a clock** (`WorkoutBlocks.turn`): an exercise that had its sets gives its turns away; a choice has one turn and shows all its exercises; when all are finished the time is free. It follows from the plan alone, so nothing is assumed about what was done. In a recorded round the athlete can say "I did ... instead".
- **R7, 30 December**: the three-set limit in a 14-minute block is tested with another exercise in place of the Cuban rotation, which is not in the catalogue and not yet described.
- **Corrected**: in 40-second intervals a machine showed a 60-second target.
- Compared with 0.40: programmes with a conditioning day differ; sessions without one do not.
- Checks: `WorkoutFormats041Test` (11 formats, 4 lengths, 3 levels, 3 places, 3 goals), the journey `aWayOfTrainingChosenForADayIsPlannedAndDone`.

## As built in H

- **16 km was a minimum that worked as a ceiling.** A runner with eight consistent weeks, not returning from a break and not running less than usual, now goes on after the foundation: up to the share of the week, the 30-day guide, the time limit, the phase's part of the usual ceiling (19 km, or 21 km from 40 km a week) and the taper. All those limits existed. Eight weeks is our choice.
- Everyone else keeps the 0.40 plan: someone new, returning, or with fewer consistent weeks.
- **No extra weekly distance.** The largest weeks are the same to within 0.2 km in the simulated seasons. In the saved whole plans a week differs by at most 0.7 km (six running days, heavy legs). The kilometres move from the other runs to the long run.
- **When distance stops growing, content grows.** Near a half or full marathon a long run no longer than the recent ones ends with a steady fifth (4 km at most), every other week, by effort. Not in an easier week, the taper or after hard legs, and only for runners who already have a structured session.
- **Looked at and left alone**: phases, easier fourth week, one hard session a week, taper (race week 56 % under the busiest week in the owner's scenario, inside the 41 to 60 % of the research), recovery between races, restart after a break, run/walk plans.
- **After the last race** nothing is planned until the athlete chooses (0.40). "Keep my running where it is" already holds the current weekly distance with a lighter fourth week.

| Largest week / longest run, km | 0.40 | 0.41 |
| --- | --- | --- |
| Owner's scenario, four runs | 40.0 / 16.0 | 39.9 / 18.0 |
| Owner's scenario, three runs | 39.0 / 17.6 | 39.0 / 19.0 |
| Half marathon, 24 weeks | 34.0 / 16.0 | 34.0 / 17.0 |
| Half marathon, ill for a week | 36.4 / 16.4 | 36.5 / 18.3 |
| 10 km and both marathon runners | unchanged | unchanged |

Checks: `LongRunDevelopment041Test` (experience, weekly distance, guards at four distances). Two older tests named 16 km as the limit; they now state the new limits, with the 45 % and half-of-the-week rules as they were.

## As built in I

- **Blocks.** Development of eight weeks or more is worked in blocks of four to six weeks. Before, up to 22 weeks were one block, composed once.
- **What stays:** the main lifts, goal lifts and favourites, and everything within a block. **What changes:** in every second block some smaller exercises take the next choice of their slot; the block after returns to the first, so results stay comparable. Someone new keeps all exercises.
- **Planned progress:** with the aim strength, the first block uses 6 to 8 repetitions in the leading lift, then 4 to 6, then 3 to 5. An exercise may gain a set from block to block, as before.
- **Earned progress:** weight is never planned ahead. It still comes from recorded sets (two sessions with effort, three without). New: when results stay level for three weeks and four workouts, the advice says so and names three small changes. The rule is the one goals already had, now for every exercise.
- **Easier weeks.** A demanding programme (strength or power beyond beginner, or four sessions a week) ends a block with an easier week once eight weeks have passed without one. A race nearby already eases and replaces it. Comfortable programmes get none by calendar. Eight weeks is our choice.
- **Strength first** (aims strength, muscle, general and power; not for beginners; from 45 minutes): the leading lift gets its sets, up to five, before smaller exercises join. In a full gym the first two lifts hold about a quarter to a third more sets, in the same time and under the same session, muscle and weekly limits. The price is fewer smaller exercises, sometimes the single-leg one. Aims for running, climbing, HYROX, balance and maintenance do not change. One workout alone (Gym now) does not change.
- **Maintenance** stays at two sets.
- Unchanged and checked: running days, races, hard leg days next to hard runs, session lengths.

Checks: `StrengthMonths041Test`; the recorded output of `CoachingBaseline025Test` was renewed for strength first. `Assurance036Test` now also accepts "a lighter week" as a stated reason for a short workout, because long programmes can hold one without a history.

## As built in J

No second recovery engine. `HybridCoordination` still decides what is worth saying, `NoteLifecycle` how often, and a change goes through the usual preview, start and version history.

- **Strength first and hard days in a row.** It keeps leg work beside hard runs, by choice. When that makes three or more demanding leg days in a row, one session a week without a goal lift now trains the upper body. Two leg sessions always stay. In the reference season the longest row falls from four to three; squat goal sets do not change. Leg work the day before a hard run stays at 17 times in 26 weeks: that is what strength first asks for, and the notes say so. Balanced and running first have none.
- **Fewer repeats.** A pattern of fixed training days comes back as a reminder after 28 days (was 14), a missing rest day after 14 (was 7), and only one old note a week. Race notes, new notes and changed notes are not held back. Unanswered full notes on Home over the reference season: balanced 31 to 21, strength first 54 to 38. No note is lost; it stays as one quiet line.
- **A few different weeks** (`TemporaryChange`): one to four weeks from today with fewer workouts, less time, another place or only some equipment. It uses the same rules as "Less time or another place" for one day. Sessions that stay cover goal lifts first, then the most muscles, then distance from hard runs. Later weeks, the usual choices and finished workouts do not change. A preview is shown first. *Put the original weeks back* restores what was planned, except finished, past or since edited workouts.
- A workout with timed blocks that cannot be shortened or lacks equipment stays, and the preview says so.
- **Missed sessions, tiredness, races** keep their present rules: at most one make-up, fewer sets or rest by choice, easing by race priority.
- **Newer results.** *Change choices and plan future workouts again* already uses recorded workouts, including weight earned on bodyweight exercises. Nothing replans by itself.

**Reference season** (`OwnerSeason041Test`): three half marathons in May 2027 (days assumed: 2, 16 and 30), three gym sessions, a goal of 100 kg × 10 squats. For every priority: at most three hard leg days in a row, squats in each of the first 16 weeks, three different sessions a week, a longest run of 16 to 21 km, no hard leg work within two days of a race. With four runs and three gym sessions on seven days there is no free day; the coach offers one and does not take it. The season with a HYROX race on 3 July is synthetic. No result is promised.

Checks: `TemporaryChange041Test`, `OwnerSeason041Test`, `NoteLifecycleTest`, one journey with real storage in `CriticalJourneysTest`. `Generation025Test` said strength first never changes a session; it now allows one a week with two leg sessions left. The new dialog has not been looked at as a picture yet (K).

## As built in K1: finding exercises

One search, extended in place: `ExerciseSearch`. Both phones use it in the exercise library, Gym Now, the workout builder, the programme builders, goals, past workouts, historical PBs, workout history and the list of alternatives.

- **Same words** (`ExerciseWords`). Abbreviations (DB, KB, RDL, OHP, single leg as SL), British and American words, joined or split words, plurals and hyphens are read alike, in what is typed and in every name. Only words with the same meaning are joined.
- **Other names** (`ExerciseOtherNames`): about 90 exercises gained names that gyms use. Each was read against the exercise's guide by the developer; no coach or outside source checked them. A test proves that no name leads to two exercises and that every name finds its exercise first.
- **Order.** Exact name, then exact other name or own name, then the same words in another order, then parts of a name. After that, under its own heading *Related*, what only shares equipment, movement or muscles. If nothing has the name, the list says so. Similar spellings still appear only when nothing else is found.
- **Own names.** On an exercise's page, under *Other names*. Up to ten each. A name another exercise already has is refused, because one name must lead to one history. The exercise's name, records and history never change. Stored in the new table `exercise_names` (database 27) and in backup 20 as `exerciseNames`.
- **Pictures** now also in the historical PB search, which uses the same list page as the others.
- **Alternatives** in a live workout can be searched, but only the comparable ones. Search never adds an unsuitable exercise there.

| What was looked for | Decision |
| --- | --- |
| Dumbbell incline row | Existing: Chest-Supported Row, dumbbells on an incline bench. The name was missing |
| Kettlebell marches | Existing: Suitcase March and Overhead March. The first allowed only a dumbbell; it now allows a kettlebell too |
| Dumbbell plank pull-through | Existing: Plank Dumbbell Pull-Through. Word order |
| Plate squat thrust | Not certain. Squat Thrust has no plate, Plate Squat to Overhead Press has no jump back. Both are shown as related, neither as the answer. In the register until described |
| Cuban rotations | Not in the catalogue and not yet described. Nothing is offered in its place |

Checks: `ExerciseNames041Test` (names, order, owner's five, slips, speed under 25 ms), storage on each phone's own SQLite, backup and restore, one journey through Gym Now with real storage. The Android device tests compile; they run in the release checks. iPhone code is not compiled yet.

## As built in K: timers, screens and open findings

**Timers.** No third clock. `GymRestTimer` gained one purpose, *set up*; `BlockClock.changes` lists a block's coming changes from the same calculation that draws the clock.

- **Set-up time.** Between two blocks the planned time can be counted down. It begins by itself only when the athlete chose that rest does. The next block never starts by itself.
- **One set of signals** (`BlockCues`) for rest, get ready, exercise, set-up and blocks: sound, vibration, a count of the last three seconds, and colour. Colour is on by default; the others are off.
- **Locked phone**, only with notifications on. iPhone: the next 29 changes and the end, planned ahead and made again after every change of the workout. Android: only the end of the block. Its alarm may come minutes late, and a late "Plank" would name the wrong exercise. On Android it stays quiet while a run is being recorded, like the rest alert.
- Pausing, ending or discarding clears what was planned. Nothing runs in the background, and no timer writes a result.

**Findings.**

| ID | What changed |
| --- | --- |
| OUT-01 | A failed read of unfinished training is tried again after 0.5, 2 and 5 seconds, and no longer counts as "nothing unfinished". The cause of the one failed test is still not proven |
| OUT-06 | Words in place of a distance are shown whole, at a normal heading size |
| C1-27 | A suggested workout has one line for each exercise; touch opens equipment, reason and swap |
| C1-28 | The programme builder has one menu for each block, workout and exercise |
| C1-33 | A past workout is read block by block, with its sets inside, then any sets outside the blocks. iPhone did not show blocks there at all; both phones now share the page (`RecordedWorkout`) |

Not a finding of the campaign, but the same page: iPhone now also shows the notes of a past workout.
