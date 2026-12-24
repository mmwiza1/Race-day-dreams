package org.racedaydreams.storage

import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.Instant

/**
 * Strength goals (schema 23), shared by Android and iOS. Goals never change a workout, programme or
 * record, and removing a workout never removes a goal.
 */
class SqliteStrengthGoals(private val database: SqlDatabase) {
    fun goals(): StrengthGoals =
        StrengthGoals(
            database.query("SELECT payload FROM strength_goals ORDER BY id").map {
                StrengthGoalArchiveJson.goal(GymStoredJson.read(it[0].sqlText()))
            }
        )

    /** Saves one goal with the changes it causes to the others, or changes nothing. */
    fun save(goal: StrengthGoal, at: Instant): StrengthGoals =
        database.transaction { goals().with(goal, at).also { replace(it) } }

    fun prioritise(id: String, priority: StrengthGoal.Priority, at: Instant): StrengthGoals =
        database.transaction { goals().prioritised(id, priority, at).also { replace(it) } }

    /** Archives [old] and saves [next] in its place, together. */
    fun replaceGoal(old: String, next: StrengthGoal, at: Instant): StrengthGoals =
        database.transaction {
            val before = requireNotNull(goals().find(old)) { "Goal not found." }
            goals().with(before.archived(at, replaced = true), at).with(next, at).also {
                replace(it)
            }
        }

    /** Only after the athlete confirms; archiving is the normal way to put a goal away. */
    fun delete(id: String) =
        database.execute("DELETE FROM strength_goals WHERE id=?", listOf(SqlValue.Text(id)))

    fun replaceFromBackup(goals: StrengthGoals) = database.transaction { replace(goals) }

    private fun replace(goals: StrengthGoals) {
        database.execute("DELETE FROM strength_goals")
        for (goal in goals.all) database.execute(
            "INSERT INTO strength_goals(id,status,payload) VALUES(?,?,?)",
            listOf(
                SqlValue.Text(goal.id),
                SqlValue.Text(goal.status.name),
                SqlValue.Text(GymStoredJson.write(StrengthGoalArchiveJson.goal(goal))),
            ),
        )
    }
}
