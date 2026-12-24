package org.racedaydreams.health.signals

import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.test.*
import kotlinx.coroutines.CancellationException
import org.racedaydreams.domain.health.*
import org.racedaydreams.domain.health.HealthMeasure.*
import org.racedaydreams.domain.time.*

class HealthSignalImportTest {
    private val day = 86_400L
    private var clock = Instants.ofEpochSecond(1_797_800_400) // 20 Dec 2026, 21:00 UTC
    private val utc = LocalZone { Offsets.ofTotalSeconds(0) }
    private val today
        get() = CalendarDates.atOffset(clock, Offsets.ofTotalSeconds(0))

    private class Memory : HealthSignalStore {
        val rows = linkedMapOf<String, HealthReading>()
        val saved = linkedMapOf<HealthMeasure, HealthImportState>()
        var breakOn: HealthMeasure? = null

        override fun state(measure: HealthMeasure) = saved[measure]

        override fun states() = saved.values.toList()

        override fun commit(change: HealthSignalChange, state: HealthImportState) {
            // Like a transaction: a failure leaves everything as it was.
            if (change.measure == breakOn) error("disk full")
            change.replaceFrom?.let { from ->
                val until = change.replaceUntil!!.toEpochDay()
                rows.values.removeAll {
                    it.measure == change.measure && it.date.toEpochDay() in from.toEpochDay()..until
                }
            }
            change.removedIds.forEach(rows::remove)
            change.readings.forEach { rows[it.id] = it }
            saved[state.measure] = state
        }

        override fun note(state: HealthImportState) {
            saved[state.measure] = state
        }

        override fun readings(from: LocalDate, until: LocalDate) = rows.values.toList()

        override fun forget(measure: HealthMeasure) {
            rows.values.removeAll { it.measure == measure }
            saved.remove(measure)
        }
    }

    private inner class Provider(override val measures: List<HealthMeasure>) : HealthSignalSource {
        override val subsystem = "health_connect"
        val access = measures.associateWith { HealthAccess.ALLOWED }.toMutableMap()
        val records = measures.associateWith { linkedMapOf<String, HealthReading>() }
        val broken = mutableMapOf<HealthMeasure, Exception>()
        var history = 400L
        var next: SignalChanges? = null
        var skipped = 0
        val reads = mutableListOf<Pair<HealthMeasure, LocalDate>>()

        override suspend fun access(measure: HealthMeasure) = access.getValue(measure)

        override suspend fun earliestDay(today: LocalDate) = today.minusDays(history)

        override suspend fun read(
            measure: HealthMeasure,
            from: LocalDate,
            today: LocalDate,
            mark: Boolean,
        ): SignalRead {
            broken[measure]?.let { throw it }
            reads += measure to from
            return SignalRead(
                records.getValue(measure).values.filter {
                    it.date.toEpochDay() >= from.toEpochDay()
                },
                skipped,
                if (mark) "marker-${reads.size}" else null,
            )
        }

        override suspend fun changes(measure: HealthMeasure, cursor: String): SignalChanges {
            broken[measure]?.let { throw it }
            return next ?: SignalChanges.Records(emptyList(), emptyList(), "$cursor+")
        }

        fun add(measure: HealthMeasure, id: String, daysAgo: Long, value: Double) =
            reading(measure, id, daysAgo, value).also { records.getValue(measure)[id] = it }
    }

    private fun reading(measure: HealthMeasure, id: String, daysAgo: Long, value: Double) =
        Instants.ofEpochSecond(clock.getEpochSecond() - daysAgo * day - 3600).let {
            HealthReading.orNull(measure, id, it, it, value, "watch", clock, 0, utc)!!
        }

    private fun <T> await(block: suspend () -> T): T {
        var result: Result<T>? = null
        block.startCoroutine(Continuation(EmptyCoroutineContext) { result = it })
        return result!!.getOrThrow()
    }

    private val store = Memory()

    private fun import(source: Provider) = HealthSignalImport(source, store, { clock }, utc)

