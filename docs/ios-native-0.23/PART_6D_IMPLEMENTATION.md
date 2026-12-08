# 0.23 Part 6D: platform integration and recording lifecycle

**Status:** implemented and verified in CI on `feature/0.23-native-ios` (draft PR #64), for owner review. Final code head `8947f1ed`; the later commits are docs and the canonical re-capture. Starting
checkpoint: the approved 6C head `f2f88954` (tested 6C source `0830e9ba`). The verification
evidence is in [PLATFORM_INTEGRATION_VERIFICATION.md](PLATFORM_INTEGRATION_VERIFICATION.md).

The governing principle: recording integrity and continuity take priority over presentation.
Android, the shared screens, the database schema and the backup format are unchanged.

| Commit | Workstream |
| --- | --- |
| `1000d204` | Native reminder routing and foreground presentation |
| `7b3c30e2` | Session-owned recording finalisation (H22-05) |
| `7d7d32b7` | Recording-owned heart-rate connection maintenance |
| `a2e6f145` | Native iOS 26 recording accessory with banner fallback |
| `45980e01` | N23-25 regression check for long changed-file lists |
| `d047373d` | Lifecycle diagnostics for finalisation and heart-rate sources |
| `8947f1ed` | UI-test stabilisation (minimise-cycle baseline, reminder goal days) |
| `f435a053` | Canonical Android screenshot re-capture (CI) |

## 1. Workout reminders

### Delivery and identity

| File | Role |
| --- | --- |
| `iosMain/.../reminders/AppleReminderRouting.kt` (new) | `AppleReminderIdentity` (identifier and `userInfo`), `AppleReminderRouter` (the tap queue), `AppleNotificationDelegate` (the `UNUserNotificationCenterDelegate`), `AppleNotificationRouting` (the process-lifetime install). |
| `iosMain/.../application/IosReminderDelivery.kt` (new) | Decides when a queued tap is shown and resolves it against the current plan. |
| `IosNavigationCoordinator.kt` | `canOpenReminder()` and `openReminder(workoutId, available)`. |
| `IosShell.kt` | `changes` (bumped when Settings or the recording is presented, minimised or closed) and `presentNotice` (a native alert, shown once the shell is in its window). |
| `AppleEveningNotifications.kt` | New reminders carry `rddWorkoutId` and `rddReminderVersion` in `userInfo`. |
| `iosApp/RaceDayDreams.swift` | `RaceDayAppDelegate.application(_:willFinishLaunchingWithOptions:)` installs the delegate, as Apple requires for a tap that launches the app. |

- **Lifetime.** The delegate is installed once, on the main thread, before launch finishes, and
  `AppleNotificationRouting` holds it strongly for the process (the notification center keeps only
  a weak reference). It is never replaced.
- **Identity.** Every reminder names its workout explicitly in `userInfo`. A 0.22 reminder (same
  `org.racedaydreams.evening.<workoutId>` identifier, no `userInfo`) resolves from the identifier,
  so reminders scheduled before the update still route. Identifiers from other features (gym rest
  alerts) are never routed.
- **Taps.** Only the default action (a tap on the notification) routes; dismissing does nothing.
  The completion handler is always called. A tap delivered off the main thread is moved to it.

### When a tap is shown

The router holds at most one tap: a later tap replaces one not yet shown, and each tap is consumed
exactly once (a superseded tap can never be consumed). `IosReminderDelivery` shows it only when all
of these hold, re-checking whenever the session, the tap or the shell changes (no polling):

1. The runtime is `Ready` (a cold start, a slow initialisation or a restore makes it wait).
2. The session's plan has finished loading. The workout is looked up **then**, in the plan as it is
   at activation, never as it was when the reminder was scheduled.
3. `canOpenReminder()`: the Settings sheet is closed and any recording is minimised.
4. The runtime has not changed meanwhile (a restore during the lookup leaves the tap queued).

| Situation | Behaviour |
| --- | --- |
| Workout in the current plan (including one moved to another day) | Home is selected and the workout opens **above** whatever Home shows. Nothing is popped, so an editor underneath keeps its draft and Back returns to it. The same workout already on top is not pushed twice. |
| Workout completed | Still in the plan: it opens, showing its completed state. |
| Workout replaced, deleted, or the plan regenerated without it; an invalid ID | Home is selected and a native "Workout unavailable" alert explains it. Nothing else opens. |
| Settings open | The tap waits until Settings is closed (its drafts are never discarded). |
| Full-screen recording | The tap waits until the run is minimised; the recording is never interrupted or closed. |
| Minimised recording | The tap routes at once; the run keeps recording and the return control stays. |
| Restore in progress | The tap waits for the replacement session. |

A reminder tap never starts, completes, deletes or changes a workout: it only selects a tab and
pushes the read-only planned-workout route (`IosRoute.Calendar(workoutId)`), as Android does.

### Foreground presentation

`willPresent` returns banner, list and sound for workout reminders and nothing for other
identifiers. The app requests no new permission and adds no badge. **The app controls** whether a
workout reminder may show while the app is open and which reminders are scheduled (the existing
0.22 preference). **iOS controls** whether it actually appears: notification authorisation, the
person's banner, sound and Lock Screen settings, Focus and Scheduled Summary. A notification
delivered in the foreground is presented once by iOS; the app adds no duplicate banner of its own.

## 2. Session-owned finalisation (H22-05)

| File | Role |
| --- | --- |
| `iosMain/.../recording/RecordingFinalisation.kt` (new) | The session-scoped owner of an accepted Finish & save. |
| `AppleRunRecorder.kt` | `finalisation`, `recordingId`, `requestFinish(timeOnly)`; the commit (`commitFinish`) and the post-commit diagnostics (`recordSavedDiagnostics`) are separate steps. The public `finish()` that the screen awaited is gone. |
| `AppleRecordingScreen.kt` | Requests the finish, shows "Saving your run…" or the failure from the session's state, and opens the saved run once. |
| `AppleAppHost.kt` | A backup restore is refused while a run is being recorded or saved. |

**Before:** the screen ran `recorder.finish()` in its `rememberCoroutineScope`. Disposing the screen
cancelled the caller; `withContext(io)` could commit and still throw `CancellationException`, so the
UI could report failure for a saved run, and the result was lost with the screen.

**Now:**

- `requestFinish` starts the finish in the **session's** scope (the recorder's own scope), started
  undispatched and wrapped in `NonCancellable`. There is still one recorder and one persistence
  path (`SqliteRecordingStageRepository` → `SqliteRecordingFinalisation`).
