package org.racedaydreams.coach.widgets

import kotlin.math.roundToInt
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.*
import org.racedaydreams.coach.CoachUiState
import org.racedaydreams.coach.DisplayUnits
import org.racedaydreams.coach.intendedStrengthDay
import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.WorkoutCategory
import org.racedaydreams.domain.WorkoutSegment
import org.racedaydreams.domain.climbing.PlannedClimb
import org.racedaydreams.domain.coaching.WorkoutDecision
import org.racedaydreams.domain.coaching.goalFor
import org.racedaydreams.domain.presentation.CalendarData
import org.racedaydreams.domain.presentation.StrengthPrescriptionText
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.ExerciseMetadata.Role
import org.racedaydreams.domain.time.CalendarDates
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.domain.wellbeing.AcceptedAdjustment

/** A display-only projection of the committed app state. Activity IDs are opaque routing keys. */
object TrainingWidget {
    const val FILE_NAME = "training-widget.json"
    const val VERSION = 1
    const val MAX_BYTES = 24 * 1024
    private const val DAYS = 3

    enum class Discipline(val title: String) {
        RUNNING("Running"),
        STRENGTH("Strength"),
        BOULDERING("Bouldering"),
    }

    enum class Status(val title: String, val detail: String) {
        UPCOMING("Upcoming training", ""),
        REST("Rest day", ""),
        COMPLETE("Training complete", "Today's scheduled training is done."),
        /** 0.27 UX26-013: today's workout was finished early; the calendar says the same. */
        PARTIAL("Training partly done", "Today's workout was finished early."),
        NO_PLAN("No active programme", "Open Race Day Dreams to plan your training."),
        NO_UPCOMING("No upcoming training", "Review your schedule in Race Day Dreams."),
        ONBOARDING("Set up your training", "Open Race Day Dreams to get started."),
        UNAVAILABLE("Training unavailable", "Open Race Day Dreams to refresh."),
    }

    data class Destination(val discipline: Discipline?, val id: String? = null)

    data class Card(
        val discipline: Discipline,
        val id: String,
        val date: Long,
        val title: String,
        val principal: String = "",
        val detail: String = "",
        val signature: String? = null,
        val day: String = "",
    ) {
        fun destination() = Destination(discipline, id)
    }

    data class Day(val date: Long, val status: Status, val cards: List<Card> = emptyList())

    data class Snapshot(val zone: String, val days: List<Day>) {
        fun day(date: Long, currentZone: String): Day =
            days.firstOrNull { zone == currentZone && it.date == date }
                ?: Day(date, Status.UNAVAILABLE)

