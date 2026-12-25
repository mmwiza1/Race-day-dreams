package org.racedaydreams.coach.widgets

import kotlin.math.roundToInt
import kotlinx.serialization.json.*
import org.racedaydreams.coach.CoachUiState
import org.racedaydreams.coach.DisplayUnits
import org.racedaydreams.coach.INTENDED_STRENGTH
import org.racedaydreams.coach.climbing.climbingTime
import org.racedaydreams.coach.programmeSchedule
import org.racedaydreams.coach.season
import org.racedaydreams.coach.sharedCalendarDays
import org.racedaydreams.domain.activity.PlannedRunningWeek
import org.racedaydreams.domain.activity.RecordedWeekAggregation
import org.racedaydreams.domain.climbing.ClimbOutcome
import org.racedaydreams.domain.climbing.ClimbingProjectHistory
import org.racedaydreams.domain.climbing.PlannedClimb
import org.racedaydreams.domain.coaching.WorkoutDecision
import org.racedaydreams.domain.hyrox.HyroxPhases
import org.racedaydreams.domain.hyrox.isHyrox
import org.racedaydreams.domain.presentation.CalendarData
import org.racedaydreams.domain.race.RacePriority
import org.racedaydreams.domain.settings.AccentColour
import org.racedaydreams.domain.settings.ColourDiscipline
import org.racedaydreams.domain.strength.StrengthVolume
import org.racedaydreams.domain.time.CalendarDates
import org.racedaydreams.domain.time.Instants
import org.racedaydreams.domain.wellbeing.AcceptedAdjustment

/**
 * Everything the widgets can show for the next [DAYS] days, prepared by the app in one file. Pages
 * that say the same thing on several days are stored once.
 */
