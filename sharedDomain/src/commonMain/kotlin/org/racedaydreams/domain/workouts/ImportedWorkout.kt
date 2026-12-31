package org.racedaydreams.domain.workouts

import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.time.*

/** 0.42: what a gym workout from a health app is. Names are stored, so they must not change. */
enum class ImportedKind(val label: String) {
    STRENGTH("Strength training"),
    WEIGHTLIFTING("Weightlifting"),
    CALISTHENICS("Calisthenics"),
    CIRCUIT("Circuit training"),
    INTERVALS("High-intensity intervals"),
    BOOT_CAMP("Boot camp"),
    FUNCTIONAL("Functional training"),
    CORE("Core training"),
    CROSS_TRAINING("Cross training"),
    MIXED("Mixed cardio"),
    MACHINE("Gym machine"),
    /** The source did not say what it was; only the athlete can. */
    OTHER("Workout");

    /** Work whose size is told by time and breathing more than by weight. */
    val conditioning: Boolean
        get() = this in setOf(CIRCUIT, INTERVALS, BOOT_CAMP, CROSS_TRAINING, MIXED, MACHINE)

    /** Distance says something only for these. */
    val showsDistance: Boolean
        get() = this == MACHINE || this == MIXED || this == OTHER
}

/** Which muscles it was mostly for, when the athlete wants to say so. */
enum class WorkoutFocus(val label: String) {
    UPPER("Upper body"),
    LOWER("Lower body"),
    FULL("Whole body"),
}

data class HeartSample(val secondsIn: Int, val beats: Int)

/** A part the source itself timed, such as "Squat, 10 repetitions". Never a recorded set. */
data class SourcePart(
    val name: String,
    val fromSeconds: Int,
    val toSeconds: Int,
    val repetitions: Int? = null,
)

/**
 * What the watch measured. Null is "not given", which is never the same as zero. These are copies
 * of what the health app holds, so they are not part of a backup.
 */
data class WorkoutMeasures(
    val activeSeconds: Long? = null,
    val activeCalories: Double? = null,
    val totalCalories: Double? = null,
    val averageHeartRate: Double? = null,
    val highestHeartRate: Double? = null,
    val metres: Double? = null,
    val heart: List<HeartSample> = emptyList(),
    val parts: List<SourcePart> = emptyList(),
) {
    val empty: Boolean
        get() = this == NONE

    /** A later read that could not get one measurement must not erase what is known. */
    fun keeping(old: WorkoutMeasures, unread: Set<Kind>): WorkoutMeasures =
        copy(
            activeCalories =
                if (Kind.ACTIVE_CALORIES in unread) old.activeCalories else activeCalories,
            totalCalories = if (Kind.TOTAL_CALORIES in unread) old.totalCalories else totalCalories,
            averageHeartRate =
                if (Kind.HEART_RATE in unread) old.averageHeartRate else averageHeartRate,
            highestHeartRate =
                if (Kind.HEART_RATE in unread) old.highestHeartRate else highestHeartRate,
            heart = if (Kind.HEART_RATE in unread) old.heart else heart,
            metres = if (Kind.DISTANCE in unread) old.metres else metres,
        )

    enum class Kind(val label: String) {
        HEART_RATE("Heart rate"),
        ACTIVE_CALORIES("Active calories"),
        TOTAL_CALORIES("Total calories"),
        DISTANCE("Distance"),
    }

    companion object {
        val NONE = WorkoutMeasures()
        const val MAX_SAMPLES = 1500

        /** A total given for part of a workout, or for a stretch of time. */
        data class Amount(val from: Long, val to: Long, val value: Double)

        /**
         * What the source wrote for this workout and nothing else: amounts inside its time, each
         * moment once. A total for the whole day never fits, so it is never taken for a workout.
         */
        fun within(from: Long, to: Long, amounts: List<Amount>): Double? {
            val taken = mutableListOf<Amount>()
            for (amount in amounts.sortedByDescending { it.to - it.from }) {
                val inside = amount.from >= from - SLACK_SECONDS && amount.to <= to + SLACK_SECONDS
                val free = taken.none { minOf(it.to, amount.to) - maxOf(it.from, amount.from) > 1 }
                if (inside && free) taken += amount
            }
            return taken.takeIf { it.isNotEmpty() }?.sumOf { it.value }
        }

        private const val SLACK_SECONDS = 60L

        /**
         * Impossible values are dropped one by one, never the workout. A long recording is thinned
         * evenly for the chart; average and highest come from every reading.
         */
        fun of(
            lengthSeconds: Long,
            activeSeconds: Long? = null,
            activeCalories: Double? = null,
            totalCalories: Double? = null,
            metres: Double? = null,
            heart: List<HeartSample> = emptyList(),
            parts: List<SourcePart> = emptyList(),
        ): WorkoutMeasures {
            fun real(value: Double?, most: Double) =
                value?.takeIf { it.isFinite() && it >= 0 && it <= most }
            val good =
                heart
                    .filter { it.beats in 25..250 && it.secondsIn in 0..lengthSeconds }
                    .sortedBy { it.secondsIn }
                    .distinctBy { it.secondsIn }
            val step = (good.size + MAX_SAMPLES - 1) / MAX_SAMPLES
            return WorkoutMeasures(
                activeSeconds?.takeIf { it in 1..lengthSeconds },
                real(activeCalories, 20_000.0),
                real(totalCalories, 20_000.0),
                good.takeIf { it.isNotEmpty() }?.map { it.beats }?.average(),
                good.maxOfOrNull { it.beats }?.toDouble(),
                real(metres, 1_000_000.0),
                if (step <= 1) good
                else
                    good.chunked(step) { some ->
                        HeartSample(some.first().secondsIn, some.map { it.beats }.average().toInt())
                    },
                parts
                    .filter {
                        it.name.isNotBlank() &&
                            it.fromSeconds >= 0 &&
                            it.toSeconds in it.fromSeconds..lengthSeconds
                    }
                    .map { p -> p.copy(repetitions = p.repetitions?.takeIf { it in 1..10_000 }) }
                    .sortedBy { it.fromSeconds }
                    .take(200),
            )
        }
    }
}