        fun encode(): String =
            buildJsonObject {
                    put("version", VERSION)
                    put("zone", zone)
                    putJsonArray("days") {
                        days.forEach { day ->
                            addJsonObject {
                                put("date", day.date)
                                put("status", day.status.name)
                                putJsonArray("cards") {
                                    day.cards.forEach { card ->
                                        addJsonObject {
                                            put("discipline", card.discipline.name)
                                            put("id", card.id)
                                            put("date", card.date)
                                            put("day", card.day)
                                            put("title", card.title)
                                            put("principal", card.principal)
                                            put("detail", card.detail)
                                            card.signature?.let { put("signature", it) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                .toString()
    }

    fun today(zone: TimeZone = TimeZone.currentSystemDefault()): Long =
        Clock.System.now().toLocalDateTime(zone).date.toEpochDays().toLong()

    fun decode(text: String): Snapshot {
        require(text.length <= MAX_BYTES)
        val root = Json.parseToJsonElement(text).jsonObject
        require(root.getValue("version").jsonPrimitive.int == VERSION)
        val zone = root.string("zone")
        require(zone.isNotBlank() && zone.length <= 120)
        val days = root.getValue("days").jsonArray
        require(days.size == DAYS)
        val output =
            days.map { item ->
                val day = item.jsonObject
                val date = day.getValue("date").jsonPrimitive.long
                val cards = day.getValue("cards").jsonArray
                require(cards.size <= 2)
                Day(
                    date,
                    Status.valueOf(day.string("status")),
                    cards.map {
                        val card = it.jsonObject
                        Card(
                            Discipline.valueOf(card.string("discipline")),
                            card.string("id").also { id -> require(id.isNotBlank()) },
                            card.getValue("date").jsonPrimitive.long.also { dateOfCard ->
                                require(dateOfCard >= date)
                            },
                            card.string("title"),
                            card.string("principal"),
                            card.string("detail"),
                            card["signature"]?.jsonPrimitive?.content,
                            card.string("day"),
                        )
                    },
                )
            }
        require(output.zipWithNext().all { (first, next) -> next.date == first.date + 1 })
        return Snapshot(zone, output)
    }

    private fun JsonObject.string(key: String): String =
        getValue(key).jsonPrimitive.let {
            require(it.isString && it.content.length <= 256)
            it.content
        }

    fun build(state: CoachUiState, today: Long, zone: String): Snapshot {
        if (state.loading) return unavailable(today, zone)
        val run = state.currentPlan
        val authored = state.authoredGymProgramme
        val legacy = state.gymProgramme.takeIf { authored == null }
        val plannedRuns =
            run?.plan()?.workouts().orEmpty().filter { it.date().toEpochDay() >= today }
        val runIds = plannedRuns.mapTo(mutableSetOf()) { it.id() }
        val linkedRuns =
            if (runIds.isEmpty()) emptySet()
            else
                buildSet {
                    state.activities.mapNotNullTo(this) {
                        it.plannedWorkoutId()?.takeIf(runIds::contains)
                    }
                    state.runResponses.mapNotNullTo(this) {
                        it.plannedWorkoutId()?.takeIf(runIds::contains)
                    }
                }
        val programmeKey = authored?.id() ?: legacy?.id()
        val programmeVersion = authored?.revision() ?: legacy?.version() ?: 0
        val links =
            state.gymLinks.values.filter { link ->
                val prefix = "$programmeKey:v"
                val version =
                    link
                        .versionKey()
                        .takeIf { it.startsWith(prefix) }
                        ?.substring(prefix.length)
                        ?.toIntOrNull()
                programmeKey != null && version != null && version in 1..programmeVersion
            }
        val decisions =
            state.workoutDecisions
                .filter { it.workoutId() in runIds }
                .groupBy { it.workoutId() }
                .mapValues { (_, choices) -> choices.maxBy { it.at() } }
        val actualIds =
            if (links.isEmpty()) emptySet()
            else state.strengthSessions.mapTo(mutableSetOf()) { it.id() }
        val linkedStrength =
            links
                .filter { it.actualSessionId() in actualIds }
                .mapTo(mutableSetOf()) { it.prescribedSessionId() }
        val partialStrength =
            links
                .filter {
                    it.actualSessionId() in actualIds &&
                        it.actualSessionId() in state.partialStrengthSessions
                }
                .mapTo(mutableSetOf()) { it.prescribedSessionId() }
        val completedDates = mutableSetOf<Long>()
        val partialDates = mutableSetOf<Long>()
        val candidates = mutableListOf<Scheduled>()
        for (workout in plannedRuns) {
            val decision = decisions[workout.id()]
            if (workout.id() in linkedRuns) completedDates += workout.date().toEpochDay()
            else if (decision?.kind() != WorkoutDecision.Kind.SKIPPED) {
                candidates +=
                    Scheduled(Discipline.RUNNING, workout.id(), workout.date().toEpochDay()) {
                        running(
                            workout,
                            DisplayUnits.imperial(state),
                            run?.goalFor(workout, state.races)?.distance()?.label(),
                        )
                    }
            }
        }
        // 0.30: a strength session left out after a check-in is not shown as still to do.
        val rested =
            state.adjustments
                .filter {
                    !it.reversed &&
                        it.option == AcceptedAdjustment.Option.REST &&
                        it.targetDate.toEpochDay() >= today
                }
                .mapTo(mutableSetOf()) { it.targetId }
        for (workout in authored?.workouts().orEmpty()) {
            val date = workout.date().toEpochDay()
            if (date < today || workout.id() in rested) continue
            if (workout.id() in partialStrength) partialDates += date
            else if (workout.id() in linkedStrength) completedDates += date
            else
                candidates +=
                    Scheduled(Discipline.STRENGTH, workout.id(), date) { authoredStrength(workout) }
        }
        for (workout in legacy?.sessions().orEmpty()) {
            val date = workout.date().toEpochDay()
            if (date < today || workout.id() in rested) continue
            if (workout.id() in partialStrength) partialDates += date
            else if (workout.id() in linkedStrength) completedDates += date
            else
                candidates +=
                    Scheduled(Discipline.STRENGTH, workout.id(), date) {
                        legacyStrength(workout, legacy!!.settings().minutes(), state.exercises)
                    }
        }
        val ranges =
            listOfNotNull(
                run?.plan()?.let { it.startDate().toEpochDay()..it.endDate().toEpochDay() },
                authored?.let { it.start().toEpochDay()..it.end().toEpochDay() },
                legacy?.let { it.start().toEpochDay()..it.end().toEpochDay() },
            )
        val ordered =
            candidates.sortedWith(compareBy(Scheduled::date, Scheduled::discipline, Scheduled::id))
        val formatted = mutableMapOf<Scheduled, Card>()
        return Snapshot(
            zone,
            (today until today + DAYS).map { date ->
                val upcoming = ordered.asSequence().filter { it.date >= date }
                val first = upcoming.firstOrNull()
                val next =
                    first?.let {
                        // A hybrid day gets one entry per discipline before showing two of the same
                        // kind.
                        upcoming.drop(1).firstOrNull { other ->
                            other.date == date && other.discipline != it.discipline
                        } ?: upcoming.drop(1).firstOrNull()
                    }
                val available = listOfNotNull(first, next)
                val status =
                    when {
                        available.firstOrNull()?.date == date -> Status.UPCOMING
                        // Any workout finished early makes the day partly done, as in the calendar.
                        date in partialDates -> Status.PARTIAL
                        date in completedDates -> Status.COMPLETE
                        state.profile == null &&
                            state.primaryFocus == null &&
                            state.startingPath != "record" &&
                            ranges.isEmpty() -> Status.ONBOARDING
                        ranges.isEmpty() -> Status.NO_PLAN
                        // A planned climb or chosen strength day is not a rest day.
                        available.isNotEmpty() &&
                            ranges.any { date in it } &&
                            !otherTraining(state, date, today) -> Status.REST
                        available.isNotEmpty() -> Status.UPCOMING
                        else -> Status.NO_UPCOMING
                    }
                Day(
                    date,
                    status,
                    available.map { item ->
                        formatted.getOrPut(item, item.card).copy(day = dateLabel(date, item.date))
                    },
                )
            },
        )
    }

    private fun otherTraining(state: CoachUiState, date: Long, today: Long): Boolean {
        val day = CalendarDates.ofEpochDay(date)
        return state.plannedClimbs.any {
            it.date == day && it.state == PlannedClimb.State.PLANNED
        } || state.intendedStrengthDay(day, CalendarDates.ofEpochDay(today))
    }

    /** Snapshots reuse exact committed collections; fast UI-only state updates are ignored. */
    fun sameEvidence(previous: CoachUiState, next: CoachUiState): Boolean =
        previous.profile === next.profile &&
            previous.startingPath == next.startingPath &&
            previous.primaryFocus == next.primaryFocus &&
            previous.currentPlan === next.currentPlan &&
            previous.workoutDecisions === next.workoutDecisions &&
            previous.activities === next.activities &&
            previous.runResponses === next.runResponses &&
            previous.authoredGymProgramme === next.authoredGymProgramme &&
            previous.gymProgramme === next.gymProgramme &&
            previous.gymLinks === next.gymLinks &&
            previous.strengthSessions === next.strengthSessions &&
            previous.partialStrengthSessions == next.partialStrengthSessions &&
            previous.plannedClimbs == next.plannedClimbs &&
            previous.adjustments == next.adjustments &&
            previous.exercises === next.exercises

    fun unavailable(today: Long, zone: String): Snapshot =
        Snapshot(zone, (today until today + DAYS).map { Day(it, Status.UNAVAILABLE) })

    /**
     * Always resolve against current committed data. In particular a widget ID is never a command.
     */
    fun resolve(state: CoachUiState, destination: Destination): Destination {
        val id = destination.id ?: return destination
        val exists =
            when (destination.discipline) {
                Discipline.RUNNING ->
                    state.currentPlan?.plan()?.workouts()?.any { it.id() == id } == true
                Discipline.STRENGTH ->
                    state.authoredGymProgramme?.workouts()?.any { it.id() == id }
                        ?: (state.gymProgramme?.sessions()?.any { it.id() == id } == true)
                else -> false
            }
        return if (exists) destination else Destination(destination.discipline)
    }

    private data class Scheduled(
        val discipline: Discipline,
        val id: String,
        val date: Long,
        val card: () -> Card,
    )

    private fun dateLabel(today: Long, day: Long): String =
        when (day - today) {
            0L -> "Today"
            1L -> "Tomorrow"
            else -> {
                val date = CalendarDates.ofEpochDay(day)
                val month =
                    listOf(
                        "Jan",
                        "Feb",
                        "Mar",
                        "Apr",
                        "May",
                        "Jun",
                        "Jul",
                        "Aug",
                        "Sep",
                        "Oct",
                        "Nov",
                        "Dec",
                    )
                "${date.getDayOfWeek().name.lowercase().take(3).replaceFirstChar { it.uppercase() }} ${date.getDayOfMonth()} ${month[date.getMonthValue() - 1]}"
            }
        }

    internal fun running(workout: PlannedWorkout, imperial: Boolean, race: String?): Card {
        val category = workout.category()
        val work = workout.segments().filter { it.kind() == WorkoutSegment.Kind.RUN }
        val first = work.firstOrNull()
        val repeats =
            category == WorkoutCategory.INTERVALS &&
                work.size > 1 &&
                work.all {
                    it.distanceKm() == first?.distanceKm() && it.duration() == first?.duration()
                }
        val repeatDetail =
            first
                ?.takeIf { repeats }
                ?.let {
                    it.distanceKm()
                        ?.takeIf { km -> km > 0 }
                        ?.let { km -> distance(km, imperial, short = true) }
                        ?: it.duration()
                            ?.getSeconds()
                            ?.takeIf { seconds -> seconds > 0 }
                            ?.let(::duration)
                }
                ?.let { "${work.size} × $it" }
        val principal =
            repeatDetail
                ?: workout.distanceKm()?.takeIf { it > 0 }?.let { distance(it, imperial) }
                ?: workout.duration()?.getSeconds()?.takeIf { it > 0 }?.let(::duration)
                ?: ""
        val pace =
            first
                ?.takeIf { segment ->
                    work.all {
                        it.minimumSecondsPerKm() == segment.minimumSecondsPerKm() &&
                            it.maximumSecondsPerKm() == segment.maximumSecondsPerKm()
                    }
                }
                ?.let { segment ->
                    val fast = segment.minimumSecondsPerKm()?.takeIf { it > 0 }
                    val slow = segment.maximumSecondsPerKm()?.takeIf { it > 0 }
                    val bounds =
                        when {
                            fast != null && slow != null ->
                                if (fast == slow) pace(fast, imperial)
                                else "${pace(fast, imperial)}–${pace(slow, imperial)}"
                            fast != null -> "≥${pace(fast, imperial)}"
                            slow != null -> "≤${pace(slow, imperial)}"
                            else -> null
                        }
                    bounds?.let { "$it /${DisplayUnits.distanceUnit(imperial)}" }
                }
        val effort =
            first
                ?.rpe()
                ?.takeIf { rpe -> work.all { it.rpe() == rpe } }
                ?.let {
                    StrengthPrescriptionText.effortDescription(it).replaceFirstChar { c ->
                        c.uppercase()
                    } + " effort"
                }
        return Card(
            Discipline.RUNNING,
            workout.id(),
            workout.date().toEpochDay(),
            if (category == WorkoutCategory.RACE && !race.isNullOrBlank()) "Race day · $race"
            else CalendarData.label(category),
            principal,
            pace
                ?: effort
                ?: first
                    ?.heartRateZone()
                    ?.takeIf { zone -> work.all { it.heartRateZone() == zone } }
                    ?.let { "Heart rate zone $it" }
                    .orEmpty(),
        )
    }

    private fun pace(seconds: Double, imperial: Boolean): String {
        val displayed = DisplayUnits.pace(seconds, imperial).roundToInt()
        return "${displayed / 60}:${(displayed % 60).toString().padStart(2, '0')}"
    }

    private fun distance(km: Double, imperial: Boolean, short: Boolean = false): String =
        if (short && !imperial && km < 1) "${(km * 1000).roundToInt()} m"
        else "${number(DisplayUnits.distance(km, imperial))} ${DisplayUnits.distanceUnit(imperial)}"

    private fun number(value: Double): String {
        val hundredths = (value * 100).roundToInt()
        return if (hundredths % 100 == 0) (hundredths / 100).toString()
        else "${hundredths / 100}.${(hundredths % 100).toString().padStart(2, '0').trimEnd('0')}"
    }

    private fun duration(seconds: Long): String {
        val minutes = seconds / 60
        val rest = seconds % 60
        return when {
            minutes == 0L -> "$rest s"
            rest == 0L -> "$minutes min"
            else -> "$minutes min $rest s"
        }
    }

    private data class Working(val id: String, val name: String, val target: String) {
        val roles: Set<Role> = ExerciseMetadataCatalog.find(id)?.roles().orEmpty()
        val suitable: Boolean =
            roles.none { it in setOf(Role.DYNAMIC_MOBILITY, Role.STATIC_STRETCH, Role.ACTIVATION) }
    }

    internal fun authoredStrength(workout: StrengthProgramme.Workout): Card {
        val definition = workout.definition()
        val working =
            definition.slots().map { slot ->
                val target = slot.target()
                Working(
                    slot.exercise().id(),
                    slot.exercise().name(),
                    target
                        ?.let {
                            targetText(
                                slot.exercise().id(),
                                it.sets(),
                                it.minimumReps(),
                                it.maximumReps(),
                                it.seconds(),
                                it.metres(),
                            )
                        }
                        .orEmpty(),
                )
            }
        val minutes =
            definition
                .slots()
                .takeIf { slots -> slots.isNotEmpty() && slots.all { it.target() != null } }
                ?.let { WorkoutDuration.estimatedMinutes(it) }
        return strength(workout.id(), workout.date(), definition.title(), working, minutes)
    }

    private fun legacyStrength(
        workout: GymProgramme.Session,
        budget: Int,
        exercises: List<StrengthExercise>,
    ): Card {
        val working =
            workout.exercises().map { target ->
                val id = target.exerciseId()
                val name =
                    ExerciseCatalog.definition(id)?.exercise()?.name()
                        ?: exercises.firstOrNull { it.id() == id }?.name()
                        ?: "Exercise"
                Working(
                    id,
                    name,
                    targetText(
                        id,
                        target.sets(),
                        target.minimumReps(),
                        target.maximumReps(),
                        target.seconds()?.toLong(),
                        target.metres(),
                    ),
                )
            }
        return strength(
            workout.id(),
            workout.date(),
            workout.title(),
            working,
            workout.estimatedMinutes(budget),
        )
    }

    private fun targetText(
        id: String,
        sets: Int,
        min: Int?,
        max: Int?,
        seconds: Long?,
        metres: Double?,
    ): String {
        val side =
            if (ExerciseConventions.count(id) == ExerciseConventions.Count.EACH_SIDE) " / side"
            else ""
        val measure =
            when {
                seconds != null -> duration(seconds)
                metres != null -> "${number(metres)} m"
                min == max -> "$min reps"
                else -> "$min–$max reps"
            }
        return "$sets × $measure$side"
    }

    private val compound =
        setOf(
            Role.SQUAT,
            Role.HINGE,
            Role.HIP_EXTENSION,
            Role.UNILATERAL,
            Role.HORIZONTAL_PUSH,
            Role.VERTICAL_PUSH,
            Role.HORIZONTAL_PULL,
            Role.VERTICAL_PULL,
        )
    private val focusRoles =
        listOf(
            listOf("posterior", "glute", "hinge") to setOf(Role.HINGE, Role.HIP_EXTENSION),
            listOf("lower", "leg") to
                setOf(Role.SQUAT, Role.HINGE, Role.HIP_EXTENSION, Role.UNILATERAL),
            listOf("push") to setOf(Role.HORIZONTAL_PUSH, Role.VERTICAL_PUSH),
            listOf("pull", "back") to setOf(Role.HORIZONTAL_PULL, Role.VERTICAL_PULL),
            listOf("upper") to
                setOf(
                    Role.HORIZONTAL_PUSH,
                    Role.VERTICAL_PUSH,
                    Role.HORIZONTAL_PULL,
                    Role.VERTICAL_PULL,
                ),
            listOf("core") to setOf(Role.CORE),
            listOf("conditioning") to setOf(Role.CONDITIONING),
            listOf("arms") to setOf(Role.ISOLATION),
        )

    private fun strength(
        id: String,
        date: LocalDate,
        title: String,
        slots: List<Working>,
        minutes: Int?,
    ): Card {
        val mobility = title.contains("mobility", true) || title.contains("stretch", true)
        val working =
            slots.filter(Working::suitable).ifEmpty { if (mobility) slots else emptyList() }
        val words = title.lowercase().split(Regex("[^a-z]+"))
        val focus = focusRoles.firstOrNull { (keywords, _) -> keywords.any { it in words } }?.second
        val signature =
            working.firstOrNull {
                Role.PRIMARY_STRENGTH in it.roles &&
                    (focus == null || it.roles.any(focus::contains))
            }
                ?: working.firstOrNull { focus != null && it.roles.any(focus::contains) }
                ?: working.firstOrNull { focus == null && it.roles.any(compound::contains) }
                ?: working.firstOrNull()
        val summary =
            buildList {
                    if (working.isNotEmpty())
                        add("${working.size} " + if (working.size == 1) "exercise" else "exercises")
                    if (minutes != null) add("~$minutes min")
                }
                .joinToString(" · ")
        return Card(
            Discipline.STRENGTH,
            id,
            date.toEpochDay(),
            title,
            signature?.target.orEmpty(),
            summary,
            signature?.name,
        )
    }
}
