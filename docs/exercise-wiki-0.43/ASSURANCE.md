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

## The release run

[Run 52973529455](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52973529455), 31 December 2026, commit `9635bdf0b`. Only pictures and documents changed after it.

| Check | Passed | In 0.42 |
| --- | --- | --- |
| Shared and storage tests on the computer | 2,546 | 2,517 |
| Android 9 and 16, each | 1,016 (1 left out by its own condition), and 31 in the first group | 1,011 and 31 |
| Android 15 | 1,048 (1 left out), 31 in the first group, 1,033 (1 left out) on the optimised release code | 1,043, 31, 1,028 |
| iPhone | 1,983 shared, 257 screen tests, and the journeys through the app | 1,964 and 247 |

No earlier iPhone test is missing: the two lists were compared by name.

**One failure is not explained.** On Android 9, one of 1,016 tests failed the first time: `CoachCompletionStateTest`, "disk I/O error" while opening a database that the test had just emptied. Neither the test nor the database code changed in 0.43, and the same test had passed on Android 9 in the run before. Repeated once, it passed. A late reader from the previous test is likely, but not proven. If it is one, the app could meet it only in the moment after "Delete all my data". It is watched under REL-03.

## Accessibility

| | How |
| --- | --- |
| Large text, light and dark | Tested and seen on Android; dark seen on iPhone |
| Main and supporting benefits | Said in words, "Main benefit" and "Also helps", never by colour alone |
| Muscle map | Its spoken text names every muscle; the same names can be opened as a list |
| Reading order | One column, in the order of the page, with headings |
| Buttons | The shared ones of at least 48 dp; links to other exercises too |
| Pictures | Each has a description |

**Not tried:** TalkBack or VoiceOver reading an article aloud, and a tablet.

## Seen in the real app

[Pictures](PICTURES.md) of both phones, with what was found by looking.

## Not checked

Everything that needs a real phone: TalkBack and VoiceOver reading an article aloud, a large backup on a phone, and the lists in [outstanding](../assurance/OUTSTANDING.md).
