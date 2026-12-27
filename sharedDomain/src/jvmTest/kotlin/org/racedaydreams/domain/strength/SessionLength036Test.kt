package org.racedaydreams.domain.strength

import java.io.File
import kotlin.test.*
import org.racedaydreams.domain.hyrox.*
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.time.*

/**
 * 0.36: every way the app makes a gym workout, at every length, with where the minutes go. Set
 * SESSION_OUT_DIR to write the table; the 0.35.1 table is the baseline.
 */
class SessionLength036Test {
    private val start = LocalDate.of(2026, 12, 28)
    private val at = start.atTime(6, 0).toInstant(ZoneOffset.UTC)
    private val days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
    private val kits =
        linkedMapOf(
            "bodyweight" to setOf("bodyweight"),
            "dumbbells and bench" to setOf("bodyweight", "dumbbells", "bench"),
            "full gym" to setOf("full gym"),
        )
    private val lengths = listOf(20, 30, 45, 60, 75, 90)

    private fun programme(
        level: GymProgramme.Experience,
        kit: Set<String>,
        minutes: Int,
        priority: GymProgramme.Priority,
    ) =
        StrengthProgrammeGenerator()
            .generate(
                StrengthProgrammeGenerator.Request(
                    "p",
                    at,
                    "Baseline",
                    StrengthProgramme.Settings(
                        GymProgramme.Goal.GENERAL,
                        priority,
                        level,
                        days,
                        3,
                        minutes,
                        GymNowWorkouts.capabilities(kit),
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

    @Test
    fun whereTheMinutesGo() {
        val out = System.getenv("SESSION_OUT_DIR") ?: return
        val text =
            StringBuilder(
                "maker\tathlete\tequipment\tlevel\tasked\tplanned\tshortest\tlongest\tpreparation\tramp-ups\twork\trest\tchanges\tconditioning\toptional\tcooldown\texercises\tsets\n"
            )
        fun row(
            maker: String,
            athlete: String,
            kit: String,
            level: GymProgramme.Experience,
            asked: Int,
            all: List<GymWorkoutDefinition>,
        ) {
            if (all.isEmpty()) return
            val t = all.map { SessionTime036.of(it, asked) }
            fun mean(value: (SessionTime036) -> Int) =
                "%.1f".format(java.util.Locale.ROOT, t.map(value).average() / 60)
            text.append(
                listOf(
                        maker,
                        athlete,
                        kit,
                        level.name.lowercase(),
                        asked,
                        mean { it.total },
                        (t.minOf { it.total } + 30) / 60,
                        (t.maxOf { it.total } + 30) / 60,
                        mean { it.preparation },
                        mean { it.rampUps },
                        mean { it.work },
                        mean { it.rest },
                        mean { it.changes },
                        mean { it.conditioning },
                        mean { it.optional },
                        mean { it.cooldown },
                        "%.1f".format(java.util.Locale.ROOT, all.map { it.slots().size }.average()),
                        "%.1f"
                            .format(
                                java.util.Locale.ROOT,
                                all.map { d -> d.slots().sumOf { it.target()?.sets() ?: 0 } }
                                    .average(),
                            ),
                    )
                    .joinToString("\t", postfix = "\n")
            )
        }
        val priorities =
            linkedMapOf(
                "balanced" to GymProgramme.Priority.BALANCED,
                "running first" to GymProgramme.Priority.RUNNING_FIRST,
            )
        for ((kit, equipment) in kits) for (level in
            GymProgramme.Experience.entries) for (minutes in lengths) for ((athlete, priority) in
            priorities) {
            row(
                "programme",
                athlete,
                kit,
                level,
                minutes,
                programme(level, equipment, minutes, priority).workouts().map { it.definition() },
            )
            if (minutes <= 75)
                row(
                    "Gym Now",
                    athlete,
                    kit,
                    level,
                    minutes,
                    listOf(
                        GymNowWorkouts.generate(
                                "w",
                                at,
                                GymNowWorkouts.Request(
                                    minutes,
                                    equipment,
                                    GymNowWorkouts.Focus.FULL_BODY,
                                    GymProgramme.Goal.GENERAL,
                                    level,
                                    priority,
                                    GymProgramme.Effort.RPE,
                                ),
                                emptySet(),
                                emptySet(),
                                StrengthGoalPolicy.NONE,
                            )
                            .definition()
                    ),
                )
        }
        for ((kit, equipment) in kits) for (level in
            GymProgramme.Experience.entries) for (minutes in lengths) for (objective in
            listOf(
                ConditioningCoach.Objective.GENERAL,
                ConditioningCoach.Objective.STRENGTH_AND_FITNESS,
            )) row(
            "conditioning",
            objective.name.lowercase().replace('_', ' '),
            kit,
            level,
            minutes,
            listOfNotNull(
                try {
                    ConditioningCoach.suggest(
                            "w",
                            at,
                            ConditioningCoach.Request(minutes, equipment, level, objective),
                            ConditioningCoach.Context(asOf = at),
                        )
                        .definition()
                } catch (refused: IllegalArgumentException) {
                    null
                }
            ),
        )
        for (experience in
            listOf(HyroxExperience.FIRST, HyroxExperience.EXPERIENCED)) for (minutes in
            lengths) for (kind in HyroxSessions.Kind.entries) {
            val race =
                HyroxRace.starting(HyroxDivision.MEN)
                    .copy(experience = experience, sessionMinutes = minutes)
            row(
                "HYROX",
                kind.name.lowercase(),
                "full gym",
                if (experience == HyroxExperience.FIRST) GymProgramme.Experience.BEGINNER
                else GymProgramme.Experience.EXPERIENCED,
                minutes,
                listOfNotNull(
                    HyroxSessions.build(
                            "w",
                            1,
                            at,
                            HyroxSessions.Request(
                                kind,
                                race,
                                HyroxPhase.BUILD,
                                minutes,
                                start,
                                HyroxAssessment.of(race, emptyList(), start),
                                GymNowWorkouts.capabilities(setOf("full gym")),
                            ),
                        )
                        ?.definition
                ),
            )
        }
        File(out, "session-length.tsv").writeText(text.toString())
    }
}
