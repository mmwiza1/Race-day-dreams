package org.racedaydreams.domain.strength

import org.racedaydreams.domain.strength.ExerciseMetadata.BodyArea
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.time.*

/**
 * 0.41: a few weeks with fewer sessions, less time or other equipment, such as a holiday or a busy
 * month. It is a reviewed forward revision like every other change: the usual choices stay in the
 * programme, later weeks are untouched, and [undo] puts the original workouts back.
 */
object TemporaryChange {
    const val MOST_WEEKS = 4
    /** Marks a revision made here, so that it can be found and undone later. */
    private const val REASON = "Athlete chose a temporary change"
    /** Looking further back than this for something to undo would only confuse. */
    const val REVISIONS_BACK = 10

    data class Wish(
        val weeks: Int,
        /** At most this many sessions a week; null keeps them all. */
        val sessions: Int? = null,
        val minutes: Int? = null,
        /** Everything there is during these weeks; null keeps what each day has. */
        val equipment: Set<Equipment>? = null,
    ) {
        init {
            require(weeks in 1..MOST_WEEKS) { "Choose one to $MOST_WEEKS weeks." }
            require(sessions == null || sessions in 1..6) { "Choose one to six sessions a week." }
            require(minutes == null || minutes in TrainingWeek.MINUTES) {
                TrainingWeek.MINUTES_WORDS
            }
            require(sessions != null || minutes != null || equipment != null) {
                "Choose what is different in these weeks."
            }
        }
    }

    data class Inputs(
        val today: LocalDate,
        val now: Instant,
        /** Finished and started workouts, which never change. */
        val protectedIds: Set<String>,
        val excluded: Set<String> = emptySet(),
        val favourites: Set<String> = emptySet(),
        val custom: Map<String, ExerciseMetadata.EquipmentRequirement> = emptyMap(),
        /** Exercises with an active goal; their sessions are the last to be left out. */
        val goalLifts: Set<String> = emptySet(),
        val demandingRuns: Set<LocalDate> = emptySet(),
    )

    data class Result(
        val proposal: StrengthProgrammeEditor.Proposal,
        /** What happened, in plain sentences. */
        val summary: List<String>,
    )

    fun propose(previous: StrengthProgramme, wish: Wish, inputs: Inputs): Result {
        val from = inputs.today.toEpochDay()
        val open = open(previous, inputs)
        val window = open.filter { it.date().toEpochDay() < from + wish.weeks * 7L }
        require(window.isNotEmpty()) {
            "There are no planned workouts left to change in these weeks."
        }
        val left =
            if (wish.sessions == null) emptySet() else leftOut(previous, wish, window, inputs)
        val stays = mutableListOf<String>()
        val changed = mutableMapOf<String, StrengthProgramme.Workout>()
        for (workout in window) if (workout.id() !in left) {
            val definition =
                try {
                    adapted(previous, workout, wish, inputs)
                } catch (problem: IllegalArgumentException) {
                    stays += workout.definition().title()
                    null
                } ?: continue
            changed[workout.id()] = revised(workout, definition, inputs.now)
        }
        require(changed.isNotEmpty() || left.isNotEmpty()) {
            if (stays.isEmpty()) "Your programme already fits these weeks, so nothing changes."
            else
                "These workouts run in timed blocks or need equipment that is missing. Use Less time or another place on the day, or choose Gym now."
        }
        val summary = buildList {
            val span = if (wish.weeks == 1) "the next 7 days" else "the next ${wish.weeks} weeks"
            if (changed.isNotEmpty()) add("${workouts(changed.size)} changed in $span.")
            if (left.isNotEmpty())
                add(
                    "${workouts(left.size)} left out. The ones that stay cover the most, with your goal lifts first."
                )
            if (stays.isNotEmpty())
                add(
                    "Not changed, because it does not fit: ${stays.distinct().joinToString(", ")}. You can leave it out on the day."
                )
            add("Later weeks stay as planned, and you can put the original workouts back.")
        }
        return Result(
            proposal(
                previous,
                { block ->
                    block.workouts().filter { it.id() !in left }.map { changed[it.id()] ?: it }
                },
                inputs,
                "$REASON for ${wish.weeks} ${if (wish.weeks == 1) "week" else "weeks"}. The usual choices and later weeks are unchanged.",
            ),
            summary,
        )
    }

