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
    }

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
    ) {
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
            "Key[exerciseId=$exerciseId, mode=$mode, measurement=$measurement, kind=$kind, repetitions=$repetitions, load=$load, loadBasis=$loadBasis, countBasis=$countBasis, configuration=$configuration, countUnknown=$countUnknown]"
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
                fun award(kind: Kind, reps: Int?, load: Double?, value: Double) =
                    award(result, best, fact, kind, reps, load, value)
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
                kind == Kind.EXACT_REPETITIONS_LOAD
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
            )
        if (value <= 0 || value <= (best[key] ?: -1.0) + 0.0000001) return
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
            ExerciseConfigurations.find(key.exerciseId(), key.configuration())?.label,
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
        )

    /** Kinds counted as new personal bests in summaries; the others are detail records. */
    @JvmStatic
    fun headline(kind: Kind?): Boolean =
        kind == Kind.HEAVIEST_LOAD ||
            kind == Kind.BODYWEIGHT_REPETITIONS ||
            kind == Kind.DURATION ||
            kind == Kind.DISTANCE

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
            if (previous == null || point.value() > previous.value()) best[point.key()] = point
        }
        return Immutable.copyList(best.values)
    }

    @JvmStatic
    fun estimateExplanation(): String =
        "Epley estimate: recorded load × (1 + repetitions ÷ 30), for eligible external-load working sets of 2–10 repetitions only. It is not a measured lift or a promise. Technique, effort and individual differences affect the estimate; no maximal test is required."
}
