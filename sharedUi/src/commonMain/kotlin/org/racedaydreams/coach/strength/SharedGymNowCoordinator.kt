package org.racedaydreams.coach.strength

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.racedaydreams.coach.application.applicationIoDispatcher
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.coaching.CoachingRepository
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.diagnostics.Diagnostics
import org.racedaydreams.domain.preparation.*
import org.racedaydreams.domain.presentation.MassText
import org.racedaydreams.domain.recovery.HybridCoordination
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.time.*
import org.racedaydreams.storage.*

/** Platform-owned saved input. Values are strings, integers or lists of strings; never actuals. */
interface GymNowRetainedState {
    operator fun get(key: String): Any?

    operator fun set(key: String, value: Any?)

    fun remove(key: String)

    fun strings(key: String): List<String>?
}

/**
 * Inputs are retained separately from actual evidence. A successful acknowledgement clears a set.
 */
data class GymSetDraft(
    val id: String,
    val kilograms: String = "",
    val repetitions: String = "",
    val seconds: String = "",
    val metres: String = "",
    val effort: String = "",
    val rir: Boolean = false,
    val warmUp: Boolean = false,
    /** 0.24 Part 7D: optional band, machine or counterweight label; never kilograms. */
    val setting: String = "",
    /** 0.24 Part 7D: this set follows the previous one immediately at a lower load. */
    val dropSet: Boolean = false,
    /** 0.24 Part 7D: "EACH_IMPLEMENT" or "TOTAL" for mixed-equipment exercises; blank = default. */
    val loadBasis: String = "",
    val configuration: String? = null,
    /** 0.34: other measurements typed for the same effort. */
    val measures: MeasureDraft = MeasureDraft(),
)

data class GymBuilderDraft(
    val id: String,
    val revision: Int = 1,
    val createdAt: Instant,
    val title: String = "",
    val slots: List<GymWorkoutDefinition.Slot> = emptyList(),
    val savedRevision: Int? = null,
    /** 0.34: the blocks and their time; null for an ordinary workout. */
    val structure: WorkoutStructure? = null,
) {
    fun layout(): WorkoutLayout = WorkoutLayout(slots, structure)

    internal fun with(layout: WorkoutLayout): GymBuilderDraft =
        copy(slots = layout.slots, structure = layout.structure)
}

/** 0.34: one exercise of a round being recorded. Nothing is saved until the athlete confirms. */
data class RoundEntry(
    val slotId: String,
    val exercise: StrengthExercise,
    val form: GymSetDraft,
    /** The exercise was left out of this round. */
    val skipped: Boolean = false,
)

/** 0.35: the result of one run or station being entered or corrected. */
data class PartEntry(
    val blockId: String,
    val round: Int,
    val row: RoundEntry,
    /** When the part ended, from the start of the block. Null while correcting an older one. */
    val endedMillis: Long?,
    val outcome: BlockPart.Outcome = BlockPart.Outcome.COMPLETED,
)

data class GymNowState(
    val restPreferences: GymRestTimer.Preferences = GymRestTimer.Preferences.defaults(),
    val restTimer: GymRestTimer? = null,
    val loading: Boolean = true,
    val busy: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
    val programme: StrengthProgramme? = null,
    val unfinished: List<GymExecutionRepository.Summary> = emptyList(),
    val favourites: List<GymWorkoutDefinition> = emptyList(),
    val favouritePage: Int = 0,
    val hasMoreFavourites: Boolean = false,
    val recent: List<StrengthSession> = emptyList(),
    val exercises: List<StrengthExercise> = emptyList(),
    val favouriteExerciseIds: Set<String> = emptySet(),
    val excludedExerciseIds: Set<String> = emptySet(),
    val archivedExerciseIds: Set<String> = emptySet(),
    val view: GymWorkoutSessionCoordinator.View? = null,
    val form: GymSetDraft,
    val builder: GymBuilderDraft,
    val generated: GymNowWorkouts.Suggestion? = null,
    val generatedSwap: GeneratedWorkoutSwap? = null,
    /** 0.36: goal exercises this suggestion cannot train with the chosen equipment. */
    val generatedMissingGoals: List<MissingGoal> = emptyList(),
    /** 0.36 (UX-11): what a new suggestion can start from, and where that came from. */
    val suggested: SuggestedSetup = SuggestedSetup(),
    val finishEarlyRequired: Boolean = false,
    val substitution: GymSwapState? = null,
    val association: GymAssociationCoordinator.View? = null,
    val nativeRecentIds: Set<String> = emptySet(),
    val completedProgrammeSessions: Set<String> = emptySet(),
    val nearbyDemandingRunDates: Set<LocalDate> = emptySet(),
    /**
     * The user's mass unit setting. Loads are typed and shown in it; [GymSetDraft.kilograms] holds
     * the typed text in this unit and is converted to kilograms only when a set is saved (B-05).
     */
    val massUnit: MassUnit = MassUnit.KG,
    /** 0.31: the bar and plates of the plate calculator. */
    val plates: PlateSetups = PlateSetups(),
    /** 0.26 Part 9E: optional preparation for the open workout; null while not applicable. */
    val preparation: StrengthPreparationView? = null,
    /** 0.26 Part 9E: a one-line preparation estimate for the generated workout preview. */
    val generatedPreparation: String? = null,
    /** 0.28 UX26-032: the saved set being corrected; the form holds its values. */
    val editingSetId: String? = null,
    /** 0.28 PA26-001: the generated workout's estimated length, not the requested one. */
    val generatedEstimateMinutes: Int? = null,
    /** 0.31.1: new PBs and first benchmarks in the open or just finished workout. */
    val recognised: List<StrengthAchievements.Recognition> = emptyList(),
    /** 0.34: how the finished workout's blocks compare with earlier ones, by block. */
    val blockResults: Map<String, ConditioningAnalytics.Attempt> = emptyMap(),
    /** 0.34: saved arrangements of blocks. */
    val structures: List<StructureTemplate> = emptyList(),
    /** 0.34: the round being recorded in the current block. */
    val round: List<RoundEntry>? = null,
    /** 0.35: the run or station whose result is being entered. */
    val part: PartEntry? = null,
    val cues: BlockCues = BlockCues(),
)

/**
 * Preparation for one open workout. [options] are regenerated from the workout and history, never
 * stored; [progress] holds only the user's choices (D-4). [recordedWarmUps] are exercises with an
 * actually saved warm-up set in this workout.
 */
data class StrengthPreparationView(
    val workoutKey: String,
    val options: PreparationOptions,
    val preference: PreparationPreference,
    val progress: PreparationProgress,
    val recordedWarmUps: Set<String>,
) {
    /** The plan for the level currently chosen, or null when suggestions are hidden or skipped. */
    fun activePlan(): PreparationPlan? {
        val choice = PreparationPreferences.resolve(preference, progress.override, options.levels)
        if (!choice.visible || progress.skipped) return null
        return options.plan(choice.level)
    }

    /** The warm-up sets suggested for [slotId] at the chosen level, if any. */
    fun warmUpFor(slotId: String): WarmUpSets? =
        activePlan()?.items?.firstNotNullOfOrNull {
            it.warmUpSets?.takeIf { s -> s.slotId == slotId }
        }

    /**
     * UX26-020: why [warmUpFor] has nothing for [slotId], in words specific to the cause. Null when
     * warm-up sets are suggested.
     */
    fun warmUpUnavailableReason(
        slotId: String,
        exerciseName: String? = null,
        loaded: Boolean = true,
        workedToday: Boolean = false,
    ): String? {
        if (warmUpFor(slotId) != null) return null
        val choice = PreparationPreferences.resolve(preference, progress.override, options.levels)
        val plan = activePlan()
        return when {
            progress.skipped ->
                "You skipped preparation for this workout, so no warm-up sets are suggested."
            !choice.visible -> "Preparation suggestions are hidden in your preparation setting."
            choice.level == PreparationLevel.SKIP -> "Preparation is set to skip for this workout."
            !loaded -> GymWarmupReasons.NOT_LOADED
            workedToday -> GymWarmupReasons.ALREADY_WORKED
            exerciseName != null &&
                plan?.notes?.any { it.startsWith("$exerciseName follows a movement") } == true ->
                "$exerciseName follows a movement you have already warmed up; begin its first set with control."
            options.plans.values.any { p -> p.items.any { it.warmUpSets?.slotId == slotId } } ->
                "Warm-up sets for this exercise are in a fuller preparation level."
            else -> GymWarmupReasons.NOT_PLANNED
        }
    }
}

object GymWarmupReasons {
    const val GENERATING = "Preparation is still being prepared for this workout."
    const val NOT_LOADED = "This exercise doesn't use added load, so it needs no ramp-up sets."
    const val ALREADY_WORKED =
        "You've already done working sets of this exercise today, so it's warm."
    const val NOT_PLANNED =
        "This exercise is a lighter or accessory movement, so the plan doesn't include ramp-up sets for it."
}

data class GeneratedWorkoutSwap(
    val slotId: String,
    val choices: List<ExerciseSubstitutionEngine.Suggestion>,
)

