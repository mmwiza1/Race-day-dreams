package org.racedaydreams.domain.strength

import org.racedaydreams.domain.strength.ExerciseMetadata.BodyArea
import org.racedaydreams.domain.strength.StrengthProgramme.Phase
import org.racedaydreams.domain.strength.StrengthProgramme.Settings

/**
 * 0.36: puts one strength session together. [StrengthProgrammeGenerator] uses it for every dated
 * workout and [GymNowWorkouts] for a single one, so the same athlete, equipment and time give the
 * same session everywhere.
 *
 * [ProgrammeSlots] chooses the exercises, [StrengthGoalPolicy] places goal exercises, [target] sets
 * repetitions, effort and rest, and [SessionLength] decides how much fits.
 */
internal object SessionComposer {
    class Athlete(
        val settings: Settings,
        val favourites: Set<String> = emptySet(),
        val excluded: Set<String> = emptySet(),
        val goals: StrengthGoalPolicy = StrengthGoalPolicy.NONE,
        /** 0.41: bodyweight exercises that have become easy, and their weighted version. */
        val loaded: Map<String, String> = emptyMap(),
    ) {
        fun on(there: Settings) =
            if (there == settings) this else Athlete(there, favourites, excluded, goals, loaded)
    }

    /** Which session of the week this is. Ordinals alternate squat and hinge, push and pull. */
    data class Shape(
        val template: String,
        val ordinal: Int,
        val lowerOrdinal: Int,
        /** 0.37: an upper-body session that still opens with the athlete's lower-body goal lift. */
        val goalLift: Boolean = false,
        /** 0.37: this whole-body session works one leg at a time, for people who also run. */
        val singleLeg: Boolean = false,
    )

    class Session(
        val lifts: List<Lift>,
        val seconds: Int,
        val notes: List<String>,
        /** Why it is shorter than asked, or null when it isn't. */
        val shortfall: String?,
        val limit: SessionLength.Limit?,
    ) {
        fun slots(scale: GymProgramme.Effort = GymProgramme.Effort.RPE) =
            lifts.mapIndexed { index, lift ->
                GymWorkoutDefinition.Slot(
                    "slot-$index",
                    lift.exercise,
                    lift.target.withScale(scale),
                    null,
                )
            }
    }

    fun compose(
        athlete: Athlete,
        shape: Shape,
        phase: Phase = Phase.DEVELOPMENT,
        placements: List<StrengthGoalPolicy.Placement> = emptyList(),
        muscleRoom: (BodyArea) -> Int = { Int.MAX_VALUE },
        before: Map<String, Int> = emptyMap(),
        /** 0.41: which development block this is, and whether another one follows it. */
        part: Int = 0,
        more: Boolean = false,
        programme: Boolean = false,
    ): Session {
        val settings = athlete.settings
        val selection =
            ProgrammeSlots.select(
                shape.template,
                settings,
                shape.ordinal,
                shape.lowerOrdinal,
                athlete.favourites,
                athlete.excluded,
                shape.singleLeg,
                // Someone new keeps practising the same exercises.
                if (settings.experience() == GymProgramme.Experience.BEGINNER) 0 else part,
            )
        val loaded = mutableListOf<String>()
        val chosen =
            selection.slots.map { (slot, id) ->
                val weighted = athlete.loaded[id]
                if (
                    weighted == null ||
                        selection.slots.any { it.second == weighted } ||
                        placements.any { it.exerciseId == id || it.exerciseId == weighted } ||
                        !ProgrammeSlots.eligible(weighted, settings, athlete.excluded) ||
                        !ExerciseMetadataCatalog.require(weighted)
                            .suitability()
                            .appropriateFor(settings.experience())
                )
                    slot to id
                else {
                    loaded += LoadedBodyweight.note(id, weighted)
                    slot to weighted
                }
            }
        val kinds = chosen.associate { (slot, id) -> id to slot }
        val lower = lower(shape.template)
        val ids =
            athlete.goals.wishing(settings).arrange(chosen.map { it.second }, placements, lower) {
                area ->
                StrengthGoalPolicy.directExercise(area, settings.experience()) {
                    ProgrammeSlots.eligible(it, settings, athlete.excluded)
                }
            }
        require(ids.isNotEmpty()) {
            if (settings.spare().isNotEmpty())
                "Nothing suitable is left without ${MuscleWishes.words(settings.spare())}. Spare fewer muscles, or choose other equipment. Existing programmes are unchanged."
            else
                "No suitable exercise fits your equipment and exclusions. Review these preferences; existing programmes are unchanged."
        }
        val lifts =
            ids.mapIndexed { index, id ->
                val slot = kinds[id]
                val goal = athlete.goals.placed(id, placements)
                lift(
                    athlete,
                    id,
                    if (goal != null) ProgrammeSlots.Kind.MAIN
                    else slot?.kind ?: ProgrammeSlots.Kind.ACCESSORY,
                    index == 0,
                    phase,
                    goal,
                    extra = goal == null && slot?.extra == true,
                    building = more && part == 0,
                )
            }
        return fitted(
            athlete,
            lifts,
            phase,
            muscleRoom,
            before,
            selection.notes + loaded,
            selection.missing,
            programme,
        )
    }

