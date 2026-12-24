package org.racedaydreams.domain.presentation

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.ExerciseMetadata
import org.racedaydreams.domain.strength.ExerciseMetadataCatalog
import org.racedaydreams.domain.strength.MuscleRegion
import org.racedaydreams.domain.strength.StrengthAchievements
import org.racedaydreams.domain.strength.StrengthAnalyticsEngine
import org.racedaydreams.domain.strength.StrengthAnalyticsEngine.Metric
import org.racedaydreams.domain.strength.StrengthSetFacts
import org.racedaydreams.domain.strength.TrainingClassification
import org.racedaydreams.domain.time.CalendarDates
import org.racedaydreams.domain.time.LocalDate

/**
 * One reporting period of strength training, for the Strength dashboard and the Progress Strength
 * view (0.25 Parts 8F.2 and 8F.3).
 *
 * Every figure comes from one [StrengthAnalyticsEngine.Snapshot] built once for the whole history;
 * switching period only filters it. The conventions are those of the engine
 * (docs/strength-coaching-0.25/ANALYTICS_CONVENTIONS.md):
 * - working sets exclude warm-ups, drop-set stages and mobility work;
 * - comparable volume adds only sets whose load meaning is known; "as recorded" load is separate;
 * - region counts overlap and are never summed into a set total; indirect is separate;
 * - a workout saved without a duration has no duration, not zero minutes;
 * - new PBs come from [StrengthAchievements], the rule Today uses.
 */
object StrengthReport {
    /** Reporting periods. Week-based periods end with the current (part-finished) week. */
    enum class Range(val label: String, val weeks: Int?) {
        WEEK("This week", 1),
        FOUR_WEEKS("4 weeks", 4),
        TWELVE_WEEKS("12 weeks", 12),
        SIX_MONTHS("6 months", 26),
        ONE_YEAR("12 months", 52),
        ALL("All", null),
    }

    /** Chart aggregation. Long periods use months or quarters so bars stay readable. */
    enum class Interval(val noun: String) {
        DAY("day"),
        WEEK("week"),
        MONTH("month"),
        QUARTER("quarter"),
    }

    data class Bucket(
        val start: LocalDate,
        val end: LocalDate,
        val workouts: Int,
        val workingSets: Int,
        /** Comparable external load, kg; null when no known-convention weighted set. */
        val volumeKg: Double?,
        /** Sum of recorded durations; null when no workout in the bucket has a duration. */
        val recordedMinutes: Long?,
        val workoutsWithoutDuration: Int,
        val newRecords: Int,
        /** Mean recorded effort (RPE, or 10 − RIR) of working sets; null when none has one. */
        val averageEffort: Double? = null,
        val effortSets: Int = 0,
    )

    /** One exercise's share of a region's work, for the region drill-down (0.31.1). */
    data class RegionContribution(
        val exerciseId: String,
        val name: String,
        val workingSets: Int,
        /** False when the region only assists in this exercise. */
        val direct: Boolean,
        /** Comparable external load of this exercise; null when its load is not comparable. */
        val volumeKg: Double?,
    )

    /** One region's exposure. Counts overlap between regions and are never summed. */
    data class RegionExposure(
        val region: MuscleRegion,
        val directSets: Int,
        val indirectSets: Int,
        /** Direct sets in the equivalent earlier period; null when not comparable. */
        val previousDirectSets: Int?,
        /** Workouts that trained the region directly. */
        val directWorkouts: Int,
        /** Direct exercises first, most sets first. */
        val contributions: List<RegionContribution> = emptyList(),
    )

    data class RoleShare(val role: ExerciseMetadata.Role, val label: String, val workingSets: Int)

    data class ImprovedExercise(
        val exerciseId: String,
        val name: String,
        val newRecords: Int,
        val lastDate: LocalDate,
    )

    data class Workout(
        val workoutId: String,
        val date: LocalDate,
        val exerciseNames: List<String>,
        val workingSets: Int,
        val durationMinutes: Long?,
        /** Comparable external load; null when no known-convention weighted set. */
        val volumeKg: Double?,
        val newRecords: Int,
    )