    private fun Provider.sync(readAgain: Boolean = false) = await {
        import(this).run(measures.toSet(), readAgain).associateBy { it.measure }
    }

    @Test
    fun oneBrokenMeasureNeverStopsTheOthersOrLosesWhatIsSaved() {
        val source = Provider(listOf(SLEEP_MINUTES, RESTING_HR, VO2_MAX))
        source.add(SLEEP_MINUTES, "s", 1, 420.0)
        source.add(RESTING_HR, "r", 1, 52.0)
        source.add(VO2_MAX, "v", 1, 48.0)
        source.broken[RESTING_HR] = IllegalStateException("provider")
        var result = source.sync()
        assertEquals(HealthImportOutcome.FAILED, result.getValue(RESTING_HR).outcome)
        assertEquals("IllegalStateException", result.getValue(RESTING_HR).failure)
        assertEquals(setOf("sleep:s", "vo2:v"), store.rows.keys)

        source.broken.clear()
        result = source.sync()
        assertEquals(HealthImportOutcome.IMPORTED, result.getValue(RESTING_HR).outcome)
        assertNull(result.getValue(RESTING_HR).failure)

        source.broken[RESTING_HR] = IllegalStateException("again")
        val good = store.saved.getValue(RESTING_HR)
        val failed = source.sync().getValue(RESTING_HR)
        assertEquals(good.lastSuccess, failed.lastSuccess)
        assertEquals(good.cursor, failed.cursor)
        assertEquals(3, store.rows.size)
    }

    @Test
    fun aFailedSaveKeepsTheOldMarkerSoNothingIsMissed() {
        val source = Provider(listOf(RESTING_HR))
        source.add(RESTING_HR, "a", 2, 52.0)
        source.sync()
        val marker = store.saved.getValue(RESTING_HR).cursor
        source.next =
            SignalChanges.Records(listOf(reading(RESTING_HR, "b", 1, 53.0)), emptyList(), "newer")
        store.breakOn = RESTING_HR
        assertEquals(HealthImportOutcome.FAILED, source.sync().getValue(RESTING_HR).outcome)
        assertEquals(marker, store.saved.getValue(RESTING_HR).cursor)
        store.breakOn = null
        source.sync()
        assertEquals(setOf("rhr:a", "rhr:b"), store.rows.keys)
        assertEquals("newer", store.saved.getValue(RESTING_HR).cursor)
    }

    @Test
    fun laterChecksFollowEditsAndDeletionsWithoutReadingTheHistoryAgain() {
        val source = Provider(listOf(RESTING_HR))
        source.add(RESTING_HR, "a", 3, 52.0)
        source.add(RESTING_HR, "b", 2, 53.0)
        source.sync()
        source.next =
            SignalChanges.Records(listOf(reading(RESTING_HR, "a", 3, 60.0)), listOf("b"), "m2")
        val state = source.sync().getValue(RESTING_HR)
        assertEquals(1, source.reads.size)
        assertEquals(60.0, store.rows.getValue("rhr:a").value)
        assertEquals(setOf("rhr:a"), store.rows.keys)
        assertEquals(1, state.removed)
        // Repeating the same changes changes nothing.
        source.sync()
        assertEquals(setOf("rhr:a"), store.rows.keys)
    }

    @Test
    fun anExpiredMarkerReadsThePeriodAgainAndDropsWhatWasDeleted() {
        val source = Provider(listOf(RESTING_HR))
        source.add(RESTING_HR, "a", 3, 52.0)
        source.add(RESTING_HR, "b", 2, 53.0)
        source.sync()
        source.records.getValue(RESTING_HR).remove("b")
        source.next = SignalChanges.Expired
        val state = source.sync().getValue(RESTING_HR)
        assertEquals(1, state.recovered)
        assertEquals(setOf("rhr:a"), store.rows.keys)
        assertEquals("marker-2", state.cursor)
    }

