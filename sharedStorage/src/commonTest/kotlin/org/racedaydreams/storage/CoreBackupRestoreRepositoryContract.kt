package org.racedaydreams.storage

import kotlin.test.*
import kotlinx.serialization.json.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.baseline.*
import org.racedaydreams.domain.preparation.*
import org.racedaydreams.domain.settings.*
import org.racedaydreams.domain.time.*

abstract class CoreBackupRestoreRepositoryContract {
    abstract fun database(): SqlDatabase

    private val at = CoachingArchiveFixtures.at

    private fun storage(block: (SqlDatabase, SqlDatabase) -> Unit) {
        val source = database()
        val target = database()
        try {
            for (db in listOf(source, target)) ApplicationSchema.open(db) {
                ApplicationSchema.NewInstallation(at.toString(), "core-restore-test")
            }
            block(source, target)
        } finally {
            source.close()
            target.close()
        }
    }

    @Test
    fun deletedImportExclusionSurvivesBackupAndRestore() = storage { source, target ->
        val activities = SqliteActivities(source) { at }
        val watch =
            ActivityRecord(
                "watch",
                SourceIdentity("health-connect", "hc-record-1", "com.example.watch"),
                StoredInstant.parse("2026-11-10T07:00:00Z"),
                StoredInstant.parse("2026-11-10T07:30:00Z"),
                Offsets.ofTotalSeconds(0),
                null,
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
        activities.applyImport("health-connect", listOf(watch), emptyList(), "one")
        activities.deleteRun("watch")
        SqliteCoreBackupRestore(target).populate(SqliteCoreBackup(source).snapshot().core)
        val restored = SqliteActivities(target) { at }
        restored.applyImport("health-connect", listOf(watch), emptyList(), null)
        assertTrue(restored.activities().isEmpty())
        assertEquals(setOf("hc-record-1"), restored.excludedImports("health-connect"))
    }

    @Test
    fun previousBackupWithoutProgressKeepsExplicitGreenSettings() = storage { source, target ->
        val settings = SqliteSettings(source)
        DisciplineColours.save(settings, ColourDiscipline.SETTINGS, AccentColour.GREEN)
        val backup = SqliteCoreBackup(source).snapshot().data
        SqliteCoreBackupRestore(target).populate(CoreBackupDataJson.decode(backup))
        val restored = SqliteSettings(target)
        assertEquals(
            mapOf(ColourDiscipline.SETTINGS to AccentColour.GREEN),
            DisciplineColours.read(restored),
        )
        assertNull(restored.getSetting(ColourDiscipline.PROGRESS.key))
    }

    /** 0.26 Part 9F: the preparation preference and progress travel with a 0.26 backup. */
    @Test
    fun preparationPreferenceAndProgressRoundTrip() = storage { source, target ->
        val settings = SqliteSettings(source)
        PreparationPreferences.write(settings, PreparationPreference.QUICK_BY_DEFAULT)
        val strength =
            PreparationProgress(
                    PreparationDiscipline.STRENGTH,
                    "gym-1",
                    sessionMinutes = 20,
                    rowerConfirmed = true,
                )
                .complete("pulse")
                .adjust("hip-airplane", 6)
                .replace("swing", "leg-swing-front")
        val running =
            PreparationProgress(PreparationDiscipline.RUNNING, "plan-w3")
                .choose(PreparationLevel.QUICK)
        PreparationProgressStore.write(settings, strength)
        PreparationProgressStore.write(settings, running)
        val backup = SqliteCoreBackup(source).snapshot().data
        SqliteCoreBackupRestore(target).populate(CoreBackupDataJson.decode(backup))
        val restored = SqliteSettings(target)
        assertEquals(PreparationPreference.QUICK_BY_DEFAULT, PreparationPreferences.read(restored))
        assertEquals(
            strength,
            PreparationProgressStore.read(restored, PreparationDiscipline.STRENGTH, "gym-1"),
        )
        assertEquals(
            running,
            PreparationProgressStore.read(restored, PreparationDiscipline.RUNNING, "plan-w3"),
        )
    }

    /** 0.26 Part 9F: a 0.25 backup has no preparation keys; restore gives the defaults. */
    @Test
    fun backupWithoutPreparationKeysRestoresDefaults() = storage { source, target ->
        source.execute("INSERT INTO settings VALUES('primary.focus','hybrid')")
        val backup = SqliteCoreBackup(source).snapshot().data
        assertFalse(backup.contains("preparation."), "a 0.25-shaped backup")
        SqliteCoreBackupRestore(target).populate(CoreBackupDataJson.decode(backup))
        val restored = SqliteSettings(target)
        assertEquals(PreparationPreference.SHOW_STANDARD, PreparationPreferences.read(restored))
        assertEquals(
            PreparationProgress(PreparationDiscipline.STRENGTH, "any"),
            PreparationProgressStore.read(restored, PreparationDiscipline.STRENGTH, "any"),
        )
        assertEquals("hybrid", restored.getSetting("primary.focus"))
    }

    /** 0.31: widget setups are ordinary settings, so the backup format does not change. */
    @Test
    fun widgetSetupsRestoreExactlyAndNewerOnesAreKept() = storage { source, target ->
        val stored = """{"version":7,"standard":{"mode":"SMART"},"named":[{"id":"a"}],"new":1}"""
        SqliteSettings(source).putSetting("widgets.setups", stored)
        val backup = SqliteCoreBackup(source).snapshot().data
        SqliteCoreBackupRestore(target).populate(CoreBackupDataJson.decode(backup))
        assertEquals(stored, SqliteSettings(target).getSetting("widgets.setups"))
    }

    @Test
    fun disciplineColoursRestoreIndependentlyAndResetToDefaults() = storage { source, target ->
        val settings = SqliteSettings(source)
        assertTrue(DisciplineColours.read(settings).isEmpty())
        val selections =
            mapOf(
                ColourDiscipline.RUNNING to AccentColour.TEAL,
                ColourDiscipline.STRENGTH to AccentColour.BLUE,
                ColourDiscipline.BOULDERING to AccentColour.AMBER,
                ColourDiscipline.SETTINGS to AccentColour.GREEN,
            )
        selections.forEach { (discipline, colour) ->
            DisciplineColours.save(settings, discipline, colour)
        }
        assertEquals(selections, DisciplineColours.read(SqliteSettings(source)))
        val withProgress = selections + (ColourDiscipline.PROGRESS to AccentColour.VIOLET)
        DisciplineColours.save(settings, ColourDiscipline.PROGRESS, AccentColour.VIOLET)
        assertEquals(withProgress, DisciplineColours.read(SqliteSettings(source)))
        val backup = SqliteCoreBackup(source).snapshot().data
        SqliteCoreBackupRestore(target).populate(CoreBackupDataJson.decode(backup))
        val restored = SqliteSettings(target)
        assertEquals(withProgress, DisciplineColours.read(restored))
        DisciplineColours.save(restored, ColourDiscipline.PROGRESS, null)
        assertEquals(selections, DisciplineColours.read(restored))
        DisciplineColours.save(restored, ColourDiscipline.STRENGTH, null)
        assertEquals(selections - ColourDiscipline.STRENGTH, DisciplineColours.read(restored))
        restored.putSetting(ColourDiscipline.SETTINGS.key, "UNKNOWN_FUTURE_COLOUR")
        assertEquals(
            selections - ColourDiscipline.STRENGTH - ColourDiscipline.SETTINGS,
            DisciplineColours.read(restored),
        )
    }

    @Test
    fun runnerComparisonSurvivesProviderRefreshAndBackupWithoutLosingEitherRun() =
        storage { source, target ->
            val first =
                ActivityRecord(
                    "native",
                    SourceIdentity("rdd", "native-record", "local"),
                    at,
                    Instants.ofEpochSecond(at.getEpochSecond() + 1_980, at.getNano().toLong()),
                    Offsets.ofTotalSeconds(0),
                    Offsets.ofTotalSeconds(0),
                    1500.0,
                    Durations.ofSeconds(1980),
                    null,
                    null,
                    null,
                    null,
                    null,
                    "",
                    emptyList(),
                    emptyList(),
                    null,
                    null,
                )
            val watch =
                first.copy(
                    id = "watch",
                    source =
                        SourceIdentity("health-connect", "fitbit-id", "com.fitbit.FitbitMobile"),
                    distanceMetres = 5100.0,
                )
            val activities = SqliteActivities(source) { at }
            activities.upsertManualActivity(first)
            activities.applyImport("health-connect", listOf(watch), emptyList(), "initial")
            val day = CalendarDates.atOffset(at, Offsets.ofTotalSeconds(0))
            fun baselineAt(repository: SqliteActivities): RunnerBaseline =
                BaselineEngine.derive(
                    repository.coachingActivities(day),
                    Instants.ofEpochSecond(day.toEpochDay() * 86400),
                    Instants.ofEpochSecond(day.plusDays(1).toEpochDay() * 86400),
                )
            assertEquals(2, activities.coachingActivities(day).size)
            // Years later they are still listed: the iPhone history filters rely on it.
            assertEquals(2, activities.coachingActivities(day.plusDays(2000)).size)
            assertEquals(1, baselineAt(activities).activityCount())
            assertEquals(1.5, baselineAt(activities).longestRunKm())
            activities.reviewDuplicateRun("native", "watch", DuplicateRunChoice.COUNT_OTHER)
            activities.applyImport("health-connect", listOf(watch), emptyList(), "updated")
            val reviewed = activities.activitySummaries()
            assertEquals(setOf("native", "watch"), reviewed.map { it.id() }.toSet())
            assertEquals(5100.0, PhysicalRunSessions.counted(reviewed).single().distanceMetres())
            assertFails { activities.deleteReviewedLocalDuplicate("watch", "native") }
            SqliteCoreBackupRestore(target).populate(SqliteCoreBackup(source).snapshot().core)
            val restored = SqliteActivities(target) { at }
            // Provider histories are intentionally omitted from the app backup. The locally owned
            // record retains its choice, which takes effect when the same provider record is seen.
            assertEquals(
                reviewed.single { it.id() == "native" },
                restored.activitySummaries().single(),
            )
            restored.applyImport("health-connect", listOf(watch), emptyList(), "resync")
            assertEquals(
                setOf("native", "watch"),
                restored.activitySummaries().map { it.id() }.toSet(),
            )
            assertEquals(
                5100.0,
                PhysicalRunSessions.counted(restored.activitySummaries()).single().distanceMetres(),
            )
            assertEquals(1, baselineAt(restored).activityCount())
            assertEquals(5.1, baselineAt(restored).longestRunKm())
            restored.reviewDuplicateRun("native", "watch", DuplicateRunChoice.SEPARATE)
            assertEquals(2, PhysicalRunSessions.counted(restored.activitySummaries()).size)
            assertEquals(2, baselineAt(restored).activityCount())
            restored.reviewDuplicateRun("native", "watch", DuplicateRunChoice.COUNT_OTHER)
            restored.deleteReviewedLocalDuplicate("native", "watch")
            assertEquals("watch", restored.activitySummaries().single().id())
        }

    @Test
    fun treadmillSummarySurvivesBackupWithoutInventedMovingTimeOrRoute() =
        storage { source, target ->
            val atEnd = Instants.ofEpochSecond(at.getEpochSecond() + 1800, at.getNano().toLong())
            val treadmill =
                ActivityRecord(
                    "treadmill",
                    SourceIdentity("manual", "treadmill", null),
                    at,
                    atEnd,
                    Offsets.ofTotalSeconds(0),
                    Offsets.ofTotalSeconds(0),
                    5_000.0,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    "",
                    emptyList(),
                    emptyList(),
                    null,
                    null,
                    environment = RunEnvironment.TREADMILL,
                )
            SqliteActivities(source) { at }.upsertManualActivity(treadmill)
            SqliteCoreBackupRestore(target).populate(SqliteCoreBackup(source).snapshot().core)
            val restored = SqliteActivities(target) { at }.activitySummaries().single()
            assertEquals(treadmill, restored)
            assertEquals(5_000.0, restored.distanceMetres())
            assertEquals(Durations.ofSeconds(1800), restored.elapsedTime())
            assertTrue(restored.samples().isEmpty())
            assertNull(restored.movingTime())
        }

    private fun seed(db: SqlDatabase): CoreBackupDataJson.Snapshot {
        SqliteAthleteProfile(db).save(CoachingArchiveFixtures.profile())
        db.execute(
            "INSERT INTO onboarding_draft VALUES(1,?)",
            listOf(SqlValue.Text("""{"unfinished":"retain 🏃"}""")),
        )
        SqliteShoes(db)
            .saveShoe(Shoe("default-shoe", "Brand", "Default", null, 100.0, false, null, true))
        val actual =
            ActivityRecord(
                "actual",
                SourceIdentity("rdd", "run", "local"),
                at,
                Instants.ofEpochSecond(at.getEpochSecond() + 1800, at.getNano().toLong()),
                Offsets.ofTotalSeconds(0),
                null,
                5000.0,
                Durations.ofSeconds(1800),
                null,
                null,
                null,
                null,
                null,
                "Actual recorded summary",
                emptyList(),
                emptyList(),
                null,
                null,
            )
        SqliteActivities(db) { at }.putActivity(actual, true, false)
        // No automatic default assignment; annotations and custom notes must remain authoritative.
        db.execute("UPDATE activity_annotations SET notes='Edited note',rpe=7.5")
        val race =
            RecordedResult(
                "race",
                PerformanceDistance.FIVE_K,
                Durations.ofSeconds(1700),
                CoachingArchiveFixtures.start,
                "Official race",
                ResultSource.OFFICIAL_CHIP,
                null,
                null,
            )
        SqliteResults(db).saveResult(race)
        val best =
            race.copy(id = "retained-best", source = ResultSource.ROLLING, activityId = "actual")
        db.execute(
            "INSERT INTO preserved_best_efforts VALUES('retained-best','actual',?,'rdd','run','local',?)",
            listOf(SqlValue.Text(best.distance().code()), SqlValue.Text(ResultJson.encode(best))),
        )
        SqliteBaselines(db) { error("Do not invent a baseline time") }
            .putBaseline(ManualBaselineInput(20.0, 3.0, null, null, null, null, null, 10), null)
        db.execute("INSERT INTO settings VALUES('primary.focus','hybrid')")
        SqlitePlannedWorkouts(db).put(CoachingArchiveFixtures.workout(), 9007199254740993L)
        SqliteBaselines(db) { at }
            .saveAssessment(
                AssessmentResult(
                    "assessment",
                    BaselineAssessment(5, AssessmentMode.CONTROLLED),
                    Durations.ofMinutes(30),
                    null,
                    at,
                    "actual",
                )
            )
        db.execute(
            "INSERT INTO training_plans VALUES('plan',?)",
            listOf(SqlValue.Text("""{"id":"plan","retained":"unchanged"}""")),
        )
        db.execute(
            "INSERT INTO plan_adjustments VALUES('adjustment','plan','keep',?)",
            listOf(SqlValue.Text("""{"id":"adjustment","planId":"plan","userDecision":"keep"}""")),
        )
        return SqliteCoreBackup(db).snapshot().core
    }

    @Test
    fun originalCoreFieldsRestoreWithExactReferencesAndWithoutRecalculatingPerformanceOrTimes() =
        storage { source, target ->
            val core = seed(source)
            val expected = SqliteCoreBackup(source).snapshot().data
            val retention = SqliteRecordingDetailReceipts(target).snapshot()
            SqliteCoreBackupRestore(target).populate(core)
            assertEquals(expected, SqliteCoreBackup(target).snapshot().data)
            assertEquals(
                listOf(core.bestEfforts.single().result),
                SqliteResults(target).results().filter { it.source() == ResultSource.ROLLING },
            )
            assertTrue(target.query("SELECT * FROM best_efforts").isEmpty())
            assertEquals(
                9007199254740993L,
                SqlitePlannedWorkouts(target).plannedWorkoutRevision("done"),
            )
            assertNull(SqliteActivities(target) { at }.activitySummaries().single().shoeId())
            assertEquals(retention.preferences, SqliteRetentionPreferences(target).load())
            assertEquals(
                retention.removals,
                SqliteRecordingDetailReceipts(target).snapshot().removals,
            )
            assertTrue(target.query("SELECT * FROM recording_sessions").isEmpty())
        }

    @Test
    fun strengthOnlyRestoreDoesNotCreateARaceProfileOrInventMissingReferences() =
        storage { source, target ->
            source.execute("INSERT INTO settings VALUES('primary.focus','strength')")
            val snapshot = SqliteCoreBackup(source).snapshot()
            SqliteCoreBackupRestore(target).populate(snapshot.core)
            assertEquals(snapshot.data, SqliteCoreBackup(target).snapshot().data)
            assertNull(SqliteAthleteProfile(target).load())
            assertNull(SqliteBaselines(target) { at }.manualBaselineRecordedAt())
            assertTrue(SqliteActivities(target) { at }.activities().isEmpty())
        }

    @Test
    fun existingLateTableOrImportCheckpointRejectsBeforeAnyWriteInsteadOfPartiallyOverwriting() =
        storage { source, target ->
            val core = seed(source)
            for ((insert, clear) in
                listOf(
                    "INSERT INTO plan_adjustments VALUES('existing',NULL,NULL,'{}')" to
                        "DELETE FROM plan_adjustments",
                    "INSERT INTO import_checkpoints VALUES('health-connect','existing-token','2026-11-16T00:00:00Z')" to
                        "DELETE FROM import_checkpoints",
                    "INSERT INTO settings VALUES('keep','existing')" to "DELETE FROM settings",
                )) {
                target.execute(insert)
                val before = target.query("SELECT total_changes()")
                assertFails { SqliteCoreBackupRestore(target).populate(core) }
                assertEquals(before, target.query("SELECT total_changes()"))
                assertNull(SqliteAthleteProfile(target).load())
                target.execute(clear)
            }
        }

    @Test
    fun lateDatabaseFailureAndCallerRollbackDoNotLeaveHalfRestoredHistory() =
        storage { source, target ->
            val core = seed(source)
            val failure =
                object : SqlDatabase by target {
                    override fun execute(sql: String, arguments: List<SqlValue>) {
                        if (sql.startsWith("INSERT INTO plan_adjustments"))
                            error("Simulated late restore failure")
                        target.execute(sql, arguments)
                    }
                }
            assertFails { SqliteCoreBackupRestore(failure).populate(core) }
            assertNull(SqliteAthleteProfile(target).load())
            assertTrue(SqliteActivities(target) { at }.activities().isEmpty())
            assertTrue(SqliteResults(target).results().isEmpty())
            assertTrue(SqlitePlannedWorkouts(target).plannedWorkouts().isEmpty())
            assertFails {
                target.transaction {
                    SqliteCoreBackupRestore(target).populate(core)
                    assertEquals(1, SqliteActivities(target) { at }.activities().size)
                    error("Reject enclosing complete replacement")
                }
            }
            assertTrue(SqliteActivities(target) { at }.activities().isEmpty())
            SqliteCoreBackupRestore(target).populate(core)
            assertEquals(
                SqliteCoreBackup(source).snapshot().data,
                SqliteCoreBackup(target).snapshot().data,
            )
        }

    @Test
    fun retainedRawTablesAreUntouchedAndRemainHydratableAfterSummaryPopulation() =
        storage { source, target ->
            val core = seed(source)
            target.execute(
                "INSERT INTO recording_sessions VALUES('run','FINISHED',?,0,1000,'actual')",
                listOf(SqlValue.Text(at.toString())),
            )
            val point =
                org.racedaydreams.domain.recording.RunMetricsEngine.Point(
                    org.racedaydreams.domain.recording.RunMetricsEngine.Fix(
                        at,
                        0,
                        51.5,
                        -.12,
                        4.0,
                        null,
                        null,
                        null,
                    ),
                    5000.0,
                    0,
                    0,
                    false,
                    null,
                    null,
                )
            target.execute(
                "INSERT INTO recording_points VALUES('run',0,?)",
                listOf(SqlValue.Text(RecordingPointJson.encode(point))),
            )
            val before = target.query("SELECT * FROM recording_points")
            SqliteCoreBackupRestore(target).populate(core)
            assertEquals(before, target.query("SELECT * FROM recording_points"))
            val detail = SqliteActivities(target) { at }.activityDetail("actual")!!
            assertEquals(5000.0, detail.distanceMetres())
            assertEquals(1, detail.samples().size)
            assertEquals(
                core.bestEfforts.single().result,
                SqliteResults(target).results().first { it.source() == ResultSource.ROLLING },
            )
        }
}
