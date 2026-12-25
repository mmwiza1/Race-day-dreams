package org.racedaydreams.coach.widgets

import kotlinx.serialization.json.*
import org.racedaydreams.domain.settings.SettingsRepository
import org.racedaydreams.storage.JsonDepth

/** The pages a widget can show. Names are stored and shared with the iPhone extension. */
enum class WidgetPage(val label: String) {
    DAY("Today"),
    RUN("Next run"),
    STRENGTH("Next strength session"),
    CLIMB("Next climb"),
    RUN_WEEK("Running this week"),
    STRENGTH_WEEK("Strength this week"),
    RACE("Race countdown"),
    CLIMB_PROGRESS("Bouldering"),
    WEEK_PLAN("Week plan"),

    /** 0.35: offered only to people with a HYROX race. */
    HYROX("Next HYROX session"),
    HYROX_WEEK("HYROX this week");

    val hyrox: Boolean
        get() = this == HYROX || this == HYROX_WEEK
}

enum class WidgetMode(val label: String, val explanation: String) {
    FIXED("Fixed", "Always the one page you choose."),
    ROTATING("Rotating", "Goes through your pages in order."),
    SMART(
        "Smart",
        "Follows your training day. It changes when you finish a session, not on a timer.",
    ),
}

enum class WidgetStyle(val label: String) {
    STRIDE("Stride"),
    CLEAR("Clear"),
    AGENDA("Agenda"),
}

enum class WidgetAppearance(val label: String) {
    PHONE("Like phone"),
    LIGHT("Light"),
    DARK("Dark"),
}

enum class WidgetRaceChoice(val label: String) {
    NEXT("Next race"),
    MAIN("Main goal"),
    ONE("One race"),
}

/** How one widget behaves and looks. */
data class WidgetSetup(
    val mode: WidgetMode = WidgetMode.SMART,
    val pages: List<WidgetPage> =
        listOf(
            WidgetPage.DAY,
            WidgetPage.RUN,
            WidgetPage.STRENGTH,
            WidgetPage.RUN_WEEK,
            WidgetPage.STRENGTH_WEEK,
            WidgetPage.RACE,
        ),
    val minutes: Int = 60,
    val style: WidgetStyle = WidgetStyle.STRIDE,
    /** Use the colours chosen in the app instead of the standard sport colours. */
    val appColours: Boolean = false,
    val appearance: WidgetAppearance = WidgetAppearance.PHONE,
    val simple: Boolean = false,
    val arrows: Boolean = true,
    val marks: Boolean = true,
    val race: WidgetRaceChoice = WidgetRaceChoice.MAIN,
    val raceId: String? = null,
) {
    /** Why this cannot be saved, or null. [racesAhead] are the ids of races still to come. */
    fun problem(racesAhead: Set<String>): String? =
        when {
            pages.isEmpty() -> "Choose a page."
            mode == WidgetMode.FIXED && pages.size != 1 -> "Choose one page."
            mode != WidgetMode.FIXED && pages.size < 2 ->
                "Choose at least two pages, or use Fixed for one."
            WidgetPage.RACE in pages &&
                race == WidgetRaceChoice.ONE &&
                (raceId == null || raceId !in racesAhead) -> "Choose a race that is still ahead."
            else -> null
        }

    /** Every choice, or with [base] only those that differ from it. */
    fun encode(base: WidgetSetup? = null): JsonObject = buildJsonObject {
        fun part(name: String, value: JsonElement, same: Boolean) {
            if (base == null || !same) put(name, value)
        }
        part("mode", JsonPrimitive(mode.name), mode == base?.mode)
        part("pages", JsonArray(pages.map { JsonPrimitive(it.name) }), pages == base?.pages)
        part("minutes", JsonPrimitive(minutes), minutes == base?.minutes)
        part("style", JsonPrimitive(style.name), style == base?.style)
        part("appColours", JsonPrimitive(appColours), appColours == base?.appColours)
        part("appearance", JsonPrimitive(appearance.name), appearance == base?.appearance)
        part("simple", JsonPrimitive(simple), simple == base?.simple)
        part("arrows", JsonPrimitive(arrows), arrows == base?.arrows)
        part("marks", JsonPrimitive(marks), marks == base?.marks)
        part("race", JsonPrimitive(race.name), race == base?.race)
        part("raceId", JsonPrimitive(raceId.orEmpty()), raceId == base?.raceId)
    }

    companion object {
        val INTERVALS = listOf(30, 60, 120)
        /** The approved starting point; "Restore standard settings" returns to it. */
        val STANDARD = WidgetSetup()

        fun fixed(page: WidgetPage, base: WidgetSetup = STANDARD) =
            base.copy(mode = WidgetMode.FIXED, pages = listOf(page))

        /**
         * Reads what this version understands and keeps [base] for the rest: a choice added by a
         * newer version, or a damaged value, never blanks a widget.
         */
        fun decode(value: JsonObject, base: WidgetSetup = STANDARD): WidgetSetup {
            fun text(name: String) = (value[name] as? JsonPrimitive)?.contentOrNull
            fun flag(name: String, other: Boolean) =
                (value[name] as? JsonPrimitive)?.booleanOrNull ?: other
            val pages =
                (value["pages"] as? JsonArray)
                    ?.mapNotNull { item ->
                        WidgetPage.entries.firstOrNull {
                            it.name == (item as? JsonPrimitive)?.contentOrNull
                        }
                    }
                    ?.distinct()
                    ?.takeIf { it.isNotEmpty() } ?: base.pages
            val mode = WidgetMode.entries.firstOrNull { it.name == text("mode") } ?: base.mode
            return WidgetSetup(
                when {
                    mode != WidgetMode.FIXED && pages.size < 2 -> WidgetMode.FIXED
                    else -> mode
                },
                if (mode == WidgetMode.FIXED) pages.take(1) else pages,
                text("minutes")?.toIntOrNull()?.takeIf { it in INTERVALS } ?: base.minutes,
                WidgetStyle.entries.firstOrNull { it.name == text("style") } ?: base.style,
                flag("appColours", base.appColours),
                WidgetAppearance.entries.firstOrNull { it.name == text("appearance") }
                    ?: base.appearance,
                flag("simple", base.simple),
                flag("arrows", base.arrows),
                flag("marks", base.marks),
                WidgetRaceChoice.entries.firstOrNull { it.name == text("race") } ?: base.race,
                if ("raceId" in value)
                    text("raceId")?.takeIf { it.isNotBlank() && it.length <= 200 }
                else base.raceId,
            )
        }
    }
}

