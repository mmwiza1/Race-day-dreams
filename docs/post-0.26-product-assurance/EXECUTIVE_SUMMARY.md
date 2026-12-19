# Executive summary — post-0.26 product assurance audit

**Baseline:** 0.26.0-test1 / 39, production merge `3ac6a252`, documentation `17f1f880`. **Branch:** `audit/post-0.26-product-assurance`, draft PR #72. No production code was changed.

## Overall

Race Day Dreams is in a good state for real-world use. The data layer is the strongest part. Across 600 malformed backups, nine journeys, editing, deletion and drafts, no executed scenario lost or changed user data. Every analytics path agreed with independently calculated results. No security vulnerability was confirmed, and nothing previously resolved has regressed.

The weaknesses are in **coaching after change** and in **communicating what was generated**:

- **One High finding (PA26-025).** Regenerating a running plan right after a race schedules a tempo the next day and a ~20 km long run within a week, which contradicts the app's own post-race advice.
- **Mid-block changes** to a marathon plan remove the race-specific phase (PA26-026).
- **Light-load lifters** (≤ 9.5 kg) never get a load increase (PA26-027).
- **Generated gym sessions** are often much shorter than requested; the preview shows the requested time, and the note blames equipment (PA26-001, PA26-002).
- **Home users** get an empty replacement list in Gym Now (PA26-028).
- **Bouldering** works reliably but is hard to find and isolated from the rest of the training week (PA26-008, 009, 010).

## Numbers

- 89 features inventoried: 44 executed, 26 CI-executed, 17 inspected, 2 unverified.
- 30 findings: **0 Critical, 1 High, 13 Medium, 16 Low**. Priorities P1 5, P2 9, P3 16.
- Audit tests: 11 audit test classes (sharedDomain 9, sharedStorage 2) covering the A2–A5 matrices and the nine journeys; 21 tests, 21 passed, 0 skipped, 0 failed on the final rerun. They record behaviour; they do not assert policy.
- Journey scores: R1 80, R2 62, R3 72, S1 66, S2 84, S3 78, B1 70, B2 68, B3 62.

## Recommendation

Fix Group 1 of the [remediation plan](PRIORITISED_REMEDIATION_PLAN.md) first: post-race regeneration, mid-block phase allocation, progression increments, and honest session length. Group 1 together with the small Group 2 items fits one maintenance release without data-model changes.

## Limits of this audit

No emulator, simulator or physical device was available. As a result:

- GPS, background recording, Health Connect, TalkBack/VoiceOver and device performance are **not established** (see [OUTSTANDING_OWNER_ACCEPTANCE.md](OUTSTANDING_OWNER_ACCEPTANCE.md)).
- UI evidence is the 0.26 CI screenshots.
- iOS evidence is shared code plus the 0.26 Apple CI run.
- A dependency CVE scan was not executed.
