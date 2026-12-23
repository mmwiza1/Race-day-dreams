package org.racedaydreams.widgets

import android.app.PendingIntent
import android.content.Context
import android.content.res.Configuration
import android.graphics.Typeface
import android.os.Build
import android.text.SpannableString
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews
import org.racedaydreams.R
import org.racedaydreams.coach.widgets.WidgetAppearance
import org.racedaydreams.coach.widgets.WidgetItem
import org.racedaydreams.coach.widgets.WidgetPalette
import org.racedaydreams.coach.widgets.WidgetSetup
import org.racedaydreams.coach.widgets.WidgetSport
import org.racedaydreams.domain.settings.AccentColour
import org.racedaydreams.domain.settings.ColourDiscipline

/** One colour for a light and a dark phone. */
internal data class Ink(val light: Int, val dark: Int)

/** What the drawing code needs besides the page itself. */
internal class WidgetLook(
    val setup: WidgetSetup,
    val accents: Map<ColourDiscipline, AccentColour>,
    /** Epoch day the widget is drawn for. */
    val today: Long,
    /** Opens one session, or the page itself when null. */
    val open: (WidgetItem?) -> PendingIntent?,
)

internal val WidgetSport.icon: Int
    get() =
        when (this) {
            WidgetSport.RUN -> R.drawable.widget_ic_run
            WidgetSport.GYM -> R.drawable.widget_ic_gym
            WidgetSport.CLIMB -> R.drawable.widget_ic_climb
            WidgetSport.RACE -> R.drawable.widget_ic_flag
            WidgetSport.IDLE -> R.drawable.widget_ic_rest
        }

internal enum class Icon(val layout: Int) {
    TINY(R.layout.widget_icon_16),
    SMALL(R.layout.widget_icon_20),
    MEDIUM(R.layout.widget_icon_24),
    LARGE(R.layout.widget_icon_28),
}

/** The round shape behind an icon. */
internal enum class Behind(val shape: Int) {
    FILLED(R.drawable.widget_pill),
    RING(R.drawable.widget_ring),
}

/**
 * Builds real [RemoteViews] from the few view types a launcher accepts. [level] is how far a design
 * has been simplified to fit: secondary words go first and text shrinks last. Everything stays in
 * the spoken text.
 */
internal class WidgetKit(
    val context: Context,
    val look: WidgetLook,
    val width: Int,
    val height: Int,
    level: Int = 0,
    /** Room is kept for the corner arrow of a small widget. */
    val corner: Boolean = false,
    /** The page shares the widget with the side arrows. */
    val rail: Boolean = false,
    /** How far small text may grow past its usual cap, for a large text setting. */
    val grow: Float = 1f,
) {
    val detail = level < 1 && !look.setup.simple
    val also = level < 2
    val header = level < 3
    val shrink =
        when {
            level < 4 -> 1f
            level == 4 -> 0.85f
            level == 5 -> 0.72f
            else -> 0.62f
        }
    val scale = context.resources.configuration.fontScale
    val large = scale >= 1.5f
    val wide = width >= WIDE_DP
    val tall = height >= 280
    /** Shallow launcher cells: 110 dp high at the smallest. */
    val short = height < 140

    private fun base(part: (WidgetPalette.Base) -> Int) =
        Ink(part(WidgetPalette.LIGHT), part(WidgetPalette.DARK))

    private fun tone(sport: WidgetSport, part: (WidgetPalette.Tones) -> Int): Ink {
        val own = look.setup.appColours
        return Ink(
            part(WidgetPalette.of(sport, look.accents, own, false)),
            part(WidgetPalette.of(sport, look.accents, own, true)),
        )
    }

    val surface = base { it.surface }
    val ink = base { it.ink }
    val muted = base { it.muted }
    val line = base { it.line }
    val strip = base { it.strip }
    val white = Ink(WidgetPalette.WHITE, WidgetPalette.WHITE)
    val dim = Ink(WidgetPalette.WHITE_DIM, WidgetPalette.WHITE_DIM)

    fun main(sport: WidgetSport) = tone(sport) { it.main }

    fun soft(sport: WidgetSport) = tone(sport) { it.soft }

    fun on(sport: WidgetSport) = tone(sport) { it.ink }

    fun full(sport: WidgetSport) = tone(sport) { it.full }

    fun shade(sport: WidgetSport) = tone(sport) { it.full2 }

    /** Finished sessions go pale. */
    fun done(sport: WidgetSport) = Ink(soft(sport).light, strip.dark)

    fun tint(views: RemoteViews, id: Int, method: String, ink: Ink) {
        when (look.setup.appearance) {
            WidgetAppearance.LIGHT -> views.setInt(id, method, ink.light)
            WidgetAppearance.DARK -> views.setInt(id, method, ink.dark)
            WidgetAppearance.PHONE ->
                // The launcher then follows a light or dark change on its own.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                    views.setColorInt(id, method, ink.light, ink.dark)
                else views.setInt(id, method, if (night(context)) ink.dark else ink.light)
        }
    }

    fun box(
        layout: Int,
        pad: List<Int> = emptyList(),
        gravity: Int = 0,
        body: WidgetBox.() -> Unit = {},
    ) =
        views(layout).also { views ->
            if (gravity != 0) views.setInt(R.id.v, "setGravity", gravity)
            pad(views, pad)
            WidgetBox(this, views).body()
        }

    /** A box with its own colour; [shade] adds the approved diagonal gradient. */
    fun tile(
        layout: Int,
        colour: Ink,
        pad: List<Int> = emptyList(),
        gravity: Int = 0,
        shade: Ink? = null,
        body: WidgetBox.() -> Unit = {},
    ) =
        box(layout, pad, gravity, body).also { views ->
            tint(views, R.id.widget_base, "setColorFilter", colour)
            if (shade != null) {
                views.setViewVisibility(R.id.widget_shade, View.VISIBLE)
                tint(views, R.id.widget_shade, "setColorFilter", shade)
            }
        }

    fun views(layout: Int) = RemoteViews(context.packageName, layout)

    /** The page marker and corner arrow need a little more space above the heading. */
    fun inset(dp: Int) = if (corner) listOf(dp, dp + 4, dp, dp) else listOf(dp)

    fun px(dp: Int) = (dp * context.resources.displayMetrics.density).toInt()

    fun pad(views: RemoteViews, sides: List<Int>) {
        if (sides.isEmpty()) return
        val (left, top, right, bottom) =
            when (sides.size) {
                1 -> List(4) { sides[0] }
                2 -> listOf(sides[0], sides[1], sides[0], sides[1])
                else -> sides
            }
        views.setViewPadding(R.id.v, px(left), px(top), px(right), px(bottom))
    }

    /** Makes a whole tile one spoken, tappable thing. */
    fun link(views: RemoteViews, id: Int, item: WidgetItem?, spoken: String) = views.apply {
        setContentDescription(id, spoken)
        look.open(item)?.let { setOnClickPendingIntent(id, it) }
    }

    companion object {
        /** The steps a design can take before nothing more can go. */
        const val LEVELS = 7
        const val WIDE_DP = 244
        private const val LARGE_TEXT = 1.35f
        /** Numbers are already this big or bigger, so only words below it grow by the full amount. */
        const val WORDS = 20f
        const val GROWN = 28f

        /** The growth to try for this phone's text setting, largest first; none at usual settings. */
        fun growth(context: Context): List<Float> {
            val asked = context.resources.configuration.fontScale.coerceAtMost(2f)
            return if (asked <= LARGE_TEXT) emptyList()
            else (listOf(asked) + listOf(1.7f, 1.5f).filter { it < asked })
        }

        fun night(context: Context) =
            context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                Configuration.UI_MODE_NIGHT_YES
    }
}

