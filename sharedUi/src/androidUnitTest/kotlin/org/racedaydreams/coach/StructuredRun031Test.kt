package org.racedaydreams.coach

import kotlin.test.*
import org.racedaydreams.storage.*

/** 0.31 (PM31-04): the preserved plan of a structured run, read on both platforms. */
class StructuredRun031Test {
    @Test
    fun theStoredPlanAndEventsAreReadAndADamagedOneIsLeftOut() {
        val db = JdbcDatabase("jdbc:sqlite::memory:")
        try {
            ApplicationSchema.open(db) {
                ApplicationSchema.NewInstallation("2026-12-20T09:00:00Z", "x")
            }
            fun put(id: String, payload: String) =
                db.execute(
                    "INSERT INTO coach_support(kind,id,payload) VALUES('execution',?,?)",
                    listOf(SqlValue.Text(id), SqlValue.Text(payload)),
                )
            val step =
                """{"label":"Work","kind":"RUN","metres":1000,"millis":null,"fast":290.0,"slow":310.0,"rpe":null}"""
            put(
                "race",
                """{"version":1,"mode":"race","steps":[$step],"goalMetres":5000,"raceName":"Local 5K","targetSeconds":1500,"predictionLow":null,"interrupted":true,"events":[{"type":"STEP_STARTED","step":0,"active":0,"metres":0},{"type":"STEP_COMPLETED","step":0,"active":300000,"metres":1000.5}]}""",
            )
            put("damaged", """{"version":1,"mode":"workout","steps":[]}""")
            val support = SqliteRunningSupportArchives(db)
            val race = assertNotNull(support.structuredRun("race"))
            assertTrue(race.interrupted)
            assertEquals(1500, race.targetSeconds)
            assertNull(race.predictionLow)
            assertEquals("Local 5K", race.raceName)
            assertEquals(1000.0, race.steps.single().metres())
            assertEquals(1000.5, race.events.last().metres)
            assertNull(support.structuredRun("damaged"))
            assertNull(support.structuredRun("none"))
        } finally {
            db.close()
        }
    }
}
