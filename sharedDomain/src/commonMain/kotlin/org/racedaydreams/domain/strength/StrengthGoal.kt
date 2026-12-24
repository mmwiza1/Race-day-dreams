package org.racedaydreams.domain.strength

import org.racedaydreams.domain.time.*

/** 0.33: what a strength goal is for. Names are stored; never rename one. */
enum class StrengthGoalKind(val label: String, val explanation: String) {
    MAXIMUM_STRENGTH("Lift heavier", "A heavier weight for one to five repetitions."),
    LOAD_AND_REPETITIONS(
        "Weight for repetitions",
        "A chosen weight for a chosen count, in one set.",
    ),
    BODYWEIGHT_REPETITIONS(
        "Bodyweight repetitions",
        "More repetitions without added weight or help.",
    ),
    HOLD("Hold for longer", "A longer hold in one position."),
    MUSCULAR_ENDURANCE("Muscular endurance", "Many repetitions, or a long effort, in one set."),
    CONSISTENCY("Train regularly", "A number of strength sessions a week, for a number of weeks."),
    MUSCLE("Build muscle", "More attention for the muscles you choose, or for all of them."),
    GENERAL_STRENGTH("General strength", "Balanced strength and fitness."),
    RUNNING_SUPPORT("Support my running", "Strength work that leaves room for running."),
    BOULDERING_SUPPORT(
        "Support my climbing",
        "Pulling, trunk and shoulder balance around climbing.",
    ),
    MAINTENANCE("Keep my strength", "Less work, kept heavy enough to hold what you have.");

    /** True when a single recorded set can complete the goal. */
    val performance: Boolean
        get() = ordinal <= MUSCULAR_ENDURANCE.ordinal
}

/** What would complete a goal. Goals without a natural finish have [None] or [Muscles]. */
sealed interface StrengthGoalTarget {
    /**
     * One combined set: the load **and** the repetitions (or seconds) together. [loadBasis] says
     * whether [kilograms] is the whole load or one of a pair, exactly as sets are recorded.
     */
    data class Performance(
        val exerciseId: String,
        val kilograms: Double? = null,
        val loadBasis: ExerciseConventions.Load = ExerciseConventions.Load.NONE,
        val repetitions: Int? = null,
        val seconds: Long? = null,
        val configuration: String? = null,
    ) : StrengthGoalTarget {
        init {
            require(exerciseId.isNotBlank() && exerciseId.length <= 200) { "Choose an exercise." }
            require((repetitions == null) != (seconds == null)) {
                "Choose repetitions or a time, not both."
            }
            require(repetitions == null || repetitions in 1..500) { "Choose 1 to 500 repetitions." }
            require(seconds == null || seconds in 1..43200) { "Choose a time up to 12 hours." }
            require(
                kilograms == null || kilograms.isFinite() && kilograms > 0 && kilograms <= 1500
            ) {
                "Choose a weight up to 1,500 kg."
            }
            require((kilograms == null) == (loadBasis == ExerciseConventions.Load.NONE)) {
                "Say whether the weight is the total or one of a pair."
            }
        }
    }

    data class Consistency(val sessionsPerWeek: Int, val weeks: Int) : StrengthGoalTarget {
        init {
            require(sessionsPerWeek in 1..6) { "Choose 1 to 6 sessions a week." }
            require(weeks in 1..52) { "Choose 1 to 52 weeks." }
        }
    }

    /** Muscles to favour; an empty set means all of them. */
    data class Muscles(val areas: Set<ExerciseMetadata.BodyArea>) : StrengthGoalTarget

    data object None : StrengthGoalTarget
}

/** The recorded set or weeks that completed a goal. The link is by identity, never a copy. */
data class StrengthGoalResult(
    val at: Instant,
    val date: LocalDate,
    /** Null for a consistency goal, which no single workout completes. */
    val workoutId: String? = null,
    val setId: String? = null,
    val kilograms: Double? = null,
    val repetitions: Int? = null,
    val seconds: Long? = null,
)

/**
 * One goal and everything the athlete did to it. Only the athlete changes a goal: nothing in the
 * app edits its target, date, priority or status.
 */
