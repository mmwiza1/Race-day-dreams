# Machine time

Minutes per job from GitHub, failed jobs included, each job rounded up. 0.43 took 712 minutes, 0.42 took 524.

| | Linux | Mac |
| --- | ---: | ---: |
| Check of the draft, failed (53025980557, 53025980490) | 54 | 32 |
| First full run, failed (53033710027) | 144 | 23 |

**The draft check was a choice.** It was started for the new pages, before the ready list. It found six tests that did not fit the app and no fault of the app. After it, the same Android journeys ran on the development computer in under a minute, with the real app and storage. Doing that first would have saved most of these 86 minutes.

**The first full run failed on one test**, on Android 9, 15 and 16 alike: the list of every page address did not have the two journey pages. Nothing else failed. The checks before the run only compile Android tests, so they could not see it, and the draft check had been stopped before it reached this test. It passes now, first on the development computer. The iPhone tests got no Mac within 15 minutes and did not start; that cost no machine time.

**The new order worked.** The pull request was marked ready while its last commit had `[skip ci]`; nothing started. Then the candidate was pushed: one full run, and every job of the draft check was skipped.
