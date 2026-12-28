package org.racedaydreams.domain.coaching

import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.baseline.*
import org.racedaydreams.domain.time.*

/** Shared fixtures for the Part 2 coaching-correctness regression tests. Synthetic athletes. */
internal object CoachingFixtures {
    val allDays =
        listOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
            DayOfWeek.SATURDAY,
            DayOfWeek.SUNDAY,
        )

    val easy =
        setOf(
            WorkoutCategory.RECOVERY_RUN,
            WorkoutCategory.EASY_RUN,
            WorkoutCategory.ZONE_2_RUN,
            WorkoutCategory.LONG_RUN,
            WorkoutCategory.RACE,
            // Part 3: an aerobic progression run (easy, finishing steady) before the session
            // window is not a structured session.
            WorkoutCategory.PROGRESSION_RUN,
        )

    fun instant(day: LocalDate, hour: Int = 7): Instant =
        Instants.ofEpochSecond(day.toEpochDay() * 86400 + hour * 3600L)

    fun prefs(
        days: Set<DayOfWeek>,
        frequency: Int = days.size,
        long: DayOfWeek? = null,
        strategy: TrainingStrategy = TrainingStrategy.BALANCED,
        gym: Set<DayOfWeek> = emptySet(),
    ) =
        TrainingPreferences(
            strategy,
            days,
            frequency,
            long,
            gym,
            ScheduleType.FIXED,
            UnitSystem.METRIC,
        )

    fun profile(distance: RaceDistance, race: LocalDate?, preferences: TrainingPreferences) =
        UserProfile(
            RaceGoal(
                distance,
                if (race == null) "" else "Athlete's race",
                race,
                GoalMode.FINISH,
                null,
            ),
            preferences,
            false,
        )

    /** A manually stated, recently reviewed baseline (the athlete's own current numbers). */
    fun manual(
        start: LocalDate,
        weekly: Double,
        runs: Double,
        longest: Double,
        consistentWeeks: Int = 8,
        half: Duration? = null,
    ): RunnerBaseline {
        val at = instant(start, 0)
        return BaselineEngine.applyManualOverlay(
            RunnerBaseline.empty(Instants.ofEpochSecond(at.getEpochSecond() - 84 * 86400), at),
            ManualBaselineInput(weekly, runs, longest, null, null, half, null, consistentWeeks),
            at,
        )
    }

    fun run(
        day: LocalDate,
        km: Double?,
        minutes: Long = 60,
        provider: String = "health-connect",
        id: String = "$provider:$day",
        quality: RecordingQuality? = null,
        effort: Double? = null,
    ) =
        ActivityRecord(
            id,
            SourceIdentity(provider, id.substringAfter(':'), null),
            instant(day),
            Instants.ofEpochSecond(instant(day).getEpochSecond() + minutes * 60),
            Offsets.ofTotalSeconds(0),
            Offsets.ofTotalSeconds(0),
            km?.times(1000),
            Durations.ofMinutes(minutes),
            null,
            null,
            null,
            null,
            effort,
            null,
            emptyList(),
            emptyList(),
            null,
            null,
            recordingQuality = quality,
        )

    /**
     * Recorded history in calendar weeks: [weeks] full Monday–Sunday weeks of [runsPerWeek] runs
     * (the long run on Sunday, the rest equal), the last ending on [lastSunday]; then optional
     * [comeback] runs (date to km).
     */
    fun history(
        lastSunday: LocalDate,
        weeks: Int,
        weeklyKm: Double,
        longKm: Double,
        comeback: List<Pair<LocalDate, Double>> = emptyList(),
        runsPerWeek: Int = 5,
    ): List<ActivityRecord> {
        require(lastSunday.getDayOfWeek() == DayOfWeek.SUNDAY)
        val offsets = listOf(6, 0, 1, 3, 5, 2, 4).take(runsPerWeek)
        val other = (weeklyKm - longKm) / (runsPerWeek - 1)
        val out = mutableListOf<ActivityRecord>()
        for (w in 0 until weeks) {
            val monday = lastSunday.minusDays(6L + 7L * w)
            for ((r, offset) in offsets.withIndex()) out +=
                run(
                    monday.plusDays(offset.toLong()),
                    if (r == 0) longKm else other,
                    if (r == 0) 120 else 55,
                )
        }
        for ((day, km) in comeback) out += run(day, km, 25)
        return out
    }

    fun derive(start: LocalDate, activities: List<ActivityRecord>): RunnerBaseline {
        val to = instant(start, 0)
        return BaselineEngine.derive(
            activities,
            Instants.ofEpochSecond(to.getEpochSecond() - 84 * 86400),
            to,
        )
    }

    fun generate(
        profile: UserProfile,
        baseline: RunnerBaseline,
        start: LocalDate,
        strength: List<org.racedaydreams.domain.strength.StrengthSession> = emptyList(),
        maximumMinutes: Int? = null,
        unavailable: Set<LocalDate> = emptySet(),
    ): TrainingPlan =
        OriginalTrainingPlanGenerator()
            .generate(
                PlanRequest(
                    profile,
                    baseline,
                    start,
                    unavailable,
                    strength,
                    maximumMinutes,
                    "BALANCED",
                )
            )

    fun quality(plan: TrainingPlan) = plan.workouts().count { it.category() !in easy }

    fun weeks(plan: TrainingPlan): List<Pair<Double, Double>> =
        plan
            .workouts()
            .filter { it.category() != WorkoutCategory.RACE }
            .groupBy { it.date().toEpochDay() - (it.date().getDayOfWeek().getValue() - 1) }
            .entries
            .sortedBy { it.key }
            .map { it.value }
            .map { week ->
                (week.sumOf { it.distanceKm() ?: 0.0 }) to
                    (week
                        .filter { it.category() == WorkoutCategory.LONG_RUN }
                        .maxOfOrNull { it.distanceKm() ?: 0.0 } ?: 0.0)
            }
}
