package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.body.BodyWeight
import org.racedaydreams.domain.time.*

/**
 * The shared strength analytics foundation (0.25 Part 8F.1, folded into 8C).
 *
 * One [Snapshot] reads every workout once through [StrengthSetFacts] and [StrengthRecords], so the
 * Strength dashboard, Progress screen and per-exercise analytics planned for Parts 8F.2 to 8F.4 can
 * show the same figures without repeating queries, decoding or calculations. Nothing here is drawn;
 * the redesigned screens are later parts.
 *
 * Conventions (see docs/strength-coaching-0.25/ANALYTICS_CONVENTIONS.md):
 * - A working set is not a warm-up, not a drop-set stage and not mobility work.
 * - Muscle exposure: each working set counts in full for every directly trained region; indirect
 *   involvement is counted separately; overlapping counts are never summed into a set total.
 * - Load volume adds only sets whose load meaning is known. Sets recorded before 0.24 whose weight
 *   could mean one dumbbell or the pair are reported separately as "as recorded".
 * - Settings and bands are labels, never kilograms. Assistance is never treated as strength.
 * - A metric that cannot be calculated is [Availability.UNAVAILABLE], never zero.
 */
object StrengthAnalyticsEngine {
    enum class Availability {
        AVAILABLE,

        /** The needed information was not recorded; this is not a zero. */
        UNAVAILABLE,
    }

    /** A value that may be unavailable. [value] is null exactly when unavailable. */
    data class Metric<T>(val value: T?, val reason: String? = null) {
        fun availability(): Availability =
            if (value == null) Availability.UNAVAILABLE else Availability.AVAILABLE

        companion object {
            fun <T> of(value: T): Metric<T> = Metric(value)

            fun <T> unavailable(reason: String): Metric<T> = Metric(null, reason)
        }
    }

    /** One dated body-mass measurement, normally from the user's recorded body weights. */
    data class BodyMass(val date: LocalDate, val kilograms: Double) {
        init {
            require(kilograms.isFinite() && kilograms > 0.0) { "Body mass must be positive." }
        }

        companion object {
            @JvmStatic
            fun from(weight: BodyWeight): BodyMass =
                BodyMass(CalendarDates.atOffset(weight.at(), weight.offset()), weight.kilograms())
        }
    }

    data class Balance(val first: Int, val second: Int) {
        /** Share of the first side, or null when neither side has a working set. */
        fun firstShare(): Double? =
            if (first + second == 0) null else first.toDouble() / (first + second)
    }

    data class ExerciseSummary(
        val exerciseId: String,
        val name: String,
        val workouts: Int,
        val workingSets: Int,
        val dropStages: Int,
        val repetitions: Long,
        /** Known-convention external load × completed repetitions, kg; null when none applies. */
        val loadVolumeKg: Double?,
        /**
         * Pre-0.24 weight × repetitions whose meaning is unknown; never added to [loadVolumeKg].
         */
        val asRecordedVolumeKg: Double?,
        val lastDate: LocalDate,
    )

    /** One recorded setting (machine or band label) with the work done at it. */
    data class SettingEntry(
        val date: LocalDate,
        val workoutId: String,
        val setting: String,
        val repetitions: Int,
        val durationSeconds: Long?,
    )

    data class WorkoutPoint(
        val workoutId: String,
        val date: LocalDate,
        val workingSets: Int,
        /** Recorded duration in minutes; null when the workout was saved without one (not zero). */
        val durationMinutes: Long?,
    )

