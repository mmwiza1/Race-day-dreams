package org.racedaydreams.domain.strength

import java.io.File
import java.util.Locale
import kotlin.test.*
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.ExerciseMetadata.*
import org.racedaydreams.domain.time.*

/**
 * 0.36 22F: twelve invented athletes at every length and at 4 to 24 weeks. The same file runs
 * unchanged against published 0.35.1, so the two tables in docs/programme-intelligence-0.36/data
 * are like for like. Set ASSURANCE_OUT to write one row per programme; ASSURANCE_CHECK=0 only
 * measures, for the older release.
 */
class Assurance036Test {
    private val start = LocalDate.of(2027, 1, 4)
    private val at = start.atTime(6, 0).toInstant(ZoneOffset.UTC)
    private val checked = System.getenv("ASSURANCE_CHECK") != "0"

    private class Athlete(
        val name: String,
        val goal: GymProgramme.Goal,
        val level: GymProgramme.Experience,
        val priority: GymProgramme.Priority,
        val kit: Set<String>,
        val days: Int,
        val lift: String? = null,
        val runs: Set<DayOfWeek> = emptySet(),
    )

    private val gym = setOf("full gym")
    private val athletes =
        listOf(
            Athlete("beginner, full gym", G.GENERAL, X.BEGINNER, P.BALANCED, gym, 2),
            Athlete("beginner, dumbbells", G.GENERAL, X.BEGINNER, P.BALANCED, HOME, 3),
            Athlete("intermediate, full gym", G.GENERAL, X.INTERMEDIATE, P.BALANCED, gym, 3),
            Athlete("experienced, muscle", G.MUSCLE, X.EXPERIENCED, P.STRENGTH_FIRST, gym, 5),
            Athlete("returning, full gym", G.GENERAL, X.BEGINNER, P.STRENGTH_FIRST, gym, 3),
            Athlete("strength only", G.STRENGTH, X.INTERMEDIATE, P.STRENGTH_FIRST, gym, 4),
            Athlete(
                "running first",
                G.SUPPORT_RUNNING,
                X.INTERMEDIATE,
                P.RUNNING_FIRST,
                gym,
                2,
                null,
                RUNS,
            ),
            Athlete("hybrid", G.GENERAL, X.INTERMEDIATE, P.BALANCED, gym, 3, null, RUNS),
            Athlete("HYROX support", G.STRENGTH, X.INTERMEDIATE, P.BALANCED, gym, 3, null, RUNS),
            Athlete("climbing support", G.STRENGTH, X.INTERMEDIATE, P.BALANCED, CLIMBER, 2),
            Athlete(
                "bodyweight only",
                G.GENERAL,
                X.INTERMEDIATE,
                P.BALANCED,
                setOf("bodyweight"),
                3,
            ),
            Athlete("squat goal", G.STRENGTH, X.INTERMEDIATE, P.BALANCED, gym, 3, "back-squat"),
        )

    private fun goals(lift: String?) =
        if (lift == null) StrengthGoalPolicy.NONE
        else
            StrengthGoalPolicy.of(
                StrengthGoals(
                    listOf(
                        StrengthGoal(
                            "g",
                            StrengthGoalKind.LOAD_AND_REPETITIONS,
                            StrengthGoalTarget.Performance(
                                lift,
                                100.0,
                                ExerciseConventions.load(lift)!!,
                                10,
                            ),
                            StrengthGoal.Priority.PRIMARY,
                            at,
                            ZoneOffset.UTC,
                        )
                    )
                ),
                emptyList(),
                at,
                start,
            )

    private fun make(a: Athlete, minutes: Int, weeks: Int) =
        StrengthProgrammeGenerator()
            .generate(
                StrengthProgrammeGenerator.Request(
                    "p",
                    at,
                    a.name,
                    StrengthProgramme.Settings(
                        a.goal,
                        a.priority,
                        a.level,
                        DayOfWeek.entries.take(6).toSet(),
                        a.days,
                        minutes,
                        GymNowWorkouts.capabilities(a.kit),
                    ),
                    start,
                    weeks,
                    null,
                    PrimaryFocus.HYBRID,
                    a.runs
                        .flatMap { d ->
                            (0 until weeks).map { start.plusDays(it * 7L + d.getValue() - 1L) }
                        }
                        .toSet(),
                    null,
                    emptySet(),
                    emptySet(),
                    false,
                    goals = goals(a.lift),
                )
            )

