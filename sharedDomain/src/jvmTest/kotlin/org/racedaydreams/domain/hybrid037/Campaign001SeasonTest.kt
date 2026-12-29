package org.racedaydreams.domain.coaching

import java.io.File
import java.util.Locale
import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.hyrox.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.recovery.HybridCoordination
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.time.DayOfWeek.*

/**
 * Assurance campaign 001 only: athletes the earlier seasons left out, 4 to 52 weeks, and the
 * permanent regression scenario with three half marathons. Everything is invented. CAMPAIGN_OUT
 * writes every week in full; without it nothing runs.
 */
class Campaign001SeasonTest {
    private val start = LocalDate.of(2027, 1, 4)

    private fun end(weeks: Int) = start.plusDays(weeks * 7L - 1)

    private fun race(
        d: RaceDistance,
        day: LocalDate,
        p: RacePriority,
        name: String,
        s: Long? = null,
    ) =
        SeasonRace(
            name.lowercase().replace(' ', '-'),
            RaceGoal(
                d,
                name,
                day,
                if (s == null) GoalMode.FINISH else GoalMode.TARGET_TIME,
                s?.let { Durations.ofSeconds(it) },
            ),
            p,
        )

    private fun hyrox(
        day: LocalDate,
        division: HyroxDivision = HyroxDivision.MEN,
        days: Int = 3,
        first: Boolean = true,
    ) =
        SeasonRace(
            "hyrox",
            RaceGoal(RaceDistance.HYROX, "HYROX", day, GoalMode.FINISH, null),
            RacePriority.A,
            hyrox =
                HyroxRace.starting(division)
                    .copy(
                        experience =
                            if (first) HyroxExperience.FIRST else HyroxExperience.entries.last(),
                        equipment = HyroxStation.entries.toSet(),
                        gymDays = days,
                    ),
        )

    private val squat = Season037.Lift("back-squat", 100.0, 10)
    private val gym3 = setOf(MONDAY, WEDNESDAY, FRIDAY)
    private val run3 = setOf(TUESDAY, THURSDAY, SUNDAY)
    private val run4 = run3 + SATURDAY
    private val halves =
        listOf(
            race(
                RaceDistance.HALF_MARATHON,
                LocalDate.of(2027, 5, 2),
                RacePriority.B,
                "First half",
            ),
            race(
                RaceDistance.HALF_MARATHON,
                LocalDate.of(2027, 5, 16),
                RacePriority.A,
                "Principal half",
                7199,
            ),
            race(
                RaceDistance.HALF_MARATHON,
                LocalDate.of(2027, 5, 30),
                RacePriority.B,
                "Third half",
            ),
        )

    private fun scenario(
        name: String,
        p: GymProgramme.Priority,
        minutes: Int,
        weeks: Int = 26,
        more: List<SeasonRace> = emptyList(),
        runs: Set<DayOfWeek> = run4,
    ) =
        Season037.Athlete(
            name,
            weeks,
            30.0,
            12.0,
            runs,
            gym3,
            minutes,
            priority = p,
            races = halves + more,
            lifts = listOf(squat),
        )

