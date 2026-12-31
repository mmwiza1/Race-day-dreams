# Architecture and plan

## Found

- One catalogue (`ExerciseCatalog`), one guide library (`ExerciseGuideLibrary`: instructions and `MuscleTargets`), one classification (`ExerciseMetadataCatalog`), one search (`ExerciseSearch`), one library screen in Settings and one exercise page for both phones.
- No field says what an exercise is good for, how to correct a mistake, or what is easier and harder.

## Decided

| Question | Decision | Why |
| --- | --- | --- |
| Where does the content live? | `ExerciseLessons` in `sharedDomain`, by exercise ID, beside the guide library | One identity; both phones; works without a connection |
| A new database table? | No. Static content only | Nothing personal is added; storage stays 28, backup 21 |
| Mistakes and corrections | Corrections in the lesson, matched by position with the guide's mistakes | The mistakes stay in one place; a test keeps the numbers equal |
| Benefits | `TrainingBenefit`, 19 fixed words | Coaching, programmes and analytics **do not read them** |
| "Improve my balance" | `CapabilitySearch` reads the wish and uses `ExerciseSearch` for names | No second search engine |
| The screen | The library in Settings becomes the Wiki; the exercise page gets the article | No second library, no new tab |
| Workout guides | Stay short, with a link to the article | |

## Order

A research and standard; B model; C content by family; G artwork and new exercises (before the end of C, so that they get lessons too); E search; D screens; F sport pages; H backup; I and J assurance; K release.