    class Report(
        val range: Range,
        val start: LocalDate,
        val end: LocalDate,
        /** Equivalent earlier period, or null for "All" or when history does not reach it. */
        val previousStart: LocalDate?,
        val previousEnd: LocalDate?,
        val interval: Interval,
        val workouts: Int,
        val previousWorkouts: Int?,
        val workingSets: Int,
        val previousWorkingSets: Int?,
        val dropStages: Int,
        val volumeKg: Metric<Double>,
        val previousVolumeKg: Metric<Double>?,
        val asRecordedVolumeKg: Metric<Double>,
        val achievements: List<StrengthAchievements.Achievement>,
        val previousAchievements: Int?,
        val buckets: List<Bucket>,
        /** Weeks of the period with at least one workout, and weeks in the period. */
        val activeWeeks: Int,
        val weeks: Int,
        val workoutsWithDuration: Int,
        val medianMinutes: Long?,
        val regions: List<RegionExposure>,
        val pushPull: StrengthAnalyticsEngine.Balance,
        val upperLower: StrengthAnalyticsEngine.Balance,
        val unilateralShare: Metric<Double>,
        val roles: List<RoleShare>,
        val exercises: List<StrengthAnalyticsEngine.ExerciseSummary>,
        val improved: List<ImprovedExercise>,
        val recent: List<Workout>,
        /** Exercises trained in the period that are custom or changed, so have no muscle data. */
        val unclassifiedSets: Int,
        /** Sum of recorded durations; null when no workout in the period has one. */
        val recordedMinutes: Long?,
        /** The earlier period's sum, only when every workout in both periods has a duration. */
        val previousMinutes: Long?,
        /** Mean of the recorded durations only; workouts without one are never counted as zero. */
        val averageMinutes: Long?,
        /** Mean recorded effort (RPE, or 10 − RIR) of the working sets that have one. */
        val averageEffort: Double?,
        val effortSets: Int,
        /** Exercises with a new PB in the earlier period; null when not comparable. */
        val previousImproved: Int?,
        /** Weeks in a row with a workout, up to now. This week counts once it has one. */
        val consecutiveWeeks: Int,
        /** More repetitions at a load already lifted, by exercise; not PBs. */
        val repetitionGains: List<ImprovedExercise>,
    ) {
        /** Working sets per workout; unavailable without a workout. */
        fun setsPerWorkout(): Metric<Double> =
            if (workouts == 0) Metric.unavailable("No workouts in the period.")
            else Metric.of(workingSets.toDouble() / workouts)

        fun workoutsWithoutDuration(): Int = workouts - workoutsWithDuration

        fun comparable(): Boolean = previousStart != null

        fun hasWorkouts(): Boolean = workouts > 0

        /** Workouts per week over the period; unavailable for an empty period. */
        fun perWeek(): Metric<Double> =
            if (weeks == 0) Metric.unavailable("No weeks in the period.")
            else Metric.of(workouts.toDouble() / weeks)

        /** Regions with direct work, most first. */
        fun trained(): List<RegionExposure> =
            regions.filter { it.directSets > 0 }.sortedByDescending { it.directSets }

        /** Regions with indirect involvement only. */
        fun indirectOnly(): List<RegionExposure> =
            regions.filter { it.directSets == 0 && it.indirectSets > 0 }

        /** Regions not trained directly or indirectly in the period. */
        fun untrained(): List<MuscleRegion> =
            MuscleRegion.entries.filter { region ->
                regions.none { it.region == region && (it.directSets + it.indirectSets) > 0 }
            }
    }

    private val roleLabels =
        linkedMapOf(
            ExerciseMetadata.Role.SQUAT to "Squat",
            ExerciseMetadata.Role.HINGE to "Hinge",
            ExerciseMetadata.Role.HIP_EXTENSION to "Hip extension",
            ExerciseMetadata.Role.UNILATERAL to "Single-leg",
            ExerciseMetadata.Role.HORIZONTAL_PUSH to "Horizontal push",
            ExerciseMetadata.Role.VERTICAL_PUSH to "Vertical push",
            ExerciseMetadata.Role.HORIZONTAL_PULL to "Horizontal pull",
            ExerciseMetadata.Role.VERTICAL_PULL to "Vertical pull",
            ExerciseMetadata.Role.CORE to "Core",
            ExerciseMetadata.Role.CARRY to "Carry",
            ExerciseMetadata.Role.POWER to "Power",
        )

