package org.racedaydreams.storage

import java.nio.file.Files
import java.nio.file.Path
import kotlin.math.ceil
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.health.HealthImportPolicy
import org.racedaydreams.domain.recording.RunMetricsEngine.Fix
import org.racedaydreams.domain.recording.RunMetricsEngine.Point
import org.racedaydreams.domain.time.*

/** Host-side diagnostic only. Timings are reported, never enforced. */
class Part4aStorageBenchmarkTest {
    private val now = StoredInstant.parse("2026-12-03T12:00:00Z")
    private val today = CalendarDates.of(2026, 12, 3)
    private val provider = "health-connect"
    private val strengthFixture = LegacyFingerprintFixtures.session("Synthetic strength note")

    @Test
    fun measureProductionRepositoriesWithDeterministicHistories() {
        if (System.getenv("RDD_PART4A_BENCHMARK") != "1") return
        for ((runs, sessions, days) in
            listOf(Triple(30, 30, 91), Triple(250, 150, 548), Triple(1000, 500, 1826))) {
            val path = Files.createTempFile("rdd-part4a-", ".sqlite")
            val db = CountedDatabase(JdbcDatabase("jdbc:sqlite:$path"))
            try {
                benchmark(db, path, runs, sessions, days)
            } finally {
                db.close()
                Files.deleteIfExists(path)
            }
        }
    }