/** Something else in the app that covers the same minutes. */
data class WorkoutTwin(val kind: Kind, val id: String) {
    enum class Kind {
        RUN,
        CLIMB,
        STRENGTH,
        IMPORT,
    }
}

/**
 * What the athlete said about an import, apart from exercises, effort and notes: those are an
 * ordinary [StrengthSession] saved under the import's own id.
 */
data class ImportedAnswers(
    val kind: ImportedKind? = null,
    val focus: WorkoutFocus? = null,
    val placeId: String? = null,
    val placeName: String? = null,
    /** The same training as this one, which counts instead. */
    val sameAs: WorkoutTwin? = null,
    /** Really separate training, although the minutes overlap. */
    val separateFrom: Set<WorkoutTwin> = emptySet(),
    /** Taken out by the athlete. Kept as a mark so that the next import does not bring it back. */
    val removed: Boolean = false,
) {
    /** Something the app does not know without the athlete; worth keeping without its source. */
    val adds: Boolean
        get() = kind != null || focus != null || placeName != null

    companion object {
        val NONE = ImportedAnswers()
    }
}

/**
 * One gym workout as a health app described it, with the athlete's answers kept apart. An update
 * from the source changes the first group only.
 */
data class ImportedWorkout(
    val id: String,
    val provider: String,
    /** The source's present name for the record; it changes on a new phone, [id] does not. */
    val recordId: String,
    val sourceApp: String,
    val device: String?,
    val kind: ImportedKind,
    /** The source's own word for it, kept as it came. */
    val sourceKind: String,
    val title: String?,
    val start: Instant,
    val end: Instant,
    val offsetSeconds: Int,
    val measures: WorkoutMeasures = WorkoutMeasures.NONE,
    /** The source no longer has it. Kept because the athlete added something to it. */
    val goneAtSource: Boolean = false,
    val answers: ImportedAnswers = ImportedAnswers.NONE,
) {
    init {
        require(ImportedWorkouts.owns(id) && id.length <= 256)
        require(recordId.isNotBlank() && recordId.length <= 200 && sourceApp.isNotBlank())
        require(end.isAfter(start) && seconds <= ImportedWorkouts.LONGEST_SECONDS)
        require(offsetSeconds in -64_800..64_800)
    }

    val seconds: Long
        get() = end.getEpochSecond() - start.getEpochSecond()

    val chosenKind: ImportedKind
        get() = answers.kind ?: kind

    /** Nobody has said yet what it was. */
    val unknown: Boolean
        get() = answers.kind == null && kind == ImportedKind.OTHER

    /** The form in which counts, calendar, effort and history read it when no detail is known. */
    fun session(): StrengthSession =
        StrengthSession(
            id,
            start,
            Offsets.ofTotalSeconds(offsetSeconds),
            Durations.ofSeconds(seconds),
            null,
            "",
            emptyList(),
        )

    fun sameRecording(other: ImportedWorkout): Boolean =
        provider == other.provider &&
            sourceApp == other.sourceApp &&
            start.getEpochSecond() == other.start.getEpochSecond()
}

