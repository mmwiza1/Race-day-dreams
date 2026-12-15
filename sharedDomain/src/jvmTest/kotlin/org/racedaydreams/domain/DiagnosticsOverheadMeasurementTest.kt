package org.racedaydreams.domain

import kotlin.test.Test
import kotlin.test.assertTrue
import org.racedaydreams.domain.diagnostics.DiagnosticEvent
import org.racedaydreams.domain.diagnostics.DiagnosticJournal
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.DiagnosticSanitizer
import org.racedaydreams.domain.diagnostics.DiagnosticSink
import org.racedaydreams.domain.diagnostics.Diagnostics

/**
 * 0.26.1 overhead measurement (JVM host, not a device). Bounds are deliberately loose so the test
 * only fails on a gross regression; the printed figures feed DIAGNOSTIC_PERFORMANCE.md.
 */
class DiagnosticsOverheadMeasurementTest {
    private fun sample(i: Int) =
        DiagnosticEvent(
            atMillis = i.toLong(),
            subsystem = "health_connect",
            operation = "run_import",
            outcome = if (i % 7 == 0) DiagnosticOutcome.FAILED else DiagnosticOutcome.COMPLETED,
            trigger = "foreground",
            stage = "change-feed",
            durationMillis = 120,
            context =
                mapOf("imported" to "$i", "mode" to "incremental", "provider" to "samsung_health"),
        )

    @Test
    fun recordingAndRetentionCostStaySmall() {
        val journal = DiagnosticJournal()
        repeat(2_000) { journal.add(sample(it)) } // warm-up
        val events = 20_000
        val start = System.nanoTime()
        repeat(events) { journal.add(sample(it + 2_000)) }
        val perEventMicros = (System.nanoTime() - start) / 1_000.0 / events
        println(
            "DIAG journal.add: %.2f µs/event, retained=%d, estimatedBytes=%d"
                .format(perEventMicros, journal.size, journal.estimatedBytes)
        )
        assertTrue(journal.size <= 500 && journal.estimatedBytes <= 512 * 1024)
        assertTrue(perEventMicros < 500, "journal add regressed: $perEventMicros µs")
    }

    @Test
    fun callerSideCostWithSinkIsSmall() {
        val previous = Diagnostics.sink
        try {
            Diagnostics.sink =
                object : DiagnosticSink {
                    override fun nowMillis() = 0L

                    override fun record(event: DiagnosticEvent) =
                        Unit // the Android sink only enqueues
                }
            repeat(5_000) {
                Diagnostics.record(
                    "strength",
                    "op",
                    DiagnosticOutcome.COMPLETED,
                    context = mapOf("n" to it),
                )
            }
            val calls = 50_000
            val start = System.nanoTime()
            repeat(calls) {
                Diagnostics.record(
                    "strength",
                    "gym_now_generation",
                    DiagnosticOutcome.COMPLETED,
                    context = mapOf("requestedMinutes" to 30, "exercises" to 5),
                )
            }
            val perCallMicros = (System.nanoTime() - start) / 1_000.0 / calls
            val errorStart = System.nanoTime()
            repeat(5_000) {
                DiagnosticSanitizer.message(
                    "Request failed for content://x/y/z id 3f2b8c1e-1d2a-4b3c-9d8e-0123456789ab"
                )
            }
            val sanitiseMicros = (System.nanoTime() - errorStart) / 1_000.0 / 5_000
            println(
                "DIAG record(): %.2f µs/call; sanitiser: %.2f µs/message"
                    .format(perCallMicros, sanitiseMicros)
            )
            assertTrue(perCallMicros < 500)
        } finally {
            Diagnostics.sink = previous
        }
    }
}
