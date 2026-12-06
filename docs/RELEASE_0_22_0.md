# Race Day Dreams 0.22.0-test1

This development build hardens everyday reliability. It fixes duplicate saves, inconsistent dates and notification taps, and makes the Android download much smaller.

## What's new

- On Android, tapping a scheduled-workout reminder opens that workout in your current plan. If the workout has since been replaced or the plan deleted, Today opens with a short note instead. A tap never starts a recording, completes a workout or changes your plan.
- The Android download is about 23 MB, down from about 50 MB in 0.21.0-test1. Unused code and resources are now removed from the distributed app. Exercise and routine illustrations, Dream Routes maps, launcher icons and licence notices are all kept.

## Improvements

- Progress, Training Trends and Home now date a run using the time zone it was recorded in, the same way Calendar does. A run recorded just after midnight while travelling no longer appears in a different week depending on the screen.
- The plan feasibility explanation now says how long your original plan allows before race day, instead of describing that as the time remaining.
- The bundled Guava library is updated to 33.7.2-android.

## Fixes

- Saving one treadmill or manual run twice in quick succession, or retrying after the screen failed to show the result, no longer creates two entries. The retry opens the entry that was already saved. Deliberately separate identical workouts are still saved separately.
- Tapping the "update available" notification on Android no longer crashes the app when it arrives during startup. It opens Settings › App updates.

## Known limitations

- iOS evening reminders still open the app without going to the named workout. This is planned for 0.23.
- On iOS, leaving the recording screen at the exact moment a run is saved has only been partly verified. The run is kept and stays recoverable.
- Recovering an interrupted recording with elapsed time but too few GPS points is not offered, and unusually fast provider summaries are not filtered. Both are deferred.
- Startup time, battery use, installed size and memory use were not measured for this build, and no improvement is claimed.
- Physical-device acceptance is still to be done: Galaxy S24 GPS and locked-screen recording, Health Connect timing, notification taps, in-place updating on a phone, TalkBack, and iPhone and VoiceOver checks.

## Data, privacy and licensing

- No new permissions, background polling or network use. Database and backup formats are unchanged, and the build installs over 0.21.0-test1 in place, keeping your data.
- Updated third-party attribution for Guava is included in the app's licence notices.