data class StrengthGoal(
    val id: String,
    val kind: StrengthGoalKind,
    val target: StrengthGoalTarget,
    val priority: Priority,
    val createdAt: Instant,
    val offset: ZoneOffset,
    val targetDate: LocalDate? = null,
    val status: Status = Status.ACTIVE,
    /** Sessions a week the athlete wants for this goal; null follows the programme. */
    val sessionsPerWeek: Int? = null,
    val note: String = "",
    val changes: List<Change> = emptyList(),
    val result: StrengthGoalResult? = null,
) {
    enum class Priority(val label: String) {
        PRIMARY("Main goal"),
        SECONDARY("Also working on"),
    }

    enum class Status(val label: String) {
        ACTIVE("Active"),
        PAUSED("Paused"),
        COMPLETED("Completed"),
        ARCHIVED("Archived"),
    }

    enum class ChangeKind(val label: String) {
        TARGET("Target changed"),
        DATE("Date changed"),
        PRIORITY("Priority changed"),
        PAUSED("Paused"),
        RESUMED("Resumed"),
        COMPLETED("Completed"),
        ARCHIVED("Archived"),
        REPLACED("Replaced by another goal"),
    }

    /** What the goal was **before** the change, so an earlier target is never lost. */
    data class Change(
        val at: Instant,
        val kind: ChangeKind,
        val target: StrengthGoalTarget? = null,
        val targetDate: LocalDate? = null,
        val priority: Priority? = null,
    )

    init {
        require(id.isNotBlank() && id.length <= 200) { "Check the goal." }
        require(note.length <= MAX_NOTE) { "Keep the note under $MAX_NOTE characters." }
        require(changes.size <= MAX_CHANGES) { "This goal has too many changes. Start a new one." }
        require(sessionsPerWeek == null || sessionsPerWeek in 1..6) {
            "Choose 1 to 6 sessions a week."
        }
        require(result == null || status == Status.COMPLETED || status == Status.ARCHIVED) {
            "Only a finished goal has a result."
        }
        checkTarget(kind, target)
    }

    /** Sets before this moment never complete the current target. */
    val countsFrom: Instant
        get() = changes.lastOrNull { it.kind == ChangeKind.TARGET }?.at ?: createdAt

    val exerciseId: String?
        get() = (target as? StrengthGoalTarget.Performance)?.exerciseId

    fun edited(
        at: Instant,
        target: StrengthGoalTarget = this.target,
        targetDate: LocalDate? = this.targetDate,
        sessionsPerWeek: Int? = this.sessionsPerWeek,
        note: String = this.note,
    ): StrengthGoal {
        require(isOpen) { "A finished goal is history. Start a new one instead." }
        val log = buildList {
            if (target != this@StrengthGoal.target)
                add(
                    Change(
                        at,
                        ChangeKind.TARGET,
                        this@StrengthGoal.target,
                        this@StrengthGoal.targetDate,
                    )
                )
            else if (targetDate != this@StrengthGoal.targetDate)
                add(Change(at, ChangeKind.DATE, targetDate = this@StrengthGoal.targetDate))
        }
        return copy(
            target = target,
            targetDate = targetDate,
            sessionsPerWeek = sessionsPerWeek,
            note = note,
            changes = changes + log,
        )
    }

    fun paused(at: Instant): StrengthGoal {
        require(status == Status.ACTIVE) { "Only an active goal can be paused." }
        return copy(status = Status.PAUSED, changes = changes + Change(at, ChangeKind.PAUSED))
    }

    fun resumed(at: Instant): StrengthGoal {
        require(status == Status.PAUSED) { "Only a paused goal can be resumed." }
        return copy(status = Status.ACTIVE, changes = changes + Change(at, ChangeKind.RESUMED))
    }

    /** [result] is the recorded set, or null when the athlete simply calls it done. */
    fun completed(at: Instant, result: StrengthGoalResult?): StrengthGoal {
        require(isOpen) { "This goal is already finished." }
        return copy(
            status = Status.COMPLETED,
            result = result,
            changes = changes + Change(at, ChangeKind.COMPLETED),
        )
    }

    fun archived(at: Instant, replaced: Boolean = false): StrengthGoal {
        require(status != Status.ARCHIVED) { "This goal is already archived." }
        return copy(
            status = Status.ARCHIVED,
            changes =
                changes + Change(at, if (replaced) ChangeKind.REPLACED else ChangeKind.ARCHIVED),
        )
    }

    internal fun withPriority(priority: Priority, at: Instant): StrengthGoal =
        if (priority == this.priority) this
        else
            copy(
                priority = priority,
                changes = changes + Change(at, ChangeKind.PRIORITY, priority = this.priority),
            )

    val isOpen: Boolean
        get() = status == Status.ACTIVE || status == Status.PAUSED

    companion object {
        const val MAX_NOTE = 500
        const val MAX_CHANGES = 500

        /** The measurement must be one the exercise can actually be logged with. */
        private fun checkTarget(kind: StrengthGoalKind, target: StrengthGoalTarget) {
            when (kind) {
                StrengthGoalKind.CONSISTENCY ->
                    require(target is StrengthGoalTarget.Consistency) {
                        "Choose sessions a week and a number of weeks."
                    }
                StrengthGoalKind.MUSCLE ->
                    require(target is StrengthGoalTarget.Muscles) { "Choose the muscles." }
                StrengthGoalKind.GENERAL_STRENGTH,
                StrengthGoalKind.RUNNING_SUPPORT,
                StrengthGoalKind.BOULDERING_SUPPORT,
                StrengthGoalKind.MAINTENANCE ->
                    require(target == StrengthGoalTarget.None) {
                        "This goal has no number to reach."
                    }
                else -> {
                    require(target is StrengthGoalTarget.Performance) { "Choose an exercise." }
                    val loaded = target.kilograms != null
                    val reps = target.repetitions
                    require(
                        when (kind) {
                            StrengthGoalKind.MAXIMUM_STRENGTH -> loaded && reps != null && reps <= 5
                            StrengthGoalKind.LOAD_AND_REPETITIONS -> loaded && reps != null
                            StrengthGoalKind.BODYWEIGHT_REPETITIONS -> !loaded && reps != null
                            StrengthGoalKind.HOLD -> reps == null
                            else -> reps == null || reps >= ENDURANCE_REPETITIONS
                        }
                    ) {
                        when (kind) {
                            StrengthGoalKind.MAXIMUM_STRENGTH ->
                                "Choose a weight and 1 to 5 repetitions."
                            StrengthGoalKind.LOAD_AND_REPETITIONS ->
                                "Choose a weight and repetitions."
                            StrengthGoalKind.BODYWEIGHT_REPETITIONS ->
                                "Choose repetitions, without a weight."
                            StrengthGoalKind.HOLD -> "Choose how long to hold."
                            else -> "Choose $ENDURANCE_REPETITIONS repetitions or more, or a time."
                        }
                    }
                }
            }
        }

        /** Coaching convention for "many repetitions" (ACSM 2009: more than 15 at light loads). */
        const val ENDURANCE_REPETITIONS = 15

        /**
         * Could [exercise] be used for a goal of this [kind] at all? The full check is on saving.
         */
        fun suits(kind: StrengthGoalKind, exercise: StrengthExercise): Boolean {
            val id = exercise.id()
            val measures = exercise.measurement()
            if (!ExerciseCatalog.countsTowardsStrengthAnalytics(id) || measures.usesDistance())
                return false
            if (RopeEquipment.isSpecialistExercise(id)) return false
            return when (kind) {
                StrengthGoalKind.MAXIMUM_STRENGTH,
                StrengthGoalKind.LOAD_AND_REPETITIONS -> measures.usesLoad() && measures.usesReps()
                StrengthGoalKind.BODYWEIGHT_REPETITIONS ->
                    measures.usesReps() &&
                        (!measures.usesLoad() || ExerciseCatalog.gainedOptionalLoad(id))
                StrengthGoalKind.HOLD -> measures.usesDuration()
                else -> measures.usesReps() || measures.usesDuration()
            }
        }

        /** Why [target] cannot be logged for its exercise, or null when it can. */
        fun incompatibility(
            target: StrengthGoalTarget.Performance,
            exercise: StrengthExercise?,
        ): String? {
            exercise ?: return "This exercise is no longer available."
            val id = exercise.id()
            val profile = exercise.measurement()
            val catalogue = ExerciseCatalog.definition(id) != null
            if (!ExerciseCatalog.countsTowardsStrengthAnalytics(id))
                return "This exercise does not count towards strength records."
            if (RopeEquipment.isSpecialistExercise(id))
                return "This machine's settings cannot be compared as weight."
            if (profile.usesDistance()) return "Distance goals are not available yet."
            if (target.repetitions != null && !profile.usesReps())
                return "${exercise.name()} is logged by time, not repetitions."
            if (target.seconds != null && !profile.usesDuration())
                return "${exercise.name()} is logged by repetitions, not time."
            if (target.kilograms != null && !profile.usesLoad())
                return "${exercise.name()} is logged without a weight."
            if (
                target.kilograms == null &&
                    profile.usesLoad() &&
                    !ExerciseCatalog.gainedOptionalLoad(id)
            )
                return "${exercise.name()} needs a weight."
            val options = ExerciseConfigurations.of(id)
            if (options.isEmpty()) {
                if (target.configuration != null) return "Check the equipment for this exercise."
            } else {
                val chosen =
                    ExerciseConfigurations.find(id, target.configuration)
                        ?: return "Choose which equipment you will use."
                if (target.kilograms != null && target.loadBasis != chosen.load)
                    return "Enter the weight the way this equipment is logged."
                return null
            }
            if (target.kilograms != null && catalogue && !SetDetailsPolicy.loadBasisChoice(id)) {
                if (target.loadBasis != ExerciseConventions.load(id))
                    return if (ExerciseConventions.load(id) == ExerciseConventions.Load.TOTAL)
                        "Enter the total weight for ${exercise.name()}."
                    else "Enter the weight of one dumbbell or kettlebell."
            }
            return null
        }
    }
}