    @JvmStatic fun roleLabel(role: ExerciseMetadata.Role): String? = roleLabels[role]

    private fun monday(date: LocalDate): LocalDate =
        date.minusDays((date.getDayOfWeek().getValue() - 1).toLong())

    private fun monthStart(date: LocalDate): LocalDate =
        CalendarDates.of(date.getYear(), date.getMonthValue(), 1)

    private fun quarterStart(date: LocalDate): LocalDate =
        CalendarDates.of(date.getYear(), (date.getMonthValue() - 1) / 3 * 3 + 1, 1)

    private fun plusMonths(date: LocalDate, months: Int): LocalDate {
        val index = date.getYear() * 12 + date.getMonthValue() - 1 + months
        return CalendarDates.of(index / 12, index % 12 + 1, 1)
    }

    private fun interval(range: Range, start: LocalDate, end: LocalDate): Interval =
        when (range) {
            Range.WEEK -> Interval.DAY
            Range.FOUR_WEEKS,
            Range.TWELVE_WEEKS,
            Range.SIX_MONTHS -> Interval.WEEK
            Range.ONE_YEAR -> Interval.MONTH
            Range.ALL -> {
                val days = end.toEpochDay() - start.toEpochDay()
                when {
                    days <= 7L * 26 -> Interval.WEEK
                    days <= 366L * 2 -> Interval.MONTH
                    else -> Interval.QUARTER
                }
            }
        }

    /** Bucket boundaries covering [start]..[end], each clamped to the period. */
    @JvmStatic
    fun boundaries(
        interval: Interval,
        start: LocalDate,
        end: LocalDate,
    ): List<Pair<LocalDate, LocalDate>> {
        val out = mutableListOf<Pair<LocalDate, LocalDate>>()
        var cursor =
            when (interval) {
                Interval.DAY -> start
                Interval.WEEK -> monday(start)
                Interval.MONTH -> monthStart(start)
                Interval.QUARTER -> quarterStart(start)
            }
        while (cursor.toEpochDay() <= end.toEpochDay()) {
            val next =
                when (interval) {
                    Interval.DAY -> cursor.plusDays(1)
                    Interval.WEEK -> cursor.plusDays(7)
                    Interval.MONTH -> plusMonths(cursor, 1)
                    Interval.QUARTER -> plusMonths(cursor, 3)
                }
            val first = if (cursor.toEpochDay() < start.toEpochDay()) start else cursor
            val last = next.minusDays(1).let { if (it.toEpochDay() > end.toEpochDay()) end else it }
            out += first to last
            cursor = next
        }
        return out
    }

    /** The period [range] covers, ending [today]. "All" starts at the first workout's Monday. */
    @JvmStatic
    fun window(
        range: Range,
        today: LocalDate,
        firstWorkout: LocalDate?,
    ): Pair<LocalDate, LocalDate> {
        val weeks = range.weeks
        if (weeks != null) return monday(today).plusWeeks(-(weeks - 1).toLong()) to today
        val first = firstWorkout?.takeIf { it.toEpochDay() <= today.toEpochDay() } ?: today
        return monday(first) to today
    }