    @Test
    fun turningAMeasureOffKeepsSavedReadingsAndTurningItOnCarriesOn() {
        val source = Provider(listOf(RESTING_HR))
        source.add(RESTING_HR, "a", 3, 52.0)
        source.sync()
        source.access[RESTING_HR] = HealthAccess.NOT_ALLOWED
        assertEquals(HealthImportOutcome.NOT_ALLOWED, source.sync().getValue(RESTING_HR).outcome)
        assertEquals(1, store.rows.size)
        source.access[RESTING_HR] = HealthAccess.ALLOWED
        source.sync()
        assertEquals(1, source.reads.size)
    }

    @Test
    fun refusalDuringAReadIsReportedAsRefusalNotAsAFault() {
        val source = Provider(listOf(RESTING_HR))
        val denied =
            object : HealthSignalSource by source {
                override suspend fun read(
                    measure: HealthMeasure,
                    from: LocalDate,
                    today: LocalDate,
                    mark: Boolean,
                ): SignalRead {
                    source.access[measure] = HealthAccess.NOT_ALLOWED
                    error("no permission")
                }
            }
        val state = await {
            HealthSignalImport(denied, store, { clock }, utc).run(setOf(RESTING_HR))
        }
        assertEquals(HealthImportOutcome.NOT_ALLOWED, state.single().outcome)
    }

    @Test
    fun olderHistoryIsReadOnceItBecomesAllowed() {
        val source = Provider(listOf(RESTING_HR))
        source.add(RESTING_HR, "old", 200, 55.0)
        source.add(RESTING_HR, "new", 2, 52.0)
        source.history = 29
        source.sync()
        assertEquals(setOf("rhr:new"), store.rows.keys)
        clock = Instants.ofEpochSecond(clock.getEpochSecond() + day)
        source.sync()
        assertEquals(1, source.reads.size, "a day passing is not wider history")
        source.history = 400
        source.sync()
        assertEquals(setOf("rhr:old", "rhr:new"), store.rows.keys)
    }

    @Test
    fun dailyTotalsReadOnlyRecentDaysAgainIncludingTheGapSinceTheLastCheck() {
        val source = Provider(listOf(STEPS))
        source.add(STEPS, "a", 20, 5000.0)
        source.sync()
        clock = Instants.ofEpochSecond(clock.getEpochSecond() + 10 * day)
        source.sync()
        assertEquals(
            today.minusDays(10 + HealthSignalImport.RECHECK_DAYS),
            source.reads.last().second,
        )
        assertEquals(1, store.rows.size)
    }

    @Test
    fun anEmptyAppleAnswerNeverDeletesSavedReadings() {
        val source = Provider(listOf(SLEEP_MINUTES))
        source.access[SLEEP_MINUTES] = HealthAccess.HIDDEN
        source.add(SLEEP_MINUTES, "a", 30, 400.0)
        source.add(SLEEP_MINUTES, "b", 3, 420.0)
        source.sync()
        source.records.getValue(SLEEP_MINUTES).clear()
        source.next = SignalChanges.ReadAgain("m2")
        assertEquals(HealthImportOutcome.NO_DATA, source.sync().getValue(SLEEP_MINUTES).outcome)
        assertEquals(2, store.rows.size)
        // A shorter answer replaces only the days it covers.
        source.add(SLEEP_MINUTES, "c", 3, 430.0)
        source.sync()
        assertEquals(setOf("sleep:a", "sleep:c"), store.rows.keys)
    }

    @Test
    fun skippedRecordsAreCountedAndEmptyIsNotFailure() {
        val source = Provider(listOf(VO2_MAX))
        source.skipped = 2
        val state = source.sync().getValue(VO2_MAX)
        assertEquals(HealthImportOutcome.NO_DATA, state.outcome)
        assertEquals(2, state.skipped)
        assertNotNull(state.lastSuccess)
    }

    @Test
    fun cancellingStopsWithoutRecordingAFault() {
        val source = Provider(listOf(RESTING_HR))
        source.broken[RESTING_HR] = CancellationException("closed")
        assertFailsWith<CancellationException> { source.sync() }
        assertTrue(store.saved.isEmpty())
    }
}
