package org.racedaydreams.domain.presentation

import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.activity.ActivityDates
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.PhysicalRunSessions
import org.racedaydreams.domain.activity.RecordedWeek
import org.racedaydreams.domain.activity.RecordedWeekAggregation
import org.racedaydreams.domain.activity.RecordingEvidence
import org.racedaydreams.domain.coaching.WorkoutDecision
import org.racedaydreams.domain.strength.ConditioningAnalytics
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.ExerciseMetadata
import org.racedaydreams.domain.strength.ExerciseMetadataCatalog
import org.racedaydreams.domain.strength.StrengthAchievements
import org.racedaydreams.domain.strength.StrengthExercise
import org.racedaydreams.domain.strength.StrengthRecordPolicy
import org.racedaydreams.domain.strength.StrengthRecords
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.strength.StrengthSetFacts
import org.racedaydreams.domain.strength.StrengthVolume
import org.racedaydreams.domain.time.CalendarDates
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.Instants
import org.racedaydreams.domain.time.LocalDate

/**
 * Read-only overview projections for the Progress and Strength dashboards.
 *
 * Every figure is derived from recorded evidence through the existing shared calculations
 * ([RecordedWeekAggregation], [StrengthVolume], [StrengthRecords], [StrengthRecordPolicy]) and the
 * calendar's existing plan-link rules; nothing here estimates missing measurements, changes plans
 * or writes data. A `null` value means there is not enough recorded evidence and must be shown as
 * such, never as zero.
 *
 * Work is bounded: each call filters the already-loaded summaries once by date and never reads
 * route points or other retained detail.
 */
object DashboardAnalytics {
    /** Reporting periods. Each is a whole number of calendar weeks ending with this week. */
    enum class Period(val label: String, val weeks: Int) {
        /** 0.31.1: Monday to today, compared with the same days last week. */
        THIS_WEEK("This week", 1),
        FOUR_WEEKS("4 weeks", 4),
        TWELVE_WEEKS("12 weeks", 12),
        SIX_MONTHS("6 months", 26),
        ONE_YEAR("1 year", 52);

        /** What a change is measured against: "previous 4 weeks" or "same days last week". */
        val previousLabel: String
            get() = if (this == THIS_WEEK) "same days last week" else "previous $label"

        /** For "no earlier … to compare". */
        val earlierLabel: String
            get() = if (this == THIS_WEEK) "week" else label

        companion object {
            /** Periods long enough for week-by-week charts. */
            val trends: List<Period> = entries.filter { it != THIS_WEEK }
        }
    }

    /** Inclusive calendar-date range. */
    data class Window(val start: LocalDate, val end: LocalDate) {
        fun contains(date: LocalDate): Boolean =
            date.toEpochDay() >= start.toEpochDay() && date.toEpochDay() <= end.toEpochDay()

        fun days(): Int = (end.toEpochDay() - start.toEpochDay() + 1).toInt()
    }

    private fun before(a: LocalDate, b: LocalDate): Boolean = a.toEpochDay() < b.toEpochDay()

    fun monday(date: LocalDate): LocalDate =
        date.minusDays((date.getDayOfWeek().getValue() - 1).toLong())

    /**
     * The selected period: Monday [Period.weeks] − 1 weeks ago through today (week in progress).
     */
    fun window(period: Period, today: LocalDate): Window =
        Window(monday(today).plusWeeks(-(period.weeks - 1).toLong()), today)

    /**
     * The equivalent earlier period: the same number of days, ending on the same weekday, so a
     * part-finished current week is only ever compared with the same part of an earlier week.
     */
    fun previousWindow(period: Period, today: LocalDate): Window {
        val shift = period.weeks * 7L
        val current = window(period, today)
        return Window(current.start.minusDays(shift), current.end.minusDays(shift))
    }

    /** Planned-session outcomes using the calendar's existing link and decision rules. */
    data class PlanCompletion(
        /** Sessions whose date has passed, plus any already completed today. */
        val due: Int,
        val completed: Int,
        val skipped: Int,
        /** Due, not completed and not skipped by choice. */
        val missed: Int,
    )

