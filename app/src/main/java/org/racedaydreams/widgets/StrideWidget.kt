package org.racedaydreams.widgets

import android.view.Gravity
import android.widget.RemoteViews
import org.racedaydreams.R
import org.racedaydreams.coach.widgets.*

/** The standard style: the whole tile is the sport's colour and the number is the picture. */
internal object StrideWidget : WidgetDesign {
    override fun draw(kit: WidgetKit, scene: WidgetScene): RemoteViews {
        if (scene is WidgetScene.Day && separate(kit, scene)) return split(kit, scene)
        if (scene is WidgetScene.Plan) return plan(kit, scene)
        return full(
            kit,
            R.layout.widget_tile_fill,
            scene.sport,
            kit.inset(if (kit.short) 11 else 15),
        ) {
            when (scene) {
                is WidgetScene.Day -> single(scene)
                is WidgetScene.Race -> race(scene)
                is WidgetScene.Week -> week(scene)
                is WidgetScene.Plan -> Unit
                is WidgetScene.Climb -> climb(scene)
            }
        }
    }

    /** Several sessions side by side, each opening its own. */
    override fun separate(kit: WidgetKit, scene: WidgetScene) =
        scene is WidgetScene.Day &&
            kit.wide &&
            scene.items.size > 1 &&
            scene.left.isNotEmpty()

    private fun full(
        kit: WidgetKit,
        layout: Int,
        sport: WidgetSport,
        pad: List<Int>,
        gravity: Int = 0,
        body: WidgetBox.() -> Unit,
    ) = kit.tile(layout, kit.full(sport), pad, gravity, kit.shade(sport), body)

    /** One block a session, edge to edge. A finished one goes pale and says Done. */
    private fun split(kit: WidgetKit, scene: WidgetScene.Day) =
        kit.box(R.layout.widget_row_fill) {
            scene.items.take(3).forEach { item ->
                val pad = listOf(12, if (kit.short) 9 else 14)
                val tiny = scene.items.size > 2
                val layout = R.layout.widget_tile_w
                val block =
                    if (item.mark.finished)
                        kit.tile(layout, kit.done(item.sport), pad) { tile(item, tiny = tiny) }
                    else full(kit, layout, item.sport, pad) { tile(item, tiny = tiny) }
                add(kit.link(block, R.id.widget_tile, item, item.spoken(kit.look.today)))
            }
        }

    private fun WidgetBox.head(icon: Int, label: String, on: Ink = kit.white, more: Int = 0) {
        if (!kit.header) return
        box(R.layout.widget_row, gravity = MIDDLE) {
            icon(Icon.TINY, icon, on)
            // The arrows take room, so other sessions move into the heading instead of vanishing.
            text(
                if (more > 0) "${label.substringBefore(" ·")} +$more" else label,
                12f,
                on,
                Face.MEDIUM,
                layout = R.layout.widget_text_w,
                start = 6,
                cap = 14f,
            )
            if (kit.corner) box(R.layout.widget_row_c, listOf(28, 0, 0, 0))
        }
    }

    private fun WidgetBox.tile(
        item: WidgetItem,
        narrow: Boolean = true,
        tiny: Boolean = false,
        more: Int = 0,
    ) {
        val done = item.mark.finished
        val on = if (done) kit.on(item.sport) else kit.white
        val dim = if (done) kit.on(item.sport) else kit.dim
        head(
            if (done) item.mark.icon else item.sport.icon,
            when {
                item.mark != WidgetMark.PLANNED -> item.mark.label
                narrow -> item.sport.short
                else -> "${item.sport.label} · ${item.day(kit.look.today)}"
            },
            on,
            more,
        )
        gap()
        val words =
            item.sport == WidgetSport.GYM ||
                item.sport == WidgetSport.RACE ||
                item.figure.isEmpty()
        if (words) {
            val climb = item.sport == WidgetSport.CLIMB && item.detail.isNotEmpty()
            text(
                if (climb) item.detail else item.title,
                if (tiny) 15f else 19f,
                on,
                Face.BOLD,
                5,
                cap = if (tiny) 16f else 21f,
            )
            text(
                item.figure,
                if (tiny) 15f else 19f,
                dim,
                Face.TIGHT,
                top = 4,
                cap = if (tiny) 16f else 22f,
            )
        } else {
            val long = item.figure.length > 6
            val small = tiny || kit.rail && long && kit.wide && narrow
            text(item.title, if (tiny) 14f else 16f, on, Face.MEDIUM, cap = 18f)
            text(
                item.figure,
                if (small) 26f else if (long) 30f else 42f,
                on,
                Face.TIGHT,
                top = 1,
                cap = if (small) 26f else if (long) 32f else 48f,
            )
        }
        if (kit.detail && !tiny && !done && (!words || item.sport != WidgetSport.CLIMB))
            text(
                if (item.sport == WidgetSport.GYM) item.context else item.detail,
                12f,
                dim,
                top = 4,
                lines = 2,
            )
    }

