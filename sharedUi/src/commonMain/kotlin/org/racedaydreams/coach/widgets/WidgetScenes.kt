package org.racedaydreams.coach.widgets

/**
 * What a widget page says, already worded and rounded. Android, the iPhone extension and the
 * Settings preview only draw these; none of them calculates training. Dates are epoch days so that
 * "today" and the days to a race are right at midnight without the app running.
 */
enum class WidgetSport(val label: String) {
    RUN("Run"),
    GYM("Strength"),
    CLIMB("Bouldering"),
    RACE("Race"),
    IDLE("Rest"),
}

enum class WidgetMark(val label: String) {
    PLANNED(""),
    DONE("Done"),
    PARTLY("Partly done"),
    EASED("Eased");

    val finished: Boolean
        get() = this == DONE || this == PARTLY
}

/** One session. [id] is an opaque routing key, never a command. */
data class WidgetItem(
    val sport: WidgetSport,
    val title: String,
    val date: Long,
    /** "Fri 25 Dec"; [day] replaces it for today and tomorrow. */
    val dateText: String,
    val figure: String = "",
    val detail: String = "",
    val context: String = "",
    val mark: WidgetMark = WidgetMark.PLANNED,
    val id: String? = null,
) {
    fun day(today: Long): String =
        when (date - today) {
            0L -> "Today"
            1L -> "Tomorrow"
            else -> dateText
        }
}

sealed interface WidgetScene {
    /** The items of one day in order, or a [message] when there are none; [next] comes after it. */
    data class Day(
        val items: List<WidgetItem>,
        val next: WidgetItem? = null,
        val message: String = "",
        val hint: String = "",
        val rest: Boolean = false,
    ) : WidgetScene {
        val left: List<WidgetItem>
            get() = items.filter { !it.mark.finished }
    }

    data class Race(
        val id: String,
        val name: String,
        val date: Long,
        val dateText: String,
        val distance: String,
        /** "Main goal", "Important" or "Training race". */
        val priority: String,
        /** Smart shows the race from this many days before it. */
        val window: Int,
        /** First day and length of the programme that builds towards it; 0 weeks when none does. */
        val programmeStart: Long = 0,
        val programmeWeeks: Int = 0,
    ) : WidgetScene {
        fun days(today: Long): Long = (date - today).coerceAtLeast(0)

        fun week(today: Long): String {
            val week = (today - programmeStart).floorDiv(7) + 1
            return if (programmeWeeks > 0 && week in 1..programmeWeeks)
                "Week $week of $programmeWeeks"
            else ""
        }
    }

    /** [of] is 0 when nothing is planned, so no target or bar is shown. */
    data class Week(
        val sport: WidgetSport,
        val done: String,
        val unit: String,
        val target: String,
        val brief: String,
        val value: Double,
        val of: Double,
        val sessions: String,
        val next: String,
        /** 0.35: a week of one kind of session has its own name. */
        val title: String = "",
    ) : WidgetScene {
        val name: String
            get() =
                title.ifEmpty {
                    if (sport == WidgetSport.GYM) "Strength this week" else "Running this week"
                }
    }

    data class Cell(
        val date: Long,
        val letter: String,
        val number: Int,
        val marks: List<Pair<WidgetSport, WidgetMark>>,
    )

    data class Plan(val title: String, val cells: List<Cell>, val items: List<WidgetItem>) :
        WidgetScene {
        /** "3 sessions and a race left"; a missed day is never counted or named. */
        fun summary(today: Long): String {
            val ahead =
                cells
                    .filter { it.date >= today }
                    .flatMap { it.marks }
                    .filter { !it.second.finished }
            val races = ahead.count { it.first == WidgetSport.RACE }
            val sessions = ahead.size - races
            val parts =
                listOfNotNull(
                    if (sessions > 0) "$sessions ${if (sessions == 1) "session" else "sessions"}"
                    else null,
                    when (races) {
                        0 -> null
                        1 -> "a race"
                        else -> "$races races"
                    },
                )
            return if (parts.isEmpty()) "" else parts.joinToString(" and ") + " left"
        }
    }

    /** [last] is empty before the first recorded climb. */
    data class Climb(
        val last: String,
        val sends: Int,
        val detail: String,
        val next: String,
        val projects: List<Project>,
    ) : WidgetScene

    data class Project(val id: String, val name: String, val attempts: String)
}

/** "Tomorrow: long run, 16 km". */
fun WidgetItem.brief(today: Long): String =
    "${day(today)}: " +
        (if (sport == WidgetSport.RACE) title else title.replaceFirstChar { it.lowercase() }) +
        (if (figure.isEmpty()) "" else ", $figure")

/** The heading of a day with nothing left to do. */
val WidgetScene.Day.headline: String
    get() =
        when {
            message.isNotEmpty() -> message
            rest -> "Rest day"
            items.any { it.mark == WidgetMark.PARTLY } -> "Partly done today"
            else -> "All done today"
        }

fun WidgetScene.Day.follow(today: Long): String = next?.brief(today) ?: hint

/** Everything a page holds as one sentence, including what did not fit. */
fun WidgetScene.spoken(today: Long): String {
    fun say(vararg parts: String) = parts.filter { it.isNotBlank() }.joinToString(". ")
    return when (this) {
        is WidgetScene.Day ->
            if (left.isEmpty()) say(headline, follow(today))
            else items.joinToString(". ") { it.spoken(today) }
        is WidgetScene.Race -> {
            val days = days(today)
            say(
                name,
                when (days) {
                    0L -> "Race day"
                    1L -> "1 day to go"
                    else -> "$days days to go"
                },
                distance,
                dateText,
                priority,
                week(today),
            )
        }
        is WidgetScene.Week -> say(name, "$done $unit $target".trim(), sessions, next)
        is WidgetScene.Plan ->
            say(
                "Week plan $title",
                summary(today),
                *ahead(today).map { it.spoken(today) }.toTypedArray(),
            )
        is WidgetScene.Climb ->
            say(
                "Bouldering",
                if (last.isEmpty()) "No climbs recorded" else "Last climb $last. $sends sends",
                detail,
                if (next.isEmpty()) "" else "Next climb $next",
                *projects.map { "${it.name}, ${it.attempts}" }.toTypedArray(),
            )
    }
}

fun WidgetItem.spoken(today: Long): String =
    listOf(sport.label, day(today), mark.label, title, figure, detail, context)
        .filter { it.isNotBlank() }
        .distinct()
        .joinToString(". ")

/** The sessions a week plan still lists: today's and later ones. */
fun WidgetScene.Plan.ahead(today: Long): List<WidgetItem> = items.filter { it.date >= today }

/**
 * What a day's cell shows: a planned session that has passed is left out, never marked as missed.
 */
fun WidgetScene.Cell.shown(today: Long): List<Pair<WidgetSport, WidgetMark>> =
    marks.filter { date >= today || it.second.finished }
