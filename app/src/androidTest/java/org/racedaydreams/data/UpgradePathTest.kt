package org.racedaydreams.data

import android.os.Bundle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.security.MessageDigest
import java.time.*
import java.util.EnumSet
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.domain.*
import org.racedaydreams.domain.achievements.TrainingMilestones
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.baseline.*
import org.racedaydreams.domain.body.BodyHeight
import org.racedaydreams.domain.body.BodyWeight
import org.racedaydreams.domain.body.BodyMeasurementsRepository
import org.racedaydreams.domain.body.HeightUnit
import org.racedaydreams.domain.climbing.*
import org.racedaydreams.coach.application.CheckInCoordinator
import org.racedaydreams.domain.coaching.*
import org.racedaydreams.domain.health.*
import org.racedaydreams.storage.SqliteHealthSignals
import org.racedaydreams.domain.hyrox.*
import org.racedaydreams.domain.recovery.HybridCoordination
import org.racedaydreams.domain.recovery.NoteLifecycle
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.recording.RunMetricsEngine
import org.racedaydreams.domain.storage.DetailRetention
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.wellbeing.*
import org.racedaydreams.domain.diagnostics.*
import org.racedaydreams.health.HealthSyncState
import org.racedaydreams.health.PreferencesHealthSyncStateStore
import org.racedaydreams.storage.SqliteActivities
import org.racedaydreams.storage.SqliteClimbing
import org.racedaydreams.storage.SqliteGymTools
import org.racedaydreams.storage.SqliteRaceChecklist
import org.racedaydreams.storage.SqliteSeason
import org.racedaydreams.update.ApkVerifier
import org.racedaydreams.update.InstalledApp
import org.racedaydreams.domain.update.AppUpdates
import org.racedaydreams.domain.update.AvailableUpdate

/**
 * The real in-place upgrade path, driven by scripts/verify-android-upgrade.sh on an emulator:
 *
 * 1. `-e upgradePhase seed` on the old build writes synthetic user data and reports a SHA-256
 *    fingerprint of every database table plus device-local preferences.
 * 2. The script installs a newer build signed with the same key over it (`adb install -r`).
 * 3. `-e upgradePhase verify` checks the fingerprint is unchanged, the data reads back, and that
 *    the in-app verifier accepts a newer same-key APK and rejects a differently signed one.
 *
 * Without arguments (the normal suite) it only checks the fingerprint is stable and complete.
 */
