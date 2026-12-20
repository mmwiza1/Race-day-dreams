package org.racedaydreams.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.RecordedWeekAggregation
import org.racedaydreams.domain.activity.RecordingEvidence
import org.racedaydreams.domain.activity.SourceIdentity
import org.racedaydreams.domain.time.*

/** 0.27 PA26-017: impossible imported summaries keep the run but not the distance. */
class ImplausibleImportedSummaryTest {
    private val utc = Offsets.ofTotalSeconds(0)
    private val today = CalendarDates.of(2026, 11, 18)

    private fun run(id: String, provider: String, metres: Double, seconds: Long): ActivityRecord {
        val start = Instants.ofEpochSecond(today.toEpochDay() * 86_400 + 7 * 3600)
        return ActivityRecord(
            id,
            SourceIdentity(provider, id, null),
            start,
            Instants.ofEpochSecond(today.toEpochDay() * 86_400 + 7 * 3600 + seconds),
            utc,
            utc,
            metres,
            Durations.ofSeconds(seconds),
            null,
            null,
            null,
            null,
            null,
            "",
            emptyList(),
            emptyList(),
            null,
            null,
        )
    }

    @Test
    fun aHundredKilometresInTenMinutesIsNotCountedButTheRunIs() {
        val impossible = run("x", "health_connect", 100_000.0, 600)
        val real = run("y", "health_connect", 10_000.0, 3_000)
        assertTrue(RecordingEvidence.implausibleSummary(impossible))
        assertFalse(RecordingEvidence.countsDistance(impossible))
        val week =
            RecordedWeekAggregation.weekly(listOf(impossible, real), today, 1) {
                    CalendarDates.atOffset(it, utc)
                }
                .single()
        assertEquals(2, week.activityCount())
        assertEquals(10_000.0, week.distanceMetres())
        assertEquals(1, week.missingDistanceCount())
    }

    @Test
    fun fastButPossibleImportsAndAppRecordingsAreUnchanged() {
        // A 2:00 /km 1 km effort (8.3 m/s) is unusual, not impossible: it still counts.
        val sprint = run("s", "strava", 1_000.0, 120)
        assertFalse(RecordingEvidence.implausibleSummary(sprint))
        assertTrue(RecordingEvidence.countsDistance(sprint))
        // App recordings without a stored quality are legacy evidence, guarded by sample checks.
        assertFalse(RecordingEvidence.implausibleSummary(run("r", "rdd", 100_000.0, 600)))
    }
}
