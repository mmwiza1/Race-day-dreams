# Race Day Dreams 0.23.0-test1

This development build makes the iPhone app feel native. It uses iOS tab and navigation bars, native back gestures, date pickers and confirmations, and reminders that open your planned workout. Recording on iPhone is also more robust. Android looks and works as it did in 0.22.

## What's new

- On iPhone, the app now uses native iOS tab and navigation bars, with Liquid Glass on iOS 26 and the standard bars on earlier versions. Each tab keeps its own place, and Back and swipe-back work as in other iOS apps.
- On iPhone, Settings opens as a native sheet with a Done button.
- On iPhone, dates are chosen with the iOS date picker, and deleting or discarding something asks for confirmation in a standard iOS alert.
- On iPhone, tapping a workout reminder opens that workout from your current plan on Home. If the workout has been replaced or removed, the app says so instead. A reminder never starts a recording or changes your plan.
- On iPhone, workout reminders also appear while the app is open, following your iOS notification settings.
- On iPhone with iOS 26, a minimised recording appears just above the tab bar, showing its status, elapsed time and distance. Tap it to return to the run. Earlier iOS versions show a red "Return to recording" banner instead.

## Improvements

- On iPhone, saving a run no longer depends on the recording screen staying open. Leaving the screen, or the app closing its session, waits for the save to finish, and the run is saved once.
- On iPhone, if saving a run fails, the recorded run is kept and Finish & save can be tried again.
- On iPhone, a chosen heart-rate monitor reconnects by itself after a dropout during a run, without scanning for other devices. It is released when the run ends.
- On iPhone, a keyboard Done button hides the keyboard on forms, and reselecting a tab returns to its top.
- On iPhone, restoring a backup is refused while a run is being recorded or saved, so a restore cannot interrupt a save.

## Fixes

- iOS evening reminders now open the workout they name, instead of just opening the app.

## Known limitations

- iPhone builds are unsigned. Installing on an iPhone needs your own signing, for example with a free Apple developer account in Xcode.
- All iPhone checks ran on the iOS simulator. Real notification delivery, locked-screen GPS and heart rate, long background runs, VoiceOver, Dynamic Type, iPad and iOS versions earlier than 26 have not been checked on a device.
- Leaving the recording screen while a run is being saved is protected by design on iPhone. It has been checked in automated tests, but not when iOS ends the app mid-save or the device runs out of storage.
- Startup time, battery use, installed size and memory use on a device were not measured, and no improvement is claimed.
- Physical Android acceptance is still to be done: Galaxy S24 GPS and locked-screen recording, Health Connect timing, notification taps, in-place updating on a phone, and TalkBack.

## Data, privacy and licensing

- No new permissions, background modes or network use. Database and backup formats are unchanged, and the build installs over 0.22.0-test1 in place, keeping your data.
- The Android app is unchanged apart from its version.
