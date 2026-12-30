package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.presentation.DashboardAnalytics
import org.racedaydreams.domain.time.CalendarDates
import org.racedaydreams.domain.time.LocalDate

/**
 * 0.34: what conditioning work was done, and how repeated blocks compare. It reads finished
 * workouts only. A mixed workout is one workout here and one in Strength; its time is never added
 * twice, and what was not recorded stays unknown.
 */
object ConditioningAnalytics {
    /**
     * A block of conditioning: a race against the clock or a finisher. A timed block of ordinary
     * exercises, a circuit and sets stay strength work unless they are called conditioning.
     */
    @JvmStatic
    fun conditioning(block: WorkoutBlock): Boolean =
        when (block.purpose) {
            WorkoutBlock.Purpose.CONDITIONING,
            WorkoutBlock.Purpose.FINISHER,
            WorkoutBlock.Purpose.STATIONS,
            WorkoutBlock.Purpose.RUN_AND_STATIONS,
            WorkoutBlock.Purpose.PART_SIMULATION,
            WorkoutBlock.Purpose.FULL_SIMULATION -> true
            WorkoutBlock.Purpose.STRENGTH,
            WorkoutBlock.Purpose.CORE -> false
            WorkoutBlock.Purpose.MAIN ->
                block.kind == WorkoutBlock.Kind.AMRAP ||
                    block.kind == WorkoutBlock.Kind.EMOM ||
                    block.kind == WorkoutBlock.Kind.INTERVALS ||
                    block.kind == WorkoutBlock.Kind.FOR_TIME
        }

    /** 0.35: a block with a run in it is conditioning too, whatever it is called. */
    @JvmStatic
    fun conditioning(record: BlockRecord): Boolean =
        conditioning(record.block) ||
            record.stations.any {
                org.racedaydreams.domain.hyrox.RunSegment.matches(it.exercise().id())
            }

    /** The efforts of [session] that are conditioning because of the block they were done in. */
    @JvmStatic
    fun conditioningSets(session: StrengthSession): Set<String> =
        session.blocks().filter(::conditioning).flatMap { it.setIds }.toSet()

    /**
     * [history] without conditioning efforts, for anything that suggests a strength weight: a light
     * finisher never lowers it and a hard one never raises it.
     */
    @JvmStatic
    fun strengthOnly(history: List<StrengthSession>): List<StrengthSession> =
        history.mapNotNull { session ->
            val efforts = conditioningSets(session)
            if (efforts.isEmpty()) return@mapNotNull session
            val kept =
                session.exercises().mapNotNull { group ->
                    group
                        .sets()
                        .filter { it.id() !in efforts }
                        .takeIf { it.isNotEmpty() }
                        ?.let { StrengthSession.ExerciseSets(group.exercise(), it) }
                }
            if (kept.isEmpty()) null
            else
                StrengthSession(
                    session.id(),
                    session.startedAt(),
                    session.offset(),
                    session.duration(),
                    session.rpe(),
                    session.notes(),
                    kept,
                )
        }

    /** Machines and exercises that are only ever conditioning, in a block or not. */
    private fun conditioningExercise(id: String?): Boolean =
        ExerciseMeasurements.isMachine(id) ||
            org.racedaydreams.domain.hyrox.RunSegment.matches(id) ||
            id in CatalogueAdditions0311.conditioningOnly

    data class Summary(
        val workoutId: String,
        val date: LocalDate,
        /** The whole workout once, or null when it was not recorded. */
        val totalSeconds: Double?,
        /** Conditioning blocks, plus machine efforts done outside a block. Null when unknown. */
        val conditioningSeconds: Double?,
        /** Time of the efforts themselves, only where it was measured or answered. */
        val activeSeconds: Double?,
        /** Easy time between answered intervals. Other rest is not recorded. */
        val easySeconds: Double?,
        val blocks: Int,
        val completedBlocks: Int,
        val rounds: Int,
        val workingSets: Int,
        val conditioningEfforts: Int,
    ) {
        val conditioned: Boolean = conditioningEfforts > 0 || conditioningSeconds != null
    }

    private fun seconds(set: StrengthSession.SetEntry): Double? =
        (set.durationSeconds() ?: set.measures()?.seconds)?.toDouble()

