package org.racedaydreams.domain.preparation026

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.racedaydreams.domain.preparation.*
import org.racedaydreams.domain.strength.*

/**
 * 0.26 Part 9G: complete estimated workout duration, not just the preparation budget.
 *
 * Total = preparation at the chosen level + working sets + rest between sets + exercise transitions
 * (including barbell loading), using the same `ProgrammeTime` model that chose the session's
 * exercises. Preparation replaces the general warm-up and ramp-up time the generator already set
 * aside, so Quick and Standard must keep the whole session within the requested length, and
 * Extended reports exactly how much it adds. This is an estimate, not elapsed user time.
 */
class WorkoutDuration026Test {
    private val now = Instant.parse("2026-12-14T09:00:00Z")

    private data class Case(
        val name: String,
        val equipment: Set<String>,
        val focus: GymNowWorkouts.Focus,
        val groups: Set<GymNowWorkouts.MuscleGroup> = emptySet(),
        val goal: GymProgramme.Goal = GymProgramme.Goal.STRENGTH,
    )

    private val cases =
        listOf(
            Case("heavy lower", setOf("full gym"), GymNowWorkouts.Focus.LOWER),
            Case("upper", setOf("full gym"), GymNowWorkouts.Focus.UPPER),
            Case(
                "arms",
                setOf("full gym"),
                GymNowWorkouts.Focus.UPPER,
                setOf(GymNowWorkouts.MuscleGroup.ARMS),
            ),
            Case("bodyweight", setOf("bodyweight"), GymNowWorkouts.Focus.FULL_BODY),
            Case("home dumbbells", setOf("dumbbells", "bench"), GymNowWorkouts.Focus.FULL_BODY),
            Case(
                "light conditioning",
                setOf("bodyweight", "rowing machine"),
                GymNowWorkouts.Focus.FULL_BODY,
                goal = GymProgramme.Goal.GENERAL,
            ),
            Case("q-rope", setOf("q-rope", "bodyweight"), GymNowWorkouts.Focus.UPPER),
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
    fun completeEstimatedWorkoutFitsTheRequestedLength() {
        println(
            "WORKOUT_DURATION case\tminutes\tquick_s\tstandard_s\textended_s\twork_s\t" +
                "rest_s\ttransition_s\ttotal_standard_s\ttotal_quick_s\textended_extra_s"
        )
        for (minutes in listOf(20, 30, 45, 75)) {
            for (case in cases) {
                val slots =
                    try {
                        GymNowWorkouts.generate(
                                "now",
                                now,
                                GymNowWorkouts.Request(
                                    minutes,
                                    case.equipment,
                                    case.focus,
                                    case.goal,
                                    GymProgramme.Experience.INTERMEDIATE,
                                    GymProgramme.Priority.BALANCED,
                                    GymProgramme.Effort.RPE,
                                    case.groups,
                                ),
                            )
                            .definition()
                            .slots()
                    } catch (e: IllegalArgumentException) {
                        println(
                            "WORKOUT_DURATION ${case.name}\t$minutes\tnot generated: ${e.message}"
                        )
                        continue
                    }
                val prescriptions = slots.map(::prescription)
                val estimate =
                    ProgrammeTime.warmUpSeconds(minutes) +
                        slots.sumOf {
                            ProgrammeTime.exerciseSeconds(
                                Lift(it.exercise(), ProgrammeSlots.Kind.MAIN, it.target()!!)
                            )
                        }
                val reserved = StrengthPreparation.reservedSeconds(slots, minutes)
                val main = estimate - reserved
                val rest = prescriptions.map { (it.sets() - 1) * it.restSeconds() }.sum()
                val transitions =
                    prescriptions
                        .map { if (ProgrammeTime.barbell(it.exerciseId()!!)) 120 else 60 }
                        .sum()
                val work = main - rest - transitions
                val options =
                    StrengthPreparation.options(
                        StrengthPreparationContext(
                            slots,
                            minutes,
                            GymProgramme.Experience.INTERMEDIATE,
                            emptyList(),
                            now,
                            availableEquipment = GymNowWorkouts.capabilities(case.equipment),
                        )
                    )
                fun seconds(level: PreparationLevel) = options.plan(level).estimatedSeconds
                val quick = seconds(PreparationLevel.QUICK)
                val standard = seconds(PreparationLevel.STANDARD)
                val extended = seconds(PreparationLevel.EXTENDED)
                val extra = maxOf(0, extended - reserved)
                println(
                    "WORKOUT_DURATION ${case.name}\t$minutes\t$quick\t$standard\t$extended\t" +
                        "$work\t$rest\t$transitions\t${main + standard}\t${main + quick}\t$extra"
                )
                // The generator's own reservation and the preparation reservation agree.
                assertEquals(
                    ProgrammeTime.warmUpSeconds(minutes) +
                        90 *
                            prescriptions.count {
                                ExerciseCatalog.definition(it.exerciseId()!!)!!.exercise()
                                    .measurement()
                                    .usesLoad() && !ProgrammeTime.accessory(it.exerciseId()!!)
                            },
                    reserved,
                    "${case.name} $minutes",
                )
                assertTrue(work > 0, "${case.name} $minutes has working time")
                // Quick and Standard never lengthen the session or remove working exercises.
                assertTrue(main + standard <= minutes * 60, "${case.name} $minutes standard total")
                assertTrue(main + quick <= minutes * 60, "${case.name} $minutes quick total")
                assertTrue(quick <= standard, "${case.name} $minutes quick <= standard")
                // Extended is the only level allowed to add time, and the UI labels it.
                assertTrue(main + extended <= minutes * 60 + extra)
            }
        }
    }
}
