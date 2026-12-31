# What was checked, and how

Two different things. A test can show that text is there, fits together and avoids words we do not allow. It cannot show that advice is good.

## By tests: all 517 exercises

| Check | Test |
| --- | --- |
| Every exercise has an article; no placeholder; no text used twice as a reason | `ExerciseLessonsTest` |
| As many corrections as mistakes, in the same order | `ExerciseLessonsTest` |
| One to three main benefits, none also listed as supporting; words from the fixed list | `ExerciseLessonsTest` |
| Easier and harder exercises exist, can be chosen and are not the exercise itself | `ExerciseLessonsTest`, `ExerciseWiki043Test` |
| No claims about injury, treatment, fat loss or ranking | `ExerciseLessonsTest` |
| Benefits agree with the muscle map in a search | `CapabilitySearchTest` |
| Ten people looking for something, with their equipment | `ExerciseWiki043Test` |
| Steps, mistakes and muscles of every exercise | the catalogue tests from earlier releases |

## By reading: 118 of 517

| What | How many | Result |
| --- | ---: | --- |
| **All 51 that need the most care** (Codex's first group: ballistic, overhead, inverted or advanced) | 51 | Article, steps, mistakes and picture read together. Wrong or unclear wording corrected |
| **A fixed sample of the rest:** every seventh article in each of the ten families, chosen before reading | 67 | Read against the [standard](STANDARD.md) and the mistakes. One corrected: the harder step for the plank pull-through was a standing row, which is a different exercise. The rest needed no change |

**In one line: 517 articles passed the automatic checks, 118 were read by Claude, and none has been reviewed by a qualified human coach.** Reading by an AI is not a professional review and is never reported as one.

**What this does not mean.** The other 399 articles were written to the same standard and pass the tests, but were not read a second time. The reader was the same development agent that wrote them, not a coach, physiotherapist or doctor. A qualified coach's look at the Olympic lifts, kettlebell ballistics and climbing finger work is the most useful next review.

The sample: see [review-sample.txt](review-sample.txt).
