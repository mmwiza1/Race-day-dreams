package org.racedaydreams.coach.widgets

/**
 * Which page a widget shows. The rules only choose between facts already in the snapshot; they give
 * no training advice. The iPhone extension follows the same order in `WidgetContract.swift`.
 */
object WidgetRules {
    /** A page chosen with the arrows, on one device and one widget only. */
    data class Hold(val page: WidgetPage, val atSeconds: Long, val day: Long)

    data class Shown(
        val page: WidgetPage,
        val scene: WidgetScene,
        /** Position among the pages that have something to show. */
        val index: Int,
        val pages: List<WidgetPage>,
        val reason: String,
    )

    /** The approved 0.31 product policy. These limits are a choice, not coaching evidence. */
    const val HOLD_SECONDS = 2 * 3600L
    const val MAIN_RACE_DAYS = 14
    const val IMPORTANT_RACE_DAYS = 7
    const val TRAINING_RACE_DAYS = 2

    /** The week plan needs seven columns, so it is skipped on small widgets. */
    fun available(
        snapshot: WidgetSnapshot,
        day: WidgetSnapshot.Day,
        setup: WidgetSetup,
        wide: Boolean,
    ): List<WidgetPage> =
        setup.pages.filter {
            (wide || it != WidgetPage.WEEK_PLAN) && scene(snapshot, day, setup, it) != null
        }

    fun scene(
        snapshot: WidgetSnapshot,
        day: WidgetSnapshot.Day,
        setup: WidgetSetup,
        page: WidgetPage,
    ): WidgetScene? =
        if (page == WidgetPage.RACE) race(snapshot, day, setup) else snapshot.scene(day, page)

    fun race(
        snapshot: WidgetSnapshot,
        day: WidgetSnapshot.Day,
        setup: WidgetSetup,
    ): WidgetScene.Race? =
        when (setup.race) {
            WidgetRaceChoice.NEXT -> snapshot.races.firstOrNull { it.date >= day.date }
            WidgetRaceChoice.MAIN -> snapshot.races.firstOrNull { it.id == day.mainRace }
            WidgetRaceChoice.ONE ->
                snapshot.races.firstOrNull { it.id == setup.raceId && it.date >= day.date }
        }

    /** The first rule whose page is both chosen and available wins. */
    fun smart(
        snapshot: WidgetSnapshot,
        day: WidgetSnapshot.Day,
        setup: WidgetSetup,
        ready: List<WidgetPage>,
    ): Pair<WidgetPage, String>? {
        val race = race(snapshot, day, setup)
        val days = race?.days(day.date)
        return sequence {
                if (days == 0L) yield(WidgetPage.RACE to "It is race day.")
                val why = if (day.started) "You have more to do today." else "This is next today."
                day.left.forEach { yield(it to why) }
                if (race != null && days != null && days in 1..race.window)
                    yield(WidgetPage.RACE to "Your race is close.")
                val after = if (day.started) "Today's training is done." else "Today is a rest day."
                if (day.left.isEmpty()) day.after.forEach { yield(it to after) }
                ready.forEach { yield(it to "It is first in your list.") }
            }
            .firstOrNull { it.first in ready }
    }

    fun show(
        snapshot: WidgetSnapshot,
        day: WidgetSnapshot.Day,
        setup: WidgetSetup,
        wide: Boolean,
        nowSeconds: Long,
        minuteOfDay: Int,
        hold: Hold? = null,
        pinned: WidgetPage? = null,
    ): Shown {
        if (setup.mode == WidgetMode.FIXED) {
            val page = setup.pages.first()
            val scene =
                scene(snapshot, day, setup, page).takeIf { wide || page != WidgetPage.WEEK_PLAN }
            return Shown(page, scene ?: empty(day, setup, page, wide), 0, listOf(page), "")
        }
        val ready = available(snapshot, day, setup, wide)
        val (page, why) =
            when {
                ready.isEmpty() ->
                    return Shown(WidgetPage.DAY, day.idle, 0, listOf(WidgetPage.DAY), "")
                pinned != null && pinned in ready -> pinned to "You chose to keep this page."
                hold != null && held(hold, nowSeconds, day.date) && hold.page in ready ->
                    hold.page to "You chose this page."
                setup.mode == WidgetMode.ROTATING ->
                    ready[(minuteOfDay / setup.minutes) % ready.size] to "It is this page's turn."
                else ->
                    smart(snapshot, day, setup, ready)
                        ?: (ready.first() to "It is first in your list.")
            }
        return Shown(
            page,
            scene(snapshot, day, setup, page)!!,
            ready.indexOf(page),
            ready,
            "Showing this because: $why",
        )
    }

    /** A page chosen by hand stays for two hours or until midnight, whichever is first. */
    fun held(hold: Hold, nowSeconds: Long, today: Long): Boolean =
        hold.day == today && nowSeconds - hold.atSeconds in 0 until HOLD_SECONDS

    /** The page an arrow leads to, wrapping round. */
    fun step(shown: Shown, by: Int): WidgetPage =
        shown.pages[(shown.index + by).mod(shown.pages.size)]

    /** Minutes until the next turn; missed turns are skipped, never caught up. */
    fun minutesToTurn(setup: WidgetSetup, minuteOfDay: Int): Int =
        setup.minutes - minuteOfDay % setup.minutes

    /** A dedicated widget with nothing true to show says so instead of showing something else. */
    fun empty(
        day: WidgetSnapshot.Day,
        setup: WidgetSetup,
        page: WidgetPage,
        wide: Boolean,
    ): WidgetScene =
        when (page) {
            WidgetPage.DAY -> day.idle
            WidgetPage.RUN,
            WidgetPage.RUN_WEEK -> message("No run planned", "Open your running plan")
            WidgetPage.STRENGTH,
            WidgetPage.STRENGTH_WEEK -> message("No strength planned", "Open Strength")
            WidgetPage.HYROX,
            WidgetPage.HYROX_WEEK -> message("No HYROX planned", "Open Strength")
            WidgetPage.CLIMB,
            WidgetPage.CLIMB_PROGRESS -> message("No climbs yet", "Open Bouldering")
            WidgetPage.RACE ->
                if (setup.race == WidgetRaceChoice.ONE)
                    message("Choose another race", "Hold this widget to edit it")
                else message("No race ahead", "Add one in the app")
            WidgetPage.WEEK_PLAN ->
                if (!wide) message("Make this wider", "The week plan needs more room")
                else message("Nothing scheduled", "Open your training plan")
        }

    private fun message(title: String, hint: String) =
        WidgetScene.Day(emptyList(), message = title, hint = hint)
}
