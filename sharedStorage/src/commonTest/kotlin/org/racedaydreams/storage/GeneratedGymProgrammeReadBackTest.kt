package org.racedaydreams.storage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.GymPlanEditor
import org.racedaydreams.domain.strength.GymProgramme
import org.racedaydreams.domain.strength.GymProgrammeGenerator
import org.racedaydreams.domain.time.CalendarDates
import org.racedaydreams.domain.time.DayOfWeek
import org.racedaydreams.domain.time.Instants

/** Every programme the app can generate and save must be readable again (0.31.1). */
class GeneratedGymProgrammeReadBackTest {
    @Test
    fun everyGeneratedProgrammeCanBeReadBack() {
        var longest = 0
        for (equipment in
            listOf(
                setOf("bodyweight"),
                setOf("full gym"),
                setOf("kettlebells"),
                setOf("dumbbells", "bench"),
            )) {
            for (minutes in listOf(30, 75)) {
                for (goal in GymProgramme.Goal.entries) {
                    for (experience in GymProgramme.Experience.entries) {
                        val programme =
                            GymProgrammeGenerator()
                                .generate(
                                    "read-back",
                                    1,
                                    Instants.ofEpochSecond(1_796_115_600),
                                    "Read back",
                                    GymProgramme.Settings(
                                        goal,
                                        GymProgramme.Priority.STRENGTH_FIRST,
                                        experience,
                                        setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY),
                                        2,
                                        equipment,
                                        minutes,
                                        GymProgramme.Effort.RIR,
                                    ),
                                    CalendarDates.of(2026, 12, 21),
                                    emptyList(),
                                    emptyList(),
                                )
                        val payload = LegacyGymProgrammePayloadJson.encode(programme)
                        assertEquals(programme, LegacyGymProgrammePayloadJson.decode(payload))
                        longest =
                            maxOf(longest, programme.sessions().maxOf { it.explanation().length })
                    }
                }
            }
        }
        assertTrue(longest > 256, "The sentence that older versions could not read is covered")
    }

    @Test
    fun anExerciseSwappedManyTimesCanStillBeReadBack() {
        val monday = CalendarDates.of(2026, 12, 21)
        val at = Instants.ofEpochSecond(1_796_115_600)
        var programme =
            GymProgrammeGenerator()
                .generate(
                    "swaps",
                    1,
                    at,
                    "Swaps",
                    GymProgramme.Settings(
                        GymProgramme.Goal.GENERAL,
                        GymProgramme.Priority.STRENGTH_FIRST,
                        GymProgramme.Experience.INTERMEDIATE,
                        setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY),
                        2,
                        setOf("full gym"),
                        60,
                        GymProgramme.Effort.RIR,
                    ),
                    monday,
                    emptyList(),
                    emptyList(),
                )
        val session = programme.sessions().last()
        val pair =
            session.exercises().firstNotNullOf { from ->
                ExerciseCatalog.exercises()
                    .map { it.id() }
                    .filter { to -> session.exercises().none { it.exerciseId() == to } }
                    .firstOrNull { to ->
                        runCatching {
                                GymPlanEditor.swap(
                                    programme,
                                    session.id(),
                                    from.exerciseId(),
                                    to,
                                    monday,
                                    at,
                                    emptySet(),
                                )
                            }
                            .isSuccess
                    }
                    ?.let { from.exerciseId() to it }
            }
        var ids = pair
        repeat(12) {
            programme =
                GymPlanEditor.swap(
                    programme,
                    session.id(),
                    ids.first,
                    ids.second,
                    monday,
                    at,
                    emptySet(),
                )
            ids = ids.second to ids.first
        }
        val payload = LegacyGymProgrammePayloadJson.encode(programme)
        assertEquals(programme, LegacyGymProgrammePayloadJson.decode(payload))
        val note =
            programme.sessions().last().exercises().first { it.exerciseId() == ids.first }.intent()
        assertEquals(1, note.split("Runner chose this alternative.").size - 1)
    }
}
