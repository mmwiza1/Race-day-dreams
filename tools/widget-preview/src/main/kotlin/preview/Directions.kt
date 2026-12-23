package preview

import android.view.Gravity
import android.widget.RemoteViews

private const val MID = Gravity.CENTER_VERTICAL
private val MARK = mapOf(Mark.DONE to R.drawable.ic_tick, Mark.PARTLY to R.drawable.ic_half, Mark.EASED to R.drawable.ic_down)
internal fun Item.state() = when (mark) { Mark.DONE -> "Done"; Mark.PARTLY -> "Partly done"; Mark.EASED -> "Eased"; Mark.PLANNED -> "" }
internal val Day.left get() = items.filter { it.mark != Mark.DONE && it.mark != Mark.PARTLY }
private val Week.name get() = if (d == D.RUN) "Running this week" else "Strength this week"

interface Direction {
    val id: String
    fun draw(k: Kit, s: Scene): RemoteViews
}

/** Shared week strip: a letter, the date and one mark per discipline. Filled is done, outlined is planned. */
fun Box.strip(cells: List<Cell>, on: Int, muted: Int, today: Int, withDate: Boolean) {
    val k = kit
    box(R.layout.row) {
        cells.forEach { c ->
            box(R.layout.col_wc, if (c.today) today else 0, listOf(0, if (k.short) 1 else 5), Gravity.CENTER_HORIZONTAL) {
                text(c.letter, 11f, if (c.today) on else muted, Face.MEDIUM, cap = 13f, centre = true)
                if (withDate) text("${c.date}", 15f, on, Face.MEDIUM, cap = 17f, centre = true, top = 2)
                space(3)
                val size = if (k.short || c.marks.size > 1) R.layout.icon_16 else R.layout.icon_20
                if (c.marks.isEmpty()) icon(R.layout.icon_20, R.drawable.ic_rest, muted, pad = 5)
                c.marks.forEach { (d, m) ->
                    if (m == Mark.DONE) icon(size, R.drawable.ic_tick, R.color.surface, d.dot, 4)
                    else icon(size, d.icon, d.c, d.ring, 4)
                }
            }
        }
    }
}

/** 1. Information first: a quiet surface, one message, colour only where it means something. */
object Clear : Direction {
    override val id = "1-clear"

    override fun draw(k: Kit, s: Scene): RemoteViews = k.box(R.layout.col_fill, R.drawable.bg_surface, k.inset(if (k.short) 10 else 14)) {
        when (s) {
            is Day -> day(s)
            is Race -> race(s)
            is Week -> week(s)
            is Month -> plan(s)
            is Climb -> climb(s)
        }
    }

    private fun Box.head(d: D, label: String) = if (!kit.header) Unit else box(R.layout.row, gravity = MID) {
        icon(if (kit.short) R.layout.icon_20 else R.layout.icon_28, d.icon, d.c, d.chip, if (kit.short) 4 else 6)
        text(label, 12f, R.color.muted, Face.MEDIUM, layout = R.layout.text_w, start = 8, cap = 15f)
        if (kit.corner) box(R.layout.row_c, pad = listOf(28, 0, 0, 0))
    }

    private fun Box.hero(i: Item, label: String) {
        val gym = i.d == D.GYM
        head(i.d, label)
        gap()
        text(i.title, if (gym) 18f else 15f, R.color.ink, Face.MEDIUM, 4, cap = if (kit.short) 16f else 20f)
        text(i.figure, if (gym) 18f else if (kit.short) 26f else 32f, i.d.c, Face.TIGHT, top = 2, cap = if (gym) 21f else 36f)
        if (kit.detail) text(if (gym) i.context.ifEmpty { i.detail } else i.detail, 12f, R.color.muted, top = 3, lines = 2)
    }