/** A question the athlete can answer: is this the same training as something else? */
data class TwinQuestion(val importId: String, val twin: WorkoutTwin)

object ImportedWorkouts {
    private const val PREFIX = "import:"
    const val LONGEST_SECONDS = 12 * 3600L
    const val SHORTEST_SECONDS = 60L

    fun owns(id: String): Boolean = id.startsWith(PREFIX)

    fun id(provider: String, recordId: String): String = "$PREFIX$provider:$recordId"

    data class Span(val twin: WorkoutTwin, val from: Long, val to: Long)

    /** More than half of the shorter one. */
    fun overlaps(aFrom: Long, aTo: Long, bFrom: Long, bTo: Long): Boolean =
        (minOf(aTo, bTo) - maxOf(aFrom, bFrom)) * 2 > minOf(aTo - aFrom, bTo - bFrom)

    data class Reading(
        /** Imports that count as training of their own. */
        val counted: Set<String>,
        val questions: List<TwinQuestion>,
    )

    /**
     * Which imports count, given everything else recorded here ([others]). Nothing is merged: while
     * a question is open the import waits, so no training is counted twice.
     */
    fun read(
        imports: List<ImportedWorkout>,
        others: List<Span>,
        withDetails: Set<String> = emptySet(),
    ): Reading {
        val questions = mutableListOf<TwinQuestion>()
        val counted = linkedSetOf<String>()
        val spans = others.toMutableList()
        // The fuller record stays; the other one asks. The order never depends on arrival.
        val order =
            compareByDescending<ImportedWorkout> { it.id in withDetails }
                .thenByDescending { it.answers.separateFrom.size }
                .thenByDescending { it.seconds }
                .thenBy { it.id }
        val answers = imports.associate { it.id to it.answers }
        // "Two workouts" holds both ways, whichever of them was asked about.
        fun apart(item: ImportedWorkout, other: WorkoutTwin) =
            other in item.answers.separateFrom ||
                other.kind == WorkoutTwin.Kind.IMPORT &&
                    twin(item) in answers[other.id]?.separateFrom.orEmpty()
        val known = others.map { it.twin }.toSet() + imports.map { twin(it) }
        for (item in imports.filterNot { it.answers.removed }.sortedWith(order)) {
            // An answer about something deleted since then no longer holds.
            if (item.answers.sameAs != null && item.answers.sameAs in known) continue
            // "Other workout" could be anything, so only the athlete makes it gym training.
            if (item.unknown && item.id !in withDetails) continue
            val from = item.start.getEpochSecond()
            val to = item.end.getEpochSecond()
            val open =
                spans.firstOrNull { !apart(item, it.twin) && overlaps(from, to, it.from, it.to) }
            if (open != null) questions += TwinQuestion(item.id, open.twin)
            else {
                counted += item.id
                spans += Span(twin(item), from, to)
            }
        }
        return Reading(counted, questions)
    }

    private fun twin(item: ImportedWorkout) = WorkoutTwin(WorkoutTwin.Kind.IMPORT, item.id)

    /**
     * The workouts every count and chart reads: what was saved here, and imports that count but
     * have no details yet. A saved one belonging to an import that does not count is left out.
     */
    fun sessions(
        saved: List<StrengthSession>,
        imports: List<ImportedWorkout>,
        counted: Set<String>,
    ): List<StrengthSession> {
        if (imports.isEmpty()) return saved
        val known = imports.map { it.id }.toSet()
        val own = saved.filter { it.id() !in known || it.id() in counted }
        val detailed = own.map { it.id() }.toSet()
        val bare = imports.filter { it.id in counted && it.id !in detailed }.map { it.session() }
        return (own + bare).sortedWith(
            compareByDescending<StrengthSession> { it.startedAt() }.thenBy { it.id() }
        )
    }
}
