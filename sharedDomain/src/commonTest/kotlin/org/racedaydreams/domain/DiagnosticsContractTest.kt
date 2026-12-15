package org.racedaydreams.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.racedaydreams.domain.diagnostics.DiagnosticEvent
import org.racedaydreams.domain.diagnostics.DiagnosticJournal
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.DiagnosticSanitizer
import org.racedaydreams.domain.diagnostics.DiagnosticSeverity
import org.racedaydreams.domain.diagnostics.DiagnosticSink
import org.racedaydreams.domain.diagnostics.Diagnostics

/** 0.26.1 diagnostic standard: retention, coalescing, sanitisation and failure isolation. */
class DiagnosticsContractTest {
    private fun event(
        at: Long,
        outcome: DiagnosticOutcome = DiagnosticOutcome.COMPLETED,
        operation: String = "op",
        context: Map<String, String> = emptyMap(),
    ) = DiagnosticEvent(at, "test", operation, outcome, context = context)

    @Test
    fun severityFollowsOutcome() {
        assertEquals(DiagnosticSeverity.ERROR, event(0, DiagnosticOutcome.FAILED).severity)
        assertEquals(DiagnosticSeverity.WARNING, event(0, DiagnosticOutcome.PARTIAL).severity)
        assertEquals(DiagnosticSeverity.WARNING, event(0, DiagnosticOutcome.CANCELLED).severity)
        assertEquals(DiagnosticSeverity.INFO, event(0, DiagnosticOutcome.SKIPPED).severity)
    }

    @Test
    fun identicalEventsCoalesceWithRepeatCountAndNewestTime() {
        val journal = DiagnosticJournal()
        repeat(5) { journal.add(event(1_000L + it, DiagnosticOutcome.FAILED)) }
        val only = journal.snapshot().single()
        assertEquals(5, only.repeat)
        assertEquals(1_000L, only.atMillis)
        assertEquals(1_004L, only.lastAtMillis)
    }

    @Test
    fun infoEventsWithDifferentContextAreKeptSeparately() {
        val journal = DiagnosticJournal()
        journal.add(event(1, context = mapOf("imported" to "1")))
        journal.add(event(2, context = mapOf("imported" to "2")))
        assertEquals(2, journal.size)
    }

    @Test
    fun countLimitEvictsOldestInfoBeforeFailures() {
        val journal = DiagnosticJournal(maxEvents = 10)
        journal.add(event(0, DiagnosticOutcome.FAILED, operation = "early-failure"))
        repeat(30) { journal.add(event(1L + it, operation = "routine-$it")) }
        val kept = journal.snapshot()
        assertEquals(10, kept.size)
        assertTrue(kept.any { it.operation == "early-failure" }, "failure survived routine events")
        assertEquals("routine-29", kept.last().operation)
    }

    @Test
    fun byteBudgetIsEnforced() {
        val journal = DiagnosticJournal(maxEvents = 10_000, maxBytes = 4_000)
        repeat(200) {
            journal.add(event(it.toLong(), operation = "op-$it", context = mapOf("k" to "v$it")))
        }
        assertTrue(journal.estimatedBytes <= 4_000)
        assertTrue(journal.size in 1..199)
    }

    @Test
    fun eventsOlderThanRetentionAgeAreDropped() {
        val day = 24L * 60 * 60 * 1000
        val journal = DiagnosticJournal()
        journal.add(event(0, operation = "old"))
        journal.add(event(15 * day, operation = "new"), nowMillis = 15 * day)
        assertEquals(listOf("new"), journal.snapshot().map { it.operation })
    }

    @Test
    fun replaceAllRestoresOrderAndAppliesLimits() {
        val journal = DiagnosticJournal(maxEvents = 3)
        journal.replaceAll((5 downTo 1).map { event(it.toLong(), operation = "e$it") }, 10)
        assertEquals(listOf("e3", "e4", "e5"), journal.snapshot().map { it.operation })
        journal.clear()
        assertEquals(0, journal.size)
        assertEquals(0, journal.estimatedBytes)
    }