    private fun benchmark(db: CountedDatabase, path: Path, runs: Int, sessions: Int, days: Int) {
        ApplicationSchema.open(db) { ApplicationSchema.NewInstallation(now.toString(), "part4a") }
        val activities = SqliteActivities(db) { now }
        val coaching =
            SqliteCoachingRepository(
                db,
                { now },
                { "part4a-plan" },
                PortableLegacyStrengthFingerprint,
            )
        val retained = mutableListOf<ActivityRecord>()
        var points = 0
        db.transaction {
            SqliteShoes(db)
                .saveShoe(Shoe("fixture-shoe", "Synthetic", "Daily", null, 0.0, false, null, true))
            for (i in 0 until runs) {
                val imported = i % 5 == 1
                val native = i % 5 != 1 && i % 5 != 4
                val offset = if (imported) 60 else 0
                val slot = if (imported) i - 1 else i
                val start = before(86_400L * (1L + days.toLong() * slot / runs) - offset)
                val partial = native && i % 11 == 3
                val quality =
                    if (partial)
                        RecordingQuality(
                            RecordingQualityLevel.PARTIAL,
                            4200.0,
                            1_800_000,
                            0,
                            1_200_000,
                            600_000,
                            600_000,
                            false,
                        )
                    else null
                val source = if (imported) provider else if (native) "rdd" else "manual"
                val run = activity("activity-$i", source, start, quality)
                if (imported) retained += run else activities.upsertManualActivity(run)
                if (native) points += seedRoute(db, run, if (partial) 80 else 120)
            }
            activities.applyImport(provider, retained, emptyList(), "initial-fixture")
            for (i in 0 until sessions) {
                coaching.saveStrength(
                    strengthFixture.copy(
                        id = "strength-$i",
                        startedAt = before(86_400L * (1L + days.toLong() * i / sessions)),
                    )
                )
            }
            coaching.saveCurrent(CoachingArchiveFixtures.version())
            coaching.saveProposal(CoachingArchiveFixtures.proposal())
            SqliteAthleteProfile(db).save(CoachingArchiveFixtures.profile())
            SqliteSettings(db).putSetting("baseline.reviewed", "true")
        }
        activities.reviewDuplicateRun("activity-0", "activity-1", DuplicateRunChoice.COUNT_OTHER)
        System.getenv("RDD_PART4A_FIXTURES")?.let { directory ->
            val target = Files.createDirectories(Path.of(directory)).resolve("part4a-$runs.sqlite")
            Files.copy(path, target)
        }
        assertEquals(runs, activities.activitySummaries().size)
        assertEquals(sessions, coaching.strength().size)
        val start = before(84L * 86_400)
        val inWindow = retained.filter { !it.start().isBefore(start) }
        fun importBatch(windowRuns: List<ActivityRecord>) =
            HealthImportPolicy.Batch(
                provider,
                windowRuns,
                emptyList(),
                "next-fixture",
                start,
                now,
                true,
            )
        println(
            "part4a | dataset | runs=$runs | strength=$sessions | routePoints=$points | imported=${retained.size} | 84d=${inWindow.size}"
        )
        for (row in
            db.query(
                "EXPLAIN QUERY PLAN SELECT a.payload,n.provider,n.notes,n.rpe,n.shoe_id,r.planned_workout_id FROM activities a LEFT JOIN activity_annotations n ON a.provider=n.provider AND a.record_id=n.record_id LEFT JOIN run_responses r ON r.activity_id=a.id ORDER BY a.start_millis DESC,a.id LIMIT 30"
            )) {
            println("part4a | page plan | ${row.last().sqlText()}")
        }
        measure(db, "cached_first_page_30") {
            assertEquals(30, activities.activitySummaryPage(null, null, 30).size)
        }
        measure(db, "coaching_activity_read") {
            assertEquals(runs, activities.coachingActivities(today).size)
        }
        measure(db, "gateway_existing_full_read") {
            assertEquals(runs, activities.activities().size)
        }
        measure(db, "plan_pointer_and_versions") {
            assertEquals("v1", coaching.current()?.id())
            assertEquals(1, coaching.versions().size)
        }
        measure(db, "strength_history_read") { assertEquals(sessions, coaching.strength().size) }
        measure(db, "selected_workout_and_previous_lookup") {
            val history = coaching.strength()
            val selected = history.first { it.id() == "strength-0" }
            val exercise = selected.exercises().first().exercise()
            assertTrue(
                history.asSequence().drop(1).any { workout ->
                    workout.exercises().any { it.exercise() == exercise }
                }
            )
        }
        val newWorkout = strengthFixture.copy(id = "benchmark-save", startedAt = before(1800))
        measure(db, "strength_insert", prepare = { coaching.deleteStrength(newWorkout.id()) }) {
            coaching.saveStrength(newWorkout)
        }
        measure(db, "strength_edit_reused_id") {
            coaching.saveStrength(newWorkout.copy(notes = "Updated synthetic note"))
        }
        measure(
            db,
            "strength_insert_plus_snapshot_storage_subset",
            prepare = { coaching.deleteStrength(newWorkout.id()) },
        ) {
            coaching.saveStrength(newWorkout)
            assertEquals(sessions + 1, coaching.strength().size)
            assertEquals(runs, activities.coachingActivities(today).size)
            assertEquals(1, coaching.versions().size)
        }
        if (System.getenv("RDD_PART4D_BENCHMARK") == "1") {
            val snapshot = SqliteCoachSnapshotReads(db) { now }
            val history = coaching.strength()
            measure(db, "part4d_strength_today_domain_only") {
                org.racedaydreams.domain.presentation.StrengthTodaySummary.from(
                    null,
                    history,
                    emptyList(),
                    today,
                    now,
                )
            }
            measure(db, "part4d_unprimed_storage_subset") {
                val cold = SqliteCoachSnapshotReads(db) { now }
                assertEquals(runs, cold.activities(today).size)
                assertEquals(sessions + 1, cold.strength().size)
                assertEquals("v1", cold.plans().current?.id())
            }
            measure(db, "part4d_retained_storage_subset") {
                assertEquals(runs, snapshot.activities(today).size)
                assertEquals(sessions + 1, snapshot.strength().size)
                assertEquals("v1", snapshot.plans().current?.id())
            }
            measure(
                db,
                "part4d_strength_insert_plus_snapshot_storage_subset",
                prepare = {
                    coaching.deleteStrength(newWorkout.id())
                    snapshot.strength()
                },
            ) {
                coaching.saveStrength(newWorkout)
                assertEquals(sessions + 1, snapshot.strength().size)
                assertEquals(runs, snapshot.activities(today).size)
                assertEquals("v1", snapshot.plans().current?.id())
            }
            return
        }
        val initialBatch = importBatch(inWindow)
        measure(
            db,
            "provider_free_initial_window",
            prepare = {
                activities.applyImport(
                    provider,
                    emptyList(),
                    inWindow.map { it.source().recordId() },
                    null,
                )
            },
        ) {
            assertEquals(runs - inWindow.size, activities.activities().size)
            HealthImportPolicy.commit(activities, initialBatch)
        }
        measure(
            db,
            "part4b_initial_window",
            prepare = {
                activities.applyImport(
                    provider,
                    emptyList(),
                    inWindow.map { it.source().recordId() },
                    null,
                )
            },
        ) {
            val previous = activities.importToken(provider)
            val projection =
                activities.providerActivities(provider).associateBy { it.source().recordId() }
            HealthImportPolicy.commitIncremental(
                activities,
                initialBatch.copy(completeSnapshot = false),
                projection,
                previous,
            )
            assertEquals(0, db.routeReads)
        }
        for (newCount in listOf(0, 1, 10, 50)) {
            val newRuns =
                (1..newCount).map { i -> activity("new-$i", provider, before(i * 7200L), null) }
            val batch = importBatch(inWindow + newRuns)
            measure(
                db,
                "provider_free_reconcile_${newCount}_new",
                prepare = {
                    activities.applyImport(
                        provider,
                        emptyList(),
                        newRuns.map { it.source().recordId() },
                        "before-fixture",
                    )
                },
            ) {
                // syncLocked reads once before staging; policy reads again for reconciliation.
                assertEquals(runs, activities.activities().size)
                HealthImportPolicy.commit(activities, batch)
            }
            measure(
                db,
                "part4b_reconcile_${newCount}_new",
                prepare = {
                    activities.applyImport(
                        provider,
                        emptyList(),
                        newRuns.map { it.source().recordId() },
                        "before-fixture",
                    )
                },
            ) {
                val previous = activities.importToken(provider)
                val projection =
                    activities.providerActivities(provider).associateBy { it.source().recordId() }
                HealthImportPolicy.commitIncremental(
                    activities,
                    importBatch(newRuns).copy(completeSnapshot = false),
                    projection,
                    previous,
                )
                assertEquals(0, db.routeReads)
                if (newCount == 0) {
                    assertEquals(2, db.reads)
                    assertEquals(1, db.writes) // Checkpoint only.
                    assertEquals(retained.size + 1, db.rows)
                }
            }
            assertEquals(runs + newCount, activities.activitySummaries().size)
        }
    }