    fun isTemporary(programme: StrengthProgramme): Boolean = programme.reason().startsWith(REASON)

    /**
     * Puts back what [changed] did to [original], its version before. Workouts that are finished,
     * past or edited since then stay as they are. Null when there is nothing left to put back.
     */
    fun undo(
        current: StrengthProgramme,
        changed: StrengthProgramme,
        original: StrengthProgramme,
        inputs: Inputs,
    ): StrengthProgrammeEditor.Proposal? {
        require(
            isTemporary(changed) &&
                changed.id() == original.id() &&
                current.id() == changed.id() &&
                changed.parentRevision() == original.revision()
        ) {
            "This change can no longer be undone."
        }
        val now = current.workouts().associateBy { it.id() }
        val then = changed.workouts().associateBy { it.id() }
        val used = current.workouts().map { it.date() }.toSet()
        val back =
            open(original, inputs)
                .filter { workout ->
                    val shown = now[workout.id()]
                    val made = then[workout.id()]
                    if (made == workout) false
                    else if (made == null) shown == null && workout.date() !in used
                    else shown == made
                }
                .filter { it.date().toEpochDay() >= current.effectiveFrom().toEpochDay() }
                .associate { workout ->
                    val shown = now[workout.id()]
                    workout.id() to
                        if (shown == null) workout
                        else
                            StrengthProgramme.Workout(
                                workout.id(),
                                workout.date(),
                                workout.expectedMinutes(),
                                workout
                                    .definition()
                                    .copy(
                                        revision =
                                            nextConcreteRevision(shown.definition().revision()),
                                        createdAt = inputs.now,
                                    ),
                                workout.notes(),
                            )
                }
        if (back.isEmpty()) return null
        return proposal(
            current,
            { block ->
                val end = block.end().toEpochDay()
                val missing =
                    back.values.filter {
                        it.id() !in now && it.date().toEpochDay() in block.start().toEpochDay()..end
                    }
                (block.workouts().map { back[it.id()] ?: it } + missing).sortedBy {
                    it.date().toEpochDay()
                }
            },
            inputs,
            "Athlete put the original workouts back after a temporary change.",
        )
    }

    private fun workouts(count: Int) = if (count == 1) "1 workout" else "$count workouts"

    private fun open(programme: StrengthProgramme, inputs: Inputs) =
        programme.workouts().filter {
            it.date().toEpochDay() >=
                maxOf(inputs.today.toEpochDay(), programme.effectiveFrom().toEpochDay()) &&
                it.id() !in inputs.protectedIds
        }

    /** The workout as these weeks allow, or null when it already fits. */
    private fun adapted(
        programme: StrengthProgramme,
        workout: StrengthProgramme.Workout,
        wish: Wish,
        inputs: Inputs,
    ): GymWorkoutDefinition? {
        val planned = workout.definition()
        val settings = programme.settings().on(workout.date().getDayOfWeek())
        var result =
            if (wish.equipment == null)
                TodayWorkout.Result(planned, emptyList(), planned.slots().size)
            else
                TodayWorkout.with(
                    planned,
                    settings,
                    wish.equipment,
                    inputs.excluded + MuscleWishes.exercises(settings.spare()),
                    inputs.favourites,
                    inputs.custom,
                )
        if (wish.minutes != null) result = TodayWorkout.within(result, wish.minutes)
        return result.definition.takeIf {
            it.slots() != planned.slots() || it.structure() != planned.structure()
        }
    }

