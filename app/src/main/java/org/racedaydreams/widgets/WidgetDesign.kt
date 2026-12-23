package org.racedaydreams.widgets

import android.view.Gravity
import android.widget.RemoteViews
import org.racedaydreams.R
import org.racedaydreams.coach.widgets.*

internal const val MIDDLE = Gravity.CENTER_VERTICAL

/** One of the approved styles. All three draw the same pages from the same words. */
internal interface WidgetDesign {
    fun draw(kit: WidgetKit, scene: WidgetScene): RemoteViews

    /** Whether the page's own parts are links, so the page as a whole is not one. */
    fun separate(kit: WidgetKit, scene: WidgetScene) = false

    companion object {
        fun of(style: WidgetStyle): WidgetDesign =
            when (style) {
                WidgetStyle.STRIDE -> StrideWidget
                WidgetStyle.CLEAR -> ClearWidget
                WidgetStyle.AGENDA -> AgendaWidget
            }
    }
}

/** The one sport a page is about; its next unfinished session decides. */
internal val WidgetScene.sport: WidgetSport
    get() =
        when (this) {
            is WidgetScene.Day -> left.firstOrNull()?.sport ?: WidgetSport.IDLE
            is WidgetScene.Week -> sport
            is WidgetScene.Climb -> WidgetSport.CLIMB
            is WidgetScene.Race -> WidgetSport.RACE
            is WidgetScene.Plan -> WidgetSport.IDLE
        }

internal val WidgetScene.Day.icon: Int
    get() =
        when {
            items.isNotEmpty() -> R.drawable.widget_ic_tick
            message.isNotEmpty() -> R.drawable.widget_ic_flag
            else -> R.drawable.widget_ic_rest
        }

internal val WidgetSport.short: String
    get() = if (this == WidgetSport.CLIMB) "Climb" else label

internal val WidgetMark.icon: Int
    get() = if (this == WidgetMark.PARTLY) R.drawable.widget_ic_half else R.drawable.widget_ic_tick

/** "Training plan" words for a planned session without a figure of its own. */
internal val WidgetItem.short: String
    get() =
        figure.ifEmpty { if (sport == WidgetSport.CLIMB || detail.isEmpty()) "Planned" else detail }

internal fun WidgetItem.said() =
    if (mark.finished) mark.label
    else listOf(mark.label, short).filter { it.isNotEmpty() }.joinToString(" · ")

internal fun joined(vararg parts: String) = parts.filter { it.isNotEmpty() }.joinToString(" · ")

internal fun WidgetScene.Climb.lastText() = last.ifEmpty { "No climbs yet" }

/** A letter, the date and one mark per sport. Filled is done, outlined is planned. */
internal fun WidgetBox.strip(cells: List<WidgetScene.Cell>) {
    val today = kit.look.today
    box(R.layout.widget_row) {
        cells.forEach { cell ->
            val current = cell.date == today
            val colour = if (current) kit.ink else kit.muted
            val body: WidgetBox.() -> Unit = {
                text(cell.letter, 11f, colour, Face.MEDIUM, cap = 13f, centre = true)
                if (kit.detail)
                    text(
                        "${cell.number}",
                        15f,
                        kit.ink,
                        Face.MEDIUM,
                        cap = 17f,
                        centre = true,
                        top = 2,
                    )
                space(3)
                val marks = cell.shown(today)
                val size = if (kit.short || marks.size > 1) Icon.TINY else Icon.SMALL
                if (marks.isEmpty())
                    icon(Icon.SMALL, R.drawable.widget_ic_rest, kit.muted, pad = 5)
                marks.take(3).forEach { (sport, mark) ->
                    if (mark.finished)
                        icon(size, mark.icon, kit.surface, Behind.FILLED, kit.main(sport), 4)
                    else icon(size, sport.icon, kit.main(sport), Behind.RING, pad = 4)
                }
            }
            val pad = listOf(0, if (kit.short) 1 else 5)
            if (current)
                add(
                    kit.tile(
                        R.layout.widget_tile_day,
                        kit.strip,
                        pad,
                        Gravity.CENTER_HORIZONTAL,
                        body = body,
                    )
                )
            else box(R.layout.widget_col_wc, pad, Gravity.CENTER_HORIZONTAL, body)
        }
    }
}
