package preview

enum class D(val label: String, val icon: Int, val c: Int, val soft: Int, val ink: Int, val chip: Int, val tile: Int, val full: Int, val bar: Int, val dot: Int, val ring: Int) {
    RUN("Run", R.drawable.ic_run, R.color.run, R.color.run_c, R.color.run_i, R.drawable.chip_run, R.drawable.bg_run_c, R.drawable.bg_run_full, R.layout.bar_run, R.drawable.dot_run, R.drawable.ring_run),
    GYM("Strength", R.drawable.ic_gym, R.color.gym, R.color.gym_c, R.color.gym_i, R.drawable.chip_gym, R.drawable.bg_gym_c, R.drawable.bg_gym_full, R.layout.bar_gym, R.drawable.dot_gym, R.drawable.ring_gym),
    CLIMB("Bouldering", R.drawable.ic_climb, R.color.climb, R.color.climb_c, R.color.climb_i, R.drawable.chip_climb, R.drawable.bg_climb_c, R.drawable.bg_climb_full, R.layout.bar_climb, R.drawable.dot_climb, R.drawable.ring_climb),
    RACE("Race", R.drawable.ic_flag, R.color.run, R.color.run_c, R.color.run_i, R.drawable.chip_run, R.drawable.bg_run_c, R.drawable.bg_run_full, R.layout.bar_run, R.drawable.dot_run, R.drawable.ring_run),
    IDLE("Rest", R.drawable.ic_rest, R.color.idle, R.color.idle_c, R.color.idle_i, R.drawable.chip_idle, R.drawable.bg_idle_c, R.drawable.bg_idle_full, R.layout.bar_idle, R.drawable.dot_idle, R.drawable.ring_idle),
}

enum class Mark { PLANNED, DONE, PARTLY, EASED }

/** [title] and [figure] use the wording the current widget already produces. */
data class Item(val d: D, val title: String, val figure: String = "", val detail: String = "", val context: String = "",
                val mark: Mark = Mark.PLANNED, val day: String = "Today", val short: String = title)

sealed interface Scene
/** Each scene is a separate invented runner's day, not one connected week. [items] is today, in order; [next] is the first session after today. */
data class Day(val items: List<Item>, val next: Item? = null, val rest: Boolean = false, val message: String = "", val hint: String = "") : Scene
data class Race(val name: String, val days: Int, val distance: String, val date: String, val priority: String, val context: String) : Scene
data class Week(val d: D, val done: String, val unit: String, val target: String, val value: Double, val of: Double,
                val sessions: String, val left: String, val brief: String) : Scene
data class Cell(val letter: String, val date: Int, val marks: List<Pair<D, Mark>>, val today: Boolean = false)
data class Month(val title: String, val cells: List<Cell>, val items: List<Item>, val summary: String) : Scene
data class Climb(val last: String, val sends: Int, val detail: String, val next: String, val projects: List<Pair<String, String>>) : Scene

object Samples {
    val easy = Item(D.RUN, "Easy run", "8 km", "5:30–6:00 /km")
    val intervals = Item(D.RUN, "Intervals", "6 × 800 m", "4:15–4:25 /km")
    val squat = Item(D.GYM, "Barbell back squat", "3 × 8 reps", "6 exercises · ~43 min", "Lower body")
    val hold = Item(D.GYM, "Single-arm kettlebell suitcase hold", "3 × 35 s / side", "6 exercises · ~43 min", "Full body")
    val climb = Item(D.CLIMB, "Bouldering", "", "Planned climb")
    val long = Item(D.RUN, "Long run", "16 km", "Easy effort", day = "Tomorrow")
    val cells = listOf(
        Cell("M", 21, listOf(D.GYM to Mark.DONE)), Cell("T", 22, listOf(D.RUN to Mark.DONE)),
        Cell("W", 23, listOf(D.RUN to Mark.DONE, D.GYM to Mark.PLANNED), true), Cell("T", 24, emptyList()),
        Cell("F", 25, listOf(D.RUN to Mark.PLANNED, D.CLIMB to Mark.PLANNED)), Cell("S", 26, emptyList()),
        Cell("S", 27, listOf(D.RACE to Mark.PLANNED)))
    val scenes: Map<String, Scene> = linkedMapOf(
        "easy-run" to Day(listOf(easy)),
        "intervals" to Day(listOf(intervals)),
        "strength" to Day(listOf(squat)),
        "timed-long-name" to Day(listOf(hold)),
        "hybrid" to Day(listOf(intervals, squat)),
        "three" to Day(listOf(easy, squat, climb)),
        "partial" to Day(listOf(easy.copy(mark = Mark.DONE), squat)),
        "done" to Day(listOf(easy.copy(mark = Mark.DONE), squat.copy(mark = Mark.DONE)), long),
        "eased" to Day(listOf(easy.copy(figure = "5 km", detail = "Eased after your check-in", mark = Mark.EASED), squat)),
        "rest" to Day(emptyList(), long, rest = true),
        "empty" to Day(emptyList(), message = "Nothing scheduled", hint = "Open your training plan"),
        "race" to Race("Manchester Half", 46, "Half marathon", "Sun 7 Feb", "Main goal", "Week 9 of 16"),
        "race-soon" to Race("New Year 10K", 9, "10 km", "Fri 1 Jan", "Main goal", "Race week next"),
        "race-long-name" to Race("Great North Eastern Coastal Trail Marathon", 129, "Marathon", "Sat 1 May", "Main goal", "Week 2 of 18"),
        "week-run" to Week(D.RUN, "21.4", "km", "of 38 km planned", 21.4, 38.0, "2 of 4 runs", "Next run Fri", "of 38 km"),
        "week-gym" to Week(D.GYM, "1", "of 3", "sessions", 1.0, 3.0, "16 working sets", "Lower body today", "of 3"),
        "week-gym-done" to Week(D.GYM, "2", "of 3", "sessions", 2.0, 3.0, "31 working sets", "Upper body on Sat", "of 3"),
        "week-plan" to Month("21–27 Dec", cells, listOf(easy.copy(mark = Mark.DONE), squat, easy.copy(figure = "6 km", day = "Fri"), climb.copy(day = "Fri"), Item(D.RACE, "Winter 10K", "10 km", day = "Sun")), "3 sessions and a race left"),
        "climb" to Climb("Sat 19 Dec", 7, "2 flashes · 1 h 35 min", "Fri 25 Dec", listOf("Blue arête" to "14 attempts", "V5 project" to "6 attempts")),
    )
}
