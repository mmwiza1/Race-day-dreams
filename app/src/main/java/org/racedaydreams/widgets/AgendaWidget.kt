package org.racedaydreams.widgets

import android.view.Gravity
import android.widget.RemoteViews
import org.racedaydreams.R
import org.racedaydreams.coach.widgets.*

/** A dated page: everything due today, in order, with what is already done. */
internal object AgendaWidget : WidgetDesign {
    override fun draw(kit: WidgetKit, scene: WidgetScene): RemoteViews =
        if (kit.wide && scene !is WidgetScene.Plan)
            kit.tile(R.layout.widget_tile_fill, kit.surface) {
                box(R.layout.widget_row_fill) {
                    add(
                        kit.tile(
                            R.layout.widget_tile_side,
                            kit.soft(scene.sport),
                            listOf(8, 12),
                            Gravity.CENTER,
                        ) {
                            side(scene, kit.on(scene.sport))
                        }
                    )
                    box(
                        R.layout.widget_col_w,
                        listOf(14, if (kit.short) 8 else 12),
                        MIDDLE,
                    ) {
                        main(scene)
                    }
                }
            }
        else
            kit.tile(
                R.layout.widget_tile_fill,
                kit.surface,
                kit.inset(if (kit.short) 10 else 13),
            ) {
                compact(scene)
            }

    private fun WidgetBox.side(scene: WidgetScene, on: Ink) {
        val today = kit.look.today
        val (top, big, low) =
            when (scene) {
                is WidgetScene.Day -> {
                    // A page for the next session is dated for that session.
                    val shown = scene.items.firstOrNull()?.date ?: today
                    val (week, day, month) = WidgetDates.text(shown).split(' ')
                    val done = scene.items.size - scene.left.size
                    Triple(
                        week,
                        day,
                        if (scene.items.isEmpty() || shown != today) month
                        else "$done of ${scene.items.size} done",
                    )
                }
                is WidgetScene.Race -> {
                    val days = scene.days(today)
                    if (days == 0L) Triple("", "Go", "Race day")
                    else Triple("", "$days", if (days == 1L) "day to go" else "days to go")
                }
                is WidgetScene.Week ->
                    Triple(
                        "This week",
                        scene.done,
                        if (scene.sport == WidgetSport.RUN) scene.unit
                        else "${scene.unit} ${scene.target}".trim(),
                    )
                is WidgetScene.Climb ->
                    if (scene.last.isEmpty()) Triple("", "–", "No climbs yet")
                    else
                        Triple(
                            "Last climb",
                            "${scene.sends}",
                            if (scene.sends == 1) "send" else "sends",
                        )
                is WidgetScene.Plan -> Triple("", "", "")
            }
        text(top, 13f, on, Face.MEDIUM, centre = true, cap = 15f)
        text(big, 38f, on, Face.TIGHT, centre = true, cap = 42f)
        text(low, 12f, on, Face.MEDIUM, 2, centre = true, cap = 14f, top = 1)
    }

    private fun WidgetBox.entry(item: WidgetItem, big: Boolean, day: Boolean = false) =
        box(
            R.layout.widget_row,
            listOf(0, if (kit.short || day) 3 else 5),
            MIDDLE,
        ) {
            val done = item.mark.finished
            val colour = kit.main(item.sport)
            if (kit.header)
                if (done)
                    icon(Icon.MEDIUM, item.mark.icon, kit.surface, Behind.FILLED, colour, 5)
                else
                    icon(
                        Icon.MEDIUM,
                        if (item.mark == WidgetMark.EASED) R.drawable.widget_ic_down
                        else item.sport.icon,
                        colour,
                        Behind.RING,
                        pad = 5,
                    )
            box(R.layout.widget_col_wc, listOf(9, 0, 0, 0)) {
                text(
                    (if (day) "${dayName(item)} · " else "") + item.title,
                    if (big) 17f else 14f,
                    if (done) kit.muted else kit.ink,
                    Face.MEDIUM,
                    4,
                    cap = if (big) 20f else 16f,
                )
                text(
                    if (done) item.mark.label else item.figure.ifEmpty { item.detail },
                    if (big) 20f else 14f,
                    if (done) kit.muted else colour,
                    Face.TIGHT,
                    2,
                    top = 1,
                    cap = if (big) 24f else 17f,
                )
                if (big && kit.detail && item.figure.isNotEmpty())
                    text(joined(item.context, item.detail), 12f, kit.muted, top = 2, lines = 2)
                else if (item.mark == WidgetMark.EASED && kit.detail)
                    text("Eased", 12f, kit.muted)
            }
        }

