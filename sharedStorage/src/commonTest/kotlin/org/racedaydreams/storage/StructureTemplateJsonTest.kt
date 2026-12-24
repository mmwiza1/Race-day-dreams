package org.racedaydreams.storage

import kotlin.test.*
import org.racedaydreams.domain.strength.*

class StructureTemplateJsonTest {
    @Test
    fun templatesSurviveBackupAndNeverHoldExercises() {
        var next = 0
        val at = StoredInstant.parse("2026-01-10T10:00:00Z")
        val structure = SessionPlan.preset(SessionPlan.Preset.MIXED, 2700) { "b${next++}" }
        val template = StructureTemplate("t", "Mixed", structure, at, at)
        val section = StructureTemplateJson.element(listOf(template))
        assertEquals(listOf(template), StructureTemplateJson.decode(section))
        assertTrue(StructureTemplateJson.decode(null).isEmpty())
        assertFailsWith<IllegalArgumentException> {
            template.copy(
                structure =
                    SessionPlan.change(structure, "b0") { it.copy(slotIds = listOf("a")) }
            )
        }
        val copy = template.use { "c${next++}" }
        assertTrue(copy.blocks.none { block -> structure.blocks.any { it.id == block.id } })
    }
}
