# 20A: baseline and history

## What was audited

| Item | Value |
| --- | --- |
| Published version | 0.35.0-test1, version code 52, 25 December 2026 |
| Release commit | `b52f5b55026e915cfa0367488841e88588384ee0` (PR #108) |
| Commit that was built and tested | `a080a7e6a37c7a67791c82150be6bacf9d5ffa73`; same contents as the release commit |
| `main` when the audit began | `11d8eac65f25f5d0512abf8f3ae5c1a258b54744` (PR #109) |
| Difference between `main` and the release | Three documents only: `CONTINUE_CODEX.md` and two files in `docs/hyrox-0.35/`. No app code |
| Android app | 37,779,929 bytes, SHA-256 `6e81a4c1a480bd0b938ef53e256e6f1098bcc20a644789d756c89ebd77dd7fd0` |
| iPhone app | 64,243,715 bytes, SHA-256 `42a776791a6196fc3f0975e2526adb82311fbd3c7f6a29542eff2832040cc9a0` |
| iPhone app with widgets | 64,958,748 bytes, SHA-256 `f0ffe4e9869bc78ef385b87e5cabf4ec9aebd53e10ca669b9ccfb95af6bccd5c` |
| Database schema, backup format | 25, 18 |

The published Android file above, not a new build, is the app used for every interactive check.
No production file is changed on the audit branch. Audit code is under `scripts/audit/` and in
three test files named `Audit…035…Test.kt`, which do nothing unless an environment variable is set.

## Environment

| Item | Value |
| --- | --- |
| Android | Emulator, Android 9 (API 28), 1080 × 1920 at 420 dpi (411 × 731 dp), software emulation without hardware acceleration |
| Consequences | No timing on it is evidence about a phone. No Health Connect provider, no Google services, no Android 13+ permission prompts |
| iPhone | No Mac or simulator here. iPhone evidence is the simulator run 51845454330 on the released source (36 tests passed) plus source reading |
| Physical phones and watches | None. Nothing in this audit is a physical-device result |

## Evidence words

| Word | Meaning |
| --- | --- |
| Interactive | Done by hand on the published Android app in the emulator |
| Automated, production storage | A test using the app's real database code, or the release run on the released source |
| Automated, isolated | A test of one part with stand-ins |
| Prior evidence | An earlier check that still applies because the code is unchanged |
| Source only | Read, not run |
| Partial, Not verified, Blocked | As they say; the reason is given |

Reading source never counts as interactive coverage.

## Earlier findings, checked again

The post-0.26 audits left 30 technical (PA26) and 34 interactive (UX26) findings; 0.31 added PM31-01 to PM31-17.

| Group | Position at 0.35 |
| --- | --- |
| Resolved, with tests that still pass on the released source | PA26-001, 002, 005 to 016, 018 to 021, 024 to 030; UX26-001 to 034 except those named below; PM31-01 to 17 |
| Mitigated, limit remains | PA26-003 (hand-over-hand pulls and rower sets are not chosen automatically, by decision); PA26-004 (few bodyweight pulling and arm options); PA26-022 (outside causes of CI failure) |
| Resolved since 0.31 | PA26-023 (health trends and saving runs on iPhone, 0.32) |
| Waiting for a phone | USER-BUG-001 (Health Connect on the Galaxy S24), Android 17, Apple Health, GPS permission, widgets on a launcher, TalkBack and VoiceOver, battery |
| Regressions of closed findings | None confirmed. NAV-01 and NAV-05 affect programmes from the current generator; when they first appeared was not established |

"Resolved" rests on the register of each release and on its tests passing in run 51845454344 on the
released source. Items marked interactive in the coverage matrix were also seen again in the app.

## Added since the last full audit

| Release | Added |
| --- | --- |
| 0.27 to 0.31 | Correction of saved sets, several races, coordination across sports, check-in, climbing projects, gym colour grades, plate calculator, glossary, three widget designs with set-up |
| 0.31.1 | 200 more exercises, a picture for every exercise, new Progress screens |
| 0.32 | Sleep, resting heart rate, variability and other health readings; write-back; build once and promote |
| 0.33 | Strength goals with feasibility and programme changes |
| 0.34 | Structured conditioning, several measures per set, templates |
| 0.35 | HYROX: divisions, programme, mixed workouts, pacing, results |

## Checkpoint 20I: devices and runs

Same published release, same commits. The files were downloaded from the release page and checked by SHA-256 before every walk.

| | Android | iPhone |
|---|---|---|
| Device | Emulator, Android 15 (API 35) | iPhone 17 and iPhone SE (3rd generation) simulators, iOS 26.5 |
| File | The signed APK | The simulator build made for the release; unsigned |
| Data | Empty; 26 weeks; five years, all invented | The same |

Runs of `audit-walks.yml` (16; 29 Android jobs with about 9 hours in all, 21 iPhone jobs with about 8 hours 35 minutes; no release checks were run): 51935639748, 51936890193, 51938696652, 51939367843, 51940010307, 51942294257, 51944172522, 51945096031, 51945668528, 51948764204, 51949722423, 51951203450, 51951362213, 51952472837, 51954605061, 51955154773.
Pictures are kept by GitHub for a limited time; the ones that matter are in `screenshots/20i`.
