# Visual and functional verification: what was measured

Assessed 29 December 2026, during campaign 001, at the owner's request. **The rules are in [the policy](../TESTING_AND_ASSURANCE.md#looking-and-using-four-levels) and only there.** This file holds the
measurements, the points of disagreement and proposals. No workflow was changed for it.

## Verdict

The principle is right and is now policy. The saving is **real but modest in machine time**, because most walks change data and need a running app. It is larger in waiting time for small visual
changes, above all on iPhone, where Macs are scarce.

## What we have

| Source | Pictures | Made by | Kept |
| --- | --- | --- | --- |
| `docs/screenshots` | 531, Android 15; 185 of them exercises | `CoachingScreenshotTest`, already mandatory for a release | In the repository, with a fingerprint of the source |
| `ios-review-screenshots` | 70, iPhone, of which 12 widgets | iPhone on-screen tests, already mandatory for a release | 90 days |
| Walk pictures | 2,266 in campaign 001 so far | `audit-walks.yml`, by hand | 90 days; [index](campaign-001/data/pictures.csv) in the repository |

The app source is unchanged since the 0.39 pictures were taken, so the first two rows are valid today. Searchable list, by scene, platform, theme and text size:
[ci-pictures.csv](campaign-001/data/ci-pictures.csv), made by `scripts/audit/ci_pictures.py`.

**Gaps:** iPhone has few pages, mostly the main tabs, the recorder and the widgets. No ordinary check photographs most of its deeper pages.

## Where the time goes

Campaign 001 walks with a readable log at the time of measuring; jobs that only test updates are left out.

| | Android | iPhone |
| --- | --- | --- |
| Jobs measured | 35 | 5 |
| Machine time | 750 min | 86 min |
| Before the first walk, middle value | **2 min** | **8 min** |
| Making the invented athlete | 1.8 min each time, 72 min in all | Built in |
| Walks that enter, save, stop or change something | 451 min | 37 min |
| Walks that only open pages and take pictures | 143 min (**19%**) | 11 min (**13%**) |
| All starts together | 85 min (11%) | 37 min (**43%**) |

A script sorted the walks by their steps, so the split is approximate. Even the "only open pages" walks prove that the buttons lead to the right pages, which a picture does not. Five iPhone jobs is a small sample.

The four releases 0.36.0 to 0.39.0 together, walks and the test apps built for them:

| | Jobs | Linux | Mac |
| --- | --- | --- | --- |
| Walks | 23 Android, 12 iPhone | 512 min | 280 min |
| Building a test app first | 11 Android, 10 iPhone | 75 min | **274 min** |

**Building the iPhone test app cost as much as all the iPhone walking.**

## The questions

**What needs a running app?** Anything in the policy's "a picture never proves" list. In this campaign: restarts and lost drafts, a full phone, updates, time zones, recording, finishing a workout, backup and restore,
the iPhone closing while a screen reading tool reads it. No picture would have found any of these.

**What can be done from pictures?** Artwork and muscle maps, chart appearance, light and dark, large text on pages that do not scroll under a keyboard, wording, alignment such as the owner's crooked list,
widget appearance, and comparing the two platforms.

**Which capture jobs could be joined?** Walks that need the same invented athlete, so that it is made once; short iPhone walks into fewer, longer jobs. The campaign already joined its last iPhone walks into three
jobs, mainly because Macs were scarce. The limit: a longer job loses more when it fails.

**Can pictures be kept and found again?** Yes. The Android set already is, and every picture of this campaign is indexed. What is missing is a lasting iPhone set. A selection belongs in the
repository; all 2,266 do not.

**Can starts be avoided?** Yes: for a small visual change, by using the pictures of the ordinary checks; for iPhone walks, by using the simulator app those checks already build and keep
(`experimental-ios-simulator-app`) instead of building another.

**What would it save?** Projections from the tables above, not measurements:

| Change | Per release | Basis |
| --- | --- | --- |
| One iPhone test app per release instead of 2 to 3, or the one from the checks | about 40 Mac min | 10 builds of 27 min in four releases, down to 4 |
| Half as many iPhone walk jobs | about 12 Mac min | 6 starts of 8 min in four releases |
| Fewer Android jobs, athletes and test apps | about 25 Linux min | 13 starts of 4 min and 7 builds of 7 min in four releases |
| Picture-only pages moved to the ordinary tour | 10 to 15 Linux min | Half of 19% of the walks |

Together **about 50 Mac and 35 to 40 Linux minutes a release**. For 0.39 the checks took 748 machine minutes and the walks with their test apps 266, so this is
roughly a tenth of the total. In money it is nothing: the repository is public.

