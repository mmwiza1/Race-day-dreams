package org.racedaydreams.domain.strength

import java.io.File
import kotlin.test.*
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.time.*

/**
 * Post-0.35 audit only: how long programme workouts really are against the time asked for, by
 * equipment and level. Set AUDIT_OUT_DIR to write the table.
 */
class AuditDuration035Test {
    @Test
    fun requestedAndPlannedMinutes() {
        val out = System.getenv("AUDIT_OUT_DIR") ?: return
        val text =
            StringBuilder(
                "equipment\tlevel\tasked min\tweek 1 mean min\twhole plan mean min\tfraction\n"
            )
        val sets =
            mapOf(
                "bodyweight only" to setOf("bodyweight"),
                "dumbbells and bench" to setOf("bodyweight", "dumbbells", "bench"),
                "full gym" to setOf("full gym"),
            )
        for ((name, equipment) in sets) for (level in
            GymProgramme.Experience.entries) for (minutes in listOf(20, 45, 60, 90)) {
            val settings =
                StrengthProgramme.Settings(
                    GymProgramme.Goal.GENERAL,
                    GymProgramme.Priority.BALANCED,
                    level,
                    setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                    3,
                    minutes,
                    GymNowWorkouts.capabilities(equipment),
                )
            val p =
                StrengthProgrammeGenerator()
                    .generate(
                        StrengthProgrammeGenerator.Request(
                            "p",
                            LocalDate.of(2026, 12, 28).atTime(6, 0).toInstant(ZoneOffset.UTC),
                            "Audit",
                            settings,
                            LocalDate.of(2026, 12, 28),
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
            val all = p.workouts().map { it.estimatedMinutes() }
            text.append(
                "$name\t${level.name.lowercase()}\t$minutes\t${"%.0f".format(all.take(3).average())}\t${"%.0f".format(all.average())}\t${"%.2f".format(all.average() / minutes)}\n"
            )
        }
        File(out, "programme-duration.tsv").writeText(text.toString())
    }
}
