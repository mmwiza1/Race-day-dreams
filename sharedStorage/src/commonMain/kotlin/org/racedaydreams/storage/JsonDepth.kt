package org.racedaydreams.storage

/**
 * Refuses JSON nested far deeper than anything the app writes, before the parser sees it
 * (CVE-2026-135271). Since 1.12.0 the JSON library itself refuses very deep nesting, which covers
 * every other reader. This earlier, lower limit stays for text that comes from outside the app.
 */
object JsonDepth {
    const val MAX = 64

    fun check(text: String): String {
        var quoted = false
        var escaped = false
        var depth = 0
        for (value in text) {
            if (quoted) {
                if (escaped) escaped = false
                else if (value == '\\') escaped = true else if (value == '"') quoted = false
            } else
                when (value) {
                    '"' -> quoted = true
                    '{',
                    '[' -> require(++depth <= MAX) { "The stored data is nested too deeply." }
                    '}',
                    ']' -> depth--
                }
        }
        return text
    }
}
