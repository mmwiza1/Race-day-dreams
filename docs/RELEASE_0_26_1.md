# Race Day Dreams 0.26.1-test1

This maintenance development build fixes a problem that could stop Race Day Dreams from importing runs from Health Connect, and adds a more detailed diagnostic report to help investigate future problems.

## What's new

- **More useful diagnostic report.**
  - Settings › Diagnostics can now export a record of recent operations: Health Connect checks and imports, workout preparation decisions, Gym Now and programme generation, backups, run recording and app updates, plus recent errors.
  - The report stays on your phone until you choose to share it. Nothing is uploaded.
  - Health records, routes, locations and workout details are never included.
  - You can review the report before sharing it, and clear the history from Settings.

## Improvements

- **Clearer Health Connect status.**
  - Settings shows when runs were last imported successfully, separately from the last attempt.
  - When a check fails, it says why: Health Connect asked the app to slow down, Health Connect was not responding, or the runs could not be saved.
  - When nothing is new, it says "Up to date. No new runs found."
- **Recovery after a long gap.** If checks have failed several times in a row, the next check safely re-reads your runs from Health Connect. Missed runs are then imported once each, with no duplicates.
- **Missing details are filled in later.** If heart rate or distance is not available when a run is imported, the run is still imported, and the missing details are fetched on the next check.

## Fixes

- Health Connect imports no longer stop permanently because of a single unusual record written by another app. For example, a heart-rate reading with the same start and end time used to block every later run from every app. This could make runs from Samsung Health and Fitbit stop appearing, and recent running statistics show no runs.
- An unreadable or malformed record from another app is now skipped and counted, instead of failing the whole check.
- A very long list of changes from Health Connect no longer prevents the check from finishing.

## Known limitations

- The fix is based on a confirmed failure in testing and on the information in your diagnostic reports. It has not yet been confirmed on the Galaxy S24 that originally showed the problem.
- Android 17 (API 37) has not been tested on an emulator; automated testing covers Android 9, 15 and 16.
- Whether battery saver affects the automatic check when the app opens has not been confirmed. If runs do not appear, open Settings and tap "Check for new runs".
- The diagnostic history keeps up to 500 events from the last 14 days, using at most 512 KiB.
- iPhone builds are unsigned engineering builds. The iPhone does not yet record a diagnostic history.
- Physical Galaxy S24 and iPhone checks from 0.25 and 0.26 are still outstanding.

## Data, privacy and licensing

- Your existing workouts, personal bests, programmes, drafts, settings and imported runs are kept when you update.
- The database format is unchanged, and backups are unchanged and compatible both ways with 0.26.0.
- The diagnostic history is stored only on your phone, is not part of backups and is never sent anywhere.
- There are no new permissions, accounts, network services or third-party libraries.
