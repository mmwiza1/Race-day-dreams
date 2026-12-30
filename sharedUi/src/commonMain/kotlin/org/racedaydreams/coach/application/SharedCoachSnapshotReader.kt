package org.racedaydreams.coach.application

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import org.racedaydreams.coach.CoachUiState
import org.racedaydreams.domain.activity.ActivityDates
import org.racedaydreams.domain.activity.ActivityRepository
import org.racedaydreams.domain.activity.PhysicalRunSessions
import org.racedaydreams.domain.activity.ResultRepository
import org.racedaydreams.domain.activity.ShoeRepository
import org.racedaydreams.domain.baseline.BaselineEngine
import org.racedaydreams.domain.baseline.BaselineRepository
import org.racedaydreams.domain.baseline.PerformanceEligibilityEvaluator
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.coaching.AdaptiveCoaching
import org.racedaydreams.domain.coaching.CoachingRepository
import org.racedaydreams.domain.coaching.PlannedWorkoutRepository
import org.racedaydreams.domain.coaching.WeeklyCoaching
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.wellbeing.AcceptedAdjustment
import org.racedaydreams.domain.wellbeing.CheckInGuidance
import org.racedaydreams.health.HealthAvailability
import org.racedaydreams.storage.SqliteCoachSnapshotReads

