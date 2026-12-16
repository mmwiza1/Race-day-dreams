# Diagnostic architecture (0.26.1)

Goal: make future problems diagnosable from one exported file, without telemetry, accounts or
uploads.

## Layers

| Layer | Location | Responsibility |
|---|---|---|
| Event model | `sharedDomain/.../domain/diagnostics/Diagnostics.kt` | `DiagnosticEvent` (subsystem, operation, outcome, severity, operation ID, trigger, stage, duration, error category, exception type, sanitised message, context, recovery action and outcome, repeat count) |
| Retention | `DiagnosticJournal` (same file) | 500 events, 14 days, 512 KiB. Evicts the oldest INFO events first, then WARNING, then ERROR. Coalesces identical events within the last 25 into one entry with a repeat count. |
| Sanitiser | `DiagnosticSanitizer` | Removes emails, URIs, UUIDs, file paths, coordinates (numbers with four or more decimals), 20+ character tokens and long digit runs. Caps text at 160 characters, and context values at 80. |
| Facade | `Diagnostics` | `record`, `begin` (a correlated `DiagnosticOperation`) and `measure` (timing plus outcome). With no sink installed (tests, iOS) it does nothing. It never throws into the caller. |
| Android sink | `app/.../data/AndroidDiagnostics.kt` | One low-priority background thread. Writes an AtomicFile JSONL at `noBackupFilesDir/diagnostics/events.jsonl`, flushed every 2 s or immediately on ERROR. Installed in `RaceDayDreamsApplication.onCreate`. |
| Health Connect state | `app/.../health/HealthSyncState.kt` and `SyncReport.kt` | The last attempt, last success, last failure (category, stage, exception), the consecutive failure count and an aggregate report of the last attempt. Stored in no-backup preferences (`health-sync-state`). |
| Export | `app/.../data/DiagnosticReport.kt`, format `rdd-diagnostic` version 4 | Version 3 fields are unchanged. Adds `healthConnectSync`, `processStarts`, `recordingSummary`, `configuration`, `subsystems` (counts, outcomes, last failure and recent events per subsystem), `errorHistory` (the last 30 warnings and errors), `diagnosticStorage` and `diagnosticLimitations`. |
| UI | `app/.../coach/DiagnosticExport.kt` | Review before export (built off the main thread), export through the system file picker, and "Clear diagnostic history" with a confirmation. |

## Subsystem coverage

| Subsystem | Operations recorded |
|---|---|
| `health_connect` | `run_check_request` (scheduled, or skipped: already in progress, not in foreground, checked within 15 s), `run_import` (completed, partial or failed, with stage and mode), `change_feed` (partial: fallback to a full re-read), `import_persisted`, coordinator failures |
| `lifecycle` | `process_start`. Process exit reasons (API 30+) and start reasons (API 35+) appear in the export. |
| `recording` | `service_started`, `session_saved`, `empty_session_discarded`, `recording_command_failed`, `location_processing_failed`, `device_state_receiver_failed`, `wake_lock_expired`, `service_destroyed_with_unfinished_run`. These reuse the existing troubleshooting hooks; per-fix GPS evidence stays in the separate recording reports. |
| `preparation` | `strength_preparation` (delivered, hidden by preference, empty plan, discarded as stale, failed, superseded) and `strength_preparation_display` (shown, or why not). This is diagnostics only for UX26-001; its behaviour is unchanged. |
| `strength` | `gym_now_generation` (requested against generated), `strength_programme_generation`, `interrupted_workout_recovery` and `interrupted_workout_discarded` |
| `coaching` | `running_plan_generation` |
| `persistence` | `backup_export`, `backup_restore`, `local_data_reset`, `local_command` failures and `snapshot_read` failures |
| `performance` | `initial_dashboard_load` and `dashboard_snapshot` durations |
| `updates` | Every updater state change: check, download, verification, install handoff, approval, permission, failure. `update_installed_version_check` runs on the next start and confirms or refutes that the installation happened. |
| `diagnostics` | `history_cleared` |

## Rules for future features (also in AGENTS.md / CONTINUE_CODEX.md)

1. Record at **subsystem boundaries**: one event per operation outcome, never per frame, per GPS
   fix or per keystroke.
2. Use `Diagnostics.measure` for synchronous work and `Diagnostics.begin` for multi-stage work. Set
   `op.stage` before each stage, so a failure names where it happened.
3. Context holds **counts, enums, booleans and durations only**. It never holds names, notes,
   record IDs, coordinates, physiological values or provider cursors.
4. Record *why something did not happen* (SKIPPED with a reason) as well as failures. Most
   "nothing happened" reports are skips.
5. Never claim an outcome that has not been observed. For example, an update handoff is not an
   installation.
6. Add a test proving the new event's context contains nothing sensitive, where the input could
   carry it.

## Platform scope

The shared core compiles for iOS (`sharedUi:compileIosMainKotlinMetadata`). iOS installs no sink,
so recording there does nothing. **Apple Health diagnostic parity is not implemented.**
