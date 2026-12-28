package org.racedaydreams.storage

import kotlinx.serialization.json.JsonObject
import org.racedaydreams.domain.*
import org.racedaydreams.domain.climbing.*
import org.racedaydreams.domain.coaching.RaceSeasonPlanner
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.wellbeing.*

/**
 * Storage for schema 21: the race season, climbing projects, planned climbs, check-ins and accepted
 * changes. Shared by Android and iOS.
 *
 * `season_races` is the only source of races. The older single `race_goal` row is a copy, kept for
 * the profile and older backups, and is always read through [currentGoal].
 */
class SqliteSeason(private val database: SqlDatabase) {
    /** Today on this device, from SQLite's own clock and time zone. */
    fun deviceToday(): LocalDate =
        StoredDate.parse(database.query("SELECT date('now','localtime')").single()[0].sqlText())

    // ---- Races ----

    fun season(): RaceSeason =
        RaceSeason(
            database
                .query(
                    "SELECT id,distance,race_name,race_date,goal_mode,target_seconds,priority,state,activity_id,effort,hyrox FROM season_races"
                )
                .map { r ->
                    SeasonRace(
                        r[0].sqlText(),
                        RaceGoal(
                            RaceDistance.valueOf(r[1].sqlText()),
                            r[2].sqlText(),
                            StoredDate.parse(r[3].sqlText()),
                            GoalMode.valueOf(r[4].sqlText()),
                            (r[5] as? SqlValue.Integer)?.let { Durations.ofSeconds(it.value) },
                        ),
                        RacePriority.valueOf(r[6].sqlText()),
                        RaceState.valueOf(r[7].sqlText()),
                        (r[8] as? SqlValue.Text)?.value,
                        RaceEffort.valueOf(r[9].sqlText()),
                        (r[10] as? SqlValue.Text)?.let { HyroxRaceJson.decode(it.value) },
                    )
                }
        )

    /** Adds or changes one race; every other race is left as it is. */
    fun saveRace(race: SeasonRace, today: LocalDate) =
        database.transaction {
            season().requireFreeDate(race)
            write(race)
            mirror(today)
        }

    fun deleteRace(id: String, today: LocalDate) =
        database.transaction {
            database.execute("DELETE FROM season_races WHERE id=?", listOf(SqlValue.Text(id)))
            mirror(today)
        }

    /**
     * Goal setup edits one race: the one the profile held before. A race already run, or whose date
     * has passed, is kept as history and the new goal becomes another race.
     */
    fun goalSaved(before: RaceGoal?, goal: RaceGoal, today: LocalDate) =
        database.transaction {
            val season = season()
            val edited =
                season.races.firstOrNull {
                    before != null &&
                        it.state == RaceState.UPCOMING &&
                        it.date == before.raceDate() &&
                        it.distance == before.distance()
                }
            val date = goal.raceDate()
            if (date == null || goal.distance() == RaceDistance.GENERAL_FITNESS) {
                if (edited != null && edited.isAhead(today))
                    write(edited.copy(state = RaceState.CANCELLED))
            } else {
                val sameDay = season.on(date)
                when {
                    sameDay != null && sameDay.state == RaceState.UPCOMING ->
                        write(sameDay.withGoal(goal))
                    sameDay != null -> Unit
                    edited != null && edited.isAhead(today) -> write(edited.withGoal(goal))
                    else -> write(SeasonRace(newId(), goal))
                }
            }
            mirror(today)
        }

    private fun newId(): String =
        database.query("SELECT lower(hex(randomblob(16)))").single()[0].sqlText()

    private fun write(race: SeasonRace) =
        database.execute(
            "INSERT OR REPLACE INTO season_races(id,distance,race_name,race_date,goal_mode,target_seconds,priority,state,activity_id,effort,hyrox) VALUES(?,?,?,?,?,?,?,?,?,?,?)",
            listOf(
                SqlValue.Text(race.id),
                SqlValue.Text(race.distance.name),
                SqlValue.Text(race.goal.raceName()),
                SqlValue.Text(race.date.toString()),
                SqlValue.Text(race.goal.mode().name),
                race.goal.targetTime()?.let { SqlValue.Integer(it.getSeconds()) } ?: SqlValue.Null,
                SqlValue.Text(race.priority.name),
                SqlValue.Text(race.state.name),
                sqlText(race.activityId),
                SqlValue.Text(race.effort.name),
                sqlText(race.hyrox?.let { HyroxRaceJson.encode(it) }),
            ),
        )

