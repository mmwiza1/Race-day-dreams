package org.racedaydreams.widgets

import android.content.Context
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.racedaydreams.coach.widgets.WidgetPage
import org.racedaydreams.coach.widgets.WidgetRules
import org.racedaydreams.coach.widgets.WidgetSetup

/**
 * What belongs to one placed widget on this phone: how it differs from the standard setup, the page
 * chosen with its arrows, and the page it was told to keep. Launcher widget numbers mean nothing on
 * another phone, so none of this is in a backup.
 */
internal class WidgetStore(context: Context) {
    private val saved = context.getSharedPreferences("widgets", Context.MODE_PRIVATE)

    fun setup(id: Int, base: WidgetSetup): WidgetSetup =
        saved.getString("$id.setup", null)?.let {
            runCatching { WidgetSetup.decode(Json.parseToJsonElement(it).jsonObject, base) }
                .getOrNull()
        } ?: base

    fun isChanged(id: Int) = saved.contains("$id.setup")

    /** Keeps only the differences, so later changes of the standard setup still arrive. */
    fun save(id: Int, setup: WidgetSetup, base: WidgetSetup) {
        val difference = setup.encode(base)
        val edit = saved.edit().remove("$id.hold")
        if (difference.isEmpty()) edit.remove("$id.setup")
        else edit.putString("$id.setup", difference.toString())
        edit.commit()
    }

    fun hold(id: Int): WidgetRules.Hold? {
        val parts = saved.getString("$id.hold", null)?.split('|') ?: return null
        val page = page(parts[0]) ?: return null
        val at = parts.getOrNull(1)?.toLongOrNull() ?: return null
        val day = parts.getOrNull(2)?.toLongOrNull() ?: return null
        return WidgetRules.Hold(page, at, day)
    }

    fun hold(id: Int, hold: WidgetRules.Hold) {
        saved.edit().putString("$id.hold", "${hold.page.name}|${hold.atSeconds}|${hold.day}").commit()
    }

    fun pinned(id: Int): WidgetPage? = saved.getString("$id.pin", null)?.let(::page)

    fun pin(id: Int, page: WidgetPage?) {
        val edit = saved.edit().remove("$id.hold")
        if (page == null) edit.remove("$id.pin") else edit.putString("$id.pin", page.name)
        edit.commit()
    }

    /** The widget has been drawn before, so the launcher is not still placing it. */
    fun isKnown(id: Int) = saved.contains("$id.known")

    fun know(id: Int) {
        if (!isKnown(id)) saved.edit().putString("$id.known", "1").commit()
    }

    /** Drops everything kept for widgets that are no longer on the home screen. */
    fun keepOnly(ids: Set<Int>) {
        val gone = saved.all.keys.filter { it.substringBefore('.').toIntOrNull() !in ids }
        if (gone.isEmpty()) return
        val edit = saved.edit()
        gone.forEach(edit::remove)
        edit.commit()
    }

    /** The launcher gives restored widgets new numbers. */
    fun renumber(old: IntArray, new: IntArray) {
        val values = saved.all.mapValues { it.value.toString() }
        val edit = saved.edit()
        old.forEach { id -> PARTS.forEach { edit.remove("$id.$it") } }
        old.zip(new).forEach { (from, to) ->
            PARTS.forEach { part -> values["$from.$part"]?.let { edit.putString("$to.$part", it) } }
        }
        edit.commit()
    }

    private fun page(name: String) = WidgetPage.entries.firstOrNull { it.name == name }

    private companion object {
        val PARTS = listOf("setup", "hold", "pin", "known")
    }
}
