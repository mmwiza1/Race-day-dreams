# 15C: Progress dashboards and PBs

Progress now opens on **this week** and answers two questions: how is this week going, and am I improving?

| This week, running | Day by day | This week, strength | Consistency |
| --- | --- | --- | --- |
| ![Running](screenshots/progress-week-running-light.png) | ![Days](screenshots/progress-week-running-days-light.png) | ![Strength](screenshots/progress-week-strength-light.png) | ![Consistency](screenshots/progress-strength-consistency-light.png) |

Real emulator captures (Android 9) with invented training history. Also reviewed: [dark](screenshots/progress-week-strength-dark.png)
and [200% text](screenshots/progress-week-overview-large.png).

## What each figure means

| Figure | Rule |
| --- | --- |
| Week | Monday to Sunday in the phone's own time zone, the same week the plan uses |
| Compared with last week | The same number of days, so a Wednesday is never judged against a whole week |
| Planned distance | Shown only when the plan has distances for the week |
| Average pace | Total time divided by total distance, over runs that have both. It says how many runs, and if pauses are included |
| Average heart rate | Only runs that recorded it, with the count |
| Training time, average time, effort | Only workouts that recorded them, with the count. Time is compared with an earlier period only when both are complete |
| New PBs | From the app's one PB engine. A first result is a **starting benchmark**. Different equipment or set-ups are never compared |
| Direct and supporting sets | Counted separately. There is no "ideal" ratio, because no single number suits everyone |
| Volume | Secondary, and only per comparable exercise |

Zero is drawn as zero. Something not recorded is marked as not recorded.

## Why the weekly trend said "Not recorded"

Some imported runs have no distance, or one that is impossible. The chart left them out without saying so, while the total
still counted the impossible ones. Both now leave them out and the page gives the reason. **USER-BUG-001 is still open:**
this explains the wording, not why imports fail on the owner's phone.

## PBs while training

A set is marked when it is saved, and the mark follows a correction or removal. The workout summary, history, records and
Progress all ask the same engine, so they cannot disagree, and nothing is announced twice.

## Fixed on the way

- Overview and Strength used two different strength calculations. They now share one.
- The Strength tab still opened on four weeks. The device test caught it.
