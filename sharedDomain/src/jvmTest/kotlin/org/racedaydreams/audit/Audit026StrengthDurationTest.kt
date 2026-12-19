package org.racedaydreams.audit

import java.io.File
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import org.racedaydreams.domain.preparation.*
import org.racedaydreams.domain.strength.*

/**
 * Post-0.26 audit (development only, never packaged). Measures the complete estimated strength
 * session against the requested duration for Gym Now and generated programmes, using production
 * generators and the production `ProgrammeTime` model. Writes TSV evidence; asserts nothing so the
 * audit records behaviour rather than enforcing policy.
 */
class Audit026StrengthDurationTest {
    private val now = Instant.parse("2026-12-15T09:00:00Z")
    private val start = LocalDate.parse("2026-12-21")
    private val out = StringBuilder()

    private val equipmentSets =
        linkedMapOf(
            "full gym" to setOf("full gym"),
            "home db+bands" to setOf("dumbbells", "bench", "resistance bands", "band anchor"),
            "bodyweight" to setOf("bodyweight"),
            "barbell+rack" to setOf("barbell", "squat rack", "bench"),
            "q-rope" to setOf("q-rope", "bodyweight"),
        )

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
            (t.restSeconds() ?: 60).coerceIn(30, 300),
            "estimate",
        )
    }

    @Test
    fun gymNowDurations() {
        out.appendLine(
            "GYMNOW\tequipment\tfocus\tgroups\texperience\tminutes\texercises\tsets\tquick_s\tstandard_s\ttotal_standard_min\tshare_of_request"
        )
        val focuses =
            listOf(
                "full" to
                    (GymNowWorkouts.Focus.FULL_BODY to emptySet<GymNowWorkouts.MuscleGroup>()),
                "lower" to (GymNowWorkouts.Focus.LOWER to emptySet()),
                "upper" to (GymNowWorkouts.Focus.UPPER to emptySet()),
                "arms" to (GymNowWorkouts.Focus.UPPER to setOf(GymNowWorkouts.MuscleGroup.ARMS)),
                "core" to (GymNowWorkouts.Focus.FULL_BODY to setOf(GymNowWorkouts.MuscleGroup.CORE)),
            )
        for ((eqName, eq) in equipmentSets) for ((fName, f) in focuses) for (exp in
            listOf(
                GymProgramme.Experience.BEGINNER,
                GymProgramme.Experience.INTERMEDIATE,
                GymProgramme.Experience.EXPERIENCED,
            )) for (minutes in listOf(20, 30, 45, 60, 75)) {
            val slots =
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
                        .definition()
                        .slots()
                } catch (e: IllegalArgumentException) {
                    out.appendLine(
                        "GYMNOW\t$eqName\t$fName\t\t$exp\t$minutes\tNOT GENERATED: ${e.message}"
                    )
                    continue
                }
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
            val total = (main + s) / 60.0
            out.appendLine(
                "GYMNOW\t$eqName\t$fName\t${f.second.joinToString()}\t$exp\t$minutes\t${p.size}\t${p.sumOf { it.sets() }}\t$q\t$s\t${"%.1f".format(total)}\t${"%.2f".format(total / minutes)}"
            )
        }
        File("build/audit026").mkdirs()
        File("build/audit026/gymnow-durations.tsv").writeText(out.toString())
    }

    @Test
    fun programmeDurations() {
        val sb =
            StringBuilder(
                "PROGRAMME\tequipment\tgoal\texperience\tdays\tminutes\tsession\texercises\tsets\testimated_min\tshare\n"
            )
        val dayOptions =
            mapOf(
                2 to setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY),
                3 to setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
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
            )) for (exp in
            listOf(GymProgramme.Experience.BEGINNER, GymProgramme.Experience.EXPERIENCED)) for ((
            n, days) in dayOptions) for (minutes in listOf(20, 30, 45, 60, 75)) {
            val programme =
                try {
                    GymProgrammeGenerator()
                        .generate(
                            "p",
                            1,
                            now,
                            "audit",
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
                    sb.appendLine(
                        "PROGRAMME\t$eqName\t$goal\t$exp\t$n\t$minutes\tNOT GENERATED: ${e.message}"
                    )
                    continue
                }
            programme.sessions().take(n).forEachIndexed { i, s ->
                val est = ProgrammeTime.sessionSeconds(minutes, s.exercises()) / 60.0
                sb.appendLine(
                    "PROGRAMME\t$eqName\t$goal\t$exp\t$n\t$minutes\t${i + 1}\t${s.exercises().size}\t${s.exercises().sumOf { it.sets() }}\t${"%.1f".format(est)}\t${"%.2f".format(est / minutes)}"
                )
            }
        }
        File("build/audit026").mkdirs()
        File("build/audit026/programme-durations.tsv").writeText(sb.toString())
    }
}
