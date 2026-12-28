package org.racedaydreams.domain.coaching

import java.io.File
import java.util.Locale
import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.climbing.PlannedClimb
import org.racedaydreams.domain.hyrox.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.recovery.HybridCoordination
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.time.DayOfWeek.*

/**
 * 0.37: whole seasons for invented athletes, before and after. Set SEASON_OUT to write the tables;
 * SEASON_CHECK=0 only measures, for the older release.
 */
class SeasonAssurance037Test {
    private val checked = System.getenv("SEASON_CHECK") != "0"

    private fun f(value: Double) = "%.1f".format(Locale.ROOT, value)

    @Test
    fun everySeason() {
        val days =
            StringBuilder(
                "season\tdate\tday\tkind of day\trun\trun km\tgym\tminutes\thard leg sets\tall leg sets\tother sets\n"
            )
        val weeks =
            StringBuilder(
                "season\tweek\tmonday\trace\trun km\tlong run km\tkey runs\tgym sessions\thard leg sets\tall leg sets\tother sets\tsingle-leg sets\tgoal lift sets\tHYROX\tin-workout run m\tconditioning\tcomplete rest days\teasy running days\tdemanding leg days in a row\n"
            )
        val summary =
            StringBuilder(
                "season\tweeks\tcomplete rest days\tlongest without rest\tlongest run of demanding leg days\tdays with 3+ demanding leg days in a row\tgym with demanding legs before a hard run\tof those before a long run\thard leg sets before a hard run\tall leg sets before a hard run\tpeak km\tpeak week\tlongest run km\tlargest rise after a race week %\tgoal lift sets\tgoal lift weeks\tsingle-leg sets\tstation weeks\tlongest gap without stations\tmost in-workout run m\tadvice shown\tdifferent advice\tno rest day notes\n"
            )
        val volume =
            StringBuilder(
                "season\tmuscle\tdirect sets, usual week\tinvolved sets, usual week\tdirect sets, busiest week\n"
            )
        for (athlete in Athletes037.all) {
            val season = Season037(athlete)
            val all = season.days
            for (d in all) days.append(
                listOf(
                        athlete.name,
                        d.date,
                        d.date.getDayOfWeek(),
                        d.kind,
                        d.run?.category()?.name ?: "",
                        f(d.run?.distanceKm() ?: 0.0),
                        d.gym?.definition()?.title() ?: if (d.climb) "Climbing" else "",
                        d.gym?.estimatedMinutes() ?: 0,
                        d.hardLowerSets,
                        d.lowerSets,
                        d.otherSets,
                    )
                    .joinToString("\t") + "\n"
            )
            var row = 0
            var legRow = 0
            val rows =
                all.map {
                    row = if (it.rest) 0 else row + 1
                    row
                }
            val legRows =
                all.map {
                    legRow = if (it.demandingLegs) legRow + 1 else 0
                    legRow
                }
            val goals = athlete.lifts.map { it.id }
            val km =
                (0 until athlete.weeks).map { w ->
                    season.week(w).sumOf { it.run?.distanceKm() ?: 0.0 }
                }
            for (w in 0 until athlete.weeks) {
                val week = season.week(w)
                weeks.append(
                    listOf(
                            athlete.name,
                            w + 1,
                            week[0].date,
                            week
                                .mapNotNull { it.race }
                                .joinToString("+") { "${it.title} (${it.priority.name})" },
                            f(km[w]),
                            f(
                                week
                                    .filter { it.run?.category() == WorkoutCategory.LONG_RUN }
                                    .maxOfOrNull { it.run!!.distanceKm() ?: 0.0 } ?: 0.0
                            ),
                            week
                                .filter {
                                    it.hardRun && it.run?.category() != WorkoutCategory.LONG_RUN
                                }
                                .joinToString("+") { it.run!!.category().name },
                            week.count { it.gym != null },
                            week.sumOf { it.hardLowerSets },
                            week.sumOf { it.lowerSets },
                            week.sumOf { it.otherSets },
                            week.sumOf { it.oneLegSets },
                            week.sumOf { d -> goals.sumOf { d.sets(it) } },
                            week
                                .filter { it.hyrox }
                                .joinToString("+") { it.gym!!.definition().title()!! },
                            week.sumOf { it.runMetres },
                            week.count { it.conditioning },
                            week.count { it.rest },
                            week.count { it.kind == "easy run" || it.kind == "recovery run" },
                            (0..6).maxOf { legRows[w * 7 + it] },
                        )
                        .joinToString("\t") + "\n"
                )
            }
            val before =
                all.zipWithNext().filter { (a, b) ->
                    a.gym != null && (b.hardRun || b.race?.hyrox == null && b.race != null)
                }
            val stationGaps =
                (0 until athlete.weeks)
                    .map { w -> season.week(w).any { it.hyrox } }
                    .let { has ->
                        var gap = 0
                        has.map {
                                gap = if (it) 0 else gap + 1
                                gap
                            }
                            .max()
                    }
            // Each morning's advice, as the app would read the week.
            val shown = mutableListOf<HybridCoordination.Advice>()
            for (today in all.map { it.date }) shown +=
                HybridCoordination.review(sessions(all, today), RaceSeason(athlete.races), today)
                    .filter {
                        it.date.toEpochDay() - today.toEpochDay() < HybridCoordination.HOME_DAYS
                    }
            val afterRace =
                (1 until athlete.weeks).filter { w ->
                    w >= 1 && season.week(w - 1).any { it.race != null } ||
                        w >= 2 && season.week(w - 2).any { it.race != null }
                }
            summary.append(
                listOf(
                        athlete.name,
                        athlete.weeks,
                        all.count { it.rest },
                        rows.max(),
                        legRows.max(),
                        legRows.count { it >= 3 },
                        before.count { it.first.hardLegs },
                        before.count { (a, b) ->
                            a.hardLegs && b.run?.category() == WorkoutCategory.LONG_RUN
                        },
                        before.sumOf { it.first.hardLowerSets },
                        before.sumOf { it.first.lowerSets },
                        f(km.max()),
                        km.indexOf(km.max()) + 1,
                        f(all.maxOf { it.run?.distanceKm() ?: 0.0 }),
                        afterRace
                            .filter { km[it - 1] > 0 }
                            .maxOfOrNull { ((km[it] / km[it - 1] - 1) * 100).toInt() } ?: "",
                        all.sumOf { d -> goals.sumOf { d.sets(it) } },
                        (0 until athlete.weeks).count { w ->
                            season.week(w).any { d -> goals.any { d.sets(it) > 0 } }
                        },
                        all.sumOf { it.oneLegSets },
                        (0 until athlete.weeks).count { w -> season.week(w).any { it.hyrox } },
                        if (athlete.races.any { it.hyrox != null }) stationGaps else "",
                        all.maxOf { it.runMetres },
                        shown.size,
                        shown.map { it.key }.distinct().size,
                        shown.count { it.kind.name.startsWith("NO_") },
                    )
                    .joinToString("\t") + "\n"
            )
            if (athlete.gymDays.isNotEmpty()) {
                val usual = minOf(6, athlete.weeks - 1)
                val direct = season.muscles(season.week(usual), true)
                val indirect = season.muscles(season.week(usual), false)
                val most = (0 until athlete.weeks).map { season.muscles(season.week(it), true) }
                for (r in MuscleRegion.entries) if ((direct[r] ?: 0) + (indirect[r] ?: 0) > 0)
                    volume.append(
                        "${athlete.name}\t${r.label()}\t${direct[r] ?: 0}\t${indirect[r] ?: 0}\t${most.maxOf { it[r] ?: 0 }}\n"
                    )
            }
            if (checked) check(athlete, season)
            System.getenv("SEASON_OUT")?.let {
                File(it, "full").mkdirs()
                File(it, "full/${athlete.name.replace(Regex("[^A-Za-z0-9]+"), "-")}.md")
                    .writeText(inFull(athlete, season))
                File(it, "notes").mkdirs()
                File(it, "notes/${athlete.name.replace(Regex("[^A-Za-z0-9]+"), "-")}.txt")
                    .writeText(season.notes.joinToString("\n"))
            }
        }
        System.getenv("SEASON_OUT")?.let {
            File(it, "days.tsv").writeText(days.toString())
            File(it, "weeks.tsv").writeText(weeks.toString())
            File(it, "summary.tsv").writeText(summary.toString())
            File(it, "muscles.tsv").writeText(volume.toString())
        }
    }

