package org.racedaydreams.coach.widgets

import kotlinx.serialization.json.*
import org.racedaydreams.domain.settings.AccentColour
import org.racedaydreams.domain.settings.ColourDiscipline

/**
 * The snapshot file. `iosApp/TrainingWidget/WidgetContract.swift` reads the same names, and both
 * are checked against `widget-snapshot-v2.json` in the tests. A file from 0.23-0.30 still opens as
 * its Today page until the app writes a new one.
 */
internal object WidgetSnapshotJson {
    private const val MAX_TEXT = 200

    fun encode(snapshot: WidgetSnapshot): String =
        buildJsonObject {
                put("version", WidgetSnapshot.VERSION)
                put("zone", snapshot.zone)
                putJsonArray("days") {
                    snapshot.days.forEach { day ->
                        addJsonObject {
                            put("date", day.date)
                            putJsonObject("pages") {
                                day.pages.forEach { (page, index) -> put(page.name, index) }
                            }
                            // Normally the DAY page itself; only written when that is missing.
                            if (WidgetPage.DAY !in day.pages) put("idle", scene(day.idle))
                            put("left", names(day.left))
                            put("after", names(day.after))
                            put("started", day.started)
                            day.mainRace?.let { put("mainRace", it) }
                        }
                    }
                }
                put("scenes", JsonArray(snapshot.scenes.map(::scene)))
                put("races", JsonArray(snapshot.races.map(::scene)))
                put("standard", snapshot.setups.standard.encode())
                put("named", snapshot.setups.namedJson())
                putJsonObject("accents") {
                    snapshot.accents.forEach { (sport, colour) -> put(sport.name, colour.name) }
                }
            }
            .toString()

    private fun names(pages: List<WidgetPage>) = JsonArray(pages.map { JsonPrimitive(it.name) })

    private fun JsonObjectBuilder.text(name: String, value: String) {
        if (value.isNotEmpty()) put(name, value.take(MAX_TEXT))
    }

    private fun item(item: WidgetItem): JsonObject = buildJsonObject {
        put("sport", item.sport.name)
        put("title", item.title.take(MAX_TEXT))
        put("date", item.date)
        put("dateText", item.dateText)
        text("figure", item.figure)
        text("detail", item.detail)
        text("context", item.context)
        if (item.mark != WidgetMark.PLANNED) put("mark", item.mark.name)
        item.id?.let { put("id", it) }
    }

    private fun scene(scene: WidgetScene): JsonObject = buildJsonObject {
        when (scene) {
            is WidgetScene.Day -> {
                put("kind", "day")
                put("items", JsonArray(scene.items.map(::item)))
                scene.next?.let { put("next", item(it)) }
                text("message", scene.message)
                text("hint", scene.hint)
                if (scene.rest) put("rest", true)
            }
            is WidgetScene.Race -> {
                put("kind", "race")
                put("id", scene.id)
                put("name", scene.name.take(MAX_TEXT))
                put("date", scene.date)
                put("dateText", scene.dateText)
                put("distance", scene.distance)
                put("priority", scene.priority)
                put("window", scene.window)
                put("programmeStart", scene.programmeStart)
                put("programmeWeeks", scene.programmeWeeks)
            }
            is WidgetScene.Week -> {
                put("kind", "week")
                put("sport", scene.sport.name)
                put("done", scene.done)
                text("unit", scene.unit)
                text("target", scene.target)
                text("brief", scene.brief)
                put("value", scene.value)
                put("of", scene.of)
                text("sessions", scene.sessions)
                text("next", scene.next)
                text("title", scene.title)
            }
            is WidgetScene.Plan -> {
                put("kind", "plan")
                put("title", scene.title)
                putJsonArray("cells") {
                    scene.cells.forEach { cell ->
                        addJsonObject {
                            put("date", cell.date)
                            put("letter", cell.letter)
                            put("number", cell.number)
                            putJsonArray("marks") {
                                cell.marks.forEach { (sport, mark) ->
                                    addJsonObject {
                                        put("sport", sport.name)
                                        put("mark", mark.name)
                                    }
                                }
                            }
                        }
                    }
                }
                put("items", JsonArray(scene.items.map(::item)))
            }
            is WidgetScene.Climb -> {
                put("kind", "climb")
                text("last", scene.last)
                put("sends", scene.sends)
                text("detail", scene.detail)
                text("next", scene.next)
                putJsonArray("projects") {
                    scene.projects.forEach {
                        addJsonObject {
                            put("id", it.id)
                            put("name", it.name)
                            put("attempts", it.attempts)
                        }
                    }
                }
            }
        }
    }

    fun decode(text: String): WidgetSnapshot {
        require(text.length <= WidgetSnapshot.MAX_BYTES)
        val root = Json.parseToJsonElement(text).jsonObject
        if (root.number("version") == TrainingWidget.VERSION.toLong())
            return upgraded(TrainingWidget.decode(text))
        require(root.number("version") == WidgetSnapshot.VERSION.toLong())
        val scenes = root.list("scenes").map { readScene(it.jsonObject) }
        val days =
            root.list("days").map { element ->
                val day = element.jsonObject
                val pages =
                    day.getValue("pages").jsonObject.entries.associate { (page, index) ->
                        WidgetPage.valueOf(page) to
                            index.jsonPrimitive.int.also { require(it in scenes.indices) }
                    }
                WidgetSnapshot.Day(
                    day.number("date"),
                    pages,
                    (pages[WidgetPage.DAY]?.let(scenes::get)
                        ?: readScene(day.getValue("idle").jsonObject))
                        as WidgetScene.Day,
                    day.pages("left"),
                    day.pages("after"),
                    day.flag("started"),
                    day.text("mainRace").ifEmpty { null },
                )
            }
        require(days.size == WidgetSnapshot.DAYS)
        require(days.zipWithNext().all { (first, next) -> next.date == first.date + 1 })
        val zone = root.text("zone")
        require(zone.isNotBlank())
        return WidgetSnapshot(
            zone,
            days,
            scenes,
            root.list("races").map { readScene(it.jsonObject) as WidgetScene.Race },
            WidgetSetups.of(root),
            root["accents"]
                ?.jsonObject
                .orEmpty()
                .mapNotNull { (sport, colour) ->
                    val discipline = ColourDiscipline.entries.firstOrNull { it.name == sport }
                    val accent =
                        AccentColour.entries.firstOrNull { it.name == colour.jsonPrimitive.content }
                    if (discipline == null || accent == null) null else discipline to accent
                }
                .toMap(),
        )
    }

