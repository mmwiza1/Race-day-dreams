package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic
import kotlin.math.round
import org.racedaydreams.domain.coaching.Immutable
import org.racedaydreams.domain.time.*

/**
 * Measured and estimated records retain exact source actuals. No prescription is an input.
 *
 * 0.25 Part 8C: this is the single personal-best engine. Every screen, including Today and the
 * older progression projection ([StrengthAnalytics.progression]), reads it. A record history is
 * keyed by exercise, logging method, record kind, the effective load basis, the effective count
 * basis and the equipment configuration ([StrengthSetFacts]), so a barbell total, a per-dumbbell
 * load and a pre-0.24 "as recorded" load never compete. Sets with no external load on a weighted
 * exercise (for example a machine setting written as a label) create no kilogram record, drop-set
 * stages qualify only when their load and basis are known and lower than the set before, and
 * estimates use full working sets only.
 */
object StrengthRecords {
    enum class Kind {
        HEAVIEST_LOAD,
        EXACT_REPETITIONS_LOAD,
        REPETITIONS_AT_LOAD,
        BODYWEIGHT_REPETITIONS,
        DURATION,
        DISTANCE,
        ESTIMATED_ONE_REP_MAX,

        /** 0.34: least time over exactly one distance (and load). The only kind where less wins. */
        FASTEST_DISTANCE,

        /** 0.34: most metres in exactly one length of time. */
        DISTANCE_IN_TIME,

        /** 0.34: most repetitions in exactly one length of time (and load). */
        REPETITIONS_IN_TIME,

        /** 0.34: heaviest load carried, pushed or pulled over exactly one distance. */
        LOAD_FOR_DISTANCE,

        /**
         * 0.35: least time for exactly one number of repetitions (and load). Wall balls and body
         * weight.
         */
        FASTEST_REPETITIONS,
    }

    /** True for the record kinds that compare efforts of one exact distance or time. */
    @JvmStatic
    fun conditioning(kind: Kind?): Boolean =
        kind == Kind.FASTEST_DISTANCE ||
            kind == Kind.DISTANCE_IN_TIME ||
            kind == Kind.REPETITIONS_IN_TIME ||
            kind == Kind.LOAD_FOR_DISTANCE ||
            kind == Kind.FASTEST_REPETITIONS

    /** The one comparison of two values of the same history. */
    @JvmStatic
    fun better(kind: Kind?, value: Double, than: Double): Boolean =
        if (kind == Kind.FASTEST_DISTANCE || kind == Kind.FASTEST_REPETITIONS)
            value < than - 0.0000001
        else value > than + 0.0000001

    data class Key(
        private val exerciseId: String?,
        private val mode: StrengthExercise.Mode?,
        private val measurement: StrengthExercise.MeasurementProfile?,
        private val kind: Kind?,
        private val repetitions: Int?,
        private val load: Double?,
        /**
         * 0.25: the load meaning when it separates histories: EACH_IMPLEMENT (the weight of one of
         * the implements) or AS_RECORDED (unknown, mostly before 0.24). Null for a whole load or no
         * load, which keeps the identity of existing barbell, machine and bodyweight histories.
         */
        private val loadBasis: StrengthSetFacts.LoadBasis? = null,
        /**
         * 0.25: for repetition records only, EACH_SIDE or EACH_DIRECTION when repetitions were
         * counted that way. Null for standard counting.
         */
        private val countBasis: ExerciseConventions.Count? = null,
        /** 0.25: equipment configuration, for exercises that declare several. */
        private val configuration: String? = null,
        /** 0.25: true for a repetition record whose count meaning is unknown (before 0.24). */
        private val countUnknown: Boolean = false,
        /** 0.34: the exact distance or time an effort is compared over. */
        private val metres: Double? = null,
        private val seconds: Long? = null,
        /** 0.34: whether a sled's own weight is in the load; null when not said. */
        private val sledIncluded: Boolean? = null,
        /** 0.35: the wall ball target; null when not recorded. */
        private val targetMetres: Double? = null,
        /** 0.41: the help used. Helped and unhelped sets never share a history. */
        private val assistance: Assistance? = null,
    ) {
        fun assistance(): Assistance? = assistance

        fun metres(): Double? = metres

        fun seconds(): Long? = seconds

        fun sledIncluded(): Boolean? = sledIncluded

        fun targetMetres(): Double? = targetMetres

        fun countUnknown(): Boolean = countUnknown

        fun loadBasis(): StrengthSetFacts.LoadBasis? = loadBasis

        fun countBasis(): ExerciseConventions.Count? = countBasis

        fun configuration(): String? = configuration

        fun exerciseId(): String? = exerciseId

        fun mode(): StrengthExercise.Mode? = mode

        fun measurement(): StrengthExercise.MeasurementProfile? = measurement

        fun kind(): Kind? = kind

        fun repetitions(): Int? = repetitions

        fun load(): Double? = load

        override fun toString(): String =
            "Key[exerciseId=$exerciseId, mode=$mode, measurement=$measurement, kind=$kind, repetitions=$repetitions, load=$load, loadBasis=$loadBasis, countBasis=$countBasis, configuration=$configuration, countUnknown=$countUnknown" +
                (metres?.let { ", metres=$it" } ?: "") +
                (seconds?.let { ", seconds=$it" } ?: "") +
                (sledIncluded?.let { ", sledIncluded=$it" } ?: "") +
                (targetMetres?.let { ", targetMetres=$it" } ?: "") +
                (assistance?.let { ", assistance=$it" } ?: "") +
                "]"
    }

