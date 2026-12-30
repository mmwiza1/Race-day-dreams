package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.time.*

/**
 * 0.34: an athlete who asks for it can make one workout a week of a programme preview conditioning.
 * Every other dated workout stays exactly as it was, and nothing is added for people who do not
 * ask. Goal lifts, the day before demanding running and recovery blocks are left alone.
 */
object ConditioningProgramme {
    data class Result(val programme: StrengthProgramme, val changed: Int, val kept: Int)

    data class Inputs(
        val now: Instant,
        val today: LocalDate,
        val context: ConditioningCoach.Context = ConditioningCoach.Context(),
        val demandingRuns: Set<LocalDate> = emptySet(),
        val climbs: Set<LocalDate> = emptySet(),
        val races: Set<LocalDate> = emptySet(),
        /** Workouts that are already done, open or preserved. */
        val protectedIds: Set<String> = emptySet(),
        val excluded: Set<String> = emptySet(),
        val favourites: Set<String> = emptySet(),
    )

    /** Ordinary strength workouts that must remain each week. */
    private fun remaining(programme: StrengthProgramme, inputs: Inputs): Int =
        if (
            programme.settings().goal() != GymProgramme.Goal.GENERAL ||
                inputs.context.goals.goals.isNotEmpty()
        )
            2
        else 1

    @JvmStatic
    fun weekly(
        programme: StrengthProgramme,
        objective: ConditioningCoach.Objective,
        inputs: Inputs,
    ): Result {
        val settings = programme.settings()
        val keep = remaining(programme, inputs)
        require(settings.frequency() > keep) {
            "Keep at least ${if (keep == 1) "one strength workout" else "two strength workouts"} a week for this programme. Add a training day first, or use Gym now for conditioning."
        }
        val goalLifts = inputs.context.goals.goals.mapNotNull { it.exerciseId }.toSet()
        var changed = 0
        var kept = 0
        val blocks =
            programme.blocks().map { block ->
                if (block.phase() == StrengthProgramme.Phase.RECOVERY_ASSESSMENT)
                    return@map block
                val chosen =
                    block
                        .workouts()
                        .groupBy { (it.date().toEpochDay() - block.start().toEpochDay()) / 7 }
                        .values
                        .mapNotNull { week ->
                            val already = week.any { it.definition().structure() != null }
                            val open =
                                week.filter { workout ->
                                    val day = workout.date()
                                    !already &&
                                        week.size > keep &&
                                        workout.id() !in inputs.protectedIds &&
                                        day.toEpochDay() >= inputs.today.toEpochDay() &&
                                        day.toEpochDay() >=
                                            programme.effectiveFrom().toEpochDay() &&
                                        workout.definition().slots().none {
                                            it.exercise().id() in goalLifts
                                        } &&
                                        day.plusDays(1) !in inputs.demandingRuns &&
                                        inputs.races.none {
                                            it.toEpochDay() - day.toEpochDay() in -7..7
                                        }
                                }
                            // The last one leaves the main strength days early in the week.
                            open
                                .maxByOrNull { it.date().toEpochDay() }
                                .also { if (it == null) kept++ }
                        }
                        .associateBy { it.id() }
                val rows =
                    block.workouts().map { workout ->
                        if (workout.id() !in chosen) workout
                        else {
                            val made =
                                conditioning(programme, workout, objective, inputs)
                            if (made == null) workout else made.also { changed++ }
                        }
                    }
                block.copy(workouts = rows)
            }
        require(changed > 0) {
            "No workout can become conditioning without moving a goal lift, a race week or a hard run. Nothing changed."
        }
        return Result(programme.copy(blocks = blocks), changed, kept)
    }

