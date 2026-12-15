# 0.26 release acceptance plan (Part 9G — executed; evidence in [PART_9G_VALIDATION.md](PART_9G_VALIDATION.md))

**Target**
- Version 0.26.0-test1, version code 39, Latest Development Build.
- Application ID `org.racedaydreams`.
- The same signing certificate as 0.25.

**Process.** The same efficient process as 0.25 (`docs/strength-coaching-0.25/PART_8H_VALIDATION.md`). Once 9G is authorised, there is no approval gate between successful validation and publication.

## Before starting 9G
1. The seven PR #70 additions are staged on PR #69. Read the [catalogue implementation](CATALOGUE_INTEGRATION_IMPLEMENTATION.md) and review the outstanding visual and platform checks.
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
- Backups: verify the published 0.25 upgrade and old restore, plus a 0.26 round trip including new exercises and explicit rower settings. Downgrade restore with the new equipment is unsupported.
- Review complete estimated workout duration including preparation, working sets or running segments, rest and transitions. Check short Gym Now workouts and existing structured running warm-up segments.

## Merge and publication
- Merge exactly the validated source; the head SHA must equal the CI SHA.
- Publish the release and the Latest Development Build alias.
- Download the published APK and verify:
  - SHA-256 matches the versioned and latest downloads;
  - signing certificate;
  - version name and code;
  - application ID.
- Compare APK size with 0.25. Expected contribution from the seven WebPs: 355,668 bytes before archive overhead and code.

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
- Owner visual approval of the [integrated Android catalogue captures](catalogue-android-review/README.md), the 9E preparation screens and the PR #70 artwork.
- Final consolidation of the docs into CONTINUE_CODEX.md.
- Carry forward all unresolved device checks in the [0.25 release acceptance report](../strength-coaching-0.25/RELEASE_ACCEPTANCE_0.25.md). Physical GPS acceptance remains separate from catalogue validation.

## Owner physical acceptance checklists (0.26.0-test1 / 39)

None of these is complete. Automated emulator and simulator evidence is in PART_9G_VALIDATION.md.

### Galaxy S24
1. Before updating, make a backup in Settings → Backup on 0.25 and keep the file.
2. Install 0.26 over 0.25 through the in-app update or the APK. Do not uninstall first.
3. History, PBs, saved programmes, the drafts in progress and settings are all still present.
4. Restore the 0.25 backup from step 1 into 0.26. Everything comes back and nothing is silently dropped.
5. Settings → Preparation suggestions: Standard by default. Try Quick and Hide; with Hide, a planned run still offers "Show for this workout".
6. Collapsed preparation does not block **Start**. The section opens and closes.
7. Running preparation:
   - easy run, threshold and intervals;
   - treadmill switch, which removes travelling drills;
   - race day for a half marathon or marathon;
   - existing structured warm-up segments are unchanged and not duplicated.
8. Strength preparation:
   - heavy lower-body session with numeric warm-up sets;
   - 20-minute Gym Now, with preparation in proportion to the session;
   - Q-Rope session with qualitative guidance;
   - home dumbbells, shown per dumbbell.
9. **Use** fills the set form without saving. Saving a warm-up set starts the warm-up rest. Working-set rest is unchanged.
10. Preparation progress survives backgrounding and the app being closed, and does not carry over to a different workout.
11. Equipment includes a rowing machine. Log a duration-only rowing entry: no distance, pace or strokes are shown. Log Carioca in metres per direction. Neither adds to running mileage or strength volume.
12. Review the seven new exercise illustrations (A-march, A-skip, B-skip, butt kicks, Carioca, ankling, rowing machine). B-skip is never suggested automatically.
13. After finishing a strength workout, the optional mobility shortcut appears.
14. With a large history, Today, Strength, Progress and preparation stay responsive.
15. Check light and dark themes and the largest text size.
16. TalkBack: the preparation section, level chips, checklist items, **Use** buttons and the treadmill switch are all announced and operable.

### iPhone (unsigned development build, sideloaded)
1. Repeat steps 5–13 above in the native shell, apart from Run Now, which is Android only.
2. Dynamic Type at the largest accessibility sizes.
3. VoiceOver on the preparation section and warm-up card.
4. Simulator results do not count as physical iPhone validation.

### Carried forward from 0.25
All unresolved device checks in the [0.25 release acceptance report](../strength-coaching-0.25/RELEASE_ACCEPTANCE_0.25.md) remain open, including physical GPS acceptance and F25-33 large-history responsiveness on the S24.
