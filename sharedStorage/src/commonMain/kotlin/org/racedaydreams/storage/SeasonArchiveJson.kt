package org.racedaydreams.storage

import kotlinx.serialization.json.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.climbing.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.recovery.HybridCoordination
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.wellbeing.*
import org.racedaydreams.storage.GymStoredJson.array
import org.racedaydreams.storage.GymStoredJson.bool
import org.racedaydreams.storage.GymStoredJson.choice
import org.racedaydreams.storage.GymStoredJson.fields
import org.racedaydreams.storage.GymStoredJson.isNull
import org.racedaydreams.storage.GymStoredJson.nullableLong
import org.racedaydreams.storage.GymStoredJson.nullableText
import org.racedaydreams.storage.GymStoredJson.row
import org.racedaydreams.storage.GymStoredJson.text
import org.racedaydreams.storage.GymStoredJson.version

/**
 * Payloads of the 0.30 tables and the backup "season" section (root backup 15+): races, climbing
 * projects, planned climbs, check-ins and accepted changes. Strict: unknown or missing fields are
 * refused before anything is replaced.
 */
object SeasonArchiveJson {
    class Snapshot(
        val races: List<SeasonRace>,
        val projects: List<ClimbingProject>,
        val climbs: List<PlannedClimb>,
        val checkIns: List<CheckIn>,
        val adjustments: List<AcceptedAdjustment>,
    ) {
        init {
            for (ids in
                listOf(
                    races.map { it.id },
                    projects.map { it.id },
                    climbs.map { it.id },
                    checkIns.map { it.id },
                    adjustments.map { it.id },
                )) require(ids.size <= MAX_ROWS && ids.toSet().size == ids.size) {
                "Check the races, projects and check-ins in this backup."
            }
            val dates = races.filter { it.state != RaceState.CANCELLED }.map { it.date }
            require(dates.toSet().size == dates.size) { "Two races share a date in this backup." }
            val links = projects.flatMap { it.problems }
            require(links.toSet().size == links.size) { "A climb belongs to two projects." }
            val known = checkIns.map { it.id }.toSet()
            require(adjustments.all { it.checkInId == null || it.checkInId in known }) {
                "An accepted change has no check-in in this backup."
            }
        }
    }

    const val MAX_ROWS = 100000

    /** The season of a profile saved before 0.30: its one race, as the main goal. */
    fun fromProfile(profile: UserProfile?): Snapshot {
        val goal = profile?.raceGoal()
        val races =
            if (goal?.raceDate() == null || goal.distance() == RaceDistance.GENERAL_FITNESS)
                emptyList()
            else listOf(SeasonRace(SqliteSeason.FIRST_RACE, goal))
        return Snapshot(races, emptyList(), emptyList(), emptyList(), emptyList())
    }

    fun decode(input: JsonObject): Snapshot {
        fields(input, "version", "races", "projects", "plannedClimbs", "checkIns", "adjustments")
        version(input, 1)
        fun <T> rows(key: String, read: (JsonObject) -> T) =
            array(input, key, MAX_ROWS).map { read(row(it)) }
        return Snapshot(
            rows("races", ::race),
            rows("projects", ::project),
            rows("plannedClimbs", ::climb),
            rows("checkIns", ::checkIn),
            rows("adjustments", ::adjustment),
        )
    }

    fun element(value: Snapshot): JsonObject =
        buildJsonObject {
                put("version", 1)
                put("races", JsonArray(value.races.map(::race)))
                put("projects", JsonArray(value.projects.map(::project)))
                put("plannedClimbs", JsonArray(value.climbs.map(::climb)))
                put("checkIns", JsonArray(value.checkIns.map(::checkIn)))
                put("adjustments", JsonArray(value.adjustments.map(::adjustment)))
            }
            .also { decode(it) }

    private fun nullable(value: String?): JsonElement = value?.let { JsonPrimitive(it) } ?: JsonNull

    private fun race(value: SeasonRace): JsonObject = buildJsonObject {
        put("id", value.id)
        put("distance", value.distance.name)
        put("name", value.goal.raceName())
        put("date", value.date.toString())
        put("mode", value.goal.mode().name)
        put(
            "targetSeconds",
            value.goal.targetTime()?.getSeconds()?.let { JsonPrimitive(it) } ?: JsonNull,
        )
        put("priority", value.priority.name)
        put("state", value.state.name)
        put("activityId", nullable(value.activityId))
        put("effort", value.effort.name)
        value.hyrox?.let { put("hyrox", HyroxRaceJson.element(it)) }
    }

    private fun race(r: JsonObject): SeasonRace {
        fields(
            r,
            "id",
            "distance",
            "name",
            "date",
            "mode",
            "targetSeconds",
            "priority",
            "state",
            "activityId",
            "effort",
            *(if ("hyrox" in r) arrayOf("hyrox") else emptyArray()),
        )
        return SeasonRace(
            text(r, "id", 256),
            RaceGoal(
                choice<RaceDistance>(r, "distance"),
                text(r, "name", 200),
                StoredDate.parse(text(r, "date", 32)),
                choice<GoalMode>(r, "mode"),
                nullableLong(r, "targetSeconds")?.let { Durations.ofSeconds(it) },
            ),
            choice<RacePriority>(r, "priority"),
            choice<RaceState>(r, "state"),
            nullableText(r, "activityId", 1024),
            choice<RaceEffort>(r, "effort"),
            if ("hyrox" in r) HyroxRaceJson.decode(row(r.getValue("hyrox"))) else null,
        )
    }

