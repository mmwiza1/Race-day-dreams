package org.racedaydreams.coach.strength

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.preparation.*
import org.racedaydreams.domain.strength.*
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
    /** 0.40: changed, and since then neither saved nor started. Kept when the app is closed. */
    val unfinished: Boolean = false,
    /** Opened again with earlier, unfinished work in it. */
    val resumed: Boolean = false,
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

/** A preview only: starting it changes neither the programme nor any place. */
data class Elsewhere(
    val sessionId: String,
    val planned: GymWorkoutDefinition,
    val result: TodayWorkout.Result,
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
    /** 0.41: the athlete's own names for exercises, by exercise. */
    val exerciseNames: Map<String, List<String>> = emptyMap(),
    val view: GymWorkoutSessionCoordinator.View? = null,
    val form: GymSetDraft,
    val builder: GymBuilderDraft,
    val generated: GymNowWorkouts.Suggestion? = null,
    val generatedSwap: GeneratedWorkoutSwap? = null,
    /** 0.36: goal exercises this suggestion cannot train with the chosen equipment. */
    val generatedMissingGoals: List<MissingGoal> = emptyList(),
    /** 0.36 (UX-11): what a new suggestion can start from, and where that came from. */
    val suggested: SuggestedSetup = SuggestedSetup(),
    /** 0.41: a planned workout as it would be with other equipment today. */
    val elsewhere: Elsewhere? = null,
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
