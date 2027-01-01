# Machine time

Minutes per job from GitHub, failed jobs included, each job rounded up. 0.43 took 712 minutes, 0.42 took 524.

| | Linux | Mac |
| --- | ---: | ---: |
| Check of the draft, failed (53025980557, 53025980490) | 54 | 32 |
| First full run, failed (53033710027) | 144 | 23 |
| Second full run: Android passed, three iPhone screen tests failed (53042610974) | 163 | 107 |
| iPhone run with the corrected tests, passed (53057075680) | 6 | 104 |
| Rehearsal of the publication, passed (53069351866) | 1 | 0 |
| Closing check, with one repeat after a refused download (53069544583) | 9 | 0 |
| Publication (53070257500) | 8 | 0 |
| **Together: 651** | **385** | **266** |

**The draft check was a choice.** It was started for the new pages, before the ready list. It found six tests that did not fit the app and no fault of the app. After it, the same Android journeys ran on the development computer in under a minute, with the real app and storage. Doing that first would have saved most of these 86 minutes.

**The first full run failed on one test**, on Android 9, 15 and 16 alike: the list of every page address did not have the two journey pages. Nothing else failed. The checks before the run only compile Android tests, so they could not see it, and the draft check had been stopped before it reached this test. It passes now, first on the development computer. The iPhone tests got no Mac within 15 minutes and did not start; that cost no machine time.

**The second full run** passed on Android 9, 15 and 16. On the iPhone everything passed except the three new screen tests. The app was right again: one test looked for a "Run history" button that the iPhone's Progress page does not have, and two found a row on the page under the Settings sheet. iPhone screen tests cannot run on the development computer, so only a Mac could show this. Android was not run again: its results were reused.

**The new order worked.** The pull request was marked ready while its last commit had `[skip ci]`; nothing started. Then the candidate was pushed: one full run, and every job of the draft check was skipped.

**What could have been saved.** About half: the draft check (86), the Android tests that had to run twice (133) and the iPhone run that failed (107). Every failure was in a new or outdated test, none in the app. For the next release:

- Run the list of page addresses and every new Android screen test on the development computer before the first push.
- New iPhone screen tests: look up each button in the code of the iPhone page, not of the Android page. A page under a sheet stays findable, so start from a tab that does not have the same row.