    private fun WidgetBox.main(scene: WidgetScene) {
        val today = kit.look.today
        when (scene) {
            is WidgetScene.Day ->
                if (scene.left.isEmpty()) {
                    text(scene.headline, 20f, kit.ink, Face.MEDIUM, 2, cap = 23f)
                    text(scene.follow(today), 13f, kit.muted, top = 4, lines = 2, cap = 16f)
                } else
                    scene.items.take(if (kit.short) 2 else 3).forEach {
                        entry(it, scene.items.size == 1)
                    }
            is WidgetScene.Race -> {
                text(scene.name, 18f, kit.ink, Face.MEDIUM, 3, cap = 20f)
                text(
                    "${scene.distance} · ${scene.dateText}",
                    13f,
                    kit.muted,
                    top = 4,
                    lines = 2,
                    cap = 15f,
                )
                if (kit.detail)
                    text(joined(scene.priority, scene.week(today)), 13f, kit.muted, top = 2)
            }
            is WidgetScene.Week -> {
                val run = scene.sport == WidgetSport.RUN
                text(
                    if (run) scene.target.ifEmpty { scene.sessions } else scene.sessions,
                    15f,
                    kit.ink,
                    Face.MEDIUM,
                    cap = 18f,
                )
                space(8)
                bar(scene.value, scene.of, kit.main(scene.sport), kit.soft(scene.sport))
                if (run && scene.target.isNotEmpty())
                    text("${scene.sessions} done", 13f, kit.muted, top = 8, cap = 16f)
                if (kit.detail) text(scene.next, 13f, kit.muted, top = 3)
            }
            is WidgetScene.Climb -> {
                scene.projects.forEach {
                    text(it.name, 14f, kit.ink, Face.MEDIUM, cap = 17f)
                    text(it.attempts, 12f, kit.muted, cap = 15f)
                    space(5)
                }
                if (scene.projects.isEmpty())
                    text(joined(scene.last, scene.detail), 14f, kit.ink, lines = 2, cap = 17f)
                if (scene.next.isNotEmpty())
                    text(
                        "Next: ${scene.next}",
                        13f,
                        kit.main(WidgetSport.CLIMB),
                        Face.MEDIUM,
                        cap = 15f,
                    )
            }
            is WidgetScene.Plan -> Unit
        }
    }

    private fun WidgetBox.date(value: String) =
        text(value, 12f, kit.muted, Face.MEDIUM, cap = 14f)

    private fun WidgetBox.compact(scene: WidgetScene) {
        val today = kit.look.today
        when (scene) {
            is WidgetScene.Day -> {
                if (kit.also) date(WidgetDates.text(scene.items.firstOrNull()?.date ?: today))
                gap()
                if (scene.left.isEmpty()) {
                    text(
                        scene.headline,
                        if (kit.short) 18f else 21f,
                        kit.ink,
                        Face.MEDIUM,
                        2,
                        cap = 23f,
                    )
                    if (kit.also)
                        text(scene.follow(today), 13f, kit.muted, top = 4, lines = 2, cap = 15f)
                } else if (kit.short || kit.large) entry(scene.left.first(), true)
                else scene.items.take(3).forEach { entry(it, scene.items.size == 1) }
                gap()
            }
            is WidgetScene.Race -> {
                date(scene.dateText)
                gap()
                text(
                    countText(scene.days(today)),
                    if (kit.short) 26f else 32f,
                    kit.main(WidgetSport.RACE),
                    Face.TIGHT,
                    cap = 36f,
                )
                text(scene.name, 15f, kit.ink, Face.MEDIUM, 4, cap = 17f)
            }
            is WidgetScene.Week -> {
                date("This week")
                gap()
                text(
                    "${scene.done} ${scene.unit}",
                    30f,
                    kit.main(scene.sport),
                    Face.TIGHT,
                    cap = 34f,
                )
                text(
                    scene.target.ifEmpty { scene.sessions },
                    13f,
                    kit.ink,
                    Face.MEDIUM,
                    cap = 15f,
                )
                space(8)
                bar(scene.value, scene.of, kit.main(scene.sport), kit.soft(scene.sport))
            }
            is WidgetScene.Climb -> {
                date(scene.lastText())
                gap()
                text(
                    climbFigure(
                        scene,
                        if (scene.sends == 1) "1 send" else "${scene.sends} sends",
                    ),
                    28f,
                    kit.main(WidgetSport.CLIMB),
                    Face.TIGHT,
                    2,
                    cap = 32f,
                )
                if (kit.detail) text(scene.detail, 12f, kit.muted, lines = 2)
            }
            is WidgetScene.Plan -> {
                planHead(scene)
                gap()
                strip(scene.cells)
                gap()
                if (kit.tall) {
                    line(kit.line)
                    space(6)
                    scene.ahead(today).take(planRows()).forEach { entry(it, false, true) }
                }
            }
        }
    }
}
