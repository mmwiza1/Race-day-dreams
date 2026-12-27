package org.racedaydreams.domain.strength

import java.io.File
import kotlin.test.*
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.time.*

/** 0.36: writes real generator output for review when SESSION_OUT_DIR is set. */
class Samples036Test {
    private val start = LocalDate.of(2026, 12, 28)
    private val at = start.atTime(6, 0).toInstant(ZoneOffset.UTC)

    @Test
    fun writeSamples() {
        val out = System.getenv("SESSION_OUT_DIR") ?: return
        val text = StringBuilder()
        fun show(
            name: String,
            goal: GymProgramme.Goal,
            level: GymProgramme.Experience,
            minutes: Int,
            frequency: Int,
            kit: Set<String>,
            priority: GymProgramme.Priority = GymProgramme.Priority.BALANCED,
        ) {
            val p =
                StrengthProgrammeGenerator()
                    .generate(
                        StrengthProgrammeGenerator.Request(
                            "p",
                            at,
                            name,
                            StrengthProgramme.Settings(
                                goal,
                                priority,
                                level,
                                DayOfWeek.entries.take(6).toSet(),
                                frequency,
                                minutes,
                                GymNowWorkouts.capabilities(kit),
                            ),
                            start,
                            8,
                            null,
                            PrimaryFocus.HYBRID,
                            emptySet(),
                            null,
                            emptySet(),
                            emptySet(),
                            false,
                        )
                    )
            text.append("\n## $name\n")
            for (block in
                p.blocks().filter { it.phase() == StrengthProgramme.Phase.DEVELOPMENT }) for (w in
                block.workouts().take(frequency)) {
                text.append(
                    "\n${w.date().dayOfWeek} ${w.definition().title()} · ${w.estimatedMinutes()} of $minutes min\n"
                )
                for (s in w.definition().slots()) {
                    val t = s.target()!!
                    text.append(
                        "- ${s.exercise().name()}: ${t.sets()} × ${t.minimumReps()?.let { "$it–${t.maximumReps()}" } ?: t.seconds()?.let { "${it}s" } ?: "${t.metres()} m"}, rest ${t.restSeconds()}, RPE ${t.effort()!!.minimum()}–${t.effort()!!.maximum()}\n"
                    )
                }
                w.notes()!!
                    .substringAfter("Estimated", "")
                    .takeIf { it.isNotEmpty() }
                    ?.let { text.append("  Estimated$it\n") }
            }
            text.append("\nNotes:\n" + p.tradeoffs().joinToString("\n") { "* $it" } + "\n")
        }
        val g = GymProgramme.Goal.GENERAL
        val full = setOf("full gym")
        show("Beginner 45", g, GymProgramme.Experience.BEGINNER, 45, 3, full)
        show("Intermediate 60", g, GymProgramme.Experience.INTERMEDIATE, 60, 3, full)
        show(
            "Experienced 90 muscle",
            GymProgramme.Goal.MUSCLE,
            GymProgramme.Experience.EXPERIENCED,
            90,
            4,
            full,
        )
        show(
            "Dumbbells 30",
            g,
            GymProgramme.Experience.INTERMEDIATE,
            30,
            2,
            setOf("bodyweight", "dumbbells"),
        )
        show(
            "Running first 45",
            GymProgramme.Goal.SUPPORT_RUNNING,
            GymProgramme.Experience.INTERMEDIATE,
            45,
            2,
            full,
            GymProgramme.Priority.RUNNING_FIRST,
        )
        show(
            "Strength 60",
            GymProgramme.Goal.STRENGTH,
            GymProgramme.Experience.INTERMEDIATE,
            60,
            3,
            full,
        )
        show(
            "Bodyweight beginner 60",
            g,
            GymProgramme.Experience.BEGINNER,
            60,
            3,
            setOf("bodyweight"),
        )
        show(
            "Beginner 20 dumbbells",
            g,
            GymProgramme.Experience.BEGINNER,
            20,
            2,
            setOf("bodyweight", "dumbbells"),
        )
        show("Five days 60", g, GymProgramme.Experience.INTERMEDIATE, 60, 5, full)
        File(out, "samples.md").writeText(text.toString())
    }
}
