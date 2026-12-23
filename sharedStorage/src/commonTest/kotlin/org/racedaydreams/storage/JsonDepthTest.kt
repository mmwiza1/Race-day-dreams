package org.racedaydreams.storage

import kotlin.test.*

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
}
