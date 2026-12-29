package org.racedaydreams.coach.strength

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.withLock
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.diagnostics.Diagnostics
import org.racedaydreams.domain.preparation.*
import org.racedaydreams.domain.presentation.MassText
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.time.*
import org.racedaydreams.storage.*

/** The most recent workouts the repository serves (`SqliteGymExecutions`: 1–20). */
private const val PREPARATION_HISTORY_LIMIT = 20

/**
 * Warm-up guidance, rest suggestions and new bests for the open workout. None of it can block
 * logging.
 */
class GymNowPreparation internal constructor(private val core: GymNowCore) {
    /** History used by preparation, read once per open workout rather than on every change. */
    private var preparationHistory: Pair<String, List<StrengthSession>>? = null

    private data class RecognitionKey(
        val id: String,
        val startedAt: Instant,
        val offset: ZoneOffset,
        val sets: List<GymExecutionSet>,
        val finished: StrengthSession?,
    )

    /** 0.31.1: the full history is read once per workout; saved sets are then judged in memory. */
    private suspend fun recogniseAchievements(key: RecognitionKey) {
        val bests =
            earlierBests?.takeIf { it.first == key.id }?.second
                ?: withContext(core.ioDispatcher) {
                        core.mutex.withLock { core.coaching.strength() }
                    }
                    .let { history ->
                        withContext(Dispatchers.Default) {
                            StrengthAchievements.earlierBests(history, key.id, key.startedAt)
                        }
                    }
                    .also { earlierBests = key.id to it }
        val found =
            withContext(Dispatchers.Default) {
                StrengthAchievements.recognise(
                    bests,
                    GymExecution.actualBlocks(key.sets),
                    key.id,
                    key.startedAt,
                    key.offset,
                )
            }
        val blocks =
            key.finished
                ?.takeIf { it.blocks().isNotEmpty() }
                ?.let { finished ->
                    val history =
                        withContext(core.ioDispatcher) {
                            core.mutex.withLock { core.coaching.strength() }
                        }
                    withContext(Dispatchers.Default) {
                        ConditioningAnalytics.benchmarks(
                                history.filter {
                                    it.id() != key.id && it.startedAt().isBefore(key.startedAt)
                                } + finished
                            )
                            .flatMap { it.attempts }
                            .filter { it.workoutId == key.id }
                            .associateBy { it.record.block.id }
                    }
                }
                .orEmpty()
        core.mutable.update { current ->
            if (current.view?.observed()?.id() != key.id) current
            else current.copy(recognised = found, blockResults = blocks)
        }
    }

    private data class PreparationKey(
        val id: String,
        val slots: List<GymWorkoutDefinition.Slot>,
        val sets: List<GymExecutionSet>,
        val experience: GymProgramme.Experience,
        val unit: MassUnit,
        val rowerFromProgramme: Boolean,
    )

    private var earlierBests: Pair<String, Map<StrengthRecords.Key, Double>>? = null

