# 0.32 checkpoints 16B and 16C — imports and Health and recovery

## What was built

- One reading model and one import engine for both phones. Each reading keeps its measure, value, unit, interval, original
  time offset, source app, device, stable identifier and, for sleep, stages. The Android and iPhone sources only translate.
- Android reads 8 measures: sleep, resting heart rate, HRV (RMSSD), VO₂ max, steps, active energy, body fat and lean mass.
  iPhone reads 9: the same, with HRV as SDNN, plus exercise minutes. RMSSD and SDNN are separate measures and never compared.
- **Progress > Health and recovery** shows them for a week, 4 weeks, 12 weeks, 6 months or a year. No new bottom tab.

## Import rules

| Situation | What happens |
|---|---|
| First import | Up to 400 days, or 30 without Health Connect's history permission |
| Later imports | Changes only. Daily totals re-read their recent days |
| Interrupted | Readings and marker are saved together, so work is repeated but never lost or doubled |
| Expired marker | The period is read again and counted as a recovery |
| Changed or deleted record | Replaced or removed by its identifier |
| One measure fails | The others still import; the failed one keeps its saved readings |
| Several sources | One source is used, never a sum. Health Connect and HealthKit remove overlap in daily totals |
| Opening the app | At most one check an hour, after the first screen. Nothing runs in the background |

"Not allowed", "not supported", "nothing recorded", "failed" and "available" are shown separately. Apple hides a refused read,
so on iPhone the screen says that refusal and no data look the same.

## Storage and privacy

- Schema 22 adds `health_observation_details`, `health_import_state` and `health_exports`. `health_observations` is unchanged.
- Backup format stays 15. Imported readings are not in backups and are read again after a restore.
- Every permission is optional and explained before the system asks. No background permission. Nothing leaves the phone.
- Diagnostics hold outcomes, times and counts, never a reading, a source or a marker.

## Measurements

On this development machine, not a phone: 4,000 readings (10 measures for 400 days) imported in 202 ms, read back in 57 ms and
summarised in 57 ms. The database grew by 1,499,136 bytes. Phone speed and battery use have not been measured.

## Findings closed

H32-01 to H32-03, H32-05 and H32-06. H32-04 is in `16D-BASELINES-AND-COACHING.md`.