    /**
     * 0.41: the days with a way of training of their own, and the ways the athlete prefers in
     * general. A day's own choice always counts. A general preference leaves enough ordinary
     * strength days for the goal. Easier weeks and the days around a race are never changed.
     */
    @JvmStatic
    fun formats(programme: StrengthProgramme, inputs: Inputs): Result {
        val settings = programme.settings()
        val plan = plan(programme, inputs)
        if (plan.isEmpty()) return Result(programme, 0, 0)
        val goalLifts = inputs.context.goals.goals.mapNotNull { it.exerciseId }.toSet()
        var changed = 0
        var kept = 0
        val blocks =
            programme.blocks().map { block ->
                if (block.phase() == StrengthProgramme.Phase.RECOVERY_ASSESSMENT) block
                else
                    block.copy(
                        workouts =
                            block.workouts().map { workout ->
                                val format = plan[workout.date().getDayOfWeek()]
                                if (format == null || workout.definition().structure() != null)
                                    return@map workout
                                val made =
                                    if (!free(programme, workout, inputs)) null
                                    else if (format.style != null)
                                        conditioning(
                                                programme,
                                                workout,
                                                objective(settings.goal()),
                                                inputs,
                                                format.style,
                                            )
                                            .takeIf { keepsLifts(workout, block, goalLifts, plan) }
                                    else if (format == WorkoutFormat.FINISHER)
                                        withFinisher(programme, workout, inputs)
                                    else laddered(programme, workout, format, goalLifts, inputs)
                                if (made == null) kept++ else changed++
                                made ?: workout
                            }
                    )
            }
        val chosen =
            plan.entries
                .sortedBy { it.key.getValue() }
                .joinToString { (day, format) -> "${dayName(day)}: ${format.label}" }
        val notes =
            listOfNotNull(
                "Ways of training you chose. $chosen. A conditioning day keeps its exercises for about four weeks so you can see progress, then changes them.",
                if (kept == 0) null
                else
                    "$kept ${if (kept == 1) "workout stays" else "workouts stay"} ordinary strength: a race is close, a goal lift would be lost, or the format does not fit the time or equipment.",
                if (
                    settings.week()!!.formats.any { it.conditioning } &&
                        settings.days().size > plan.size
                )
                    "Some days stay strength days, because your goal needs them. Choose a format for a single day to change that."
                else null,
            )
        return Result(
            programme.copy(blocks = blocks, tradeoffs = (programme.tradeoffs() + notes).take(100)),
            changed,
            kept,
        )
    }

    /** The format of each day that has one other than ordinary sets. */
    private fun plan(
        programme: StrengthProgramme,
        inputs: Inputs,
    ): Map<DayOfWeek, WorkoutFormat> {
        val settings = programme.settings()
        val week = settings.week() ?: return emptyMap()
        val days =
            programme.workouts().map { it.date().getDayOfWeek() }.distinct().sortedBy {
                it.getValue()
            }
        val own = days.mapNotNull { day -> week.days[day]?.format?.let { day to it } }.toMap()
        val wishes = week.formats.sortedBy { it.ordinal }
        val conditioning = wishes.filter { it.conditioning }
        val strength = wishes.filterNot { it.conditioning }
        val open = days.filter { it !in own }
        // The last days of the week leave the main strength days early.
        val room =
            if (conditioning.isEmpty()) 0
            else
                minOf(
                        open.size,
                        days.size -
                            remaining(programme, inputs) -
                            own.values.count { it.conditioning },
                    )
                    .coerceAtLeast(0)
        val late = open.takeLast(room).withIndex().associate { (index, day) ->
            day to conditioning[index % conditioning.size]
        }
        val early =
            if (strength.isEmpty()) emptyMap()
            else
                open.dropLast(room).withIndex().associate { (index, day) ->
                    day to strength[index % strength.size]
                }
        return (own + late + early).filterValues { it != WorkoutFormat.SETS }
    }

    private fun dayName(day: DayOfWeek): String =
        day.name.lowercase().replaceFirstChar { it.uppercase() }

    private fun objective(goal: GymProgramme.Goal): ConditioningCoach.Objective =
        when (goal) {
            GymProgramme.Goal.STRENGTH -> ConditioningCoach.Objective.STRENGTH_AND_FITNESS
            GymProgramme.Goal.MUSCLE,
            GymProgramme.Goal.ENDURANCE -> ConditioningCoach.Objective.ENDURANCE
            GymProgramme.Goal.SUPPORT_RUNNING -> ConditioningCoach.Objective.RUNNING
            GymProgramme.Goal.SUPPORT_CLIMBING -> ConditioningCoach.Objective.CLIMBING
            GymProgramme.Goal.MOBILITY,
            GymProgramme.Goal.BALANCE -> ConditioningCoach.Objective.LOW_IMPACT
            else -> ConditioningCoach.Objective.GENERAL
        }

    private fun free(
        programme: StrengthProgramme,
        workout: StrengthProgramme.Workout,
        inputs: Inputs,
    ): Boolean {
        val day = workout.date().toEpochDay()
        return workout.id() !in inputs.protectedIds &&
            day >= inputs.today.toEpochDay() &&
            day >= programme.effectiveFrom().toEpochDay() &&
            inputs.races.none { it.toEpochDay() - day in -7..7 }
    }

