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

    /**
     * Checkpoint 20I: every length the brief names, for four kinds of athlete, in the programme
     * generator and Gym Now.
     */
    @Test
    fun everyRequestedLength() {
        val out = System.getenv("AUDIT_OUT_DIR") ?: return
        val at = LocalDate.of(2026, 12, 28).atTime(6, 0).toInstant(ZoneOffset.UTC)
        val start = LocalDate.of(2026, 12, 28)
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
        val squat =
            StrengthGoalPolicy.of(
                StrengthGoals(
                    listOf(
                        StrengthGoal(
                            "squat",
                            StrengthGoalKind.LOAD_AND_REPETITIONS,
                            StrengthGoalTarget.Performance(
                                "back-squat",
                                100.0,
                                ExerciseConventions.Load.TOTAL,
                                10,
                            ),
                            StrengthGoal.Priority.PRIMARY,
                            at,
                            ZoneOffset.UTC,
                        )
                    )
                ),
                emptyList(),
                at,
                start,
            )
        val text =
            StringBuilder(
                "maker\tathlete\tequipment\tlevel\tasked min\tmean min\tshortest\tlongest\tmean sets\tmean exercises\tsays it is shorter\n"
            )
        fun row(
            maker: String,
            athlete: String,
            kit: String,
            level: GymProgramme.Experience,
            asked: Int,
            all: List<GymWorkoutDefinition>,
            words: List<String>,
        ) {
            val m = all.map { WorkoutDuration.estimatedMinutes(it) }
            text.append(
                "$maker\t$athlete\t$kit\t${level.name.lowercase()}\t$asked\t${"%.0f".format(m.average())}\t${m.min()}\t${m.max()}\t${"%.1f".format(all.map { d -> d.slots().sumOf { it.target()!!.sets() } }.average())}\t${"%.1f".format(all.map { it.slots().size }.average())}\t${if (words.any { Regex("shorter|minutes|time", RegexOption.IGNORE_CASE).containsMatchIn(it) }) "yes" else "no"}\n"
            )
        }
        val kits =
            mapOf(
                "dumbbells" to setOf("bodyweight", "dumbbells", "bench"),
                "full gym" to setOf("full gym"),
            )
        val athletes =
            mapOf(
                "general" to
                    Triple(PrimaryFocus.STRENGTH, GymProgramme.Priority.STRENGTH_FIRST, false),
                "squat goal" to
                    Triple(PrimaryFocus.STRENGTH, GymProgramme.Priority.STRENGTH_FIRST, true),
                "running first" to
                    Triple(PrimaryFocus.HYBRID, GymProgramme.Priority.RUNNING_FIRST, false),
            )
        for ((kit, equipment) in kits) for (level in
            GymProgramme.Experience.entries) for (minutes in listOf(20, 30, 45, 55, 60, 75, 90)) {
            for ((athlete, a) in athletes) {
                val goals = if (a.third) squat else StrengthGoalPolicy.NONE
                val p =
                    StrengthProgrammeGenerator()
                        .generate(
                            StrengthProgrammeGenerator.Request(
                                "p",
                                at,
                                "Audit",
                                StrengthProgramme.Settings(
                                    GymProgramme.Goal.GENERAL,
                                    a.second,
                                    level,
                                    days,
                                    3,
                                    minutes,
                                    GymNowWorkouts.capabilities(equipment),
                                ),
                                start,
                                12,
                                null,
                                a.first,
                                emptySet(),
                                null,
                                emptySet(),
                                emptySet(),
                                false,
                                goals = goals,
                            )
                        )
                row(
                    "programme",
                    athlete,
                    kit,
                    level,
                    minutes,
                    p.workouts().map { it.definition() },
                    emptyList(),
                )
                // Gym Now offers these lengths only for an ordinary strength workout.
                if (minutes !in listOf(20, 30, 45, 60, 75)) continue
                val g =
                    GymNowWorkouts.generate(
                        "w",
                        at,
                        GymNowWorkouts.Request(
                            minutes,
                            equipment,
                            GymNowWorkouts.Focus.FULL_BODY,
                            GymProgramme.Goal.GENERAL,
                            level,
                            a.second,
                            GymProgramme.Effort.RPE,
                        ),
                        emptySet(),
                        emptySet(),
                        goals,
                    )
                row(
                    "Gym Now",
                    athlete,
                    kit,
                    level,
                    minutes,
                    listOf(g.definition()),
                    g.limitations() + g.explanation(),
                )
            }
        }
        File(out, "duration-every-length.tsv").writeText(text.toString())
    }
}
