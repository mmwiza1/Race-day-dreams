package org.racedaydreams.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONException
import org.racedaydreams.coach.strength.GymNowRetainedState

/**
 * Unfinished input, kept in the app's private storage like the iPhone's (C1-31). Android's saved
 * instance state is dropped when the app is swiped away, and with it a workout being typed in.
 * Never training: nothing here is read except by the form that wrote it. Deleting all data clears
 * it, and it is not part of a backup.
 */
class TypedDraftStore(context: Context) : GymNowRetainedState {
    private val values = context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    override fun get(key: String): Any? = values.all[key]?.takeUnless { strings(key) != null }

    override fun set(key: String, value: Any?) {
        val edit = values.edit()
        when (value) {
            is String -> edit.putString(key, value)
            is Int -> edit.putInt(key, value)
            is List<*> -> edit.putString(key, LIST + JSONArray(value))
            null -> edit.remove(key)
            else -> throw IllegalArgumentException("Unfinished input is text, a number or a list")
        }
        edit.apply()
    }

    override fun remove(key: String) = values.edit().remove(key).apply()

    override fun strings(key: String): List<String>? {
        val text = (values.all[key] as? String)?.takeIf { it.startsWith(LIST) } ?: return null
        return try {
            JSONArray(text.removePrefix(LIST)).let { list -> List(list.length(), list::getString) }
        } catch (_: JSONException) {
            null
        }
    }

    companion object {
        const val NAME = "typed-drafts"
        // A control character, which no text field can produce.
        private const val LIST = "\u0001"
    }
}