    private fun Box.line(i: Item, day: Boolean = false) = box(R.layout.row, pad = listOf(0, if (kit.short) 2 else if (day) 4 else 6), gravity = MID) {
        val done = i.mark == Mark.DONE
        val size = if (kit.short || day) R.layout.icon_24 else R.layout.icon_28
        if (done) icon(size, R.drawable.ic_tick, R.color.surface, i.d.dot, 6) else icon(size, i.d.icon, i.d.c, i.d.chip, 5)
        text((if (day) "${i.day} · " else "") + i.title, if (day) 14f else 16f, if (done) R.color.muted else R.color.ink, Face.MEDIUM, 2, R.layout.text_w, start = 10, cap = 18f)
        val said = if (done) "Done" else listOf(i.state(), i.figure.ifEmpty { if (i.d == D.CLIMB) "Planned" else i.detail }).filter { it.isNotEmpty() }.joinToString(" · ")
        text(said, if (day) 14f else 17f, if (done) R.color.muted else i.d.c, Face.TIGHT, layout = R.layout.text_c, start = 8, cap = 19f)
    }

    private fun Box.day(s: Day) {
        val lead = s.left.firstOrNull()
        when {
            s.message.isNotEmpty() || s.items.isEmpty() || lead == null -> {
                val title = s.message.ifEmpty { if (s.rest) "Rest day" else "All done today" }
                if (kit.header) box(R.layout.row, gravity = MID) { icon(R.layout.icon_28, if (lead == null && !s.rest && s.message.isEmpty()) R.drawable.ic_tick else if (s.message.isNotEmpty()) R.drawable.ic_flag else R.drawable.ic_rest, D.IDLE.c, D.IDLE.chip, 6) }
                gap()
                text(title, if (kit.short) 18f else 22f, R.color.ink, Face.MEDIUM, 2, cap = 25f)
                val after = s.next?.let { "${it.day}: ${it.title.lowercase()}, ${it.figure}" } ?: s.hint
                if (kit.also) text(after, 13f, R.color.muted, top = 4, lines = 2, cap = 16f)
            }
            kit.wide && s.items.size > 1 -> {
                if (s.items.size < 3 && kit.header) text(if (s.left.size == s.items.size) "Today" else "Today · ${s.left.size} left", 12f, R.color.muted, Face.MEDIUM, cap = 15f)
                gap()
                s.items.take(3).forEach { line(it) }
                gap()
            }
            kit.wide -> {
                head(lead.d, "${lead.d.label} · ${lead.day}")
                gap()
                text(lead.title, 20f, R.color.ink, Face.MEDIUM, 3, cap = 23f)
                text(lead.figure, if (lead.d == D.GYM) 24f else 38f, lead.d.c, Face.TIGHT, top = 1, cap = if (lead.d == D.GYM) 27f else 42f)
                if (kit.detail) text(listOf(lead.context, lead.detail).filter { it.isNotEmpty() }.joinToString(" · "), 13f, R.color.muted, top = 4, lines = 2, cap = 16f)
            }
            else -> {
                hero(lead, if (lead.mark == Mark.EASED) "Eased today" else if (kit.corner) lead.d.label.replace("Bouldering", "Climb") else "${lead.d.label} · ${lead.day}")
                val rest = s.items - lead
                if (rest.isNotEmpty() && kit.also) box(R.layout.row, pad = listOf(0, 8, 0, 0), gravity = MID) {
                    rest.forEach { if (it.mark == Mark.DONE) icon(R.layout.icon_16, R.drawable.ic_tick, R.color.surface, it.d.dot, 4) else icon(R.layout.icon_16, it.d.icon, it.d.c, it.d.chip, 3) }
                    text(if (rest.size == 1) "${rest[0].d.label}${if (rest[0].mark == Mark.DONE) " done" else " too"}" else "${rest.size} more today", 12f, R.color.muted, start = 6)
                }
            }
        }
    }

    private fun Box.race(s: Race) {
        if (kit.wide) box(R.layout.row_h, gravity = MID) {
            box(R.layout.col_c) {
                text("${s.days}", 52f, R.color.run, Face.TIGHT, layout = R.layout.text_c, cap = 60f)
                text("days to go", 13f, R.color.muted, Face.MEDIUM, layout = R.layout.text_c, cap = 15f)
            }
            box(R.layout.col_wc, pad = listOf(18, 0, 0, 0)) {
                text(s.name, 18f, R.color.ink, Face.MEDIUM, 3, cap = 21f)
                text("${s.distance} · ${s.date}", 13f, R.color.muted, top = 4, lines = 2, cap = 16f)
                if (kit.detail) text(s.context, 13f, R.color.muted, top = 2)
            }
        } else {
            head(D.RACE, s.date)
            gap()
            text("${s.days} days", if (kit.short) 26f else 34f, R.color.run, Face.TIGHT, cap = 38f)
            text(s.name, 15f, R.color.ink, Face.MEDIUM, 4, top = 2, cap = 18f)
        }
    }