    fun project(value: ClimbingProject): JsonObject = buildJsonObject {
        put("version", if (value.gym == null) 1 else 2)
        put("id", value.id)
        put("name", value.name)
        put("system", nullable(value.grade?.system?.name))
        put("grade", nullable(value.grade?.label))
        if (value.gym != null) put("gym", ClimbingArchiveJson.gym(value.gym))
        put("venue", value.venue)
        put("notes", value.notes)
        put("createdAt", value.createdAt.toString())
        put("archived", value.archived)
        put(
            "problems",
            JsonArray(
                value.problems.map {
                    buildJsonObject {
                        put("session", it.sessionId)
                        put("problem", it.problemId)
                    }
                }
            ),
        )
    }

    fun project(r: JsonObject): ClimbingProject {
        val version = ClimbingArchiveJson.version(r)
        fields(
            r,
            *(if (version == 1) emptyArray() else arrayOf("gym")),
            "version",
            "id",
            "name",
            "system",
            "grade",
            "venue",
            "notes",
            "createdAt",
            "archived",
            "problems",
        )
        return ClimbingProject(
            text(r, "id", 256),
            text(r, "name", ClimbingProblem.MAX_NAME),
            if (isNull(r, "system") && isNull(r, "grade")) null
            else ClimbingGrade(choice<GradeSystem>(r, "system"), text(r, "grade", 8)),
            text(r, "venue", ClimbingSession.MAX_LOCATION),
            text(r, "notes", ClimbingSession.MAX_NOTES),
            StoredInstant.parse(text(r, "createdAt", 128)),
            bool(r, "archived"),
            array(r, "problems", ClimbingProject.MAX_LINKS).map {
                val link = row(it)
                fields(link, "session", "problem")
                ClimbingProblemRef(text(link, "session", 256), text(link, "problem", 256))
            },
            if (version == 1) null else ClimbingArchiveJson.gym(r),
        )
    }

    fun climb(value: PlannedClimb): JsonObject = buildJsonObject {
        put("version", 1)
        put("id", value.id)
        put("date", value.date.toString())
        put("note", value.note)
        put("state", value.state.name)
        put("sessionId", nullable(value.sessionId))
    }

    fun climb(r: JsonObject): PlannedClimb {
        fields(r, "version", "id", "date", "note", "state", "sessionId")
        version(r, 1)
        return PlannedClimb(
            text(r, "id", 256),
            StoredDate.parse(text(r, "date", 32)),
            text(r, "note", PlannedClimb.MAX_NOTE),
            choice<PlannedClimb.State>(r, "state"),
            nullableText(r, "sessionId", 256),
        )
    }

    fun checkIn(value: CheckIn): JsonObject = buildJsonObject {
        put("version", 1)
        put("id", value.id)
        put("at", value.at.toString())
        put("date", value.date.toString())
        put("feeling", value.feeling.name)
        put("factors", JsonArray(value.factors.sorted().map { JsonPrimitive(it.name) }))
    }

    fun checkIn(r: JsonObject): CheckIn {
        fields(r, "version", "id", "at", "date", "feeling", "factors")
        version(r, 1)
        val factors =
            array(r, "factors", FeelingFactor.entries.size).map {
                FeelingFactor.valueOf((it as JsonPrimitive).content)
            }
        return CheckIn(
            text(r, "id", 256),
            StoredInstant.parse(text(r, "at", 128)),
            StoredDate.parse(text(r, "date", 32)),
            choice<Feeling>(r, "feeling"),
            factors.toSet(),
        )
    }

    /** A change after a check-in keeps version 1; version 2 names the note that led to it. */
    fun adjustment(value: AcceptedAdjustment): JsonObject = buildJsonObject {
        put("version", if (value.advice == null) 1 else 2)
        put("id", value.id)
        value.checkInId?.let { put("checkInId", it) }
        value.advice?.let { put("advice", it.name) }
        put("acceptedAt", value.acceptedAt.toString())
        put("target", value.target.name)
        put("targetId", value.targetId)
        put("targetDate", value.targetDate.toString())
        put("option", value.option.name)
        put("originalVersionId", nullable(value.originalVersionId))
        put("reversed", value.reversed)
        put("status", value.status.name)
    }

    fun adjustment(r: JsonObject): AcceptedAdjustment {
        val fromNote = "advice" in r
        fields(
            r,
            "version",
            "id",
            if (fromNote) "advice" else "checkInId",
            "acceptedAt",
            "target",
            "targetId",
            "targetDate",
            "option",
            "originalVersionId",
            "reversed",
            "status",
        )
        version(r, if (fromNote) 2 else 1)
        return AcceptedAdjustment(
            text(r, "id", 256),
            if (fromNote) null else text(r, "checkInId", 256),
            StoredInstant.parse(text(r, "acceptedAt", 128)),
            choice<AcceptedAdjustment.Target>(r, "target"),
            text(r, "targetId", 1024),
            StoredDate.parse(text(r, "targetDate", 32)),
            choice<AcceptedAdjustment.Option>(r, "option"),
            nullableText(r, "originalVersionId", 256),
            bool(r, "reversed"),
            choice<AcceptedAdjustment.Status>(r, "status"),
            if (fromNote) choice<HybridCoordination.Kind>(r, "advice") else null,
        )
    }
}
