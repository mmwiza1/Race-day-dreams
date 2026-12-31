package org.racedaydreams.coach

import org.racedaydreams.domain.activity.ActivityDates
import org.racedaydreams.domain.climbing.PlannedClimb
import org.racedaydreams.domain.recovery.HybridCoordination
import org.racedaydreams.domain.recovery.HybridCoordination.Session
import org.racedaydreams.domain.recovery.NoteLifecycle
import org.racedaydreams.domain.recovery.RecoveryProgrammeProposal
import org.racedaydreams.domain.time.DayOfWeek
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.domain.wellbeing.AcceptedAdjustment
import org.racedaydreams.domain.wellbeing.CheckInGuidance
import org.racedaydreams.domain.wellbeing.Feeling

/** Every session from a week ago to two weeks ahead, whatever the sport (0.30, 0.37). */
internal fun CoachUiState.trainingSessions(today: LocalDate): List<Session> {
    fun near(date: LocalDate) =
        date.toEpochDay() - today.toEpochDay() in
            -HybridCoordination.DAYS_BACK..HybridCoordination.DAYS_AHEAD
    val doneRuns =
        (activities.mapNotNull { it.plannedWorkoutId() } +
                runResponses.mapNotNull { it.plannedWorkoutId() })
            .toSet()
    val rested = restedSessions(today)
    fun ahead(date: LocalDate) = near(date) && date.toEpochDay() >= today.toEpochDay()
    return buildList {
        currentPlan?.plan()?.workouts().orEmpty().forEach {
            if (ahead(it.date()) && it.id() !in doneRuns) add(HybridCoordination.run(it))
        }
        activities.forEach {
            val date = ActivityDates.localDate(it)
            if (near(date) && date.toEpochDay() <= today.toEpochDay())
                add(HybridCoordination.run(it, date))
        }
        val doneStrength = programmeSchedule(this@trainingSessions)?.second.orEmpty() + rested
        gymProgramme?.workouts()?.forEach {
            if (ahead(it.date()) && it.id() !in doneStrength) add(HybridCoordination.strength(it))
        }
        strengthSessions.forEach {
            val session = HybridCoordination.strength(it, imports[it.id()])
            if (near(session.date)) add(session)
        }
        climbingSessions.forEach { if (near(it.date())) add(HybridCoordination.climb(it)) }
        plannedClimbs.forEach {
            if (it.state == PlannedClimb.State.PLANNED && ahead(it.date))
                add(HybridCoordination.climb(it))
        }
    }
}

/** Notes about sessions that sit badly together, without those kept as planned. */
internal fun CoachUiState.hybridAdvice(today: LocalDate): List<HybridCoordination.Advice> =
    coachingNotes(today).filter { it.standing != NoteLifecycle.Standing.KEPT }.map { it.advice }

/** The same notes with how each is to be presented today: in full, quietly or kept. */
internal fun CoachUiState.coachingNotes(today: LocalDate): List<NoteLifecycle.Shown> =
    NoteLifecycle.standings(notesNow(today), seenNotes, keptNotes, notesBasis(today), today)

internal fun CoachUiState.notesBasis(today: LocalDate): Set<String> =
    NoteLifecycle.basis(season, checkIns, today)

private fun CoachUiState.notesNow(today: LocalDate): List<HybridCoordination.Advice> {
    // An answered clash is settled, and one rest day accepted is enough for its week.
    val eased = activeAdjustments(today).map { it.targetId }.toSet()
    val restChosen =
        adjustments.any {
            it.advice == HybridCoordination.Kind.NO_REST_DAY &&
                !it.reversed &&
                it.option == AcceptedAdjustment.Option.REST &&
                today.toEpochDay() - it.targetDate.toEpochDay() < HybridCoordination.HORIZON_DAYS
        }
    val reducible =
        gymProgramme
            ?.workouts()
            .orEmpty()
            .filter { RecoveryProgrammeProposal.canReduce(it.definition()) }
            .map { it.id() }
            .toSet()
    return HybridCoordination.review(trainingSessions(today), season, today)
        .filter { note ->
            note.sessions.none { it.id in eased } &&
                !(restChosen && note.kind == HybridCoordination.Kind.NO_REST_DAY) &&
                (note.date.toEpochDay() - today.toEpochDay() < HybridCoordination.HOME_DAYS ||
                    note.kind == HybridCoordination.Kind.NO_REST_DAY)
        }
        .map { note ->
            note.copy(
                choices =
                    note.choices.filter {
                        it.option != AcceptedAdjustment.Option.FEWER_SETS ||
                            it.session.id in reducible
                    }
            )
        }
}

