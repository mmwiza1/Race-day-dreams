package org.racedaydreams.domain.strength

import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment

/**
 * 0.36: what a programme preview tells the athlete before they start it. Everything is read from
 * the dated workouts themselves, so an edited preview describes what it now holds.
 */
data class ProgrammeOverview(
    val weeks: Int,
    val sessionsPerWeek: Int,
    /** A usual week in order: the name of each session and its estimated minutes. */
    val week: List<Session>,
    val shortest: Int,
    val longest: Int,
    val requested: Int,
    /** Sessions under [SessionPlan.TARGET_PERCENT] of the requested time. */
    val shorter: Int,
    val total: Int,
    /** The exercises trained most often, most frequent first. */
    val mainExercises: List<String>,
    /** Phase names with their weeks, in order. */
    val phases: List<Pair<String, Int>>,
    /** Active goals whose own exercise is planned. */
    val goals: List<String>,
    /** The equipment these workouts really use, not everything that was ticked. */
    val equipment: List<String>,
    /** The reason most of the shorter sessions give for their length. */
    val shorterBecause: String? = null,
) {
    data class Session(val title: String, val minutes: Int)

    /** How the planned lengths compare with the time asked for. */
    fun length(): String {
        val planned = if (shortest == longest) "$shortest" else "$shortest–$longest"
        val said = "Workouts take about $planned minutes of the $requested you asked for."
        if (shorter == 0) return said
        val because = shorterBecause?.let { ", most often because $it" }.orEmpty()
        val some = if (shorter == total) "All of them are" else "$shorter of $total are"
        return "$said $some clearly shorter$because. Each workout says why."
    }

    companion object {
        /** The sentence [SessionLength.reason] writes into a session. */
        private val REASON = Regex("Estimated about \\d+ of \\d+ minutes: ([^.]+)\\.")

        fun of(programme: StrengthProgramme, goals: List<StrengthGoal>): ProgrammeOverview? {
            val workouts = programme.workouts().sortedBy { it.date().toEpochDay() }
            if (workouts.isEmpty()) return null
            val start = programme.start().toEpochDay()
            val weeks = workouts.groupBy { (it.date().toEpochDay() - start) / 7 }
            // An ordinary full week: the first with the usual number of sessions.
            val usual = weeks.values.maxOf { it.size }
            val week = weeks.toList().sortedBy { it.first }.first { it.second.size == usual }.second
            val minutes = workouts.map { it.estimatedMinutes() }
            val requested = programme.settings().sessionMinutes()
            val ids =
                workouts.flatMap { workout ->
                    workout.definition().slots().map { it.exercise() }.distinctBy { it.id() }
                }
            val counts =
                ids.groupBy { it.id() }.filterKeys(ExerciseCatalog::countsTowardsStrengthAnalytics)
            val available = programme.settings().allEquipment()
            val used =
                ids.map { it.id() }
                    .distinct()
                    .mapNotNull { ExerciseMetadataCatalog.find(it)?.equipment() }
                    .flatMap { needs ->
                        val setups = needs.alternatives()
                        val kit = needs.kit(available)
                        setups.filter { kit.containsAll(it) }.minByOrNull { it.size }
                            ?: setups.first()
                    }
                    .toSet()
            val planned = ids.map { it.id() }.toSet()
            return ProgrammeOverview(
                programme.blocks().sumOf { it.weeks() },
                usual,
                week.map { Session(it.definition().title(), it.estimatedMinutes()) },
                minutes.min(),
                minutes.max(),
                requested,
                workouts.count {
                    val asked = programme.settings().on(it.date().getDayOfWeek()).sessionMinutes()
                    it.estimatedMinutes() * 100 < asked * SessionPlan.TARGET_PERCENT
                },
                workouts.size,
                counts.entries
                    .sortedWith(compareBy({ -it.value.size }, { ids.indexOf(it.value.first()) }))
                    .take(5)
                    .map { it.value.first().name() },
                programme.blocks().map { it.name() to it.weeks() },
                goals
                    .filter { it.exerciseId in planned }
                    .mapNotNull { goal -> ids.firstOrNull { it.id() == goal.exerciseId }?.name() }
                    .distinct(),
                Equipment.entries
                    .filter { it in used }
                    .map { it.name.lowercase().replace('_', ' ') },
                workouts
                    .mapNotNull { REASON.find(it.notes().orEmpty())?.groupValues?.get(1) }
                    .groupingBy { it }
                    .eachCount()
                    .maxByOrNull { it.value }
                    ?.key
                    ?: "some weeks are planned lighter"
                        .takeIf { workouts.any { "A lighter week" in it.notes().orEmpty() } },
            )
        }
    }
}
