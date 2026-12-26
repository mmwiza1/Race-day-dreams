package org.racedaydreams.domain.presentation

import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.PhysicalRunSessions
import org.racedaydreams.domain.coaching.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/** Labelled calendar entries. A blank date is never sufficient evidence of rest. */
object CalendarData {
    enum class Category {
        EASY,
        QUALITY,
        LONG,
        STRENGTH,
        RACE,
        REST,
        RUN,
        CLIMB,
    }

    enum class State {
        PLANNED,
        COMPLETED,
        NOT_COMPLETED,
        MOVED,
        SKIPPED,
    }

    data class Entry
    @JvmOverloads
    constructor(
        private val category: Category?,
        private val state: State?,
        private val label: String?,
        private val id: String?,
        private val activityId: String?,
        /** UX26-013: a strength workout finished early (saved as partially completed). */
        private val partial: Boolean = false,
    ) {
        fun category(): Category? = category

        fun state(): State? = state

        fun label(): String? = label

        fun id(): String? = id

        fun activityId(): String? = activityId

        fun partial(): Boolean = partial

        fun description(): String =
            "$label: " +
                if (partial) "partially completed" else state!!.name.lowercase().replace('_', ' ')

        override fun toString(): String =
            "Entry[category=$category, state=$state, label=$label, id=$id, activityId=$activityId, partial=$partial]"
    }

    @JvmStatic
    fun withGym(
        date: LocalDate,
        today: LocalDate,
        original: List<Entry>,
        gym: GymProgramme?,
        actualByPrescription: Map<String, String?>,
    ): List<Entry> {
        if (gym == null || before(date, gym.start()) || before(gym.end(), date)) return original
        val out = withoutGenericStrength(original)
        for (s in gym.sessions()) if (s.date() == date) {
            out.removeAll { it.category() == Category.REST }
            if (!actualByPrescription.containsKey(s.id()))
                out.add(
                    Entry(
                        Category.STRENGTH,
                        if (before(date, today)) State.NOT_COMPLETED else State.PLANNED,
                        "${s.title()} · programmed strength",
                        s.id(),
                        null,
                    )
                )
        }
        return Immutable.copyList(out)
    }

    @JvmStatic
    fun withAuthoredGym(
        date: LocalDate,
        today: LocalDate,
        original: List<Entry>,
        programme: StrengthProgramme?,
        actualByPrescription: Map<String, String?>,
    ): List<Entry> {
        if (programme == null || before(date, programme.start()) || before(programme.end(), date))
            return original
        val out = withoutGenericStrength(original)
        for (w in programme.workouts()) if (w.date() == date) {
            out.removeAll { it.category() == Category.REST }
            if (!actualByPrescription.containsKey(w.id()))
                out.add(
                    Entry(
                        Category.STRENGTH,
                        if (before(date, today)) State.NOT_COMPLETED else State.PLANNED,
                        "${w.definition().title()} · programmed strength",
                        w.id(),
                        null,
                    )
                )
        }
        return Immutable.copyList(out)
    }

    private fun withoutGenericStrength(original: List<Entry>) =
        original
            .filterNot {
                it.category() == Category.STRENGTH &&
                    it.state() == State.PLANNED &&
                    it.label()!!.equals("Strength routine")
            }
            .toMutableList()

    @JvmStatic
    fun category(c: WorkoutCategory): Category =
        when (c) {
            WorkoutCategory.RECOVERY_RUN,
            WorkoutCategory.EASY_RUN,
            WorkoutCategory.ZONE_2_RUN -> Category.EASY
            WorkoutCategory.LONG_RUN -> Category.LONG
            WorkoutCategory.RACE -> Category.RACE
            WorkoutCategory.CUSTOM_RUN -> Category.RUN
            else -> Category.QUALITY
        }

    @JvmStatic
    fun outsideMonth(date: LocalDate, month: LocalDate): Boolean =
        date.getYear() != month.getYear() || date.getMonthValue() != month.getMonthValue()

    /**
     * The recorded runs, looked up by day and by planned workout. Grouping copies of the same run
     * reads the whole history, so a screen showing many days builds this once and passes it to
     * each.
     */
    class RecordedRuns(activities: List<ActivityRecord>) {
        private val byDate = activities.groupBy(::runDate)
        private val byWorkout =
            activities.filter { it.plannedWorkoutId() != null }.groupBy { it.plannedWorkoutId() }
        private val copies =
            PhysicalRunSessions.sessions(activities)
                .filter { it.duplicates.isNotEmpty() }
                .flatMap { session ->
                    val ids = session.records().map { it.id() }
                    ids.map { it to ids }
                }
                .toMap()

        internal fun on(date: LocalDate): List<ActivityRecord> = byDate[date].orEmpty()

        internal fun forWorkout(id: String): ActivityRecord? = byWorkout[id]?.first()

        /** This run and other sources' copies of it, which are not listed as extra runs. */
        internal fun sameRun(id: String): List<String> = copies[id] ?: listOf(id)
    }

