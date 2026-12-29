package org.racedaydreams.recording

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.racedaydreams.coach.CoachActivity
import org.racedaydreams.data.RecordingDiagnostics
import org.racedaydreams.data.RecordingStore
import org.racedaydreams.data.Release08Store
import org.racedaydreams.data.SupportStore
import org.racedaydreams.domain.execution.CoachCues
import org.racedaydreams.domain.execution.RecordingCueCoordinator
import org.racedaydreams.domain.execution.WorkoutExecutionCoordinator
import org.racedaydreams.domain.execution.WorkoutExecutionEngine
import org.racedaydreams.domain.recording.AutoPausePolicy
import org.racedaydreams.domain.recording.NotificationUpdateGate
import org.racedaydreams.domain.recording.RunMetricsEngine
import org.racedaydreams.domain.recording.RunTroubleshooting
import org.racedaydreams.domain.support.DreamRoutes
import org.racedaydreams.storage.SupportArchiveJson

/** The service owns the Android recording lifetime; UI sends explicit actions only. */
class RunRecordingService : Service() {
    private var execution: WorkoutExecutionCoordinator? = null
    private var executionContext: JSONObject? = null
    private val cues = RecordingCueCoordinator()
    private var audio: CoachAudio? = null
    private var wake: PowerManager.WakeLock? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val io = Dispatchers.IO.limitedParallelism(1)
    private lateinit var store: RecordingStore
    private lateinit var location: LocationSource
    private lateinit var sensors: RecordingSensorCoordinator
    private val autoPause = AutoPausePolicy()
    private var manualPause = false
    private var recording: RecordingSessionCoordinator? = null

    private data class DiagnosticCheckpoint(
        val id: String,
        val start: Instant,
        val state: String,
        val snapshot: RunTroubleshooting.Snapshot,
    )

    private val diagnosticCheckpoints = Channel<DiagnosticCheckpoint>(Channel.CONFLATED)
    private var troubleshooting: RunTroubleshooting? = null
    private var lastDiagnosticCheckpoint: Long? = null
    private val engine: RunMetricsEngine?
        get() = recording?.engine

    private val commandLock = Mutex()
    private var ticker: Job? = null

    /** What the ongoing notification shows; it is re-posted only when this changes. */
    private data class Shown(val title: String, val paused: Boolean)