@RunWith(AndroidJUnit4::class)
class UpgradePathTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val args = InstrumentationRegistry.getArguments()

    @Test
    fun seedRealUserDataForTheUpgrade() {
        if (args.getString("upgradePhase") != "seed") {
            assertEquals(fingerprint(), fingerprint())
            return
        }
        seed()
        instrumentation.sendStatus(0, Bundle().apply { putString("fingerprint", fingerprint()) })
    }

    @Test
    fun userDataSurvivesTheUpdate() {
        if (args.getString("upgradePhase") != "verify") {
            assertTrue(tables().contains("climbing_sessions"))
            return
        }
        assertEquals(args.getString("expectedFingerprint"), fingerprint())
        // Read back through the real repositories, not only as bytes.
        val climb = SqliteClimbing(AndroidSqlConnection.forApplication(context)).sessions().single()
        assertEquals(ClimbingGrade(GradeSystem.FONTAINEBLEAU, "6C+"), climb.problems.first().grade)
        assertEquals(GradeSystem.FONTAINEBLEAU, SqliteClimbing(AndroidSqlConnection.forApplication(context)).gradeSystem())
        assertEquals("Upgrade test shoe", FeatureStore(context).shoes().single { it.id() == "upgrade-shoe" }.brand())
        val coaching = CoachingStore(context)
        assertEquals("upgrade-active", coaching.current()!!.id())
        assertEquals(setOf("upgrade-original", "upgrade-active"), coaching.versions().map { it.id() }.toSet())
        assertEquals("upgrade-completed", coaching.responses().single().plannedWorkoutId())
        assertEquals("upgrade-original", coaching.responses().single().planVersionId())
        val development = DevelopmentStore(context)
        assertEquals("keep", development.reviewDecision("upgrade-legacy-decided"))
        assertTrue(development.reviewKnown("upgrade-legacy-open"))
        assertEquals(WorkoutDecision.Kind.SKIPPED, development.sessionDecisions().single().kind())
        assertEquals(
            setOf("upgrade-strength", "upgrade-corrected-workout", "upgrade-matched-workout",
                "upgrade-benchmark-first", "upgrade-benchmark-second", "upgrade-stations"),
            coaching.strength().map { it.id() }.toSet(),
        )
        assertCorrectionsAndUnfinishedWork()
        assertSeason()
        assertGoals()
        assertRecordingAndChoices()
        assertStructuredWorkouts()
        assertDecisionsAndDrafts()
        assertOlderBlockMoved()
        assertTrue(SupportStoreV038.exportData(ProfileDatabase.get(context).readableDatabase).toString().contains("upgrade-running"))
        assertNotNull(SqliteUserPreferencesRepository(context).load())
        assertEquals(
            args.getString("installedVersionCode")?.toLong(),
            InstalledApp.read(context).versionCode,
        )
        args.getString("nextApk")?.let { verifyRealArtifacts(it, args.getString("foreignApk")!!) }
    }

    private fun olderBlockSeeded() =
        ProfileDatabase.get(context).readableDatabase
            .rawQuery("SELECT 1 FROM gym_plan_versions WHERE plan_id='upgrade-gym'", null)
            .use { it.moveToFirst() }

    private fun assertOlderBlockMoved() {
        assertNull(GymProgrammeStore(context).current())
        val older = GymProgrammeStore(context).versions().single { it.id() == "upgrade-gym" }
        val current = OlderGymBlocks.current(context)!!
        assertEquals("converted:upgrade-gym" to 1, current.id() to current.revision())
        assertEquals(12, older.sessions().size)
        assertEquals(
            older.sessions().map { s -> listOf(s.id(), s.date(), s.title(), s.exercises().map { it.exerciseId() to it.sets() }) },
            current.workouts().map { w ->
                listOf(w.id(), w.date(), w.definition().title(), w.definition().slots().map { it.exercise().id() to it.target()!!.sets() })
            },
        )
    }

    /** Second, smaller seed: a structured programme that is current, which the main seed cannot also hold. */
    @Test
    fun seedCurrentProgrammeForTheUpgrade() {
        if (args.getString("upgradePhase") != "seed-programme") return
        SqliteStrengthProgrammingRepository(context).activate(programme("upgrade-current"), null, "upgrade-start", emptyList())
        instrumentation.sendStatus(0, Bundle().apply { putString("fingerprint", fingerprint()) })
    }

    @Test
    fun currentProgrammeSurvivesTheUpdate() {
        if (args.getString("upgradePhase") != "verify-programme") return
        assertEquals(args.getString("expectedFingerprint"), fingerprint())
        val programmes = SqliteStrengthProgrammingRepository(context)
        assertEquals("upgrade-current" to 1, programmes.currentReference()!!.let { it.id() to it.revision() })
        assertEquals("Upgrade programme", programmes.programme("upgrade-current", 1)!!.name())
    }

    /** The in-app verifier on real APKs built by the script with real, different keys. */
    private fun verifyRealArtifacts(nextPath: String, foreignPath: String) {
        val installed = InstalledApp.read(context)
        assertTrue("The upgrade-test build embeds its own release fingerprint", installed.updateCapable)
        fun pull(path: String, name: String): File {
            val target = File(context.cacheDir, name)
            instrumentation.uiAutomation.executeShellCommand("cat $path").use { pfd ->
                android.os.ParcelFileDescriptor.AutoCloseInputStream(pfd).use { input ->
                    target.outputStream().use { input.copyTo(it) }
                }
            }
            return target
        }
        fun announce(apk: File, code: Long, certificate: String) =
            AvailableUpdate(
                versionName = "0.99.0-test1",
                versionCode = code,
                minSdk = 28,
                apkName = "Race-Day-Dreams-0.99.0-test1.apk",
                apkUrl = AppUpdates.RELEASE_DOWNLOAD_PREFIX + "Race-Day-Dreams-0.99.0-test1.apk",
                apkBytes = apk.length(),
                apkSha256 = ApkVerifier.sha256(apk),
                certificateSha256 = certificate,
                commit = "0".repeat(40),
                notes = "",
            )
        val next = pull(nextPath, "upgrade-next.apk")
        assertEquals(
            ApkVerifier.Result.Verified,
            ApkVerifier.verify(context, next, announce(next, installed.versionCode + 1, installed.releaseCertificateSha256), installed),
        )
        val foreign = pull(foreignPath, "upgrade-foreign.apk")
        val rejected =
            ApkVerifier.verify(context, foreign, announce(foreign, installed.versionCode + 2, installed.releaseCertificateSha256), installed)
        assertTrue("$rejected", rejected is ApkVerifier.Result.Rejected)
        assertTrue((rejected as ApkVerifier.Result.Rejected).reason.contains("different key"))
        next.delete()
        foreign.delete()
    }

    /** PRIV-01/02: with everything the app can hold, deleting leaves a new app, even if cut short. */
    @Test
    fun deletingAllAppDataLeavesNothingBehind() {
        if (args.getString("upgradePhase") != null) return
        val note = context.getSharedPreferences("local-data-deletion", 0)
        val clear = { SqliteUserPreferencesRepository(context).clear() }
        fun rows() =
            tables().associateWith { table ->
                ProfileDatabase.get(context).readableDatabase
                    .rawQuery("SELECT COUNT(*) FROM \"$table\"", null)
                    .use { it.moveToFirst(); it.getInt(0) }
            }
        fun assertNew(empty: Map<String, Int>) {
            assertEquals(empty, rows())
            assertFalse(SqliteUserPreferencesRepository(context).load().isPresent)
            for (name in listOf("health-sync-state", "live-coach", "health_export", "health_gym", "widgets", "run-sensors", "recording-readiness"))
                assertEquals(name, emptyMap<String, Any?>(), context.getSharedPreferences(name, 0).all)
            assertEquals(emptyList<String>(), context.cacheDir.listFiles().orEmpty().filter { it.isFile }.map { it.name })
            assertFalse(note.getBoolean("pending", false))
            assertTrue("Health data must wait to be asked for", LocalDataDeletion.healthPaused(context))
        }
        clear()
        val empty = rows()
        try {
            seed()
            assertTrue("The fixture must fill most tables", rows().count { it.value > (empty[it.key] ?: 0) } > 20)
            File(context.cacheDir, "unfinished-export").writeText("copy")
            LocalDataDeletion.erase(context, clear)
            assertNew(empty)
            // Nothing pending: the next start removes nothing that was made since.
            FeatureStore(context).putSetting("starting.path", "record")
            LocalDataDeletion.finishInterrupted(context)
            assertEquals("record", FeatureStore(context).getSetting("starting.path"))

            // The process ends after the person confirmed and before anything was removed.
            clear()
            seed()
            assertThrows(IllegalStateException::class.java) {
                LocalDataDeletion.erase(context) { error("process ended") }
            }
            assertTrue(note.getBoolean("pending", false))
            ProfileDatabase.get(context).close()
            LocalDataDeletion.finishInterrupted(context)
            assertNew(empty)
            LocalDataDeletion.resumeHealth(context)
            assertFalse(LocalDataDeletion.healthPaused(context))
        } finally {
            clear()
            note.edit().clear().commit()
        }
    }

    private fun seed() {
        val today = LocalDate.of(2026, 11, 18)
        SqliteUserPreferencesRepository(context)
            .save(
                UserProfile(
                    RaceGoal(RaceDistance.HALF_MARATHON, "Upgrade Half", today.plusWeeks(12), GoalMode.TARGET_TIME, Duration.ofSeconds(7199)),
                    TrainingPreferences(
                        TrainingStrategy.BALANCED,
                        EnumSet.allOf(DayOfWeek::class.java),
                        4,
                        DayOfWeek.SUNDAY,
                        EnumSet.of(DayOfWeek.TUESDAY, DayOfWeek.FRIDAY),
                        ScheduleType.FLEXIBLE,
                        UnitSystem.METRIC,
                    ),
                    false,
                )
            )
        seedAcceptedProgramme()
        goals().run {
            save(upgradeGoal, upgradeGoal.createdAt)
            save(finishedGoal, upgradeGoal.createdAt)
            save(pausedGoal, upgradeGoal.createdAt)
            save(archivedGoal, upgradeGoal.createdAt)
        }
        val store = FeatureStore(context)
        store.putSetting("baseline.reviewed", "true")
        store.saveManualBaseline(ManualBaselineInput(25.0, 4.0, 12.0, Duration.ofMinutes(27), null, null, 390.0, 8))
        store.saveShoe(Shoe("upgrade-shoe", "Upgrade test shoe", "Daily trainer", today.minusDays(80), 120000.0, false, "Synthetic upgrade fixture", true))
        val evidence = DevelopmentStore(context)
        for (i in 0..3) {
            val at = today.minusWeeks(i.toLong()).atTime(12, 0).atOffset(ZoneOffset.UTC)
            evidence.saveWeight(
                org.racedaydreams.domain.body.BodyWeight("upgrade-weight-$i", 72.0 + i * .2, at.toInstant(), at.offset, "manual", "upgrade-weight-$i", null)
            )
        }
        evidence.saveHistorical(
            HistoricalStrengthRecord(
                "upgrade-historical",
                StrengthExercise.starters().first(),
                80.0,
                5,
                null,
                HistoricalStrengthRecord.DatePrecision.UNKNOWN,
                "Synthetic upgrade fixture",
            )
        )
        seedTrainingHistory(today, store, evidence)
        val climbing = SqliteClimbing(AndroidSqlConnection.forApplication(context))
        climbing.saveNew(
            ClimbingSession(
                "upgrade-climb",
                today.atTime(18, 0).toInstant(ZoneOffset.UTC),
                ZoneOffset.UTC,
                5400,
                "North wall",
                "Synthetic upgrade fixture",
                listOf(
                    ClimbingProblem("p1", ClimbingGrade(GradeSystem.FONTAINEBLEAU, "6C+"), 1, ClimbOutcome.FLASH),
                    ClimbingProblem("p2", ClimbingGrade(GradeSystem.V_SCALE, "V5"), 4, ClimbOutcome.SEND),
                    ClimbingProblem("p3", null, 2, ClimbOutcome.NOT_SENT),
                ),
            )
        )
        climbing.gradeSystem(GradeSystem.FONTAINEBLEAU)
        // Before the workout that is deliberately left unfinished: only one can be open.
        seedStructuredWorkouts(today)
        seedDecisionsAndDrafts(today)
        seedCorrectionsAndUnfinishedWork(today)
        seedSeason(today)
        seedRecordingAndChoices(today)
        context
            .getSharedPreferences(org.racedaydreams.coach.theme.APPEARANCE_PREFERENCES, 0)
            .edit()
            .putBoolean(org.racedaydreams.coach.theme.DYNAMIC_COLOUR, false)
            .commit()
    }

    /** 0.27/0.28 corrections and exclusions, plus state that only this device holds. */
    private fun seedCorrectionsAndUnfinishedWork(today: LocalDate) {
        val database = AndroidSqlConnection.forApplication(context)
        val start = today.minusDays(5).atTime(7, 0).toInstant(ZoneOffset.UTC)
        fun run(id: String, provider: String) =
            ActivityRecord(
                id, SourceIdentity(provider, "record-$id", null), start, start.plusSeconds(1800),
                ZoneOffset.UTC, ZoneOffset.UTC, 5000.0, Duration.ofSeconds(1800), null, null, null,
                null, null, "Synthetic upgrade run", emptyList(), emptyList(), null, null,
            )
        val activities = SqliteActivities(database, Instant::now)
        FeatureStore(context).upsertManualActivity(run("upgrade-corrected", "manual"))
        activities.correctRun("upgrade-corrected", 5200.0, Duration.ofSeconds(1750))
        SqliteActivityRepository(context)
            .applyImport("health-connect", listOf(run("upgrade-deleted-import", "health-connect")), emptyList(), "upgrade-token")
        activities.deleteRun("upgrade-deleted-import")

        val executions = SqliteGymExecutionRepository(context)
        val exercise = ExerciseCatalog.definition("bench-press")!!.exercise()
        fun tick(minutes: Long) =
            GymExecution.Tick("upgrade-boot", 1_000L + minutes * 60_000, start.plusSeconds(minutes * 60))
        fun engine(id: String, first: Long) =
            GymExecutionEngine.start(id, GymExecution.Origin.FREE, null, null, ZoneOffset.UTC, tick(first))
        fun set(id: String, reps: Int) = StrengthSession.SetEntry(id, reps, 60.0, null, false)
        val slot = listOf(GymWorkoutDefinition.Slot("bench", exercise, null, null))
        val corrected = engine("upgrade-corrected-workout", 0)
        val stored = executions.start(corrected.snapshot())
        corrected.addExercises(slot, tick(1))
        corrected.saveSet("bench", set("upgrade-edited-set", 5), tick(2))
        corrected.saveSet("bench", set("upgrade-removed-set", 9), tick(3))
        corrected.editSet(GymExecutionSet("bench", exercise, set("upgrade-edited-set", 8)), tick(4))
        corrected.removeSet("upgrade-removed-set", tick(5))
        executions.finish(corrected.finish(tick(6), null, "Corrected upgrade workout", true), stored!!.revision())
        val unfinished = engine("upgrade-unfinished-workout", 10)
        val open = executions.start(unfinished.snapshot())
        unfinished.addExercises(slot, tick(11))
        unfinished.saveSet("bench", set("upgrade-unfinished-set", 6), tick(12))
        executions.save(unfinished.snapshot(), open!!.revision())
        // A paused rest has no end time, so unlike a running one it can still be waiting after an update.
        SqliteGymTools(database).change("upgrade-unfinished-workout") {
            GymRestTimer.start("upgrade-unfinished-workout", "upgrade-unfinished-set", 90, GymRestTimer.Clock("upgrade-boot", 1_000))
                .pause(GymRestTimer.Clock("upgrade-boot", 31_000))
        }

        SqliteUserPreferencesRepository(context).saveDraft(ONBOARDING_DRAFT)
        val attempt = Instant.now().minusSeconds(7200)
        PreferencesHealthSyncStateStore(context)
            .write(
                HealthSyncState(
                    lastAttemptAt = attempt,
                    lastAttemptStatus = "FAILED",
                    lastTrigger = "upgrade-fixture",
                    lastSuccessAt = attempt.minusSeconds(86400),
                    lastFailureAt = attempt,
                    lastFailureStage = "read-changes",
                    consecutiveFailures = 2,
                )
            )
        // The preference write is asynchronous; a synchronous commit on the same file waits for it.
        context.getSharedPreferences(PreferencesHealthSyncStateStore.NAME, 0).edit().commit()
        Diagnostics.record(
            DiagnosticSubsystem.HEALTH_CONNECT,
            "upgrade_fixture",
            DiagnosticOutcome.FAILED,
            trigger = "upgrade-fixture",
        )
        AndroidDiagnostics.drain()
    }

    /** 0.36: a HYROX race with the athlete's own answers, which no other seeded row holds. */
    private fun hyroxRace(today: LocalDate) =
        SeasonRace(
            "upgrade-hyrox",
            RaceGoal(RaceDistance.HYROX, "upgrade-hyrox", today.plusWeeks(20), GoalMode.FINISH, null),
            RacePriority.B,
            hyrox =
                HyroxRace.starting(HyroxDivision.WOMEN)
                    .copy(experience = HyroxExperience.FIRST, gymDays = 2, fullSimulation = false),
        )

    /** 0.30 races, climbing project, planned climb, check-in and accepted change. */
    private fun seedSeason(today: LocalDate) {
        val season = SqliteSeason(AndroidSqlConnection.forApplication(context))
        fun race(id: String, weeks: Long, priority: RacePriority) =
            SeasonRace(
                id,
                RaceGoal(RaceDistance.TEN_K, id, today.plusWeeks(weeks), GoalMode.FINISH, null),
                priority,
            )
        // The saved goal is already the season's main race.
        assertEquals("Upgrade Half", season.season().races.single().title)
        season.saveRace(race("upgrade-tune-up", 6, RacePriority.C), today)
        season.saveRace(hyroxRace(today), today)
        season.saveProject(
            ClimbingProject(
                "upgrade-project", "North wall slab", null, "North wall", "",
                today.atTime(18, 0).toInstant(ZoneOffset.UTC), false,
                listOf(ClimbingProblemRef("upgrade-climb", "p3")),
            )
        )
        season.saveClimb(PlannedClimb("upgrade-planned-climb", today.plusDays(3), "Easy"))
        val at = today.atTime(9, 0).toInstant(ZoneOffset.UTC)
        season.saveCheckIn(CheckIn("upgrade-check-in", at, today, Feeling.MILD, setOf(FeelingFactor.GRIP)))
        season.saveAdjustment(
            AcceptedAdjustment(
                "upgrade-adjustment", "upgrade-check-in", at, AcceptedAdjustment.Target.CLIMB,
                "upgrade-planned-climb", today.plusDays(3), AcceptedAdjustment.Option.LIGHTER, null,
            )
        )
        // 0.37: a choice the runner undid, and a note they answered with "Keep as planned".
        season.saveAdjustment(
            AcceptedAdjustment(
                "upgrade-undone", "upgrade-check-in", at.plusSeconds(60), AcceptedAdjustment.Target.CLIMB,
                "upgrade-planned-climb", today.plusDays(3), AcceptedAdjustment.Option.REST, null, reversed = true,
            )
        )
        // 0.38: a change taken from a weekly note rather than a check-in, which 0.37 introduced.
        season.saveAdjustment(
            AcceptedAdjustment(
                "upgrade-from-note", null, at.plusSeconds(120), AcceptedAdjustment.Target.STRENGTH,
                "upgrade-note-session", today.minusDays(3), AcceptedAdjustment.Option.REST, null,
                advice = HybridCoordination.Kind.NO_REST_DAY,
            )
        )
        FeatureStore(context).putSetting(CheckInCoordinator.KEPT_NOTES, KEPT_NOTE)
        // 0.38 remembers when a note was read and in which circumstances it was answered.
        FeatureStore(context).putSetting(
            CheckInCoordinator.SEEN_NOTES,
            NoteLifecycle.encode(NoteLifecycle.keep(KEPT_NOTE, emptyList(), setOf("feeling TIRED"), today)),
        )
    }

    /**
     * 0.31: a programme the athlete accepted and later stopped. Only one programme can be current, so
     * this runs before the older kind, which stays the current one.
     */
    private fun seedAcceptedProgramme() {
        val programmes = SqliteStrengthProgrammingRepository(context)
        val accepted = programmes.activate(programme("upgrade-accepted"), null, "upgrade-accept", emptyList())
        programmes.stop(accepted.after()!!, "upgrade-stop")
    }

    private fun benchSlot() =
        GymWorkoutDefinition.Slot(
            "slot", ExerciseCatalog.definition("bench-press")!!.exercise(),
            GymWorkoutDefinition.Target(3, 5, 8, null, null, null, 120, 60.0), null,
        )

    private fun programmeSettings(day: DayOfWeek) =
        StrengthProgramme.Settings(
            GymProgramme.Goal.STRENGTH, GymProgramme.Priority.BALANCED, GymProgramme.Experience.INTERMEDIATE,
            setOf(day), 1, 60, ExerciseMetadata.Equipment.entries.toSet(),
        )

    private fun programme(id: String): StrengthProgramme {
        val now = Instant.now()
        val slots = listOf(benchSlot())
        val start = LocalDate.now().plusDays(1)
        val workout = StrengthProgramme.Workout(
            "$id-workout", start, StrengthWorkoutBudget.workoutMinutes(slots),
            GymWorkoutDefinition("$id-workout", 1, now, "Upper", slots), null,
        )
        return StrengthProgramme(
            id, 1, 0, now, "Upgrade programme", StrengthProgramme.Origin.CUSTOM, null, programmeSettings(start.dayOfWeek),
            listOf(StrengthProgramme.Block("block", StrengthProgramme.Phase.DEVELOPMENT, "Development", start, 1, listOf(workout), "Fixture")),
            start, "Upgrade fixture", emptyList(),
        )
    }

    /** 0.31.1: advice, matches, drafts, milestones and health readings that only decisions create. */
    private fun seedDecisionsAndDrafts(today: LocalDate) {
        val at = today.atTime(12, 0).toInstant(ZoneOffset.UTC)
        val store = FeatureStore(context)
        store.saveAssessment(
            AssessmentResult(
                "upgrade-assessment", BaselineAssessment(1, AssessmentMode.CONTROLLED), Duration.ofMinutes(6), 6.0, at,
                "upgrade-running",
            )
        )
        val coaching = CoachingStore(context)
        coaching.saveFeedback(
            "upgrade-running", "upgrade-original",
            RunFeedback(
                null, "Upgrade feedback", listOf(RunFeedback.Component("Recorded", null, "Unknown")), emptyList(),
                emptyList(), "Limited evidence", "Keep recording",
            ),
        )
        coaching.saveProposal(
            AdjustmentProposal(
                "upgrade-proposal", "upgrade-active", "upgrade-future", at, "Upgrade context", listOf("Actual evidence"),
                "Keep or rest", "Limited",
                listOf(
                    AdjustmentProposal.Option("keep", "Keep", AdjustmentProposal.Action.KEEP, null),
                    AdjustmentProposal.Option("rest", "Rest", AdjustmentProposal.Action.REST, null),
                ),
            )
        )
        SqliteRaceChecklist(AndroidSqlConnection.forApplication(context)).save("upgrade-checklist", "Pin race number", true)

        // A free workout the athlete counted as a planned session of the older programme.
        val gym = GymProgrammeStore(context)
        val plan = gym.current()!!
        val session = plan.sessions().first()
        val first = session.exercises().first()
        val exercise = ExerciseCatalog.definition(first.exerciseId())!!.exercise()
        val start = session.date().atTime(12, 0).toInstant(ZoneOffset.UTC)
        fun tick(minutes: Long) =
            GymExecution.Tick("upgrade-boot", 1_000L + minutes * 60_000, start.plusSeconds(minutes * 60))
        val executions = SqliteGymExecutionRepository(context)
        val engine = GymExecutionEngine.start(
            "upgrade-matched-workout", GymExecution.Origin.FREE, null, null, ZoneOffset.UTC, tick(0),
        )
        val stored = executions.start(engine.snapshot())
        engine.addExercises(listOf(GymWorkoutDefinition.Slot("matched", exercise, null, null)), tick(1))
        engine.saveSet("matched", StrengthSession.SetEntry("upgrade-matched-set", 8, 20.0, null, false), tick(2))
        executions.finish(engine.finish(tick(30), null, "", false), stored!!.revision())
        val associations = SqliteGymAssociationRepository(context)
        val decided = start.plusSeconds(7200)
        associations.decide(
            GymWorkoutAssociation.Decision(
                "upgrade-match", associations.proposals("upgrade-matched-workout", decided).first(),
                GymWorkoutAssociation.Choice.COUNT_TOWARD_SESSION, decided,
            )
        )
        OlderGymBlocks.decide(context, plan, null, session.id(), first.exerciseId(), "Upgrade progression evidence")

        SqliteStrengthProgrammingRepository(context).saveDraft(
            StrengthProgrammeDraft(
                "upgrade-draft", 1, "upgrade-draft-programme", 0, "Unfinished programme",
                programmeSettings(DayOfWeek.MONDAY), today,
                listOf(
                    StrengthProgrammeDraft.WeekBlock(
                        "foundation", StrengthProgramme.Phase.FOUNDATION, "Foundation", 4,
                        listOf(StrengthProgrammeDraft.Day("upper", DayOfWeek.MONDAY, "Upper", listOf(benchSlot()), null)),
                    )
                ),
                StrengthProgramme.Origin.CUSTOM, null,
            ),
            0,
        )
        SqliteConcreteStrengthProgrammeDraftRepository(context)
            .save(ConcreteStrengthProgrammeDraft("upgrade-review", 1, null, programme("upgrade-review-programme"), emptyList()), 0)

        SqliteAchievementsRepository(context).recognize(
            listOf(
                TrainingMilestones.Award(
                    TrainingMilestones.Kind.FIRST_GYM, at,
                    listOf(TrainingMilestones.Proof(TrainingMilestones.Source.GYM, "upgrade-strength", at, ZoneOffset.UTC, null)),
                )
            ),
            at,
        )
        val signals = SqliteHealthSignals(AndroidSqlConnection { ProfileDatabase.get(context).writableDatabase })
        val utc = org.racedaydreams.domain.time.LocalZone { ZoneOffset.UTC }
        signals.commit(
            HealthSignalChange(
                HealthMeasure.RESTING_HR,
                listOf(HealthReading.orNull(HealthMeasure.RESTING_HR, "upgrade-resting", at, at, 51.0, "upgrade-fixture", at, 0, utc)!!),
            ),
            HealthImportState(HealthMeasure.RESTING_HR, HealthImportOutcome.IMPORTED, at, at, "upgrade-marker", today, 1),
        )
        signals.commit(
            HealthSignalChange(
                HealthMeasure.SLEEP_MINUTES,
                listOf(
                    HealthReading.orNull(
                        HealthMeasure.SLEEP_MINUTES, "upgrade-night", at.minusSeconds(27_000), at, 420.0, "upgrade-fixture", at,
                        3600, utc, "Fixture watch", SleepStages(30.0, 240.0, 80.0, 100.0, 0.0),
                    )!!
                ),
            ),
            HealthImportState(HealthMeasure.SLEEP_MINUTES, HealthImportOutcome.IMPORTED, at, at, "upgrade-sleep-marker", today, 1),
        )
        ProfileDatabase.get(context).writableDatabase.execSQL(
            "INSERT INTO health_exports(id,kind,version,fingerprint,state,updated_at) VALUES('rdd:run:upgrade-recording','RUN',1,'upgrade-fixture','WRITTEN',?)",
            arrayOf(at.toString()),
        )

        // An old run whose route the athlete chose to remove; its summary stays.
        val old = Instant.parse("2020-01-01T08:00:00Z")
        val recordings = RecordingStore(context)
        recordings.start("upgrade-old-recording", old, 1_000)
        val points = List(3) { i ->
            val millis = 1_000L + i * 10_000
            RunMetricsEngine.Point(
                RunMetricsEngine.Fix(old.plusMillis(millis - 1_000), millis, 51.5 + i * 0.00027, -0.12, 5.0, 20.0, null, 3.0),
                i * 30.0, i * 10_000L, 0, false, 150.0, 170.0,
            )
        }
        recordings.flush("upgrade-old-recording", points, listOf(RunMetricsEngine.Event("START", 1_000, old)), 0, 0, 21_000, "ACTIVE")
        recordings.finish(recordings.unfinished()!!)
        val retention = SqliteDetailRetentionRepository(context)
        val policy = DetailRetention.Policy.LAST_24_MONTHS
        retention.acknowledgeRetention(policy, at)
        assertTrue(retention.cleanOne(retention.approveCleanup(retention.previewCleanup(policy, at), at), "upgrade-old-recording", at))
    }

    private fun assertDecisionsAndDrafts() {
        val store = FeatureStore(context)
        assertEquals("upgrade-running", store.assessments().single().activityId())
        val coaching = CoachingStore(context)
        assertEquals("upgrade-future", coaching.proposals().single { it.id() == "upgrade-proposal" }.workoutId())
        assertTrue(SqliteRaceChecklist(AndroidSqlConnection.forApplication(context)).checked("upgrade-checklist"))
        val match = SqliteGymAssociationRepository(context).current("upgrade-matched-workout")!!
        assertEquals("upgrade-match" to GymWorkoutAssociation.Choice.COUNT_TOWARD_SESSION, match.id() to match.choice())
        assertTrue(DevelopmentStore(context).gymLinks().containsKey("upgrade-matched-workout"))
        assertEquals("Upgrade progression evidence", GymProgrammeStore(context).decisions().single().evidence())
        assertEquals("Unfinished programme", SqliteStrengthProgrammingRepository(context).draft("upgrade-draft")!!.name())
        val review = SqliteConcreteStrengthProgrammeDraftRepository(context).get("upgrade-review")
        assertEquals("upgrade-review-programme", review!!.programme().id())
        val award = SqliteAchievementsRepository(context).awards().map { it.award }
            .single { it.kind() == TrainingMilestones.Kind.FIRST_GYM }
        assertEquals("upgrade-strength", award.evidence().single().recordId())
        val signals = SqliteHealthSignals(AndroidSqlConnection { ProfileDatabase.get(context).writableDatabase })
        val readings = signals.readings(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)).associateBy { it.measure }
        assertEquals(51.0, readings.getValue(HealthMeasure.RESTING_HR).value, 0.0)
        val night = readings.getValue(HealthMeasure.SLEEP_MINUTES)
        assertEquals("Fixture watch", night.device)
        assertEquals(SleepStages(30.0, 240.0, 80.0, 100.0, 0.0), night.stages)
        assertEquals("upgrade-marker", signals.state(HealthMeasure.RESTING_HR)!!.cursor)
        assertTrue(RecordingStore(context).points("upgrade-old-recording").isEmpty())
        assertEquals(3L, SqliteDetailRetentionRepository(context).removal("upgrade-old-recording")!!.points())
        assertTrue(store.activities().any { it.id() == "rdd:upgrade-old-recording" })
    }

    /** 0.31: a finished GPS recording, a saved workout and the choices that change what is shown. */
    private fun seedRecordingAndChoices(today: LocalDate) {
        val start = today.minusDays(6).atTime(8, 0).toInstant(ZoneOffset.UTC)
        val recordings = RecordingStore(context)
        recordings.start("upgrade-recording", start, 1_000)
        val points = List(61) { i ->
            val millis = 1_000L + i * 10_000
            RunMetricsEngine.Point(
                RunMetricsEngine.Fix(start.plusMillis(millis - 1_000), millis, 51.5 + i * 0.00027, -0.12, 5.0, 20.0, null, 3.0),
                i * 30.0, i * 10_000L, 0, false, 150.0, 170.0,
            )
        }
        recordings.flush("upgrade-recording", points, listOf(RunMetricsEngine.Event("START", 1_000, start)), 0, 0, 601_000, "ACTIVE")
        recordings.finish(recordings.unfinished()!!)
        val climbing = SqliteClimbing(AndroidSqlConnection.forApplication(context))
        climbing.saveDraft(ClimbingDraft("upgrade-climb-draft", start, ZoneOffset.UTC, null, "North wall", "", emptyList()))

        val workouts = SqliteGymExecutionRepository(context)
        val bench = ExerciseCatalog.definition("bench-press")!!.exercise()
        workouts.saveWorkout(
            GymWorkoutDefinition("upgrade-saved-workout", 1, start, "Saved upper", listOf(GymWorkoutDefinition.Slot("bench", bench, null, null))),
            null,
        )
        workouts.savePreference(GymExecutionRepository.Preference("upgrade-saved-workout", 1, true))
        SqliteGymToolsRepository(context).preferences(GymRestTimer.Preferences(75, true, false, true, false))
        val choices = StrengthUserStore(context)
        choices.save(org.racedaydreams.storage.SqliteStrengthChoices.Choice("romanian-deadlift", true, false))
        SqliteExerciseExclusionRepository(context).exclude(ExerciseExclusionRepository.Exclusion("back-squat", ExerciseExclusionRepository.Reason.PREFERENCE, start))
        choices.acknowledge("upgrade-pb")
        val body = SqliteBodyMeasurementsRepository(context)
        body.saveHeight(BodyHeight("upgrade-height", 1.72, start, ZoneOffset.UTC, "manual", "upgrade-height", null, null))
        // Saved before 0.38 asked about unusual values. It stays as it is.
        body.saveWeight(BodyWeight("upgrade-weight-unusual", 412.5, start, ZoneOffset.UTC, "manual", "upgrade-weight-unusual", null))
        body.preferences(BodyMeasurementsRepository.Preferences(true, HeightUnit.CENTIMETRES, null))
        SqliteAchievementsRepository(context).celebrations(false)
    }

    private fun assertRecordingAndChoices() {
        val recordings = RecordingStore(context)
        assertEquals(setOf("upgrade-recording", "upgrade-old-recording"), recordings.finished().map { it.first }.toSet())
        assertEquals(61, recordings.points("upgrade-recording").size)
        assertEquals(
            1800.0,
            FeatureStore(context).activities().single { it.id() == "rdd:upgrade-recording" }.distanceMetres()!!,
            0.0,
        )
        assertEquals("upgrade-climb-draft", SqliteClimbing(AndroidSqlConnection.forApplication(context)).draft()!!.id)
        assertEquals(
            setOf("upgrade-saved-workout", "upgrade-benchmark"),
            SqliteGymExecutionRepository(context).favouriteWorkouts(10).map { it.id() }.toSet(),
        )
        assertEquals(75, SqliteGymToolsRepository(context).preferences().defaultSeconds())
        val choices = StrengthUserStore(context)
        assertTrue(choices.choices().single { it.exerciseId() == "romanian-deadlift" }.favourite())
        assertEquals(listOf("back-squat"), SqliteExerciseExclusionRepository(context).exclusions().map { it.exerciseId() })
        assertEquals(setOf("upgrade-pb"), choices.acknowledged())
        val body = SqliteBodyMeasurementsRepository(context)
        assertEquals(1.72, body.heights(10, 0).single().metres(), 0.0)
        assertEquals(412.5, body.weights().single { it.id() == "upgrade-weight-unusual" }.kilograms(), 0.0)
        assertTrue(body.preferences().proteinEnabled())
        assertFalse(SqliteAchievementsRepository(context).celebrations())
        val programmes = SqliteStrengthProgrammingRepository(context)
        assertEquals("Upgrade programme", programmes.programme("upgrade-accepted", 1)!!.name())
        assertEquals(setOf("upgrade-accept", "upgrade-stop", "converted:upgrade-gym:v1"), programmes.decisions().map { it.id() }.toSet())
    }

    /**
     * 0.35: what 0.34 stores beyond ordinary sets: a full template, a structure without exercises, a
     * benchmark done twice (whole rounds, part of a round, a better second result) and stations with
     * several measurements, one of them stopped early.
     */
    private fun seedStructuredWorkouts(today: LocalDate) {
        val workouts = SqliteGymExecutionRepository(context)
        val created = today.minusDays(20).atTime(9, 0).toInstant(ZoneOffset.UTC)
        val benchmark = benchmark(created)
        workouts.saveWorkout(benchmark, null)
        workouts.savePreference(GymExecutionRepository.Preference(benchmark.id(), 1, true))
        structures().save(savedStructure(created))
        places().save(park())
        // Archived, so that no seeded run counts for it.
        journeys().replaceFromBackup(listOf(journey()))
        StrengthUserStore(context).saveNames("romanian-deadlift", listOf("Upgrade hinge"))
        val at = java.time.Instant.parse("2026-11-18T12:00:00Z")
        imports()
            .commit(
                org.racedaydreams.domain.workouts.WorkoutChange(
                    listOf(org.racedaydreams.domain.workouts.SourceWorkout(watchWorkout()))
                ),
                org.racedaydreams.domain.workouts.WorkoutImportState(
                    org.racedaydreams.domain.health.HealthImportOutcome.IMPORTED,
                    at,
                    at,
                ),
            )

        fun run(id: String, definition: GymWorkoutDefinition, day: Long, act: GymExecutionEngine.((Long) -> GymExecution.Tick) -> Unit) {
            val start = today.minusDays(day).atTime(18, 0).toInstant(ZoneOffset.UTC)
            fun at(seconds: Long) = GymExecution.Tick("upgrade-boot", 1_000L + seconds * 1000, start.plusSeconds(seconds))
            // The saved template keeps its source; the stations were built for the day.
            val saved = definition.id() == benchmark.id()
            val engine =
                GymExecutionEngine.start(
                    id,
                    if (saved) GymExecution.Origin.FAVOURITE else GymExecution.Origin.CUSTOM,
                    definition,
                    if (saved) GymExecution.SourceReference(GymExecution.SourceKind.SAVED_WORKOUT, definition.id(), 1, null) else null,
                    ZoneOffset.UTC,
                    at(0),
                )
            val stored = workouts.start(engine.snapshot())!!
            engine.act(::at)
            workouts.finish(engine.finish(at(1500), 7.0, "Synthetic structured workout", true), stored.revision())
        }
        fun round(definition: GymWorkoutDefinition, id: String, number: Int) =
            definition.slots().map {
                GymExecutionSet(it.id(), it.exercise(), StrengthSession.SetEntry("$id-${it.id()}-$number", 10, 0.0, null, false))
            }
        for ((id, day, rounds) in listOf(Triple("upgrade-benchmark-first", 12L, 3), Triple("upgrade-benchmark-second", 8L, 4)))
            run(id, benchmark, day) { at ->
                startBlock("amrap", at(5))
                for (n in 1..rounds) saveRound(round(benchmark, id, n), at(5L + n * 60))
                endBlock(BlockOutcome.COMPLETED, 7, at(700))
            }
        run("upgrade-stations", stations(created), 4) { at ->
            startBlock("ski", at(5))
            saveSet(GymExecutionSet("ski-slot", skiErg(), stationSet()), at(260))
            endBlock(BlockOutcome.COMPLETED, null, at(270))
            startBlock("timed", at(330))
            saveRound(
                listOf(GymExecutionSet("squat-slot", squat(), StrengthSession.SetEntry("upgrade-squat-1", 15, 0.0, null, false))),
                at(400),
            )
            // Four of its ten minutes: stored as partly done.
            endBlock(BlockOutcome.COMPLETED, 6, at(570))
        }
    }

    private fun assertStructuredWorkouts() {
        val workouts = SqliteGymExecutionRepository(context)
        val created = LocalDate.of(2026, 11, 18).minusDays(20).atTime(9, 0).toInstant(ZoneOffset.UTC)
        assertEquals(benchmark(created), workouts.favouriteWorkouts(10).single { it.id() == "upgrade-benchmark" })
        assertEquals(listOf(savedStructure(created)), structures().all())
        assertEquals(listOf(park()), places().all())
        assertEquals(listOf(watchWorkout()), imports().all())
        assertEquals(listOf(journey()), journeys().all())
        assertEquals(
            mapOf("romanian-deadlift" to listOf("Upgrade hinge")),
            StrengthUserStore(context).names(),
        )
        val history = CoachingStore(context).strength()
        val stations = history.single { it.id() == "upgrade-stations" }
        assertEquals(listOf(BlockOutcome.COMPLETED, BlockOutcome.PARTIAL), stations.blocks().map { it.outcome })
        assertEquals(listOf(1, 6), stations.blocks()[1].let { listOf(it.rounds, it.partialRepetitions) })
        assertEquals(240.0, stations.blocks()[1].elapsedSeconds!!, 0.0)
        assertEquals(stations(created).structure()!!.blocks, stations.blocks().map { it.block })
        assertEquals(stationSet(), stations.exercises().single { it.exercise().id() == "ski-erg" }.sets().single())
        val best = ConditioningAnalytics.benchmarks(history).single { it.attempts.size == 2 }
        assertEquals(listOf(false, true), best.attempts.map { it.improvement })
        assertEquals(4 to 7, best.best!!.record.rounds to best.best!!.record.partialRepetitions)
    }

    private fun journeys() =
        org.racedaydreams.storage.SqliteDreamJourneys(
            AndroidSqlConnection.forApplication(context)
        ) {
            java.time.Instant.now()
        }

    private fun journey() =
        org.racedaydreams.domain.journeys.DreamJourney(
            "upgrade-journey",
            "london-2026-geo-v1",
            java.time.Instant.parse("2026-10-01T08:00:00Z"),
            org.racedaydreams.domain.journeys.DreamJourney.Status.ARCHIVED,
            left = setOf("manual:left-out"),
        )

    private fun imports() =
        org.racedaydreams.storage.SqliteImportedWorkouts(
            AndroidSqlConnection.forApplication(context)
        )

    /** Marked as taken out, so that it changes none of the counts checked elsewhere. */
    private fun watchWorkout() =
        org.racedaydreams.domain.workouts.ImportedWorkout(
            org.racedaydreams.domain.workouts.ImportedWorkouts.id("hc", "upgrade"),
            "hc",
            "upgrade",
            "org.example.watch",
            "Example watch",
            org.racedaydreams.domain.workouts.ImportedKind.STRENGTH,
            "STRENGTH_TRAINING",
            null,
            java.time.Instant.parse("2026-11-01T05:00:00Z"),
            java.time.Instant.parse("2026-11-01T05:40:00Z"),
            0,
            org.racedaydreams.domain.workouts.WorkoutMeasures.of(2400, totalCalories = 210.0),
            answers = org.racedaydreams.domain.workouts.ImportedAnswers(removed = true),
        )

    private fun places() =
        org.racedaydreams.storage.SqliteTrainingPlaces(AndroidSqlConnection.forApplication(context))

    private fun park() =
        org.racedaydreams.domain.strength.TrainingPlace(
            "upgrade-park",
            "Upgrade park",
            org.racedaydreams.domain.strength.TrainingPlace.Kind.PARK,
            setOf(
                org.racedaydreams.domain.strength.ExerciseMetadata.Equipment.PULL_UP_BAR,
                org.racedaydreams.domain.strength.ExerciseMetadata.Equipment.PARALLEL_BARS,
            ),
        )

    private fun structures() =
        org.racedaydreams.storage.SqliteStructureTemplates(AndroidSqlConnection.forApplication(context))

    private fun squat() = ExerciseCatalog.definition("bodyweight-squat")!!.exercise()

    private fun skiErg() =
        ExerciseMeasurements.recordedBy(
            ExerciseCatalog.definition("ski-erg")!!.exercise(),
            StrengthExercise.MeasurementProfile.DISTANCE,
        )

    /** A distance with its time and the calories the machine showed. */
    private fun stationSet() =
        StrengthSession.SetEntry(
            "upgrade-ski", 0, 0.0, null, false, null, 1000.0, null, measures = SetMeasures(seconds = 255, calories = 60),
        )

    private fun benchmark(at: Instant) =
        GymWorkoutDefinition(
            "upgrade-benchmark", 1, at, "Upgrade benchmark",
            listOf("push-up", "bodyweight-squat").map {
                GymWorkoutDefinition.Slot(
                    "$it-slot", ExerciseCatalog.definition(it)!!.exercise(),
                    GymWorkoutDefinition.Target(1, 10, 10, null, null, null, null, null), null,
                )
            },
            WorkoutStructure(
                900, 0, 0,
                listOf(WorkoutBlock("amrap", "Ten minutes", WorkoutBlock.Kind.AMRAP, WorkoutBlock.Purpose.CONDITIONING, listOf("push-up-slot", "bodyweight-squat-slot"), seconds = 600)),
            ),
        )

    private fun stations(at: Instant) =
        GymWorkoutDefinition(
            "upgrade-station-workout", 1, at, "Upgrade stations",
            listOf(
                GymWorkoutDefinition.Slot("ski-slot", skiErg(), GymWorkoutDefinition.Target(1, null, null, null, 1000.0, null, null, null), null),
                GymWorkoutDefinition.Slot("squat-slot", squat(), GymWorkoutDefinition.Target(1, 15, 15, null, null, null, null, null), null),
            ),
            WorkoutStructure(
                1500, 300, 120,
                listOf(
                    WorkoutBlock("ski", "SkiErg", WorkoutBlock.Kind.FOR_TIME, WorkoutBlock.Purpose.CONDITIONING, listOf("ski-slot"), rounds = 1, transitionSeconds = 60),
                    WorkoutBlock("timed", "Steady squats", WorkoutBlock.Kind.TIMED, WorkoutBlock.Purpose.CONDITIONING, listOf("squat-slot"), seconds = 600),
                ),
            ),
        )

    private fun savedStructure(at: Instant) =
        StructureTemplate("upgrade-structure", "Upgrade structure", StructureTemplate.emptied(stations(at).structure()!!), at, at)

    private fun goals() = org.racedaydreams.storage.SqliteStrengthGoals(AndroidSqlConnection.forApplication(context))

    private val upgradeGoal =
        StrengthGoal(
            "upgrade-goal",
            StrengthGoalKind.LOAD_AND_REPETITIONS,
            StrengthGoalTarget.Performance("back-squat", 100.0, ExerciseConventions.Load.TOTAL, 10),
            StrengthGoal.Priority.PRIMARY,
            Instant.parse("2026-11-18T12:00:00Z"),
            ZoneOffset.UTC,
            LocalDate.of(2027, 12, 1),
        )

    private val finishedGoal =
        StrengthGoal(
                "upgrade-finished-goal",
                StrengthGoalKind.HOLD,
                StrengthGoalTarget.Performance("plank", seconds = 60),
                StrengthGoal.Priority.SECONDARY,
                Instant.parse("2026-11-01T12:00:00Z"),
                ZoneOffset.UTC,
            )
            .completed(
                Instant.parse("2026-11-10T12:00:00Z"),
                StrengthGoalResult(Instant.parse("2026-11-10T11:00:00Z"), LocalDate.of(2026, 11, 10), "upgrade-strength", "s", seconds = 65),
            )

    /** Changed, then paused: its history must survive an update as well as its state. */
    private val pausedGoal =
        StrengthGoal(
                "upgrade-paused-goal",
                StrengthGoalKind.BODYWEIGHT_REPETITIONS,
                StrengthGoalTarget.Performance("pull-up", repetitions = 10),
                StrengthGoal.Priority.SECONDARY,
                Instant.parse("2026-11-02T12:00:00Z"),
                ZoneOffset.UTC,
                sessionsPerWeek = 2,
                note = "Paused while travelling",
            )
            .paused(Instant.parse("2026-11-12T12:00:00Z"))

    private val archivedGoal =
        StrengthGoal(
                "upgrade-archived-goal",
                StrengthGoalKind.RUNNING_SUPPORT,
                StrengthGoalTarget.None,
                StrengthGoal.Priority.SECONDARY,
                Instant.parse("2026-11-03T12:00:00Z"),
                ZoneOffset.UTC,
            )
            .archived(Instant.parse("2026-11-13T12:00:00Z"))

    /** An app older than 0.33 has no goals: none may be invented, and one can be saved at once. */
    private fun assertGoals() {
        val saved = goals().goals()
        if (saved.all.isNotEmpty()) {
            assertEquals(
                setOf(upgradeGoal, finishedGoal, pausedGoal, archivedGoal),
                saved.all.toSet(),
            )
            assertEquals(4, saved.all.size)
            return
        }
        goals().save(upgradeGoal, upgradeGoal.createdAt)
        assertEquals(upgradeGoal, goals().goals().primary)
        goals().delete(upgradeGoal.id)
    }

    private fun assertSeason() {
        val season = SqliteSeason(AndroidSqlConnection.forApplication(context))
        assertEquals(
            setOf(
                "Upgrade Half" to RacePriority.A,
                "upgrade-tune-up" to RacePriority.C,
                "upgrade-hyrox" to RacePriority.B,
            ),
            season.season().races.map { it.title to it.priority }.toSet(),
        )
        val expected = hyroxRace(LocalDate.of(2026, 11, 18))
        assertEquals(expected, season.season().races.single { it.id == expected.id })
        assertEquals(
            listOf(ClimbingProblemRef("upgrade-climb", "p3")),
            season.projects().single().problems,
        )
        val goal = season.season().races.single { it.priority == RacePriority.A }.goal
        assertEquals(GoalMode.TARGET_TIME to 7199L, goal.mode() to goal.targetTime()!!.seconds)
        assertEquals(goal, SqliteUserPreferencesRepository(context).load().orElseThrow().raceGoal())
        assertEquals("upgrade-race-run", FeatureStore(context).results().single { it.id() == "upgrade-race-result" }.activityId())
        assertEquals("upgrade-planned-climb", season.climbs().single().id)
        assertEquals(
            mapOf("upgrade-adjustment" to false, "upgrade-undone" to true, "upgrade-from-note" to false),
            season.adjustments().associate { it.id to it.reversed },
        )
        val (fromNote, fromCheckIn) = season.adjustments().partition { it.id == "upgrade-from-note" }
        assertTrue(fromCheckIn.all { it.checkInId == "upgrade-check-in" && it.advice == null })
        assertEquals(null to HybridCoordination.Kind.NO_REST_DAY, fromNote.single().let { it.checkInId to it.advice })
        assertEquals(KEPT_NOTE, FeatureStore(context).getSetting(CheckInCoordinator.KEPT_NOTES))
        val read = NoteLifecycle.decode(FeatureStore(context).getSetting(CheckInCoordinator.SEEN_NOTES))
        assertEquals(setOf("feeling TIRED"), read.single { it.key == KEPT_NOTE }.keptBasis)
        assertEquals(Feeling.MILD, season.checkIns().single().feeling)
    }

    private fun assertCorrectionsAndUnfinishedWork() {
        val activities = SqliteActivities(AndroidSqlConnection.forApplication(context), Instant::now)
        val corrected = FeatureStore(context).activities().single { it.id() == "upgrade-corrected" }
        assertEquals(5200.0, corrected.distanceMetres()!!, 0.0)
        assertEquals(Duration.ofSeconds(1750), corrected.movingTime())
        assertEquals(setOf("record-upgrade-deleted-import"), activities.excludedImports("health-connect"))
        assertEquals("upgrade-token", FeatureStore(context).importToken("health-connect"))
        val executions = SqliteGymExecutionRepository(context)
        val workout = executions.load("upgrade-corrected-workout")!!.execution()
        assertEquals(listOf("upgrade-edited-set" to 8), workout.actualSets().map { it.actual().id() to it.actual().reps() })
        val events = workout.events().map { it.type() }
        assertTrue("$events", GymExecution.EventType.SET_EDITED in events && GymExecution.EventType.SET_REMOVED in events)
        assertEquals(listOf("upgrade-unfinished-workout"), executions.unfinished().map { it.id() })
        val rest = SqliteGymTools(AndroidSqlConnection.forApplication(context)).timer("upgrade-unfinished-workout")!!
        assertEquals(GymRestTimer.Phase.PAUSED to 60L, rest.phase() to rest.secondsRemaining())
        assertEquals(ONBOARDING_DRAFT, SqliteUserPreferencesRepository(context).loadDraft().orElse(null))
        val state = PreferencesHealthSyncStateStore.read(context)
        assertEquals("upgrade-fixture" to 2, state.lastTrigger to state.consecutiveFailures)
        assertTrue(AndroidDiagnostics.events().any { it.operation == "upgrade_fixture" })
    }

    private companion object {
        const val KEPT_NOTE = "GRIP_AND_PULL:weekly:CLIMB-TUESDAY+STRENGTH-MONDAY"

        /** The document the goal form writes. */
        const val ONBOARDING_DRAFT =
            """{"version":1,"step":2,"distance":"TEN_K","event":false,"raceName":"","raceDate":null,"goalMode":"FINISH","targetTime":"","strategy":"BALANCED","runningDays":["TUESDAY","THURSDAY","SATURDAY"],"runsPerWeek":3,"longRunDay":"SATURDAY","gymDays":[],"scheduleType":"FLEXIBLE","units":"METRIC"}"""
    }

    private fun seedTrainingHistory(today: LocalDate, store: FeatureStore, development: org.racedaydreams.storage.SqliteCoachingContext) {
        val profile = SqliteUserPreferencesRepository(context).load().orElseThrow()
        val at = today.atTime(12, 0).toInstant(ZoneOffset.UTC)
        val done = PlannedWorkout("upgrade-completed", today.minusDays(3), WorkoutCategory.EASY_RUN, 7.0, null, emptyList(), "Completed prescription")
        val skipped = PlannedWorkout("upgrade-skipped", today.minusDays(1), WorkoutCategory.EASY_RUN, 5.0, null, emptyList(), "Skipped prescription")
        val next = PlannedWorkout("upgrade-future", today.plusDays(2), WorkoutCategory.LONG_RUN, 9.0, null, emptyList(), "Current prescription")
        val original = TrainingPlan("upgrade-plan", today.minusWeeks(1), today.plusWeeks(12), emptyList(), listOf(done, skipped, next))
        val coaching = CoachingStore(context)
        coaching.saveCurrent(PlanVersion("upgrade-original", original.id(), 1, at.minusSeconds(86400), "Original", profile, "Fixture", original))
        coaching.saveCurrent(PlanVersion("upgrade-active", original.id(), 2, at, "Edited future workout", profile, "Fixture",
            TrainingPlan(original.id(), original.startDate(), original.endDate(), emptyList(), listOf(done, next.copy(distanceKm = 8.0)))))
        development.saveSessionDecision(WorkoutDecision("upgrade-skip", skipped.id(), "upgrade-active", skipped.date(), null, WorkoutDecision.Kind.SKIPPED, at))
        val start = done.date().atTime(9, 0).toInstant(ZoneOffset.UTC)
        val runId = "upgrade-running"
        store.upsertManualActivity(ActivityRecord(
            runId, SourceIdentity("manual", runId, null), start, start.plusSeconds(2700), ZoneOffset.UTC, ZoneOffset.UTC,
            7000.0, null, null, null, null, null, 3.0, "Synthetic upgrade run", emptyList(), emptyList(), done.id(), null,
        ))
        coaching.saveResponse(RunExecution(runId, done.id(), "upgrade-original", null, null, "Retained response"))
        SupportStore(context).dream(runId, 7000.0)
        // A race already run, recorded the way 0.29 knows it: a run with a result.
        val raced = today.minusWeeks(3)
        val gun = raced.atTime(10, 0).toInstant(ZoneOffset.UTC)
        store.upsertManualActivity(ActivityRecord(
            "upgrade-race-run", SourceIdentity("manual", "upgrade-race-run", null), gun, gun.plusSeconds(3120), ZoneOffset.UTC, ZoneOffset.UTC,
            10000.0, null, null, null, null, null, 8.0, "Synthetic upgrade race", emptyList(), emptyList(), null, null,
        ))
        store.saveResult(RecordedResult("upgrade-race-result", PerformanceDistance.TEN_K, Duration.ofSeconds(3120), raced,
            "Upgrade 10K", ResultSource.MANUAL, "upgrade-race-run", null))
        for (id in listOf("upgrade-legacy-decided", "upgrade-legacy-open")) {
            val review = WeeklyCoaching.Review(id, "upgrade-active", today.minusDays(7), 2, 1, 7.0, 0, 7.0,
                emptyList(), emptyList(), "Legacy recommendation", listOf(WeeklyCoaching.Choice("keep", "Keep original plan", emptyList())))
            development.saveReview(review)
            if (id == "upgrade-legacy-decided") development.decide(review, "keep", coaching, emptySet())
        }
        val custom = StrengthExercise(
            "custom-upgrade-press",
            "Upgrade fixture press",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            false,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
        )
        SqliteStrengthProgrammingRepository(context).saveCustom(
            org.racedaydreams.domain.strength.CustomStrengthExercise(
                custom,
                org.racedaydreams.domain.strength.ExerciseMetadata.BodyArea.CHEST,
                org.racedaydreams.domain.strength.ExerciseMetadata.Role.HORIZONTAL_PUSH,
                org.racedaydreams.domain.strength.ExerciseMetadata.EquipmentRequirement(
                    listOf(setOf(org.racedaydreams.domain.strength.ExerciseMetadata.Equipment.DUMBBELLS)),
                ),
                "Retained custom exercise notes",
            ),
            null,
        )
        val exercise = StrengthExercise.starters().first()
        coaching.saveStrength(StrengthSession("upgrade-strength", at, ZoneOffset.UTC, Duration.ofMinutes(45), 6.0, "Retained gym session",
            listOf(StrengthSession.ExerciseSets(exercise, listOf(StrengthSession.SetEntry("upgrade-set", 5, 40.0, 6.0, false))))))
        OlderGymBlocks.save(context, OlderGymBlocks.sixWeeks("upgrade-gym", today))
    }

    private fun tables(): List<String> =
        ProfileDatabase.get(context).readableDatabase.rawQuery(
                "SELECT name FROM sqlite_master WHERE type='table' AND name NOT IN ('android_metadata','sqlite_sequence') ORDER BY name",
                null,
            )
            .use { c -> generateSequence { if (c.moveToNext()) c.getString(0) else null }.toList() }

    /** Every row of every table, the schema version and the appearance preference. */
    /**
     * Every row as stored. The one change an update may make is left out here and checked by
     * [assertOlderBlockMoved]: opening the database turns the active older block into the programme.
     */
    private fun fingerprint(): String {
        val db = ProfileDatabase.get(context).readableDatabase
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update("user_version=${db.version}\n".toByteArray())
        for (table in tables() - setOf("gym_current", "strength_programme_current").filter { olderBlockSeeded() }.toSet()) {
            val rows = mutableListOf<String>()
            db.rawQuery("SELECT * FROM \"$table\"", null).use { c ->
                while (c.moveToNext())
                    rows +=
                        (0 until c.columnCount).joinToString("\u0001") { i ->
                            when (c.getType(i)) {
                                android.database.Cursor.FIELD_TYPE_NULL -> "∅"
                                android.database.Cursor.FIELD_TYPE_BLOB -> ApkVerifier.hex(c.getBlob(i))
                                else -> c.getString(i)
                            }
                        }
            }
            rows.removeAll { "converted:upgrade-gym" in it }
            digest.update("$table:${rows.size}\n".toByteArray())
            rows.sorted().forEach { digest.update((it + "\n").toByteArray()) }
        }
        val appearance =
            context.getSharedPreferences(org.racedaydreams.coach.theme.APPEARANCE_PREFERENCES, 0).all.toSortedMap().toString()
        digest.update(appearance.toByteArray())
        return ApkVerifier.hex(digest.digest())
    }
}
