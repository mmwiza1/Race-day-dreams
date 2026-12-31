# 0.43: what was checked

What the articles were checked for, by tests and by reading, is on [its own page](CONTENT_REVIEW.md). Backups: [here](BACKUP.md).

## Ten people looking for something

`ExerciseWiki043Test` uses the function that fills the Wiki page, with its equipment filter. `ExerciseWiki043Test` on Android (same name, emulator) goes through the real app from Settings.

| Who | Asks | What must be true |
| --- | --- | --- |
| Beginner | "I want to improve my balance", no equipment | Every result trains balance and needs nothing; main benefits first |
| Runner | "stronger hips", "better single-leg control" | Hip exercises; one leg at a time |
| Lifter | "improve my squat" | Squats; the article has a harder step |
| Climber | "grip endurance" | The dead hang is there; every result trains it |
| HYROX athlete | "loaded carry" | Carries; the farmers carry is marked for HYROX |
| At home with bands | "strengthen my upper back" | Only what bands and a door anchor allow |
| In a park with a bar | "strengthen my core" | At least ten that need no more than a bar |
| Wants it easier | "easier pull up" | The pull-up, whose article names an easier exercise that opens |
| Wants to go on | "progress my goblet squat" | The goblet squat, which leads to the front squat |
| Gym words and slips | "RDL", "3 point row", "kettelbell goblet sqaut" | The right exercise |

**Found and corrected by writing these:** "improve my squat" found nothing, because a squat is neither an ability nor a body part. The app now looks for the exercise that is left when the asking words are taken away.

## What must not change

The benefits are read by the Wiki only. No coaching, programme or analytics code uses them. All earlier tests of search, Gym Now, programmes, logging, records, goals, running, HYROX, climbing, imports, backups, guides, muscle maps and widgets still run; their expected numbers changed only where six exercises were added (516 definitions became 522, 511 choices became 517).

## Seen in the real app

Filled in from the release run: [pictures](PICTURES.md).

## Not checked

Everything that needs a real phone: TalkBack and VoiceOver reading an article aloud, a large backup on a phone, and the lists in [outstanding](../assurance/OUTSTANDING.md).
