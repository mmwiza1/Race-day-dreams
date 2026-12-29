package org.racedaydreams.storage

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * The text of a JSON tree in pieces, character for character what `toString()` gives. A backup can
 * be 32 MiB, and a phone may allow the app only 192 MB, so whole copies of its text are avoided.
 */
internal object JsonText {
    private const val PIECE = 32 * 1024

    /** Pieces end between JSON tokens, so a character is never split between two of them. */
    fun write(element: JsonElement, piece: (String) -> Unit) {
        val text = StringBuilder(PIECE)
        fun add(value: String) {
            text.append(value)
            if (text.length >= PIECE) {
                piece(text.toString())
                text.clear()
            }
        }
        fun item(value: JsonElement) {
            when (value) {
                is JsonObject -> {
                    var separator = "{"
                    for ((key, field) in value) {
                        add(separator)
                        add(JsonPrimitive(key).toString())
                        add(":")
                        item(field)
                        separator = ","
                    }
                    add(if (value.isEmpty()) "{}" else "}")
                }
                is JsonArray -> {
                    var separator = "["
                    for (entry in value) {
                        add(separator)
                        item(entry)
                        separator = ","
                    }
                    add(if (value.isEmpty()) "[]" else "]")
                }
                is JsonPrimitive -> add(value.toString())
            }
        }
        item(element)
        if (text.isNotEmpty()) piece(text.toString())
    }

    /** The size of the text in UTF-8. */
    fun bytes(element: JsonElement): Long {
        var size = 0L
        write(element) { size += it.encodeToByteArray().size }
        return size
    }

    /** The text in UTF-8, refused if it is longer than [maximum] or holds a broken character. */
    fun encode(element: JsonElement, maximum: Int, tooLong: () -> Nothing): ByteArray {
        val size = bytes(element)
        if (size > maximum) tooLong()
        val result = ByteArray(size.toInt())
        var at = 0
        write(element) {
            val part = it.encodeToByteArray(throwOnInvalidSequence = true)
            part.copyInto(result, at)
            at += part.size
        }
        check(at == result.size) { "The backup changed while it was written." }
        return result
    }

    /**
     * Separate objects and lists around the same values: later changes to the source do not show.
     */
    fun copy(element: JsonObject): JsonObject = copyOf(element) as JsonObject

    private fun copyOf(element: JsonElement): JsonElement =
        when (element) {
            is JsonObject -> JsonObject(element.mapValues { copyOf(it.value) })
            is JsonArray -> JsonArray(element.map(::copyOf))
            is JsonPrimitive -> element
        }
}
