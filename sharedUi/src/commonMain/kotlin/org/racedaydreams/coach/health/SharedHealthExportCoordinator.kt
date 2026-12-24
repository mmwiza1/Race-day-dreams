package org.racedaydreams.coach.health

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.racedaydreams.coach.application.applicationIoDispatcher
import org.racedaydreams.domain.health.*
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.Instants
import org.racedaydreams.health.signals.HealthExportResult
import org.racedaydreams.health.signals.HealthExportTarget
import org.racedaydreams.health.signals.HealthExporter
import org.racedaydreams.storage.SqliteHealthExports

/** The choice stays on this phone: a restored backup never starts writing by itself. */
object HealthExportChoice {
    /** When each kind was turned on. */
    fun read(text: String?): Map<HealthExportKind, Instant> =
        text
            ?.split(',')
            .orEmpty()
            .mapNotNull { part ->
                val kind =
                    HealthExportKind.entries.firstOrNull { it.name == part.substringBefore(':') }
                val at = part.substringAfter(':', "").toLongOrNull()
                if (kind == null || at == null) null else kind to Instants.ofEpochSecond(at)
            }
            .toMap()

    fun write(choice: Map<HealthExportKind, Instant>): String =
        choice.entries.joinToString(",") { "${it.key.name}:${it.value.getEpochSecond()}" }
}

data class HealthExportState(
    val available: Boolean = false,
    val chosen: Set<HealthExportKind> = emptySet(),
    val allowed: Set<HealthExportKind> = emptySet(),
    /** Workouts this app has in the health app now. */
    val added: Int = 0,
    val busy: Boolean = false,
    val problem: String? = null,
)

/** Adds finished workouts to the health app when the person asked for that; never in between. */
class SharedHealthExportCoordinator(
    private val ledger: SqliteHealthExports,
    private val target: HealthExportTarget,
    private val read: () -> String?,
    private val save: (String) -> Unit,
    private val available: () -> Boolean,
    private val scope: CoroutineScope,
    private val now: () -> Instant,
    private val io: CoroutineDispatcher = applicationIoDispatcher(),
) {
    private val exporter = HealthExporter(target, ledger, now)
    private val mutable = MutableStateFlow(HealthExportState())
    val state: StateFlow<HealthExportState> = mutable.asStateFlow()
    private val queue = kotlinx.coroutines.sync.Mutex()

    /** Follows saved changes; edits in quick succession become one check. */
    @OptIn(FlowPreview::class)
    fun follow(changes: Flow<*>) {
        scope.launch { changes.debounce(SETTLE_MILLIS).collect { check("change") } }
    }

    fun refresh() {
        scope.launch { check("foreground") }
    }

    /** After the system's own request. What is turned on counts from now; the past is left out. */
    fun choose(kinds: Set<HealthExportKind>) {
        scope.launch {
            withContext(io) {
                val before = HealthExportChoice.read(read())
                save(HealthExportChoice.write(kinds.associateWith { before[it] ?: now() }))
            }
            check("choice")
        }
    }

    fun removeAll() {
        scope.launch {
            // Stop first, so nothing is added again while the rest is being removed.
            withContext(io) { save("") }
            work { exporter.removeAll() }
        }
    }

    /** One past run the person picked. Throws when it was not written. */
    suspend fun addRun(recordId: String) =
        queue.withLockOn(io) {
            exporter.one(ledger.workouts().first { it.id == HealthExports.runId("rdd", recordId) })
        }

    private suspend fun check(trigger: String) = work {
        val choice = HealthExportChoice.read(read())
        when {
            !available() -> HealthExportResult()
            choice.isNotEmpty() -> exporter.run(ledger.workouts(), choice, trigger)
            ledger.records().any { it.state == HealthExportRecord.State.DELETING } ->
                exporter.run(emptyList(), emptyMap(), trigger)
            else -> HealthExportResult()
        }
    }

    private suspend fun work(block: suspend () -> HealthExportResult) {
        mutable.update { it.copy(busy = true) }
        val next =
            try {
                queue.withLockOn(io) {
                    val result =
                        try {
                            block()
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (failure: Exception) {
                            HealthExportResult(failed = 1)
                        }
                    val usable = available()
                    HealthExportState(
                        usable,
                        HealthExportChoice.read(read()).keys,
                        if (usable) HealthExportKind.entries.filter { allowed(it) }.toSet()
                        else emptySet(),
                        ledger.records().count { it.state != HealthExportRecord.State.REMOVED },
                        problem =
                            if (result.failed > 0)
                                "Some changes did not reach the health app. Your workouts are safe here and the app will try again."
                            else null,
                    )
                }
            } finally {
                mutable.update { it.copy(busy = false) }
            }
        mutable.value = next
    }

    private suspend fun allowed(kind: HealthExportKind): Boolean =
        try {
            target.canWrite(kind)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            false
        }

    private suspend fun <T> kotlinx.coroutines.sync.Mutex.withLockOn(
        dispatcher: CoroutineDispatcher,
        block: suspend () -> T,
    ): T {
        lock()
        try {
            return withContext(dispatcher) { block() }
        } finally {
            unlock()
        }
    }

    private companion object {
        const val SETTLE_MILLIS = 2_000L
    }
}
