# Race Day Dreams 0.21.0-test1

This development build makes Health Connect checks more efficient and keeps existing training history available while the app looks for new runs.

## What's new

- On Android, the app checks Health Connect for runs when you open it or return to it. A run can appear once its source app has shared it with Health Connect and you have granted exercise access.
- Activity history shows when the app last checked successfully. You can still check for new runs manually.

## Improvements

- Open saved activities, edit notes or shoes, and save local workouts while Health Connect is responding.
- Routine checks look for changes and avoid reprocessing unchanged runs. Larger training histories also benefit from less repeated processing when the app refreshes its screens.
- Apple Health imports continue to run when you explicitly choose to import.

## Fixes

- A run import becomes visible even if a separate refresh of body measurements fails.
- A confirmed deletion from Health Connect withdraws the matching source record. Local annotations and other recordings are preserved under the existing backup and reconciliation rules.

## Known limitations

- Samsung Health and other apps control when they share activities with Health Connect. Permission limits also affect what Race Day Dreams can read.
- If a deletion happened while a working Health Connect checkpoint was unavailable, the old activity can remain until Health Connect supplies confirmation. A comparison choice can be lost when every record carrying it has been withdrawn.
- Physical-device performance and accessibility are still to be checked. Physical GPS acceptance remains a separate task.

## Data, privacy and licensing

- This build uses existing optional health permissions and avoids background polling. Database and backup formats are unchanged.
