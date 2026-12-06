# 0.22 Part 5C — lifecycle, reminders and resource management

Baseline: the approved Part 5B checkpoint `ea311e33da8e57512df67613018935773930fb20` on `feature/0.22-hardening`. Production main and the published signed 0.21.0-test1 / 34 are `28a75779f7be9ee67a305a52d5e372171216d79a`; both stay unchanged. Part 5C covers H22-02, a supported-lifecycle check of H22-06, focused update-notification and permission verification, and stale disclosures. H22-05 stays partially verified and is not expanded. H22-07, H22-08, H22-09 and H22-11 stay deferred. There is no change to versions, schema, signing, release channels, GPS, Health Connect, coaching or stored history.

## H22-02 — scheduled-workout reminder routing (Android)

**Reproduction.** `ReminderRoutingTest` posts real reminders through `EveningReminders.deliver` at their trigger time and sends each notification's own `contentIntent`. Against the unchanged baseline on the API 28 emulator, all five original scenarios failed:

- Two different reminders returned the same `PendingIntent`.
- No tap opened the named workout, from a cold start or into a running app.
- The fallback scenarios showed no note.

**Expected and actual.**

- **Expected:** a tap opens the named workout in the current plan, or Today with a short note if the workout is gone. It must never start recording, complete a workout or change the plan.
- **Actual:** every tap opened the launcher intent. The workout ID was an extra nobody read.

**Root cause.**

- **Shared identity.** Every reminder's content intent used request code 0 and the launcher intent. The workout ID was carried only as an extra, which Android ignores when matching pending intents. Combined with `FLAG_UPDATE_CURRENT`, every posted reminder therefore shared one `PendingIntent`, and the latest delivery overwrote its extra.
- **No consumer.** `CoachActivity` consumed only the update-notification request.

**Change.**

- **Notification intent.** `ReminderNavigation` builds an explicit `CoachActivity` intent:
  - action `org.racedaydreams.OPEN_WORKOUT_REMINDER`;
  - the workout ID in the intent data (`rdd-reminder-open://workout/<id>`), which is part of pending-intent identity;
  - a per-workout request code;
  - `NEW_TASK | CLEAR_TOP | SINGLE_TOP`, so a running app receives the tap through `onNewIntent` instead of stacking a second activity;
  - `FLAG_IMMUTABLE`.
- **Delivery.** `EveningReminders.deliver` uses it. The alarm broadcast identity was already per workout and is unchanged, as is delivery-time revalidation (revision, status, trigger window, quiet hours and permission).
- **Consuming the request once.** The activity reads the request from `onCreate` and `onNewIntent`, then neutralises the intent (action set to MAIN, data removed). A recreated activity (`savedInstanceState != null`) does not replay its original intent.
- **Navigation.** The request is applied only after the app state has loaded and the navigation graph exists. It is resolved against the current plan:
  - **Workout still in the plan** (including completed, moved or adjusted workouts): the existing `workout/{id}` destination opens and shows the workout's current state.
  - **Workout replaced, or plan deleted:** Today opens with "The workout from that reminder is no longer in your current plan. Here is today instead."
  - In both cases navigation uses `launchSingleTop`, and nothing is started, completed or written.
- **Fix found during verification.** In the first fixed build the fallback note never appeared. Clearing the request re-keyed the effect and cancelled the suspended snackbar. The note is now launched from the composition's own scope.

**Tests.** `app/src/androidTest/.../reminders/ReminderRoutingTest.kt` uses only synthetic plan data. It has six cases covering twelve scenarios:

1. **Two reminders, cold start:** two distinct `PendingIntent`s, each opening its own workout when tapped out of order (scenarios 1–3).
2. **Running app:** the reminder opens the workout in the existing activity, a repeated tap does not stack, recreation keeps the workout without replay, and one Back returns to Today (scenarios 4–7).
3. **Background:** after the workout is moved and rewritten, a tap opens the current version, not the posted text (scenario 8).
4. **Completed workout:** opens with "View completed run and feedback" (scenario 9).
5. **Replaced or deleted:**
   - a replaced workout falls back to Today with the note, and never opens the other workout (scenario 10);
   - the note does not replay after recreation (scenario 11);
   - after the whole plan is deleted, the remaining reminder also falls back, and no plan is recreated (scenario 12).
6. **Upgrade:** a reminder posted by the previous build (launcher intent with only the extra) opens Today safely, with no workout and no note.

Permission revocation, quiet hours, time-zone and DST changes are rejected before posting by the existing `EveningRemindersTest` and the shared reminder-policy tests. They are unchanged, and re-run below.

**Limitations.**

- `CoachActivity` is the exported launcher activity, so another app could send the reminder action. It can only open a read-only workout view in the current plan, or Today.
- The iOS evening notifications still have no tap routing. This is a parity note only, not in scope.

## Update notification routing (Android) — confirmed defect

**Reproduction.** A temporary baseline probe (not committed) launched the app, then sent the update notification's `PendingIntent` exactly as the baseline built it. On API 28 the app crashed with `IllegalArgumentException: Cannot navigate to settings. Navigation graph has not been set`.

**Root cause.**

