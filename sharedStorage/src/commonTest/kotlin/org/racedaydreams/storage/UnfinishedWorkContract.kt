package org.racedaydreams.storage

import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.climbing.*
import org.racedaydreams.domain.presentation.BackupText
import org.racedaydreams.domain.presentation.UnfinishedWork
import org.racedaydreams.domain.recording.RunMetricsEngine
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.support.DreamRoutes
import org.racedaydreams.domain.time.*

/**
 * UX26-005. Saves after every step as the app does, then reads through a new instance, so each
 * persistence boundary is checked rather than only the final state.
 */
abstract class UnfinishedWorkContract {
    protected abstract fun database(): SqlDatabase

    private val at = Instants.ofEpochSecond(1_795_000_000)
    private val utc = Offsets.ofTotalSeconds(0)
    private val flash =
        ClimbingProblem("p", ClimbingGrade(GradeSystem.V_SCALE, "V4"), 1, ClimbOutcome.FLASH)

    private fun tick(ms: Long) =
        GymExecution.Tick("boot", ms, Instants.ofEpochSecond(at.getEpochSecond() + ms / 1000))

    private fun storage(block: (SqlDatabase) -> Unit) {
        val db = database()
        try {
            ApplicationSchema.open(db) {
                ApplicationSchema.NewInstallation(at.toString(), "unfinished-test")
            }
            block(db)
        } finally {
            db.close()
        }
    }

    private fun read(db: SqlDatabase, recording: Boolean = false) =
        SqliteUnfinishedWork(db) { recording }.read()

    @Test fun nothingUnfinishedShowsNothing() = storage { assertEquals(emptyList(), read(it)) }

    @Test
    fun anInterruptedRunAppearsUntilItIsDiscarded() = storage { db ->
        val staging = SqliteRecordingStaging(db)
        staging.start("run", at, 1_000, null, null)
        assertTrue(read(db, recording = true).single().live)
        staging.markRecoverable()
        val item = read(db).single()
        assertEquals(UnfinishedWork.Kind.RUN, item.kind)
        assertFalse(item.live)
        assertEquals("Unfinished run", item.heading())
        assertTrue(staging.discardRecovery(staging.unfinished()!!))
        assertEquals(emptyList(), read(db))
    }

    private fun fix(ms: Long, longitude: Double) =
        RunMetricsEngine.Fix(
            Instants.ofEpochSecond(at.getEpochSecond() + ms / 1000),
            ms,
            0.0,
            longitude,
            3.0,
            null,
            null,
            3.0,
        )

    @Test
    fun aRecordingReadsBackItsPointsPausesAndSummary() = storage { db ->
        val engine = RunMetricsEngine(0, at)
        for (i in 0..5) engine.accept(fix(i * 1000L, i * .00003))
        val pause = Instants.ofEpochSecond(at.getEpochSecond() + 5)
        engine.pause(5000, pause, false)
        engine.resume(8000, Instants.ofEpochSecond(at.getEpochSecond() + 8), false)
        val staging = SqliteRecordingStaging(db)
        staging.start("run", at, 0, null, null)
        staging.append("run", engine.points(), engine.events(), 0, 0, 10_000, "ACTIVE", null)

        assertEquals(engine.points(), staging.points("run"))
        assertEquals(engine.points().drop(2), staging.points("run", 2))
        val stop = staging.pauses("run").single()
        assertEquals(5000L to 3000L, stop.start to stop.duration)
        val summary = staging.summary(staging.unfinished()!!)
        assertEquals(engine.points().size.toLong(), summary.pointCount)
        assertEquals(10_000L to 7_000L, summary.elapsedMillis to summary.activeMillis)
        assertFalse(summary.paused || summary.structured)
        assertNull(staging.savedActivity("run"))
        assertEquals(emptyList(), staging.finished())
        assertTrue(staging.discardUnfinished("run"))
        assertFalse(staging.discardUnfinished("run"))
    }

    @Test
    fun aRecordingRefusesAPrescriptionItCannotFollowAndKeepsNothingOfThatStep() = storage { db ->
        val engine = RunMetricsEngine(0, at)
        engine.accept(fix(0, 0.0))
        val staging = SqliteRecordingStaging(db)
        staging.start("run", at, 0, null, null)
        for (invalid in
            listOf(
                """{"version":99}""",
                """{"version":1,"mode":"quick","steps":[{}]}""",
            )) assertFails {
            staging.append("run", engine.points(), engine.events(), 0, 0, 1000, "ACTIVE", invalid)
        }
        assertEquals(emptyList(), staging.points("run"))
        assertEquals(0L, staging.unfinished()!!.lastMono)
    }

    @Test
    fun aRecordingCannotGoBackInTime() = storage { db ->
        val staging = SqliteRecordingStaging(db)
        staging.start("run", at, 0, null, null)
        staging.append("run", emptyList(), emptyList(), 0, 0, 5_000, "ACTIVE", null)
        assertFails { staging.append("run", emptyList(), emptyList(), 0, 0, 4_999, "ACTIVE", null) }
        assertEquals(5_000L, staging.unfinished()!!.lastMono)
    }

