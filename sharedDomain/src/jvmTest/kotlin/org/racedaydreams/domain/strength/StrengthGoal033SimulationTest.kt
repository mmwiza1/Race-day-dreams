package org.racedaydreams.domain.strength

import java.io.File
import kotlin.test.Test
import org.racedaydreams.domain.strength.ExerciseMetadata.BodyArea
import org.racedaydreams.domain.time.*

/**
 * 0.33: the same athletes with and without a goal (development evidence, never packaged). Writes
 * `build/goals033/programmes.tsv`, one row per week. It asserts nothing; the focused tests do.
 */
class StrengthGoal033SimulationTest {
    private val now = Instant.parse("2026-12-24T09:00:00Z")

    private val equipment =
        linkedMapOf(
            "full gym" to setOf("full gym"),
            "home mixed" to setOf("dumbbells", "kettlebells", "bench", "resistance bands"),
            "dumbbells" to setOf("dumbbells"),
            "kettlebells" to setOf("kettlebells"),
            "bodyweight" to setOf("bodyweight", "pull-up bar"),
        )

    private fun lift(id: String, kg: Double, reps: Int) =
        StrengthGoalTarget.Performance(id, kg, ExerciseConventions.load(id)!!, reps)

    private val goals =
        linkedMapOf<String, Pair<StrengthGoalKind, StrengthGoalTarget>?>(
            "none" to null,
            "squat 100x10" to
                (StrengthGoalKind.LOAD_AND_REPETITIONS to lift("back-squat", 100.0, 10)),
            "deadlift 140x1" to (StrengthGoalKind.MAXIMUM_STRENGTH to lift("deadlift", 140.0, 1)),
            "goblet 32x12" to
                (StrengthGoalKind.LOAD_AND_REPETITIONS to lift("goblet-squat", 32.0, 12)),
            "pull-up 10" to
                (StrengthGoalKind.BODYWEIGHT_REPETITIONS to
                    StrengthGoalTarget.Performance("pull-up", repetitions = 10)),
            "push-up 30" to
                (StrengthGoalKind.MUSCULAR_ENDURANCE to
                    StrengthGoalTarget.Performance("push-up", repetitions = 30)),
            "plank 180s" to
                (StrengthGoalKind.HOLD to StrengthGoalTarget.Performance("plank", seconds = 180)),
            "muscle chest triceps" to
                (StrengthGoalKind.MUSCLE to
                    StrengthGoalTarget.Muscles(setOf(BodyArea.CHEST, BodyArea.TRICEPS))),
            "muscle hamstrings calves" to
                (StrengthGoalKind.MUSCLE to
                    StrengthGoalTarget.Muscles(setOf(BodyArea.HAMSTRINGS, BodyArea.CALVES))),
            "running" to (StrengthGoalKind.RUNNING_SUPPORT to StrengthGoalTarget.None),
            "climbing" to (StrengthGoalKind.BOULDERING_SUPPORT to StrengthGoalTarget.None),
            "maintenance" to (StrengthGoalKind.MAINTENANCE to StrengthGoalTarget.None),
        )

    @Test
    fun simulate() {
        val out =
            StringBuilder(
                "goal\texperience\tpriority\tequipment\tdays\tminutes\texposures\tarea_sets\tsets\tshare\tpatterns\tfallbacks\tover_time\texercises\n"
            )
        val weekdays =
            listOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY)
        for ((label, spec) in goals) for (experience in
            GymProgramme.Experience.entries) for (priority in
            listOf(GymProgramme.Priority.BALANCED, GymProgramme.Priority.RUNNING_FIRST)) for ((
            kit, items) in equipment) for (days in 1..4) for (minutes in listOf(20, 30, 45, 60)) {
            val goal =
                spec?.let {
                    StrengthGoal(
                        "g",
                        it.first,
                        it.second,
                        StrengthGoal.Priority.PRIMARY,
                        now,
                        ZoneOffset.UTC,
                    )
                }
            val policy =
                StrengthGoalPolicy.of(
                    StrengthGoals(listOfNotNull(goal)),
                    emptyList(),
                    now,
                    LocalDate.of(2026, 12, 24),
                )
            val settings =
                GymProgramme.Settings(
                    goal?.let { StrengthGoalPolicy.suggestedTrainingGoal(it.kind) }
                        ?: GymProgramme.Goal.GENERAL,
                    priority,
                    experience,
                    weekdays.take(days).toSet(),
                    days,
                    items,
                    minutes,
                    GymProgramme.Effort.RPE,
                )
            val programme =
                runCatching {
                        GymProgrammeGenerator()
                            .generate(
                                "p",
                                1,
                                now,
                                "sim",
                                settings,
                                LocalDate.of(2026, 12, 28),
                                emptyList(),
                                emptyList(),
                                emptySet(),
                                emptySet(),
                                policy,
                            )
                    }
                    .getOrNull()
            if (programme == null) {
                out.append("$label\t$experience\t$priority\t$kit\t$days\t$minutes\tNOT GENERATED\n")
                continue
            }
            val week = programme.sessions().take(days).map { it.exercises() }
            val all = week.flatten()
            val meta = all.map { ExerciseMetadataCatalog.require(it.exerciseId()) }
            val areas = (goal?.target as? StrengthGoalTarget.Muscles)?.areas.orEmpty()
            val seconds = week.map { ProgrammeTime.sessionSeconds(minutes, it) }
            out.append(
                    listOf(
                            label,
                            experience,
                            priority,
                            kit,
                            days,
                            minutes,
                            week.count { s -> s.any { it.exerciseId() == goal?.exerciseId } },
                            areas.joinToString(",") { a ->
                                "$a=" +
                                    all.filter {
                                            a in
                                                ExerciseMetadataCatalog.require(it.exerciseId())
                                                    .primaryAreas()
                                        }
                                        .sumOf { it.sets() }
                            },
                            all.sumOf { it.sets() },
                            "%.2f".format(seconds.average() / 60 / minutes),
                            meta.map { it.primaryRole() }.toSet().size,
                            meta.count { !it.suitability().appropriateFor(experience) },
                            seconds.count { it > minutes * 60 },
                            week.joinToString(" | ") { s ->
                                s.joinToString(" ") { "${it.exerciseId()}:${it.sets()}" }
                            },
                        )
                        .joinToString("\t")
                )
                .append('\n')
        }
        File("build/goals033")
            .apply { mkdirs() }
            .resolve("programmes.tsv")
            .writeText(out.toString())
    }
}
