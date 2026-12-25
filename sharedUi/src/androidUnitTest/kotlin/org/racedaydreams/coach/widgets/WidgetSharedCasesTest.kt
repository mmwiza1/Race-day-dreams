package org.racedaydreams.coach.widgets

import java.io.File
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.*
import org.racedaydreams.coach.widgets.WidgetMark.*
import org.racedaydreams.coach.widgets.WidgetPage.*
import org.racedaydreams.domain.settings.AccentColour
import org.racedaydreams.domain.settings.ColourDiscipline

/**
 * The iPhone widget cannot use the shared code, so it repeats the page rules in Swift. This writes
 * down what the shared rules decide and say for one file; `TrainingWidgetTests.swift` must agree
 * with every case. After an intended change run with UPDATE_WIDGET_CASES=1 and review the file.
 */
class WidgetSharedCasesTest {
    private val today = LocalDate.of(2026, 12, 23).toEpochDay()

    private fun item(
        sport: WidgetSport,
        title: String,
        figure: String = "",
        detail: String = "",
        context: String = "",
        mark: WidgetMark = PLANNED,
        days: Int = 0,
        id: String? = null,
    ) =
        WidgetItem(
            sport,
            title,
            today + days,
            WidgetDates.text(today + days),
            figure,
            detail,
            context,
            mark,
            id,
        )

    private val run = item(WidgetSport.RUN, "Easy run", "8 km", "5:30–6:00 /km", id = "run-1")
    private val lift =
        item(
            WidgetSport.GYM,
            "Single-arm kettlebell suitcase hold",
            "3 × 35 s / side",
            "6 exercises · ~43 min",
            "Full body",
            id = "gym-1",
        )
    private val climb = item(WidgetSport.CLIMB, "Bouldering", "", "Planned climb")
    private val long = item(WidgetSport.RUN, "Long run", "16 km", "Easy effort", days = 1)

    private fun race(name: String, days: Int, priority: String, window: Int) =
        WidgetScene.Race(
            name,
            name,
            today + days,
            WidgetDates.text(today + days),
            "10 km",
            priority,
            window,
            today - 17,
            12,
        )

    private val snapshot: WidgetSnapshot
        get() {
            val scenes =
                listOf(
                    WidgetScene.Day(listOf(run.copy(mark = DONE), lift, climb), long),
                    WidgetScene.Day(listOf(run)),
                    WidgetScene.Day(listOf(lift.copy(mark = EASED, figure = "2 × 35 s / side"))),
                    WidgetScene.Day(listOf(climb)),
                    WidgetScene.Week(
                        WidgetSport.RUN,
                        "21.4",
                        "km",
                        "of 38 km planned",
                        "of 38 km",
                        21.4,
                        38.0,
                        "2 of 4 runs",
                        "Next run Fri",
                    ),
                    WidgetScene.Week(
                        WidgetSport.GYM,
                        "1",
                        "of 3",
                        "sessions",
                        "of 3",
                        1.0,
                        3.0,
                        "16 working sets",
                        "Lower body today",
                    ),
                    WidgetScene.Climb(
                        "Sat 19 Dec",
                        7,
                        "2 flashes · 1 h 35 min",
                        "Fri 25 Dec",
                        listOf(
                            WidgetScene.Project("a", "Blue arête", "14 attempts"),
                            WidgetScene.Project("b", "V5 project", "6 attempts"),
                        ),
                    ),
                    WidgetScene.Plan(
                        "21–27 Dec",
                        (0..6).map { n ->
                            WidgetScene.Cell(
                                today - 2 + n,
                                "MTWTFSS"[n].toString(),
                                21 + n,
                                when (n) {
                                    0 -> listOf(WidgetSport.GYM to PLANNED)
                                    1 -> listOf(WidgetSport.RUN to PARTLY)
                                    2 -> listOf(WidgetSport.RUN to DONE, WidgetSport.GYM to PLANNED)
                                    4 -> listOf(WidgetSport.CLIMB to PLANNED)
                                    6 -> listOf(WidgetSport.RACE to PLANNED)
                                    else -> emptyList()
                                },
                            )
                        },
                        listOf(
                            lift.copy(date = today - 2),
                            run.copy(mark = DONE),
                            lift,
                            climb.copy(date = today + 2, dateText = WidgetDates.text(today + 2)),
                            item(WidgetSport.RACE, "Winter 10K", "10 km", days = 4),
                        ),
                    ),
                    WidgetScene.Day(listOf(run.copy(mark = DONE)), long),
                    WidgetScene.Day(emptyList(), long, rest = true),
                    WidgetScene.Day(emptyList(), message = "Nothing scheduled", hint = "Open plan"),
                    WidgetScene.Climb("", 0, "", "Fri 25 Dec", emptyList()),
                    WidgetScene.Week(
                        WidgetSport.GYM,
                        "1",
                        "of 2",
                        "sessions",
                        "of 2",
                        1.0,
                        2.0,
                        "Race-specific",
                        "Next session on Fri",
                        "HYROX this week",
                    ),
                )
            val every =
                mapOf(
                    DAY to 0,
                    RUN to 1,
                    STRENGTH to 2,
                    CLIMB to 3,
                    RUN_WEEK to 4,
                    STRENGTH_WEEK to 5,
                    CLIMB_PROGRESS to 6,
                    WEEK_PLAN to 7,
                    HYROX to 2,
                    HYROX_WEEK to 12,
                )
            fun day(
                n: Int,
                pages: Map<WidgetPage, Int>,
                left: List<WidgetPage>,
                after: List<WidgetPage>,
                started: Boolean,
                main: String?,
            ) =
                WidgetSnapshot.Day(
                    today + n,
                    pages,
                    pages[DAY]?.let { scenes[it] as WidgetScene.Day }
                        ?: WidgetScene.Day(emptyList(), message = "Set up", hint = "Open the app"),
                    left,
                    after,
                    started,
                    main,
                )
            val done = listOf(RUN_WEEK, STRENGTH_WEEK)
            return WidgetSnapshot(
                "Europe/London",
                listOf(
                    day(0, every, listOf(DAY, STRENGTH), done, true, "Main 10K"),
                    day(1, every + (DAY to 1), listOf(RUN), done, false, "Main 10K"),
                    day(2, every + (DAY to 8), emptyList(), done, true, "Main 10K"),
                    day(3, every + (DAY to 9), emptyList(), listOf(HYROX_WEEK, DAY), false, null),
                    day(4, mapOf(DAY to 10), emptyList(), emptyList(), false, "Main 10K"),
                    day(5, mapOf(CLIMB_PROGRESS to 11), emptyList(), emptyList(), false, null),
                    day(6, emptyMap(), emptyList(), emptyList(), false, null),
                    day(7, every, listOf(CLIMB), done, false, "Main 10K"),
                ),
                scenes,
                listOf(
                    race("Training 5K", 1, "Training race", 2),
                    race("Main 10K", 7, "Main goal", 14),
                ),
                WidgetSetups(
                    WidgetSetup(pages = WidgetPage.entries.toList()),
                    listOf(
                        WidgetSetups.Named(
                            "turn",
                            "In turn",
                            WidgetSetup(
                                WidgetMode.ROTATING,
                                listOf(RACE, WEEK_PLAN, RUN, CLIMB_PROGRESS),
                                30,
                                WidgetStyle.CLEAR,
                                race = WidgetRaceChoice.NEXT,
                            ),
                        ),
                        WidgetSetups.Named(
                            "race",
                            "One race",
                            WidgetSetup.fixed(RACE)
                                .copy(race = WidgetRaceChoice.ONE, raceId = "Training 5K"),
                        ),
                        WidgetSetups.Named("plan", "Week", WidgetSetup.fixed(WEEK_PLAN)),
                        WidgetSetups.Named("hyrox", "HYROX", WidgetSetup.fixed(HYROX_WEEK)),
                        WidgetSetups.Named("runs", "Runs", WidgetSetup.fixed(RUN_WEEK)),
                    ),
                ),
                mapOf(ColourDiscipline.RUNNING to AccentColour.BLUE),
            )
        }

