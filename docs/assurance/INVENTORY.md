# Coverage inventory

The complete list is [coverage.csv](coverage.csv): one row for each feature, page and journey, with the last evidence on each platform, the version it was seen in, what
changed since, the states to cover, what needs a phone, and the reason for each gap.

It continues the audit's lists ([features](../post-0.35-comprehensive-product-audit/INVENTORY.md), [pages](../post-0.35-comprehensive-product-audit/SCREENS.md),
[journeys](../post-0.35-comprehensive-product-audit/JOURNEYS_20I.md)), with the same numbers.

## State after campaign 001, on 0.39.0

| | Count |
| --- | ---: |
| Features | 51 |
| — changed since 0.39.0 | 0 |
| Pages, dialogs and other surfaces | 178 |
| — never walked on at least one platform | 26 |
| — walked, but their feature has changed since that walk | 0 |
| — evidence may still count, if unchanged code is proved | 152 |
| Journeys | 28 |
| — not yet finished on both platforms | 9 |

`python3 scripts/audit/coverage.py` prints these figures and refuses a wrong list. After editing a row, run it with `--write`.

`android_later_walk` and `iphone_later_walk` name the last version in which the page was really opened; a walk does not mean every state was seen. Pictures and runs of 0.39.0:
[pictures.csv](campaign-001/data/pictures.csv). Rows D01 to D28 are questions the campaign found in the source. Most of the pages "never walked" are such questions on iPhone, known from tests only.

## Pages never walked on at least one platform

| Page | Platform | Reason recorded |
| --- | --- | --- |
| S013 Preview plan change | Android and iPhone | Android: Android: Android: Android: Appears only when the week's review suggests a change; none arose with this data; iPhone: Appears only when the week's review suggests a change; none arose with this data; iPhone: Android: Appears only when the week's review suggests a change; none arose with this data; iPhone: Appears only when the week's review suggests a change; none arose with this data; iPhone: Android: Android: Appears only when the week's review suggests a change; none arose with this data; iPhone: Appears only when the week's review suggests a change; none arose with this data; iPhone: Android: Appears only when the week's review suggests a change; none arose with this data; iPhone: Appears only when the week's review suggests a change; none arose with this data; iPhone: Android: Android: Android: Appears only when the week's review suggests a change; none arose with this data; iPhone: Appears only when the week's review suggests a change; none arose with this data; iPhone: Android: Appears only when the week's review suggests a change; none arose with this data; iPhone: Appears only when the week's review suggests a change; none arose with this data; iPhone: Android: Android: Appears only when the week's review suggests a change; none arose with this data; iPhone: Appears only when the week's review suggests a change; none arose with this data; iPhone: Android: Appears only when the week's review suggests a change; none arose with this data; iPhone: Appears only when the week's review suggests a change; none arose with this data |
| S042 Rebuild for the season | Android and iPhone | Android: Android: Android: Android: Appears only when a change of season needs a new plan; iPhone: Appears only when a change of season needs a new plan; iPhone: Android: Appears only when a change of season needs a new plan; iPhone: Appears only when a change of season needs a new plan; iPhone: Android: Android: Appears only when a change of season needs a new plan; iPhone: Appears only when a change of season needs a new plan; iPhone: Android: Appears only when a change of season needs a new plan; iPhone: Appears only when a change of season needs a new plan; iPhone: Android: Android: Android: Appears only when a change of season needs a new plan; iPhone: Appears only when a change of season needs a new plan; iPhone: Android: Appears only when a change of season needs a new plan; iPhone: Appears only when a change of season needs a new plan; iPhone: Android: Android: Appears only when a change of season needs a new plan; iPhone: Appears only when a change of season needs a new plan; iPhone: Android: Appears only when a change of season needs a new plan; iPhone: Appears only when a change of season needs a new plan |
| S103 Health measure detail | Android | Android: Needs sleep or heart readings, which backups leave out; check on a phone |
| S116 End block and round editing | iPhone | iPhone: iPhone: iPhone: iPhone: Shared page, seen on Android; the iPhone block was started but not finished |
| S122 Write failed: reload | Android and iPhone | Android: Failed writes: 200 of 200 handled in tests; iPhone: Same shared code; failed writes in tests |
| S204 Widget set-up from the launcher | iPhone | iPhone: iPhone: iPhone: iPhone: Needs a signed build |
| S210 Widget: Stride | iPhone | iPhone: iPhone: iPhone: iPhone: Needs a signed build; drawn by the release's widget tests |
| S213 Lock Screen widget | iPhone | iPhone: iPhone: iPhone: iPhone: Needs a signed build |
| S222 Rest and reminder notifications | iPhone | iPhone: iPhone: iPhone: iPhone: Needs waiting with the screen off; phone check 7 |
| S223 Old main activity | Android | Android: No athlete can reach it |
| D01 Delete a body measurement | Android | Android: tests only |
| D02 Run Now: repeat a group | Android and iPhone | Android: tests only; iPhone: tests only |
| D03 Remove the raw detail of a recording | Android and iPhone | Android: tests only; iPhone: tests only |
| D05 Replace one session after a check-in | Android and iPhone | Android: tests only; iPhone: tests only |
| D06 Remove a local recording | Android and iPhone | Android: tests only; iPhone: tests only |
| D07 Choose easy instead of the planned run | Android and iPhone | Android: tests only; iPhone: tests only |
| D09 Delete own gym grades | Android and iPhone | Android: tests only; iPhone: tests only |
| D13 Remove exported data from the health app | Android and iPhone | Android: tests only; iPhone: tests only |
| D14 Remove a block from a workout | Android and iPhone | Android: tests only; iPhone: tests only |
| D18 Remove one set | iPhone | iPhone: tests only |
| D19 Reload the saved workout after a conflict | Android and iPhone | Android: tests only; iPhone: tests only |
| D22 Delete a programme preview | Android and iPhone | Android: tests only; iPhone: tests only |
| D24 Delete an older personal best | Android and iPhone | Android: tests only; iPhone: tests only |
| D25 Remove an entered race result | Android and iPhone | Android: tests only; iPhone: tests only |
| D26 Discard an interrupted recording | Android and iPhone | Android: tests only; iPhone: tests only |
| D27 Choose how long recordings are kept | Android and iPhone | Android: tests only; iPhone: tests only |

