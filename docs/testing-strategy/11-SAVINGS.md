# 11. What could be saved

## Method

I replayed each real pull request run from 0.29 to 0.38 and asked, for every heavy job, whether the proposed rule would have started it. Real job times were used.

- A result counts as proved only if that earlier job would itself have run under the same rule, and the commits differ only in files that cannot affect it.
- If a delayed job had found a real or iPhone fault, its cost is **kept**, because it would still have run later.
- The new compile step costs 6 Linux minutes per try.
- Walks, `main` and pull requests that are not releases are left out.

So past minutes are **measured**, and the saving is a **projection**. Data: [replay.csv](data/replay.csv), [repeated-jobs.csv](data/repeated-jobs.csv).

## Each change alone

| Change | Linux | Mac | All, last 5 | All, 13 releases | Effort | Upkeep | Risk left |
| --- | ---: | ---: | ---: | ---: | --- | --- | --- |
| Remove exact repeats | −6% | 0 | −3% | −4% | Small | None | None |
| Keep results between pushes | −4% | −16% | −9% | −9% | Medium | A list of unrelated files | A wrong list hides a needed test |
| Fast checks first | +3% | −2% | +1% | −1% | Small | Low | None |
| Android 15 before the rest | −26% | −37% | −31% | −28% | Medium | Low | A clean try takes longer |
| Picture tour on Android 15 only | −16% | 0 | −9% | −9% | Small | Low | A layout fault on 9 or 16 |
| Smaller optimised suite | −1% | 0 | −1% | −1% | Small | Low | R8 faults. **Not recommended** |

Linux and Mac columns are for the last five releases. The parts overlap, so they do not add up. "Fast checks first" saves no minutes by itself. It gives an answer in about 10
minutes instead of 40.

## Together

Average Linux/Mac minutes per release for checks:

| | Last 5 releases | Change | 13 releases | Change |
| --- | ---: | ---: | ---: | ---: |
| Today (measured) | 511 / 417 | | 392 / 314 | |
| Option A | 474 / 346 | −12% | 359 / 255 | −13% |
| Option A + Android 15 first | 355 / 239 | −36% | 279 / 208 | −31% |
| **Option C (recommended)** | **316 / 239** | **−40%** | **244 / 208** | **−36%** |
| Option B (one Android version) | 233 / 239 | −49% | 171 / 208 | −46% |

0.38 would have used about 262 / 222 instead of 519 / 326.

## Three cases for option C

| Case | Linux | Mac | Waiting |
| --- | --- | --- | --- |
| **Careful:** the first try is clean, like 0.34.1 | about 30 saved | **none saved** | **about 45 minutes longer** |
| **Usual:** average of 13 releases | about 150 saved | about 105 saved | About the same |
| **Best:** many tries, like 0.35.1 | about 225 saved | about 325 saved | Shorter, with fewer waits for a Mac |

If the whole Android 15 suite runs while the pull request is still a draft, its result is reused and the 45 minutes move to a time when nobody is waiting.

## By kind of work

| Work | Today | With option C |
| --- | --- | --- |
| Documents or artwork, ready pull request | about 160 / 126 | about 2 to 5 / 0. Artwork adds its picture check |
| Android-only change | about 160 / 126 | about 130 / 0 |
| Release | see above | see above |
| Comprehensive campaign | none defined. The audit's walks used 545 / 516 | about 700 / 640: walks, plus one full matrix. Reuse lowers it |

A campaign costs about as much as two or three of today's releases. **It would use up most of what option C saves over two or three releases.** That is a fair exchange: repeats are
swapped for checks that find new things. It also means total usage may not fall much.

## What I do not promise

- Fewer tries. Fast checks should lower the number, but that is a hope until measured.
- Less money. The bill is already zero.
- Less waiting for a Mac. GitHub decides that. We only ask less often.
