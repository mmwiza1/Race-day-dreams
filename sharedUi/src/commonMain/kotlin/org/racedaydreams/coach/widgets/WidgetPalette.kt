package org.racedaydreams.coach.widgets

import org.racedaydreams.domain.settings.AccentColour
import org.racedaydreams.domain.settings.ColourDiscipline

/** The approved widget colours. The sport colours are three of the app's own six accents. */
object WidgetPalette {
    /** [main] on the surface, [ink] on [soft], and white on [full] to [full2]. */
    data class Tones(val main: Int, val soft: Int, val ink: Int, val full: Int, val full2: Int)

    data class Base(val surface: Int, val ink: Int, val muted: Int, val line: Int, val strip: Int)

    val WHITE = argb(0xFFFFFF)
    val WHITE_DIM = argb(0xE9F1F2)
    val LIGHT = base(0xFAFAFF, 0x1D1D33, 0x545670, 0xD6D8E6, 0xECEDF6)
    val DARK = base(0x15162A, 0xF4F2FF, 0xBDBCD6, 0x383A58, 0x23253E)

    private val idle = tones(0x484578, 0xE3E2F6, 0x272643, 0x3D3B69, 0x5A5791)
    private val idleDark = tones(0xCFC9F5, 0x33345A, 0xF4F2FF, 0x25264A, 0x3B3C69)

    fun of(accent: AccentColour, dark: Boolean): Tones =
        when (accent) {
            AccentColour.TEAL ->
                if (dark) tones(0x72D7C9, 0x0C4640, 0xDFFFF8, 0x073E39, 0x0B5D54)
                else tones(0x006A60, 0xBFEFE5, 0x00302B, 0x00695F, 0x007A6E)
            AccentColour.VIOLET ->
                if (dark) tones(0xD0BCFF, 0x3D2D70, 0xF3EBFF, 0x2F2163, 0x4A378C)
                else tones(0x594695, 0xE6DBFF, 0x24105C, 0x4F3B8F, 0x7257C2)
            AccentColour.PLUM ->
                if (dark) tones(0xF3B2E8, 0x572453, 0xFFE9F9, 0x45183F, 0x6B3066)
                else tones(0x783B72, 0xFBD9F2, 0x3A0A37, 0x6B3066, 0x94508C)
            AccentColour.GREEN ->
                if (dark) tones(0xA4D49B, 0x234A22, 0xE6FFE0, 0x1B3F1B, 0x2C5F2C)
                else tones(0x356534, 0xCDEFC5, 0x0E2A0E, 0x2C5A2C, 0x397438)
            AccentColour.BLUE ->
                if (dark) tones(0xAAC7FF, 0x16447F, 0xEAF1FF, 0x0F305E, 0x1F4E8C)
                else tones(0x2259A7, 0xD7E3FF, 0x001B3F, 0x1D4F96, 0x2E68BC)
            AccentColour.AMBER ->
                if (dark) tones(0xF5C768, 0x584000, 0xFFF1D6, 0x453200, 0x644900)
                else tones(0x755600, 0xFFE1A5, 0x261A00, 0x6B4E00, 0x856200)
        }

    /** [chosen] holds the accents picked in the app; it is used only for "My app colours". */
    fun of(
        sport: WidgetSport,
        chosen: Map<ColourDiscipline, AccentColour>,
        appColours: Boolean,
        dark: Boolean,
    ): Tones =
        accent(sport, chosen, appColours)?.let { of(it, dark) } ?: if (dark) idleDark else idle

    fun accent(
        sport: WidgetSport,
        chosen: Map<ColourDiscipline, AccentColour>,
        appColours: Boolean,
    ): AccentColour? {
        val (discipline, standard) =
            when (sport) {
                WidgetSport.RUN,
                WidgetSport.RACE -> ColourDiscipline.RUNNING to AccentColour.TEAL
                WidgetSport.GYM -> ColourDiscipline.STRENGTH to AccentColour.VIOLET
                WidgetSport.CLIMB -> ColourDiscipline.BOULDERING to AccentColour.PLUM
                WidgetSport.IDLE -> return null
            }
        return if (appColours) chosen[discipline] ?: standard else standard
    }

    private fun argb(rgb: Int) = rgb or (0xFF shl 24)

    private fun tones(main: Int, soft: Int, ink: Int, full: Int, full2: Int) =
        Tones(argb(main), argb(soft), argb(ink), argb(full), argb(full2))

    private fun base(surface: Int, ink: Int, muted: Int, line: Int, strip: Int) =
        Base(argb(surface), argb(ink), argb(muted), argb(line), argb(strip))
}
