package org.racedaydreams.coach.application

import org.racedaydreams.coach.CoachUiState
import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.TrainingPlan
import org.racedaydreams.domain.coaching.*
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.diagnostics.Diagnostics
import org.racedaydreams.domain.recovery.RecoveryProgrammeProposal
import org.racedaydreams.domain.strength.StrengthProgramme
import org.racedaydreams.domain.strength.StrengthProgrammingRepository
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.domain.wellbeing.*
import org.racedaydreams.domain.wellbeing.AcceptedAdjustment.Option
import org.racedaydreams.domain.wellbeing.AcceptedAdjustment.Status
import org.racedaydreams.domain.wellbeing.AcceptedAdjustment.Target
import org.racedaydreams.storage.SqliteCoachingContext
import org.racedaydreams.storage.SqliteSeason

/**
 * Keeps changes accepted after a check-in when the training around them changes. Running commands
 * call it inside their own transaction, so a plan is never saved without them. [repair] covers
 * every other route, and work interrupted between two saves, before a screen is refreshed.
 */
class CheckInCarryOver(
    private val season: SqliteSeason,
    private val coaching: CoachingRepository,
    private val programming: StrengthProgrammingRepository,
    private val context: SqliteCoachingContext,
    private val now: () -> Instant,
    private val today: () -> LocalDate,
    private val newId: () -> String,
) {
    private fun runs(done: Set<String>) =
        season.adjustments().filter {
            it.target == Target.RUN && it.isCurrent(today()) && it.targetId !in done
        }

    /**
     * The current plan with the runner's original sessions back in place, for a change that is
     * worked out from the plan itself. Save the result and call [reapply] in one transaction.
     */
    fun originals(current: PlanVersion, done: Set<String>): TrainingPlan {
        val workouts = current.plan().workouts().toMutableList()
        for (choice in runs(done).filter { it.isActive(today()) }) {
            val original = original(choice) ?: continue
            val at = workouts.indexOfFirst { it.id() == original.id() }
            if (at >= 0) workouts[at] = original
            else if (choice.option == Option.REST && workouts.none { it.date() == original.date() })
                workouts += original
        }
        return current.plan().with(workouts)
    }

    private fun original(choice: AcceptedAdjustment): PlannedWorkout? =
        coaching
            .versions()
            .firstOrNull { it.id() == choice.originalVersionId }
            ?.plan()
            ?.workouts()
            ?.firstOrNull { it.id() == choice.targetId }

    /**
     * Compares accepted changes with the plan just saved and puts them back on top of it as one
     * more version, so undo returns the session of the new plan. [before] is the plan the runner
     * saw until now, when all of it was made again. Returns the choices saved again.
     */
    fun reapply(done: Set<String>, before: TrainingPlan? = null): List<AcceptedAdjustment> {
        val saved = coaching.current() ?: return emptyList()
        val choices = runs(done)
        if (choices.isEmpty()) return emptyList()
        val changed = mutableListOf<AcceptedAdjustment>()
        val sessions = saved.plan().workouts().associateBy { it.id() }.toMutableMap()
        val rested = mutableListOf<PlannedWorkout>()
        fun apply(session: PlannedWorkout, option: Option) {
            val result = CheckInGuidance.apply(session, option)
            if (result == null) {
                sessions.remove(session.id())
                rested += session
            } else sessions[session.id()] = result
        }
        for (choice in choices) {
            val workouts = saved.plan().workouts()
            // A session the runner moved keeps its identity; a rebuilt plan is matched by day.
            val planned =
                workouts.firstOrNull { before == null && it.id() == choice.targetId }
                    ?: workouts.firstOrNull { it.date() == choice.targetDate }
            if (planned != null && planned.id() in done) continue
            when (
                val outcome =
                    AdjustmentReview.run(choice, original(choice), planned, before != null)
            ) {
                AdjustmentReview.Outcome.Keep -> Unit
                is AdjustmentReview.Outcome.Rest -> {
                    val next =
                        choice.copy(
                            targetDate = planned?.date() ?: choice.targetDate,
                            status = outcome.status,
                        )
                    if (next != choice) changed += next
                }
                is AdjustmentReview.Outcome.Apply -> {
                    apply(outcome.session, outcome.option)
                    changed +=
                        choice.copy(
                            targetId = outcome.session.id(),
                            targetDate = outcome.session.date(),
                            option = outcome.option,
                            originalVersionId = saved.id(),
                            status = outcome.status,
                        )
                }
            }
        }
        if (before != null) changed += added(saved, before, choices, done, ::apply)
        if (changed.isEmpty()) return changed
        val workouts = sessions.values.toList()
        if (workouts.toSet() != saved.plan().workouts().toSet())
            coaching.saveCurrent(
                PlanVersion(
                    newId(),
                    saved.planId(),
                    saved.version() + 1,
                    now(),
                    "Kept the changes the runner chose",
                    saved.goalSnapshot(),
                    saved.evidenceSnapshot(),
                    saved.plan().with(workouts),
                )
            )
        rested.forEach {
            context.saveSessionDecision(
                WorkoutDecision(
                    newId(),
                    it.id(),
                    saved.id(),
                    it.date(),
                    null,
                    WorkoutDecision.Kind.SKIPPED,
                    now(),
                )
            )
        }
        changed.forEach(season::saveAdjustment)
        return changed
    }

    /** The runner planned another run on a day they had left free: that day is theirs again. */
    fun release(date: LocalDate, workoutId: String) =
        runs(emptySet())
            .filter {
                it.targetDate == date && it.targetId != workoutId && it.option == Option.REST
            }
            .forEach { season.saveAdjustment(it.copy(reversed = true)) }

    /** Harder sessions the new plan put inside the easier days, eased and shown with an undo. */
    private fun added(
        saved: PlanVersion,
        before: TrainingPlan,
        choices: List<AcceptedAdjustment>,
        done: Set<String>,
        apply: (PlannedWorkout, Option) -> Unit,
    ): List<AcceptedAdjustment> {
        val checkIns = season.checkIns()
        // A note about one clash eases that session only; a check-in is about the person.
        val easier = choices.filter { it.checkInId != null }
        val until =
            AdjustmentReview.easierUntil(
                easier,
                CheckInGuidance.current(checkIns, today()),
                today(),
            ) ?: return emptyList()
        // Includes choices the runner has undone: that day is theirs again.
        val decided =
            season.adjustments().filter { it.target == Target.RUN }.map { it.targetDate }.toSet()
        val source = easier.maxBy { it.acceptedAt }
        val feeling = checkIns.first { it.id == source.checkInId }.feeling
        return saved.plan().workouts().mapNotNull { session ->
            val date = session.date()
            if (
                date in decided ||
                    session.id() in done ||
                    date.toEpochDay() !in today().toEpochDay()..until.toEpochDay()
            )
                return@mapNotNull null
            val option =
                AdjustmentReview.added(
                    before.workouts().firstOrNull { it.date() == date },
                    session,
                    feeling,
                ) ?: return@mapNotNull null
            apply(session, option)
            AcceptedAdjustment(
                newId(),
                source.checkInId,
                now(),
                Target.RUN,
                session.id(),
                date,
                option,
                saved.id(),
                status = Status.ADDED,
            )
        }
    }

    /** Before a refresh: true when something was put right and the snapshot must be read again. */
    fun repair(state: CoachUiState): Boolean {
        val open = state.adjustments.filter { it.isCurrent(today()) }
        if (open.isEmpty()) return false
        var changed = 0
        try {
            coaching.transaction(
                object : CoachingTransaction {
                    override fun run() {
                        changed = reapply(doneRuns(state)).size
                        for (choice in open) changed +=
                            when (choice.target) {
                                Target.RUN -> 0
                                Target.STRENGTH -> strength(choice, state)
                                Target.CLIMB -> climb(choice, state)
                            }
                    }
                }
            )
        } catch (failure: IllegalArgumentException) {
            // The plan and the choice both stay as saved; the screen still opens.
            record(DiagnosticOutcome.FAILED, 0)
            return false
        }
        if (changed > 0) record(DiagnosticOutcome.COMPLETED, changed)
        return changed > 0
    }

    private fun record(outcome: DiagnosticOutcome, changed: Int) =
        Diagnostics.record(
            DiagnosticSubsystem.COACHING,
            "check_in_change",
            outcome,
            stage = "carried_over",
            context = mapOf("changed" to changed),
        )

    private fun climb(choice: AcceptedAdjustment, state: CoachUiState): Int {
        val climb = state.plannedClimbs.firstOrNull { it.id == choice.targetId }
        val next =
            when {
                climb == null -> choice.copy(status = Status.NOT_PLANNED)
                climb.date != choice.targetDate -> choice.copy(targetDate = climb.date)
                else -> choice
            }
        return save(choice, next)
    }

    private fun save(choice: AcceptedAdjustment, next: AcceptedAdjustment): Int {
        if (next == choice) return 0
        season.saveAdjustment(next)
        return 1
    }

    private class Planned(val id: String, val date: LocalDate)

    private fun strength(choice: AcceptedAdjustment, state: CoachUiState): Int {
        val programme = state.gymProgramme
        val sessions = programme?.workouts()?.map { Planned(it.id(), it.date()) } ?: emptyList()
        val planned =
            sessions.firstOrNull {
                it.id == choice.targetId && it.date.toEpochDay() >= today().toEpochDay()
            }
                ?: sessions.firstOrNull { it.date == choice.targetDate }
                ?: return save(choice, choice.copy(status = Status.NOT_PLANNED))
        val found =
            choice.copy(
                targetId = planned.id,
                targetDate = planned.date,
                status =
                    if (planned.id != choice.targetId || choice.status.dormant) Status.REAPPLIED
                    else choice.status,
            )
        if (choice.option != Option.FEWER_SETS || programme == null)
        // Without an authored programme fewer sets is only a reminder.
        return save(
                choice,
                if (choice.option == Option.FEWER_SETS)
                    found.copy(option = Option.LIGHTER, originalVersionId = null)
                else found,
            )
        val workout = programme.workouts().first { it.id() == planned.id }
        val accepted = accepted(choice)
        if (accepted != null && !choice.status.dormant && sets(accepted) == sets(workout))
            return save(choice, found)
        if (accepted != null && noHarder(workout, accepted))
            return save(choice, found.copy(status = Status.ALREADY_EASIER))
        val reference = programming.currentReference() ?: return 0
        if (reference.owner() != StrengthProgrammingRepository.Owner.AUTHORED) return 0
        val review = programming.reviewRevision(reference)
        // A session already started or finished is the athlete's own record now.
        if (planned.id in review.completedWorkoutIds()) return 0
        if (!RecoveryProgrammeProposal.canReduce(workout.definition()))
            return save(choice, found.copy(status = Status.ALREADY_EASIER))
        programming.activate(
            RecoveryProgrammeProposal.fewerSets(
                    review.programme(),
                    planned.id,
                    today(),
                    now(),
                    review.completedWorkoutIds(),
                )
                .proposed(),
            reference,
            newId(),
            emptyList(),
        )
        return save(
            choice,
            found.copy(originalVersionId = reference.key(), status = Status.REAPPLIED),
        )
    }

    /** The session as the runner's choice left it: the revision right after the original's. */
    private fun accepted(choice: AcceptedAdjustment): StrengthProgramme.Workout? {
        val key = choice.originalVersionId ?: return null
        val revision = key.substringAfterLast(":v").toIntOrNull() ?: return null
        return programming
            .programme(key.substringBeforeLast(":v"), revision + 1)
            ?.workouts()
            ?.firstOrNull { it.id() == choice.targetId }
    }

    private fun sets(workout: StrengthProgramme.Workout) =
        workout.definition().slots().map { it.exercise().id() to (it.target()?.sets() ?: 0) }

    private fun noHarder(now: StrengthProgramme.Workout, accepted: StrengthProgramme.Workout) =
        sets(now).map { it.first } == sets(accepted).map { it.first } &&
            sets(now).zip(sets(accepted)).all { (a, b) -> a.second <= b.second }

    companion object {
        internal fun doneRuns(state: CoachUiState): Set<String> =
            (state.activities.mapNotNull { it.plannedWorkoutId() } +
                    state.runResponses.mapNotNull { it.plannedWorkoutId() })
                .toSet()
    }
}

private fun TrainingPlan.with(workouts: List<PlannedWorkout>) =
    TrainingPlan(
        id(),
        startDate(),
        endDate(),
        phases(),
        workouts.sortedBy { it.date().toEpochDay() },
    )
