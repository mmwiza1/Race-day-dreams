# Diagnostic field reference: `rdd-diagnostic` version 4

Version 3 fields are unchanged and listed first. Fields new in version 4 follow.

## Version 3 fields (unchanged)

`format`, `version` (now 4), `appVersion`, `versionCode`, `schema`, `backupEnvelope`,
`recordingArchive`, `completePackage`, `androidApi`, `androidVersion`, `deviceModel`,
`manufacturer`, `healthConnect` (availability), `healthPermissions`, `locationGranted`,
`preciseLocationGranted`, `approximateLocationGranted`, `notificationGranted`,
`notificationsEnabled`, `batterySaver`, `batteryOptimisationExempt`, `backgroundRestricted`,
`locationPowerSaveMode`, `batteryExemptionDeclined`, `locationProviderPreference`,
`processExits[]` (`at`, `reason`, `status`, `importance`, `description`; API 30+).

## New in version 4

| Field | Meaning |
|---|---|
| `generatedAt` | When the report was built |
| `healthConnectSync.lastAttemptAt` / `lastAttemptStatus` / `lastTrigger` | The most recent check, its result (SUCCESS, PARTIAL, FAILED, PERMISSION_REQUIRED, …) and its trigger (startup, foreground, manual, permission, direct) |
| `healthConnectSync.lastSuccessAt` | The last check that completed (SUCCESS or PARTIAL) |
| `healthConnectSync.lastFailureAt` / `lastFailureCategory` / `lastFailureStage` / `lastFailureException` / `lastFailureMessage` | The last failure. The category is RATE_LIMITED, PROVIDER_UNAVAILABLE, PROVIDER_ERROR, STORAGE or UNEXPECTED. The stage is availability, permissions, checkpoint, change-feed, session-snapshot, deferred-sessions, run-metrics or commit. The message is sanitised. |
| `healthConnectSync.consecutiveFailures` | Reset by a success. Two failures in an incremental stage force a full re-read. |
| `healthConnectSync.clientLibrary`, `historyFeatureAvailable` | The connect-client version, and whether the history-read feature is available |
| `healthConnectSync.lastReport` | An aggregate of the last attempt. Fields: `operationId`, `trigger`, `startedAt`, `permissions` (labels), `checkpoint` (none, unreadable, rescope-or-version, reusable), `historyAccess`, `existingImported`, `mode` (incremental, snapshot-initial-or-rescope, snapshot-after-repeated-failures, snapshot-feed-&lt;reason&gt;), `queryWindowStart`/`End`, `snapshotPages`, `snapshotSessions`, `changePages`, `changeRecords`, `feedEndedEarly`, `counts{}` (sessionChanges, sessionsSeen, runningSessions, ownSessionsIgnored, otherExerciseTypes, runsEndingInFuture, distanceChanges, heartRateChanges, instantHeartRate, deletionChanges), `rejected{}` (session-without-writer, session-writer-changed, metric-without-writer, metric-invalid-interval, metric-identity-changed, deferred-limit, deferred-unreadable), `optionalMetricFailures{}`, `deferredRuns`, `deletedByProvider`, `runsByProvider{}` (samsung_health, fitbit, google_fit, strava, garmin_connect, nike_run_club, other), `stagedRuns`, `cursorAdvanced`, `persistenceCompleted`, `imported`, `updated`, `removed`, `unchangedOrDuplicate`, `metricRetryPending`, `failedStage`, `errorCategory`, `exceptionType`, `exceptionMessage`, `recoverable`, `durationMillis` |
| `processStarts[]` (API 35+) | `reason`, `startType`, `startupState`, `wasForceStopped`, `launchToFirstFrameMillis` |
| `recordingSummary` | `retainedReports`, `latestStartedAt`, `latestState`, `states{}`. The full per-recording reports stay in their existing export. |
| `configuration` | `massUnit`, `calendarView`, `reminderMode`, `milestonesEnabled`, `activitySyncResult`, `hasProfile`, `hasRunningPlan`, `hasGymProgramme` |
| `subsystems.<name>` | `eventCount` (including repeats), `outcomes{}`, `lastFailureAt` and `recent[]` (up to 40 events for health_connect, 20 for most, 5 for diagnostics) |
| `errorHistory[]` | The last 30 WARNING and ERROR events across all subsystems |
| `diagnosticStorage` | `events`, `estimatedBytes`, `fileBytes`, `maxEvents`, `maxBytes`, `maxAgeDays` |
| `diagnosticLimitations[]` | Plain-language limits of the evidence |

### Event object

| Field | Meaning |
|---|---|
| `at` | When the event happened |
| `repeat` / `lastAt` | Present only when identical events were coalesced: the count and the newest time |
| `subsystem`, `operation`, `outcome`, `severity` | `outcome` is SCHEDULED, STARTED, COMPLETED, PARTIAL, FAILED, CANCELLED or SKIPPED. `severity` is INFO, WARNING or ERROR. |
| `operationId` | Correlates the events of one operation (10 hex characters, random) |
| `trigger`, `stage`, `durationMillis` | What started it, where it was, and how long it took |
| `errorCategory`, `exceptionType`, `errorMessage` | `errorMessage` is sanitised |
| `context{}` | Counts and enums (strings) |
| `recoveryAction`, `recoveryOutcome` | For example `retry-next-check`, `full-session-reread`, `preparation-hidden` |

## Never present

Health records, record IDs, change tokens and page tokens, run times, distances, heart rates,
coordinates and routes, names, emails, notes, workout histories, download URLs, signed links, file
paths and credentials.