    /** Every week exactly as the planners made it, with the notes each morning would show. */
    private fun inFull(athlete: Season037.Athlete, season: Season037) = buildString {
        appendLine("# ${athlete.name}")
        for (w in 0 until athlete.weeks) {
            val week = season.week(w)
            appendLine("\n## Week ${w + 1}, from ${week[0].date}\n")
            appendLine("| Day | Training | Details |\n| --- | --- | --- |")
            for (d in week) {
                val parts = mutableListOf<Pair<String, String>>()
                d.race?.let {
                    parts +=
                        "Race: ${it.title}" to
                            "Main race".takeIf { _ -> it.priority == RacePriority.A }.orEmpty()
                }
                d.run?.let { r ->
                    parts +=
                        "${r.category().name.lowercase().replace('_', ' ')}, ${f(r.distanceKm() ?: 0.0)} km" to
                            (r.segments()
                                    .takeIf { it.size > 1 }
                                    .orEmpty()
                                    .map { g ->
                                        listOfNotNull(
                                                g.kind().name.lowercase().replace('_', ' '),
                                                g.distanceKm()?.let { "${f(it)} km" },
                                                g.duration()?.let { "${it.getSeconds() / 60} min" },
                                            )
                                            .joinToString(" ")
                                    } +
                                    listOfNotNull(
                                        r.note()
                                            ?.substringBefore(" Starting weekly distance")
                                            ?.take(240)
                                    ))
                                .joinToString("; ")
                }
                d.gym?.let { g ->
                    val slots = g.definition().slots()
                    parts +=
                        "${g.definition().title()}, ${g.estimatedMinutes()} min" to
                            slots.joinToString("; ") { slot ->
                                val t = slot.target()!!
                                val each =
                                    t.metres()?.let { "${it.toInt()} m" }
                                        ?: t.seconds()?.let { "$it s" }
                                        ?: if (t.minimumReps() == t.maximumReps())
                                            "${t.minimumReps()}"
                                        else "${t.minimumReps()}–${t.maximumReps()}"
                                "${slot.exercise().name()} ${t.sets()} × $each"
                            }
                }
                if (d.climb) parts += "Climbing" to ""
                if (parts.isEmpty()) parts += "Rest" to ""
                val name =
                    d.date.getDayOfWeek().name.lowercase().replaceFirstChar { it.uppercase() }
                for ((what, detail) in parts) appendLine("| $name | $what | $detail |")
            }
            val notes =
                week
                    .map { it.date }
                    .flatMap { today ->
                        HybridCoordination.review(
                            sessions(season.days, today),
                            RaceSeason(athlete.races),
                            today,
                        )
                    }
                    .filter { it.date.toEpochDay() <= week.last().date.toEpochDay() }
                    .distinctBy { it.key }
            for (n in notes) {
                appendLine("\n**${n.headline}.** ${n.why}")
                appendLine(
                    "Offered: " +
                        (n.choices
                                .filter { offered(season, it) }
                                .map {
                                    "${it.option.label} (${it.session.title}, ${it.session.date})"
                                } + n.options)
                            .joinToString("; ") +
                        "."
                )
            }
        }
    }

