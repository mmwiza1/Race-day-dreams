package org.racedaydreams.domain.strength

import kotlin.test.*
import org.racedaydreams.domain.time.*

/** 0.28 PA26-028: home alternatives may change measurement, labelled, with no load carried. */
class HomeSubstitution028Test {
    private val at = Instants.ofEpochSecond(1793188800, 0)

    private fun request(equipment: Set<String>) =
        GymNowWorkouts.Request(
            45,
            equipment,
            GymNowWorkouts.Focus.UPPER,
            GymProgramme.Goal.GENERAL,
            GymProgramme.Experience.INTERMEDIATE,
            GymProgramme.Priority.BALANCED,
            GymProgramme.Effort.RPE,
        )

    @Test
    fun loadedExercisesOfferLabelledBandOrBodyweightAlternativesAtHome() {
        val request = request(setOf("dumbbells", "resistance bands", "band anchor"))
        val suggestion = GymNowWorkouts.generate("w", at, request)
        val definition = suggestion.definition()
        var changed = 0
        for (slot in definition.slots()) {
            val options =
                GymNowWorkouts.alternatives(request, definition, slot, emptySet(), emptySet())
            for (option in options) {
                assertTrue(
                    ExerciseSubstitutionEngine.compatibleTask(
                        slot.exercise().measurement(),
                        option.exercise().measurement(),
                    ),
                    option.exercise().id(),
                )
                if (option.measurementChanged()) {
                    changed++
                    assertTrue("Measurement changes" in option.explanation())
                }
            }
        }
        assertTrue(changed > 0, "a measurement-changing home alternative is offered")
    }
}

/** 0.28 F26-27: an arms-only session never gets an empty Quick preparation. */
class ArmsPreparation028Test {
    @Test
    fun armsOnlyQuickPreparationIsNeverEmpty() {
        val now = Instants.ofEpochSecond(1793188800, 0)
        for (equipment in
            listOf(setOf("full gym"), setOf("dumbbells"), setOf("bodyweight"))) for (experience in
            GymProgramme.Experience.entries) for (minutes in listOf(20, 30, 45)) {
            val request =
                GymNowWorkouts.Request(
                    minutes,
                    equipment,
                    GymNowWorkouts.Focus.FULL_BODY,
                    GymProgramme.Goal.GENERAL,
                    experience,
                    GymProgramme.Priority.BALANCED,
                    GymProgramme.Effort.RPE,
                    setOf(GymNowWorkouts.MuscleGroup.ARMS),
                )
            val suggestion =
                runCatching { GymNowWorkouts.generate("w", now, request) }.getOrNull() ?: continue
            val quick =
                org.racedaydreams.domain.preparation.StrengthPreparation.plan(
                    org.racedaydreams.domain.preparation.StrengthPreparationContext(
                        slots = suggestion.definition().slots(),
                        sessionMinutes = minutes,
                        experience = experience,
                        history = emptyList(),
                        now = now,
                    ),
                    org.racedaydreams.domain.preparation.PreparationLevel.QUICK,
                )
            assertTrue(quick.items.isNotEmpty(), "$equipment $experience $minutes")
            assertTrue(quick.estimatedSeconds > 0)
        }
    }
}
