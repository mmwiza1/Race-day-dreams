package org.racedaydreams.domain.strength

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 0.28 UX26-024: one label source; the implicit bodyweight chip stays visibly selected. */
class EquipmentChoices028Test {
    @Test
    fun labelsAreConsistentSentenceCase() {
        assertEquals("Q-Rope", EquipmentChoices.label("q-rope"))
        assertEquals("Pull-up bar", EquipmentChoices.label("pull-up bar"))
        assertEquals("Bodyweight", EquipmentChoices.label("bodyweight"))
        GymProgramme.SUPPORTED_EQUIPMENT.forEach {
            assertTrue(EquipmentChoices.label(it).first().isUpperCase(), it)
        }
    }

    @Test
    fun deselectingTheOnlyChipKeepsBodyweightSelected() {
        val after = EquipmentChoices.toggle(listOf("bodyweight"), "bodyweight")
        assertEquals(listOf("bodyweight"), after)
        assertTrue(EquipmentChoices.selected("bodyweight", after))
        assertTrue(EquipmentChoices.bodyweightOnly(after))
        assertTrue(EquipmentChoices.selected("bodyweight", emptyList()))
    }

    @Test
    fun togglingOtherEquipmentAddsAndRemoves() {
        val added = EquipmentChoices.toggle(listOf("bodyweight"), "dumbbells")
        assertEquals(listOf("bodyweight", "dumbbells"), added)
        assertEquals(listOf("bodyweight"), EquipmentChoices.toggle(added, "dumbbells"))
        assertEquals(listOf("dumbbells"), EquipmentChoices.toggle(added, "bodyweight"))
    }
}
