# 0.39 checkpoint 25E: targeted assurance

Not a whole-product campaign. It checks what 0.39 changed: storage on Android, Gym Now's parts, the new compiler and library, and returning to a recording on iPhone.

## Do the tests notice a fault?

Five faults were put in on purpose, in a scratch copy, all in shared code that Android began to use in 0.39 or that was moved.

| Fault | Noticed? |
| --- | --- |
| A deleted imported run comes back at the next import | **Yes**, by 3 tests |
| Two data operations may overlap, such as cleaning up during a backup | **Yes**, by 9 tests |
| A recording's saved time may go backwards | **No.** The only test was in the removed Android code. **Added:** `aRecordingCannotGoBackInTime`, on Android's and iPhone's storage. It fails with the fault |
| A restore forgets to clear old rest timers | Not a fault an athlete could meet: the database removes a timer together with its workout |
| Gym Now accepts a second tap while it saves | Not a fault an athlete could meet: two more safeguards remain. Even with two of the three removed, one set is saved |

## Walks through Gym now

Invented data only. Walk pictures are kept by GitHub for 90 days.

| Walk | Version | Result |
| --- | --- | --- |
| 14 journeys through the Gym now pages, Android 15 (52478507613, 52482861153) | 0.39 and published 0.38 | All completed on both, 91 pictures each. The few differing words sit at the edge of a scrolled picture |
| Workout, builder, goals, past PBs, excluding an exercise, Android 15 | 0.39 | Stopped at 10 places |
| The same, Android 15 (52482861153) | Published 0.38 | Stopped at **the same 10 places** |
| The same, iPhone 17 (52478507613) | 0.39 | Stopped at the same places, and in one journey a step later |

The stops come from the walk scripts, written for 0.35. For example, one number was typed where a set now needs a weight and repetitions. The app explained that and saved nothing.
The words on all 38 saved Android pages are the same in 0.38 and 0.39, apart from the scroll position and the clock.

These walks therefore do **not** show saving a set, finding a workout again and finishing it. `scripts/audit/walks/r39.txt` does.

**iPhone 17 (52491834087): 5 of 6 journeys completed.** The pictures show:

- a saved set still there after the app was closed, with "Time while the workout was interrupted isn't counted";
- finishing early, with a correct summary (1 exercise, 1 set, 0:02:19);
- the question before discarding, a 42-minute workout of four blocks, and a draft that kept its name and exercise and could be started.

The sixth stopped because a workout found again must be resumed before **Plates** appears. The script now does that.

**Android 15, the release file to be published (52524451265): 6 of 6 journeys completed.** Its 24 pictures show the same as on iPhone, and also:

- the plate calculator and the swap page, reached from a workout found again after the app was closed;
- the finished workout: 1 exercise, 1 set, 60 kg × 10, 0:02:09, "Finished early. Your sets are saved and your plan is unchanged."

### Noticed, not changed

Older than 0.39 and cosmetic. For the assurance review:

- iPhone shows "Gym now" above every workout page. Android names the page.
- "10 repetitions" on iPhone, "10 reps" on Android, for the last result.
- The date choices "exact", "approximate" and "unknown" have no capital on iPhone.
- On Android, "Log a past workout" on the Strength page opens a page where the same words must be pressed again.
- "1 exercises" and "1 recorded sets" in the builder and on Gym now.
- On both phones, "60 total" breaks over two lines beside "Remove set 1".
- The swap page has no title bar on Android; it has its own "Back to workout".