    @JvmStatic
    fun summary(session: StrengthSession): Summary {
        val facts = StrengthSetFacts.facts(session).filter { !it.set.warmUp() }
        val blocks = session.blocks()
        val inBlocks = blocks.flatMap { it.setIds }.toSet()
        val own = blocks.filter { conditioning(it) && it.outcome != BlockOutcome.SKIPPED }
        // Machines and ropes used outside any block are conditioning too.
        val loose =
            facts.filter { it.set.id() !in inBlocks && conditioningExercise(it.exercise.id()) }
        val parts = own.mapNotNull { it.elapsedSeconds } + loose.mapNotNull { seconds(it.set) }
        // Answered intervals give their work time; an effort inside one is never added as well.
        val answered = blocks.filter { it.intervals.isNotEmpty() && it.block.workSeconds != null }
        val intervalSets = answered.flatMap { it.setIds }.toSet()
        fun done(record: BlockRecord) =
            record.intervals.count { it.outcome == IntervalResult.Outcome.COMPLETED }
        val active =
            answered
                .filter { it.block.kind == WorkoutBlock.Kind.INTERVALS }
                .map { done(it) * it.block.workSeconds!!.toDouble() } +
                facts.filter { it.set.id() !in intervalSets }.mapNotNull { seconds(it.set) }
        val easy =
            answered
                .filter { it.block.kind == WorkoutBlock.Kind.INTERVALS }
                .mapNotNull { record -> record.block.restSeconds?.let { done(record) * it } }
        return Summary(
            session.id(),
            CalendarDates.atOffset(session.startedAt(), session.offset()),
            if (session.hasRecordedDuration()) session.duration().toMillis() / 1000.0 else null,
            parts.takeIf { it.isNotEmpty() }?.sum(),
            active.takeIf { it.isNotEmpty() }?.sum(),
            easy.takeIf { it.isNotEmpty() }?.sumOf { it.toDouble() },
            blocks.count { it.outcome != BlockOutcome.SKIPPED },
            blocks.count { it.outcome == BlockOutcome.COMPLETED },
            blocks.sumOf { it.rounds ?: 0 },
            facts.count { it.working },
            own.sumOf { it.setIds.size } + loose.size,
        )
    }

    /**
     * 0.34.1: where a finished workout's time went, as far as it is known. The parts of [workout]
     * are [inBlocks] and [outside]; [measured] lies within them and is never added again.
     */
    data class TimeUse(
        /** From start to finish without pauses. */
        val workout: Double,
        /** Clock time of the blocks, with the rest inside them. */
        val inBlocks: Double,
        /** Before, between and after blocks. */
        val outside: Double,
        /** Time of single efforts, only where it was recorded. The rest is not known. */
        val measured: Double?,
    )

    /** Null when the workout or one of its blocks has no recorded time. */
    @JvmStatic
    fun timeUse(session: StrengthSession): TimeUse? {
        if (!session.hasRecordedDuration()) return null
        val done = session.blocks().filter { it.outcome != BlockOutcome.SKIPPED }
        if (done.isEmpty() || done.any { it.elapsedSeconds == null }) return null
        val workout = session.duration().toMillis() / 1000.0
        // Times are kept to the second, so a sum may pass the whole by a moment.
        val inBlocks = minOf(workout, done.sumOf { it.elapsedSeconds!! })
        return TimeUse(workout, inBlocks, workout - inBlocks, summary(session).activeSeconds)
    }

    /**
     * Everything about a block that changes how hard it is: its kind, times and rounds, and each
     * exercise with its target, equipment and the loads really used. Two results compare only when
     * this text is the same. Names and set-up time do not matter. Null when the block was entered
     * without targets, so what was asked is not known.
     */
    @JvmStatic
    fun definition(record: BlockRecord, session: StrengthSession): String? {
        val block = record.block
        if (record.stations.isEmpty() || record.stations.any { it.target() == null }) return null
        val sets =
            StrengthSetFacts.facts(session)
                .filter { it.set.id() in record.setIds && !it.set.warmUp() }
                .groupBy { it.exercise.id() }
        val stations =
            record.stations.joinToString(";") { slot ->
                val target = slot.target()!!
                val done = sets[slot.exercise().id()].orEmpty()
                listOf(
                        slot.exercise().id(),
                        slot.exercise().measurement().name,
                        target.minimumReps(),
                        target.maximumReps(),
                        target.seconds(),
                        target.metres(),
                        target.calories(),
                        target.ladder().joinToString(",") { "${it.repetitions}x${it.kilograms}" },
                        // Without a recorded load the asked one stands, marked as not recorded.
                        if (!slot.exercise().measurement().usesLoad()) null
                        else if (done.isEmpty()) "planned ${target.referenceLoadKg()}"
                        else
                            done
                                .map { "${it.set.kilograms()} ${it.loadBasis}" }
                                .distinct()
                                .sorted()
                                .joinToString(","),
                        done.mapNotNull { it.configuration }.distinct().sorted().joinToString(","),
                        done
                            .mapNotNull {
                                it.set.measures()?.let { m -> m.sledIncluded ?: m.targetMetres }
                            }
                            .distinct()
                            .joinToString(","),
                    )
                    // 0.41: named only when used, so earlier results still compare.
                    .plus(
                        listOfNotNull(
                            target.mostInSeconds()?.let { "most in $it" },
                            target.withinSeconds()?.let { "within $it" },
                            slot.rule()?.toString(),
                        )
                    )
                    .plus(
                        done
                            .mapNotNull { it.set.measures()?.assistance?.identity()?.words() }
                            .distinct()
                            .sorted()
                    )
                    .joinToString(":")
            }
        return "$DEFINITION|${block.kind}|${block.seconds}|${block.rounds}|$stations"
    }

