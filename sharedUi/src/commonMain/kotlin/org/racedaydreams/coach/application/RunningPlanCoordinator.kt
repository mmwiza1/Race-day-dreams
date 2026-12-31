package org.racedaydreams.coach.application

import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.UserProfile
import org.racedaydreams.domain.activity.ActivityRepository
import org.racedaydreams.domain.coaching.AdjustmentProposal
import org.racedaydreams.domain.coaching.CoachingRepository
import org.racedaydreams.domain.coaching.CoachingTransaction
import org.racedaydreams.domain.coaching.OriginalTrainingPlanGenerator
import org.racedaydreams.domain.coaching.PlanPreservation
import org.racedaydreams.domain.coaching.PlanRequest
import org.racedaydreams.domain.coaching.PlanVersion
import org.racedaydreams.domain.coaching.PostRaceRecovery
import org.racedaydreams.domain.coaching.RaceSeasonPlanner
import org.racedaydreams.domain.coaching.RunFollowThrough
import org.racedaydreams.domain.coaching.WeeklyCoaching
import org.racedaydreams.domain.coaching.WorkoutDecision
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.diagnostics.Diagnostics
import org.racedaydreams.domain.presentation.PlanSchedule
import org.racedaydreams.domain.race.SeasonRace
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.domain.wellbeing.AcceptedAdjustment
import org.racedaydreams.storage.SqliteAthleteProfile
import org.racedaydreams.storage.SqliteCoachingContext
import org.racedaydreams.storage.SqliteRunningSupportArchives
import org.racedaydreams.storage.SqliteSeason

