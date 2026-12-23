# 0.31 findings register

Original texts: technical audit `619465d6:docs/post-0.26-product-assurance/`, interactive audit
`ba9a1899:docs/post-0.26-interactive-product-review/`. Every status below was checked against the code at
`24f510c7d` (0.30) and this branch (updated in 14B), not taken from an earlier register.

**0.31.0-test1 / 46 is published** (PUBLICATION_EVIDENCE.md).

**Resolved** means fixed and tested in software. Nothing here has been checked on a physical device.

## Audit findings assigned to 0.31

| Ref | Sev. | Original problem | Now | Status | Checkpoint | Accept when | Limits |
| --- | --- | --- | --- | --- | --- | --- | --- |
| PA26-013 | Low | `docs/PLATFORM_PARITY.md` was stale: it listed features as missing that iPhone has | Rewritten from the current routes and screens, with the real gaps | Resolved | 14A | Each row names code that exists | A person keeps it current; no automatic check |
| PA26-014 | Low | F26-17 meant two things in the 0.26 register | The second meaning is now F26-30, with a note | Resolved | 14A | One meaning per number | – |
| PA26-018 | Medium (debt) | Android and iPhone had separate code for the same strength jobs: live workout storage, and the past-workout form | Storage shared in 14A. One form since 14B (`SharedHistoricalStrengthForm.kt`); both old ones are gone | Resolved | 14A, 14B | One form on both platforms, with the Android form tests passing | Android's Java backup reader for this data remains (TD-02) |
| PA26-019 | Medium | iPhone's past-workout log could not mark a drop set, copy earlier sets, use the last weights, swap an exercise or edit session details | All present, from the one form. HISTORICAL_STRENGTH_PARITY_REPORT.md | Native validation passed: log, edit and delete on the simulator | 14B | The same jobs work on both, from one form | Simulator test updated for 14E |
| PA26-021 | Low | The version is written many times in `android.yml` | The version lives in `app/build.gradle`; workflows contain none, and a test enforces it | Automated validation passed | 14E | One place to change; names derived from it | The gate test pins today's text and must change too |
| PA26-022 | Low | CI fails for outside reasons: rate limits, download timeouts, empty bot runs | Downloads are retried a fixed number of times; cheap release checks run first; only failed jobs are repeated. RELEASE_ENGINEERING.md | Mitigated | 14E | Downloads retried or cached; causes told apart from real failures | GitHub's macOS supply is outside our control |
| PA26-023 | Medium | iPhone lacks programme adjustment proposals, the long-run durability card, health trends and saving runs to Apple Health | Proposals and durability card added. The other two are documented exclusions for 0.31 | Mitigated | 14B | Equivalent iPhone behaviour or a documented exclusion | Both in the 0.32 investigation backlog. Saving to Apple Health needs write permission and a real iPhone; APPLE_HEALTH_AND_RECORDING_RELIABILITY.md |

## Carried-over items

| Item | Status | What is known | Next |
| --- | --- | --- | --- |
| USER-BUG-001, Health Connect import on the Galaxy S24 | Requires physical-device verification | Fix and diagnostics shipped in 0.26.1. No successful import on that phone has been recorded | Owner: `docs/health-connect-diagnostics-0.26.1/PHYSICAL_DEVICE_ACCEPTANCE.md` |
| PA26-003, rope pulls and rower as strength sets | Mitigated | Four Q-Rope exercises are chosen automatically; hand-over-hand pulls and rower sets are not, by decision | Review in 14D |
| PA26-004, few bodyweight options for some muscles | Mitigated | A catalogue limit. Pike push-up, dip, towel row, bodyweight triceps extension and towel curl are proposed | With Codex's catalogue work (PR #87); not 0.31 code |
| Android 17 | Requires physical-device verification | The app targets API 35 and is tested on 28, 35 and 36. Nothing has run on 17 | Owner device, or an API 37 emulator in 14E if one is available |
| GPS permission on a phone | Requires physical-device verification | Emulator tests cover the flow | Owner |
| Android widgets | Requires physical-device verification | Tested on emulators; not on a phone's launcher | Redesigned in 14C.2; owner checks once after publication |
| iPhone widget distribution | Implemented; physical-device verification outstanding | Two IPAs by owner decision: standard without the widget, and an experimental one with it | Both files built and checked in 14E; owner tries signing. WIDGET_PLATFORM_FEASIBILITY.md |
| iPhone recording recovery | Requires physical-device verification | Time-only saving fixed in 0.27. Five more defects fixed in 14B: APPLE_HEALTH_AND_RECORDING_RELIABILITY.md | Real iPhone |
| iPhone diagnostics | Resolved in software | Events are kept and exported since 14B; APPLE_DIAGNOSTICS_SPECIFICATION.md | Built and started on the simulator; next, a real iPhone |
| Apple CI reliability | Mitigated | Two causes, listed in TEST_RELIABILITY_REGISTER.md. Since 0.31 a merge no longer repeats a passed simulator suite | GitHub's supply of Macs stays outside our control |
| Android test isolation | Resolved | 23 test files deleted the database under a possible late reader. All use one safe reset now, with a test of the race. A second reader, in the app itself, was fixed in 14E (PM31-14) | Full suite passes on Android 9, 15 and 16 |
| TalkBack, VoiceOver, phone performance | Requires physical-device verification | Automated checks only | Owner |

