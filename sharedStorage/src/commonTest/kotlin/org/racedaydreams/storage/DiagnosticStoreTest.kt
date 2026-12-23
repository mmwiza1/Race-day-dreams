package org.racedaydreams.storage

import kotlin.test.*
import kotlinx.serialization.json.*
import org.racedaydreams.domain.diagnostics.*

/** 0.31: the diagnostic history shared by Android and iPhone. Runs on the JVM and on iOS. */
class DiagnosticStoreTest {
    private class MemoryFile(var text: String? = null) : DiagnosticFile {
        var failing = false
        var writes = 0

        private fun check() = check(!failing) { "No space left on device" }

        override fun read(): String? {
            check()
            return text
        }

        override fun write(text: String) {
            check()
            writes++
            this.text = text
        }

        override fun delete() {
            check()
            text = null
        }

        override fun size(): Long {
            check()
            return text?.length?.toLong() ?: 0
        }
    }

    /** Runs at once; delayed work waits for [settle], as a real queue would. */
    private class Queue : DiagnosticQueue {
        private val delayed = ArrayDeque<() -> Unit>()

        override fun post(action: () -> Unit) = action()

        override fun postDelayed(delayMillis: Long, action: () -> Unit) {
            delayed += action
        }

        override fun <T : Any> await(timeoutMillis: Long, action: () -> T): T? = action()

        fun settle() {
            while (delayed.isNotEmpty()) delayed.removeFirst()()
        }
    }

    private val at = 1_797_000_000_123L

    private fun event(
        operation: String,
        outcome: DiagnosticOutcome = DiagnosticOutcome.COMPLETED,
        atMillis: Long = at,
        context: Map<String, String> = emptyMap(),
    ) =
        DiagnosticEvent(
            atMillis,
            DiagnosticSubsystem.STRENGTH,
            operation,
            outcome,
            context = context,
        )

    private fun store(
        file: DiagnosticFile,
        queue: DiagnosticQueue = Queue(),
        journal: DiagnosticJournal = DiagnosticJournal(),
        clock: () -> Long = { at },
    ) = DiagnosticStore(file, queue, clock, journal).also { it.start() }

    @Test
    fun eventsSurviveARestartInOrderWithEveryField() {
        val file = MemoryFile()
        val queue = Queue()
        val full =
            DiagnosticEvent(
                at,
                DiagnosticSubsystem.APPLE_HEALTH,
                "import",
                DiagnosticOutcome.PARTIAL,
                operationId = "abc",
                trigger = "manual",
                stage = "workouts",
                durationMillis = 12,
                errorCategory = "PROVIDER_ERROR",
                exceptionType = "Failure",
                errorMessage = "read failed",
                context = mapOf("read" to "3"),
                recoveryAction = "retry",
                recoveryOutcome = "kept",
                repeat = 2,
                lastAtMillis = at + 5_000,
            )
        store(file, queue).apply {
            record(event("first"))
            record(full)
        }
        queue.settle()
        assertEquals(listOf(event("first"), full), store(file).events())
    }

    @Test
    fun theLineFormatIsTheOneAndroidHasWrittenSince0261() {
        val line =
            """{"at":"2026-12-10T14:40:00.123Z","repeat":3,"lastAt":"2026-12-10T14:41:00Z","subsystem":"health_connect","operation":"run_import","outcome":"FAILED","severity":"ERROR","operationId":"1f","trigger":"manual","stage":"change-feed","durationMillis":7,"errorCategory":"unexpected","exceptionType":"IllegalStateException","errorMessage":"bad","context":{"a":"b"},"recoveryAction":"x","recoveryOutcome":"y"}"""
        val event = DiagnosticEventJson.decode(line)
        assertEquals(3, event.repeat)
        assertEquals(line, DiagnosticEventJson.encode(event).toString())
    }

    @Test
    fun routineEventsAreWrittenTogetherAndErrorsAtOnce() {
        val file = MemoryFile()
        val queue = Queue()
        val store = store(file, queue)
        repeat(5) { store.record(event("routine-$it")) }
        assertEquals(0, file.writes)
        queue.settle()
        assertEquals(1, file.writes)
        store.record(event("broken", DiagnosticOutcome.FAILED))
        assertEquals(2, file.writes)
        assertTrue(file.text!!.contains("broken"))
    }

    @Test
    fun suspensionWritesWithoutWaitingForTheDelay() {
        val file = MemoryFile()
        store(file).apply {
            record(event("last"))
            flushNow()
        }
        assertEquals("last", store(file).events().single().operation)
    }

    @Test
    fun countAgeAndSizeLimitsHoldAcrossRestarts() {
        val file = MemoryFile()
        val queue = Queue()
        store(file, queue, DiagnosticJournal(maxEvents = 1_000)).apply {
            record(event("early-failure", DiagnosticOutcome.FAILED))
            repeat(900) { record(event("routine-$it")) }
        }
        queue.settle()
        val restarted = store(file)
        assertEquals(DiagnosticJournal.DEFAULT_MAX_EVENTS, restarted.events().size)
        assertEquals("early-failure", restarted.events().first().operation)
        assertEquals("routine-899", restarted.events().last().operation)

        val small = store(MemoryFile(), queue, DiagnosticJournal(maxBytes = 2_000))
        repeat(100) { small.record(event("sized-$it")) }
        assertTrue(small.summary()["estimatedBytes"]!!.jsonPrimitive.int <= 2_000)

        val fifteenDays = 15L * 24 * 60 * 60 * 1000
        assertTrue(store(file, clock = { at + fifteenDays }).events().isEmpty())
    }