    /** The app leaves out fewer sets where every exercise already has one. */
    private fun offered(season: Season037, choice: HybridCoordination.Choice) =
        choice.option != org.racedaydreams.domain.wellbeing.AcceptedAdjustment.Option.FEWER_SETS ||
            season.days
                .firstOrNull { it.gym?.id() == choice.session.id }
                ?.gym
                ?.let {
                    org.racedaydreams.domain.recovery.RecoveryProgrammeProposal.canReduce(
                        it.definition()
                    )
                } == true

    private fun check(athlete: Season037.Athlete, season: Season037) {
        // 0.37 23C: demanding leg sessions keep clear of the next day's hard run, unless the
        // athlete
        // put strength first; a leg goal still trains in every ordinary week.
        val clashes =
            season.days.zipWithNext().count { (a, b) -> a.hardLegs && a.gym != null && b.hardRun }
        if (athlete.priority != GymProgramme.Priority.STRENGTH_FIRST)
            assertEquals(0, clashes, athlete.name)
        // 23D: after a race in a season of several, no week for four weeks passes the busiest one
        // before it. The busiest week is never race week, nor the week before a half or longer.
        val km =
            (0 until athlete.weeks).map { w ->
                season.week(w).sumOf { it.run?.distanceKm() ?: 0.0 }
            }
        val runRaces = athlete.races.filter { it.hyrox == null }
        if (runRaces.size > 1)
            for (race in runRaces) {
                val w = ((race.date.toEpochDay() - season.start.toEpochDay()) / 7).toInt()
                val before = km.take(w + 1).max()
                for (n in w + 1..minOf(w + 4, athlete.weeks - 1)) assertTrue(
                    km[n] <= before + .11,
                    "${athlete.name}: week ${n + 1} has ${km[n]} km after ${race.title}",
                )
            }
        runRaces
            .firstOrNull { it.priority == RacePriority.A }
            ?.let { main ->
                val w = ((main.date.toEpochDay() - season.start.toEpochDay()) / 7).toInt()
                if (w >= 6)
                    assertTrue(
                        km.take(w + 1).let { it.indexOf(it.max()) } <=
                            w - (if (main.distance.kilometres() > 10) 2 else 1),
                        athlete.name,
                    )
            }
        // Running between stations starts early in a long preparation and grows in small steps.
        if (athlete.races.any { it.hyrox != null } && athlete.weeks >= 14) {
            val metres = (0 until athlete.weeks).map { w -> season.week(w).maxOf { it.runMetres } }
            assertTrue(metres.take(8).any { it > 0 }, athlete.name)
            assertTrue(metres.max() >= 1800, "${athlete.name} ${metres.max()}")
            val done = metres.filter { it in 1..3000 }
            assertTrue(done.first() <= 1200)
            for ((a, b) in done.zipWithNext()) assertTrue(b <= a * 1.51, "${athlete.name}: $a, $b")
            if (metres.max() < 2400)
                assertTrue(season.notes.any { it.startsWith("There is no part simulation") })
        }
        for (race in athlete.races) assertTrue(
            season.days.none { it.date == race.date && it.gym != null },
            "${athlete.name}: gym on ${race.title}",
        )
    }

