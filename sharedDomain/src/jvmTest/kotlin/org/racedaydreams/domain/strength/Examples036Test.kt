package org.racedaydreams.domain.strength

import java.io.File
import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.hyrox.*
import org.racedaydreams.domain.preparation.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.time.*

/**
 * 0.36 22G: the example workouts in the release notes, exactly as the generator made them. The
 * session is not chosen by hand: it is always the first one of week six. `EXAMPLES_OUT` writes it.
 */
class Examples036Test {
    private val monday = CalendarDates.of(2027, 1, 4)
    private val now = Instants.ofEpochSecond(monday.toEpochDay() * 86400 + 30000)

    private class Example(
        val name: String,
        val goal: GymProgramme.Goal,
        val level: GymProgramme.Experience,
        val priority: GymProgramme.Priority,
        val minutes: Int,
        val days: Int,
        val kit: Set<String> = setOf("full gym"),
        val lift: String? = null,
        val hyrox: Boolean = false,
    )

    private val examples =
        listOf(
            Example(
                "Beginner, 45 minutes",
                GymProgramme.Goal.GENERAL,
                GymProgramme.Experience.BEGINNER,
                GymProgramme.Priority.BALANCED,
                45,
                2,
            ),
            Example(
                "Intermediate, 60 minutes",
                GymProgramme.Goal.GENERAL,
                GymProgramme.Experience.INTERMEDIATE,
                GymProgramme.Priority.BALANCED,
                60,
                3,
            ),
            Example(
                "Experienced, 90 minutes",
                GymProgramme.Goal.MUSCLE,
                GymProgramme.Experience.EXPERIENCED,
                GymProgramme.Priority.STRENGTH_FIRST,
                90,
                4,
            ),
            Example(
                "Limited equipment (dumbbells and a bench), 30 minutes",
                GymProgramme.Goal.GENERAL,
                GymProgramme.Experience.INTERMEDIATE,
                GymProgramme.Priority.BALANCED,
                30,
                3,
                setOf("bodyweight", "dumbbells", "bench"),
            ),
            Example(
                "Running first, 45 minutes",
                GymProgramme.Goal.SUPPORT_RUNNING,
                GymProgramme.Experience.INTERMEDIATE,
                GymProgramme.Priority.RUNNING_FIRST,
                45,
                2,
            ),
            Example(
                "Squat goal (100 kg for 10), 60 minutes",
                GymProgramme.Goal.STRENGTH,
                GymProgramme.Experience.INTERMEDIATE,
                GymProgramme.Priority.BALANCED,
                60,
                3,
                lift = "back-squat",
            ),
            Example(
                "HYROX athlete, 60 minutes",
                GymProgramme.Goal.GENERAL,
                GymProgramme.Experience.INTERMEDIATE,
                GymProgramme.Priority.BALANCED,
                60,
                3,
                hyrox = true,
            ),
        )

    private val race =
        SeasonRace(
            "race",
            RaceGoal(
                RaceDistance.HYROX,
                "City",
                monday.plusWeeks(12).plusDays(5),
                GoalMode.FINISH,
                null,
            ),
            RacePriority.A,
            hyrox = HyroxRace.starting(HyroxDivision.MEN),
        )

