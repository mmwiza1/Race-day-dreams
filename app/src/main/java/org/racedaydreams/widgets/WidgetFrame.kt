package org.racedaydreams.widgets

import android.app.PendingIntent
import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.RemoteViews
import android.widget.TextView
import org.racedaydreams.R
import org.racedaydreams.coach.widgets.WidgetScene
import org.racedaydreams.coach.widgets.WidgetStyle
import org.racedaydreams.coach.widgets.spoken

/** Where a widget with several pages is, and what its arrows do. Null hides the arrows. */
internal class WidgetPager(
    val index: Int,
    val count: Int,
    val previous: PendingIntent?,
    val next: PendingIntent?,
)

/**
 * One widget. The arrows never move, whatever the page: a corner arrow when small, a side strip
 * when wider. Each has at least 48 x 48 dp to touch and is not part of the page's own link.
 */
internal object WidgetFrame {
    fun draw(
        context: Context,
        look: WidgetLook,
        scene: WidgetScene,
        width: Int,
        height: Int,
        pager: WidgetPager?,
    ): RemoteViews {
        val root = RemoteViews(context.packageName, R.layout.widget_root)
        // The launcher reuses the old views, so the previous page is cleared first.
        root.removeAllViews(android.R.id.background)
        root.addView(android.R.id.background, fitted(context, look, scene, width, height, pager))
        return root
    }

    /** The first step at which nothing is cut off, measured with the phone's own fonts. */
    private fun fitted(
        context: Context,
        look: WidgetLook,
        scene: WidgetScene,
        width: Int,
        height: Int,
        pager: WidgetPager?,
    ): RemoteViews {
        // A large text setting is a request to read, so secondary words go before letters shrink.
        for (grow in WidgetKit.growth(context)) {
            val views = level(context, look, scene, width, height, pager, 1, grow)
            if (problems(context, views, width, height).isEmpty()) return views
        }
        for (level in 0 until WidgetKit.LEVELS - 1) {
            val views = level(context, look, scene, width, height, pager, level)
            if (problems(context, views, width, height).isEmpty()) return views
        }
        return level(context, look, scene, width, height, pager, WidgetKit.LEVELS - 1)
    }

    private fun level(
        context: Context,
        look: WidgetLook,
        scene: WidgetScene,
        width: Int,
        height: Int,
        pager: WidgetPager?,
        level: Int,
        grow: Float = 1f,
    ): RemoteViews {
        val design = WidgetDesign.of(look.setup.style)
        fun kit(space: Int, corner: Boolean = false, rail: Boolean = false) =
            WidgetKit(context, look, space, height, level, corner, rail, grow)
        fun page(kit: WidgetKit) =
            kit.box(R.layout.widget_stack) { add(design.draw(kit, scene)) }
                .also {
                    if (!design.separate(kit, scene))
                        kit.link(it, R.id.v, null, scene.spoken(look.today))
                }
        val outer = kit(width)
        if (pager == null) return page(outer)
        if (!outer.wide) {
            val white = look.setup.style == WidgetStyle.STRIDE && scene !is WidgetScene.Plan
            return outer.box(R.layout.widget_stack) {
                add(page(kit(width, corner = true)))
                if (look.setup.marks)
                    box(R.layout.widget_row, listOf(16, 8, 16, 0)) {
                        repeat(pager.count) { n ->
                            add(
                                outer.views(R.layout.widget_segment).apply {
                                    val on = n == pager.index
                                    outer.tint(
                                        this,
                                        R.id.v,
                                        "setColorFilter",
                                        if (white) outer.white
                                        else if (on) outer.ink else outer.line,
                                    )
                                    if (white && !on) setInt(R.id.v, "setImageAlpha", 102)
                                }
                            )
                        }
                    }
                arrow(
                    R.layout.widget_corner,
                    R.drawable.widget_ic_next,
                    if (white) outer.white else outer.ink,
                    "Next page, ${pager.index + 1} of ${pager.count}",
                    pager.next,
                )
            }
        }
        return outer.box(R.layout.widget_row_fill) {
            box(R.layout.widget_col_w) { add(page(kit(width - RAIL_DP, rail = true))) }
            add(
                outer.tile(
                    R.layout.widget_tile_rail,
                    outer.strip,
                    gravity = Gravity.CENTER_HORIZONTAL,
                ) {
                    val at = "${pager.index + 1} of ${pager.count}"
                    arrow(
                        R.layout.widget_arrow,
                        R.drawable.widget_ic_prev,
                        outer.ink,
                        "Previous page, $at",
                        pager.previous,
                    )
                    if (!outer.short && look.setup.marks)
                        repeat(pager.count) { n ->
                            val on = n == pager.index
                            add(
                                outer.views(R.layout.widget_mark).apply {
                                    setImageViewResource(
                                        R.id.v,
                                        if (on) R.drawable.widget_pill
                                        else R.drawable.widget_ring_small,
                                    )
                                    outer.tint(
                                        this,
                                        R.id.v,
                                        "setColorFilter",
                                        if (on) outer.ink else outer.muted,
                                    )
                                }
                            )
                        }
                    arrow(
                        R.layout.widget_arrow,
                        R.drawable.widget_ic_next,
                        outer.ink,
                        "Next page, $at",
                        pager.next,
                    )
                }
            )
        }
    }

