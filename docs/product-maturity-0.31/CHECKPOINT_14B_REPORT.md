# 0.31 checkpoint 14B report

Draft PR [#90](https://github.com/mmwiza1/Race-day-dreams/pull/90), branch `feature/0.31-product-maturity`, on top of
14A (`8b76a4f07`). 23 December 2026. Version (0.30.0-test1 / 45), schema (21) and backup format (15) unchanged.
No release CI, merge or publication.

**The iPhone work has not been compiled by Xcode or run.** It was type-checked on Linux against stand-in Apple
libraries. Rules that matter are in shared code and tested there.

## Findings

| Ref | Result |
| --- | --- |
| PA26-018, two implementations of strength logging | Resolved: one form, after 14A's shared storage |
| PA26-019, iPhone past-workout log lacks actions | Resolved in shared code; first iPhone run in 14E |
| PA26-023, iPhone lacks proposals, durability, trends, saving to Apple Health | Mitigated: first two added, last two documented exclusions |
| PM31-02, iPhone drops diagnostic events | Resolved |
| PM31-04, iPhone lacks planned-step review | Resolved |
| PM31-05 to 11, seven iPhone defects found here | Fixed; FINDINGS_REGISTER.md |

## What changed

| Area | Summary | Detail |
| --- | --- | --- |
| Diagnostics | One store on both platforms: 500 events, 14 days, 512 KB, kept on the phone, never sent, never in backups. Review, export and clear in Settings | APPLE_DIAGNOSTICS_SPECIFICATION.md |
| Past workouts | One form; iPhone gains drop sets, copying, last weights, changing exercise, session details | HISTORICAL_STRENGTH_PARITY_REPORT.md |
| Run detail | iPhone gains per-mile splits, laps, planned-step review, planned against actual, linked results, proposals, plan linking, assessment, durability, source and measurements. Unknown stays unknown, never zero | PLATFORM_PARITY_MATRIX.md |
| Apple Health | Unusual records are left out one by one; honest errors; last import shown; full import | APPLE_HEALTH_AND_RECORDING_RELIABILITY.md |
| Recording | Route resumes when location access returns; a damaged recording cannot block opening; discard stores first | Same |
| Accessibility | Shared form: headings, announced errors, 48 dp controls at doubled text, tested. Import status and restored drafts announced | – |

## Tests

| Check | Result |
| --- | --- |
| Shared JVM tests | 1,895 passed: domain 989, storage 749, UI 130, health 27 (1,831 in 14A, which did not count health) |
| Java suites, schema, CI gate, upgrade snapshot, release notes, artwork, formatting | Passed |
| Android emulator, API 28 | 178 of 179 passed: 33 whole classes and two screenshot tests. One passed only on its second run and one did not finish; both below |
| iPhone main code, all four modules; domain and UI tests | Type-checked on Linux; not run |
| iPhone storage and health tests | Not type-checked: the Linux check cannot build two older test files |
| Library advisories | 124 release libraries, none with a known flaw in OSV; limits in TECHNICAL_DEBT_REGISTER.md |

**Emulator notes.**

- `StrengthAnalyticsScreenTest.recordedEvidenceAndDisclosuresAtDoubleText` failed once after a tap had no effect,
  then passed. 14B does not change that screen. Cause not proven; watch it in 14E.
- `capturesCurrentBuildScreensAndVerifiesCoachingNavigation`, a long screenshot tour, never finished here. It timed
  out at line 816, then line 900. The 14A code timed out too, at line 874. The step moves and the older code fails
  as well, so this points to emulator speed. **It must pass in 14E.**
- The other 37 `CoachingScreenshotTest` tests were not run: about 8 minutes each here.
- The upgrade rehearsal from published 0.30 was not repeated. 14B changes no table or migration, and the upgrade path
  and published backup tests passed.

**Tests changed on purpose:** two Apple Health storage tests expected a contradictory record to fail the whole
import. They now expect it to be left out, the kept data unchanged and valid records saved.

## Size

Release APK signed with a throwaway key: 29,986,921 bytes, against 29,970,537 for 0.30 signed the same way:
+16,384 bytes (0.05%). The IPA needs a Mac to measure.

## Still open

- Xcode build, linking and simulator tests; the rewritten Swift past-workout test. 14E.
- Real iPhone: background GPS, recovery, Apple Health, VoiceOver, re-signing.
- Real Android: USER-BUG-001, Android 17, GPS permission, widgets, TalkBack.
- Production-signed upgrade; API 35 and 36; the full Android suite. 14E.
- Upgrade script on slow machines: cause confirmed, fix proposed in TEST_RELIABILITY_REGISTER.md, not made.
- Android's second backup reader (TD-02) and strength programme storage (TD-01).
