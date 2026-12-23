package preview

import org.junit.Assert.*
import org.junit.Test
import preview.Content.*

class PolicyTest {
    private val all = Content.entries.toList()
    private fun pick(f: Facts, chosen: List<Content> = all) = Policy.smart(f, chosen)?.content

    @Test fun aDayFollowsTheTraining() {
        assertEquals(RUN, pick(Facts(left = listOf(Sport.RUN))))
        assertEquals(DAY, pick(Facts(left = listOf(Sport.RUN, Sport.STRENGTH))))
        assertEquals(DAY, pick(Facts(left = listOf(Sport.STRENGTH), done = listOf(Sport.RUN))))
        assertEquals(STRENGTH_WEEK, pick(Facts(done = listOf(Sport.RUN, Sport.STRENGTH))))
        assertEquals(REST, pick(Facts(restDay = true)))
    }

    @Test fun racesComeFirstOnlyWhenTheyShould() {
        assertEquals(RACE, pick(Facts(left = listOf(Sport.RUN), raceDays = 0)))
        assertEquals(RUN, pick(Facts(left = listOf(Sport.RUN), raceDays = 3)))
        assertEquals(RACE, pick(Facts(done = listOf(Sport.RUN), raceDays = 14)))
        assertEquals(RUN_WEEK, pick(Facts(done = listOf(Sport.RUN), raceDays = 15)))
        assertEquals(RUN_WEEK, pick(Facts(done = listOf(Sport.RUN), raceDays = 8, racePriority = 'B')))
        assertEquals(REST, pick(Facts(restDay = true, raceDays = 3, racePriority = 'C')))
    }

    @Test fun onlyChosenAndAvailableContentIsShown() {
        assertEquals(STRENGTH, pick(Facts(left = listOf(Sport.RUN, Sport.STRENGTH)), listOf(RACE, STRENGTH)))
        assertEquals(RUN_WEEK, pick(Facts(left = listOf(Sport.STRENGTH)), listOf(RUN_WEEK, RACE)))
        assertEquals(RUN_WEEK, pick(Facts(raceDays = 0, available = setOf(RUN_WEEK)), listOf(RACE, RUN_WEEK)))
        assertNull(pick(Facts(available = emptySet())))
        assertNull(pick(Facts(), emptyList()))
    }

    @Test fun everySituationHasOneRepeatableAnswer() {
        val sports = listOf(emptyList(), listOf(Sport.RUN), listOf(Sport.STRENGTH, Sport.CLIMB))
        for (left in sports) for (done in sports) for (rest in listOf(false, true)) for (race in listOf(null, 0, 1, 9, 60)) for (p in "ABC") {
            val f = Facts(left, done, rest, race, p)
            assertEquals(Policy.smart(f, all), Policy.smart(f, all))
            assertNotNull(Policy.smart(f, all))
        }
    }

    @Test fun rotationSkipsEmptyPagesAndManualChoicesHold() {
        val chosen = listOf(RUN, RACE, RUN_WEEK)
        assertEquals(listOf(RUN, RUN, RUN_WEEK, RUN_WEEK, RUN), listOf(0, 59, 60, 119, 120).map { Policy.rotating(chosen, setOf(RUN, RUN_WEEK), it, 60) })
        assertNull(Policy.rotating(chosen, emptySet(), 0, 60))
        assertTrue(Policy.held(RACE, 119, setOf(RACE)))
        assertFalse(Policy.held(RACE, 120, setOf(RACE)))
        assertFalse(Policy.held(RACE, 5, setOf(RUN)))
    }
}