    private fun WidgetBox.single(scene: WidgetScene.Day) {
        val today = kit.look.today
        val lead = scene.left.firstOrNull()
        if (lead == null) {
            head(
                scene.icon,
                if (scene.message.isEmpty() || kit.corner) "Today" else "Race Day Dreams",
            )
            gap()
            text(
                scene.headline.removeSuffix(" today"),
                if (kit.short) 20f else 26f,
                kit.white,
                Face.BOLD,
                2,
                cap = 30f,
            )
            if (kit.also) text(scene.follow(today), 13f, kit.dim, top = 4, lines = 2, cap = 16f)
        } else if (kit.wide) {
            head(lead.sport.icon, "${lead.sport.label} · ${lead.day(today)}")
            gap()
            if (lead.sport == WidgetSport.GYM || lead.sport == WidgetSport.RACE) {
                text(lead.title, 24f, kit.white, Face.BOLD, 2, cap = 27f)
                text(lead.figure, 22f, kit.dim, Face.TIGHT, top = 4, cap = 25f)
            } else {
                text(lead.title, 17f, kit.white, Face.MEDIUM, cap = 20f)
                text(
                    lead.figure,
                    if (kit.short) 38f else 50f,
                    kit.white,
                    Face.TIGHT,
                    cap = if (kit.short) 38f else 56f,
                )
            }
            if (kit.detail) text(joined(lead.context, lead.detail), 13f, kit.dim, top = 4)
        } else {
            val rest = scene.items - lead
            tile(
                lead,
                narrow = kit.corner,
                more = if ((kit.corner || kit.rail) && !kit.also) scene.left.size - 1 else 0,
            )
            if (rest.isNotEmpty() && kit.also)
                text(
                    if (rest.size > 1) "+ ${rest.size} more"
                    else if (rest[0].mark == WidgetMark.DONE) "${rest[0].sport.label} done ✓"
                    else if (rest[0].mark == WidgetMark.PARTLY)
                        "${rest[0].sport.label} partly done"
                    else "+ ${rest[0].sport.label}",
                    12f,
                    kit.white,
                    Face.MEDIUM,
                    top = 6,
                )
        }
    }

    private fun WidgetBox.race(scene: WidgetScene.Race) {
        val days = scene.days(kit.look.today)
        head(
            R.drawable.widget_ic_flag,
            if (kit.wide) "${scene.distance} · ${scene.dateText}" else scene.dateText,
        )
        gap()
        if (days == 0L) {
            text(
                "Race day",
                if (kit.short) 28f else 38f,
                kit.white,
                Face.TIGHT,
                cap = if (kit.short) 28f else 42f,
            )
            text(scene.name, if (kit.wide) 19f else 15f, kit.white, Face.BOLD, 4, cap = 21f)
        } else if (kit.wide)
            box(R.layout.widget_row, gravity = MIDDLE) {
                text(
                    "$days",
                    68f,
                    kit.white,
                    Face.TIGHT,
                    layout = R.layout.widget_text_c,
                    cap = 74f,
                )
                box(R.layout.widget_col_wc, listOf(12, 0, 0, 0)) {
                    text(if (days == 1L) "day to" else "days to", 14f, kit.dim, cap = 16f)
                    text(scene.name, 19f, kit.white, Face.BOLD, 3, cap = 21f)
                }
            }
        else {
            box(R.layout.widget_row, gravity = Gravity.BOTTOM) {
                text(
                    "$days",
                    if (kit.short) 36f else 54f,
                    kit.white,
                    Face.TIGHT,
                    layout = R.layout.widget_text_c,
                    cap = 60f,
                )
                text(
                    if (days == 1L) "day" else "days",
                    15f,
                    kit.dim,
                    Face.MEDIUM,
                    layout = R.layout.widget_text_w,
                    start = 6,
                    cap = 17f,
                )
            }
            text(scene.name, 15f, kit.white, Face.BOLD, 4, cap = 17f)
        }
    }

