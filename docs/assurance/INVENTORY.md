# Coverage inventory

The complete list is [coverage.csv](coverage.csv): one row for each feature, page and journey, with the last evidence on each platform, the version it was seen in, what
changed since, the states to cover, what needs a phone, and the reason for each gap.

It continues the audit's lists ([features](../post-0.35-comprehensive-product-audit/INVENTORY.md), [pages](../post-0.35-comprehensive-product-audit/SCREENS.md),
[journeys](../post-0.35-comprehensive-product-audit/JOURNEYS_20I.md)), with the same numbers.

## State after 0.39

| | Count |
| --- | ---: |
| Features | 51 |
| — changed since 0.35.0 | 42 |
| Pages, dialogs and other surfaces | 150 |
| — never walked on at least one platform | 33 |
| — walked, but their feature has changed since that walk | 110 |
| — evidence may still count, if unchanged code is proved | 7 |
| Journeys | 28 |
| — not yet finished on both platforms | 14 |

`python3 scripts/audit/coverage.py` prints these figures and refuses a wrong list. After editing a row, run it with `--write`.

**Walks of 0.35.1, 0.36, 0.37 and 0.38 are now included**, in the columns `android_later_walk` and `iphone_later_walk`. They name the last version in which the page was really opened. Only pages named in
those releases' evidence were counted, and a walk does not mean every state was seen. Five surfaces added since 0.35.0 have rows S230 to S234.

**Why 0.39 marks so many pages.** 0.39 replaced Android's way of saving and restoring, so every feature that saves something on Android counts as changed, although its pages look the same. The list has one
"changed" column for both platforms. On iPhone only Gym Now, recording a run and the shared libraries changed, so for other iPhone pages the mark is stricter than needed.

"Changed since" was filled in by hand from the release documents, feature by feature. It is careful rather than exact: a page is marked when anything in its feature changed.

## Pages never walked on at least one platform

| Page | Platform | Reason recorded |
| --- | --- | --- |
| S003 Baseline: fill gaps | iPhone | iPhone has one baseline page |
| S004 Baseline: optional assessment | iPhone | Not linked from the iPhone set-up |
| S009 Date picker | iPhone | The race date uses Apple's picker; seen in other forms only |
| S013 Preview plan change | Android and iPhone | Appears only when the week's review suggests a change; none arose with this data |
| S022 Rebuild remaining programme | Android and iPhone | Appears only after a plan's inputs change |
| S024 Choose recorded run | iPhone | No way in on iPhone (FUNC-07) |
| S042 Rebuild for the season | Android and iPhone | Appears only when a change of season needs a new plan |
| S051 HYROX: Result | Android and iPhone | Needs a race in the past, which the made-up athlete does not have |
| S063 Location permission notice | iPhone | The simulator's own settings page opened empty, so access could not be refused |
| S066 Discard this run | Android | Finish was tried on Android, discard on iPhone |
| S093 Recorded milestones | iPhone | The walker opened Trends instead |
| S103 Health measure detail | Android and iPhone | One reading's own page was not opened |
| S113 Replace an exercise | iPhone | Shared page, seen on Android |
| S116 End block and round editing | iPhone | Shared page, seen on Android; the iPhone block was started but not finished |
| S119 Finish early | iPhone | Shared question, seen on Android; the iPhone run of this walk got no Mac |
| S120 Discard unfinished workout | iPhone | Shared question, seen on Android |
| S122 Write failed: reload | Android and iPhone | Needs a failing disk; storage tests cover it |
| S131 Past workout: conditioning block | iPhone | Shared page, seen on Android |
| S133 Strength workout detail | iPhone | Shared page, seen on Android; the iPhone run of this walk got no Mac |
| S134 Strength workout list | iPhone | Shared list, seen on Android |
| S155 Strength goal form | iPhone | Shared form, seen on Android |
| S167 Routine | Android | Shared page, seen on iPhone |
| S174 Bouldering detail | Android | Shared page, seen on iPhone |
| S193 Settings: reminders | iPhone | iPhone has no reminders |
| S197 Restore confirmation and result | iPhone | Only Apple's file page was reached; Apple's picker cannot be driven here. The release tests restore on the simulator |
| S199 Storage and recording detail | iPhone | A part of Settings on iPhone, not opened |
| S204 Widget set-up from the launcher | iPhone | Needs a signed build |
| S210 Widget: Stride | iPhone | Needs a signed build; drawn by the release's widget tests |
| S211 Widget: Clear | Android and iPhone | Style shown in the app's preview; only Stride was placed on a launcher |
| S212 Widget: Agenda | Android and iPhone | Style shown in the app's preview; only Stride was placed on a launcher |
| S213 Lock Screen widget | iPhone | Needs a signed build |
| S222 Rest and reminder notifications | Android and iPhone | Needs waiting with the screen off; phone check 7 |
| S223 Old main activity | Android | No athlete can reach it |

