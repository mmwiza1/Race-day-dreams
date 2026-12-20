# Race Day Dreams 0.27.0-test1

Core reliability and correctness: fixes from the post-0.26 audits across running, strength, coaching and backups.

## What's new

- **Manage saved runs.** Delete any run, or correct the distance and moving time of a run you entered or recorded in the app. Deleted imported runs stay deleted when your health app syncs again.
- **Discard a recording.** An accidental recording can be discarded from the live recorder after a confirmation.

## Improvements

- Strength workouts finished early are shown as partly done in Calendar, the home screen widget and your weekly Strength figures.
- A plan rebuilt shortly after a race now follows the post-race recovery advice, and a marathon plan rebuilt mid-block keeps its race-specific weeks before the taper.
- Backups now include an integrity check. A backup that was changed or damaged after it was created is refused without touching your data. Earlier backups still restore.
- Barbell lunge, barbell row and standing calf raise show estimated one-rep maximums and include history recorded under their older names.

## Fixes

- Strength preparation and ramp-up sets appear again during live strength workouts.
- The warm-up card names the actual reason when no ramp-up sets are suggested.
- The precise-location warning clears once permission is granted.
- Working-set counts agree between the workout summary and Strength history.
- An imported run with an impossible pace no longer inflates distance totals, PBs or your plan. The run and its time are kept.
- On iPhone, an interrupted recording without enough GPS points can be saved as a time-only run.

## Known limitations

- Imported runs keep the values reported by their source and cannot be edited. Deleting a run cannot be undone.
- After a distance correction, the route map no longer shows GPS kilometre markers.
- Backups created by this version cannot be restored into earlier versions.
- Physical device acceptance for USER-BUG-001, the widgets and the earlier release checklists remains open.
