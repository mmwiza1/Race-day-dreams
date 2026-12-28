# 9. Coverage inventory

The complete list is [data/coverage.csv](data/coverage.csv): one row for each feature, page and journey, with the last evidence on each platform, the version it was seen in, what
changed since, the states to cover, what needs a phone, and the reason for each gap.

It continues the audit's lists ([features](../post-0.35-comprehensive-product-audit/INVENTORY.md), [pages](../post-0.35-comprehensive-product-audit/SCREENS.md),
[journeys](../post-0.35-comprehensive-product-audit/JOURNEYS_20I.md)), with the same numbers.

## State for the next campaign

| | Count |
| --- | ---: |
| Features | 51 |
| — changed since 0.35.0 | 29 |
| Pages, dialogs and other surfaces | 145 |
| — never walked on at least one platform | 41 |
| — walked, but their feature has changed since | 74 |
| — evidence may still count, if unchanged code is proved | 30 |
| Journeys | 28 |
| — not yet finished on both platforms | 14 |

"Changed since" was filled in by hand from the release documents, feature by feature. It is careful rather than exact: a page is marked when anything in its feature changed.

**Later evidence is not yet in these rows.** 0.35.1 to 0.38 walked many changed pages; see [0.35.1](../reliability-parity-0.35.1/SCREEN_EVIDENCE.md) and
[0.38](../usability-0.38/24G-ASSURANCE.md). Pages added since 0.35.0, such as the goal steps, need their own rows. Both are the first job of the next campaign.

## Pages never walked on at least one platform

| Page | Platform | Reason recorded |
| --- | --- | --- |
| S003 Baseline: fill gaps | iPhone | iPhone has one baseline page |
| S004 Baseline: optional assessment | iPhone | Not linked from the iPhone set-up |
| S006 Goal setup 2: approach | iPhone | iPhone has one long form instead (S005) |
| S007 Goal setup 3: week | iPhone | iPhone has one long form instead (S005) |
| S008 Goal setup 4: review and verdict | iPhone | iPhone has one long form instead (S005) |
| S009 Date picker | iPhone | The race date uses Apple's picker; seen in other forms only |
| S013 Preview plan change | Android and iPhone | Appears only when the week's review suggests a change; none arose with this data |
| S022 Rebuild remaining programme | Android and iPhone | Appears only after a plan's inputs change |
| S024 Choose recorded run | iPhone | No way in on iPhone (FUNC-07) |
| S033 Calendar: day details | iPhone | The day page did not open from the walker's press |
| S042 Rebuild for the season | Android and iPhone | Appears only when a change of season needs a new plan |
| S051 HYROX: Result | Android and iPhone | Needs a race in the past, which the made-up athlete does not have |
| S063 Location permission notice | iPhone | The simulator's own settings page opened empty, so access could not be refused |
| S066 Discard this run | Android | Finish was tried on Android, discard on iPhone |
| S086 Workout and run history | iPhone | iPhone has no combined history page; Calendar lists the same |
| S093 Recorded milestones | iPhone | The walker opened Trends instead |
| S103 Health measure detail | Android and iPhone | One reading's own page was not opened |
| S113 Replace an exercise | iPhone | Shared page, seen on Android |
| S116 End block and round editing | iPhone | Shared page, seen on Android; the iPhone block was started but not finished |
| S117 Runs and stations, one part at a time | iPhone | Cannot be reached from practice on iPhone (FUNC-04) |
| S119 Finish early | iPhone | Shared question, seen on Android; the iPhone run of this walk got no Mac |
| S120 Discard unfinished workout | iPhone | Shared question, seen on Android |
| S122 Write failed: reload | Android and iPhone | Needs a failing disk; storage tests cover it |
| S131 Past workout: conditioning block | iPhone | Shared page, seen on Android |
| S133 Strength workout detail | iPhone | Shared page, seen on Android; the iPhone run of this walk got no Mac |
| S134 Strength workout list | iPhone | Shared list, seen on Android |
| S147 Move or skip a session | iPhone | No way in for runs on iPhone (FUNC-07); gym days offered no move here |
| S155 Strength goal form | iPhone | Shared form, seen on Android |
| S167 Routine | Android | Shared page, seen on iPhone |
| S174 Bouldering detail | Android | Shared page, seen on iPhone |
| S193 Settings: reminders | iPhone | iPhone has no reminders |
| S197 Restore confirmation and result | iPhone | Only Apple's file page was reached; Apple's picker cannot be driven here. The release tests restore on the simulator |
| S199 Storage and recording detail | iPhone | A part of Settings on iPhone, not opened |
| S200 Delete local data | iPhone | Does not exist on iPhone (PRIV-01) |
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

Some of these faults were corrected in 0.35.1. The rows change only when the journey is walked again.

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

A pull request that adds, removes or renames a page, feature or journey changes `coverage.csv` in the same pull request. Stage 3 of the plan proposes a check that compares the
app's routes with this list and fails when one is missing.
