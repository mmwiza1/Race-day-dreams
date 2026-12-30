package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.coaching.Immutable
import org.racedaydreams.domain.time.*

/** Original projections recomputed from retained sets, not programme prescriptions. */
object StrengthAnalytics {
    enum class Involvement {
        LOW,
        MODERATE,
        HIGH,
    }

    data class Context(
        private val region: StrengthExercise.Region?,
        private val effort: String?,
        private val lowerBody: Involvement?,
        private val reasons: List<String>?,
    ) {
        fun region(): StrengthExercise.Region? = region

        fun effort(): String? = effort

        fun lowerBody(): Involvement? = lowerBody

        fun reasons(): List<String>? = reasons

        override fun toString(): String =
            "Context[region=$region, effort=$effort, lowerBody=$lowerBody, reasons=$reasons]"
    }

    data class Record(
        private val exerciseId: String?,
        private val category: String?,
        private val value: Double,
        private val kilograms: Double,
        private val reps: Int,
        private val at: Instant?,
        private val sessionId: String?,
        private val setId: String?,
        private val notes: String?,
    ) {
        fun exerciseId(): String? = exerciseId

        fun category(): String? = category

        fun value(): Double = value

        fun kilograms(): Double = kilograms

        fun reps(): Int = reps

        fun at(): Instant? = at

        fun sessionId(): String? = sessionId

        fun setId(): String? = setId

        fun notes(): String? = notes

        override fun toString(): String =
            "Record[exerciseId=$exerciseId, category=$category, value=$value, kilograms=$kilograms, reps=$reps, at=$at, sessionId=$sessionId, setId=$setId, notes=$notes]"
    }

    @JvmStatic
    fun context(session: StrengthSession): Context {
        // 0.42: which muscles worked is unknown, which is neither light nor hard leg work.
        if (session.exercises().isEmpty())
            return Context(
                null,
                session.rpe().let {
                    if (it == null) "Effort not recorded"
                    else if (it >= 7) "Hard" else if (it <= 3) "Light" else "Moderate"
                },
                null,
                Immutable.list("No sets are recorded, so nothing is assumed about your muscles."),
            )
        var lower = 0
        var upper = 0
        val sessionEffort = session.rpe()
        var hard = sessionEffort != null && sessionEffort >= 7
        var hardLower = hard
        for (block in session.exercises()) for (set in block.sets()) if (!set.warmUp()) {
            val involvesLower =
                block.exercise().region() != StrengthExercise.Region.UPPER &&
                    ExerciseCatalog.definition(block.exercise().id())?.category() != "Core"
            if (involvesLower) lower++
            if (block.exercise().region() != StrengthExercise.Region.LOWER) upper++
            val setEffort = set.coachingRpe()
            if (setEffort != null && setEffort >= 8) {
                hard = true
                if (involvesLower) hardLower = true
            }
        }
        val region =
            if (lower == 0) StrengthExercise.Region.UPPER
            else if (upper == 0) StrengthExercise.Region.LOWER else StrengthExercise.Region.FULL
        // 0.25 Part 8B (F25-07): without any recorded effort, a session is judged from its logged
        // content. Missing effort is not low effort, and recorded effort is never overridden.
        val exposure = TrainingExposure.session(session)
        val involvement =
            if (lower >= 3 && hardLower) Involvement.HIGH
            else if (!exposure.effortRecorded() && exposure.substantialLower()) Involvement.HIGH
            else if (lower > 0) Involvement.MODERATE else Involvement.LOW
        return Context(
            region,
            if (hard) "Hard"
            else if (sessionEffort == null) "Effort not recorded"
            else if (sessionEffort <= 3) "Light" else "Moderate",
            involvement,
            Immutable.list(
                "$lower working sets involved the lower body.",
                "Effort uses recorded session/set RPE or an approximate 10−RIR conversion. When no effort is recorded, a large amount of demanding lower-body work is treated as hard from the logged exercises and sets. This is coaching context, not a physiological measurement.",
            ),
        )
    }