    init {
        core.scope.launch {
            core.mutable
                .map { current ->
                    current.view
                        ?.observed()
                        ?.takeIf {
                            it.actualSets().isNotEmpty() &&
                                it.status() != GymExecution.Status.DISCARDED
                        }
                        ?.let {
                            RecognitionKey(
                                it.id(),
                                it.startedAt(),
                                it.offset(),
                                it.actualSets(),
                                it.completedSession(),
                            )
                        }
                }
                .distinctUntilChanged()
                .collectLatest { key ->
                    if (key == null) {
                        if (
                            core.mutable.value.recognised.isNotEmpty() ||
                                core.mutable.value.blockResults.isNotEmpty()
                        )
                            core.mutable.update {
                                it.copy(recognised = emptyList(), blockResults = emptyMap())
                            }
                        return@collectLatest
                    }
                    try {
                        recogniseAchievements(key)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        // Recognition is optional: a failure never blocks logging.
                        Diagnostics.begin(
                                DiagnosticSubsystem.STRENGTH,
                                "pb_recognition",
                                trigger = "set-change",
                            )
                            .fail(
                                error,
                                context = mapOf("sets" to key.sets.size),
                                errorCategory = "recognition",
                                recoveryAction = "badges-hidden",
                            )
                        core.mutable.update { it.copy(recognised = emptyList()) }
                    }
                }
        }
        // 0.26 Part 9E (F26-20): preparation is generated off the UI thread. collectLatest
        // cancels a calculation when a newer workout, exercise or set arrives, and a result is
        // applied only while the same workout is still open, so stale results never overwrite.
        core.scope.launch {
            core.mutable
                .map { current ->
                    val execution = current.view?.observed()
                    if (execution == null || !unfinished(execution)) null
                    else
                        PreparationKey(
                            execution.id(),
                            execution.slots(),
                            execution.actualSets(),
                            experience(current),
                            current.massUnit,
                            programmeRower(current, execution),
                        )
                }
                .distinctUntilChanged()
                .collectLatest { key ->
                    if (key == null) {
                        if (core.mutable.value.preparation != null)
                            core.mutable.update { it.copy(preparation = null) }
                        return@collectLatest
                    }
                    val op =
                        Diagnostics.begin(
                            DiagnosticSubsystem.PREPARATION,
                            "strength_preparation",
                            trigger = "workout-change",
                        )
                    try {
                        refreshPreparation(key, op)
                    } catch (cancelled: CancellationException) {
                        // A newer workout/set superseded this calculation (expected).
                        op.event(
                            DiagnosticOutcome.CANCELLED,
                            context = mapOf("reason" to "superseded"),
                            severity = org.racedaydreams.domain.diagnostics.DiagnosticSeverity.INFO,
                        )
                        throw cancelled
                    } catch (error: Exception) {
                        // Preparation is optional: a failure never blocks the workout.
                        op.fail(
                            error,
                            context = mapOf("slots" to key.slots.size, "sets" to key.sets.size),
                            errorCategory = "generation",
                            recoveryAction = "preparation-hidden",
                        )
                        core.mutable.update { it.copy(preparation = null) }
                    }
                }
        }
    }

    internal fun experience(state: GymNowState): GymProgramme.Experience =
        state.programme?.settings()?.experience() ?: GymProgramme.Experience.BEGINNER

    private fun programmeRower(state: GymNowState, execution: GymExecution): Boolean {
        val source =
            execution.source()?.takeIf { it.kind() == GymExecution.SourceKind.PROGRAMME }
                ?: return false
        val programme =
            state.programme?.takeIf {
                it.id() == source.id() && it.revision() == source.revision() ||
                    it.id() == OlderProgrammes.convertedId(source.id())
            }
        return Equipment.ROWER in programme?.settings()?.equipment().orEmpty()
    }

    internal fun preparationEquipment(
        slots: List<GymWorkoutDefinition.Slot>,
        rowerConfirmed: Boolean,
    ): Set<Equipment> =
        if (rowerConfirmed) certainEquipment(slots) + Equipment.ROWER else certainEquipment(slots)

