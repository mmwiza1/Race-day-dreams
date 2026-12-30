package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.StrengthProgramme.Phase
import org.racedaydreams.domain.time.*

/** 0.41 I: months of strength move on, for a stated reason, and keep what should be kept. */
class StrengthMonths041Test {
    private val start = CalendarDates.of(2027, 1, 4)

    private fun programme(
        weeks: Int,
        goal: GymProgramme.Goal = GymProgramme.Goal.STRENGTH,
        level: GymProgramme.Experience = GymProgramme.Experience.INTERMEDIATE,
        priority: GymProgramme.Priority = GymProgramme.Priority.BALANCED,
        frequency: Int = 3,
        minutes: Int = 60,
        favourites: Set<String> = emptySet(),
        race: LocalDate? = null,
    ) =
        StrengthProgrammeGenerator()
            .generate(
                StrengthProgrammeGenerator.Request(
                    "p",
                    Instants.ofEpochSecond(start.toEpochDay() * 86400 + 6 * 3600),
                    "Months",
                    StrengthProgramme.Settings(
                        goal,
                        priority,
                        level,
                        DayOfWeek.entries.take(6).toSet(),
                        frequency,
                        minutes,
                        GymNowWorkouts.capabilities(setOf("full gym")),
                    ),
                    start,
                    weeks,
                    null,
                    PrimaryFocus.HYBRID,
                    emptySet(),
                    race,
                    emptySet(),
                    favourites,
                    false,
                )
            )

    private fun development(p: StrengthProgramme) =
        p.blocks().filter { it.phase() == Phase.DEVELOPMENT }

    private fun ids(b: StrengthProgramme.Block) =
        b.workouts().flatMap { w -> w.definition().slots().map { it.exercise().id()!! } }.toSet()

    private fun mains(b: StrengthProgramme.Block) =
        b.workouts().map { it.definition().slots()[0].exercise().id() }.toSet()

    @Test
    fun longProgrammesAreWorkedInBlocksOfFourToSixWeeks() {
        for (weeks in 1..26) for (level in GymProgramme.Experience.entries) {
            val p = programme(weeks, level = level)
            assertEquals(weeks, p.blocks().sumOf { it.weeks() })
            val development = development(p)
            assertTrue(development.all { it.weeks() <= 7 }, "$weeks $level")
            if (development.size > 1) assertTrue(development.all { it.weeks() in 4..6 })
        }
        assertTrue(development(programme(26)).size >= 4)
    }

    @Test
    fun mainLiftsStayAndSmallerExercisesMayChange() {
        for (goal in listOf(GymProgramme.Goal.STRENGTH, GymProgramme.Goal.MUSCLE)) {
            val blocks = development(programme(20, goal))
            assertEquals(1, blocks.map(::mains).toSet().size)
            assertTrue(blocks.map(::ids).toSet().size > 1, "$goal never changes")
            for ((a, b) in blocks.zipWithNext()) {
                val kept = ids(a).intersect(ids(b)).size
                assertTrue(kept * 2 > ids(a).size, "$goal keeps only $kept of ${ids(a).size}")
            }
            // Within a block nothing changes for variety.
            for (b in blocks) {
                val weeks = b.workouts().chunked(3)
                assertEquals(
                    1,
                    weeks
                        .map { w ->
                            w.map { d -> d.definition().slots().map { it.exercise().id() } }
                        }
                        .toSet()
                        .size,
                )
            }
        }
        val beginner = development(programme(20, level = GymProgramme.Experience.BEGINNER))
        assertEquals(1, beginner.map(::ids).toSet().size)
    }

    @Test
    fun strengthBeginsWithMoreRepetitionsAndGetsHeavier() {
        val blocks = programme(20).blocks()
        val first =
            blocks
                .filter { it.phase() != Phase.FOUNDATION }
                .map { it.workouts()[0].definition().slots()[0].target()!! }
        assertEquals(8, first.first().maximumReps())
        assertEquals(5, first.last().maximumReps())
        assertTrue(first.zipWithNext().all { (a, b) -> a.maximumReps()!! >= b.maximumReps()!! })
        // No weight is ever planned ahead of what was recorded.
        assertTrue(
            blocks.all { b ->
                b.workouts().all { w ->
                    w.definition().slots().all { it.target()!!.referenceLoadKg() == null }
                }
            }
        )
    }

