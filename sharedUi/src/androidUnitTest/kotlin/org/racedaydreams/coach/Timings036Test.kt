package org.racedaydreams.coach

import java.io.File
import java.time.*
import kotlin.test.*
import kotlinx.coroutines.*
import org.racedaydreams.coach.strength.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.storage.*

/**
 * 0.36 22F: how long programme work takes through the real coordinator and storage, with a short
 * and a long history. Also run unchanged against 0.35.1. Desktop Java, not a phone.
 */
class Timings036Test {
    private val today = LocalDate.of(2027, 3, 1)
    private val now = today.atTime(9, 0).toInstant(ZoneOffset.UTC)

    private fun history(workouts: Int) =
        (1..workouts).map { i ->
            StrengthSession(
                "gym-$i",
                now.minus(Duration.ofDays(i * 2L)),
                ZoneOffset.UTC,
                Duration.ofMinutes(50),
                null,
                null,
                listOf("bench-press", "back-squat", "romanian-deadlift", "lat-pulldown").map { e ->
                    StrengthSession.ExerciseSets(
                        ExerciseCatalog.definition(e)!!.exercise(),
                        (1..4).map { StrengthSession.SetEntry("$i-$e-$it", 8, 60.0, null, false) },
                    )
                },
            )
        }

    private fun measure(workouts: Int, text: StringBuilder) {
        val folder = File("build/programme036").apply { mkdirs() }
        val file = File(folder, "timings-$workouts.db").apply { delete() }
        val db = JdbcDatabase("jdbc:sqlite:${file.path}")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        var ids = 0
        val clock = { now }
        try {
            ApplicationSchema.open(db) {
                ApplicationSchema.NewInstallation(now.toString(), "timings")
            }
            val coaching =
                SqliteCoachingRepository(
                    db,
                    clock,
                    { "c${ids++}" },
                    PortableLegacyStrengthFingerprint,
                )
            db.transaction { history(workouts).forEach(coaching::saveStrength) }
            val gym = SqliteGymExecutions(db, clock, PortableLegacyStrengthFingerprint)
            val programmes = SqliteStrengthProgramming(db, clock) { today }
            val drafts = SqliteConcreteStrengthProgrammes(db, clock) { today }
            fun planner(): SharedStrengthGenerationCoordinator {
                var draft: String? = null
                return SharedStrengthGenerationCoordinator(
                    db,
                    drafts,
                    programmes,
                    coaching,
                    gym,
                    gym::recentActual,
                    scope,
                    { draft },
                    { draft = it },
                    clock,
                    { today },
                    { "id-${ids++}" },
                    Dispatchers.Unconfined,
                )
            }
            fun SharedStrengthGenerationCoordinator.run(
                work: SharedStrengthGenerationCoordinator.() -> Unit
            ): StrengthGenerationState {
                work()
                runBlocking {
                    withTimeout(30_000) { while (state.value.busy || state.value.loading) yield() }
                }
                assertNull(state.value.error, state.value.error)
                return state.value
            }
            fun time(name: String, runs: Int = 20, work: (Int) -> Unit) {
                repeat(5) { work(-1 - it) }
                val ms =
                    List(runs) {
                            val from = System.nanoTime()
                            work(it)
                            (System.nanoTime() - from) / 1e6
                        }
                        .sorted()
                text.append(
                    listOf(ms[runs / 2], ms[runs * 95 / 100], ms.last()).joinToString(
                        "\t",
                        "$name\t$workouts\t$runs\t",
                        "\n",
                    ) {
                        "%.1f".format(java.util.Locale.ROOT, it)
                    }
                )
            }
            val model = planner()
            model.run { reload() }
            fun make() =
                model.run {
                    generate(
                        "Timed",
                        today,
                        12,
                        StrengthProgramme.Settings(
                            GymProgramme.Goal.GENERAL,
                            GymProgramme.Priority.STRENGTH_FIRST,
                            GymProgramme.Experience.INTERMEDIATE,
                            setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                            3,
                            60,
                            ExerciseMetadata.Equipment.entries.toSet(),
                        ),
                        null,
                        false,
                        {},
                    )
                }
            time("Programme created, saved and previewed") { make() }
            val made = make().draft!!
            time("Saved preview opened") { model.run { open(made.id()) {} } }
            time("Workout edited in the preview") { i ->
                val draft = model.state.value.draft!!.programme()
                val workout = draft.workouts()[1 + Math.floorMod(i, draft.workouts().size - 1)]
                model.run { reorder(workout.id(), workout.definition().slots()[0].id(), 1) }
            }
            model.run { activate(state.value.draft!!, "accept", {}) }
            time("Programme screen loaded") { planner().run { reload() } }
            time("Later workouts prepared for a change") {
                val state = model.run { prepareFuture {} }
                model.run { delete(state.draft!!.id(), state.draft!!.revision()) }
            }
        } finally {
            scope.cancel()
            db.close()
            file.delete()
        }
    }

    @Test
    fun programmeWork() {
        val text =
            StringBuilder(
                "work\tearlier workouts\truns\tmedian ms\t95th percentile ms\tslowest ms\n"
            )
        measure(10, text)
        measure(1000, text)
        File("build/programme036/timings.tsv").writeText("$text")
        assertTrue(
            text
                .lines()
                .drop(1)
                .filter { it.isNotBlank() }
                .all { it.split("\t")[4].toDouble() < 5_000 },
            "$text",
        )
    }

    /** A block 0.35.1 wrote itself, moved to the current programme format from a fresh copy. */
    @Test
    fun anOlderBlockIsMovedOnce() {
        val folder = File("build/programme036").apply { mkdirs() }
        val seed = File("../scripts/audit/seeds/older-block.sqlite.gz")
        val ms =
            List(25) { run ->
                    val file = File(folder, "older-$run.db").apply { delete() }
                    java.util.zip.GZIPInputStream(seed.inputStream()).use { from ->
                        file.outputStream().use { from.copyTo(it) }
                    }
                    val db = JdbcDatabase("jdbc:sqlite:${file.path}")
                    try {
                        val from = System.nanoTime()
                        val result = convertOlderBlock(db)
                        val took = (System.nanoTime() - from) / 1e6
                        assertEquals(SqliteStrengthProgramming.OlderBlock.CONVERTED, result)
                        assertEquals(
                            SqliteStrengthProgramming.OlderBlock.NONE,
                            convertOlderBlock(db),
                        )
                        took
                    } finally {
                        db.close()
                        file.delete()
                    }
                }
                .drop(5)
                .sorted()
        File(folder, "migration.tsv")
            .writeText(
                "work\truns\tmedian ms\t95th percentile ms\tslowest ms\n" +
                    listOf(ms[10], ms[19], ms.last()).joinToString(
                        "\t",
                        "Older block moved, 12 sessions\t20\t",
                    ) {
                        "%.1f".format(java.util.Locale.ROOT, it)
                    } +
                    "\n"
            )
    }
}