    private fun revised(
        workout: StrengthProgramme.Workout,
        definition: GymWorkoutDefinition,
        now: Instant,
    ) =
        StrengthProgramme.Workout(
            workout.id(),
            workout.date(),
            StrengthWorkoutBudget.workoutMinutes(definition.slots(), definition.structure()),
            GymWorkoutDefinition(
                workout.definition().id(),
                nextConcreteRevision(workout.definition().revision()),
                now,
                definition.title(),
                definition.slots(),
                definition.structure(),
            ),
            workout.notes(),
        )

    /**
     * The sessions left out so that no week has more than asked. Goal lifts stay first, then what
     * trains most muscles the kept sessions do not, then what is further from a demanding run.
     */
    private fun leftOut(
        programme: StrengthProgramme,
        wish: Wish,
        window: List<StrengthProgramme.Workout>,
        inputs: Inputs,
    ): Set<String> {
        fun week(workout: StrengthProgramme.Workout) =
            (workout.date().toEpochDay() - programme.start().toEpochDay()) / 7
        val open = window.map { it.id() }.toSet()
        val out = mutableSetOf<String>()
        for ((number, rows) in window.groupBy(::week)) {
            // Finished sessions of the week count, so a week never ends up with more than asked.
            val fixed = programme.workouts().filter { week(it) == number && it.id() !in open }
            val covered = fixed.flatMap(::areas).toMutableSet()
            val goals = fixed.flatMap { goalLifts(it, inputs) }.toMutableSet()
            val rest = rows.toMutableList()
            repeat((wish.sessions!! - fixed.size).coerceAtLeast(0)) {
                val best =
                    rest.maxWithOrNull(
                        compareBy<StrengthProgramme.Workout>(
                                { (goalLifts(it, inputs) - goals).size },
                                { (areas(it) - covered).size },
                                { if (besideRun(it, inputs)) 0 else 1 },
                            )
                            .thenByDescending { it.date().toEpochDay() }
                    ) ?: return@repeat
                rest -= best
                covered += areas(best)
                goals += goalLifts(best, inputs)
            }
            out += rest.map { it.id() }
        }
        return out
    }

    private fun goalLifts(workout: StrengthProgramme.Workout, inputs: Inputs): Set<String> =
        workout.definition().slots().mapNotNull { it.exercise().id() }.toSet() intersect
            inputs.goalLifts

    private fun areas(workout: StrengthProgramme.Workout): Set<BodyArea> =
        workout
            .definition()
            .slots()
            .flatMap {
                TrainingClassification.find(it.exercise().id())?.coachingPrimary().orEmpty()
            }
            .toSet()

    private fun besideRun(workout: StrengthProgramme.Workout, inputs: Inputs) =
        RunConflicts.lowerBody(workout.definition().slots()) &&
            (workout.date() in inputs.demandingRuns ||
                workout.date().plusDays(1) in inputs.demandingRuns)

    private fun proposal(
        old: StrengthProgramme,
        workouts: (StrengthProgramme.Block) -> List<StrengthProgramme.Workout>,
        inputs: Inputs,
        reason: String,
    ): StrengthProgrammeEditor.Proposal {
        val effective =
            listOf(inputs.today, old.effectiveFrom(), old.start()).maxBy { it.toEpochDay() }
        require(!inputs.now.isBefore(old.createdAt())) {
            "Check your device's date and time before changing the programme."
        }
        return StrengthProgrammeEditor.Proposal(
            old,
            StrengthProgramme(
                old.id(),
                nextConcreteRevision(old.revision()),
                old.revision(),
                inputs.now,
                old.name(),
                old.origin(),
                old.templateId(),
                old.settings(),
                old.blocks().map { block ->
                    val rows = workouts(block)
                    require(rows.isNotEmpty()) {
                        "This would leave a part of your programme without any workout."
                    }
                    StrengthProgramme.Block(
                        block.id(),
                        block.phase(),
                        block.name(),
                        block.start(),
                        block.weeks(),
                        rows,
                        block.explanation(),
                    )
                },
                effective,
                reason,
                old.tradeoffs(),
            ),
            inputs.protectedIds,
            emptyList(),
        )
    }
}