    /** False when the only practice of a goal lift that week would disappear. */
    private fun keepsLifts(
        workout: StrengthProgramme.Workout,
        block: StrengthProgramme.Block,
        goalLifts: Set<String>,
        plan: Map<DayOfWeek, WorkoutFormat>,
    ): Boolean {
        val here = workout.definition().slots().map { it.exercise().id() }.filter { it in goalLifts }
        if (here.isEmpty()) return true
        fun week(date: LocalDate) = (date.toEpochDay() - block.start().toEpochDay()) / 7
        val others =
            block.workouts().filter {
                it.id() != workout.id() &&
                    week(it.date()) == week(workout.date()) &&
                    plan[it.date().getDayOfWeek()]?.conditioning != true
            }
        return here.all { lift ->
            others.any { it.definition().slots().any { slot -> slot.exercise().id() == lift } }
        }
    }

    /** Null when nothing suitable fits, so the planned strength workout stays. */
    private fun conditioning(
        programme: StrengthProgramme,
        workout: StrengthProgramme.Workout,
        objective: ConditioningCoach.Objective,
        inputs: Inputs,
        style: ConditioningCoach.Style = ConditioningCoach.Style.RECOMMENDED,
    ): StrengthProgramme.Workout? {
        val day = workout.date()
        val settings = programme.settings().on(day.getDayOfWeek())
        val week = ((day.toEpochDay() - programme.start().toEpochDay()) / 7).toInt()
        val ahead = week % KEEP_WEEKS >= KEEP_WEEKS / 2
        val suggestion =
            try {
                ConditioningCoach.suggest(
                    workout.definition().id(),
                    inputs.now,
                    request(settings, objective)
                        .copy(
                            style = style,
                            // The same exercises for about four weeks; another set each day.
                            variant =
                                week / KEEP_WEEKS +
                                    programme.settings().days().count {
                                        it.getValue() < day.getDayOfWeek().getValue()
                                    },
                            ahead = ahead,
                        ),
                    context(day, inputs),
                    inputs.excluded,
                    inputs.favourites,
                )
            } catch (nothingFits: IllegalArgumentException) {
                return null
            }
        val made = suggestion.definition()
        if (made.slots().size > MOST) return null
        return dated(
            workout,
            inputs,
            made.title(),
            made.slots(),
            made.structure(),
            (listOfNotNull(
                    if (ahead)
                        "Weeks 3 and 4 of these exercises ask one step more where there is one. If the first two weeks felt too hard, keep to those numbers."
                    else null,
                    suggestion.explanation(),
                ) + suggestion.limitations())
                .joinToString(" "),
        )
    }

    private fun request(
        settings: StrengthProgramme.Settings,
        objective: ConditioningCoach.Objective,
    ) =
        ConditioningCoach.Request(
            settings.sessionMinutes(),
            emptySet(),
            settings.experience(),
            objective,
            capabilities = settings.equipment(),
            spare = settings.spare(),
        )

    /** Today's tiredness says nothing about a workout weeks ahead. */
    private fun context(day: LocalDate, inputs: Inputs) =
        ConditioningCoach.Context(
            inputs.context.history,
            inputs.context.asOf,
            inputs.context.goals,
            spareLegs =
                if (day in inputs.demandingRuns) "A demanding run is on the same day"
                else if (day.plusDays(1) in inputs.demandingRuns)
                    "A demanding run is the next day"
                else null,
            spareGrip =
                if (day in inputs.climbs || day.plusDays(1) in inputs.climbs) "Climbing is close"
                else null,
        )

    private fun dated(
        workout: StrengthProgramme.Workout,
        inputs: Inputs,
        title: String,
        slots: List<GymWorkoutDefinition.Slot>,
        structure: WorkoutStructure?,
        notes: String?,
        minutes: Int? = null,
    ): StrengthProgramme.Workout {
        val old = workout.definition()
        val made =
            GymWorkoutDefinition(old.id(), old.revision() + 1, inputs.now, title, slots, structure)
        return StrengthProgramme.Workout(
            workout.id(),
            workout.date(),
            minutes ?: WorkoutDuration.estimatedMinutes(made),
            made,
            notes?.take(2000),
        )
    }

