package org.racedaydreams.storage

import kotlin.test.*
import kotlinx.serialization.json.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.journeys.*
import org.racedaydreams.domain.journeys.DreamJourney.Status
import org.racedaydreams.domain.support.DreamCourses
import org.racedaydreams.domain.support.DreamRoutes
import org.racedaydreams.domain.time.*

/** 0.44: journeys over real saved runs, on each platform's own SQLite. */
abstract class DreamJourneyRepositoryContract {
    abstract fun database(): SqlDatabase

    private var now = StoredInstant.parse("2027-01-01T08:00:00Z")

    private fun moved(at: Instant, seconds: Long) =
        Instants.ofEpochSecond(at.getEpochSecond() + seconds)

    private inner class App(val db: SqlDatabase) {
        val journeys = SqliteDreamJourneys(db) { now }
        val runs = SqliteActivities(db) { now }
        val backups = SqliteApplicationBackup(db)

        fun run(
            id: String,
            metres: Double?,
            provider: String = "manual",
            at: Instant = now,
        ): String {
            val activity =
                ActivityRecord(
                    if (provider == "manual") "manual:$id" else "$provider:$id",
                    SourceIdentity(provider, id, provider),
                    at,
                    moved(at, 1800),
                    Offsets.ofTotalSeconds(0),
                    null,
                    metres,
                    Durations.ofSeconds(1800),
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
            if (provider == "manual") runs.upsertManualActivity(activity)
            else runs.applyImport(provider, listOf(activity), emptyList(), null)
            return activity.id()
        }

        fun one(id: String = "j") = journeys.progress().first { it.journey.id == id }
    }

    private fun app(block: App.() -> Unit) {
        val db = database()
        try {
            ApplicationSchema.open(db) {
                ApplicationSchema.NewInstallation("2027-01-01T08:00:00Z", "journey-test")
            }
            App(db).block()
        } finally {
            db.close()
        }
    }

    private fun later(days: Int = 1) {
        now = moved(now, days * 86_400L)
    }

    private val london = DreamCourses.current().first { "london" in it.routeId }.routeId
    private val paris = DreamCourses.current().first { "paris" in it.routeId }.routeId

    @Test
    fun runsCarryAJourneyToTheFinishAndNothingElseChanges() = app {
        run("before", 9_000.0)
        later()
        journeys.create("j", london, start = true)
        assertEquals(0.0, one().metres)
        repeat(4) {
            later()
            run("r$it", 10_000.0)
        }
        val untouched = runs.activitySummaries()
        assertEquals(40_000.0, one().metres, 0.001)
        assertEquals(94, one().percent)
        later()
        val last = run("last", 5_000.0)
        val done = one()
        assertEquals(Status.COMPLETED, done.journey.status)
        assertEquals(DreamCourses.METRES, done.metres, 0.001)
        assertEquals(2_805.0, done.shares.last().rest, 0.001)
        assertEquals(5, done.journey.completion!!.runs)
        later()
        run("after", 6_000.0)
        assertEquals(5, one().shares.size)
        assertEquals(
            untouched,
            runs.activitySummaries().filter { it.id() in untouched.map { r -> r.id() } },
        )
        // What was left over goes nowhere until the athlete says so.
        later()
        journeys.create("next", paris, start = true)
        assertEquals(0.0, one("next").metres)
        journeys.include("next", last, move = false)
        assertEquals(2_805.0, one("next").metres, 0.001)
        assertEquals(DreamCourses.METRES, one().metres, 0.001)
    }

    @Test
    fun aCorrectionDeletionAndRestoredRunAreFollowed() = app {
        journeys.create("j", paris, start = true)
        later()
        val a = run("a", 10_000.0)
        later()
        val b = run("b", 5_000.0)
        assertEquals(15_000.0, one().metres, 0.001)
        runs.correctRun(a, 8_000.0, null)
        assertEquals(13_000.0, one().metres, 0.001)
        assertEquals(8_000.0, one().shares.last().before, 0.001)
        val withBoth = backups.encode(now)
        runs.deleteRun(b)
        assertEquals(8_000.0, one().metres, 0.001)
        restore(withBoth)
        assertEquals(13_000.0, one().metres, 0.001)
    }

    @Test
    fun oneRunFromTwoSourcesCountsOnceAndAChoiceHoldsForBoth() = app {
        journeys.create("j", paris, start = true)
        later()
        run("phone", 10_000.0, "rdd")
        run("health", 10_050.0, "hc")
        assertEquals(1, one().shares.size)
        val counted = one().shares.single().run
        assertEquals(2, counted.ids.size)
        journeys.exclude("j", counted.ids.first { it != counted.id })
        assertTrue(one().shares.isEmpty())
        journeys.include("j", counted.id, move = false)
        assertEquals(1, one().shares.size)
        // The same import read again adds nothing.
        run("health", 10_050.0, "hc")
        assertEquals(1, one().shares.size)
    }

    @Test
    fun pausedManualAndUnmeasuredRunsFollowTheChoices() = app {
        journeys.create("j", paris, start = true)
        later()
        journeys.pause("j")
        later()
        val paused = run("paused", 7_000.0)
        assertEquals(0.0, one().metres)
        assertEquals(listOf(paused), journeys.available("j", 50).map { it.run.id })
        journeys.include("j", paused, move = false)
        assertEquals(7_000.0, one().metres, 0.001)
        assertTrue(journeys.available("j", 50).isEmpty())
        journeys.resume("j")
        later()
        val noDistance = run("time only", null)
        assertEquals(7_000.0, one().metres, 0.001)
        assertFailsWith<IllegalArgumentException> { journeys.include("j", noDistance, false) }
        journeys.automatic("j", false)
        later()
        run("unasked", 3_000.0)
        assertEquals(7_000.0, one().metres, 0.001)
    }

    @Test
    fun twoJourneysNeverShareAMetreAndARunCanMove() = app {
        journeys.create("j", paris, start = true)
        later()
        val run = run("a", 10_000.0)
        later()
        journeys.create("k", london, start = true)
        assertEquals(listOf("k"), journeys.all().filter { it.primary }.map { it.id })
        val offered = journeys.available("k", 50).single()
        assertEquals(0.0, offered.left, 0.001)
        assertEquals(listOf("Marathon de Paris"), offered.usedBy)
        val refused =
            assertFailsWith<IllegalArgumentException> { journeys.include("k", run, false) }
        assertEquals("Another journey already uses all of this run.", refused.message)
        assertTrue(journeys.all().first { it.id == "k" }.added.isEmpty())
        journeys.include("k", run, move = true)
        assertEquals(0.0, one("j").metres)
        assertEquals(10_000.0, one("k").metres, 0.001)
        journeys.remove("k")
        assertNotNull(runs.activitySummaries().singleOrNull { it.id() == run })
        assertEquals(listOf("j"), journeys.all().map { it.id })
    }

    @Test
    fun aRunShownOnAJourneyGetsNoSecondCourse() = app {
        val support = SqliteRunningSupportArchives(db, dreamRoutesByDefault = true)
        val assign = { metres: Double, _: Set<String>, begin: DreamRoutes.Begin ->
            assertEquals(DreamRoutes.Begin.START, begin)
            DreamRoutes.Assignment(london, 0.0, metres)
        }
        val before = run("before", 5_000.0)
        assertNotNull(support.dreamAssignment(before, 5_000.0, now, assign))
        assertNotNull(origin(support)["dreamRoute"])
        later()
        journeys.create("j", paris, start = true)
        assertNull(origin(support)["dreamRoute"])
        assertEquals("j", journeys.receiving()!!.journey.id)
        later()
        val during = run("during", 5_000.0)
        assertNull(support.dreamAssignment(during, 5_000.0, now, assign))
        journeys.include("j", before, move = false)
        assertNotNull(support.dreamAssignment(before, 5_000.0, now, assign), "kept for good")
        journeys.pause("j")
        assertNull(journeys.receiving())
        assertNotNull(origin(support)["dreamRoute"])
        support.saveDreamPreferences(
            support.dreamPreferences().copy(begin = DreamRoutes.Begin.RANDOM)
        )
        assertEquals(DreamRoutes.Begin.RANDOM, support.dreamPreferences().begin)
        assertEquals(DreamRoutes.Begin.RANDOM, roundTrip().begin)
    }

    private fun origin(support: SqliteRunningSupportArchives) =
        StoredJson.objectValue(support.recordingOrigin("free", now))

    private fun App.roundTrip(): SqliteRunningSupportArchives.DreamPreferences {
        restore(backups.encode(now))
        return SqliteRunningSupportArchives(db).dreamPreferences()
    }

    @Test
    fun journeysTravelInABackupAndAnOlderBackupHasNone() = app {
        journeys.create("j", paris, start = true)
        later()
        run("a", 10_000.0)
        journeys.exclude("j", "manual:a")
        later()
        run("b", 42_195.0)
        journeys.create("planned", london, start = false)
        val before = journeys.progress()
        assertEquals(Status.COMPLETED, before.first { it.journey.id == "j" }.journey.status)
        val bytes = backups.encode(now)
        journeys.remove("j")
        journeys.remove("planned")
        restore(bytes)
        assertEquals(before, journeys.progress())

        val file = Json.parseToJsonElement(bytes.decodeToString()).jsonObject
        val data = JsonObject(file.getValue("data").jsonObject - "dreamJourneys")
        assertTrue(UserBackupDataJson.decode(data).journeys.isEmpty())
        val section = file.getValue("data").jsonObject.getValue("dreamJourneys").jsonObject
        val rows = section.getValue("journeys").jsonArray
        assertFails {
            DreamJourneysJson.decode(
                JsonObject(section + ("journeys" to JsonArray(rows + rows.first())))
            )
        }
        val unknown = JsonObject(rows.first().jsonObject + ("route" to JsonPrimitive("mars")))
        assertFails {
            DreamJourneysJson.decode(
                JsonObject(section + ("journeys" to JsonArray(listOf(unknown))))
            )
        }
    }

    private fun App.restore(bytes: ByteArray) =
        SqliteApplicationBackupRestore(db) { "00000000-0000-4000-8000-000000000044" }.replace(bytes)

    @Test
    fun aLongHistoryIsReadOnlyWhereAJourneyNeedsIt() = app {
        repeat(60) {
            run("old$it", 5_000.0)
            later()
        }
        val first = run("first", 5_000.0)
        later()
        journeys.create("j", paris, start = true)
        later()
        run("new", 4_000.0)
        assertEquals(4_000.0, one().metres, 0.001)
        assertEquals(2, runs.activitySummariesFrom(moved(now, -2 * 86_400L), emptySet()).size)
        journeys.include("j", first, move = false)
        assertEquals(9_000.0, one().metres, 0.001)
        assertEquals(first, one().shares.first().run.id)
        assertEquals(50, journeys.available("j", 50).size)
    }

    @Test
    fun oneLongRunOrAMixOfEverySourceFinishesACourse() = app {
        journeys.create("one", london, start = true)
        later()
        run("whole", 43_000.0, "hc")
        val once = one("one")
        assertEquals(Status.COMPLETED, once.journey.status)
        assertEquals(1, once.journey.completion!!.runs)
        assertEquals(805.0, once.shares.single().rest, 0.001)

        later()
        journeys.create("mix", paris, start = true)
        // Hand-entered and treadmill runs are both stored as manual; an import may come again.
        for ((index, provider) in listOf("manual", "hc", "healthkit", "manual").withIndex()) {
            later()
            repeat(3) { run("mix$index", 10_000.0, provider) }
        }
        assertEquals(40_000.0, one("mix").metres, 0.001)
        assertEquals(4, one("mix").shares.size)
        // Finishing one course took nothing from it again.
        assertEquals(once, one("one"))
    }
}
