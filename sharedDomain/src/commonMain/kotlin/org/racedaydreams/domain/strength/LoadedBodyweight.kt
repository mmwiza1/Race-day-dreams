package org.racedaydreams.domain.strength

import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.time.*

/**
 * 0.41: when a bodyweight exercise has become easy and there is something to add, a programme plans
 * its weighted version. That is another exercise with its own history: no load is guessed and no
 * personal best moves across.
 */
internal object LoadedBodyweight {
    private class Step(val weighted: String, val repetitions: Int)

    /** The app's own rule: this many good repetitions, twice in one workout, in two workouts. */
    private val steps =
        mapOf(
            "pull-up" to Step("weighted-pull-up", 10),
            "chin-up" to Step("weighted-chin-up", 10),
            "dip" to Step("weighted-dip", 12),
            "push-up" to Step("weighted-push-up", 20),
        )
    private const val WORKOUTS = 2
    private const val SETS = 2
    private const val DAYS = 56

    /** A vest does the same job as a belt. */
    val setups: Map<String, List<Set<Equipment>>> =
        mapOf(
                "weighted-pull-up" to Equipment.PULL_UP_BAR,
                "weighted-chin-up" to Equipment.PULL_UP_BAR,
                "weighted-dip" to Equipment.PARALLEL_BARS,
            )
            .mapValues { (_, bar) -> listOf(setOf(bar, Equipment.WEIGHTED_VEST)) }

    fun earned(history: List<StrengthSession>, on: LocalDate): Map<String, String> {
        val recent =
            ConditioningAnalytics.strengthOnly(history)
                .distinctBy { it.id() }
                .filter {
                    val ago =
                        on.toEpochDay() -
                            CalendarDates.atOffset(it.startedAt(), it.offset()).toEpochDay()
                    ago in 0..DAYS
                }
        return steps
            .filter { (id, step) ->
                recent.count { session ->
                    session
                        .exercises()
                        .filter { it.exercise().id() == id }
                        .flatMap { row ->
                            row.sets().filter {
                                StrengthProgressionAdvisor.evidence(row.exercise(), it)
                            }
                        }
                        .count { it.reps() >= step.repetitions } >= SETS
                } >= WORKOUTS
            }
            .mapValues { it.value.weighted }
    }

    fun note(id: String, weighted: String): String {
        val step = steps.getValue(id)
        fun name(of: String) = ExerciseCatalog.definition(of)!!.exercise().name()
        return "You have done ${step.repetitions} or more repetitions of ${name(id)} in ${WORKOUTS} recent workouts, so ${name(weighted)} is planned. Start with a small weight. It keeps its own history and personal bests."
    }
}
