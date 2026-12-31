package org.racedaydreams.storage

import kotlinx.serialization.json.*
import org.racedaydreams.domain.execution.WorkoutExecutionEngine.Step
import org.racedaydreams.domain.polish.CustomWorkout
import org.racedaydreams.domain.support.DreamRoutes
import org.racedaydreams.domain.support.RunningRoutines
import org.racedaydreams.domain.time.Instant

/** Original running-support records over the existing database. No independent restore owner. */
class SqliteRunningSupportArchives(
    private val database: SqlDatabase,
    /** Until the runner chooses, Android offers Dream Routes and iPhone waits to be asked. */
    private val dreamRoutesByDefault: Boolean = false,
) {
    data class SchedulePreferences(
        val maximumMinutes: Int,
        val distribution: String,
        val unavailable: Set<org.racedaydreams.domain.time.LocalDate>,
    )

    /** Read only the original schedule; unrelated dense route payloads are not hydrated. */
    fun schedule(): SchedulePreferences? =
        configuration("schedule")?.let { payload ->
            SchedulePreferences(
                SupportPayloadJson.integer(payload, "maximumMinutes"),
                SupportPayloadJson.text(payload, "distribution"),
                org.racedaydreams.domain.coaching.Immutable.copySet(
                    payload
                        .getValue("unavailable")
                        .jsonArray
                        .map { StoredDate.parse((it as? JsonPrimitive)?.content ?: it.toString()) }
                        .toSet()
                ),
            )
        }

    fun saveSchedule(preferences: SchedulePreferences) =
        saveOriginal(
            "config",
            "schedule",
            buildJsonObject {
                put("version", 1)
                put("type", "schedule")
                put("maximumMinutes", preferences.maximumMinutes)
                put("distribution", preferences.distribution)
                put(
                    "unavailable",
                    JsonArray(
                        preferences.unavailable
                            .sortedBy { it.toEpochDay() }
                            .map { JsonPrimitive(it.toString()) }
                    ),
                )
            },
        )

    /** Read only the original shoe-feedback preference; never hydrate unrelated route payloads. */
    fun shoeDiscomfort(): Set<String> =
        configuration("shoe-feedback")?.let { payload ->
            org.racedaydreams.domain.coaching.Immutable.copySet(
                payload
                    .getValue("activities")
                    .jsonArray
                    .map { (it as? JsonPrimitive)?.content ?: it.toString() }
                    .toSet()
            )
        } ?: emptySet()

    /** The existing preference, not a new data bucket or an inferred cause of discomfort. */
    fun saveShoeDiscomfort(activities: Set<String>) =
        saveOriginal(
            "config",
            "shoe-feedback",
            buildJsonObject {
                put("version", 1)
                put("type", "shoe_feedback")
                put("activities", JsonArray(activities.sorted().map(::JsonPrimitive)))
            },
        )

    /** Explicit link receipt; the calling coaching transaction also saves response and feedback. */
    fun saveRunAssociation(
        activity: String,
        planVersion: String,
        workout: String,
        at: org.racedaydreams.domain.time.Instant,
    ) =
        saveOriginal(
            "association",
            activity,
            buildJsonObject {
                put("version", 1)
                put("activity", activity)
                put("planVersion", planVersion)
                put("workout", workout)
                put("at", at.toString())
            },
        )

    data class DreamPreferences(
        val enabled: Boolean,
        val cities: Set<String>,
        /** 0.44: runs are shown from the start line unless the athlete chooses otherwise. */
        val begin: DreamRoutes.Begin = DreamRoutes.Begin.START,
    )

    fun dreamPreferences(): DreamPreferences =
        configuration("dream")?.let {
            DreamPreferences(
                it.getValue("enabled").jsonPrimitive.boolean,
                it.getValue("cities").jsonArray.map { city -> city.jsonPrimitive.content }.toSet(),
                it["begin"]?.jsonPrimitive?.content?.let(DreamRoutes.Begin::valueOf)
                    ?: DreamRoutes.Begin.START,
            )
        } ?: DreamPreferences(dreamRoutesByDefault, DreamRoutes.routes().map { it.id() }.toSet())

    fun saveDreamPreferences(preferences: DreamPreferences) =
        saveOriginal(
            "config",
            "dream",
            buildJsonObject {
                put("version", 1)
                put("type", "dream")
                put("enabled", preferences.enabled)
                put("cities", JsonArray(preferences.cities.sorted().map(::JsonPrimitive)))
                if (preferences.begin != DreamRoutes.Begin.START)
                    put("begin", preferences.begin.name)
            },
        )

    /** Read the existing user-saved workout definitions in stable, bounded pages. */
    fun favouriteRuns(offset: Int = 0, limit: Int = 20): List<CustomWorkout> {
        require(offset >= 0 && limit in 1..100)
        val rows =
            database.query(
                "SELECT id,payload FROM release08 WHERE kind='custom' ORDER BY id LIMIT ? OFFSET ?",
                listOf(SqlValue.Integer(limit.toLong()), SqlValue.Integer(offset.toLong())),
            )
        val archive =
            Release08ArchiveJson.decode(
                buildJsonObject {
                    put("version", 1)
                    put(
                        "rows",
                        buildJsonArray {
                            rows.forEach { row ->
                                add(
                                    buildJsonObject {
                                        put("kind", "custom")
                                        put("id", row[0].sqlText())
                                        put("payload", StoredJson.objectValue(row[1].sqlText()))
                                    }
                                )
                            }
                        },
                    )
                }
            )
        return archive.records.map { checkNotNull(it.custom) }
    }

    fun saveFavouriteRun(workout: CustomWorkout) =
        saveOriginal(
            "custom",
            workout.id(),
            buildJsonObject {
                put("version", 1)
                put("id", workout.id())
                put("title", workout.title())
                put("groups", SupportArchiveJson.groups(workout.groups()))
            },
        )

    fun removeFavouriteRun(id: String) {
        database.execute(
            "DELETE FROM release08 WHERE kind='custom' AND id=?",
            listOf(SqlValue.Text(sqlRequired(id, "workout ID"))),
        )
    }

    /** Same retained execution source as Android's Repeat previous workout screen. */
    fun previousStructuredRuns(limit: Int = 10): List<CustomWorkout> {
        require(limit in 1..50)
        return database
            .query(
                "SELECT id,payload FROM coach_support WHERE kind='execution' ORDER BY rowid DESC LIMIT 50"
            )
            .mapNotNull { row ->
                val payload = StoredJson.objectValue(row[1].sqlText())
                if (
                    payload["activityId"]?.jsonPrimitive?.contentOrNull.isNullOrBlank() ||
                        payload["mode"]?.jsonPrimitive?.contentOrNull == "race"
                )
                    return@mapNotNull null
                CustomWorkout(
                    row[0].sqlText(),
                    payload["title"]?.jsonPrimitive?.contentOrNull ?: "Previous structured run",
                    listOf(CustomWorkout.Group(1, SupportPayloadJson.steps(payload))),
                )
            }
            .take(limit)
    }

    /** A structured run's preserved prescription and what the recorder observed of it. */
    data class StructuredRun(
        val mode: String,
        val interrupted: Boolean,
        val steps: List<Step>,
        val events: List<Event>,
        val goalMetres: Double?,
        val raceName: String?,
        val targetSeconds: Long?,
        val predictionLow: Long?,
        val predictionHigh: Long?,
    ) {
        data class Event(
            val type: String,
            val step: Int,
            val activeMillis: Long,
            val metres: Double,
        )
    }

    /** [recordId] is the run's own record. Null when it was not a structured run. */
    fun structuredRun(recordId: String): StructuredRun? =
        database
            .query(
                "SELECT payload FROM coach_support WHERE kind='execution' AND id=?",
                listOf(SqlValue.Text(recordId)),
            )
            .singleOrNull()
            ?.single()
            ?.sqlText()
            // An unreadable plan must not take the recorded run off the screen with it.
            ?.let { runCatching { structuredRun(StoredJson.objectValue(it)) }.getOrNull() }

    private fun structuredRun(payload: JsonObject): StructuredRun {
        fun present(key: String) = payload[key] != null && payload[key] != JsonNull
        fun long(key: String) = if (present(key)) SupportPayloadJson.long(payload, key) else null
        return StructuredRun(
            SupportPayloadJson.text(payload, "mode"),
            present("interrupted") && SupportPayloadJson.bool(payload, "interrupted"),
            SupportPayloadJson.steps(payload),
            if (!present("events")) emptyList()
            else
                SupportPayloadJson.array(payload, "events", 2000).map {
                    val event = it.jsonObject
                    StructuredRun.Event(
                        SupportPayloadJson.text(event, "type"),
                        SupportPayloadJson.integer(event, "step"),
                        SupportPayloadJson.long(event, "active"),
                        SupportPayloadJson.number(event, "metres"),
                    )
                },
            if (present("goalMetres")) SupportPayloadJson.number(payload, "goalMetres") else null,
            if (present("raceName")) SupportPayloadJson.text(payload, "raceName") else null,
            long("targetSeconds"),
            long("predictionLow"),
            long("predictionHigh"),
        )
    }

    fun recordingMode(recordId: String): String? =
        origin(recordId)
            ?.let { it["mode"]?.jsonPrimitive?.content }
            ?.takeIf { it in setOf("free", "quick", "custom", "repeat", "workout", "race") }

    private fun origin(recordId: String): JsonObject? =
        database
            .query(
                "SELECT payload FROM release08 WHERE kind='origin' AND id=?",
                listOf(SqlValue.Text(recordId)),
            )
            .singleOrNull()
            ?.let { StoredJson.objectValue(it.single().sqlText()) }

    fun recordingOrigin(mode: String, at: Instant): String {
        require(mode in setOf("free", "quick", "custom", "repeat", "workout", "race"))
        val preferences = dreamPreferences()
        // A run that goes to a journey is shown on that course, not on a second one.
        val route =
            if (preferences.enabled && SqliteDreamJourneys(database) { at }.receiving() == null) {
                DreamRoutes.routes()
                    .filter { it.id() in preferences.cities }
                    .randomOrNull()
                    ?.let(DreamRoutes::currentGeometry)
            } else null
        return buildJsonObject {
                put("version", 1)
                put("mode", mode)
                put("at", at.toString())
                route?.let { put("dreamRoute", it.id()) }
            }
            .toString()
    }

    fun dreamAssignment(
        activityId: String
    ): org.racedaydreams.domain.support.DreamRoutes.Assignment? {
        val payload =
            database
                .query(
                    "SELECT payload FROM coach_support WHERE kind='dream' AND id=?",
                    listOf(SqlValue.Text(sqlRequired(activityId, "activity ID"))),
                )
                .singleOrNull()
                ?.single()
                ?.sqlText() ?: return null
        val archive =
            SupportArchiveJson.decode(
                buildJsonObject {
                    put("version", 1)
                    put(
                        "rows",
                        buildJsonArray {
                            add(
                                buildJsonObject {
                                    put("kind", "dream")
                                    put("id", activityId)
                                    put("payload", StoredJson.objectValue(payload))
                                }
                            )
                        },
                    )
                }
            )
        return (archive.records.single().evidence as SupportArchiveJson.Evidence.Dream).assignment
    }

    /**
     * The assignment an activity keeps for good, or a first one when the runner's choices allow it.
     * A run recorded without a Dream Route never gains one later.
     */
    fun dreamAssignment(
        activityId: String,
        metres: Double,
        at: Instant,
        assign: (Double, Set<String>, DreamRoutes.Begin) -> DreamRoutes.Assignment,
    ): DreamRoutes.Assignment? =
        database.transaction {
            dreamAssignment(activityId)?.let {
                return@transaction it
            }
            if (activityId.startsWith("rdd:")) {
                val origin = origin(activityId.removePrefix("rdd:"))
                if (origin != null && "dreamRoute" !in origin) return@transaction null
            }
            val choices = dreamPreferences()
            if (!choices.enabled || choices.cities.isEmpty()) return@transaction null
            // A run that already moves a journey is shown there, not on a second course as well.
            val journeys = SqliteDreamJourneys(database) { at }.progress()
            if (journeys.any { j -> j.shares.any { activityId in it.run.ids } })
                return@transaction null
            assign(metres, choices.cities, choices.begin).also {
                saveSupport(
                    "dream",
                    activityId,
                    buildJsonObject {
                        put("version", 1)
                        put("route", it.routeId())
                        put("start", it.startMetres())
                        put("distance", it.coveredMetres())
                        put("assignedAt", at.toString())
                    },
                )
            }
        }

    /** How often a warm-up or mobility routine was completed since [from]. */
    fun routineCount(
        from: Instant,
        routine: String? = null,
        related: String? = null,
        mobilityOnly: Boolean = false,
    ): Int =
        database
            .query("SELECT payload FROM coach_support WHERE kind='routine'")
            .map { StoredJson.objectValue(it.single().sqlText()) }
            .count {
                val done = SupportPayloadJson.text(it, "routine")
                (!mobilityOnly || RunningRoutines.isMobility(done)) &&
                    !StoredInstant.parse(SupportPayloadJson.text(it, "at")).isBefore(from) &&
                    (routine == null || done == routine) &&
                    (related == null || it["related"]?.jsonPrimitive?.contentOrNull == related)
            }

    /** Race-week checklist: one saved answer for each item. */
    fun completeRoutine(
        id: String,
        routine: String,
        at: org.racedaydreams.domain.time.Instant,
        related: String? = null,
    ) =
        saveSupport(
            "routine",
            id,
            buildJsonObject {
                put("version", 1)
                put("routine", routine)
                put("at", at.toString())
                related?.let { put("related", it) }
            },
        )

    /** A new support record, checked by the archive's own reader before it is written. */
    private fun saveSupport(kind: String, id: String, payload: JsonObject) {
        SupportArchiveJson.decode(
            buildJsonObject {
                put("version", 1)
                put(
                    "rows",
                    buildJsonArray {
                        add(
                            buildJsonObject {
                                put("kind", kind)
                                put("id", id)
                                put("payload", payload)
                            }
                        )
                    },
                )
            }
        )
        database.execute(
            "INSERT INTO coach_support(kind,id,payload) VALUES(?,?,?)",
            listOf(SqlValue.Text(kind), SqlValue.Text(id), SqlValue.Text(payload.toString())),
        )
    }

    private fun saveOriginal(kind: String, id: String, payload: JsonObject) {
        // Validate through the exact existing archive contract before modifying retained bytes.
        Release08ArchiveJson.decode(
            buildJsonObject {
                put("version", 1)
                put(
                    "rows",
                    buildJsonArray {
                        add(
                            buildJsonObject {
                                put("kind", kind)
                                put("id", id)
                                put("payload", payload)
                            }
                        )
                    },
                )
            }
        )
        val values =
            listOf(SqlValue.Text(payload.toString()), SqlValue.Text(kind), SqlValue.Text(id))
        database.transaction {
            database.execute("UPDATE release08 SET payload=? WHERE kind=? AND id=?", values)
            if (database.query("SELECT changes()").single().single().sqlLong() == 0L)
                database.execute("INSERT INTO release08(payload,kind,id) VALUES(?,?,?)", values)
        }
    }

    private fun configuration(id: String): JsonObject? {
        val payload =
            database
                .query(
                    "SELECT payload FROM release08 WHERE kind='config' AND id=?",
                    listOf(SqlValue.Text(id)),
                )
                .firstOrNull()
                ?.single()
                ?.sqlText() ?: return null
        return Release08ArchiveJson.decode(
                buildJsonObject {
                    put("version", 1)
                    put(
                        "rows",
                        buildJsonArray {
                            add(
                                buildJsonObject {
                                    put("kind", "config")
                                    put("id", id)
                                    put("payload", StoredJson.objectValue(payload))
                                }
                            )
                        },
                    )
                }
            )
            .records
            .single()
            .payload
    }

    class Snapshot
    internal constructor(
        val support: SupportArchiveJson.Snapshot,
        val release08: Release08ArchiveJson.Snapshot,
    )

    fun snapshot(): Snapshot =
        database.transaction {
            var minimumBytes = 0L
            for (table in listOf("coach_support", "release08")) {
                val totals =
                    database
                        .query(
                            "SELECT COUNT(*),COALESCE(SUM(LENGTH(CAST(kind AS BLOB))+LENGTH(CAST(id AS BLOB))+LENGTH(CAST(payload AS BLOB))),0) FROM $table"
                        )
                        .single()
                require(totals[0].sqlLong() <= 100000) {
                    "Too many support records; nothing was truncated."
                }
                val bytes = totals[1].sqlLong()
                require(bytes >= 0 && bytes <= BackupEnvelopeJson.MAX_BYTES - minimumBytes) {
                    "Running support exceeds the whole-backup budget; nothing was truncated."
                }
                minimumBytes += bytes
            }
            fun section(table: String): JsonObject = buildJsonObject {
                put("version", 1)
                val rows =
                    database.query(
                        "SELECT kind,id,payload FROM $table ORDER BY kind,id LIMIT 100001"
                    )
                require(rows.size <= 100000) { "Too many support records; nothing was truncated." }
                put(
                    "rows",
                    JsonArray(
                        rows.map { r ->
                            buildJsonObject {
                                put("kind", r[0].sqlText())
                                put("id", r[1].sqlText())
                                put(
                                    "payload",
                                    Json.parseToJsonElement(r[2].sqlText()) as? JsonObject
                                        ?: error("Invalid support payload."),
                                )
                            }
                        }
                    ),
                )
            }
            Snapshot(
                SupportArchiveJson.decode(section("coach_support")),
                Release08ArchiveJson.decode(section("release08")),
            )
        }
}