    @Test
    fun everyAthleteAtEveryLengthAndHorizon() {
        val text =
            StringBuilder(
                "athlete\tasked\tweeks\tsessions\tshortest\tmedian\tlongest\twithin %\tshort, explained\tshort, no reason\tover\tsets a week\tlowest muscle sets\tmuscles trained\tpatterns of 6\thorizontal pulls\tvertical pulls\tone-sided\tgoal lift\texercises\trepeats of last week %\tequipment faults\tlevel faults\thard legs before hard run\n"
            )
        val cases =
            athletes.flatMap { a ->
                listOf(20, 30, 45, 50, 60, 75, 90).map { Triple(a, it, 12) } +
                    listOf(4, 8, 16, 24).flatMap { w -> listOf(45, 60).map { Triple(a, it, w) } }
            }
        for ((a, minutes, weeks) in cases) {
            val name = "${a.name} $minutes min $weeks weeks"
            val made =
                try {
                    make(a, minutes, weeks)
                } catch (refused: IllegalArgumentException) {
                    if (checked) throw AssertionError("$name refused: ${refused.message}")
                    text.append("${a.name}\t$minutes\t$weeks\trefused: ${refused.message}\n")
                    continue
                }
            val kit = GymNowWorkouts.capabilities(a.kit)
            val all = made.workouts()
            val times = all.map { it.estimatedMinutes() }.sorted()
            val short = all.filter { it.estimatedMinutes() * 100 < minutes * 85 }
            // 0.41: a planned lighter week says so itself.
            val said =
                short.count {
                    "Estimated about" in it.notes().orEmpty() ||
                        "A lighter week, so it is shorter" in it.notes().orEmpty()
                }
            fun slots(w: StrengthProgramme.Workout) =
                w.definition().slots().map {
                    ExerciseMetadataCatalog.require(it.exercise().id()) to
                        (it.target()?.sets() ?: 0)
                }
            fun weekly(role: Role) =
                all.sumOf { w -> slots(w).count { (m, _) -> role in m.roles() } } / weeks.toDouble()
            val areas = mutableMapOf<BodyArea, Double>()
            for (w in all) for ((m, sets) in slots(w)) for (area in m.primaryAreas()) areas[area] =
                (areas[area] ?: 0.0) + sets.toDouble() / weeks
            val main =
                listOf(
                    BodyArea.CHEST,
                    BodyArea.UPPER_BACK,
                    BodyArea.LATS,
                    BodyArea.SHOULDERS,
                    BodyArea.QUADS,
                    BodyArea.HAMSTRINGS,
                    BodyArea.GLUTES,
                )
            val patterns =
                listOf(
                    Role.SQUAT,
                    Role.HINGE,
                    Role.HORIZONTAL_PUSH,
                    Role.VERTICAL_PUSH,
                    Role.HORIZONTAL_PULL,
                    Role.VERTICAL_PULL,
                )
            val byDate = all.associateBy { it.date().toEpochDay() }
            val pairs = all.mapNotNull { w -> byDate[w.date().toEpochDay() - 7]?.let { it to w } }
            val same =
                pairs.count { (x, y) ->
                    fun of(w: StrengthProgramme.Workout) =
                        w.definition().slots().map { it.exercise().id() to it.target()?.sets() }
                    of(x) == of(y)
                }
            val wrongKit =
                all.sumOf { w -> slots(w).count { (m, _) -> !m.equipment().availableWith(kit) } }
            val wrongLevel =
                all.sumOf { w ->
                    slots(w).count { (m, _) -> !m.suitability().appropriateFor(a.level) }
                }
            val clashes =
                all.count { w ->
                    w.date().plusDays(1).dayOfWeek in a.runs &&
                        slots(w)
                            .filter { (m, _) ->
                                m.primaryAreas().any {
                                    it == BodyArea.QUADS ||
                                        it == BodyArea.HAMSTRINGS ||
                                        it == BodyArea.GLUTES
                                }
                            }
                            .sumOf { it.second } >= 6
                }
            fun f(x: Double) = "%.1f".format(Locale.ROOT, x)
            text.append(
                listOf(
                        a.name,
                        minutes,
                        weeks,
                        all.size,
                        times.first(),
                        times[times.size / 2],
                        times.last(),
                        (all.size - short.size) * 100 / all.size,
                        said,
                        short.size - said,
                        all.count { it.estimatedMinutes() > minutes },
                        f(all.sumOf { w -> slots(w).sumOf { it.second } } / weeks.toDouble()),
                        f(main.minOf { areas[it] ?: 0.0 }),
                        main.count { (areas[it] ?: 0.0) > 0 },
                        patterns.count { weekly(it) > 0 },
                        f(weekly(Role.HORIZONTAL_PULL)),
                        f(weekly(Role.VERTICAL_PULL)),
                        f(weekly(Role.UNILATERAL)),
                        a.lift?.let { id ->
                            f(
                                all.count { w ->
                                    w.definition().slots().any { it.exercise().id() == id }
                                } / weeks.toDouble()
                            )
                        } ?: "",
                        all.flatMap { w -> w.definition().slots().map { it.exercise().id() } }
                            .distinct()
                            .size,
                        if (pairs.isEmpty()) 0 else same * 100 / pairs.size,
                        wrongKit,
                        wrongLevel,
                        clashes,
                    )
                    .joinToString("\t", postfix = "\n")
            )
            if (checked) {
                assertEquals(0, short.size - said, "$name short without a reason")
                val overview = ProgrammeOverview.of(made, emptyList())!!
                assertEquals(short.isEmpty(), overview.shorterBecause == null, "$name preview")
                assertTrue(times.last() <= minutes, "$name over")
                assertEquals(0, wrongKit + wrongLevel, "$name eligibility")
                assertEquals(weeks * a.days, all.size, name)
                assertEquals(0, clashes, "$name hard leg day before a hard run")
                // Both were lost at first: runners need single-leg work, and calves were left out
                // while the session said nothing else was suitable.
                if (a.priority == P.RUNNING_FIRST && minutes >= 30)
                    assertTrue(weekly(Role.UNILATERAL) >= 1.0, "$name single-leg work")
                // A one-arm row did not fit after the press, so 20 minutes had no pulling at all.
                if (a.name != "bodyweight only")
                    assertTrue(
                        weekly(Role.HORIZONTAL_PULL) + weekly(Role.VERTICAL_PULL) >= 1.0,
                        "$name pulling",
                    )
                if (a.name == "bodyweight only" && minutes >= 45)
                    assertTrue(weekly(Role.CALF) >= 1.0, "$name calves")
                if (a.lift != null)
                    assertTrue(
                        all.any { w ->
                            w.definition().slots().any { it.exercise().id() == a.lift }
                        },
                        "$name goal lift",
                    )
            }
        }
        System.getenv("ASSURANCE_OUT")?.let { File(it, "programmes.tsv").writeText("$text") }
    }

