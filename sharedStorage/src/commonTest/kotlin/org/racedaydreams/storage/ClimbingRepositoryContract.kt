package org.racedaydreams.storage

import kotlin.test.*
import org.racedaydreams.domain.climbing.*
import org.racedaydreams.domain.time.*

/** Bouldering storage on each platform's real SQLite. */
abstract class ClimbingRepositoryContract {
    abstract fun database(): SqlDatabase

    private val at = Instants.ofEpochSecond(1_795_000_000)
    private val utc = Offsets.ofTotalSeconds(0)

    private fun storage(block: (SqliteClimbing, SqlDatabase) -> Unit) {
        val db = database()
        try {
            ApplicationSchema.open(db) {
                ApplicationSchema.NewInstallation(at.toString(), "climbing-test")
            }
            block(SqliteClimbing(db), db)
        } finally {
            db.close()
        }
    }

    private fun session(id: String, seconds: Long = 0, vararg problems: ClimbingProblem) =
        ClimbingSession(
            id,
            Instants.ofEpochSecond(at.getEpochSecond() + seconds),
            utc,
            3600,
            "",
            "",
            problems.toList(),
        )

    private val flash =
        ClimbingProblem("p", ClimbingGrade(GradeSystem.V_SCALE, "V4"), 1, ClimbOutcome.FLASH)

    @Test
    fun savingTheSameSessionTwiceIsHarmlessButAConflictingIdentityIsRejected() =
        storage { climbs, db ->
            val s = session("s", 0, flash)
            climbs.saveNew(s)
            climbs.saveNew(s)
            assertEquals(listOf(s), climbs.sessions())
            val before = db.query("SELECT payload FROM climbing_sessions")
            assertFailsWith<IllegalArgumentException> {
                climbs.saveNew(s.copy(notes = "different"))
            }
            assertEquals(before, db.query("SELECT payload FROM climbing_sessions"))
        }

    @Test
    fun sessionsAreNewestFirstAndCanBeCorrectedAndDeleted() = storage { climbs, _ ->
        climbs.saveNew(session("older", 0))
        climbs.saveNew(session("newer", 7200, flash))
        assertEquals(listOf("newer", "older"), climbs.sessions().map { it.id })
        val corrected =
            climbs.session("older")!!.copy(location = "Corrected gym", durationSeconds = 4500)
        climbs.update(corrected)
        assertEquals(corrected, climbs.session("older"))
        climbs.delete("newer")
        assertNull(climbs.session("newer"))
        assertFailsWith<IllegalArgumentException> { climbs.update(session("missing")) }
    }

    @Test
    fun anInterruptedDraftSurvivesAndFinishingSavesAndClearsItTogether() = storage { climbs, db ->
        assertNull(climbs.draft())
        val draft = ClimbingDraft("live", at, utc, null, "Wall", "", listOf(flash))
        climbs.saveDraft(draft)
        // A new connection (for example after the app was closed) sees the same unsaved draft.
        assertEquals(draft, SqliteClimbing(db).draft())
        climbs.saveDraft(draft.copy(notes = "updated"))
        assertEquals("updated", climbs.draft()!!.notes)
        climbs.finish(draft.toSession(3000))
        assertNull(climbs.draft())
        assertEquals(3000, climbs.session("live")!!.durationSeconds)
        // Repeating finish after a crash between taps cannot duplicate the session.
        climbs.finish(draft.toSession(3000))
        assertEquals(1, climbs.sessions().size)
    }

    @Test
    fun finishingADifferentSessionKeepsTheCurrentDraft() = storage { climbs, _ ->
        val draft = ClimbingDraft("current", at, utc, null, "", "", emptyList())
        climbs.saveDraft(draft)
        climbs.finish(session("manual-log"))
        assertEquals(draft, climbs.draft())
    }