    data class Point(
        private val key: Key?,
        private val value: Double,
        private val exercise: StrengthExercise?,
        private val actual: StrengthSession.SetEntry?,
        private val workoutId: String?,
        private val at: Instant?,
        private val date: LocalDate?,
    ) {
        fun key(): Key? = key

        fun value(): Double = value

        fun exercise(): StrengthExercise? = exercise

        fun actual(): StrengthSession.SetEntry? = actual

        fun workoutId(): String? = workoutId

        fun at(): Instant? = at

        fun date(): LocalDate? = date

        fun estimated(): Boolean = key!!.kind() == Kind.ESTIMATED_ONE_REP_MAX

        override fun toString(): String =
            "Point[key=$key, value=$value, exercise=$exercise, actual=$actual, workoutId=$workoutId, at=$at, date=$date]"
    }

    @JvmStatic
    fun progression(sessions: List<StrengthSession>, asOf: Instant?): List<Point> {
        if (sessions.isEmpty()) return emptyList()
        if (asOf == null) throw NullPointerException()
        val sorted =
            sessions.sortedWith(compareBy<StrengthSession> { it.startedAt() }.thenBy { it.id() })
        val seen = mutableMapOf<String, StrengthSession>()
        val best = linkedMapOf<Key, Double>()
        val result = mutableListOf<Point>()
        for (session in sorted) {
            val old = seen[session.id()]
            if (old != null) {
                require(old == session) { "Conflicting actual workout evidence." }
                continue
            }
            seen[session.id()] = session
            if (session.startedAt().isAfter(asOf)) continue
            for (fact in StrengthSetFacts.facts(session)) {
                if (!fact.recordEligible) continue
                val exercise = fact.exercise
                val set = fact.set
                val counts = ExerciseCatalog.countsTowardsStrengthAnalytics(exercise.id())
                fun award(kind: Kind, reps: Int?, load: Double?, value: Double) {
                    if (counts) award(result, best, fact, kind, reps, load, value)
                }
                val load =
                    if (exercise.measurement().usesLoad())
                        round(set.kilograms() * 1000000) / 1000000
                    else null
                if (exercise.measurement().usesReps()) {
                    if (exercise.mode() == StrengthExercise.Mode.BODYWEIGHT)
                        award(Kind.BODYWEIGHT_REPETITIONS, null, null, set.reps().toDouble())
                    else if (set.kilograms() <= 0.0) {
                        // Added-load exercises done at bodyweight are a valid repetition record;
                        // an unloaded set of a weighted exercise (often a machine setting) is not
                        // a kilogram performance (F25-04).
                        if (ExerciseCatalog.gainedOptionalLoad(exercise.id()))
                            award(Kind.BODYWEIGHT_REPETITIONS, null, null, set.reps().toDouble())
                        else if (exercise.mode() == StrengthExercise.Mode.WEIGHTED_BODYWEIGHT)
                            award(Kind.REPETITIONS_AT_LOAD, null, 0.0, set.reps().toDouble())
                    } else {
                        award(Kind.HEAVIEST_LOAD, null, null, set.kilograms())
                        award(Kind.EXACT_REPETITIONS_LOAD, set.reps(), null, set.kilograms())
                        award(Kind.REPETITIONS_AT_LOAD, null, load, set.reps().toDouble())
                        val estimate =
                            if (
                                !fact.dropStage &&
                                    (fact.loadBasis != StrengthSetFacts.LoadBasis.AS_RECORDED ||
                                        ExerciseCatalog.definition(exercise.id()) == null) &&
                                    set.reps() >= 2
                            )
                                StrengthRecordPolicy.estimatedOneRepMax(exercise, set)
                            else null
                        if (estimate != null)
                            award(Kind.ESTIMATED_ONE_REP_MAX, null, null, estimate)
                    }
                } else if (exercise.measurement().usesDuration())
                    award(Kind.DURATION, null, load, set.durationSeconds()!!.toDouble())
                else if (exercise.measurement().usesDistance())
                    award(Kind.DISTANCE, null, load, set.distanceMetres()!!)
                // 0.34: efforts over the same distance or time. Both must have been recorded.
                val metres = set.distanceMetres() ?: set.measures()?.metres
                val seconds = set.durationSeconds() ?: set.measures()?.seconds
                fun fixed(kind: Kind, value: Double, metres: Double?, seconds: Long?) {
                    val weight = load.takeIf { kind != Kind.LOAD_FOR_DISTANCE }
                    award(result, best, fact, kind, null, weight, value, metres, seconds)
                }
                val machine = ExerciseMeasurements.isMachine(exercise.id())
                if (metres != null && set.distanceMetres() != null) {
                    if (
                        seconds != null &&
                            (machine || (load ?: 0.0) > 0 || exercise.id() == "burpee-broad-jump")
                    )
                        fixed(Kind.FASTEST_DISTANCE, seconds.toDouble(), metres, null)
                    if ((load ?: 0.0) > 0) fixed(Kind.LOAD_FOR_DISTANCE, load!!, metres, null)
                }
                if (machine && metres != null && set.durationSeconds() != null) {
                    fixed(Kind.DISTANCE_IN_TIME, metres, null, seconds)
                    // 0.35: 1,000 m in 5:20 is the same result whichever was typed first. Other
                    // distances are where the clock happened to stop.
                    if (metres > 0 && metres % 500 == 0.0)
                        fixed(Kind.FASTEST_DISTANCE, seconds!!.toDouble(), metres, null)
                }
                // 0.41: a whole number of tens done against the clock with body weight only.
                // Hurrying
                // a loaded lift is never a record, and other counts are where the clock stopped.
                if (
                    seconds != null &&
                        set.reps() > 0 &&
                        (exercise.id() == "wall-ball" ||
                            counts &&
                                exercise.mode() == StrengthExercise.Mode.BODYWEIGHT &&
                                set.reps() >= 20 &&
                                set.reps() % 10 == 0)
                )
                    award(
                        result,
                        best,
                        fact,
                        Kind.FASTEST_REPETITIONS,
                        set.reps(),
                        load,
                        seconds.toDouble(),
                    )
                val repetitions =
                    if (exercise.measurement().usesReps()) set.reps()
                    else set.measures()?.repetitions
                if (repetitions != null && repetitions > 0 && seconds != null)
                    fixed(Kind.REPETITIONS_IN_TIME, repetitions.toDouble(), null, seconds)
            }
        }
        return Immutable.copyList(result)
    }

