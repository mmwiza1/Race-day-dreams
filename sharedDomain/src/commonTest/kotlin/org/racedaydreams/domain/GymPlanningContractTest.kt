package org.racedaydreams.domain

import kotlin.test.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/** What the older six-week planner promised, kept by the one generator and editor (0.36). */
class GymPlanningContractTest {
    private val start = CalendarDates.of(2026, 11, 9)
    private val at = Instants.ofEpochSecond(1794218400)

    private fun settings(
        goal: GymProgramme.Goal = GymProgramme.Goal.GENERAL,
        exp: GymProgramme.Experience = GymProgramme.Experience.INTERMEDIATE,
        priority: GymProgramme.Priority = GymProgramme.Priority.BALANCED,
        frequency: Int = 2,
        minutes: Int = 45,
        equipment: Set<String> = setOf("full gym"),
        allDays: Boolean = true,
    ) =
        GymProgramme.Settings(
            goal,
            priority,
            exp,
            if (allDays) DayOfWeek.values().toSet() else DayOfWeek.values().take(frequency).toSet(),
            frequency,
            equipment,
            minutes,
            GymProgramme.Effort.RPE,
        )

    private fun generate(
        s: GymProgramme.Settings = settings(),
        first: LocalDate = start,
        favourites: Set<String> = emptySet(),
        excluded: Set<String> = emptySet(),
    ) =
        SixWeeks()
            .generate(
                "programme",
                1,
                at,
                "Preview",
                s,
                first,
                emptyList(),
                emptyList(),
                favourites,
                excluded,
            )

    @Test
    fun sixWeekAllocationRemainsAnchoredForEveryWeekdayAndFrequency() {
        for (offset in 0..6) for (frequency in 1..6) {
            val first = start.plusDays(offset.toLong())
            val p = generate(settings(frequency = frequency), first)
            assertEquals(first.plusDays(41), p.end())
            assertEquals(6 * frequency, p.sessions().size)
            assertEquals(p.sessions().size, p.sessions().map { it.id() }.toSet().size)
            assertEquals(p.sessions().size, p.sessions().map { it.date() }.toSet().size)
            val weeks = p.sessions().groupBy { (it.date().toEpochDay() - first.toEpochDay()) / 7 }
            assertEquals((0L..5L).toSet(), weeks.keys)
            assertTrue(weeks.values.all { it.size == frequency })
        }
    }

    @Test
    fun everySettingKeepsEquipmentExclusionsDaysAndNoInventedLoads() {
        var count = 0
        for (goal in GymProgramme.Goal.values()) for (exp in
            GymProgramme.Experience.values()) for (priority in
            GymProgramme.Priority.values()) for (frequency in listOf(1, 2, 4, 6)) for (minutes in
            listOf(30, 45, 75)) for (equipment in listOf(setOf("bodyweight"), setOf("full gym"))) {
            val s = settings(goal, exp, priority, frequency, minutes, equipment, allDays = false)
            val excluded = setOf("plank", "back-squat")
            val p = generate(s, excluded = excluded)
            assertEquals(frequency * 6, p.sessions().size)
            assertTrue(p.sessions().all { it.date().getDayOfWeek() in s.days() })
            for (session in p.sessions()) for (e in session.exercises()) {
                assertTrue(SixWeeks.available(e.exerciseId(), equipment))
                assertTrue(e.exerciseId() !in excluded)
                assertNull(e.referenceLoadKg())
            }
            assertFails { (p.sessions() as MutableList).clear() }
            count++
        }
        assertEquals(GymProgramme.Goal.values().size * 216, count)
    }

    @Test
    fun lowerVariationsAndFavouriteEquivalenceRetainTheirOriginalIntent() {
        val p = generate(settings(frequency = 4))
        val lower = p.sessions().filter { it.title().startsWith("Lower") }.take(2)
        assertEquals(
            setOf("back-squat", "romanian-deadlift"),
            lower.map { it.exercises()[0].exerciseId() }.toSet(),
        )
        val favourite =
            generate(
                settings(frequency = 1),
                favourites = setOf("romanian-deadlift", "dumbbell-bench-press"),
            )
        // A hinge favourite cannot displace the squat intent of the first lower session.
        assertEquals("back-squat", favourite.sessions()[0].exercises()[0].exerciseId())
        assertTrue(
            favourite.sessions()[0].exercises().any { it.exerciseId() == "dumbbell-bench-press" }
        )
    }

    @Test
    fun demandingRunContextRemainsDirectionalAndCoreIsNotLowerBodyWork() {
        fun notes(day: LocalDate) =
            SixWeeks(1)
                .generate(
                    "p",
                    1,
                    at,
                    "Preview",
                    GymProgramme.Settings(
                        GymProgramme.Goal.GENERAL,
                        GymProgramme.Priority.STRENGTH_FIRST,
                        GymProgramme.Experience.INTERMEDIATE,
                        setOf(start.plusDays(2).getDayOfWeek()),
                        1,
                        setOf("full gym"),
                        45,
                        GymProgramme.Effort.RPE,
                    ),
                    start,
                    listOf(
                        PlannedWorkout(
                            "run",
                            day,
                            WorkoutCategory.INTERVALS,
                            null,
                            null,
                            emptyList(),
                            null,
                        )
                    ),
                    emptyList(),
                )
                .tradeoffs()
                .joinToString()
        assertTrue("on a demanding run day" in notes(start.plusDays(2)))
        assertTrue("the day before a demanding run" in notes(start.plusDays(3)))
        val after = notes(start.plusDays(1))
        assertTrue("the day after a demanding run" in after)
        assertTrue("Review recovery" in after)
        assertFalse("demanding run" in notes(start.plusDays(5)))
        assertFalse(RunConflicts.demanding(null))
        val plank = ExerciseCatalog.definition("plank")!!.exercise()
        val hold = GymWorkoutDefinition.Target(2, null, null, 30, null, null, 90, null)
        assertFalse(
            RunConflicts.lowerBody(listOf(GymWorkoutDefinition.Slot("core", plank, hold, null)))
        )
    }

