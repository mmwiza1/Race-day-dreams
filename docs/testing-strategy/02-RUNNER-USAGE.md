# 2. What the runners really spent

## Correction: the 0.38 total was 1,307 minutes, not 1,610

The numbers I gave in earlier release reports were too high. When failed jobs are re-run, GitHub lists the finished jobs again under the new attempt, and I had added those
copies up. Counted once:

| 0.38 | Reported | Real |
| --- | ---: | ---: |
| Linux, checks | 640 | **519** |
| Mac, checks | 493 | **326** |
| Linux, walks | 306 | **291** |
| Mac, walks | 171 | **171** |
| **Total** | **1,610** | **1,307** |

The evidence files of 0.30, 0.32 to 0.34, 0.35, 0.35.1 and 0.36 contain the same mistake. Use the table below instead.

## Per release

Minutes of machine time added together. They are not waiting time and not a bill.

| Release | Full tries | Checks, Linux | Checks, Mac | Walks, Linux | Walks, Mac | First full try to green |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 0.29 | 3 | 386 | 327 | – | – | – |
| 0.30 | 3 | 427 | 211 | – | – | – |
| 0.31 | 3 | 436 | 288 | – | – | – |
| 0.31.1 | 3 | 374 | 218 | – | – | – |
| 0.32 | 2 | 190 | 195 | – | – | – |
| 0.33 | 2 | 302 | 303 | – | – | 4.4 h |
| 0.34 | 2 | 283 | 307 | – | – | 3.4 h |
| 0.34.1 | 1 | 174 | 150 | – | – | 1.5 h |
| 0.35 | 4 | 551 | 423 | – | – | 6.3 h |
| 0.35.1 | 5 | 650 | 618 | 654 | 482 | 9.1 h |
| 0.36 | 4 | 588 | 538 | 68 | 85 | 6.0 h |
| 0.37 | 3 | 292 | 181 | 125 | 142 | 2.1 h |
| 0.38 | 4 | 519 | 326 | 291 | 171 | 5.3 h |

The audit's walks (20I) used 545 Linux and 516 Mac minutes. A full try is a commit on which the Android device jobs really ran. Runs on `main` are not in the table: since
promotion was added, a publishing run uses about 9 Linux minutes, no Mac, and 8 minutes of waiting.

**One clean full try costs about 160 Linux and 126 Mac minutes. 0.34.1 needed one try and used 324 minutes. 0.35.1 needed five and used 1,268. The number of tries, not the
size of a try, explains the difference.**

## Minutes by result (checks on 0.33 to 0.38)

| Release | Linux: passed / failed / cancelled | Mac: passed / failed / cancelled |
| --- | --- | --- |
| 0.33 | 171 / 132 / 0 | 169 / 82 / 52 |
| 0.34 | 164 / 119 / 0 | 253 / 54 / 0 |
| 0.34.1 | 158 / 0 / 16 | 139 / 0 / 11 |
| 0.35 | 338 / 175 / 39 | 323 / 85 / 14 |
| 0.35.1 | 348 / 194 / 109 | 377 / 165 / 76 |
| 0.36 | 246 / 326 / 15 | 333 / 127 / 78 |
| 0.37 | 172 / 0 / 120 | 103 / 22 / 55 |
| 0.38 | 288 / 158 / 74 | 183 / 79 / 64 |

In 0.38, 45% of the Linux minutes and 44% of the Mac minutes were in jobs that failed or were cancelled. A failed job is not wasted when it finds something, but three Android
versions usually found the same thing.

## Where a full try goes (median, 0.33 to 0.38)

| Work | Minutes | Job |
| --- | ---: | --- |
| iPhone on-screen tests | 48 | `apple-shared` |
| Android 16 device suite | 38 | `build (36)` |
| Android 15 device suite | 36 | `build (35)` |
| Android 9 device suite | 36 | `build (28)` |
| Universal simulator app, compile | 24 | `apple-device` |
| Unsigned device app, compile | 20 | `apple-device` |
| Optimised Android suite, with build | 18 | `build (35)` |
| iPhone shared tests, compile and run | 14 | `apple-shared` |
| Android release build and lint | 9 | `build (35)` |
| Android debug compile | 4 each | `build (28)`, `build (36)` |
| Host tests | 6 | `build (35)` |
| iPhone framework link; launch check | 5; 4 | `apple-shared` |
| Set-up, checkout, dependencies | 1 to 2 per job | all |
| Emulator start | about 1 per job | `build` |
| Uploading files | under 1 per job | all |

Dependencies, starting emulators and moving files are small. Caching harder would not help much.

## Inside the Android device suite (run 52326082174, commit `521ddf33f`)

1,088 tests ran on Android 16 (31 of them twice). They took 39 minutes:

| Kind | Tests | Minutes |
| --- | ---: | ---: |
| Take or compare pictures | 165 | 23.2 |
| — of which `CoachingScreenshotTest` | 46 | 15.8 |
| Screens and interaction | 309 | 13.2 |
| Database, on the device | 428 | 1.8 |
| Other | 127 | 0.5 |
| Services, recording, widgets, notifications | 59 | 0.3 |

**Pictures are 59% of the time. Database tests are 5%.** The kind is decided from class names and contents, so it is approximate.

## Money and waiting

- The repository is public. GitHub's billing record for run 52326082098 shows **0 billable milliseconds** for both Linux and Mac.
  [GitHub says](https://docs.github.com/en/billing/managing-billing-for-github-actions/about-billing-for-github-actions) standard runners are free for public repositories.
- The real cost is time. The Free plan allows [20 jobs at once, 5 of them Macs](https://docs.github.com/en/actions/reference/limits).
- A free Mac is not always there. A job that does not get one is cancelled after 15 minutes. 0.38 waited through four attempts, about 1.5 hours.
- If the repository became private, Mac minutes would matter much more. This plan would then be worth more.

## Limits of these figures

- Step times exist from 22 December 2026, so 0.29 is the oldest release measured. Its start may be missing.
- Minutes come from start and end times, not from GitHub's bill. Jobs that never started count as nothing.
- Runs were assigned to a release by branch. The data is in [data/jobs.csv](data/jobs.csv).
