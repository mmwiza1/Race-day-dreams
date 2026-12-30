package org.racedaydreams.coach.application

import org.racedaydreams.domain.UserProfile
import org.racedaydreams.domain.body.BodyWeight
import org.racedaydreams.domain.coaching.WeeklyCoaching
import org.racedaydreams.domain.coaching.WorkoutDecision
import org.racedaydreams.domain.presentation.StrengthTodaySummary
import org.racedaydreams.domain.reminders.ReminderSettings
import org.racedaydreams.domain.strength.ExerciseExclusionRepository
import org.racedaydreams.domain.strength.GymProgramme
import org.racedaydreams.domain.strength.HistoricalStrengthRecord
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.health.HealthAvailability
import org.racedaydreams.storage.LegacyGymProgrammePayloadJson
import org.racedaydreams.storage.SqliteStrengthChoices

/**
 * Typed snapshot inputs and existing review/reminder effects. The application owner serialises
 * reads and mutations; platform adapters own permissions, import coverage and reminder delivery. No
 * default empty implementations: every host must bind the real existing evidence.
 */
interface CoachSnapshotSources {
    fun primaryFocus(): org.racedaydreams.domain.settings.PrimaryFocus?

    fun profile(): UserProfile?

    fun profileDraft(): String?

    /** 0.30: every race, past and ahead. */
    fun races(): List<org.racedaydreams.domain.race.SeasonRace> = emptyList()

    /** Sleep, heart and step readings of the last five weeks; empty when nothing is shared. */
    fun healthObservations(
        today: org.racedaydreams.domain.time.LocalDate
    ): List<org.racedaydreams.domain.health.HealthIntelligence.Observation> = emptyList()

    fun checkIns(): List<org.racedaydreams.domain.wellbeing.CheckIn> = emptyList()

    fun adjustments(): List<org.racedaydreams.domain.wellbeing.AcceptedAdjustment> = emptyList()

    /** 0.33: every strength goal, open and finished. */
    fun strengthGoals(): org.racedaydreams.domain.strength.StrengthGoals =
        org.racedaydreams.domain.strength.StrengthGoals.EMPTY

    fun climbingProjects(): List<org.racedaydreams.domain.climbing.ClimbingProject> = emptyList()

    fun climbingSessions(): List<org.racedaydreams.domain.climbing.ClimbingSession> = emptyList()

    fun plannedClimbs(): List<org.racedaydreams.domain.climbing.PlannedClimb> = emptyList()

    fun importWindow(): Pair<Instant, Instant>?

    fun shoeDiscomfort(): Set<String>

    fun interruption(): WeeklyCoaching.Interruption?

    fun sessionDecisions(): List<WorkoutDecision>

    fun reviewKnown(id: String): Boolean

    fun saveReview(review: WeeklyCoaching.Review)

    fun decisionForReview(review: WeeklyCoaching.Review): String?

    fun reconcileReminders()

    fun reminderPreferences(): ReminderSettings

    fun weights(): List<BodyWeight>

    fun historicalStrength(): List<HistoricalStrengthRecord>

    fun strengthLinks(): Map<String, LocalDate>

    /** 0.42: gym workouts from the health app, without their measurements. */
    fun imports(): List<org.racedaydreams.domain.workouts.ImportedWorkout> = emptyList()

    /** 0.42: gym workouts saved for another day. */
    fun savedWorkouts(): List<org.racedaydreams.domain.strength.GymWorkoutDefinition> = emptyList()

    /** UX26-013: finished strength workouts saved as partially completed (finished early). */
    fun partialStrengthSessionIds(): Set<String> = emptySet()

    fun gymLinks(): Map<String, StrengthTodaySummary.Association>

    /** Six-week blocks from before 0.36, kept as they were for reading only. */
    fun gymVersions(): List<GymProgramme>

    fun gymDecisions(): List<LegacyGymProgrammePayloadJson.Decision>

    fun exerciseChoices(): List<SqliteStrengthChoices.Choice>

    /** The athlete's own names for exercises (0.41). */
    fun exerciseNames(): Map<String, List<String>> = emptyMap()

    fun exerciseExclusions(): List<ExerciseExclusionRepository.Exclusion>

    fun acknowledgedPbs(): Set<String>

    fun healthAvailability(): HealthAvailability

    suspend fun grantedHealthPermissions(): Set<String>
}
