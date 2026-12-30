package org.racedaydreams.domain.strength

import org.racedaydreams.domain.strength.ExerciseMetadata.BodyArea
import org.racedaydreams.domain.strength.ExerciseMetadata.Role

/** One planned exercise while a session is being put together. */
internal data class Lift(
    val exercise: StrengthExercise,
    val kind: ProgrammeSlots.Kind,
    val target: GymWorkoutDefinition.Target,
    /** Balances a longer session; tried only after the session's own movements have their sets. */
    val extra: Boolean = false,
) {
    val id: String
        get() = exercise.id()!!

    val sets: Int
        get() = target.sets()

    val metadata: ExerciseMetadata
        get() = ExerciseMetadataCatalog.require(id)

    val main: Boolean
        get() = kind == ProgrammeSlots.Kind.MAIN && !ProgrammeTime.accessory(id)

    val seconds: Int
        get() = ProgrammeTime.exerciseSeconds(this)

    fun with(
        sets: Int = target.sets(),
        minimumEffort: Double? = target.effort()?.minimum(),
        maximumEffort: Double? = target.effort()?.maximum(),
    ): Lift =
        copy(
            target =
                target.copy(
                    sets = sets,
                    effort =
                        if (minimumEffort == null || maximumEffort == null) null
                        else
                            GymWorkoutDefinition.EffortRange(
                                GymWorkoutDefinition.EffortScale.RPE,
                                minimumEffort,
                                maximumEffort,
                            ),
                    referenceLoadKg = null,
                )
        )
}

/**
 * 0.36: the one rule for how much a strength session holds (22B sections 4 and 5). Programmes, Gym
 * Now and the strength part of conditioning all use it.
 *
 * The requested time is a limit. The session's movements come first at a small useful dose, then
 * their sets, then exercises that balance it. It stops at the athlete's limits even with time left,
 * and then says which limit it was.
 */
internal object SessionLength {
    /** Below this share of the requested time, a session has to say why. */
    const val TARGET_PERCENT = 85

    enum class Limit {
        SESSION_SETS,
        MUSCLE,
        FIRST_WEEKS,
        MAINTENANCE,
        TIME,
        EXERCISES,
    }

    /** Aims where strength itself is the point; the others exist for a sport or for health. */
    private val ownStrength =
        setOf(
            GymProgramme.Goal.STRENGTH,
            GymProgramme.Goal.MUSCLE,
            GymProgramme.Goal.GENERAL,
            GymProgramme.Goal.POWER,
        )

    class Limits(
        val settings: StrengthProgramme.Settings,
        val phase: StrengthProgramme.Phase = StrengthProgramme.Phase.DEVELOPMENT,
        val maintenance: Boolean = false,
        /** Most direct sets left for a muscle this week, when other sessions share it. */
        val muscleRoom: (BodyArea) -> Int = { Int.MAX_VALUE },
        /** Sets last phase; an exercise gains at most one from phase to phase. */
        val before: Map<String, Int> = emptyMap(),
        /** 0.41: a programme; one workout alone always counts as strength first. */
        programme: Boolean = false,
    ) {
        val runningFirst = settings.priority() == GymProgramme.Priority.RUNNING_FIRST
        val sessionSets =
            ProgrammeTime.maxSessionSets(
                settings.experience(),
                runningFirst,
                settings.sessionMinutes(),
            )
        /** 0.41: strength first gives the leading main lift its sets before anything smaller joins. */
        val strengthFirst =
            programme &&
                settings.sessionMinutes() >= 45 &&
                settings.priority() == GymProgramme.Priority.STRENGTH_FIRST &&
                settings.experience() != GymProgramme.Experience.BEGINNER &&
                settings.goal() in ownStrength &&
                !maintenance
        private val muscleSets = ProgrammeTime.maxMuscleSets(settings.experience(), runningFirst)

        fun muscle(area: BodyArea): Int = minOf(muscleSets, muscleRoom(area))

        fun exercise(lift: Lift, first: Boolean): Int {
            if (maintenance) return StrengthGoalPolicy.MAINTENANCE_SETS
            // Sharper weeks keep power work fast with fewer sets, not more.
            if (ProgrammeTime.power(lift.id))
                return if (phase == StrengthProgramme.Phase.INTENSIFICATION) 2 else 3
            var limit =
                ProgrammeTime.maxSetsPerExercise(
                    settings.experience(),
                    runningFirst,
                    ProgrammeTime.accessory(lift.id),
                    settings.sessionMinutes(),
                    first && lift.main,
                )
            if (strengthFirst && first && lift.main)
                limit = maxOf(limit, 5)
            if (phase == StrengthProgramme.Phase.FOUNDATION) limit = maxOf(2, limit - 1)
            before[lift.id]?.let { limit = minOf(limit, it + 1) }
            return limit
        }
    }

