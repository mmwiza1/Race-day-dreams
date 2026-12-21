package org.racedaydreams.domain.presentation

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.WorkoutCategory
import org.racedaydreams.domain.recovery.TrainingRecovery
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.ExerciseMetadata
import org.racedaydreams.domain.strength.ExerciseMetadataCatalog
import org.racedaydreams.domain.strength.GymProgramme
import org.racedaydreams.domain.strength.MuscleRegion
import org.racedaydreams.domain.strength.ProgrammeAdaptation
import org.racedaydreams.domain.strength.StrengthAnalyticsEngine
import org.racedaydreams.domain.strength.StrengthExercise
import org.racedaydreams.domain.strength.StrengthProgramme
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.strength.TrainingClassification
import org.racedaydreams.domain.strength.TrainingExposure
import org.racedaydreams.domain.time.LocalDate

/**
 * The Strength dashboard's next action and coaching observations (0.25 Part 8F.2).
 *
 * Observations describe **recorded and planned training only**, with the same rules the coaching
 * engines use: [TrainingExposure] for substantial lower-body work, [TrainingRecovery.demanding] for
 * demanding runs, the generator's race-week window and [ProgrammeAdaptation]'s break length. They
 * never state a recovery percentage, a countdown or how recovered a person is.
 */
object StrengthCoachingNotes {
    data class NextSession(
        val id: String,
        val date: LocalDate,
        val title: String,
        /** The programme's expected minutes; null when the programme does not state them. */
        val minutes: Int?,
        val focus: String,
        val exercises: List<String>,
        val completed: Boolean,
    )

    data class Observation(val id: String, val title: String, val detail: String)

    class Notes(
        val observations: List<Observation>,
        /** A suggested emphasis for an unplanned workout, with its reason; null if none applies. */
        val suggestedFocus: String?,
        val focusReason: String?,
        /** True when too little is recorded for observations; the screen says so plainly. */
        val limited: Boolean,
    )

    const val SCOPE: String =
        "Based on the workouts and runs you have recorded or planned. These are not measurements of fatigue or recovery."

    private fun focusOf(exercises: List<StrengthExercise>, sets: List<Int>): String {
        var lower = 0
        var upper = 0
        exercises.forEachIndexed { index, exercise ->
            val stimulus =
                TrainingClassification.find(exercise.id())?.takeIf {
                    ExerciseCatalog.recognises(exercise)
                } ?: return@forEachIndexed
            val count = sets.getOrElse(index) { 1 }.coerceAtLeast(1)
            if (stimulus.lowerBody()) lower += count
            if (stimulus.direct().any { it !in TrainingClassification.LOWER_REGIONS && !core(it) })
                upper += count
        }
        return when {
            lower == 0 && upper == 0 -> "Mixed"
            lower >= upper * 2 -> "Lower body"
            upper >= lower * 2 -> "Upper body"
            else -> "Full body"
        }
    }

    private fun core(region: MuscleRegion) =
        region == MuscleRegion.RECTUS_ABDOMINIS ||
            region == MuscleRegion.OBLIQUES ||
            region == MuscleRegion.LOWER_BACK

    /** The next programme session from today, or null without a programme or remaining session. */
    @JvmStatic
    fun nextSession(
        authored: StrengthProgramme?,
        legacy: GymProgramme?,
        completed: Set<String>,
        today: LocalDate,
    ): NextSession? {
        if (authored != null) {
            val workout =
                authored
                    .workouts()
                    .filter {
                        it.date().toEpochDay() >= today.toEpochDay() && it.id() !in completed
                    }
                    .minByOrNull { it.date().toEpochDay() } ?: return null
            val slots = workout.definition().slots()
            return NextSession(
                workout.id(),
                workout.date(),
                workout.definition().title(),
                workout.estimatedMinutes(),
                focusOf(slots.map { it.exercise() }, slots.map { it.target()?.sets() ?: 1 }),
                slots.map { it.exercise().name() },
                false,
            )
        }
        if (legacy != null) {
            val session =
                legacy
                    .sessions()
                    .filter {
                        it.date().toEpochDay() >= today.toEpochDay() && it.id() !in completed
                    }
                    .minByOrNull { it.date().toEpochDay() } ?: return null
            val exercises =
                session.exercises().mapNotNull { ExerciseCatalog.definition(it.exerciseId()) }
            return NextSession(
                session.id(),
                session.date(),
                session.title(),
                // 0.28 PA26-001: the generated session's estimate, as on Home and the widget.
                session.estimatedMinutes(legacy.settings().minutes()),
                focusOf(exercises.map { it.exercise() }, session.exercises().map { it.sets() }),
                exercises.map { it.exercise().name() },
                false,
            )
        }
        return null
    }