    @Test
    fun damagedEntriesAreSkippedCountedAndRepaired() {
        val good = DiagnosticEventJson.encode(event("kept")).toString()
        for (bad in listOf("{\"at\":\"2026", "not json", "[]", "{\"at\":1}", "\u0000\u0001")) {
            val file = MemoryFile("$bad\n$good\n")
            val events = store(file).events()
            assertEquals(listOf("kept", "history_damaged"), events.map { it.operation }, bad)
            assertEquals("1", events.last().context["unreadableEntries"])
            assertFalse(bad in file.text!!.lines(), "the damaged line is not kept")
            store(file).record(event("after"))
        }
    }

    @Test
    fun anImplausiblyLargeOrUnreadableFileIsNotRead() {
        val huge =
            object : DiagnosticFile {
                override fun read(): String = error("must not be read")

                override fun write(text: String) = Unit

                override fun delete() = Unit

                override fun size() = DiagnosticStore.MAX_FILE_BYTES + 1
            }
        assertEquals("history_damaged", store(huge).events().single().operation)
    }

    @Test
    fun storageFailureKeepsEventsInMemoryAndRecoversWithoutThrowing() {
        val file = MemoryFile().apply { failing = true }
        val queue = Queue()
        val store = store(file, queue)
        store.record(event("while-full", DiagnosticOutcome.FAILED))
        store.record(event("routine"))
        queue.settle()
        store.flushNow()
        store.clear()
        store.record(event("after-clear", DiagnosticOutcome.FAILED))
        assertTrue(store.summary()["writeFailures"]!!.jsonPrimitive.int >= 3)
        file.failing = false
        store.record(event("space-again", DiagnosticOutcome.FAILED))
        assertEquals(
            listOf("history_cleared", "after-clear", "space-again"),
            store(file).events().map { it.operation },
        )
    }

    @Test
    fun aBrokenQueueNeverReachesTheRecordedOperation() {
        val broken =
            object : DiagnosticQueue {
                override fun post(action: () -> Unit) = error("rejected")

                override fun postDelayed(delayMillis: Long, action: () -> Unit) = error("rejected")

                override fun <T : Any> await(timeoutMillis: Long, action: () -> T): T? =
                    error("timed out")
            }
        val store = store(MemoryFile(), broken)
        val previous = Diagnostics.sink
        try {
            Diagnostics.sink = store
            assertEquals(4, Diagnostics.measure("strength", "generation") { 4 })
        } finally {
            Diagnostics.sink = previous
        }
        store.clear()
        store.flushNow()
        assertTrue(store.events().isEmpty())
        assertEquals("false", store.summary()["available"]!!.jsonPrimitive.content)
    }

    @Test
    fun clearingRemovesTheHistoryAndRunsTheCallersOwnDiagnosticCleanup() {
        val file = MemoryFile()
        val store = store(file)
        store.record(event("private", DiagnosticOutcome.FAILED))
        var also = 0
        store.clear { also++ }
        assertEquals(1, also)
        assertNull(file.text)
        assertEquals("history_cleared", store.events().single().operation)
    }

    @Test
    fun recordedTextIsSanitisedBeforeItIsStored() {
        val file = MemoryFile()
        val previous = Diagnostics.sink
        try {
            Diagnostics.sink = store(file)
            Diagnostics.record(
                "recording",
                "save",
                DiagnosticOutcome.FAILED,
                context = mapOf("where" to "51.507351,-0.127758"),
                error = IllegalStateException("for runner@example.com in /var/mobile/Containers/x"),
            )
        } finally {
            Diagnostics.sink = previous
        }
        for (secret in
            listOf("51.507351", "0.127758", "runner@example.com", "/var/mobile")) assertFalse(
            file.text!!.contains(secret),
            secret,
        )
    }

    @Test
    fun reportSectionsCountLimitAndDateEverySubsystem() {
        val events =
            listOf(
                event("a", atMillis = 1_000),
                event("a", DiagnosticOutcome.FAILED, atMillis = 2_000),
            ) + (1..30).map { event("b$it", atMillis = 3_000L + it) }
        val sections = DiagnosticReportSections.subsystems(events, DiagnosticReportSections.apple)
        val strength = sections["strength"]!!.jsonObject
        assertEquals(32, strength["eventCount"]!!.jsonPrimitive.int)
        assertEquals(20, strength["recent"]!!.jsonArray.size)
        assertEquals("1970-01-01T00:00:02Z", strength["lastFailureAt"]!!.jsonPrimitive.content)
        assertEquals("1970-01-01T00:00:03.030Z", strength["lastSuccessAt"]!!.jsonPrimitive.content)
        assertEquals(JsonNull, sections["apple_health"]!!.jsonObject["lastSuccessAt"])
        assertFalse("health_connect" in sections)
        assertTrue("health_connect" in DiagnosticReportSections.android)
        assertEquals(1, DiagnosticReportSections.errorHistory(events).size)
    }
}
