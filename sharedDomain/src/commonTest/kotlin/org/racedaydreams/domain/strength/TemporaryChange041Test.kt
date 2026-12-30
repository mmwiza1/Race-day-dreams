package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.time.*

/** 0.41 J: a few different weeks are reviewed, limited to those weeks and can be put back. */
class TemporaryChange041Test {
    private val start = LocalDate.parse("2027-01-04")
    private val at = start.atTime(6, 0).toInstant(ZoneOffset.UTC)

    private val programme =
        StrengthProgrammeGenerator()
            .generate(
                StrengthProgrammeGenerator.Request(
                    "p",
                    at,
                    "Gym",
                    StrengthProgramme.Settings(
                        GymProgramme.Goal.STRENGTH,
                        GymProgramme.Priority.BALANCED,
                        GymProgramme.Experience.INTERMEDIATE,
                        setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                        3,
                        60,
                        GymNowWorkouts.capabilities(setOf("full gym")),
                    ),
                    start,
                    12,
                    null,
                    PrimaryFocus.HYBRID,
                    emptySet(),
                    null,
                    emptySet(),
                    emptySet(),
                    false,
                )
            )

    private fun inputs(day: LocalDate, protected: Set<String> = emptySet()) =
        TemporaryChange.Inputs(day, at.plusSeconds(3600), protected)

    private fun slots(p: StrengthProgramme) =
        p.workouts().associate { it.date() to it.definition().slots() }

    @Test
    fun onlyTheChosenWeeksChange() {
        val day = start.plusWeeks(2)
        val wish = TemporaryChange.Wish(2, minutes = 30, equipment = setOf(Equipment.DUMBBELLS))
        val next = TemporaryChange.propose(programme, wish, inputs(day)).proposal.proposed()
        assertTrue(TemporaryChange.isTemporary(next))
        assertEquals(programme.settings(), next.settings())
        assertEquals(programme.workouts().size, next.workouts().size)
        for ((old, new) in programme.workouts().zip(next.workouts())) {
            val inside = new.date().toEpochDay() - day.toEpochDay() in 0L..13L
            if (!inside) assertEquals(old, new)
            else {
                assertTrue(new.estimatedMinutes() <= 30, "${new.date()}")
                for (slot in new.definition().slots()) assertTrue(
                    ExerciseMetadataCatalog.find(slot.exercise().id())!!
                        .equipment()
                        .availableWith(setOf(Equipment.DUMBBELLS)),
                    slot.exercise().name(),
                )
            }
        }
    }

    @Test
    fun fewerSessionsKeepTheGoalLiftAndCountFinishedOnes() {
        val goal = programme.workouts()[2].definition().slots()[0].exercise().id()!!
        val wish = TemporaryChange.Wish(1, sessions = 1)
        val made =
            TemporaryChange.propose(
                programme,
                wish,
                inputs(start).copy(goalLifts = setOf(goal)),
            )
        val week =
            made.proposal.proposed().workouts().filter {
                it.date().toEpochDay() < start.toEpochDay() + 7
            }
        assertEquals(1, week.size)
        assertTrue(week.single().definition().slots().any { it.exercise().id() == goal })

        val done = programme.workouts().first().id()
        val after =
            TemporaryChange.propose(
                    programme,
                    TemporaryChange.Wish(1, sessions = 2),
                    inputs(start.plusDays(1), setOf(done)),
                )
                .proposal
                .proposed()
        // Three planned in the week, one finished: two stay. The window ends on Monday, where the
        // next week starts and has one session inside it.
        assertEquals(
            2,
            after.workouts().count { it.date().toEpochDay() < start.toEpochDay() + 7 },
        )
        assertTrue(after.workouts().any { it.id() == done })
        assertEquals(
            3,
            after.workouts().count { it.date().toEpochDay() - start.toEpochDay() in 14L..20L },
        )
    }

    @Test
    fun puttingItBackRestoresExactlyWhatWasPlanned() {
        val day = start.plusWeeks(1)
        val wish = TemporaryChange.Wish(3, sessions = 2, minutes = 25)
        val changed = TemporaryChange.propose(programme, wish, inputs(day)).proposal.proposed()
        assertNotEquals(slots(programme), slots(changed))
        val back = TemporaryChange.undo(changed, changed, programme, inputs(day))!!.proposed()
        assertEquals(slots(programme), slots(back))
        assertFalse(TemporaryChange.isTemporary(back))
        assertNull(TemporaryChange.undo(back, changed, programme, inputs(day)))
    }

    @Test
    fun puttingItBackLeavesFinishedAndPastWorkouts() {
        val wish = TemporaryChange.Wish(2, sessions = 2, minutes = 25)
        val changed = TemporaryChange.propose(programme, wish, inputs(start)).proposal.proposed()
        val done = changed.workouts().first { it.date().toEpochDay() >= start.toEpochDay() + 7 }
        val day = start.plusWeeks(1)
        val back =
            TemporaryChange.undo(changed, changed, programme, inputs(day, setOf(done.id())))!!
                .proposed()
        assertEquals(done, back.workouts().single { it.id() == done.id() })
        assertEquals(
            changed.workouts().filter { it.date().toEpochDay() < day.toEpochDay() },
            back.workouts().filter { it.date().toEpochDay() < day.toEpochDay() },
        )
    }

    @Test
    fun nothingToChangeIsSaid() {
        assertFailsWith<IllegalArgumentException> { TemporaryChange.Wish(1) }
        assertFailsWith<IllegalArgumentException> { TemporaryChange.Wish(5, minutes = 30) }
        val same = TemporaryChange.Wish(1, minutes = 180)
        val said =
            assertFailsWith<IllegalArgumentException> {
                TemporaryChange.propose(programme, same, inputs(start))
            }
        assertContains(said.message!!, "nothing changes")
    }
}
