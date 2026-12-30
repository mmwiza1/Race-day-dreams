package org.racedaydreams.domain.strength

import java.io.File
import kotlin.test.*
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.time.*

/**
 * 0.36: the pass marks set in 22B before the generator was written, over every goal, level, length,
 * frequency and three equipment sets. Set SESSION_OUT_DIR to write the distribution.
 */
class Composition036Test {
    private val start = LocalDate.of(2026, 12, 28)
    private val at = start.atTime(6, 0).toInstant(ZoneOffset.UTC)
    private val kits =
        linkedMapOf(
            "bodyweight" to setOf("bodyweight"),
            "dumbbells and bench" to setOf("bodyweight", "dumbbells", "bench"),
            "full gym" to setOf("full gym"),
        )
    private val lengths = listOf(20, 30, 45, 60, 75, 90)

    private data class Case(
        val goal: GymProgramme.Goal,
        val level: GymProgramme.Experience,
        val priority: GymProgramme.Priority,
        val kit: String,
        val minutes: Int,
        val frequency: Int,
    )

    private val cases =
        GymProgramme.Goal.entries.flatMap { goal ->
            GymProgramme.Experience.entries.flatMap { level ->
                listOf(GymProgramme.Priority.BALANCED, GymProgramme.Priority.RUNNING_FIRST)
                    .flatMap { priority ->
                        kits.keys.flatMap { kit ->
                            lengths.flatMap { minutes ->
                                listOf(2, 3, 4, 5, 6).map {
                                    Case(goal, level, priority, kit, minutes, it)
                                }
                            }
                        }
                    }
            }
        }

    private fun programme(c: Case) =
        StrengthProgrammeGenerator()
            .generate(
                StrengthProgrammeGenerator.Request(
                    "p",
                    at,
                    "Sweep",
                    StrengthProgramme.Settings(
                        c.goal,
                        c.priority,
                        c.level,
                        DayOfWeek.entries.take(6).toSet(),
                        c.frequency,
                        c.minutes,
                        GymNowWorkouts.capabilities(kits.getValue(c.kit)),
                    ),
                    start,
                    8,
                    null,
                    PrimaryFocus.HYBRID,
                    emptySet(),
                    null,
                    emptySet(),
                    emptySet(),
                    false,
                )
            )

    /** The aims there were when the time standard was set. */
    private val original =
        GymProgramme.Goal.entries.filter { it <= GymProgramme.Goal.POWER }.toSet()

    private class Row(val case: Case, val phase: StrengthProgramme.Phase, val minutes: Int)

