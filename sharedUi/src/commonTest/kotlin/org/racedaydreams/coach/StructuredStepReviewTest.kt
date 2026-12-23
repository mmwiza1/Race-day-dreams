package org.racedaydreams.coach

import kotlin.test.*
import org.racedaydreams.coach.activity.RunDetailText
import org.racedaydreams.coach.activity.StructuredStepReview
import org.racedaydreams.domain.WorkoutSegment
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.execution.WorkoutExecutionEngine.Step
import org.racedaydreams.domain.time.*
import org.racedaydreams.storage.SqliteRunningSupportArchives.StructuredRun

/** 0.31 (PM31-04): the planned-step review both platforms show. */
class StructuredStepReviewTest {
    private fun activity(gap: Boolean = false, samples: Boolean = true) =
        ActivityRecord(
            "run",
            SourceIdentity("rdd", "run", null),
            Instants.ofEpochSecond(1_797_000_000),
            Instants.ofEpochSecond(1_797_001_200),
            null,
            null,
            3000.0,
            Durations.ofSeconds(1200),
            null,
            null,
            null,
            null,
            null,
            null,
            if (!samples) emptyList()
            else
                listOf(0L to 0.0, 600L to 1500.0, 1200L to 3000.0).mapIndexed { i, (s, m) ->
                    DistanceSample(Durations.ofSeconds(s), m, null, null, null, gap && i == 1)
                },
            emptyList(),
            null,
            null,
        )

    private val work = Step("Work", WorkoutSegment.Kind.RUN, 1000.0, null, 290.0, 310.0, null)
    private val rest = Step("Rest", WorkoutSegment.Kind.RECOVERY, null, 60_000L, null, null, null)

    private fun event(type: String, step: Int, seconds: Long, metres: Double) =
        StructuredRun.Event(type, step, seconds * 1000, metres)

    private fun run(vararg events: StructuredRun.Event) =
        StructuredRun(
            "workout",
            false,
            listOf(work, rest, work, work),
            events.toList(),
            null,
            null,
            null,
            null,
            null,
        )

    private val recorded =
        run(
            event("STEP_STARTED", 0, 0, 0.0),
            event("STEP_COMPLETED", 0, 300, 1000.0),
            event("STEP_STARTED", 1, 300, 1000.0),
            event("STEP_SKIPPED", 1, 320, 1040.0),
            event("STEP_STARTED", 2, 320, 1040.0),
            event("WORKOUT_FINISHED_EARLY", 2, 670, 2040.0),
        )

    @Test
    fun eachStepIsComparedOnlyWithWhatWasObserved() {
        val rows = StructuredStepReview.of(recorded, activity())
        assertEquals(
            listOf(
                "Completed",
                "Skipped by runner",
                "Not completed in retained evidence",
                "Not completed in retained evidence",
            ),
            rows.map { it.outcome },
        )
        assertEquals("Within intended pace range", rows[0].comparison)
        assertEquals("5:00", RunDetailText.pace(rows[0].pace!!))
        assertNull(rows[1].comparison, "a recovery has no pace target to be judged by")
        assertContains(rows[2].comparison!!, "40 sec/km slower")
        assertNull(rows[3].observed, "a step never started has no figures, not zeros")
    }

    @Test
    fun paceNeedsUninterruptedDistance() {
        for (activity in listOf(activity(gap = true), activity(samples = false))) {
            val first = StructuredStepReview.of(recorded, activity).first()
            assertEquals(300_000L to 1000.0, first.observed)
            assertNull(first.pace)
            assertNull(first.comparison)
        }
    }

    @Test
    fun numbersReadAsBefore() {
        assertEquals("12.3", RunDetailText.decimal(12.34))
        assertEquals("-0.5", RunDetailText.decimal(-0.46))
        assertEquals("0.0", RunDetailText.decimal(-0.01))
        assertEquals("6:00", RunDetailText.pace(359.6))
    }
}