    @JvmStatic
    @JvmOverloads
    fun day(
        date: LocalDate,
        today: LocalDate,
        plan: PlanVersion?,
        workouts: List<PlannedWorkout>,
        activities: List<ActivityRecord>,
        strength: List<StrengthSession>,
        strengthLinks: Map<String, LocalDate>,
        decisions: List<WorkoutDecision>,
        partialStrength: Set<String> = emptySet(),
        runs: RecordedRuns = RecordedRuns(activities),
    ): List<Entry> {
        val out = mutableListOf<Entry>()
        val represented = mutableSetOf<String>()
        fun represent(a: ActivityRecord) = represented.addAll(runs.sameRun(a.id()))
        val latest = HashMap<String, WorkoutDecision>()
        for (d in decisions) {
            val old = latest[d.workoutId()]
            if (old == null || old.at().isBefore(d.at())) latest[d.workoutId()] = d
        }
        for (w in workouts) if (w.date() == date) {
            val a = runs.forWorkout(w.id())
            val decision = latest[w.id()]
            if (a != null) {
                if (runDate(a) == date) {
                    out.add(
                        Entry(
                            category(w.category()),
                            State.COMPLETED,
                            label(w),
                            w.id(),
                            a.id(),
                        )
                    )
                    represent(a)
                } else
                    out.add(
                        Entry(
                            category(w.category()),
                            State.MOVED,
                            "${label(w)} · completed on another day",
                            w.id(),
                            a.id(),
                        )
                    )
            } else if (decision == null || decision.kind() != WorkoutDecision.Kind.SKIPPED)
                out.add(
                    Entry(
                        category(w.category()),
                        if (before(date, today)) State.NOT_COMPLETED else State.PLANNED,
                        label(w),
                        w.id(),
                        null,
                    )
                )
        }
        for (a in runs.on(date)) if (a.id() !in represented) {
            represent(a)
            val w = workouts.firstOrNull { it.id() == a.plannedWorkoutId() }
            out.add(
                Entry(
                    if (w == null) Category.RUN else category(w.category()),
                    State.COMPLETED,
                    if (w == null) "Recorded run" else label(w),
                    a.plannedWorkoutId(),
                    a.id(),
                )
            )
        }
        for (s in strength) if (strengthDate(s) == date)
            out.add(
                Entry(
                    Category.STRENGTH,
                    State.COMPLETED,
                    if (s.hasRecordedDuration()) "Strength · ${s.duration().getSeconds() / 60} min"
                    else "Strength",
                    s.id(),
                    null,
                    s.id() in partialStrength,
                )
            )
        if (
            plan != null &&
                !before(date, plan.plan().startDate()) &&
                !before(plan.plan().endDate(), date) &&
                date.getDayOfWeek() in plan.goalSnapshot().preferences().gymDays() &&
                strength.none { strengthDate(it) == date } &&
                strengthLinks.values.none { date == it }
        )
            out.add(Entry(Category.STRENGTH, State.PLANNED, "Strength routine", null, null))
        for ((id, linked) in strengthLinks) if (linked == date) {
            val s = strength.firstOrNull { it.id() == id && strengthDate(it) != date }
            if (s != null)
                out.add(
                    Entry(
                        Category.STRENGTH,
                        State.COMPLETED,
                        "Strength · completed on ${formatGymProgrammeDate(strengthDate(s))}",
                        s.id(),
                        null,
                        s.id() in partialStrength,
                    )
                )
        }
        for (d in latest.values) if (d.originalDate() == date) {
            val w = workouts.firstOrNull { it.id() == d.workoutId() }
            if (d.kind() == WorkoutDecision.Kind.SKIPPED || date != d.movedTo())
                out.add(
                    Entry(
                        if (w == null) Category.RUN else category(w.category()),
                        if (d.kind() == WorkoutDecision.Kind.SKIPPED) State.SKIPPED
                        else State.MOVED,
                        if (d.kind() == WorkoutDecision.Kind.SKIPPED) "Skipped by choice"
                        else "Moved to ${formatGymProgrammeDate(d.movedTo()!!)}",
                        d.workoutId(),
                        null,
                    )
                )
        }
        if (
            out.isEmpty() &&
                plan != null &&
                !before(date, plan.plan().startDate()) &&
                !before(plan.plan().endDate(), date) &&
                date.getDayOfWeek() in plan.goalSnapshot().preferences().runningDays()
        )
            out.add(Entry(Category.REST, State.PLANNED, "Rest day", null, null))
        return coachingReadOnlyList(out)
    }

    private fun runDate(a: ActivityRecord): LocalDate =
        org.racedaydreams.domain.activity.ActivityDates.localDate(a)

    private fun strengthDate(s: StrengthSession): LocalDate =
        CalendarDates.atOffset(s.startedAt(), s.offset())

    private fun before(a: LocalDate, b: LocalDate): Boolean = a.toEpochDay() < b.toEpochDay()

    /** A "long run" so short that the name would mislead: a new runner's first weeks. */
    fun shortEndurance(w: PlannedWorkout): Boolean =
        w.category() == WorkoutCategory.LONG_RUN &&
            (w.distanceKm()?.let { it < SHORT_ENDURANCE_KM }
                ?: w.duration()?.let { it.getSeconds() < SHORT_ENDURANCE_SECONDS }
                ?: false)

    /** The name of one planned run. */
    fun label(w: PlannedWorkout): String =
        if (shortEndurance(w)) "Easy endurance run" else label(w.category())

    private const val SHORT_ENDURANCE_KM = 4.0
    private const val SHORT_ENDURANCE_SECONDS = 30 * 60L

    @JvmStatic
    fun label(c: WorkoutCategory): String =
        when (c) {
            WorkoutCategory.TEMPO_THRESHOLD_RUN -> "Tempo run"
            WorkoutCategory.ZONE_2_RUN -> "Zone 2 run"
            else -> c.name.lowercase().replace('_', ' ').replaceFirstChar { c.name.first() }
        }
}
