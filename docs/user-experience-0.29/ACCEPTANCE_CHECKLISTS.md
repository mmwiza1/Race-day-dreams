# 0.29 acceptance checklists

## Physical-device acceptance (owner)

- [ ] First setup: type a weekly distance, close the app from recents, reopen: the answer is offered.
      "Start setup again" returns to the first screen. (Android, iPhone)
- [ ] A race that is too soon shows its readiness check before saving, and on Home until hidden.
- [ ] Start a run, a workout and a climb in turn, force-stop the app, reopen: Home offers each one,
      and the card goes after finishing or discarding. (Android, iPhone)
- [ ] Run now → Treadmill run saves without a location request.
- [ ] Deny location: the notice is at the top and each choice works.
- [ ] A short paused run opens with distance, moving time and moving pace on the first screen.
- [ ] iPhone: flick a long page (Gym now, the goal form, Settings) and tap a button as it comes to rest: a tap
      made once the page has stopped works first time.
- [ ] iPhone: change goal answers in setup, close the app from the app switcher, reopen: the form returns
      with the answers. Discard them, reopen: Home opens.
- [ ] Settings → Data and storage (both platforms): export a complete backup, restore it, check the counts shown.
      Try a damaged file: the reason is shown and nothing changes.
- [ ] Search "squatt"; scroll: the keyboard goes away and squats are listed as similar.
- [ ] **TalkBack:** on Home, Strength, Gym Now and an exercise guide, each action is announced once,
      as a button, in reading order; expanded sections and selected chips say their state.
- [ ] **VoiceOver:** the same screens on an iPhone, plus treadmill entry and set correction.
- [ ] **Enlarged text:** Android font size at its largest and iOS Dynamic Type at an accessibility
      size: no cut-off or split words on Home, Progress, Strength, run detail, library, onboarding.
- [ ] Contrast of the recovery and unfinished cards in light, dark and dynamic colour.

Carried over: USER-BUG-001, Android 17, physical GPS permission, Android widget acceptance, iOS
widget distribution, physical accessibility and performance, iOS recording recovery, Apple CI
reliability debt, PA26-003 and PA26-004 catalogue and equipment limits, and the 0.28 device checks.

## Proposed release acceptance (after owner approval)

- [ ] Version 0.29.0-test1 / 44 in one commit, with `docs/RELEASE_0_29_0.md`.
- [ ] Full release CI green on the exact PR head: Android API 28/35/36, optimised build, canonical
      screenshots, Apple device compile, shared tests and simulator UI tests.
- [ ] The four locally inconclusive tests named in the implementation report pass.
- [ ] iOS sources changed here compile: `AppleHistoryScreen`, `AppleRecordingScreen`,
      `AppleRunningPlan`, `IosScreens`, `AppleGymScreen`, `AppleExerciseLibrary`.
- [ ] Signed in-place upgrade from the published 0.28.0-test1 / 43 APK keeps every row and setting.
- [ ] A 0.28 JSON backup and a 0.28 complete backup restore on 44; a failed restore changes nothing.
- [ ] Merge with an explicit clean title and body and no CI-skip marker; confirm publication starts.
- [ ] Published APK, IPA, checksums, certificate and update manifest verified; sizes compared to 43.