    /**
     * The one race older readers see. It is always worked out from the season: the race the
     * programme builds towards today. Without one, a passed race still waiting for its outcome
     * stays and a completed, missed, cancelled or removed race leaves only its distance. The stored
     * `race_goal` row is a copy for older formats and never decides anything by itself.
     */
    fun currentGoal(stored: RaceGoal, today: LocalDate): RaceGoal {
        val season = season()
        RaceSeasonPlanner.focus(season, today)?.let {
            return it.goal
        }
        val date = stored.raceDate() ?: return stored
        if (stored.distance() == RaceDistance.GENERAL_FITNESS) return stored
        return season.on(date)?.takeIf { it.state == RaceState.UPCOMING }?.goal
            ?: RaceGoal(stored.distance(), "", null, GoalMode.FINISH, null)
    }

    /** Copies [currentGoal] to the stored row after a race changes. */
    private fun mirror(today: LocalDate) {
        val row =
            database
                .query(
                    "SELECT distance,race_name,race_date,goal_mode,target_seconds FROM race_goal WHERE user_id=1"
                )
                .singleOrNull() ?: return
        val stored =
            RaceGoal(
                RaceDistance.valueOf(row[0].sqlText()),
                row[1].sqlText(),
                (row[2] as? SqlValue.Text)?.let { StoredDate.parse(it.value) },
                GoalMode.valueOf(row[3].sqlText()),
                (row[4] as? SqlValue.Integer)?.let { Durations.ofSeconds(it.value) },
            )
        val goal = currentGoal(stored, today)
        if (goal == stored) return
        database.execute(
            "UPDATE race_goal SET distance=?,race_name=?,race_date=?,goal_mode=?,target_seconds=? WHERE user_id=1",
            listOf(
                SqlValue.Text(goal.distance().name),
                SqlValue.Text(goal.raceName()),
                sqlText(goal.raceDate()?.toString()),
                SqlValue.Text(goal.mode().name),
                goal.targetTime()?.let { SqlValue.Integer(it.getSeconds()) } ?: SqlValue.Null,
            ),
        )
    }

    // ---- Climbing projects and planned climbs ----

    fun projects(): List<ClimbingProject> =
        payloads("SELECT payload FROM climbing_projects ORDER BY id").map {
            SeasonArchiveJson.project(it)
        }

    /** Saves a project; a climb linked here leaves any other project it was in. */
    fun saveProject(project: ClimbingProject) =
        database.transaction {
            val links = project.problems.toSet()
            for (other in projects()) if (
                other.id != project.id && other.problems.any { it in links }
            )
                put(
                    "climbing_projects",
                    other.id,
                    SeasonArchiveJson.project(
                        other.copy(problems = other.problems.filter { it !in links })
                    ),
                )
            put("climbing_projects", project.id, SeasonArchiveJson.project(project))
        }

    /** Only the project; its climbs stay in their sessions. */
    fun deleteProject(id: String) =
        database.execute("DELETE FROM climbing_projects WHERE id=?", listOf(SqlValue.Text(id)))

    fun climbs(): List<PlannedClimb> =
        payloads("SELECT payload FROM planned_climbs ORDER BY climb_date,id").map {
            SeasonArchiveJson.climb(it)
        }

    fun saveClimb(climb: PlannedClimb) =
        database.execute(
            "INSERT OR REPLACE INTO planned_climbs(id,climb_date,payload) VALUES(?,?,?)",
            listOf(
                SqlValue.Text(climb.id),
                SqlValue.Text(climb.date.toString()),
                SqlValue.Text(GymStoredJson.write(SeasonArchiveJson.climb(climb))),
            ),
        )

    fun deleteClimb(id: String) =
        database.execute("DELETE FROM planned_climbs WHERE id=?", listOf(SqlValue.Text(id)))

