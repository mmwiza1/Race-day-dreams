package org.racedaydreams.domain.strength

import java.io.File
import kotlin.test.Test
import org.racedaydreams.domain.preparation.PreparationLevel
import org.racedaydreams.domain.preparation.StrengthPreparation
import org.racedaydreams.domain.preparation.StrengthPreparationContext
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.time.CalendarDates
import org.racedaydreams.domain.time.DayOfWeek
import org.racedaydreams.domain.time.Instant

/**
 * 0.28 strength coaching simulation (development evidence, never packaged). Extends the post-0.26
 * audit duration matrix (Audit026StrengthDurationTest, PR #72) with the 0.28 equipment, focus and
 * experience scenarios. Uses the production generators and the production duration estimate.
 *
 * Writes TSV rows and an aggregate summary to `build/strength028/`; set the system property
 * `strength028.label` to name the run (for example `before` or `after`). It asserts nothing: policy
 * is enforced by the focused tests. Re-run with `./gradlew :sharedDomain:jvmTest --tests
 * '*StrengthIntelligence028SimulationTest*'`.
 */
class StrengthIntelligence028SimulationTest {
    private val now = Instant.parse("2026-12-15T09:00:00Z")
    private val start = CalendarDates.of(2026, 12, 21)
    private val label = System.getProperty("strength028.label") ?: "current"

    private val equipmentSets =
        linkedMapOf(
            "full gym" to setOf("full gym"),
            "dumbbells only" to setOf("dumbbells"),
            "dumbbells+bands" to setOf("dumbbells", "bench", "resistance bands", "band anchor"),
            "bodyweight" to setOf("bodyweight"),
            "q-rope+bodyweight" to setOf("q-rope", "bodyweight"),
            "rower gym" to setOf("full gym", "rowing machine"),
            "mixed home" to
                setOf(
                    "dumbbells",
                    "kettlebells",
                    "bench",
                    "pull-up bar",
                    "resistance bands",
                    "band anchor",
                ),
        )

    private val focuses =
        linkedMapOf(
            "full" to (GymNowWorkouts.Focus.FULL_BODY to emptySet<GymNowWorkouts.MuscleGroup>()),
            "upper" to (GymNowWorkouts.Focus.UPPER to emptySet()),
            "lower" to (GymNowWorkouts.Focus.LOWER to emptySet()),
            "push" to
                (GymNowWorkouts.Focus.UPPER to
                    setOf(GymNowWorkouts.MuscleGroup.CHEST, GymNowWorkouts.MuscleGroup.SHOULDERS)),
            "pull" to (GymNowWorkouts.Focus.UPPER to setOf(GymNowWorkouts.MuscleGroup.BACK)),
            "arms" to (GymNowWorkouts.Focus.UPPER to setOf(GymNowWorkouts.MuscleGroup.ARMS)),
            "core" to (GymNowWorkouts.Focus.FULL_BODY to setOf(GymNowWorkouts.MuscleGroup.CORE)),
        )

    private val minutesOptions = listOf(20, 30, 45, 60, 75)

    private fun uses(id: String, equipment: Equipment): Boolean =
        ExerciseMetadataCatalog.find(id)?.equipment()?.alternatives()?.let { alternatives ->
            alternatives.isNotEmpty() && alternatives.all { equipment in it }
        } == true

    private class Row(
        val surface: String,
        val equipment: String,
        val minutes: Int,
        val estimate: Double,
        val explained: Boolean,
        val sets: Int,
        val exercises: Int,
    ) {
        val share
            get() = estimate / minutes
    }

    private fun prescription(slot: GymWorkoutDefinition.Slot): GymProgramme.Prescription {
        val t = slot.target()!!
        return GymProgramme.Prescription(
            slot.exercise().id(),
            t.sets(),
            t.minimumReps() ?: 0,
            t.maximumReps() ?: 0,
            t.seconds()?.toInt(),
            t.metres(),
            6,
            8,
            (t.restSeconds() ?: 60).coerceIn(15, 300),
            "estimate",
        )
    }

