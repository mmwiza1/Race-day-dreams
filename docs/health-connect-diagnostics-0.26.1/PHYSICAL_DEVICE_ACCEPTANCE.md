# Physical-device acceptance: Galaxy S24 (owner)

USER-BUG-001 is **not resolved** until these checks pass on the owner's device. Do not clear app
data, reinstall from scratch or delete activities at any point.

## Before installing 0.26.1

1. Settings → Diagnostics → Review diagnostics → export a report. This is the 0.26.0 baseline in
   format version 3.
2. Note the most recent run in Samsung Health and the most recent run in Fitbit, with their dates.
   Health Connect should already contain them.
3. Optional: create a complete backup from Settings.

## Install and first launch

4. Install 0.26.1-test1 over 0.26.0 as an in-place update.
5. Open the app and stay in the foreground for 30 seconds. The startup check runs automatically.
6. Settings → Health Connect status should **not** show "Could not check Health Connect". It should
   show one of:
   - "N new runs imported";
   - "Up to date. No new runs found.";
   - a specific message such as rate limiting, together with "Last successful check …" and
     "Last attempt … did not finish".
7. If it still fails: tap **Check for new runs** twice, about a minute apart. The third consecutive attempt
   performs a full re-read automatically.

## Verify the import

8. The runs missing since 5 December appear in history, with distance and duration. Heart rate
   appears where the provider recorded it.
9. There are no duplicates. Each run appears once, including runs imported before 5 December.
10. The recent running statistics on Today and Progress are no longer empty.
11. Record or sync a new run in Samsung Health. Reopen Race Day Dreams. It is imported once.
12. Repeat with a Fitbit run if possible.

## Diagnostics

13. Export a new report. Confirm all of the following:
    - `version` is 4;
    - `healthConnectSync.lastAttemptStatus` is SUCCESS or PARTIAL;
    - `lastReport.counts.instantHeartRate` is present (this would support the root cause);
    - `rejected`, if present, lists only skipped malformed records;
    - `errorHistory` holds no new FAILED `run_import` events after the update.
14. Send that export to development. It confirms or refutes the root cause; see
    ROOT_CAUSE_ANALYSIS.md, "What would refute it".
15. Settings → Diagnostics → Clear diagnostic history. Activities, programmes, PBs and settings
    are unchanged, and the next check still works.

## With battery saver on (owner's normal state)

16. Repeat steps 5–6 with battery saver enabled. The foreground check should succeed. No
    battery-optimisation exemption should be requested for Health Connect.

## Pass criteria

Steps 6, 8, 9, 11 and 13 pass. Anything else is recorded together with the exported report.