    class Snapshot
    internal constructor(
        val asOf: Instant,
        val workouts: List<WorkoutPoint>,
        val facts: List<StrengthSetFacts.SetFact>,
        val records: List<StrengthRecords.Point>,
        private val dates: Map<String, LocalDate>,
        private val bodyMass: List<BodyMass>,
    ) {
        /** The calendar date of a workout in this snapshot. */
        fun dateOf(workoutId: String): LocalDate? = dates[workoutId]

        /**
         * The same snapshot limited to workouts dated [start]..[end] inclusive (0.25 Part 8F).
         * Record points keep the whole history, so a record in the window is still judged against
         * every earlier performance; callers filter points by date.
         */
        fun within(start: LocalDate, end: LocalDate): Snapshot {
            fun inside(date: LocalDate?) =
                date != null &&
                    date.toEpochDay() >= start.toEpochDay() &&
                    date.toEpochDay() <= end.toEpochDay()
            return Snapshot(
                asOf,
                workouts.filter { inside(it.date) },
                facts.filter { inside(dates[it.session.id()]) },
                records,
                dates,
                bodyMass,
            )
        }

        /**
         * The snapshot split into consecutive, non-overlapping date [bounds] (ascending) in one
         * pass: the same result as calling [within] for each, without rescanning the whole history
         * per bound (0.25 Part 8G, F25-33).
         */
        fun partition(bounds: List<Pair<LocalDate, LocalDate>>): List<Snapshot> {
            val starts = LongArray(bounds.size) { bounds[it].first.toEpochDay() }
            fun slot(date: LocalDate?): Int {
                if (date == null) return -1
                val day = date.toEpochDay()
                var low = 0
                var high = starts.size - 1
                var found = -1
                while (low <= high) {
                    val mid = (low + high) ushr 1
                    if (starts[mid] <= day) {
                        found = mid
                        low = mid + 1
                    } else high = mid - 1
                }
                return if (found >= 0 && day <= bounds[found].second.toEpochDay()) found else -1
            }
            val workoutParts = List(bounds.size) { mutableListOf<WorkoutPoint>() }
            val factParts = List(bounds.size) { mutableListOf<StrengthSetFacts.SetFact>() }
            for (workout in workouts) slot(workout.date)
                .takeIf { it >= 0 }
                ?.let { workoutParts[it] += workout }
            for (fact in facts) slot(dates[fact.session.id()])
                .takeIf { it >= 0 }
                ?.let { factParts[it] += fact }
            return bounds.indices.map {
                Snapshot(asOf, workoutParts[it], factParts[it], records, dates, bodyMass)
            }
        }

        /** Earliest strength workout date, or null without workouts. */
        fun firstDate(): LocalDate? = workouts.firstOrNull()?.date

        /** Completed strength workouts with at least one strength set. */
        fun completedWorkouts(): Int = workouts.size

        fun workingSets(): Int = facts.count { it.working }

        fun dropStages(): Int = facts.count { it.strength && it.dropStage }

        /** Workouts per ISO week (Monday start), oldest first, for [weeks] weeks ending at asOf. */
        fun frequency(weeks: Int, zone: ZoneOffset): List<Pair<LocalDate, Int>> {
            require(weeks in 1..520)
            val today = CalendarDates.atOffset(asOf, zone)
            val monday = today.minusDays((today.getDayOfWeek().getValue() - 1).toLong())
            val first = monday.minusDays(7L * (weeks - 1))
            val counts = IntArray(weeks)
            for (workout in workouts) {
                val days = workout.date.toEpochDay() - first.toEpochDay()
                if (days >= 0 && days / 7 < weeks) counts[(days / 7).toInt()]++
            }
            return (0 until weeks).map { first.plusWeeks(it.toLong()) to counts[it] }
        }

        fun comparableVolumeKg(): Metric<Double> {
            val known =
                facts.filter {
                    it.strength &&
                        !it.set.warmUp() &&
                        it.externalLoadKg != null &&
                        it.loadBasis != StrengthSetFacts.LoadBasis.AS_RECORDED
                }
            return if (known.isEmpty())
                Metric.unavailable("No weighted sets with a known load convention.")
            else Metric.of(known.sumOf { it.externalLoadKg!! })
        }

        fun asRecordedVolumeKg(): Metric<Double> {
            val sets =
                facts.filter {
                    it.strength &&
                        !it.set.warmUp() &&
                        it.loadBasis == StrengthSetFacts.LoadBasis.AS_RECORDED &&
                        it.exercise.measurement().usesReps()
                }
            return if (sets.isEmpty())
                Metric.unavailable("No sets with an unknown load convention.")
            else Metric.of(sets.sumOf { it.set.kilograms() * it.set.reps() })
        }

        fun exercises(): List<ExerciseSummary> =
            facts
                .filter { it.strength && !it.set.warmUp() }
                .groupBy { it.exercise.id() }
                .map { (id, rows) ->
                    val known =
                        rows.filter {
                            it.externalLoadKg != null &&
                                it.loadBasis != StrengthSetFacts.LoadBasis.AS_RECORDED
                        }
                    val recorded =
                        rows.filter { it.loadBasis == StrengthSetFacts.LoadBasis.AS_RECORDED }
                    ExerciseSummary(
                        id,
                        rows.last().exercise.name(),
                        rows.map { it.session.id() }.distinct().size,
                        rows.count { it.working },
                        rows.count { it.dropStage },
                        rows.sumOf { it.set.reps().toLong() },
                        known.takeIf { it.isNotEmpty() }?.sumOf { it.externalLoadKg!! },
                        recorded
                            .takeIf {
                                it.isNotEmpty() && rows.first().exercise.measurement().usesReps()
                            }
                            ?.sumOf { it.set.kilograms() * it.set.reps() },
                        rows.map { dates.getValue(it.session.id()) }.maxBy { it.toEpochDay() },
                    )
                }
                .sortedWith(compareByDescending<ExerciseSummary> { it.workouts }.thenBy { it.name })

        /** Full direct set counts per region (decision 3.5). Overlapping; never sum them. */
        fun directRegionSets(): Map<MuscleRegion, Int> = regionCounts(direct = true)

        /** Working sets with indirect involvement per region; not direct training. */
        fun indirectRegionSets(): Map<MuscleRegion, Int> = regionCounts(direct = false)

        private fun regionCounts(direct: Boolean): Map<MuscleRegion, Int> {
            val out = mutableMapOf<MuscleRegion, Int>()
            for (fact in facts) {
                if (!fact.working) continue
                val stimulus = TrainingClassification.find(fact.exercise.id()) ?: continue
                if (!ExerciseCatalog.recognises(fact.exercise)) continue
                val regions =
                    if (direct) stimulus.direct() else stimulus.indirect() - stimulus.direct()
                for (region in regions) out[region] = (out[region] ?: 0) + 1
            }
            return out.entries.sortedBy { it.key.ordinal }.associate { it.key to it.value }
        }

        /** Working sets of horizontal and vertical pushes against pulls. */
        fun pushPull(): Balance =
            Balance(
                rolesCount(
                    ExerciseMetadata.Role.HORIZONTAL_PUSH,
                    ExerciseMetadata.Role.VERTICAL_PUSH,
                ),
                rolesCount(
                    ExerciseMetadata.Role.HORIZONTAL_PULL,
                    ExerciseMetadata.Role.VERTICAL_PULL,
                ),
            )

        /**
         * Working sets that train an upper-body region directly against those that train a lower
         * region directly. A set that trains both (a thruster) counts on both sides.
         */
        fun upperLower(): Balance {
            var upper = 0
            var lower = 0
            for (fact in facts) {
                if (!fact.working || !ExerciseCatalog.recognises(fact.exercise)) continue
                val direct = TrainingClassification.find(fact.exercise.id())?.direct() ?: continue
                if (direct.any { it in TrainingClassification.LOWER_REGIONS }) lower++
                if (
                    direct.any {
                        it !in TrainingClassification.LOWER_REGIONS &&
                            it != MuscleRegion.RECTUS_ABDOMINIS &&
                            it != MuscleRegion.OBLIQUES &&
                            it != MuscleRegion.LOWER_BACK
                    }
                )
                    upper++
            }
            return Balance(upper, lower)
        }

        /** Share of working sets from exercises done one side at a time. */
        fun unilateralShare(): Metric<Double> {
            val working = facts.filter { it.working && ExerciseCatalog.recognises(it.exercise) }
            if (working.isEmpty()) return Metric.unavailable("No working sets recorded.")
            val unilateral =
                working.count {
                    ExerciseMetadataCatalog.find(it.exercise.id())
                        ?.roles()
                        ?.contains(ExerciseMetadata.Role.UNILATERAL) == true
                }
            return Metric.of(unilateral.toDouble() / working.size)
        }

        private fun rolesCount(vararg roles: ExerciseMetadata.Role): Int =
            facts.count { fact ->
                fact.working &&
                    ExerciseCatalog.recognises(fact.exercise) &&
                    ExerciseMetadataCatalog.find(fact.exercise.id())?.let { meta ->
                        roles.any { it == meta.primaryRole() }
                    } == true
            }

        /** Record points for one exercise, every history kept separate by its key. */
        fun history(exerciseId: String): List<StrengthRecords.Point> =
            records.filter { it.key()?.exerciseId() == exerciseId }

        /** Estimated one-rep max points, only for suitable exercises and repetition ranges. */
        fun estimatedOneRepMax(exerciseId: String): List<StrengthRecords.Point> =
            history(exerciseId).filter {
                it.key()?.kind() == StrengthRecords.Kind.ESTIMATED_ONE_REP_MAX
            }

        /** Repetition records at one comparable load (same exercise, load and history key). */
        fun repetitionsAtLoad(exerciseId: String): List<StrengthRecords.Point> =
            history(exerciseId).filter {
                it.key()?.kind() == StrengthRecords.Kind.REPETITIONS_AT_LOAD
            }

        /** Hold-duration records for timed exercises. */
        fun holdProgression(exerciseId: String): List<StrengthRecords.Point> =
            history(exerciseId).filter { it.key()?.kind() == StrengthRecords.Kind.DURATION }

        /**
         * Settings recorded for an exercise, as labels in date order. Settings are not compared
         * numerically: "Pin 7" on one machine is not a weight, and band colours are not kilograms.
         */
        fun settingHistory(exerciseId: String): List<SettingEntry> =
            facts
                .filter {
                    it.exercise.id() == exerciseId && !it.set.warmUp() && it.set.setting() != null
                }
                .map {
                    SettingEntry(
                        dates.getValue(it.session.id()),
                        it.session.id(),
                        it.set.setting()!!,
                        it.set.reps(),
                        it.set.durationSeconds(),
                    )
                }

        /** How many workouts included each exercise. */
        fun exerciseFrequency(): Map<String, Int> =
            facts
                .filter { it.strength && !it.set.warmUp() }
                .groupBy { it.exercise.id() }
                .mapValues { (_, rows) -> rows.map { it.session.id() }.distinct().size }

        /** Workout durations in date order. */
        fun durationTrend(): List<WorkoutPoint> = workouts

        /**
         * Heaviest whole-load record relative to body mass, using the recorded body weight nearest
         * the lift and within 30 days of it. Unavailable without such a measurement; it is never
         * estimated. Per-implement and unknown-convention histories are not used.
         */
        fun bodyweightRelative(exerciseId: String): Metric<Double> {
            if (bodyMass.isEmpty())
                return Metric.unavailable(
                    "No body weight is recorded, so relative strength is unavailable."
                )
            val best =
                records
                    .filter {
                        it.key()?.exerciseId() == exerciseId &&
                            it.key()?.kind() == StrengthRecords.Kind.HEAVIEST_LOAD &&
                            it.key()?.loadBasis() == null
                    }
                    .mapNotNull { point ->
                        val date = point.date() ?: return@mapNotNull null
                        val mass =
                            bodyMass
                                .filter {
                                    kotlin.math.abs(it.date.toEpochDay() - date.toEpochDay()) <= 30
                                }
                                .minByOrNull {
                                    kotlin.math.abs(it.date.toEpochDay() - date.toEpochDay())
                                } ?: return@mapNotNull null
                        point.value() / mass.kilograms
                    }
                    .maxOrNull()
            return if (best == null)
                Metric.unavailable(
                    "No whole-load record has a body-mass measurement within 30 days."
                )
            else Metric.of(best)
        }
    }

