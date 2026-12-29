# Race Day Dreams 0.39.0-test1

A tidier, safer app underneath. There are no new sports or pages, and your coaching rules are unchanged.

## What's new

- **One way of saving on Android and iPhone.** Android had its own copy of the rules for saving, restoring and cleaning up. It now uses the same ones as iPhone, so both phones treat your data alike.
- **A safer file reader.** The part that reads backups and saved settings was updated to a version without a known weakness.

## Improvements

- Gym Now was divided into smaller parts inside. It should look and work as before.
- Backup files from Android are smaller. They hold the same information.
- Making and restoring a very large backup needs much less memory.
- On Android, saving waits its turn while a backup or restore is running, and says so.

## Fixes

- On iPhone, returning to a run that is still recording could leave the page waiting. The button and the page no longer move at the same moment.
- On iPhone, a recording whose steps don't fit together is refused with a message, as on Android.
- On iPhone, a saved strength goal with an unknown value is reported and left as it was.

## Your data

- Your records and settings are kept when you update, and older backups still restore. Once updated, you can't go back to an older version without a backup.
- No new permissions.

## Known limitations

- **Not yet checked on real phones:** TalkBack and VoiceOver, long workouts with the screen locked, sounds and vibration, battery use, Health Connect on a Samsung phone, Apple Health and Android 17.
- After you edit a goal, Android rebuilds your plan and iPhone offers to do it in Plan.
- An iPhone app cannot update itself. Settings shows your version and links to the latest one.
- iPhone files are unsigned.
- This is training guidance, not medical advice.