    /**
     * Running plan completion in [window]: a planned run is complete when an activity is linked to
     * it (the calendar rule, even if recorded on another day); a latest "skipped" decision counts
     * as skipped; a "moved" decision dates it on its new day. Today's open sessions are not yet
     * due.
     */
    fun planCompletion(
        workouts: List<PlannedWorkout>,
        activities: List<ActivityRecord>,
        decisions: List<WorkoutDecision>,
        window: Window,
        today: LocalDate,
    ): PlanCompletion {
        val linked = activities.mapNotNull { it.plannedWorkoutId() }.toSet()
        val latest = HashMap<String, WorkoutDecision>()
        for (d in decisions) {
            val old = latest[d.workoutId()]
            if (old == null || old.at().isBefore(d.at())) latest[d.workoutId()] = d
        }
        var due = 0
        var completed = 0
        var skipped = 0
        // Skipping a workout removes it from the next plan version, so a skipped workout is
        // usually absent from [workouts]. Its decision keeps the workout's original date: count
        // it from there (audit B-06). Due and completed figures are unchanged.
        val present = workouts.mapTo(HashSet()) { it.id() }
        skipped += skippedDays(workouts, latest.values, linked, window) { it !in present }
        for (w in workouts.distinctBy { it.id() }) {
            val decision = latest[w.id()]
            val date =
                if (decision?.kind() == WorkoutDecision.Kind.MOVED) decision.movedTo() ?: w.date()
                else w.date()
            if (!window.contains(date)) continue
            when {
                w.id() in linked -> {
                    due++
                    completed++
                }
                decision?.kind() == WorkoutDecision.Kind.SKIPPED -> skipped++
                before(date, today) -> due++
            }
        }
        return PlanCompletion(due, completed, skipped, due - completed)
    }

    /**
     * Days with a skipped run. A rebuilt plan gives the run of a day a new identity, and rest that
     * was accepted before is applied to it again, so one skipped day can hold several decisions. A
     * day the plan asks for again is not skipped.
     */
    private fun skippedDays(
        workouts: List<PlannedWorkout>,
        latest: Collection<WorkoutDecision>,
        linked: Set<String>,
        window: Window,
        counts: (String) -> Boolean,
    ): Int {
        val decided = latest.associateBy { it.workoutId() }
        val asked =
            workouts.filter { decided[it.id()] == null }.mapTo(HashSet()) { it.date().toEpochDay() }
        return latest
            .filter {
                it.kind() == WorkoutDecision.Kind.SKIPPED &&
                    counts(it.workoutId()) &&
                    it.workoutId() !in linked &&
                    window.contains(it.originalDate()) &&
                    it.originalDate().toEpochDay() !in asked
            }
            .distinctBy { it.originalDate().toEpochDay() }
            .size
    }

    /**
     * Gym programme completion in [window]: a scheduled session is complete when the existing gym
     * link associates it with a retained actual workout (the calendar rule). A session in [rested]
     * was replaced by rest the athlete accepted, so it is skipped by choice and never missed.
     */
    fun programmeCompletion(
        scheduled: List<Pair<String, LocalDate>>,
        completedIds: Set<String>,
        window: Window,
        today: LocalDate,
        rested: Set<String> = emptySet(),
    ): PlanCompletion {
        var due = 0
        var completed = 0
        var skipped = 0
        for ((id, date) in scheduled.distinctBy { it.first }) {
            if (!window.contains(date)) continue
            if (id in completedIds) {
                due++
                completed++
            } else if (id in rested) skipped++ else if (before(date, today)) due++
        }
        return PlanCompletion(due, completed, skipped, due - completed)
    }

    data class RecentRun(
        val activityId: String,
        val date: LocalDate,
        val distanceMetres: Double?,
        /** Moving pace from recorded moving time; null when either measurement is missing. */
        val movingSecondsPerKm: Double?,
        val planned: Boolean,
    )

    /**
     * Why runs in a window add nothing to its distance (0.31.1), so a screen can say what is
     * missing instead of only "Not recorded". Each run without a counted distance is in exactly one
     * group.
     */
    data class DistanceGaps(
        /** The app, watch or manual entry that supplied the run gave no distance. */
        val notSupplied: Int = 0,
        /** GPS was incomplete, so Race Day Dreams did not count a distance. */
        val incompleteGps: Int = 0,
        /** An imported distance no run could cover in its time (PA26-017). */
        val implausible: Int = 0,
    ) {
        fun total(): Int = notSupplied + incompleteGps + implausible
    }

    /** The distance a run contributes to totals, or null when it has none that can count. */
    fun countedDistance(activity: ActivityRecord): Double? =
        activity.distanceMetres()?.takeUnless { RecordingEvidence.implausibleSummary(activity) }

    /**
     * Running time of one run: its recorded moving time, or its whole duration (pauses included)
     * when no moving time was recorded. Every running time shown uses this rule.
     */
    fun runningSeconds(activity: ActivityRecord): Double =
        (activity.movingTime()?.takeIf { it.toMillis() > 0 } ?: activity.elapsedTime()).toMillis() /
            1000.0

    /**
     * Average pace from compatible totals: total time ÷ total distance, never an average of paces.
     * Moving time is used for the runs that recorded it. Only when none did is the whole duration
     * used, which [includesPauses] then says; the two are never mixed in one figure.
     */
    data class AveragePace(val secondsPerKm: Double, val runs: Int, val includesPauses: Boolean)

    fun averagePace(runs: List<ActivityRecord>): AveragePace? {
        val measured = runs.filter { (countedDistance(it) ?: 0.0) > 0.0 }
        val moving = measured.filter { (it.movingTime()?.toMillis() ?: 0L) > 0L }
        val used = moving.ifEmpty { measured }
        if (used.isEmpty()) return null
        val metres = used.sumOf { requireNotNull(countedDistance(it)) }
        return AveragePace(
            used.sumOf(::runningSeconds) / (metres / 1000.0),
            used.size,
            moving.isEmpty(),
        )
    }