    private fun JsonObject.list(name: String): JsonArray =
        getValue(name).jsonArray.also { require(it.size <= 200) }

    private fun JsonObject.number(name: String): Long = getValue(name).jsonPrimitive.long

    private fun JsonObject.flag(name: String) = this[name]?.jsonPrimitive?.boolean ?: false

    private fun JsonObject.text(name: String): String =
        this[name]?.jsonPrimitive?.content.orEmpty().also { require(it.length <= 256) }

    private fun JsonObject.pages(name: String) =
        list(name).map { WidgetPage.valueOf(it.jsonPrimitive.content) }

    private fun readItem(item: JsonObject) =
        WidgetItem(
            WidgetSport.valueOf(item.text("sport")),
            item.text("title"),
            item.number("date"),
            item.text("dateText"),
            item.text("figure"),
            item.text("detail"),
            item.text("context"),
            item["mark"]?.let { WidgetMark.valueOf(it.jsonPrimitive.content) }
                ?: WidgetMark.PLANNED,
            item.text("id").ifEmpty { null },
        )

    private fun readScene(scene: JsonObject): WidgetScene =
        when (scene.text("kind")) {
            "day" ->
                WidgetScene.Day(
                    scene.list("items").map { readItem(it.jsonObject) },
                    scene["next"]?.let { readItem(it.jsonObject) },
                    scene.text("message"),
                    scene.text("hint"),
                    scene.flag("rest"),
                )
            "race" ->
                WidgetScene.Race(
                    scene.text("id"),
                    scene.text("name"),
                    scene.number("date"),
                    scene.text("dateText"),
                    scene.text("distance"),
                    scene.text("priority"),
                    scene.number("window").toInt(),
                    scene.number("programmeStart"),
                    scene.number("programmeWeeks").toInt(),
                )
            "week" ->
                WidgetScene.Week(
                    WidgetSport.valueOf(scene.text("sport")),
                    scene.text("done"),
                    scene.text("unit"),
                    scene.text("target"),
                    scene.text("brief"),
                    scene.getValue("value").jsonPrimitive.double,
                    scene.getValue("of").jsonPrimitive.double,
                    scene.text("sessions"),
                    scene.text("next"),
                    scene.text("title"),
                )
            "plan" ->
                WidgetScene.Plan(
                    scene.text("title"),
                    scene.list("cells").map { element ->
                        val cell = element.jsonObject
                        WidgetScene.Cell(
                            cell.number("date"),
                            cell.text("letter"),
                            cell.number("number").toInt(),
                            cell.list("marks").map {
                                val mark = it.jsonObject
                                WidgetSport.valueOf(mark.text("sport")) to
                                    WidgetMark.valueOf(mark.text("mark"))
                            },
                        )
                    },
                    scene.list("items").map { readItem(it.jsonObject) },
                )
            "climb" ->
                WidgetScene.Climb(
                    scene.text("last"),
                    scene.number("sends").toInt(),
                    scene.text("detail"),
                    scene.text("next"),
                    scene.list("projects").map {
                        val project = it.jsonObject
                        WidgetScene.Project(
                            project.text("id"),
                            project.text("name"),
                            project.text("attempts"),
                        )
                    },
                )
            else -> throw IllegalArgumentException("Unknown widget page.")
        }

    /** What a widget placed before 0.31 already knew: today and the next session. */
    private fun upgraded(old: TrainingWidget.Snapshot): WidgetSnapshot {
        val scenes = mutableListOf<WidgetScene>()
        val days =
            old.days.map { day ->
                val items =
                    day.cards.map { card ->
                        WidgetItem(
                            when (card.discipline) {
                                TrainingWidget.Discipline.RUNNING -> WidgetSport.RUN
                                TrainingWidget.Discipline.STRENGTH -> WidgetSport.GYM
                                else -> WidgetSport.CLIMB
                            },
                            card.signature ?: card.title,
                            card.date,
                            WidgetDates.text(card.date),
                            card.principal,
                            card.detail,
                            if (card.signature != null) card.title else "",
                            id = card.id,
                        )
                    }
                val today = items.filter { it.date == day.date }
                val next = items.firstOrNull { it.date > day.date }
                val scene =
                    if (today.isNotEmpty()) WidgetScene.Day(today, next)
                    else
                        WidgetScene.Day(
                            emptyList(),
                            next,
                            if (day.status == TrainingWidget.Status.REST) "" else day.status.title,
                            day.status.detail,
                            day.status == TrainingWidget.Status.REST,
                        )
                scenes += scene
                WidgetSnapshot.Day(day.date, mapOf(WidgetPage.DAY to scenes.lastIndex), scene)
            }
        return WidgetSnapshot(old.zone, days, scenes)
    }
}
