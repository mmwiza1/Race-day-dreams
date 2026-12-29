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