    @JvmStatic
    fun build(snapshot: StrengthAnalyticsEngine.Snapshot, today: LocalDate, range: Range): Report {
        val (start, end) = window(range, today, snapshot.firstDate())
        val weeksInPeriod =
            ((monday(end).toEpochDay() - monday(start).toEpochDay()) / 7 + 1).toInt()
        val first = snapshot.firstDate()
        val previous: Pair<LocalDate, LocalDate>? =
            if (range == Range.ALL) null
            else {
                val shift = weeksInPeriod * 7L
                val candidate = start.minusDays(shift) to end.minusDays(shift)
                // Comparable only when recorded history reaches the start of the earlier period.
                candidate.takeIf { first != null && first.toEpochDay() <= it.first.toEpochDay() }
            }
        val current = snapshot.within(start, end)
        val earlier = previous?.let { snapshot.within(it.first, it.second) }
        val achievements = StrengthAchievements.between(snapshot.records, start, end)
        val interval = interval(range, start, end)

        val bounds = boundaries(interval, start, end)
        val parts = current.partition(bounds)
        val buckets =
            bounds.mapIndexed { index, (from, to) ->
                val part = parts[index]
                val durations = part.workouts.mapNotNull { it.durationMinutes }
                Bucket(
                    from,
                    to,
                    part.completedWorkouts(),
                    part.workingSets(),
                    part.comparableVolumeKg().value,
                    if (durations.isEmpty()) null else durations.sum(),
                    part.workouts.count { it.durationMinutes == null },
                    achievements.count { a ->
                        val date = a.date()!!
                        date.toEpochDay() >= from.toEpochDay() &&
                            date.toEpochDay() <= to.toEpochDay()
                    },
                    effort(part.facts),
                    effortCount(part.facts),
                )
            }

        val activeWeeks = current.workouts.map { monday(it.date).toEpochDay() }.distinct().size
        val durations = current.workouts.mapNotNull { it.durationMinutes }.sorted()
        val median =
            if (durations.isEmpty()) null
            else if (durations.size % 2 == 1) durations[durations.size / 2]
            else (durations[durations.size / 2 - 1] + durations[durations.size / 2]) / 2

        val direct = current.directRegionSets()
        val indirect = current.indirectRegionSets()
        val previousDirect = earlier?.directRegionSets()
        val directWorkouts = mutableMapOf<MuscleRegion, MutableSet<String>>()
        val summaries = current.exercises()
        val volumes = summaries.associate { it.exerciseId to it.loadVolumeKg }
        val contributions = mutableMapOf<MuscleRegion, MutableMap<String, RegionContribution>>()
        fun contribute(region: MuscleRegion, fact: StrengthSetFacts.SetFact, direct: Boolean) {
            val id = fact.exercise.id()
            val byExercise = contributions.getOrPut(region) { linkedMapOf() }
            val old = byExercise[id]
            byExercise[id] =
                old?.copy(workingSets = old.workingSets + 1)
                    ?: RegionContribution(id, fact.exercise.name(), 1, direct, volumes[id])
        }
        for (fact in current.facts) {
            if (!fact.working || !ExerciseCatalog.recognises(fact.exercise)) continue
            val stimulus = TrainingClassification.find(fact.exercise.id()) ?: continue
            for (region in stimulus.direct()) directWorkouts.getOrPut(region) { mutableSetOf() } +=
                fact.session.id()
            for (region in stimulus.direct()) contribute(region, fact, true)
            for (region in stimulus.indirect() - stimulus.direct()) contribute(region, fact, false)
        }
        val regions =
            MuscleRegion.entries.map {
                RegionExposure(
                    it,
                    direct[it] ?: 0,
                    indirect[it] ?: 0,
                    previousDirect?.let { map -> map[it] ?: 0 },
                    directWorkouts[it]?.size ?: 0,
                    contributions[it]
                        ?.values
                        ?.sortedWith(
                            compareByDescending<RegionContribution> { row -> row.direct }
                                .thenByDescending { row -> row.workingSets }
                                .thenBy { row -> row.name }
                        )
                        .orEmpty(),
                )
            }

        val roleCounts = mutableMapOf<ExerciseMetadata.Role, Int>()
        var unclassified = 0
        for (fact in current.facts) {
            if (!fact.working) continue
            val meta =
                ExerciseMetadataCatalog.find(fact.exercise.id())?.takeIf {
                    ExerciseCatalog.recognises(fact.exercise)
                }
            if (meta == null || TrainingClassification.find(fact.exercise.id()) == null) {
                unclassified++
                continue
            }
            val role = meta.primaryRole()
            if (role in roleLabels) roleCounts[role] = (roleCounts[role] ?: 0) + 1
        }
        val roles =
            roleLabels.keys
                .filter { (roleCounts[it] ?: 0) > 0 }
                .map { RoleShare(it, roleLabels.getValue(it), roleCounts.getValue(it)) }
                .sortedByDescending { it.workingSets }

        val improved = byExercise(achievements)
        val earlierRecords =
            previous?.let { StrengthAchievements.between(snapshot.records, it.first, it.second) }
        val fullyTimed =
            durations.isNotEmpty() &&
                durations.size == current.workouts.size &&
                earlier != null &&
                earlier.workouts.isNotEmpty() &&
                earlier.workouts.all { it.durationMinutes != null }

        val recent =
            current.workouts.reversed().take(5).map { point ->
                val part = current.facts.filter { it.session.id() == point.workoutId }
                val known =
                    part.filter {
                        it.strength &&
                            !it.set.warmUp() &&
                            it.externalLoadKg != null &&
                            it.loadBasis != StrengthSetFacts.LoadBasis.AS_RECORDED
                    }
                Workout(
                    point.workoutId,
                    point.date,
                    part.filter { it.strength }.map { it.exercise.name() }.distinct(),
                    point.workingSets,
                    point.durationMinutes,
                    known.takeIf { it.isNotEmpty() }?.sumOf { it.externalLoadKg!! },
                    achievements.count { it.workoutId() == point.workoutId },
                )
            }

        return Report(
            range = range,
            start = start,
            end = end,
            previousStart = previous?.first,
            previousEnd = previous?.second,
            interval = interval,
            workouts = current.completedWorkouts(),
            previousWorkouts = earlier?.completedWorkouts(),
            workingSets = current.workingSets(),
            previousWorkingSets = earlier?.workingSets(),
            dropStages = current.dropStages(),
            volumeKg = current.comparableVolumeKg(),
            previousVolumeKg = earlier?.comparableVolumeKg(),
            asRecordedVolumeKg = current.asRecordedVolumeKg(),
            achievements = achievements,
            previousAchievements = earlierRecords?.size,
            buckets = buckets,
            activeWeeks = activeWeeks,
            weeks = weeksInPeriod,
            workoutsWithDuration = durations.size,
            medianMinutes = median,
            regions = regions,
            pushPull = current.pushPull(),
            upperLower = current.upperLower(),
            unilateralShare = current.unilateralShare(),
            roles = roles,
            exercises = summaries,
            improved = improved,
            recent = recent,
            unclassifiedSets = unclassified,
            recordedMinutes = durations.takeIf { it.isNotEmpty() }?.sum(),
            previousMinutes =
                if (fullyTimed) earlier?.workouts?.sumOf { it.durationMinutes ?: 0L } else null,
            averageMinutes =
                durations
                    .takeIf { it.isNotEmpty() }
                    ?.let { kotlin.math.round(it.sum().toDouble() / it.size).toLong() },
            averageEffort = effort(current.facts),
            effortSets = effortCount(current.facts),
            previousImproved = earlierRecords?.let(StrengthAchievements::exercises),
            consecutiveWeeks = consecutiveWeeks(snapshot, today),
            repetitionGains =
                byExercise(StrengthAchievements.repetitionGains(snapshot.records, start, end)),
        )
    }