    @Test
    fun sanitiserRemovesPersonalAndRecordIdentifiers() {
        val raw =
            "Failed for runner@example.com reading content://health/records/" +
                "3f2b8c1e-1d2a-4b3c-9d8e-0123456789ab at 51.507351,-0.127758 " +
                "token=AbCdEfGhIjKlMnOpQrStUvWxYz012345 file /data/user/0/org.racedaydreams/x " +
                "count 1234567"
        val clean = DiagnosticSanitizer.message(raw)!!
        listOf(
                "runner@example.com",
                "content://",
                "3f2b8c1e",
                "51.507351",
                "0.127758",
                "AbCdEfGhIjKlMnOp",
                "/data/user",
                "1234567",
            )
            .forEach { assertFalse(clean.contains(it), "leaked '$it' in '$clean'") }
        assertTrue(clean.startsWith("Failed for <email>"))
    }

    @Test
    fun sanitiserKeepsShortDiagnosticTextAndTruncatesLongText() {
        assertEquals(
            "Request rate limit exceeded",
            DiagnosticSanitizer.message("Request rate limit exceeded"),
        )
        assertNull(DiagnosticSanitizer.message("  "))
        val long = DiagnosticSanitizer.message("word ".repeat(100))!!
        assertTrue(long.length <= DiagnosticSanitizer.MAX_MESSAGE)
    }

    @Test
    fun noSinkIsANoOpAndSinkFailuresNeverReachTheCaller() {
        val previous = Diagnostics.sink
        try {
            Diagnostics.sink = null
            Diagnostics.record("test", "op", DiagnosticOutcome.COMPLETED)
            Diagnostics.sink =
                object : DiagnosticSink {
                    override fun nowMillis(): Long = 0

                    override fun record(event: DiagnosticEvent) = error("disk full")
                }
            Diagnostics.record("test", "op", DiagnosticOutcome.FAILED, error = Exception("x"))
            assertEquals(7, Diagnostics.measure("test", "measured") { 7 })
        } finally {
            Diagnostics.sink = previous
        }
    }

    @Test
    fun measureRecordsCompletionFailureAndCancellationWithSharedOperationId() {
        val previous = Diagnostics.sink
        val recorded = mutableListOf<DiagnosticEvent>()
        try {
            Diagnostics.sink =
                object : DiagnosticSink {
                    override fun nowMillis(): Long = 42

                    override fun record(event: DiagnosticEvent) {
                        recorded += event
                    }
                }
            Diagnostics.measure("test", "ok", summary = { r: Int -> mapOf("result" to r) }) { 3 }
            assertFailsWith<IllegalStateException> {
                Diagnostics.measure<Unit>("test", "boom") {
                    error("broke at /data/user/0/secret/file")
                }
            }
            class FakeCancellationException : RuntimeException()
            assertFailsWith<FakeCancellationException> {
                Diagnostics.measure<Unit>("test", "cancelled") {
                    throw FakeCancellationException()
                }
            }
            assertEquals(
                listOf(
                    DiagnosticOutcome.COMPLETED,
                    DiagnosticOutcome.FAILED,
                    DiagnosticOutcome.CANCELLED,
                ),
                recorded.map { it.outcome },
            )
            assertEquals("3", recorded[0].context["result"])
            assertEquals("IllegalStateException", recorded[1].exceptionType)
            assertFalse(recorded[1].errorMessage!!.contains("/data/user"))
            val op = Diagnostics.begin("test", "multi")
            op.event(DiagnosticOutcome.STARTED)
            op.event(DiagnosticOutcome.COMPLETED)
            assertEquals(1, recorded.takeLast(2).map { it.operationId }.distinct().size)
            assertNull(recorded[recorded.size - 2].durationMillis)
        } finally {
            Diagnostics.sink = previous
        }
    }
}
