package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.time.*

/** 0.36 22E: forms start from known facts, and a preview says what the programme holds (UX-11). */
class SuggestedSetup036Test {
    private val now = Instants.ofEpochSecond(1_796_115_600)

    private fun workout(daysAgo: Int, minutes: Long, vararg ids: String, warmUp: Boolean = false) =
        StrengthSession(
            "s$daysAgo",
            Instants.ofEpochSecond(now.getEpochSecond() - daysAgo * 86_400L),
            Offsets.ofTotalSeconds(0),
            Durations.ofMinutes(minutes),
            null,
            "",
            ids.mapIndexed { index, id ->
                StrengthSession.ExerciseSets(
                    ExerciseCatalog.definition(id)!!.exercise(),
                    listOf(StrengthSession.SetEntry("s$daysAgo-$index", 8, 40.0, null, warmUp)),
                )
            },
        )

    @Test
    fun withoutEnoughEvidenceNothingIsSuggested() {
        val two = listOf(workout(1, 40, "bench-press"), workout(3, 40, "bench-press"))
        assertEquals(SuggestedSetup(), SuggestedSetup.of(null, two, now))
        assertNull(SuggestedSetup.of(null, two, now).explanation())
        assertEquals(listOf("bodyweight"), SuggestedSetup().labels())
        // Old workouts and warm-ups alone do not count either.
        val old = (200..206).map { workout(it, 40, "bench-press") }
        val warm = (1..5).map { workout(it, 40, "bench-press", warmUp = true) }
        assertFalse(SuggestedSetup.of(null, old + warm, now).known)
    }

    @Test
    fun recentWorkoutsSuggestOnlyWhatTheyShow() {
        val few = (1..4).map { workout(it * 2, 43, "bench-press", "back-squat") }
        val setup = SuggestedSetup.of(null, few, now)
        assertNull(setup.experience)
        assertEquals(45, setup.minutes)
        assertTrue(Equipment.BARBELL in setup.equipment)
        assertFalse(Equipment.CABLE_STATION in setup.equipment)
        assertTrue("barbell" in setup.labels())
        assertFalse("full gym" in setup.labels() || "machines" in setup.labels())
        assertEquals(
            "Suggested from your last 4 workouts: equipment and session length. Change anything that is different this time.",
            setup.explanation(),
        )
        // Regular training over months suggests intermediate; records never suggest experienced.
        val regular = (0 until 60).map { workout(it * 2 + 1, 60, "bench-press") }
        assertEquals(
            GymProgramme.Experience.INTERMEDIATE,
            SuggestedSetup.of(null, regular, now).experience,
        )
    }

    @Test
    fun theProgrammeInUseAnswersFirst() {
        val settings = settings(Equipment.entries.toSet(), 60)
        val setup = SuggestedSetup.of(settings, listOf(workout(1, 20, "bench-press")), now)
        assertEquals(SuggestedSetup.Source.PROGRAMME, setup.source)
        assertEquals(60, setup.minutes)
        assertTrue("full gym" in setup.labels())
        // The broad chip stands for its parts, so they are not all repeated beside it.
        assertFalse("barbell" in setup.labels() || "bench" in setup.labels())
        GymNowWorkouts.Request(
            60,
            setup.labels().toSet(),
            GymNowWorkouts.Focus.FULL_BODY,
            settings.goal(),
            settings.experience(),
            settings.priority(),
            GymProgramme.Effort.RPE,
        )
    }

    @Test
    fun theOverviewDescribesTheWorkoutsThemselves() {
        val gym = GymNowWorkouts.capabilities(setOf("dumbbells", "bench"))
        val programme =
            StrengthProgrammeGenerator()
                .generate(
                    StrengthProgrammeGenerator.Request(
                        "p",
                        now,
                        "P",
                        settings(gym, 45),
                        CalendarDates.of(2026, 12, 21),
                        8,
                        null,
                        PrimaryFocus.STRENGTH,
                        emptySet(),
                        null,
                        emptySet(),
                        emptySet(),
                        true,
                    )
                )
        val overview = ProgrammeOverview.of(programme, emptyList())!!
        assertEquals(8, overview.weeks)
        assertEquals(2, overview.sessionsPerWeek)
        assertEquals(2, overview.week.size)
        assertEquals(programme.workouts().size, overview.total)
        assertEquals(8, overview.phases.sumOf { it.second })
        assertTrue(overview.longest <= 45)
        assertEquals(5, overview.mainExercises.size)
        assertTrue(overview.equipment.all { it in listOf("dumbbells", "bench") })
        assertTrue("of the 45 you asked for" in overview.length())
        val short = overview.copy(shorter = 3, shorterBecause = "running comes first")
        assertTrue(
            "3 of ${short.total} are clearly shorter, most often because running comes first." in
                short.length()
        )
        assertTrue(
            "All of them are clearly shorter." in
                short.copy(shorter = short.total, shorterBecause = null).length()
        )
    }

    private fun settings(equipment: Set<Equipment>, minutes: Int) =
        StrengthProgramme.Settings(
            GymProgramme.Goal.GENERAL,
            GymProgramme.Priority.STRENGTH_FIRST,
            GymProgramme.Experience.INTERMEDIATE,
            setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY),
            2,
            minutes,
            equipment,
        )
}