    private fun award(
        result: MutableList<Point>,
        best: MutableMap<Key, Double>,
        fact: StrengthSetFacts.SetFact,
        kind: Kind,
        reps: Int?,
        load: Double?,
        value: Double,
        metres: Double? = null,
        seconds: Long? = null,
    ) {
        val exercise = fact.exercise
        // A custom exercise has one user-defined meaning, so it keeps a single history.
        val loadSeparates =
            ExerciseCatalog.definition(exercise.id()) != null &&
                (fact.loadBasis == StrengthSetFacts.LoadBasis.EACH_IMPLEMENT ||
                    fact.loadBasis == StrengthSetFacts.LoadBasis.AS_RECORDED)
        val loadValued = kind != Kind.BODYWEIGHT_REPETITIONS && exercise.measurement().usesLoad()
        val repetitionValued =
            kind == Kind.BODYWEIGHT_REPETITIONS ||
                kind == Kind.REPETITIONS_AT_LOAD ||
                kind == Kind.EXACT_REPETITIONS_LOAD ||
                kind == Kind.REPETITIONS_IN_TIME ||
                kind == Kind.FASTEST_REPETITIONS
        val count =
            if (!repetitionValued || fact.countBasis == ExerciseConventions.Count.STANDARD) null
            else fact.countBasis
        val unweighted =
            kind == Kind.BODYWEIGHT_REPETITIONS && ExerciseCatalog.gainedOptionalLoad(exercise.id())
        val key =
            Key(
                exercise.id(),
                // An unweighted set keeps the history it had before the weight became optional.
                if (unweighted) StrengthExercise.Mode.BODYWEIGHT else exercise.mode(),
                if (unweighted) StrengthExercise.MeasurementProfile.REPS_ONLY
                else exercise.measurement(),
                kind,
                reps,
                load,
                if (loadValued && loadSeparates) fact.loadBasis else null,
                count,
                fact.configuration,
                repetitionValued && fact.countBasis == null,
                metres,
                seconds,
                fact.set.measures()?.sledIncluded,
                fact.set.measures()?.targetMetres,
                fact.set.measures()?.assistance?.identity(),
            )
        val earlier = best[key]
        if (value <= 0 || earlier != null && !better(kind, value, earlier)) return
        best[key] = value
        val session = fact.session
        result.add(
            Point(
                key,
                value,
                exercise,
                fact.set,
                session.id(),
                session.startedAt(),
                CalendarDates.atOffset(session.startedAt(), session.offset()),
            )
        )
    }