    @Test
    fun aDreamRouteIsAssignedOnceAndOnlyWhenChosen() = storage { db ->
        val on = SqliteRunningSupportArchives(db, dreamRoutesByDefault = true)
        val off = SqliteRunningSupportArchives(db)
        val route = DreamRoutes.Assignment(DreamRoutes.routes().first().id(), 0.0, 5000.0)
        var asked = 0
        val assign = { _: Double, _: Set<String>, _: DreamRoutes.Begin -> route.also { asked++ } }
        assertNull(off.dreamAssignment("a", 5000.0, at, assign))
        assertEquals(route, on.dreamAssignment("a", 5000.0, at, assign))
        assertEquals(route, off.dreamAssignment("a", 9000.0, at, assign))
        on.saveDreamPreferences(SqliteRunningSupportArchives.DreamPreferences(false, setOf()))
        assertNull(on.dreamAssignment("b", 5000.0, at, assign))
        assertEquals(1, asked)
    }

    @Test
    fun aSavedGoalThisVersionDoesNotKnowIsReportedAndKept() = storage { db ->
        val profiles = SqliteAthleteProfile(db)
        profiles.save(
            UserProfile(
                RaceGoal(RaceDistance.TEN_K, "", null, GoalMode.FINISH, null),
                TrainingPreferences(
                    TrainingStrategy.BALANCED,
                    setOf(DayOfWeek.TUESDAY, DayOfWeek.FRIDAY),
                    2,
                    DayOfWeek.FRIDAY,
                    setOf(),
                    ScheduleType.FIXED,
                    UnitSystem.METRIC,
                ),
                false,
            )
        )
        db.execute("UPDATE race_goal SET distance='UNKNOWN_DISTANCE'")
        val error = assertFailsWith<IllegalStateException> { profiles.load() }
        assertTrue("has not been changed" in error.message!!)
        assertEquals(
            SqlValue.Text("UNKNOWN_DISTANCE"),
            db.query("SELECT distance FROM race_goal").single().single(),
        )
    }

    @Test
    fun aDamagedBackupIsRefusedWithItsOwnReason() = storage { db ->
        val text = SqliteApplicationBackup(db).encode(at).decodeToString()
        val changed = text.replaceFirst("\"shoes\":[]", "\"shoes\":[ 1]")
        assertNotEquals(text, changed)
        val error =
            assertFailsWith<RestoreRefusedException> { BackupEnvelopeJson.checkIntegrity(changed) }
        assertTrue("changed or damaged" in error.message!!)
        BackupEnvelopeJson.checkIntegrity(text)
    }

    @Test
    fun aWorkoutCountsEachSavedSetAndClearsWhenFinished() = storage { db ->
        val store =
            SqliteGymExecutions(db, { tick(10_000).wallTime() }, PortableLegacyStrengthFingerprint)
        val engine =
            GymExecutionEngine.start("gym", GymExecution.Origin.FREE, null, null, utc, tick(0))
        var revision = store.start(engine.snapshot()).revision()
        assertEquals(0, read(db).single().items)
        val bench = ExerciseCatalog.definition("bench-press")!!.exercise()
        engine.addExercises(listOf(GymWorkoutDefinition.Slot("a", bench, null, null)), tick(10))
        revision = store.save(engine.snapshot(), revision).revision()
        for (n in 1..2) {
            engine.saveSet(
                "a",
                StrengthSession.SetEntry("s$n", 6, 80.0, null, false, null, null, null),
                tick(n * 1000L),
            )
            revision = store.save(engine.snapshot(), revision).revision()
            assertEquals(n, read(db).single().items)
        }
        store.finish(engine.finish(tick(5000), null, "", true), revision)
        assertEquals(emptyList(), read(db))
        assertEquals(BackupText.Counts(0, 1, 0), SqliteHistoryCounts(db).read())
    }

    @Test
    fun severalKindsKeepOneOrderAndLeaveOneAtATime() = storage { db ->
        val climbs = SqliteClimbing(db)
        val draft = ClimbingDraft("live", at, utc, null, "", "", listOf(flash))
        climbs.saveDraft(draft)
        val staging = SqliteRecordingStaging(db)
        staging.start("run", at, 0, null, null)
        staging.markRecoverable()
        assertEquals(
            listOf(UnfinishedWork.Kind.RUN, UnfinishedWork.Kind.BOULDERING),
            read(db).map { it.kind },
        )
        climbs.finish(draft.toSession(3000))
        assertEquals(listOf(UnfinishedWork.Kind.RUN), read(db).map { it.kind })
        assertEquals(1, SqliteHistoryCounts(db).read().boulderingSessions)
    }

    /** UX26-034: typed text, including text that would not save yet, survives each write. */
    @Test
    fun aSetupDraftIsAnOrdinarySettingThatEachWriteReplaces() = storage { db ->
        for (text in listOf("1", "12", "12.")) {
            SqliteSettings(db).putSetting("baseline.draft", text)
            assertEquals(text, SqliteSettings(db).getSetting("baseline.draft"))
        }
        SqliteSettings(db).removeSetting("baseline.draft")
        assertNull(SqliteSettings(db).getSetting("baseline.draft"))
    }
}