    class Fitted(
        val lifts: List<Lift>,
        val seconds: Int,
        /** What stopped it, when it is under [TARGET_PERCENT]; null otherwise. */
        val limit: Limit?,
        val muscle: BodyArea? = null,
    )

    fun fit(candidates: List<Lift>, limits: Limits): Fitted {
        val minutes = limits.settings.sessionMinutes()
        val budget = minutes * 60
        val chosen = arrayOfNulls<Lift>(candidates.size)
        var used = ProgrammeTime.warmUpSeconds(minutes)
        val muscles = mutableMapOf<BodyArea, Int>()
        fun sets() = chosen.sumOf { it?.sets ?: 0 }
        fun fullMuscle(lift: Lift, more: Int): BodyArea? =
            lift.metadata.primaryAreas().firstOrNull {
                (muscles[it] ?: 0) + more > limits.muscle(it)
            }

        fun put(index: Int, lift: Lift) {
            val old = chosen[index]
            used += lift.seconds - (old?.seconds ?: 0)
            for (area in lift.metadata.primaryAreas()) muscles[area] =
                (muscles[area] ?: 0) + lift.sets - (old?.sets ?: 0)
            chosen[index] = lift
        }

        /** Sets kept free so every main lift can still gain one before small exercises join. */
        fun reserved(): Int =
            chosen.withIndex().count { (index, lift) ->
                lift != null && lift.main && lift.sets < limits.exercise(lift, index == 0)
            }

        fun add(index: Int): Boolean {
            val wanted = candidates[index]
            if (chosen.count { it != null } >= ProgrammeTime.maxExercises(minutes)) return false
            // One set is only for a main movement whose muscles have little room left this week.
            for (sets in wanted.sets downTo if (wanted.main) 1 else 2) {
                val lift = wanted.with(sets = minOf(sets, limits.exercise(wanted, index == 0)))
                val room = limits.sessionSets - if (wanted.main) 0 else reserved()
                if (sets() + lift.sets > room) continue
                if (used + lift.seconds > budget) continue
                if (fullMuscle(lift, lift.sets) != null) continue
                if (sets == 1 && fullMuscle(wanted, 2) == null) continue
                put(index, lift)
                return true
            }
            return false
        }

        fun grow(which: (Lift) -> Boolean) {
            var changed = true
            while (changed) {
                changed = false
                for (index in chosen.indices) {
                    val lift = chosen[index] ?: continue
                    if (!which(lift) || lift.sets >= limits.exercise(lift, index == 0)) continue
                    val more = lift.with(sets = lift.sets + 1)
                    if (sets() + 1 > limits.sessionSets || fullMuscle(lift, 1) != null) continue
                    if (used + more.seconds - lift.seconds > budget) continue
                    put(index, more)
                    changed = true
                }
            }
        }
        if (limits.strengthFirst) {
            for (index in candidates.indices) if (candidates[index].main) add(index)
            val leading = chosen.firstOrNull { it != null && it.main }?.id
            grow { it.id == leading }
        }
        for (index in candidates.indices) if (!candidates[index].extra && chosen[index] == null)
            add(index)
        // Nothing fits at a normal dose: one set of the first exercise is still a session.
        if (chosen.all { it == null } && candidates.isNotEmpty())
            put(0, candidates.first().with(sets = 1))
        grow { it.main }
        val favoured = MuscleWishes.emphasis(limits.settings.favour())
        if (favoured.isNotEmpty()) grow { it.metadata.primaryAreas().any { a -> a in favoured } }
        for (index in candidates.indices) if (candidates[index].extra) add(index)
        grow { true }
        // Anything left out only because sets were being kept for the main lifts.
        for (index in candidates.indices) if (chosen[index] == null) add(index)

        // Judged on the whole minutes people see.
        val short = (used + 30) / 60 * 100 < minutes * TARGET_PERCENT
        var muscle: BodyArea? = null
        val limit =
            if (!short) null
            else {
                val growing =
                    chosen.withIndex().filter { (index, lift) ->
                        lift != null && lift.sets < limits.exercise(lift, index == 0)
                    }
                val waiting = candidates.indices.filter { chosen[it] == null }
                val open =
                    growing.map { it.value!!.with(sets = 1) } +
                        waiting.map { candidates[it].with(sets = 2) }
                muscle = open.firstNotNullOfOrNull { fullMuscle(it, it.sets) }
                when {
                    limits.maintenance -> Limit.MAINTENANCE
                    sets() >= limits.sessionSets - 1 -> Limit.SESSION_SETS
                    open.any { fullMuscle(it, it.sets) == null } -> Limit.TIME
                    muscle != null -> Limit.MUSCLE
                    limits.phase == StrengthProgramme.Phase.FOUNDATION -> Limit.FIRST_WEEKS
                    else -> Limit.EXERCISES
                }
            }
        val work = used - ProgrammeTime.warmUpSeconds(minutes)
        val shown =
            work + ProgrammeTime.warmUpSeconds(WorkoutDuration.warmUpLength(work, minutes))
        return Fitted(chosen.filterNotNull(), shown, limit, muscle)
    }