## Journeys not finished on both platforms

| Journey | Android | iPhone | What is missing |
| --- | --- | --- | --- |
| J08 Build a timed workout, do it, reuse it | Finished | Partly walked | iPhone: Built with blocks, started, first block; end of the block not reached by the walk |
| J09 Log a past workout, edit it, delete it | Partly walked | Finished | Android: Logged and opened on screen; the deletion's effect by storage test |
| J14 HYROX result | Tests only | Tests only | Android: Needs a race in the past; storage tests; iPhone: Needs a race in the past; storage tests |
| J21 Back up, erase, restore | Partly walked | Partly walked | Android: Back up and restore walked in every part; erase: question opened, kept. Erasing by tests; iPhone: Backup page, file picker and erase question; the built-in history does not come from a backup file. Restoring by tests |
| J22 Widget is set up and matches the app | Finished | Tests only | iPhone: Widgets need a signed build; the set-up page in the app was walked |
| J23 Update from the previous version | Finished | Tests only | iPhone: No signed iPhone build exists; every change of the database by tests |
| J24 Health data connected, denied and revoked | Partly walked | Partly walked | Android: Invented readings and permission page. Real Health Connect needs a phone; iPhone: Invented readings on all health pages; Apple's permission question needs a phone |
| J25 Returning after a break | Tests only | Tests only | Android: Simulated seasons: 25E-COACHING.md; iPhone: Simulated seasons: 25E-COACHING.md |
| J27 Diagnostics exported and reviewed | Partly walked | Partly walked | Android: Report opened and clearing asked; nothing sent anywhere; iPhone: Report opened and clearing asked; nothing sent anywhere |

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
| Android 9, 15, 16 | M1 | 0.39.0, suites and walks | – |
| iPhone 17 simulator | M2 | 0.39.0 | iPad and sideways not covered |
| Linked features | M4 | 0.39.0, change, reopen and undo | – |
| Data | M5 | 0.39.0, 25 old forms, damage, stops, full phone | Phone to phone, both ways |
| Updates | M6 | 0.39.0 from 33 older versions, back to 0.15.1 | iPhone: no signed app |
| Interruption | M7 | 0.39.0, stops and restarts | Low memory on a phone |
| Coaching | M9 | 0.39.0, 20 athletes to 52 weeks | Real athletes |
| Accessibility tools | M10 | 0.39.0 | – |
| TalkBack, VoiceOver, keyboard | M10 | **None** | Needs a person |
| Speed | M12 | 0.39.0, emulator | Phone; battery |
| Library vulnerabilities | M14 | 0.39.0 | Kotlin build tool notice, until 2.5 |
| Do the tests work? | M16 | 16 faults and 11 release faults | Five gaps: C1-24 |
| Real phone | M17 | **No results in the documents since 0.26.1** | The checklist |

## Keeping it true

A pull request that adds, removes, renames or changes a feature, page, state or journey changes [the list](coverage.csv) **in the same pull request**:

1. Add or change the row. In `changed_since`, add the version to the feature and to its pages.
2. After a walk, write the version in `android_later_walk` or `iphone_later_walk`. Reading code or a passing test is not a walk.
3. Run `python3 scripts/audit/coverage.py --write` and correct the table above.

CI checks that the list is consistent. It cannot know that a page is missing from it: that is the author's duty, and part of every review.
The campaign behind this state: [campaign 001](campaign-001/README.md).
