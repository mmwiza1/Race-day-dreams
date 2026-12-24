package org.racedaydreams.domain.strength

import org.racedaydreams.domain.strength.ExerciseMetadata.BodyArea
import org.racedaydreams.domain.time.*

/**
 * 0.33: where active goals compete with each other, with races or with climbing. It explains the
 * trade-off and what the app does about it; it never changes a goal.
 */
object StrengthGoalConflicts {
    data class Conflict(val goalIds: Set<String>, val summary: String, val effect: String)

    fun find(
        goals: StrengthGoals,
        sessionsPerWeek: Int,
        today: LocalDate,
        races: List<LocalDate> = emptyList(),
        climbsPerWeek: Int = 0,
        runningFirst: Boolean = false,
    ): List<Conflict> = buildList {
        val active = goals.active
        val targets = active.filter { it.exerciseId != null }
        val room = sessionsPerWeek * StrengthGoalPolicy.MAX_TARGETS
        if (targets.size > room)
            add(
                Conflict(
                    targets.map { it.id }.toSet(),
                    "${targets.size} goal exercises do not fit $sessionsPerWeek ${if (sessionsPerWeek == 1) "session" else "sessions"} a week.",
                    "Your main goal is planned first. Pause a goal, or add a session.",
                )
            )
        for (i in targets.indices) for (j in i + 1 until targets.size) {
            val shared = areas(targets[i]) intersect areas(targets[j])
            if (shared.isEmpty() || !demanding(targets[i]) || !demanding(targets[j])) continue
            add(
                Conflict(
                    setOf(targets[i].id, targets[j].id),
                    if (targets[i].exerciseId == targets[j].exerciseId)
                        "Two goals use ${name(targets[i])}."
                    else
                        "${name(targets[i])} and ${name(targets[j])} both work your ${shared.sorted().joinToString(" and ") { it.label().lowercase() }}.",
                    "They share your recovery, so the main goal gets more practice and the other gets less.",
                )
            )
        }
        val maintaining = active.firstOrNull { it.kind == StrengthGoalKind.MAINTENANCE }
        if (maintaining != null && targets.isNotEmpty())
            add(
                Conflict(
                    targets.map { it.id }.toSet() + maintaining.id,
                    "Keeping your strength and building it ask for different amounts of work.",
                    if (goals.primary?.id == maintaining.id)
                        "The plan keeps sets low, so the other goals may move slowly."
                    else "The plan builds towards your main goal and keeps the rest steady.",
                )
            )
        val lower = targets.filter { StrengthGoalPolicy.lowerBody(it.exerciseId!!) }
        if (lower.isNotEmpty()) {
            val near =
                races
                    .filter {
                        it.toEpochDay() - today.toEpochDay() in 0..RACE_DAYS ||
                            lower.any { goal ->
                                goal.targetDate?.let { date ->
                                    kotlin.math.abs(date.toEpochDay() - it.toEpochDay()) <= 14
                                } == true
                            }
                    }
                    .sortedBy { it.toEpochDay() }
            if (near.isNotEmpty())
                add(
                    Conflict(
                        lower.map { it.id }.toSet(),
                        if (near.size == 1)
                            "A race on ${plainDate(near[0])} is close to your leg strength work or its date."
                        else "${near.size} races are close to your leg strength work or its date.",
                        "Leg work is reduced around races, so expect to hold your strength then, not to build it.",
                    )
                )
            else if (runningFirst)
                add(
                    Conflict(
                        lower.map { it.id }.toSet(),
                        "You put running first, and leg strength needs the same legs.",
                        "Leg sets stay low and away from hard runs, so this goal may take longer.",
                    )
                )
        }
        val pulling = targets.filter { areas(it).any { area -> area in pullingAreas } }
        if (pulling.isNotEmpty() && climbsPerWeek > 0)
            add(
                Conflict(
                    pulling.map { it.id }.toSet(),
                    "Climbing also trains pulling and grip.",
                    "Hard climbing close to a pulling session counts as pulling work, so that session may be made easier.",
                )
            )
    }

    private fun areas(goal: StrengthGoal): Set<BodyArea> =
        ExerciseMetadataCatalog.find(goal.exerciseId)?.primaryAreas()?.toSet() ?: emptySet()

    private fun demanding(goal: StrengthGoal) = !ProgrammeTime.accessory(goal.exerciseId!!)

    private fun name(goal: StrengthGoal) =
        ExerciseCatalog.definition(goal.exerciseId)?.exercise()?.name() ?: "Your exercise"

    private val pullingAreas =
        setOf(BodyArea.LATS, BodyArea.UPPER_BACK, BodyArea.BICEPS, BodyArea.FOREARMS)
    private const val RACE_DAYS = 28L
}
