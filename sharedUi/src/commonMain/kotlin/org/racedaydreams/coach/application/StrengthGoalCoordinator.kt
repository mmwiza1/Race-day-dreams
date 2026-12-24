package org.racedaydreams.coach.application

import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.diagnostics.Diagnostics
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.storage.SqliteStrengthGoals

/**
 * 0.33: what the athlete does to their strength goals, on both platforms. Every change starts from
 * the goal as it is stored, never from what a screen last showed, and none touches a workout or a
 * programme.
 */
class StrengthGoalCoordinator(
    private val operations: CoachOperationRunner,
    private val store: SqliteStrengthGoals,
    private val now: () -> Instant,
    private val offsetAt: (Instant) -> ZoneOffset,
    private val newId: () -> String,
) {
    /** What a new or edited goal contains; the target decides the rest. */
    data class Entry(
        val kind: StrengthGoalKind,
        val target: StrengthGoalTarget,
        val priority: StrengthGoal.Priority,
        val targetDate: LocalDate? = null,
        val sessionsPerWeek: Int? = null,
        val note: String = "",
    )

    /** Saves a new goal, the edited [id], or a new goal in place of [replaces]. */
    fun save(
        entry: Entry,
        id: String? = null,
        replaces: String? = null,
        onSaved: () -> Unit = {},
        onFailure: (String) -> Unit = {},
    ) =
        operations.submit("Goal saved.", onSaved, onFailure) {
            val at = now()
            (entry.target as? StrengthGoalTarget.Performance)?.let { target ->
                val exercise =
                    operations.current.exercises.firstOrNull { it.id() == target.exerciseId }
                        ?: ExerciseCatalog.definition(target.exerciseId)?.exercise()
                StrengthGoal.incompatibility(target, exercise)?.let {
                    throw IllegalArgumentException(it)
                }
            }
            if (id != null) {
                val stored = find(id)
                require(stored.kind == entry.kind) { "Replace this goal to change its type." }
                store.save(
                    stored.edited(
                        at,
                        entry.target,
                        entry.targetDate,
                        entry.sessionsPerWeek,
                        entry.note,
                    ),
                    at,
                )
                if (stored.priority != entry.priority) store.prioritise(id, entry.priority, at)
            } else {
                val goal =
                    StrengthGoal(
                        newId(),
                        entry.kind,
                        entry.target,
                        entry.priority,
                        at,
                        offsetAt(at),
                        entry.targetDate,
                        sessionsPerWeek = entry.sessionsPerWeek,
                        note = entry.note,
                    )
                if (replaces != null) store.replaceGoal(replaces, goal, at)
                else store.save(goal, at)
            }
            record(if (id != null) "edited" else if (replaces != null) "replaced" else "created")
        }

    fun pause(id: String) = change(id, "Goal paused.", "paused") { paused(it) }

    fun resume(id: String) = change(id, "Goal resumed.", "resumed") { resumed(it) }

    fun archive(id: String) = change(id, "Goal archived.", "archived") { archived(it) }

    /** The recorded set is linked when there is one; otherwise the athlete simply calls it done. */
    fun complete(id: String) =
        change(id, "Goal completed.", "completed") {
            completed(
                it,
                StrengthGoalEvidence.achievement(this, operations.current.strengthSessions, it),
            )
        }

    fun makeMain(id: String) =
        operations.submit("This is now your main goal.") {
            store.prioritise(id, StrengthGoal.Priority.PRIMARY, now())
            record("prioritised")
        }

    /** Only after the athlete confirms. Workouts stay. */
    fun delete(id: String, onDeleted: () -> Unit = {}) =
        operations.submit("Goal deleted. Your workouts stay.", onDeleted) {
            store.delete(id)
            record("deleted")
        }

    private fun change(
        id: String,
        message: String,
        stage: String,
        apply: StrengthGoal.(Instant) -> StrengthGoal,
    ) =
        operations.submit(message) {
            val at = now()
            store.save(find(id).apply(at), at)
            record(stage)
        }

    private fun find(id: String) = requireNotNull(store.goals().find(id)) { "Goal not found." }

    /** Counts only: no exercise, weight, date or note leaves the goal itself. */
    private fun record(stage: String) =
        Diagnostics.record(
            DiagnosticSubsystem.STRENGTH,
            "strength_goal",
            DiagnosticOutcome.COMPLETED,
            stage = stage,
            context = mapOf("activeGoals" to store.goals().active.size),
        )
}