    private fun Box.week(s: Week) {
        head(s.d, if (kit.wide) s.name else "This week")
        gap()
        if (kit.wide) box(R.layout.row, gravity = Gravity.BOTTOM) {
            text(s.done, 40f, s.d.c, Face.TIGHT, layout = R.layout.text_c, cap = 46f)
            text("${s.unit} ${s.target}", 14f, R.color.ink, Face.MEDIUM, layout = R.layout.text_w, start = 6, cap = 17f)
        } else {
            text("${s.done} ${s.unit}", 30f, s.d.c, Face.TIGHT, cap = 34f)
            text(s.target, 13f, R.color.ink, Face.MEDIUM, cap = 16f)
        }
        space(8); bar(s.d.bar, s.value, s.of)
        if (kit.wide && kit.detail) box(R.layout.row, pad = listOf(0, 8, 0, 0)) {
            text(s.sessions.let { if (s.d == D.GYM) it else "$it done" }, 13f, R.color.muted, layout = R.layout.text_w)
            text(s.left, 13f, R.color.muted, layout = R.layout.text_c)
        } else if (kit.detail) text(s.sessions, 12f, R.color.muted, top = 6)
    }

    private fun Box.plan(s: Month) {
        box(R.layout.row, gravity = MID) {
            text(s.title, 14f, R.color.ink, Face.MEDIUM, layout = R.layout.text_w, cap = 17f)
            text(s.summary, 12f, R.color.muted, layout = R.layout.text_c, cap = 15f)
        }
        gap()
        strip(s.cells, R.color.ink, R.color.muted, R.drawable.bg_today, kit.detail)
        gap()
        if (kit.tall) { box(R.layout.hline); space(6); s.items.take(if (kit.detail) 5 else if (kit.also) 4 else 3).forEach { line(it, true) } }
    }

    private fun Box.climb(s: Climb) {
        head(D.CLIMB, if (kit.wide) "Bouldering · ${s.last}" else s.last)
        gap()
        if (kit.wide) box(R.layout.row, gravity = MID) {
            box(R.layout.col_wc) {
                text("${s.sends} sends", 28f, R.color.climb, Face.TIGHT, cap = 32f)
                if (kit.detail) text(s.detail, 12f, R.color.muted, top = 2)
                text("Next: ${s.next}", 13f, R.color.ink, Face.MEDIUM, top = 6, cap = 16f)
            }
            box(R.layout.col_wc) { s.projects.forEach { (n, a) -> text(n, 14f, R.color.ink, Face.MEDIUM, cap = 17f); text(a, 12f, R.color.muted, cap = 15f); space(6) } }
        } else { text("${s.sends} sends", 28f, R.color.climb, Face.TIGHT, cap = 32f); if (kit.detail) text(s.detail, 12f, R.color.muted, top = 2, lines = 2) }
        gap()
    }
}

/** 2. Performance: the whole tile is the discipline's colour and the number is the picture. */
object Stride : Direction {
    override val id = "2-stride"
    private val W = R.color.on_full
    private val Q = R.color.on_full_dim

    override fun draw(k: Kit, s: Scene): RemoteViews {
        if (s is Day && k.wide && s.items.size > 1 && s.left.isNotEmpty()) return split(k, s)
        if (s is Month) return plan(k, s)
        val d = when (s) { is Day -> s.left.firstOrNull()?.d ?: D.IDLE; is Week -> s.d; is Climb -> D.CLIMB; is Month -> D.IDLE; is Race -> D.RACE }
        return k.box(R.layout.col_fill, d.full, k.inset(if (k.short) 11 else 15)) {
            when (s) {
                is Day -> single(s)
                is Race -> race(s)
                is Week -> week(s)
                is Month -> Unit
                is Climb -> climb(s)
            }
        }
    }

    private fun quiet(d: D) = when (d) { D.GYM -> R.drawable.done_gym; D.CLIMB -> R.drawable.done_climb; D.IDLE -> R.drawable.done_idle; else -> R.drawable.done_run }