/** Every goal the athlete has, with the rules that need more than one of them. */
class StrengthGoals(goals: List<StrengthGoal>) {
    val all: List<StrengthGoal> =
        goals.sortedWith(
            compareBy({ it.status.ordinal }, { it.priority.ordinal }, { it.createdAt }, { it.id })
        )

    init {
        require(all.map { it.id }.toSet().size == all.size) { "Two goals share an identity." }
        require(all.size <= MAX_GOALS) { "Too many saved goals." }
        require(open.count { it.priority == StrengthGoal.Priority.PRIMARY } <= 1) {
            "Only one goal can be the main goal."
        }
    }

    val active: List<StrengthGoal>
        get() = all.filter { it.status == StrengthGoal.Status.ACTIVE }

    val open: List<StrengthGoal>
        get() = all.filter { it.isOpen }

    val primary: StrengthGoal?
        get() = active.firstOrNull { it.priority == StrengthGoal.Priority.PRIMARY }

    val finished: List<StrengthGoal>
        get() = all.filter { !it.isOpen }

    fun find(id: String): StrengthGoal? = all.firstOrNull { it.id == id }

    /** Adds or updates one goal. Making it the main goal moves the earlier one down. */
    fun with(goal: StrengthGoal, at: Instant): StrengthGoals {
        val others =
            all.filter { it.id != goal.id }
                .map {
                    if (goal.isOpen && goal.priority == StrengthGoal.Priority.PRIMARY && it.isOpen)
                        it.withPriority(StrengthGoal.Priority.SECONDARY, at)
                    else it
                }
        val next = StrengthGoals(others + goal)
        require(next.active.size <= MAX_ACTIVE || next.active.size <= active.size) {
            "You can work on up to $MAX_ACTIVE goals at once. Pause or finish one first."
        }
        return next
    }

    fun prioritised(id: String, priority: StrengthGoal.Priority, at: Instant): StrengthGoals =
        with(requireNotNull(find(id)) { "Goal not found." }.withPriority(priority, at), at)

    /** Only what the athlete explicitly deletes disappears; every other goal is kept. */
    fun without(id: String): StrengthGoals = StrengthGoals(all.filter { it.id != id })

    /** Reading the same goals again is not a change, so screens are not redrawn for it. */
    override fun equals(other: Any?) = other is StrengthGoals && all == other.all

    override fun hashCode() = all.hashCode()

    companion object {
        val EMPTY = StrengthGoals(emptyList())
        const val MAX_GOALS = 2000

        /** Our choice: more goals than this cannot all get useful work in one week. */
        const val MAX_ACTIVE = 4
    }
}

private val monthNames =
    "January February March April May June July August September October November December"
        .split(' ')

/** "12 April 2027", as the screens write dates. */
internal fun plainDate(date: LocalDate): String =
    "${date.getDayOfMonth()} ${monthNames[date.getMonthValue() - 1]} ${date.getYear()}"
