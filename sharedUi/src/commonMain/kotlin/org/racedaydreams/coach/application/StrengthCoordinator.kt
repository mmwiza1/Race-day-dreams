package org.racedaydreams.coach.application

import org.racedaydreams.domain.coaching.CoachingRepository
import org.racedaydreams.domain.coaching.CoachingTransaction
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.ExerciseExclusionRepository
import org.racedaydreams.domain.strength.HistoricalStrengthRecord
import org.racedaydreams.domain.strength.OwnExerciseNames
import org.racedaydreams.domain.strength.StrengthExercise
import org.racedaydreams.domain.strength.StrengthProgrammeEditor
import org.racedaydreams.domain.strength.StrengthProgrammingRepository
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.domain.workouts.ImportedWorkouts
import org.racedaydreams.storage.SqliteCoachingContext
import org.racedaydreams.storage.SqliteStrengthChoices

/** Recorded strength workouts, exercise choices and changes to single planned sessions. */
class StrengthCoordinator(
    private val programming: StrengthProgrammingRepository,
    private val choices: SqliteStrengthChoices,
    private val exclusions: ExerciseExclusionRepository,
    private val operations: CoachOperationRunner,
    private val coaching: CoachingRepository,
    private val development: SqliteCoachingContext,
    private val now: () -> Instant,
    private val today: () -> LocalDate,
    private val newId: () -> String,
) {
    /** 0.36: one planned session changes; everything else in the programme stays. */
    sealed interface SessionChange {
        data class Move(val to: LocalDate) : SessionChange

        data object FewerSets : SessionChange

        data object Skip : SessionChange
    }

    /**
     * Saves [change] as a new programme revision. The earlier revision stays readable, and a
     * recorded or started session is refused.
     */
    fun changeSession(
        workoutId: String,
        change: SessionChange,
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = {},
    ) =
        operations.submit(
            when (change) {
                is SessionChange.Move -> "Session moved. The rest of your programme is unchanged."
                SessionChange.FewerSets -> "This session now has one set fewer of each exercise."
                SessionChange.Skip -> "Session skipped. The rest of your programme is unchanged."
            },
            onSuccess,
            onFailure,
        ) {
            val reference = programming.currentReference()
            require(reference?.owner() == StrengthProgrammingRepository.Owner.AUTHORED) {
                "You have no strength programme to change."
            }
            val review = programming.reviewRevision(reference)
            val programme = review.programme()
            val done = review.completedWorkoutIds()
            val proposal =
                when (change) {
                    is SessionChange.Move ->
                        StrengthProgrammeEditor.move(
                            programme,
                            workoutId,
                            change.to,
                            today(),
                            now(),
                            done,
                        )
                    SessionChange.FewerSets ->
                        StrengthProgrammeEditor.fewerSets(
                            programme,
                            workoutId,
                            today(),
                            now(),
                            done,
                        )
                    SessionChange.Skip ->
                        StrengthProgrammeEditor.skip(programme, workoutId, today(), now(), done)
                }
            programming.activate(proposal.proposed(), reference, newId(), emptyList())
        }

    fun exerciseExclusion(
        id: String,
        reason: org.racedaydreams.domain.strength.ExerciseExclusionRepository.Reason?,
    ) =
        operations.submit(
            "Exercise preference saved. Existing targets, history and PBs are unchanged."
        ) {
            require(coaching.exercises().any { it.id() == id }) {
                "Exercise is no longer available."
            }
            if (reason == null) exclusions.restoreExercise(id)
            else
                exclusions.exclude(
                    org.racedaydreams.domain.strength.ExerciseExclusionRepository.Exclusion(
                        id,
                        reason,
                        now(),
                    )
                )
        }

    fun exerciseChoice(id: String, favourite: Boolean, archived: Boolean) =
        operations.submit { choices.save(SqliteStrengthChoices.Choice(id, favourite, archived)) }

    /** 0.41: gives an exercise one more name of the athlete's own to be found by. */
    fun addExerciseName(id: String, name: String) =
        operations.submit {
            val own = choices.names()
            val exercises = coaching.exercises()
            val exercise =
                requireNotNull(exercises.firstOrNull { it.id() == id }) {
                    "Exercise is no longer available."
                }
            OwnExerciseNames.problem(exercises, exercise, name, own)?.let {
                throw IllegalArgumentException(it)
            }
            choices.saveNames(id, OwnExerciseNames.tidy(own[id].orEmpty() + name))
        }

    fun removeExerciseName(id: String, name: String) =
        operations.submit { choices.saveNames(id, choices.names()[id].orEmpty() - name) }

    fun acknowledgePb(id: String) = operations.submit { choices.acknowledge(id) }

    fun saveStrength(
        session: StrengthSession,
        onSuccess: () -> Unit = {},
        plannedDate: LocalDate? = null,
    ) =
        operations.submit(
            "Strength workout saved. Your PBs come from your saved sets.",
            onSuccess,
        ) {
            coaching.transaction(
                object : CoachingTransaction {
                    override fun run() {
                        coaching.saveStrength(session)
                        if (plannedDate != null && session.id() !in development.strengthLinks()) {
                            val reference =
                                programming.currentReference()?.takeIf {
                                    it.owner() == StrengthProgrammingRepository.Owner.AUTHORED
                                }
                            val planned =
                                reference
                                    ?.let { programming.programme(it.id(), it.revision()) }
                                    ?.workouts()
                                    ?.firstOrNull { it.date() == plannedDate }
                            if (reference != null && planned != null)
                                development.linkGym(
                                    session.id(),
                                    plannedDate,
                                    reference.key(),
                                    planned.id(),
                                )
                            else development.linkStrength(session.id(), plannedDate)
                        }
                    }
                }
            )
        }

    fun deleteStrength(id: String, onSuccess: () -> Unit = {}) =
        operations.submit(
            if (ImportedWorkouts.owns(id)) "Exercise details removed. The workout itself stays."
            else "Strength workout removed; PB history has been recalculated.",
            onSuccess,
        ) {
            coaching.transaction(
                object : CoachingTransaction {
                    override fun run() {
                        coaching.deleteStrength(id)
                        // 0.42: the workout from the health app is still there, and still planned.
                        if (!ImportedWorkouts.owns(id)) development.deleteStrengthLink(id)
                    }
                }
            )
        }

    /**
     * 0.42: the athlete says which planned session an imported workout was, or that it was none.
     */
    fun linkImported(id: String, workoutId: String?) =
        operations.submit(
            if (workoutId == null) "No longer linked to your programme."
            else "Linked. The planned exercises are not marked as done."
        ) {
            coaching.transaction(
                object : CoachingTransaction {
                    override fun run() {
                        require(ImportedWorkouts.owns(id))
                        development.deleteStrengthLink(id)
                        if (workoutId == null) return
                        val reference = requireNotNull(programming.currentReference())
                        val planned =
                            programming
                                .programme(reference.id(), reference.revision())
                                ?.workouts()
                                ?.firstOrNull { it.id() == workoutId }
                        requireNotNull(planned) { "This planned session changed. Choose again." }
                        development.linkGym(id, planned.date(), reference.key(), planned.id())
                    }
                }
            )
        }

    fun saveExercise(exercise: StrengthExercise) =
        operations.submit("Exercise saved. Workouts you already recorded are unchanged.") {
            coaching.saveExercise(exercise)
        }

    fun saveHistorical(record: HistoricalStrengthRecord, done: () -> Unit = {}) =
        operations.submit(onSuccess = done) {
            val date = record.date()
            require(date == null || date.toEpochDay() <= today().toEpochDay()) {
                "A historical PB cannot be in the future."
            }
            require(
                ExerciseCatalog.countsTowardsStrengthAnalytics(record.exercise().id()) ||
                    development.historical().any {
                        it.id() == record.id() && it.exercise().id() == record.exercise().id()
                    }
            ) {
                "Log this exercise as a workout. It does not create strength PBs."
            }
            development.saveHistorical(record)
        }

    fun deleteHistorical(id: String) = operations.submit { development.deleteHistorical(id) }
}
