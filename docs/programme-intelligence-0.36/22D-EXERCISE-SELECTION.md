# 22D: exercise selection, pulling, alternatives, goals and length

Findings: **COACH-06** and **UX-05**. No exercise was added to the catalogue, and no difficulty label was changed.

## Pulling for beginners (COACH-06)

Measured with the real generator: beginner, two 45-minute days.

| Equipment | Pull planned | What the athlete is told |
|---|---|---|
| Full gym | Seated cable row and lat pulldown | Nothing needed |
| Dumbbells or kettlebells, with a bench or chair | Supported dumbbell row | Nothing needed |
| Dumbbells only | Free-standing dumbbell row, which is harder to hold still | Review its guide; add a bench or sturdy chair for a supported row |
| Kettlebells only | Gorilla row | The same |
| Band with a secure anchor | Banded row | Nothing needed |
| Low bar (new choice) | Inverted row | Nothing needed |
| Barbell only | Barbell row | A more complex variation; review its guide |
| Band without an anchor, or body weight only | None. Prone Y raise trains the upper back | It is not equivalent to a row, and what would add one |
| Pull-up bar only | None. **0.35.1 planned full pull-ups** | Full pull-ups are not planned for beginners; add them if you can control them |

- **Changed:** full pull-ups and chin-ups are never a beginner's fallback. A pull-up goal still plans them, and intermediate athletes still get them.
- **Changed:** Gym Now can now be told about a **low bar** and an **adjustable bench**. Before, the inverted row, the one real pull without weights, could only be
  reached by choosing a full gym.
- **Not done:** the audit suggested a towel or table row. The brief rules out unsafe household set-ups, so neither was added. The existing doorframe row stays a
  manual choice.
- **No vertical pull at home for beginners.** That is a real limit of the equipment, and the plan says so.

## Exercises without an alternative (COACH-06)

The count was checked again: **22**, as the audit found, for an intermediate athlete with all equipment. It is now **1**.

The matching rules were not loosened. They need the same role, a shared main muscle and the same kind of measurement. Instead `ReviewedAlternatives` lists
**partial** alternatives chosen one at a time. Each says what it keeps and what is lost, comes after every like-for-like match, respects level, equipment and
excluded exercises, and never carries a weight, target or personal best.

| Exercise | Partial alternatives |
|---|---|
| Bear crawl, lateral bear crawl | Each other, bear plank shoulder tap, plank shoulder tap; mountain climber for the forward crawl |
| Rope climb, seated-start rope climb | Pull-up, chin-up, lat pulldown |
| Seated sled rope pull | Seated cable row, timed seated rope pull, banded row |
| Standing broad jump | Squat jump, box jump |
| Medicine ball chest pass | Push-up |
| Isometric towel curl | Banded curl, dumbbell curl |
| Suitcase march | Suitcase carry, farmer's carry |
| Short foot exercise | Toe yoga |
| Plantar fascia stretch | Bent-knee and straight-knee calf stretches |
| Doorway chest stretch | Shoulder pass-through |
| Wrist circles | Wrist flexor and extensor stretches |
| Upper trapezius stretch | Neck side bend, levator scapulae stretch |
| Levator scapulae stretch | Upper trapezius stretch, neck rotation |
| A-march | Walking knee hug |
| A-skip | A-march, walking knee hug |
| B-skip | A-skip, forward leg swing |
| Butt kicks | Walking quad stretch, A-march |
| Carioca | Lateral leg swing |
| Ankling | A-march, ankle circles |
| **Cable internal rotation** | **None.** Nothing else turns the arm inwards against resistance, and outward rotation trains the opposite muscles. The app says this |

With less equipment or as a beginner, an exercise can still have no alternative. The app then says that nothing fits those choices.

## A goal lift the plan leaves out (UX-05)

`MissingGoal` compares the goals with the plan itself. The notice sits above "Start this programme", is repeated in the dialog that starts it, and is never folded away.
Gym Now shows it above the exercises when equipment is the reason.

- It gives the real reason: missing equipment by name, turned off by the athlete, the athlete's own exercise, or no room.
- It names exercises in the plan that train some of the same muscles, and says they do not count towards the goal.
- **Review my equipment** opens the form with a clear "I have this equipment" choice. Nothing is added without the athlete saying so.
- Editing the plan to include the lift clears the notice. The goal and race protection do not change.

Suggesting equipment from recorded workouts is part of UX-11, in 22E.

## Length, for every way a workout is made

One value, `SessionPlan.TARGET_PERCENT` (85), decides when a plan must say why it is short.

| Made by | Over the time chosen | Short plans |
|---|---|---|
| Programme and Gym Now strength | Never | Name the limit that stopped them (22C) |
| Conditioning, 432 combinations | Never | Ten 20 and 30-minute plans gave no reason in 0.35.1; now all do, with the true reason: work limit, easy day, or no room for a full round |
| HYROX stations, runs and stations | Never | Always say why |

**HYROX sessions could not grow** past four rounds of four stations. They now add a round after three steady weeks at 60 minutes, and another after six at 75, inside
the work limit for the athlete's level (20, 30 or 40 minutes). Runs and stations can reach five rounds of 1 km at 75 minutes in the race-specific phase. A first race
grows by one round at most. Tapers and lighter weeks are never extended.

Adding easy running around HYROX work, which 22B allowed, was left out: it would change the week's running, and that belongs to 0.37.

## Progression and variety

No second policy was added. Goal lifts repeat with two different counts a week; main lifts stay for a block so they can progress; accessories rotate in a fixed
order. The same inputs give the same plan. Only recorded, finished sets are evidence for progress.

## Checks

- New: `ExerciseSelection036Test` (8), `DurationPolicy036Test` (3), and a journey with the real storage for a missing goal in a programme and in Gym Now.
- Two older rules changed on purpose: a beginner with only a pull-up bar no longer needs a vertical pull, and a partial alternative may differ in role.
- The coaching baseline gained one line, the pull-up explanation.
