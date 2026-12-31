package org.racedaydreams.coach.journeys

import java.time.Instant
import kotlin.test.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.racedaydreams.coach.JdbcDatabase
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.SourceIdentity
import org.racedaydreams.domain.journeys.DreamJourney.Status
import org.racedaydreams.domain.support.DreamCourses
import org.racedaydreams.storage.*

/** 0.44: the coordinator both phones use, over real SQLite, and the words of its pages. */
class Journeys044Test {
    private val now = Instant.parse("2027-01-10T08:00:00Z")
    private val london = DreamCourses.current().first { "london" in it.routeId }

    private fun with(block: suspend (Journeys, SqliteActivities) -> Unit) = runBlocking {
        val db = JdbcDatabase("jdbc:sqlite::memory:")
        ApplicationSchema.open(db) { ApplicationSchema.NewInstallation(now.toString(), "test") }
        val scope = CoroutineScope(coroutineContext + Job())
        var ids = 0
        val journeys = Journeys(db, scope, { now }, { "j${++ids}" }, Dispatchers.Unconfined)
        block(journeys, SqliteActivities(db) { now })
        scope.cancel()
    }

    private fun SqliteActivities.add(id: String, days: Long, metres: Double): String {
        val start = now.minusSeconds(days * 86_400)
        upsertManualActivity(
            ActivityRecord(
                "manual:$id",
                SourceIdentity("manual", id, null),
                start,
                start.plusSeconds(3_000),
                null,
                null,
                metres,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                emptyList(),
                emptyList(),
                null,
                null,
            )
        )
        return "manual:$id"
    }

    private suspend fun Journeys.settled() =
        withTimeout(10_000) {
            yield()
            state.first { !it.busy }
        }

    @Test
    fun aRunIsAddedLeftOutAndShownOnlyWhereItCounts() = with { journeys, runs ->
        val run = runs.add("a", 3, 9_000.0)
        var opened: String? = null
        journeys.begin(london.routeId, true) { opened = it }
        journeys.settled()
        assertEquals("j1", opened)
        assertFalse(journeys.state.value.has(run))
        assertEquals(run, journeys.available("j1")!!.single().run.id)
        journeys.include("j1", run, false)
        assertTrue(journeys.settled().has(run))
        assertEquals(9_000.0, journeys.state.value.main!!.metres)
        journeys.exclude("j1", run)
        assertFalse(journeys.settled().has(run))
    }

    @Test
    fun aRefusalIsExplainedAndNothingIsLost() = with { journeys, _ ->
        journeys.begin(london.routeId, true) {}
        journeys.settled()
        journeys.include("j1", "manual:none", false)
        val after = journeys.settled()
        assertEquals("This run is unavailable.", after.error)
        assertEquals(Status.ACTIVE, after.journeys.single().journey.status)
        journeys.reload()
        assertNull(journeys.settled().error)
    }

    @Test
    fun theWordsAgreeWithTheNumbersInBothUnits() = with { journeys, runs ->
        val run = runs.add("a", 3, 9_000.0)
        journeys.begin(london.routeId, true) {}
        journeys.settled()
        journeys.include("j1", run, false)
        val value = journeys.settled().main!!
        assertEquals("9.00 km of 42.195 km · 21%", JourneyText.progress(value, false))
        assertEquals("5.59 mi of 26.22 mi · 21%", JourneyText.progress(value, true))
        assertTrue(JourneyText.next(value, false)!!.startsWith("Next: "))
        val map = JourneyText.map(london, 0.0, value.metres, false)
        assertTrue("up to 9.00 km" in map && "not where you ran" in map, map)
        assertTrue("Nothing is covered yet" in JourneyText.map(london, 0.0, 0.0, false))
        assertTrue("from 9.00 km to 12.00 km" in JourneyText.map(london, 9_000.0, 12_000.0, false))
        assertEquals("less than 0.01 km", JourneyText.distance(3.0, false))
        assertEquals("0.00 km", JourneyText.distance(0.0, false))
    }
}
