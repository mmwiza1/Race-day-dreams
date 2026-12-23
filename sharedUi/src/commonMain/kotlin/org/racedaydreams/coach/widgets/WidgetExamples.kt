package org.racedaydreams.coach.widgets

/** Days to try a setup with in Settings. Only [TODAY] is the person's own; the others say so. */
enum class WidgetExample(val label: String) {
    TODAY("Today"),
    REST("Rest day"),
    RACE("Race week");

    fun apply(snapshot: WidgetSnapshot, today: Long): Pair<WidgetSnapshot, WidgetSnapshot.Day> {
        val own =
            snapshot.days.firstOrNull { it.date == today } ?: WidgetSnapshot.unavailableDay(today)
        if (this == TODAY) return snapshot to own
        val next =
            WidgetItem(
                WidgetSport.RUN,
                "Easy run",
                today + 1,
                WidgetDates.text(today + 1),
                "8 km",
                "Easy effort",
            )
        val rest = WidgetScene.Day(emptyList(), next, rest = true)
        val race =
            WidgetScene.Race(
                "example",
                "Example 10K",
                today + 5,
                WidgetDates.text(today + 5),
                "10 km",
                "Main goal",
                WidgetRules.MAIN_RACE_DAYS,
            )
        val scenes = snapshot.scenes + rest
        val day =
            own.copy(
                pages = own.pages + (WidgetPage.DAY to scenes.lastIndex),
                idle = rest,
                left = emptyList(),
                after = listOf(WidgetPage.DAY),
                started = false,
                mainRace = if (this == RACE) race.id else own.mainRace,
            )
        val races = if (this == RACE) listOf(race) else snapshot.races
        return snapshot.copy(scenes = scenes, races = races) to day
    }
}

enum class WidgetSize(val label: String, val width: Int, val height: Int) {
    SMALL("Small", 158, 180),
    MEDIUM("Medium", 330, 180),
    LARGE("Large", 330, 380);

    companion object {
        fun of(width: Int, height: Int) =
            when {
                width < 244 -> SMALL
                height < 280 -> MEDIUM
                else -> LARGE
            }
    }
}

/** "Smart · Stride" or "Race countdown · Clear". */
fun WidgetSetup.summary(): String {
    val how =
        when (mode) {
            WidgetMode.FIXED -> pages.first().label
            WidgetMode.SMART -> mode.label
            WidgetMode.ROTATING -> "Rotating, about every ${intervalText(minutes)}"
        }
    return "$how · ${style.label}"
}

internal fun intervalText(minutes: Int) =
    when (minutes) {
        30 -> "30 min"
        60 -> "1 hour"
        else -> "${minutes / 60} hours"
    }
