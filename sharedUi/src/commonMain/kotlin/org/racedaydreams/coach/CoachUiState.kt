package org.racedaydreams.coach

import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.UserProfile
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.RecordedResult
import org.racedaydreams.domain.activity.Shoe
import org.racedaydreams.domain.baseline.AssessmentResult
import org.racedaydreams.domain.baseline.ManualBaselineInput
import org.racedaydreams.domain.baseline.RunnerBaseline
import org.racedaydreams.domain.body.BodyWeight
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.coaching.AdjustmentProposal
import org.racedaydreams.domain.coaching.PlanVersion
import org.racedaydreams.domain.coaching.RunExecution
import org.racedaydreams.domain.coaching.WeeklyCoaching
import org.racedaydreams.domain.coaching.WorkoutDecision
import org.racedaydreams.domain.reminders.ReminderSettings
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.HistoricalStrengthRecord
import org.racedaydreams.domain.strength.StrengthExercise
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.time.Instants
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.health.HealthAvailability

/** Presentation state contains actual local observations; unknown metrics stay nullable. */
data class CoachUiState(
    val loading: Boolean = true,
    /** 0.32: lasting patterns in optional health readings; null before the first read. */
    val recoverySignals: org.racedaydreams.domain.recovery.RecoverySignals.Insight? = null,
    val startingPath: String? = null,
    val primaryFocus: PrimaryFocus? = null,
    val shoeDiscomfort: Set<String> = emptySet(),
    val busy: Boolean = false,
    /**
     * What a long operation is doing, in words, such as "Restoring your backup"; null when quick.
     */
    val busyLabel: String? = null,
    val profile: UserProfile? = null,
    /** 0.30: every race the runner has saved, oldest first; see [season]. */
    val races: List<org.racedaydreams.domain.race.SeasonRace> = emptyList(),
    /** 0.30: how the runner said they feel, newest first, and the changes they accepted. */
    val checkIns: List<org.racedaydreams.domain.wellbeing.CheckIn> = emptyList(),
    val adjustments: List<org.racedaydreams.domain.wellbeing.AcceptedAdjustment> = emptyList(),
    /** 0.30: climbing beside the other training; bouldering screens keep their own state. */
    val climbingSessions: List<org.racedaydreams.domain.climbing.ClimbingSession> = emptyList(),
    val plannedClimbs: List<org.racedaydreams.domain.climbing.PlannedClimb> = emptyList(),
    val climbingProjects: List<org.racedaydreams.domain.climbing.ClimbingProject> = emptyList(),
    /** 0.33: every strength goal; [GoalInputs] turns them into guidance. */
    val strengthGoals: org.racedaydreams.domain.strength.StrengthGoals =
        org.racedaydreams.domain.strength.StrengthGoals.EMPTY,
    /** 0.31: how home-screen widgets behave and look. */
    val widgetSetups: org.racedaydreams.coach.widgets.WidgetSetups =
        org.racedaydreams.coach.widgets.WidgetSetups(),
    /** Coordination notes the runner chose to keep as planned. */
    val keptNotes: Set<String> = emptySet(),
    /** What the athlete has read of the coaching notes, so an unchanged one does not repeat. */
    val seenNotes: List<org.racedaydreams.domain.recovery.NoteLifecycle.Record> = emptyList(),
    val activities: List<ActivityRecord> = emptyList(),
    val results: List<RecordedResult> = emptyList(),
    val shoes: List<Shoe> = emptyList(),
    val assessments: List<AssessmentResult> = emptyList(),
    val plannedWorkouts: List<PlannedWorkout> = emptyList(),
    val currentPlan: PlanVersion? = null,
    val planVersions: List<PlanVersion> = emptyList(),
    val proposals: List<AdjustmentProposal> = emptyList(),
    val strengthPlannedDates: Map<String, LocalDate> = emptyMap(),
    val strengthSessions: List<StrengthSession> = emptyList(),
    /** 0.42: gym workouts from the health app, as described there and by the athlete. */
    val imports: Map<String, org.racedaydreams.domain.workouts.ImportedWorkout> = emptyMap(),
    /** 0.42: the athlete's saved gym workouts. */
    val savedWorkouts: List<org.racedaydreams.domain.strength.GymWorkoutDefinition> = emptyList(),
    /** UX26-013: IDs of strength workouts saved as partially completed. */
    val partialStrengthSessions: Set<String> = emptySet(),
    val exercises: List<StrengthExercise> = StrengthExercise.starters(),
    val runResponses: List<RunExecution> = emptyList(),
    val weights: List<BodyWeight> = emptyList(),
    val historicalStrength: List<HistoricalStrengthRecord> = emptyList(),
    val massUnit: MassUnit = MassUnit.KG,
    /** 0.31: the bar and plates of the plate calculator. */
    val plates: org.racedaydreams.domain.strength.PlateSetups =
        org.racedaydreams.domain.strength.PlateSetups(),
    val calendarView: String = "Week",
    val gymLinks:
        Map<String, org.racedaydreams.domain.presentation.StrengthTodaySummary.Association> =
        emptyMap(),
    val gymProgressionDecisions:
        List<org.racedaydreams.storage.LegacyGymProgrammePayloadJson.Decision> =
        emptyList(),
    val gymProgramme: org.racedaydreams.domain.strength.StrengthProgramme? = null,
    val strengthToday: org.racedaydreams.domain.presentation.StrengthTodaySummary? = null,
    /** Six-week blocks from before 0.36, for reading only. */
    val olderGymVersions: List<org.racedaydreams.domain.strength.GymProgramme> = emptyList(),
    val exerciseExclusions:
        List<org.racedaydreams.domain.strength.ExerciseExclusionRepository.Exclusion> =
        emptyList(),
    val exerciseChoices: List<org.racedaydreams.storage.SqliteStrengthChoices.Choice> = emptyList(),
    /** 0.41: the athlete's own names for exercises, by exercise. */
    val exerciseNames: Map<String, List<String>> = emptyMap(),
    val acknowledgedPbs: Set<String> = emptySet(),
    val workoutDecisions: List<WorkoutDecision> = emptyList(),
    val weeklyReview: WeeklyCoaching.Review? = null,
    val weeklyDecision: String? = null,
    val milestonesEnabled: Boolean = false,
    val reminderPreferences: ReminderSettings =
        ReminderSettings.defaults(TimeZone.currentSystemDefault().id),
    val baseline: RunnerBaseline = emptyPresentationBaseline(),
    val manualBaseline: ManualBaselineInput = ManualBaselineInput.empty(),
    val performanceEligible: Boolean = false,
    val eligibilityReasons: List<String> = emptyList(),
    val baselineReviewed: Boolean = false,
    val draft: String? = null,
    /** UX26-034: running details typed during setup and not yet saved; see [BaselineDraft]. */
    val baselineDraft: String? = null,
    /** UX26-003: the race-readiness notice the user has already acknowledged on Home. */
    val feasibilityAcknowledged: String? = null,
    val healthAvailability: HealthAvailability = HealthAvailability.UNAVAILABLE,
    val healthPermissions: Set<String> = emptySet(),
    val activitySync: ActivitySyncState = ActivitySyncState(),
    val healthHistoryAvailable: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val savedProfileRevision: Int = 0,
    val disciplineColours:
        Map<
            org.racedaydreams.domain.settings.ColourDiscipline,
            org.racedaydreams.domain.settings.AccentColour,
        > =
        emptyMap(),
)

val CoachUiState.season: org.racedaydreams.domain.race.RaceSeason
    get() = org.racedaydreams.domain.race.RaceSeason(races)

// Preserve the original empty 84-day presentation window. This is not recorded health evidence.
private fun emptyPresentationBaseline(): RunnerBaseline {
    val from = Clock.System.now()
    val until = Clock.System.now()
    return RunnerBaseline.empty(
        Instants.ofEpochSecond(from.epochSeconds - 84 * 86400L, from.nanosecondsOfSecond.toLong()),
        Instants.ofEpochSecond(until.epochSeconds, until.nanosecondsOfSecond.toLong()),
    )
}