    /**
     * What the app would know that morning: the last week recorded without effort, then the plan.
     */
    private fun sessions(all: List<Season037.Day>, today: LocalDate) = buildList {
        for (d in all) {
            val away = d.date.toEpochDay() - today.toEpochDay()
            if (away !in -7..13) continue
            val done = away < 0
            val runs = listOfNotNull(d.run?.let { HybridCoordination.run(it) })
            for (run in runs) add(
                if (done) run.copy(demands = setOf(HybridCoordination.Demand.GENERAL), done = true)
                else run
            )
            if (d.race != null && d.race.hyrox == null)
                add(
                    HybridCoordination.Session(
                        HybridCoordination.Sport.RUN,
                        d.race.id,
                        d.date,
                        "Race",
                        setOf(HybridCoordination.Demand.LOWER_BODY),
                        done,
                        true,
                    )
                )
            d.session?.let { add(it.copy(done = done)) }
            if (d.climb)
                add(
                    HybridCoordination.climb(PlannedClimb("climb-${d.date}", d.date))
                        .copy(done = done)
                )
        }
    }
}

internal object Athletes037 {
    private fun race(
        distance: RaceDistance,
        day: LocalDate,
        priority: RacePriority,
        name: String,
        seconds: Long? = null,
    ) =
        SeasonRace(
            "$name-$day",
            RaceGoal(
                distance,
                name,
                day,
                if (seconds == null) GoalMode.FINISH else GoalMode.TARGET_TIME,
                seconds?.let { Durations.ofSeconds(it) },
            ),
            priority,
        )