    private fun before(seconds: Long) = Instants.ofEpochSecond(now.getEpochSecond() - seconds)

    private fun activity(id: String, source: String, start: Instant, quality: RecordingQuality?) =
        ActivityRecord(
            id,
            SourceIdentity(source, id, "synthetic.writer"),
            start,
            Instants.ofEpochSecond(start.getEpochSecond() + 1800),
            Offsets.ofTotalSeconds(0),
            Offsets.ofTotalSeconds(0),
            if (quality == null) 5000.0 else null,
            Durations.ofSeconds(1800),
            147.0,
            170.0,
            null,
            null,
            null,
            "Synthetic fixture",
            emptyList(),
            emptyList(),
            null,
            null,
            recordingQuality = quality,
        )

    private fun seedRoute(db: SqlDatabase, run: ActivityRecord, count: Int): Int {
        val id = run.id()
        db.execute(
            "INSERT INTO recording_sessions VALUES(?,?,?,?,?,?)",
            listOf(
                SqlValue.Text(id),
                SqlValue.Text("FINISHED"),
                SqlValue.Text(run.start().toString()),
                SqlValue.Integer(0),
                SqlValue.Integer(1_800_000),
                SqlValue.Text(id),
            ),
        )
        repeat(count) { i ->
            val elapsed = i * 15L
            val point =
                Point(
                    Fix(
                        Instants.ofEpochSecond(run.start().getEpochSecond() + elapsed),
                        elapsed * 1000,
                        i * 0.0003,
                        0.0,
                        4.0,
                        null,
                        null,
                        null,
                    ),
                    i * 42.0,
                    elapsed * 1000,
                    0,
                    false,
                    140.0 + i % 20,
                    null,
                )
            db.execute(
                "INSERT INTO recording_points VALUES(?,?,?)",
                listOf(
                    SqlValue.Text(id),
                    SqlValue.Integer(i.toLong()),
                    SqlValue.Text(RecordingPointJson.encode(point)),
                ),
            )
        }
        return count
    }

    private fun measure(
        db: CountedDatabase,
        label: String,
        prepare: () -> Unit = {},
        work: () -> Unit,
    ) {
        repeat(3) {
            prepare()
            db.reset()
            work()
        }
        val duration = mutableListOf<Double>()
        val queryDuration = mutableListOf<Double>()
        repeat(15) {
            prepare()
            db.reset()
            val start = System.nanoTime()
            work()
            duration += (System.nanoTime() - start) / 1e6
            queryDuration += db.queryNanos / 1e6
        }
        duration.sort()
        val median = duration[7]
        val p90 = duration[ceil(duration.size * .9).toInt() - 1]
        println(
            "part4a | $label | n=15 | median=%.3f ms | p90=%.3f ms | reads=%d | writes=%d | rows=%d | route reads=%d | query median=%.3f ms"
                .format(
                    java.util.Locale.ROOT,
                    median,
                    p90,
                    db.reads,
                    db.writes,
                    db.rows,
                    db.routeReads,
                    queryDuration.sorted()[7],
                )
        )
    }

    private class CountedDatabase(private val database: SqlDatabase) : SqlDatabase by database {
        var reads = 0
        var writes = 0
        var rows = 0
        var routeReads = 0
        var queryNanos = 0L

        fun reset() {
            reads = 0
            writes = 0
            rows = 0
            routeReads = 0
            queryNanos = 0
        }

        override fun query(sql: String, arguments: List<SqlValue>): List<List<SqlValue>> {
            reads++
            if ("FROM recording_points" in sql && "payload" in sql) routeReads++
            val start = System.nanoTime()
            return database.query(sql, arguments).also {
                queryNanos += System.nanoTime() - start
                rows += it.size
            }
        }

        override fun execute(sql: String, arguments: List<SqlValue>) {
            writes++
            database.execute(sql, arguments)
        }
    }
}