    /** Changes when the rule above changes, so results judged by different rules never mix. */
    private const val DEFINITION = "1"

    data class Attempt(
        val workoutId: String,
        val date: LocalDate,
        val record: BlockRecord,
        /** Null when it cannot be compared: stopped, capped or without what is needed. */
        val value: Double?,
        /** The best before this one; null for the first comparable result. */
        val previous: Double?,
        val improvement: Boolean,
    )

    data class Benchmark(
        val definition: String,
        val title: String,
        val block: WorkoutBlock,
        val stations: List<String>,
        val attempts: List<Attempt>,
    ) {
        /** For a race against the clock less is better; otherwise more work is. */
        val fastest: Boolean = block.kind == WorkoutBlock.Kind.FOR_TIME

        val best: Attempt? =
            attempts
                .filter { it.value != null }
                .let { all ->
                    if (fastest) all.minByOrNull { it.value!! } else all.maxByOrNull { it.value!! }
                }
    }

    /** Whole rounds and then repetitions, or seconds for a finished block done for time. */
    private fun value(record: BlockRecord): Double? =
        when (record.block.kind) {
            WorkoutBlock.Kind.FOR_TIME ->
                record.elapsedSeconds?.takeIf {
                    record.outcome == BlockOutcome.COMPLETED &&
                        (record.rounds ?: 0) >= record.block.rounds!!
                }
            WorkoutBlock.Kind.AMRAP,
            WorkoutBlock.Kind.TIMED ->
                record.rounds
                    ?.takeIf {
                        record.outcome == BlockOutcome.COMPLETED &&
                            (it > 0 || record.partialRepetitions != null)
                    }
                    ?.let { it * ROUND + (record.partialRepetitions ?: 0) }
            else -> null
        }

    /** More than any repetitions of an unfinished round, so rounds always count first. */
    const val ROUND = 10000.0

    /** Every block that can be repeated and compared, the most recent first. */
    @JvmStatic
    fun benchmarks(sessions: List<StrengthSession>): List<Benchmark> {
        val attempts = linkedMapOf<String, MutableList<Attempt>>()
        for (session in
            sessions
                .distinctBy { it.id() }
                .sortedWith(compareBy<StrengthSession> { it.startedAt() }.thenBy { it.id() })) {
            val date = CalendarDates.atOffset(session.startedAt(), session.offset())
            val before = attempts.mapValues { (_, rows) -> rows.toList() }
            for (record in session.blocks()) {
                if (
                    record.block.kind != WorkoutBlock.Kind.FOR_TIME &&
                        record.block.kind != WorkoutBlock.Kind.AMRAP &&
                        record.block.kind != WorkoutBlock.Kind.TIMED ||
                        record.outcome == BlockOutcome.SKIPPED
                )
                    continue
                val key = definition(record, session) ?: continue
                val value = value(record)
                val fastest = record.block.kind == WorkoutBlock.Kind.FOR_TIME
                // Judged against earlier workouts, never against another block of the same one.
                val earlier = before[key].orEmpty().mapNotNull { it.value }
                val previous = if (fastest) earlier.minOrNull() else earlier.maxOrNull()
                attempts.getOrPut(key) { mutableListOf() } +=
                    Attempt(
                        session.id(),
                        date,
                        record,
                        value,
                        previous,
                        value != null &&
                            previous != null &&
                            if (fastest) value < previous else value > previous,
                    )
            }
        }
        return attempts
            .map { (key, rows) ->
                val latest = rows.last().record
                Benchmark(
                    key,
                    latest.block.title,
                    latest.block,
                    latest.stations.map { it.exercise().name() },
                    rows,
                )
            }
            .sortedByDescending { it.attempts.last().date.toEpochDay() }
    }

