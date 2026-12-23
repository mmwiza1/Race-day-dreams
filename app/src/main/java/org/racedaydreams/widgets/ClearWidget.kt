package org.racedaydreams.widgets

import android.view.Gravity
import android.widget.RemoteViews
import org.racedaydreams.R
import org.racedaydreams.coach.widgets.*

/** Information first: a quiet surface, one message, colour only where it means something. */
internal object ClearWidget : WidgetDesign {
    override fun draw(kit: WidgetKit, scene: WidgetScene): RemoteViews =
        kit.tile(
            R.layout.widget_tile_fill,
            kit.surface,
            kit.inset(if (kit.short) 10 else 14),
        ) {
            when (scene) {
                is WidgetScene.Day -> day(scene)
                is WidgetScene.Race -> race(scene)
                is WidgetScene.Week -> week(scene)
                is WidgetScene.Plan -> plan(scene)
                is WidgetScene.Climb -> climb(scene)
            }
        }

    private fun WidgetBox.chip(size: Icon, image: Int, sport: WidgetSport, pad: Int) =
        icon(size, image, kit.main(sport), Behind.FILLED, kit.soft(sport), pad)

    private fun WidgetBox.tick(size: Icon, item: WidgetItem, pad: Int) =
        icon(size, item.mark.icon, kit.surface, Behind.FILLED, kit.main(item.sport), pad)

    private fun WidgetBox.head(sport: WidgetSport, label: String) {
        if (!kit.header) return
        box(R.layout.widget_row, gravity = MIDDLE) {
            chip(
                if (kit.short) Icon.SMALL else Icon.LARGE,
                sport.icon,
                sport,
                if (kit.short) 4 else 6,
            )
            text(
                label,
                12f,
                kit.muted,
                Face.MEDIUM,
                layout = R.layout.widget_text_w,
                start = 8,
                cap = 15f,
            )
            if (kit.corner) box(R.layout.widget_row_c, listOf(28, 0, 0, 0))
        }
    }

    private fun WidgetBox.hero(item: WidgetItem, label: String) {
        val gym = item.sport == WidgetSport.GYM
        head(item.sport, label)
        gap()
        text(
            item.title,
            if (gym) 18f else 15f,
            kit.ink,
            Face.MEDIUM,
            4,
            cap = if (kit.short) 16f else 20f,
        )
        text(
            item.figure,
            if (gym) 18f else if (kit.short) 26f else 32f,
            kit.main(item.sport),
            Face.TIGHT,
            top = 2,
            cap = if (gym) 21f else 36f,
        )
        if (kit.detail)
            text(
                if (gym) item.context.ifEmpty { item.detail } else item.detail,
                12f,
                kit.muted,
                top = 3,
                lines = 2,
            )
    }

    private fun WidgetBox.line(item: WidgetItem, day: Boolean = false) =
        box(
            R.layout.widget_row,
            listOf(0, if (kit.short) 2 else if (day) 4 else 6),
            MIDDLE,
        ) {
            val done = item.mark.finished
            val size = if (kit.short || day) Icon.MEDIUM else Icon.LARGE
            if (done) tick(size, item, 6) else chip(size, item.sport.icon, item.sport, 5)
            text(
                (if (day) "${dayName(item)} · " else "") + item.title,
                if (day) 14f else 16f,
                if (done) kit.muted else kit.ink,
                Face.MEDIUM,
                2,
                R.layout.widget_text_w,
                start = 10,
                cap = 18f,
            )
            text(
                item.said(),
                if (day) 14f else 17f,
                if (done) kit.muted else kit.main(item.sport),
                Face.TIGHT,
                layout = R.layout.widget_text_c,
                start = 8,
                cap = 19f,
            )
        }

