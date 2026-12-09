# 0.22 Part 5A audit reconciliation

Source `28a75779f7be9ee67a305a52d5e372171216d79a`. Status reflects the particular historical claim, including accepted limitations and evidence still needed. The 59 entries in the November remediation ledger and 18 entries in draft PR #52 are counted separately by original ID, even where reports overlap. Battery findings and issue #53 are supplementary and excluded from that count. Merge SHAs are used for work incorporated by squash merge. Test names are anchors for existing evidence. The 5A checks and limits are listed in the [investigation](PART_5A_INVESTIGATION.md).

**0.22 release note (Part 5E).** 0.22.0-test1 / 35 shipped from `ebd22263`. Statuses below describe the 5A baseline. For the current disposition of the H22 findings, see the [5E release record](PART_5E_RELEASE.md#findings-at-release) and the [register](FINDINGS_REGISTER.md#part-5e-disposition-released-in-0220-test1--35). Physical-device items marked U remain unverified.

| Status | Meaning |
| --- | --- |
| V | Resolved and verified by focused tests, current release verification, or direct artifact checks |
| I | Resolved but insufficiently verified for the original scenario |
| P | Partially resolved, with an explicit remaining case |
| O | Confirmed outstanding defect |
| N | No longer applicable as a remediation defect, including accepted product limits and optional parity |
| U | Unconfirmed or requiring physical-device testing |

**Counts across the 77 ledger and PR #52 entries** · 36 verified resolved, 1 resolved with insufficient evidence for the original scenario, 13 partially resolved, 1 outstanding, 17 no longer applicable as defects, and 9 unconfirmed or physical.

The counts and rows describe the audited 0.21 release. In the 5B integration branch, B-01's H22-01 residual and the original-horizon wording in R-03 / H22-03 are corrected. See the [5B implementation and verification](PART_5B_IMPLEMENTATION.md) before treating them as resolved on a published build.

## November source audit and remediation ledger

Sources are the [four audit areas](../audit-2026-11/) and [remediation ledger](../AUDIT_2026-11_REMEDIATION.md). Most original corrections shipped in `60b5201b` (#49). GPX/GPS quality came in `b3c13c32`, design parity improvements in `f3360449`, coaching in `e1f8a020`, and sync/cache changes in `28a75779`.

| ID | Status | Current source and evidence; remaining action |
| --- | --- | --- |
| D-1 | V | `development-assets.py` rejects reused codes with changed bytes. Fresh manifest and APK agree on 34. Development asset suite passed. |
| D-2 | V | `RELEASE_0_21_0.md` and rendered development page agree. Fresh release-note suite passed. |
| D-3 | V | `app/build.gradle` release type, android workflow sign/verify; published APK independently non-debuggable and pin verified. Since 0.22 Part 5D the release type is also R8-optimised and resource-shrunk; the candidate is non-debuggable and verified through the `optimisedTest` variant. |
| B-01 | P | `ActivityDates` and `ActivityLocalDatingTest` fix missing-zone/placeholder behaviour; recorded-offset travel dashboard mismatch reproduced, H22-01. |
| B-02 | V | Weekly review and prediction use `PhysicalRunSessions`; `WeeklyReviewEvidenceTest`, fresh grouping tests and 0.21 gate. |
| A-B1 | V | Android recorder finish gate and 0.19 time-only options; `FinishBeforeGpsLockTest` and recording-quality storage tests. |
| A-B2 | V | Shared auto-pause reliability test, confidence/displacement and replay paths retained; physical auto-pause remains separate. |
| A-B3 | V | `AutoPauseReliabilityTest` verifies timestamp and resumed fix replay. |
| B-03 | V | `HomeCountdownTest` covers race-day and elapsed copy in the current Today design. |
| B-04 | V | Shared distance unit and race-prediction format tests; canonical Android gate. |
| B-05 | P | `MassText` and `GymMassEntryTest` cover actual entry; some programme reference editors explicitly use kg. No evidence of mislabeled units. Defer parity. |
| B-06 | V | `DashboardAnalyticsContractTest` covers deliberately skipped plan entries separately from removed versions. |
| B-07 | V | `WeekAtAGlanceTest` covers duplicate display and linked strength session. |
| C-09 | V | `SharedDashboardScreenTest` and shared Material 3 selection paths; no colour-only selector fallback in the audited period picker. |
| C-01 | V | Goal-card selection and retained scroll automated coverage. Original S24 responsiveness report still U at C-R01. |
| C-02 | V | Onboarding goal card selected semantics and palette tests; same physical limitation. |
| C-03 | V | `CoachActivity` app bar and platform Back use dispatcher; `NavigationBackStackTest`. |
| C-04 | V | Shared pages distinguish host Back from in-content Back; canonical and Android screen gates. |
| C-05 | V | `PrimaryFocusOnboardingTest` verifies Strength lands in the tabbed shell. |
| C-06 | V | Shared shell and 200% canonical checks retain destinations and spoken labels; A-05 remains an understood truncation. |
| C-07 | V | `AppUpdatesCardTest` covers headings/announcements and install retry disclosures. Physical screen-reader cadence remains U. |
| C-08 | V | Saved recording replaces recorder on navigation stack; Android navigation tests. |
| D-4 | P | iOS shared run analysis and comparison shipped. Step-level parity and stale `PLATFORM_PARITY.md` sections require a targeted refresh. |
| D-5 | V | `test-android-gate.py` passed again. Explicitly excluded classes still run in complete ready/main gates. |
| A-R1 | I | `AppleRecordingClock` uses `CLOCK_MONOTONIC_RAW`. Exact 0.21 simulator passed, but locked-screen iPhone time compared to stopwatch is pending. |
| A-R2 | V | `AppleRunRecorder` guards callback engine errors; recording and Native suite evidence. No claim about every hardware exception. |
| A-R3 | N | `SampleSeries` and `SplitCalculator` conservatively omit uncertain splits across breaks. Separate pause/gap semantics would change a metric policy. |
| A-R4 | P | Android foreground discovery, status and delayed-provider suite shipped in 0.21. Apple explicit selection by design. Actual Samsung Health publishing pending. |
| A-R5 | U | Live Apple route buffer/projection in `AppleRecordingScreen` and `AppleRunRecorder`; no physical time or energy profile justifies change. |
| A-R6 | V | Android initial-start failure has empty staging cleanup; see `RunRecordingService` and 0.19 lifecycle report. Preserve recoverable non-empty rows. |
| A-R7 | U | Manual-pause battery, iOS flush cadence and BLE reconnect remain physical/optional; see battery rows A-2, I-1 and I-3. |
| A-R8 | V | Manifest and privacy docs describe foreground-only signed update networking. Older audit prose is historical, not authoritative. |
| A-R9 | N | Apple does not expose Android auto-pause; explicit platform parity backlog. No automatic pause policy change is planned. |
| B-R1 | N | Rebuild-aware history retained, but deciding how superseded slots enter completion denominators is product policy. Existing dashboard uses `DashboardAnalytics.planCompletion`. |
| B-R2 | N | Move availability and choices are constrained scheduling policy, not evidence that a valid session is lost. No new +1-day capability. |
| B-R3 | V | Race day closing pace display and units regression. |
| B-R4 | V | Weekly review with no distance evidence keeps planned load; coaching evidence tests. |
| B-R5 | V | Local-day and weekly-review behaviour covered by dating tests and 4D rollover. Explicit-offset travel residual in B-01. |
| B-R6 | V | Bouldering stop at 24 h with input prompt, existing climbing tests and production source. |
| B-R7 | N | Weekly sends statistic is unused in the audited UI. No counting error observed in rendered stats. |
| B-R8 | V | Warm-up plate steps and kg/lb conversions covered by `GymMassEntryTest` and `MassTextTest`. |
| B-R9 | P | Week strip and countdown anchors exist; still limited cross-host/calendar adjacency coverage. H22-01 for the real date divergence. |
| C-R01 | U | S24 onboarding goal responsiveness. The original scroll and selection defects were corrected in #49, hardware retest outstanding. |
| C-R02 | V | Bounded idle/scroll synchronization for goal assertion; coaching onboarding remains in Android gate. |
| C-R03 | P | Updated Today/Running compositions and saved-route handling. Verify current active-recording escape/return and critical action announcements if touched. |
| C-R04 | U | Settings-to-onboarding Back concern remains unconfirmed. Verify a fresh onboarding path before changes. |
| C-R05 | P | Several glyphs replaced or semantically hidden. Timer settings disclosure remains a reason to run real screen readers; normal test discoverability is not spoken UX. |
| C-R06 | U | Compact calendar target concerns need measured hit bounds and TalkBack on current composition. No confirmed blocked day tap. |
| C-R07 | N | Week dots have semantics. Additional non-colour shape treatment is a visual enhancement outside this checkpoint. |
| C-R08 | U | Strength progression expanded state announcements need human VoiceOver/TalkBack. No blocked action demonstrated. |
| C-R09 | V | Declined install permission gives a recoverable retry/install alternative; `AppUpdatesCardTest`. Device installer remains a hands-on check. |
| D-R1 | P | Fresh fixes, test isolation and separate location invocation improved XCTest. 0.21 exact-head retry needed for different UI automation failures, then main passed. Keep coverage and result bundles. |
| D-R2 | P | Complete 0.21 Android matrix passed and boot retry is bounded. Emulator focus/offline failure cannot be excluded. No new CI policy. |
| D-R3 | P | Step/job limits and result-bundle handling added. macOS runner failures can still occur. Preserve separate location XCTest budget. |
| D-R4 | U | Signing workflow and pin verified. Actual repository environment/ruleset permissions were not audited; owner-controlled scope. No key access or distribution change proposed. |
| D-R5 | N | iOS native navigation is intentionally scheduled for 0.23. Recovery drafts are independent; H22-06 only concerns genuine resource lifetime and was not reproduced through a supported lifecycle in Part 5C. |
| D-R6 | U | Physical platform and accessibility acceptance remains open. Signed in-place Android emulator upgrade from 0.20 is independently proven. |
| D-R7 | V | `UpdateInstaller` hashes the actual copied install bytes before commit. Public release verification passed. |
| D-R8 | N | Unencrypted user exports are explicitly disclosed. Optional encryption would be a separate backup-format/product decision. |

## Post-5B audits in draft PR #52

These reports were read from `b8e1a9e2385a91c9f1891d2ef157da972384fee7`, not assumed to be on main. [Whole app](https://github.com/mmwiza1/Race-day-dreams/blob/b8e1a9e2385a91c9f1891d2ef157da972384fee7/docs/AUDIT_2026-11_FULL_APP.md) · [Running](https://github.com/mmwiza1/Race-day-dreams/blob/b8e1a9e2385a91c9f1891d2ef157da972384fee7/docs/AUDIT_2026-11_RUNNING_PROGRAMMES.md) · [Gym](https://github.com/mmwiza1/Race-day-dreams/blob/b8e1a9e2385a91c9f1891d2ef157da972384fee7/docs/AUDIT_2026-11_GYM_PROGRAMMES.md)

| ID | Status | Current source and conclusion |
| --- | --- | --- |
| A-01 | V | Same as R-01. `PlanFeasibility` conditions unequivocal finish guidance on supported preparation. |
| A-02 | N | D-R5, 0.23 scope. |
| A-03 | N | `AppleSettingsScreen` has backup and retention; full erase via iOS remains documented and supported. No new destructive path proposed. |
| A-04 | P | 0.17 comparison/count-both and 0.21 incremental attribution address practical control. Live writer/parity evidence pending. |
| A-05 | N | Compact title ellipsis does not hide the action or change the semantic target. Verify actual truncation or inaccessible button if reproduced. |
| A-06 | U | Physical resource baseline absent; 4E emulator evidence is a different measurement. |
| R-01 | V | `PlanFeasibility` supported/limited/not-supported wording and 0.20 coaching policy coverage. |
| R-02 | V | Effective running frequency used for coherent intensity; regression preserved in integrated coaching fixtures. See issue #53. |
| R-03 | O | `PlanFeasibility` still reports original horizon as weeks remaining. H22-03. |
| R-04 | P | iOS shows run analysis and comparison, but equivalent step-by-step Android review beyond the summary was not verified. Defer parity unless already wired or a functional break is reproduced. |
| R-05 | N | Post-rebuild ceiling and accepted adaptive progression are documented; current four-week transition protected by coaching simulations. Keep approval and explanation. |
| R-06 | N | Approximate race-readiness benchmarks are intentional heuristics. No universal distance or injury guarantee. |
| R-07 | V | `PhysicalRunSessionsTest` plus reviewed canonical/count-both and source retention tests. Automatic overlap can still be ambiguous; user can reverse. |
| G-01 | P | Shared Strength, workout draft and history improved. Dedicated manual-PB iOS entry parity remains deferred. |
| G-02 | N | Custom exercise volume remains conservatively unclassified when canonical allocation is unavailable. Defer domain policy. |
| G-03 | N | Conflict without available days is a real constraint. Existing warnings and manual choices preserve user control; optional scheduling UX outside 0.22. |
| G-04 | N | `StrengthWorkoutBudget` is a time estimate; equipment waits are outside its model. |
| G-05 | N | Climbing and strength evidence are intentionally distinct. Optional qualitative readiness context is deferred. |

## Battery-audit and issue reconciliation

| Source | Status | Current reconciliation |
| --- | --- | --- |
| Battery A-1, S-1 | V | Android notification publish gate and `IncrementalRoutePoints`; do not reintroduce reposting or hydration. |
| Battery A-2, I-1, I-3 | U | Paused wake lock, one-second iOS staging and BLE dropout require hardware battery/reliability evidence. Preserve integrity and timely recovery. |
| Battery A-3–A-6, I-2, I-4, I-6, S-3, S-4, S-6 | N | Previously efficient architecture, not defect findings. 0.19 recorder revisions are the current reference; teardown hypothesis H22-06 is separate. |
| Battery A-7 | V | Scheduled/permission-safe reminders preserved. The Android destination handoff (H22-02) was corrected in Part 5C and verified at the notification boundary on API 28. |
| Battery A-8, S-2, S-5 | P | 0.21 removes repeated route hydration, provider scans and broad decode work. Inconclusive cold/warm rendering and iOS benchmarks are measurement limits. |
| Battery A-9 | V | No polling or screen-on requirement. Opt-in update networking is disclosed and allowed. |
| Battery I-5 | V | `AppleGymScreen` drives workout visibility and closes its observer on disposal. |
| Issue #53 coaching, gym, diagnostics and duplicates | P | 0.17 corrected issue paths and delivered reviewable duplicate selection, diagnostics, multiple muscle-group generation, no-equipment choice, treadmill, scheduled workout controls and the targeted catalogue additions. 0.18 superseded Settings default policy with amber and preserves individual choices. 0.20 delivered scoped Save exercise/Finish workout and compact rows. No mandate to add every requested variation. Future custom strength functionality, soldier get-up verification, and additional diagnostic categories remain backlog. |
| Issue #54 / outstanding GPS | U | 0.19 addressed measured failure mechanisms and introduced recording evidence/diagnostic protections. Exact cause of November Galaxy events and outdoor hardware acceptance remain unverified. |