    /** Totals over recorded runs in one window. */
    data class RunTotals(
        val runs: Int,
        val runningDays: Int,
        /** Sum of known distances; null when no run in the window has a distance. */
        val distanceMetres: Double?,
        val missingDistance: Int,
        /** Runs with both a positive distance and recorded moving time. */
        val pacedRuns: Int,
        /** Total moving time ÷ total distance of [pacedRuns]; never elapsed time. */
        val movingSecondsPerKm: Double?,
        val longestMetres: Double?,
        val longestActivityId: String?,
        val longestDate: LocalDate?,
        /** Sum of [runningSeconds]; null when there is no run. */
        val runningSeconds: Double? = null,
        /** Runs whose time includes pauses because no moving time was recorded. */
        val wholeDurationRuns: Int = 0,
        val averagePace: AveragePace? = null,
        /** Recorded run averages weighted by each run's time; null when no run has heart rate. */
        val averageHeartRate: Double? = null,
        val heartRateRuns: Int = 0,
        /** Sum of recorded gains; null when no run recorded elevation, which is not zero. */
        val elevationGainMetres: Double? = null,
        val elevationRuns: Int = 0,
        val distanceGaps: DistanceGaps = DistanceGaps(),
    )

    /** One day of the current Monday–Sunday week. */
    data class RunDay(
        val date: LocalDate,
        val runs: Int,
        /** Counted distance; null when the day has runs but none has a usable distance. */
        val distanceMetres: Double?,
        val upcoming: Boolean,
    )

    /**
     * The current Monday–Sunday week of the running plan, using the calendar's link and decision
     * rules. [targetMetres] exists only when every planned run gives a distance; a plan with timed
     * runs has no honest distance total.
     */
    data class PlannedWeek(
        val sessions: Int,
        val completed: Int,
        /** Not completed, dated today or later. */
        val remaining: Int,
        val targetMetres: Double?,
        /** Distance run while the plan applied, or for one of its runs. */
        val metres: Double = 0.0,
        /** The day the plan began, when that was inside this week. */
        val since: LocalDate? = null,
        /** Runs this week that belong to no planned run. */
        val unplanned: Int = 0,
        /** Planned runs the athlete chose to skip or replace with rest. */
        val skipped: Int = 0,
    )

    fun plannedWeek(
        workouts: List<PlannedWorkout>,
        activities: List<ActivityRecord>,
        decisions: List<WorkoutDecision>,
        today: LocalDate,
        /** When the plan began, if that was inside this week. */
        began: PlanSchedule.Period? = null,
    ): PlannedWeek? {
        val start = monday(today)
        val week = Window(start, start.plusDays(6))
        val linked = activities.mapNotNull { it.plannedWorkoutId() }.toSet()
        val latest = HashMap<String, WorkoutDecision>()
        for (d in decisions) {
            val old = latest[d.workoutId()]
            if (old == null || old.at().isBefore(d.at())) latest[d.workoutId()] = d
        }
        var completed = 0
        var remaining = 0
        val due = mutableListOf<PlannedWorkout>()
        val skipped = skippedDays(workouts, latest.values, linked, week) { true }
        for (w in workouts.distinctBy { it.id() }) {
            val decision = latest[w.id()]
            val done = w.id() in linked
            if (!done && decision?.kind() == WorkoutDecision.Kind.SKIPPED) continue
            val date =
                if (decision?.kind() == WorkoutDecision.Kind.MOVED) decision.movedTo() ?: w.date()
                else w.date()
            if (!week.contains(date)) continue
            due += w
            if (done) completed++ else if (!before(date, today)) remaining++
        }
        if (due.isEmpty()) return null
        val metres = due.map { it.distanceKm()?.takeIf { km -> km > 0.0 }?.times(1000.0) }
        val dueIds = due.map { it.id() }.toSet()
        val covered =
            org.racedaydreams.domain.activity.PhysicalRunSessions.counted(activities).filter {
                week.contains(org.racedaydreams.domain.activity.ActivityDates.localDate(it)) &&
                    (began == null ||
                        !it.start().isBefore(began.since) ||
                        it.plannedWorkoutId() in dueIds)
            }
        return PlannedWeek(
            due.size,
            completed,
            remaining,
            if (metres.any { it == null }) null else metres.sumOf { requireNotNull(it) },
            covered.sumOf { countedDistance(it) ?: 0.0 },
            began?.from,
            covered.count { it.plannedWorkoutId() == null },
            skipped,
        )
    }