    @Test
    fun demandingMonthsGetAnEasierWeekAndComfortableOnesDoNot() {
        val demanding = programme(26).tradeoffs().filter { "lighter (one fewer set" in it }
        assertTrue(demanding.isNotEmpty())
        val steady = programme(26, GymProgramme.Goal.MUSCLE)
        assertTrue(steady.tradeoffs().none { "lighter (one fewer set" in it })
        // A race close to the end of a block eases training by itself.
        val raced = programme(26, race = start.plusWeeks(12).plusDays(6))
        for (note in raced.tradeoffs().filter { "lighter (one fewer set" in it }) assertFalse(
            "Week 13 " in note || "Week 14 " in note,
            note,
        )
    }

    @Test
    fun strengthFirstGivesTheMainLiftsMoreAndKeepsEveryLimit() {
        for (minutes in listOf(45, 60, 75)) for (level in
            listOf(GymProgramme.Experience.INTERMEDIATE, GymProgramme.Experience.EXPERIENCED)) {
            fun total(priority: GymProgramme.Priority): Int {
                val p = programme(12, level = level, priority = priority, minutes = minutes)
                for (w in p.workouts()) {
                    assertTrue(w.estimatedMinutes() <= minutes)
                    assertTrue(
                        w.definition().slots().sumOf { it.target()!!.sets() } <=
                            ProgrammeTime.maxSessionSets(level, false, minutes)
                    )
                }
                val block = development(p).first()
                return block.workouts().sumOf { w ->
                    w.definition().slots().take(2).sumOf { it.target()!!.sets() }
                }
            }
            val balanced = total(GymProgramme.Priority.BALANCED)
            val first = total(GymProgramme.Priority.STRENGTH_FIRST)
            assertTrue(first * 5 >= balanced * 6, "$minutes $level $balanced $first")
        }
    }

    @Test
    fun maintenanceStaysSmall() {
        val p =
            programme(
                26,
                GymProgramme.Goal.MAINTAIN,
                priority = GymProgramme.Priority.STRENGTH_FIRST,
            )
        assertTrue(
            p.workouts().all { w -> w.definition().slots().all { it.target()!!.sets() <= 2 } }
        )
    }

    @Test
    fun resultsThatStayLevelAreSaidAndMovingOnesAreNot() {
        val slot =
            programme(12).workouts()[0].definition().slots().first {
                it.exercise().measurement() == StrengthExercise.MeasurementProfile.LOAD_REPS
            }
        fun advice(workouts: Int = 8, load: (Int) -> Double) =
            StrengthTargetProgression.review(
                slot,
                (0 until workouts).map { i ->
                    val day = start.plusDays(i * 4L)
                    StrengthSession(
                        "s$i",
                        Instants.ofEpochSecond(day.toEpochDay() * 86400 + 18 * 3600),
                        Offsets.ofTotalSeconds(0),
                        Durations.ofMinutes(45),
                        null,
                        null,
                        listOf(
                            StrengthSession.ExerciseSets(
                                slot.exercise(),
                                List(slot.target()!!.sets()) { n ->
                                    StrengthSession.SetEntry(
                                        "s$i-$n",
                                        slot.target()!!.minimumReps()!!,
                                        load(i),
                                        7.0,
                                        false,
                                    )
                                },
                            )
                        ),
                    )
                },
                Instants.ofEpochSecond(
                    start.plusDays(workouts * 4L).toEpochDay() * 86400 + 18 * 3600
                ),
            )
        assertTrue("level for at least" in advice { 60.0 }.reason())
        assertFalse("level for at least" in advice { 60.0 + it }.reason())
        // 0.42: said when it becomes true, then once in four weeks with another idea.
        val said = (4..40).filter { n -> "level for at least" in advice(n) { 60.0 }.reason() }
        assertEquals(8, said.first())
        assertTrue(said.size in 5..7, "$said")
        assertTrue(said.zipWithNext().all { (a, b) -> (b - a) * 4 >= 14 }, "$said")
        assertEquals(3, said.map { n -> advice(n) { 60.0 }.reason() }.distinct().size)
        // A lighter week on purpose is not a failed attempt and does not start the count again.
        assertFalse("level for at least" in advice(8) { if (it == 7) 48.0 else 60.0 }.reason())
    }
}
