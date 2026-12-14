package org.racedaydreams.domain.preparation

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.strength.TrainingExposure
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.LocalDate

/**
 * Derives the optional running preparation context from data the app already records (0.26 Part
 * 9E). Nothing is asked of the runner and nothing is invented:
 * - Runner status comes only from recorded runs. No recorded run at all is treated cautiously as
 *   [RunnerStatus.BEGINNER]; recorded runs with none in the last [RETURNING_DAYS] days mean
 *   [RunnerStatus.RETURNING] (the same four-week break used in the 9C policy, R2).
 * - Recent demanding lower-body strength uses the existing recovery exposure
 *   ([TrainingExposure.Summary.substantialLower]) for sessions in the last 48 hours.
 * - Indoor is only a default: it follows the runner's most recent recorded run environment and the
 *   runner can change it on the preparation panel.
 */
object RunningPreparationSignals {
    const val RETURNING_DAYS = 28L
    const val LOWER_BODY_HOURS = 48L

    @JvmStatic
    fun runner(activities: List<ActivityRecord>, now: Instant): RunnerStatus {
        val starts = activities.mapNotNull { runCatching { it.start() }.getOrNull() }
        if (starts.isEmpty()) return RunnerStatus.BEGINNER
        val from = now.getEpochSecond() - RETURNING_DAYS * 86_400
        return if (starts.any { it.getEpochSecond() in from..now.getEpochSecond() })
            RunnerStatus.ESTABLISHED
        else RunnerStatus.RETURNING
    }

    @JvmStatic
    fun recentDemandingLowerBody(sessions: List<StrengthSession>, now: Instant): Boolean {
        val from = now.getEpochSecond() - LOWER_BODY_HOURS * 3_600
        return sessions.any { session ->
            val started = runCatching { session.startedAt() }.getOrNull() ?: return@any false
            started.getEpochSecond() in from..now.getEpochSecond() &&
                runCatching { TrainingExposure.session(session).substantialLower() }
                    .getOrDefault(false)
        }
    }

    @JvmStatic
    fun lastRunIndoor(activities: List<ActivityRecord>): Boolean =
        activities
            .filter { runCatching { it.start() }.isSuccess }
            .maxByOrNull { it.start().getEpochSecond() }
            ?.environment() != null

    /**
     * Adds the recorded-history signals to [base]. [excludeWorkoutId] drops the run linked to this
     * workout (if any) so a completed run does not change its own preparation.
     */
    @JvmStatic
    fun context(
        base: RunningPreparationContext,
        activities: List<ActivityRecord>,
        sessions: List<StrengthSession>,
        now: Instant,
        indoor: Boolean,
        excludeWorkoutId: String? = null,
    ): RunningPreparationContext =
        base.copy(
            runner =
                runner(
                    activities.filter {
                        excludeWorkoutId == null || it.plannedWorkoutId() != excludeWorkoutId
                    },
                    now,
                ),
            recentDemandingLowerBody = recentDemandingLowerBody(sessions, now),
            indoor = indoor,
        )

    /**
     * Running preparation keys that can still be used: planned workouts dated today or later with
     * no linked run, plus today's Run Now key. Anything else is cleared (bounded cleanup).
     */
    @JvmStatic
    fun liveKeys(
        workouts: List<PlannedWorkout>,
        activities: List<ActivityRecord>,
        today: LocalDate,
    ): Set<String> {
        val linked = activities.mapNotNull { it.plannedWorkoutId() }.toSet()
        return workouts
            .filter { it.date().toEpochDay() >= today.toEpochDay() && it.id() !in linked }
            .map { it.id() }
            .toSet() + RunNowPreparation.key(today.toString())
    }

    /** An unplanned easy run (Run Now): easy-run preparation with no structured warm-up segment. */
    @JvmStatic
    fun unplanned(): RunningPreparationContext =
        RunningPreparationContext(category = org.racedaydreams.domain.WorkoutCategory.EASY_RUN)
}

/** Progress key for unplanned Run Now preparation: one per calendar day, so it never goes stale. */
object RunNowPreparation {
    const val PREFIX = "run-now:"

    @JvmStatic fun key(isoDate: String): String = PREFIX + isoDate
}