data class WidgetSnapshot(
    val zone: String,
    val days: List<Day>,
    val scenes: List<WidgetScene>,
    val races: List<WidgetScene.Race> = emptyList(),
    val setups: WidgetSetups = WidgetSetups(),
    val accents: Map<ColourDiscipline, AccentColour> = emptyMap(),
) {
    data class Day(
        val date: Long,
        val pages: Map<WidgetPage, Int>,
        /** What today itself shows; also used when nothing else can be shown. */
        val idle: WidgetScene.Day,
        /** Pages for training still to do, best first; empty when there is none. */
        val left: List<WidgetPage> = emptyList(),
        /** Pages for a finished or free day, best first. */
        val after: List<WidgetPage> = emptyList(),
        /** Something is already recorded for this day. */
        val started: Boolean = false,
        val mainRace: String? = null,
    )

    fun scene(day: Day, page: WidgetPage): WidgetScene? = day.pages[page]?.let(scenes::getOrNull)

    /** A snapshot from another time zone or too long ago is never shown as current training. */
    fun day(date: Long, currentZone: String): Day =
        days.firstOrNull { zone == currentZone && it.date == date } ?: unavailableDay(date)

    fun encode(): String = WidgetSnapshotJson.encode(this)

    companion object {
        const val VERSION = 2
        const val DAYS = 8
        const val MAX_BYTES = 48 * 1024
        /** Far enough to name the next session after a quiet week. */
        private const val AHEAD = 21

        private val UNAVAILABLE =
            WidgetScene.Day(
                emptyList(),
                message = "Training unavailable",
                hint = "Open Race Day Dreams to refresh.",
            )

        fun unavailableDay(date: Long) = Day(date, emptyMap(), UNAVAILABLE)

        fun unavailable(today: Long, zone: String) =
            WidgetSnapshot(zone, (today until today + DAYS).map(::unavailableDay), emptyList())

        fun decode(text: String): WidgetSnapshot = WidgetSnapshotJson.decode(text)

        fun build(state: CoachUiState, today: Long, zone: String): WidgetSnapshot =
            if (state.loading) unavailable(today, zone) else Builder(state, today, zone).build()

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
                previous.strengthPlannedDates == next.strengthPlannedDates &&
                previous.partialStrengthSessions == next.partialStrengthSessions &&
                previous.climbingSessions == next.climbingSessions &&
                previous.climbingProjects == next.climbingProjects &&
                previous.plannedClimbs == next.plannedClimbs &&
                previous.adjustments == next.adjustments &&
                previous.races == next.races &&
                previous.widgetSetups == next.widgetSetups &&
                previous.disciplineColours == next.disciplineColours &&
                previous.exercises === next.exercises

        fun number(value: Double, places: Int = 1): String {
            val scale = if (places == 0) 1 else 10
            val whole = (value * scale).roundToInt()
            return if (whole % scale == 0) "${whole / scale}"
            else "${whole / scale}.${whole % scale}"
        }

        private val WidgetSport.order: Int
            get() =
                when (this) {
                    WidgetSport.RACE -> 0
                    WidgetSport.RUN -> 1
                    WidgetSport.GYM -> 2
                    else -> 3
                }
    }

    private class Builder(
        private val state: CoachUiState,
        private val today: Long,
        private val zone: String,
    ) {
        private val now = CalendarDates.ofEpochDay(today)
        private val monday = today - (now.getDayOfWeek().getValue() - 1)
        private val imperial = DisplayUnits.imperial(state)
        private val unit = DisplayUnits.distanceUnit(imperial)
        private val season = state.season
        private val calendar =
            sharedCalendarDays(
                    state,
                    CalendarDates.ofEpochDay(monday),
                    (today - monday).toInt() + DAYS + AHEAD,
                    now,
                )
                .mapKeys { it.key.toEpochDay() }
        private val runs =
            (state.currentPlan?.plan()?.workouts() ?: state.plannedWorkouts).associateBy { it.id() }
        private val doneRuns =
            (state.activities.mapNotNull { it.plannedWorkoutId() } +
                    state.runResponses.mapNotNull { it.plannedWorkoutId() })
                .toSet()
        private val skipped =
            state.workoutDecisions
                .groupBy { it.workoutId() }
                .mapNotNull { (id, choices) ->
                    id.takeIf { choices.maxBy { it.at() }.kind() == WorkoutDecision.Kind.SKIPPED }
                }
                .toSet()
        private val eased =
            state.adjustments
                .filter { it.isActive(now) && it.option != AcceptedAdjustment.Option.REST }
                .map { it.targetId }
                .toSet()
        private val prescriptionOf =
            state.gymLinks.values.associate { it.actualSessionId() to it.prescribedSessionId() }
        private val strength = strengthCards()
        private val items =
            calendar.mapValues { (date, entries) ->
                entries
                    .mapNotNull { item(date, it) }
                    .distinctBy { it.id ?: it }
                    .sortedBy { it.sport.order }
            }
        private val scenes = mutableListOf<WidgetScene>()

        /** Wording and exercise choice stay those of the first widget (0.23). */
        private fun strengthCards(): Map<String, WidgetItem> {
            val cards =
                state.authoredGymProgramme?.workouts()?.map { TrainingWidget.authoredStrength(it) }
                    ?: state.gymProgramme
                        ?.let { programme ->
                            programme.sessions().map {
                                TrainingWidget.legacyStrength(
                                    it,
                                    programme.settings().minutes(),
                                    state.exercises,
                                )
                            }
                        }
                        .orEmpty()
            return cards.associate { card ->
                val named = card.signature != null
                card.id to
                    WidgetItem(
                        WidgetSport.GYM,
                        card.signature ?: card.title,
                        card.date,
                        WidgetDates.text(card.date),
                        card.principal,
                        card.detail,
                        if (named) card.title else "",
                        id = card.id,
                    )
            }
        }

        private fun item(date: Long, entry: CalendarData.Entry): WidgetItem? {
            val finished =
                entry.state() == CalendarData.State.COMPLETED ||
                    entry.state() == CalendarData.State.MOVED && entry.activityId() != null
            if (!finished && entry.state() != CalendarData.State.PLANNED) return null
            val id = entry.id()
            val mark =
                when {
                    finished && entry.partial() -> WidgetMark.PARTLY
                    finished || id in doneRuns -> WidgetMark.DONE
                    id in eased -> WidgetMark.EASED
                    else -> WidgetMark.PLANNED
                }
            fun plain(sport: WidgetSport, title: String, figure: String = "", detail: String = "") =
                WidgetItem(sport, title, date, WidgetDates.text(date), figure, detail, mark = mark)
            return when (entry.category()) {
                CalendarData.Category.REST,
                null -> null
                CalendarData.Category.STRENGTH -> {
                    val card = strength[id] ?: strength[prescriptionOf[id]]
                    when {
                        card != null ->
                            card.copy(
                                date = date,
                                dateText = WidgetDates.text(date),
                                detail = if (mark == WidgetMark.EASED) EASED_TEXT else card.detail,
                                mark = mark,
                            )
                        entry.label() == INTENDED_STRENGTH ->
                            plain(WidgetSport.GYM, "Strength day", detail = "No programme yet")
                        else -> plain(WidgetSport.GYM, "Strength workout")
                    }
                }
                CalendarData.Category.CLIMB ->
                    if (finished)
                        plain(
                            WidgetSport.CLIMB,
                            "Bouldering",
                            state.climbingSessions
                                .firstOrNull { it.id == id }
                                ?.let { climbingTime(it.durationSeconds) }
                                .orEmpty(),
                        )
                    else plain(WidgetSport.CLIMB, "Bouldering", detail = "Planned climb")
                CalendarData.Category.RACE -> {
                    val race = season.on(CalendarDates.ofEpochDay(date))
                    WidgetItem(
                        WidgetSport.RACE,
                        race?.title ?: entry.label() ?: "Race",
                        date,
                        WidgetDates.text(date),
                        race?.distance?.label().orEmpty(),
                        mark = mark,
                        id = id,
                    )
                }
                else -> {
                    val workout = runs[id]
                    if (workout == null)
                        plain(
                            WidgetSport.RUN,
                            entry.label() ?: "Run",
                            state.activities
                                .firstOrNull { it.id() == entry.activityId() }
                                ?.distanceMetres()
                                ?.takeIf { it > 0 }
                                ?.let {
                                    "${number(DisplayUnits.distance(it / 1000, imperial))} $unit"
                                }
                                .orEmpty(),
                        )
                    else {
                        val card = TrainingWidget.running(workout, imperial)
                        WidgetItem(
                            WidgetSport.RUN,
                            card.title,
                            date,
                            WidgetDates.text(date),
                            card.principal,
                            if (mark == WidgetMark.EASED) EASED_TEXT else card.detail,
                            mark = mark,
                            id = card.id,
                        )
                    }
                }
            }
        }

        private fun on(date: Long) = items[date].orEmpty()

        /** Sessions still to do from [date] on, soonest first. */
        private fun ahead(date: Long) =
            items.entries
                .asSequence()
                .filter { it.key >= date }
                .sortedBy { it.key }
                .flatMap { it.value }
                .filter { !it.mark.finished }

        private fun index(scene: WidgetScene): Int {
            val found = scenes.indexOf(scene)
            if (found >= 0) return found
            scenes += scene
            return scenes.lastIndex
        }

        fun build(): WidgetSnapshot {
            val days = (today until today + DAYS).map(::day)
            return WidgetSnapshot(
                zone,
                days,
                scenes,
                season.ahead(now).take(MAX_RACES).map(::race),
                state.widgetSetups,
                state.disciplineColours,
            )
        }

        private fun day(date: Long): Day {
            val list = on(date)
            val left = list.filter { !it.mark.finished }
            val next = ahead(date + 1).firstOrNull()
            val idle = today(date, list, next)
            fun nextOf(sport: WidgetSport) =
                ahead(date).firstOrNull { it.sport == sport }?.let { WidgetScene.Day(listOf(it)) }
            val pages =
                buildMap<WidgetPage, WidgetScene?> {
                        put(WidgetPage.DAY, idle)
                        put(WidgetPage.RUN, nextOf(WidgetSport.RUN))
                        put(WidgetPage.STRENGTH, nextOf(WidgetSport.GYM))
                        put(WidgetPage.CLIMB, nextOf(WidgetSport.CLIMB))
                        put(WidgetPage.RUN_WEEK, runWeek(date))
                        put(WidgetPage.STRENGTH_WEEK, strengthWeek(date))
                        put(WidgetPage.CLIMB_PROGRESS, climb(date))
                        put(WidgetPage.WEEK_PLAN, plan(date))
                        put(WidgetPage.HYROX, hyrox(date))
                        put(WidgetPage.HYROX_WEEK, hyroxWeek(date))
                    }
                    .mapNotNull { (page, scene) -> scene?.let { page to index(it) } }
                    .toMap()
            return Day(
                date,
                pages,
                idle,
                when {
                    left.isEmpty() -> emptyList()
                    list.size > 1 -> listOf(WidgetPage.DAY)
                    else ->
                        listOfNotNull(
                            WidgetPage.HYROX.takeIf { left.first().id in hyroxWorkouts },
                            when (left.first().sport) {
                                WidgetSport.GYM -> WidgetPage.STRENGTH
                                WidgetSport.CLIMB -> WidgetPage.CLIMB
                                WidgetSport.RACE -> WidgetPage.RACE
                                else -> WidgetPage.RUN
                            },
                            WidgetPage.DAY,
                        )
                },
                when {
                    left.isNotEmpty() -> emptyList()
                    list.isNotEmpty() ->
                        listOfNotNull(
                            WidgetPage.HYROX_WEEK.takeIf {
                                lastFinished(date, list) == WidgetSport.GYM &&
                                    list.any { it.id in hyroxWorkouts }
                            },
                            when (lastFinished(date, list)) {
                                WidgetSport.GYM -> WidgetPage.STRENGTH_WEEK
                                WidgetSport.CLIMB -> WidgetPage.CLIMB_PROGRESS
                                else -> WidgetPage.RUN_WEEK
                            },
                            WidgetPage.DAY,
                        )
                    idle.rest -> listOf(WidgetPage.DAY)
                    else -> emptyList()
                },
                list.any { it.mark.finished },
                season.primary(CalendarDates.ofEpochDay(date))?.id,
            )
        }

        /** The sport whose record ended last that day. */
        private fun lastFinished(date: Long, list: List<WidgetItem>): WidgetSport {
            val day = CalendarDates.ofEpochDay(date)
            val ends =
                state.activities
                    .filter { org.racedaydreams.domain.activity.ActivityDates.localDate(it) == day }
                    .map { WidgetSport.RUN to it.start().getEpochSecond() } +
                    state.strengthSessions
                        .filter { CalendarDates.atOffset(it.startedAt(), it.offset()) == day }
                        .map { WidgetSport.GYM to it.startedAt().getEpochSecond() } +
                    state.climbingSessions
                        .filter { it.date() == day }
                        .map { WidgetSport.CLIMB to it.startedAt.getEpochSecond() }
            return ends.maxByOrNull { it.second }?.first ?: list.last().sport
        }

        private fun today(date: Long, list: List<WidgetItem>, next: WidgetItem?): WidgetScene.Day {
            if (list.isNotEmpty()) return WidgetScene.Day(list, next)
            val programmes =
                listOfNotNull(
                    state.currentPlan?.plan()?.let {
                        it.startDate().toEpochDay()..it.endDate().toEpochDay()
                    },
                    state.authoredGymProgramme?.let {
                        it.start().toEpochDay()..it.end().toEpochDay()
                    } ?: state.gymProgramme?.let { it.start().toEpochDay()..it.end().toEpochDay() },
                )
            return when {
                next != null && programmes.any { date in it } ->
                    WidgetScene.Day(emptyList(), next, rest = true)
                next != null -> WidgetScene.Day(emptyList(), next, "Nothing scheduled")
                programmes.isNotEmpty() ->
                    WidgetScene.Day(
                        emptyList(),
                        message = "Nothing scheduled",
                        hint = "Open your training plan",
                    )
                state.profile == null &&
                    state.primaryFocus == null &&
                    state.startingPath != "record" ->
                    WidgetScene.Day(
                        emptyList(),
                        message = "Set up your training",
                        hint = "Open Race Day Dreams to get started.",
                    )
                else ->
                    WidgetScene.Day(
                        emptyList(),
                        message = "No active programme",
                        hint = "Open Race Day Dreams to plan your training.",
                    )
            }
        }

        private fun weekOf(date: Long) = date - (date - monday).mod(7L)

        private fun nextText(date: Long, sport: WidgetSport, name: (WidgetItem) -> String): String {
            val next =
                ahead(date).firstOrNull { it.sport == sport && it.date < date + 7 } ?: return ""
            return when (next.date) {
                date -> "${name(next)} today"
                date + 1 -> "${name(next)} tomorrow"
                else -> "${name(next)} on ${WidgetDates.weekday(next.date)}"
            }
        }

        private fun runWeek(date: Long): WidgetScene.Week? {
            val start = weekOf(date)
            val planned =
                PlannedRunningWeek.of(
                    state.currentPlan?.plan()?.workouts().orEmpty(),
                    CalendarDates.ofEpochDay(start),
                    skipped,
                    doneRuns,
                )
            val recorded =
                if (start != monday) null
                else
                    RecordedWeekAggregation.weekly(state.activities, now, 1) {
                            org.racedaydreams.domain.activity.ActivityDates.deviceDate(it)
                        }
                        .last()
            val count = recorded?.activityCount() ?: 0
            if (planned.runs == 0 && count == 0) return null
            val metres = recorded?.distanceMetres() ?: if (count == 0) 0.0 else null
            val sessions =
                if (planned.runs > 0) "${planned.completed} of ${planned.runs} runs"
                else if (count == 1) "1 run" else "$count runs"
            val next = nextText(date, WidgetSport.RUN) { "Next run" }
            if (metres == null)
                return WidgetScene.Week(
                    WidgetSport.RUN,
                    "$count",
                    if (count == 1) "run" else "runs",
                    "",
                    "",
                    0.0,
                    0.0,
                    sessions,
                    next,
                )
            val done = DisplayUnits.distance(metres / 1000, imperial)
            val target = planned.kilometres?.let { DisplayUnits.distance(it, imperial) }
            return WidgetScene.Week(
                WidgetSport.RUN,
                number(done),
                unit,
                target?.let { "of ${number(it)} $unit planned" }.orEmpty(),
                target?.let { "of ${number(it)} $unit" } ?: unit,
                done,
                target ?: 0.0,
                sessions,
                next,
            )
        }

        private fun strengthWeek(date: Long): WidgetScene.Week? {
            val start = weekOf(date)
            val schedule = programmeSchedule(state)
            val planned =
                schedule?.first.orEmpty().filter { it.second.toEpochDay() in start..start + 6 }
            val recorded =
                if (start != monday) null
                else
                    StrengthVolume.weekly(
                            state.strengthSessions,
                            CalendarDates.ofEpochDay(monday),
                            1,
                            Instants.ofEpochSecond((today + 2) * 86_400),
                        )
                        .single()
            val workouts = recorded?.workouts() ?: 0
            if (planned.isEmpty() && workouts == 0) return null
            val completed = planned.count { it.first in schedule!!.second }
            val sets = recorded?.workingSets() ?: 0
            val setText =
                when (sets) {
                    0 -> "No sets yet"
                    1 -> "1 working set"
                    else -> "$sets working sets"
                }
            val next = nextText(date, WidgetSport.GYM) { it.context.ifEmpty { "Strength" } }
            return if (planned.isEmpty())
                WidgetScene.Week(
                    WidgetSport.GYM,
                    "$workouts",
                    if (workouts == 1) "workout" else "workouts",
                    "",
                    if (workouts == 1) "workout" else "workouts",
                    0.0,
                    0.0,
                    setText,
                    next,
                )
            else
                WidgetScene.Week(
                    WidgetSport.GYM,
                    "$completed",
                    "of ${planned.size}",
                    "sessions",
                    "of ${planned.size}",
                    completed.toDouble(),
                    planned.size.toDouble(),
                    setText,
                    next,
                )
        }

        /** Planned HYROX workouts, by id; empty for people without a HYROX race ahead. */
        private val hyroxWorkouts =
            if (season.ahead(now).none { it.isHyrox }) emptyMap()
            else
                state.authoredGymProgramme
                    ?.workouts()
                    .orEmpty()
                    .filter { it.definition().isHyrox }
                    .associateBy { it.id() }

        private fun hyroxPhase(date: Long): String {
            val day = CalendarDates.ofEpochDay(date)
            val race = season.ahead(day).firstOrNull { it.isHyrox } ?: return ""
            val start = state.authoredGymProgramme?.start() ?: return ""
            return HyroxPhases.plan(start, race.date, race.hyrox!!.beginner, race.priority)
                .firstOrNull { date in it.start.toEpochDay()..it.end.toEpochDay() }
                ?.phase
                ?.label
                .orEmpty()
        }

        private fun hyrox(date: Long): WidgetScene.Day? =
            ahead(date)
                .firstOrNull { it.sport == WidgetSport.GYM && it.id in hyroxWorkouts }
                ?.let { WidgetScene.Day(listOf(it.copy(context = hyroxPhase(it.date)))) }

        private fun hyroxWeek(date: Long): WidgetScene.Week? {
            val start = weekOf(date)
            val planned = hyroxWorkouts.values.filter { it.date().toEpochDay() in start..start + 6 }
            if (planned.isEmpty()) return null
            val done = programmeSchedule(state)!!.second
            val completed = planned.count { it.id() in done }
            val next = ahead(date).firstOrNull { it.id in hyroxWorkouts && it.date < date + 7 }
            return WidgetScene.Week(
                WidgetSport.GYM,
                "$completed",
                "of ${planned.size}",
                "sessions",
                "of ${planned.size}",
                completed.toDouble(),
                planned.size.toDouble(),
                hyroxPhase(date).ifEmpty { "HYROX" },
                when {
                    next == null -> ""
                    next.date == date -> "Next session today"
                    next.date == date + 1 -> "Next session tomorrow"
                    else -> "Next session on ${WidgetDates.weekday(next.date)}"
                },
                WidgetPage.HYROX_WEEK.label,
            )
        }

        private fun plan(date: Long): WidgetScene.Plan? {
            val start = weekOf(date)
            val week = start..start + 6
            // A later week has its own scene; days already past keep only what was recorded.
            val cells =
                week.map { day ->
                    val at = CalendarDates.ofEpochDay(day)
                    WidgetScene.Cell(
                        day,
                        at.getDayOfWeek().name.take(1),
                        at.getDayOfMonth(),
                        calendar[day]
                            .orEmpty()
                            .filter { it.state() != CalendarData.State.MOVED }
                            .mapNotNull { item(day, it) }
                            .distinctBy { it.id ?: it }
                            .sortedBy { it.sport.order }
                            .map { it.sport to it.mark },
                    )
                }
            if (cells.all { it.marks.isEmpty() }) return null
            val first = CalendarDates.ofEpochDay(start)
            val last = CalendarDates.ofEpochDay(start + 6)
            return WidgetScene.Plan(
                (if (first.getMonthValue() == last.getMonthValue()) "${first.getDayOfMonth()}"
                else WidgetDates.dayMonth(start)) + "–${WidgetDates.dayMonth(start + 6)}",
                cells,
                week.filter { it >= today }.flatMap { on(it) },
            )
        }

        private fun climb(date: Long): WidgetScene.Climb? {
            val last = state.climbingSessions.maxByOrNull { it.startedAt }
            val next =
                state.plannedClimbs
                    .filter {
                        it.state == PlannedClimb.State.PLANNED && it.date.toEpochDay() >= date
                    }
                    .minOfOrNull { it.date.toEpochDay() }
            val projects =
                state.climbingProjects
                    .filter { !it.archived }
                    .map { it to ClimbingProjectHistory.summary(it, state.climbingSessions) }
                    .filter { it.second.sentOn == null }
                    .sortedByDescending { it.second.lastTried?.toEpochDay() ?: Long.MIN_VALUE }
                    .take(2)
                    .map { (project, history) ->
                        WidgetScene.Project(
                            project.id,
                            project.title,
                            when (history.attempts) {
                                0 -> "Not tried yet"
                                1 -> "1 attempt"
                                else -> "${history.attempts} attempts"
                            },
                        )
                    }
            if (last == null && next == null && projects.isEmpty()) return null
            val flashes = last?.problems?.count { it.outcome == ClimbOutcome.FLASH } ?: 0
            return WidgetScene.Climb(
                last?.let { WidgetDates.text(it.date().toEpochDay()) }.orEmpty(),
                last?.sends() ?: 0,
                last
                    ?.let {
                        listOfNotNull(
                                when (flashes) {
                                    0 -> null
                                    1 -> "1 flash"
                                    else -> "$flashes flashes"
                                },
                                climbingTime(it.durationSeconds),
                            )
                            .joinToString(" · ")
                    }
                    .orEmpty(),
                next?.let(WidgetDates::text).orEmpty(),
                projects,
            )
        }

        private fun race(race: org.racedaydreams.domain.race.SeasonRace): WidgetScene.Race {
            val date = race.date.toEpochDay()
            val plan =
                state.currentPlan
                    ?.takeIf { it.goalSnapshot().raceGoal().raceDate() == race.date }
                    ?.plan()
            val start = plan?.startDate()?.toEpochDay() ?: 0
            return WidgetScene.Race(
                race.id,
                race.title,
                date,
                WidgetDates.text(date),
                race.distance.label(),
                when (race.priority) {
                    RacePriority.A -> "Main goal"
                    RacePriority.B -> "Important"
                    RacePriority.C -> "Training race"
                },
                when (race.priority) {
                    RacePriority.A -> WidgetRules.MAIN_RACE_DAYS
                    RacePriority.B -> WidgetRules.IMPORTANT_RACE_DAYS
                    RacePriority.C -> WidgetRules.TRAINING_RACE_DAYS
                },
                start,
                if (plan == null) 0 else ((date - start) / 7 + 1).toInt().coerceAtLeast(0),
            )
        }
    }
}

private const val EASED_TEXT = "Eased after your check-in"
private const val MAX_RACES = 12