    /** Chosen exercises, in order, with the same targets and the same length rule. */
    fun fromIds(
        athlete: Athlete,
        ids: List<String>,
        placements: List<StrengthGoalPolicy.Placement> = emptyList(),
        essential: Int = ids.size,
    ): Session =
        fitted(
            athlete,
            ids.distinct().mapIndexed { index, id ->
                val goal = athlete.goals.placed(id, placements)
                lift(
                    athlete,
                    id,
                    if (goal != null || !ProgrammeTime.accessory(id)) ProgrammeSlots.Kind.MAIN
                    else ProgrammeSlots.Kind.ACCESSORY,
                    index == 0,
                    Phase.DEVELOPMENT,
                    goal,
                    extra = index >= essential,
                )
            },
            Phase.DEVELOPMENT,
            { Int.MAX_VALUE },
            emptyMap(),
            emptyList(),
            emptyList(),
        )

    private fun fitted(
        athlete: Athlete,
        lifts: List<Lift>,
        phase: Phase,
        muscleRoom: (BodyArea) -> Int,
        before: Map<String, Int>,
        notes: List<String>,
        missing: List<String>,
        programme: Boolean = false,
    ): Session {
        val limits =
            SessionLength.Limits(
                athlete.settings,
                phase,
                athlete.goals.maintenance || athlete.settings.goal() == GymProgramme.Goal.MAINTAIN,
                muscleRoom,
                before,
                programme,
            )
        val fitted = SessionLength.fit(lifts, limits)
        return Session(
            fitted.lifts,
            fitted.seconds,
            notes,
            SessionLength.reason(fitted, limits, missing),
            fitted.limit,
        )
    }

    /** True for a lower-body template, false for an upper one, null for the whole body. */
    fun lower(template: String): Boolean? =
        when (template) {
            "Full body" -> null
            else -> template == "Lower"
        }

    private fun lift(
        athlete: Athlete,
        id: String,
        kind: ProgrammeSlots.Kind,
        first: Boolean,
        phase: Phase,
        goal: StrengthGoalPolicy.Placement?,
        extra: Boolean,
        building: Boolean = false,
    ): Lift {
        val exercise = ExerciseCatalog.definition(id)!!.exercise()
        val usual =
            target(
                athlete.settings,
                exercise,
                first,
                kind == ProgrammeSlots.Kind.MAIN,
                phase,
                building,
            )
        val dose =
            goal?.let {
                athlete.goals.dose(
                    it,
                    athlete.settings.experience() == GymProgramme.Experience.BEGINNER,
                    phase,
                    usual.effort()!!.minimum().toInt(),
                    usual.effort()!!.maximum().toInt(),
                )
            }
        val target =
            if (dose == null) usual
            else
                GymWorkoutDefinition.Target(
                    usual.sets(),
                    dose.minimumReps,
                    dose.maximumReps,
                    dose.seconds?.toLong(),
                    null,
                    usual.effort(),
                    dose.restSeconds,
                    null,
                )
        return Lift(exercise, kind, target, extra)
    }

    /**
     * Starting sets, repetitions, effort and rest. The first loaded lift is the most specific to
     * the goal; smaller exercises use more repetitions and less rest. No load is invented.
     */
    /** 0.41: the usual target for one exercise that takes another's place, with as many sets. */
    fun targetFor(
        settings: Settings,
        exercise: StrengthExercise,
        sets: Int,
        scale: GymProgramme.Effort,
    ) =
        target(
                settings,
                exercise,
                first = false,
                mainSlot = !ProgrammeTime.accessory(exercise.id()),
                Phase.DEVELOPMENT,
            )
            .copy(sets = sets)
            .withScale(scale)

