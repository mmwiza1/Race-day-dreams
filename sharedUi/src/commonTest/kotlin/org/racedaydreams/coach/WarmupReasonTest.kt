package org.racedaydreams.coach

import kotlin.test.*
import org.racedaydreams.coach.strength.GymWarmupReasons
import org.racedaydreams.coach.strength.StrengthPreparationView
import org.racedaydreams.domain.preparation.*

/** UX26-020: one specific reason per cause, instead of a list of possible causes. */
class WarmupReasonTest {
    private val ramp =
        WarmUpSets(
            exerciseId = "back-squat",
            slotId = "squat",
            basis = WarmUpBasis.QUALITATIVE,
            workingKilograms = null,
            loadLabel = LoadLabel.NONE,
            steps = listOf(WarmUpStep(null, 5, null, guidance = "Light")),
            rest = listOf(RestGuidance(60, 90, "Before working sets")),
            incrementsAssumed = false,
            brief = false,
            explanation = "",
        )

    private fun plan(level: PreparationLevel, withRamp: Boolean) =
        PreparationPlan(
            PreparationDiscipline.STRENGTH,
            level,
            "",
            if (withRamp)
                listOf(
                    PreparationItem(
                        id = "sets:squat",
                        phase = PreparationPhase.WARM_UP_SETS,
                        title = "Back Squat",
                        purpose = "",
                        dose = PreparationDose.Guidance("Light"),
                        estimatedSeconds = 120,
                        warmUpSets = ramp,
                    )
                )
            else emptyList(),
            0,
            0,
            emptyList(),
        )

    private fun view(
        preference: PreparationPreference = PreparationPreference.SHOW_STANDARD,
        override: PreparationLevel? = null,
        skipped: Boolean = false,
        standardRamp: Boolean = false,
        extendedRamp: Boolean = false,
    ) =
        StrengthPreparationView(
            "w",
            PreparationOptions(
                mapOf(
                    PreparationLevel.SKIP to plan(PreparationLevel.SKIP, false),
                    PreparationLevel.STANDARD to plan(PreparationLevel.STANDARD, standardRamp),
                    PreparationLevel.EXTENDED to plan(PreparationLevel.EXTENDED, extendedRamp),
                )
            ),
            preference,
            PreparationProgress(PreparationDiscipline.STRENGTH, "w", override, skipped = skipped),
            emptySet(),
        )

    @Test
    fun suggestedSetsHaveNoReason() {
        assertNull(view(standardRamp = true).warmUpUnavailableReason("squat"))
    }

    @Test
    fun eachCauseHasItsOwnReason() {
        val noted =
            StrengthPreparationView(
                "w",
                PreparationOptions(
                    mapOf(
                        PreparationLevel.SKIP to plan(PreparationLevel.SKIP, false),
                        PreparationLevel.STANDARD to
                            plan(PreparationLevel.STANDARD, false)
                                .copy(
                                    notes =
                                        listOf(
                                            "Front Squat follows a movement you have already prepared; begin its first set with control."
                                        )
                                ),
                    )
                ),
                PreparationPreference.SHOW_STANDARD,
                PreparationProgress(PreparationDiscipline.STRENGTH, "w"),
                emptySet(),
            )
        val reasons =
            listOf(
                view(skipped = true, standardRamp = true).warmUpUnavailableReason("squat"),
                view(preference = PreparationPreference.HIDE, standardRamp = true)
                    .warmUpUnavailableReason("squat"),
                view(override = PreparationLevel.SKIP, standardRamp = true)
                    .warmUpUnavailableReason("squat"),
                view().warmUpUnavailableReason("squat", "Plank", loaded = false),
                view().warmUpUnavailableReason("squat", "Back Squat", workedToday = true),
                noted.warmUpUnavailableReason("squat", "Front Squat"),
                view(extendedRamp = true).warmUpUnavailableReason("squat"),
                view().warmUpUnavailableReason("squat", "Calf Raise"),
            )
        assertTrue(reasons[0]!!.contains("skipped preparation"))
        assertTrue(reasons[1]!!.contains("hidden"))
        assertTrue(reasons[2]!!.contains("set to skip"))
        assertEquals(GymWarmupReasons.NOT_LOADED, reasons[3])
        assertEquals(GymWarmupReasons.ALREADY_WORKED, reasons[4])
        assertTrue(reasons[5]!!.startsWith("Front Squat follows a movement"))
        assertTrue(reasons[6]!!.contains("fuller preparation level"))
        assertEquals(GymWarmupReasons.NOT_PLANNED, reasons[7])
        assertEquals(reasons.size, reasons.toSet().size)
        // One cause each: never a list of alternatives.
        reasons.forEach { assertFalse(it!!.contains(", or "), it) }
    }
}
