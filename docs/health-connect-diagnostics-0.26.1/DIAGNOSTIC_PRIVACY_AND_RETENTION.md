# Diagnostic privacy and retention

## Principles

- **Local only.** There is no telemetry, analytics service, cloud logging, crash-reporting service,
  account or background upload. Data leaves the device only when the user reviews a report and
  exports it through the Android file picker.
- **Review first.** The complete JSON is shown before export.
- **Not part of backups.** Events are stored under `noBackupFilesDir/diagnostics/`, and sync state
  in the `health-sync-state` preferences. The manifest disables Android backup
  (`allowBackup=false`, and the data extraction rules exclude all domains). Race Day Dreams
  training backups do not read either store.
- **Separately clearable.** Settings → Diagnostics → "Clear diagnostic history" deletes the event
  file and the Health Connect sync state. It does not touch activities, settings, programmes,
  personal bests, the Health Connect cursor or the recording troubleshooting reports. Afterwards,
  Settings shows "No successful check yet" until the next check.

## Excluded data

Health records, health record IDs, Health Connect change tokens and page tokens, precise
coordinates, routes, names, email addresses, credentials, authentication tokens, signed download
URLs, complete workout histories, raw database contents, and physiological values (heart rate,
body weight, distances of individual runs).

## Sanitisation (`DiagnosticSanitizer`)

Exception messages and context values pass through these rules, in order:

| Pattern | Replacement |
|---|---|
| email address | `<email>` |
| URI | `<uri>` |
| UUID | `<id>` |
| file path (two or more segments) | `<path>` |
| decimal number with four or more decimal places (for example a coordinate) | `<number>` |
| token of 20 or more characters | `<token>` |
| five or more digits | `<n>` |

Messages are cut to 160 characters and context values to 80. Exception *types* are kept by simple
class name. Provider packages are reduced to fixed labels, so other installed apps are not
disclosed.

Tests: `DiagnosticsContractTest.sanitiserRemovesPersonalAndRecordIdentifiers`,
`DiagnosticExportContractTest` (export leak check) and
`HealthConnectGatewayTest.testExportedSyncStateContainsNoRecordIdentifiersOrCursors`.

## Retention limits

| Limit | Value |
|---|---|
| Events | 500 |
| Age | 14 days |
| Size | 512 KiB (estimated serialised size) |
| Eviction order | Oldest INFO first, then WARNING, then ERROR |
| Coalescing | Identical events within the last 25 become one entry with a repeat count |
| Health Connect state | One record. The last report is replaced on every attempt. |
| Metric retry list (in the checkpoint) | At most 2,000 record IDs. This lives in the import checkpoint, never in the export. |

Maximum on-disk diagnostic storage: about 512 KiB of events plus one preferences entry of a few
kilobytes.
