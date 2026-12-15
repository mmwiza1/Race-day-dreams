# Diagnostic examples (synthetic)

> **These are SYNTHETIC examples written for documentation.** They are not owner-device evidence.
> Each file has a `_synthetic` field saying so. Values such as device model and timings are
> illustrative. The structure matches the format-4 export built by `DiagnosticReport.build`.
> The field names come from the code, and `DiagnosticExportContractTest` checks the same shape on
> an emulator.

| File | Scenario | How to read it from the export alone |
|---|---|---|
| [01](examples/01_hc_success_new_activities.json) | Successful import with new runs | `healthConnectSync.lastAttemptStatus = SUCCESS`; `lastReport.imported = 2`; `runsByProvider` = Samsung Health 1, Fitbit 1; `cursorAdvanced = true` |
| [02](examples/02_hc_success_no_new_activities.json) | Successful check, no new runs | `imported = 0`, `changeRecords = 0`. A later foreground check was skipped with reason `checked-within-15s`. |
| [03](examples/03_hc_failure_despite_permissions.json) | Failure with all permissions granted | `lastFailureCategory = RATE_LIMITED`, `lastFailureStage = change-feed`, `exceptionType = HealthConnectException`, `cursorAdvanced = false`, `recoverable = true` |
| [04](examples/04_hc_optional_metric_failure.json) | An optional metric fails, the run still imports | Status PARTIAL; `optionalMetricFailures = {provider_error:RemoteException: 1}`; `metricRetryPending = 1`; `imported = 1` |
| [05](examples/05_hc_recovery_after_days_without_sync.json) | Recovery after several failed days | The `run_import` FAILED event has `repeat = 2`, stage run-metrics. The next attempt has `mode = snapshot-after-repeated-failures`, `imported = 9`, `unchangedOrDuplicate = 22` (no duplicates) and `rejected.metric-invalid-interval = 1`. |
| [06](examples/06_strength_preparation_hidden.json) | Strength preparation hidden by the user's preference | `preparation.strength_preparation` context: `preference = HIDE`, `visible = false`, `result = hidden-by-preference` |
| [07](examples/07_strength_preparation_failure.json) | Strength preparation generation fails | `strength_preparation` FAILED, `errorCategory = generation`, `recoveryAction = preparation-hidden`. The display event shows `shown = false`. |
| [08](examples/08_gym_now_shorter_than_requested.json) | Gym Now produces a shorter workout than requested | `gym_now_generation` context: `requestedMinutes = 60`, `exercises = 3`, `limitations = 1`, `equipmentCount = 1`, `excludedExercises = 3` |
| [09](examples/09_interrupted_workout_recovery.json) | An interrupted gym workout is recovered | `processExits[0].reason = 3` (low memory), then `interrupted_workout_recovery` COMPLETED with `status = ACTIVE` |
| [10](examples/10_application_update_failure.json) | An application update fails | Updater sequence check → download → verification → handoff → `update_install` FAILED. On the next start, `update_installed_version_check` FAILED: installed 39, target 40. The installation is never assumed. |

## Reading guide for development agents

1. Start with `errorHistory`. It holds the most recent warnings and errors across subsystems, with
   stage and exception type.
2. For Health Connect, `healthConnectSync.lastReport` shows the last attempt's stage, mode, counts,
   rejections and whether the cursor advanced. `consecutiveFailures` and `lastSuccessAt` show how
   long the problem has lasted.
3. For "nothing happened" reports, look for SKIPPED events and their `reason` context.
4. Correlate the events of one operation with `operationId`.
5. `processExits` and `processStarts` explain interrupted sessions: low memory, crash,
   force-stop, cold start.