    private fun hyrox(
        day: LocalDate,
        priority: RacePriority,
        days: Int,
        kit: Set<HyroxStation> = HyroxStation.entries.toSet(),
    ) =
        SeasonRace(
            "hyrox",
            RaceGoal(RaceDistance.HYROX, "Invented HYROX", day, GoalMode.FINISH, null),
            priority,
            hyrox =
                HyroxRace.starting(HyroxDivision.MEN)
                    .copy(
                        experience = HyroxExperience.FIRST,
                        equipment = kit,
                        gymDays = days,
                        fullSimulation = false,
                    ),
        )

    private val start = LocalDate.of(2027, 1, 4)

    private fun sunday(weeks: Int) = start.plusDays(weeks * 7L - 1)

    /** Invented dates and priorities: nothing here is a confirmed booking. */
    val mayAndHyrox =
        listOf(
            race(
                RaceDistance.HALF_MARATHON,
                LocalDate.of(2027, 5, 9),
                RacePriority.B,
                "First half",
            ),
            race(
                RaceDistance.HALF_MARATHON,
                LocalDate.of(2027, 5, 16),
                RacePriority.A,
                "Main half",
                7199,
            ),
            race(
                RaceDistance.HALF_MARATHON,
                LocalDate.of(2027, 5, 30),
                RacePriority.B,
                "Third half",
            ),
            hyrox(LocalDate.of(2027, 6, 26), RacePriority.B, 3),
        )
    private val squat = Season037.Lift("back-squat", 100.0, 10)
    private val bench = Season037.Lift("bench-press", 80.0, 8)
    private val four = setOf(SUNDAY, TUESDAY, THURSDAY, SATURDAY)
    private val three = setOf(MONDAY, WEDNESDAY, FRIDAY)
    private val P = GymProgramme.Priority.entries.associateBy { it.name }
    private val G = GymProgramme.Goal.entries.associateBy { it.name }

    fun owner(
        name: String,
        minutes: Int = 60,
        priority: String = "BALANCED",
        goal: String = "GENERAL",
        ill: Int? = null,
    ) =
        Season037.Athlete(
            name,
            26,
            32.0,
            14.0,
            four,
            three,
            minutes,
            goal = G.getValue(goal),
            priority = P.getValue(priority),
            races = mayAndHyrox,
            lifts = listOf(squat),
            illWeek = ill,
        )

    val owners =
        listOf(
            owner("Three halves, balanced, 60 min"),
            owner("Three halves, balanced, 45 min", 45),
            owner("Three halves, running first, 60 min", priority = "RUNNING_FIRST"),
            owner(
                "Three halves, strength first, 60 min",
                priority = "STRENGTH_FIRST",
                goal = "STRENGTH",
            ),
            owner("Three halves, interrupted, 60 min", ill = 9),
        )

