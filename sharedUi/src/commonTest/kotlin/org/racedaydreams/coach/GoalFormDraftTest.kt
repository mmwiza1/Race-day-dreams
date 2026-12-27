package org.racedaydreams.coach

import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.time.DayOfWeek

/** UX26-034: the one goal draft document both platforms keep. */
class GoalFormDraftTest {
    private val draft =
        GoalFormDraft(
            RaceDistance.TEN_K,
            "City \"10K\"",
            "2027-05-16",
            GoalMode.TARGET_TIME,
            "00:4",
            TrainingStrategy.BALANCED,
            setOf(DayOfWeek.TUESDAY, DayOfWeek.SUNDAY),
            "",
            DayOfWeek.SUNDAY,
            setOf(DayOfWeek.MONDAY),
            ScheduleType.FIXED,
            UnitSystem.IMPERIAL,
            event = true,
            step = 2,
        )

    @Test
    fun answersComeBackExactlyAsEnteredIncludingUnfinishedOnes() {
        assertEquals(draft, GoalFormDraft.decode(draft.encode()))
        val blank = draft.copy(raceDate = "2027-0", longRunDay = null, gymDays = emptySet())
        assertEquals(blank, GoalFormDraft.decode(blank.encode()))
    }

    /** Written by Android's `OnboardingDraft.toJson`, for example in a restored backup. */
    @Test
    fun aDraftWrittenByAndroidOpensHere() {
        val android =
            """{"version":1,"step":2,"distance":"HALF_MARATHON","event":true,"raceName":"Spring half","raceDate":"2027-04-11","goalMode":"FINISH","targetTime":"","strategy":"DISTANCE_FIRST","runningDays":["TUESDAY","THURSDAY","SATURDAY"],"runsPerWeek":3,"longRunDay":null,"gymDays":[],"scheduleType":"FLEXIBLE","units":"METRIC"}"""
        val opened = assertNotNull(GoalFormDraft.decode(android))
        assertEquals(RaceDistance.HALF_MARATHON, opened.distance)
        assertEquals("Spring half" to "2027-04-11", opened.raceName to opened.raceDate)
        assertEquals("3", opened.runsPerWeek)
        assertNull(opened.longRunDay)
        assertEquals(3, opened.runningDays.size)
        assertEquals(2, opened.step, "Setup continues at the step that was left")
        assertTrue(opened.event)
    }

    @Test
    fun aDamagedOrUnknownDraftIsIgnored() {
        for (text in
            listOf(
                null,
                "",
                "not json",
                "{}",
                """{"version":2}""",
                """{"version":1}""",
            )) assertNull(GoalFormDraft.decode(text))
        assertNull(GoalFormDraft.decode(draft.encode().replace("TEN_K", "TEN_MILES")))
    }

    @Test
    fun onlyAnUnsavedFirstSetupIsReopened() {
        val left = CoachUiState(loading = false, draft = draft.encode())
        assertTrue(left.goalSetupUnfinished())
        assertFalse(left.copy(loading = true).goalSetupUnfinished())
        assertFalse(left.copy(draft = null).goalSetupUnfinished())
        assertFalse(left.copy(draft = "{}").goalSetupUnfinished())
    }
}
