package org.racedaydreams.storage

import kotlin.test.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.time.*

class SqliteCoachSnapshotReadsTest {
    private val now = StoredInstant.parse("2026-12-03T12:00:00Z")
    private val today = CalendarDates.of(2026, 12, 3)

    @Test
    fun reusesOnlyExactlyEqualRowsAcrossInsertEditDeleteAndReordering() {
        fun row(value: String) = listOf(SqlValue.Text(value))
        val reads = mutableListOf<String>()
        val memo = SnapshotRowDecoder {
            reads.add(it.single().sqlText())
            Any()
        }
        val autumn = memo.decode(listOf(row("first"), row("second")))
        assertSame(autumn, memo.decode(listOf(row("first"), row("second"))))
        val reordered = memo.decode(listOf(row("new"), row("second"), row("first edited")))
        assertSame(autumn[1], reordered[1])
        assertNotSame(autumn[0], reordered[2])
        assertSame(reordered[2], memo.decode(listOf(row("first edited"))).single())
        assertEquals(listOf("first", "second", "new", "first edited"), reads)
        memo.decode(listOf(row("X".repeat(1_000_001))))
        val afterOversize = memo.decode(listOf(row("first edited")))
        assertNotSame(reordered[2], afterOversize.single())
    }

    @Test
    fun snapshotMatchesAuthoritativeRepositoriesAcrossIndependentWritesAndReplacement() {
        val db = JdbcDatabase("jdbc:sqlite::memory:")
        try {
            ApplicationSchema.open(db) { ApplicationSchema.NewInstallation(now.toString(), "4d") }
            val snapshot = SqliteCoachSnapshotReads(db) { now }
            val activities = SqliteActivities(db) { now }
            val coaching =
                SqliteCoachingRepository(db, { now }, { "id" }, PortableLegacyStrengthFingerprint)
            val native = run("native", "rdd")
            val external = run("external", "health-connect")
            val workout = LegacyFingerprintFixtures.session("original")
            activities.upsertManualActivity(native)
            activities.applyImport("health-connect", listOf(external), emptyList(), "1")
            coaching.saveStrength(workout)
            coaching.saveCurrent(CoachingArchiveFixtures.version())
            fun assertReference(date: LocalDate = today) {
                assertEquals(activities.coachingActivities(date), snapshot.activities(date))
                assertEquals(coaching.strength(), snapshot.strength())
                assertEquals(coaching.current(), snapshot.plans().current)
                assertEquals(coaching.versions(), snapshot.plans().versions)
            }
            assertReference()
            val retainedStrength = snapshot.strength()
            val retainedPlan = snapshot.plans().current
            val retainedNative = snapshot.activities(today).single { it.id() == native.id() }
            SqliteShoes(db)
                .saveShoe(Shoe("trainer", "Synthetic", "Daily", null, 0.0, false, null, true))
            activities.assignShoe(external.id(), "trainer")
            activities.saveActivityNotes(external.id(), "retained note", 6.0)
            assertReference()
            assertSame(retainedStrength, snapshot.strength())
            assertSame(retainedPlan, snapshot.plans().current)
            assertSame(retainedNative, snapshot.activities(today).single { it.id() == native.id() })
            activities.reviewDuplicateRun(external.id(), native.id(), DuplicateRunChoice.SEPARATE)
            assertReference()
            assertEquals(2, PhysicalRunSessions.reviewedEvidence(snapshot.activities(today)).size)
            val retainedRuns = snapshot.activities(today)
            coaching.saveStrength(workout.copy(notes = "corrected"))
            assertReference()
            assertNotSame(retainedStrength.single(), snapshot.strength().single())
            assertSame(retainedRuns.first(), snapshot.activities(today).first())
            activities.applyImport(
                "health-connect",
                emptyList(),
                listOf(external.source().recordId()),
                "2",
            )
            assertReference(today.plusDays(29))
            assertEquals(native.id(), snapshot.activities(today).single().id())
            coaching.deleteStrength(workout.id())
            activities.deleteActivity(native.id())
            db.execute("DELETE FROM coach_current_plan")
            assertReference()
            assertNull(snapshot.plans().current)
            assertTrue(snapshot.strength().isEmpty())
            assertTrue(snapshot.activities(today).isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun groupsPointCountsAndRechecksRawDetailAndDateWindowOnEveryRead() {
        val raw = JdbcDatabase("jdbc:sqlite::memory:")
        var counts = 0
        val db =
            object : SqlDatabase by raw {
                override fun query(sql: String, arguments: List<SqlValue>): List<List<SqlValue>> {
                    if ("COUNT(*)" in sql && "recording_points" in sql) {
                        counts++
                        val plan =
                            raw.query("EXPLAIN QUERY PLAN $sql", arguments).map {
                                it.last().sqlText()
                            }
                        assertTrue(
                            plan.any { "SEARCH p" in it && "session_id=?" in it },
                            plan.toString(),
                        )
                    }
                    return raw.query(sql, arguments)
                }
            }
        try {
            ApplicationSchema.open(db) { ApplicationSchema.NewInstallation(now.toString(), "4d") }
            val source = SqliteActivities(db) { now }
            val detail = SqliteCoachSnapshotReads(db) { now }
            for (id in listOf("a", "b")) {
                val activity = run(id, "rdd").copy(distanceMetres = 17.0)
                source.upsertManualActivity(activity)
                db.execute(
                    "INSERT INTO recording_sessions VALUES(?,?,?,?,?,?)",
                    listOf(
                        SqlValue.Text(id),
                        SqlValue.Text("FINISHED"),
                        SqlValue.Text(activity.start().toString()),
                        SqlValue.Integer(0),
                        SqlValue.Integer(60_000),
                        SqlValue.Text(id),
                    ),
                )
                val point =
                    org.racedaydreams.domain.recording.RunMetricsEngine.Point(
                        org.racedaydreams.domain.recording.RunMetricsEngine.Fix(
                            activity.start(),
                            0,
                            0.0,
                            0.0,
                            4.0,
                            null,
                            null,
                            null,
                        ),
                        17.0,
                        0,
                        0,
                        false,
                        130.0,
                        null,
                    )
                db.execute(
                    "INSERT INTO recording_points VALUES(?,?,?)",
                    listOf(
                        SqlValue.Text(id),
                        SqlValue.Integer(0),
                        SqlValue.Text(RecordingPointJson.encode(point)),
                    ),
                )
            }
            val first = detail.activities(today)
            assertEquals(1, counts)
            assertEquals(listOf(1, 1), first.map { it.samples().size })
            assertEquals(source.activityDetail("a"), first.first())
            db.execute("DELETE FROM recording_points WHERE session_id='a'")
            assertEquals(listOf(0, 1), detail.activities(today).map { it.samples().size })
            assertEquals(2, counts)
            assertTrue(detail.activities(today.plusDays(29)).all { it.samples().isEmpty() })
            assertEquals(2, counts)
        } finally {
            db.close()
        }
    }

    private fun run(id: String, provider: String) =
        ActivityRecord(
            id,
            SourceIdentity(provider, id, "sample.writer"),
            now.minusSeconds(3600),
            now.minusSeconds(1800),
            Offsets.ofTotalSeconds(0),
            Offsets.ofTotalSeconds(0),
            5000.0,
            Durations.ofSeconds(1800),
            null,
            null,
            null,
            null,
            null,
            null,
            emptyList(),
            emptyList(),
            null,
            null,
        )
}