    /**
     * Points that beat an earlier comparable performance. The first performance of a key is its
     * starting record, not a new personal best, on every screen (F25-05).
     */
    /**
     * The words that name a record's history when it is not the ordinary one, for every screen: the
     * configuration, "each weight" for a per-implement load of a pair, "as recorded" for pre-0.24
     * sets whose weight meaning is unknown, "each side" or "each direction" for those counts, and
     * "count as recorded" when the count meaning is unknown. Empty for ordinary keys.
     */
    @JvmStatic
    fun qualifiers(key: Key): List<String> =
        listOfNotNull(
            key.configuration()?.let { ExerciseConfigurations.find(key.exerciseId(), it)?.label },
            when (key.loadBasis()) {
                StrengthSetFacts.LoadBasis.EACH_IMPLEMENT ->
                    if (
                        StrengthSetFacts.implementsPerRepetition(
                            key.exerciseId(),
                            key.configuration(),
                        ) == 2
                    )
                        "each weight"
                    else null
                StrengthSetFacts.LoadBasis.AS_RECORDED -> "as recorded"
                else -> null
            },
            when (key.countBasis()) {
                ExerciseConventions.Count.EACH_SIDE -> "each side"
                ExerciseConventions.Count.EACH_DIRECTION -> "each direction"
                else -> null
            },
            if (key.countUnknown()) "count as recorded" else null,
            key.sledIncluded()?.let { if (it) "sled included" else "sled not included" },
            key.targetMetres()?.let {
                "${org.racedaydreams.domain.presentation.StrengthPrescriptionText.number(it)} m target"
            },
            key.assistance()?.words(),
        )

    /** Kinds counted as new personal bests in summaries; the others are detail records. */
    @JvmStatic
    fun headline(kind: Kind?): Boolean =
        kind == Kind.HEAVIEST_LOAD ||
            kind == Kind.BODYWEIGHT_REPETITIONS ||
            kind == Kind.DURATION ||
            kind == Kind.DISTANCE ||
            conditioning(kind)

    @JvmStatic
    fun improvements(history: List<Point>): List<Point> {
        val seen = mutableSetOf<Key?>()
        return Immutable.copyList(history.filter { !seen.add(it.key()) })
    }

    @JvmStatic
    fun best(history: List<Point>): List<Point> {
        val best = linkedMapOf<Key?, Point>()
        for (point in history) {
            val previous = best[point.key()]
            if (previous == null || better(point.key()?.kind(), point.value(), previous.value()))
                best[point.key()] = point
        }
        return Immutable.copyList(best.values)
    }

    @JvmStatic
    fun estimateExplanation(): String =
        "Epley estimate: recorded load × (1 + repetitions ÷ 30), for eligible external-load working sets of 2–10 repetitions only. It is not a measured lift or a promise. Technique, effort and individual differences affect the estimate; no maximal test is required."
}