    private val patterns =
        listOf(
            ExerciseMetadata.Role.SQUAT to "squat",
            ExerciseMetadata.Role.HINGE to "hinge",
            ExerciseMetadata.Role.HORIZONTAL_PUSH to "horizontal pushing",
            ExerciseMetadata.Role.VERTICAL_PUSH to "vertical pushing",
            ExerciseMetadata.Role.HORIZONTAL_PULL to "horizontal pulling",
            ExerciseMetadata.Role.VERTICAL_PULL to "vertical pulling",
        )

    private fun day(date: LocalDate, today: LocalDate): String =
        when (date.toEpochDay() - today.toEpochDay()) {
            0L -> "today"
            1L -> "tomorrow"
            -1L -> "yesterday"
            else -> date.getDayOfWeek().name.lowercase().replaceFirstChar { it.uppercase() }
        }

    @JvmStatic
    fun notes(
        snapshot: StrengthAnalyticsEngine.Snapshot,
        today: LocalDate,
        plannedRuns: List<PlannedWorkout>,
        hybrid: Boolean,
    ): Notes {
        val out = mutableListOf<Observation>()
        var focus: String? = null
        var reason: String? = null
        val sessions = linkedMapOf<String, StrengthSession>()
        for (fact in snapshot.facts) if (fact.strength) sessions[fact.session.id()] = fact.session
        val dated = sessions.values.map { it to snapshot.dateOf(it.id())!! }
        val last = dated.maxByOrNull { it.second.toEpochDay() }
        val sinceLast = last?.let { today.toEpochDay() - it.second.toEpochDay() }

        // A long break: the generator rebuilds after the same gap (ProgrammeAdaptation).
        if (sinceLast != null && sinceLast >= ProgrammeAdaptation.REBUILD_GAP_DAYS)
            out +=
                Observation(
                    "break",
                    "$sinceLast days since your last strength workout",
                    "After a break, start a little lighter than your last recorded loads and build back over a week or two.",
                )

        // Substantial lower-body work today or yesterday, by the shared exposure rule.
        val recentLower =
            dated
                .filter { (_, date) -> today.toEpochDay() - date.toEpochDay() in 0..1 }
                .map { (session, date) -> Triple(session, date, TrainingExposure.session(session)) }
                .filter { it.third.substantialLower() }
                .maxByOrNull { it.second.toEpochDay() }
        if (recentLower != null) {
            val names = recentLower.third.demandingExercises().take(3).joinToString(", ")
            out +=
                Observation(
                    "recent-lower",
                    "Demanding lower-body work ${day(recentLower.second, today)}",
                    "You logged substantial lower-body work" +
                        (if (names.isNotEmpty()) " ($names)" else "") +
                        ". If you train again soon, an upper-body or lighter session spreads the load.",
                )
            focus = "Upper body"
            reason = "after recent demanding lower-body work"
        }

        // Demanding runs and races in the next two days (hybrid athletes with a running plan).
        val upcoming =
            if (!hybrid) emptyList()
            else
                plannedRuns
                    .filter { it.date().toEpochDay() - today.toEpochDay() in 0..2 }
                    .sortedBy { it.date().toEpochDay() }
        val race =
            if (!hybrid) null
            else
                plannedRuns
                    .filter {
                        it.category() == WorkoutCategory.RACE &&
                            it.date().toEpochDay() - today.toEpochDay() in 0..6
                    }
                    .minByOrNull { it.date().toEpochDay() }
        if (race != null)
            out +=
                Observation(
                    "race",
                    "Race ${day(race.date(), today)}",
                    "In race week, keep strength sessions short, skip new heavy lower-body lifts and keep the last two days before the race free of hard leg work.",
                )
        val hardRun = upcoming.firstOrNull { TrainingRecovery.demanding(it) && it != race }
        if (hardRun != null && race == null) {
            out +=
                Observation(
                    "hard-run",
                    "Demanding run ${day(hardRun.date(), today)}",
                    "If you lift before it, an upper-body focus keeps your legs fresher for the run.",
                )
            focus = "Upper body"
            reason = "a demanding run is planned ${day(hardRun.date(), today)}"
        }

        // The same region trained directly in each of the last three workouts within a week.
        val lastThree =
            dated
                .sortedByDescending { it.second.toEpochDay() }
                .take(3)
                .filter { today.toEpochDay() - it.second.toEpochDay() <= 6 }
        if (lastThree.size == 3) {
            val shared =
                lastThree
                    .map { (session, _) ->
                        session
                            .exercises()
                            .filter {
                                ExerciseCatalog.recognises(it.exercise()) &&
                                    it.sets().any { set ->
                                        TrainingExposure.workingSet(it.exercise().id(), set)
                                    }
                            }
                            .flatMap {
                                TrainingClassification.find(it.exercise().id())?.direct()
                                    ?: emptySet()
                            }
                            .toSet()
                    }
                    .reduce { a, b -> a intersect b }
                    .filter { !core(it) }
            if (shared.isNotEmpty())
                out +=
                    Observation(
                        "repeated",
                        "Same muscles in each of your last 3 workouts",
                        naturalList(
                            MuscleRegion.entries.filter { it in shared }.take(3).map { it.label() }
                        ) +
                            " were trained directly every time. Varying the focus spreads the work across the week.",
                    )
        }

        // Movement patterns missing over the last two weeks, once there is enough training to say.
        val fortnight = snapshot.within(today.minusDays(13), today)
        val missing =
            if (fortnight.completedWorkouts() < 3) emptyList()
            else {
                val roles =
                    fortnight.facts
                        .filter { it.working && ExerciseCatalog.recognises(it.exercise) }
                        .mapNotNull {
                            ExerciseMetadataCatalog.find(it.exercise.id())?.primaryRole()
                        }
                        .toSet()
                patterns.filter { it.first !in roles }.map { it.second }
            }
        if (missing.isNotEmpty()) {
            out +=
                Observation(
                    "missing-pattern",
                    "No ${missing.first()} in the last 2 weeks",
                    if (missing.size > 1)
                        "Also missing: ${missing.drop(1).joinToString(", ")}. A balanced week usually includes each basic movement at least once, unless your goal says otherwise."
                    else
                        "A balanced week usually includes each basic movement at least once, unless your goal says otherwise.",
                )
            if (focus == null) {
                focus = missing.first().replaceFirstChar { it.uppercase() }
                reason = "it is missing from the last 2 weeks"
            }
        }

        val limited = snapshot.within(today.minusDays(27), today).completedWorkouts() == 0
        return Notes(out, focus, reason, limited && out.none { it.id == "break" })
    }
}

/** "Lats", "Lats and glutes", "Lats, glutes and quads": the first name keeps its capital. */
internal fun naturalList(names: List<String>): String {
    val words =
        names.mapIndexed { i, n -> if (i == 0) n else n.replaceFirstChar { it.lowercase() } }
    return if (words.size <= 1) words.joinToString()
    else words.dropLast(1).joinToString(", ") + " and " + words.last()
}