    private fun WidgetBox.week(scene: WidgetScene.Week) {
        head(scene.sport.icon, if (kit.wide) scene.name else "This week")
        gap()
        box(R.layout.widget_row, gravity = Gravity.BOTTOM) {
            text(
                scene.done,
                if (kit.short) 34f else if (kit.wide) 54f else 44f,
                kit.white,
                Face.TIGHT,
                layout = R.layout.widget_text_c,
                cap = if (kit.short) 34f else if (kit.wide) 58f else 48f,
            )
            text(
                if (kit.wide) "${scene.unit} ${scene.target}".trim()
                else if (kit.detail) scene.unit else scene.brief,
                15f,
                kit.white,
                Face.MEDIUM,
                layout = R.layout.widget_text_w,
                start = 6,
                cap = 18f,
            )
        }
        space(6)
        bar(scene.value, scene.of, kit.white, null)
        if (kit.detail)
            text(
                if (kit.wide) joined(scene.sessions, scene.next)
                else scene.target.ifEmpty { scene.sessions },
                13f,
                kit.dim,
                top = 8,
            )
    }

    private fun plan(kit: WidgetKit, scene: WidgetScene.Plan) =
        kit.tile(R.layout.widget_tile_fill, kit.surface) {
            box(
                if (kit.tall) R.layout.widget_col else R.layout.widget_col_fill,
                listOf(if (kit.short) 10 else 14),
            ) {
                box(R.layout.widget_row, gravity = MIDDLE) {
                    text(
                        scene.title,
                        16f,
                        kit.ink,
                        Face.BOLD,
                        layout = R.layout.widget_text_w,
                        cap = 18f,
                    )
                    if (kit.header)
                        text(
                            scene.summary(kit.look.today),
                            12f,
                            kit.muted,
                            layout = R.layout.widget_text_c,
                            cap = 15f,
                        )
                }
                if (kit.tall) space(8) else gap()
                strip(scene.cells)
                if (!kit.tall) gap()
            }
            if (kit.tall)
                scene.ahead(kit.look.today).take(planRows()).forEach { item ->
                    val done = item.mark.finished
                    val on = if (done) kit.on(item.sport) else kit.white
                    val body: WidgetBox.() -> Unit = {
                        icon(Icon.SMALL, if (done) item.mark.icon else item.sport.icon, on)
                        text(
                            "${dayName(item)} · ${item.title}",
                            15f,
                            on,
                            Face.BOLD,
                            2,
                            R.layout.widget_text_w,
                            start = 10,
                            cap = 17f,
                        )
                        text(
                            item.said(),
                            17f,
                            on,
                            Face.TIGHT,
                            layout = R.layout.widget_text_c,
                            start = 8,
                            cap = 19f,
                        )
                    }
                    val layout = R.layout.widget_tile_row
                    val pad = listOf(15, 0)
                    add(
                        if (done) kit.tile(layout, kit.done(item.sport), pad, MIDDLE, body = body)
                        else full(kit, layout, item.sport, pad, MIDDLE, body)
                    )
                }
        }

    private fun WidgetBox.climb(scene: WidgetScene.Climb) {
        head(
            R.drawable.widget_ic_climb,
            when {
                scene.last.isEmpty() -> "Bouldering"
                kit.wide -> "Last climb · ${scene.last}"
                else -> "Last climb"
            },
        )
        gap()
        box(R.layout.widget_row, gravity = Gravity.BOTTOM) {
            box(R.layout.widget_col_wc, if (kit.rail) listOf(0, 0, 10, 0) else emptyList()) {
                if (scene.last.isEmpty())
                    text(climbFigure(scene, ""), 20f, kit.white, Face.BOLD, 3, cap = 24f)
                else
                    box(R.layout.widget_row, gravity = Gravity.BOTTOM) {
                        text(
                            "${scene.sends}",
                            if (kit.short) 38f else 54f,
                            kit.white,
                            Face.TIGHT,
                            layout = R.layout.widget_text_c,
                            cap = if (kit.short) 38f else 58f,
                        )
                        text(
                            if (scene.sends == 1) "send" else "sends",
                            16f,
                            kit.dim,
                            Face.MEDIUM,
                            layout = R.layout.widget_text_w,
                            start = 6,
                            cap = 18f,
                        )
                    }
                if (kit.detail) text(scene.detail, 13f, kit.dim, top = 2, lines = 2)
            }
            if (
                kit.wide &&
                    kit.also &&
                    (scene.projects.isNotEmpty() ||
                        scene.next.isNotEmpty() && scene.last.isNotEmpty())
            )
                box(R.layout.widget_col_wc) {
                    scene.projects.take(if (kit.short) 1 else 2).forEach {
                        text(it.name, 15f, kit.white, Face.BOLD, cap = 17f)
                        text(it.attempts, 13f, kit.dim, cap = 15f)
                        space(6)
                    }
                    if (scene.next.isNotEmpty() && scene.last.isNotEmpty())
                        text("Next: ${scene.next}", 13f, kit.white, Face.MEDIUM, cap = 15f)
                }
        }
    }
}