    /**
     * Builds the snapshot. Duplicate identical workouts are read once; conflicting copies fail,
     * matching [StrengthRecords.progression]. Workouts after [asOf] are ignored.
     */
    @JvmStatic
    fun snapshot(
        sessions: List<StrengthSession>,
        asOf: Instant,
        bodyMass: List<BodyMass> = emptyList(),
    ): Snapshot {
        val unique = linkedMapOf<String, StrengthSession>()
        for (session in sessions) {
            val previous = unique[session.id()]
            if (previous != null) {
                require(previous == session) { "Conflicting actual workout evidence." }
                continue
            }
            if (!session.startedAt().isAfter(asOf)) unique[session.id()] = session
        }
        val ordered =
            unique.values.sortedWith(
                compareBy<StrengthSession> { it.startedAt() }.thenBy { it.id() }
            )
        val dates =
            ordered.associate { it.id() to CalendarDates.atOffset(it.startedAt(), it.offset()) }
        // Facts are produced per workout, so each workout's facts are read once (0.25 Part 8G,
        // F25-33: scanning every fact for every workout grew quadratically with history).
        val perWorkout = ordered.map { it to StrengthSetFacts.facts(it) }
        val facts = perWorkout.flatMap { it.second }
        val workouts =
            perWorkout
                .filter { (_, own) -> own.any { it.strength } }
                .map { (session, own) ->
                    WorkoutPoint(
                        session.id(),
                        dates.getValue(session.id()),
                        own.count { it.working },
                        if (session.hasRecordedDuration()) session.duration().getSeconds() / 60
                        else null,
                    )
                }
        return Snapshot(
            asOf,
            workouts,
            facts,
            StrengthRecords.progression(ordered, asOf),
            dates,
            bodyMass.sortedBy { it.date.toEpochDay() },
        )
    }
}