/** Coherent cross-feature projection. Reads/derived proposals never accept a plan change. */
class SharedCoachSnapshotReader(
    private val activitiesRepository: ActivityRepository,
    private val resultsRepository: ResultRepository,
    private val shoesRepository: ShoeRepository,
    private val baselineRepository: BaselineRepository,
    private val settings: org.racedaydreams.domain.settings.SettingsRepository,
    private val planned: PlannedWorkoutRepository,
    private val sources: CoachSnapshotSources,
    private val coaching: CoachingRepository,
    private val savedDraft: () -> String?,
    private val programming: org.racedaydreams.domain.strength.StrengthProgrammingRepository? =
        null,
    private val now: () -> Instant,
    private val today: () -> LocalDate,
    private val ioDispatcher: CoroutineDispatcher = applicationIoDispatcher(),
    private val snapshotReads: SqliteCoachSnapshotReads? = null,
) {
    suspend fun read(readHealthAccess: Boolean = true): CoachUiState {
        val permissions =
            if (readHealthAccess && sources.healthAvailability() == HealthAvailability.AVAILABLE) {
                try {
                    sources.grantedHealthPermissions()
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    emptySet()
                }
            } else emptySet()
        val snapshot =
            withContext(ioDispatcher) {
                val profile = sources.profile()
                val today = today()
                val activities =
                    snapshotReads?.activities(today)
                        ?: activitiesRepository.coachingActivities(today)
                val reviewed = PhysicalRunSessions.reviewedEvidence(activities)
                val retainedIds = reviewed.map { it.id() }.toSet()
                val ignoredIds = activities.map { it.id() }.toSet() - retainedIds
                val retainedResults = resultsRepository.results()
                val results = retainedResults.filter { it.activityId() !in ignoredIds }
                val manual = baselineRepository.savedManualBaseline()
                val manualRecordedAt = baselineRepository.manualBaselineRecordedAt()
                val assessments = baselineRepository.assessments()
                val decisions = sources.sessionDecisions()
                val now = now()
                val healthWindow = sources.importWindow()
                val lookback =
                    Instants.ofEpochSecond(
                        now.getEpochSecond() - 84 * 86400L,
                        now.getNano().toLong(),
                    )
                val from = maxOf(healthWindow?.first ?: lookback, lookback)
                val derived = BaselineEngine.derive(activities, retainedResults, from, now)
                val baseline = BaselineEngine.applyManualOverlay(derived, manual, manualRecordedAt)
                val eligibility =
                    PerformanceEligibilityEvaluator.evaluate(baseline, now, manualRecordedAt)
                val plans = snapshotReads?.plans()
                val currentPlan = if (plans == null) coaching.current() else plans.current
                val strength = snapshotReads?.strength() ?: coaching.strength()
                val responses = coaching.responses()
                if (currentPlan != null) {
                    AdaptiveCoaching.review(
                            currentPlan,
                            activities,
                            responses,
                            strength,
                            today,
                            now,
                        )
                        ?.let { proposal ->
                            if (!coaching.proposalKnown(proposal.id()))
                                coaching.saveProposal(proposal)
                        }
                }
                val history = plans?.versions ?: coaching.versions()
                val review =
                    currentPlan
                        ?.let {
                            WeeklyCoaching.review(
                                it,
                                history,
                                activities,
                                responses,
                                strength,
                                results,
                                today,
                                sources.interruption(),
                                decisions,
                                baseline.confidence(),
                                assessments,
                                sources
                                    .adjustments()
                                    .filter {
                                        it.target == AcceptedAdjustment.Target.RUN &&
                                            it.option == AcceptedAdjustment.Option.REST &&
                                            !it.reversed
                                    }
                                    .map { it.targetId }
                                    .toSet(),
                            )
                        }
                        ?.let {
                            if (
                                CheckInGuidance.stillUnwell(
                                    sources.checkIns(),
                                    today,
                                    sources.interruption()?.returned(),
                                    activities
                                        .map { a -> ActivityDates.localDate(a) }
                                        .maxByOrNull { d -> d.toEpochDay() },
                                )
                            )
                                WeeklyCoaching.whileUnwell(it)
                            else it
                        }
                if (review != null && !sources.reviewKnown(requireNotNull(review.id())))
                    sources.saveReview(review)
                sources.reconcileReminders()
                val programmeReference = programming?.currentReference()
                val gymProgramme =
                    if (
                        programmeReference?.owner() ==
                            org.racedaydreams.domain.strength.StrengthProgrammingRepository.Owner
                                .AUTHORED
                    )
                        programming?.programme(
                            programmeReference.id(),
                            programmeReference.revision(),
                        ) ?: error("The current authored programme is missing.")
                    else null
                val gymLinks = sources.gymLinks()
                val associations = gymLinks.values.toList()
                val adjustments = sources.adjustments()
                val strengthGoals = sources.strengthGoals()
                val signals =
                    org.racedaydreams.domain.recovery.RecoverySignals.review(
                        sources.healthObservations(today),
                        activities,
                        strength,
                        now,
                        today,
                    )
                val goalContext =
                    org.racedaydreams.domain.strength.StrengthGoalCoaching.Context(
                        now,
                        today,
                        org.racedaydreams.domain.race.RaceSeason(sources.races()),
                        checkIn = CheckInGuidance.current(sources.checkIns(), today),
                        recoveryCaution = signals.askHowTheyFeel,
                    )
                val goalGuides = { exercise: String ->
                    org.racedaydreams.domain.strength.StrengthGoalCoaching.guide(
                        exercise,
                        strengthGoals,
                        strength,
                        goalContext,
                    )
                }
                val strengthToday =
                    org.racedaydreams.domain.presentation.StrengthTodaySummary.from(
                        gymProgramme,
                        strength,
                        associations,
                        today,
                        now,
                        currentPlan?.plan()?.workouts().orEmpty(),
                        adjustments
                            .filter {
                                !it.reversed &&
                                    it.option ==
                                        org.racedaydreams.domain.wellbeing.AcceptedAdjustment.Option
                                            .REST
                            }
                            .map { it.targetId }
                            .toSet(),
                        goalGuides,
                    )
                CoachUiState(
                    loading = false,
                    recoverySignals = signals,
                    strengthGoals = strengthGoals,
                    disciplineColours =
                        org.racedaydreams.domain.settings.DisciplineColours.read(settings),
                    startingPath = settings.getSetting("starting.path"),
                    primaryFocus = sources.primaryFocus(),
                    shoeDiscomfort = sources.shoeDiscomfort(),
                    profile = profile,
                    races = sources.races(),
                    checkIns = sources.checkIns(),
                    adjustments = adjustments,
                    climbingSessions = sources.climbingSessions(),
                    plannedClimbs = sources.plannedClimbs(),
                    climbingProjects = sources.climbingProjects(),
                    widgetSetups = org.racedaydreams.coach.widgets.WidgetSetups.read(settings),
                    keptNotes =
                        settings
                            .getSetting(CheckInCoordinator.KEPT_NOTES)
                            ?.split('\n')
                            ?.filter { it.isNotEmpty() }
                            ?.toSet()
                            .orEmpty(),
                    seenNotes =
                        org.racedaydreams.domain.recovery.NoteLifecycle.decode(
                            settings.getSetting(CheckInCoordinator.SEEN_NOTES)
                        ),
                    activities = activities,
                    results = results,
                    shoes = shoesRepository.shoes(),
                    assessments = assessments,
                    baseline = baseline,
                    manualBaseline = manual,
                    currentPlan = currentPlan,
                    planVersions = history,
                    weights = sources.weights(),
                    historicalStrength = sources.historicalStrength(),
                    massUnit =
                        runCatching { MassUnit.valueOf(settings.getSetting("mass.unit") ?: "KG") }
                            .getOrDefault(MassUnit.KG),
                    plates = org.racedaydreams.storage.PlateSettings.read(settings),
                    gymLinks = gymLinks,
                    gymProgressionDecisions = sources.gymDecisions(),
                    gymProgramme = gymProgramme,
                    strengthToday = strengthToday,
                    olderGymVersions = sources.gymVersions(),
                    exerciseChoices = sources.exerciseChoices(),
                    exerciseNames = sources.exerciseNames(),
                    exerciseExclusions = sources.exerciseExclusions(),
                    acknowledgedPbs = sources.acknowledgedPbs(),
                    calendarView = settings.getSetting("calendar.view") ?: "Week",
                    workoutDecisions = decisions,
                    weeklyReview = review,
                    weeklyDecision = review?.let { sources.decisionForReview(it) },
                    proposals =
                        coaching.proposals().filter { it.baseVersionId() == currentPlan?.id() },
                    strengthPlannedDates = sources.strengthLinks(),
                    strengthSessions = strength,
                    imports = sources.imports().associateBy { it.id },
                    savedWorkouts = sources.savedWorkouts(),
                    partialStrengthSessions = sources.partialStrengthSessionIds(),
                    exercises = coaching.exercises(),
                    runResponses = responses,
                    plannedWorkouts = planned.plannedWorkouts(),
                    milestonesEnabled = settings.getSetting("milestones.enabled") == "true",
                    reminderPreferences = sources.reminderPreferences(),
                    performanceEligible = eligibility.eligible(),
                    eligibilityReasons = eligibility.reasons(),
                    baselineReviewed = settings.getSetting("baseline.reviewed") == "true",
                    draft = savedDraft() ?: sources.profileDraft(),
                    baselineDraft =
                        settings.getSetting(SettingsCoordinator.BASELINE_DRAFT)?.takeIf {
                            it.isNotEmpty()
                        },
                    feasibilityAcknowledged =
                        settings.getSetting(SettingsCoordinator.FEASIBILITY_ACKNOWLEDGED),
                    healthAvailability =
                        if (readHealthAccess) sources.healthAvailability()
                        else HealthAvailability.UNAVAILABLE,
                    healthPermissions = permissions,
                )
            }
        return snapshot
    }
}