## Journeys not finished on both platforms

| Journey | Android | iPhone |
| --- | --- | --- |
| J04 Hybrid athlete restores a history and builds a plan | Finished | Partly walked |
| J06 Log a treadmill run | Partly walked | Partly walked |
| J08 Build a timed workout, do it, reuse it | Finished | Partly walked |
| J09 Log a past workout, edit it, delete it | Partly walked | Partly walked |
| J11 Set a strength goal and see it change the programme | Finished | Partly walked |
| J13 HYROX preparation from set-up to pacing | Finished, with a fault | Could not be finished |
| J14 HYROX result | Earlier evidence only | Earlier evidence only |
| J19 Move and skip sessions | Finished | Could not be finished |
| J21 Back up, erase, restore | Finished | Not possible here |
| J22 Widget is set up and matches the app | Finished | Could not be finished |
| J23 Update from the previous version | Earlier evidence only | Earlier evidence only |
| J24 Health data connected, denied and revoked | Partly walked | Partly walked |
| J25 Returning after a break | Earlier evidence only | Earlier evidence only |
| J27 Diagnostics exported and reviewed | Partly walked | Partly walked |

Some of these faults were corrected in 0.35.1. The rows change only when the whole journey is walked again.

## Features that need a phone

| Feature | Need |
| --- | --- |
| F13 GPS run recording and Live Coach | Yes: GPS, locked screen, battery |
| F17 Running imports | Partly: real provider files |
| F20 Live strength workout | Partly: rest alert when locked |
| F38 Health data | Yes: real health data |
| F41 Widgets | Partly: launcher and Lock Screen |
| F42 Reminders and notifications | Partly: delivery over days |
| F47 Application updates | Yes: one real update |
| F51 Writing to Health Connect and Apple Health | Yes: real health data |

## Areas that are not pages

| Area | Module | Last evidence | Gap |
| --- | --- | --- | --- |
| Android 9, 15, 16 | M1 | 0.38, full suites | – |
| Optimised build | M1 | 0.38 | – |
| iPhone 17 and iPhone SE simulators | M2 | 0.35.1 walks | Large iPhone and iPad not covered |
| Linked features | M4 | Real-storage journeys since 0.34.1 | No complete matrix run yet |
| Data | M5 | Every old backup format, 0.38 | Phone to phone, both ways |
| Update from the previous version | M6 | 0.37 to 0.38, signed, 277 rows | Update that skips versions |
| Interruption | M7 | Restart and recovery tests | Low memory, device restart |
| Limits and mistakes | M8 | 0.38 forms | Clock changes across all features |
| Coaching | M9 | 0.37 seasons | Real athletes |
| Accessibility tools | M10 | 0.38 | – |
| TalkBack, VoiceOver, keyboard | M10 | **None** | Needs a person |
| Speed | M12 | 0.35 audit, host and emulator | Phone; battery |
| Offline | M13 | Parts, 0.35 | No complete run |
| Library vulnerabilities | M14 | 0.35 audit | Since 0.35 |
| Do the tests work? | M16 | Single cases only | No set of faults run |
| Real phone | M17 | **No results in the documents since 0.26.1** | The checklist |

## Keeping it true

A pull request that adds, removes, renames or changes a feature, page, state or journey changes [the list](coverage.csv) **in the same pull request**:

1. Add or change the row. In `changed_since`, add the version to the feature and to its pages.
2. After a walk, write the version in `android_later_walk` or `iphone_later_walk`. Reading code or a passing test is not a walk.
3. Run `python3 scripts/audit/coverage.py --write` and correct the table above.

CI checks that the list is consistent. It cannot know that a page is missing from it: that is the author's duty, and part of every review.
**At the end of 0.39:** add its changes, then make the assessment in [WHEN_TO_RECOMMEND.md](WHEN_TO_RECOMMEND.md).