    /** The day's strength exercises in a little less time, then a short block to leave out or do. */
    private fun withFinisher(
        programme: StrengthProgramme,
        workout: StrengthProgramme.Workout,
        inputs: Inputs,
    ): StrengthProgramme.Workout? {
        val day = workout.date()
        val settings = programme.settings().on(day.getDayOfWeek())
        val minutes = settings.sessionMinutes()
        val seconds = if (minutes >= 45) 300 else 180
        val left = minutes - seconds / 60 - 1
        if (left < 15) return null
        val strength =
            try {
                TodayWorkout.within(
                        TodayWorkout.Result(workout.definition(), emptyList(), 0),
                        left,
                    )
                    .definition
            } catch (nothingFits: IllegalArgumentException) {
                return null
            }
        val (finisher, stations) =
            ConditioningCoach.finisher(
                request(settings, ConditioningCoach.Objective.GENERAL),
                context(day, inputs),
                strength.slots().map { it.exercise().id()!! }.toSet(),
                inputs.excluded,
                inputs.favourites,
                seconds,
            ) ?: return null
        val slots = strength.slots() + stations
        if (slots.size > MOST) return null
        val structure =
            WorkoutStructure(
                minutes * 60,
                ProgrammeTime.warmUpSeconds(left),
                0,
                listOf(
                    WorkoutBlock(
                        "strength",
                        "Strength",
                        WorkoutBlock.Kind.SETS,
                        WorkoutBlock.Purpose.STRENGTH,
                        strength.slots().map { it.id() },
                        transitionSeconds = 60,
                    ),
                    finisher,
                ),
            )
        if (WorkoutDuration.structuredSeconds(slots, structure) > minutes * 60) return null
        return dated(
            workout,
            inputs,
            workout.definition().title(),
            slots,
            structure,
            listOfNotNull(
                    workout.notes(),
                    "The finisher is optional and moderate: leave it out when you are tired.",
                )
                .joinToString(" "),
        )
    }

    /** Changing repetitions on the first big exercise that is not a goal lift. */
    private fun laddered(
        programme: StrengthProgramme,
        workout: StrengthProgramme.Workout,
        format: WorkoutFormat,
        goalLifts: Set<String>,
        inputs: Inputs,
    ): StrengthProgramme.Workout? {
        val settings = programme.settings().on(workout.date().getDayOfWeek())
        val slots = workout.definition().slots()
        val lead =
            slots.firstOrNull {
                it.exercise().id() !in goalLifts &&
                    !ProgrammeTime.accessory(it.exercise().id()!!) &&
                    it.supersetGroup() == null &&
                    it.exercise().measurement().usesLoad() &&
                    it.target()?.minimumReps() != null &&
                    it.target()!!.ladder().isEmpty()
            } ?: return null
        val down =
            when {
                settings.experience() == GymProgramme.Experience.BEGINNER -> listOf(12, 10, 8)
                settings.goal() == GymProgramme.Goal.STRENGTH -> listOf(8, 6, 4)
                else -> listOf(10, 8, 6)
            }
        val choices =
            if (format == WorkoutFormat.PYRAMID)
                listOf(down + down.dropLast(1).reversed(), listOf(down[0], down[1], down[0]))
            else listOf(down)
        for (steps in choices) {
            val target = lead.target()!!
            val next =
                slots.map {
                    if (it != lead) it
                    else
                        it.copy(
                            target =
                                GymWorkoutDefinition.Target.ladder(
                                    steps.map { reps -> GymWorkoutDefinition.LadderStep(reps) },
                                    target.effort(),
                                    target.restSeconds(),
                                )
                        )
                }
                    .toMutableList()
            fun minutes() = StrengthWorkoutBudget.workoutMinutes(next, settings.sessionMinutes())
            // The longer sets take their time from small exercises, which keep two sets.
            while (minutes() > settings.sessionMinutes()) {
                val small =
                    next.indexOfLast {
                        ProgrammeTime.accessory(it.exercise().id()!!) &&
                            (it.target()?.sets() ?: 0) > 2
                    }
                if (small < 0) break
                next[small] = next[small].copy(target = next[small].target()!!.oneSetFewer())
            }
            val out = mutableListOf<String>()
            while (minutes() > settings.sessionMinutes() && next.size > 4 && out.size < 2) {
                val last =
                    next.indexOfLast {
                        it.exercise().id() !in goalLifts &&
                            it.supersetGroup() == null &&
                            it.id() != lead.id()
                    }
                if (last < 0) break
                out += next.removeAt(last).exercise().name()!!
            }
            if (minutes() <= settings.sessionMinutes())
                return dated(
                    workout,
                    inputs,
                    workout.definition().title(),
                    next,
                    null,
                    listOfNotNull(
                            workout.notes(),
                            "${lead.exercise().name()} goes ${steps.joinToString(", ")}. Choose a weight for each step that leaves good repetitions over." +
                                if (out.isEmpty()) ""
                                else " ${out.joinToString(" and ")} made room for it.",
                        )
                        .joinToString(" "),
                    minutes(),
                )
        }
        return null
    }

    /** How long a conditioning day keeps its exercises. */
    const val KEEP_WEEKS = 4

    /** A programme workout holds at most this many exercises. */
    private const val MOST = 12
}
