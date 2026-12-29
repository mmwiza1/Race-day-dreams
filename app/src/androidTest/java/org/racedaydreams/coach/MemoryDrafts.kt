package org.racedaydreams.coach

import org.racedaydreams.coach.strength.GymNowRetainedState

/** Unfinished input held by one test only, so no test meets another one's entries. */
internal class MemoryDrafts(initial: Map<String, Any?> = emptyMap()) : GymNowRetainedState {
    private val values = LinkedHashMap(initial)

    fun keys(): Set<String> = values.keys.toSet()

    /** What a new process would find. */
    fun reopened() = MemoryDrafts(values)

    override fun get(key: String): Any? = values[key]

    override fun set(key: String, value: Any?) {
        if (value == null) values.remove(key) else values[key] = value
    }

    override fun remove(key: String) {
        values.remove(key)
    }

    override fun strings(key: String): List<String>? =
        (values[key] as? List<*>)?.filterIsInstance<String>()
}