    /** The sentence for a session under its target, or null when it needs none. */
    fun reason(fitted: Fitted, limits: Limits, missing: List<String> = emptyList()): String? {
        val limit = fitted.limit ?: return null
        val minutes = limits.settings.sessionMinutes()
        val sets = fitted.lifts.sumOf { it.sets }
        val exercises = fitted.lifts.size
        val cause =
            when (limit) {
                Limit.MAINTENANCE ->
                    "${StrengthGoalPolicy.MAINTENANCE_SETS} sets an exercise are enough to keep your strength"
                Limit.SESSION_SETS ->
                    if (limits.runningFirst)
                        "running comes first, so strength stays at $sets working sets"
                    else "$sets working sets is the session limit for your experience level"
                Limit.MUSCLE ->
                    "${areaName(fitted.muscle!!)} already ${if (plural(fitted.muscle)) "have" else "has"} enough direct work, and nothing else suitable is left to add"
                Limit.FIRST_WEEKS ->
                    "the first weeks use fewer sets while you settle into the exercises"
                Limit.TIME -> "the next set or exercise would run past your time"
                Limit.EXERCISES ->
                    "only $exercises suitable ${if (exercises == 1) "exercise fits" else "exercises fit"} your equipment, focus and experience, and each already has its full number of sets" +
                        if (missing.isEmpty()) "" else " (nothing suitable for ${list(missing)})"
            }
        return "Estimated about ${maxOf(1, (fitted.seconds + 30) / 60)} of $minutes minutes: $cause."
    }

    private fun list(words: List<String>): String =
        if (words.size == 1) words[0]
        else "${words.dropLast(1).joinToString(", ")} or ${words.last()}"

    fun areaName(area: BodyArea): String =
        "your " +
            when (area) {
                BodyArea.QUADS -> "thighs"
                BodyArea.TRUNK -> "trunk"
                BodyArea.LATS -> "side back muscles"
                else -> area.name.lowercase().replace('_', ' ')
            }

    private fun plural(area: BodyArea): Boolean = areaName(area).endsWith("s")
}

/** Direct sets by muscle in a planned session. */
internal fun List<Lift>.directSets(): Map<BodyArea, Int> {
    val out = mutableMapOf<BodyArea, Int>()
    for (lift in this) for (area in lift.metadata.primaryAreas()) out[area] =
        (out[area] ?: 0) + lift.sets
    return out
}

internal val Lift.pulling: Boolean
    get() = Role.HORIZONTAL_PULL in metadata.roles() || Role.VERTICAL_PULL in metadata.roles()