    @Test
    fun theSwiftRulesAreGivenTheSameAnswers() {
        val snapshot = snapshot
        val noon = today * 86_400 + 12 * 3600
        val cases = buildJsonArray {
            val setups =
                listOf("" to snapshot.setups.standard) +
                    snapshot.setups.named.map { it.id to it.setup }
            for ((id, setup) in setups) for ((n, day) in snapshot.days.withIndex()) for (wide in
                listOf(false, true)) for (choice in listOf("", "hold", "old", "pin")) {
                if (choice.isNotEmpty() && (setup.mode == WidgetMode.FIXED || n > 2)) continue
                val now = noon + n * 86_400L
                val minute = 12 * 60 + n * 30
                val hold =
                    when (choice) {
                        "hold" -> WidgetRules.Hold(RUN, now - 7199, day.date)
                        "old" -> WidgetRules.Hold(RUN, now - 7200, day.date)
                        else -> null
                    }
                val pin = if (choice == "pin") CLIMB_PROGRESS else null
                val shown = WidgetRules.show(snapshot, day, setup, wide, now, minute, hold, pin)
                addJsonObject {
                    put("setup", id)
                    put("date", day.date)
                    put("wide", wide)
                    put("seconds", now)
                    put("minute", minute)
                    hold?.let {
                        put("hold", it.page.name)
                        put("held", it.atSeconds)
                    }
                    pin?.let { put("pin", it.name) }
                    put("page", shown.page.name)
                    put("index", shown.index)
                    put("pages", shown.pages.joinToString(",") { it.name })
                    put("reason", shown.reason)
                    put("spoken", shown.scene.spoken(day.date))
                }
            }
        }
        val palette = buildJsonObject {
            for (colour in AccentColour.entries) for (dark in listOf(false, true)) {
                val t = WidgetPalette.of(colour, dark)
                putJsonArray("${colour.name}${if (dark) ".dark" else ""}") {
                    listOf(t.main, t.soft, t.ink, t.full, t.full2).forEach { add(it and 0xFFFFFF) }
                }
            }
        }
        val text =
            buildJsonObject {
                    put("snapshot", Json.parseToJsonElement(snapshot.encode()))
                    put("cases", cases)
                    put("palette", palette)
                }
                .toString()
                .replace(",{\"setup\"", ",\n{\"setup\"") + "\n"
        val file = File("../iosApp/UITests/widget-snapshot-v2.json")
        if (System.getenv("UPDATE_WIDGET_CASES") == "1") file.writeText(text)
        assertEquals(text, file.readText())
        assertEquals(snapshot, WidgetSnapshot.decode(snapshot.encode()))
    }
}
