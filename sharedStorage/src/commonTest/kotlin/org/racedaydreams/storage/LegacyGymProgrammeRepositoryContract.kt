package org.racedaydreams.storage

import kotlin.test.*
import kotlinx.serialization.json.*
import org.racedaydreams.domain.strength.GymProgramme
import org.racedaydreams.domain.time.*

abstract class LegacyGymProgrammeRepositoryContract {
    protected abstract fun database(): SqlDatabase

    private val at = StoredInstant.parse("2026-11-16T09:00:00.123456789Z")
    private val start = CalendarDates.of(2026, 11, 17)

    private fun programme(version: Int = 1, id: String = "programme"): GymProgramme =
        GymProgramme(
            id,
            version,
            at,
            "Athlete accepted",
            GymProgramme.Settings(
                GymProgramme.Goal.STRENGTH,
                GymProgramme.Priority.BALANCED,
                GymProgramme.Experience.INTERMEDIATE,
                setOf(DayOfWeek.TUESDAY),
                1,
                setOf("full gym"),
                45,
                GymProgramme.Effort.RIR,
            ),
            start,
            start.plusDays(41),
            listOf(
                GymProgramme.Session(
                    "session",
                    start,
                    "Upper",
                    listOf(
                        GymProgramme.Prescription(
                            "bench-press",
                            2,
                            4,
                            6,
                            null,
                            null,
                            6,
                            8,
                            180,
                            "Retained intention",
                            82.25,
                        )
                    ),
                    "Original explanation",
                )
            ),
            listOf("Retained trade-off"),
        )

    private fun <T> storage(block: (SqlDatabase, SqliteLegacyGymProgrammes) -> T): T {
        val db = database()
        try {
            ApplicationSchema.open(db) {
                ApplicationSchema.NewInstallation(at.toString(), "test-install")
            }
            return block(db, SqliteLegacyGymProgrammes(db))
        } finally {
            db.close()
        }
    }

    @Test
    fun archiveSnapshotRetainsHistoryAndDecisionsWithoutChangingCurrentOrActuals() =
        storage { db, plans ->
            OlderGymBlocks.save(db, programme())
            OlderGymBlocks.decide(
                db,
                "decision-1",
                programme(),
                programme(2),
                "session",
                "bench-press",
                "Reviewed evidence",
                at,
            )
            val changes = db.query("SELECT total_changes()")
            val snapshot = plans.archiveSnapshot()
            assertEquals(plans.versions().toSet(), snapshot.programmes.values.toSet())
            assertEquals("programme:v2", snapshot.current)
            assertEquals(plans.decisions(), snapshot.decisions)
            assertEquals(changes, db.query("SELECT total_changes()"))
            assertTrue(db.query("SELECT id FROM strength_sessions").isEmpty())
            OlderGymBlocks.stop(db)
            val disabled = plans.archiveSnapshot()
            assertNull(disabled.current)
            assertEquals(2, disabled.programmes.size)
        }

    @Test
    fun archivePreflightRejectsOversizedHistoryBeforeLoadingPayloadsAndPreservesRows() =
        storage { db, plans ->
            OlderGymBlocks.save(db, programme())
            db.execute("UPDATE gym_plan_versions SET payload=CAST(zeroblob(33554433) AS TEXT)")
            val changes = db.query("SELECT total_changes()")
            val guarded =
                object : SqlDatabase by db {
                    override fun query(
                        sql: String,
                        arguments: List<SqlValue>,
                    ): List<List<SqlValue>> {
                        check(!sql.contains("ORDER BY rowid")) {
                            "Preflight must run before loading payloads."
                        }
                        return db.query(sql, arguments)
                    }
                }
            val error =
                assertFailsWith<IllegalArgumentException> {
                    SqliteLegacyGymProgrammes(guarded).archiveSnapshot()
                }
            assertTrue(error.message!!.contains("whole-backup budget"))
            assertEquals(changes, db.query("SELECT total_changes()"))
            assertEquals(
                1L,
                db.query("SELECT COUNT(*) FROM gym_plan_versions").single().single().sqlLong(),
            )
        }

    @Test
    fun versionsStayImmutableAndDisablingNeverDeletesEvidence(): Unit = storage { db, plans ->
        assertNull(plans.current())
        assertTrue(plans.versions().isEmpty())
        val first = programme()
        val second = programme(2).copy(reason = "Explicit future change")
        OlderGymBlocks.save(db, first)
        OlderGymBlocks.save(db, second)
        assertEquals(listOf(second, first), plans.versions())
        assertEquals(first, plans.version("programme", 1))
        assertEquals(second, plans.current())
        OlderGymBlocks.stop(db)
        assertNull(plans.current())
        assertEquals(listOf(second, first), plans.versions())
        assertTrue(db.query("SELECT id FROM strength_sessions").isEmpty())
        assertTrue(db.query("SELECT id FROM manual_results").isEmpty())
    }

