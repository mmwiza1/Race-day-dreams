package org.racedaydreams.coach.strength

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.diagnostics.Diagnostics
import org.racedaydreams.domain.preparation.*
import org.racedaydreams.domain.recovery.HybridCoordination
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.storage.*

/** One suggested workout for today, and changing it before it starts. */
class GymNowSuggestions
internal constructor(
    private val core: GymNowCore,
    private val builder: GymNowBuilder,
    private val preparation: GymNowPreparation,
) {
    private val goalInputs =
        GoalInputs(core.database, core.recentActual, core.now) {
            core.now().let { CalendarDates.atOffset(it, core.offsetAt(it)) }
        }

    /** 0.33: active goals that suit a one-off today, read beside the programme and other sports. */
    private fun goalsForToday(): org.racedaydreams.domain.strength.StrengthGoalCoaching.Today {
        if (goalInputs.goals().active.isEmpty())
            return StrengthGoalCoaching.Today(StrengthGoalPolicy.NONE, emptyList())
        val reference = core.programming.currentReference()
        val authored =
            if (reference?.owner() == StrengthProgrammingRepository.Owner.AUTHORED)
                core.programming.programme(reference.id(), reference.revision())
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
        core.coaching.current()?.plan()?.workouts().orEmpty().map(HybridCoordination::run) +
            SqliteClimbing(core.database).sessions().map(HybridCoordination::climb) +
            SqliteSeason(core.database)
                .climbs()
                .filter { it.state == org.racedaydreams.domain.climbing.PlannedClimb.State.PLANNED }
                .map(HybridCoordination::climb)

    private var generatedRequest: GymNowWorkouts.Request? = null

    /** 0.34: what a conditioning suggestion was made from; null for a strength one. */
    private var generatedConditioning: Pair<ConditioningCoach.Request, ConditioningCoach.Context>? =
        null

    /** 0.34: one conditioning or mixed workout for today. A programme is never changed. */
    fun generateConditioning(request: ConditioningCoach.Request, caution: Boolean = false) =
        core.command {
            core.mutable.update {
                it.copy(generated = null, generatedSwap = null, generatedMissingGoals = emptyList())
            }
            val context = goalInputs.conditioning(nearbySessions()).copy(caution = caution)
            val excluded =
                core.mutable.value.archivedExerciseIds +
                    core.exclusions.exclusions().map { it.exerciseId() }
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
                        core.newId(),
                        core.now(),
                        request,
                        context,
                        excluded,
                        core.mutable.value.favouriteExerciseIds,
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
                    place = request.place,
                )
            core.mutable.update {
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
        if (core.mutable.value.busy || core.mutable.value.view?.pending() != null) return
        val definition = core.mutable.value.generated?.definition() ?: return
        builder.publishBuilder(
            GymBuilderDraft(
                core.newId(),
                createdAt = core.now(),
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
        core.scope.launch {
            try {
                if (core.mutable.value.loading && !core.mutable.value.busy) core.refresh()
                val current = core.mutable.first { !it.busy && !it.loading }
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
                    builder.publishBuilder(
                        GymBuilderDraft(
                            core.newId(),
                            createdAt = core.now(),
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

    fun generate(request: GymNowWorkouts.Request) =
        core.command {
            generatedConditioning = null
            generatedRequest = request
            core.mutable.update {
                it.copy(generated = null, generatedSwap = null, generatedMissingGoals = emptyList())
            }
            val excluded =
                core.mutable.value.archivedExerciseIds +
                    core.exclusions.exclusions().map { it.exerciseId() }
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
            // 0.26.1 diagnostics: what was asked for against what was generated (PA26-001
            // evidence).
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
                                        StrengthPreparation.reservedSeconds(
                                            slots,
                                            request.minutes(),
                                        )
                                    }
                                    .getOrNull(),
                        )
                    },
                ) {
                    GymNowWorkouts.generate(
                            core.newId(),
                            core.now(),
                            request,
                            core.mutable.value.favouriteExerciseIds,
                            excluded,
                            goals.policy,
                            core.mutable.value.recent,
                        )
                        .let { it.copy(limitations = goals.notes + it.limitations()) }
                }
            core.mutable.update {
                it.copy(
                    generated = suggestion,
                    generatedMissingGoals =
                        missingGoals(suggestion, request, goals.policy, excluded),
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
                request.available(),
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
            val preference = PreparationPreferences.read(core.settings)
            val slots = suggestion.definition().slots()
            val options =
                StrengthPreparation.options(
                    StrengthPreparationContext(
                        slots = slots,
                        sessionMinutes = request.minutes(),
                        experience =
                            runCatching { request.experience() }.getOrNull()
                                ?: preparation.experience(core.mutable.value),
                        history = core.mutable.value.recent,
                        now = core.now(),
                        availableEquipment =
                            preparation.preparationEquipment(
                                slots,
                                "rowing machine" in request.equipment(),
                            ),
                    )
                )
            val choice = PreparationPreferences.resolve(preference, null, options.levels)
            if (!choice.visible) null else options.plan(choice.level)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }

    fun openGeneratedAlternatives(slotId: String) =
        core.command {
            val definition = core.mutable.value.generated?.definition() ?: return@command
            val request = generatedRequest ?: return@command
            val slot = definition.slots().firstOrNull { it.id() == slotId } ?: return@command
            val conditioning = generatedConditioning
            if (
                conditioning != null &&
                    definition.structure()?.blockOf(slotId)?.kind != WorkoutBlock.Kind.SETS
            ) {
                val choices = stationChoices(slotId)
                core.mutable.update {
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
                    core.mutable.value.archivedExerciseIds + core.mutable.value.excludedExerciseIds,
                    core.mutable.value.favouriteExerciseIds,
                )
            core.mutable.update { it.copy(generatedSwap = GeneratedWorkoutSwap(slotId, options)) }
        }

    private fun stationChoices(slotId: String) =
        generatedConditioning?.let { (request, context) ->
            core.mutable.value.generated?.let {
                ConditioningCoach.alternatives(
                    request,
                    context,
                    it,
                    slotId,
                    core.mutable.value.archivedExerciseIds + core.mutable.value.excludedExerciseIds,
                )
            }
        } ?: emptyList()

    fun closeGeneratedAlternatives() {
        core.mutable.update { it.copy(generatedSwap = null) }
    }

    fun replaceGenerated(slotId: String, replacement: StrengthExercise) =
        core.command {
            val state = core.mutable.value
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
            core.mutable.update {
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
        core.start(onReady) {
            val definition =
                core.mutable.value.generated?.definition()
                    ?: error("Generate and review a workout first.")
            core.coordinator.start(
                core.newId(),
                GymExecution.Origin.GENERATED,
                definition,
                null,
                core.offsetAt(core.now()),
            )
            // Keep the requested length so preparation stays proportionate (Part 9E).
            val started = core.coordinator.view().accepted()?.execution()?.id()
            val minutes = generatedRequest?.minutes()
            if (started != null && minutes != null)
                PreparationProgressStore.write(
                    core.settings,
                    PreparationProgress(
                        PreparationDiscipline.STRENGTH,
                        started,
                        sessionMinutes = minutes.coerceIn(5, 240),
                        rowerConfirmed = "rowing machine" in generatedRequest?.equipment().orEmpty(),
                    ),
                )
        }
}
