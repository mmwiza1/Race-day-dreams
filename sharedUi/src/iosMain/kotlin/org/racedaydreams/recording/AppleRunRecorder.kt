package org.racedaydreams.recording

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.diagnostics.Diagnostics
import org.racedaydreams.domain.execution.RecordingCueCoordinator
import org.racedaydreams.domain.execution.WorkoutExecutionEngine
import org.racedaydreams.domain.recording.RunMetricsEngine
import org.racedaydreams.domain.recording.RunTroubleshooting
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.storage.SqliteRecordingStaging
import platform.Foundation.NSThread
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString

/** One owner per application. Call commands from the application's main scope. */
class AppleRunRecorder(
    private val repository: SqliteRecordingStageRepository,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
    private val nextId: () -> String,
    private val recordingOrigin: (String, Instant) -> String,
) {
    private val commands = Mutex()
    private var cues = RecordingCueCoordinator()
    private var miles = false
    private var monitor: AppleHeartRateSource? = null
    private var scanTimeout: Job? = null
    private var lastHeartRateTime = 0L
    private val mutableMonitors = MutableStateFlow<Map<String, String>>(emptyMap())
    val monitors = mutableMonitors.asStateFlow()
    private val mutableHeartRate = MutableStateFlow<Double?>(null)
    val heartRate = mutableHeartRate.asStateFlow()

    fun scanHeartRateMonitors() {
        check(NSThread.isMainThread && session == null)
        val source =
            monitor
                ?: AppleHeartRateSource { bpm ->
                        // A Core Bluetooth delegate callback: guarded like Core Location (A-R2).
                        guarded("Heart-rate reading rejected.") {
                            val time = AppleRecordingClock.monotonicMillis()
                            session?.engine?.heartRate(bpm, time)
                            lastHeartRateTime = time
                            mutableHeartRate.value = bpm
                        }
                    }
                    .also { monitor = it }
        if (scanTimeout?.isActive == true) return
        source.scan()
        scanTimeout =
            scope.launch(Dispatchers.Main.immediate) {
                kotlinx.coroutines.withTimeoutOrNull(15_000) {
                    source.devices.collect { mutableMonitors.value = it }
                }
                source.stopScan()
            }
    }

    fun stopHeartRateScan() {
        scanTimeout?.cancel()
        scanTimeout = null
        monitor?.stopScan()
    }

    private var speech: AppleCoachSpeech? = null
    private val mutableCue = MutableStateFlow<String?>(null)
    val cue = mutableCue.asStateFlow()
    private val mutableRaceContext = MutableStateFlow<String?>(null)
    val raceContext = mutableRaceContext.asStateFlow()
    private var execution: RecordingExecution? = null
    private val mutableWorkout = MutableStateFlow<WorkoutExecutionEngine.State?>(null)
    val workout = mutableWorkout.asStateFlow()
    private var session: SharedRecordingSessionCoordinator? = null
    private var ticker: Job? = null
    private var troubleshooting: RunTroubleshooting? = null
    private var lastDiagnosticCheckpoint: Long? = null
    private var finishing = false
    private var pendingFinish: RecordingStageSession? = null
    private var finalMovingMillis = 0L
    private var finalTime: Long? = null
    private val mutableStatus = MutableStateFlow<RunMetricsEngine.Status?>(null)
    private val mutableError = MutableStateFlow<String?>(null)
    private val mutablePermission = MutableStateFlow(false)
    val status = mutableStatus.asStateFlow()
    val error = mutableError.asStateFlow()
    val permission = mutablePermission.asStateFlow()
    private val mutableRecovery = MutableStateFlow<SqliteRecordingStaging.Recovery?>(null)
    val recovery = mutableRecovery.asStateFlow()

    /** Whether Finish can save a route; otherwise the runner chooses time only (Part 1C). */
    fun canFinish(): Boolean = (session?.engine?.pointCount() ?: 0) >= 2

    fun routePoints(): List<RunMetricsEngine.Point> {
        check(NSThread.isMainThread)
        return session?.engine?.points().orEmpty()
    }

    private val location =
        AppleRecordingLocation(
            // Core Location delegate callbacks: guarded as on Android, because an uncaught
            // exception in Kotlin/Native ends the app mid-run (audit A-R2).
            onFix = { fix, received, wall ->
                guarded("GPS observation rejected.") {
                    val engine = session?.engine
                    if (engine != null) {
                        val qualified = engine.qualifyDelivery(fix, received, wall)
                        val accepted = qualified && engine.accept(fix)
                        troubleshooting?.fix(
                            received,
                            fix.monotonicMillis(),
                            accepted,
                            if (!qualified) engine.deliveryRejection()
                            else if (!accepted && engine.status(received).paused()) "paused"
                            else null,
                        )
                    }
                    // Multiple fixes in a Core Location batch share one receipt time.
                    publish(received)
                }
            },
            onUnavailable = { time, wall ->
                guarded("GPS observation rejected.") {
                    troubleshooting?.event("location_unavailable", time)
                    session?.engine?.missingFix(time, wall)
                    publish(time)
                }
            },
            onAuthorizationChanged = { granted ->
                mutablePermission.value = granted
                guarded("Location access changed. Check the run before saving it.") {
                    locationAccessChanged(granted)
                }
            },
            onBatch = { received, count, oldest ->
                troubleshooting?.callback(received, count, oldest)
            },
        )

    init {
        mutablePermission.value = location.canStart()
    }

    /** iOS shows its question once; after that only iPhone Settings can change the answer. */
    fun requestLocationPermission() {
        if (location.canAsk()) location.requestPermission()
        else
            NSURL.URLWithString(UIApplicationOpenSettingsURLString)?.let {
                UIApplication.sharedApplication.openURL(it, emptyMap<Any?, Any>(), null)
            }
    }

    fun preciseLocationGranted(): Boolean? = location.preciseLocationGranted()

    private val access = LocationAccessWatch()

    /** iOS keeps the app running when access changes mid-run, but stops every location update. */
    private fun locationAccessChanged(granted: Boolean) {
        val time = AppleRecordingClock.monotonicMillis()
        when (access.changed(granted, session != null && !finishing)) {
            LocationAccessWatch.Change.NONE -> Unit
            LocationAccessWatch.Change.LOST -> {
                troubleshooting?.event("location_access_lost", time)
                shared("location_access_lost", DiagnosticOutcome.PARTIAL)
                session?.engine?.missingFix(time, AppleRecordingClock.now())
                publish(time)
            }
            LocationAccessWatch.Change.RESTORED -> {
                location.start()
                troubleshooting?.event("location_access_restored", time)
                shared(
                    "location_access_restored",
                    DiagnosticOutcome.COMPLETED,
                    recoveryOutcome = "location-updates-restarted",
                )
            }
        }
    }

    /** Session boundaries for the shared diagnostic history: counts only, never a position. */
    private fun shared(
        operation: String,
        outcome: DiagnosticOutcome,
        error: Throwable? = null,
        context: Map<String, Any?> = mapOf("points" to session?.engine?.pointCount()),
        recoveryAction: String? = null,
        recoveryOutcome: String? = null,
    ) =
        Diagnostics.record(
            DiagnosticSubsystem.RECORDING,
            operation,
            outcome,
            error = error,
            context = context,
            recoveryAction = recoveryAction,
            recoveryOutcome = recoveryOutcome,
        )

    private var savingFailed = false

    private var hillyCourse = false

    suspend fun start(
        planned: RecordingExecution? = null,
        imperial: Boolean = false,
        spokenCues: Boolean = false,
        monitorId: String? = null,
        hilly: Boolean = false,
    ) = command {
        check(session == null) { "A run is already recording." }
        check(location.canStart()) { "Location permission is required to record a run." }
        val id = nextId()
        val wall = AppleRecordingClock.now()
        val mono = AppleRecordingClock.monotonicMillis()
        val context = planned?.snapshot()
        withContext(io) {
            val mode = planned?.mode ?: "free"
            val origin = runCatching { recordingOrigin(mode, wall) }.getOrNull()
            repository.start(id, wall, mono, context, origin)
        }
        val active =
            SharedRecordingSessionCoordinator(
                RecordingStageSession(id, "ACTIVE", wall, mono, mono),
                repository,
                io,
                { finalTime ?: AppleRecordingClock.monotonicMillis() },
                { execution?.snapshot() },
            )
        cues = RecordingCueCoordinator()
        miles = imperial
        hillyCourse = hilly
        speech = if (spokenCues) AppleCoachSpeech() else null
        execution = planned
        session = active
        troubleshooting = RunTroubleshooting(mono)
        lastDiagnosticCheckpoint = null
        troubleshooting?.event("recording_started", mono)
        access.recordingStarted()
        savingFailed = false
        shared(
            "recording_started",
            DiagnosticOutcome.STARTED,
            context =
                mapOf(
                    "mode" to (planned?.mode ?: "free"),
                    "heartRateMonitor" to (monitorId != null),
                ),
        )
        mutableError.value = null
        location.start()
        troubleshooting?.event("location_requested", AppleRecordingClock.monotonicMillis())
        checkpointDiagnostics(active, "recording", force = true)
        stopHeartRateScan()
        if (monitorId != null) monitor?.connect(monitorId)
        publish()
        ticker =
            scope.launch(Dispatchers.Main.immediate) {
                try {
                    while (isActive) {
                        delay(1_000)
                        commands.withLock {
                            if (session !== active || finishing) return@withLock
                            val time = AppleRecordingClock.monotonicMillis()
                            active.engine.missingFix(time, AppleRecordingClock.now())
                            publish()
                            speech?.settle()
                            try {
                                flushWithDiagnostics(active)
                                mutableError.value = null
                            } catch (error: CancellationException) {
                                throw error
                            } catch (_: Exception) {
                                mutableError.value =
                                    "Could not save the latest recording details. Retrying."
                            }
                        }
                    }
                } finally {
                    if (session === active) {
                        location.stop()
                        speech?.stop()
                        monitor?.stop()
                    }
                }
            }
    }

    /** Call during host startup, before presenting the first recording action. */
    suspend fun restoreInterrupted(): SqliteRecordingStaging.Recovery? = command {
        check(session == null)
        val found =
            try {
                withContext(io) {
                    repository.markRecoverable()
                    repository.recovery()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                // One unreadable recording must not keep the whole app from opening. It stays
                // stored as it is, and the recording screen says so.
                shared(
                    "interrupted_run_unreadable",
                    DiagnosticOutcome.FAILED,
                    failure,
                    recoveryAction = "recording-left-in-place",
                )
                mutableError.value = UNREADABLE_RECOVERY
                null
            }
        if (found != null)
            shared(
                "interrupted_run_found",
                DiagnosticOutcome.PARTIAL,
                context =
                    mapOf(
                        "points" to found.pointCount,
                        "paused" to found.paused,
                        "structured" to found.structured,
                        "elapsedMinutes" to found.elapsedMillis / 60_000,
                    ),
                recoveryAction = "offered-to-runner",
            )
        found.also { mutableRecovery.value = it }
    }

    suspend fun saveInterrupted(expected: SqliteRecordingStaging.Session): String = command {
        check(session == null)
        val points = mutableRecovery.value?.pointCount
        Diagnostics.measure(
                DiagnosticSubsystem.RECORDING,
                "interrupted_run_saved",
                trigger = "user",
                context = mapOf("points" to points),
            ) {
                withContext(io) { repository.saveRecovery(expected) }
            }
            .also { mutableRecovery.value = null }
    }

    suspend fun discardInterrupted(expected: SqliteRecordingStaging.Session): Boolean = command {
        check(session == null)
        withContext(io) { repository.discardRecovery(expected) to repository.recovery() }
            .let { (discarded, remaining) ->
                mutableRecovery.value = remaining
                if (discarded)
                    shared(
                        "interrupted_run_discarded",
                        DiagnosticOutcome.SKIPPED,
                        context = emptyMap(),
                    )
                discarded
            }
    }

    /**
     * UX26-030: the runner discards the run being recorded (after confirming). Recording stops and
     * the staged evidence is deleted; no activity is created and nothing else changes.
     */
    suspend fun discardActive(): Boolean = command {
        val active = session ?: return@command false
        check(!finishing)
        speech?.stop()
        // Storage first: if this fails the run is still being recorded, not silently stopped.
        val discarded =
            withContext(io) {
                repository.markRecoverable()
                repository
                    .recovery()
                    ?.takeIf { it.session.id == active.session.id }
                    ?.let { repository.discardRecovery(it.session) } ?: false
            }
        location.stop()
        monitor?.stop()
        ticker?.cancel()
        ticker = null
        shared("active_run_discarded", DiagnosticOutcome.SKIPPED)
        troubleshooting = null
        pendingFinish = null
        finalTime = null
        session = null
        execution = null
        speech = null
        mutableWorkout.value = null
        mutableCue.value = null
        mutableRaceContext.value = null
        mutableStatus.value = null
        mutableError.value = null
        mutableHeartRate.value = null
        mutableRecovery.value = withContext(io) { repository.recovery() }
        discarded
    }

    suspend fun pause() = command {
        val active = checkNotNull(session)
        check(!finishing)
        speech?.stop()
        active.engine.pause(AppleRecordingClock.monotonicMillis(), AppleRecordingClock.now())
        troubleshooting?.event("manual_pause", AppleRecordingClock.monotonicMillis())
        publish()
        flushWithDiagnostics(active)
    }

    suspend fun resume() = command {
        val active = checkNotNull(session)
        check(!finishing)
        active.engine.resume(AppleRecordingClock.monotonicMillis(), AppleRecordingClock.now())
        troubleshooting?.event("manual_resume", AppleRecordingClock.monotonicMillis())
        publish()
        flushWithDiagnostics(active)
    }

    suspend fun changeWorkoutStep(skip: Boolean) = command {
        val active = checkNotNull(session)
        val planned = checkNotNull(execution)
        check(!finishing)
        if (skip) planned.coordinator.skip() else planned.coordinator.completeOpen()
        publish()
        flushWithDiagnostics(active)
    }

    /**
     * The session-owned Finish & save (6D, H22-05): its state outlives the recording screen, which
     * only requests a finish and shows the result.
     */
    val finalisation = RecordingFinalisation(scope)

    /** The recording being recorded or finished, if any. */
    val recordingId: String?
        get() = session?.session?.id

    /**
     * Asks the session to finish and save the current run (see [finish]). Accepted at most once
     * while a finish is running; returns false when nothing is recording, a finish is already
     * running or (unless [timeOnly]) the run has no usable route yet.
     */
    fun requestFinish(timeOnly: Boolean = false): Boolean {
        check(NSThread.isMainThread)
        val active = session ?: return false
        if (!timeOnly && active.engine.pointCount() < 2) return false
        return finalisation.request(
            active.session.id,
            commit = {
                val finish =
                    Diagnostics.begin(DiagnosticSubsystem.RECORDING, "session_saved", "user")
                val evidence = mapOf("points" to active.engine.pointCount(), "timeOnly" to timeOnly)
                try {
                    commitFinish(timeOnly).also {
                        finish.event(DiagnosticOutcome.COMPLETED, context = evidence)
                    }
                } catch (failure: Exception) {
                    finish.fail(
                        failure,
                        context = evidence,
                        recoveryAction = "recording-kept-for-retry",
                    )
                    throw failure
                }
            },
            afterCommit = { recordSavedDiagnostics() },
        )
    }

    /** Diagnostics of the last saved run, written after its commit. */
    private var savedDiagnostics: Pair<SharedRecordingSessionCoordinator, RunTroubleshooting>? =
        null

    /**
     * [timeOnly] keeps a run without a usable route as time only, after the runner chose it (Part
     * 1C). Core Location has no equivalent of Android's flush, so the finish boundary is set and
     * updates stop; fixes already delivered are kept, later ones cannot extend the run. A retry
     * after a failure reuses the retained staging snapshot, and the repository's finish returns the
     * same activity if the earlier attempt had committed.
     */
    private suspend fun commitFinish(timeOnly: Boolean): String = command {
        val active = checkNotNull(session) { "No run is being recorded." }
        check(timeOnly || active.engine.pointCount() >= 2) { "Waiting for usable GPS" }
        if (!finishing) {
            finishing = true
            active.engine.finishAt(AppleRecordingClock.monotonicMillis())
            speech?.stop()
            location.stop()
            monitor?.stop()
            ticker?.cancel()
            ticker = null
            execution?.coordinator?.finishEarly()
            publish()
            val time = AppleRecordingClock.monotonicMillis()
            finalTime = time
            active.engine.event("FINISH", time, AppleRecordingClock.now())
            val finalStatus = active.engine.status(time)
            finalMovingMillis = finalStatus.movingMillis()
            mutableStatus.value = finalStatus
        }
        val retained =
            pendingFinish
                ?: run {
                    flushWithDiagnostics(active)
                    withContext(io) { checkNotNull(repository.unfinished()) }
                        .also {
                            check(it.id == active.session.id)
                            pendingFinish = it
                        }
                }
        val id =
            withContext(io) {
                if (timeOnly && active.engine.pointCount() < 2)
                    repository.finishTimeOnly(retained, finalMovingMillis, false)
                else repository.finish(retained, finalMovingMillis, false)
            }
        // Durable from here: nothing below may throw or suspend.
        savedDiagnostics = troubleshooting?.let { active to it }
        troubleshooting = null
        pendingFinish = null
        finalTime = null
        session = null
        execution = null
        speech = null
        mutableWorkout.value = null
        mutableCue.value = null
        mutableRaceContext.value = null
        finishing = false
        mutableStatus.value = null
        mutableError.value = null
        mutableHeartRate.value = null
        id
    }

    private suspend fun recordSavedDiagnostics() {
        val (active, diagnostics) = savedDiagnostics ?: return
        savedDiagnostics = null
        diagnostics.event("session_saved", AppleRecordingClock.monotonicMillis())
        checkpointDiagnostics(active, "saved", force = true, diagnostics = diagnostics)
    }

    private suspend fun flushWithDiagnostics(active: SharedRecordingSessionCoordinator) {
        try {
            active.flush()
            if (savingFailed) {
                savingFailed = false
                shared(
                    "staging_recovered",
                    DiagnosticOutcome.COMPLETED,
                    recoveryOutcome = "saving-resumed",
                )
            }
        } catch (failure: Exception) {
            if (failure is CancellationException) throw failure
            // Once per interruption: the save is retried every second.
            if (!savingFailed) {
                savingFailed = true
                shared(
                    "staging_failed",
                    DiagnosticOutcome.FAILED,
                    failure,
                    recoveryAction = "retried-every-second",
                )
            }
            troubleshooting?.flushFailed(AppleRecordingClock.monotonicMillis())
            checkpointDiagnostics(active, "staging_failed", force = true)
            throw failure
        }
        checkpointDiagnostics(active, "recording")
    }

    private suspend fun checkpointDiagnostics(
        active: SharedRecordingSessionCoordinator,
        state: String,
        force: Boolean = false,
        diagnostics: RunTroubleshooting? = troubleshooting,
    ) {
        val now = AppleRecordingClock.monotonicMillis()
        if (!force && lastDiagnosticCheckpoint?.let { now - it < 15_000 } == true) return
        val snapshot =
            diagnostics?.snapshot(now, active.engine.pointCount(), active.acknowledgedPointCount)
                ?: return
        lastDiagnosticCheckpoint = now
        withContext(io) {
            runCatching { AppleRecordingDiagnostics.write(active.session, state, snapshot) }
        }
    }

    private fun publish(time: Long = AppleRecordingClock.monotonicMillis()) {
        val engine = session?.engine ?: return
        if (time - lastHeartRateTime > 10_000) mutableHeartRate.value = null
        val status = engine.status(time)
        troubleshooting?.status(status.gps(), time)
        mutableStatus.value = status
        val planned = execution
        val workoutUpdate = planned?.coordinator?.update(status)
        workoutUpdate?.let { update ->
            mutableWorkout.value = update.state()
            update.newEvents().forEach { event ->
                engine.sensorEvent(
                    event.type(),
                    event.step().toDouble(),
                    time,
                    AppleRecordingClock.now(),
                )
            }
        }
        if (finishing) return
        val result =
            cues.update(
                status,
                workoutUpdate,
                planned?.coordinator?.steps().orEmpty(),
                planned?.raceTarget,
                hilly = hillyCourse,
                sustainedMillis = 45_000L,
                miles = miles,
                announceSplits = true,
            )
        mutableRaceContext.value = result.raceContext()
        result.selected()?.let {
            mutableCue.value = it.text()
            if (!status.paused()) speech?.deliver(it.text(), it.haptic())
        }
        result.paceEvent()?.let { engine.event(it, time, AppleRecordingClock.now()) }
    }

    /** Runs a platform delegate callback; a failure is reported, never thrown into the OS. */
    private inline fun guarded(message: String, action: () -> Unit) {
        try {
            action()
        } catch (_: Exception) {
            mutableError.value = message
        }
    }

    private companion object {
        const val UNREADABLE_RECOVERY =
            "An unfinished recording could not be read. It has been left in place. A diagnostic report from Settings helps to find out why."
    }

    private suspend fun <T> command(action: suspend () -> T): T {
        check(NSThread.isMainThread)
        return commands.withLock { action() }
    }
}