    private val athletes =
        listOf(
            scenario("Scenario running first 60", GymProgramme.Priority.RUNNING_FIRST, 60),
            scenario("Scenario balanced 60", GymProgramme.Priority.BALANCED, 60),
            scenario("Scenario balanced 45", GymProgramme.Priority.BALANCED, 45),
            scenario("Scenario strength first 60", GymProgramme.Priority.STRENGTH_FIRST, 60),
            scenario(
                "Scenario with HYROX on 3 July",
                GymProgramme.Priority.BALANCED,
                60,
                26,
                listOf(hyrox(LocalDate.of(2027, 7, 3))),
            ),
            scenario(
                "Scenario three runs balanced 60",
                GymProgramme.Priority.BALANCED,
                60,
                runs = run3,
            ),
            Season037.Athlete(
                "Complete beginner 5K 8 weeks",
                8,
                0.0,
                0.0,
                setOf(TUESDAY, SATURDAY),
                emptySet(),
                level = GymProgramme.Experience.BEGINNER,
                races = listOf(race(RaceDistance.FIVE_K, end(8), RacePriority.A, "5K")),
                history = 0,
                longDay = SATURDAY,
            ),
            Season037.Athlete(
                "Runner 5K 4 weeks",
                4,
                25.0,
                9.0,
                run3,
                emptySet(),
                races = listOf(race(RaceDistance.FIVE_K, end(4), RacePriority.A, "5K")),
            ),
            Season037.Athlete(
                "Runner 10K 12 weeks",
                12,
                30.0,
                11.0,
                run4,
                emptySet(),
                races = listOf(race(RaceDistance.TEN_K, end(12), RacePriority.A, "10K")),
            ),
            Season037.Athlete(
                "Runner half 24 weeks",
                24,
                20.0,
                8.0,
                run3,
                emptySet(),
                races = listOf(race(RaceDistance.HALF_MARATHON, end(24), RacePriority.A, "Half")),
            ),
            Season037.Athlete(
                "Marathon first time 24 weeks",
                24,
                25.0,
                12.0,
                run4,
                emptySet(),
                races = listOf(race(RaceDistance.MARATHON, end(24), RacePriority.A, "Marathon")),
            ),
            Season037.Athlete(
                "Marathon experienced 52 weeks",
                52,
                60.0,
                24.0,
                run4 + MONDAY,
                emptySet(),
                races =
                    listOf(
                        race(RaceDistance.HALF_MARATHON, end(26), RacePriority.B, "Half"),
                        race(RaceDistance.MARATHON, end(52), RacePriority.A, "Marathon"),
                    ),
            ),
            Season037.Athlete(
                "Muscle experienced 90 min",
                24,
                0.0,
                0.0,
                emptySet(),
                setOf(MONDAY, TUESDAY, THURSDAY, FRIDAY, SATURDAY),
                90,
                GymProgramme.Goal.MUSCLE,
                GymProgramme.Priority.STRENGTH_FIRST,
                GymProgramme.Experience.EXPERIENCED,
                focus = PrimaryFocus.STRENGTH,
            ),
            Season037.Athlete(
                "Muscle beginner bodyweight 30 min",
                12,
                0.0,
                0.0,
                emptySet(),
                gym3,
                30,
                GymProgramme.Goal.MUSCLE,
                GymProgramme.Priority.STRENGTH_FIRST,
                GymProgramme.Experience.BEGINNER,
                setOf("bodyweight"),
                focus = PrimaryFocus.STRENGTH,
            ),
            Season037.Athlete(
                "Strength 26 weeks",
                26,
                0.0,
                0.0,
                emptySet(),
                gym3,
                60,
                GymProgramme.Goal.STRENGTH,
                GymProgramme.Priority.STRENGTH_FIRST,
                lifts = listOf(squat),
                focus = PrimaryFocus.STRENGTH,
            ),
            Season037.Athlete(
                "Climber with strength 12 weeks",
                12,
                0.0,
                0.0,
                emptySet(),
                setOf(MONDAY, THURSDAY),
                45,
                GymProgramme.Goal.STRENGTH,
                climbDays = setOf(TUESDAY, SATURDAY),
                focus = PrimaryFocus.HYBRID,
            ),
            Season037.Athlete(
                "HYROX singles 24 weeks",
                24,
                25.0,
                10.0,
                run3,
                gym3,
                60,
                races = listOf(hyrox(end(24))),
            ),
            Season037.Athlete(
                "HYROX doubles 12 weeks",
                12,
                25.0,
                10.0,
                run3,
                gym3,
                60,
                races = listOf(hyrox(end(12), HyroxDivision.entries.first { "DOUBLES" in it.name })),
            ),
            Season037.Athlete(
                "HYROX beginner two days 16 weeks",
                16,
                10.0,
                4.0,
                setOf(TUESDAY, SATURDAY),
                setOf(MONDAY, THURSDAY),
                45,
                level = GymProgramme.Experience.BEGINNER,
                races = listOf(hyrox(end(16), days = 2)),
                longDay = SATURDAY,
            ),
            Season037.Athlete(
                "Ill for a week, half",
                16,
                28.0,
                12.0,
                run3,
                gym3,
                45,
                races = listOf(race(RaceDistance.HALF_MARATHON, end(16), RacePriority.A, "Half")),
                illWeek = 8,
            ),
        )

