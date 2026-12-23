package org.racedaydreams.coach.widgets

import kotlin.test.*

class WidgetRulesTest {
    private val today = 20_000L
    private val run = WidgetItem(WidgetSport.RUN, "Easy run", today, "Wed", "8 km", id = "run")
    private val lift = WidgetItem(WidgetSport.GYM, "Squat", today, "Wed", "3 × 8", id = "lift")
    private val all = WidgetSetup(pages = WidgetPage.entries.toList(), race = WidgetRaceChoice.MAIN)

    private fun snapshot(
        left: List<WidgetPage> = emptyList(),
        after: List<WidgetPage> = emptyList(),
        started: Boolean = false,
        races: List<WidgetScene.Race> = emptyList(),
        missing: Set<WidgetPage> = emptySet(),
    ): WidgetSnapshot {
        val scene = WidgetScene.Day(listOf(run, lift))
        return WidgetSnapshot(
            "UTC",
            (0L until WidgetSnapshot.DAYS).map {
                WidgetSnapshot.Day(
                    today + it,
                    (WidgetPage.entries - WidgetPage.RACE - missing).associateWith { 0 },
                    scene,
                    left,
                    after,
                    started,
                    races.firstOrNull()?.id,
                )
            },
            listOf(scene),
            races,
        )
    }

    private fun race(id: String, inDays: Int, window: Int) =
        WidgetScene.Race(id, id, today + inDays, "Sun", "10 km", "Main goal", window)

    private fun show(
        snapshot: WidgetSnapshot,
        setup: WidgetSetup = all,
        minute: Int = 600,
        now: Long = 1_000_000,
        hold: WidgetRules.Hold? = null,
        pinned: WidgetPage? = null,
        wide: Boolean = true,
    ) = WidgetRules.show(snapshot, snapshot.days[0], setup, wide, now, minute, hold, pinned)

    @Test
    fun smartFollowsTheDayInAFixedOrder() {
        val soon = race("goal", 5, WidgetRules.MAIN_RACE_DAYS)
        val left = listOf(WidgetPage.RUN, WidgetPage.DAY)
        assertEquals(
            WidgetPage.RACE,
            show(snapshot(left, races = listOf(race("goal", 0, 14)))).page,
        )
        val training = show(snapshot(left, races = listOf(soon)))
        assertEquals(WidgetPage.RUN, training.page)
        assertEquals("Showing this because: This is next today.", training.reason)
        assertTrue("more to do" in show(snapshot(left, started = true)).reason)
        val done = listOf(WidgetPage.STRENGTH_WEEK)
        assertEquals(
            WidgetPage.RACE,
            show(snapshot(after = done, started = true, races = listOf(soon))).page,
        )
        assertEquals(WidgetPage.STRENGTH_WEEK, show(snapshot(after = done, started = true)).page)
        val rest = show(snapshot(after = listOf(WidgetPage.DAY)))
        assertEquals("Showing this because: Today is a rest day.", rest.reason)
        assertEquals(WidgetPage.DAY, show(snapshot()).page)
        assertEquals(show(snapshot(left)), show(snapshot(left)))
    }

    @Test
    fun raceLimitsAreTheApprovedOnes() {
        assertEquals(
            listOf(14, 7, 2),
            listOf(
                WidgetRules.MAIN_RACE_DAYS,
                WidgetRules.IMPORTANT_RACE_DAYS,
                WidgetRules.TRAINING_RACE_DAYS,
            ),
        )
        val setup = all.copy(pages = listOf(WidgetPage.DAY, WidgetPage.RACE))
        for (limit in listOf(14, 7, 2)) {
            fun page(days: Int) =
                show(snapshot(races = listOf(race("goal", days, limit))), setup).page
            assertEquals(WidgetPage.RACE, page(limit))
            assertEquals(WidgetPage.DAY, page(limit + 1))
        }
    }

