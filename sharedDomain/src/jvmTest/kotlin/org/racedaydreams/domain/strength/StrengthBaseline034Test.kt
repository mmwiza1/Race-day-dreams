package org.racedaydreams.domain.strength

import java.io.File
import kotlin.test.Test
import org.racedaydreams.domain.time.*

/**
 * Every ordinary Gym Now strength workout over a fixed set of requests, written as TSV. The file
 * uses only what 0.33 had, so the same test runs on that release and the two files can be compared:
 * `build/conditioning034/strength.tsv`.
 */
class StrengthBaseline034Test {
    private val kits =
        linkedMapOf(
            "bodyweight" to setOf("bodyweight"),
            "dumbbells" to setOf("dumbbells"),
            "kettlebells" to setOf("kettlebells"),
            "kettlebells and bench" to setOf("kettlebells", "bench"),
            "dumbbells and bench" to setOf("dumbbells", "bench"),
            "bands" to setOf("resistance bands", "band anchor"),
            "home" to setOf("dumbbells", "kettlebells", "bench", "resistance bands", "pull-up bar"),
            "full gym" to setOf("full gym"),
            "full gym and rower" to setOf("full gym", "rowing machine"),
        )

    @Test
    fun write() {
        val out =
            StringBuilder("kit\texperience\tminutes\tfocus\tgoal\tvariant\testimate\texercises\n")
        for ((name, kit) in kits) for (experience in
            GymProgramme.Experience.entries) for (minutes in
            listOf(20, 30, 45, 60, 75)) for (focus in GymNowWorkouts.Focus.entries) for (goal in
            GymProgramme.Goal.entries) for (variant in 0..1) {
            out.append("$name\t$experience\t$minutes\t$focus\t$goal\t$variant\t")
            val made = runCatching {
                GymNowWorkouts.generate(
                    "w",
                    Instant.parse("2026-12-24T09:00:00Z"),
                    GymNowWorkouts.Request(
                        minutes,
                        kit,
                        focus,
                        goal,
                        experience,
                        GymProgramme.Priority.STRENGTH_FIRST,
                        GymProgramme.Effort.RPE,
                        variant = variant,
                    ),
                    emptySet(),
                    emptySet(),
                )
            }
            val slots = made.getOrNull()?.definition()?.slots()
            if (slots == null) out.append("-\t${made.exceptionOrNull()?.message}\n")
            else {
                out.append("${WorkoutDuration.estimatedMinutes(slots, minutes)}\t")
                out.append(
                    slots.joinToString(",") {
                        val t = it.target()
                        "${it.exercise().id()}:${t?.sets()}x${t?.minimumReps()}-${t?.maximumReps()}/${t?.seconds()}"
                    }
                )
                out.append("\n")
            }
        }
        File("build/conditioning034")
            .apply { mkdirs() }
            .resolve("strength.tsv")
            .writeText(out.toString())
    }
}