    private fun byExercise(
        achievements: List<StrengthAchievements.Achievement>
    ): List<ImprovedExercise> =
        achievements
            .groupBy { it.exerciseId() }
            .map { (id, list) ->
                ImprovedExercise(
                    id,
                    list.last().exerciseName(),
                    list.size,
                    list.maxBy { it.date()!!.toEpochDay() }.date()!!,
                )
            }
            .sortedWith(
                compareByDescending<ImprovedExercise> { it.newRecords }
                    .thenByDescending { it.lastDate.toEpochDay() }
                    .thenBy { it.name }
            )

    private fun efforts(facts: List<StrengthSetFacts.SetFact>): List<Double> =
        facts.filter { it.working }.mapNotNull { it.set.coachingRpe() }

    private fun effortCount(facts: List<StrengthSetFacts.SetFact>): Int = efforts(facts).size

    private fun effort(facts: List<StrengthSetFacts.SetFact>): Double? =
        efforts(facts).takeIf { it.isNotEmpty() }?.average()

    private fun consecutiveWeeks(
        snapshot: StrengthAnalyticsEngine.Snapshot,
        today: LocalDate,
    ): Int {
        val trained =
            snapshot.workouts
                .filter { it.date.toEpochDay() <= today.toEpochDay() }
                .mapTo(HashSet()) { monday(it.date).toEpochDay() }
        val current = monday(today).toEpochDay()
        // An unfinished week without a workout yet does not end a run of weeks.
        var week = if (current in trained) current else current - 7
        var count = 0
        while (week in trained) {
            count++
            week -= 7
        }
        return count
    }
}