    /** One block a session, edge to edge. A finished one goes pale and says Done. */
    private fun split(k: Kit, s: Day) =
        RemoteViews(k.context.packageName, R.layout.row_fill).apply {
            s.items.take(3).forEach { i ->
                addView(R.id.v, k.box(R.layout.col_w, if (i.mark == Mark.DONE) quiet(i.d) else i.d.full, listOf(12, if (k.short) 9 else 14)) { tile(i, tiny = s.items.size > 2) })
            }
        }

    private fun Box.head(icon: Int, label: String, on: Int = W, more: Int = 0) = if (!kit.header) Unit else box(R.layout.row, gravity = MID) {
        icon(R.layout.icon_16, icon, on)
        // The dynamic frame takes room, so the other sessions move into the heading instead of vanishing.
        text(if (more > 0) "${label.substringBefore(" ·")} +$more" else label, 12f, on, Face.MEDIUM, layout = R.layout.text_w, start = 6, cap = 14f)
        if (kit.corner) box(R.layout.row_c, pad = listOf(28, 0, 0, 0))
    }

    private fun Box.tile(i: Item, narrow: Boolean = true, tiny: Boolean = false, more: Int = 0) {
        val done = i.mark == Mark.DONE
        val on = if (done) i.d.ink else W
        val dim = if (done) i.d.ink else Q
        head(if (done) R.drawable.ic_tick else i.d.icon, if (i.mark != Mark.PLANNED) i.state() else if (narrow) i.d.label.replace("Bouldering", "Climb") else "${i.d.label} · ${i.day}", on, more)
        gap()
        if (i.d == D.GYM || i.figure.isEmpty()) {
            text(if (i.d == D.CLIMB) i.detail else i.title, if (tiny) 15f else 19f, on, Face.BOLD, 5, cap = if (tiny) 16f else 21f)
            text(i.figure, if (tiny) 15f else 19f, dim, Face.TIGHT, top = 4, cap = if (tiny) 16f else 22f)
        } else {
            val long = i.figure.length > 6
            text(i.title, if (tiny) 14f else 16f, on, Face.MEDIUM, cap = 18f)
            text(i.figure, if (tiny || kit.rail && long && kit.wide && narrow) 26f else if (long) 30f else 42f, on, Face.TIGHT, top = 1, cap = if (tiny || kit.rail && long && kit.wide && narrow) 26f else if (long) 32f else 48f)
        }
        if (kit.detail && !tiny && !done) text(if (i.d == D.GYM) i.context else i.detail, 12f, dim, top = 4, lines = 2)
    }

    private fun Box.single(s: Day) {
        val lead = s.left.firstOrNull()
        if (lead == null) {
            head(if (s.items.isNotEmpty()) R.drawable.ic_tick else if (s.message.isNotEmpty()) R.drawable.ic_flag else R.drawable.ic_rest, if (s.message.isEmpty() || kit.corner) "Today" else "Race Day Dreams")
            gap()
            text(s.message.ifEmpty { if (s.rest) "Rest day" else "All done" }, if (kit.short) 20f else 26f, W, Face.BOLD, 2, cap = 30f)
            val after = s.next?.let { "${it.day}: ${it.title.lowercase()}, ${it.figure}" } ?: s.hint
            if (kit.also) text(after, 13f, Q, top = 4, lines = 2, cap = 16f)
        } else if (kit.wide) {
            head(lead.d.icon, "${lead.d.label} · ${lead.day}")
            gap()
            if (lead.d == D.GYM) {
                text(lead.title, 24f, W, Face.BOLD, 2, cap = 27f)
                text(lead.figure, 22f, Q, Face.TIGHT, top = 4, cap = 25f)
            } else {
                text(lead.title, 17f, W, Face.MEDIUM, cap = 20f)
                text(lead.figure, if (kit.short) 38f else 50f, W, Face.TIGHT, cap = if (kit.short) 38f else 56f)
            }
            if (kit.detail) text(listOf(lead.context, lead.detail).filter { it.isNotEmpty() }.joinToString(" · "), 13f, Q, top = 4)
        } else {
            val rest = s.items - lead
            tile(lead, narrow = kit.corner, more = if ((kit.corner || kit.rail) && !kit.also) s.left.size - 1 else 0)
            if (rest.isNotEmpty() && kit.also) text(if (rest.size == 1) (if (rest[0].mark == Mark.DONE) "${rest[0].d.label} done ✓" else "+ ${rest[0].d.label}") else "+ ${rest.size} more", 12f, W, Face.MEDIUM, top = 6)
        }
    }

