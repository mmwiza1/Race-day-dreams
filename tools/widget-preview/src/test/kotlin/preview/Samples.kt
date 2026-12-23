package preview

import java.time.LocalDate
import org.racedaydreams.coach.widgets.*
import org.racedaydreams.coach.widgets.WidgetMark.*
import org.racedaydreams.coach.widgets.WidgetSport.*

/** Invented training. Each scene is a separate runner's day, not one connected week. */
object Samples {
    val today = LocalDate.of(2026, 12, 23).toEpochDay()

    private fun item(sport: WidgetSport, title: String, figure: String = "", detail: String = "",
                     context: String = "", mark: WidgetMark = PLANNED, days: Int = 0) =
        WidgetItem(sport, title, today + days, WidgetDates.text(today + days), figure, detail, context, mark)

    private val easy = item(RUN, "Easy run", "8 km", "5:30–6:00 /km")
    private val intervals = item(RUN, "Intervals", "6 × 800 m", "4:15–4:25 /km")
    private val squat = item(GYM, "Barbell back squat", "3 × 8 reps", "6 exercises · ~43 min", "Lower body")
    private val hold = item(GYM, "Single-arm kettlebell suitcase hold", "3 × 35 s / side", "6 exercises · ~43 min", "Full body")
    private val climb = item(CLIMB, "Bouldering", "", "Planned climb")
    private val long = item(RUN, "Long run", "16 km", "Easy effort", days = 1)
    private fun WidgetItem.on(days: Int) = copy(date = today + days, dateText = WidgetDates.text(today + days))
    private val cells = listOf(
        listOf(GYM to DONE), listOf(RUN to DONE), listOf(RUN to DONE, GYM to PLANNED), emptyList(),
        listOf(RUN to PLANNED, CLIMB to PLANNED), emptyList(), listOf(RACE to PLANNED),
    ).mapIndexed { n, marks -> WidgetScene.Cell(today - 2 + n, "MTWTFSS"[n].toString(), 21 + n, marks) }

    private fun race(name: String, days: Int, distance: String, week: Int?, weeks: Int = 0) =
        WidgetScene.Race(name, name, today + days, WidgetDates.text(today + days), distance, "Main goal", 14,
            week?.let { today - 7L * (it - 1) } ?: today, weeks)

    val scenes: Map<String, WidgetScene> = linkedMapOf(
        "easy-run" to WidgetScene.Day(listOf(easy)),
        "intervals" to WidgetScene.Day(listOf(intervals)),
        "strength" to WidgetScene.Day(listOf(squat)),
        "timed-long-name" to WidgetScene.Day(listOf(hold)),
        "hybrid" to WidgetScene.Day(listOf(intervals, squat)),
        "three" to WidgetScene.Day(listOf(easy, squat, climb)),
        "partial" to WidgetScene.Day(listOf(easy.copy(mark = DONE), squat)),
        "done" to WidgetScene.Day(listOf(easy.copy(mark = DONE), squat.copy(mark = DONE)), long),
        "eased" to WidgetScene.Day(listOf(easy.copy(figure = "5 km", detail = "Eased after your check-in", mark = EASED), squat)),
        "rest" to WidgetScene.Day(emptyList(), long, rest = true),
        "empty" to WidgetScene.Day(emptyList(), message = "Nothing scheduled", hint = "Open your training plan"),
        "race" to race("Manchester Half", 46, "Half marathon", 9, 16),
        "race-soon" to race("New Year 10K", 9, "10 km", 11, 12),
        "race-long-name" to race("Great North Eastern Coastal Trail Marathon", 129, "Marathon", 2, 18),
        "race-day" to race("New Year 10K", 0, "10 km", 12, 12),
        "week-run" to WidgetScene.Week(RUN, "21.4", "km", "of 38 km planned", "of 38 km", 21.4, 38.0, "2 of 4 runs", "Next run Fri"),
        "week-gym" to WidgetScene.Week(GYM, "1", "of 3", "sessions", "of 3", 1.0, 3.0, "16 working sets", "Lower body today"),
        "week-gym-done" to WidgetScene.Week(GYM, "2", "of 3", "sessions", "of 3", 2.0, 3.0, "31 working sets", "Upper body on Sat"),
        "week-plan" to WidgetScene.Plan("21–27 Dec", cells, listOf(easy.copy(mark = DONE), squat, easy.copy(figure = "6 km").on(2), climb.on(2), item(RACE, "Winter 10K", "10 km", days = 4))),
        "climb" to WidgetScene.Climb("Sat 19 Dec", 7, "2 flashes · 1 h 35 min", "Fri 25 Dec",
            listOf(WidgetScene.Project("1", "Blue arête", "14 attempts"), WidgetScene.Project("2", "V5 project", "6 attempts"))),
        "climb-new" to WidgetScene.Climb("", 0, "", "Fri 25 Dec", emptyList()),
    )
}
