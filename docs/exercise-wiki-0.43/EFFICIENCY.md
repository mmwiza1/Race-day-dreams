# Machine time

Minutes per job from GitHub, cancelled and failed jobs included, waiting not included.

## 0.42, for comparison: 524 minutes

| | Linux | Mac |
| --- | ---: | ---: |
| First full run, failed (52861779436) | 117 | 108 |
| Second full run, passed (52878446020) | 164 | 128 |
| Rehearsal and publication | 7 | 0 |
| Separate walks | 0 | 0 |
| **Together** | **288** | **236** |

## 0.43: 712 minutes, a third more than 0.42

| | Linux | Mac |
| --- | ---: | ---: |
| Check of the draft, failed (52943691916, 52943691966) | 50 | 96 |
| First full run, failed (52957923361) | 118 | 118 |
| Second full run, passed (52973529455) | 195 | 121 |
| Separate walks | 0 | 0 |
| Closing check, everything reused (52999808444) | 5 | 0 |
| Publication, nothing built (53000309466) | 9 | 0 |
| **Together** | **377** | **335** |

Every machine is counted once, rounded up to whole minutes, also when it failed. Before the pull request was ready nothing ran on GitHub.

**Why more than 0.42**

- **146 minutes were my mistake.** The pull request was marked ready too soon after a push, so GitHub checked it as a draft first. That check did find two real things, but a full run would have found them too.
- The first full run failed on Android 15: one older test tapped while the keyboard was still moving. The app was right. The test was corrected. Reading its pictures also led to a better order of the search results. That changed the app, so the next run could reuse nothing.
- In the second, Android 9 failed once and was repeated, 36 minutes. [What is known](ASSURANCE.md#the-release-run). The iPhone tests got no Mac at first; that cost waiting, no machine time.

**What was saved:** no walks (373 minutes in 0.41), nothing only for pictures, and after the second run failed only its two missing jobs were repeated, not the eight others.

**For next time:** push, wait until GitHub shows the new commit, then mark the pull request ready.