    @Test
    fun everySessionFitsItsTimeOrSaysWhyNot() {
        val rows = mutableListOf<Row>()
        for (c in cases) {
            val made = programme(c)
            val running = c.priority == GymProgramme.Priority.RUNNING_FIRST
            for (block in made.blocks()) for (week in block.workouts().chunked(c.frequency)) {
                val weekly = mutableMapOf<ExerciseMetadata.BodyArea, Int>()
                for (workout in week) {
                    val slots = workout.definition().slots()
                    val minutes = workout.estimatedMinutes()
                    val told = "Estimated about" in workout.notes().orEmpty()
                    rows += Row(c, block.phase(), minutes)
                    assertTrue(minutes <= c.minutes, "$c ran to $minutes")
                    assertEquals(
                        minutes * 100 < c.minutes * 85,
                        told,
                        "$c $minutes ${workout.notes()}",
                    )
                    assertTrue(
                        slots.sumOf { it.target()!!.sets() } <=
                            ProgrammeTime.maxSessionSets(c.level, running, c.minutes),
                        "$c sets",
                    )
                    val direct = mutableMapOf<ExerciseMetadata.BodyArea, Int>()
                    for (slot in slots) for (area in
                        ExerciseMetadataCatalog.require(slot.exercise().id()).primaryAreas()) {
                        direct[area] = (direct[area] ?: 0) + slot.target()!!.sets()
                        weekly[area] = (weekly[area] ?: 0) + slot.target()!!.sets()
                    }
                    for ((area, sets) in direct) assertTrue(
                        sets <= ProgrammeTime.maxMuscleSets(c.level, running),
                        "$c $area $sets in ${slots.map { it.exercise().id() + it.target()!!.sets() }}",
                    )
                    assertEquals(slots.size, slots.map { it.exercise().id() }.toSet().size)
                }
                for ((area, sets) in weekly) assertTrue(
                    sets <= ProgrammeTime.maxWeeklyMuscleSets(c.level, running),
                    "$c $area $sets a week",
                )
            }
        }
        val usual =
            rows.filter {
                it.case.goal in original &&
                    it.phase == StrengthProgramme.Phase.DEVELOPMENT &&
                    it.case.kit == "full gym" &&
                    it.case.minutes in 30..60 &&
                    it.case.priority == GymProgramme.Priority.BALANCED &&
                    it.case.frequency <= 4
            }
        fun share(of: List<Row>) =
            of.count { it.minutes * 100 >= it.case.minutes * 85 } * 100.0 / of.size
        val report =
            rows
                .groupBy {
                    listOf(it.case.kit, it.case.level, it.case.priority, it.case.minutes, it.phase)
                }
                .map { (key, of) ->
                    val m = of.map { it.minutes }.sorted()
                    (key + listOf(m.first(), m[m.size / 2], m.last(), "%.0f".format(share(of))))
                        .joinToString("\t")
                }
        System.getenv("SESSION_OUT_DIR")?.let {
            File(it, "composition.tsv")
                .writeText(
                    "equipment\tlevel\tpriority\tasked\tphase\tshortest\tmedian\tlongest\twithin target %\n" +
                        report.joinToString("\n", postfix = "\n")
                )
        }
        val beginners = usual.filter { it.case.level == GymProgramme.Experience.BEGINNER }
        assertTrue(
            share(usual - beginners.toSet()) >= 90,
            "others ${share(usual - beginners.toSet())}",
        )
        assertTrue(share(beginners) >= 80, "beginners ${share(beginners)}")
        // 0.41: the newer aims are small on purpose, mostly for beginners. A shorter workout
        // always says so (checked above); this only keeps them from shrinking unnoticed.
        val newer =
            rows.filter {
                it.case.goal !in original &&
                    it.phase == StrengthProgramme.Phase.DEVELOPMENT &&
                    it.case.kit == "full gym" &&
                    it.case.minutes in 30..60 &&
                    it.case.priority == GymProgramme.Priority.BALANCED &&
                    it.case.frequency <= 4
            }
        for ((aim, of) in newer.groupBy { it.case.goal to it.case.level }) {
            val floor = if (aim.second == GymProgramme.Experience.BEGINNER) 50 else 80
            assertTrue(share(of) >= floor, "$aim ${share(of)}")
        }
    }

    @Test
    fun theSameRequestGivesTheSameProgramme() {
        for (c in cases.filterIndexed { i, _ -> i % 97 == 0 }) assertEquals(
            programme(c),
            programme(c),
        )
    }

    @Test
    fun oneOffWorkoutsFollowTheSameRules() {
        for (goal in GymProgramme.Goal.entries) for (level in
            GymProgramme.Experience.entries) for ((kit, equipment) in kits) for (minutes in
            lengths) for (focus in GymNowWorkouts.Focus.entries) {
            val name = "$goal $level $kit $minutes $focus"
            val made =
                GymNowWorkouts.generate(
                    "w",
                    at,
                    GymNowWorkouts.Request(
                        minutes,
                        equipment,
                        focus,
                        goal,
                        level,
                        GymProgramme.Priority.BALANCED,
                        GymProgramme.Effort.RPE,
                    ),
                )
            val estimate = WorkoutDuration.estimatedMinutes(made.definition().slots(), minutes)
            assertTrue(estimate <= minutes, "$name ran to $estimate")
            assertEquals(
                estimate * 100 < minutes * 85,
                made.limitations().any { "Estimated about" in it },
                "$name $estimate ${made.limitations()}",
            )
        }
    }
}
