package org.racedaydreams.domain.strength

import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.coaching.Immutable
import org.racedaydreams.domain.isJavaBlank
import org.racedaydreams.domain.time.*

/** Authored immutable revision. Concrete dated prescriptions never contain actual sets. */
data class StrengthProgramme(
    private val id: String?,
    private val revision: Int,
    private val parentRevision: Int,
    private val createdAt: Instant?,
    private var name: String?,
    private val origin: Origin?,
    private val templateId: String?,
    private val settings: Settings?,
    private var blocks: List<Block>?,
    private val effectiveFrom: LocalDate?,
    private var reason: String?,
    private var tradeoffs: List<String>?,
) {
    enum class Origin {
        GENERATED,
        CUSTOM,
        TEMPLATE,
    }

    enum class Phase {
        FOUNDATION,
        DEVELOPMENT,
        INTENSIFICATION,
        RECOVERY_ASSESSMENT,
    }

    data class Settings
    @JvmOverloads
    constructor(
        private val goal: GymProgramme.Goal?,
        private val priority: GymProgramme.Priority?,
        private val experience: GymProgramme.Experience?,
        private var days: Set<DayOfWeek>?,
        private val frequency: Int,
        private val sessionMinutes: Int,
        private var equipment: Set<ExerciseMetadata.Equipment>?,
        /** 0.41: what differs from day to day, and the athlete's wishes. Null for none. */
        private val week: TrainingWeek? = null,
    ) {
        init {
            if (goal == null) throw NullPointerException()
            if (priority == null) throw NullPointerException()
            if (experience == null) throw NullPointerException()
            days = Immutable.copySet(days ?: throw NullPointerException())
            equipment = Immutable.copySet(equipment ?: throw NullPointerException())
            require(
                days!!.isNotEmpty() &&
                    frequency in 1..6 &&
                    frequency <= days!!.size &&
                    sessionMinutes in TrainingWeek.MINUTES
            ) {
                "Choose 1–6 available days and 10–180 minutes."
            }
            require(week == null || !week.isEmpty() && days!!.containsAll(week.days.keys)) {
                "A day with its own choices must be a training day."
            }
        }

        fun goal(): GymProgramme.Goal = goal!!

        fun priority(): GymProgramme.Priority = priority!!

        fun experience(): GymProgramme.Experience = experience!!

        fun days(): Set<DayOfWeek> = days!!

        fun frequency(): Int = frequency

        fun sessionMinutes(): Int = sessionMinutes

        fun equipment(): Set<ExerciseMetadata.Equipment> = equipment!!

        fun week(): TrainingWeek? = week

        /** 0.41: muscles to favour and to spare; for one day, ask [on] first. */
        fun favour(): Set<ExerciseMetadata.BodyArea> = week?.favour.orEmpty()

        fun spare(): Set<ExerciseMetadata.BodyArea> = week?.spare.orEmpty()

        /** 0.41: these settings as they are on [day]: what it says itself, or the usual. */
        fun on(day: DayOfWeek): Settings {
            val own = week?.days?.get(day) ?: return this
            val kit = own.equipment ?: equipment!!
            val time = own.minutes ?: sessionMinutes
            if (own.favour.isEmpty() && own.spare.isEmpty())
                return if (kit == equipment && time == sessionMinutes) this
                else copy(equipment = kit, sessionMinutes = time)
            // A ready choice such as "Lower body" only decides the kind of session.
            val chosen = MuscleWishes.emphasis(own.favour)
            // What a day says wins over what the whole week says.
            return copy(
                    equipment = kit,
                    sessionMinutes = time,
                    week =
                        TrainingWeek(
                                favour = if (chosen.isEmpty()) favour() - own.spare else chosen,
                                spare = own.spare + (spare() - chosen),
                                formats = week.formats,
                            )
                            .takeIf { !it.isEmpty() },
                )
        }

        /** Everything there is on at least one training day. */
        fun allEquipment(): Set<ExerciseMetadata.Equipment> =
            if (week == null) equipment!! else days!!.flatMap { on(it).equipment() }.toSet()

        fun with(week: TrainingWeek?): Settings = copy(week = week?.takeIf { !it.isEmpty() })

        fun with(equipment: Set<ExerciseMetadata.Equipment>): Settings = copy(equipment = equipment)

        override fun toString(): String =
            "Settings[goal=$goal, priority=$priority, experience=$experience, days=$days, frequency=$frequency, sessionMinutes=$sessionMinutes, equipment=$equipment" +
                (if (week != null) ", week=$week" else "") +
                "]"
    }

    data class Workout(
        private val id: String?,
        private val date: LocalDate?,
        private val expectedMinutes: Int,
        private val definition: GymWorkoutDefinition?,
        private var notes: String?,
    ) {
        init {
            GymWorkoutDefinition.requireId(id, "programme session")
            if (date == null) throw NullPointerException()
            if (definition == null) throw NullPointerException()
            require(expectedMinutes in 1..180) { "Choose a realistic session duration." }
            notes = text(notes, 2000, true, "workout notes")
            // 0.35: runs come back between stations, so they are not counted as exercises.
            val stations =
                definition.slots().filter {
                    !org.racedaydreams.domain.hyrox.RunSegment.matches(it.exercise().id())
                }
            require(stations.size <= 12 && definition.slots().size <= 20) {
                "A programme workout supports up to 12 exercises."
            }
            // 0.36: an older block could hold an exercise twice after a swap; it is kept as it was.
            val ids = mutableSetOf<String>()
            if (!definition.id().startsWith(OlderProgrammes.PREFIX))
                for (slot in stations) require(ids.add(slot.exercise().id())) {
                    "Combine repeated exercise sets in one slot."
                }
        }

        fun id(): String = id!!

        fun date(): LocalDate = date!!

        /**
         * The stored planning budget (`StrengthWorkoutBudget`), checked on load; not shown as time.
         */
        fun expectedMinutes(): Int = expectedMinutes

        /**
         * 0.28 PA26-001: the estimated execution time shown everywhere, from the one estimator
         * ([WorkoutDuration]). Open exercises without targets use its defaults.
         */
        fun estimatedMinutes(): Int =
            // The saved minutes know the session length, so they include its warm-up.
            if (definition().structure() == null && StrengthWorkoutBudget.isEstimate(this))
                expectedMinutes()
            else WorkoutDuration.estimatedMinutes(definition())

        fun definition(): GymWorkoutDefinition = definition!!

        fun notes(): String? = notes

        override fun toString(): String =
            "Workout[id=$id, date=$date, expectedMinutes=$expectedMinutes, definition=$definition, notes=$notes]"
    }

    data class Block(
        private val id: String?,
        private val phase: Phase?,
        private var name: String?,
        private val start: LocalDate?,
        private val weeks: Int,
        private var workouts: List<Workout>?,
        private var explanation: String?,
    ) {
        init {
            GymWorkoutDefinition.requireId(id, "block")
            if (phase == null) throw NullPointerException()
            name = text(name, 120, false, "block name")
            if (start == null) throw NullPointerException()
            require(weeks in 1..26) { "A block spans 1–26 programme weeks." }
            workouts = Immutable.copyList(workouts ?: throw NullPointerException())
            explanation = text(explanation, 2000, false, "block explanation")
            require(workouts!!.isNotEmpty() && workouts!!.size <= weeks * 6) {
                "A block needs workouts, at most 6 in a programme week."
            }
            val dates = mutableSetOf<LocalDate>()
            val ids = mutableSetOf<String>()
            for (workout in workouts!!) {
                val day = workout.date().toEpochDay() - start.toEpochDay()
                require(
                    day >= 0 &&
                        day < weeks * 7L &&
                        dates.add(workout.date()) &&
                        ids.add(workout.id())
                ) {
                    "Workouts need unique dates/IDs within the block."
                }
            }
            // Keep the actual start-day anchor and original checked date arithmetic. A week may be
            // empty: every session in it can be skipped (0.36).
            for (week in 0 until weeks) {
                val first = start.plusWeeks(week.toLong())
                val count =
                    workouts!!.count {
                        it.date().toEpochDay() >= first.toEpochDay() &&
                            it.date().toEpochDay() < first.plusWeeks(1).toEpochDay()
                    }
                require(count <= 6) { "A block week holds at most 6 sessions." }
            }
        }

        fun id(): String = id!!

        fun phase(): Phase = phase!!

        fun name(): String = name!!

        fun start(): LocalDate = start!!

        fun weeks(): Int = weeks

        fun workouts(): List<Workout> = workouts!!

        fun explanation(): String = explanation!!

        fun end(): LocalDate = start().plusWeeks(weeks.toLong()).minusDays(1)

        override fun toString(): String =
            "Block[id=$id, phase=$phase, name=$name, start=$start, weeks=$weeks, workouts=$workouts, explanation=$explanation]"
    }

    init {
        GymWorkoutDefinition.requireId(id, "programme")
        require(revision >= 1 && parentRevision >= 0 && parentRevision == revision - 1) {
            "Programme revisions form an explicit lineage."
        }
        if (createdAt == null) throw NullPointerException()
        if (origin == null) throw NullPointerException()
        if (settings == null) throw NullPointerException()
        if (effectiveFrom == null) throw NullPointerException()
        name = text(name, 120, false, "programme name")
        reason = text(reason, 2000, false, "revision reason")
        if (origin == Origin.TEMPLATE) GymWorkoutDefinition.requireId(templateId, "template")
        else require(templateId == null) { "Only templates have template provenance." }
        blocks = Immutable.copyList(blocks ?: throw NullPointerException())
        tradeoffs = Immutable.copyList(tradeoffs ?: throw NullPointerException())
        require(blocks!!.isNotEmpty() && blocks!!.size <= 12 && tradeoffs!!.size <= 100) {
            "A programme needs 1–12 blocks and bounded explanations."
        }
        val ids = mutableSetOf<String>()
        val sessions = mutableSetOf<String>()
        var next = blocks!![0].start()
        var weeks = 0
        for (block in blocks!!) {
            require(ids.add(block.id()) && block.start() == next) {
                "Programme blocks must be contiguous and uniquely identified."
            }
            weeks += block.weeks()
            next = block.end().plusDays(1)
            for (workout in block.workouts()) require(sessions.add(workout.id())) {
                "Duplicate session ID."
            }
        }
        require(
            weeks <= 52 &&
                effectiveFrom.toEpochDay() >= blocks!![0].start().toEpochDay() &&
                effectiveFrom.toEpochDay() <= next.minusDays(1).toEpochDay()
        ) {
            "A programme spans at most 52 weeks with an in-range effective date."
        }
        for (note in tradeoffs!!) text(note, 2000, false, "trade-off")
    }

    fun id(): String = id!!

    fun revision(): Int = revision

    fun parentRevision(): Int = parentRevision

    fun createdAt(): Instant = createdAt!!

    fun name(): String = name!!

    fun origin(): Origin = origin!!

    fun templateId(): String? = templateId

    fun settings(): Settings = settings!!

    fun blocks(): List<Block> = blocks!!

    fun effectiveFrom(): LocalDate = effectiveFrom!!

    fun reason(): String = reason!!

    fun tradeoffs(): List<String> = tradeoffs!!

    fun start(): LocalDate = blocks!![0].start()

    fun end(): LocalDate = blocks!!.last().end()

    fun workouts(): List<Workout> =
        Immutable.copyList(
            blocks!!
                .flatMap { it.workouts() }
                .sortedWith(compareBy<Workout> { it.date().toEpochDay() }.thenBy { it.id() })
        )

    override fun toString(): String =
        "StrengthProgramme[id=$id, revision=$revision, parentRevision=$parentRevision, createdAt=$createdAt, name=$name, origin=$origin, templateId=$templateId, settings=$settings, blocks=$blocks, effectiveFrom=$effectiveFrom, reason=$reason, tradeoffs=$tradeoffs]"

    companion object {
        const val FORMAT_VERSION: Int = 1

        @JvmStatic
        fun text(value: String?, maximum: Int, optional: Boolean, label: String): String? {
            if (value == null && optional) return null
            require(value != null && !isJavaBlank(value) && value.length <= maximum) {
                "Provide $label (up to $maximum characters)."
            }
            return value
        }
    }
}
