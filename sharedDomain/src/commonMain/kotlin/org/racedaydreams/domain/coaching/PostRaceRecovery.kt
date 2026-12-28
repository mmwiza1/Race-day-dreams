package org.racedaydreams.domain.coaching

import org.racedaydreams.domain.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.time.*

/**
 * PA26-025 (0.27): a plan generated shortly after a completed race respects the app's own post-race
 * advice ([OriginalTrainingPlanGenerator.postRace]). Inside the easy-only window every run is a
 * short easy run; until the no-hard-session window ends, structured sessions become easy runs and
 * long runs are capped. The next race itself is never changed. Coaching convention; individual
 * needs vary.
 */
object PostRaceRecovery {
    /** A race the runner completed before the new plan starts. */
    data class CompletedRace(
        val date: LocalDate,
        val distance: RaceDistance,
        val effort: RaceEffort = RaceEffort.UNKNOWN,
        /** False when the date has passed but the runner has not said whether they raced. */
        val confirmed: Boolean = true,
    )

    data class Window(
        /** Days after the race with easy running only (no long run, no structure). */
        val easyOnlyDays: Int,
        /** Days after the race with no hard session. */
        val noHardDays: Int,
        /** Longest easy run inside the easy-only window, km. */
        val easyCapKm: Double,
        /** Longest long run until [noHardDays] has passed, km. */
        val longCapKm: Double,
    )

    fun window(distance: RaceDistance): Window? =
        when (distance) {
            RaceDistance.MARATHON -> Window(14, 21, 6.0, 16.0)
            RaceDistance.HALF_MARATHON -> Window(7, 10, 8.0, 12.0)
            RaceDistance.TEN_K -> Window(5, 5, 8.0, 12.0)
            RaceDistance.FIVE_K -> Window(3, 3, 8.0, 12.0)
            // 0.35: no HYROX recovery time has been established; between a 10K and a half.
            RaceDistance.HYROX -> Window(5, 7, 8.0, 12.0)
            RaceDistance.GENERAL_FITNESS -> null
        }

    /**
     * 0.30: the window adjusted by reported effort. A harder race extends it; an easy one shortens
     * only the 5K and 10K windows. Unknown effort is not assumed to be easy. Product policy.
     */
    fun window(race: CompletedRace): Window? {
        val base = window(race.distance) ?: return null
        // A HYROX is far more than its 8 km of running, so it is never shortened either.
        val long = race.distance.kilometres() > 10 || race.distance == RaceDistance.HYROX
        return when (race.effort) {
            RaceEffort.UNKNOWN,
            RaceEffort.HARD -> base
            RaceEffort.VERY_HARD ->
                if (long)
                    base.copy(
                        easyOnlyDays = base.easyOnlyDays + 2,
                        noHardDays = base.noHardDays + 3,
                        // 0.37: the plan already returns in steps, so harder means shorter too.
                        easyCapKm = minOf(base.easyCapKm, 6.0),
                    )
                else
                    base.copy(
                        easyOnlyDays = base.easyOnlyDays + 1,
                        noHardDays = base.noHardDays + 2,
                    )
            RaceEffort.EASY ->
                if (long) base
                else base.copy(easyOnlyDays = 2, noHardDays = if (base.noHardDays > 3) 3 else 2)
        }
    }

    /**
     * 0.30: the most recent race still being recovered from, from the season first. A race marked
     * missed or cancelled needs no recovery; one the runner has not resolved is protected in case
     * it was run. Goals of plans made before the season existed are used as before.
     */
    fun recent(season: RaceSeason, versions: List<PlanVersion>, start: LocalDate): CompletedRace? {
        val known = season.races.map { it.date }.toSet()
        val fromSeason =
            season.races
                .filter { it.state == RaceState.COMPLETED || it.isUnresolved(start) }
                .map {
                    CompletedRace(it.date, it.distance, it.effort, it.state == RaceState.COMPLETED)
                }
        val older =
            recent(versions.filter { it.goalSnapshot().raceGoal().raceDate() !in known }, start)
        return (fromSeason + listOfNotNull(older))
            .filter {
                start.toEpochDay() - it.date.toEpochDay() in 0 until (window(it)?.noHardDays ?: 0)
            }
            .maxByOrNull { it.date.toEpochDay() }
    }