## Found during 14A

| Ref | Sev. | Problem | Status |
| --- | --- | --- | --- |
| PM31-01 | Low | The calendar regrouped the whole run history for each of its 42 days, while drawing | Resolved; PERFORMANCE_BASELINE.md |
| PM31-02 | Medium | iPhone dropped all shared diagnostic events | Resolved in 14B |
| PM31-03 | Low | A new database table could reach a release with nobody deciding how its upgrade is tested | Resolved; RELEASE_FIXTURE_PLAN.md |
| PM31-04 | Low | iPhone had no planned-step review on a finished structured run | Resolved in 14B; one shared section on both |

## Found during 14B (all iPhone, all fixed)

"Fixed" means in code, with tests where the rule is shared; the shared tests pass on the iPhone simulator. The parts
that need real GPS, Apple Health records or an interrupted recording have not run on an iPhone.

| Ref | Sev. | Problem |
| --- | --- | --- |
| PM31-05 | Medium | One unusual Apple Health record failed every import |
| PM31-06 | Medium | Losing location access during a run ended the route for good, without saying so |
| PM31-07 | Medium | One unreadable interrupted recording stopped the app from opening |
| PM31-08 | Low | The run page showed old values after a correction, and stayed open after the run was deleted |
| PM31-09 | Low | An Apple Health failure was described as a local data failure |
| PM31-10 | Low | **Allow location access** did nothing after a refusal |
| PM31-11 | Low | A failed discard left a run on screen with recording already stopped |

## Found during 14C.2

| Ref | Sev. | Problem | Status |
| --- | --- | --- | --- |
| PM31-12 | Low | The Calendar and the widget could disagree about which strength session a day's link opened | Fixed; one shared rule |
| PM31-13 | Low | The handover said a Linux task type-checks iPhone Kotlin. That task is skipped on Linux, so nothing was checked | Corrected; the native compiler now does it, see CONTINUE_CODEX.md |

## Found during 14E

| Ref | Sev. | Problem | Status |
| --- | --- | --- | --- |
| PM31-14 | Medium | Tidying warm-up progress in the background had no error handling. If the app's data was being reset at that moment, the app could crash. Older than 0.31; found by CI on Android 16. Discarding a climb and choosing grades had the same gap | Fixed. Failures are recorded or shown; `PreparationSettingsFailureTest` fails on the old code |
| PM31-15 | Low | The widget preview could keep old text after a system setting changed. Found by lint | Fixed |
| PM31-16 | High | The new widgets used a text setting that Android accepts only from version 12, so pages with centred text would not draw on Android 9 to 11. Found by CI on Android 9 before release | Fixed: centring is in the layout file. `everyPageSurvivesTheLauncherAndFitsLargeText` covers it on Android 9 |
| PM31-17 | Medium | iPhone: the weight and reps boxes in the strength table had no spoken name, so VoiceOver read an empty box as nothing. Compose on iPhone ignores the text that names it on Android. Older than 0.31 in live workouts; the shared past-workout form brought it there too. Found by the iPhone UI test | Fixed: the name and value are given separately on iPhone |
