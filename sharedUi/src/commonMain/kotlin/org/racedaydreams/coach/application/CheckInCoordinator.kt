package org.racedaydreams.coach.application

import org.racedaydreams.coach.CoachUiState
import org.racedaydreams.coach.NoteActions
import org.racedaydreams.coach.coachingNotes
import org.racedaydreams.coach.hybridAdvice
import org.racedaydreams.coach.notesBasis
import org.racedaydreams.coach.trainingSessions
import org.racedaydreams.domain.TrainingPlan
import org.racedaydreams.domain.climbing.PlannedClimb
import org.racedaydreams.domain.coaching.*
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.diagnostics.Diagnostics
import org.racedaydreams.domain.recovery.HybridCoordination
import org.racedaydreams.domain.recovery.HybridCoordination.Session
import org.racedaydreams.domain.recovery.HybridCoordination.Sport
import org.racedaydreams.domain.recovery.NoteLifecycle
import org.racedaydreams.domain.recovery.RecoveryProgrammeProposal
import org.racedaydreams.domain.settings.SettingsRepository
import org.racedaydreams.domain.strength.StrengthProgrammeEditor
import org.racedaydreams.domain.strength.StrengthProgrammingRepository
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.domain.wellbeing.*
import org.racedaydreams.domain.wellbeing.AcceptedAdjustment.Option
import org.racedaydreams.domain.wellbeing.AcceptedAdjustment.Target
import org.racedaydreams.storage.SqliteCoachingContext
import org.racedaydreams.storage.SqliteSeason

/**
 * UX26-031: how the runner feels, and the changes they choose after it. An answer alone changes
 * nothing. An accepted change rewrites only that one future session, as a new saved version, so the
 * original can be put back until the session is done or its day has passed.
 */
