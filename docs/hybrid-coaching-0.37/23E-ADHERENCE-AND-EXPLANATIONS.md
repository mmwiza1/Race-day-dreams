# 0.37, 23E: adherence, explanations and navigation

## Findings

| Finding | Cause | Now |
| --- | --- | --- |
| DATA-01 | Progress compared every run of the week with whichever plan was current | Each day counts against the plan in force on that day (`PlanSchedule`). Runs before the first plan do not count towards it unless the athlete links them, and the screen says when the plan began |
| UX-02 | The review only knew planned runs | A week without planned runs says so and describes what was recorded. Without a running plan, Home and the review show last week's training instead of asking for more |
| NAV-03 | The calendar opened on the list of recorded training | It opens on this week: today and the days ahead first, then "Earlier this week", with a button to next week. A view the athlete chose before is kept. "View activity history" opens the list on both platforms; on iPhone it is its own page |

## What counts

| Case | Rule |
| --- | --- |
| Run before the plan existed | Recorded, never counted towards the plan |
| The same run, linked by the athlete | Counts for its workout |
| Rebuilt or replaced plan | Earlier days keep what the earlier plan asked, done or missed. The new plan asks nothing of days already gone |
| Moved run | Asked for once, on its new day |
| Skipped run | Shown as skipped, not missed |
| Rest accepted from a check-in or a note | Never missed, for running and for the gym |
| Shortened run | Judged against the version the athlete accepted; the original stays in the plan's history |
| Today and later | Still to come, never missed |
| Rest day | Not counted at all |
| Run outside the plan | Counted as training and shown as outside the plan |
| Two records of one run | Counted once |
| Late runs and other time zones | Dated by the run's own offset, otherwise the phone's |

A correction or a deletion changes the figures, because they are always worked out from the current records.

## Explanations

- Running phases, week notes and "Why this day?" are in plain words, without scores (23C).
- A gym session cut for a race says "Kept short for your race. Normal training returns afterwards."
- A note no longer asks for less when the plan has already cut an upper-body session to one set an exercise.
- A note that offers a change says "Only the session you choose changes, and you can undo it until its day is over." Nothing is described as changed until it is.
- "Keep as planned" is remembered. A choice survives a restart, a rebuild and a restored backup (`CarryOver030Test`, `Hybrid030Test`).

## Tests

`Adherence037Test` (rules), `CarryOver030Test.aSeasonKeepsItsHistoryThroughEveryChange` (a season on real storage),
`HybridCoaching037ScreenTest` (the screens in light, dark, 200% text and 320 dp).

The season test found one more fault. After a rebuild, one accepted rest day was stored for the old and the new run of that day and counted as two
skipped runs. A day is now counted once, and not at all when it is planned again.

## Pictures

Real screens from the Android tests, with invented data.

![A note that offers two changes: light, dark, small and large text](images/notes.webp)
![The calendar opens on today](images/calendar.webp)
![A plan that began mid-week, and a week without a plan](images/adherence.webp)

## Limits

At 320 dp with 200% text the List, Week and Month tabs show words without pictures, because both do not fit.
Not yet tried on a real phone, or heard with TalkBack or VoiceOver.
