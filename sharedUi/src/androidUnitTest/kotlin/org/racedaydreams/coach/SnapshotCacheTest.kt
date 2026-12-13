package org.racedaydreams.coach

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.StrengthAnalyticsEngine
import org.racedaydreams.domain.strength.StrengthSession

/**
 * 0.25 Part 8G (F25-33): the shared analytics snapshot is built off the main thread for large
 * histories without stale, duplicate or out-of-order results.
 */
class SnapshotCacheTest {
    private val day = LocalDate.of(2027, 2, 3)
    private val asOf = Instant.parse("2027-02-03T23:00:00Z")

    private fun workout(id: String, kg: Double): StrengthSession =
        StrengthSession(
            id,
            day.atTime(18, 0).toInstant(ZoneOffset.UTC),
            ZoneOffset.UTC,
            Duration.ofMinutes(45),
            null,
            null,
            listOf(
                StrengthSession.ExerciseSets(
                    ExerciseCatalog.definition("bench-press")!!.exercise(),
                    listOf(StrengthSession.SetEntry("$id-1", 5, kg, null, false)),
                )
            ),
        )

    private fun build(sessions: List<StrengthSession>) = {
        StrengthAnalyticsEngine.snapshot(sessions, asOf)
    }

    @BeforeTest fun reset() = SnapshotCache.clear()

    @AfterTest fun tidy() = SnapshotCache.clear()

    @Test
    fun concurrentRequestsForOneInputShareOneBuild() = runBlocking {
        val sessions = listOf(workout("a", 80.0))
        val weights = emptyList<Any>()
        val gate = CountDownLatch(1)
        val slow = {
            gate.await(5, TimeUnit.SECONDS)
            build(sessions)()
        }
        val first = async { SnapshotCache.load(sessions, weights, day, slow) }
        val second = async { SnapshotCache.load(sessions, weights, day, slow) }
        yield()
        gate.countDown()
        assertSame(first.await(), second.await())
        assertEquals(1, SnapshotCache.builds)
        // A refreshed repository read (new list, same workouts) reuses the cached snapshot.
        assertSame(first.await(), SnapshotCache.peek(sessions.toList(), weights, day))
    }

    @Test
    fun aNewerInputSupersedesAnOlderBuildWhichIsNeverCached() = runBlocking {
        val before = listOf(workout("a", 80.0), workout("deleted", 100.0))
        val after = listOf(workout("a", 80.0))
        val weights = emptyList<Any>()
        val gate = CountDownLatch(1)
        var olderResult: Any? = null
        var olderCancelled = false
        val older = launch {
            try {
                olderResult =
                    SnapshotCache.load(before, weights, day) {
                        gate.await(5, TimeUnit.SECONDS)
                        build(before)()
                    }
            } catch (_: CancellationException) {
                olderCancelled = true
            }
        }
        yield()
        // The workout is deleted while the older build runs.
        val current = SnapshotCache.load(after, weights, day, build(after))
        gate.countDown()
        older.join()
        assertNull(olderResult)
        assertEquals(true, olderCancelled)
        assertEquals(2, SnapshotCache.builds)
        assertEquals(1, current.workouts.size)
        assertSame(current, SnapshotCache.peek(after, weights, day))
        assertNull(SnapshotCache.peek(before, weights, day))
    }

    @Test
    fun aChangedDayOrBodyWeightRebuilds() = runBlocking {
        val sessions = listOf(workout("a", 80.0))
        val first = SnapshotCache.load(sessions, emptyList<Any>(), day, build(sessions))
        val nextDay =
            SnapshotCache.load(sessions, emptyList<Any>(), day.plusDays(1), build(sessions))
        assertNotSame(first, nextDay)
        assertNull(SnapshotCache.peek(sessions, listOf("72 kg"), day.plusDays(1)))
        assertEquals(2, SnapshotCache.builds)
    }
}
