package org.racedaydreams.storage

import kotlin.test.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.baseline.BaselineEngine
import org.racedaydreams.domain.recording.RunMetricsEngine.Fix
import org.racedaydreams.domain.recording.RunMetricsEngine.Point
import org.racedaydreams.domain.time.*

/** Real SQLite contract on JVM and Apple; source authority/history/PBs commit together. */
abstract class ActivityRepositoryContract {
    protected abstract fun database(): SqlDatabase

    private val today = CalendarDates.of(2026, 11, 15)
    private val clock = StoredInstant.parse("2026-11-15T12:00:00Z")

    @Test
    fun confirmedProviderDeletionLeavesNativeEvidenceAndRestoresLocalAnnotationsOnReappearance() =
        storage { db, activities, results ->
            val native = activity("native", "rdd", sampled = false).copy(distanceMetres = 1500.0)
            val importedBase = activity("watch", "health-connect", sampled = false)
            val imported =
                importedBase.copy(
                    end =
                        Instants.ofEpochSecond(
                            importedBase.start().getEpochSecond() + 2010,
                            importedBase.start().getNano().toLong(),
                        ),
                    movingTime = Durations.ofSeconds(2010),
                    distanceMetres = 5100.0,
                    samples =
                        (0..201).map {
                            DistanceSample(
                                Durations.ofSeconds(it * 10L),
                                5100.0 * it / 201,
                                null,
                                null,
                                null,
                                false,
                            )
                        },
                )
            val unrelated =
                activity("unrelated", "manual")
                    .copy(
                        source = SourceIdentity("manual", imported.source().recordId(), "local"),
                        start = StoredInstant.parse("2026-11-14T09:00:00Z"),
                        end = StoredInstant.parse("2026-11-14T09:10:00Z"),
                    )
            activities.upsertManualActivity(native)
            activities.upsertManualActivity(unrelated)
            activities.applyImport("health-connect", listOf(imported), emptyList(), "one")
            activities.saveActivityNotes(imported.id(), "My race notes", 7.0)
            SqliteShoes(db).saveShoe(shoe())
            activities.assignShoe(imported.id(), "trainer")
            activities.assignShoe(native.id(), "trainer")
            fun baselineKm(): Double? =
                BaselineEngine.derive(
                        activities.activitySummaries(),
                        StoredInstant.parse("2026-11-15T00:00:00Z"),
                        StoredInstant.parse("2026-11-16T00:00:00Z"),
                    )
                    .longestRunKm()
            fun shoeMetres(): Double =
                ShoeMileage.calculate(shoe(), activities.activitySummaries(), today)
                    .recordedDistanceMetres()
            val plans = SqliteRunningCoaching(db, { clock }, { "test-plan" })
            plans.saveCurrent(CoachingArchiveFixtures.version())
            plans.saveResponse(
                org.racedaydreams.domain.coaching.RunExecution(
                    imported.id(),
                    "done",
                    "v1",
                    null,
                    null,
                    "Matched imported run",
                )
            )
            activities.reviewDuplicateRun(imported.id(), native.id(), DuplicateRunChoice.COUNT_THIS)
            assertEquals(setOf(imported.id(), unrelated.id()), countedIds(activities))
            assertEquals(5.1, baselineKm())
            assertEquals(5100.0, shoeMetres())
            assertTrue(results.results().any { it.activityId() == imported.id() })

            activities.applyImport(
                "health-connect",
                emptyList(),
                listOf(imported.source().recordId()),
                "two",
            )
            assertEquals(setOf(native.id(), unrelated.id()), countedIds(activities))
            assertEquals(1.5, baselineKm())
            assertEquals(1500.0, shoeMetres())
            assertEquals("two", activities.importToken("health-connect"))
            assertTrue(results.results().none { it.activityId() == imported.id() })
            assertTrue(db.query("PRAGMA foreign_key_check").isEmpty())

            activities.applyImport("health-connect", listOf(imported), emptyList(), "three")
            val returned = activities.activityDetail(imported.id())!!
            assertEquals("My race notes", returned.notes())
            assertEquals(7.0, returned.rpe())
            assertEquals("trainer", returned.shoeId())
            assertEquals("done", returned.plannedWorkoutId())
            assertEquals(setOf(imported.id(), unrelated.id()), countedIds(activities))

            activities.reviewDuplicateRun(native.id(), imported.id(), DuplicateRunChoice.COUNT_THIS)
            activities.applyImport(
                "health-connect",
                emptyList(),
                listOf(imported.source().recordId()),
                "four",
            )
            activities.applyImport("health-connect", listOf(imported), emptyList(), "five")
            assertEquals(setOf(native.id(), unrelated.id()), countedIds(activities))
        }

