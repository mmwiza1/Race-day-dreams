package org.racedaydreams.data

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.time.*
import java.util.zip.ZipInputStream
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.json.JSONArray
import org.json.JSONObject
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.racedaydreams.domain.achievements.TrainingMilestones
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.body.BodyHeight
import org.racedaydreams.domain.body.BodyMeasurementsRepository.Preferences
import org.racedaydreams.domain.body.BodyWeight
import org.racedaydreams.domain.body.HeightUnit
import org.racedaydreams.domain.body.ProteinGuidance
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.support.DreamRoutes
import org.racedaydreams.domain.support.RunningRoutines
import org.racedaydreams.storage.AchievementsArchiveJson
import org.racedaydreams.storage.BackupEnvelopeJson
import org.racedaydreams.storage.BodyMeasurementsArchiveJson
import org.racedaydreams.storage.CoreBackupDataJson
import org.racedaydreams.storage.DevelopmentArchiveJson
import org.racedaydreams.storage.Release08ArchiveJson
import org.racedaydreams.storage.SqliteRunningSupportArchives
import org.racedaydreams.storage.StrengthChoicesArchiveJson
import org.racedaydreams.storage.SupportArchiveJson

internal fun sharedBackupZipSource(bytes: ByteArray) =
    object : org.racedaydreams.storage.BackupArchiveSource {
        override val size: Long
            get() = bytes.size.toLong()

        override fun read(offset: Long, maximum: Int): ByteArray =
            bytes.copyOfRange(offset.toInt(), minOf(bytes.size, offset.toInt() + maximum))
    }