    data class Week(val start: LocalDate, val sessions: Int, val seconds: Double)

    data class Station(
        val exerciseId: String,
        val name: String,
        val workouts: Int,
        val efforts: Int,
        val seconds: Double?,
        val metres: Double?,
        /** What the machine showed. Never the athlete's energy use. */
        val machineCalories: Int?,
        val lastDate: LocalDate,
    )

    class Report(
        val window: DashboardAnalytics.Window,
        val sessions: List<Summary>,
        val previous: List<Summary>,
        val comparable: Boolean,
        val weeks: List<Week>,
        val stations: List<Station>,
        val benchmarks: List<Benchmark>,
        val achievements: List<StrengthAchievements.Achievement>,
    ) {
        val seconds: Double = sessions.sumOf { it.conditioningSeconds ?: 0.0 }
        val previousSeconds: Double = previous.sumOf { it.conditioningSeconds ?: 0.0 }
        val rounds: Int = sessions.sumOf { it.rounds }
        val efforts: Int = sessions.sumOf { it.conditioningEfforts }
        /** Sessions whose time is not known, so the total is said to be a part. */
        val untimed: Int = sessions.count { it.conditioningSeconds == null }
        val activeWeeks: Int = weeks.count { it.sessions > 0 }
    }

    /** True when there is anything to show, so the section stays away from others' Progress. */
    @JvmStatic
    fun any(sessions: List<StrengthSession>): Boolean = sessions.any { summary(it).conditioned }

    @JvmStatic
    fun report(
        sessions: List<StrengthSession>,
        today: LocalDate,
        period: DashboardAnalytics.Period,
    ): Report {
        val window = DashboardAnalytics.window(period, today)
        val before = DashboardAnalytics.previousWindow(period, today)
        val unique = sessions.distinctBy { it.id() }
        val all = unique.map(::summary).filter { it.conditioned }
        val own = all.filter { window.contains(it.date) }
        val weeks =
            (0 until period.weeks).map { index ->
                val start = window.start.plusWeeks(index.toLong())
                val week = DashboardAnalytics.Window(start, start.plusDays(6))
                val rows = own.filter { week.contains(it.date) }
                Week(start, rows.size, rows.sumOf { it.conditioningSeconds ?: 0.0 })
            }
        val ids = own.map { it.workoutId }.toSet()
        val stations =
            unique
                .filter { it.id() in ids }
                .flatMap { session ->
                    val inBlock = conditioningSets(session)
                    StrengthSetFacts.facts(session).filter {
                        !it.set.warmUp() &&
                            (it.set.id() in inBlock || conditioningExercise(it.exercise.id()))
                    }
                }
                .groupBy { it.exercise.id() }
                .map { (id, facts) ->
                    val sets = facts.map { it.set }
                    Station(
                        id,
                        facts.last().exercise.name(),
                        facts.map { it.session.id() }.distinct().size,
                        facts.size,
                        sets.mapNotNull(::seconds).takeIf { it.isNotEmpty() }?.sum(),
                        sets
                            .mapNotNull { it.distanceMetres() ?: it.measures()?.metres }
                            .takeIf { it.isNotEmpty() }
                            ?.sum(),
                        sets
                            .mapNotNull { it.mainCalories() ?: it.measures()?.calories }
                            .takeIf { it.isNotEmpty() }
                            ?.sum(),
                        facts
                            .map {
                                CalendarDates.atOffset(it.session.startedAt(), it.session.offset())
                            }
                            .maxBy { it.toEpochDay() },
                    )
                }
                .sortedWith(compareByDescending<Station> { it.efforts }.thenBy { it.name })
        val stationIds = stations.map { it.exerciseId }.toSet()
        val achievements =
            if (unique.isEmpty()) emptyList()
            else {
                val asOf =
                    unique.map { it.startedAt() }.reduce { a, b -> if (b.isAfter(a)) b else a }
                StrengthAchievements.between(
                        StrengthRecords.progression(unique, asOf),
                        window.start,
                        window.end,
                    )
                    .filter {
                        it.exerciseId() in stationIds &&
                            (it.workoutId() in ids) &&
                            (conditioningExercise(it.exerciseId()) ||
                                StrengthRecords.conditioning(it.kind()))
                    }
            }
        return Report(
            window,
            own,
            all.filter { before.contains(it.date) },
            all.any { it.date.toEpochDay() < window.start.toEpochDay() },
            weeks,
            stations,
            benchmarks(unique).filter { b -> b.attempts.any { window.contains(it.date) } },
            achievements,
        )
    }
}