    @Test
    fun reappearingCanonicalImportDoesNotOverrideTheNewerChoiceBetweenSurvivors() =
        storage { _, activities, _ ->
            val native = activity("a-native", "rdd", sampled = false).copy(distanceMetres = 1500.0)
            val watch = activity("b-watch", "health-connect").copy(distanceMetres = 5100.0)
            val file = activity("c-file", "gpx", sampled = false).copy(distanceMetres = 5000.0)
            activities.upsertManualActivity(native)
            activities.upsertManualActivity(file)
            activities.applyImport("health-connect", listOf(watch), emptyList(), "one")
            activities.reviewDuplicateRun(native.id(), watch.id(), DuplicateRunChoice.COUNT_OTHER)
            assertEquals(setOf(watch.id()), countedIds(activities))

            activities.applyImport(
                "health-connect",
                emptyList(),
                listOf(watch.source().recordId()),
                "two",
            )
            activities.reviewDuplicateRun(native.id(), file.id(), DuplicateRunChoice.COUNT_OTHER)
            activities.applyImport("health-connect", listOf(watch), emptyList(), "three")

            assertEquals(setOf(file.id()), countedIds(activities))
            assertEquals(
                DuplicateRunChoice.COUNT_OTHER,
                activities.activityDetail(native.id())?.duplicateChoices()?.get(watch.id()),
            )
        }

    private fun countedIds(activities: SqliteActivities): Set<String> =
        PhysicalRunSessions.counted(activities.activitySummaries()).map { it.id() }.toSet()