    private val notificationGate = NotificationUpdateGate<Shown>()
    private val openIntent by lazy {
        PendingIntent.getActivity(
            this,
            0,
            Intent(this, CoachActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
    private val pauseIntent by lazy { serviceIntent(PAUSE) }
    private val resumeIntent by lazy { serviceIntent(RESUME) }
    private val dismissedIntent by lazy { serviceIntent(NOTIFICATION_DISMISSED) }

    companion object {
        private val SHARED_RECORDING_EVENTS =
            mapOf(
                "service_started" to org.racedaydreams.domain.diagnostics.DiagnosticOutcome.STARTED,
                "session_saved" to org.racedaydreams.domain.diagnostics.DiagnosticOutcome.COMPLETED,
                "empty_session_discarded" to
                    org.racedaydreams.domain.diagnostics.DiagnosticOutcome.SKIPPED,
                "recording_command_failed" to
                    org.racedaydreams.domain.diagnostics.DiagnosticOutcome.FAILED,
                "location_processing_failed" to
                    org.racedaydreams.domain.diagnostics.DiagnosticOutcome.FAILED,
                "device_state_receiver_failed" to
                    org.racedaydreams.domain.diagnostics.DiagnosticOutcome.PARTIAL,
                "wake_lock_expired" to
                    org.racedaydreams.domain.diagnostics.DiagnosticOutcome.PARTIAL,
                "service_destroyed_with_unfinished_run" to
                    org.racedaydreams.domain.diagnostics.DiagnosticOutcome.PARTIAL,
            )
        val dreamRoute = MutableStateFlow<String?>(null)
        val savedActivity = MutableStateFlow<String?>(null)
        val workoutState = MutableStateFlow<WorkoutExecutionEngine.State?>(null)
        val cue = MutableStateFlow<String?>(null)
        val raceContext = MutableStateFlow<String?>(null)
        val running = MutableStateFlow(false)
        val heartRate = MutableStateFlow<Double?>(null)
        val status = MutableStateFlow<RunMetricsEngine.Status?>(null)
        val message = MutableStateFlow<String?>(null)
        const val SKIP = "SKIP_STEP"
        const val START = "START"
        const val PAUSE = "PAUSE"
        const val RESUME = "RESUME"
        const val FINISH = "FINISH"
        /** UX26-030: the runner confirmed discarding the run being recorded. */
        const val DISCARD = "DISCARD"
        /** Keeps a run that never got a usable GPS route as time only (Part 1C). */
        const val SAVE_TIME_ONLY = "SAVE_TIME_ONLY"
        /** Longest Finish waits for the provider to release held observations (API 31+). */
        private const val FLUSH_TIMEOUT_MILLIS = 3_000L
        /** Sent when the runner swipes the notification away; it is shown again. */
        const val NOTIFICATION_DISMISSED = "NOTIFICATION_DISMISSED"
        /** Testing preference in "run-sensors": "gps" (default) or "fused" (API 31+). */
        const val LOCATION_PROVIDER = "location-provider"
        /** Renewed well before it could expire, so a long run never loses the CPU (defect D1). */
        private const val WAKE_LOCK_MILLIS = 30 * 60 * 1000L
        private const val WAKE_RENEW_TICKS = 10 * 60
    }

    override fun onCreate() {
        super.onCreate()
        store = RecordingStore(this)
        val diagnosticStore = RecordingDiagnostics(applicationContext)
        val checkpoints = diagnosticCheckpoints
        // A stalled diagnostic write never holds up the recording journal. Keep at most one
        // waiting snapshot, since the newest one contains all counters and retained events.
        CoroutineScope(Dispatchers.IO).launch {
            for (checkpoint in checkpoints) runCatching {
                diagnosticStore.write(
                    checkpoint.id,
                    checkpoint.start,
                    checkpoint.state,
                    checkpoint.snapshot,
                )
            }
        }
        location =
            AndroidLocationSource(this) {
                getSharedPreferences("run-sensors", MODE_PRIVATE)
                    .getString(LOCATION_PROVIDER, AndroidLocationSource.GPS)
                    ?: AndroidLocationSource.GPS
            }
        sensors =
            RecordingSensorCoordinator({ StepMotionSource(this) }, { BleHeartRateSource(this) })
        audio = runCatching { CoachAudio(this) }.getOrNull()
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(
                NotificationChannel("recording", "Active run", NotificationManager.IMPORTANCE_LOW)
            )
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            scope.launch {
                withContext(io) { store.recoverable() }
                message.value = "An interrupted recording is available to recover."
                stopSelf()
            }
            return START_NOT_STICKY
        }
        if (engine == null && intent.action != START) {
            stopSelf()
            return START_NOT_STICKY
        }
        // Foreground entry remains synchronous, before any explicit START disk work.
        if (intent.action == START) {
            running.value = true
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(
                    104,
                    notification("Preparing GPS recording"),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
                )
            } else {
                startForeground(104, notification("Preparing GPS recording"))
            }
            notificationGate.posted(shown("Preparing GPS recording"))
        }
        scope.launch {
            commandLock.withLock {
                try {
                    when (intent.action) {
                        START -> if (engine == null) startRecording(intent)
                        "COMPLETE_OPEN" -> {
                            execution?.completeOpen()
                            publish()
                            flush()
                        }
                        SKIP -> {
                            execution?.skip()
                            publish()
                            flush()
                        }
                        PAUSE -> {
                            audio?.silence()
                            announce("Run paused.", 0)
                            manualPause = true
                            autoPause.reset()
                            engine?.pause(SystemClock.elapsedRealtime(), Instant.now())
                            diagnosticEvent("manual_pause")
                            flush()
                            publish()
                        }
                        RESUME -> {
                            announce("Run resumed.", 0)
                            manualPause = false
                            autoPause.reset()
                            engine?.resume(SystemClock.elapsedRealtime(), Instant.now())
                            diagnosticEvent("manual_resume")
                            flush()
                            publish()
                        }
                        FINISH -> requestFinish()
                        DISCARD ->
                            recording?.let {
                                discardActive(
                                    it,
                                    "active_session_discarded",
                                    "Recording discarded. Nothing was saved.",
                                )
                            }
                        SAVE_TIME_ONLY -> if (recording != null) finishRecording(timeOnly = true)
                        NOTIFICATION_DISMISSED -> {
                            diagnosticEvent("notification_dismissed")
                            notificationGate.invalidate()
                            publish()
                        }
                    }
                } catch (_: Exception) {
                    diagnosticEvent("recording_command_failed")
                    checkpointDiagnostics("operation_failed", force = true)
                    message.value =
                        "Recording operation could not complete. What was recorded is safe."
                    // A start that failed before any GPS point leaves nothing to recover; drop its
                    // empty staging so the next Start is not blocked (audit A-R6).
                    if (intent.action == START) discardEmptyUnfinished()
                    if (engine == null || intent.action == FINISH || intent.action == START) {
                        stopRecordingResources()
                        recording = null
                        status.value = null
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                }
            }
        }
        return START_STICKY
    }

    private suspend fun startRecording(intent: Intent) {
        message.value = null
        cue.value = null
        savedActivity.value = null
        if (withContext(io) { store.unfinished() } != null) {
            message.value = "Recover the unfinished run before starting another."
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }
        val now = SystemClock.elapsedRealtime()
        val wall = Instant.now()
        val session = RecordingStore.Session(UUID.randomUUID().toString(), "ACTIVE", wall, now, now)
        withContext(io) {
            val version = intent.getStringExtra("planVersion")
            val workout = intent.getStringExtra("workoutId")
            if (version != null && workout != null) {
                executionContext =
                    SupportStore(this@RunRecordingService)
                        .prepare(version, workout, intent.getBooleanExtra("hilly", false))
            }
            intent.getStringExtra("customSnapshot")?.let {
                require(it.length < 300000)
                val snapshot = JSONObject(it)
                SupportArchiveJson.executionSteps(it)
                require(snapshot.getString("mode") in listOf("quick", "custom", "repeat"))
                executionContext = snapshot
            }
            val preferences = Release08Store(this@RunRecordingService).dreamPreferences()
            dreamRoute.value =
                if (preferences.enabled && preferences.cities.isNotEmpty()) {
                    DreamRoutes.assign(42195.0, java.security.SecureRandom(), preferences.cities)
                        .routeId()
                } else null
            val origin =
                JSONObject()
                    .put("version", 1)
                    .put("mode", executionContext?.optString("mode") ?: "free")
                    .put("at", wall.toString())
                    .put("dreamRoute", dreamRoute.value)
            store.start(session.id, wall, now, executionContext, origin)
        }
        executionContext?.let {
            execution =
                WorkoutExecutionCoordinator(SupportArchiveJson.executionSteps(it.toString()))
        }
        recording =
            RecordingSessionCoordinator(
                session,
                SqliteRecordingRepository(store),
                io,
                { SystemClock.elapsedRealtime() },
                { executionContext },
                { execution?.events() ?: emptyList() },
            )
        troubleshooting = RunTroubleshooting(now)
        diagnosticEvent("service_started")
        diagnosticEvent("foreground_service_entered")
        publish()
        acquireWakeLock()
        startDeviceStateDiagnostics()
        startLocation()
        startSensors()
        ticker =
            scope.launch {
                var ticks = 0
                while (isActive) {
                    delay(1000)
                    ticks++
                    // A non-reference-counted lock re-acquired with a fresh timeout replaces the
                    // old one, so renewing every ten minutes keeps a 30 minute lock always held.
                    // Before, it was renewed only once already expired.
                    if (wake?.isHeld == false) {
                        diagnosticEvent("wake_lock_expired")
                        acquireWakeLock()
                    } else if (ticks % WAKE_RENEW_TICKS == 0) wake?.acquire(WAKE_LOCK_MILLIS)
                    engine?.missingFix(SystemClock.elapsedRealtime(), Instant.now())
                    troubleshooting?.heartbeat(SystemClock.elapsedRealtime(), deviceState())
                    publish()
                    if (ticks % 5 == 0) {
                        try {
                            flush()
                        } catch (_: Exception) {
                            message.value =
                                "Disk staging delayed; recording remains in memory. Free storage and finish the run."
                        }
                    }
                }
            }
        flush()
    }

    private fun acquireWakeLock() {
        val lock =
            wake
                ?: getSystemService(PowerManager::class.java)
                    .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RaceDayDreams:recording")
                    .apply { setReferenceCounted(false) }
                    .also { wake = it }
        lock.acquire(WAKE_LOCK_MILLIS)
        diagnosticEvent("wake_lock_acquired")
    }

    private fun releaseWakeLock() {
        val lock = wake ?: return
        wake = null
        if (lock.isHeld) {
            lock.release()
            diagnosticEvent("wake_lock_released")
        }
    }

    private var deviceReceiver: BroadcastReceiver? = null

    /** Coordinate-free device conditions that can stop or throttle location (D4, section 7). */
    private fun deviceState(): String {
        val power = getSystemService(PowerManager::class.java)
        return listOf(
                "screen=" + if (power.isInteractive) "on" else "off",
                "saver=" + if (power.isPowerSaveMode) "on" else "off",
                "locationSaver=" + power.locationPowerSaveMode,
                "idle=" + if (power.isDeviceIdleMode) "on" else "off",
                "wake=" + if (wake?.isHeld == true) "held" else "none",
                "exempt=" + if (power.isIgnoringBatteryOptimizations(packageName)) "yes" else "no",
            )
            .joinToString(",")
    }

    private fun startDeviceStateDiagnostics() {
        troubleshooting?.event("device_" + deviceState(), SystemClock.elapsedRealtime())
        val receiver =
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    val power = getSystemService(PowerManager::class.java)
                    val kind =
                        when (intent.action) {
                            Intent.ACTION_SCREEN_ON -> "screen_on"
                            Intent.ACTION_SCREEN_OFF -> "screen_off"
                            PowerManager.ACTION_POWER_SAVE_MODE_CHANGED ->
                                (if (power.isPowerSaveMode) "power_save_on" else "power_save_off") +
                                    "_location_mode_" +
                                    power.locationPowerSaveMode
                            PowerManager.ACTION_DEVICE_IDLE_MODE_CHANGED ->
                                if (power.isDeviceIdleMode) "device_idle_on" else "device_idle_off"
                            else -> return
                        }
                    diagnosticEvent(kind)
                }
            }
        val filter =
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
                addAction(PowerManager.ACTION_DEVICE_IDLE_MODE_CHANGED)
            }
        runCatching {
                if (Build.VERSION.SDK_INT >= 33) {
                    registerReceiver(receiver, filter, RECEIVER_NOT_EXPORTED)
                } else {
                    registerReceiver(receiver, filter)
                }
                deviceReceiver = receiver
            }
            .onFailure { diagnosticEvent("device_state_receiver_failed") }
    }

    private fun stopDeviceStateDiagnostics() {
        deviceReceiver?.let { runCatching { unregisterReceiver(it) } }
        deviceReceiver = null
    }

    /** Stops every recording resource; safe to call more than once on any terminal path. */
    private fun stopRecordingResources() {
        sensors.stop()
        location.stop()
        ticker?.cancel()
        stopDeviceStateDiagnostics()
        releaseWakeLock()
    }

    private fun locationEvent(kind: String) {
        diagnosticEvent(kind)
        when (kind) {
            "location_provider_disabled" ->
                message.value = "Location is turned off. Turn it on to keep recording your route."
            "location_provider_enabled" -> message.value = null
        }
    }

    private fun startLocation() {
        diagnosticEvent("location_requested")
        val actual =
            location.start(
                onBatch = { count, oldest ->
                    troubleshooting?.callback(SystemClock.elapsedRealtime(), count, oldest)
                },
                onFix = ::onLocationFix,
                onEvent = ::locationEvent,
            )
        if (actual == null) {
            message.value =
                "Location could not be started. Check that location access is allowed, then " +
                    "finish or keep recording."
        }
    }

    private fun onLocationFix(fix: RunMetricsEngine.Fix) {
        try {
            val currentEngine = engine ?: return
            val receivedMillis = SystemClock.elapsedRealtime()
            val receivedWall = Instant.now()
            if (!currentEngine.qualifyDelivery(fix, receivedMillis, receivedWall)) {
                troubleshooting?.fix(
                    receivedMillis,
                    fix.monotonicMillis(),
                    false,
                    currentEngine.deliveryRejection(),
                )
                publish()
                return
            }
            // A late fix (released from a batch) is route evidence only: it never decides an
            // automatic pause or resume, which must reflect what is happening now.
            if (
                !manualPause &&
                    !currentEngine.lastDeliveryWasLate() &&
                    getSharedPreferences("run-sensors", MODE_PRIVATE)
                        .getBoolean("auto-pause", false)
            ) {
                // Transitions apply from when they happened, not when they were confirmed:
                // the start of the still window, or the first moving fix (audit A-B3).
                when (autoPause.observe(fix)) {
                    AutoPausePolicy.Decision.PAUSE -> {
                        diagnosticEvent("auto_pause")
                        currentEngine.pause(
                            receivedMillis,
                            receivedWall,
                            true,
                            autoPause.transitionMillis(),
                        )
                    }
                    AutoPausePolicy.Decision.RESUME -> {
                        diagnosticEvent("auto_resume")
                        currentEngine.resume(
                            receivedMillis,
                            receivedWall,
                            true,
                            autoPause.transitionMillis(),
                        )
                    }
                    else -> Unit
                }
            }
            val accepted = currentEngine.accept(fix)
            troubleshooting?.fix(
                receivedMillis,
                fix.monotonicMillis(),
                accepted,
                if (!accepted && currentEngine.status(receivedMillis).paused()) "paused" else null,
            )
            publish()
        } catch (_: Exception) {
            diagnosticEvent("location_processing_failed")
            message.value = "GPS observation rejected."
        }
    }

    /**
     * Finish never stops the service before the save precondition holds (audit A-B1). Without a GPS
     * lock recording continues with an explanation; a second Finish within the confirmation window
     * discards the empty run, so an indoor or no-signal start can still be ended cleanly.
     */
    private suspend fun requestFinish() {
        // A repeated Finish after the run was saved has nothing left to finish. Treating it as a
        // new finish used to fail and replace "Run saved" with an error.
        val active = recording ?: return
        when (active.requestFinish(SystemClock.elapsedRealtime())) {
            SharedRecordingSessionCoordinator.FinishRequest.SAVE -> finishRecording()
            SharedRecordingSessionCoordinator.FinishRequest.NEEDS_GPS -> {
                message.value = SharedRecordingSessionCoordinator.NEEDS_GPS_MESSAGE
                publish()
            }
            SharedRecordingSessionCoordinator.FinishRequest.DISCARD_EMPTY ->
                discardActive(
                    active,
                    "empty_session_discarded",
                    SharedRecordingSessionCoordinator.DISCARDED_EMPTY_MESSAGE,
                )
        }
    }

    /** Stops recording and deletes the staged session; no activity is created. */
    private suspend fun discardActive(
        active: RecordingSessionCoordinator,
        event: String,
        notice: String,
    ) {
        stopRecordingResources()
        withContext(io) { store.discardUnfinished(active.session.id) }
        diagnosticEvent(event)
        diagnosticEvent("service_stopping")
        checkpointDiagnostics("discarded", force = true)
        message.value = notice
        recording = null
        status.value = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private suspend fun discardEmptyUnfinished() {
        runCatching {
            withContext(io) {
                store.unfinished()?.let {
                    if (store.points(it.id).isEmpty()) store.discardUnfinished(it.id)
                }
            }
        }
    }

    /**
     * Finish boundary (Part 1C): observations from before now are still accepted while the provider
     * releases what it holds (bounded by [FLUSH_TIMEOUT_MILLIS], API 31+); nothing observed later
     * can extend the run. A repeated Finish finds no recording and does nothing, and the store
     * saves a session exactly once.
     */
    private suspend fun finishRecording(timeOnly: Boolean = false) {
        val active = recording ?: return
        check(timeOnly || active.engine.pointCount() >= 2) { "Waiting for usable GPS" }
        active.engine.finishAt(SystemClock.elapsedRealtime())
        diagnosticEvent("finish_boundary")
        diagnosticEvent(
            if (location.flush(FLUSH_TIMEOUT_MILLIS)) "location_flush_complete"
            else "location_flush_unavailable"
        )
        stopRecordingResources()
        execution?.finishEarly()
        publish()
        engine?.event("FINISH", SystemClock.elapsedRealtime(), Instant.now())
        flush()
        val saved =
            if (timeOnly && active.engine.pointCount() < 2) active.finishTimeOnly()
            else active.finish()
        diagnosticEvent("session_saved")
        diagnosticEvent("service_stopping")
        checkpointDiagnostics("saved", force = true)
        savedActivity.value = saved
        message.value = "Run saved. Open Calendar to view it."
        recording = null
        status.value = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startSensors() {
        val motionAllowed =
            Build.VERSION.SDK_INT < 29 ||
                checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) ==
                    PackageManager.PERMISSION_GRANTED
        val preferred =
            getSharedPreferences("run-sensors", MODE_PRIVATE).getString("hr-device", null)
        val heartRateAllowed =
            Build.VERSION.SDK_INT < 31 ||
                checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) ==
                    PackageManager.PERMISSION_GRANTED
        sensors.start(
            motionEnabled = motionAllowed,
            heartRateAddress = preferred?.takeIf { heartRateAllowed },
            onCadence = { value, time ->
                engine?.cadence(value, time)
                value?.let {
                    engine?.sensorEvent("CADENCE", it, SystemClock.elapsedRealtime(), Instant.now())
                }
            },
            onHeartRate = { value ->
                heartRate.value = value
                engine?.heartRate(value, SystemClock.elapsedRealtime())
                value?.let {
                    engine?.sensorEvent(
                        "HEART_RATE",
                        it,
                        SystemClock.elapsedRealtime(),
                        Instant.now(),
                    )
                }
            },
            onConnection = { connected ->
                if (cues.heartRateConnection(connected)) {
                    announce("Heart-rate monitor disconnected. Recording continues.", 0, false)
                }
                engine?.event(
                    if (connected) "HR_CONNECTED" else "HR_DISCONNECTED",
                    SystemClock.elapsedRealtime(),
                    Instant.now(),
                )
            },
            beforeHeartRate = {
                if (Build.VERSION.SDK_INT >= 29) {
                    startForeground(
                        104,
                        notification("Recording with heart-rate monitor"),
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION or
                            ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE,
                    )
                    notificationGate.posted(shown("Recording with heart-rate monitor"))
                }
            },
            onUnavailable = { message.value = it },
        )
    }

    private fun announce(text: String, priority: Int = 1, haptic: Boolean = true) {
        cue.value = text
        audio?.deliver(
            CoachCues.Cue(
                "state-${SystemClock.elapsedRealtime()}",
                text,
                priority,
                SystemClock.elapsedRealtime(),
                haptic,
            )
        )
    }

    private fun updateExecution(metrics: RunMetricsEngine.Status) {
        val update = execution?.update(metrics)
        if (update != null) {
            workoutState.value = update.state()
            for (event in update.newEvents()) {
                engine?.sensorEvent(
                    event.type(),
                    event.step().toDouble(),
                    SystemClock.elapsedRealtime(),
                    Instant.now(),
                )
            }
        }
        val context = executionContext
        val race =
            context
                ?.takeIf { it.optString("mode") == "race" }
                ?.let {
                    RecordingCueCoordinator.RaceTarget(
                        it.getDouble("goalMetres"),
                        if (it.has("targetSeconds") && !it.isNull("targetSeconds"))
                            it.getLong("targetSeconds")
                        else null,
                    )
                }
        val hilly = context?.optBoolean("hilly", false) == true
        val preferences = getSharedPreferences("live-coach", MODE_PRIVATE)
        val result =
            cues.update(
                metrics,
                update,
                execution?.steps() ?: emptyList(),
                race,
                hilly,
                if (update != null && !hilly) preferences.getLong("sustained", 45000L) else 45000L,
                preferences.getBoolean("miles", false),
                preferences.getBoolean("splits", true),
            )
        if (race != null) raceContext.value = result.raceContext()
        result.paceEvent()?.let { engine?.event(it, SystemClock.elapsedRealtime(), Instant.now()) }
        result.selected()?.let {
            cue.value = it.text()
            audio?.deliver(it)
        }
    }

    private fun shown(title: String) = Shown(title, status.value?.paused() == true)

    private fun publish() {
        status.value = engine?.status(SystemClock.elapsedRealtime())
        status.value?.let {
            troubleshooting?.status(it.gps(), SystemClock.elapsedRealtime())
            updateExecution(it)
        }
        // Live metrics are shown in the app, not the notification. Its content changes only with
        // pause and resume, so an unchanged notification is not rebuilt or posted again on every
        // tick and fix.
        val content =
            shown(
                when {
                    status.value?.paused() == true -> "Run paused"
                    // Sustained loss only (no usable fix for over 15 s); posted once per change.
                    status.value?.gps()?.contains("temporarily lost") == true ->
                        "Recording · no GPS signal"
                    else -> "Recording your run"
                }
            )
        if (!notificationGate.shouldPost(content)) return
        if (
            Build.VERSION.SDK_INT < 33 ||
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
        ) {
            getSystemService(NotificationManager::class.java)
                .notify(104, notification(content.title))
            notificationGate.posted(content)
            diagnosticEvent("notification_updated")
        }
    }

    private suspend fun flush() {
        try {
            recording?.flush()
        } catch (failure: Exception) {
            if (failure is kotlinx.coroutines.CancellationException) throw failure
            troubleshooting?.flushFailed(SystemClock.elapsedRealtime())
            checkpointDiagnostics("staging_failed", force = true)
            throw failure
        }
        checkpointDiagnostics("recording")
    }

    private fun diagnosticEvent(kind: String) {
        troubleshooting?.event(kind, SystemClock.elapsedRealtime())
        // 0.26.1: lifecycle boundaries (not per-fix events) also enter the shared diagnostic
        // history so an exported report shows interrupted or failed recordings. No coordinates.
        SHARED_RECORDING_EVENTS[kind]?.let { outcome ->
            org.racedaydreams.domain.diagnostics.Diagnostics.record(
                org.racedaydreams.domain.diagnostics.DiagnosticSubsystem.RECORDING,
                kind,
                outcome,
                context = mapOf("points" to recording?.engine?.pointCount()),
            )
        }
    }

    private fun checkpointDiagnostics(state: String, force: Boolean = false) {
        val active = recording ?: return
        val now = SystemClock.elapsedRealtime()
        if (!force && lastDiagnosticCheckpoint?.let { now - it < 15_000 } == true) return
        val snapshot =
            troubleshooting?.snapshot(
                now,
                active.engine.pointCount(),
                active.acknowledgedPointCount,
            ) ?: return
        lastDiagnosticCheckpoint = now
        diagnosticCheckpoints.trySend(
            DiagnosticCheckpoint(active.session.id, active.session.start, state, snapshot)
        )
    }

    private fun serviceIntent(type: String) =
        PendingIntent.getService(
            this,
            type.hashCode(),
            Intent(this, RunRecordingService::class.java).setAction(type),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun notification(text: String): Notification {
        val paused = status.value?.paused() == true
        return Notification.Builder(this, "recording")
            .setOnlyAlertOnce(true)
            .setContentTitle(text)
            .setContentText(
                "Location is used only during this run. Open the app to review or finish."
            )
            .setSmallIcon(org.racedaydreams.R.drawable.ic_nav_progress)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .setDeleteIntent(dismissedIntent)
            .addAction(
                Notification.Action.Builder(
                        null,
                        if (paused) "Resume" else "Pause",
                        if (paused) resumeIntent else pauseIntent,
                    )
                    .build()
            )
            .build()
    }

    override fun onDestroy() {
        if (recording != null) {
            diagnosticEvent("service_destroyed_with_unfinished_run")
            checkpointDiagnostics("interrupted", force = true)
        }
        diagnosticCheckpoints.close()
        dreamRoute.value = null
        audio?.close()
        workoutState.value = null
        raceContext.value = null
        running.value = false
        heartRate.value = null
        status.value = null
        stopRecordingResources()
        scope.cancel()
        super.onDestroy()
    }
}