    private fun target(
        settings: Settings,
        exercise: StrengthExercise,
        first: Boolean,
        mainSlot: Boolean,
        phase: Phase,
        /** 0.41: an earlier block of a long programme: more repetitions first, heavier later. */
        building: Boolean = false,
    ): GymWorkoutDefinition.Target {
        val id = exercise.id()!!
        val beginner = settings.experience() == GymProgramme.Experience.BEGINNER
        val runningFirst = settings.priority() == GymProgramme.Priority.RUNNING_FIRST
        val goal = settings.goal()
        val power = ProgrammeTime.power(id)
        val accessory = ProgrammeTime.accessory(id)
        val primary = first && !accessory
        val intense = phase == Phase.INTENSIFICATION && primary
        val mobility = TrainingAims.mobility(id, goal)
        val endurance = goal == GymProgramme.Goal.ENDURANCE
        val reps =
            when {
                mobility -> 6..8
                endurance && !power -> if (accessory) 15..20 else 12..15
                power -> if (phase == Phase.INTENSIFICATION) 2..3 else 3..5
                accessory -> if (goal == GymProgramme.Goal.MUSCLE) 10..15 else 8..12
                beginner ->
                    if (goal == GymProgramme.Goal.STRENGTH) if (primary) 5..8 else 6..10 else 8..12
                goal == GymProgramme.Goal.STRENGTH ->
                    when {
                        intense -> 3..5
                        primary && building -> 6..8
                        primary -> 4..6
                        else -> 5..8
                    }
                goal == GymProgramme.Goal.POWER -> 3..5
                goal == GymProgramme.Goal.SUPPORT_RUNNING -> if (primary) 5..8 else 8..12
                goal == GymProgramme.Goal.MUSCLE -> if (intense) 6..10 else 8..12
                goal == GymProgramme.Goal.SUPPORT_CLIMBING -> if (primary) 5..8 else 6..10
                goal in TrainingAims.steady && goal != GymProgramme.Goal.MAINTAIN -> 8..12
                else -> 6..10
            }
        val heavy = goal == GymProgramme.Goal.STRENGTH || goal == GymProgramme.Goal.POWER
        val rest =
            when {
                mobility -> 30
                endurance && !power ->
                    (if (accessory) 45 else 60) -
                        if (settings.sessionMinutes() <= ProgrammeTime.SHORTEST) 15 else 0
                power -> if (phase == Phase.INTENSIFICATION) 210 else 180
                accessory ->
                    if (heavy && settings.sessionMinutes() > ProgrammeTime.SHORT) 90 else 60
                // Ten or fifteen minutes: moderate loads that need no long rest.
                settings.sessionMinutes() <= ProgrammeTime.SHORT -> if (heavy && primary) 90 else 60
                // Twenty minutes hold a leg, a push and a pull exercise only with shorter rests.
                settings.sessionMinutes() <= 20 -> if (heavy && primary) 120 else 90
                beginner -> 90
                heavy -> if (primary) 180 else 150
                else -> 120
            }
        // Every other movement starts at two sets, so the whole session fits before any grows.
        val sets =
            if (
                mainSlot &&
                    !accessory &&
                    !beginner &&
                    !runningFirst &&
                    goal !in TrainingAims.steady &&
                    settings.sessionMinutes() > 30 &&
                    phase != Phase.FOUNDATION &&
                    !(power && phase == Phase.INTENSIFICATION)
            )
                3
            else 2
        var low = if (beginner) 5 else 6
        var high = if (beginner || runningFirst) 7 else 8
        if (goal == GymProgramme.Goal.POWER) {
            low = 5
            high = 7
        }
        if (phase == Phase.FOUNDATION) {
            low--
            high--
        } else if (intense && !beginner && !runningFirst && goal != GymProgramme.Goal.POWER) low = 7
        if (mobility) {
            low = 3
            high = 4
        } else if (goal in TrainingAims.steady && goal != GymProgramme.Goal.MAINTAIN)
            high = minOf(high, 7)
        val profile = exercise.measurement()
        return GymWorkoutDefinition.Target(
            sets,
            if (profile.usesReps()) reps.first else null,
            if (profile.usesReps()) reps.last else null,
            if (profile.usesDuration()) 30L else null,
            if (profile.usesDistance()) 30.0 else null,
            GymWorkoutDefinition.EffortRange(
                GymWorkoutDefinition.EffortScale.RPE,
                low.toDouble(),
                high.toDouble(),
            ),
            rest,
            null,
        )
    }

    /** RIR is ten minus RPE. Timed and distance work has no repetitions to keep in reserve. */
    private fun GymWorkoutDefinition.Target.withScale(scale: GymProgramme.Effort) =
        if (scale == GymProgramme.Effort.RPE || minimumReps() == null) this
        else
            GymWorkoutDefinition.Target(
                sets(),
                minimumReps(),
                maximumReps(),
                seconds(),
                metres(),
                effort()?.let {
                    GymWorkoutDefinition.EffortRange(
                        GymWorkoutDefinition.EffortScale.RIR,
                        10 - it.maximum(),
                        10 - it.minimum(),
                    )
                },
                restSeconds(),
                null,
            )
}
