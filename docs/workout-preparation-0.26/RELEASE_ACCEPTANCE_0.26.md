# 0.26 release acceptance plan (Part 9G — not started)

**Target**
- Version 0.26.0-test1, version code 39, Latest Development Build.
- Application ID `org.racedaydreams`.
- The same signing certificate as 0.25.

**Process.** The same efficient process as 0.25 (`docs/strength-coaching-0.25/PART_8H_VALIDATION.md`). Once 9G is authorised, there is no approval gate between successful validation and publication.

## Before starting 9G
1. The owner decides on integrating the PR #70 catalogue additions. If approved, do it first: a targeted integration with the regression checklist in its `INTEGRATION.md` and PART_9F §9.
2. Bump the version to 0.26.0-test1 / 39 in every declaration, as was done in 0.25, and write the release notes.
3. Run the inexpensive local gates again: domain, storage, sharedUi and Java suites; app and androidTest compile; iOS metadata; format check.

## One comprehensive CI cycle on the final candidate
- The full Android matrix (API 28, 35, 36) and the optimised build.
- Apple shared tests, iOS UI tests, the device build and the canonical screenshots.
- Instrumentation must include `GymNowScreenTest` (F25-19 counter: 11/11 so far; 20 needed) and `SharedBackupEnvelopeTest`.
- Retry only the failed jobs, and only where a failure is shown to be infrastructure.
- Do not weaken or skip tests or timeouts.

## Data integrity
- A signed in-place upgrade from the **actual published 0.25.0-test1 APK** (code 38) to the candidate (39).
  - Database, foreign keys, history, PBs and programmes are preserved.
  - The new settings keys start empty, so preparation shows SHOW_STANDARD.
- Backups: a 0.25 backup restores on 0.26 with defaults; a 0.26 backup with preparation keys round-trips.

## Merge and publication
- Merge exactly the validated source; the head SHA must equal the CI SHA.
- Publish the release and the Latest Development Build alias.
- Download the published APK and verify:
  - SHA-256 matches the versioned and latest downloads;
  - signing certificate;
  - version name and code;
  - application ID.
- Compare APK size with 0.25. Expected impact: code only, plus 355,668 bytes of artwork if PR #70 is integrated.

## Remaining acceptance (owner; may follow a development build)
- Galaxy S24:
  - Gym Now and live workouts with preparation;
  - warm-up card **Use** and rest;
  - planned run, race day and Run Now;
  - treadmill switch;
  - setting;
  - mobility shortcut;
  - responsiveness with large history (F25-33).
- iPhone: the same surfaces through the native shell; VoiceOver.
- TalkBack and VoiceOver on the preparation section (added to F25-22).
- Owner visual approval of the 9E screenshots and any PR #70 artwork.
- Final consolidation of the docs into CONTINUE_CODEX.md.