    @Test
    fun smartNeverShowsAPageThatWasNotChosenOrHasNothing() {
        val setup = all.copy(pages = listOf(WidgetPage.RUN_WEEK, WidgetPage.STRENGTH))
        val left = listOf(WidgetPage.RUN, WidgetPage.DAY)
        assertEquals(WidgetPage.RUN_WEEK, show(snapshot(left), setup).page)
        val shown = show(snapshot(left, missing = setOf(WidgetPage.RUN_WEEK)), setup)
        assertEquals(listOf(WidgetPage.STRENGTH), shown.pages)
        val nothing = show(snapshot(missing = setup.pages.toSet()), setup)
        assertEquals(WidgetPage.DAY, nothing.page)
        assertFalse(WidgetPage.WEEK_PLAN in show(snapshot(), wide = false).pages)
    }

    @Test
    fun rotationKeepsTheOrderAndSkipsMissedTurns() {
        val order = listOf(WidgetPage.RACE, WidgetPage.CLIMB, WidgetPage.RUN, WidgetPage.DAY)
        for (minutes in WidgetSetup.INTERVALS) {
            val setup = WidgetSetup(WidgetMode.ROTATING, order, minutes)
            val ready = order - WidgetPage.RACE
            for (turn in 0..5) for (at in listOf(0, minutes - 1)) assertEquals(
                ready[turn % 3],
                show(snapshot(), setup, turn * minutes + at).page,
            )
            assertEquals(minutes, WidgetRules.minutesToTurn(setup, minutes * 3))
            assertEquals(1, WidgetRules.minutesToTurn(setup, minutes * 3 - 1))
        }
    }

    @Test
    fun aChosenPageStaysTwoHoursOrUntilMidnightAndPinningOutlastsBoth() {
        val setup = all.copy(mode = WidgetMode.ROTATING)
        val hold = WidgetRules.Hold(WidgetPage.CLIMB, 1_000_000, today)
        assertEquals(WidgetPage.CLIMB, show(snapshot(), setup, now = 1_007_199, hold = hold).page)
        val normal = show(snapshot(), setup, now = 1_007_200).page
        assertEquals(normal, show(snapshot(), setup, now = 1_007_200, hold = hold).page)
        // A clock set back never extends a hold, and midnight always ends it.
        assertEquals(normal, show(snapshot(), setup, now = 999_999, hold = hold).page)
        assertFalse(WidgetRules.held(hold, 1_000_060, today + 1))
        val gone = snapshot(missing = setOf(WidgetPage.CLIMB))
        assertNotEquals(WidgetPage.CLIMB, show(gone, setup, hold = hold).page)
        val pinned = show(snapshot(), setup, now = 9_000_000, pinned = WidgetPage.STRENGTH)
        assertEquals(WidgetPage.STRENGTH, pinned.page)
    }

    @Test
    fun arrowsWrapInTheChosenOrder() {
        val order = listOf(WidgetPage.CLIMB, WidgetPage.DAY, WidgetPage.RUN)
        val shown = show(snapshot(), WidgetSetup(pages = order), pinned = WidgetPage.CLIMB)
        assertEquals(WidgetPage.DAY, WidgetRules.step(shown, 1))
        assertEquals(WidgetPage.RUN, WidgetRules.step(shown, -1))
    }

    @Test
    fun racesFollowTheChoiceAndAreNeverSwapped() {
        val main = race("main", 40, 14)
        val next = race("next", 4, 2)
        val load = snapshot(races = listOf(main)).copy(races = listOf(next, main))
        fun page(choice: WidgetRaceChoice, id: String? = null) =
            show(load, WidgetSetup.fixed(WidgetPage.RACE).copy(race = choice, raceId = id)).scene
        assertEquals(main, page(WidgetRaceChoice.MAIN))
        assertEquals(next, page(WidgetRaceChoice.NEXT))
        assertEquals(next, page(WidgetRaceChoice.ONE, "next"))
        val cancelled = page(WidgetRaceChoice.ONE, "cancelled") as WidgetScene.Day
        assertEquals("Choose another race", cancelled.message)
    }
}
