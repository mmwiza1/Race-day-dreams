package preview

import android.content.Context
import android.graphics.Typeface
import android.text.SpannableString
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews

const val LEVELS = 7

/** Builds real RemoteViews from the handful of view types a launcher accepts. */
class Kit(val context: Context, val w: Int, val h: Int, private val level: Int = 0, val corner: Boolean = false, simple: Boolean = false, val rail: Boolean = false) {
    /** Steps a design takes, in this order, until every remaining word fits. Everything stays in the spoken text. */
    val detail = level < 1 && !simple
    val also = level < 2
    val header = level < 3
    val shrink = when { level < 4 -> 1f; level == 4 -> 0.85f; level == 5 -> 0.72f; else -> 0.62f }

    val scale = context.resources.configuration.fontScale
    val large = scale >= 1.5f
    val wide = w >= 244
    val tall = h >= 280
    /** Shallow launcher cells: 110 dp high at the smallest. */
    val short = h < 140

    fun box(layout: Int, bg: Int = 0, pad: List<Int> = emptyList(), gravity: Int = 0, body: Box.() -> Unit = {}) =
        RemoteViews(context.packageName, layout).also { v ->
            if (bg != 0) v.setInt(R.id.v, "setBackgroundResource", bg)
            if (gravity != 0) v.setInt(R.id.v, "setGravity", gravity)
            pad(v, pad)
            Box(this, v).body()
        }

    /** The page marker and corner control need a little more space above the heading. */
    fun inset(dp: Int) = if (corner) listOf(dp, dp + 4, dp, dp) else listOf(dp)

    fun px(dp: Int) = (dp * context.resources.displayMetrics.density).toInt()

    fun pad(v: RemoteViews, p: List<Int>) {
        if (p.isEmpty()) return
        val (l, t, r, b) = when (p.size) { 1 -> listOf(p[0], p[0], p[0], p[0]); 2 -> listOf(p[0], p[1], p[0], p[1]); else -> p }
        v.setViewPadding(R.id.v, px(l), px(t), px(r), px(b))
    }
}

enum class Face(val family: String, val bold: Boolean) {
    BODY("sans-serif", false), MEDIUM("sans-serif-medium", false), BOLD("sans-serif", true), TIGHT("sans-serif-condensed", true)
}

class Box(val kit: Kit, private val views: RemoteViews) {
    fun add(child: RemoteViews) = views.addView(R.id.v, child)

    fun box(layout: Int, bg: Int = 0, pad: List<Int> = emptyList(), gravity: Int = 0, body: Box.() -> Unit = {}) =
        add(kit.box(layout, bg, pad, gravity, body))

    /** [cap] limits growth in dp: a widget cannot scroll, and the full text is always spoken. */
    fun text(value: String, size: Float, colour: Int, face: Face = Face.BODY, lines: Int = 1, layout: Int = R.layout.text,
             top: Int = 0, cap: Float = size * 1.35f, centre: Boolean = false, start: Int = 0) {
        if (value.isBlank()) return
        add(RemoteViews(kit.context.packageName, layout).apply {
            val s = SpannableString(value)
            s.setSpan(TypefaceSpan(face.family), 0, s.length, 0)
            if (face.bold) s.setSpan(StyleSpan(Typeface.BOLD), 0, s.length, 0)
            setTextViewText(R.id.v, s)
            setTextColor(R.id.v, kit.context.getColor(colour))
            setInt(R.id.v, "setMaxLines", lines)
            if (centre) setInt(R.id.v, "setGravity", Gravity.CENTER)
            setTextViewTextSize(R.id.v, TypedValue.COMPLEX_UNIT_DIP, ((size * kit.scale).coerceAtMost(cap) * kit.shrink).coerceAtLeast(11f))
            if (top > 0 || start > 0) kit.pad(this, listOf(start, top, 0, 0))
        })
    }

    fun icon(size: Int, image: Int, tint: Int, bg: Int = 0, pad: Int = 0) =
        add(RemoteViews(kit.context.packageName, size).apply {
            if (image != 0) setImageViewResource(R.id.v, image)
            if (tint != 0) setInt(R.id.v, "setColorFilter", kit.context.getColor(tint))
            if (bg != 0) setInt(R.id.v, "setBackgroundResource", bg)
            if (pad > 0) kit.pad(this, listOf(pad))
        })

    fun bar(layout: Int, value: Double, of: Double) =
        add(RemoteViews(kit.context.packageName, layout).apply {
            setProgressBar(R.id.v, 1000, (1000 * value / of).toInt().coerceIn(0, 1000), false)
        })

    fun gap() = add(RemoteViews(kit.context.packageName, R.layout.gap))
    fun space(dp: Int) = box(R.layout.row, pad = listOf(0, dp, 0, 0))
}