    data class Running(
        val period: Period,
        val window: Window,
        val previousWindow: Window,
        /** Monday to today; [weekDays] says how much of the week has elapsed. */
        val weekToDate: RunTotals,
        /** Last week's Monday to the same weekday, for a like-for-like partial-week comparison. */
        val sameDaysLastWeek: RunTotals,
        val weekDays: Int,
        val current: RunTotals,
        val previous: RunTotals,
        /**
         * Whether recorded history covers the whole earlier period, so a comparison is meaningful.
         */
        val comparable: Boolean,
        /** Oldest first; one entry per week of the period, the last still in progress. */
        val weeklyTrend: List<RecordedWeek>,
        val recentRuns: List<RecentRun>,
        /** Monday to Sunday of the current week, whatever the period. */
        val weekByDay: List<RunDay> = emptyList(),
    ) {
        fun hasAnyRun(): Boolean = current.runs > 0 || recentRuns.isNotEmpty()
    }

    private fun totals(dated: List<Pair<ActivityRecord, LocalDate>>, window: Window): RunTotals {
        val inside = dated.filter { window.contains(it.second) }
        var known = 0.0
        var measured = 0
        var paceSeconds = 0.0
        var paceMetres = 0.0
        var paced = 0
        var longest: Pair<ActivityRecord, LocalDate>? = null
        for (pair in inside) {
            val activity = pair.first
            // The same rule as the weekly chart, so a headline never disagrees with its bars.
            val metres = countedDistance(activity) ?: continue
            known += metres
            measured++
            if (longest == null || metres > requireNotNull(countedDistance(longest.first)))
                longest = pair
            val moving = activity.movingTime() ?: continue
            if (metres <= 0.0 || moving.toMillis() <= 0) continue
            paceSeconds += moving.toMillis() / 1000.0
            paceMetres += metres
            paced++
        }
        val runs = inside.map { it.first }
        val withHeart = runs.filter { it.averageHeartRate() != null }
        val climbs = runs.mapNotNull { it.elevationGainMetres() }
        return RunTotals(
            runs = inside.size,
            runningDays = inside.map { it.second }.distinct().size,
            distanceMetres = if (measured > 0) known else null,
            missingDistance = inside.size - measured,
            pacedRuns = paced,
            movingSecondsPerKm = if (paced > 0) paceSeconds / (paceMetres / 1000.0) else null,
            longestMetres = longest?.first?.distanceMetres(),
            longestActivityId = longest?.first?.id(),
            longestDate = longest?.second,
            runningSeconds = runs.takeIf { it.isNotEmpty() }?.sumOf(::runningSeconds),
            wholeDurationRuns = runs.count { (it.movingTime()?.toMillis() ?: 0L) <= 0L },
            averagePace = averagePace(runs),
            averageHeartRate =
                withHeart
                    .takeIf { it.isNotEmpty() }
                    ?.let { list ->
                        list.sumOf { requireNotNull(it.averageHeartRate()) * runningSeconds(it) } /
                            list.sumOf(::runningSeconds)
                    },
            heartRateRuns = withHeart.size,
            elevationGainMetres = climbs.takeIf { it.isNotEmpty() }?.sum(),
            elevationRuns = climbs.size,
            distanceGaps = distanceGaps(runs),
        )
    }

    fun distanceGaps(runs: List<ActivityRecord>): DistanceGaps {
        val missing = runs.filter { countedDistance(it) == null }
        val implausible = missing.count { it.distanceMetres() != null }
        val gps = missing.count { it.distanceMetres() == null && RecordingEvidence.limited(it) }
        return DistanceGaps(missing.size - implausible - gps, gps, implausible)
    }

    private fun weekByDay(
        dated: List<Pair<ActivityRecord, LocalDate>>,
        today: LocalDate,
    ): List<RunDay> {
        val start = monday(today)
        return (0 until 7).map { offset ->
            val date = start.plusDays(offset.toLong())
            val runs = dated.filter { it.second == date }.map { it.first }
            val known = runs.mapNotNull(::countedDistance)
            RunDay(
                date,
                runs.size,
                if (runs.isNotEmpty() && known.isEmpty()) null else known.sum(),
                before(today, date),
            )
        }
    }

    fun running(
        activities: List<ActivityRecord>,
        today: LocalDate,
        period: Period,
        displayDate: (Instant) -> LocalDate,
    ): Running {
        val window = window(period, today)
        val previous = previousWindow(period, today)
        val counted = PhysicalRunSessions.counted(activities)
        val dated =
            counted
                .map { it to ActivityDates.localDate(it, displayDate) }
                .filter { !before(today, it.second) }
        val weekStart = monday(today)
        val weekDays = (today.toEpochDay() - weekStart.toEpochDay() + 1).toInt()
        val earliest = dated.minOfOrNull { it.second.toEpochDay() }
        val recent =
            dated
                .sortedWith(
                    compareByDescending<Pair<ActivityRecord, LocalDate>> { it.first.start() }
                        .thenBy { it.first.id() }
                )
                .take(3)
                .map { (activity, date) ->
                    val metres = countedDistance(activity)
                    val moving = activity.movingTime()
                    RecentRun(
                        activity.id(),
                        date,
                        metres,
                        if (metres != null && metres > 0 && moving != null && moving.toMillis() > 0)
                            moving.toMillis() / metres
                        else null,
                        activity.plannedWorkoutId() != null,
                    )
                }
        return Running(
            period = period,
            window = window,
            previousWindow = previous,
            weekToDate = totals(dated, Window(weekStart, today)),
            sameDaysLastWeek = totals(dated, Window(weekStart.minusDays(7), today.minusDays(7))),
            weekDays = weekDays,
            current = totals(dated, window),
            previous = totals(dated, previous),
            comparable = earliest != null && earliest <= previous.start.toEpochDay(),
            weeklyTrend =
                RecordedWeekAggregation.weeklyCounted(counted, today, period.weeks) {
                    ActivityDates.localDate(it, displayDate)
                },
            recentRuns = recent,
            weekByDay = weekByDay(dated, today),
        )
    }