- **Effect order.** The `openUpdates` effect ran before the loading gate. It could navigate before the `NavHost` existed.
- **Intent shape.** The notification used the launcher intent with an extra. That intent creates a fresh activity whenever the task's root intent differs, for example after a reminder or another entry point. The fresh activity's first composition is always in the loading state.
- **Consequence.** Tapping "update available" could crash the app on a cold start or from an ordinary running state.

**Change.**

- **Effect order.** The effect now runs after the loading gate, alongside the reminder effect.
- **Expanded section.** It pre-opens the existing "Appearance and updates" section (`settings-app`), so the card the notification names is visible.
- **Explicit intent.** `AppUpdateCoordinator.openUpdatesIntent` is explicit to `CoachActivity`, with its own action (`org.racedaydreams.OPEN_APP_UPDATES`) and `CLEAR_TOP | SINGLE_TOP`. It can never share an identity with a reminder.
- **Request handling.** The request is honoured once. It is not replayed on recreation, and a later unrelated intent (such as a reminder) cannot clear a pending update request.
- **Compatibility.** The extra is unchanged, so notifications posted by the previous build still work.

**Tests.** `UpdateNotificationRoutingTest` covers:

- the new notification intent from a cold start;
- the new notification intent into the running activity, with no second activity;
- a notification shaped as the previous build posted it.

All three open App updates.

**Other update and permission checks (no defect found).** The existing `AppUpdateTest` and `AppUpdatesCardTest` cover:

- stale-version, malformed and mismatched manifests and offline, missing-release and server errors;
- size and checksum verification with no residual `.part` files;
- download cancellation and retry, and a cancelled installer;
- signer mismatch;
- the install-permission handoff (`ACTION_MANAGE_UNKNOWN_APP_SOURCES`), with recheck on return;
- verified-bytes-only install sessions and installer outcome messages;
- protection of active sessions.

They were re-run unchanged on API 28. The updater, signing and channels were not redesigned.

## H22-06 — iOS host resources (not reproduced)

Supported lifecycle inspected:

- **Single scene.** `iosApp/RaceDayDreams.swift` declares one `WindowGroup { RaceDayRoot() }`. `Info.plist` sets `UIApplicationSupportsMultipleScenes` to false, so a second scene cannot be created.
- **One host controller.** SwiftUI calls `makeUIViewController` once per scene, so `raceDayViewController` builds one Compose controller for the process's only scene. `updateUIViewController` is empty.
- **Session ownership.** `AppleAppHost` holds the `AppleCoachSession` in the root composition. Restore closes the active session before reopening, and a failed open cleans up (`AppleCoachSession.open`). `close()` cancels the owner job and closes the database.

Backgrounding and foregrounding do not recreate the host. With multiple scenes disabled, nothing in the supported app lifecycle disposes the root composition while the process lives. The only theoretical path is the system discarding a background scene without terminating the process. No supported workflow or simulator lifecycle reproduces it deterministically. Following the brief, there is **no production change**. A future remedy would need owner review: a process-scoped session, or closing on root disposal while no command is running. Cursor and command ownership on the inspected paths remain sound. Physical-iPhone observation stays open.

## H22-05 — limits (unchanged)

H22-05 remains **partially verified**, as recorded in [Part 5B](PART_5B_IMPLEMENTATION.md). The Native SQLite probe covers the persistence and return boundary. Active-recorder navigation cancellation immediately after commit was not reproduced in a supported workflow and was not expanded here.

## Disclosures

Android Settings ("Evening-before preparation for planned runs") and `PRIVACY.md` contain no reminder or update wording made stale by these changes. Nothing was edited.

## Verification

Commits: `87e59413` (routing fix and tests), `ec459b5d` (findings records), `b0a1b624` (adds the two classes to the draft gate's focused list, as its coverage contract requires; no other workflow change).

- **CI on `b0a1b624437f8c6211cb2a2a8fc475ebd31ee0b1`:** the [Shared Android and iOS checks](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47649776028) passed. `android-shared` ran 876 instrumented tests on API 35, including all six `ReminderRoutingTest` and three `UpdateNotificationRoutingTest` cases. `apple-shared` also passed. The [formatting job](https://github.com/mmwiza1/Race-day-dreams/actions/runs/47649776034) passed. There were no retries. The superseded runs on `ec459b5d` were cancelled when the focused list was added. API 36 was not warranted: no API-level-specific behaviour was changed.

Local results:

- **Baseline, API 28 software emulator, unchanged production code:**
  - `ReminderRoutingTest`: 5 of 5 failed as described above.
  - Update probe: crashed.
  - A first attempt failed for a fixture reason only: the notification is posted asynchronously, so the test now waits for the real post. Its nested `runOnMainSync` was also corrected.
- **Fixed build, API 28:**
  - `ReminderRoutingTest` (6) and `UpdateNotificationRoutingTest` (3) passed.
  - The combined API 28 run of those two classes with the existing `EveningRemindersTest`, `NavigationBackStackTest`, `AppUpdateTest` and `AppUpdatesCardTest` passed 35 of 35.
- **Local host checks:** formatting applied and the check passed. `:app:lintDebug` passed. The draft-gate coverage contract (`scripts/test-android-gate.py`) passed 24 of 24 after the two new classes were listed. The app module has no JVM unit tests; shared JVM modules are unchanged.
- **Wait ceilings:** waits use a 120 s ceiling, because cold starts on the software-emulated API 28 image take up to about 50 s. On the KVM API 35 CI runner the ceiling is never approached.