@RunWith(AndroidJUnit4::class)
class SharedBackupEnvelopeTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val at = Instant.parse("2026-11-16T10:00:00.123456789Z")
    private lateinit var repository: SqliteBackupRepositoryV038
    private lateinit var original: BackupManagerV038

    private fun assertApplicationCaptureMatchesOriginal(source: JSONObject) {
        repository.validateSnapshot(source)
        val connection = AndroidSqlTestConnection(ProfileDatabase.get(context).writableDatabase)
        val before = connection.query("SELECT total_changes()")
        val captured = org.racedaydreams.storage.SqliteApplicationBackup(connection).snapshot()
        val value = org.racedaydreams.storage.UserBackupDataJson.element(captured)
        assertEquals(
            Json.parseToJsonElement(source.toString()),
            Json.parseToJsonElement(JSONObject(value.toString()).toString()),
        )
        assertEquals(before, connection.query("SELECT total_changes()"))
    }

    private fun assertCoreCaptureMatchesOriginal(source: JSONObject) {
        val db = ProfileDatabase.get(context).writableDatabase
        val connection = AndroidSqlTestConnection(db)
        val before = connection.query("SELECT total_changes()")
        val captured = org.racedaydreams.storage.SqliteCoreBackup(connection).snapshot()
        val expectedKeys =
            setOf(
                "storeVersion",
                "profile",
                "draft",
                "manualBaseline",
                "manualBaselineRecordedAt",
                "activities",
                "shoes",
                "results",
                "bestEfforts",
                "annotations",
                "settings",
                "plannedWorkouts",
                "assessments",
                "trainingPlans",
                "planAdjustments",
            )
        assertEquals(expectedKeys, captured.data.keys)
        val expected = JSONObject()
        expectedKeys.forEach { expected.put(it, source.get(it)) }
        // Use the real original JSON reader, including its numeric spelling convention.
        assertEquals(
            Json.parseToJsonElement(expected.toString()),
            Json.parseToJsonElement(JSONObject(captured.data.toString()).toString()),
        )
        assertEquals(before, connection.query("SELECT total_changes()"))
        assertApplicationCaptureMatchesOriginal(source)
    }

    @Test
    fun completePackageManifestMatchesRealOriginalPayloadHashesWithoutReplacingAppData() {
        val before = repository.exportUserData().toString()
        val output = ByteArrayOutputStream()
        CompleteBackupV038(context).exportTo(output)
        val entries = linkedMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(output.toByteArray())).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                assertFalse(entries.containsKey(entry.name))
                entries[entry.name] = zip.readBytes()
                zip.closeEntry()
            }
        }
        assertEquals(setOf("manifest.json", "app.json", "recordings.zip"), entries.keys)
        val checkedZip =
            org.racedaydreams.storage.BackupZipArchive.inspect(
                sharedBackupZipSource(output.toByteArray()),
                org.racedaydreams.storage.BackupZipArchive.Kind.COMPLETE,
            )
        for ((name, originalBytes) in entries) {
            val extracted = ByteArrayOutputStream()
            checkedZip.extract(name) { extracted.write(it) }
            assertArrayEquals(originalBytes, extracted.toByteArray())
        }
        val manifest =
            org.racedaydreams.storage.CompleteBackupManifest.decode(
                entries.getValue("manifest.json")
            )
        val receipts =
            entries
                .filterKeys { it != "manifest.json" }
                .map { (name, bytes) ->
                    org.racedaydreams.storage.CompleteBackupManifest.Receipt(
                        name,
                        org.racedaydreams.storage.CompleteBackupManifest.Entry(
                            bytes.size.toLong(),
                            MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") {
                                "%02x".format(it)
                            },
                        ),
                    )
                }
        manifest.verify(receipts)
        val parent =
            org.racedaydreams.storage.UserBackupDataJson.inspect(entries.getValue("app.json"))
        assertEquals(22, parent.version)
        assertTrue(parent.snapshot.engine!!.executions.isEmpty())
        val inspectedPackage =
            org.racedaydreams.storage.InspectedBackupPackage.inspect(
                sharedBackupZipSource(output.toByteArray()),
                context.cacheDir.absolutePath,
            )
        try {
            assertEquals(parent.version, inspectedPackage.application.version)
            assertEquals(
                org.racedaydreams.storage.UserBackupDataJson.currentElement(parent.snapshot),
                org.racedaydreams.storage.UserBackupDataJson.currentElement(
                    inspectedPackage.application.snapshot
                ),
            )
            assertTrue(inspectedPackage.recordings.sessions.isEmpty())
            assertEquals(
                entries.getValue("recordings.zip").size.toLong(),
                inspectedPackage.recordingArchive().size,
            )
        } finally {
            inspectedPackage.close()
        }
        val sharedOutput = ByteArrayOutputStream()
        org.racedaydreams.storage.BackupZipWriter.write(
            org.racedaydreams.storage.BackupZipArchive.Kind.COMPLETE,
            entries.map { (name, bytes) ->
                org.racedaydreams.storage.BackupZipWriter.Source(name, sharedBackupZipSource(bytes))
            },
        ) {
            sharedOutput.write(it)
        }
        val sharedEntries = linkedMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(sharedOutput.toByteArray())).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                assertFalse(sharedEntries.containsKey(entry.name))
                sharedEntries[entry.name] = zip.readBytes()
                zip.closeEntry()
            }
        }
        assertEquals(entries.keys, sharedEntries.keys)
        entries.forEach { (name, bytes) -> assertArrayEquals(bytes, sharedEntries.getValue(name)) }
        val sharedInspected =
            org.racedaydreams.storage.InspectedBackupPackage.inspect(
                sharedBackupZipSource(sharedOutput.toByteArray()),
                context.cacheDir.absolutePath,
            )
        try {
            assertEquals(parent.version, sharedInspected.application.version)
            assertTrue(sharedInspected.recordings.sessions.isEmpty())
        } finally {
            sharedInspected.close()
        }
        val capturedPackage =
            org.racedaydreams.storage
                .SqliteCompleteBackup(
                    AndroidSqlTestConnection(ProfileDatabase.get(context).writableDatabase)
                )
                .export(context.cacheDir.absolutePath, at)
        try {
            val capturedBytes = ByteArrayOutputStream()
            var offset = 0L
            while (offset < capturedPackage.size) {
                val chunk = capturedPackage.read(offset, 32768)
                capturedBytes.write(chunk)
                offset += chunk.size
            }
            val capturedEntries = linkedMapOf<String, ByteArray>()
            ZipInputStream(ByteArrayInputStream(capturedBytes.toByteArray())).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    assertFalse(capturedEntries.containsKey(entry.name))
                    capturedEntries[entry.name] = zip.readBytes()
                    zip.closeEntry()
                }
            }
            assertEquals(entries.keys, capturedEntries.keys)
            val declaration =
                JSONObject(capturedEntries.getValue("manifest.json").decodeToString())
                    .getJSONObject("files")
            for (name in listOf("app.json", "recordings.zip")) {
                val bytes = capturedEntries.getValue(name)
                assertEquals(bytes.size.toLong(), declaration.getJSONObject(name).getLong("bytes"))
                assertEquals(
                    MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") {
                        "%02x".format(it)
                    },
                    declaration.getJSONObject(name).getString("sha256"),
                )
            }
            val originalRead =
                original.inspect(ByteArrayInputStream(capturedEntries.getValue("app.json")))
            assertEquals(
                Json.parseToJsonElement(before),
                Json.parseToJsonElement(originalRead.getJSONObject("data").toString()),
            )
            val checked =
                org.racedaydreams.storage.InspectedBackupPackage.inspect(
                    capturedPackage,
                    context.cacheDir.absolutePath,
                )
            try {
                assertEquals(at, checked.application.createdAt)
                assertTrue(checked.recordings.sessions.isEmpty())
            } finally {
                checked.close()
            }
        } finally {
            capturedPackage.close()
        }
        assertTrue(
            runCatching { manifest.verify(listOf(receipts.first(), receipts.first())) }.isFailure
        )
        assertEquals(before, repository.exportUserData().toString())
    }

    @Test
    fun sharedBodyArchiveMatchesOriginalSourceIdentityAndOptionalGuidancePreferences() {
        val store = SqliteBodyMeasurementsRepositoryV038(context)
        val height =
            BodyHeight("manual-height", 1.83, at, null, "manual", "height-source", null, null)
        val imported =
            BodyHeight(
                "imported-height",
                1.84,
                at,
                ZoneOffset.ofHoursMinutesSeconds(5, 30, 15),
                "health-connect",
                "provider-id",
                "provider.package",
                at,
            )
        store.saveHeight(height)
        store.saveHeight(imported)
        store.preferences(
            Preferences(
                true,
                HeightUnit.CENTIMETRES,
                ProteinGuidance.Basis("retained-weight-reference", at, 87.25),
            )
        )
        val db = ProfileDatabase.get(context).writableDatabase
        val before = SqliteBodyMeasurementsRepositoryV038.exportData(db)
        val original = SqliteBodyMeasurementsRepositoryV038.validate(before)
        val shared =
            BodyMeasurementsArchiveJson.decode(
                Json.parseToJsonElement(before.toString()) as JsonObject
            )
        assertEquals(original.heights(), shared.heights)
        assertEquals(original.preferences(), shared.preferences)
        val rechecked =
            SqliteBodyMeasurementsRepositoryV038.validate(
                JSONObject(BodyMeasurementsArchiveJson.element(shared).toString())
            )
        assertEquals(original.heights(), rechecked.heights())
        assertEquals(original.preferences(), rechecked.preferences())
        val duplicate =
            JSONObject(before.toString()).apply {
                getJSONArray("heights").put(getJSONArray("heights").getJSONObject(0))
            }
        for (bad in
            listOf(
                JSONObject(before.toString()).put("version", 2),
                duplicate,
                JSONObject(before.toString()).apply {
                    getJSONArray("heights").getJSONObject(0).put("metres", 0)
                },
            )) {
            assertTrue(runCatching { SqliteBodyMeasurementsRepositoryV038.validate(bad) }.isFailure)
            assertTrue(
                runCatching {
                        BodyMeasurementsArchiveJson.decode(
                            Json.parseToJsonElement(bad.toString()) as JsonObject
                        )
                    }
                    .isFailure
            )
        }
        assertEquals(
            before.toString(),
            SqliteBodyMeasurementsRepositoryV038.exportData(db).toString(),
        )
        assertEquals(
            SqliteBodyMeasurementsRepositoryV038.validate(null).preferences(),
            BodyMeasurementsArchiveJson.decode(null).preferences,
        )
        assertApplicationCaptureMatchesOriginal(repository.exportUserData())
    }

    @Test
    fun sharedAchievementsArchiveRetainsOriginalProofWithoutReawardingOrChangingCelebrations() {
        val store = SqliteAchievementsRepositoryV038(context)
        val proof =
            TrainingMilestones.Proof(
                TrainingMilestones.Source.RUN,
                "retained-run",
                at,
                null,
                5000.5,
            )
        val award =
            TrainingMilestones.Award(TrainingMilestones.Kind.FIRST_FIVE_KM_RUN, at, listOf(proof))
        store.recognize(listOf(award), at)
        store.celebrations(false)
        val db = ProfileDatabase.get(context).writableDatabase
        val before = SqliteAchievementsRepositoryV038.exportData(db)
        val original = SqliteAchievementsRepositoryV038.validate(before)
        val shared =
            AchievementsArchiveJson.decode(Json.parseToJsonElement(before.toString()) as JsonObject)
        assertFalse(shared.celebrations)
        assertEquals(original.awards().single().award(), shared.awards.single().award)
        assertEquals(original.awards().single().recognizedAt(), shared.awards.single().recognizedAt)
        val rechecked =
            SqliteAchievementsRepositoryV038.validate(
                JSONObject(AchievementsArchiveJson.element(shared).toString())
            )
        assertEquals(original.awards(), rechecked.awards())
        assertFalse(rechecked.celebrations())
        for (bad in
            listOf(
                JSONObject(before.toString()).put("version", 2),
                JSONObject(before.toString()).apply {
                    getJSONArray("awards").put(getJSONArray("awards").getJSONObject(0))
                },
                JSONObject(before.toString()).apply {
                    getJSONArray("awards")
                        .getJSONObject(0)
                        .put("recognizedAt", "2020-01-01T00:00:00Z")
                },
            )) {
            assertTrue(runCatching { SqliteAchievementsRepositoryV038.validate(bad) }.isFailure)
            assertTrue(
                runCatching {
                        AchievementsArchiveJson.decode(
                            Json.parseToJsonElement(bad.toString()) as JsonObject
                        )
                    }
                    .isFailure
            )
        }
        assertEquals(before.toString(), SqliteAchievementsRepositoryV038.exportData(db).toString())
        assertEquals(0, store.recognize(listOf(award), at))
        assertFalse(AchievementsArchiveJson.decode(null).celebrations)
        assertApplicationCaptureMatchesOriginal(repository.exportUserData())
    }

    @Test
    fun sharedStrengthChoicesArchivePreservesOriginalFavouritesExclusionsAndAcknowledgements() {
        val store = StrengthUserStoreV038(context)
        store.save(StrengthUserStoreV038.Choice("retained-exercise", true, false))
        store.acknowledge("record-1")
        store.exclude(
            ExerciseExclusionRepository.Exclusion(
                "retained-exercise",
                ExerciseExclusionRepository.Reason.UNCOMFORTABLE,
                at,
            )
        )
        val db = ProfileDatabase.get(context).writableDatabase
        val before = StrengthUserStoreV038.exportData(db)
        StrengthUserStoreV038.validate(before)
        val snapshot =
            StrengthChoicesArchiveJson.decode(
                Json.parseToJsonElement(before.toString()) as JsonObject
            )
        assertEquals(
            StrengthChoicesArchiveJson.element(snapshot),
            StrengthChoicesArchiveJson.element(
                org.racedaydreams.storage
                    .SqliteStrengthChoices(AndroidSqlTestConnection(db))
                    .archiveSnapshot()
            ),
        )
        assertEquals("retained-exercise", snapshot.choices.single().exerciseId)
        assertEquals(store.exclusions(), snapshot.exclusions)
        assertEquals(store.acknowledged(), snapshot.acknowledged.toSet())
        assertEquals(
            Json.parseToJsonElement(before.toString()),
            StrengthChoicesArchiveJson.element(snapshot),
        )
        StrengthUserStoreV038.validate(
            JSONObject(StrengthChoicesArchiveJson.element(snapshot).toString())
        )
        val legacy =
            JSONObject(before.toString()).put("version", 1).apply {
                remove("exclusions")
                put("legacyExtra", "preserved")
            }
        StrengthUserStoreV038.validate(legacy)
        assertEquals(
            Json.parseToJsonElement(legacy.toString()),
            StrengthChoicesArchiveJson.element(
                StrengthChoicesArchiveJson.decode(
                    Json.parseToJsonElement(legacy.toString()) as JsonObject
                )
            ),
        )
        val badExclusions = JSONObject(before.toString())
        badExclusions
            .getJSONObject("exclusions")
            .getJSONArray("entries")
            .getJSONObject(0)
            .put("reason", "INJURED")
        for (bad in
            listOf(
                JSONObject(before.toString()).put("version", 3),
                JSONObject(before.toString()).put("extra", true),
                badExclusions,
                JSONObject(before.toString()).apply {
                    getJSONArray("choices").getJSONObject(0).put("favourite", "true")
                },
            )) {
            assertTrue(runCatching { StrengthUserStoreV038.validate(bad) }.isFailure)
            assertTrue(
                runCatching {
                        StrengthChoicesArchiveJson.decode(
                            Json.parseToJsonElement(bad.toString()) as JsonObject
                        )
                    }
                    .isFailure
            )
        }
        assertEquals(before.toString(), StrengthUserStoreV038.exportData(db).toString())
        store.restoreExercise("retained-exercise")
        assertTrue(store.exclusions().isEmpty())
        assertEquals("retained-exercise", store.choices().single().exerciseId())
        assertEquals(setOf("record-1"), store.acknowledged())
        assertApplicationCaptureMatchesOriginal(repository.exportUserData())
    }

    @Test
    fun sharedSupportArchiveMatchesOriginalSavedRunningEvidenceWithoutSideEffects() {
        val db = ProfileDatabase.get(context).writableDatabase
        val route = DreamRoutes.routes().first().id()
        SupportStoreV038.put(
            db,
            "dream",
            "actual",
            JSONObject()
                .put("version", 1)
                .put("route", route)
                .put("start", 0)
                .put("distance", 5000)
                .put("assignedAt", at.toString()),
        )
        SupportStoreV038.put(
            db,
            "routine",
            "routine",
            JSONObject()
                .put("version", 1)
                .put("routine", RunningRoutines.all().first().id())
                .put("at", at.toString())
                .put("related", "actual"),
        )
        for (mode in listOf("workout", "race", "quick", "custom", "repeat")) {
            val payload =
                JSONObject()
                    .put("version", 1)
                    .put("mode", mode)
                    .put("planVersion", "historic-v1")
                    .put("workoutId", "run")
                    .put(
                        "steps",
                        JSONArray()
                            .put(
                                JSONObject()
                                    .put("label", "Run")
                                    .put("kind", "RUN")
                                    .put("metres", "1000.5")
                                    .put("millis", "300000.9")
                            ),
                    )
                    .put(
                        "events",
                        JSONArray()
                            .put(
                                JSONObject()
                                    .put("step", 1)
                                    .put("active", "1000.9")
                                    .put("metres", "10.5")
                                    .put("type", "WORKOUT_FINISHED_EARLY")
                            ),
                    )
                    .put("interrupted", true)
                    .put("unrecognisedLegacyField", "retained")
            SupportStoreV038.put(db, "execution", mode, payload)
        }
        val planned =
            org.racedaydreams.domain.PlannedWorkout(
                "run",
                LocalDate.of(2026, 11, 16),
                org.racedaydreams.domain.WorkoutCategory.EASY_RUN,
                5.0,
                Duration.ofMinutes(30),
                emptyList(),
                "Retained prescription",
            )
        val retained =
            SupportStoreV038(context)
                .get("execution", "workout")!!
                .put("workout", FeatureJson.planned(planned))
        SupportStoreV038.put(db, "execution", "workout", retained)
        val before = SupportStoreV038.exportData(db)
        SupportStoreV038.validate(before)
        val snapshot =
            SupportArchiveJson.decode(Json.parseToJsonElement(before.toString()) as JsonObject)
        assertEquals(7, snapshot.records.size)
        assertEquals(
            Json.parseToJsonElement(before.toString()),
            SupportArchiveJson.element(snapshot),
        )
        SupportStoreV038.validate(JSONObject(SupportArchiveJson.element(snapshot).toString()))
        assertEquals(
            SupportArchiveJson.element(snapshot),
            SupportArchiveJson.element(
                SqliteRunningSupportArchives(AndroidSqlTestConnection(db)).snapshot().support
            ),
        )
        for (record in snapshot.records.filter { it.kind == SupportArchiveJson.Kind.EXECUTION }) {
            val originalSteps = SupportStoreV038.steps(JSONObject(record.payload.toString()))
            assertEquals(
                originalSteps,
                (record.evidence as SupportArchiveJson.Evidence.Execution).steps,
            )
        }
        val bad = JSONObject(before.toString())
        bad.getJSONArray("rows")
            .put(
                JSONObject()
                    .put("kind", "execution")
                    .put("id", "corrupt")
                    .put(
                        "payload",
                        JSONObject()
                            .put("version", 1)
                            .put("mode", "quick")
                            .put(
                                "steps",
                                JSONArray().put(JSONObject().put("label", "Run").put("kind", "RUN")),
                            )
                            .put(
                                "events",
                                JSONArray()
                                    .put(
                                        JSONObject()
                                            .put("step", 0)
                                            .put("active", -1)
                                            .put("metres", 0)
                                            .put("type", "STEP_STARTED")
                                    ),
                            ),
                    )
            )
        assertTrue(runCatching { SupportStoreV038.validate(bad) }.isFailure)
        assertTrue(
            runCatching {
                    SupportArchiveJson.decode(Json.parseToJsonElement(bad.toString()) as JsonObject)
                }
                .isFailure
        )
        assertEquals(before.toString(), SupportStoreV038.exportData(db).toString())
        assertTrue(CoachingStoreV038(context).versions().isEmpty())
    }

    @Test
    fun sharedRelease08ArchiveMatchesOriginalCustomDefinitionsAndPreferences() {
        val db = ProfileDatabase.get(context).writableDatabase
        val city = DreamRoutes.routes().first().id()
        val rows =
            listOf(
                Triple(
                    "custom",
                    "custom",
                    """{"version":1,"id":"custom","title":"My run","groups":[{"repeats":"2.9","steps":[{"label":"Run","kind":"RUN","metres":"500.5"}]}],"extra":"preserved"}""",
                ),
                Triple(
                    "origin",
                    "run",
                    """{"version":1,"mode":"free","at":"$at","dreamRoute":null}""",
                ),
                Triple(
                    "association",
                    "actual",
                    """{"version":1,"activity":"actual","planVersion":"v1","workout":"run","at":"$at"}""",
                ),
                Triple("checklist", "item", """{"version":1,"label":"Shoes","checked":"TRUE"}"""),
                Triple(
                    "config",
                    "dream",
                    """{"version":1,"type":"dream","enabled":"FALSE","cities":["$city"]}""",
                ),
                Triple(
                    "config",
                    "schedule",
                    """{"version":1,"type":"schedule","maximumMinutes":"45.9","distribution":"BALANCED","unavailable":["2026-11-17","2026-11-17"]}""",
                ),
                Triple(
                    "config",
                    "shoe-feedback",
                    """{"version":1,"type":"shoe_feedback","activities":["actual"]}""",
                ),
                Triple("config", "start", """{"version":1,"type":"start","path":"hybrid"}"""),
            )
        for ((kind, id, payload) in rows) Release08StoreV038.put(db, kind, id, JSONObject(payload))
        val before = Release08StoreV038.exportData(db)
        Release08StoreV038.validate(before)
        val snapshot =
            Release08ArchiveJson.decode(Json.parseToJsonElement(before.toString()) as JsonObject)
        assertEquals(8, snapshot.records.size)
        assertEquals(
            Json.parseToJsonElement(before.toString()),
            Release08ArchiveJson.element(snapshot),
        )
        Release08StoreV038.validate(JSONObject(Release08ArchiveJson.element(snapshot).toString()))
        assertEquals(
            Release08ArchiveJson.element(snapshot),
            Release08ArchiveJson.element(
                SqliteRunningSupportArchives(AndroidSqlTestConnection(db)).snapshot().release08
            ),
        )
        val custom = snapshot.records.single { it.kind == Release08ArchiveJson.Kind.CUSTOM }
        assertEquals(
            Release08StoreV038.decode(JSONObject(custom.payload.toString())),
            custom.custom,
        )
        for (bad in
            listOf(
                JSONObject(before.toString()).put("version", 2),
                JSONObject()
                    .put("version", 1)
                    .put(
                        "rows",
                        JSONArray()
                            .put(
                                JSONObject()
                                    .put("kind", "custom")
                                    .put("id", "different")
                                    .put("payload", JSONObject(rows.first().third))
                            ),
                    ),
                JSONObject()
                    .put("version", 1)
                    .put(
                        "rows",
                        JSONArray()
                            .put(
                                JSONObject()
                                    .put("kind", "config")
                                    .put("id", "dream")
                                    .put("payload", JSONObject(rows.last().third))
                            ),
                    ),
            )) {
            assertTrue(runCatching { Release08StoreV038.validate(bad) }.isFailure)
            assertTrue(
                runCatching {
                        Release08ArchiveJson.decode(
                            Json.parseToJsonElement(bad.toString()) as JsonObject
                        )
                    }
                    .isFailure
            )
        }
        assertEquals(before.toString(), Release08StoreV038.exportData(db).toString())
        assertEquals(2, Release08StoreV038(context).workouts().single().flattened().size)
    }

    @Test
    fun developmentArchiveMatchesOriginalKindsAndManualWeightExportFilter() {
        val store = DevelopmentStoreV038(context)
        store.saveWeight(
            BodyWeight(
                "manual",
                87.25,
                at,
                ZoneOffset.ofHoursMinutesSeconds(5, 30, 15),
                "manual",
                "source",
                null,
            )
        )
        store.saveWeight(
            BodyWeight(
                "imported",
                88.0,
                at,
                ZoneOffset.UTC,
                "health-connect",
                "imported-source",
                "provider",
            )
        )
        val exercise =
            StrengthExercise(
                "history",
                "Retained lift",
                StrengthExercise.Region.UPPER,
                StrengthExercise.Mode.WEIGHTED,
                true,
            )
        store.saveHistorical(
            HistoricalStrengthRecord(
                "history",
                exercise,
                82.25,
                6,
                null,
                HistoricalStrengthRecord.DatePrecision.UNKNOWN,
                "Entered history",
            )
        )
        val db = ProfileDatabase.get(context).writableDatabase
        val examples =
            mapOf(
                "INTERRUPTION" to
                    """{"id":"INTERRUPTION","from":"2026-10-01","returned":"2026-10-20","reason":"Time away"}""",
                "SESSION_DECISION" to
                    """{"id":"SESSION_DECISION","workoutId":"run","versionId":"v1","originalDate":"2026-11-16","movedTo":null,"kind":"SKIPPED","at":"$at"}""",
                "STRENGTH_LINK" to
                    """{"id":"STRENGTH_LINK","plannedDate":"2026-11-16","gymVersion":null,"gymSession":null}""",
                "REVIEW_DECISION" to
                    """{"id":"REVIEW_DECISION","base":"v1","choice":"keep","result":"v1"}""",
                "WEEKLY_REVIEW" to
                    """{"id":"WEEKLY_REVIEW","base":"v1","week":"2026-11-16","planned":3,"completed":4,"km":12.5,"observations":["retained"],"channels":["legacy"],"choices":[{"replacements":[]}],"extra":"preserved"}""",
            )
        for ((kind, payload) in examples) db.execSQL(
            "INSERT INTO coach_evidence(kind,id,payload) VALUES(?,?,?)",
            arrayOf(kind, kind, payload),
        )
        val before = DevelopmentStoreV038.exportData(db)
        DevelopmentStoreV038.validate(before)
        val snapshot =
            DevelopmentArchiveJson.decode(Json.parseToJsonElement(before.toString()) as JsonObject)
        assertEquals(7, snapshot.records.size)
        val captured =
            org.racedaydreams.storage
                .SqliteDevelopmentArchive(AndroidSqlTestConnection(db))
                .snapshot()
        assertEquals(
            Json.parseToJsonElement(before.toString()),
            DevelopmentArchiveJson.element(captured),
        )
        assertEquals(
            Json.parseToJsonElement(before.toString()),
            DevelopmentArchiveJson.element(snapshot),
        )
        val incoming = JSONObject(before.toString())
        db.rawQuery(
                "SELECT payload FROM coach_evidence WHERE kind='WEIGHT' AND id='imported'",
                null,
            )
            .use {
                assertTrue(it.moveToFirst())
                incoming
                    .getJSONArray("records")
                    .put(
                        JSONObject()
                            .put("kind", "WEIGHT")
                            .put("id", "imported")
                            .put("payload", JSONObject(it.getString(0)))
                    )
            }
        DevelopmentStoreV038.validate(incoming)
        val oldSnapshot =
            DevelopmentArchiveJson.decode(
                Json.parseToJsonElement(incoming.toString()) as JsonObject
            )
        assertEquals(8, oldSnapshot.records.size)
        assertEquals(
            Json.parseToJsonElement(before.toString()),
            DevelopmentArchiveJson.userOwnedElement(oldSnapshot),
        )
        DevelopmentStoreV038.validate(
            JSONObject(DevelopmentArchiveJson.element(oldSnapshot).toString())
        )
        assertEquals(2, store.weights().size)
        assertEquals(before.toString(), DevelopmentStoreV038.exportData(db).toString())
        for (i in 0 until 513) {
            val id = "cache-page-$i"
            store.saveWeight(
                BodyWeight(id, 88.0, at, ZoneOffset.UTC, "health-connect", id, "provider")
            )
        }
        val paged =
            org.racedaydreams.storage
                .SqliteDevelopmentArchive(AndroidSqlTestConnection(db))
                .snapshot()
        assertEquals(
            Json.parseToJsonElement(before.toString()),
            DevelopmentArchiveJson.element(paged),
        )
        assertEquals(515, store.weights().size)
        assertEquals(before.toString(), DevelopmentStoreV038.exportData(db).toString())
    }

    @Test
    fun malformedDevelopmentEvidenceFailsBothValidatorsWithoutChangingStoredHistory() {
        val store = DevelopmentStoreV038(context)
        store.saveWeight(BodyWeight("manual", 87.25, at, ZoneOffset.UTC, "manual", "source", null))
        val db = ProfileDatabase.get(context).writableDatabase
        val before = DevelopmentStoreV038.exportData(db)
        val record = before.getJSONArray("records").getJSONObject(0)
        val malformed =
            listOf(
                JSONObject(before.toString()).put("version", 2),
                JSONObject(before.toString()).put("records", JSONArray().put(record).put(record)),
                JSONObject(before.toString())
                    .put(
                        "records",
                        JSONArray().put(JSONObject(record.toString()).put("id", "another")),
                    ),
                JSONObject(before.toString())
                    .put(
                        "records",
                        JSONArray().put(JSONObject(record.toString()).put("kind", "UNKNOWN")),
                    ),
                JSONObject(before.toString())
                    .put(
                        "records",
                        JSONArray()
                            .put(
                                JSONObject(record.toString())
                                    .put(
                                        "payload",
                                        JSONObject(record.getJSONObject("payload").toString())
                                            .put("kg", 0),
                                    )
                            ),
                    ),
            )
        for (bad in malformed) {
            assertTrue(runCatching { DevelopmentStoreV038.validate(bad) }.isFailure)
            assertTrue(
                runCatching {
                        DevelopmentArchiveJson.decode(
                            Json.parseToJsonElement(bad.toString()) as JsonObject
                        )
                    }
                    .isFailure
            )
        }
        assertEquals(before.toString(), DevelopmentStoreV038.exportData(db).toString())
    }

    @Test
    fun sharedCoreGuardsMatchOriginalWholeDataActivityResultAndAnnotationRules() {
        val actual =
            ActivityRecord(
                "actual",
                SourceIdentity("rdd", "run", null),
                at,
                at.plusSeconds(600),
                ZoneOffset.UTC,
                null,
                3000.0,
                Duration.ofSeconds(600),
                null,
                null,
                null,
                null,
                6.0,
                "Retained actual",
                emptyList(),
                emptyList(),
                null,
                null,
            )
        SqliteActivityRepositoryV038(context).upsertManualActivity(actual)
        val result =
            RecordedResult(
                "race",
                PerformanceDistance.FIVE_K,
                Duration.ofMinutes(25),
                LocalDate.of(2026, 11, 16),
                "Race",
                ResultSource.OFFICIAL_CHIP,
                null,
                "Recorded",
            )
        SqliteResultRepositoryV038(context).saveResult(result)
        val before = repository.exportUserData()
        val snapshot =
            CoreBackupDataJson.decode(Json.parseToJsonElement(before.toString()) as JsonObject)
        assertEquals(listOf(actual), snapshot.activities)
        assertEquals(listOf(result), snapshot.results)
        assertCoreCaptureMatchesOriginal(before)
        repository.validateSnapshot(before)
        val duplicated =
            JSONObject(before.toString())
                .put(
                    "activities",
                    JSONArray()
                        .put(before.getJSONArray("activities").getJSONObject(0))
                        .put(before.getJSONArray("activities").getJSONObject(0)),
                )
        val external = JSONObject(before.toString())
        external
            .getJSONArray("activities")
            .getJSONObject(0)
            .getJSONObject("source")
            .put("provider", "health-connect")
        val missingNotes =
            JSONObject(before.toString())
                .put(
                    "annotations",
                    JSONArray()
                        .put(
                            JSONObject()
                                .put("provider", "rdd")
                                .put("recordId", "run")
                                .put("rpe", 7.5)
                                .put("shoeId", JSONObject.NULL)
                        ),
                )
        for (bad in
            listOf(
                duplicated,
                external,
                missingNotes,
                JSONObject(before.toString()).put("settings", JSONObject().put("invalid", 42)),
            )) {
            assertTrue(runCatching { repository.validateSnapshot(bad) }.isFailure)
            assertTrue(
                runCatching {
                        CoreBackupDataJson.decode(
                            Json.parseToJsonElement(bad.toString()) as JsonObject
                        )
                    }
                    .isFailure
            )
        }
        assertEquals(before.toString(), repository.exportUserData().toString())
    }

    private val introduced =
        mapOf(
            "coaching" to 2,
            "development" to 3,
            "strengthState" to 4,
            "gymProgramming" to 4,
            "support" to 6,
            "release08" to 7,
            "strengthEngine" to 8,
            "strengthProgramming" to 9,
            "gymTools" to 10,
            "achievements" to 11,
            "bodyMeasurements" to 12,
            "detailRetention" to 13,
            "climbing" to 14,
            "season" to 15,
            "strengthGoals" to 16,
            "structureTemplates" to 17,
            "trainingPlaces" to 20,
            "exerciseNames" to 20,
            "importedWorkouts" to 21,
            "dreamJourneys" to 22,
        )

    @Before
    fun prepare() {
        TestDatabase.reset(context)
        repository = SqliteBackupRepositoryV038(context)
        original = BackupManagerV038(context, repository, Clock.fixed(at, ZoneOffset.UTC))
    }

    @After
    fun cleanup() {
        TestDatabase.reset(context)
    }

    private fun checked(bytes: ByteArray) =
        BackupEnvelopeJson.inspect(bytes) {
            repository.validateSnapshot(JSONObject(it.toString()))
            org.racedaydreams.storage.UserBackupDataJson.decode(it)
            it
        }

    private fun envelope(data: JSONObject, version: Int) =
        JSONObject()
            .put("format", BackupManagerV038.FORMAT)
            .put("version", version)
            .put("createdAt", at.toString())
            .put("data", data)
            .toString()
            .toByteArray(Charsets.UTF_8)

    @Test
    fun originalOldCurrentAndSharedExportsPassTheSameCompleteSnapshotValidator() {
        val source = repository.exportUserData()
        assertCoreCaptureMatchesOriginal(source)
        for (version in 1..22) {
            val data = JSONObject(source.toString())
            for ((section, minimum) in introduced) if (version < minimum) data.remove(section)
            val bytes = envelope(data, version)
            val old = original.inspect(ByteArrayInputStream(bytes))
            val shared = checked(bytes)
            assertEquals(old.getInt("version"), shared.version)
            assertEquals(at, shared.createdAt)
            assertEquals(
                Json.parseToJsonElement(old.getJSONObject("data").toString()),
                shared.snapshot,
            )
        }
        val output = ByteArrayOutputStream()
        original.exportTo(output)
        val shared = checked(output.toByteArray())
        val encoded =
            BackupEnvelopeJson.encode({ shared.snapshot }, at) {
                repository.validateSnapshot(JSONObject(it.toString()))
            }
        val old = original.inspect(ByteArrayInputStream(encoded))
        assertEquals(shared.snapshot, Json.parseToJsonElement(old.getJSONObject("data").toString()))
        assertEquals(
            shared,
            checked(byteArrayOf(0xef.toByte(), 0xbb.toByte(), 0xbf.toByte()) + encoded),
        )
        original.inspect(
            ByteArrayInputStream(byteArrayOf(0xef.toByte(), 0xbb.toByte(), 0xbf.toByte()) + encoded)
        )
    }

    @Test
    fun climbingSectionIsIdenticalOnAndroidAndSharedAndRestoresOriginalGrades() {
        val connection = AndroidSqlTestConnection(ProfileDatabase.get(context).writableDatabase)
        val climbs = org.racedaydreams.storage.SqliteClimbing(connection)
        val utc = org.racedaydreams.domain.time.Offsets.ofTotalSeconds(0)
        climbs.gradeSystem(org.racedaydreams.domain.climbing.GradeSystem.FONTAINEBLEAU)
        val session =
            org.racedaydreams.domain.climbing.ClimbingSession(
                "climb",
                at,
                utc,
                3600,
                "Local wall",
                "",
                listOf(
                    org.racedaydreams.domain.climbing.ClimbingProblem(
                        "p",
                        org.racedaydreams.domain.climbing.ClimbingGrade(
                            org.racedaydreams.domain.climbing.GradeSystem.FONTAINEBLEAU,
                            "7A",
                        ),
                        3,
                        org.racedaydreams.domain.climbing.ClimbOutcome.SEND,
                    )
                ),
            )
        climbs.saveNew(session)
        val source = repository.exportUserData()
        assertApplicationCaptureMatchesOriginal(source)
        // An unsaved session blocks replacement on Android exactly as on the shared path.
        climbs.saveDraft(
            org.racedaydreams.domain.climbing.ClimbingDraft(
                "live",
                at,
                utc,
                null,
                "",
                "",
                emptyList(),
            )
        )
        assertTrue(runCatching { repository.restoreUserData(source, false) }.isFailure)
        climbs.clearDraft()
        climbs.delete("climb")
        climbs.gradeSystem(org.racedaydreams.domain.climbing.GradeSystem.V_SCALE)
        repository.restoreUserData(source, false)
        assertEquals(listOf(session), climbs.sessions())
        assertEquals(
            org.racedaydreams.domain.climbing.GradeSystem.FONTAINEBLEAU,
            climbs.gradeSystem(),
        )
    }

    @Test
    fun fullRowValidatorAndEnvelopeFailuresNeverReplaceExistingData() {
        val before = repository.exportUserData().toString()
        val badRows = JSONObject(before).put("settings", JSONObject().put("invalid", 42))
        val bad =
            listOf(
                envelope(JSONObject(before), 23),
                envelope(badRows, 22),
                envelope(JSONObject(before).apply { remove("detailRetention") }, 22),
                envelope(JSONObject(before).apply { remove("climbing") }, 22),
                envelope(JSONObject(before).apply { remove("season") }, 22),
                envelope(JSONObject(before).apply { remove("strengthGoals") }, 22),
                envelope(JSONObject(before).apply { remove("structureTemplates") }, 22),
                envelope(JSONObject(before).apply { remove("trainingPlaces") }, 22),
                envelope(JSONObject(before).apply { remove("exerciseNames") }, 22),
                envelope(JSONObject(before).apply { remove("importedWorkouts") }, 22),
                envelope(JSONObject(before).apply { remove("dreamJourneys") }, 22),
            )
        for (bytes in bad) {
            assertTrue(runCatching { original.inspect(ByteArrayInputStream(bytes)) }.isFailure)
            assertTrue(runCatching { checked(bytes) }.isFailure)
            assertEquals(before, repository.exportUserData().toString())
        }
        var accepted = false
        val rows = Json.parseToJsonElement(badRows.toString()) as JsonObject
        assertTrue(
            runCatching {
                    BackupEnvelopeJson.encode({ rows }, at) {
                        repository.validateSnapshot(JSONObject(it.toString()))
                        accepted = true
                    }
                }
                .isFailure
        )
        assertFalse(accepted)
        assertEquals(before, repository.exportUserData().toString())
    }
}
