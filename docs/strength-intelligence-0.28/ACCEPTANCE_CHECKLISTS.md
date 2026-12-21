# 0.28 acceptance checklists

## Physical-device acceptance (owner)

Android (and iPhone where marked):

- [ ] Gym Now: the header shows "about N min estimated (M requested)" when they differ; light, dark, large text. (Android, iPhone)
- [ ] Generate a 60-minute full-gym session: the estimate is close to 60, or a reason is shown.
- [ ] Q-Rope selected (intermediate): a Q-Rope exercise appears; as a beginner the reason is shown.
- [ ] Rowing machine selected: an optional easy row note appears and is not in the estimate.
- [ ] Swap a loaded row at home: a band or bodyweight option is offered, marked "measured differently".
- [ ] Live workout: tap a saved set, correct it, "Save correction"; remove a set with drop stages
      and confirm the drop stages go too; personal bests and the Strength week update. (Android, iPhone)
- [ ] Type "62,5" as a load: accepted as 62.5. Type "62.5.0": the reason is shown and announced by
      TalkBack / VoiceOver.
- [ ] Goblet squat shows no "each"; dumbbell bench press shows "each".
- [ ] "Next: exercise" chip selects the next exercise and never advances by itself; the guide
      thumbnail opens the guide. (Android, iPhone)
- [ ] Finish a generated workout, tap Done: Gym Now shows the designer, not the old preview.
- [ ] Android programme: Preview scrolls into view; the move picker cannot choose today's session date.
- [ ] Equipment chips read the same in Gym Now and the programme wizard; removing the only chip
      keeps Bodyweight selected.
- [ ] Widgets still show the next strength session and its estimate.
- [ ] Carried over: USER-BUG-001, Android 17, GPS permission, Android widget acceptance, iOS widget
      distribution, physical accessibility and performance, iOS recording recovery, Apple CI debt.

## Proposed release acceptance (after owner approval)

- [ ] Version 0.28.0-test1 / 43 in one commit.
- [ ] Full release CI green on the PR (Android matrix, Apple build and UI tests, gates).
- [ ] Signed in-place upgrade from the published 0.27.0-test1 / 42 APK keeps all rows and preferences;
      a workout recorded on 42 opens, and a correction on 43 saves.
- [ ] A 0.27 backup restores on 43 (SHA-256 integrity preserved).
- [ ] Merge with an explicit clean title and body (no `[skip ci]`), then confirm the publication
      workflow starts (AGENTS.md rule).
- [ ] Published APK checksum, certificate and update manifest verified; "latest" assets identical.
