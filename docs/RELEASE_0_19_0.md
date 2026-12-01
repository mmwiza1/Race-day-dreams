# Race Day Dreams 0.19.0-test1

This development build focuses on recording runs reliably and on keeping your training history honest when GPS evidence is incomplete.

## What's new

- GPS positions that your phone delivers late, for example in one batch after the screen was locked, are now kept in your route instead of being discarded. They never change what the live run screen, auto-pause or coaching cues treat as happening now.
- Every new run recorded on your phone is saved as Measured, Partial or Time only, depending on how much of the run GPS actually covered. A partial run keeps its route and the distance GPS observed for review, but it adds time, not distance, to your totals, shoe mileage, personal bests and comparisons.
- If GPS never finds your position, you can save the run as a time-only run instead of discarding it.
- If a watch or another app also recorded the run, a reliable import now counts instead of an incomplete recording. You can still choose which record counts, and change your mind.
- Before a run, the Record screen can ask once whether Race Day Dreams may run without battery optimisation, and explains why. You can decline, and it will not ask again. A Battery Saver warning names what it may limit.

## Improvements

- Live coaching never announces splits, race milestones or workout steps for distance that arrived late.
- Finish keeps positions recorded just before you tapped it, and nothing recorded afterwards.
- The recording notification shows when GPS has been lost for a while, without repeated alerts.
- Diagnostics now record the screen, Battery Saver, location power-saving, Doze and wake-lock state through each run, and why the app last stopped. Everything stays on your phone, with no coordinates, until you choose to export it.

## Fixes

- A run whose GPS stopped part-way no longer shows an impossible average pace.
- The recording wake lock is renewed before it can expire on long runs.
- A second tap on Finish after a run was saved no longer shows an error.

## Known limitations

- **Real-world GPS reliability has not yet been confirmed on a phone.** These changes are verified by automated tests only. The first physical check is a normal outdoor run on a Galaxy S24 with the phone locked, compared with Samsung Health. Until that run, and any follow-up it shows is needed, do not assume the earlier under-recording is fixed.
- Runs recorded before this version are not reassessed.
- If a backup made with this version is restored into an older version, the older version may still calculate rolling efforts from the measured parts of a partial run. This is kept open for the final release review.
- The unsigned iPhone development build needs signing before installation.

## Data, privacy and licensing

- **Storage.** Recording quality is saved inside each run's existing record. No database migration is needed, and existing runs, personal bests and shoes are unchanged.
- **Permissions.** One normal Android permission is added so you can choose to allow battery-optimisation exemption. No background-location permission and no Google Play services are added.
- **Updates.** Package identity and the Android signing identity are unchanged, so existing installations update in place and keep their data.

## Verification

The release build information identifies the source revision and verification run.