    private fun WidgetBox.day(scene: WidgetScene.Day) {
        val today = kit.look.today
        val lead = scene.left.firstOrNull()
        when {
            lead == null -> {
                if (kit.header)
                    box(R.layout.widget_row, gravity = MIDDLE) {
                        chip(Icon.LARGE, scene.icon, WidgetSport.IDLE, 6)
                    }
                gap()
                text(
                    scene.headline,
                    if (kit.short) 18f else 22f,
                    kit.ink,
                    Face.MEDIUM,
                    2,
                    cap = 25f,
                )
                if (kit.also)
                    text(scene.follow(today), 13f, kit.muted, top = 4, lines = 2, cap = 16f)
            }
            kit.wide && scene.items.size > 1 -> {
                if (scene.items.size < 3 && kit.header)
                    text(
                        if (scene.left.size == scene.items.size) "Today"
                        else "Today · ${scene.left.size} left",
                        12f,
                        kit.muted,
                        Face.MEDIUM,
                        cap = 15f,
                    )
                gap()
                scene.items.take(3).forEach { line(it) }
                gap()
            }
            kit.wide -> {
                val gym = lead.sport == WidgetSport.GYM
                head(lead.sport, "${lead.sport.label} · ${lead.day(today)}")
                gap()
                text(lead.title, 20f, kit.ink, Face.MEDIUM, 3, cap = 23f)
                text(
                    lead.figure,
                    if (gym) 24f else 38f,
                    kit.main(lead.sport),
                    Face.TIGHT,
                    top = 1,
                    cap = if (gym) 27f else 42f,
                )
                if (kit.detail)
                    text(
                        joined(lead.context, lead.detail),
                        13f,
                        kit.muted,
                        top = 4,
                        lines = 2,
                        cap = 16f,
                    )
            }
            else -> {
                hero(
                    lead,
                    when {
                        lead.mark == WidgetMark.EASED -> "Eased today"
                        kit.corner -> lead.sport.short
                        else -> "${lead.sport.label} · ${lead.day(today)}"
                    },
                )
                val rest = scene.items - lead
                if (rest.isNotEmpty() && kit.also)
                    box(R.layout.widget_row, listOf(0, 8, 0, 0), MIDDLE) {
                        rest.take(4).forEach {
                            if (it.mark.finished) tick(Icon.TINY, it, 4)
                            else chip(Icon.TINY, it.sport.icon, it.sport, 3)
                        }
                        text(
                            if (rest.size == 1)
                                rest[0].sport.label +
                                    if (rest[0].mark.finished) " ${rest[0].mark.label.lowercase()}"
                                    else " too"
                            else "${rest.size} more today",
                            12f,
                            kit.muted,
                            start = 6,
                        )
                    }
            }
        }
    }

    private fun WidgetBox.race(scene: WidgetScene.Race) {
        val days = scene.days(kit.look.today)
        val colour = kit.main(WidgetSport.RACE)
        if (kit.wide && days > 0)
            box(R.layout.widget_row_fill, gravity = MIDDLE) {
                box(R.layout.widget_col_c) {
                    text(
                        "$days",
                        52f,
                        colour,
                        Face.TIGHT,
                        layout = R.layout.widget_text_c,
                        cap = 60f,
                    )
                    text(
                        if (days == 1L) "day to go" else "days to go",
                        13f,
                        kit.muted,
                        Face.MEDIUM,
                        layout = R.layout.widget_text_c,
                        cap = 15f,
                    )
                }
                box(R.layout.widget_col_wc, listOf(18, 0, 0, 0)) {
                    text(scene.name, 18f, kit.ink, Face.MEDIUM, 3, cap = 21f)
                    text(
                        "${scene.distance} · ${scene.dateText}",
                        13f,
                        kit.muted,
                        top = 4,
                        lines = 2,
                        cap = 16f,
                    )
                    if (kit.detail) text(scene.week(kit.look.today), 13f, kit.muted, top = 2)
                }
            }
        else {
            head(WidgetSport.RACE, scene.dateText)
            gap()
            text(
                countText(days),
                if (kit.short) 26f else 34f,
                colour,
                Face.TIGHT,
                cap = 38f,
            )
            text(scene.name, 15f, kit.ink, Face.MEDIUM, 4, top = 2, cap = 18f)
        }
    }

