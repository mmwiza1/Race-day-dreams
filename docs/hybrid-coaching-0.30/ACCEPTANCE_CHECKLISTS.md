# 0.30 acceptance checklists

## Physical-device acceptance (owner)

- [ ] Update from 0.29 on the Galaxy S24: the saved race appears in Your races as a main goal; the
      programme, runs, workouts and climbs are unchanged.
- [ ] Add two more races, change a priority, update the programme: only the days around races change.
- [ ] After a race, answer how it went: easy days follow. Say nothing: the race stays unresolved.
- [ ] Not feeling 100%? → choose an easier option, close the app, reopen, undo: the original is back.
- [ ] Make today easier, then update or rebuild the programme: today stays easy and the check-in page says
      why. Undo brings back the new session.
- [ ] Say you are unwell; a week later the weekly review does not suggest starting again until you answer.
- [ ] Home, Calendar and the widget agree for a day with a run, a strength day and a climb.
- [ ] Log a climb for a project in two sessions: attempts add up and the send is not a flash.
- [ ] Export a backup, restore it: races, projects, planned climbs and accepted changes return.
      Restore a 0.29 backup: it works and keeps its race.
- [ ] TalkBack and VoiceOver: Your races, check-in answers and suggestions, project history.
- [ ] TalkBack and VoiceOver on action rows such as "Not feeling 100%?": the row's button and its text
      are separate accessibility nodes (unchanged since before 0.30, seen in a 0.30 test). Confirm the
      button is announced with its name.
- [ ] Largest text size on the same screens.
- [ ] iPhone: every item above. 0.30 has run only in the iOS simulator.

Carried over: every item listed under "Still open" in the remediation register, and the 0.28 and
0.29 device checks.

## Release acceptance (completed 23 December 2026)

Evidence: [PUBLICATION_EVIDENCE.md](PUBLICATION_EVIDENCE.md).

- [x] Version 0.30.0-test1 / 45 in one commit, with `docs/RELEASE_0_30_0.md`.
- [x] Full release CI green on the exact head: Android API 28/35/36, optimised build, canonical
      screenshots, Apple device compile, shared tests (including `AppleSeasonRepositoryTest`) and
      simulator UI tests.
- [x] Every iOS source changed here builds and links in Xcode (type-checked locally only): `IosRoute`, `IosScreens`, `AppleCalendar`,
      `AppleRunningPlan`, `AppleRunningToday`, `AppleCoachSession`.
- [x] Signed in-place upgrade from the published 0.29.0-test1 / 44 APK: schema 20 → 21, every row and
      setting kept, the saved race copied into the season, 0 foreign-key violations.
- [x] A format 14 backup (the 0.29 format; the test file was written by 0.28) restores on 45; a 0.30 backup round-trips; a failed restore changes nothing.
- [x] Canonical screenshots changed by 0.30 are reviewed one by one before they are accepted.
- [x] Merge with an explicit clean title and body and no CI-skip marker; confirm publication starts.
- [x] Published APK, IPA, checksums, certificate and update manifest verified; sizes compared to 44.