    @Test
    fun gradePreferenceDefaultsToVScaleAndPersists() = storage { climbs, _ ->
        assertEquals(GradeSystem.V_SCALE, climbs.gradeSystem())
        climbs.gradeSystem(GradeSystem.FONTAINEBLEAU)
        assertEquals(GradeSystem.FONTAINEBLEAU, climbs.gradeSystem())
        climbs.gradeSystem(GradeSystem.V_SCALE)
        assertEquals(GradeSystem.V_SCALE, climbs.gradeSystem())
    }

    @Test
    fun climbingNeverWritesStrengthEvidence() = storage { climbs, db ->
        climbs.saveNew(session("s", 0, flash))
        for (table in
            listOf(
                "strength_sessions",
                "strength_executions",
                "strength_execution_sets",
            )) assertTrue(db.query("SELECT 1 FROM $table LIMIT 1").isEmpty(), table)
    }

    @Test
    fun gymGradesAreKeptWithTheClimbAndOldRecordsKeepTheirExactForm() = storage { climbs, db ->
        val blue = GymGrade("g1", "Blue circuit", GymColour.BLUE)
        val scale = GymScale("hall", "The Hall", listOf(blue, GymGrade("g2", "Comp")))
        val gym = ClimbingProblem("q", null, 3, ClimbOutcome.SEND, "Corner", scale.ref(blue))
        climbs.saveNew(session("old", 0, flash))
        climbs.saveNew(session("new", 60, flash, gym))
        assertEquals(gym, climbs.session("new")!!.problems[1])
        assertEquals(flash, climbs.session("new")!!.problems[0])
        fun payload(id: String) =
            db.query("SELECT payload FROM climbing_sessions WHERE id=?", listOf(SqlValue.Text(id)))
                .single()[0]
                .sqlText()
        assertFalse("gym" in payload("old"))
        assertTrue(payload("old").startsWith("{\"version\":1,"))
        assertTrue(payload("new").startsWith("{\"version\":2,"))
        val copy = ClimbingArchiveJson.decode(ClimbingArchiveJson.element(climbs.snapshot()))
        assertEquals(climbs.sessions(), copy.sessions)
        val draft = ClimbingDraft("d", at, utc, null, "", "", listOf(gym))
        climbs.saveDraft(draft)
        assertEquals(draft, climbs.draft())
        val project =
            ClimbingProject("p", "", null, "", "", at, false, emptyList(), scale.ref(blue))
        val season = SqliteSeason(db)
        season.saveProject(project)
        assertEquals(project, season.projects().single())
        assertEquals("Blue circuit project", project.title)

        val settings = SqliteSettings(db)
        assertEquals(GymScales(), GymScaleSettings.read(settings))
        val scales = GymScales(listOf(scale), "hall")
        GymScaleSettings.save(settings, scales)
        assertEquals(scales, GymScaleSettings.read(settings))
        // Unreadable scales cost only the list of scales; the climbs keep their grades.
        settings.putSetting(GymScaleSettings.KEY, "{broken")
        assertEquals(GymScales(), GymScaleSettings.read(settings))
        assertEquals(gym, climbs.session("new")!!.problems[1])
        GymScaleSettings.save(settings, GymScales())
        assertNull(settings.getSetting(GymScaleSettings.KEY))
    }

    @Test
    fun theLargestGymScalesFitInOneSetting() = storage { _, db ->
        val settings = SqliteSettings(db)
        val scales =
            GymScales(
                (1..GymScales.MAX_SCALES).map { s ->
                    GymScale(
                        "scale-$s".padEnd(GymScale.MAX_ID, 'x'),
                        "é".repeat(GymScale.MAX_NAME),
                        (1..GymScale.MAX_GRADES).map {
                            GymGrade(
                                "grade-$it".padEnd(GymScale.MAX_ID, 'x'),
                                "$it".padEnd(GymGrade.MAX_NAME, 'é'),
                                GymColour.TURQUOISE,
                            )
                        },
                    )
                }
            )
        GymScaleSettings.save(settings, scales)
        assertEquals(scales, GymScaleSettings.read(settings))
    }
}
