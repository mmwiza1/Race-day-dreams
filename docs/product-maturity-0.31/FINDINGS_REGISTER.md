# 0.31 findings register

Original texts: technical audit `619465d6:docs/post-0.26-product-assurance/`, interactive audit
`ba9a1899:docs/post-0.26-interactive-product-review/`. Every status below was checked against the code at
`24f510c7d` (0.30) and this branch, not taken from an earlier register.

**Resolved** means fixed and tested in software. Nothing here has been checked on a physical device.

## Audit findings assigned to 0.31

| Ref | Sev. | Original problem | Now | Status | Checkpoint | Accept when | Limits |
| --- | --- | --- | --- | --- | --- | --- | --- |
| PA26-013 | Low | `docs/PLATFORM_PARITY.md` was stale: it listed features as missing that iPhone has | Rewritten from the current routes and screens, with the real gaps | Resolved | 14A | Each row names code that exists | A person keeps it current; no automatic check |
| PA26-014 | Low | F26-17 meant two things in the 0.26 register | The second meaning is now F26-30, with a note | Resolved | 14A | One meaning per number | – |
| PA26-018 | Medium (debt) | Android and iPhone had separate code for the same strength jobs: live workout storage, and the past-workout form | Storage: Android now runs the shared code; about 750 duplicate Java lines removed. Form: still two (`HistoricalStrengthWorkoutForm.kt` 1,069 lines, `SharedHistoricalStrengthLog.kt` 480) | Outstanding, half done | 14A storage, 14B form | One form on both platforms, with the Android form tests passing | Android's Java backup reader for this data remains (TD-02) |
| PA26-019 | Medium | iPhone's past-workout log cannot mark a drop set, copy earlier sets, use the last weights, swap an exercise or edit session details | Reproduced: `SharedHistoricalStrengthLog.kt:220` only keeps an existing drop-set mark | Outstanding | 14B | The same jobs work on both, from one form | Fixed by finishing PA26-018 |
| PA26-021 | Low | The version is written many times in `android.yml` | Reproduced: 8 artifact names still say `0.30.0-test1` | Outstanding | 14E | One place to change; names derived from it | The gate test pins today's text and must change too |
| PA26-022 | Low | CI fails for outside reasons: rate limits, download timeouts, empty bot runs | Reproduced in the 0.30 release (a Gradle download timeout, three cancelled Apple jobs) | Outstanding | 14E | Downloads retried or cached; causes told apart from real failures | GitHub's macOS supply is outside our control |
| PA26-023 | Medium | iPhone lacks programme adjustment proposals, the long-run durability card, health trends and saving runs to Apple Health | Reproduced; none is wired on iPhone | Outstanding | 14B | See the 14B scope in PLATFORM_PARITY_MATRIX.md | Health trends and Apple Health writing need a real iPhone to accept |

## Carried-over items

| Item | Status | What is known | Next |
| --- | --- | --- | --- |
| USER-BUG-001, Health Connect import on the Galaxy S24 | Requires physical-device verification | Fix and diagnostics shipped in 0.26.1. No successful import on that phone has been recorded | Owner: `docs/health-connect-diagnostics-0.26.1/PHYSICAL_DEVICE_ACCEPTANCE.md` |
| PA26-003, rope pulls and rower as strength sets | Mitigated | Four Q-Rope exercises are chosen automatically; hand-over-hand pulls and rower sets are not, by decision | Review in 14D |
| PA26-004, few bodyweight options for some muscles | Mitigated | A catalogue limit. Pike push-up, dip, towel row, bodyweight triceps extension and towel curl are proposed | With Codex's catalogue work (PR #87); not 0.31 code |
| Android 17 | Requires physical-device verification | The app targets API 35 and is tested on 28, 35 and 36. Nothing has run on 17 | Owner device, or an API 37 emulator in 14E if one is available |
| GPS permission on a phone | Requires physical-device verification | Emulator tests cover the flow | Owner |
| Android widgets | Requires physical-device verification | Tested on emulators; not on a phone's launcher | After the 14C redesign, once |
| iPhone widget distribution | Outstanding: signing restriction | The widget needs an App Group in the signature, so it is left out of the published IPA. The app itself does not need it | 14C decision; WIDGET_ARCHITECTURE_REVIEW.md |
| iPhone recording recovery | Requires physical-device verification | PA26-005 fixed in 0.27: with fewer than two GPS points the time is still saved | Real iPhone |
| iPhone diagnostics | Outstanding | **New detail:** shared code reports events, but iPhone never installs a receiver, so every event is dropped. The exported report has only app, permission and recording facts | 14B, first item |
| Apple CI reliability | Mitigated | Two causes, listed in TEST_RELIABILITY_REGISTER.md | 14E |
| Android test isolation | Resolved | 23 test files deleted the database under a possible late reader. All use one safe reset now, with a test of the race | Full matrix in 14E |
| TalkBack, VoiceOver, phone performance | Requires physical-device verification | Automated checks only | Owner |

## Found during 14A

| Ref | Sev. | Problem | Status |
| --- | --- | --- | --- |
| PM31-01 | Low | The calendar regrouped the whole run history for each of its 42 days, while drawing | Resolved; PERFORMANCE_BASELINE.md |
| PM31-02 | Medium | iPhone drops all shared diagnostic events (above) | Outstanding, 14B |
| PM31-03 | Low | A new database table could reach a release with nobody deciding how its upgrade is tested | Resolved; RELEASE_FIXTURE_PLAN.md |
| PM31-04 | Low | iPhone has no planned-step review on a finished structured run (`StructuredRunSection` is Android only) | Outstanding, 14B |