    /** Broad display groups over the existing exercise metadata areas. */
    enum class MuscleGroup(val label: String) {
        LEGS("Legs"),
        CHEST("Chest"),
        BACK("Back"),
        SHOULDERS("Shoulders"),
        ARMS("Arms"),
        CORE("Core"),
        OTHER("Other"),
    }

    fun muscleGroup(area: ExerciseMetadata.BodyArea): MuscleGroup =
        when (area.name) {
            "QUADS",
            "HAMSTRINGS",
            "GLUTES",
            "CALVES",
            "LOWER_LEG",
            "HIP_ADDUCTORS",
            "HIP_FLEXORS" -> MuscleGroup.LEGS
            "CHEST" -> MuscleGroup.CHEST
            "UPPER_BACK",
            "LATS" -> MuscleGroup.BACK
            // NECK (0.24 7C) sits with the upper trapezius / shoulder girdle display group.
            "SHOULDERS",
            "NECK" -> MuscleGroup.SHOULDERS
            "BICEPS",
            "TRICEPS",
            "FOREARMS" -> MuscleGroup.ARMS
            "TRUNK" -> MuscleGroup.CORE
            else -> MuscleGroup.OTHER
        }

    /**
     * Recorded workload for one group. [primarySets] are equal shares of working sets between an
     * exercise's primary areas (so they add up to the classified total). [secondarySets] counts
     * working sets that involve the group only secondarily; they are never added to the total.
     */
    data class GroupWorkload(
        val group: MuscleGroup,
        val primarySets: Double,
        val secondarySets: Int,
    )

    /** The best existing estimate in one week, with the recorded set it came from. */
    data class OneRepMaxPoint(
        val weekStart: LocalDate,
        val kilograms: Double?,
        val sessionId: String? = null,
        val date: LocalDate? = null,
        val setKilograms: Double? = null,
        val reps: Int? = null,
        /** Working sets of the exercise that week the existing estimate applies to. */
        val qualifyingSets: Int = 0,
    )

    /** An actual recorded working set (not an estimate). */
    data class RecordedSet(
        val sessionId: String,
        val date: LocalDate,
        val kilograms: Double,
        val reps: Int,
    )

    /** Recorded training volume (load × repetitions) of one exercise in a period. */
    data class ExerciseVolume(
        val exerciseId: String,
        val name: String,
        /** External load × repetitions for sets with a known load convention (0.25 Part 8C). */
        val loadVolumeKg: Double,
        val workingSets: Int,
        /** Recorded weight × repetitions for sets whose convention is unknown; kept separate. */
        val asRecordedVolumeKg: Double? = null,
    )

    data class RecentWorkout(
        val sessionId: String,
        val date: LocalDate,
        val exerciseNames: List<String>,
        val workingSets: Int,
        /**
         * Sum of load × repetitions for weighted load/rep working sets; null when none apply. Kept
         * for optional advanced analytics; not shown on the default dashboards (Piece 2).
         */
        val loadVolumeKg: Double?,
        /** The heaviest weighted working set actually lifted; null when none applies. */
        val topSet: TopSet? = null,
        /**
         * Recorded weight × repetitions for sets saved without a load convention (mostly before
         * 0.24), where the weight may mean one dumbbell or the pair. Never added to [loadVolumeKg].
         */
        val asRecordedVolumeKg: Double? = null,
    )

    /** One actual recorded set: the exercise, its load and its repetitions. */
    data class TopSet(val exerciseName: String, val kilograms: Double, val reps: Int)