    @Test
    fun simulate() {
        val rows = mutableListOf<Row>()
        val tsv = StringBuilder()
        tsv.appendLine(
            "surface\tequipment\tfocus\texperience\tminutes\texercises\tsets\tquick_s\tstandard_s\testimate_min\tshare\tq_rope\trower\texplained\tnotes"
        )
        for ((eqName, eq) in equipmentSets) for ((fName, f) in focuses) for (exp in
            GymProgramme.Experience.entries) for (minutes in minutesOptions) {
            val suggestion =
                try {
                    GymNowWorkouts.generate(
                        "now",
                        now,
                        GymNowWorkouts.Request(
                            minutes,
                            eq,
                            f.first,
                            GymProgramme.Goal.GENERAL,
                            exp,
                            GymProgramme.Priority.BALANCED,
                            GymProgramme.Effort.RPE,
                            f.second,
                        ),
                    )
                } catch (e: IllegalArgumentException) {
                    tsv.appendLine(
                        "gymnow\t$eqName\t$fName\t$exp\t$minutes\t0\t0\t\t\t\t\t\t\ttrue\tNOT GENERATED: ${e.message}"
                    )
                    continue
                }
            val slots = suggestion.definition().slots()
            val p = slots.map(::prescription)
            val reserved = StrengthPreparation.reservedSeconds(slots, minutes)
            val main = ProgrammeTime.sessionSeconds(minutes, p) - reserved
            val options =
                StrengthPreparation.options(
                    StrengthPreparationContext(
                        slots,
                        minutes,
                        exp,
                        emptyList(),
                        now,
                        availableEquipment = GymNowWorkouts.capabilities(eq),
                    )
                )
            val q = options.plan(PreparationLevel.QUICK).estimatedSeconds
            val s = options.plan(PreparationLevel.STANDARD).estimatedSeconds
            val estimate = (main + s) / 60.0
            val notes = suggestion.limitations()
            val explained = estimate >= minutes * 0.75 || notes.any { shortfallNote(it) }
            val rope = p.count { uses(it.exerciseId(), Equipment.Q_ROPE) }
            val rower = p.count { uses(it.exerciseId(), Equipment.ROWER) }
            rows +=
                Row("gymnow", eqName, minutes, estimate, explained, p.sumOf { it.sets() }, p.size)
            tsv.appendLine(
                "gymnow\t$eqName\t$fName\t$exp\t$minutes\t${p.size}\t${p.sumOf { it.sets() }}\t$q\t$s\t${"%.1f".format(estimate)}\t${"%.2f".format(estimate / minutes)}\t$rope\t$rower\t$explained\t${notes.joinToString(" | ").replace('\t', ' ')}"
            )
        }
        val dayOptions =
            mapOf(
                2 to setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY),
                3 to setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                4 to
                    setOf(
                        DayOfWeek.MONDAY,
                        DayOfWeek.TUESDAY,
                        DayOfWeek.THURSDAY,
                        DayOfWeek.FRIDAY,
                    ),
                5 to
                    setOf(
                        DayOfWeek.MONDAY,
                        DayOfWeek.TUESDAY,
                        DayOfWeek.WEDNESDAY,
                        DayOfWeek.FRIDAY,
                        DayOfWeek.SATURDAY,
                    ),
            )
        for ((eqName, eq) in equipmentSets) for (goal in
            listOf(
                GymProgramme.Goal.STRENGTH,
                GymProgramme.Goal.GENERAL,
                GymProgramme.Goal.SUPPORT_RUNNING,
            )) for (exp in GymProgramme.Experience.entries) for ((n, days) in
            dayOptions) for (minutes in minutesOptions) {
            val programme =
                try {
                    GymProgrammeGenerator()
                        .generate(
                            "p",
                            1,
                            now,
                            "simulation",
                            GymProgramme.Settings(
                                goal,
                                GymProgramme.Priority.BALANCED,
                                exp,
                                days,
                                n,
                                eq,
                                minutes,
                                GymProgramme.Effort.RPE,
                            ),
                            start,
                            emptyList(),
                            emptyList(),
                        )
                } catch (e: IllegalArgumentException) {
                    tsv.appendLine(
                        "programme\t$eqName\t$goal/$n\t$exp\t$minutes\t0\t0\t\t\t\t\t\t\ttrue\tNOT GENERATED: ${e.message}"
                    )
                    continue
                }
            programme.sessions().take(n).forEach { s ->
                val estimate = ProgrammeTime.sessionSeconds(minutes, s.exercises()) / 60.0
                val explained =
                    estimate >= minutes * 0.75 ||
                        programme.tradeoffs().any { shortfallNote(it) && s.title() in it }
                val rope = s.exercises().count { uses(it.exerciseId(), Equipment.Q_ROPE) }
                val rower = s.exercises().count { uses(it.exerciseId(), Equipment.ROWER) }
                rows +=
                    Row(
                        "programme",
                        eqName,
                        minutes,
                        estimate,
                        explained,
                        s.exercises().sumOf { it.sets() },
                        s.exercises().size,
                    )
                tsv.appendLine(
                    "programme\t$eqName\t$goal/$n/${s.title()}\t$exp\t$minutes\t${s.exercises().size}\t${s.exercises().sumOf { it.sets() }}\t\t\t${"%.1f".format(estimate)}\t${"%.2f".format(estimate / minutes)}\t$rope\t$rower\t$explained\t"
                )
            }
        }
        val summary = StringBuilder("label\t$label\n")
        fun aggregate(name: String, subset: List<Row>) {
            if (subset.isEmpty()) return
            val shares = subset.map { it.share }.sorted()
            val median = shares[shares.size / 2]
            val below = subset.count { it.share < 0.75 }
            val inRange = subset.count { it.share in 0.85..1.10 }
            val over = subset.count { it.share > 1.10 }
            val unexplained = subset.count { it.share < 0.75 && !it.explained }
            summary.appendLine(
                "$name\tn=${subset.size}\tmedian=${"%.2f".format(median)}\tbelow75=$below (${"%.0f".format(100.0 * below / subset.size)}%)\tin85to110=$inRange (${"%.0f".format(100.0 * inRange / subset.size)}%)\tover110=$over\tunexplainedBelow75=$unexplained\tmedianSets=${subset.map { it.sets }.sorted()[subset.size / 2]}\tmedianExercises=${subset.map { it.exercises }.sorted()[subset.size / 2]}"
            )
        }
        for (surface in listOf("gymnow", "programme")) {
            val bySurface = rows.filter { it.surface == surface }
            aggregate(surface, bySurface)
            for (eqName in equipmentSets.keys) aggregate(
                "$surface/$eqName",
                bySurface.filter { it.equipment == eqName },
            )
            for (minutes in minutesOptions) aggregate(
                "$surface/${minutes}min",
                bySurface.filter { it.minutes == minutes },
            )
        }
        val dir = File("build/strength028").apply { mkdirs() }
        File(dir, "$label-matrix.tsv").writeText(tsv.toString())
        File(dir, "$label-summary.tsv").writeText(summary.toString())
        println(summary)
    }

    /** A note that names why a session is shorter than requested. */
    private fun shortfallNote(note: String): Boolean =
        note.contains("minutes", ignoreCase = true) &&
            (note.contains("estimated", ignoreCase = true) ||
                note.contains("shorter") ||
                note.contains("may finish before"))
}
