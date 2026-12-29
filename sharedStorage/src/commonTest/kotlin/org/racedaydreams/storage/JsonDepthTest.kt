package org.racedaydreams.storage

import kotlin.test.*
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.*

class JsonDepthTest {
    private fun nested(levels: Int) = """{"a":""" + "[".repeat(levels) + "]".repeat(levels) + "}"

    @Test
    fun deepNestingIsRefusedBeforeParsingAndBracketsInTextAreNot() {
        assertEquals(1, StoredJson.objectValue(nested(JsonDepth.MAX - 1)).size)
        assertFailsWith<IllegalArgumentException> { StoredJson.objectValue(nested(JsonDepth.MAX)) }
        val text = """{"note":"${"[{".repeat(500)}\"["}"""
        assertEquals(1, StoredJson.objectValue(text).size)
        assertFailsWith<IllegalArgumentException> {
            AppUpdateManifestJson.decode(nested(5_000), "org.racedaydreams")
        }
        assertFailsWith<IllegalArgumentException> { StoredJson.objectValue(nested(100_000)) }
    }

    /**
     * Fails with a library older than 1.12.0, which used up the stack instead (CVE-2026-135271).
     */
    @Test
    fun theLibraryItselfRefusesDeepNestingWhereverTextIsRead() {
        assertEquals(1, Json.parseToJsonElement(nested(200)).jsonObject.size)
        for (levels in listOf(1_000, 100_000)) {
            assertFailsWith<SerializationException> { Json.parseToJsonElement(nested(levels)) }
            assertFailsWith<IllegalArgumentException> { DiagnosticEventJson.decode(nested(levels)) }
        }
    }
}