    data class Strength(
        val period: Period,
        val window: Window,
        val previousWindow: Window,
        /** Oldest first; one entry per week of the period, the last still in progress. */
        val weeks: List<StrengthVolume.Week>,
        val workouts: Int,
        val workingSets: Int,
        /** Working sets in the equivalent earlier period; null when history does not cover it. */
        val previousWorkingSets: Int?,
        /**
         * Improvements to recorded bests (not estimates) in the period: distinct (record type,
         * workout) pairs that beat an earlier best. One workout can contribute several (e.g. a
         * heavier load on two lifts); successive better sets of one record in a workout count once.
         */
        val recordImprovements: Int,
        /** Exercises with at least one working set the existing estimate applies to. */
        val eligibleExercises: List<StrengthExercise>,
        val trendExercise: StrengthExercise?,
        val oneRepMaxTrend: List<OneRepMaxPoint>,
        /** Heaviest actual working set of [trendExercise] in the period. */
        val heaviestSet: RecordedSet?,
        /** Largest primary share first; groups with only secondary involvement follow. */
        val muscleGroups: List<GroupWorkload>,
        val unclassifiedSets: Int,
        val recentWorkouts: List<RecentWorkout>,
        // Presentation groupings of the same recorded data (V3 charts); no new formula.
        /** Heaviest actual working set of [trendExercise] in each week; null when none. */
        val heaviestByWeek: List<RecordedSet?> = emptyList(),
        /** Load × repetitions of weighted load/rep working sets per week; null when none apply. */
        val volumeByWeek: List<Double?> = emptyList(),
        /**
         * The same volume over the equivalent earlier period; null when history does not cover it.
         */
        val previousVolume: Double? = null,
        /** Largest first; only exercises with load × repetitions volume in the period. */
        val volumeByExercise: List<ExerciseVolume> = emptyList(),
        /**
         * Primary set shares per group in the earlier period; empty when history does not cover it.
         */
        val previousGroupSets: Map<MuscleGroup, Double> = emptyMap(),
        /** Exercise names with each group as a primary area, in the period. */
        val groupExercises: Map<MuscleGroup, List<String>> = emptyMap(),
        /** The workouts of each week, newest first, with their working sets and volume. */
        val workoutsByWeek: List<List<RecentWorkout>> = emptyList(),
    ) {
        fun hasAnyWorkout(): Boolean = workouts > 0 || recentWorkouts.isNotEmpty()

        fun classifiedSets(): Double = muscleGroups.sumOf { it.primarySets }
    }

    private fun dateOf(session: StrengthSession) =
        CalendarDates.atOffset(session.startedAt(), session.offset())

    /** Metadata only for unchanged catalogue exercises, exactly as [StrengthVolume] classifies. */
    private fun metadata(exercise: StrengthExercise): ExerciseMetadata? {
        val canonical = ExerciseCatalog.definition(exercise.id())
        return if (canonical != null && ExerciseCatalog.recognises(exercise))
            ExerciseMetadataCatalog.find(exercise.id())
        else null
    }

