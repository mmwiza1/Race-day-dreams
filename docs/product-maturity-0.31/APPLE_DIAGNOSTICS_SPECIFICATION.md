# iPhone diagnostics (0.31, 14B)

**Before:** shared code reported events, but iPhone had no receiver, so all were dropped (PM31-02). The export
held only app, permission and recording facts.

**Now:** both platforms run the same store. Only the file location and background queue are native.

| Part | Where |
| --- | --- |
| Event model, journal, limits, sanitiser | `sharedDomain/.../diagnostics/Diagnostics.kt` (unchanged) |
| Stored line format, store, report sections | `sharedStorage/.../DiagnosticEventJson.kt`, `DiagnosticStore.kt`, `DiagnosticReportSections.kt` |
| Android file and queue | `app/.../data/AndroidDiagnostics.kt`, now a thin adapter |
| iPhone file, queue and system notices | `sharedUi/src/iosMain/.../diagnostics/AppleDiagnostics.kt` |
| iPhone report | `AppleDiagnosticReport.kt`, format version 4, the same as Android |

Installed first at launch, before the database opens, so a failed start is recorded too.

## Limits

500 events, 14 days, 512 KB, whichever comes first. A file above 4 MB is not read. Writes are grouped every
2 seconds; errors are written at once, and everything is written when the app leaves the screen.

## Privacy

- Kept in one file on the phone, excluded from iCloud and computer backups, and never in a training backup.
- Never sent. The runner reviews the report in Settings and chooses where to export it.
- Counts, yes/no facts, durations and error types only. No health records, routes, weights, names or notes.
  Tests check that import events contain no run identity, distance, weight or source name.
- **Clear diagnostic history** removes events and recording reports. Activities, settings, programmes and
  personal bests are not touched. The note of the last Apple Health import is kept, as it is a setting.

## Events

| Area | Events on iPhone |
| --- | --- |
| App | start, leaving and returning to the screen, low memory, closing, opening the data |
| Apple Health | permission request; import with stage, counts, records left out, failure, and recovery |
| Recording | started, saved or failed, saving interrupted and resumed, location lost and restored, interrupted run found, saved, discarded or unreadable, run discarded |
| Coaching | running plan, race season, check-in and fatigue decisions, strength programme, Gym now, preparation |
| Data | backup export, review and restore; run corrected or deleted; failed save or read |
| Widget | first successful publish after launch, and failures |

Not invented for iPhone: wake locks, foreground services, Health Connect changes, app updates. A system stop
gives no notice on iPhone; it shows as a start with no "closing" before it, and an interrupted run if one was
in progress.

## Report

App version and build, iOS version, device model, Low Power Mode, Apple Health availability, location and
precise location, widget installed, last import and last successful import, recording summary, setting choices,
each area's last success and failure, error history, storage state, and known limitations.

## When storage fails

Events stay in memory and the app carries on. A damaged line is skipped, counted and reported. Tests run a
store whose file and queue both fail while a run is recovered, an import is saved and a backup is made: all
three succeed.