    private fun Box.race(s: Race) {
        head(R.drawable.ic_flag, if (kit.wide) "${s.distance} · ${s.date}" else s.date)
        gap()
        if (kit.wide) box(R.layout.row, gravity = MID) {
            text("${s.days}", 68f, W, Face.TIGHT, layout = R.layout.text_c, cap = 74f)
            box(R.layout.col_wc, pad = listOf(12, 0, 0, 0)) { text("days to", 14f, Q, cap = 16f); text(s.name, 19f, W, Face.BOLD, 3, cap = 21f) }
        } else {
            box(R.layout.row, gravity = Gravity.BOTTOM) {
                text("${s.days}", if (kit.short) 36f else 54f, W, Face.TIGHT, layout = R.layout.text_c, cap = 60f)
                text("days", 15f, Q, Face.MEDIUM, layout = R.layout.text_w, start = 6, cap = 17f)
            }
            text(s.name, 15f, W, Face.BOLD, 4, cap = 17f)
        }
    }

    private fun Box.week(s: Week) {
        head(s.d.icon, if (kit.wide) s.name else "This week")
        gap()
        box(R.layout.row, gravity = Gravity.BOTTOM) {
            text(s.done, if (kit.short) 34f else if (kit.wide) 54f else 44f, W, Face.TIGHT, layout = R.layout.text_c, cap = if (kit.short) 34f else if (kit.wide) 58f else 48f)
            text(if (kit.wide) "${s.unit} ${s.target}" else if (kit.detail) s.unit else s.brief, 15f, W, Face.MEDIUM, layout = R.layout.text_w, start = 6, cap = 18f)
        }
        space(6); bar(R.layout.bar_white, s.value, s.of)
        if (kit.detail) text(if (kit.wide) "${s.sessions} · ${s.left}" else s.target, 13f, Q, top = 8)
    }

    private fun plan(k: Kit, s: Month) = k.box(R.layout.col_fill, R.drawable.bg_surface) {
        box(if (kit.tall) R.layout.col else R.layout.col_fill, pad = listOf(if (kit.short) 10 else 14)) {
            box(R.layout.row, gravity = MID) {
                text(s.title, 16f, R.color.ink, Face.BOLD, layout = R.layout.text_w, cap = 18f)
                if (kit.header) text(s.summary, 12f, R.color.muted, layout = R.layout.text_c, cap = 15f)
            }
            if (kit.tall) space(8) else gap()
            strip(s.cells, R.color.ink, R.color.muted, R.drawable.bg_today, kit.detail)
            if (!kit.tall) gap()
        }
        if (kit.tall) s.items.take(if (kit.detail) 5 else if (kit.also) 4 else 3).forEach { i ->
            val done = i.mark == Mark.DONE
            val on = if (done) i.d.ink else W
            box(R.layout.row_h, if (done) quiet(i.d) else i.d.full, listOf(15, 0), MID) {
                icon(R.layout.icon_20, if (done) R.drawable.ic_tick else i.d.icon, on)
                text("${i.day} · ${i.title}", 15f, on, Face.BOLD, 2, R.layout.text_w, start = 10, cap = 17f)
                text(if (done) "Done" else i.figure.ifEmpty { "Planned" }, 17f, on, Face.TIGHT, layout = R.layout.text_c, start = 8, cap = 19f)
            }
        }
    }