    private fun WidgetBox.week(scene: WidgetScene.Week) {
        val colour = kit.main(scene.sport)
        head(scene.sport, if (kit.wide) scene.name else "This week")
        gap()
        if (kit.wide)
            box(R.layout.widget_row, gravity = Gravity.BOTTOM) {
                text(
                    scene.done,
                    40f,
                    colour,
                    Face.TIGHT,
                    layout = R.layout.widget_text_c,
                    cap = 46f,
                )
                text(
                    "${scene.unit} ${scene.target}".trim(),
                    14f,
                    kit.ink,
                    Face.MEDIUM,
                    layout = R.layout.widget_text_w,
                    start = 6,
                    cap = 17f,
                )
            }
        else {
            text("${scene.done} ${scene.unit}", 30f, colour, Face.TIGHT, cap = 34f)
            text(scene.target, 13f, kit.ink, Face.MEDIUM, cap = 16f)
        }
        space(8)
        bar(scene.value, scene.of, colour, kit.soft(scene.sport))
        if (kit.wide && kit.detail)
            box(R.layout.widget_row, listOf(0, 8, 0, 0)) {
                text(
                    if (scene.sport == WidgetSport.GYM || scene.of == 0.0) scene.sessions
                    else "${scene.sessions} done",
                    13f,
                    kit.muted,
                    layout = R.layout.widget_text_w,
                )
                text(scene.next, 13f, kit.muted, layout = R.layout.widget_text_c)
            }
        else if (kit.detail) text(scene.sessions, 12f, kit.muted, top = 6)
    }

    private fun WidgetBox.plan(scene: WidgetScene.Plan) {
        planHead(scene)
        gap()
        strip(scene.cells)
        gap()
        if (kit.tall) {
            line(kit.line)
            space(6)
            scene.ahead(kit.look.today).take(planRows()).forEach { line(it, true) }
        }
    }

    private fun WidgetBox.climb(scene: WidgetScene.Climb) {
        head(
            WidgetSport.CLIMB,
            if (kit.wide) "Bouldering · ${scene.lastText()}" else scene.lastText(),
        )
        gap()
        val sends = if (scene.sends == 1) "1 send" else "${scene.sends} sends"
        val colour = kit.main(WidgetSport.CLIMB)
        if (kit.wide)
            box(R.layout.widget_row, gravity = MIDDLE) {
                box(R.layout.widget_col_wc) {
                    if (scene.last.isNotEmpty()) text(sends, 28f, colour, Face.TIGHT, cap = 32f)
                    if (kit.detail) text(scene.detail, 12f, kit.muted, top = 2)
                    if (scene.next.isNotEmpty())
                        text("Next: ${scene.next}", 13f, kit.ink, Face.MEDIUM, top = 6, cap = 16f)
                }
                if (scene.projects.isNotEmpty())
                    box(R.layout.widget_col_wc) {
                        scene.projects.forEach {
                            text(it.name, 14f, kit.ink, Face.MEDIUM, cap = 17f)
                            text(it.attempts, 12f, kit.muted, cap = 15f)
                            space(6)
                        }
                    }
            }
        else {
            text(climbFigure(scene, sends), 28f, colour, Face.TIGHT, 2, cap = 32f)
            if (kit.detail) text(scene.detail, 12f, kit.muted, top = 2, lines = 2)
        }
        gap()
    }
}

/** The week's dates and what is left. */
internal fun WidgetBox.planHead(scene: WidgetScene.Plan) =
    box(R.layout.widget_row, gravity = MIDDLE) {
        text(
            scene.title,
            14f,
            kit.ink,
            Face.MEDIUM,
            layout = R.layout.widget_text_w,
            cap = 17f,
        )
        text(
            scene.summary(kit.look.today),
            12f,
            kit.muted,
            layout = R.layout.widget_text_c,
            cap = 15f,
        )
    }

internal fun WidgetBox.planRows() = if (kit.detail) 5 else if (kit.also) 4 else 3

/** "Fri" within a week, where the date is already in the strip above. */
internal fun WidgetBox.dayName(item: WidgetItem): String =
    if (item.date == kit.look.today) "Today" else item.dateText.substringBefore(' ')

internal fun countText(days: Long) =
    when (days) {
        0L -> "Race day"
        1L -> "1 day"
        else -> "$days days"
    }

/** Before the first recorded climb the page leads with the plan or project instead. */
internal fun climbFigure(scene: WidgetScene.Climb, sends: String) =
    when {
        scene.last.isNotEmpty() -> sends
        scene.next.isNotEmpty() -> "Next: ${scene.next}"
        else -> scene.projects.first().name
    }
