package org.racedaydreams.domain.strength

import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment

/**
 * 0.36 (UX-05): an active goal whose exercise a plan does not train, with the reason and what could
 * change it. Worked out from the plan itself, so editing the plan or adding the exercise by hand
 * clears it. It never counts a supporting exercise as progress towards the goal.
 */
data class MissingGoal(
    val exerciseId: String,
    val name: String,
    val primary: Boolean,
    val reason: Reason,
    /** The fewest things that would make the exercise possible; only for [Reason.EQUIPMENT]. */
    val needs: Set<Equipment>,
    /** Exercises already in the plan that train the same movement or muscles. */
    val supporting: List<String>,
) {
    enum class Reason {
        EQUIPMENT,
        TURNED_OFF,
        OWN_EXERCISE,
        NO_ROOM,
        SPARED,
    }

    fun title(plan: String): String =
        if (primary) "This $plan does not train your main goal: $name"
        else "This $plan does not train one of your goals: $name"

    /** Why it is missing, then what the plan does instead. No outcome is promised. */
    fun explanation(): List<String> = buildList {
        add(
            when (reason) {
                Reason.EQUIPMENT ->
                    "It needs ${needs.joinToString(" and ") { label(it) }}, which you have not chosen."
                Reason.TURNED_OFF ->
                    "You turned this exercise off. You can turn it back on in the exercise library."
                Reason.OWN_EXERCISE ->
                    "It is your own exercise, which the app cannot plan for you. You can add it to a workout yourself."
                Reason.SPARED ->
                    "It trains a muscle you asked to spare. Change one of the two when you are ready."
                Reason.NO_ROOM ->
                    "It does not fit these sessions. More time, another session or a different focus may make room."
            }
        )
        add(
            when (supporting.size) {
                0 -> "Nothing else here trains the same movement."
                1 ->
                    "${supporting[0]} trains some of the same muscles, but does not count towards this goal."
                else ->
                    "${supporting.dropLast(1).joinToString()} and ${supporting.last()} train some of the same muscles, but do not count towards this goal."
            }
        )
    }

    companion object {
        fun label(equipment: Equipment): String {
            val name = equipment.name.lowercase().replace('_', ' ')
            return when {
                name.endsWith("s") -> name
                name[0] in "aeiou" || equipment == Equipment.EZ_BAR -> "an $name"
                else -> "a $name"
            }
        }

        /**
         * Goals with an exercise that [planned] leaves out. [names] gives the name of an athlete's
         * own exercise.
         */
        fun of(
            goals: List<StrengthGoal>,
            planned: Collection<String>,
            equipment: Set<Equipment>,
            turnedOff: Set<String>,
            names: (String) -> String? = { null },
            /** 0.41: true when the athlete spares what this exercise trains. */
            spared: (String) -> Boolean = { false },
        ): List<MissingGoal> {
            val present = planned.toSet()
            return goals
                .filter { it.exerciseId != null && it.exerciseId !in present }
                .distinctBy { it.exerciseId }
                .map { goal ->
                    val id = goal.exerciseId!!
                    val name =
                        ExerciseCatalog.definition(id)?.exercise()?.name()
                            ?: names(id)
                            ?: "Your own exercise"
                    val metadata = ExerciseMetadataCatalog.find(id)
                    val needs =
                        metadata
                            ?.equipment()
                            ?.alternatives()
                            ?.map { setup -> setup.filter { it !in equipment }.toSet() }
                            ?.minByOrNull { it.size }
                            .orEmpty()
                    MissingGoal(
                        id,
                        name,
                        goal.priority == StrengthGoal.Priority.PRIMARY,
                        when {
                            metadata == null -> Reason.OWN_EXERCISE
                            id in turnedOff -> Reason.TURNED_OFF
                            spared(id) -> Reason.SPARED
                            needs.isNotEmpty() -> Reason.EQUIPMENT
                            else -> Reason.NO_ROOM
                        },
                        needs,
                        metadata?.let { supporting(it, present) }.orEmpty(),
                    )
                }
        }

        private fun supporting(goal: ExerciseMetadata, planned: Set<String>): List<String> =
            planned
                .mapNotNull { ExerciseMetadataCatalog.find(it) }
                .filter { ExerciseCatalog.countsTowardsStrengthAnalytics(it.exerciseId()) }
                .map { it to it.primaryAreas().count { area -> area in goal.primaryAreas() } }
                .filter { (_, shared) -> shared > 0 }
                .sortedWith(
                    compareByDescending<Pair<ExerciseMetadata, Int>> {
                            it.first.primaryRole() == goal.primaryRole()
                        }
                        .thenByDescending { it.second }
                        .thenBy { it.first.exerciseId() }
                )
                .take(3)
                .map { ExerciseCatalog.definition(it.first.exerciseId())!!.exercise().name() }
    }
}
