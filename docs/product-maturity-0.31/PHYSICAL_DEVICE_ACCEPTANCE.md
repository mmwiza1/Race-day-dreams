# 0.31 checks on real devices (owner)

Nothing here has been done. Emulator and simulator results do not count for these.

## Android

- [ ] Update from 0.30 on the Galaxy S24: programme, runs, workouts, climbs and settings are unchanged.
- [ ] USER-BUG-001: a Health Connect import finishes. Steps: `docs/health-connect-diagnostics-0.26.1/PHYSICAL_DEVICE_ACCEPTANCE.md`.
- [ ] A widget placed with 0.30 is still there and shows Today.
- [ ] Add each of the six widgets. Resize one. Try Stride, Clear and Agenda, light and dark.
- [ ] Training widget: the arrows change the page; pages turn on their own; the day changes after midnight.
- [ ] Two Training widgets with different setups keep their own settings after a restart.
- [ ] Tapping a widget opens the right screen.
- [ ] Turn location permission off during a run, then on again.
- [ ] Plates, Training words and gym grades, once each.
- [ ] TalkBack: widgets and their arrows, the plate calculator, gym grades.
- [ ] Largest text size: the same places, and the past-workout form.
- [ ] A normal day of use: speed, and battery with widgets placed.
- [ ] Export a backup and restore it. Widget setups, gym grades and plates return.
- [ ] Android 17, if you have a phone with it.

## iPhone, standard file

- [ ] It installs after signing with your own Apple ID.
- [ ] Apple Health: a recent import, then older workouts.
- [ ] A run with the screen locked keeps its route.
- [ ] Stop the app during a run. It offers the run back.
- [ ] Log a past workout with a drop set, then edit it.
- [ ] Settings, diagnostic report: it lists recent events.
- [ ] VoiceOver and the largest text size on the same screens. Speed is normal.

## iPhone, file with widgets (experimental)

- [ ] It installs, with the widget signed too.
- [ ] The widgets appear in the gallery and show your training, not "Open the app". This proves the App Group works.
- [ ] They update after a workout and after midnight.
- [ ] A named setup from Settings can be chosen on the widget (iOS 17 or later).

If it does not install or stays empty, use the standard file. Tell us which signing tool you used.
