# Educational standard

For everyone who writes or changes a lesson. The [exercise standards](../EXERCISE_DEVELOPMENT_STANDARDS.md) stay in force for the short guide.

## One article, two sources, no copy

| Part of the article | Comes from |
| --- | --- |
| Name, picture, muscle map, equipment, setup, steps, tips, breathing, safety | The short guide that the workout shows |
| Mistakes | The short guide; the lesson adds **one correction for each**, in the same order |
| How to count and record | Generated from the logging rules |
| Why it is worth doing, main and supporting benefits, easier and harder options, sport use, when to choose something else | The lesson |
| More alternatives | The app's own replacement rules |

A part that does not apply is left out. Nothing is invented to fill it.

## Writing

1. **Purpose:** what this movement asks of the body that its nearest neighbour does not. Not the name again, nor the overview in other words.
2. **Main benefits:** at most three, and only what somebody would choose the exercise for. **Supporting:** what really comes along. Everything else is not mentioned.
3. **Correction:** something to do, feel or see. "Maintain good form", "engage your core", "avoid injury" and "use proper technique" are refused by a test when they stand alone.
4. **Easier, harder:** another exercise by its ID, or a change to this one, with the reason. Wobblier or more complicated is not better by itself.
5. **Sport:** only where the link can be named. One sentence about what carries over; for climbing whether it is general or climbing-specific, for HYROX whether it is a station or general preparation.
6. **Choose something else when:** equipment, experience, reach, or a different aim. No diagnosis, no treatment.
7. British English, short sentences, everyday words; a technical word is explained where it is used.
8. Where people may rightly differ (stance, grip, depth), say so instead of naming one right way.

**Never:** injury prevention, posture correction, treatment, guaranteed results, percentages of muscle activity, sets, reps or loads.

## Checks

`ExerciseLessonsTest` looks at every article: all parts present, a correction for every mistake, valid links, no contradiction between easier and harder, benefits that agree with the kind of exercise, forbidden claims, empty phrases, repeated texts and equipment that the exercise does not list. Reading by hand is recorded separately and never replaced by these checks.