    private suspend fun refreshPreparation(
        key: PreparationKey,
        op: org.racedaydreams.domain.diagnostics.DiagnosticOperation? = null,
    ) {
        data class Stored(
            val preference: PreparationPreference,
            val progress: PreparationProgress,
            val history: List<StrengthSession>,
        )
        val stored =
            withContext(core.ioDispatcher) {
                core.mutex.withLock {
                    val history =
                        preparationHistory?.takeIf { it.first == key.id }?.second
                            // UX26-001: the repository serves at most 20 recent workouts; asking
                            // for
                            // 40 threw on every workout, so preparation was always hidden.
                            ?: core.recentActual(PREPARATION_HISTORY_LIMIT).also {
                                preparationHistory = key.id to it
                            }
                    Stored(
                        PreparationPreferences.read(core.settings),
                        PreparationProgressStore.read(
                            core.settings,
                            PreparationDiscipline.STRENGTH,
                            key.id,
                        ),
                        history,
                    )
                }
            }
        val options =
            withContext(Dispatchers.Default) {
                StrengthPreparation.options(
                    StrengthPreparationContext(
                        slots = key.slots,
                        sessionMinutes = stored.progress.sessionMinutes,
                        experience = key.experience,
                        history = stored.history,
                        now = core.now(),
                        availableEquipment =
                            preparationEquipment(
                                key.slots,
                                key.rowerFromProgramme || stored.progress.rowerConfirmed,
                            ),
                        todaySets = key.sets,
                        configurations =
                            key.sets
                                .mapNotNull { set ->
                                    set.actual().configuration()?.let { set.slotId() to it }
                                }
                                .toMap(),
                        unit = key.unit,
                    )
                )
            }
        val recorded = key.sets.filter { it.actual().warmUp() }.map { it.exercise().id() }.toSet()
        val choice =
            PreparationPreferences.resolve(
                stored.preference,
                stored.progress.override,
                options.levels,
            )
        var applied = false
        core.mutable.update { current ->
            if (current.view?.observed()?.id() != key.id) current
            else {
                applied = true
                current.copy(
                    preparation =
                        StrengthPreparationView(
                            key.id,
                            options,
                            stored.preference,
                            current.preparation?.takeIf { it.workoutKey == key.id }?.progress
                                ?: stored.progress,
                            recorded,
                        )
                )
            }
        }
        // Distinguish "intentionally hidden" from "generated but empty" and "stale result".
        val chosen = options.plan(choice.level)
        op?.event(
            when {
                !applied -> DiagnosticOutcome.SKIPPED
                chosen.items.isEmpty() && choice.level != PreparationLevel.SKIP ->
                    DiagnosticOutcome.PARTIAL
                else -> DiagnosticOutcome.COMPLETED
            },
            context =
                mapOf(
                    "slots" to key.slots.size,
                    "sets" to key.sets.size,
                    "experience" to key.experience.name,
                    "preference" to stored.preference.name,
                    "override" to stored.progress.override?.name,
                    "level" to choice.level.name,
                    "visible" to choice.visible,
                    "levels" to options.levels.joinToString("|") { it.name },
                    "items" to
                        options.plans.entries.joinToString("|") {
                            "${it.key.name}:${it.value.items.size}"
                        },
                    "estimatedSeconds" to chosen.reservedSeconds + chosen.additionalSeconds,
                    "historySessions" to stored.history.size,
                    "result" to
                        when {
                            !applied -> "discarded-stale-workout"
                            !choice.visible -> "hidden-by-preference"
                            chosen.items.isEmpty() -> "empty-plan"
                            else -> "delivered"
                        },
                ),
            severity =
                if (applied && chosen.items.isEmpty() && choice.level != PreparationLevel.SKIP)
                    org.racedaydreams.domain.diagnostics.DiagnosticSeverity.WARNING
                else null,
        )
    }

    /**
     * Equipment the open workout certainly has: items every setup of one of its exercises needs.
     * Preparation then never suggests equipment the user may not have.
     */
    private fun certainEquipment(
        slots: List<GymWorkoutDefinition.Slot>
    ): Set<org.racedaydreams.domain.strength.ExerciseMetadata.Equipment> =
        slots
            .flatMap { slot ->
                val alternatives =
                    ExerciseMetadataCatalog.find(slot.exercise().id())
                        ?.equipment()
                        ?.alternatives()
                        .orEmpty()
                if (alternatives.isEmpty()) emptySet()
                else alternatives.reduce { a, b -> a intersect b }
            }
            .toSet()

