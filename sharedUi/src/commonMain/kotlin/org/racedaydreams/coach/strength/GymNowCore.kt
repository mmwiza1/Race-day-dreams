package org.racedaydreams.coach.strength

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.coaching.CoachingRepository
import org.racedaydreams.domain.preparation.*
import org.racedaydreams.domain.presentation.MassText
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.storage.*

/**
 * What every part of Gym Now shares: one state, one open workout, and one command at a time. Only
 * [command] and [start] write a workout. A part adds what its own screen does and nothing else.
 */
internal class GymNowCore(
    val database: SqlDatabase,
    val repository: GymExecutionRepository,
    associationRepository: GymAssociationRepository,
    val programming: StrengthProgrammingRepository,
    val coaching: CoachingRepository,
    private val favouriteWorkouts: (Int, Int) -> List<GymWorkoutDefinition>,
    val recentActual: (Int) -> List<StrengthSession>,
    private val finishedActualIds: (List<String>) -> Set<String>,
    val retained: GymNowRetainedState,
    val scope: CoroutineScope,
    val ticks: GymWorkoutSessionCoordinator.TickSource,
    val restNow: () -> GymRestTimer.Clock,
    val syncRestAlert: (GymRestTimer?, GymRestTimer.Preferences) -> Unit,
    private val syncBlockAlerts: (List<GymBlockAlert>, GymRestTimer.Preferences) -> Unit,
    val now: () -> Instant,
    val offsetAt: (Instant) -> ZoneOffset,
    val newId: () -> String,
    val ioDispatcher: CoroutineDispatcher,
) {
    val drafts = GymNowDrafts(retained, newId, now)

    var savedRest: GymRestTimer? = null

    val tools = SqliteGymTools(database)

    val structures = SqliteStructureTemplates(database)

    val settings = SqliteSettings(database)

    val userChoices = SqliteStrengthChoices(database)

    val exclusions = SqliteExerciseExclusions(database)

    val associations = GymAssociationCoordinator(associationRepository, { now() }, { newId() })

    val mutex = Mutex()

    var coordinator = GymWorkoutSessionCoordinator(repository, ticks)

    val mutable =
        MutableStateFlow(
            GymNowState(
                builder = drafts.readBuilder(),
                form =
                    (retained["gym.form.selected"] as? String)?.let(drafts::readForm)
                        ?: drafts.newForm(),
            )
        )

    var afterAcknowledgement: (() -> Unit)? = null

    var terminalView: GymExecutionRepository.Stored? = null

    data class Panel(
        val restPreferences: GymRestTimer.Preferences,
        val restTimer: GymRestTimer?,
        val programme: StrengthProgramme?,
        val unfinished: List<GymExecutionRepository.Summary>,
        val favourites: List<GymWorkoutDefinition>,
        val hasMore: Boolean,
        val recent: List<StrengthSession>,
        val exercises: List<StrengthExercise>,
        val favouriteIds: Set<String>,
        val archivedIds: Set<String>,
        val excludedIds: Set<String>,
        val exerciseNames: Map<String, List<String>>,
        val nativeRecentIds: Set<String>,
        val completedProgrammeSessions: Set<String>,
        val nearbyDemandingRunDates: Set<LocalDate>,
        val massUnit: MassUnit,
        val plates: PlateSetups,
        val structures: List<StructureTemplate>,
        val cues: BlockCues,
        val suggested: SuggestedSetup,
    )

    var suggestedFrom: Pair<Any, SuggestedSetup>? = null

    /** Read again only when the programme or the newest workout changes, not after every set. */
    fun suggested(programme: StrengthProgramme?, recent: List<StrengthSession>): SuggestedSetup {
        val key = Triple(programme?.id(), programme?.revision(), recent.firstOrNull()?.id())
        suggestedFrom
            ?.takeIf { it.first == key }
            ?.let {
                return it.second
            }
        val history = if (programme == null && recent.isNotEmpty()) recentActual(60) else recent
        return SuggestedSetup.of(programme?.settings(), history, now()).also {
            suggestedFrom = key to it
        }
    }

    fun panel(page: Int): Panel {
        val saved = favouriteWorkouts(21, page * 20)
        val choices = userChoices.choices()
        val recent = recentActual(10)
        val reference = programming.currentReference()
        val authored =
            if (reference?.owner() == StrengthProgrammingRepository.Owner.AUTHORED)
                programming.programme(reference.id(), reference.revision())
                    ?: error("The preserved authored programme is missing.")
            else null
        val observed = coordinator.view().observed()
        val executionId = observed?.id()
        savedRest
            ?.takeIf {
                it.executionId() != executionId ||
                    observed?.status() in
                        listOf(GymExecution.Status.FINISHED, GymExecution.Status.DISCARDED)
            }
            ?.let { syncRestAlert(it.skip(restNow()), tools.preferences()) }
        val rest = executionId?.let(tools::timer)
        val unfinished = repository.unfinished()
        // Preparation progress belongs only to a workout that can still be resumed (Part 9E):
        // one record per discipline at most, removed once its workout is finished or discarded.
        PreparationProgressStore.clearUnless(
            settings,
            PreparationDiscipline.STRENGTH,
            unfinished.mapNotNull { it.id() }.toSet(),
        )
        return Panel(
            tools.preferences(),
            rest,
            authored,
            unfinished,
            saved.take(20),
            saved.size > 20,
            recent,
            coaching.exercises(),
            choices.filter { it.favourite() }.map { it.exerciseId() }.toSet(),
            choices.filter { it.archived() }.map { it.exerciseId() }.toSet(),
            exclusions.exclusions().map { it.exerciseId() }.toSet(),
            userChoices.names(),
            finishedActualIds(recent.map { it.id() }),
            reference?.let { completedGymSessions(database, it.id()) } ?: emptySet(),
            nearbyDemandingRunDates(),
            runCatching { MassUnit.valueOf(settings.getSetting("mass.unit") ?: "KG") }
                .getOrDefault(MassUnit.KG),
            PlateSettings.read(settings),
            structures.all(),
            BlockCues.read(settings),
            suggested(authored, recent),
        )
    }

    fun nearbyDemandingRunDates(): Set<LocalDate> {
        val instant = now()
        val today = CalendarDates.atOffset(instant, offsetAt(instant))
        return coaching
            .current()
            ?.plan()
            ?.workouts()
            .orEmpty()
            .filter {
                it.date().toEpochDay() in
                    today.minusDays(1).toEpochDay()..today.plusDays(1).toEpochDay() &&
                    org.racedaydreams.domain.recovery.TrainingRecovery.demanding(it)
            }
            .map { it.date() }
            .toSet()
    }

    fun command(onSuccess: () -> Unit = {}, allowPending: Boolean = false, action: () -> Unit) {
        if (
            mutable.value.busy ||
                !allowPending &&
                    (mutable.value.view?.pending() != null ||
                        mutable.value.association?.pending() != null)
        )
            return
        mutable.update { it.copy(busy = true, error = null, notice = null) }
        scope.launch {
            var accepted = false
            var failure: String? = null
            var view: GymWorkoutSessionCoordinator.View? = null
            var fresh: Panel? = null
            try {
                withContext(ioDispatcher) {
                    mutex.withLock {
                        try {
                            action()
                            accepted = true
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            failure =
                                error.message
                                    ?: "The workout could not be saved. What you entered is still here."
                        }
                        view =
                            coordinator.view().let { current ->
                                if (
                                    current.accepted() == null &&
                                        current.pending() == null &&
                                        terminalView != null
                                )
                                    GymWorkoutSessionCoordinator.View(
                                        terminalView,
                                        terminalView!!.execution(),
                                        null,
                                    )
                                else current
                            }
                        try {
                            // After every change of the workout, so nothing old is announced.
                            tools.preferences().let { chosen ->
                                syncBlockAlerts(
                                    if (chosen.notifications()) GymBlockAlerts.of(view?.observed())
                                    else emptyList(),
                                    chosen,
                                )
                            }
                            val completed = view?.accepted()?.execution()
                            if (
                                completed?.status() == GymExecution.Status.FINISHED &&
                                    completed.origin() != GymExecution.Origin.PLANNED &&
                                    associations.view().actualId() != completed.id()
                            ) {
                                associations.review(completed.id())
                            }
                            fresh = panel(mutable.value.favouritePage)
                            if (fresh?.restTimer != null)
                                restNow() // initialise private epoch on IO
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            if (failure == null)
                                failure =
                                    error.message ?: "Saved workout information could not be read."
                        }
                    }
                }
                val snapshot = view
                savedRest = fresh?.restTimer
                mutable.update { previous ->
                    previous
                        .copy(
                            restPreferences = fresh?.restPreferences ?: previous.restPreferences,
                            restTimer = savedRest?.observe(restNow()),
                            loading = false,
                            // Acknowledgement callbacks still own form cleanup. Keep input disabled
                            // until syncFormToSelection/onSuccess finish; finally publishes idle.
                            busy = true,
                            error = failure,
                            programme =
                                if (fresh != null) fresh!!.programme else previous.programme,
                            unfinished = fresh?.unfinished ?: previous.unfinished,
                            favourites = fresh?.favourites ?: previous.favourites,
                            hasMoreFavourites = fresh?.hasMore ?: previous.hasMoreFavourites,
                            recent = fresh?.recent ?: previous.recent,
                            exercises = fresh?.exercises ?: previous.exercises,
                            favouriteExerciseIds =
                                fresh?.favouriteIds ?: previous.favouriteExerciseIds,
                            archivedExerciseIds =
                                fresh?.archivedIds ?: previous.archivedExerciseIds,
                            excludedExerciseIds =
                                fresh?.excludedIds ?: previous.excludedExerciseIds,
                            exerciseNames = fresh?.exerciseNames ?: previous.exerciseNames,
                            view = snapshot,
                            association = associations.view(),
                            nativeRecentIds = fresh?.nativeRecentIds ?: previous.nativeRecentIds,
                            completedProgrammeSessions =
                                fresh?.completedProgrammeSessions
                                    ?: previous.completedProgrammeSessions,
                            nearbyDemandingRunDates =
                                fresh?.nearbyDemandingRunDates ?: previous.nearbyDemandingRunDates,
                            massUnit = fresh?.massUnit ?: previous.massUnit,
                            plates = fresh?.plates ?: previous.plates,
                            structures = fresh?.structures ?: previous.structures,
                            cues = fresh?.cues ?: previous.cues,
                            suggested = fresh?.suggested ?: previous.suggested,
                        )
                        .let { next ->
                            // 0.28 UX26-014: a finished generated workout must not leave its
                            // preview
                            // behind as something to start again.
                            val finished = snapshot?.accepted()?.execution()
                            if (
                                finished?.status() == GymExecution.Status.FINISHED &&
                                    finished.prescription()?.id() ==
                                        next.generated?.definition()?.id() &&
                                    next.generated != null
                            )
                                next.copy(
                                    generated = null,
                                    generatedMissingGoals = emptyList(),
                                    generatedSwap = null,
                                    generatedPreparation = null,
                                    generatedEstimateMinutes = null,
                                )
                            else next
                        }
                }
                syncFormToSelection()
                if (accepted && snapshot?.pending() == null) onSuccess()
                else if (snapshot?.pending() == null) afterAcknowledgement = null
            } finally {
                mutable.update { it.copy(busy = false, loading = false) }
            }
        }
    }

    fun start(onReady: () -> Unit, action: () -> Unit) {
        if (
            mutable.value.busy ||
                mutable.value.view?.pending() != null ||
                mutable.value.association?.pending() != null
        )
            return
        afterAcknowledgement = onReady
        command(
            onSuccess = {
                afterAcknowledgement?.invoke()
                afterAcknowledgement = null
            }
        ) {
            associations.clear()
            action()
            terminalView = null
            mutable.update { it.copy(finishEarlyRequired = false) }
        }
    }

    fun refresh() = command(allowPending = true) { Unit }

    fun selectedSlot(): GymWorkoutDefinition.Slot? {
        val current = mutable.value.view?.observed() ?: return null
        return current.slots().firstOrNull { it.id() == current.selectedSlotId() }
    }

    fun syncFormToSelection() {
        val slot = selectedSlot() ?: return
        val current = mutable.value.form
        val key = formKey(slot.id())
        val selected = (retained["gym.form.selected"] as? String)
        if (selected != key) {
            if (selected != null) drafts.saveForm(selected, current)
            mutable.update { it.copy(form = drafts.readForm(key), editingSetId = null) }
            retained["gym.form.selected"] = key
        }
    }

    fun formKey(slotId: String): String = "${mutable.value.view?.observed()?.id()}::$slotId"

    /** A saved result as it was typed. */
    fun formOf(row: GymExecutionSet): GymSetDraft {
        val set = row.actual()
        val unit = mutable.value.massUnit
        val profile = row.exercise().measurement()
        return GymSetDraft(
            id = set.id(),
            kilograms =
                if (profile.usesLoad() && set.kilograms() > 0)
                    org.racedaydreams.domain.presentation.MassText.number(set.kilograms(), unit)
                else "",
            repetitions = if (profile.usesReps()) set.reps().toString() else "",
            seconds = set.durationSeconds()?.toString().orEmpty(),
            metres =
                set.distanceMetres()
                    ?.let {
                        org.racedaydreams.domain.presentation.StrengthPrescriptionText.number(it)
                    }
                    .orEmpty(),
            effort =
                (set.repetitionsInReserve() ?: set.rpe())
                    ?.let {
                        org.racedaydreams.domain.presentation.StrengthPrescriptionText.number(it)
                    }
                    .orEmpty(),
            rir = set.repetitionsInReserve() != null,
            warmUp = set.warmUp(),
            setting = set.setting().orEmpty(),
            dropSet = set.dropSet(),
            loadBasis = set.loadBasis()?.name.orEmpty(),
            configuration = set.configuration(),
            measures = MeasureDraft.of(set.measures()),
        )
    }

    fun updateForm(update: (GymSetDraft) -> GymSetDraft) {
        if (mutable.value.busy || mutable.value.view?.pending() != null) return
        val next = update(mutable.value.form)
        // The reason the last save was refused goes once the set is corrected.
        mutable.update { it.copy(form = next, error = null) }
        // A correction is not the next set's draft, so it is not retained over it.
        if (mutable.value.editingSetId == null)
            selectedSlot()?.let { drafts.saveForm(formKey(it.id()), next) }
    }
}

internal fun unfinished(execution: GymExecution) =
    execution.status() != GymExecution.Status.FINISHED &&
        execution.status() != GymExecution.Status.DISCARDED