    /** Medians and slowest twentieth over repeated runs; written only when asked. */
    @Test
    fun howLongItTakes() {
        val out = System.getenv("ASSURANCE_OUT") ?: return
        val text = StringBuilder("work\truns\tmedian ms\t95th percentile ms\tslowest ms\n")
        fun time(name: String, runs: Int, work: () -> Unit) {
            repeat(runs / 2) { work() }
            val ms =
                List(runs) {
                        val from = System.nanoTime()
                        work()
                        (System.nanoTime() - from) / 1e6
                    }
                    .sorted()
            text.append(
                listOf(ms[runs / 2], ms[runs * 95 / 100], ms.last()).joinToString(
                    "\t",
                    "$name\t$runs\t",
                    "\n",
                ) {
                    "%.1f".format(Locale.ROOT, it)
                }
            )
        }
        val usual = athletes.first { it.name == "intermediate, full gym" }
        val busy = athletes.first { it.name == "experienced, muscle" }
        time("programme, 12 weeks, 3 days, 45 min", 60) { make(usual, 45, 12) }
        time("programme, 24 weeks, 5 days, 90 min", 40) { make(busy, 90, 24) }
        time("Gym Now, full gym, 60 min", 100) {
            GymNowWorkouts.generate(
                "w",
                at,
                GymNowWorkouts.Request(
                    60,
                    gym,
                    GymNowWorkouts.Focus.FULL_BODY,
                    G.GENERAL,
                    X.INTERMEDIATE,
                    P.BALANCED,
                    GymProgramme.Effort.RPE,
                ),
            )
        }
        File(out, "timing.tsv").writeText("$text")
    }
}

private val HOME = setOf("bodyweight", "dumbbells", "bench")
private val CLIMBER = setOf("bodyweight", "dumbbells", "pull-up bar", "resistance bands")
private val RUNS = setOf(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY)

private typealias G = GymProgramme.Goal

private typealias X = GymProgramme.Experience

private typealias P = GymProgramme.Priority