    @Test
    fun retentionMetadataSnapshotPreservesConsentProofsAndActualHistoryWithoutWriting() =
        storage { db, activities, results ->
            val expected = mutableListOf<org.racedaydreams.domain.storage.RemovedRecordingDetail>()
            for (id in listOf("b", "a")) {
                val actual = activity(id, "rdd", sampled = false)
                activities.upsertManualActivity(actual)
                val proof =
                    org.racedaydreams.domain.storage.RemovedRecordingDetail(
                        "record-$id",
                        id,
                        "rdd",
                        "record-$id",
                        actual.end(),
                        clock,
                        org.racedaydreams.domain.storage.DetailRetention.Policy.LAST_24_MONTHS,
                        actual.start(),
                        9007199254740993L,
                        9007199254741993L,
                        2,
                        1,
                        "ab".repeat(32),
                        "cd".repeat(32),
                    )
                expected.add(proof)
                db.execute(
                    "INSERT INTO recording_detail_removals VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    listOf(
                        SqlValue.Text(proof.sessionId()),
                        SqlValue.Text(id),
                        SqlValue.Text("rdd"),
                        SqlValue.Text(proof.recordId()),
                        SqlValue.Text(proof.endedAt().toString()),
                        SqlValue.Text(clock.toString()),
                        SqlValue.Text(proof.policy().name),
                        SqlValue.Text(proof.startedAt().toString()),
                        SqlValue.Integer(proof.startedMono()),
                        SqlValue.Integer(proof.lastMono()),
                        SqlValue.Integer(2),
                        SqlValue.Integer(1),
                        SqlValue.Text(proof.pointsHash()),
                        SqlValue.Text(proof.eventsHash()),
                    ),
                )
            }
            results.saveResult(manualResult())
            db.execute(
                "UPDATE detail_retention_preferences SET policy='KEEP_FOREVER',choice='EXISTING_UNREVIEWED',chosen_at=NULL,choice_id=NULL"
            )
            val history = activities.activitySummaries()
            val bests = results.results()
            val totalChanges = db.query("SELECT total_changes()")
            val repository = SqliteRecordingDetailReceipts(db)
            val snapshot = repository.snapshot()
            val decoded =
                DetailRetentionArchiveJson.decode(DetailRetentionArchiveJson.element(snapshot))
            assertEquals(
                org.racedaydreams.domain.storage.DetailRetention.Preferences.existing(),
                decoded.preferences,
            )
            assertEquals(expected.sortedBy { it.sessionId() }, decoded.removals)
            assertEquals(decoded.removals.first(), repository.removal("record-a"))
            assertEquals(history, activities.activitySummaries())
            assertEquals(bests, results.results())
            assertEquals(totalChanges, db.query("SELECT total_changes()"))
            assertTrue(db.query("PRAGMA foreign_key_check").isEmpty())
        }

    @Test
    fun retentionSnapshotFailsClosedForMissingConsentRowWithoutInventingNewInstallationChoice() =
        storage { db, _, _ ->
            db.execute("DELETE FROM detail_retention_preferences")
            assertFails { SqliteRecordingDetailReceipts(db).snapshot() }
            assertTrue(db.query("SELECT * FROM detail_retention_preferences").isEmpty())
        }

    private fun <T> storage(block: (SqlDatabase, SqliteActivities, SqliteResults) -> T): T {
        val db = database()
        try {
            ApplicationSchema.open(db) {
                ApplicationSchema.NewInstallation(clock.toString(), "test-install")
            }
            return block(db, SqliteActivities(db) { clock }, SqliteResults(db))
        } finally {
            db.close()
        }
    }

    protected fun activity(
        id: String = "actual",
        provider: String = "manual",
        start: Instant = StoredInstant.parse("2026-11-15T09:00:00.123456789Z"),
        sampled: Boolean = true,
    ): ActivityRecord =
        ActivityRecord(
            id,
            SourceIdentity(provider, "record-$id", "local"),
            start,
            Instants.ofEpochSecond(start.getEpochSecond() + 600, start.getNano().toLong()),
            Offsets.ofTotalSeconds(0),
            null,
            3000.0,
            Durations.ofSeconds(600),
            null,
            null,
            null,
            null,
            6.0,
            "provider note",
            if (sampled)
                (0..60).map {
                    DistanceSample(
                        Durations.ofSeconds(it * 10L),
                        it * 50.0,
                        null,
                        null,
                        null,
                        false,
                    )
                }
            else emptyList(),
            emptyList(),
            null,
            null,
        )

    private fun shoe(id: String = "trainer") =
        Shoe(id, "Brand", "Daily", null, 0.0, false, null, true)

    private fun manualResult(
        id: String = "manual-result",
        distance: PerformanceDistance = PerformanceDistance.FIVE_K,
    ) =
        RecordedResult(
            id,
            distance,
            Durations.ofMinutes(25),
            today,
            "Local race",
            ResultSource.OFFICIAL_CHIP,
            null,
            "manual evidence",
        )

    private fun stage(
        db: SqlDatabase,
        activity: ActivityRecord,
        payloads: List<String>,
        state: String = "FINISHED",
    ) {
        db.execute(
            "INSERT INTO recording_sessions VALUES(?,?,?,?,?,?)",
            listOf(
                SqlValue.Text("session-${activity.id()}"),
                SqlValue.Text(state),
                SqlValue.Text(activity.start().toString()),
                SqlValue.Integer(1000),
                SqlValue.Integer(601000),
                SqlValue.Text(activity.id()),
            ),
        )
        payloads.forEachIndexed { index, payload ->
            db.execute(
                "INSERT INTO recording_points VALUES(?,?,?)",
                listOf(
                    SqlValue.Text("session-${activity.id()}"),
                    SqlValue.Integer(index * 2L),
                    SqlValue.Text(payload),
                ),
            )
        }
    }

    private fun point(activity: ActivityRecord, index: Int): Point =
        Point(
            Fix(
                Instants.ofEpochSecond(
                    activity.start().getEpochSecond() + index,
                    activity.start().getNano().toLong(),
                ),
                1000L + index * 1000,
                51.0 + index * .00001,
                -.1,
                5.0,
                null,
                null,
                null,
            ),
            index * 5.0,
            index * 1000L,
            if (index >= 250) 1 else 0,
            index == 250,
            null,
            null,
        )

    @Test
    fun manualUpdatesAndAnnotationsPreserveDefaultAndActualEvidence(): Unit =
        storage { db, activities, results ->
            SqliteShoes(db).saveShoe(shoe())
            val actual = activity()
            activities.upsertManualActivity(actual)
            assertEquals("trainer", activities.activityDetail(actual.id())!!.shoeId())
            assertTrue(
                results.results().any {
                    it.source() == ResultSource.ROLLING && it.distance().code() == "1k"
                }
            )
            activities.saveActivityNotes(actual.id(), "explicit note", 7.5)
            activities.assignShoe(actual.id(), null)
            val annotated = activities.activityDetail(actual.id())!!
            assertEquals("explicit note", annotated.notes())
            assertEquals(7.5, annotated.rpe())
            assertNull(annotated.shoeId())
            assertEquals(actual.samples(), annotated.samples())
            activities.saveActivityNotes(actual.id(), null, null)
            assertEquals("", activities.activityDetail(actual.id())!!.notes())
            assertNull(activities.activityDetail(actual.id())!!.rpe())
            assertEquals(
                "provider note",
                ActivityJson.decode(
                        db.query("SELECT payload FROM activities").single().single().sqlText()
                    )
                    .notes(),
            )
        }

    @Test
    fun importsRetainUserOverridesAndOnlyChooseDefaultOnFirstObservation(): Unit =
        storage { db, activities, _ ->
            SqliteShoes(db).saveShoe(shoe())
            val imported = activity(provider = "health-connect")
            activities.applyImport("health-connect", listOf(imported), emptyList(), "one")
            assertEquals("trainer", activities.activityDetail(imported.id())!!.shoeId())
            assertNull(activities.activityDetail(imported.id())!!.rpe())
            activities.saveActivityNotes(imported.id(), "athlete note", 8.0)
            SqliteShoes(db).saveShoe(shoe("new-default"))
            activities.applyImport(
                "health-connect",
                listOf(imported.copy(notes = "provider changed", rpe = 1.0)),
                emptyList(),
                "two",
            )
            val actual = activities.activityDetail(imported.id())!!
            assertEquals("athlete note", actual.notes())
            assertEquals(8.0, actual.rpe())
            assertEquals("trainer", actual.shoeId())
            assertEquals("two", activities.importToken("health-connect"))
            assertEquals(
                clock.toString(),
                db.query("SELECT updated_at FROM import_checkpoints").single().single().sqlText(),
            )
        }

    @Test
    fun importFailureRollsBackDeletionsPbsAnnotationsAndCheckpoint(): Unit =
        storage { db, activities, results ->
            val original = activity(provider = "health-connect")
            activities.applyImport(
                "health-connect",
                listOf(original),
                emptyList(),
                "retained-token",
            )
            activities.saveActivityNotes(original.id(), "retained note", 7.0)
            val oldResults = results.results()
            db.execute(
                "CREATE TRIGGER reject_checkpoint BEFORE INSERT ON import_checkpoints BEGIN SELECT RAISE(ABORT,'test failure'); END"
            )
            assertFails {
                activities.applyImport(
                    "health-connect",
                    listOf(activity("new", "health-connect")),
                    listOf(original.source().recordId()),
                    "bad-token",
                )
            }
            assertEquals(listOf(original.id()), activities.activities().map { it.id() })
            assertEquals("retained note", activities.activityDetail(original.id())!!.notes())
            assertEquals(oldResults, results.results())
            assertEquals("retained-token", activities.importToken("health-connect"))
            assertTrue(
                db.query("SELECT * FROM activity_annotations WHERE record_id='record-new'")
                    .isEmpty()
            )
        }

    @Test
    fun sourceIdentityConflictsAndInvalidAuthorityNeverReplaceRecords(): Unit =
        storage { _, activities, results ->
            val original = activity()
            activities.upsertManualActivity(original)
            val prior = results.results()
            assertFailsWith<IllegalArgumentException> {
                activities.upsertManualActivity(
                    original.copy(source = SourceIdentity("manual", "different", null))
                )
            }
            assertFailsWith<IllegalArgumentException> {
                activities.upsertManualActivity(original.copy(id = "collision"))
            }
            assertFailsWith<IllegalArgumentException> {
                activities.upsertManualActivity(activity("provider", "health-connect"))
            }
            assertFailsWith<IllegalArgumentException> {
                activities.applyImport("manual", emptyList(), emptyList(), null)
            }
            assertFailsWith<IllegalArgumentException> {
                activities.applyImport(
                    "healthkit",
                    listOf(activity("provider", "health-connect")),
                    emptyList(),
                    null,
                )
            }
            assertEquals(listOf(original), activities.activities())
            assertEquals(prior, results.results())
        }

    @Test
    fun deletedImportedRunStaysExcludedFromIncrementalAndFullHistoryImports(): Unit =
        storage { db, activities, _ ->
            val watch = activity("watch", "health-connect")
            val other =
                activity(
                    "other",
                    "health-connect",
                    CalendarDates.of(2026, 11, 14).let {
                        StoredInstant.parse("2026-11-14T09:00:00Z")
                    },
                )
            activities.applyImport("health-connect", listOf(watch), emptyList(), "one")
            activities.saveActivityNotes(watch.id(), "junk", 3.0)
            assertTrue(db.query("SELECT * FROM best_efforts").isNotEmpty())
            activities.deleteRun(watch.id())
            assertTrue(activities.activities().isEmpty())
            assertTrue(db.query("SELECT * FROM best_efforts").isEmpty())
            assertTrue(db.query("SELECT * FROM activity_annotations").isEmpty())
            assertEquals(
                setOf(watch.source().recordId()),
                activities.excludedImports("health-connect"),
            )
            // Incremental re-delivery, then a full-history fallback (no token) with a new run.
            activities.applyImport("health-connect", listOf(watch), emptyList(), "two")
            assertTrue(activities.activities().isEmpty())
            activities.applyImport("health-connect", listOf(watch, other), emptyList(), null)
            assertEquals(listOf(other.id()), activities.activities().map { it.id() })
            // Exclusion is per provider record, not per provider.
            assertTrue(activities.excludedImports("healthkit").isEmpty())
        }

    @Test
    fun deletingAnAppRunLeavesNoImportExclusion(): Unit = storage { db, activities, _ ->
        val manual = activity("manual-run", "manual")
        activities.upsertManualActivity(manual)
        activities.deleteRun(manual.id())
        assertTrue(activities.activities().isEmpty())
        assertTrue(
            db.query("SELECT * FROM settings WHERE setting_key LIKE 'import.excluded.%'").isEmpty()
        )
        assertFails { activities.deleteRun(manual.id()) }
    }

    @Test
    fun correctingAnAppRunUpdatesTotalsAndBestEffortsButImportsStayAsReported(): Unit =
        storage { db, activities, _ ->
            val manual = activity("manual-run", "manual", sampled = false)
            activities.upsertManualActivity(manual)
            activities.correctRun(manual.id(), 5000.0, Durations.ofSeconds(590))
            val corrected = activities.activityDetail(manual.id())!!
            assertEquals(5000.0, corrected.distanceMetres())
            assertEquals(Durations.ofSeconds(590), corrected.movingTime())
            assertEquals("provider note", corrected.notes())
            // Time only: distance unchanged.
            activities.correctRun(manual.id(), null, Durations.ofSeconds(580))
            assertEquals(5000.0, activities.activityDetail(manual.id())!!.distanceMetres())
            assertFails { activities.correctRun(manual.id(), null, Durations.ofSeconds(601)) }
            assertFails { activities.correctRun(manual.id(), 0.0, null) }
            val watch = activity("watch", "health-connect")
            activities.applyImport("health-connect", listOf(watch), emptyList(), "one")
            assertFails { activities.correctRun(watch.id(), 4000.0, null) }
            assertEquals(3000.0, activities.activityDetail(watch.id())!!.distanceMetres())
        }

    @Test
    fun aCorrectedRecordingDoesNotRegainItsOldGpsSplits(): Unit = storage { db, activities, _ ->
        val run = activity("recorded", "rdd", sampled = false)
        activities.upsertManualActivity(run)
        db.execute(
            "INSERT INTO recording_sessions VALUES('run','FINISHED',?,0,600000,?)",
            listOf(SqlValue.Text(run.start().toString()), SqlValue.Text(run.id())),
        )
        (0..60).forEach {
            val at = Instants.ofEpochSecond(run.start().getEpochSecond() + it * 10L)
            val fix = Fix(at, it * 10_000L, 51.5 + it * .00045, -.12, 4.0, null, null, null)
            val point = Point(fix, it * 50.0, it * 10_000L, 0, false, null, null)
            db.execute(
                "INSERT INTO recording_points VALUES('run',?,?)",
                listOf(
                    SqlValue.Integer(it.toLong()),
                    SqlValue.Text(RecordingPointJson.encode(point)),
                ),
            )
        }
        fun everyRead() =
            listOf(
                activities.activityDetail(run.id())!!,
                activities.recordedRunDetail(run.id())!!.activity,
                activities.activities().single(),
                activities.coachingActivities(today).single(),
            )
        assertTrue(everyRead().all { it.samples().size == 61 })
        // A time-only correction, and the form's rounding, keep the measured splits.
        activities.correctRun(run.id(), null, Durations.ofSeconds(580))
        assertTrue(everyRead().all { it.samples().size == 61 })
        activities.correctRun(run.id(), 3004.0, null)
        assertTrue(everyRead().all { it.samples().size == 61 })
        activities.correctRun(run.id(), 4000.0, null)
        assertTrue(everyRead().all { it.samples().isEmpty() && it.distanceMetres() == 4000.0 })
        assertEquals(61, db.query("SELECT 1 FROM recording_points").size)
    }

    @Test
    fun sourceDeletionKeepsOverridesButExplicitDeletionRemovesThem(): Unit =
        storage { db, activities, _ ->
            val original = activity(provider = "healthkit")
            activities.applyImport("healthkit", listOf(original), emptyList(), "one")
            activities.saveActivityNotes(original.id(), "kept for source", 5.0)
            activities.applyImport(
                "healthkit",
                emptyList(),
                listOf(original.source().recordId()),
                null,
            )
            assertTrue(activities.activities().isEmpty())
            assertNull(activities.importToken("healthkit"))
            assertEquals(1, db.query("SELECT * FROM activity_annotations").size)
            activities.applyImport("healthkit", listOf(original), emptyList(), "three")
            assertEquals("kept for source", activities.activityDetail(original.id())!!.notes())
            activities.deleteActivity(original.id())
            assertTrue(db.query("SELECT * FROM activity_annotations").isEmpty())
        }

    @Test
    fun checkpointClockFailureCannotPartiallyImport(): Unit = storage { db, _, _ ->
        val activities = SqliteActivities(db) { error("Clock unavailable") }
        assertFails {
            activities.applyImport(
                "healthkit",
                listOf(activity(provider = "healthkit")),
                emptyList(),
                "bad",
            )
        }
        assertTrue(db.query("SELECT * FROM activities").isEmpty())
        assertTrue(db.query("SELECT * FROM import_checkpoints").isEmpty())
        assertTrue(db.query("SELECT * FROM best_efforts").isEmpty())
        assertTrue(db.query("SELECT * FROM activity_annotations").isEmpty())
    }

    @Test
    fun historyCursorUsesStoredMillisecondsAndStableIdentityTies(): Unit =
        storage { _, activities, _ ->
            val base = StoredInstant.parse("1969-12-31T23:59:59.999000001Z")
            for (id in listOf("cc", "aa", "bb")) activities.upsertManualActivity(
                activity(id, start = base, sampled = false)
            )
            val first = activities.activitySummaryPage(null, null, 2)
            assertEquals(listOf("aa", "bb"), first.map { it.id() })
            val next = activities.activitySummaryPage(first.last().start(), first.last().id(), 2)
            assertEquals(listOf("cc"), next.map { it.id() })
            assertFailsWith<IllegalArgumentException> {
                activities.activitySummaryPage(base, null, 1)
            }
            assertFailsWith<IllegalArgumentException> {
                activities.activitySummaryPage(null, "id", 1)
            }
            assertFailsWith<IllegalArgumentException> {
                activities.activitySummaryPage(null, null, 101)
            }
        }

    @Test
    fun nativeSummariesNeverDecodeRawPointsAndHydrationPreservesTotalsAndGaps(): Unit =
        storage { db, activities, _ ->
            // The points end at 2,550 m; the stored total is kept, not recomputed from them.
            val original = activity(provider = "rdd").copy(distanceMetres = 2553.0)
            activities.upsertManualActivity(original)
            val points = (0..510).map { point(original, it) }
            stage(db, original, points.map { RecordingPointJson.encode(it) })
            assertTrue(activities.activitySummaries().single().samples().isEmpty())
            val detail = activities.activityDetail(original.id())!!
            assertEquals(511, detail.samples().size)
            assertTrue(detail.samples()[250].discontinuity())
            assertNull(detail.samples().first().heartRate())
            assertEquals(original.distanceMetres(), detail.distanceMetres())
            assertEquals(original.movingTime(), detail.movingTime())
            assertEquals(points.last().cumulativeMetres(), detail.samples().last().distanceMetres())
            assertEquals(Durations.ofMillis(510000), detail.samples().last().elapsed())
            db.execute("UPDATE recording_points SET payload='corrupt' WHERE sequence=0")
            assertEquals(original.id(), activities.activitySummaryPage(null, null, 1).single().id())
            assertFails { activities.activityDetail(original.id()) }
        }

    @Test
    fun missingOrRecoverableRawEvidenceIsNotInvented(): Unit = storage { db, activities, _ ->
        val original = activity(provider = "gpx")
        activities.upsertManualActivity(original)
        assertTrue(activities.activityDetail(original.id())!!.samples().isEmpty())
        stage(db, original, listOf("corrupt"), "RECOVERABLE")
        assertTrue(activities.activityDetail(original.id())!!.samples().isEmpty())
        assertEquals(
            original.distanceMetres(),
            activities.activityDetail(original.id())!!.distanceMetres(),
        )
    }

    @Test
    fun coachingOnlyHydratesTwelveRecentRecordings(): Unit = storage { db, activities, _ ->
        val base = StoredInstant.parse("2026-11-15T09:00:00Z")
        for (index in 0..12) {
            val start = Instants.ofEpochSecond(base.getEpochSecond() - index * 3600)
            val value = activity("run-$index", "rdd", start, false).copy(distanceMetres = 5.0)
            activities.upsertManualActivity(value)
            stage(
                db,
                value,
                if (index == 12) listOf("corrupt")
                else listOf(RecordingPointJson.encode(point(value, 0))),
            )
        }
        val old = activity("old", "gpx", StoredInstant.parse("2026-10-01T09:00:00Z"), false)
        activities.upsertManualActivity(old)
        stage(db, old, listOf("corrupt"))
        val actual = activities.coachingActivities(today)
        assertEquals(14, actual.size)
        assertEquals(12, actual.count { it.samples().isNotEmpty() })
        assertTrue(actual.first { it.id() == "run-12" }.samples().isEmpty())
        assertTrue(actual.first { it.id() == "old" }.samples().isEmpty())
    }

    @Test
    fun coachingBudgetDoesNotHydrateOversizedRawStream(): Unit = storage { db, activities, _ ->
        val value = activity(provider = "rdd", sampled = false)
        activities.upsertManualActivity(value)
        stage(db, value, emptyList())
        db.execute(
            "WITH RECURSIVE points(n) AS (VALUES(0) UNION ALL SELECT n+1 FROM points WHERE n<60000) INSERT INTO recording_points SELECT 'session-actual',n,'corrupt' FROM points"
        )
        val actual = activities.coachingActivities(today).single()
        assertTrue(actual.samples().isEmpty())
        assertEquals(value.distanceMetres(), actual.distanceMetres())
    }

    @Test
    fun explicitDeletionRemovesRawAndDerivedButKeepsManualResults(): Unit =
        storage { db, activities, results ->
            val value = activity(provider = "rdd")
            activities.upsertManualActivity(value)
            stage(db, value, listOf(RecordingPointJson.encode(point(value, 0))))
            db.execute("INSERT INTO recording_events VALUES('session-actual',0,'retained event')")
            results.saveResult(manualResult())
            assertTrue(results.results().size > 1)
            activities.deleteActivity(value.id())
            for (table in
                listOf(
                    "activities",
                    "recording_sessions",
                    "recording_points",
                    "recording_events",
                    "activity_annotations",
                    "best_efforts",
                )) assertTrue(db.query("SELECT * FROM $table").isEmpty(), table)
            assertEquals(listOf(manualResult()), results.results())
        }

    @Test
    fun removingEnteredResultKeepsLinkedRunAndItsDerivedEvidence() =
        storage { _, activities, results ->
            val run = activity()
            activities.upsertManualActivity(run)
            val derived = results.results()
            assertTrue(derived.isNotEmpty())
            val entered = manualResult().copy(activityId = run.id())
            results.saveResult(entered)
            assertTrue(results.results().any { it.id() == entered.id() })

            results.deleteResult(entered.id())
            assertEquals(derived, results.results())
            assertEquals(run.id(), activities.activitySummaries().single().id())
        }

    @Test
    fun manualResultRulesProtectDerivedIdentityAndDistanceCatalog(): Unit =
        storage { _, activities, results ->
            activities.upsertManualActivity(activity())
            val rolling = results.results().first()
            assertFailsWith<IllegalArgumentException> { results.saveResult(rolling) }
            assertFailsWith<IllegalArgumentException> {
                results.saveResult(manualResult(rolling.id()))
            }
            assertFailsWith<IllegalArgumentException> {
                results.saveResult(
                    manualResult(distance = PerformanceDistance("5k", 4000.0, "Wrong"))
                )
            }
            val custom = manualResult("custom", PerformanceDistance("track", 400.0, "Track"))
            results.saveResult(custom)
            assertFailsWith<IllegalArgumentException> {
                results.saveResult(
                    manualResult("conflict", PerformanceDistance("track", 500.0, "Other"))
                )
            }
            results.saveResult(
                custom.copy(distance = PerformanceDistance("track", 500.0, "Updated"))
            )
            results.deleteResult(rolling.id())
            assertTrue(results.results().any { it.id() == rolling.id() })
        }

    @Test
    fun allActivityAndResultChangesParticipateInOuterRollback(): Unit =
        storage { db, activities, results ->
            assertFails {
                db.transaction {
                    SqliteShoes(db).saveShoe(shoe())
                    activities.upsertManualActivity(activity())
                    results.saveResult(manualResult())
                    activities.saveActivityNotes("actual", "temporary", 8.0)
                    error("Reject the batch")
                }
            }
            for (table in
                listOf(
                    "activities",
                    "activity_annotations",
                    "best_efforts",
                    "manual_results",
                    "shoes",
                )) assertTrue(db.query("SELECT * FROM $table").isEmpty(), table)
        }

    @Test
    fun providerRefreshReplacesDerivedEffortsButNeverManualResults(): Unit =
        storage { _, activities, results ->
            val original = activity(provider = "health-connect")
            activities.applyImport("health-connect", listOf(original), emptyList(), "one")
            results.saveResult(manualResult())
            val old =
                results.results().first {
                    it.distance().code() == "1k" && it.source() == ResultSource.ROLLING
                }
            val faster =
                original.copy(
                    movingTime = Durations.ofSeconds(300),
                    samples =
                        (0..60).map {
                            DistanceSample(
                                Durations.ofSeconds(it * 5L),
                                it * 50.0,
                                null,
                                null,
                                null,
                                false,
                            )
                        },
                )
            activities.applyImport("health-connect", listOf(faster), emptyList(), "two")
            val new = results.results().first { it.id() == old.id() }
            assertTrue(new.duration() < old.duration())
            assertEquals(1, results.results().count { it.id() == old.id() })
            assertTrue(results.results().contains(manualResult()))
        }

    @Test
    fun preservedEffortsHaveStableDedupAndSourceDeletionSemantics(): Unit =
        storage { db, activities, results ->
            val activity = activity(provider = "healthkit")
            activities.applyImport("healthkit", listOf(activity), emptyList(), "one")
            val rolling = results.results().first()
            db.execute(
                "INSERT INTO preserved_best_efforts(id,activity_id,distance_code,provider,record_id,origin_package,payload) VALUES(?,?,?,?,?,?,?)",
                listOf(
                    SqlValue.Text(rolling.id()),
                    SqlValue.Text(activity.id()),
                    SqlValue.Text(rolling.distance().code()),
                    SqlValue.Text("healthkit"),
                    SqlValue.Text(activity.source().recordId()),
                    SqlValue.Null,
                    SqlValue.Text(ResultJson.encode(rolling)),
                ),
            )
            assertEquals(1, results.results().count { it.id() == rolling.id() })
            assertFailsWith<IllegalArgumentException> {
                results.saveResult(manualResult(rolling.id()))
            }
            activities.applyImport(
                "healthkit",
                emptyList(),
                listOf(activity.source().recordId()),
                "deleted",
            )
            assertTrue(results.results().isEmpty())
            assertTrue(db.query("SELECT * FROM preserved_best_efforts").isEmpty())
        }

    @Test
    fun removedRawDetailKeepsTruthfulReceiptSummaryAndPermanentPbs(): Unit =
        storage { db, activities, results ->
            val activity =
                activity(provider = "rdd", start = StoredInstant.parse("2019-01-01T09:00:00Z"))
                    .copy(source = SourceIdentity("rdd", "session-actual", null))
            activities.upsertManualActivity(activity)
            val originalResults = results.results()
            stage(db, activity, emptyList())
            db.execute(
                "INSERT INTO recording_detail_removals VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                listOf(
                    SqlValue.Text("session-actual"),
                    SqlValue.Text(activity.id()),
                    SqlValue.Text("rdd"),
                    SqlValue.Text("session-actual"),
                    SqlValue.Text(activity.end().toString()),
                    SqlValue.Text(clock.toString()),
                    SqlValue.Text("LAST_24_MONTHS"),
                    SqlValue.Text(activity.start().toString()),
                    SqlValue.Integer(1000),
                    SqlValue.Integer(601000),
                    SqlValue.Integer(61),
                    SqlValue.Integer(2),
                    SqlValue.Text("a".repeat(64)),
                    SqlValue.Text("b".repeat(64)),
                ),
            )
            val receipts = SqliteRecordingDetailReceipts(db)
            val receipt = assertNotNull(receipts.removal("session-actual"))
            assertEquals(61L, receipt.points())
            assertEquals(2L, receipt.events())
            assertEquals(clock, receipt.removedAt())
            val historical = assertNotNull(activities.activityDetail(activity.id()))
            assertEquals(activity.distanceMetres(), historical.distanceMetres())
            assertEquals(activity.movingTime(), historical.movingTime())
            assertTrue(historical.samples().isEmpty())
            assertEquals(originalResults, results.results())
            assertNull(receipts.removal("not-known"))
            activities.deleteActivity(activity.id())
            assertNull(receipts.removal("session-actual"))
        }

    @Test
    fun absentAndEmptyBaselinesStayUnknownAndNeverBecomeRecordedRuns(): Unit =
        storage { db, activities, results ->
            val repository = SqliteBaselines(db) { clock }
            assertEquals(
                org.racedaydreams.domain.baseline.ManualBaselineInput.empty(),
                repository.savedManualBaseline(),
            )
            assertNull(repository.manualBaselineRecordedAt())
            assertTrue(db.query("SELECT * FROM baseline_state").isEmpty())
            repository.saveManualBaseline(
                org.racedaydreams.domain.baseline.ManualBaselineInput.empty()
            )
            assertEquals(clock, repository.manualBaselineRecordedAt())
            assertEquals(
                SqlValue.Integer(1),
                db.query("SELECT reviewed FROM baseline_state").single().single(),
            )
            assertTrue(activities.activities().isEmpty())
            assertTrue(results.results().isEmpty())
        }

    @Test
    fun baselineAnswersAndOriginalObservationTimeSurviveReadWithoutClock(): Unit =
        storage { db, _, _ ->
            val input =
                org.racedaydreams.domain.baseline.ManualBaselineInput(
                    0.0,
                    3.0,
                    12.0,
                    Durations.ofMinutes(25),
                    null,
                    null,
                    360.0,
                    0,
                )
            SqliteBaselines(db) { clock }.saveManualBaseline(input)
            val reader =
                SqliteBaselines(db) { error("Reads must not invent a new observation time") }
            assertEquals(input, reader.savedManualBaseline())
            assertEquals(clock, reader.manualBaselineRecordedAt())
            reader.putBaseline(input, null)
            assertEquals(input, reader.savedManualBaseline())
            assertNull(reader.manualBaselineRecordedAt())
        }

    @Test
    fun completedAssessmentAndActualActivityAreRetainedTogether(): Unit =
        storage { db, activities, results ->
            val actual = activity(provider = "assessment")
            val assessment =
                org.racedaydreams.domain.baseline.AssessmentResult(
                    "assessment",
                    org.racedaydreams.domain.baseline.BaselineAssessment(
                        3,
                        org.racedaydreams.domain.baseline.AssessmentMode.CONTROLLED,
                    ),
                    Durations.ofSeconds(500, 123456789),
                    null,
                    actual.end(),
                    actual.id(),
                )
            val repository =
                SqliteBaselines(db) { error("Actual completion time is already recorded") }
            repository.saveAssessment(actual, assessment)
            assertEquals(actual, activities.activityDetail(actual.id()))
            assertEquals(listOf(assessment), repository.assessments())
            assertTrue(results.results().isNotEmpty())
            assertNull(repository.manualBaselineRecordedAt())
        }

    @Test
    fun rejectedAssessmentCannotLeaveAnActivityOrNewPersonalBest(): Unit =
        storage { db, activities, results ->
            val original = activity()
            activities.upsertManualActivity(original)
            val before = results.results()
            val actual = activity("new", "assessment")
            val assessment =
                org.racedaydreams.domain.baseline.AssessmentResult(
                    "blocked",
                    org.racedaydreams.domain.baseline.BaselineAssessment(
                        3,
                        org.racedaydreams.domain.baseline.AssessmentMode.BEST_EFFORT,
                    ),
                    Durations.ofSeconds(500),
                    7.5,
                    actual.end(),
                    actual.id(),
                )
            val repository = SqliteBaselines(db) { clock }
            db.execute(
                "CREATE TRIGGER reject_assessment BEFORE INSERT ON assessment_results BEGIN SELECT RAISE(ABORT,'test failure'); END"
            )
            assertFails { repository.saveAssessment(actual, assessment) }
            assertEquals(listOf(original), activities.activities())
            assertEquals(before, results.results())
            assertTrue(repository.assessments().isEmpty())
            assertFailsWith<IllegalArgumentException> {
                repository.saveAssessment(
                    actual.copy(source = SourceIdentity("health-connect", "imported", null)),
                    assessment,
                )
            }
            assertFailsWith<IllegalArgumentException> {
                repository.saveAssessment(actual, assessment.copy(activityId = "different"))
            }
        }

    @Test
    fun baselineCodecsKeepNullZeroWholeCountsAndAssessmentEffortDistinct(): Unit =
        storage { _, _, _ ->
            val input =
                org.racedaydreams.domain.baseline.ManualBaselineInput(
                    0.0,
                    null,
                    null,
                    null,
                    Durations.ofMinutes(50),
                    null,
                    null,
                    0,
                )
            val encoded = BaselineJson.encode(input)
            assertEquals(input, BaselineJson.decode(encoded))
            assertEquals(
                input,
                BaselineJson.decode(
                    encoded.replace("\"consistentWeeks\":0", "\"consistentWeeks\":0.0")
                ),
            )
            assertFailsWith<IllegalArgumentException> {
                BaselineJson.decode(
                    encoded.replace("\"consistentWeeks\":0", "\"consistentWeeks\":0.5")
                )
            }
            assertFailsWith<IllegalArgumentException> {
                BaselineJson.decode(encoded.replace("PT50M", "PT-1S"))
            }
            val assessment =
                org.racedaydreams.domain.baseline.AssessmentResult(
                    "assessment",
                    org.racedaydreams.domain.baseline.BaselineAssessment(
                        5,
                        org.racedaydreams.domain.baseline.AssessmentMode.BEST_EFFORT,
                    ),
                    Durations.ofSeconds(1500, 123456789),
                    7.5,
                    clock,
                    null,
                )
            assertEquals(
                assessment,
                BaselineJson.decodeAssessment(BaselineJson.encodeAssessment(assessment)),
            )
        }
}
