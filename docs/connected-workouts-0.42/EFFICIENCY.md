# Where 0.41 spent its machine time, and what changed

Minutes per job from GitHub, read on 30 December 2026. Waiting for a free Mac is not counted: such jobs never got a machine.

## The walks: 373 minutes

158 Linux and 215 Mac minutes, in nine runs.

| Run | Linux + Mac | What it was for | Verdict |
| --- | --- | --- | --- |
| 52753888064 | 15 + 11 | First walk | **Avoidable.** The iPhone app did not compile; the Android walks had no invented athlete. Nothing was walked |
| 52760230873 | 32 + 47 | Timers, programme pages, forms after closing the app | Necessary. 25 of the Mac minutes built the app, as no checked one existed yet |
| 52765709711 | 36 + 0 | The Android walks again | **Avoidable.** The scripts pressed words the screens no longer showed |
| 52769785122 | 36 + 71 | Changing a few weeks and putting them back; first iPhone gym walk | Necessary: new behaviour on both. 32 of the Mac minutes built the app |
| 52777116377 | 36 + 0 | "Original weeks back" became a page of its own | **Partly avoidable.** One journey had changed; the whole list ran, 12 minutes of it on gym pages that had not |
| 52805290872 | 1 + 46 | iPhone steps not reached before | Partly necessary: closing the app during a treadmill entry, recorded route. Many steps had passed two runs earlier |
| 52818754267, 52827311827, 52829849420 | 2 + 42 | Pictures of the Dream Route card | **Avoidable: for looking only.** Against the rule of 29 December. The card was still not seen |

**About 119 minutes were avoidable: 66 Linux and 53 Mac.** That is the first and third run, 12 minutes of the fifth, and the last three. About 25 more minutes in the sixth run repeated steps that had passed; that part is an estimate.

| Question in the brief | Answer |
| --- | --- |
| Necessary for behaviour | Timers while a block runs, forms and drafts after the app is closed, changing and restoring weeks, recording a route |
| Mainly to look | The last three runs. Inside the others also the preview, the timer settings and the large-text charts |
| Repeated existing evidence | Runs three and five on Android, part of run six on iPhone |
| Unneeded preparation | Each Android part first created its invented athlete through the app, in four runs. One Android build followed changes to walk scripts, the version and tests only |
| Could have used an app already built | The runs from the sixth on did. The first two iPhone builds could not: no check had passed for that source |
| Could have been ordinary pictures or screen tests | Dream Route setting and card, preview, timer settings, charts at 200%. Screen tests for most of them existed by the end |

**Why it happened although the rule existed:** the rule was a sentence. Nothing asked a walk for its reason, a whole list was easier to start than one journey, and a wrong word was found only after ten minutes on an emulator.

**What changed**

- `scripts/audit/check-walks.py` runs first in every walk. It refuses a part without a reason or one that only looks, and lists words that are not in the app. Tried on the 0.41 plan, it asked for the missing reason.
- The standing rules now say: only changed journeys, Android before iPhone, repeat only the part that failed.
- The walk plan is empty by default, so nothing runs by accident.
- For 0.42 the import pages have screen tests with pictures, in the emulator session that runs anyway. **No walk is planned for them.** Found afterwards: the run does not collect these pictures, so the pages were checked but not seen (OUT-08). They must be saved in the folder that is collected.

Nothing was taken away: moving through the app, typing, saving, closing, screen readers and recording still need a running app.

## The release checks: 498 minutes, 213 in failed jobs

| Run | Result | Cause | Found locally? |
| --- | --- | --- | --- |
| 52782451949, 52787013765 | Stopped early | iPhone version not raised; an unused function; the older coaching suites | Yes, all |
| 52792735656 | About 15 Android tests a version, 2 on iPhone | Tests still asked for 0.40 wording, database 26 and backup 19. One Apple file window ignored a tap | All but the last |
| 52815955331 | Passed | | |

**No app fault was behind them.** All tests were corrected to demand the new behaviour; none was removed or weakened.

**What changed:** `scripts/before-full-run.sh` runs all of this on the computer, and `scripts/outdated-tests.py` lists words and numbers that a branch took out while tests still use them. While it was being written it
found a new 0.42 test class missing from the draft list, which would have stopped the first run.

The iPhone release files of the failed run were reused, and nothing passed was repeated. Those rules stay as they are.