    /** Records the user's preparation choices for the open workout (D-4). Never a set. */
    fun preparationProgress(progress: PreparationProgress) {
        val current = core.mutable.value.preparation ?: return
        if (current.workoutKey != progress.workoutKey) return
        core.mutable.update { it.copy(preparation = current.copy(progress = progress)) }
        core.scope.launch {
            try {
                withContext(core.ioDispatcher) {
                    core.mutex.withLock { PreparationProgressStore.write(core.settings, progress) }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Progress is a convenience; the workout itself is unaffected.
            }
        }
    }

    /**
     * Fills the set form with a warm-up step: the warm-up flag, repetitions and, when the step has
     * a load, its weight in the user's unit. Nothing is recorded until the user saves the set, and
     * recorded sets are never changed.
     */
    fun useWarmUpStep(sets: WarmUpSets, step: WarmUpStep) {
        val target = sets.slotId ?: return
        if (core.selectedSlot()?.id() != target) {
            // Move to the exercise first; the form belongs to the selected exercise.
            core.command(onSuccess = { fillWarmUpForm(sets, step) }) {
                core.coordinator.selectExercise(target)
            }
            return
        }
        fillWarmUpForm(sets, step)
    }

    private fun fillWarmUpForm(sets: WarmUpSets, step: WarmUpStep) {
        if (core.selectedSlot()?.id() != sets.slotId) return
        core.updateForm {
            it.copy(
                warmUp = true,
                dropSet = false,
                kilograms =
                    step.kilograms?.let { kg -> MassText.entry(kg, core.mutable.value.massUnit) }
                        ?: it.kilograms,
                repetitions =
                    if (step.repetitions > 0) step.repetitions.toString() else it.repetitions,
                loadBasis =
                    when (sets.loadLabel) {
                        LoadLabel.PER_DUMBBELL,
                        LoadLabel.PER_KETTLEBELL ->
                            if (SetDetailsPolicy.loadBasisChoice(sets.exerciseId))
                                ExerciseConventions.Load.EACH_IMPLEMENT.name
                            else it.loadBasis
                        LoadLabel.TOTAL ->
                            if (SetDetailsPolicy.loadBasisChoice(sets.exerciseId))
                                ExerciseConventions.Load.TOTAL.name
                            else it.loadBasis
                        else -> it.loadBasis
                    },
            )
        }
    }

    /**
     * The rest suggestion shown and used by the timer for [slot]: see [restSecondsAfterLastSet].
     */
    fun restSuggestion(slot: GymWorkoutDefinition.Slot): Int {
        val execution = core.mutable.value.view?.observed()
        return if (execution == null)
            GymRestTimer.suggestedSeconds(
                slot.target()?.restSeconds(),
                core.mutable.value.restPreferences,
            )
        else restSecondsAfterLastSet(execution, slot, core.mutable.value.restPreferences)
    }

    /**
     * Rest after the most recent saved set of [slot] (F26-10). The classification follows the saved
     * warm-up flag of that set, never its position on screen: after a warm-up set the preparation
     * guidance applies, otherwise the unchanged working-set rule.
     */
    private fun blockRest(execution: GymExecution): Int? {
        val open = execution.openBlock() ?: return null
        val block = execution.prescription()?.structure()?.block(open.blockId) ?: return null
        if (block.kind == WorkoutBlock.Kind.SETS) return null
        val counts =
            block.slotIds.map { id ->
                execution.actualSets().count {
                    it.slotId() == id && it.actual().countsAsWorkingSet()
                }
            }
        // Between rounds the round's rest applies; within a round, the rest between exercises.
        return if (counts.toSet().size == 1) block.restSeconds else block.stationRestSeconds ?: 0
    }

    internal fun restSecondsAfterLastSet(
        execution: GymExecution,
        slot: GymWorkoutDefinition.Slot?,
        preferences: GymRestTimer.Preferences,
    ): Int {
        val working =
            GymRestTimer.suggestedSeconds(
                blockRest(execution) ?: slot?.target()?.restSeconds(),
                preferences,
            )
        if (slot == null) return working
        val sets = execution.actualSets().filter { it.slotId() == slot.id() }
        val last = sets.lastOrNull() ?: return working
        if (!last.actual().warmUp()) return working
        val guidance =
            core.mutable.value.preparation
                ?.takeIf { it.workoutKey == execution.id() }
                ?.warmUpFor(slot.id())
                ?: WarmUpSetPlanner.plan(
                    slot,
                    emptyList(),
                    core.now(),
                    PreparationLevel.STANDARD,
                    GymProgramme.Experience.BEGINNER,
                )
        return WarmUpRest.afterLastSet(sets.map { it.actual().warmUp() }, working, guidance)
    }
}
