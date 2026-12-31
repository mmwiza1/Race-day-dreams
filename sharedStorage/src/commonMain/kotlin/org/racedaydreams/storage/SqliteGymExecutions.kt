package org.racedaydreams.storage

import kotlinx.serialization.json.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.GymExecutionRepository.*
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.workouts.ImportedWorkouts

/** Enough for eight weeks of near-daily training, the longest window coaching compares. */
const val RECENT_LIMIT = 100

/**
 * Original append-only execution, atomic finalization and explicit actual edits on the same DB19.
 * No host may enable this until its REQUIRED legacy fingerprint provider is verified compatible.
 */
class SqliteGymExecutions(
    private val database: SqlDatabase,
    private val now: () -> Instant,
    fingerprints: LegacyStrengthFingerprint,
) : GymExecutionRepository {
    private val records = SqliteGymExecutionRecords(database)
    private val workouts = SqliteGymWorkouts(database)
    private val sources = SqliteGymSources(database, fingerprints)

    override fun load(id: String): Stored? = records.load(id)

    override fun unfinished(): List<Summary> = records.unfinished()

    override fun workout(id: String, revision: Int): GymWorkoutDefinition? =
        workouts.workout(id, revision)

    override fun preferences(): List<Preference> = workouts.preferences()

    override fun savePreference(preference: Preference) = workouts.savePreference(preference)

    fun favourites(limit: Int, offset: Int = 0): List<GymWorkoutDefinition> =
        workouts.favourites(limit, offset)

    fun finishedActualIds(candidates: List<String>): Set<String> =
        records.finishedActualIds(candidates)

    /** Original indexed, bounded actual selection; never hydrate execution/set/event histories. */
    fun recentActual(limit: Int): List<StrengthSession> {
        require(limit in 1..RECENT_LIMIT) { "Choose 1–$RECENT_LIMIT recent actual workouts." }
        val epoch = "CAST(ROUND((julianday(started_at)-2440587.5)*86400000) AS INTEGER)"
        return database
            .query(
                "SELECT payload FROM strength_sessions WHERE $epoch<=? ORDER BY $epoch DESC,id LIMIT ?",
                listOf(SqlValue.Integer(storedEpochMillis(now())), SqlValue.Integer(limit.toLong())),
            )
            .map { StrengthEvidenceJson.decodeSession(it.single().sqlText()) }
    }

    override fun saveWorkout(workout: GymWorkoutDefinition, source: GymExecution.SourceReference?) =
        database.transaction { sources.ensure(workout, source) }

    override fun start(initial: GymExecution): Stored {
        require(
            initial.status() == GymExecution.Status.ACTIVE &&
                initial.actualSets().isEmpty() &&
                initial.events().size == 1 &&
                initial.recordedElapsedMillis() == 0L &&
                initial.activeMillis() == 0L
        ) {
            "Start with an empty, active gym execution."
        }
        require(
            initial.source()?.kind() != GymExecution.SourceKind.ACTUAL_SESSION ||
                initial.id() != initial.source()?.id()
        ) {
            "A gym execution cannot repeat itself."
        }
        val parts = parts(initial)
        return database.transaction {
            require(sources.actual(initial.id()) == null) {
                "This gym identity already belongs to a completed strength workout."
            }
            val retained = records.load(initial.id())
            if (retained != null) {
                conflict(retained.execution() == initial)
                return@transaction retained
            }
            require(!records.hasUnfinished()) {
                "Finish or recover the unfinished gym workout before starting another."
            }
            if (initial.origin() == GymExecution.Origin.PLANNED)
                requireUncompleted(initial.source()!!, initial.id())
            sources.ensure(initial.prescription(), initial.source())
            database.execute(
                "INSERT INTO strength_executions(id,revision,origin,state,started_at,title,recorded_elapsed,active_millis,set_count,event_count,workout_id,workout_revision,header,accepted_actual,actual_edited_at) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                listOf(SqlValue.Text(initial.id())) + summary(initial, 1, parts.header),
            )
            append(initial, parts, 0, 0)
            Stored(initial, 1)
        }
    }

    override fun save(snapshot: GymExecution, expectedRevision: Long): Stored {
        require(snapshot.status() != GymExecution.Status.FINISHED) {
            "Final gym evidence must use atomic finalisation."
        }
        return persist(snapshot, expectedRevision, false)
    }

    override fun finish(finished: GymExecution, expectedRevision: Long): Stored {
        require(finished.status() == GymExecution.Status.FINISHED) {
            "Finish the gym execution before finalising its actual evidence."
        }
        return persist(finished, expectedRevision, true)
    }

    /**
     * Internal population from a fully validated parent. Never starts/finishes training, updates
     * actuals, reviews sources or invents edits/associations. All features share the caller's DB.
     */
    internal fun populateArchive(parent: UserBackupDataJson.Snapshot) =
        database.transaction {
            for (table in
                listOf(
                    "strength_workout_versions",
                    "strength_workout_preferences",
                    "strength_executions",
                    "strength_execution_sets",
                    "strength_execution_events",
                    "strength_association_targets",
                    "strength_association_decisions",
                    "gym_rest_timers",
                    "gym_rest_preferences",
                )) require(database.query("SELECT 1 FROM $table LIMIT 1").isEmpty()) {
                "Gym restore requires empty prepared tables; existing data was retained."
            }
            parent.engine?.let { graph ->
                for (record in graph.workouts.values) database.execute(
                    "INSERT INTO strength_workout_versions(workout_id,revision,source_kind,source_id,payload) VALUES(?,?,?,?,?)",
                    listOf(
                        SqlValue.Text(record.definition.id()),
                        SqlValue.Integer(record.definition.revision().toLong()),
                        sqlText(record.source?.kind()?.name),
                        sqlText(record.source?.id()),
                        SqlValue.Text(bounded(FrozenGymWorkoutRecordJson.encode(record))),
                    ),
                )
                graph.preferences.forEach { workouts.savePreference(it) }
                for (evidence in graph.executions.values) {
                    val stored = evidence.original
                    val e = stored.execution()
                    val p = parts(e)
                    database.execute(
                        "INSERT INTO strength_executions(id,revision,origin,state,started_at,title,recorded_elapsed,active_millis,set_count,event_count,workout_id,workout_revision,header,accepted_actual,actual_edited_at) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                        listOf(SqlValue.Text(e.id())) + summary(e, stored.revision(), p.header),
                    )
                    append(e, p, 0, 0)
                    if (e.status() == GymExecution.Status.FINISHED)
                        database.execute(
                            "UPDATE strength_executions SET accepted_actual=?,actual_edited_at=? WHERE id=?",
                            listOf(
                                SqlValue.Text(
                                    bounded(
                                        StrengthEvidenceJson.encodeSession(
                                            requireNotNull(evidence.currentActual)
                                        )
                                    )
                                ),
                                sqlText(evidence.actualEditedAt?.toString()),
                                SqlValue.Text(e.id()),
                            ),
                        )
                }
            }
            SqliteGymAssociations(database) { error("Restore cannot date a new association") }
                .populateArchive(parent)
            SqliteGymTools(database).populateArchive(parent.tools)
        }

    private fun persist(next: GymExecution, expected: Long, finish: Boolean): Stored {
        conflict(expected >= 1 && expected < Long.MAX_VALUE)
        val prepared = parts(next)
        val actualPayload =
            if (finish) bounded(StrengthEvidenceJson.encodeSession(next.completedSession()!!))
            else null
        return database.transaction {
            val previous =
                records.load(next.id())
                    ?: throw IllegalArgumentException("The staged gym workout is missing.")
            if (previous.execution() == next) {
                if (finish) verifyCompleted(next)
                return@transaction previous
            }
            conflict(previous.revision() == expected)
            val before = previous.execution()
            conflict(
                before.status() != GymExecution.Status.FINISHED &&
                    before.status() != GymExecution.Status.DISCARDED &&
                    before.origin() == next.origin() &&
                    before.prescription() == next.prescription() &&
                    before.source() == next.source() &&
                    before.startedAt() == next.startedAt() &&
                    before.offset() == next.offset() &&
                    next.recordedElapsedMillis() >= before.recordedElapsedMillis() &&
                    next.activeMillis() >= before.activeMillis() &&
                    GymExecution.setsContinue(before, next) &&
                    prefix(before.events(), next.events())
            )
            sources.ensure(next.prescription(), next.source())
            if (finish) {
                require(!next.startedAt().isAfter(now())) {
                    "A completed strength session cannot be in the future."
                }
                saveActualAndAssociation(next, actualPayload!!)
            }
            database.execute(
                "UPDATE strength_executions SET revision=?,origin=?,state=?,started_at=?,title=?,recorded_elapsed=?,active_millis=?,set_count=?,event_count=?,workout_id=?,workout_revision=?,header=?,accepted_actual=?,actual_edited_at=? WHERE id=? AND revision=?",
                summary(next, expected + 1, prepared.header) +
                    listOf(SqlValue.Text(next.id()), SqlValue.Integer(expected)),
            )
            conflict(database.query("SELECT changes()").single().single().sqlLong() == 1L)
            // 0.28 UX26-032: a correction rewrites this execution's set rows in place.
            val corrected = !prefix(before.actualSets(), next.actualSets())
            if (corrected)
                database.execute(
                    "DELETE FROM strength_execution_sets WHERE execution_id=?",
                    listOf(SqlValue.Text(next.id())),
                )
            append(
                next,
                prepared,
                if (corrected) 0 else before.actualSets().size,
                before.events().size,
            )
            Stored(next, expected + 1)
        }
    }

    /**
     * 0.42: the health app removed the workout while its details were being entered. What the
     * athlete typed is kept as a workout of their own; the same retry gives the same one.
     */
    private fun withOwner(session: StrengthSession): StrengthSession {
        val id = requireNotNull(session.id())
        val gone =
            ImportedWorkouts.owns(id) &&
                database.query("SELECT 1 FROM imported_workouts WHERE id=?", texts(id)).isEmpty()
        return if (gone) session.copy(id = "entered-$id") else session
    }

    /**
     * Same operation as original CoachingStore.saveStrength; edited actual is never original
     * execution.
     */
    fun saveActual(session: StrengthSession) {
        val edited = withOwner(session)
        require(!edited.startedAt().isAfter(now())) {
            "A completed strength session cannot be in the future."
        }
        database.transaction {
            val staged =
                database
                    .query(
                        "SELECT state,accepted_actual FROM strength_executions WHERE id=?",
                        texts(edited.id()),
                    )
                    .firstOrNull()
            if (staged != null) {
                require(staged[0].sqlText() == GymExecution.Status.FINISHED.name) {
                    "An unfinished gym execution cannot be replaced by a completed workout."
                }
                conflict(
                    StrengthEvidenceJson.decodeAcceptedSession(staged[1].sqlText()) ==
                        sources.actual(edited.id())
                )
            }
            val at = now()
            sources.acknowledgeChange(edited.id(), edited, at)
            if (staged != null) {
                database.execute(
                    "UPDATE strength_executions SET accepted_actual=?,actual_edited_at=? WHERE id=?",
                    texts(
                        bounded(StrengthEvidenceJson.encodeSession(edited)),
                        at.toString(),
                        edited.id(),
                    ),
                )
                conflict(database.query("SELECT changes()").single().single().sqlLong() == 1L)
            }
            val payload = StrengthEvidenceJson.encodeSession(edited)
            database.execute(
                "UPDATE strength_sessions SET id=?,started_at=?,payload=? WHERE id=?",
                texts(edited.id(), edited.startedAt().toString(), payload, edited.id()),
            )
            if (database.query("SELECT changes()").single().single().sqlLong() == 0L)
                database.execute(
                    "INSERT INTO strength_sessions(id,started_at,payload) VALUES(?,?,?)",
                    texts(edited.id(), edited.startedAt().toString(), payload),
                )
        }
    }

    /**
     * Explicit actual deletion also removes its choices, while retaining acknowledged repeat
     * templates.
     */
    fun deleteActual(id: String) =
        database.transaction {
            sqlRequired(id, "gym execution")
            val state =
                database
                    .query("SELECT state FROM strength_executions WHERE id=?", texts(id))
                    .firstOrNull()
                    ?.single()
                    ?.sqlText()
            require(state == null || state == "FINISHED" || state == "DISCARDED") {
                "Finish or discard the unfinished gym workout first."
            }
            sources.acknowledgeChange(id, null, now())
            SqliteHealthExports.deleted(
                database,
                org.racedaydreams.domain.health.HealthExports.strengthId(id),
            )
            database.execute("DELETE FROM strength_executions WHERE id=?", texts(id))
            database.execute(
                "DELETE FROM strength_association_targets WHERE actual_id=?",
                texts(id),
            )
            database.execute(
                "DELETE FROM strength_association_decisions WHERE actual_id=?",
                texts(id),
            )
            database.execute("DELETE FROM strength_sessions WHERE id=?", texts(id))
            database.execute(
                "DELETE FROM coach_evidence WHERE kind='STRENGTH_LINK' AND id=?",
                texts(id),
            )
        }

    private fun requireUncompleted(source: GymExecution.SourceReference, id: String) {
        require(source.sessionId() !in completedGymSessions(database, source.id(), id)) {
            "This programmed session is already completed."
        }
    }

    private fun saveActualAndAssociation(finished: GymExecution, payload: String) {
        val source = finished.plannedAssociation()
        if (source != null) requireUncompleted(source, finished.id())
        val actual = sources.actual(finished.id())
        conflict(actual == null || actual == finished.completedSession())
        if (actual == null)
            database.execute(
                "INSERT INTO strength_sessions(id,started_at,payload) VALUES(?,?,?)",
                texts(finished.id(), finished.startedAt().toString(), payload),
            )
        if (source == null) return
        val link = plannedLink(finished, source)
        val existing =
            database
                .query(
                    "SELECT payload FROM coach_evidence WHERE kind='STRENGTH_LINK' AND id=?",
                    texts(finished.id()),
                )
                .firstOrNull()
        if (existing != null)
            conflict(sameLink(GymStoredJson.read(existing.single().sqlText()), link))
        else
            database.execute(
                "INSERT INTO coach_evidence(kind,id,payload) VALUES('STRENGTH_LINK',?,?)",
                texts(finished.id(), bounded(link.toString())),
            )
        project(finished.id(), link)
    }

    private fun verifyCompleted(finished: GymExecution) {
        conflict(finished.completedSession() == sources.actual(finished.id()))
        val source = finished.plannedAssociation() ?: return
        val link =
            database
                .query(
                    "SELECT payload FROM coach_evidence WHERE kind='STRENGTH_LINK' AND id=?",
                    texts(finished.id()),
                )
                .firstOrNull()
        conflict(
            link != null &&
                sameLink(GymStoredJson.read(link.single().sqlText()), plannedLink(finished, source))
        )
    }

    private fun plannedLink(
        finished: GymExecution,
        source: GymExecution.SourceReference,
    ): JsonObject = buildJsonObject {
        put("id", finished.id())
        put("plannedDate", sources.programmeDate(finished.prescription()!!, source).toString())
        put("gymVersion", "${source.id()}:v${source.revision()}")
        put("gymSession", source.sessionId())
    }

    private fun project(id: String, link: JsonObject) {
        val version = GymStoredJson.text(link, "gymVersion", 256)
        val session = GymStoredJson.text(link, "gymSession", 256)
        val date = GymStoredJson.text(link, "plannedDate", 64)
        val retained =
            database
                .query(
                    "SELECT programme_key,session_id,planned_date,decision_id FROM strength_association_targets WHERE actual_id=?",
                    texts(id),
                )
                .firstOrNull()
        if (retained != null && retained[3] != SqlValue.Null) {
            conflict(retained.take(3) == texts(version, session, date))
            return
        }
        database.execute(
            "INSERT OR REPLACE INTO strength_association_targets(actual_id,programme_key,session_id,planned_date,decision_id) VALUES(?,?,?,?,NULL)",
            texts(id, version, session, date),
        )
    }

    private data class Parts(val header: String, val sets: List<String>, val events: List<String>)

    private fun parts(execution: GymExecution): Parts {
        val root = GymExecutionSnapshotJson.element(execution)
        val header = JsonObject(root - setOf("actualSets", "events"))
        val reduced =
            if (execution.completedSession() == null) header
            else
                JsonObject(
                    header +
                        ("completedSession" to
                            JsonObject(
                                header.getValue("completedSession").jsonObject - "exercises"
                            ))
                )
        return Parts(
            bounded(reduced.toString()),
            root.getValue("actualSets").jsonArray.map { bounded(it.toString()) },
            root.getValue("events").jsonArray.map { bounded(it.toString()) },
        )
    }

    private fun summary(e: GymExecution, revision: Long, header: String): List<SqlValue> =
        listOf(
            SqlValue.Integer(revision),
            SqlValue.Text(e.origin().name),
            SqlValue.Text(e.status().name),
            SqlValue.Text(e.startedAt().toString()),
            SqlValue.Text(e.prescription()?.title() ?: "Free workout"),
            SqlValue.Integer(e.recordedElapsedMillis()),
            SqlValue.Integer(e.activeMillis()),
            SqlValue.Integer(e.actualSets().size.toLong()),
            SqlValue.Integer(e.events().size.toLong()),
            sqlText(e.prescription()?.id()),
            e.prescription()?.revision()?.let { SqlValue.Integer(it.toLong()) } ?: SqlValue.Null,
            SqlValue.Text(header),
            e.completedSession()?.let {
                SqlValue.Text(bounded(StrengthEvidenceJson.encodeSession(it)))
            } ?: SqlValue.Null,
            SqlValue.Null,
        )

    private fun append(e: GymExecution, p: Parts, existingSets: Int, existingEvents: Int) {
        for (i in existingSets until p.sets.size) database.execute(
            "INSERT INTO strength_execution_sets(execution_id,sequence,actual_set_id,payload) VALUES(?,?,?,?)",
            listOf(
                SqlValue.Text(e.id()),
                SqlValue.Integer(i.toLong()),
                SqlValue.Text(e.actualSets()[i].actual().id()),
                SqlValue.Text(p.sets[i]),
            ),
        )
        for (i in existingEvents until p.events.size) database.execute(
            "INSERT INTO strength_execution_events(execution_id,sequence,payload) VALUES(?,?,?)",
            listOf(SqlValue.Text(e.id()), SqlValue.Integer(i.toLong()), SqlValue.Text(p.events[i])),
        )
    }

    private fun <T> prefix(before: List<T>, after: List<T>): Boolean =
        after.size >= before.size && before == after.take(before.size)

    private fun sameLink(actual: JsonObject, expected: JsonObject): Boolean =
        listOf("id", "plannedDate", "gymVersion", "gymSession").all { actual[it] == expected[it] }

    private fun bounded(payload: String): String =
        payload.also {
            require(it.encodeToByteArray().size <= 262144) {
                "This gym record exceeds the supported 256 KiB row limit. Existing staged sets were retained."
            }
        }

    private fun texts(vararg values: String): List<SqlValue> = values.map { SqlValue.Text(it) }

    private fun conflict(ok: Boolean) =
        require(ok) { "The gym workout changed. Reload and review the saved evidence." }
}