/** The standard setup and the iPhone's named ones. Portable, so they are part of backups. */
data class WidgetSetups(
    val standard: WidgetSetup = WidgetSetup.STANDARD,
    val named: List<Named> = emptyList(),
) {
    data class Named(val id: String, val name: String, val setup: WidgetSetup)

    fun encode(): String =
        buildJsonObject {
                put("version", 1)
                put("standard", standard.encode())
                put("named", namedJson())
            }
            .toString()

    internal fun namedJson(): JsonArray = buildJsonArray {
        named.forEach {
            addJsonObject {
                put("id", it.id)
                put("name", it.name)
                put("setup", it.setup.encode())
            }
        }
    }

    companion object {
        const val KEY = "widgets.setups"
        const val MAX_NAMED = 12
        const val MAX_NAME = 40

        fun decode(text: String?): WidgetSetups =
            runCatching {
                    val root =
                        Json.parseToJsonElement(JsonDepth.check(requireNotNull(text))).jsonObject
                    of(root)
                }
                .getOrDefault(WidgetSetups())

        internal fun of(root: JsonObject): WidgetSetups =
            WidgetSetups(
                (root["standard"] as? JsonObject)?.let { WidgetSetup.decode(it) }
                    ?: WidgetSetup.STANDARD,
                (root["named"] as? JsonArray)
                    .orEmpty()
                    .mapNotNull { item ->
                        val row = item as? JsonObject ?: return@mapNotNull null
                        val id = (row["id"] as? JsonPrimitive)?.contentOrNull.orEmpty()
                        val name = (row["name"] as? JsonPrimitive)?.contentOrNull.orEmpty()
                        if (id.isBlank() || id.length > 100 || name.isBlank()) null
                        else
                            Named(
                                id,
                                name.take(MAX_NAME),
                                (row["setup"] as? JsonObject)?.let { WidgetSetup.decode(it) }
                                    ?: WidgetSetup.STANDARD,
                            )
                    }
                    .distinctBy { it.id }
                    .take(MAX_NAMED),
            )

        fun read(settings: SettingsRepository): WidgetSetups = decode(settings.getSetting(KEY))

        fun save(settings: SettingsRepository, setups: WidgetSetups) {
            require(setups.named.size <= MAX_NAMED) { "You can keep up to $MAX_NAMED setups." }
            require(setups.named.all { it.name.isNotBlank() && it.name.length <= MAX_NAME }) {
                "Name the setup, in up to $MAX_NAME characters."
            }
            if (setups == WidgetSetups()) settings.removeSetting(KEY)
            else settings.putSetting(KEY, setups.encode())
        }
    }
}