    private fun Box.climb(s: Climb) {
        head(R.drawable.ic_climb, if (kit.wide) "Last climb · ${s.last}" else "Last climb")
        gap()
        box(R.layout.row, gravity = Gravity.BOTTOM) {
            box(R.layout.col_wc, pad = if (kit.rail) listOf(0, 0, 10, 0) else emptyList()) {
                box(R.layout.row, gravity = Gravity.BOTTOM) { text("${s.sends}", if (kit.short) 38f else 54f, W, Face.TIGHT, layout = R.layout.text_c, cap = if (kit.short) 38f else 58f); text("sends", 16f, Q, Face.MEDIUM, layout = R.layout.text_w, start = 6, cap = 18f) }
                if (kit.detail) text(s.detail, 13f, Q, top = 2, lines = 2)
            }
            if (kit.wide && kit.also) box(R.layout.col_wc) {
                s.projects.take(if (kit.short) 1 else 2).forEach { (n, a) -> text(n, 15f, W, Face.BOLD, cap = 17f); text(a, 13f, Q, cap = 15f); space(6) }
                text("Next: ${s.next}", 13f, W, Face.MEDIUM, cap = 15f)
            }
        }
    }
}

/** 3. Training day: a dated page. Everything due today, in order, with what is already done. */
object Agenda : Direction {
    override val id = "3-agenda"

    override fun draw(k: Kit, s: Scene): RemoteViews = when {
        k.wide && s !is Month -> RemoteViews(k.context.packageName, R.layout.row_fill).apply {
            setInt(R.id.v, "setBackgroundResource", R.drawable.bg_surface)
            val d = tone(s)
            addView(R.id.v, k.box(R.layout.col_side, tint(d), listOf(8, 12), Gravity.CENTER) { side(s, d) })
            addView(R.id.v, k.box(R.layout.col_w, 0, listOf(14, if (k.short) 8 else 12), MID) { main(s) })
        }
        else -> k.box(R.layout.col_fill, R.drawable.bg_surface, k.inset(if (k.short) 10 else 13)) { compact(s) }
    }

    private fun tone(s: Scene) = when (s) { is Day -> s.left.firstOrNull()?.d ?: D.IDLE; is Week -> s.d; is Climb -> D.CLIMB; is Race -> D.RACE; is Month -> D.IDLE }
    private fun tint(d: D) = when (d) { D.GYM -> R.drawable.sq_gym; D.CLIMB -> R.drawable.sq_climb; D.IDLE -> R.drawable.sq_idle; else -> R.drawable.sq_run }

    private fun Box.side(s: Scene, d: D) {
        val (top, big, low) = when (s) {
            is Day -> Triple("Wed", "23", if (s.items.isEmpty()) "Dec" else "${s.items.size - s.left.size} of ${s.items.size} done")
            is Race -> Triple("", "${s.days}", "days to go")
            is Week -> Triple("This week", s.done, if (s.d == D.RUN) s.unit else "${s.unit} ${s.target}")
            is Climb -> Triple("Last climb", "${s.sends}", "sends")
            is Month -> Triple("", "", "")
        }
        text(top, 13f, d.ink, Face.MEDIUM, centre = true, cap = 15f)
        text(big, 38f, d.ink, Face.TIGHT, centre = true, cap = 42f)
        text(low, 12f, d.ink, Face.MEDIUM, 2, centre = true, cap = 14f, top = 1)
    }

    private fun Box.entry(i: Item, big: Boolean, day: Boolean = false) = box(R.layout.row, pad = listOf(0, if (kit.short || day) 3 else 5), gravity = MID) {
        val done = i.mark == Mark.DONE
        if (kit.header) icon(R.layout.icon_24, if (done) R.drawable.ic_tick else if (i.mark == Mark.EASED) R.drawable.ic_down else i.d.icon, if (done) R.color.surface else i.d.c, if (done) i.d.dot else i.d.ring, 5)
        box(R.layout.col_wc, pad = listOf(9, 0, 0, 0)) {
            text((if (day) "${i.day} · " else "") + i.title, if (big) 17f else 14f, if (done) R.color.muted else R.color.ink, Face.MEDIUM, 4, cap = if (big) 20f else 16f)
            text(if (done) "Done" else i.figure.ifEmpty { i.detail }, if (big) 20f else 14f, if (done) R.color.muted else i.d.c, Face.TIGHT, 2, top = 1, cap = if (big) 24f else 17f)
            if (big && kit.detail) text(if (i.d == D.GYM) "${i.context} · ${i.detail}" else i.detail, 12f, R.color.muted, top = 2, lines = 2)
            else if (i.mark == Mark.EASED && kit.detail) text("Eased", 12f, R.color.muted)
        }
    }