/** Original Gym Now feature operations over one execution coordinator and one database pool. */
class SharedGymNowCoordinator(
    private val database: SqlDatabase,
    private val repository: GymExecutionRepository,
    associationRepository: GymAssociationRepository,
    private val programming: StrengthProgrammingRepository,
    private val coaching: CoachingRepository,
    /** Workouts started before 0.36 still name the older block they came from. */
    private val olderProgramme: (String, Int) -> GymProgramme?,
    private val favouriteWorkouts: (Int, Int) -> List<GymWorkoutDefinition>,
    private val recentActual: (Int) -> List<StrengthSession>,
    private val finishedActualIds: (List<String>) -> Set<String>,
    private val retained: GymNowRetainedState,
    private val scope: CoroutineScope,
    private val ticks: GymWorkoutSessionCoordinator.TickSource,
    private val restNow: () -> GymRestTimer.Clock,
    private val syncRestAlert: (GymRestTimer?, GymRestTimer.Preferences) -> Unit,
    private val now: () -> Instant,
    private val offsetAt: (Instant) -> ZoneOffset,
    private val newId: () -> String,
    private val ioDispatcher: CoroutineDispatcher = applicationIoDispatcher(),
) {
    /** 0.25 Part 8G.2 (F25-21): the past-workout form draft, kept in the same retained store. */
    fun historicalLogDraft(editingId: String?) = HistoricalLogDraft(retained, editingId)

    private fun newForm() = GymSetDraft(newId())

    private fun newBuilderDraft() = GymBuilderDraft(newId(), createdAt = now())

    private var savedRest: GymRestTimer? = null
    private val tools = SqliteGymTools(database)
    private val structures = SqliteStructureTemplates(database)
    private val settings = SqliteSettings(database)
    private val userChoices = SqliteStrengthChoices(database)
    private val exclusions = SqliteExerciseExclusions(database)
    private val goalInputs =
        GoalInputs(database, recentActual, now) {
            now().let { CalendarDates.atOffset(it, offsetAt(it)) }
        }
    private val associations =
        GymAssociationCoordinator(associationRepository, { now() }, { newId() })
    private val mutex = Mutex()
    private var coordinator = GymWorkoutSessionCoordinator(repository, ticks)
    private val mutable =
        MutableStateFlow(
            GymNowState(
                builder = readBuilder(),
                form = (retained["gym.form.selected"] as? String)?.let(::readForm) ?: newForm(),
            )
        )
    val state: StateFlow<GymNowState> = mutable.asStateFlow()
    private var displayJob: Job? = null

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
                ?: withContext(ioDispatcher) { mutex.withLock { coaching.strength() } }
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
                        withContext(ioDispatcher) { mutex.withLock { coaching.strength() } }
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
        mutable.update { current ->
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
        scope.launch {
            mutable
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
                            mutable.value.recognised.isNotEmpty() ||
                                mutable.value.blockResults.isNotEmpty()
                        )
                            mutable.update {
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
                        mutable.update { it.copy(recognised = emptyList()) }
                    }
                }
        }
        // 0.26 Part 9E (F26-20): preparation is generated off the UI thread. collectLatest
        // cancels a calculation when a newer workout, exercise or set arrives, and a result is
        // applied only while the same workout is still open, so stale results never overwrite.
        scope.launch {
            mutable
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
                        if (mutable.value.preparation != null)
                            mutable.update { it.copy(preparation = null) }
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
                        mutable.update { it.copy(preparation = null) }
                    }
                }
        }
    }

    private fun experience(state: GymNowState): GymProgramme.Experience =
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

    private fun preparationEquipment(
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
            withContext(ioDispatcher) {
                mutex.withLock {
                    val history =
                        preparationHistory?.takeIf { it.first == key.id }?.second
                            // UX26-001: the repository serves at most 20 recent workouts; asking
                            // for
                            // 40 threw on every workout, so preparation was always hidden.
                            ?: recentActual(PREPARATION_HISTORY_LIMIT).also {
                                preparationHistory = key.id to it
                            }
                    Stored(
                        PreparationPreferences.read(settings),
                        PreparationProgressStore.read(
                            settings,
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
                        now = now(),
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
        mutable.update { current ->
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
        val current = mutable.value.preparation ?: return
        if (current.workoutKey != progress.workoutKey) return
        mutable.update { it.copy(preparation = current.copy(progress = progress)) }
        scope.launch {
            try {
                withContext(ioDispatcher) {
                    mutex.withLock { PreparationProgressStore.write(settings, progress) }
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
        if (selectedSlot()?.id() != target) {
            // Move to the exercise first; the form belongs to the selected exercise.
            command(onSuccess = { fillWarmUpForm(sets, step) }) {
                coordinator.selectExercise(target)
            }
            return
        }
        fillWarmUpForm(sets, step)
    }

    private fun fillWarmUpForm(sets: WarmUpSets, step: WarmUpStep) {
        if (selectedSlot()?.id() != sets.slotId) return
        updateForm {
            it.copy(
                warmUp = true,
                dropSet = false,
                kilograms =
                    step.kilograms?.let { kg -> MassText.entry(kg, mutable.value.massUnit) }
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
        val execution = mutable.value.view?.observed()
        return if (execution == null)
            GymRestTimer.suggestedSeconds(
                slot.target()?.restSeconds(),
                mutable.value.restPreferences,
            )
        else restSecondsAfterLastSet(execution, slot, mutable.value.restPreferences)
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

    private fun restSecondsAfterLastSet(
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
            mutable.value.preparation
                ?.takeIf { it.workoutKey == execution.id() }
                ?.warmUpFor(slot.id())
                ?: WarmUpSetPlanner.plan(
                    slot,
                    emptyList(),
                    now(),
                    PreparationLevel.STANDARD,
                    GymProgramme.Experience.BEGINNER,
                )
        return WarmUpRest.afterLastSet(sets.map { it.actual().warmUp() }, working, guidance)
    }

    private var afterAcknowledgement: (() -> Unit)? = null
    private var terminalView: GymExecutionRepository.Stored? = null

    fun refresh() = command(allowPending = true) { Unit }

    fun clearMessage() {
        mutable.update { it.copy(error = null, notice = null) }
    }

    private data class Panel(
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
        val nativeRecentIds: Set<String>,
        val completedProgrammeSessions: Set<String>,
        val nearbyDemandingRunDates: Set<LocalDate>,
        val massUnit: MassUnit,
        val plates: PlateSetups,
        val structures: List<StructureTemplate>,
        val cues: BlockCues,
        val suggested: SuggestedSetup,
    )

    private var suggestedFrom: Pair<Any, SuggestedSetup>? = null

    /** Read again only when the programme or the newest workout changes, not after every set. */
    private fun suggested(
        programme: StrengthProgramme?,
        recent: List<StrengthSession>,
    ): SuggestedSetup {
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

    private fun panel(page: Int): Panel {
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

    /** 0.34: sound and vibration when an interval or block changes. */
    fun saveCues(cues: BlockCues) =
        command(onSuccess = { mutable.update { it.copy(cues = cues) } }) {
            BlockCues.save(settings, cues)
        }

    /** Keeps the calculator's bar and plates. It never touches the workout or its form. */
    fun savePlates(setups: PlateSetups) {
        val before = mutable.value.plates
        mutable.update { it.copy(plates = setups) }
        scope.launch {
            try {
                withContext(ioDispatcher) {
                    mutex.withLock { PlateSettings.save(settings, setups) }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutable.update {
                    it.copy(plates = before, error = "Your plates could not be saved.")
                }
            }
        }
    }

    private fun nearbyDemandingRunDates(): Set<LocalDate> {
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

    private fun command(
        onSuccess: () -> Unit = {},
        allowPending: Boolean = false,
        action: () -> Unit,
    ) {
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

    fun startFree(onReady: () -> Unit) =
        start(onReady) {
            coordinator.start(newId(), GymExecution.Origin.FREE, null, null, offsetAt(now()))
        }

    fun startPlanned(sessionId: String, onReady: () -> Unit) {
        val selected = mutable.value.programme
        start(onReady) {
            val reference = programming.currentReference()
            require(
                selected != null &&
                    reference?.owner() == StrengthProgrammingRepository.Owner.AUTHORED &&
                    reference.id() == selected.id() &&
                    reference.revision() == selected.revision()
            ) {
                "The programme changed. Review the refreshed session before starting."
            }
            val programme =
                programming.programme(reference.id(), reference.revision())
                    ?: error("The preserved programme is missing.")
            val prepared = GymWorkoutAdapter.fromAuthoredProgramme(programme, sessionId)
            require(sessionId !in completedGymSessions(database, prepared.source().id())) {
                "This programmed session is already completed."
            }
            coordinator.start(
                newId(),
                GymExecution.Origin.PLANNED,
                prepared.definition(),
                prepared.source(),
                offsetAt(now()),
            )
        }
    }

    fun startFavourite(definition: GymWorkoutDefinition, onReady: () -> Unit) =
        start(onReady) {
            coordinator.start(
                newId(),
                GymExecution.Origin.FAVOURITE,
                definition,
                GymExecution.SourceReference(
                    GymExecution.SourceKind.SAVED_WORKOUT,
                    definition.id(),
                    definition.revision(),
                    null,
                ),
                offsetAt(now()),
            )
        }

    fun repeatPrevious(actualId: String, onReady: () -> Unit) =
        start(onReady) {
            val previous =
                recentActual(20).firstOrNull { it.id() == actualId }
                    ?: error(
                        "This recent workout is no longer available. Refresh and choose again."
                    )
            val execution = repository.load(actualId)?.execution()
            val now = now()
            val id = newId()
            val prepared =
                if (execution != null && execution.status() == GymExecution.Status.FINISHED)
                    GymWorkoutAdapter.repeatExecution(id, 1, now, "Repeat workout", execution)
                else GymWorkoutAdapter.repeatActual(id, 1, now, "Repeat workout", previous)
            coordinator.start(
                newId(),
                GymExecution.Origin.REPEATED,
                prepared.definition(),
                prepared.source(),
                offsetAt(now),
            )
        }

    private fun start(onReady: () -> Unit, action: () -> Unit) {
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

    fun recover(id: String, onReady: () -> Unit) =
        start(onReady) {
            Diagnostics.measure(
                DiagnosticSubsystem.STRENGTH,
                "interrupted_workout_recovery",
                trigger = "user",
                summary = { _: Unit ->
                    val execution = coordinator.view().accepted()?.execution()
                    mapOf(
                        "status" to execution?.status()?.name,
                        "hasExecution" to (execution != null),
                    )
                },
            ) {
                coordinator.recoverExplicitly(id)
            }
        }

    fun discardUnfinished(id: String) = command {
        if (coordinator.view().accepted()?.execution()?.id() != id)
            coordinator.recoverExplicitly(id)
        coordinator.discard()
        Diagnostics.record(
            DiagnosticSubsystem.STRENGTH,
            "interrupted_workout_discarded",
            DiagnosticOutcome.COMPLETED,
            trigger = "user",
        )
    }

    fun favouritePage(delta: Int) {
        if (mutable.value.busy || mutable.value.view?.pending() != null) return
        val page = (mutable.value.favouritePage + delta).coerceIn(0, 499)
        if (page == mutable.value.favouritePage) return
        mutable.update { it.copy(favouritePage = page) }
        refresh()
    }

    fun select(slotId: String) = command { coordinator.selectExercise(slotId) }

    fun addExercise(exercise: StrengthExercise) = command {
        coordinator.addExercises(listOf(GymWorkoutDefinition.Slot(newId(), exercise, null, null)))
    }

    fun openSubstitutions(reason: ExerciseSubstitutionEngine.Reason) = command {
        val execution =
            coordinator.view().accepted()?.execution()
                ?: error("Open your active workout before choosing a replacement.")
        require(execution.status() == GymExecution.Status.ACTIVE) {
            "Resume the workout before choosing a replacement."
        }
        val slot = execution.slots().first { it.id() == execution.selectedSlotId() }
        val source = execution.source()
        val authored =
            if (source?.kind() == GymExecution.SourceKind.PROGRAMME)
                programming.programme(source.id(), source.revision())?.settings()
            else null
        val preserved =
            if (source?.kind() == GymExecution.SourceKind.PROGRAMME && authored == null)
                olderProgramme(source.id(), source.revision())?.settings()
            else null
        val available =
            authored?.equipment() ?: initialSwapEquipment(preserved?.equipment() ?: emptySet())
        val prepared =
            GymSwapState(
                execution.id(),
                slot.id(),
                slot.exercise(),
                authored?.goal() ?: preserved?.goal() ?: GymProgramme.Goal.GENERAL,
                authored?.experience()
                    ?: preserved?.experience()
                    ?: GymProgramme.Experience.BEGINNER,
                available,
                if (authored != null || preserved != null)
                    "Based on your programme's settings. Check which equipment is available for this swap."
                else
                    "This workout has no programme settings. General-fitness and beginner-compatible alternatives are shown; choose the equipment available for this swap.",
                reason,
                emptyList(),
            )
        val suggestions = rankSubstitutions(prepared)
        mutable.update { it.copy(substitution = prepared.copy(suggestions = suggestions)) }
    }

    fun changeSubstitutionReason(reason: ExerciseSubstitutionEngine.Reason) = command {
        val current = mutable.value.substitution ?: error("Open the replacement choices first.")
        val next = current.copy(reason = reason, visibleLimit = 4)
        val suggestions = rankSubstitutions(next)
        mutable.update { it.copy(substitution = next.copy(suggestions = suggestions)) }
    }

    fun changeSubstitutionEquipment(equipment: Set<ExerciseMetadata.Equipment>) = command {
        val current = mutable.value.substitution ?: error("Open the replacement choices first.")
        val next = current.copy(equipment = equipment.toSet(), visibleLimit = 4)
        val suggestions = rankSubstitutions(next)
        mutable.update { it.copy(substitution = next.copy(suggestions = suggestions)) }
    }

    fun showMoreSubstitutions() {
        if (mutable.value.busy || mutable.value.view?.pending() != null) return
        mutable.update { state ->
            state.copy(
                substitution =
                    state.substitution?.let {
                        it.copy(visibleLimit = (it.visibleLimit + 6).coerceAtMost(50))
                    }
            )
        }
    }

    fun closeSubstitutions() {
        if (mutable.value.busy) return
        mutable.update { it.copy(substitution = null) }
    }

    /** The athlete confirms this command. No programme or saved favourite is rewritten. */
    fun replaceForToday(replacement: StrengthExercise) {
        if (mutable.value.busy || mutable.value.view?.pending() != null) return
        val choice = mutable.value.substitution ?: return
        val key = formKey(choice.slotId)
        afterAcknowledgement = {
            val clean = newForm()
            saveForm(key, clean)
            mutable.update {
                it.copy(
                    form = clean,
                    notice =
                        "Changed to ${replacement.name()} for today only. Earlier sets and the planned workout are kept. Choose a fresh load or task.",
                )
            }
        }
        // A failed write must expose the normal exact-retry controls, not leave a dialog over them.
        mutable.update { it.copy(substitution = null) }
        command(
            onSuccess = {
                afterAcknowledgement?.invoke()
                afterAcknowledgement = null
            }
        ) {
            val execution =
                coordinator.view().accepted()?.execution()
                    ?: error("The workout is no longer active.")
            require(
                execution.id() == choice.executionId &&
                    execution.status() == GymExecution.Status.ACTIVE &&
                    execution.selectedSlotId() == choice.slotId &&
                    execution.slots().any {
                        it.id() == choice.slotId && it.exercise() == choice.original
                    }
            ) {
                "The selected exercise changed. Review replacement choices again."
            }
            require(rankSubstitutions(choice).any { it.exercise() == replacement }) {
                "That alternative no longer matches these choices. Review the options again."
            }
            coordinator.replaceExercise(choice.slotId, replacement)
        }
    }

    private fun rankSubstitutions(
        choice: GymSwapState
    ): List<ExerciseSubstitutionEngine.Suggestion> {
        val choices = userChoices.choices()
        return ExerciseSubstitutionEngine.rank(
            ExerciseSubstitutionEngine.Context(
                choice.original,
                choice.goal,
                choice.experience,
                choice.equipment,
                choices.filter { it.archived() }.map { it.exerciseId() }.toSet() +
                    exclusions.exclusions().map { it.exerciseId() },
                choices.filter { it.favourite() }.map { it.exerciseId() }.toSet(),
                mutable.value.recent
                    .flatMap { session -> session.exercises().map { it.exercise().id() } }
                    .toSet(),
                choice.reason,
            ),
            50,
        )
    }

    private fun initialSwapEquipment(labels: Set<String>) = GymNowWorkouts.capabilities(labels)

    /**
     * 0.34: records the selected exercise by another measurement, such as a SkiErg by distance.
     * Sets already saved keep the measurement they were entered with.
     */
    fun measureBy(profile: StrengthExercise.MeasurementProfile) = command {
        val slot = selectedSlot() ?: error("Choose an exercise.")
        coordinator.replaceExercise(
            slot.id(),
            ExerciseMeasurements.recordedBy(slot.exercise(), profile),
        )
    }

    fun pause() = command { coordinator.pause() }

    fun resume() = command { coordinator.resume() }

    fun discard() = command { coordinator.discard() }

    fun retry() =
        command(
            allowPending = true,
            onSuccess = {
                val callback = afterAcknowledgement
                afterAcknowledgement = null
                callback?.invoke()
            },
        ) {
            if (associations.view().pending() != null) associations.retry()
            else coordinator.retryPending()
        }

    fun reviewAssociation(
        proposal: GymWorkoutAssociation.Proposal,
        choice: GymWorkoutAssociation.Choice,
    ) = command { associations.choose(proposal, choice) }

    fun refreshAssociation() = command { associations.reloadSaved() }

    fun openCompleted(id: String, onReady: () -> Unit) =
        command(onSuccess = onReady) {
            require(repository.unfinished().isEmpty()) {
                "Finish or discard the active workout before opening a completed one."
            }
            val stored = repository.load(id) ?: error("Recorded workout is no longer available.")
            require(stored.execution().status() == GymExecution.Status.FINISHED) {
                "Choose a completed workout."
            }
            associations.clear()
            if (stored.execution().origin() != GymExecution.Origin.PLANNED) associations.review(id)
            coordinator = GymWorkoutSessionCoordinator(repository, ticks)
            terminalView = stored
        }

    /** Explicit escape from an unrecoverable stale-write conflict, never a silent pending drop. */
    fun reloadSavedEvidence() =
        command(allowPending = true) {
            if (associations.view().pending() != null) {
                associations.reloadSaved()
                mutable.update {
                    it.copy(
                        notice =
                            "Saved association reloaded. Review the current choice before changing it."
                    )
                }
                return@command
            }
            val pending = coordinator.view().pending() ?: error("There is no unacknowledged write.")
            val stored = repository.load(pending.snapshot().id())
            val replacement = GymWorkoutSessionCoordinator(repository, ticks)
            if (
                stored != null &&
                    stored.execution().status() != GymExecution.Status.FINISHED &&
                    stored.execution().status() != GymExecution.Status.DISCARDED
            )
                replacement.recoverExplicitly(stored.execution().id())
            coordinator = replacement
            terminalView = stored?.takeIf { !unfinished(it.execution()) }
            afterAcknowledgement = null
            mutable.update {
                it.copy(
                    notice =
                        "Saved workout reloaded. Your last entry is still in the form; check it before saving again."
                )
            }
        }

    fun updateForm(update: (GymSetDraft) -> GymSetDraft) {
        if (mutable.value.busy || mutable.value.view?.pending() != null) return
        val next = update(mutable.value.form)
        // The reason the last save was refused goes once the set is corrected.
        mutable.update { it.copy(form = next, error = null) }
        // A correction is not the next set's draft, so it is not retained over it.
        if (mutable.value.editingSetId == null)
            selectedSlot()?.let { saveForm(formKey(it.id()), next) }
    }

    private fun skipRunningRest() {
        val execution = coordinator.view().accepted()?.execution() ?: return
        val now = restNow()
        val running = tools.timer(execution.id())?.observe(now) ?: return
        if (running.phase() != GymRestTimer.Phase.RUNNING) return
        val next = tools.change(execution.id()) { old -> requireNotNull(old).skip(now) }
        syncRestAlert(next, tools.preferences())
    }

    fun restPreferences(value: GymRestTimer.Preferences) = command {
        tools.preferences(value)
        savedRest?.let { syncRestAlert(it.observe(restNow()), value) }
    }

    fun restAction(action: String) = command {
        val execution = coordinator.view().accepted()?.execution() ?: error("Open a workout first.")
        val slot = execution.slots().firstOrNull { it.id() == execution.selectedSlotId() }
        val now = restNow()
        val previous = tools.timer(execution.id())
        val next =
            tools.change(execution.id()) { old ->
                when (action) {
                    "start" ->
                        if (old?.observe(now)?.phase() == GymRestTimer.Phase.RUNNING)
                            old.observe(now)
                        else
                            GymRestTimer.start(
                                execution.id(),
                                newId(),
                                restSecondsAfterLastSet(execution, slot, tools.preferences()),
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
        if (previous != null) syncRestAlert(previous.skip(now), tools.preferences())
        syncRestAlert(next, tools.preferences())
    }

    fun nextSuperset() = command {
        GymSupersets.next(coordinator.view().observed() ?: error("Open a workout first."))?.let {
            coordinator.selectExercise(it.slotId())
        }
    }

    fun skipMovement() = command {
        val id = coordinator.view().observed()?.selectedSlotId() ?: error("Choose an exercise.")
        coordinator.skipExercise(id)
        GymSupersets.next(coordinator.view().observed() ?: error("Open a workout first."))?.let {
            coordinator.selectExercise(it.slotId())
        }
    }

    fun breakSuperset() = command {
        coordinator.breakSuperset(
            coordinator.view().observed()?.selectedSlotId() ?: error("Choose an exercise.")
        )
    }

    /** 0.28 UX26-032: loads a saved set into the form for correction. */
    fun beginEditSet(setId: String) {
        if (mutable.value.busy || mutable.value.view?.pending() != null) return
        val row =
            mutable.value.view?.observed()?.actualSets()?.firstOrNull { it.actual().id() == setId }
                ?: return
        mutable.update { it.copy(editingSetId = setId, form = formOf(row)) }
    }

    /** A saved result as it was typed. */
    private fun formOf(row: GymExecutionSet): GymSetDraft {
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

    /** 0.28 UX26-032: leaves correction without changing the saved set. */
    fun cancelEditSet() {
        val slot = selectedSlot()
        mutable.update {
            it.copy(
                editingSetId = null,
                form = slot?.let { s -> readForm(formKey(s.id())) } ?: newForm(),
            )
        }
    }

    /**
     * 0.28 UX26-032: removes a saved set, and the drop stages that belong to it, after the person
     * confirms. Counts, completion, summaries and later analytics read the remaining sets.
     */
    fun removeSet(setId: String) {
        if (mutable.value.busy || mutable.value.view?.pending() != null) return
        command(onSuccess = { if (mutable.value.editingSetId == setId) cancelEditSet() }) {
            coordinator.removeSet(setId)
        }
    }

    /** 0.34: starts a block. Its clock is the workout's own active time, so a pause stops it. */
    fun startBlock(blockId: String) = command { coordinator.startBlock(blockId) }

    fun skipBlock(blockId: String) = command { coordinator.skipBlock(blockId) }

    /** 0.34: ends the open block. An unfinished round is never counted as a whole one. */
    fun endBlock(outcome: BlockOutcome, partialRepetitions: String = "") = command {
        coordinator.endBlock(
            outcome,
            optionalWhole(partialRepetitions, "repetitions of the unfinished round"),
        )
        mutable.update { it.copy(round = null, part = null) }
    }

    private fun openBlock(): BlockProgress =
        requireNotNull(coordinator.view().observed()?.openBlock()) { "Start a block first." }

    /** 0.34: gives the open block more time, or less. */
    fun adjustBlock(seconds: Int) = command {
        val open = openBlock()
        coordinator.changeBlock(open.copy(adjustmentSeconds = open.adjustmentSeconds + seconds))
    }

    /** 0.34: what happened in each of these intervals; null clears an answer given by mistake. */
    fun markIntervals(blockId: String, indexes: List<Int>, outcome: IntervalResult.Outcome?) =
        command {
            val progress =
                requireNotNull(
                    coordinator.view().observed()?.blocks()?.firstOrNull { it.blockId == blockId }
                ) {
                    "This block has not been started."
                }
            val others = progress.intervals.filterNot { it.index in indexes }
            coordinator.changeBlock(
                progress.copy(
                    intervals =
                        (others +
                                outcome
                                    ?.let { indexes.map { index -> IntervalResult(index, it) } }
                                    .orEmpty())
                            .sortedBy { it.index }
                )
            )
        }

    /** 0.34: a round counted without entering each exercise, or one taken back. */
    fun countRound(delta: Int) = command {
        val open = openBlock()
        coordinator.changeBlock(open.copy(rounds = (open.rounds + delta).coerceAtLeast(0)))
    }

    /**
     * 0.34: opens the next round for checking. Each exercise starts from what was recorded last
     * time in this workout, or from its target; nothing counts until the athlete saves it.
     */
    fun openRound() {
        val rows = nextRound() ?: return
        mutable.update { it.copy(error = null, round = rows) }
    }

    private fun nextRound(): List<RoundEntry>? {
        val execution = mutable.value.view?.observed() ?: return null
        val open = execution.openBlock() ?: return null
        val block = execution.prescription()?.structure()?.block(open.blockId) ?: return null
        return block.slotIds.mapNotNull { id ->
            execution
                .slots()
                .firstOrNull { it.id() == id }
                ?.let { slot ->
                    val done =
                        execution.actualSets().filter { row ->
                            row.slotId() == id && row.actual().countsAsWorkingSet()
                        }
                    RoundEntry(
                        id,
                        slot.exercise(),
                        roundForm(
                            slot,
                            done.lastOrNull()?.actual(),
                            done.size,
                            mutable.value.massUnit,
                        ),
                    )
                }
        }
    }

    /**
     * 0.34.1: the next round exactly as it would be saved, for confirming with one tap. Null while
     * something only the athlete knows, such as a weight, has not been entered yet.
     */
    fun readyRound(): List<RoundEntry>? {
        val unit = mutable.value.massUnit
        return nextRound()?.takeIf { rows ->
            rows.isNotEmpty() &&
                rows.all { row ->
                    (!row.exercise.measurement().usesLoad() ||
                        row.exercise.mode() == StrengthExercise.Mode.BODYWEIGHT ||
                        row.form.kilograms.isNotBlank()) &&
                        runCatching { gymDraftSet(row.exercise, row.form, unit) }.isSuccess
                }
        }
    }

    /** 0.34.1: saves [rows], which the athlete saw on the screen and confirmed. */
    fun confirmRound(rows: List<RoundEntry>) = saveRound(rows)

    private fun roundForm(
        slot: GymWorkoutDefinition.Slot,
        last: StrengthSession.SetEntry?,
        done: Int,
        unit: MassUnit,
    ): GymSetDraft {
        val target = slot.target()
        val step = target?.step(done)
        val number = org.racedaydreams.domain.presentation.StrengthPrescriptionText::number
        val load =
            step?.kilograms ?: last?.kilograms()?.takeIf { it > 0 } ?: target?.referenceLoadKg()
        val profile = slot.exercise().measurement()
        return newForm()
            .copy(
                kilograms =
                    if (
                        load != null &&
                            profile.usesLoad() &&
                            slot.exercise().mode() != StrengthExercise.Mode.BODYWEIGHT
                    )
                        MassText.number(load, unit)
                    else "",
                repetitions =
                    if (!profile.usesReps()) ""
                    else
                        (step?.repetitions ?: last?.reps() ?: target?.maximumReps())
                            ?.toString()
                            .orEmpty(),
                seconds =
                    if (!profile.usesDuration()) ""
                    else (target?.seconds() ?: last?.durationSeconds())?.toString().orEmpty(),
                metres =
                    if (!profile.usesDistance()) ""
                    else (target?.metres() ?: last?.distanceMetres())?.let(number).orEmpty(),
                measures =
                    MeasureDraft(
                        calories =
                            if (!profile.usesCalories()) ""
                            else target?.calories()?.toString().orEmpty(),
                        sledIncluded = last?.measures()?.sledIncluded,
                        target = MeasureDraft.of(last?.measures()).target,
                        source = last?.measures()?.distanceSource,
                    ),
                setting = last?.setting().orEmpty(),
                loadBasis = last?.loadBasis()?.name.orEmpty(),
                configuration = last?.configuration(),
            )
    }

    /** 0.35: starts the next run or station. Its time runs from this moment. */
    fun startPart(step: BlockParts.Step) = command {
        coordinator.startPart(step.slotId, step.round)
    }

    fun skipPart(step: BlockParts.Step) = command { coordinator.skipPart(step.slotId, step.round) }

    /** 0.35: a part started or left out by mistake comes next again. */
    fun undoPart(step: BlockParts.Step) = command { coordinator.undoPart(step.slotId, step.round) }

    fun restBetweenParts() = command { coordinator.startRest() }

    /**
     * 0.35: the part in progress as one tap would save it, without its time. Null while something
     * only the athlete knows is missing.
     */
    fun readyPart(): RoundEntry? {
        val row = currentPart()?.second ?: return null
        val load =
            !row.exercise.measurement().usesLoad() ||
                row.exercise.mode() == StrengthExercise.Mode.BODYWEIGHT ||
                row.form.kilograms.isNotBlank()
        return row.takeIf {
            load &&
                runCatching { gymDraftSet(it.exercise, it.form, mutable.value.massUnit) }.isSuccess
        }
    }

    private fun currentPart(): Pair<BlockPart, RoundEntry>? {
        val execution = mutable.value.view?.observed() ?: return null
        val part =
            execution.openBlock()?.segments?.lastOrNull {
                it.endMillis == null && it.slotId != null
            } ?: return null
        val slot = execution.slots().firstOrNull { it.id() == part.slotId } ?: return null
        val done = execution.actualSets().filter { it.slotId() == part.slotId }
        // A run is the same distance as another run of the workout, so its source carries over.
        val last =
            done.lastOrNull()
                ?: execution.actualSets().lastOrNull {
                    BlockParts.isRun(slot) && it.exercise() == slot.exercise()
                }
        return part to
            RoundEntry(
                slot.id(),
                slot.exercise(),
                roundForm(slot, last?.actual(), part.round, mutable.value.massUnit),
            )
    }

    /** The measured time belongs to the result unless the athlete typed another one. */
    private fun timed(row: RoundEntry, part: BlockPart, endedMillis: Long): RoundEntry {
        val seconds = ((endedMillis - part.startMillis) / 1000).coerceAtLeast(1)
        val form = row.form
        return row.copy(
            form =
                if (row.exercise.measurement().usesDuration())
                    form.copy(seconds = seconds.toString())
                else
                    form.copy(
                        measures =
                            form.measures.copy(
                                time =
                                    org.racedaydreams.domain.presentation.WorkoutBlockText.clock(
                                        seconds * 1000
                                    )
                            )
                    )
        )
    }

    private fun blockMillis(): Long {
        val execution = requireNotNull(coordinator.observe().observed())
        return openBlock().elapsedMillis(execution.activeMillis())
    }

    /** 0.35: the part was done as shown. Saves the result with the time until now. */
    fun confirmPart(row: RoundEntry) {
        val part = currentPart()?.first ?: return
        command {
            val ended = blockMillis()
            coordinator.finishPart(
                result(timed(row, part, ended)),
                BlockPart.Outcome.COMPLETED,
                ended,
            )
        }
    }

    /** Reads the clock once, as the visible workout does every second. */
    internal fun observeNow() = command { coordinator.observe() }

    /** 0.35: stops the clock of the part and opens its result. Nothing is saved until confirmed. */
    fun openPart() {
        val (part, row) = currentPart() ?: return
        val execution = mutable.value.view?.observed() ?: return
        val open = execution.openBlock() ?: return
        val ended = open.elapsedMillis(execution.activeMillis())
        mutable.update {
            it.copy(
                error = null,
                part = PartEntry(open.blockId, part.round, timed(row, part, ended), ended),
            )
        }
    }

    /** 0.35: opens a finished part, to correct what was recorded or add what was not. */
    fun correctPart(blockId: String, step: BlockParts.Step) {
        val execution = mutable.value.view?.observed() ?: return
        val part =
            execution
                .blocks()
                .firstOrNull { it.blockId == blockId }
                ?.segments
                ?.firstOrNull { it.slotId == step.slotId && it.round == step.round } ?: return
        val slot = execution.slots().firstOrNull { it.id() == step.slotId } ?: return
        val saved = execution.actualSets().firstOrNull { it.actual().id() == part.setId }
        val row =
            if (saved != null) RoundEntry(step.slotId, saved.exercise(), formOf(saved))
            else
                timed(
                    RoundEntry(
                        step.slotId,
                        slot.exercise(),
                        roundForm(slot, null, step.round, mutable.value.massUnit),
                    ),
                    part,
                    part.endMillis ?: return,
                )
        mutable.update {
            it.copy(
                error = null,
                part =
                    PartEntry(
                        blockId,
                        step.round,
                        row,
                        null,
                        part.outcome ?: BlockPart.Outcome.COMPLETED,
                    ),
            )
        }
    }

    fun changePart(entry: PartEntry) {
        if (!mutable.value.busy) mutable.update { it.copy(part = entry) }
    }

    fun closePart() {
        if (!mutable.value.busy) mutable.update { it.copy(part = null) }
    }

    /** 0.35: saves the entered result, or only that the part was cut short. */
    fun savePart() {
        val entry = mutable.value.part ?: return
        command(onSuccess = { mutable.update { it.copy(part = null) } }) {
            if (entry.endedMillis != null)
                coordinator.finishPart(
                    if (entry.row.skipped) null else result(entry.row),
                    if (entry.row.skipped) BlockPart.Outcome.PARTIAL else entry.outcome,
                    entry.endedMillis,
                )
            else {
                val saved =
                    coordinator.view().observed()?.actualSets()?.firstOrNull {
                        it.actual().id() == entry.row.form.id
                    }
                coordinator.correctPart(
                    entry.blockId,
                    entry.row.slotId,
                    entry.round,
                    result(entry.row, saved?.actual()),
                    entry.outcome,
                )
            }
        }
    }

    private fun result(row: RoundEntry, original: StrengthSession.SetEntry? = null) =
        GymExecutionSet(
            row.slotId,
            row.exercise,
            try {
                gymDraftSet(row.exercise, row.form, mutable.value.massUnit, original)
            } catch (wrong: IllegalArgumentException) {
                throw IllegalArgumentException("${row.exercise.name()}: ${wrong.message}")
            },
        )

    fun changeRound(entry: RoundEntry) {
        if (mutable.value.busy) return
        mutable.update { state ->
            state.copy(round = state.round?.map { if (it.slotId == entry.slotId) entry else it })
        }
    }

    fun closeRound() {
        if (!mutable.value.busy) mutable.update { it.copy(round = null) }
    }

    /** 0.34: saves the round and its efforts together, or nothing. */
    fun saveRound() {
        saveRound(mutable.value.round ?: return)
    }

    private fun saveRound(rows: List<RoundEntry>) {
        val unit = mutable.value.massUnit
        command(onSuccess = { mutable.update { it.copy(round = null) } }) {
            coordinator.saveRound(rows.filterNot { it.skipped }.map { result(it) })
        }
    }

    fun saveSet() {
        if (mutable.value.busy || mutable.value.view?.pending() != null) return
        val slot = selectedSlot() ?: return
        mutable.value.editingSetId?.let { editing ->
            val draft = mutable.value.form
            val unit = mutable.value.massUnit
            val original =
                mutable.value.view?.observed()?.actualSets()?.firstOrNull {
                    it.actual().id() == editing
                } ?: return
            command(
                onSuccess = {
                    mutable.update {
                        it.copy(editingSetId = null, form = readForm(formKey(slot.id())))
                    }
                }
            ) {
                coordinator.editSet(
                    original.slotId(),
                    gymDraftSet(original.exercise(), draft, unit, original.actual()),
                )
            }
            return
        }
        val draft = mutable.value.form
        val unit = mutable.value.massUnit
        val formKey = formKey(slot.id())
        afterAcknowledgement = {
            // The band or machine setting and the load basis usually carry to the next set.
            val clean =
                newForm()
                    .copy(
                        setting = draft.setting,
                        loadBasis = draft.loadBasis,
                        configuration = draft.configuration,
                        measures = draft.measures.equipment(),
                    )
            saveForm(formKey, clean)
            mutable.update { it.copy(form = clean) }
        }
        command(
            onSuccess = {
                afterAcknowledgement?.invoke()
                afterAcknowledgement = null
            }
        ) {
            val actual = gymDraftSet(slot.exercise(), draft, unit)
            coordinator.saveSet(slot.id(), actual)
            // A drop set follows the previous set without rest, so a running timer stops.
            if (actual.dropSet()) skipRunningRest()
        }
    }

    fun finish(early: Boolean = false) {
        if (mutable.value.busy || mutable.value.view?.pending() != null) return
        if (!early && mutable.value.view?.observed()?.hasUnfinishedTargets() == true) {
            mutable.update { it.copy(finishEarlyRequired = true) }
            return
        }
        // The choice has been made. A failed write must expose the exact-retry controls,
        // rather than leaving a confirmation dialog over an unacknowledged finish.
        mutable.update { it.copy(finishEarlyRequired = false) }
        command { coordinator.finish(null, "", early) }
    }

    fun clearFinishPrompt() {
        mutable.update { it.copy(finishEarlyRequired = false) }
    }

    fun setWorkoutVisible(visible: Boolean) {
        if (!visible) {
            displayJob?.cancel()
            displayJob = null
            val current = mutable.value.view
            if (
                !mutable.value.busy &&
                    current?.pending() == null &&
                    current?.observed()?.let(::unfinished) == true
            )
                command { coordinator.checkpoint() }
            return
        }
        if (displayJob != null) return
        displayJob =
            scope.launch {
                while (true) {
                    delay(1000)
                    if (!mutable.value.busy) {
                        try {
                            observeWorkoutTime()
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            mutable.update {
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
            !mutable.value.busy && mutable.value.view?.observed()?.let(::unfinished) == true
        if (!canObserve()) return
        mutex.withLock {
            if (!canObserve()) return@withLock
            val observed = withContext(ioDispatcher) { coordinator.observe() }
            // A command can begin while observation is in flight. It owns the next snapshot.
            if (canObserve())
                mutable.update {
                    it.copy(view = observed, restTimer = savedRest?.observe(restNow()))
                }
        }
    }

    /** 0.33: active goals that suit a one-off today, read beside the programme and other sports. */
    private fun goalsForToday(): org.racedaydreams.domain.strength.StrengthGoalCoaching.Today {
        if (goalInputs.goals().active.isEmpty())
            return StrengthGoalCoaching.Today(StrengthGoalPolicy.NONE, emptyList())
        val reference = programming.currentReference()
        val authored =
            if (reference?.owner() == StrengthProgrammingRepository.Owner.AUTHORED)
                programming.programme(reference.id(), reference.revision())
            else null
        val planned =
            authored?.workouts()?.map { workout ->
                workout.date() to workout.definition().slots().map { it.exercise().id() }
            } ?: emptyList()
        return goalInputs.today(
            planned.groupBy({ it.first }, { it.second }).mapValues { it.value.flatten().toSet() },
            nearbySessions(),
        )
    }

    /** Planned runs and climbs around today. */
    private fun nearbySessions(): List<HybridCoordination.Session> =
        coaching.current()?.plan()?.workouts().orEmpty().map(HybridCoordination::run) +
            SqliteClimbing(database).sessions().map(HybridCoordination::climb) +
            SqliteSeason(database)
                .climbs()
                .filter { it.state == org.racedaydreams.domain.climbing.PlannedClimb.State.PLANNED }
                .map(HybridCoordination::climb)

    private var generatedRequest: GymNowWorkouts.Request? = null

    /** 0.34: what a conditioning suggestion was made from; null for a strength one. */
    private var generatedConditioning: Pair<ConditioningCoach.Request, ConditioningCoach.Context>? =
        null

    /** 0.34: one conditioning or mixed workout for today. A programme is never changed. */
    fun generateConditioning(request: ConditioningCoach.Request, caution: Boolean = false) =
        command {
            mutable.update {
                it.copy(generated = null, generatedSwap = null, generatedMissingGoals = emptyList())
            }
            val context = goalInputs.conditioning(nearbySessions()).copy(caution = caution)
            val excluded =
                mutable.value.archivedExerciseIds + exclusions.exclusions().map { it.exerciseId() }
            val suggestion =
                Diagnostics.measure(
                    DiagnosticSubsystem.STRENGTH,
                    "conditioning_generation",
                    trigger = "user",
                    context =
                        mapOf(
                            "requestedMinutes" to request.minutes,
                            "objective" to request.objective.name,
                            "style" to request.style.name,
                            "blocks" to request.blocks,
                            "finisher" to request.finisher,
                            "pattern" to request.pattern?.name,
                            "experience" to request.experience.name,
                            "equipmentCount" to request.equipment.size,
                            "excludedExercises" to excluded.size,
                            "variant" to request.variant,
                        ),
                    summary = { made ->
                        mapOf(
                            "exercises" to made.definition().slots().size,
                            "blocks" to made.definition().structure()?.blocks?.size,
                            "limitations" to made.limitations().size,
                        )
                    },
                ) {
                    ConditioningCoach.suggest(
                        newId(),
                        now(),
                        request,
                        context,
                        excluded,
                        mutable.value.favouriteExerciseIds,
                    )
                }
            generatedConditioning = request to context
            // Preparation and swaps of the strength sets read the ordinary request.
            generatedRequest =
                GymNowWorkouts.Request(
                    request.minutes,
                    request.equipment,
                    GymNowWorkouts.Focus.FULL_BODY,
                    GymProgramme.Goal.GENERAL,
                    request.experience,
                    GymProgramme.Priority.STRENGTH_FIRST,
                    GymProgramme.Effort.RPE,
                )
            mutable.update {
                it.copy(
                    generated = suggestion,
                    generatedMissingGoals = emptyList(),
                    generatedPreparation = null,
                    generatedEstimateMinutes =
                        WorkoutDuration.estimatedMinutes(suggestion.definition()),
                )
            }
        }

    /** 0.34: opens the suggestion in the builder, to change, keep or reuse it. */
    fun editGenerated() {
        if (mutable.value.busy || mutable.value.view?.pending() != null) return
        val definition = mutable.value.generated?.definition() ?: return
        publishBuilder(
            GymBuilderDraft(
                newId(),
                createdAt = now(),
                title = definition.title(),
                slots = definition.slots(),
                structure = definition.structure(),
            )
        )
    }

    private var reviewing = false

    /**
     * 0.35: opens a prepared workout in the builder. A draft or a live workout is never replaced.
     *
     * The first press may arrive before saved workouts have been read, as this page can be the
     * first strength screen of the visit. It waits for that reading (starting it when nobody has)
     * instead of asking the athlete to press again. Exactly one of the callbacks is called; a
     * second press while waiting is ignored.
     */
    fun review(definition: GymWorkoutDefinition, refused: (String) -> Unit, opened: () -> Unit) {
        if (reviewing) return
        reviewing = true
        scope.launch {
            try {
                if (mutable.value.loading && !mutable.value.busy) refresh()
                val current = mutable.first { !it.busy && !it.loading }
                val problem =
                    when {
                        current.view?.pending() != null ->
                            "Finish or discard your open workout first."
                        current.builder.slots.isNotEmpty() &&
                            current.builder.savedRevision == null ->
                            "You have an unfinished workout in the builder. Finish or clear it first."
                        else -> null
                    }
                if (problem != null) refused(problem)
                else {
                    publishBuilder(
                        GymBuilderDraft(
                            newId(),
                            createdAt = now(),
                            title = definition.title(),
                            slots = definition.slots(),
                            structure = definition.structure(),
                        )
                    )
                    opened()
                }
            } finally {
                reviewing = false
            }
        }
    }

    fun generate(request: GymNowWorkouts.Request) = command {
        generatedConditioning = null
        generatedRequest = request
        mutable.update {
            it.copy(generated = null, generatedSwap = null, generatedMissingGoals = emptyList())
        }
        val excluded =
            mutable.value.archivedExerciseIds + exclusions.exclusions().map { it.exerciseId() }
        val goals = goalsForToday()
        val requestContext =
            mapOf(
                "goalsConsidered" to goals.policy.goals.size,
                "requestedMinutes" to request.minutes(),
                "focus" to runCatching { request.focus().name }.getOrNull(),
                "goal" to runCatching { request.goal().name }.getOrNull(),
                "experience" to runCatching { request.experience().name }.getOrNull(),
                "equipmentCount" to runCatching { request.equipment().size }.getOrNull(),
                "excludedExercises" to excluded.size,
                "variant" to request.variant,
            )
        // 0.26.1 diagnostics: what was asked for against what was generated (PA26-001 evidence).
        val suggestion =
            Diagnostics.measure(
                DiagnosticSubsystem.STRENGTH,
                "gym_now_generation",
                trigger = "user",
                context = requestContext,
                summary = { generated ->
                    val slots = generated.definition().slots()
                    mapOf(
                        "exercises" to slots.size,
                        "limitations" to generated.limitations().size,
                        "preparationReservedSeconds" to
                            runCatching {
                                    StrengthPreparation.reservedSeconds(slots, request.minutes())
                                }
                                .getOrNull(),
                    )
                },
            ) {
                GymNowWorkouts.generate(
                        newId(),
                        now(),
                        request,
                        mutable.value.favouriteExerciseIds,
                        excluded,
                        goals.policy,
                    )
                    .let { it.copy(limitations = goals.notes + it.limitations()) }
            }
        mutable.update {
            it.copy(
                generated = suggestion,
                generatedMissingGoals = missingGoals(suggestion, request, goals.policy, excluded),
                generatedPreparation = preparationEstimate(suggestion, request),
                generatedEstimateMinutes =
                    WorkoutDuration.estimatedMinutes(
                        suggestion.definition(),
                        request.minutes(),
                        preparationSeconds(suggestion, request),
                    ),
            )
        }
    }

    /**
     * Only a goal the chosen equipment rules out: a one-off upper-body workout is right to leave
     * out a squat, and an exercise turned off or without room is explained with the limits below.
     */
    private fun missingGoals(
        suggestion: GymNowWorkouts.Suggestion,
        request: GymNowWorkouts.Request,
        policy: StrengthGoalPolicy,
        excluded: Set<String>,
    ): List<MissingGoal> =
        MissingGoal.of(
                policy.goals,
                suggestion.definition().slots().map { it.exercise().id() },
                GymNowWorkouts.capabilities(request.equipment()),
                excluded,
            )
            .filter { it.reason == MissingGoal.Reason.EQUIPMENT }

    /**
     * The preview's preparation line: the default level's time and whether it fits the time the
     * workout already sets aside. Text only; nothing is stored.
     */
    private fun preparationEstimate(
        suggestion: GymNowWorkouts.Suggestion,
        request: GymNowWorkouts.Request,
    ): String? =
        preparationPlanFor(suggestion, request)
            ?.takeIf { it.items.isNotEmpty() }
            ?.let { plan ->
                "Optional preparation: ${PreparationText.level(plan.level)}, about " +
                    PreparationText.minutes(plan.estimatedSeconds) +
                    ", within the time this workout sets aside. You can change or skip it once you start."
            }

    /** The default preparation's seconds, or none when preparation is hidden or empty. */
    private fun preparationSeconds(
        suggestion: GymNowWorkouts.Suggestion,
        request: GymNowWorkouts.Request,
    ): Int = preparationPlanFor(suggestion, request)?.estimatedSeconds ?: 0

    private fun preparationPlanFor(
        suggestion: GymNowWorkouts.Suggestion,
        request: GymNowWorkouts.Request,
    ): PreparationPlan? =
        try {
            val preference = PreparationPreferences.read(settings)
            val slots = suggestion.definition().slots()
            val options =
                StrengthPreparation.options(
                    StrengthPreparationContext(
                        slots = slots,
                        sessionMinutes = request.minutes(),
                        experience =
                            runCatching { request.experience() }.getOrNull()
                                ?: experience(mutable.value),
                        history = mutable.value.recent,
                        now = now(),
                        availableEquipment =
                            preparationEquipment(slots, "rowing machine" in request.equipment()),
                    )
                )
            val choice = PreparationPreferences.resolve(preference, null, options.levels)
            if (!choice.visible) null else options.plan(choice.level)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }

    fun openGeneratedAlternatives(slotId: String) = command {
        val definition = mutable.value.generated?.definition() ?: return@command
        val request = generatedRequest ?: return@command
        val slot = definition.slots().firstOrNull { it.id() == slotId } ?: return@command
        val conditioning = generatedConditioning
        if (
            conditioning != null &&
                definition.structure()?.blockOf(slotId)?.kind != WorkoutBlock.Kind.SETS
        ) {
            val choices = stationChoices(slotId)
            mutable.update {
                it.copy(
                    generatedSwap =
                        GeneratedWorkoutSwap(
                            slotId,
                            choices.map { (exercise, _) ->
                                ExerciseSubstitutionEngine.Suggestion(
                                    exercise,
                                    "Does the same job in this block.",
                                    exercise.measurement() != slot.exercise().measurement(),
                                )
                            },
                        )
                )
            }
            return@command
        }
        val options =
            GymNowWorkouts.alternatives(
                request,
                definition,
                slot,
                mutable.value.archivedExerciseIds + mutable.value.excludedExerciseIds,
                mutable.value.favouriteExerciseIds,
            )
        mutable.update { it.copy(generatedSwap = GeneratedWorkoutSwap(slotId, options)) }
    }

    private fun stationChoices(slotId: String) =
        generatedConditioning?.let { (request, context) ->
            mutable.value.generated?.let {
                ConditioningCoach.alternatives(
                    request,
                    context,
                    it,
                    slotId,
                    mutable.value.archivedExerciseIds + mutable.value.excludedExerciseIds,
                )
            }
        } ?: emptyList()

    fun closeGeneratedAlternatives() {
        mutable.update { it.copy(generatedSwap = null) }
    }

    fun replaceGenerated(slotId: String, replacement: StrengthExercise) = command {
        val state = mutable.value
        val current = requireNotNull(state.generated)
        val review = requireNotNull(state.generatedSwap)
        require(review.slotId == slotId && review.choices.any { it.exercise() == replacement })
        val definition = current.definition()
        val station = stationChoices(slotId).firstOrNull { it.first == replacement }?.second
        val slots =
            definition.slots().map { slot ->
                if (slot.id() == slotId)
                    slot.copy(
                        exercise = replacement,
                        target = station ?: slot.target()?.withoutLoadReference(),
                    )
                else slot
            }
        val replaced = current.copy(definition = definition.copy(slots = slots))
        // 0.28 PA26-028: a swap can change how the exercise is measured, so preparation and the
        // estimated length are worked out again for the workout as it now stands.
        val request = generatedRequest
        mutable.update {
            it.copy(
                generated = replaced,
                generatedSwap = null,
                generatedPreparation =
                    if (generatedConditioning != null) null
                    else
                        request?.let { r -> preparationEstimate(replaced, r) }
                            ?: it.generatedPreparation,
                generatedEstimateMinutes =
                    if (generatedConditioning != null)
                        WorkoutDuration.estimatedMinutes(replaced.definition())
                    else
                        request?.let { r ->
                            WorkoutDuration.estimatedMinutes(
                                replaced.definition(),
                                r.minutes(),
                                preparationSeconds(replaced, r),
                            )
                        } ?: it.generatedEstimateMinutes,
            )
        }
    }

    fun startGenerated(onReady: () -> Unit) =
        start(onReady) {
            val definition =
                mutable.value.generated?.definition()
                    ?: error("Generate and review a workout first.")
            coordinator.start(
                newId(),
                GymExecution.Origin.GENERATED,
                definition,
                null,
                offsetAt(now()),
            )
            // Keep the requested length so preparation stays proportionate (Part 9E).
            val started = coordinator.view().accepted()?.execution()?.id()
            val minutes = generatedRequest?.minutes()
            if (started != null && minutes != null)
                PreparationProgressStore.write(
                    settings,
                    PreparationProgress(
                        PreparationDiscipline.STRENGTH,
                        started,
                        sessionMinutes = minutes.coerceIn(5, 240),
                        rowerConfirmed = "rowing machine" in generatedRequest?.equipment().orEmpty(),
                    ),
                )
        }

    fun newBuilder() {
        if (mutable.value.busy || mutable.value.view?.pending() != null) return
        publishBuilder(newBuilderDraft())
    }

    fun editFavourite(definition: GymWorkoutDefinition) {
        if (mutable.value.busy || mutable.value.view?.pending() != null) return
        publishBuilder(
            GymBuilderDraft(
                definition.id(),
                definition.revision() + 1,
                now(),
                definition.title(),
                definition.slots(),
                definition.revision(),
                definition.structure(),
            )
        )
    }

    /** 0.34: a separate copy to change. The original and its history stay as they are. */
    fun duplicateFavourite(definition: GymWorkoutDefinition) {
        if (mutable.value.busy || mutable.value.view?.pending() != null) return
        publishBuilder(
            GymBuilderDraft(
                newId(),
                createdAt = now(),
                title = "${definition.title()} copy".take(120),
                slots = definition.slots(),
                structure = definition.structure(),
            )
        )
    }

    /** 0.34: puts the workout's exercises into [structure]; null returns to ordinary sets. */
    fun builderStructure(structure: WorkoutStructure?) = changeLayout {
        if (structure == null) it.plain() else it.with(structure)
    }

    fun builderPreset(preset: SessionPlan.Preset, totalSeconds: Int?) =
        builderStructure(SessionPlan.preset(preset, totalSeconds, newId))

    fun builderTemplate(template: StructureTemplate) = builderStructure(template.use(newId))

    /** Changes only the time around the blocks, never the blocks. */
    fun builderTimes(total: Int?, preparation: Int, cooldown: Int) = changeLayout { layout ->
        val plan = requireNotNull(layout.structure) { "Add a block first." }
        layout.copy(
            structure =
                plan.copy(
                    totalSeconds = total,
                    preparationSeconds = preparation,
                    cooldownSeconds = cooldown,
                )
        )
    }

    fun builderShareTime() = changeLayout { layout ->
        layout.copy(structure = SessionPlan.shareEqually(requireNotNull(layout.structure)))
    }

    fun builderAddBlock(kind: WorkoutBlock.Kind, purpose: WorkoutBlock.Purpose) =
        changeLayout { layout ->
            val base =
                WorkoutBlock(
                    newId(),
                    if (purpose == WorkoutBlock.Purpose.FINISHER) purpose.label else kind.label,
                    WorkoutBlock.Kind.TIMED,
                    purpose,
                    seconds = if (purpose == WorkoutBlock.Purpose.FINISHER) 180 else 600,
                    optional = purpose == WorkoutBlock.Purpose.FINISHER,
                )
            if (layout.structure == null && layout.slots.isNotEmpty()) {
                // The exercises already chosen become the first block, unchanged.
                val first =
                    WorkoutBlock(
                        newId(),
                        "Strength",
                        WorkoutBlock.Kind.SETS,
                        WorkoutBlock.Purpose.STRENGTH,
                    )
                layout
                    .with(WorkoutStructure(null, 0, 0, listOf(first)))
                    .add(SessionPlan.converted(base, kind))
            } else layout.add(SessionPlan.converted(base, kind))
        }

    fun builderChangeBlock(block: WorkoutBlock) = changeLayout { it.change(block) }

    fun builderMoveBlock(id: String, delta: Int) = changeLayout { it.moveBlock(id, delta) }

    fun builderDuplicateBlock(id: String) = changeLayout { it.duplicateBlock(id, newId) }

    fun builderRemoveBlock(id: String) = changeLayout { it.removeBlock(id) }

    /** Saves the blocks without exercises. The same name replaces the earlier saved structure. */
    fun saveStructure(name: String) =
        command(onSuccess = { mutable.update { it.copy(notice = "Structure saved.") } }) {
            val plan = requireNotNull(mutable.value.builder.structure) { "Add a block first." }
            val old = structures.all().firstOrNull { it.name.equals(name.trim(), true) }
            structures.save(
                StructureTemplate(
                    old?.id ?: newId(),
                    name.trim(),
                    StructureTemplate.emptied(plan),
                    old?.createdAt ?: now(),
                    now(),
                )
            )
        }

    fun renameStructure(template: StructureTemplate, name: String) = command {
        require(
            structures.all().none { it.id != template.id && it.name.equals(name.trim(), true) }
        ) {
            "Another saved structure has this name."
        }
        structures.save(template.copy(name = name.trim(), updatedAt = now()))
    }

    fun removeStructure(template: StructureTemplate) = command { structures.delete(template.id) }

    private fun changeLayout(change: (WorkoutLayout) -> WorkoutLayout): Boolean = changeBuilder {
        it.with(change(it.layout()))
    }

    fun builderPair(slotId: String) = changeBuilder { draft ->
        val from = draft.slots.indexOfFirst { it.id() == slotId }
        draft.copy(slots = GymSupersets.group(draft.slots, from, 2, newId()))
    }

    fun builderExtend(slotId: String) = changeBuilder { draft ->
        val at = draft.slots.indexOfFirst { it.id() == slotId }
        val group = draft.slots.getOrNull(at)?.supersetGroup() ?: error("Choose a superset.")
        val first = draft.slots.indexOfFirst { it.supersetGroup() == group }
        val last = draft.slots.indexOfLast { it.supersetGroup() == group }
        require(last < draft.slots.lastIndex && draft.slots[last + 1].supersetGroup() == null) {
            "Choose an adjacent ungrouped exercise."
        }
        draft.copy(
            slots =
                GymSupersets.group(
                    GymSupersets.ungroup(draft.slots, group),
                    first,
                    last - first + 2,
                    group,
                )
        )
    }

    fun builderUngroup(group: String) = changeBuilder {
        it.copy(slots = GymSupersets.ungroup(it.slots, group))
    }

    fun builderTitle(title: String) = changeBuilder { it.copy(title = title) }

    fun builderRemove(slotId: String) = changeLayout { it.remove(slotId) }

    fun builderMove(slotId: String, delta: Int) = changeLayout { it.move(slotId, delta) }

    fun builderDuplicate(slotId: String) = changeLayout { it.duplicate(slotId, newId) }

    /** A new exercise goes into [blockId], or the last block when none is named. */
    fun builderPutSlot(
        slotId: String?,
        exercise: StrengthExercise,
        input: GymSlotInput,
        blockId: String? = null,
    ): Boolean {
        return try {
            val slot = gymSlotFromInput(slotId, exercise, input, mutable.value.massUnit, newId)
            changeLayout { it.put(slot, blockId) }
        } catch (error: IllegalArgumentException) {
            mutable.update { it.copy(error = error.message) }
            false
        }
    }

    fun saveBuilderFavourite() =
        command(
            onSuccess = {
                val current = mutable.value.builder
                publishBuilder(current.copy(savedRevision = current.revision))
                mutable.update {
                    it.copy(
                        notice =
                            "Favourite workout saved. Earlier versions and recorded workouts are unchanged."
                    )
                }
            }
        ) {
            val definition = builderDefinition()
            repository.saveWorkout(definition, null)
            repository.savePreference(
                GymExecutionRepository.Preference(definition.id(), definition.revision(), true)
            )
        }

    fun removeFavourite(definition: GymWorkoutDefinition) = command {
        repository.savePreference(
            GymExecutionRepository.Preference(definition.id(), definition.revision(), false)
        )
    }

    fun startBuilder(onReady: () -> Unit) =
        start(onReady) {
            coordinator.start(
                newId(),
                GymExecution.Origin.CUSTOM,
                builderDefinition(),
                null,
                offsetAt(now()),
            )
        }

    private fun builderDefinition(): GymWorkoutDefinition {
        val draft = mutable.value.builder
        val ready = draft.layout().ready()
        return GymWorkoutDefinition(
            draft.id,
            draft.revision,
            draft.createdAt,
            draft.title.trim(),
            ready.slots,
            ready.structure,
        )
    }

    private fun changeBuilder(change: (GymBuilderDraft) -> GymBuilderDraft): Boolean {
        if (mutable.value.busy || mutable.value.view?.pending() != null) return false
        try {
            var current = mutable.value.builder
            if (current.savedRevision == current.revision)
                current = current.copy(revision = current.revision + 1, createdAt = now())
            val next = change(current)
            next.layout()
            if (next.slots.isNotEmpty())
                GymWorkoutDefinition(
                    next.id,
                    next.revision,
                    next.createdAt,
                    "Workout draft",
                    next.slots,
                )
            publishBuilder(next)
            return true
        } catch (error: IllegalArgumentException) {
            mutable.update { it.copy(error = error.message) }
            return false
        }
    }

    private fun publishBuilder(draft: GymBuilderDraft) {
        mutable.update { it.copy(builder = draft, error = null, notice = null) }
        retained["gym.builder.title"] = draft.title
        retained["gym.builder.saved"] = draft.savedRevision
        if (draft.slots.isNotEmpty())
            retained["gym.builder.payload"] =
                FrozenGymWorkoutJson.encode(
                    GymWorkoutDefinition(
                        draft.id,
                        draft.revision,
                        draft.createdAt,
                        draft.title.takeIf { it.isNotBlank() && it.length <= 120 }
                            ?: "Workout draft",
                        draft.slots,
                    )
                )
        else retained.remove("gym.builder.payload")
        // Kept apart from the workout, because a draft may still have empty blocks.
        val plan = draft.structure
        if (plan != null)
            retained["gym.builder.structure"] = WorkoutStructureJson.writeStructure(plan)
        else retained.remove("gym.builder.structure")
    }

    private fun readBuilder(): GymBuilderDraft {
        val draft = readBuilderExercises()
        val stored = retained["gym.builder.structure"] as? String ?: return draft
        return try {
            draft.copy(structure = WorkoutStructureJson.readStructure(stored)).also { it.layout() }
        } catch (_: IllegalArgumentException) {
            draft
        }
    }

    private fun readBuilderExercises(): GymBuilderDraft =
        try {
            (retained["gym.builder.payload"] as? String)?.let { payload ->
                val definition = FrozenGymWorkoutJson.decode(payload)
                GymBuilderDraft(
                    definition.id(),
                    definition.revision(),
                    definition.createdAt(),
                    (retained["gym.builder.title"] as? String) ?: definition.title(),
                    definition.slots(),
                    retained["gym.builder.saved"] as? Int,
                )
            } ?: newBuilderDraft().copy(title = retained["gym.builder.title"] as? String ?: "")
        } catch (_: IllegalArgumentException) {
            newBuilderDraft()
        }

    private fun selectedSlot(): GymWorkoutDefinition.Slot? {
        val current = mutable.value.view?.observed() ?: return null
        return current.slots().firstOrNull { it.id() == current.selectedSlotId() }
    }

    private fun syncFormToSelection() {
        val slot = selectedSlot() ?: return
        val current = mutable.value.form
        val key = formKey(slot.id())
        val selected = (retained["gym.form.selected"] as? String)
        if (selected != key) {
            if (selected != null) saveForm(selected, current)
            mutable.update { it.copy(form = readForm(key), editingSetId = null) }
            retained["gym.form.selected"] = key
        }
    }

    private fun formKey(slotId: String): String = "${mutable.value.view?.observed()?.id()}::$slotId"

    private fun saveForm(slotId: String, form: GymSetDraft) {
        retained["gym.form.$slotId"] =
            listOf(
                form.id,
                form.kilograms,
                form.repetitions,
                form.seconds,
                form.metres,
                form.effort,
                form.rir.toString(),
                form.warmUp.toString(),
                form.setting,
                form.dropSet.toString(),
                form.loadBasis,
                form.configuration.orEmpty(),
            ) + form.measures.strings()
    }

    private fun readForm(slotId: String): GymSetDraft {
        val values = retained.strings("gym.form.$slotId") ?: return newForm()
        // Keep both prior draft shapes readable. The twelfth value is optional on older drafts.
        return if (values.size in setOf(8, 11, 12, 17, 18, 19))
            GymSetDraft(
                values[0],
                values[1],
                values[2],
                values[3],
                values[4],
                values[5],
                values[6].toBooleanStrictOrNull() ?: false,
                values[7].toBooleanStrictOrNull() ?: false,
                values.getOrNull(8).orEmpty(),
                values.getOrNull(9)?.toBooleanStrictOrNull() ?: false,
                values.getOrNull(10).orEmpty(),
                values.getOrNull(11)?.takeIf(String::isNotBlank),
                MeasureDraft.of(values.drop(12)),
            )
        else newForm()
    }

    companion object {
        /**
         * One entered set from a form draft, stamped with its 0.24 details. Shared by Gym Now and
         * the shared past-workout log so both read a typed set the same way.
         */
        internal fun gymDraftSet(
            exercise: StrengthExercise,
            draft: GymSetDraft,
            unit: MassUnit,
            original: StrengthSession.SetEntry? = null,
        ): StrengthSession.SetEntry {
            val profile = exercise.measurement()
            val effort = optionalNumber(draft.effort, "effort")
            val useRir = profile.usesReps() && draft.rir
            if (profile.usesCalories())
                require(draft.measures.calories.isNotBlank()) {
                    "Calories: enter the figure on the machine."
                }
            val base =
                StrengthSession.SetEntry.measured(
                    draft.id,
                    if (profile.usesReps()) whole(draft.repetitions, "repetitions") else 0,
                    if (profile.usesLoad() && exercise.mode() != StrengthExercise.Mode.BODYWEIGHT)
                        gymLoadKilograms(draft.kilograms, unit)
                    else 0.0,
                    if (useRir) null else effort,
                    draft.warmUp,
                    if (profile.usesDuration()) wholeLong(draft.seconds, "duration in seconds")
                    else null,
                    if (profile.usesDistance()) number(draft.metres, "distance in metres")
                    else null,
                    if (useRir) effort else null,
                    draft.measures.parse(exercise),
                )
            val load = ExerciseConventions.Load.entries.firstOrNull { it.name == draft.loadBasis }
            if (original != null)
                return SetDetailsPolicy.edit(
                    exercise.id(),
                    base,
                    original,
                    draft.setting,
                    draft.dropSet,
                    load,
                    draft.configuration,
                )
            return SetDetailsPolicy.stamp(
                exercise.id(),
                base,
                draft.setting,
                draft.dropSet,
                load,
                draft.configuration,
            )
        }

        /** The most recent workouts the repository serves (`SqliteGymExecutions`: 1–20). */
        internal const val PREPARATION_HISTORY_LIMIT = 20

        private fun unfinished(execution: GymExecution) =
            execution.status() != GymExecution.Status.FINISHED &&
                execution.status() != GymExecution.Status.DISCARDED

        private fun number(value: String, label: String): Double =
            org.racedaydreams.domain.presentation.EntryNumbers.decimal(value)
                ?: throw IllegalArgumentException("Enter $label as a number.")

        private fun whole(value: String, label: String): Int =
            value.trim().toIntOrNull()
                ?: throw IllegalArgumentException("Enter $label as a whole number.")

        private fun wholeLong(value: String, label: String): Long =
            value.trim().toLongOrNull()
                ?: throw IllegalArgumentException("Enter $label as a whole number.")

        private fun optionalNumber(value: String, label: String): Double? =
            if (value.isBlank()) null else number(value, label)

        private fun optionalWhole(value: String, label: String): Int? =
            if (value.isBlank()) null else whole(value, label)
    }
}