    @JvmStatic
    fun sessionLoad(session: StrengthSession): Double? {
        val effort = session.rpe() ?: return null
        if (!session.hasRecordedDuration()) return null
        // Valid recorded sessions are positive and <=12h. Retain original toMillis
        // truncation/order.
        val duration = session.duration()
        val millis = duration.getSeconds() * 1000 + duration.getNano() / 1000000
        return millis / 60000.0 * effort
    }

    @JvmStatic
    fun estimatedOneRepMax(exercise: StrengthExercise?, set: StrengthSession.SetEntry?): Double? =
        StrengthRecordPolicy.estimatedOneRepMax(exercise, set)

    /**
     * The older category-labelled projection, kept for its existing screens. Since 0.25 Part 8C it
     * is derived from [StrengthRecords], the single record engine, so mobility exercises, unloaded
     * machine settings and incomparable load bases are handled identically everywhere (F25-05).
     * Categories gain a suffix only where a history is not the ordinary one: "each weight" for
     * per-implement loads, "as recorded" for pre-0.24 sets whose weight meaning is unknown, and the
     * configuration label for exercises that declare several.
     */
    @JvmStatic
    fun progression(sessions: List<StrengthSession>): List<Record> {
        if (sessions.isEmpty()) return emptyList()
        // Every supplied session counts: the latest start, nanoseconds included, is the cutoff.
        val asOf = sessions.map { it.startedAt() }.reduce { a, b -> if (b.isAfter(a)) b else a }
        val notes = HashMap<String, String?>()
        for (session in sessions) notes[session.id()] = session.notes()
        val out = mutableListOf<Record>()
        for (point in StrengthRecords.progression(sessions, asOf)) {
            val key = point.key()!!
            val set = point.actual()!!
            val exercise = point.exercise()!!
            val prefix =
                if (exercise.mode() == StrengthExercise.Mode.WEIGHTED_BODYWEIGHT) "Added load"
                else "Load"
            val base =
                when (key.kind()!!) {
                    StrengthRecords.Kind.HEAVIEST_LOAD -> prefix
                    StrengthRecords.Kind.EXACT_REPETITIONS_LOAD ->
                        if (set.reps() in listOf(1, 3, 5, 6, 8, 10)) "$prefix × ${set.reps()}"
                        else null
                    StrengthRecords.Kind.ESTIMATED_ONE_REP_MAX -> "Estimated 1RM"
                    StrengthRecords.Kind.BODYWEIGHT_REPETITIONS -> "Bodyweight reps"
                    StrengthRecords.Kind.DURATION ->
                        "Duration seconds" +
                            (if (exercise.measurement().usesLoad()) " at ${set.kilograms()} kg"
                            else "")
                    StrengthRecords.Kind.DISTANCE ->
                        "Distance metres" +
                            (if (exercise.measurement().usesLoad()) " at ${set.kilograms()} kg"
                            else "")
                    StrengthRecords.Kind.REPETITIONS_AT_LOAD -> null
                    // The older list has no words for a distance or time held constant.
                    StrengthRecords.Kind.FASTEST_DISTANCE,
                    StrengthRecords.Kind.DISTANCE_IN_TIME,
                    StrengthRecords.Kind.REPETITIONS_IN_TIME,
                    StrengthRecords.Kind.FASTEST_REPETITIONS,
                    StrengthRecords.Kind.LOAD_FOR_DISTANCE -> null
                } ?: continue
            val qualifier = StrengthRecords.qualifiers(key)
            val category =
                if (qualifier.isEmpty()) base else "$base (${qualifier.joinToString(", ")})"
            out.add(
                Record(
                    exercise.id(),
                    category,
                    point.value(),
                    set.kilograms(),
                    set.reps(),
                    point.at(),
                    point.workoutId(),
                    set.id(),
                    notes[point.workoutId()],
                )
            )
        }
        return Immutable.copyList(out)
    }

    @JvmStatic
    fun hardLowerBodyDates(sessions: List<StrengthSession>): Set<LocalDate> =
        Immutable.copySet(
            sessions
                .filter { context(it).lowerBody() == Involvement.HIGH }
                .map { CalendarDates.atOffset(it.startedAt(), it.offset()) }
        )
}