class CheckInCoordinator(
    private val operations: CoachOperationRunner,
    private val season: SqliteSeason,
    private val coaching: CoachingRepository,
    private val programming: StrengthProgrammingRepository,
    private val context: SqliteCoachingContext,
    private val settings: SettingsRepository,
    private val now: () -> Instant,
    private val today: () -> LocalDate,
    private val newId: () -> String,
) : NoteActions {
    fun checkIn(feeling: Feeling, factors: Set<FeelingFactor>, onSaved: () -> Unit = {}) =
        operations.submit(onSuccess = onSaved) {
            season.saveCheckIn(
                CheckIn(
                    newId(),
                    now(),
                    today(),
                    feeling,
                    if (feeling == Feeling.GOOD) emptySet() else factors,
                )
            )
            // The answer itself is health information, so only the event is recorded.
            Diagnostics.record(
                DiagnosticSubsystem.COACHING,
                "check_in",
                DiagnosticOutcome.COMPLETED,
                stage = "saved",
                context = mapOf("hybridNotes" to operations.current.hybridAdvice(today()).size),
            )
        }

    fun accept(sessionId: String, option: Option) =
        operations.submit("Changed. You can undo this until the session.") {
            val checkIn =
                requireNotNull(CheckInGuidance.current(season.checkIns(), today())) {
                    "Check in again first: your last answer has expired."
                }
            apply(sessionId, option, checkIn.id, null)
        }

    /** 0.37: a change offered by a note about how the sessions of the week fit together. */
    override fun acceptAdvice(sessionId: String, option: Option) =
        operations.submit("Changed. You can undo this until the session.") {
            val note =
                requireNotNull(
                    operations.current.hybridAdvice(today()).firstOrNull { advice ->
                        advice.choices.any { it.session.id == sessionId && it.option == option }
                    }
                ) {
                    "Your training has changed. Look at it again first."
                }
            apply(sessionId, option, null, note.kind)
        }

    private fun apply(
        sessionId: String,
        option: Option,
        checkInId: String?,
        advice: HybridCoordination.Kind?,
    ) {
        val state = operations.current
        val session =
            requireNotNull(
                state.trainingSessions(today()).firstOrNull { it.id == sessionId && !it.done }
            ) {
                "This session has changed. Look at it again first."
            }
        require(season.adjustments().none { it.targetId == sessionId && it.isActive(today()) }) {
            "You have already changed this session. Undo that first."
        }
        measured("accept", option) {
            coaching.transaction(
                object : CoachingTransaction {
                    override fun run() {
                        // A choice waiting for this day is replaced by the new one.
                        season
                            .adjustments()
                            .filter {
                                it.target == session.target() &&
                                    it.targetDate == session.date &&
                                    it.isCurrent(today())
                            }
                            .forEach { season.saveAdjustment(it.copy(reversed = true)) }
                        season.saveAdjustment(
                            AcceptedAdjustment(
                                newId(),
                                checkInId,
                                now(),
                                session.target(),
                                session.id,
                                session.date,
                                option,
                                change(session, option, advice != null),
                                advice = advice,
                            )
                        )
                    }
                }
            )
        }
    }

    /** Applies the change and names the version that holds the original. */
    private fun change(session: Session, option: Option, note: Boolean): String? =
        when (session.sport) {
            Sport.RUN -> changeRun(session, option, note)
            Sport.STRENGTH ->
                if (option == Option.FEWER_SETS)
                    revise { programme, protected ->
                        RecoveryProgrammeProposal.fewerSets(
                            programme,
                            session.id,
                            today(),
                            now(),
                            protected,
                        )
                    }
                else null
            Sport.CLIMB -> {
                if (option == Option.REST)
                    climb(session.id)?.let {
                        season.saveClimb(it.copy(state = PlannedClimb.State.CANCELLED))
                    }
                null
            }
        }

    private fun climb(id: String) = season.climbs().firstOrNull { it.id == id }

    private fun changeRun(session: Session, option: Option, note: Boolean): String {
        val current = requireNotNull(coaching.current()) { "No current plan." }
        val original = current.plan().workouts().first { it.id() == session.id }
        requireOpen(original.id())
        val changed = CheckInGuidance.apply(original, option)
        saveRuns(
            current,
            current.plan().workouts().mapNotNull { if (it.id() == original.id()) changed else it },
            "Runner chose \"${option.label}\" after a ${if (note) "note about the week" else "check-in"}",
        )
        if (changed == null) decide(original.id(), current.id(), original.date(), null)
        return current.id()
    }

    private fun requireOpen(workoutId: String) =
        require(
            coaching.responses().none { it.plannedWorkoutId() == workoutId } &&
                operations.current.activities.none { it.plannedWorkoutId() == workoutId }
        ) {
            "Completed sessions cannot be changed."
        }

    private fun decide(workoutId: String, version: String, date: LocalDate, movedTo: LocalDate?) =
        context.saveSessionDecision(
            WorkoutDecision(
                newId(),
                workoutId,
                version,
                date,
                movedTo,
                if (movedTo == null) WorkoutDecision.Kind.SKIPPED else WorkoutDecision.Kind.MOVED,
                now(),
            )
        )

    private fun saveRuns(
        current: PlanVersion,
        workouts: List<org.racedaydreams.domain.PlannedWorkout>,
        reason: String,
    ) {
        val plan = current.plan()
        coaching.saveCurrent(
            PlanVersion(
                newId(),
                current.planId(),
                current.version() + 1,
                now(),
                reason,
                current.goalSnapshot(),
                current.evidenceSnapshot(),
                TrainingPlan(
                    plan.id(),
                    plan.startDate(),
                    plan.endDate(),
                    plan.phases(),
                    workouts.sortedBy { it.date().toEpochDay() },
                ),
            )
        )
    }

    /** Saves a forward revision of the strength programme; returns the revision before it. */
    private fun revise(
        proposal:
            (
                org.racedaydreams.domain.strength.StrengthProgramme, Set<String>,
            ) -> StrengthProgrammeEditor.Proposal
    ): String {
        val reference = programming.currentReference()
        require(
            reference != null && reference.owner() == StrengthProgrammingRepository.Owner.AUTHORED
        ) {
            "This programme cannot be changed here."
        }
        val review = programming.reviewRevision(reference)
        programming.activate(
            proposal(review.programme(), review.completedWorkoutIds()).proposed(),
            reference,
            newId(),
            emptyList(),
        )
        return reference.key()
    }

    fun undo(adjustmentId: String) =
        operations.submit("Your original session is back.") {
            val saved =
                requireNotNull(season.adjustments().firstOrNull { it.id == adjustmentId }) {
                    "This change is no longer saved."
                }
            require(saved.isActive(today())) { "This change can no longer be undone." }
            measured("undo", saved.option) {
                coaching.transaction(
                    object : CoachingTransaction {
                        override fun run() {
                            restore(saved)
                            season.saveAdjustment(saved.copy(reversed = true))
                        }
                    }
                )
            }
        }

    private fun restore(saved: AcceptedAdjustment) {
        when (saved.target) {
            Target.RUN -> restoreRun(saved)
            Target.STRENGTH ->
                if (saved.option == Option.FEWER_SETS) {
                    val key = requireNotNull(saved.originalVersionId)
                    val original =
                        programming
                            .programme(
                                key.substringBeforeLast(":v"),
                                key.substringAfterLast(":v").toInt(),
                            )
                            ?.workouts()
                            ?.firstOrNull { it.id() == saved.targetId }
                    requireNotNull(original) { "The original session is no longer saved." }
                    revise { programme, protected ->
                        RecoveryProgrammeProposal.restore(
                            programme,
                            original,
                            today(),
                            now(),
                            protected,
                        )
                    }
                }
            Target.CLIMB ->
                if (saved.option == Option.REST)
                    climb(saved.targetId)
                        ?.takeIf { it.state == PlannedClimb.State.CANCELLED }
                        ?.let { season.saveClimb(it.copy(state = PlannedClimb.State.PLANNED)) }
        }
    }

    private fun restoreRun(saved: AcceptedAdjustment) {
        val current = requireNotNull(coaching.current()) { "No current plan." }
        val original =
            coaching
                .versions()
                .firstOrNull { it.id() == saved.originalVersionId }
                ?.plan()
                ?.workouts()
                ?.firstOrNull { it.id() == saved.targetId }
        requireNotNull(original) { "The original session is no longer saved." }
        requireOpen(original.id())
        val others = current.plan().workouts().filter { it.id() != original.id() }
        val shown = current.plan().workouts().firstOrNull { it.id() == original.id() }
        require(
            if (saved.option == Option.REST)
                shown == null && others.none { it.date() == original.date() }
            else shown == CheckInGuidance.apply(original, saved.option)
        ) {
            "Your programme has changed since, so there is nothing to undo."
        }
        saveRuns(current, others + original, "Runner undid a change they had chosen")
        // A later decision that keeps the original day replaces the earlier "skipped" one.
        if (saved.option == Option.REST)
            decide(original.id(), current.id(), original.date(), original.date())
    }

    /** Remembers "keep as planned", so the same note is not shown again. */
    override fun keepAsPlanned(key: String) =
        operations.submit {
            val kept =
                settings.getSetting(KEPT_NOTES)?.split('\n')?.filter { it.isNotEmpty() }.orEmpty()
            settings.putSetting(KEPT_NOTES, (kept - key + key).takeLast(20).joinToString("\n"))
            val state = operations.current
            // A tired day's prompt is answered here too, but it is not one of these notes.
            if (state.coachingNotes(today()).any { it.advice.key == key })
                saveSeen(
                    NoteLifecycle.keep(key, state.seenNotes, state.notesBasis(today()), today())
                )
            Diagnostics.record(
                DiagnosticSubsystem.COACHING,
                "hybrid_advice",
                DiagnosticOutcome.COMPLETED,
                stage = "kept",
                context = mapOf("kind" to key.substringBefore(':')),
            )
        }

    /** "Not now": the note waits quietly; nothing is decided. */
    override fun notNow(key: String) = remember {
        NoteLifecycle.later(key, it.seenNotes, it.notesBasis(today()), today())
    }

    /** Home was shown with its notes. Nothing is read again and nothing else changes. */
    override fun notesSeen() = remember {
        NoteLifecycle.seen(it.coachingNotes(today()), it.seenNotes, it.notesBasis(today()), today())
    }

    /** Takes back "Keep as planned", so the note is asked again. */
    fun askAgain(key: String) =
        operations.submit {
            val kept = settings.getSetting(KEPT_NOTES)?.split('\n').orEmpty()
            settings.putSetting(KEPT_NOTES, (kept - key).joinToString("\n"))
            saveSeen(NoteLifecycle.reopen(key, operations.current.seenNotes))
        }

    private fun saveSeen(records: List<NoteLifecycle.Record>) =
        settings.putSetting(SEEN_NOTES, NoteLifecycle.encode(records))

    private fun remember(change: (CoachUiState) -> List<NoteLifecycle.Record>) {
        val records = change(operations.current)
        if (records != operations.current.seenNotes)
            operations.saveQuietly({ it.copy(seenNotes = records) }) { saveSeen(records) }
    }

    private fun <T> measured(action: String, option: Option, work: () -> T): T =
        Diagnostics.measure(
            DiagnosticSubsystem.COACHING,
            "check_in_change",
            trigger = "user",
            context = mapOf("action" to action, "option" to option.name),
        ) {
            work()
        }

    companion object {
        const val KEPT_NOTES = "coaching.kept.notes"
        const val SEEN_NOTES = "coaching.seen.notes"
    }
}

private fun Session.target(): Target =
    when (sport) {
        Sport.RUN -> Target.RUN
        Sport.STRENGTH -> Target.STRENGTH
        Sport.CLIMB -> Target.CLIMB
    }