**Waiting time:** a small visual change that needs no session of its own avoids about 5 to 10 minutes on Android. On iPhone it avoids about 10 minutes, about 27 more if an app must be built, and the queue for a Mac:
in this campaign several iPhone jobs waited 15 minutes and were cancelled without starting. Joining walks saves machine time but can lengthen waiting, because separate jobs run side by side.

## Where I disagree, and what the policy says instead

1. **An existing picture cannot approve the page that was changed.** The change itself makes it out of date. It is good for finding a fault and for pages nobody touched. The policy therefore asks for a fresh
   picture, taken from checks that run anyway.
2. **The same holds for the owner's screenshots.** They are the best evidence that a fault exists on a real phone. They do not show that the correction worked.
3. **Wording is not always only visual.** Screen readers speak it, tests search for it, and longer words can push a button off a small page. The policy names the signs that ask for a higher level.
4. **The bigger waste is not looking, it is building and starting.** The proposals below aim there.

## Proposals and the owner's decision

**29 December 2026: V-1 approved, as a separate piece after campaign 001. V-2 and V-3 stay in the backlog for the next CI efficiency review.**

| # | Proposal | Gain | Risk |
| --- | --- | --- | --- |
| V-1 | Walks take the iPhone simulator app from the latest valid checks, and build only if there is none | Most of the Mac saving | The walk must show which commit it used |
| V-2 | Add the most used deeper iPhone pages to the iPhone on-screen tour, and keep that set in the repository with a source fingerprint, as on Android | Fewer iPhone sessions for looking | A few more Mac minutes in each release; more files |
| V-3 | The walk plan groups walks by the invented athlete they need | Fewer starts | A failed job repeats more |

Conditions for V-1:

1. The campaign is finished first, with its full coverage.
2. A separate, risk-based change, following the existing rules for reused evidence and promoted files.
3. The app is used only if all of this fits: source, dependencies, resources, build settings, test support, simulator architecture, system version and origin.
4. Missing, expired or not fitting: build it, as today.
5. No interactive test, release check or functional check is left out because of it.
6. Find out whether the same works for Android walks, and write it down. **Do not build it without approval.**
7. Measure machine time and waiting time afterwards, and keep what was measured apart from what was projected.

## V-1 as built, 29 December 2026

A walk of `branch` now asks `scripts/audit/ios_app.py` first, on Linux. It takes the simulator app of the newest check that still fits, or builds one.

| Condition | How it is met |
| --- | --- |
| Source, dependencies, resources, build settings | The rules of `test-evidence.py`, with its list for the iPhone release files. A changed test or Android class needs no new app; anything unknown builds one |
| Test support | The walk runner is not inside the app. It is built for every walk, as before |
| Processor and system | Read from the file on Linux; compared with the Mac and its simulator before walking |
| Origin | Our own pull request run, passed, at most 14 days old; commit, checksum, Xcode build and app version inside the file must match |
| Missing, expired, damaged, not fitting, GitHub unreachable | Builds the app |
| Nothing left out | The same walks run. The plan, the gate and the release files never read this choice, and a test says so |
| Which app was walked | `app.txt` beside the pictures: run, commit, checksum, system |

**Measured before:** building the app took 24.6 Mac minutes (middle of 10 builds, 251 minutes in all). **Measured now:** finding and checking a fitting app took 12 seconds, tried on the real 0.39 app from run 52511149099.
**Projected, not measured:** about 25 Mac minutes and the same waiting time for each walk that finds a fitting app. It finds none right after an app change, before the checks have run. Real numbers: [0.40](../reliability-0.40/PUBLICATION_EVIDENCE.md#ci-efficiency).

**Android: assessed only, not built.** The same would work: the Android 15 job keeps the unsigned release app, and `test-evidence.py` already has the matching rule (`android-files`). The gain is small: 6.4 Linux minutes for each build
(middle of 13, 90 minutes in all), on machines that are never scarce. Advice: do it with the next CI review, together with V-2 and V-3.

## Honest note

For this campaign two settings of the hand-started `audit-walks.yml` were raised on the campaign's own branch, and it now saves crash reports: two iPhone jobs at once instead of one, and 170 minutes instead
of 90. This was before the owner's instruction not to change workflows without separate approval.
**The owner approved keeping them on 29 December 2026**, if they cannot weaken a release check. They cannot: the workflow starts only by hand, may only read, has no secret, and neither the plan, the gate nor the evidence search looks at its runs; a test in `test-test-evidence.py` refuses any run that is not a pull request run of `android.yml`.
