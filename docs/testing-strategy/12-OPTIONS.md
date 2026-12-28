# 12. Three ways forward

Average minutes per release for checks, last five releases, from the replay. Today: 511 Linux, 417 Mac.

| | A. Careful | B. By risk | C. Prove once, in order (recommended) |
| --- | --- | --- | --- |
| Idea | Remove exact repeats. Keep passed results between pushes. Fast checks first | A, plus: Android 15 first, one Android version, smaller optimised suite, campaigns for the rest | A, plus: Android 15 first, then the rest **once**, on every release. Picture tour on Android 15 only. Risk filter for pull requests that are not releases. Campaigns |
| Linux / Mac | 474 / 346 | 233 / 239 | 316 / 239 |
| Saving | 12% | 49% | 40% |
| Android 9 and 16 on a release | Yes, every try | **Only if the change looks risky** | Yes, once |
| Optimised suite on a release | Whole | Part | Whole |
| iPhone on a release | Whole | Whole | Whole |
| Waiting, clean first try | Same | Longer by about 45 min, less without the extra versions | Longer by about 45 min, or none if Android 15 ran on the draft |
| Benefits | Almost no risk | Cheapest | Most of the saving, with nothing dropped but one picture tour |
| Drawbacks | The big repeat stays | **Would probably have published 0.31's crash and missing widget text** | More workflow logic to test |
| Chance of missing a fault | None new | Real, and seen in our history | Small: a picture fault on 9 or 16 |
| Effort | Small | Large: a filter that must be right for releases | Medium |
| Upkeep | Low | High: the filter needs care for ever | Medium: one safe list, one gate |
| For one person | Good | Poor. Nobody else would notice a wrong filter | Good |

**Recommendation: C, in stages, starting with A.** A is the first stage of C, so approving only A loses nothing.

B's extra saving, about 80 Linux minutes per release, is free machine time on a public repository. It is not worth a class of fault that we know happens.

Doing nothing is also possible. Money is not the reason to act. Time is: 2 to 9 hours from the first full try to green in the recent releases.