    private fun f(v: Double) = "%.1f".format(Locale.ROOT, v)

    private fun line(d: Season037.Day): String {
        val parts = mutableListOf<String>()
        d.race?.let { parts += "**Race: ${it.title}**" }
        d.run?.let { r ->
            parts +=
                "${r.category().name.lowercase().replace('_', ' ')} ${r.distanceKm()?.let { "${f(it)} km" } ?: "${r.duration()?.toMinutes()} min"}"
        }
        d.gym?.let { g ->
            parts +=
                "${g.definition().title()} ${g.estimatedMinutes()} min, ${g.definition().slots().sumOf { it.target()!!.sets() }} sets: " +
                    g.definition().slots().joinToString("; ") { s ->
                        val t = s.target()!!
                        val each =
                            t.metres()?.let { "${it.toInt()} m" }
                                ?: t.seconds()?.let { "$it s" }
                                ?: "${t.minimumReps()}-${t.maximumReps()}"
                        "${s.exercise().name()} ${t.sets()}x$each"
                    }
        }
        if (d.climb) parts += "Climbing"
        return parts.ifEmpty { listOf("Rest") }.joinToString(" + ")
    }

    @Test
    fun everyAthlete() {
        val out = File(System.getenv("CAMPAIGN_OUT") ?: return, "programmes").apply { mkdirs() }
        val sum =
            StringBuilder(
                "athlete\tweeks\tfirst week km\tpeak km\tlongest run km\tlargest weekly rise %\tkm three weeks out\tkm race week\tfull rest days\tlongest without rest\tdemanding leg days in a row\thard legs day before hard run\tgym minutes mean\tgym minutes range\tsets per session mean\tsets per session most\tdifferent exercises\tHYROX weeks\tmost in-session run m\tnotes shown\tdifferent notes\n"
            )
        val weekly =
            StringBuilder(
                "athlete\tweek\tmonday\trace\tkm\tlong km\tkey runs\tgym\tsets\thard leg sets\tgoal sets\tin-session m\trest days\n"
            )
        val muscle =
            StringBuilder(
                "athlete\tmuscle\tdirect sets week 3\tindirect sets week 3\tdirect most\n"
            )
        for (a in athletes) {
            val made = runCatching { Season037(a) }
            val s = made.getOrNull()
            if (s == null) {
                sum.append("${a.name}\tREFUSED ${made.exceptionOrNull()}\n")
                continue
            }
            val km = (0 until a.weeks).map { w -> s.week(w).sumOf { it.run?.distanceKm() ?: 0.0 } }
            File(out, a.name.lowercase().replace(Regex("[^a-z0-9]+"), "-") + ".md")
                .writeText(
                    buildString {
                        appendLine(
                            "# ${a.name}\n\nInvented athlete and dates, made by the production planners. Not advice.\n"
                        )
                        for (w in 0 until a.weeks) {
                            appendLine(
                                "## Week ${w + 1}, ${s.week(w)[0].date}${if (km[w] > 0) ": ${f(km[w])} km" else ""}\n"
                            )
                            for (d in s.week(w)) appendLine(
                                "- ${d.date.getDayOfWeek().name.take(3)}: ${line(d)}"
                            )
                            val today = s.week(w)[0].date
                            HybridCoordination.review(
                                    seasonSessions(s.days, today),
                                    RaceSeason(a.races),
                                    today,
                                )
                                .forEach { appendLine("- > ${it.headline}. ${it.why}") }
                            appendLine()
                        }
                        appendLine("## Planner notes\n")
                        s.notes.forEach { appendLine("- $it") }
                    }
                )
            var n = 0
            val away =
                s.days
                    .map {
                        n = if (it.rest) 0 else n + 1
                        n
                    }
                    .max()
            n = 0
            val legs =
                s.days
                    .map {
                        n = if (it.demandingLegs) n + 1 else 0
                        n
                    }
                    .max()
            val gyms = s.days.mapNotNull { it.gym }
            val sets = gyms.map { g -> g.definition().slots().sumOf { it.target()!!.sets() } }
            val shown =
                s.days
                    .map { it.date }
                    .flatMap { d ->
                        HybridCoordination.review(seasonSessions(s.days, d), RaceSeason(a.races), d)
                            .filter {
                                it.date.toEpochDay() - d.toEpochDay() < HybridCoordination.HOME_DAYS
                            }
                    }
            val last =
                a.races
                    .lastOrNull { it.priority == RacePriority.A }
                    ?.let { ((it.date.toEpochDay() - start.toEpochDay()) / 7).toInt() }
            sum.append(
                listOf(
                        a.name,
                        a.weeks,
                        f(km.first()),
                        f(km.max()),
                        f(s.days.maxOf { it.run?.distanceKm() ?: 0.0 }),
                        km.zipWithNext()
                            .filter { it.first > 5 }
                            .maxOfOrNull { ((it.second / it.first - 1) * 100).toInt() } ?: "",
                        last?.let { km.getOrNull(it - 3) }?.let(::f) ?: "",
                        last?.let { km.getOrNull(it) }?.let(::f) ?: "",
                        s.days.count { it.rest },
                        away,
                        legs,
                        s.days.zipWithNext().count { (x, y) ->
                            x.gym != null && x.hardLegs && y.hardRun
                        },
                        if (gyms.isEmpty()) "" else f(gyms.map { it.estimatedMinutes() }.average()),
                        if (gyms.isEmpty()) ""
                        else
                            "${gyms.minOf { it.estimatedMinutes() }}-${gyms.maxOf { it.estimatedMinutes() }}",
                        if (sets.isEmpty()) "" else f(sets.average()),
                        sets.maxOrNull() ?: "",
                        gyms
                            .flatMap { g -> g.definition().slots().map { it.exercise().id() } }
                            .distinct()
                            .size,
                        (0 until a.weeks).count { w -> s.week(w).any { it.hyrox } },
                        s.days.maxOf { it.runMetres },
                        shown.size,
                        shown.map { it.key }.distinct().size,
                    )
                    .joinToString("\t") + "\n"
            )
            for (w in 0 until a.weeks) {
                val k = s.week(w)
                weekly.append(
                    listOf(
                            a.name,
                            w + 1,
                            k[0].date,
                            k.mapNotNull { it.race?.title }.joinToString("+"),
                            f(km[w]),
                            f(
                                k.filter { it.run?.category() == WorkoutCategory.LONG_RUN }
                                    .maxOfOrNull { it.run!!.distanceKm() ?: 0.0 } ?: 0.0
                            ),
                            k.filter {
                                    it.hardRun && it.run?.category() != WorkoutCategory.LONG_RUN
                                }
                                .joinToString("+") { it.run!!.category().name },
                            k.count { it.gym != null },
                            k.sumOf { it.lowerSets + it.otherSets },
                            k.sumOf { it.hardLowerSets },
                            k.sumOf { d -> a.lifts.sumOf { d.sets(it.id) } },
                            k.sumOf { it.runMetres },
                            k.count { it.rest },
                        )
                        .joinToString("\t") + "\n"
                )
            }
            if (gyms.isNotEmpty()) {
                val at = minOf(2, a.weeks - 1)
                val d = s.muscles(s.week(at), true)
                val i = s.muscles(s.week(at), false)
                for (r in MuscleRegion.entries) if ((d[r] ?: 0) + (i[r] ?: 0) > 0)
                    muscle.append(
                        "${a.name}\t${r.label()}\t${d[r] ?: 0}\t${i[r] ?: 0}\t${(0 until a.weeks).maxOf { s.muscles(s.week(it), true)[r] ?: 0 }}\n"
                    )
            }
        }
        File(out.parentFile, "seasons.tsv").writeText(sum.toString())
        File(out.parentFile, "season-weeks.tsv").writeText(weekly.toString())
        File(out.parentFile, "season-muscles.tsv").writeText(muscle.toString())
    }
}
