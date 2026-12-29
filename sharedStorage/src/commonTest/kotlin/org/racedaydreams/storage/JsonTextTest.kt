package org.racedaydreams.storage

import kotlin.test.*
import kotlinx.serialization.json.*

class JsonTextTest {
    private val tree = buildJsonObject {
        put("empty object", JsonObject(emptyMap()))
        put("empty list", JsonArray(emptyList()))
        put("quote \" back \\ slash / tab \t line \n control \u0001", "é 走 🏃 \u2028 \" \\ \n")
        put("numbers", Json.parseToJsonElement("[0,-1,1.50,1e3,12345678901234567890]"))
        put(
            "values",
            Json.parseToJsonElement("""[true,false,null,"null","1",[[{}]],{"a":{"b":[]}}]"""),
        )
        // Longer than one piece, with characters of two, three and four bytes.
        putJsonArray("long") { repeat(3000) { add("é走🏃-$it") } }
        put("one long text", "走".repeat(40_000))
    }

    @Test
    fun thePiecesAreExactlyTheTextOfTheTree() {
        val pieces = mutableListOf<String>()
        JsonText.write(tree, pieces::add)
        assertTrue(pieces.size > 1)
        assertEquals(tree.toString(), pieces.joinToString(""))
        for (small in listOf(JsonNull, JsonPrimitive(1), JsonObject(emptyMap()))) {
            assertEquals(small.toString(), buildString { JsonText.write(small, ::append) })
        }
    }

    @Test
    fun theBytesAndTheirNumberAreThoseOfTheText() {
        val expected = tree.toString().encodeToByteArray()
        assertEquals(expected.size.toLong(), JsonText.bytes(tree))
        assertContentEquals(expected, JsonText.encode(tree, expected.size) { fail("too long") })
        assertFailsWith<IllegalStateException> {
            JsonText.encode(tree, expected.size - 1) { error("too long") }
        }
        assertFailsWith<CharacterCodingException> {
            JsonText.encode(JsonPrimitive("broken \uD83C"), 100) { fail("too long") }
        }
    }

    @Test
    fun aCopyIsEqualAndDoesNotFollowLaterChanges() {
        val inner = mutableMapOf<String, JsonElement>("a" to JsonPrimitive(1))
        val list = mutableListOf<JsonElement>(JsonObject(inner))
        val source = mutableMapOf<String, JsonElement>("list" to JsonArray(list))
        val copy = JsonText.copy(JsonObject(source))
        assertEquals(JsonObject(source), copy)
        inner["b"] = JsonPrimitive(2)
        list += JsonNull
        source["more"] = JsonNull
        assertEquals("""{"list":[{"a":1}]}""", copy.toString())
    }
}