- **At most once.** A request is refused while a finish runs, and for a recording already saved.
  Repeated taps, a recreated screen or a reopened recording screen cannot start a second save.
  The recorder's existing `finishing` / `pendingFinish` state and the repository's idempotent
  finish remain underneath, so even a direct retry returns the same activity.
- **Navigation cannot cancel it.** The screen only observes `finalisation.state`
  (`Idle`, `Finishing`, `Saved(recordingId, activityId)`, `Failed(recordingId, message)`).
- **Closing the session waits.** `AppleCoachSession.close()` cancels and **joins** the session scope;
  the non-cancellable finish completes first. Closure therefore cannot interrupt a commit, and no
  obsolete session writes after the database closes.
- **Restore.** A restore is refused ("A run is being recorded or saved. Finish or discard it, then
  restore the backup.") while a recording exists or a finish is running, so a restore can never race
  a commit. No schema or backup-format change.
- **Failure.** A commit failure publishes `Failed` with its message. The staged run, the retained
  finish snapshot (`pendingFinish`), annotations, workout context and quality evidence all stay, and
  Finish & save retries. The recording session is not cleared until the commit succeeds.
- **After the commit.** `Saved` is published before the follow-up diagnostics, and their failure is
  ignored: a durable save is never reported as a failure. The committed ID is recoverable from the
  staged identity (the idempotent finish returns it).
- **Result delivery.** `Saved` stays until a recording screen opens the run and acknowledges it, so a
  screen recreated (or returned to from minimised) after success still opens the saved run, once.
- **Busy state.** The recording screen reports busy while a command or the finish runs; the
  minimise/close control stays disabled meanwhile (6B safeguard kept). Pause, resume and step
  changes are ignored while finishing.

**Limits.** If the process is terminated or suspended before the commit, the staged run remains and
is offered as an interrupted recording at the next launch (`restoreInterrupted`). If it ends after
the commit, the activity is saved and the staging row finished. Nothing extends background
execution: there is no new background mode or task assertion.

H22-06 is unchanged: not reproduced, no new evidence.

## 3. Heart-rate ownership

The recorder, which the session owns, already created the single `AppleHeartRateSource`; the screen
only chose a monitor and stopped the pre-start scan on disposal. Minimising never stopped the
connection. 6D closes the remaining gap:

- `HeartRateLink` (new, Core Bluetooth-free) keeps the chosen sensor's identity for the recording.
  After an unexpected disconnect it requests a connection to **that** sensor again; when Bluetooth
  powers back on it does the same. This is a pending connection to a known peripheral, **never a
  scan**. Scanning still happens only before a recording starts and stops at start (or after 15 s).
- Finish, and the session closing (the recorder's ticker `finally`), release the sensor; nothing is
  requested afterwards. The value shown is cleared at finish and while disconnected: never stale or
  fabricated.
- Pause and resume keep the existing semantics (readings continue to be recorded as before).
- Heart rate stays optional: no monitor chosen means no source and no Bluetooth use. Bluetooth off,
  unauthorised or denied gives no readings and never blocks recording.
- No new background mode, permission or entitlement. Whether the connection survives a locked screen
  depends on iOS and the existing location background mode; no locked-screen claim is made without a
  physical-device check.

## 4. Native recording accessory

- **iOS 26 and later:** the minimised recording returns through the tab bar controller's
  `bottomAccessory`, a `UITabAccessory(contentView:)` (UIKit, iOS 26.0+; Apple's WWDC25 session 284
  "Build a UIKit app with the new design"). Kotlin/Native's bundled UIKit bindings predate iOS 26, so
  a small Swift class (`NativeRecordingAccessory` in `RaceDayDreams.swift`, behind
  `#available(iOS 26.0, *)`) implements the Kotlin `IosRecordingAccessory` interface and registers at
  launch. No Kotlin or Compose upgrade.
- **Below iOS 26:** the 6B banner ("Recording in progress · Return", #D70015) stays.
- **Content:** Recording / Recording paused / Saving run, then the elapsed time and the recorded
  distance (for example "0:12:34 · 2.4 km", or miles), from the recorder's published status. The
  recorder's existing once-a-second tick drives it; there is no new timer and no extra location
  request, and no distance is shown before one is recorded (never an estimate).
- **Behaviour:** visible only while a recording is minimised, on every tab and under Settings;
  tapping returns to the same session; removed on return, after saving and when the run closes.
  UIKit provides the Liquid Glass material, light and dark appearance, placement, the inline form
  when the tab bar minimises, iPad placement and the safe areas, so no custom glass or blur and no
  content inset of our own. The tab bar is never hidden for it.
- **Accessibility:** a button labelled "Return to recording" with the hint "Opens the run being
  recorded." and the status as its value ("Recording, 0:12:34, 2.4 kilometres"). Updating the value
  posts no announcement, so VoiceOver reads it when focused without repeating every second. Text
  uses Dynamic Type styles with `.label`/`.secondaryLabel` on the system material. Reduce Motion and
  Reduce Transparency are handled by UIKit's own accessory.
- **Lifetime:** the accessory holds its tap action only while shown; `hide` clears it. Its content
  collector is cancelled whenever the accessory is hidden.
- UI tests can force the banner (`RDD_UI_TEST_RETURN_CONTROL=banner`); shell diagnostics report the
  return control (`returnControl=native|banner|none`).

## 5. CI

- **N23-25:** the draft-PR iOS UI scope decision moved to `scripts/ios-ui-scope.sh`;
  `scripts/test-ios-ui-scope.py` (run in the existing schema/guidance step, no new job) checks it on
  20,000-path lists. The 6C pipe form answers `false` on the early-match list; the script answers
  `true`.
- Xcode 26.6 pin and deployment targets unchanged. No timeout changed.

## Deviations from the 6A plan

- **Settings open:** the plan said the sheet would be dismissed for a reminder tap. 6D instead
  waits for Settings to close, so a draft there is never discarded by a notification.
- **Workout completed:** the plan said a completed workout would open its record. 6D opens the
  planned workout (still in the plan), as Android does; it does not jump to the recorded run.
