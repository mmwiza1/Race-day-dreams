package org.racedaydreams.coach.widgets

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.test.*
import kotlinx.serialization.json.*
import org.racedaydreams.domain.settings.AccentColour
import org.racedaydreams.domain.settings.SettingsRepository

class WidgetSetupTest {
    private val custom =
        WidgetSetup(
            WidgetMode.ROTATING,
            listOf(WidgetPage.WEEK_PLAN, WidgetPage.DAY),
            120,
            WidgetStyle.AGENDA,
            appColours = true,
            appearance = WidgetAppearance.DARK,
            simple = true,
            arrows = false,
            marks = false,
            race = WidgetRaceChoice.ONE,
            raceId = "race-1",
        )

    @Test
    fun standardIsTheApprovedOne() {
        val standard = WidgetSetup.STANDARD
        assertEquals(WidgetStyle.STRIDE, standard.style)
        assertEquals(WidgetMode.SMART, standard.mode)
        assertEquals(listOf(30, 60, 120), WidgetSetup.INTERVALS)
        assertNull(standard.problem(emptySet()))
    }

    @Test
    fun setupsSurviveStorageAndChangingOneLeavesTheOthers() {
        val named = WidgetSetups.Named("a", "Race week", custom)
        val setups = WidgetSetups(custom.copy(minutes = 30), listOf(named))
        val settings = Memory()
        WidgetSetups.save(settings, setups)
        assertEquals(setups, WidgetSetups.read(settings))
        WidgetSetups.save(settings, setups.copy(standard = WidgetSetup.STANDARD))
        assertEquals(listOf(named), WidgetSetups.read(settings).named)
        WidgetSetups.save(settings, WidgetSetups())
        assertNull(settings.getSetting(WidgetSetups.KEY))
        assertFails {
            WidgetSetups.save(settings, WidgetSetups(named = listOf(named.copy(name = " "))))
        }
    }

    @Test
    fun oneWidgetStoresOnlyWhatDiffers() {
        assertEquals("{}", custom.encode(custom).toString())
        val one = custom.copy(style = WidgetStyle.CLEAR)
        val difference = one.encode(custom)
        assertEquals(setOf("style"), difference.keys)
        // A later change of the standard setup reaches everything the widget has not changed.
        val changed = custom.copy(minutes = 30, style = WidgetStyle.STRIDE)
        assertEquals(
            changed.copy(style = WidgetStyle.CLEAR),
            WidgetSetup.decode(difference, changed),
        )
        val anyRace = custom.copy(raceId = null)
        assertEquals(anyRace, WidgetSetup.decode(anyRace.encode(custom), custom))
    }

    @Test
    fun unknownOrDamagedChoicesFallBackWithoutLosingTheRest() {
        val text =
            """{"version":9,"standard":{"mode":"ORBIT","pages":["DAY","MOON","RACE"],"minutes":15,"style":"CLEAR"},"named":[{"id":"","name":"x"},{"id":"b","name":"B"}]}"""
        val read = WidgetSetups.decode(text)
        assertEquals(WidgetStyle.CLEAR, read.standard.style)
        assertEquals(listOf(WidgetPage.DAY, WidgetPage.RACE), read.standard.pages)
        assertEquals(60, read.standard.minutes)
        assertEquals(listOf("b"), read.named.map { it.id })
        assertEquals(WidgetSetups(), WidgetSetups.decode("not json"))
        val lone = Json.parseToJsonElement("""{"mode":"ROTATING","pages":["DAY"]}""").jsonObject
        assertEquals(WidgetMode.FIXED, WidgetSetup.decode(lone).mode)
    }

    @Test
    fun invalidChoicesAreExplained() {
        val one = custom.copy(pages = listOf(WidgetPage.DAY))
        assertEquals("Choose at least two pages, or use Fixed for one.", one.problem(emptySet()))
        assertNotNull(custom.copy(mode = WidgetMode.FIXED).problem(emptySet()))
        assertNull(custom.problem(emptySet()))
        val race = custom.copy(pages = listOf(WidgetPage.RACE, WidgetPage.DAY))
        assertEquals("Choose a race that is still ahead.", race.problem(setOf("other")))
        assertNull(race.problem(setOf("race-1")))
    }

    /** "My app colours" is offered only because every accent passes this. */
    @Test
    fun everyColourPassesTextContrast() {
        for (accent in AccentColour.entries) for (dark in listOf(false, true)) {
            val tones = WidgetPalette.of(accent, dark)
            val base = if (dark) WidgetPalette.DARK else WidgetPalette.LIGHT
            val pairs =
                listOf(
                    tones.main to base.surface,
                    tones.main to tones.soft,
                    tones.ink to tones.soft,
                    WidgetPalette.WHITE to tones.full,
                    WidgetPalette.WHITE to tones.full2,
                    WidgetPalette.WHITE_DIM to tones.full2,
                    base.muted to base.surface,
                )
            pairs.forEachIndexed { index, (front, back) ->
                val ratio = contrast(front, back)
                assertTrue(ratio >= 4.5, "$accent dark=$dark pair $index is $ratio")
            }
        }
    }

    private fun contrast(first: Int, second: Int): Double {
        fun light(colour: Int): Double {
            fun part(shift: Int): Double {
                val value = (colour shr shift and 0xFF) / 255.0
                return if (value <= 0.03928) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)
            }
            return 0.2126 * part(16) + 0.7152 * part(8) + 0.0722 * part(0)
        }
        val a = light(first)
        val b = light(second)
        return (max(a, b) + 0.05) / (min(a, b) + 0.05)
    }

    private class Memory : SettingsRepository {
        private val values = mutableMapOf<String, String>()

        override fun getSetting(key: String) = values[key]

        override fun putSetting(key: String, value: String) {
            values[key] = value
        }

        override fun removeSetting(key: String) {
            values -= key
        }
    }
}
