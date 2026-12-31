package org.racedaydreams.coach

import kotlin.test.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.racedaydreams.coach.health.SharedGymImportCoordinator
import org.racedaydreams.domain.health.HealthAccess
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.workouts.*
import org.racedaydreams.health.workouts.*
import org.racedaydreams.storage.*

/** Turning gym imports on and off and answering questions, against the real database. */
class GymImport042Test {
    private var clock = 1_797_800_400L
    private val now = { Instants.ofEpochSecond(clock) }
    private val database =
        JdbcDatabase("jdbc:sqlite::memory:").also {
            ApplicationSchema.open(it) {
                ApplicationSchema.NewInstallation("2026-12-01T00:00:00Z", "gym")
            }
        }
    private val store = SqliteImportedWorkouts(database)
    private var on = false
    private var paused = false
    private var changes = 0

    private val source =
        object : GymWorkoutSource {
            override val subsystem = "health_connect"
            var reads = 0
            var failing = false

            override suspend fun access() = HealthAccess.ALLOWED

            override suspend fun measures() =
                mapOf(WorkoutMeasures.Kind.HEART_RATE to HealthAccess.NOT_ALLOWED)

            override suspend fun earliest() = Instants.ofEpochSecond(clock - 29 * 86_400)

            override suspend fun read(from: Instant): GymRead {
                reads++
                if (failing) error("left the screen")
                return GymRead(listOf(workout("a", 0), workout("b", 300)), 0, "one")
            }

            override suspend fun changes(cursor: String) =
                GymChanges.Records(emptyList(), emptySet(), cursor).also { reads++ }

            override suspend fun again(recordIds: List<String>) = emptyList<SourceWorkout>()
        }

    private fun workout(id: String, later: Long): SourceWorkout {
        val start = 1_797_700_000L + later
        return SourceWorkout(
            ImportedWorkout(
                ImportedWorkouts.id("hc", id),
                "hc",
                id,
                "org.example.$id",
                null,
                ImportedKind.STRENGTH,
                "STRENGTH_TRAINING",
                null,
                Instants.ofEpochSecond(start),
                Instants.ofEpochSecond(start + 2400 - later),
                0,
            )
        )
    }

    private val coordinator =
        SharedGymImportCoordinator(
            store,
            GymWorkoutImport(source, store, now, LocalZone { Offsets.ofTotalSeconds(0) }),
            { on },
            { on = it },
            { true },
            CoroutineScope(Dispatchers.Unconfined),
            now,
            Dispatchers.Unconfined,
            changed = { changes++ },
            automatic = { !paused },
            asked = { paused = false },
        )

    @Test
    fun nothingIsReadUntilTurnedOn() {
        coordinator.foreground()
        assertEquals(0, source.reads)
        coordinator.turnOn()
        assertEquals(1, source.reads)
        assertEquals(2, coordinator.state.value.workouts.size)
        assertEquals(1, changes)
        // Not again within the hour, and an import that changes nothing refreshes nothing.
        coordinator.foreground()
        assertEquals(1, source.reads)
        clock += 3601
        coordinator.foreground()
        assertEquals(2, source.reads)
        assertEquals(1, changes)
    }

    @Test
    fun anInterruptedImportIsTriedAgainSoon() {
        source.failing = true
        coordinator.turnOn()
        source.failing = false
        clock += 60
        coordinator.foreground()
        assertEquals(1, source.reads)
        clock += 61
        coordinator.foreground()
        assertEquals(2, coordinator.state.value.workouts.size)
    }

    @Test
    fun twoAppsWithOneWorkoutCountOnceUntilAnswered() {
        coordinator.turnOn()
        val state = coordinator.state.value
        assertEquals(1, state.counted.size)
        val question = state.questions.single()
        coordinator.answer(question.importId, ImportedAnswers(separateFrom = setOf(question.twin)))
        assertEquals(2, coordinator.state.value.counted.size)
        assertTrue(coordinator.state.value.questions.isEmpty())
        coordinator.answer(question.importId, ImportedAnswers(sameAs = question.twin))
        assertEquals(1, coordinator.state.value.counted.size)
        assertTrue(coordinator.state.value.questions.isEmpty())
    }

    @Test
    fun turningOffKeepsOrForgetsTheCopies() {
        coordinator.turnOn()
        val answered = coordinator.state.value.workouts.first().id
        coordinator.answer(answered, ImportedAnswers(focus = WorkoutFocus.UPPER))
        coordinator.turnOff(forget = false)
        assertEquals(2, coordinator.state.value.workouts.size)
        coordinator.turnOn()
        coordinator.turnOff(forget = true)
        assertFalse(on)
        assertEquals(listOf(answered), coordinator.state.value.workouts.map { it.id })
        val reads = source.reads
        clock += 7200
        coordinator.foreground()
        assertEquals(reads, source.reads)
    }

    @Test
    fun afterDeletingAllDataItWaitsToBeAsked() {
        on = true
        paused = true
        coordinator.foreground()
        assertEquals(0, source.reads)
        coordinator.sync()
        assertEquals(1, source.reads)
    }

    @Test
    fun theReportHoldsCountsOnly() {
        coordinator.turnOn()
        val text =
            DiagnosticReportSections.healthReadings(emptyList(), emptyList(), store).toString()
        assertTrue("\"kept\":2" in text, text)
        for (secret in listOf("org.example", "import:", "2026-12-18")) assertFalse(
            secret in text,
            text,
        )
    }
}