/** Version-preserving running programme commands and explicit athlete decisions. */
class RunningPlanCoordinator(
    private val release: SqliteRunningSupportArchives,
    private val operations: CoachOperationRunner,
    private val activities: ActivityRepository,
    private val profiles: SqliteAthleteProfile,
    private val coaching: CoachingRepository,
    private val development: SqliteCoachingContext,
    private val now: () -> Instant,
    private val today: () -> LocalDate,
    private val newId: () -> String,
    private val formatScheduleDate: (LocalDate) -> String,
    private val races: SqliteSeason,
    private val carryOver: CheckInCarryOver,
) {
    private fun save(version: PlanVersion, before: org.racedaydreams.domain.TrainingPlan?) {
        val done =
            coaching.responses().mapNotNull { it.plannedWorkoutId() }.toSet() +
                activities.activities().mapNotNull { it.plannedWorkoutId() }
        coaching.transaction(
            object : CoachingTransaction {
                override fun run() {
                    coaching.saveCurrent(version)
                    kept =
                        carryOver.reapply(done, before).count {
                            it.status != AcceptedAdjustment.Status.AS_CHOSEN
                        }
                }
            }
        )
    }

    /** Accepted check-in changes that needed attention in the last save. */
    private var kept = 0

    /** Says what happened to accepted changes; nothing is said when there were none. */
    private fun announceKept(message: String?) {
        if (kept > 0)
            operations.update {
                it.copy(
                    message =
                        listOfNotNull(
                                message,
                                "See how your check-in changes fit the new plan on Home.",
                            )
                            .joinToString(" ")
                )
            }
        else if (message != null) operations.update { it.copy(message = message) }
    }

    /**
     * UX26-003: the race-readiness check for a goal that is not saved yet. It builds the same
     * candidate programme as [generatePlan] and discards it; nothing is stored or activated. Null
     * means there is no race to assess.
     */
    suspend fun previewFeasibility(
        profile: org.racedaydreams.domain.UserProfile
    ): org.racedaydreams.domain.coaching.PlanFeasibility.Assessment? =
        kotlinx.coroutines.withContext(applicationIoDispatcher()) {
            val baseline = operations.current.baseline
            org.racedaydreams.domain.coaching.PlanFeasibility.assess(
                OriginalTrainingPlanGenerator()
                    .generate(
                        request(
                            profile,
                            baseline,
                            PostRaceRecovery.recent(races.season(), coaching.versions(), today()),
                        )
                    ),
                profile.raceGoal(),
                profile.preferences(),
                baseline,
            )
        }

    /** The one set of generator inputs, so a preview and the created programme cannot differ. */
    private fun request(
        profile: org.racedaydreams.domain.UserProfile,
        baseline: org.racedaydreams.domain.baseline.RunnerBaseline,
        recentRace: org.racedaydreams.domain.coaching.PostRaceRecovery.CompletedRace?,
    ): PlanRequest {
        val schedule = release.schedule()
        val recorded = activities.activities()
        val asked =
            PlanSchedule.of(
                    coaching.versions(),
                    emptyList(),
                    recorded.mapNotNull { it.plannedWorkoutId() }.toSet(),
                )
                .workouts
        return PlanRequest(
            profile,
            baseline,
            today(),
            schedule?.unavailable ?: emptySet(),
            coaching.strength(),
            schedule?.maximumMinutes,
            schedule?.distribution ?: "BALANCED",
            PlanRequest.recentLongestKm(recorded, today()),
            recentRace,
            followThrough = RunFollowThrough.of(asked, recorded, races.checkIns(), today()),
        )
    }

    fun generatePlan() =
        operations.submit(onSuccess = { announceKept(null) }) {
            kept = 0
            val saved =
                profiles.load()
                    ?: throw IllegalArgumentException("Save your goal and availability first.")
            // 0.30: the programme covers every race ahead and builds first towards this one.
            val season = races.season()
            val profile =
                RaceSeasonPlanner.focus(season, today())?.let {
                    UserProfile(it.goal, saved.preferences(), saved.performanceEligible())
                } ?: saved
            val baseline = operations.current.baseline
            val schedule = release.schedule()
            val unavailable = schedule?.unavailable ?: emptySet()
            // PA26-025: a race the runner just completed is recovered from first.
            val recentRace = PostRaceRecovery.recent(season, coaching.versions(), today())
            val candidate =
                org.racedaydreams.domain.diagnostics.Diagnostics.measure(
                    org.racedaydreams.domain.diagnostics.DiagnosticSubsystem.COACHING,
                    "running_plan_generation",
                    trigger = "user",
                    context =
                        mapOf(
                            "unavailableDays" to unavailable.size,
                            "maximumMinutesSet" to (schedule?.maximumMinutes != null),
                            "distribution" to (schedule?.distribution ?: "BALANCED"),
                            "hasRaceGoal" to (profile.raceGoal() != null),
                            // 0.27: the regeneration decision, without dates or race names.
                            "postRaceRecovery" to (recentRace?.distance?.name ?: "none"),
                            // 0.30: counts only.
                            "racesAhead" to season.ahead(today()).size,
                            "raceConflicts" to RaceSeasonPlanner.conflicts(season, today()).size,
                        ),
                ) {
                    RaceSeasonPlanner.build(request(profile, baseline, recentRace), season).plan
                }
            val versions = coaching.versions()
            val responses = coaching.responses().associateBy { it.activityId() }
            val oldCurrent = coaching.current()
            val completed =
                responses.values
                    .mapNotNull { response ->
                        versions
                            .firstOrNull { it.id() == response.planVersionId() }
                            ?.plan()
                            ?.workouts()
                            ?.firstOrNull { it.id() == response.plannedWorkoutId() }
                    }
                    .associateBy { it.id() }
                    .toMutableMap()
            // Legacy links without a version retain the current prescription rather than guessing
            // an older one. Restored response links also remain protected while HC awaits
            // re-import.
            activities.activities().forEach { actual ->
                if (responses[actual.id()] == null)
                    oldCurrent
                        ?.plan()
                        ?.workouts()
                        ?.firstOrNull { it.id() == actual.plannedWorkoutId() }
                        ?.let { if (!completed.containsKey(it.id())) completed[it.id()] = it }
            }
            val generated = PlanPreservation.retainCompleted(candidate, completed)
            val evidence =
                "Baseline window ${baseline.windowStart()} to ${baseline.windowEnd()}; confidence ${baseline.confidence()}; " +
                    "weekly km ${baseline.weeklyDistanceKm() ?: "unknown"}; longest km ${baseline.longestRunKm() ?: "unknown"}; " +
                    "consistent weeks ${baseline.consistentWeeks() ?: "unknown"}; sources ${baseline.provenance()}. " +
                    "History, manual inputs and assessment evidence remain distinct. No race prediction is inferred. Schedule preferences: ${schedule?.let{"${it.maximumMinutes} minute usual budget; ${it.distribution.lowercase().replace('_',' ')}; one-off unavailable dates: ${unavailable.sortedBy{ it.toEpochDay() }.joinToString{d->formatScheduleDate(d)}}"}?:"defaults"}."
            save(
                PlanVersion(
                    newId(),
                    generated.id(),
                    (coaching
                        .versions()
                        .filter { it.planId() == generated.id() }
                        .maxOfOrNull { it.version() } ?: 0) + 1,
                    now(),
                    if (coaching.current() == null) "Runner requested initial programme"
                    else "Runner explicitly requested remaining programme rebuild",
                    profile,
                    evidence,
                    generated,
                ),
                oldCurrent?.plan(),
            )
        }

    /**
     * 0.30: adds or changes one race. The programme is not touched: the season screen then offers
     * [updateForRaces], so the runner decides when training changes.
     */
    fun saveRace(race: SeasonRace, onSaved: () -> Unit = {}, onFailure: (String) -> Unit = {}) =
        operations.submit(onSuccess = onSaved, onFailure = onFailure) {
            races.saveRace(race, today())
        }

    fun removeRace(id: String, onRemoved: () -> Unit = {}) =
        operations.submit("Race removed. Your other races are unchanged.", onRemoved) {
            races.deleteRace(id, today())
        }

    fun newRaceId(): String = newId()

    /** Fits smaller races into the current programme; other changes need [generatePlan]. */
    fun updateForRaces() =
        operations.submit(onSuccess = { announceKept("Your programme now includes your races.") }) {
            kept = 0
            val current = coaching.current() ?: throw IllegalArgumentException("No current plan.")
            val done =
                coaching.responses().mapNotNull { it.plannedWorkoutId() }.toSet() +
                    activities.activities().mapNotNull { it.plannedWorkoutId() }
            val finishedToday =
                current.plan().workouts().any { it.date() == today() && it.id() in done }
            // Worked out from the runner's own sessions; accepted changes go back on top.
            val base = current.withPlan(carryOver.originals(current, done))
            val update =
                Diagnostics.measure(
                    DiagnosticSubsystem.COACHING,
                    "race_season_update",
                    trigger = "user",
                    context = mapOf("racesAhead" to races.season().ahead(today()).size),
                ) {
                    RaceSeasonPlanner.update(
                        base,
                        races.season(),
                        today(),
                        if (finishedToday) today().plusDays(1) else today(),
                    )
                }
            require(update !is RaceSeasonPlanner.Update.Rebuild) {
                "One of your main races has changed. Rebuild the programme to include it."
            }
            if (update is RaceSeasonPlanner.Update.Adjust)
                save(
                    PlanVersion(
                        newId(),
                        current.planId(),
                        current.version() + 1,
                        now(),
                        "Runner updated the programme for their races",
                        current.goalSnapshot(),
                        current.evidenceSnapshot(),
                        update.plan,
                    ),
                    current.plan(),
                )
        }

    fun decide(proposal: AdjustmentProposal, optionId: String) =
        operations.submit("Your decision is saved. Other workouts and your goal are unchanged.") {
            val completed = activities.activities().mapNotNull { it.plannedWorkoutId() }.toSet()
            require(
                !activities.activities().any { it.plannedWorkoutId() == proposal.workoutId() }
            ) {
                "This workout has already been completed; refresh the plan."
            }
            coaching.decide(proposal, optionId, completed)
        }

    fun weeklyDecision(choice: String) =
        operations.submit {
            val review =
                operations.current.weeklyReview
                    ?: throw IllegalArgumentException("No review available.")
            development.decide(
                review,
                choice,
                coaching,
                coaching.responses().mapNotNull { it.plannedWorkoutId() }.toSet(),
            )
        }

    fun reportInterruption(from: LocalDate, returned: LocalDate, reason: String) =
        operations.submit {
            require(returned.toEpochDay() <= today().toEpochDay()) {
                "Return date cannot be in the future."
            }
            development.saveInterruption(WeeklyCoaching.Interruption(from, returned, reason))
        }

    fun chooseEasy(workoutId: String, reason: String) =
        operations.submit(
            "Your selected easy alternative was saved. Other sessions are unchanged."
        ) {
            val current = coaching.current() ?: error("No current plan")
            val original = current.plan().workouts().first { it.id() == workoutId }
            require(original.date().toEpochDay() >= today().toEpochDay()) {
                "Only current or future sessions can be changed."
            }
            require(
                coaching.responses().none { it.plannedWorkoutId() == workoutId } &&
                    activities.activitySummaries().none { it.plannedWorkoutId() == workoutId }
            ) {
                "Completed sessions cannot be changed."
            }
            val easy =
                org.racedaydreams.domain.health.RecoveryCoaching.easyAlternative(original, reason)
            val p = current.plan()
            val updated =
                org.racedaydreams.domain.TrainingPlan(
                    p.id(),
                    p.startDate(),
                    p.endDate(),
                    p.phases(),
                    p.workouts().map { if (it.id() == workoutId) easy else it },
                )
            coaching.saveCurrent(
                PlanVersion(
                    newId(),
                    current.planId(),
                    current.version() + 1,
                    now(),
                    "Runner chose easy: $reason",
                    current.goalSnapshot(),
                    current.evidenceSnapshot(),
                    updated,
                )
            )
        }

    fun changeWorkout(
        workoutId: String,
        movedTo: LocalDate? = null,
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = {},
    ) =
        operations.submit(onSuccess = onSuccess, onFailure = onFailure) {
            val current = coaching.current() ?: throw IllegalArgumentException("No current plan.")
            val workout =
                current.plan().workouts().firstOrNull { it.id() == workoutId }
                    ?: throw IllegalArgumentException("Workout not found.")
            require(workout.category() != org.racedaydreams.domain.WorkoutCategory.RACE) {
                "Change your race date in Your races."
            }
            require(
                coaching.responses().none { it.plannedWorkoutId() == workoutId } &&
                    activities.activities().none { it.plannedWorkoutId() == workoutId }
            ) {
                "Completed sessions cannot be changed."
            }
            if (movedTo != null) {
                require(
                    movedTo.toEpochDay() >= today().toEpochDay() &&
                        movedTo.toEpochDay() <= current.plan().endDate().toEpochDay()
                ) {
                    "Choose a current or future date within this programme. A one-off move does not change recurring days."
                }
                require(
                    current.plan().workouts().none { it.id() != workoutId && it.date() == movedTo }
                ) {
                    "A run is already planned on that date."
                }
                val monday = movedTo.minusDays((movedTo.getDayOfWeek().getValue() - 1).toLong())
                require(
                    current.plan().workouts().count {
                        it.id() != workoutId &&
                            it.date().toEpochDay() >= monday.toEpochDay() &&
                            it.date().toEpochDay() < monday.plusWeeks(1).toEpochDay()
                    } < current.goalSnapshot().preferences().runsPerWeek()
                ) {
                    "This move would exceed your maximum runs/week."
                }
            }
            val shown = current.plan().workouts().map { it.id() }.toSet()
            val workouts =
                carryOver
                    .originals(current, emptySet())
                    .workouts()
                    // A run moved onto a day left free after a check-in takes that day.
                    .filter { it.id() == workoutId || it.id() in shown || it.date() != movedTo }
                    .mapNotNull { w ->
                        if (w.id() != workoutId) w
                        else if (movedTo == null) null
                        else
                            PlannedWorkout(
                                w.id(),
                                movedTo,
                                w.category(),
                                w.distanceKm(),
                                w.duration(),
                                w.segments(),
                                "Moved by the runner. " + w.note(),
                            )
                    }
                    .sortedBy { it.date().toEpochDay() }
            val next =
                PlanVersion(
                    newId(),
                    current.planId(),
                    current.version() + 1,
                    now(),
                    if (movedTo == null) "Runner skipped a session" else "Runner moved a session",
                    current.goalSnapshot(),
                    current.evidenceSnapshot(),
                    org.racedaydreams.domain.TrainingPlan(
                        current.planId(),
                        current.plan().startDate(),
                        current.plan().endDate(),
                        current.plan().phases(),
                        workouts,
                    ),
                )
            coaching.transaction(
                object : CoachingTransaction {
                    override fun run() {
                        if (movedTo != null) carryOver.release(movedTo, workoutId)
                        coaching.saveCurrent(next)
                        carryOver.reapply(emptySet())
                        development.saveSessionDecision(
                            WorkoutDecision(
                                newId(),
                                workoutId,
                                current.id(),
                                workout.date(),
                                movedTo,
                                if (movedTo == null) WorkoutDecision.Kind.SKIPPED
                                else WorkoutDecision.Kind.MOVED,
                                now(),
                            )
                        )
                    }
                }
            )
        }
}

private fun PlanVersion.withPlan(plan: org.racedaydreams.domain.TrainingPlan) =
    PlanVersion(
        id(),
        planId(),
        version(),
        createdAt(),
        reason(),
        goalSnapshot(),
        evidenceSnapshot(),
        plan,
    )