    val all =
        owners +
            listOf(
                Season037.Athlete(
                    "Beginner runner, 10K",
                    12,
                    12.0,
                    5.0,
                    setOf(TUESDAY, THURSDAY, SUNDAY),
                    emptySet(),
                    races = listOf(race(RaceDistance.TEN_K, sunday(12), RacePriority.A, "10K")),
                ),
                Season037.Athlete(
                    "Experienced runner, marathon",
                    24,
                    50.0,
                    20.0,
                    setOf(MONDAY, TUESDAY, THURSDAY, SATURDAY, SUNDAY),
                    setOf(WEDNESDAY, FRIDAY),
                    45,
                    GymProgramme.Goal.SUPPORT_RUNNING,
                    GymProgramme.Priority.RUNNING_FIRST,
                    races =
                        listOf(race(RaceDistance.MARATHON, sunday(24), RacePriority.A, "Marathon")),
                ),
                Season037.Athlete(
                    "Strength only",
                    12,
                    0.0,
                    0.0,
                    emptySet(),
                    setOf(MONDAY, TUESDAY, THURSDAY, FRIDAY),
                    60,
                    GymProgramme.Goal.STRENGTH,
                    GymProgramme.Priority.STRENGTH_FIRST,
                    lifts = listOf(squat),
                    focus = PrimaryFocus.STRENGTH,
                ),
                Season037.Athlete(
                    "Running-first hybrid, half",
                    16,
                    28.0,
                    12.0,
                    four,
                    setOf(MONDAY, WEDNESDAY),
                    45,
                    GymProgramme.Goal.SUPPORT_RUNNING,
                    GymProgramme.Priority.RUNNING_FIRST,
                    races =
                        listOf(race(RaceDistance.HALF_MARATHON, sunday(16), RacePriority.A, "Half")),
                ),
                Season037.Athlete(
                    "Strength-first hybrid, 10K",
                    12,
                    18.0,
                    8.0,
                    setOf(TUESDAY, THURSDAY, SUNDAY),
                    setOf(MONDAY, WEDNESDAY, FRIDAY, SATURDAY),
                    60,
                    GymProgramme.Goal.STRENGTH,
                    GymProgramme.Priority.STRENGTH_FIRST,
                    lifts = listOf(squat),
                    races = listOf(race(RaceDistance.TEN_K, sunday(12), RacePriority.B, "10K")),
                ),
                Season037.Athlete(
                    "HYROX first",
                    16,
                    25.0,
                    10.0,
                    setOf(TUESDAY, THURSDAY, SUNDAY),
                    three,
                    60,
                    GymProgramme.Goal.GENERAL,
                    races = listOf(hyrox(sunday(16), RacePriority.A, 3)),
                ),
                Season037.Athlete(
                    "Climbing and strength",
                    8,
                    12.0,
                    5.0,
                    setOf(WEDNESDAY, SATURDAY),
                    setOf(MONDAY, FRIDAY),
                    60,
                    GymProgramme.Goal.STRENGTH,
                    climbDays = setOf(TUESDAY, SUNDAY),
                    longDay = null,
                ),
                Season037.Athlete(
                    "Returning after a break, 10K",
                    8,
                    12.0,
                    5.0,
                    setOf(TUESDAY, THURSDAY, SUNDAY),
                    setOf(MONDAY, FRIDAY),
                    45,
                    level = GymProgramme.Experience.BEGINNER,
                    history = 4,
                    races = listOf(race(RaceDistance.TEN_K, sunday(8), RacePriority.A, "10K")),
                ),
                Season037.Athlete(
                    "Limited time, half",
                    12,
                    18.0,
                    10.0,
                    setOf(WEDNESDAY, SUNDAY),
                    setOf(FRIDAY),
                    30,
                    races =
                        listOf(race(RaceDistance.HALF_MARATHON, sunday(12), RacePriority.A, "Half")),
                ),
                Season037.Athlete(
                    "Dumbbells only, 10K",
                    12,
                    20.0,
                    8.0,
                    setOf(TUESDAY, THURSDAY, SUNDAY),
                    three,
                    45,
                    kit = setOf("dumbbell", "bench"),
                    races = listOf(race(RaceDistance.TEN_K, sunday(12), RacePriority.A, "10K")),
                ),
                Season037.Athlete(
                    "Marathon with two earlier races",
                    24,
                    35.0,
                    15.0,
                    four,
                    setOf(MONDAY, WEDNESDAY),
                    45,
                    priority = GymProgramme.Priority.RUNNING_FIRST,
                    races =
                        listOf(
                            race(RaceDistance.TEN_K, sunday(10), RacePriority.C, "10K"),
                            race(RaceDistance.HALF_MARATHON, sunday(17), RacePriority.B, "Half"),
                            race(RaceDistance.MARATHON, sunday(24), RacePriority.A, "Marathon"),
                        ),
                ),
                Season037.Athlete(
                    "Squat and bench goals, half",
                    16,
                    25.0,
                    12.0,
                    setOf(TUESDAY, THURSDAY, SUNDAY),
                    three,
                    60,
                    lifts = listOf(squat, bench),
                    races =
                        listOf(race(RaceDistance.HALF_MARATHON, sunday(16), RacePriority.A, "Half")),
                ),
                Season037.Athlete(
                    "Hybrid, four weeks to 10K",
                    4,
                    20.0,
                    8.0,
                    setOf(TUESDAY, THURSDAY, SUNDAY),
                    setOf(MONDAY, FRIDAY),
                    45,
                    races = listOf(race(RaceDistance.TEN_K, sunday(4), RacePriority.A, "10K")),
                ),
            )
}