    @Test
    fun explicitKeepAndIncreaseUseRealDecisionHistoryWithoutFabricatingActuals(): Unit =
        storage { db, plans ->
            OlderGymBlocks.save(db, programme())
            OlderGymBlocks.decide(
                db,
                "decision-2",
                programme(),
                null,
                "session",
                "bench-press",
                "Exact recorded evidence",
                at,
            )
            assertEquals(1, plans.versions().size)
            assertEquals("KEEP", plans.decisions().single().choice)
            assertEquals(at, plans.decisions().single().at)
            OlderGymBlocks.decide(
                db,
                "decision-3",
                programme(),
                programme(2),
                "session",
                "bench-press",
                "Reviewed increase",
                at,
            )
            assertEquals(programme(2), plans.current())
            assertEquals(listOf("KEEP", "INCREASE"), plans.decisions().map { it.choice })
            assertEquals("programme:v2", plans.decisions().last().resultingVersion)
            assertTrue(db.query("SELECT id FROM strength_sessions").isEmpty())
        }

    @Test
    fun exactVersionLookupUsesOriginalWhitespaceAndValidatesIndexedIdentity(): Unit =
        storage { db, plans ->
            for (id in listOf(null, "", "\u2003")) assertFailsWith<IllegalArgumentException> {
                plans.version(id, 1)
            }
            assertFailsWith<IllegalArgumentException> { plans.version("programme", 0) }
            assertNull(plans.version("missing", 1))
            val unusual = programme(id = "\u00a0")
            OlderGymBlocks.save(db, unusual)
            assertEquals(unusual, plans.version("\u00a0", 1))
            OlderGymBlocks.stop(db)
            val first = programme(id = "kept\u0000🏋️")
            OlderGymBlocks.save(db, first)
            assertEquals(first, plans.version(first.id(), 1))
            db.execute(
                "UPDATE gym_plan_versions SET payload=? WHERE version_id=?",
                listOf(
                    SqlValue.Text(
                        LegacyGymProgrammePayloadJson.encode(first.copy(id = "different"))
                    ),
                    SqlValue.Text("${first.id()}:v1"),
                ),
            )
            assertFailsWith<IllegalArgumentException> { plans.version(first.id(), 1) }
            assertFailsWith<IllegalArgumentException> { plans.current() }
            assertEquals(2, db.query("SELECT version_id FROM gym_plan_versions").size)
        }

    @Test
    fun legacyOptionalReferencesAndWholeNumericValuesRemainSupported(): Unit = storage { _, _ ->
        val first = programme()
        val encoded = LegacyGymProgrammePayloadJson.encode(first)
        assertEquals(first, LegacyGymProgrammePayloadJson.decode(encoded))
        assertEquals(
            first,
            LegacyGymProgrammePayloadJson.decode(
                encoded.replace("\"version\":1", "\"version\":1e0")
            ),
        )
        val root = Json.parseToJsonElement(encoded).jsonObject
        val session = root.getValue("sessions").jsonArray.single().jsonObject
        val p = session.getValue("exercises").jsonArray.single().jsonObject
        val old =
            JsonObject(
                    root +
                        ("sessions" to
                            JsonArray(
                                listOf(
                                    JsonObject(
                                        session +
                                            ("exercises" to
                                                JsonArray(listOf(JsonObject(p - "referenceKg"))))
                                    )
                                )
                            ))
                )
                .toString()
        assertNull(
            LegacyGymProgrammePayloadJson.decode(old)
                .sessions()
                .single()
                .exercises()
                .single()
                .referenceLoadKg()
        )
        val decision =
            LegacyGymProgrammePayloadJson.Decision(
                "d",
                "programme:v1",
                "programme:v1",
                "session",
                "bench-press",
                "KEEP",
                "Evidence",
                at,
            )
        assertEquals(
            decision,
            LegacyGymProgrammePayloadJson.decodeDecision(
                LegacyGymProgrammePayloadJson.encodeDecision(decision)
            ),
        )
        assertFailsWith<IllegalArgumentException> {
            LegacyGymProgrammePayloadJson.decodeDecision(
                LegacyGymProgrammePayloadJson.encodeDecision(decision.copy(choice = "AUTO"))
            )
        }
    }

    @Test
    fun duplicateDaysAndOversizeCollectionsRejectWithoutLosingRetainedVersions(): Unit =
        storage { db, plans ->
            OlderGymBlocks.save(db, programme())
            val root =
                Json.parseToJsonElement(LegacyGymProgrammePayloadJson.encode(programme(2)))
                    .jsonObject
            val invalid =
                listOf(
                    JsonObject(
                        root +
                            ("days" to
                                JsonArray(
                                    listOf(JsonPrimitive("TUESDAY"), JsonPrimitive("TUESDAY"))
                                ))
                    ),
                    JsonObject(root + ("sessions" to JsonArray(List(57) { JsonNull }))),
                    JsonObject(
                        root + ("tradeoffs" to JsonArray(List(301) { JsonPrimitive("note") }))
                    ),
                )
            for (payload in invalid) assertFailsWith<IllegalArgumentException> {
                LegacyGymProgrammePayloadJson.decode(payload.toString())
            }
            assertEquals(programme(), plans.current())
            assertEquals(listOf(programme()), plans.versions())
        }
}
