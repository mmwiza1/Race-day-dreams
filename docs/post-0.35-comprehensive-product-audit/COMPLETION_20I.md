# Checkpoint 20I: completion matrix

Made by `scripts/audit/completion.py`. Every row is in [data/completion-20i.csv](data/completion-20i.csv). The result of 20A to 20H is kept unchanged in [data/coverage-original-20h.json](data/coverage-original-20h.json).

## Screens and surfaces

| | Android | iPhone |
| --- | ---: | ---: |
| In scope | 144 | 141 |
| Before 20I: interactively verified | 39 | 0 |
| Before 20I: source inspected only | 74 | 115 |
| Before 20I: verified using applicable prior evidence | 31 | 26 |
| 20I: automated native ui interaction with visual evidence | 131 | 104 |
| 20I: applicable earlier automated evidence | 4 | 2 |
| 20I: source inspection only | 9 | 34 |
| 20I: partial verification | 0 | 1 |

## Journeys

| | Android | iPhone |
| --- | ---: | ---: |
| In scope | 28 | 28 |
| Before 20I: automatically verified against production architecture | 6 | 0 |
| Before 20I: blocked by environment or device limitations | 1 | 0 |
| Before 20I: interactively verified | 6 | 0 |
| Before 20I: partially verified | 5 | 0 |
| Before 20I: source inspected only | 0 | 22 |
| Before 20I: verified using applicable prior evidence | 10 | 6 |
| 20I: automated native ui interaction with visual evidence | 21 | 17 |
| 20I: applicable earlier automated evidence | 3 | 3 |
| 20I: partial verification | 4 | 7 |
| 20I: blocked | 0 | 1 |

## App states

| | Android | iPhone |
| --- | ---: | ---: |
| In scope | 19 | 19 |
| 20I: automated native ui interaction with visual evidence | 16 | 15 |
| 20I: partial verification | 3 | 4 |

## Not used or not finished in 20I, Android (23)

| ID | What | 20I | Why |
| --- | --- | --- | --- |
| S013 | Preview plan change | Source inspection only | Appears only when the week's review suggests a change; none arose with this data |
| S022 | Rebuild remaining programme | Source inspection only | Appears only after a plan's inputs change |
| S042 | Rebuild for the season | Source inspection only | Appears only when a change of season needs a new plan |
| S051 | HYROX: Result | Applicable earlier automated evidence | Needs a race in the past, which the made-up athlete does not have |
| S066 | Discard this run | Source inspection only | Finish was tried on Android, discard on iPhone |
| S103 | Health measure detail | Applicable earlier automated evidence | One reading's own page was not opened |
| S122 | Write failed: reload | Source inspection only | Needs a failing disk; storage tests cover it |
| S167 | Routine | Source inspection only | Shared page, seen on iPhone |
| S174 | Bouldering detail | Source inspection only | Shared page, seen on iPhone |
| S211 | Widget: Clear | Applicable earlier automated evidence | Style shown in the app's preview; only Stride was placed on a launcher |
| S212 | Widget: Agenda | Applicable earlier automated evidence | Style shown in the app's preview; only Stride was placed on a launcher |
| S222 | Rest and reminder notifications | Source inspection only | Needs waiting with the screen off; phone check 7 |
| S223 | Old main activity | Source inspection only | No athlete can reach it |
| J06 | Log a treadmill run | Partial verification | Partly walked. Form opened and read on both, not saved: the walker looked for a label that is worded differently |
| J09 | Log a past workout, edit it, delete it | Partial verification | Partly walked. Logging walked on both; opening a workout and the delete question on Android. The change itself rests on the storage tests of 20C |
| J14 | HYROX result | Applicable earlier automated evidence | Earlier evidence only. Needs a race in the past, which the made-up athlete does not have; real-storage journey test rerun in 20C |
| J23 | Update from the previous version | Applicable earlier automated evidence | Earlier evidence only. Android: signed update in run 51860018931. iPhone: storage tests |
| J24 | Health data connected, denied and revoked | Partial verification | Partly walked. Made-up readings shown. Real Health Connect and Apple Health need a phone |
| J25 | Returning after a break | Applicable earlier automated evidence | Earlier evidence only. Simulated in 20E; not walked |
| J27 | Diagnostics exported and reviewed | Partial verification | Partly walked. Review opened; the file was not sent anywhere |
| T05 | Loading | Partial verification | Too short to photograph; iPhone shows one that never ends (FUNC-04) |
| T06 | Error | Partial verification | Refused files and failed writes rest on tests; no fault could be caused without changing the app |
| T13 | Several goals | Partial verification | One strength goal beside several races; two strength goals rest on tests |

## Not used or not finished in 20I, iPhone (52)

