package org.racedaydreams.storage

import kotlin.test.Test
import kotlin.test.assertEquals
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/** Every programme the app can generate and save must be readable again (0.31.1). */
class GeneratedProgrammeReadBackTest {
    private val start = CalendarDates.of(2026, 12, 21)
    private val at = Instants.ofEpochSecond(1_796_115_600)

    @Test
    fun everyGeneratedProgrammeCanBeReadBack() {
        for (equipment in
            listOf(
                setOf("bodyweight"),
                setOf("full gym"),
                setOf("kettlebells"),
                setOf("dumbbells", "bench"),
            )) for (minutes in listOf(30, 75)) for (goal in
            GymProgramme.Goal.entries) for (experience in GymProgramme.Experience.entries) {
            val programme =
                StrengthProgrammeGenerator()
                    .generate(
                        StrengthProgrammeGenerator.Request(
                            "read-back",
                            at,
                            "Read back",
                            StrengthProgramme.Settings(
                                goal,
                                GymProgramme.Priority.STRENGTH_FIRST,
                                experience,
                                setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY),
                                2,
                                minutes,
                                GymNowWorkouts.capabilities(equipment),
                            ),
                            start,
                            6,
                            null,
                            PrimaryFocus.STRENGTH,
                            emptySet(),
                            null,
                            emptySet(),
                            emptySet(),
                            false,
                        )
                    )
            assertEquals(
                programme,
                StrengthProgrammingPayloadJson.decode(
                    StrengthProgrammingPayloadJson.encode(programme)
                ),
            )
        }
    }
}