    private fun WidgetBox.arrow(
        layout: Int,
        image: Int,
        colour: Ink,
        spoken: String,
        action: PendingIntent?,
    ) =
        add(
            kit.views(layout).apply {
                setImageViewResource(R.id.v, image)
                kit.tint(this, R.id.v, "setColorFilter", colour)
                setContentDescription(R.id.widget_tile, spoken)
                if (action != null) setOnClickPendingIntent(R.id.widget_tile, action)
            }
        )

    /** Lays the widget out as a launcher would and lists what cannot be read. */
    fun problems(context: Context, views: RemoteViews, width: Int, height: Int): List<String> {
        val density = context.resources.displayMetrics.density
        val host = FrameLayout(context)
        host.addView(views.apply(context, host))
        val exactly = View.MeasureSpec.EXACTLY
        val right = (width * density).toInt()
        val bottom = (height * density).toInt()
        host.measure(
            View.MeasureSpec.makeMeasureSpec(right, exactly),
            View.MeasureSpec.makeMeasureSpec(bottom, exactly),
        )
        host.layout(0, 0, right, bottom)
        return buildList { check(host, 0, bottom, ::add) }
    }

    /** [bottom] is the space the parents leave; anything laid out past it cannot be seen. */
    private fun check(view: View, top: Int, bottom: Int, problem: (String) -> Unit) {
        if (view.visibility == View.GONE) return
        if (view is TextView && view.text.isNotEmpty()) {
            val layout = view.layout
            val said = view.text
            when {
                layout == null || view.width == 0 || view.height == 0 -> problem("hidden: $said")
                layout.getEllipsisCount(layout.lineCount - 1) > 0 -> problem("shortened: $said")
                layout.height > view.height + 1 ||
                    top + view.bottom > bottom ||
                    top + view.top < 0 -> problem("clipped: $said")
                (0 until layout.lineCount - 1).any {
                    val end = layout.getLineEnd(it)
                    end > 0 && said[end - 1].isLetterOrDigit() && said[end].isLetterOrDigit()
                } -> problem("word split: $said")
            }
        }
        if (view is ImageView)
            if (
                view.width == 0 ||
                    view.height < (view.layoutParams.height.takeIf { it > 0 } ?: 1) ||
                    top + view.bottom > bottom
            )
                problem("clipped: picture")
        if (view is ViewGroup)
            for (n in 0 until view.childCount)
                check(
                    view.getChildAt(n),
                    top + view.top,
                    minOf(bottom, top + view.bottom - view.paddingBottom),
                    problem,
                )
    }

    private const val RAIL_DP = 48
}