| ID | What | 20I | Why |
| --- | --- | --- | --- |
| S003 | Baseline: fill gaps | Source inspection only | iPhone has one baseline page |
| S004 | Baseline: optional assessment | Source inspection only | Not linked from the iPhone set-up |
| S006 | Goal setup 2: approach | Source inspection only | iPhone has one long form instead (S005) |
| S007 | Goal setup 3: week | Source inspection only | iPhone has one long form instead (S005) |
| S008 | Goal setup 4: review and verdict | Source inspection only | iPhone has one long form instead (S005) |
| S009 | Date picker | Source inspection only | The race date uses Apple's picker; seen in other forms only |
| S013 | Preview plan change | Source inspection only | Appears only when the week's review suggests a change; none arose with this data |
| S022 | Rebuild remaining programme | Source inspection only | Appears only after a plan's inputs change |
| S024 | Choose recorded run | Source inspection only | No way in on iPhone (FUNC-07) |
| S033 | Calendar: day details | Source inspection only | The day page did not open from the walker's press |
| S042 | Rebuild for the season | Source inspection only | Appears only when a change of season needs a new plan |
| S051 | HYROX: Result | Applicable earlier automated evidence | Needs a race in the past, which the made-up athlete does not have |
| S063 | Location permission notice | Source inspection only | The simulator's own settings page opened empty, so access could not be refused |
| S086 | Workout and run history | Source inspection only | iPhone has no combined history page; Calendar lists the same |
| S093 | Recorded milestones | Source inspection only | The walker opened Trends instead |
| S103 | Health measure detail | Source inspection only | One reading's own page was not opened |
| S113 | Replace an exercise | Source inspection only | Shared page, seen on Android |
| S116 | End block and round editing | Source inspection only | Shared page, seen on Android; the iPhone block was started but not finished |
| S117 | Runs and stations, one part at a time | Source inspection only | Cannot be reached from practice on iPhone (FUNC-04) |
| S119 | Finish early | Source inspection only | Shared question, seen on Android; the iPhone run of this walk got no Mac |
| S120 | Discard unfinished workout | Source inspection only | Shared question, seen on Android |
| S122 | Write failed: reload | Source inspection only | Needs a failing disk; storage tests cover it |
| S131 | Past workout: conditioning block | Source inspection only | Shared page, seen on Android |
| S133 | Strength workout detail | Applicable earlier automated evidence | Shared page, seen on Android; the iPhone run of this walk got no Mac |
| S134 | Strength workout list | Source inspection only | Shared list, seen on Android |
| S147 | Move or skip a session | Source inspection only | No way in for runs on iPhone (FUNC-07); gym days offered no move here |
| S155 | Strength goal form | Source inspection only | Shared form, seen on Android |
| S193 | Settings: reminders | Source inspection only | iPhone has no reminders |
| S197 | Restore confirmation and result | Partial verification | Only Apple's file page was reached; Apple's picker cannot be driven here. The release tests restore on the simulator |
| S199 | Storage and recording detail | Source inspection only | A part of Settings on iPhone, not opened |
| S200 | Delete local data | Source inspection only | Does not exist on iPhone (PRIV-01) |
| S204 | Widget set-up from the launcher | Source inspection only | Needs a signed build |
| S210 | Widget: Stride | Source inspection only | Needs a signed build; drawn by the release's widget tests |
| S211 | Widget: Clear | Source inspection only | Style shown in the app's preview; only Stride was placed on a launcher |
| S212 | Widget: Agenda | Source inspection only | Style shown in the app's preview; only Stride was placed on a launcher |
| S213 | Lock Screen widget | Source inspection only | Needs a signed build |
| S222 | Rest and reminder notifications | Source inspection only | Needs waiting with the screen off; phone check 7 |
| J04 | Hybrid athlete restores a history and builds a plan | Partial verification | Partly walked. iPhone: data was put in place directly, because Apple's file page cannot be driven here |
| J06 | Log a treadmill run | Partial verification | Partly walked. Form opened and read on both, not saved: the walker looked for a label that is worded differently |
| J08 | Build a timed workout, do it, reuse it | Partial verification | Partly walked. iPhone: live block and favourite seen, end of the block not |
| J09 | Log a past workout, edit it, delete it | Partial verification | Partly walked. Logging walked on both; opening a workout and the delete question on Android. The change itself rests on the storage tests of 20C |
| J11 | Set a strength goal and see it change the programme | Partial verification | Partly walked. iPhone: goal page used, form not opened |
| J14 | HYROX result | Applicable earlier automated evidence | Earlier evidence only. Needs a race in the past, which the made-up athlete does not have; real-storage journey test rerun in 20C |
| J21 | Back up, erase, restore | Blocked | Not possible here. iPhone: Apple's file page cannot be driven, and there is no erase |
| J23 | Update from the previous version | Applicable earlier automated evidence | Earlier evidence only. Android: signed update in run 51860018931. iPhone: storage tests |
| J24 | Health data connected, denied and revoked | Partial verification | Partly walked. Made-up readings shown. Real Health Connect and Apple Health need a phone |
| J25 | Returning after a break | Applicable earlier automated evidence | Earlier evidence only. Simulated in 20E; not walked |
| J27 | Diagnostics exported and reviewed | Partial verification | Partly walked. Review opened; the file was not sent anywhere |
| T05 | Loading | Partial verification | Too short to photograph; iPhone shows one that never ends (FUNC-04) |
| T06 | Error | Partial verification | Refused files and failed writes rest on tests; no fault could be caused without changing the app |
| T08 | Missing permission | Partial verification | The simulator did not show the refused state |
| T13 | Several goals | Partial verification | One strength goal beside several races; two strength goals rest on tests |