internal enum class Face(val family: String, val bold: Boolean) {
    BODY("sans-serif", false),
    MEDIUM("sans-serif-medium", false),
    BOLD("sans-serif", true),
    TIGHT("sans-serif-condensed", true),
}

internal class WidgetBox(val kit: WidgetKit, private val views: RemoteViews) {
    fun add(child: RemoteViews) = views.addView(R.id.v, child)

    fun box(
        layout: Int,
        pad: List<Int> = emptyList(),
        gravity: Int = 0,
        body: WidgetBox.() -> Unit = {},
    ) = add(kit.box(layout, pad, gravity, body))

    /** [cap] limits growth in dp: a widget cannot scroll, and the full text is always spoken. */
    fun text(
        value: String,
        size: Float,
        colour: Ink,
        face: Face = Face.BODY,
        lines: Int = 1,
        layout: Int = R.layout.widget_text,
        top: Int = 0,
        cap: Float = size * 1.35f,
        centre: Boolean = false,
        start: Int = 0,
    ) {
        if (value.isBlank()) return
        val most =
            if (size > WidgetKit.WORDS) cap
            else maxOf(cap, minOf(size * kit.grow, WidgetKit.GROWN))
        val styled = SpannableString(value)
        styled.setSpan(TypefaceSpan(face.family), 0, styled.length, 0)
        if (face.bold) styled.setSpan(StyleSpan(Typeface.BOLD), 0, styled.length, 0)
        add(
            // Text may only be told its gravity from Android 12, so centring is in the layout.
            kit.views(if (centre) R.layout.widget_text_centre else layout).apply {
                setTextViewText(R.id.v, styled)
                kit.tint(this, R.id.v, "setTextColor", colour)
                setInt(R.id.v, "setMaxLines", lines)
                setTextViewTextSize(
                    R.id.v,
                    TypedValue.COMPLEX_UNIT_DIP,
                    ((size * kit.scale).coerceAtMost(most) * kit.shrink).coerceAtLeast(11f),
                )
                if (top > 0 || start > 0) kit.pad(this, listOf(start, top, 0, 0))
            }
        )
    }

    fun icon(
        size: Icon,
        image: Int,
        tint: Ink,
        behind: Behind? = null,
        colour: Ink = tint,
        pad: Int = 0,
    ) =
        add(
            kit.views(size.layout).apply {
                setImageViewResource(R.id.v, image)
                kit.tint(this, R.id.v, "setColorFilter", tint)
                if (behind != null) {
                    setViewVisibility(R.id.widget_base, View.VISIBLE)
                    setImageViewResource(R.id.widget_base, behind.shape)
                    kit.tint(this, R.id.widget_base, "setColorFilter", colour)
                }
                if (pad > 0) kit.pad(this, listOf(pad))
            }
        )

    fun bar(value: Double, of: Double, colour: Ink, track: Ink?) {
        if (of <= 0) return
        add(
            kit.views(R.layout.widget_bar).apply {
                kit.tint(this, R.id.v, "setColorFilter", colour)
                if (track != null) kit.tint(this, R.id.widget_base, "setColorFilter", track)
                else setInt(R.id.widget_base, "setImageAlpha", 64)
                setInt(R.id.v, "setImageLevel", (10_000 * value / of).toInt().coerceIn(0, 10_000))
            }
        )
    }

    fun line(colour: Ink) =
        add(
            kit.views(R.layout.widget_line).apply {
                kit.tint(this, R.id.v, "setBackgroundColor", colour)
            }
        )

    fun gap() = add(kit.views(R.layout.widget_gap))

    fun space(dp: Int) = box(R.layout.widget_row, listOf(0, dp, 0, 0))
}
