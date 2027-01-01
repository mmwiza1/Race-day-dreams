package org.racedaydreams.domain.journeys

import kotlin.test.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.journeys.DreamJourney.Status
import org.racedaydreams.domain.support.*
import org.racedaydreams.domain.time.*

class DreamJourneysTest {
    private val london = "london-2026-geo-v1"
    private val berlin = "berlin-2014-geo-v1"

    private fun at(hour: Long) = Instants.ofEpochSecond(1_800_000_000 + hour * 3600)

    private fun run(
        id: String,
        hour: Long,
        km: Double?,
        provider: String = "manual",
        origin: String? = null,
    ) =
        ActivityRecord(
            id,
            SourceIdentity(provider, id, origin),
            at(hour),
            Instants.ofEpochSecond(at(hour).getEpochSecond() + 1800),
            null,
            null,
            km?.let { it * 1000 },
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

    private fun runs(vararg records: ActivityRecord) = JourneyEligibility.runs(records.toList())

    private fun begun(route: String = london, id: String = "a", hour: Long = 0) =
        DreamJourneys.create(emptyList(), id, route, at(hour), true)

    private fun List<JourneyProgress>.of(id: String) = first { it.journey.id == id }

    @Test
    fun theBriefsOwnExampleAddsUp() {
        val p =
            DreamJourneys.progress(
                    begun(),
                    runs(run("1", 1, 5.0), run("2", 30, 8.0), run("3", 60, 10.0)),
                )
                .single()
        assertEquals(23_000.0, p.metres)
        assertEquals(19_195.0, p.remaining)
        assertEquals(54, p.percent)
        assertEquals(listOf(0.0, 5_000.0, 13_000.0), p.shares.map { it.before })
        assertEquals("Canary Wharf", p.next?.label)
    }

    @Test
    fun onlyRunsFromTheMomentItStartedCountUnaskedAndOldOnesWhenAdded() {
        val all = runs(run("old", -10, 6.0), run("new", 1, 5.0))
        val journeys = begun()
        assertEquals(5_000.0, DreamJourneys.progress(journeys, all).single().metres)
        val with = DreamJourneys.include(journeys, "a", all.first { it.id == "old" }, at(2))
        assertEquals(
            listOf("old", "new"),
            DreamJourneys.progress(with, all).single().shares.map { it.run.id },
        )
        val without = DreamJourneys.exclude(with, "a", all.first { it.id == "old" })
        assertEquals(5_000.0, DreamJourneys.progress(without, all).single().metres)
    }

    @Test
    fun editingDeletingAndRestoringARunAlwaysGivesTheSameAnswer() {
        val journeys = begun()
        fun metres(vararg r: ActivityRecord) =
            DreamJourneys.progress(journeys, runs(*r)).single().metres
        val a = run("1", 1, 5.0)
        val b = run("2", 2, 8.0)
        assertEquals(13_000.0, metres(a, b))
        assertEquals(12_200.0, metres(a, b.copy(distanceMetres = 7_200.0)))
        assertEquals(5_000.0, metres(a))
        assertEquals(13_000.0, metres(b, a), "a restored run, read in another order")
        assertEquals(5_000.0, metres(a, run("2", 2, null)), "time only has no distance to count")
        assertEquals(5_000.0, metres(a, run("2", 2, 0.0)))
    }

    @Test
    fun oneRunFromTwoSourcesCountsOnceAndAChoiceHoldsForBoth() {
        val phone = run("gps", 1, 10.0, "rdd")
        val watch = run("watch", 1, 10.3, "health-connect", "com.watch")
        val both = runs(phone, watch)
        assertEquals(1, both.size)
        val journeys = begun()
        assertEquals(10_000.0, DreamJourneys.progress(journeys, both).single().metres)
        // Left out while only the watch had it; the phone's record arrives later.
        val left = DreamJourneys.exclude(journeys, "a", runs(watch).single())
        assertEquals(0.0, DreamJourneys.progress(left, both).single().metres)
        val back = DreamJourneys.include(left, "a", both.single(), at(3))
        assertEquals(10_000.0, DreamJourneys.progress(back, both).single().metres)
    }

    @Test
    fun aPausedJourneyReceivesNothingUntilItGoesOn() {
        var j = begun()
        j = DreamJourneys.pause(j, "a", at(10))
        j = DreamJourneys.resume(j, "a", at(20))
        val all = runs(run("before", 5, 5.0), run("during", 15, 6.0), run("after", 25, 7.0))
        assertEquals(
            listOf("before", "after"),
            DreamJourneys.progress(j, all).single().shares.map { it.run.id },
        )
        val manual = DreamJourneys.automatic(j, "a", at(30), false)
        assertEquals(
            12_000.0,
            DreamJourneys.progress(manual, all + runs(run("later", 35, 9.0))).single().metres,
        )
    }

    @Test
    fun theCourseEndsAtItsOwnDistanceAndTheRestIsNeverMovedSilently() {
        val all = runs(run("1", 1, 40.0), run("2", 2, 5.0), run("3", 3, 4.0))
        var j = DreamJourneys.completed(DreamJourneys.progress(begun(), all))
        val done = DreamJourneys.progress(j, all).single()
        assertEquals(Status.COMPLETED, done.journey.status)
        assertEquals(DreamCourses.METRES, done.metres)
        assertEquals(100, done.percent)
        assertEquals(2_195.0, done.shares.last().metres)
        assertEquals(2_805.0, done.shares.last().rest)
        assertEquals(5_000.0, done.shares.last().run.metres, "the run keeps its own distance")
        assertEquals(DreamJourney.Completion(at(1), at(2), 2), done.journey.completion)
        assertFalse(done.journey.primary)
        // A new journey takes nothing of it by itself, and only the rest when asked.
        j = DreamJourneys.create(j, "b", berlin, at(4), true)
        assertEquals(0.0, DreamJourneys.progress(j, all).of("b").metres)
        j = DreamJourneys.include(j, "b", all.first { it.id == "2" }, at(5))
        assertEquals(2_805.0, DreamJourneys.progress(j, all).of("b").metres, 0.001)
        assertEquals(DreamCourses.METRES, DreamJourneys.progress(j, all).of("a").metres)
    }

    @Test
    fun aLaterCorrectionIsExplainedAndTheHistoryStays() {
        val first = run("1", 1, 40.0)
        val all = runs(first, run("2", 2, 5.0), run("3", 3, 9.0))
        val j = DreamJourneys.completed(DreamJourneys.progress(begun(), all))
        val corrected =
            runs(first.copy(distanceMetres = 30_000.0), run("2", 2, 5.0), run("3", 3, 9.0))
        val after = DreamJourneys.progress(j, corrected).single()
        assertEquals(35_000.0, after.metres, "a run after the finish does not fill the gap")
        assertTrue(after.changedSinceCompletion)
        assertEquals(j, DreamJourneys.completed(listOf(after)), "the completion is kept as it was")
        val on = DreamJourneys.carryOn(j, "a", at(9))
        assertEquals(Status.ACTIVE, on.single().status)
        assertNotNull(on.single().completion)
        val finished =
            DreamJourneys.completed(DreamJourneys.progress(on, corrected + runs(run("4", 10, 8.0))))
                .single()
        assertEquals(DreamJourney.Completion(at(1), at(10), 3), finished.completion)
    }

    @Test
    fun oneJourneyIsMainAndNoRunIsUsedTwice() {
        var j = begun()
        j = DreamJourneys.create(j, "b", berlin, at(10), true)
        assertEquals(listOf("b"), j.filter { it.primary }.map { it.id })
        val all = runs(run("1", 5, 12.0), run("2", 15, 7.0))
        val p = DreamJourneys.progress(j, all)
        assertEquals(12_000.0, p.of("a").metres)
        assertEquals(7_000.0, p.of("b").metres)
        // Adding a used run gives nothing; moving it takes it from the other.
        val asked = DreamJourneys.include(j, "b", all[0], at(20))
        assertEquals(12_000.0, DreamJourneys.progress(asked, all).of("a").metres)
        assertEquals(7_000.0, DreamJourneys.progress(asked, all).of("b").metres)
        val moved =
            DreamJourneys.progress(DreamJourneys.include(j, "b", all[0], at(20), move = true), all)
        assertEquals(0.0, moved.of("a").metres)
        assertEquals(19_000.0, moved.of("b").metres)
        assertEquals("b", DreamJourneys.remove(j, "a").single().id)
    }

    @Test
    fun whateverHappensNoMetreIsCreatedOrUsedTwice() {
        val random = kotlin.random.Random(44)
        repeat(300) {
            var j = emptyList<DreamJourney>()
            val records =
                (0 until 25).map {
                    run("r$it", random.nextLong(0, 200), random.nextDouble(0.5, 32.0))
                }
            val all = runs(*records.distinctBy { it.start() }.toTypedArray())
            for (step in 0 until 30) {
                val now = at(step * 7L)
                val id = j.randomOrNull(random)?.id
                j =
                    runCatching {
                            when (random.nextInt(9)) {
                                0,
                                1 ->
                                    DreamJourneys.create(
                                        j,
                                        "j$step",
                                        listOf(london, berlin).random(random),
                                        now,
                                        true,
                                    )
                                2 -> DreamJourneys.pause(j, id!!, now)
                                3 -> DreamJourneys.resume(j, id!!, now)
                                4 ->
                                    DreamJourneys.include(
                                        j,
                                        id!!,
                                        all.random(random),
                                        now,
                                        random.nextBoolean(),
                                    )
                                5 -> DreamJourneys.exclude(j, id!!, all.random(random))
                                6 -> DreamJourneys.primary(j, id!!, now)
                                7 -> DreamJourneys.archive(j, id!!, now)
                                else -> DreamJourneys.unarchive(j, id!!, now)
                            }
                        }
                        .getOrDefault(j)
                j = DreamJourneys.completed(DreamJourneys.progress(j, all))
                assertTrue(j.count { it.primary } <= 1)
                assertTrue(j.count { it.open.lastOrNull()?.let { w -> w.to == null } == true } <= 1)
                val p = DreamJourneys.progress(j, all)
                assertEquals(p, DreamJourneys.progress(j, all.shuffled(random)))
                for (one in p) assertTrue(one.metres <= DreamCourses.METRES + 0.001)
                for (r in all) assertTrue(
                    p.sumOf { one ->
                        one.shares.filter { it.run.id == r.id }.sumOf { it.metres }
                    } <= r.metres + 0.001
                )
            }
        }
    }

    @Test
    fun milestonesAreSaidOnceByTheRunThatPassedThem() {
        val all = runs(run("1", 1, 10.0), run("2", 2, 10.5), run("3", 3, 25.0))
        val p = DreamJourneys.progress(begun(), all).single()
        assertEquals(
            listOf(
                emptyList(),
                listOf("A quarter of the course", "Cutty Sark", "Tower Bridge"),
                listOf(
                    "Halfway",
                    "Canary Wharf",
                    "Three quarters of the course",
                    "Big Ben",
                    "The finish",
                ),
            ),
            p.shares.map { JourneyProgress.reached(p.course, it) },
        )
    }

    @Test
    fun nothingImpossibleIsAccepted() {
        assertFailsWith<IllegalArgumentException> {
            DreamJourneys.create(emptyList(), "a", "london-historical-geo-v1", at(0), true)
        }
        assertFailsWith<IllegalArgumentException> { DreamJourneys.pause(emptyList(), "a", at(0)) }
        assertFailsWith<IllegalArgumentException> { DreamJourneys.start(begun(), "a", at(1)) }
        val planned = DreamJourneys.create(emptyList(), "a", london, at(0), false)
        assertEquals(0.0, DreamJourneys.progress(planned, runs(run("1", 1, 5.0))).single().metres)
        assertFailsWith<IllegalArgumentException> {
            DreamJourneys.include(planned, "a", runs(run("1", 1, 5.0)).single(), at(2))
        }
    }

    @Test
    fun aClockThatWentBackNeverMakesTwoJourneysReceive() {
        val j = DreamJourneys.create(begun(hour = 10), "b", berlin, at(5), true)
        assertEquals(at(10), j.first { it.id == "b" }.open.single().from)
    }
}