    /**
     * The most recent race (goal of an earlier plan version) completed within its recovery window
     * before [start], or null.
     */
    fun recent(versions: List<PlanVersion>, start: LocalDate): CompletedRace? =
        versions
            .mapNotNull { version ->
                val goal = version.goalSnapshot().raceGoal()
                val date = goal.raceDate() ?: return@mapNotNull null
                val window = window(goal.distance()) ?: return@mapNotNull null
                val since = start.toEpochDay() - date.toEpochDay()
                if (since in 0 until window.noHardDays) CompletedRace(date, goal.distance())
                else null
            }
            .maxByOrNull { it.date.toEpochDay() }

    private val structured =
        setOf(
            WorkoutCategory.STEADY_RUN,
            WorkoutCategory.PROGRESSION_RUN,
            WorkoutCategory.TEMPO_THRESHOLD_RUN,
            WorkoutCategory.INTERVALS,
            WorkoutCategory.RACE_PACE_RUN,
            WorkoutCategory.TIME_TRIAL,
        )

    fun apply(plan: TrainingPlan, race: CompletedRace?): TrainingPlan {
        race ?: return plan
        val window = window(race) ?: return plan
        val workouts =
            plan.workouts().map { workout ->
                val since = workout.date().toEpochDay() - race.date.toEpochDay()
                if (since < 1 || since > window.noHardDays) return@map workout
                if (workout.category() == WorkoutCategory.RACE) return@map workout
                val easyOnly = since <= window.easyOnlyDays
                when {
                    workout.category() in structured || easyOnly && workout.isNotEasy() ->
                        easy(
                            workout,
                            if (easyOnly) window.easyCapKm else window.longCapKm,
                            since,
                            race,
                        )
                    easyOnly -> capped(workout, window.easyCapKm, since, race)
                    workout.category() == WorkoutCategory.LONG_RUN ->
                        capped(workout, window.longCapKm, since, race)
                    else -> workout
                }
            }
        return TrainingPlan(plan.id(), plan.startDate(), plan.endDate(), plan.phases(), workouts)
    }

    private fun PlannedWorkout.isNotEasy() =
        category() !in setOf(WorkoutCategory.RECOVERY_RUN, WorkoutCategory.EASY_RUN) ||
            segments().any { it.kind() != WorkoutSegment.Kind.RUN }

    private fun note(since: Long, race: CompletedRace) =
        "${if (race.confirmed) "Post-race recovery" else "In case you raced"}: ${race.distance.label()} ${if (since == 1L) "the day before" else "$since days earlier"}. " +
            OriginalTrainingPlanGenerator.postRace(race.distance)

    private fun easy(
        workout: PlannedWorkout,
        capKm: Double,
        since: Long,
        race: CompletedRace,
    ): PlannedWorkout {
        val km = workout.distanceKm()?.let { minOf(it, capKm) }
        return PlannedWorkout(
            workout.id(),
            workout.date(),
            WorkoutCategory.EASY_RUN,
            km,
            scaled(workout, km),
            listOf(
                WorkoutSegment(
                    WorkoutSegment.Kind.RUN,
                    km,
                    null,
                    null,
                    null,
                    null,
                    3.0,
                    "Easy, conversational effort while you recover from the race.",
                )
            ),
            note(since, race),
        )
    }

    private fun capped(
        workout: PlannedWorkout,
        capKm: Double,
        since: Long,
        race: CompletedRace,
    ): PlannedWorkout {
        val km = workout.distanceKm() ?: return workout
        if (km <= capKm) return workout
        return PlannedWorkout(
            workout.id(),
            workout.date(),
            workout.category(),
            capKm,
            scaled(workout, capKm),
            listOf(
                WorkoutSegment(
                    WorkoutSegment.Kind.RUN,
                    capKm,
                    null,
                    null,
                    null,
                    null,
                    3.0,
                    "Easy and relaxed: a shorter long run while you recover from the race.",
                )
            ),
            note(since, race),
        )
    }

    private fun scaled(workout: PlannedWorkout, km: Double?): Duration? {
        val duration = workout.duration() ?: return null
        val original = workout.distanceKm() ?: return duration
        if (km == null || original <= 0.0) return duration
        return Durations.ofSeconds((duration.getSeconds() * (km / original)).toLong())
    }
}