    /**
     * After a session is deleted or corrected: links to climbs that no longer exist go, and a plan
     * completed by a deleted session is open again.
     */
    fun reconcileClimbing(sessions: List<ClimbingSession>, draft: ClimbingDraft? = null) =
        database.transaction {
            val known =
                (sessions.flatMap { s -> s.problems.map { ClimbingProblemRef(s.id, it.id) } } +
                        // The unsaved session keeps its links until it is saved or discarded.
                        draft?.problems.orEmpty().map { ClimbingProblemRef(draft!!.id, it.id) })
                    .toSet()
            for (project in projects()) {
                val kept = project.problems.filter { it in known }
                if (kept.size != project.problems.size)
                    put(
                        "climbing_projects",
                        project.id,
                        SeasonArchiveJson.project(project.copy(problems = kept)),
                    )
            }
            val ids = sessions.map { it.id }.toSet()
            for (climb in climbs()) if (climb.sessionId != null && climb.sessionId !in ids)
                saveClimb(climb.copy(state = PlannedClimb.State.PLANNED, sessionId = null))
        }

    // ---- Check-ins ----

    /** Newest first. */
    fun checkIns(): List<CheckIn> =
        payloads("SELECT payload FROM wellbeing_check_ins ORDER BY at_seconds DESC,id").map {
            SeasonArchiveJson.checkIn(it)
        }

    fun saveCheckIn(value: CheckIn) =
        database.transaction {
            require(checkIns().none { it.id == value.id && it != value }) {
                "This answer is already saved."
            }
            // Never REPLACE a check-in: its accepted changes would cascade away.
            database.execute(
                "INSERT OR IGNORE INTO wellbeing_check_ins(id,at_seconds,payload) VALUES(?,?,?)",
                listOf(
                    SqlValue.Text(value.id),
                    SqlValue.Integer(value.at.getEpochSecond()),
                    SqlValue.Text(GymStoredJson.write(SeasonArchiveJson.checkIn(value))),
                ),
            )
        }

    fun adjustments(): List<AcceptedAdjustment> =
        payloads("SELECT payload FROM wellbeing_adjustments ORDER BY id").map {
            SeasonArchiveJson.adjustment(it)
        }

    fun saveAdjustment(value: AcceptedAdjustment) =
        database.execute(
            "INSERT OR REPLACE INTO wellbeing_adjustments(id,check_in_id,payload) VALUES(?,?,?)",
            listOf(
                SqlValue.Text(value.id),
                value.checkInId?.let { SqlValue.Text(it) } ?: SqlValue.Null,
                SqlValue.Text(GymStoredJson.write(SeasonArchiveJson.adjustment(value))),
            ),
        )

    // ---- Backup ----

    fun snapshot(): SeasonArchiveJson.Snapshot =
        SeasonArchiveJson.Snapshot(season().races, projects(), climbs(), checkIns(), adjustments())

    /** Whole-backup restore step; a backup made before 0.30 brings its one race. */
    fun replaceFromBackup(snapshot: SeasonArchiveJson.Snapshot?, profile: UserProfile?) =
        database.transaction {
            for (table in RESTORED_TABLES) database.execute("DELETE FROM $table")
            val next = snapshot ?: SeasonArchiveJson.fromProfile(profile)
            next.races.forEach(::write)
            next.projects.forEach { put("climbing_projects", it.id, SeasonArchiveJson.project(it)) }
            next.climbs.forEach(::saveClimb)
            next.checkIns.forEach(::saveCheckIn)
            next.adjustments.forEach(::saveAdjustment)
        }

    private fun payloads(sql: String): List<JsonObject> =
        database.query(sql).map { GymStoredJson.read(it[0].sqlText()) }

    private fun put(table: String, id: String, payload: JsonObject) =
        database.execute(
            "INSERT OR REPLACE INTO $table(id,payload) VALUES(?,?)",
            listOf(SqlValue.Text(id), SqlValue.Text(GymStoredJson.write(payload))),
        )

    companion object {
        /** Identity given to the one race saved before 0.30 (also in the V21 migration). */
        const val FIRST_RACE = "first-race"

        val RESTORED_TABLES =
            listOf(
                "wellbeing_adjustments",
                "wellbeing_check_ins",
                "planned_climbs",
                "climbing_projects",
                "season_races",
            )
    }
}
