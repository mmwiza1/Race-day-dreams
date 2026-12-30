package org.racedaydreams.coach.strength

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.withLock
import org.racedaydreams.coach.application.applicationIoDispatcher
import org.racedaydreams.domain.coaching.CoachingRepository
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.diagnostics.Diagnostics
import org.racedaydreams.domain.preparation.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.storage.*

/**
 * Gym Now: starting, logging and finishing one workout. The parts around it have their own class;
 * they share one state and one command at a time through [GymNowCore].
 */
class SharedGymNowCoordinator(
    database: SqlDatabase,
    repository: GymExecutionRepository,
    associationRepository: GymAssociationRepository,
    programming: StrengthProgrammingRepository,
    coaching: CoachingRepository,
    /** Workouts started before 0.36 still name the older block they came from. */
    olderProgramme: (String, Int) -> GymProgramme?,
    favouriteWorkouts: (Int, Int) -> List<GymWorkoutDefinition>,
    recentActual: (Int) -> List<StrengthSession>,
    finishedActualIds: (List<String>) -> Set<String>,
    retained: GymNowRetainedState,
    scope: CoroutineScope,
    ticks: GymWorkoutSessionCoordinator.TickSource,
    restNow: () -> GymRestTimer.Clock,
    syncRestAlert: (GymRestTimer?, GymRestTimer.Preferences) -> Unit,
    now: () -> Instant,
    offsetAt: (Instant) -> ZoneOffset,
    newId: () -> String,
    ioDispatcher: CoroutineDispatcher = applicationIoDispatcher(),
    /** 0.41: plans the open block's signals for a locked phone; an empty list clears them. */
    syncBlockAlerts: (List<GymBlockAlert>, GymRestTimer.Preferences) -> Unit = { _, _ -> },
) {
    private val core =
        GymNowCore(
            database,
            repository,
            associationRepository,
            programming,
            coaching,
            favouriteWorkouts,
            recentActual,
            finishedActualIds,
            retained,
            scope,
            ticks,
            restNow,
            syncRestAlert,
            syncBlockAlerts,
            now,
            offsetAt,
            newId,
            ioDispatcher,
        )
    val state: StateFlow<GymNowState> = core.mutable.asStateFlow()
    val preparation = GymNowPreparation(core)
    val substitutions = GymNowSubstitutions(core, olderProgramme)
    val blocks = GymNowBlocks(core, ::startSetUpItself, ::endSetUp)
    val builder = GymNowBuilder(core)
    val suggestions = GymNowSuggestions(core, builder, preparation)

    /** 0.25 Part 8G.2 (F25-21): the past-workout form draft, kept in the same retained store. */
    fun refresh() = core.refresh()

    fun updateForm(update: (GymSetDraft) -> GymSetDraft) = core.updateForm(update)

    fun historicalLogDraft(editingId: String?, plannedDay: String? = null) =
        HistoricalLogDraft(core.retained, editingId, plannedDay)

    private var displayJob: Job? = null

    fun clearMessage() {
        core.mutable.update { it.copy(error = null, notice = null) }
    }

    /** 0.34: sound and vibration when an interval or block changes. */
    fun saveCues(cues: BlockCues) =
        core.command(onSuccess = { core.mutable.update { it.copy(cues = cues) } }) {
            BlockCues.save(core.settings, cues)
        }

    /** Keeps the calculator's bar and plates. It never touches the workout or its form. */
    fun savePlates(setups: PlateSetups) {
        val before = core.mutable.value.plates
        core.mutable.update { it.copy(plates = setups) }
        core.scope.launch {
            try {
                withContext(core.ioDispatcher) {
                    core.mutex.withLock { PlateSettings.save(core.settings, setups) }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                core.mutable.update {
                    it.copy(plates = before, error = "Your plates could not be saved.")
                }
            }
        }
    }

    fun startFree(onReady: () -> Unit) =
        core.start(onReady) {
            core.coordinator.start(
                core.newId(),
                GymExecution.Origin.FREE,
                null,
                null,
                core.offsetAt(core.now()),
            )
        }

    val places = TrainingPlaces(core.database, core.scope, core.newId, core.ioDispatcher)

    fun startPlanned(sessionId: String, onReady: () -> Unit) =
        startPlanned(sessionId, null, onReady)

    /**
     * 0.41: [today] is this workout as previewed for other equipment or less time; null starts it
     * as planned.
     */
    fun startPlanned(sessionId: String, today: Elsewhere?, onReady: () -> Unit) {
        val selected = core.mutable.value.programme
        core.start({
            core.mutable.update { it.copy(elsewhere = null) }
            onReady()
        }) {
            val prepared = prepare(selected, sessionId)
            require(sessionId !in completedGymSessions(core.database, prepared.source().id())) {
                "This programmed session is already completed."
            }
            require(
                today == null ||
                    today.sessionId == sessionId && today.planned == prepared.definition()
            ) {
                "The programme changed. Look at today's changes again."
            }
            core.coordinator.start(
                core.newId(),
                GymExecution.Origin.PLANNED,
                prepared.definition(),
                prepared.source(),
                core.offsetAt(core.now()),
            )
            // The workout stays linked to its plan; only what is done today differs.
            if (today != null) core.coordinator.changeForToday(today.result.definition.slots())
        }
    }

    private fun prepare(
        selected: StrengthProgramme?,
        sessionId: String,
    ): GymWorkoutAdapter.PreparedWorkout {
        val reference = core.programming.currentReference()
        require(
            selected != null &&
                reference?.owner() == StrengthProgrammingRepository.Owner.AUTHORED &&
                reference.id() == selected.id() &&
                reference.revision() == selected.revision()
        ) {
            "The programme changed. Review the refreshed session before starting."
        }
        val programme =
            core.programming.programme(reference.id(), reference.revision())
                ?: error("The preserved programme is missing.")
        return GymWorkoutAdapter.fromAuthoredProgramme(programme, sessionId)
    }

    /** Shows what would change in one planned workout with [equipment]. Nothing is saved. */
    fun previewElsewhere(
        sessionId: String,
        equipment: Set<ExerciseMetadata.Equipment>,
        /** The time there is today; null keeps the planned length. */
        minutes: Int? = null,
    ) {
        val state = core.mutable.value
        core.mutable.update { it.copy(elsewhere = null) }
        core.command {
            val prepared = prepare(state.programme, sessionId)
            val programme = state.programme!!
            val day = programme.workouts().first { it.id() == sessionId }.date().getDayOfWeek()
            val settings = programme.settings().on(day)
            val excluded =
                core.exclusions.exclusions().map { it.exerciseId() }.toSet() +
                    state.archivedExerciseIds
            val custom =
                core.programming.customExercises().associate {
                    it.exercise().id()!! to it.equipment()
                }
            val result =
                TodayWorkout.with(
                        prepared.definition(),
                        settings,
                        equipment,
                        excluded + MuscleWishes.exercises(settings.spare()),
                        state.favouriteExerciseIds,
                        custom,
                    )
                    .let { if (minutes == null) it else TodayWorkout.within(it, minutes) }
            core.mutable.update {
                it.copy(elsewhere = Elsewhere(sessionId, prepared.definition(), result))
            }
        }
    }

    fun closeElsewhere() = core.mutable.update { it.copy(elsewhere = null) }

    fun startFavourite(definition: GymWorkoutDefinition, onReady: () -> Unit) =
        core.start(onReady) {
            core.coordinator.start(
                core.newId(),
                GymExecution.Origin.FAVOURITE,
                definition,
                GymExecution.SourceReference(
                    GymExecution.SourceKind.SAVED_WORKOUT,
                    definition.id(),
                    definition.revision(),
                    null,
                ),
                core.offsetAt(core.now()),
            )
        }

    fun repeatPrevious(actualId: String, onReady: () -> Unit) =
        core.start(onReady) {
            val previous =
                core.recentActual(20).firstOrNull { it.id() == actualId }
                    ?: error(
                        "This recent workout is no longer available. Refresh and choose again."
                    )
            val execution = core.repository.load(actualId)?.execution()
            val now = core.now()
            val id = core.newId()
            val prepared =
                if (execution != null && execution.status() == GymExecution.Status.FINISHED)
                    GymWorkoutAdapter.repeatExecution(id, 1, now, "Repeat workout", execution)
                else GymWorkoutAdapter.repeatActual(id, 1, now, "Repeat workout", previous)
            core.coordinator.start(
                core.newId(),
                GymExecution.Origin.REPEATED,
                prepared.definition(),
                prepared.source(),
                core.offsetAt(now),
            )
        }

    fun recover(id: String, onReady: () -> Unit) =
        core.start(onReady) {
            Diagnostics.measure(
                DiagnosticSubsystem.STRENGTH,
                "interrupted_workout_recovery",
                trigger = "user",
                summary = { _: Unit ->
                    val execution = core.coordinator.view().accepted()?.execution()
                    mapOf(
                        "status" to execution?.status()?.name,
                        "hasExecution" to (execution != null),
                    )
                },
            ) {
                core.coordinator.recoverExplicitly(id)
            }
        }

    fun discardUnfinished(id: String) =
        core.command {
            if (core.coordinator.view().accepted()?.execution()?.id() != id)
                core.coordinator.recoverExplicitly(id)
            core.coordinator.discard()
            Diagnostics.record(
                DiagnosticSubsystem.STRENGTH,
                "interrupted_workout_discarded",
                DiagnosticOutcome.COMPLETED,
                trigger = "user",
            )
        }

    fun favouritePage(delta: Int) {
        if (core.mutable.value.busy || core.mutable.value.view?.pending() != null) return
        val page = (core.mutable.value.favouritePage + delta).coerceIn(0, 499)
        if (page == core.mutable.value.favouritePage) return
        core.mutable.update { it.copy(favouritePage = page) }
        core.refresh()
    }

    fun select(slotId: String) = core.command { core.coordinator.selectExercise(slotId) }

    fun addExercise(exercise: StrengthExercise) =
        core.command {
            core.coordinator.addExercises(
                listOf(GymWorkoutDefinition.Slot(core.newId(), exercise, null, null))
            )
        }

    /**
     * 0.34: records the selected exercise by another measurement, such as a SkiErg by distance.
     * Sets already saved keep the measurement they were entered with.
     */
    fun measureBy(profile: StrengthExercise.MeasurementProfile) =
        core.command {
            val slot = core.selectedSlot() ?: error("Choose an exercise.")
            core.coordinator.replaceExercise(
                slot.id(),
                ExerciseMeasurements.recordedBy(slot.exercise(), profile),
            )
        }

    fun pause() = core.command { core.coordinator.pause() }

    fun resume() = core.command { core.coordinator.resume() }

    fun discard() = core.command { core.coordinator.discard() }

    fun retry() =
        core.command(
            allowPending = true,
            onSuccess = {
                val callback = core.afterAcknowledgement
                core.afterAcknowledgement = null
                callback?.invoke()
            },
        ) {
            if (core.associations.view().pending() != null) core.associations.retry()
            else core.coordinator.retryPending()
        }

    fun reviewAssociation(
        proposal: GymWorkoutAssociation.Proposal,
        choice: GymWorkoutAssociation.Choice,
    ) = core.command { core.associations.choose(proposal, choice) }

    fun refreshAssociation() = core.command { core.associations.reloadSaved() }

    fun openCompleted(id: String, onReady: () -> Unit) =
        core.command(onSuccess = onReady) {
            require(core.repository.unfinished().isEmpty()) {
                "Finish or discard the active workout before opening a completed one."
            }
            val stored =
                core.repository.load(id) ?: error("Recorded workout is no longer available.")
            require(stored.execution().status() == GymExecution.Status.FINISHED) {
                "Choose a completed workout."
            }
            core.associations.clear()
            if (stored.execution().origin() != GymExecution.Origin.PLANNED)
                core.associations.review(id)
            core.coordinator = GymWorkoutSessionCoordinator(core.repository, core.ticks)
            core.terminalView = stored
        }

    /** Explicit escape from an unrecoverable stale-write conflict, never a silent pending drop. */
    fun reloadSavedEvidence() =
        core.command(allowPending = true) {
            if (core.associations.view().pending() != null) {
                core.associations.reloadSaved()
                core.mutable.update {
                    it.copy(
                        notice =
                            "Saved association reloaded. Review the current choice before changing it."
                    )
                }
                return@command
            }
            val pending =
                core.coordinator.view().pending() ?: error("There is no unacknowledged write.")
            val stored = core.repository.load(pending.snapshot().id())
            val replacement = GymWorkoutSessionCoordinator(core.repository, core.ticks)
            if (
                stored != null &&
                    stored.execution().status() != GymExecution.Status.FINISHED &&
                    stored.execution().status() != GymExecution.Status.DISCARDED
            )
                replacement.recoverExplicitly(stored.execution().id())
            core.coordinator = replacement
            core.terminalView = stored?.takeIf { !unfinished(it.execution()) }
            core.afterAcknowledgement = null
            core.mutable.update {
                it.copy(
                    notice =
                        "Saved workout reloaded. Your last entry is still in the form; check it before saving again."
                )
            }
        }

    /**
     * 0.41: rest that begins with a saved set, only when the athlete chose that. A timer for the
     * exercise just saved has done its work and ends either way.
     */
    private fun startRestItself(slotId: String) {
        val execution = core.coordinator.view().accepted()?.execution() ?: return
        val now = core.restNow()
        val preferences = core.tools.preferences()
        val running = core.tools.timer(execution.id())?.observe(now)
        if (running?.slotId() == slotId && running.phase() != GymRestTimer.Phase.SKIPPED) {
            val ended = core.tools.change(execution.id()) { old -> requireNotNull(old).skip(now) }
            core.syncRestAlert(ended, preferences)
        }
        if (!preferences.startsItself()) return
        val block =
            execution.openBlock()?.let { open ->
                execution.prescription()?.structure()?.block(open.blockId)
            }
        // A block with its own clock already says when to work and rest.
        if (block != null && block.kind.clocked()) return
        val slot = execution.slots().firstOrNull { it.id() == slotId } ?: return
        val seconds = preparation.restSecondsAfterLastSet(execution, slot, preferences)
        if (seconds <= 0) return
        if (running != null) core.syncRestAlert(running.skip(now), preferences)
        val rest =
            core.tools.change(execution.id()) {
                GymRestTimer.start(execution.id(), core.newId(), seconds, now)
            }
        core.syncRestAlert(rest, preferences)
    }

    /** 0.41: puts a timed result in the form. Nothing is saved until the athlete saves the set. */
    fun useTimedSeconds() {
        val timer = core.mutable.value.restTimer ?: return
        val slot = core.selectedSlot()?.takeIf { it.id() == timer.slotId() } ?: return
        val seconds = GymTimers.recorded(timer) ?: return
        updateForm {
            if (slot.exercise().measurement().usesDuration()) it.copy(seconds = seconds.toString())
            else it.copy(measures = it.measures.copy(time = GymSlotInput.clock(seconds)))
        }
    }

    /** The next block has begun, so its set-up time is over. */
    private fun endSetUp() {
        val execution = core.coordinator.view().accepted()?.execution() ?: return
        if (core.tools.timer(execution.id())?.purpose() == GymRestTimer.Purpose.SETUP)
            skipRunningRest()
    }

    private fun skipRunningRest() {
        val execution = core.coordinator.view().accepted()?.execution() ?: return
        val now = core.restNow()
        val running = core.tools.timer(execution.id())?.observe(now) ?: return
        if (running.phase() != GymRestTimer.Phase.RUNNING) return
        val next = core.tools.change(execution.id()) { old -> requireNotNull(old).skip(now) }
        core.syncRestAlert(next, core.tools.preferences())
    }

    fun restPreferences(value: GymRestTimer.Preferences) =
        core.command {
            core.tools.preferences(value)
            core.savedRest?.let { core.syncRestAlert(it.observe(core.restNow()), value) }
        }

    fun restAction(action: String) =
        core.command {
            val execution =
                core.coordinator.view().accepted()?.execution() ?: error("Open a workout first.")
            val slot = execution.slots().firstOrNull { it.id() == execution.selectedSlotId() }
            val now = core.restNow()
            val previous = core.tools.timer(execution.id())
            val next =
                core.tools.change(execution.id()) { old ->
                    when (action) {
                        "time",
                        "stopwatch" -> {
                            val timed = requireNotNull(slot) { "Choose an exercise first." }
                            val planned = GymTimers.planned(timed).takeIf { action == "time" }
                            val ready = core.tools.preferences().readySeconds()
                            GymRestTimer.start(
                                execution.id(),
                                core.newId(),
                                if (ready > 0) ready else planned ?: GymRestTimer.LONGEST_SECONDS,
                                now,
                                when {
                                    ready > 0 && planned != null -> GymRestTimer.Purpose.READY
                                    ready > 0 -> GymRestTimer.Purpose.READY_STOPWATCH
                                    planned != null -> GymRestTimer.Purpose.EXERCISE
                                    else -> GymRestTimer.Purpose.STOPWATCH
                                },
                                timed.id(),
                            )
                        }
                        "setup" -> setUpTimer(execution, now)
                        "ready-over" -> {
                            val waiting = requireNotNull(old)
                            if (!waiting.purpose().ready()) waiting.observe(now)
                            else
                                waiting.afterReady(
                                    core.newId(),
                                    execution
                                        .slots()
                                        .firstOrNull { it.id() == waiting.slotId() }
                                        ?.let(GymTimers::planned),
                                    now,
                                )
                        }
                        "start" ->
                            if (
                                old?.purpose() == GymRestTimer.Purpose.REST &&
                                    old.observe(now).phase() == GymRestTimer.Phase.RUNNING
                            )
                                old.observe(now)
                            else
                                GymRestTimer.start(
                                    execution.id(),
                                    core.newId(),
                                    preparation.restSecondsAfterLastSet(
                                        execution,
                                        slot,
                                        core.tools.preferences(),
                                    ),
                                    now,
                                )
                        "pause" -> requireNotNull(old).pause(now)
                        "resume" -> requireNotNull(old).resume(now)
                        "reset" -> requireNotNull(old).reset(now)
                        "+30" -> requireNotNull(old).adjust(30, now)
                        "-30" -> requireNotNull(old).adjust(-30, now)
                        "skip" -> requireNotNull(old).skip(now)
                        else -> error("Unknown rest action.")
                    }
                }
            if (previous != null) core.syncRestAlert(previous.skip(now), core.tools.preferences())
            core.syncRestAlert(next, core.tools.preferences())
        }

    private fun setUpTimer(execution: GymExecution, now: GymRestTimer.Clock): GymRestTimer =
        GymRestTimer.start(
            execution.id(),
            core.newId(),
            requireNotNull(GymTimers.setUpSeconds(execution)) { "No set-up time is planned here." },
            now,
            GymRestTimer.Purpose.SETUP,
        )

    /** 0.41: set-up time begins by itself only when rest does; the block waits for the athlete. */
    internal fun startSetUpItself() {
        val execution = core.coordinator.view().accepted()?.execution() ?: return
        val preferences = core.tools.preferences()
        if (!preferences.startsItself() || GymTimers.setUpSeconds(execution) == null) return
        val now = core.restNow()
        core.tools.timer(execution.id())?.let {
            core.syncRestAlert(it.observe(now).skip(now), preferences)
        }
        core.syncRestAlert(
            core.tools.change(execution.id()) { setUpTimer(execution, now) },
            preferences,
        )
    }

    fun nextSuperset() =
        core.command {
            GymSupersets.next(core.coordinator.view().observed() ?: error("Open a workout first."))
                ?.let { core.coordinator.selectExercise(it.slotId()) }
        }

    fun skipMovement() =
        core.command {
            val id =
                core.coordinator.view().observed()?.selectedSlotId() ?: error("Choose an exercise.")
            core.coordinator.skipExercise(id)
            GymSupersets.next(core.coordinator.view().observed() ?: error("Open a workout first."))
                ?.let { core.coordinator.selectExercise(it.slotId()) }
        }

    fun breakSuperset() =
        core.command {
            core.coordinator.breakSuperset(
                core.coordinator.view().observed()?.selectedSlotId() ?: error("Choose an exercise.")
            )
        }

    /** 0.28 UX26-032: loads a saved set into the form for correction. */
    fun beginEditSet(setId: String) {
        if (core.mutable.value.busy || core.mutable.value.view?.pending() != null) return
        val row =
            core.mutable.value.view?.observed()?.actualSets()?.firstOrNull {
                it.actual().id() == setId
            } ?: return
        core.mutable.update { it.copy(editingSetId = setId, form = core.formOf(row)) }
    }

    /** 0.28 UX26-032: leaves correction without changing the saved set. */
    fun cancelEditSet() {
        val slot = core.selectedSlot()
        core.mutable.update {
            it.copy(
                editingSetId = null,
                form =
                    slot?.let { s -> core.drafts.readForm(core.formKey(s.id())) }
                        ?: core.drafts.newForm(),
            )
        }
    }

    /**
     * 0.28 UX26-032: removes a saved set, and the drop stages that belong to it, after the person
     * confirms. Counts, completion, summaries and later analytics read the remaining sets.
     */
    fun removeSet(setId: String) {
        if (core.mutable.value.busy || core.mutable.value.view?.pending() != null) return
        core.command(
            onSuccess = { if (core.mutable.value.editingSetId == setId) cancelEditSet() }
        ) {
            core.coordinator.removeSet(setId)
        }
    }

    fun saveSet() {
        if (core.mutable.value.busy || core.mutable.value.view?.pending() != null) return
        val slot = core.selectedSlot() ?: return
        core.mutable.value.editingSetId?.let { editing ->
            val draft = core.mutable.value.form
            val unit = core.mutable.value.massUnit
            val original =
                core.mutable.value.view?.observed()?.actualSets()?.firstOrNull {
                    it.actual().id() == editing
                } ?: return
            core.command(
                onSuccess = {
                    core.mutable.update {
                        it.copy(
                            editingSetId = null,
                            form = core.drafts.readForm(core.formKey(slot.id())),
                        )
                    }
                }
            ) {
                core.coordinator.editSet(
                    original.slotId(),
                    gymDraftSet(original.exercise(), draft, unit, original.actual()),
                )
            }
            return
        }
        val draft = core.mutable.value.form
        val unit = core.mutable.value.massUnit
        val formKey = core.formKey(slot.id())
        core.afterAcknowledgement = {
            // The band or machine setting and the load basis usually carry to the next set.
            val clean =
                core.drafts
                    .newForm()
                    .copy(
                        setting = draft.setting,
                        loadBasis = draft.loadBasis,
                        configuration = draft.configuration,
                        measures = draft.measures.equipment(),
                    )
            core.drafts.saveForm(formKey, clean)
            core.mutable.update { it.copy(form = clean) }
        }
        core.command(
            onSuccess = {
                core.afterAcknowledgement?.invoke()
                core.afterAcknowledgement = null
            }
        ) {
            val actual = gymDraftSet(slot.exercise(), draft, unit)
            core.coordinator.saveSet(slot.id(), actual)
            // A drop set follows the previous set without rest, so a running timer stops.
            if (actual.dropSet()) skipRunningRest() else startRestItself(slot.id())
        }
    }

    fun finish(early: Boolean = false) {
        if (core.mutable.value.busy || core.mutable.value.view?.pending() != null) return
        if (!early && core.mutable.value.view?.observed()?.hasUnfinishedTargets() == true) {
            core.mutable.update { it.copy(finishEarlyRequired = true) }
            return
        }
        // The choice has been made. A failed write must expose the exact-retry controls,
        // rather than leaving a confirmation dialog over an unacknowledged finish.
        core.mutable.update { it.copy(finishEarlyRequired = false) }
        core.command { core.coordinator.finish(null, "", early) }
    }

    fun clearFinishPrompt() {
        core.mutable.update { it.copy(finishEarlyRequired = false) }
    }

    fun setWorkoutVisible(visible: Boolean) {
        if (!visible) {
            displayJob?.cancel()
            displayJob = null
            val current = core.mutable.value.view
            if (
                !core.mutable.value.busy &&
                    current?.pending() == null &&
                    current?.observed()?.let(::unfinished) == true
            )
                core.command { core.coordinator.checkpoint() }
            return
        }
        if (displayJob != null) return
        displayJob =
            core.scope.launch {
                while (true) {
                    delay(1000)
                    if (!core.mutable.value.busy) {
                        try {
                            observeWorkoutTime()
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            core.mutable.update {
                                it.copy(
                                    error =
                                        error.message
                                            ?: "The workout clock needs review. Saved sets remain on this device."
                                )
                            }
                            break
                        }
                    }
                }
            }
    }

    /** Display ticks never replace a saved terminal projection with an empty coordinator. */
    suspend fun observeWorkoutTime() {
        fun canObserve() =
            !core.mutable.value.busy &&
                core.mutable.value.view?.observed()?.let(::unfinished) == true
        if (!canObserve()) return
        core.mutex.withLock {
            if (!canObserve()) return@withLock
            val observed = withContext(core.ioDispatcher) { core.coordinator.observe() }
            // A command can begin while observation is in flight. It owns the next snapshot.
            if (canObserve())
                core.mutable.update {
                    it.copy(view = observed, restTimer = core.savedRest?.observe(core.restNow()))
                }
        }
        // 0.41: getting ready leads into the exercise by itself.
        val timer = core.mutable.value.restTimer
        if (
            canObserve() &&
                timer?.purpose()?.ready() == true &&
                timer.phase() == GymRestTimer.Phase.COMPLETE
        )
            restAction("ready-over")
    }
}