    private fun make(e: Example): StrengthProgramme {
        val goals =
            if (e.lift == null) StrengthGoalPolicy.NONE
            else
                StrengthGoalPolicy.of(
                    StrengthGoals(
                        listOf(
                            StrengthGoal(
                                "g",
                                StrengthGoalKind.LOAD_AND_REPETITIONS,
                                StrengthGoalTarget.Performance(
                                    e.lift,
                                    100.0,
                                    ExerciseConventions.load(e.lift)!!,
                                    10,
                                ),
                                StrengthGoal.Priority.PRIMARY,
                                now,
                                Offsets.ofTotalSeconds(0),
                            )
                        )
                    ),
                    emptyList(),
                    now,
                    monday,
                )
        val made =
            StrengthProgrammeGenerator()
                .generate(
                    StrengthProgrammeGenerator.Request(
                        "p",
                        now,
                        e.name,
                        StrengthProgramme.Settings(
                            e.goal,
                            e.priority,
                            e.level,
                            listOf(
                                    DayOfWeek.MONDAY,
                                    DayOfWeek.WEDNESDAY,
                                    DayOfWeek.FRIDAY,
                                    DayOfWeek.SATURDAY,
                                )
                                .take(e.days)
                                .toSet(),
                            e.days,
                            e.minutes,
                            GymNowWorkouts.capabilities(e.kit),
                        ),
                        monday,
                        12,
                        null,
                        PrimaryFocus.HYBRID,
                        emptySet(),
                        if (e.hyrox) race.date else null,
                        emptySet(),
                        emptySet(),
                        false,
                        goals = goals,
                    )
                )
        return if (e.hyrox)
            HyroxProgramme.apply(made, race, HyroxProgramme.Inputs(now, monday, emptyList()))
                .programme
        else made
    }

    private fun dose(t: GymWorkoutDefinition.Target): String {
        val amount =
            t.metres()?.let { "${it.toInt()} m" }
                ?: t.seconds()?.let { "$it s" }
                ?: if (t.minimumReps() == t.maximumReps()) "${t.minimumReps()}"
                else "${t.minimumReps()}–${t.maximumReps()}"
        val effort =
            t.effort()
                ?.let { ", effort ${it.minimum().toInt()}–${it.maximum().toInt()} of 10" }
                .orEmpty()
        return "${t.sets()} × $amount$effort" +
            (t.restSeconds()?.let { ", rest $it s" } ?: ", no planned rest")
    }

    private fun write(e: Example, w: StrengthProgramme.Workout) = buildString {
        val d = w.definition()
        append("\n### ${e.name}: ${d.title()}\n\n")
        append(
            "Requested ${e.minutes} minutes, estimated ${w.estimatedMinutes()}. ${e.days} sessions a week.\n\n"
        )
        val warm =
            StrengthPreparation.plan(
                StrengthPreparationContext(
                    d.slots(),
                    e.minutes,
                    e.level,
                    emptyList(),
                    now,
                    GymNowWorkouts.capabilities(e.kit),
                ),
                PreparationLevel.STANDARD,
            )
        d.structure()?.blocks?.forEach {
            append(
                "- ${it.kind.name.lowercase().replaceFirstChar(Char::uppercase)}, ${it.rounds} rounds\n"
            )
        }
        append(
            "| Exercise | Work and rest |\n|---|---|\n"
                .let { if (d.structure() == null) it else "\n$it" }
        )
        for (s in d.slots()) append("| ${s.exercise().name()} | ${dose(s.target()!!)} |\n")
        append(
            "\n**Preparation**, about ${warm.estimatedMinutes} min, already counted: ${warm.items.joinToString { it.title }}\n"
        )
        append("\n**What the app says:** ${w.notes().orEmpty().replace("\n", " ")}\n")
    }

    @Test
    fun theFirstSessionOfWeekSix() {
        val text = StringBuilder()
        for (e in examples) {
            val programme = make(e)
            val week =
                programme
                    .workouts()
                    .filter { it.date().toEpochDay() - monday.toEpochDay() in 35L..41L }
                    .sortedBy { it.date().toEpochDay() }
            assertEquals(e.days, week.size, e.name)
            assertTrue(week.all { it.estimatedMinutes() <= e.minutes }, e.name)
            text.append(write(e, week.first()))
            // A HYROX week holds both kinds of session, so both are shown.
            if (e.hyrox)
                text.append(
                    write(
                        e,
                        week.first { it.definition().isHyrox != week.first().definition().isHyrox },
                    )
                )
        }
        System.getenv("EXAMPLES_OUT")?.let {
            File(it)
                .writeText(
                    "# Example workouts from the generator\n\nWritten by `Examples036Test`, always the first session of week six of 12. Invented athletes; nothing is chosen or edited by hand.\n" +
                        text
                )
        }
    }
}