    fun strength(
        sessions: List<StrengthSession>,
        today: LocalDate,
        asOf: Instant,
        period: Period,
        trendExerciseId: String? = null,
    ): Strength {
        val window = window(period, today)
        val previous = previousWindow(period, today)
        val counted = sessions.filter { !it.startedAt().isAfter(asOf) }.distinctBy { it.id() }
        val weeks = StrengthVolume.weekly(counted, window.start, period.weeks, asOf)
        val shiftedAsOf = Instants.ofEpochSecond(asOf.getEpochSecond() - period.weeks * 7L * 86_400)
        val previousWeeks =
            StrengthVolume.weekly(counted, previous.start, period.weeks, shiftedAsOf)
        val earliest = counted.minOfOrNull { dateOf(it).toEpochDay() }
        val inPeriod = counted.filter { window.contains(dateOf(it)) }

        // 0.25 Part 8F: the shared new-PB rule (StrengthAchievements), as on Today and Progress.
        val improved =
            StrengthAchievements.between(
                StrengthRecords.progression(counted, asOf),
                window.start,
                window.end,
            )

        val eligibleSets = mutableMapOf<String, Int>()
        val exercises = mutableMapOf<String, StrengthExercise>()
        for (session in inPeriod) for (block in session.exercises()) for (set in block.sets()) {
            if (!set.countsAsWorkingSet()) continue
            if (StrengthRecordPolicy.estimatedOneRepMax(block.exercise(), set) == null) continue
            val id = block.exercise().id()
            eligibleSets[id] = (eligibleSets[id] ?: 0) + 1
            exercises[id] = block.exercise()
        }
        val eligible =
            eligibleSets.entries
                .sortedWith(
                    compareByDescending<Map.Entry<String, Int>> { it.value }
                        .thenBy { requireNotNull(exercises[it.key]).name() }
                )
                .map { requireNotNull(exercises[it.key]) }
        val trendId = trendExerciseId?.takeIf { it in exercises } ?: eligible.firstOrNull()?.id()

        val bestByWeek = arrayOfNulls<OneRepMaxPoint>(period.weeks)
        val qualifyingByWeek = IntArray(period.weeks)
        val heaviestByWeek = arrayOfNulls<RecordedSet>(period.weeks)
        var heaviest: RecordedSet? = null
        if (trendId != null)
            for (session in inPeriod.sortedBy { it.startedAt() }) {
                val date = dateOf(session)
                val index = ((date.toEpochDay() - window.start.toEpochDay()) / 7).toInt()
                for (block in session.exercises()) {
                    if (block.exercise().id() != trendId) continue
                    for (set in block.sets()) {
                        if (!set.countsAsWorkingSet()) continue
                        if (
                            block.exercise().mode() == StrengthExercise.Mode.WEIGHTED &&
                                block.exercise().measurement() ==
                                    StrengthExercise.MeasurementProfile.LOAD_REPS &&
                                (heaviest == null || set.kilograms() > heaviest.kilograms)
                        )
                            heaviest = RecordedSet(session.id(), date, set.kilograms(), set.reps())
                        if (
                            block.exercise().mode() == StrengthExercise.Mode.WEIGHTED &&
                                block.exercise().measurement() ==
                                    StrengthExercise.MeasurementProfile.LOAD_REPS &&
                                (heaviestByWeek[index] == null ||
                                    set.kilograms() >
                                        requireNotNull(heaviestByWeek[index]).kilograms)
                        )
                            heaviestByWeek[index] =
                                RecordedSet(session.id(), date, set.kilograms(), set.reps())
                        val estimate =
                            StrengthRecordPolicy.estimatedOneRepMax(block.exercise(), set)
                                ?: continue
                        qualifyingByWeek[index]++
                        val best = bestByWeek[index]
                        if (best?.kilograms == null || estimate > best.kilograms)
                            bestByWeek[index] =
                                OneRepMaxPoint(
                                    requireNotNull(weeks[index].monday()),
                                    estimate,
                                    session.id(),
                                    date,
                                    set.kilograms(),
                                    set.reps(),
                                )
                    }
                }
            }
        val trend =
            weeks.mapIndexed { i, week ->
                bestByWeek[i]?.copy(qualifyingSets = qualifyingByWeek[i])
                    ?: OneRepMaxPoint(requireNotNull(week.monday()), null)
            }

        val primary = mutableMapOf<MuscleGroup, Double>()
        for (week in weeks) for ((area, share) in week.primarySetShares()) {
            val group = muscleGroup(area)
            primary[group] = (primary[group] ?: 0.0) + (share ?: 0.0)
        }
        // Count each working set at most once per group, and only where that group is not already
        // a primary area of the exercise, so secondary involvement never duplicates the shares.
        val secondary = mutableMapOf<MuscleGroup, Int>()
        val strengthOnly = ConditioningAnalytics.strengthOnly(inPeriod)
        for (session in strengthOnly) for (block in session.exercises()) {
            if (!ExerciseCatalog.countsTowardsStrengthAnalytics(block.exercise().id())) continue
            val meta = metadata(block.exercise()) ?: continue
            if (meta.primaryAreas().isEmpty()) continue
            val primaryGroups = meta.primaryAreas().map(::muscleGroup).toSet()
            val groups = meta.secondaryAreas().map(::muscleGroup).toSet() - primaryGroups
            if (groups.isEmpty()) continue
            val working = block.sets().count { it.countsAsWorkingSet() }
            for (group in groups) secondary[group] = (secondary[group] ?: 0) + working
        }
        val workload =
            MuscleGroup.values()
                .map { GroupWorkload(it, primary[it] ?: 0.0, secondary[it] ?: 0) }
                .filter { it.primarySets > 0.0 || it.secondarySets > 0 }
                .sortedWith(
                    compareByDescending<GroupWorkload> { it.primarySets }
                        .thenByDescending { it.secondarySets }
                        .thenBy { it.group.ordinal }
                )

        val recent =
            counted
                .sortedWith(
                    compareByDescending<StrengthSession> { it.startedAt() }.thenBy { it.id() }
                )
                .take(3)
                .map(::recentWorkout)

        // Presentation groupings for the V3 charts, using the same load × repetitions rule as
        // [RecentWorkout.loadVolumeKg] and the same primary-area attribution as above.
        val covered = earliest != null && earliest <= previous.start.toEpochDay()
        val byWeek = List(period.weeks) { mutableListOf<StrengthSession>() }
        for (session in inPeriod) {
            val index = ((dateOf(session).toEpochDay() - window.start.toEpochDay()) / 7).toInt()
            if (index in byWeek.indices) byWeek[index] += session
        }
        val workoutsByWeek =
            byWeek.map { list ->
                list
                    .sortedWith(
                        compareByDescending<StrengthSession> { it.startedAt() }.thenBy { it.id() }
                    )
                    .map(::recentWorkout)
            }
        val volumeByWeek =
            workoutsByWeek.map { list ->
                list.mapNotNull { it.loadVolumeKg }.takeIf { it.isNotEmpty() }?.sum()
            }
        val previousVolume =
            if (!covered) null
            else
                counted
                    .filter { previous.contains(dateOf(it)) }
                    .mapNotNull { recentWorkout(it).loadVolumeKg }
                    .takeIf { it.isNotEmpty() }
                    ?.sum() ?: 0.0
        val exerciseVolume = linkedMapOf<String, VolumeTotals>()
        val groupNames = mutableMapOf<MuscleGroup, MutableSet<String>>()
        for (session in ConditioningAnalytics.strengthOnly(inPeriod)) {
            for (block in session.exercises()) {
                val exercise = block.exercise()
                if (!ExerciseCatalog.countsTowardsStrengthAnalytics(exercise.id())) continue
                metadata(exercise)?.primaryAreas()?.forEach { area ->
                    groupNames.getOrPut(muscleGroup(area)) { mutableSetOf() } += exercise.name()
                }
            }
            for (fact in StrengthSetFacts.facts(session)) {
                if (!fact.strength || fact.set.warmUp() || !loadReps(fact.exercise)) continue
                val totals =
                    exerciseVolume.getOrPut(fact.exercise.id()) {
                        VolumeTotals(fact.exercise.name())
                    }
                totals.add(fact)
            }
        }
        exerciseVolume.values.removeAll { it.known == null && it.asRecorded == null }
        val volumeByExercise =
            exerciseVolume
                .map { (id, value) ->
                    ExerciseVolume(id, value.name, value.known ?: 0.0, value.sets, value.asRecorded)
                }
                .sortedWith(
                    compareByDescending<ExerciseVolume> { it.loadVolumeKg }.thenBy { it.name }
                )
        val previousGroupSets =
            if (!covered) emptyMap()
            else {
                val shares = mutableMapOf<MuscleGroup, Double>()
                for (week in previousWeeks) for ((area, share) in week.primarySetShares()) {
                    val group = muscleGroup(area)
                    shares[group] = (shares[group] ?: 0.0) + (share ?: 0.0)
                }
                shares
            }

        return Strength(
            period = period,
            window = window,
            previousWindow = previous,
            weeks = weeks,
            workouts = weeks.sumOf { it.workouts() },
            workingSets = weeks.sumOf { it.workingSets() },
            previousWorkingSets =
                if (earliest != null && earliest <= previous.start.toEpochDay())
                    previousWeeks.sumOf { it.workingSets() }
                else null,
            recordImprovements = improved.size,
            eligibleExercises = eligible,
            trendExercise = trendId?.let { exercises[it] },
            oneRepMaxTrend = trend,
            heaviestSet = heaviest,
            muscleGroups = workload,
            unclassifiedSets = weeks.sumOf { it.unclassifiedSets() },
            recentWorkouts = recent,
            heaviestByWeek = heaviestByWeek.toList(),
            volumeByWeek = volumeByWeek,
            previousVolume = previousVolume,
            volumeByExercise = volumeByExercise,
            previousGroupSets = previousGroupSets,
            groupExercises = groupNames.mapValues { (_, names) -> names.sorted() },
            workoutsByWeek = workoutsByWeek,
        )
    }

