# Physical-device acceptance: Galaxy S24 (owner), 0.26.1-test1 / 40

USER-BUG-001 stays **open** until these checks pass on the owner's Galaxy S24.

- Do not clear app data, reinstall from scratch or delete activities.
- A new export before upgrading is **not** needed. The owner's 0.26.0 export (format version 3)
  is the baseline.
- Optional: make a complete backup in Settings before updating.

| # | Check | How | Pass when |
|---|---|---|---|
| 1 | In-place update | Install 0.26.1-test1 over 0.26.0 using the in-app update or the APK. | It opens with existing history, PBs, programmes and settings intact. |
| 2 | Automatic startup sync | Open the app and stay on screen for about 30 seconds. | Settings › Health Connect no longer says "Could not check Health Connect". It shows new runs imported, or "Up to date. No new runs found." |
| 3 | Recovery of missing runs since 5 December | Open history. | The Samsung Health and Fitbit runs since 5 December appear, with distance and duration, and heart rate where it was recorded. |
| 4 | Duplicate prevention | Look over December, and the weeks before it. | Every run appears once, including runs imported before 5 December. |
| 5 | Corrected running analytics | Look at Today and Progress. | Recent running statistics include the recovered runs; they are no longer empty. |
| 6 | Samsung Health import | Record or sync a new run in Samsung Health, then reopen Race Day Dreams. | It is imported once. |
| 7 | Fitbit import | Same, with a Fitbit run, if possible. | It is imported once. |
| 8 | Manual refresh | Settings › Health Connect › **Check for new runs**. | The status updates, with "Last successful check …" showing the time of the check. |
| 9 | Battery saver | With battery saver on (your normal setting), repeat checks 2 and 8. | Both succeed. If only the automatic check does not run, record it. Manual refresh should still work. |
| 10 | Diagnostic format version 4 | Settings › Diagnostics › Review diagnostics, then export. | The report's `version` is **4** and it includes `healthConnectSync`. |
| 11 | Successful sync reporting | In the same export. | `healthConnectSync.lastAttemptStatus` is SUCCESS or PARTIAL, and `lastSuccessAt` is recent. |
| 12 | Failed sync reporting (only if any check failed) | In the same export. | `errorHistory` shows the failing stage and reason, for example `change-feed` with `RATE_LIMITED`. Send that export. |

**Send the export from check 10 to development** whether or not everything passed. If it shows
`lastReport.counts.instantHeartRate`, it supports the identified root cause. If a check fails, the
report shows where.

Optional:
- Settings › Diagnostics › Clear diagnostic history. Activities, PBs, programmes and settings
  are unchanged, and the next check still works.

USER-BUG-001 closes when checks 2–6 and 10–11 pass. Checks 7, 9 and 12 are recorded as found.

The 0.25 and 0.26 physical-device checks in RELEASE_ACCEPTANCE_0.26.md are carried forward
unchanged.