internal fun CoachUiState.activeAdjustments(today: LocalDate): List<AcceptedAdjustment> =
    adjustments.filter { it.isActive(today) }

/** The sessions the athlete chose to leave out and rest from. */
internal fun CoachUiState.restedSessions(today: LocalDate): Set<String> =
    activeAdjustments(today)
        .filter { it.option == AcceptedAdjustment.Option.REST }
        .map { it.targetId }
        .toSet()

/** Accepted changes to show, including those the programme no longer needs, with the reason. */
internal fun CoachUiState.currentAdjustments(today: LocalDate): List<AcceptedAdjustment> =
    adjustments.filter { it.isCurrent(today) }

/** What the runner may choose now, limited to what this device can really change. */
internal fun CoachUiState.checkInGuidance(today: LocalDate): CheckInGuidance.Guidance? {
    val current = CheckInGuidance.current(checkIns, today) ?: return null
    val changed = activeAdjustments(today).map { it.targetId }.toSet()
    val guidance =
        CheckInGuidance.review(
            current,
            trainingSessions(today),
            today,
            recoverySignals?.askHowTheyFeel == true,
        )
    return guidance.copy(proposals = guidance.proposals.filter { it.session.id !in changed })
}

/**
 * 0.32: worth asking how the runner feels, because lasting readings agree and something demanding
 * is planned. Silent once they have answered or chosen to keep the plan, for three days, whatever
 * the readings.
 */
internal fun CoachUiState.signalPrompt(today: LocalDate): SignalPrompt? {
    val insight = recoverySignals?.takeIf { it.askHowTheyFeel } ?: return null
    if (CheckInGuidance.current(checkIns, today) != null || insight.kept(keptNotes, today))
        return null
    val changed = activeAdjustments(today).map { it.targetId }.toSet()
    val preview =
        CheckInGuidance.preview(trainingSessions(today), today).filter { it.session.id !in changed }
    return if (preview.isEmpty()) null else SignalPrompt(insight, preview)
}

internal data class SignalPrompt(
    val insight: org.racedaydreams.domain.recovery.RecoverySignals.Insight,
    val preview: List<CheckInGuidance.Proposal>,
)

/**
 * The weekly review looks back at a whole week, so it says when a more recent check-in matters
 * more.
 */
fun CoachUiState.recentCheckInNote(today: LocalDate): String? =
    CheckInGuidance.current(checkIns, today)
        ?.takeIf { it.feeling != Feeling.GOOD && it.feeling != Feeling.MILD }
        ?.let {
            "You checked in recently and did not feel ready to train as usual. Follow that advice first. This review only covers last week."
        }

/**
 * UX26-004: a day the runner chose for strength during setup, with no strength programme behind it
 * yet. It is an intention, not a workout, and never a rest day. Past days show nothing.
 */
fun CoachUiState.intendedStrengthDay(date: LocalDate, today: LocalDate): Boolean {
    if (date.toEpochDay() < today.toEpochDay()) return false
    val end = gymProgramme?.end()
    if (end != null && date.toEpochDay() <= end.toEpochDay()) return false
    if (date.getDayOfWeek() !in strengthDays()) return false
    return strengthPlannedDates.values.none { it == date } &&
        strengthSessions.none { HybridCoordination.strength(it).date == date }
}

internal fun CoachUiState.strengthDays(): Set<DayOfWeek> =
    profile?.preferences()?.gymDays().orEmpty()

internal const val INTENDED_STRENGTH = "Strength day · no programme yet"
