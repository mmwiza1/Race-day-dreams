package org.racedaydreams.domain.strength

import java.io.File
import kotlin.test.Test
import org.racedaydreams.domain.strength.ExerciseMetadata.Role
import org.racedaydreams.domain.time.CalendarDates
import org.racedaydreams.domain.time.DayOfWeek
import org.racedaydreams.domain.time.Instant

/**
 * 0.31.1 before and after comparison of generated strength sessions (development evidence, never
 * packaged). Writes `build/catalogue0311/<label>.tsv`, one row per generated session. Name the run
 * with the environment variable CATALOGUE_0311_LABEL. It asserts nothing; the focused tests do.
 */
class Catalogue0311SimulationTest {
    private val now = Instant.parse("2026-12-15T09:00:00Z")
    private val start = CalendarDates.of(2026, 12, 21)

    private val equipment =
        linkedMapOf(
            "full gym" to setOf("full gym"),
            "home mixed" to setOf("dumbbells", "kettlebells", "bench", "resistance bands"),
            "dumbbells" to setOf("dumbbells"),
            "kettlebells" to setOf("kettlebells"),
            "bands" to setOf("resistance bands"),
            "bodyweight" to setOf("bodyweight"),
        )

    /** Climbers and returners use the settings the app gives them: there is no separate goal. */
    private val people =
        listOf(
            Triple("beginner general", GymProgramme.Goal.GENERAL, GymProgramme.Experience.BEGINNER),
            Triple(
                "running first hybrid",
                GymProgramme.Goal.SUPPORT_RUNNING,
                GymProgramme.Experience.INTERMEDIATE,
            ),
            Triple(
                "experienced strength",
                GymProgramme.Goal.STRENGTH,
                GymProgramme.Experience.EXPERIENCED,
            ),
            Triple(
                "intermediate muscle",
                GymProgramme.Goal.MUSCLE,
                GymProgramme.Experience.INTERMEDIATE,
            ),
        )

    private fun pattern(id: String) = ExerciseMetadataCatalog.require(id).primaryRole()

    @Test
    fun simulate() {
        val out =
            StringBuilder(
                "person\tequipment\tdays\tminutes\tsession\testimate_share\tpatterns\texperience_fallbacks\tpull\texercises\n"
            )
        val weekdays =
            listOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY)
        for ((name, goal, experience) in people) for ((label, items) in equipment) for (days in
            2..4) for (minutes in listOf(20, 30, 45, 60, 75)) {
            val settings =
                GymProgramme.Settings(
                    goal,
                    if (goal == GymProgramme.Goal.SUPPORT_RUNNING)
                        GymProgramme.Priority.RUNNING_FIRST
                    else GymProgramme.Priority.BALANCED,
                    experience,
                    weekdays.take(days).toSet(),
                    days,
                    items,
                    minutes,
                    GymProgramme.Effort.RPE,
                )
            val programme =
                try {
                    GymProgrammeGenerator()
                        .generate(
                            "p",
                            1,
                            now,
                            "simulation",
                            settings,
                            start,
                            emptyList(),
                            emptyList(),
                            emptySet(),
                            emptySet(),
                        )
                } catch (e: IllegalArgumentException) {
                    out.append(
                        "$name\t$label\t$days\t$minutes\tNOT GENERATED\t\t\t\t\t${e.message}\n"
                    )
                    continue
                }
            for (session in programme.sessions().take(days)) {
                val rows = session.exercises()
                val ids = rows.map { it.exerciseId() }
                val patterns = ids.map(::pattern).toSet()
                val fallbacks =
                    ids.count {
                        !ExerciseMetadataCatalog.require(it)
                            .suitability()
                            .appropriateFor(experience)
                    }
                val share = ProgrammeTime.sessionSeconds(minutes, rows) / 60.0 / minutes
                val pull =
                    ids.any {
                        pattern(it) == Role.HORIZONTAL_PULL || pattern(it) == Role.VERTICAL_PULL
                    }
                out.append(
                    "$name\t$label\t$days\t$minutes\t${session.title()}\t${"%.2f".format(share)}\t${patterns.size}\t$fallbacks\t$pull\t${ids.joinToString(" ")}\n"
                )
            }
        }
        val run = System.getenv("CATALOGUE_0311_LABEL") ?: "current"
        File("build/catalogue0311").apply { mkdirs() }.resolve("$run.tsv").writeText(out.toString())
    }
}