    private fun loadReps(exercise: StrengthExercise) =
        exercise.mode() == StrengthExercise.Mode.WEIGHTED &&
            exercise.measurement() == StrengthExercise.MeasurementProfile.LOAD_REPS

    /**
     * Load volume split by whether the load convention is known (0.25 Part 8C). Drop stages add
     * their completed work but are not extra working sets.
     */
    private class VolumeTotals(val name: String) {
        var known: Double? = null
        var asRecorded: Double? = null
        var sets = 0

        fun add(fact: StrengthSetFacts.SetFact) {
            if (fact.working) sets++
            val external = fact.externalLoadKg
            if (fact.loadBasis == StrengthSetFacts.LoadBasis.AS_RECORDED)
                asRecorded = (asRecorded ?: 0.0) + fact.set.kilograms() * fact.set.reps()
            else if (external != null) known = (known ?: 0.0) + external
            else if (fact.loadBasis == StrengthSetFacts.LoadBasis.NONE) known = known ?: 0.0
        }
    }

    /** 0.42: one workout on its own page, by the same rule as the dashboards. */
    fun workout(session: StrengthSession): RecentWorkout = recentWorkout(session)

    /** A workout's working sets and load volume (null when no set applies). */
    private fun recentWorkout(session: StrengthSession): RecentWorkout {
        var working = 0
        val totals = VolumeTotals("")
        var hasLoadReps = false
        var top: TopSet? = null
        for (fact in StrengthSetFacts.facts(session)) {
            if (!fact.strength || fact.set.warmUp()) continue
            if (fact.working) working++
            val set = fact.set
            if (!loadReps(fact.exercise)) continue
            hasLoadReps = true
            totals.add(fact)
            if (fact.dropStage) continue
            // Heaviest load first; at equal load, more repetitions; first set wins ties.
            val current = top
            if (
                set.kilograms() > 0 &&
                    (current == null ||
                        set.kilograms() > current.kilograms ||
                        set.kilograms() == current.kilograms && set.reps() > current.reps)
            )
                top = TopSet(fact.exercise.name(), set.kilograms(), set.reps())
        }
        return RecentWorkout(
            session.id(),
            dateOf(session),
            session.exercises().map { it.exercise().name() }.distinct(),
            working,
            if (hasLoadReps) totals.known ?: if (totals.asRecorded == null) 0.0 else null else null,
            top,
            totals.asRecorded,
        )
    }
}