    private fun Box.main(s: Scene) { when (s) {
        is Day -> if (s.items.isEmpty() || s.left.isEmpty()) {
            text(s.message.ifEmpty { if (s.rest) "Rest day" else "All done today" }, 20f, R.color.ink, Face.MEDIUM, 2, cap = 23f)
            text(s.next?.let { "${it.day}: ${it.title.lowercase()}, ${it.figure}" } ?: s.hint, 13f, R.color.muted, top = 4, lines = 2, cap = 16f)
        } else s.items.take(if (kit.short) 2 else 3).forEach { entry(it, s.items.size == 1) }
        is Race -> { text(s.name, 18f, R.color.ink, Face.MEDIUM, 3, cap = 20f); text("${s.distance} · ${s.date}", 13f, R.color.muted, top = 4, lines = 2, cap = 15f); if (kit.detail) text("${s.priority} · ${s.context}", 13f, R.color.muted, top = 2) }
        is Week -> {
            text(if (s.d == D.RUN) s.target else s.sessions, 15f, R.color.ink, Face.MEDIUM, cap = 18f); space(8); bar(s.d.bar, s.value, s.of)
            if (s.d == D.RUN) text("${s.sessions} done", 13f, R.color.muted, top = 8, cap = 16f); if (kit.detail) text(s.left, 13f, R.color.muted, top = 3)
        }
        is Climb -> { s.projects.forEach { (n, a) -> text(n, 14f, R.color.ink, Face.MEDIUM, cap = 17f); text(a, 12f, R.color.muted, cap = 15f); space(5) }; text("Next: ${s.next}", 13f, R.color.climb, Face.MEDIUM, cap = 15f) }
        is Month -> {}
    } }

    private fun Box.compact(s: Scene) { when (s) {
        is Day -> {
            if (kit.also) text("Wed 23 Dec", 12f, R.color.muted, Face.MEDIUM, cap = 14f)
            gap()
            if (s.items.isEmpty() || s.left.isEmpty()) {
                text(s.message.ifEmpty { if (s.rest) "Rest day" else "All done today" }, if (kit.short) 18f else 21f, R.color.ink, Face.MEDIUM, 2, cap = 23f)
                if (kit.also) text(s.next?.let { "${it.day}: ${it.title.lowercase()}, ${it.figure}" } ?: s.hint, 13f, R.color.muted, top = 4, lines = 2, cap = 15f)
            } else if (kit.short || kit.large) entry(s.left.first(), true)
            else s.items.take(3).forEach { entry(it, s.items.size == 1) }
            gap()
        }
        is Race -> { text(s.date, 12f, R.color.muted, Face.MEDIUM, cap = 14f); gap(); text("${s.days} days", if (kit.short) 26f else 32f, R.color.run, Face.TIGHT, cap = 36f); text(s.name, 15f, R.color.ink, Face.MEDIUM, 4, cap = 17f) }
        is Week -> { text("This week", 12f, R.color.muted, Face.MEDIUM, cap = 14f); gap(); text("${s.done} ${s.unit}", 30f, s.d.c, Face.TIGHT, cap = 34f); text(s.target, 13f, R.color.ink, Face.MEDIUM, cap = 15f); space(8); bar(s.d.bar, s.value, s.of) }
        is Climb -> { text(s.last, 12f, R.color.muted, Face.MEDIUM, cap = 14f); gap(); text("${s.sends} sends", 28f, R.color.climb, Face.TIGHT, cap = 32f); if (kit.detail) text(s.detail, 12f, R.color.muted, lines = 2) }
        is Month -> {
            box(R.layout.row, gravity = MID) { text(s.title, 14f, R.color.ink, Face.MEDIUM, layout = R.layout.text_w, cap = 17f); text(s.summary, 12f, R.color.muted, layout = R.layout.text_c, cap = 15f) }
            gap(); strip(s.cells, R.color.ink, R.color.muted, R.drawable.bg_today, kit.detail); gap()
            if (kit.tall) { box(R.layout.hline); space(6); s.items.take(if (kit.detail) 5 else if (kit.also) 4 else 3).forEach { entry(it, false, true) } }
        }
    } }
}
