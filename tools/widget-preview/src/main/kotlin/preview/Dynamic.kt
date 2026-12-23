package preview

import android.view.Gravity
import android.widget.RemoteViews

/** Where a widget with several pages is. Spoken as "2 of 4". */
data class Pages(val index: Int, val count: Int)

/**
 * One widget, many pages. The controls never move, whatever the page: a corner arrow on small, a side rail on
 * medium and large. Each arrow has at least 48 x 48 dp to touch and is not part of the page's own link.
 */
fun dynamic(d: Direction, s: Scene, pages: Pages, kit: (w: Int, corner: Boolean, rail: Boolean) -> Kit, w: Int): RemoteViews {
    val outer = kit(w, false, false)
    val name = outer.context.packageName
    if (!outer.wide) return outer.box(R.layout.stack) {
        add(d.draw(kit(w, true, false), s))
        val white = d === Stride
        box(R.layout.row, pad = listOf(16, 8, 16, 0)) {
            repeat(pages.count) { n ->
                val on = n == pages.index
                add(RemoteViews(name, R.layout.seg).apply {
                    setInt(R.id.v, "setBackgroundResource", if (white) (if (on) R.drawable.seg_white else R.drawable.seg_white_dim) else if (on) R.drawable.seg_ink else R.drawable.bg_line)
                })
            }
        }
        icon(R.layout.corner, R.drawable.ic_next, if (white) R.color.on_full else R.color.ink)
    }
    return RemoteViews(name, R.layout.row_fill).apply {
        addView(R.id.v, outer.box(R.layout.col_w) { add(d.draw(kit(w - 48, false, true), s)) })
        addView(R.id.v, outer.box(R.layout.rail, gravity = Gravity.CENTER_HORIZONTAL) {
            icon(R.layout.arrow, R.drawable.ic_prev, R.color.ink)
            if (!outer.short) repeat(pages.count) { n -> add(RemoteViews(name, R.layout.dot).apply { setInt(R.id.v, "setBackgroundResource", if (n == pages.index) R.drawable.seg_ink else R.drawable.dot_off) }) }
            icon(R.layout.arrow, R.drawable.ic_next, R.color.ink)
        })
    }
}