    @Test
    fun quickEditsNeverChangeTheOriginalOrProtectedSessions() {
        val p = generate(settings(GymProgramme.Goal.STRENGTH))
        val before = p.toString()
        val session = p.sessions()[0]
        assertFailsWith<IllegalArgumentException> {
            StrengthProgrammeEditor.fewerSets(p, session.id(), start, at, setOf(session.id()))
        }
        assertFailsWith<IllegalArgumentException> {
            StrengthProgrammeEditor.skip(
                p,
                session.id(),
                session.date().plusDays(1),
                at,
                emptySet(),
            )
        }
        val fewer =
            StrengthProgrammeEditor.fewerSets(p, session.id(), start, at, emptySet()).proposed()
        assertEquals(2, fewer.revision())
        assertEquals(p.settings(), fewer.settings())
        assertEquals(p.sessions().drop(1), fewer.sessions().drop(1))
        assertTrue(
            fewer.sessions()[0].exercises().zip(session.exercises()).all { (new, old) ->
                new.sets() == maxOf(1, old.sets() - 1)
            }
        )
        val skipped =
            StrengthProgrammeEditor.skip(p, session.id(), start, at, emptySet()).proposed()
        assertEquals(p.sessions().drop(1), skipped.sessions())
        assertEquals(before, p.toString())
    }

    @Test
    fun oneSessionCanMoveToAnyFreeDayWithoutChangingTheUsualDays() {
        val p = generate(settings(allDays = false))
        val session = p.sessions()[0]
        val sunday = start.plusDays(6)
        assertFalse(sunday.getDayOfWeek() in p.settings().days())
        val moved =
            StrengthProgrammeEditor.move(p, session.id(), sunday, start, at, emptySet()).proposed()
        assertEquals(p.settings(), moved.settings())
        val after = moved.sessions().first { it.id() == session.id() }
        assertEquals(sunday, after.date())
        assertEquals(session.definition(), after.definition())
        assertEquals(p.sessions().drop(1).toSet(), (moved.sessions() - after).toSet())
        // Into another part of the programme, and never onto a used, past or later day.
        val later = p.blocks()[1].start().plusDays(6)
        assertEquals(
            later,
            StrengthProgrammeEditor.move(p, session.id(), later, start, at, emptySet())
                .proposed()
                .blocks()[1]
                .workouts()
                .first { it.id() == session.id() }
                .date(),
        )
        for (day in
            listOf(
                p.sessions()[1].date(),
                start.minusDays(1),
                p.end().plusDays(1),
            )) assertFailsWith<IllegalArgumentException> {
            StrengthProgrammeEditor.move(p, session.id(), day, start, at, emptySet())
        }
    }

    @Test
    fun oneOffWorkoutsKeepPrivateCalendarAndProgrammeReferencesOutOfActualIntentions() {
        for (focus in GymNowWorkouts.Focus.values()) for (effort in GymProgramme.Effort.values()) {
            val request =
                GymNowWorkouts.Request(
                    60,
                    setOf("full gym"),
                    focus,
                    GymProgramme.Goal.GENERAL,
                    GymProgramme.Experience.INTERMEDIATE,
                    GymProgramme.Priority.BALANCED,
                    effort,
                )
            val suggestion =
                GymNowWorkouts.generate("one-off", at, request, emptySet(), setOf("back-squat"))
            assertEquals("one-off", suggestion.definition().id())
            assertEquals(focus.title(), suggestion.definition().title())
            assertTrue(
                suggestion.definition().slots().all {
                    it.exercise().id() != "back-squat" && it.target()?.referenceLoadKg() == null
                }
            )
            assertTrue(suggestion.explanation().contains("This does not change a programme."))
            assertFalse(suggestion.definition().toString().contains("one-off-reference"))
        }
        assertFailsWith<IllegalArgumentException> {
            GymNowWorkouts.Request(
                45,
                emptySet(),
                GymNowWorkouts.Focus.FULL_BODY,
                GymProgramme.Goal.GENERAL,
                GymProgramme.Experience.BEGINNER,
                GymProgramme.Priority.BALANCED,
                GymProgramme.Effort.RPE,
            )
        }
    }

    @Test
    fun nativeUkDatePresentationSupportsAllMonthsAndOriginalProlepticYearRange() {
        val months =
            listOf(
                "Jan",
                "Feb",
                "Mar",
                "Apr",
                "May",
                "Jun",
                "Jul",
                "Aug",
                "Sept",
                "Oct",
                "Nov",
                "Dec",
            )
        for (year in listOf(-999999999, -10000, -1, 0, 1, 9999, 10000, 999999999)) {
            val yearText =
                if (year < 0) "-" + (-year).toString().padStart(4, '0')
                else if (year > 9999) "+$year" else year.toString().padStart(4, '0')
            for (month in 1..12) {
                assertEquals(
                    "2 ${months[month - 1]} $yearText",
                    formatGymProgrammeDate(CalendarDates.of(year, month, 2)),
                )
            }
        }
    }
}
